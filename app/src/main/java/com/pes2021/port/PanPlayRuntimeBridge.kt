package com.pes2021.port

import android.app.Activity
import android.content.Intent
import dev.zenithblue.panvklauncher.ContainerManager
import dev.zenithblue.panvklauncher.ContentManager
import dev.zenithblue.panvklauncher.DriverManager
import java.io.File

/** Small PES-facing adapter over the imported PanPlay 1.2.7 runtime APIs. */
object PanPlayRuntimeBridge {
    private val requiredTypes = setOf("imagefs", "Proton", "FEXCore")
    private val recommendedTypes = setOf("DXVK", "VKD3D", "PulseAudio", "ALSA")

    fun openManager(activity: Activity) {
        activity.startActivity(
            Intent(activity, dev.zenithblue.panvklauncher.MainActivity::class.java)
                .putExtra("autoprobe", true)
        )
    }

    fun inspect(activity: Activity): String {
        val installed = ContentManager.list(activity)
        val lines = mutableListOf<String>()
        lines += "MOTOR DE EXECUÇÃO: PANPLAY 1.2.7"
        lines += "Diretório de componentes: ${File(activity.filesDir, "contents").absolutePath}"
        lines += ""

        for (entry in ContentManager.CATALOG) {
            if (entry.type !in requiredTypes && entry.type !in recommendedTypes && entry.type != "Box64") continue
            val state = ContentManager.stateFor(entry, installed)
            val label = when (state.status) {
                dev.zenithblue.panvklauncher.ComponentStatus.Installed -> "INSTALADO"
                dev.zenithblue.panvklauncher.ComponentStatus.UpdateAvailable -> "ATUALIZAÇÃO DISPONÍVEL"
                dev.zenithblue.panvklauncher.ComponentStatus.Incomplete -> "INCOMPLETO"
                dev.zenithblue.panvklauncher.ComponentStatus.NotInstalled -> "AUSENTE"
            }
            val requirement = if (entry.type in requiredTypes) "obrigatório" else "recomendado/opcional"
            lines += "[$label] ${entry.title} (${state.installedVersion ?: entry.versionName}) — $requirement"
        }

        val driver = DriverManager.bundledDriver(activity)
        val driverPresent = File(driver.libPath).isFile
        lines += ""
        lines += "[${if (driverPresent) "ARQUIVO PRESENTE" else "ARQUIVO AUSENTE"}] PanVK: ${driver.version}"
        lines += "Biblioteca: ${driver.libPath}"

        // Inspect the actual installed rootfs, not just the component catalogue.
        // WineD3D may need libGL.so.1; DXVK/VKD3D use Vulkan and do not replace that library.
        val rootfs = File(activity.filesDir, "contents/imagefs/bionic")
        val graphicsDirs = listOf(
            File(rootfs, "usr/lib"),
            File(rootfs, "usr/lib/aarch64-linux-gnu"),
            File(rootfs, "usr/lib64"),
            File(rootfs, "lib"),
            File(rootfs, "lib/aarch64-linux-gnu"),
            File(rootfs, "lib64")
        )
        val libGl = graphicsDirs.flatMap { dir ->
            listOf(File(dir, "libGL.so.1"), File(dir, "libGL.so"))
        }.firstOrNull { it.exists() }
        val vulkanLoader = listOf(
            File(rootfs, "usr/lib/libvulkan.so.1"),
            File(rootfs, "usr/lib/aarch64-linux-gnu/libvulkan.so.1"),
            File(rootfs, "lib/libvulkan.so.1"),
            File(activity.applicationInfo.nativeLibraryDir, "libvulkan.so")
        ).firstOrNull { it.exists() }

        lines += ""
        lines += "[${if (libGl != null) "PRESENTE" else "AUSENTE"}] OpenGL libGL.so.1" +
            (libGl?.let { " — ${it.absolutePath}" } ?: " — não encontrada nos diretórios padrão do imagefs")
        lines += "[${if (vulkanLoader != null) "PRESENTE" else "AUSENTE"}] Vulkan loader" +
            (vulkanLoader?.let { " — ${it.absolutePath}" } ?: " — loader não encontrado nos caminhos verificados")
        lines += "Container Wine: ${if (ContainerManager.isSetup(activity)) "preparado" else "ainda não preparado"}"
        lines += "Processo Wine: ${if (ContainerManager.isRunning()) "em execução" else "parado"}"
        lines += ""

        if (libGl == null) {
            lines += "ATENÇÃO: libGL.so.1 não foi localizada no imagefs. Isso confirma uma lacuna para aplicações que usam WineD3D/OpenGL; não instale uma biblioteca aleatória de Android. DXVK precisa do Vulkan e não fornece libGL."
        }
        if (vulkanLoader == null) {
            lines += "ATENÇÃO: o loader Vulkan não foi localizado nos caminhos verificados. A presença do arquivo PanVK, sozinha, não comprova que o loader consiga carregá-lo."
        }
        lines += if (requiredTypes.all { type -> ContentManager.current(activity, type) != null } && driverPresent) {
            "Pré-requisitos de componentes encontrados. Isso ainda não prova que Wine, Vulkan ou um jogo inicializam."
        } else {
            "Ainda faltam componentes obrigatórios e/ou o driver PanVK. Abra o gerenciador PanPlay para instalar ou preparar os arquivos."
        }
        return lines.joinToString("\n")
    }
}
