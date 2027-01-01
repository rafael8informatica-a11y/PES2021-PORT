package com.pes2021.port

import androidx.activity.ComponentActivity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.documentfile.provider.DocumentFile
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    private lateinit var deviceText: TextView
    private lateinit var vulkanText: TextView
    private lateinit var scanText: TextView
    private lateinit var folderText: TextView
    private lateinit var exeText: TextView
    private lateinit var profileSpinner: Spinner
    private lateinit var peStatusText: TextView
    private lateinit var runtimeText: TextView
    private var graphicsProbe: GraphicsSurfaceProbe? = null
    private lateinit var graphicsProbeText: TextView

    private var selectedTree: Uri? = null
    private var selectedExe: Uri? = null
    private var vulkanReport = "Ainda não executado."
    private var scanReport = "Pasta do jogo ainda não examinada."
    private var exeReport = "Executável Windows ainda não selecionado."
    private var peReport = "Cabeçalho PE ainda não analisado."

    private val prefs by lazy { getSharedPreferences("pes_port_v6", MODE_PRIVATE) }

    private val folderPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) {
            scanText.text = "Seleção cancelada."
            return@registerForActivityResult
        }
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
        selectedTree = uri
        prefs.edit().putString("game_tree_uri", uri.toString()).apply()
        scanSelectedFolder()
    }

    private val exePicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            exeText.text = "Seleção de executável cancelada."
            return@registerForActivityResult
        }
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
        selectedExe = uri
        prefs.edit().putString("exe_uri", uri.toString()).apply()
        inspectExecutable(uri)
    }

    private val reportSaver = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri == null) {
            Toast.makeText(this, "Exportação cancelada.", Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        runCatching {
            contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(buildFullReport())
            } ?: error("Não foi possível abrir o destino.")
        }.onSuccess {
            Toast.makeText(this, "Relatório exportado.", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(this, "Falha ao exportar: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        buildUi()
        deviceText.text = deviceReport()
        runVulkanProbe()
        inspectRuntime()

        prefs.getString("game_tree_uri", null)?.let {
            runCatching { selectedTree = Uri.parse(it) }
            scanSelectedFolder()
        }
        prefs.getString("exe_uri", null)?.let {
            runCatching { selectedExe = Uri.parse(it) }
            selectedExe?.let { uri -> inspectExecutable(uri) }
        }
    }

    override fun onResume() {
        super.onResume()
        graphicsProbe?.onResume()
        if (::runtimeText.isInitialized) inspectRuntime()
        graphicsProbeTextOrNull()?.postDelayed({
            graphicsProbeTextOrNull()?.text = graphicsProbe?.diagnostic() ?: "Superfície não criada."
        }, 1200)
    }

    override fun onPause() {
        graphicsProbe?.onPause()
        super.onPause()
    }

    private fun graphicsProbeTextOrNull(): TextView? = if (::graphicsProbeText.isInitialized) graphicsProbeText else null

    private fun buildUi() {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(14))
            setBackgroundColor(0xFF10151D.toInt())
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        content.addView(label("PES 2021 PORT V0.13.0 — PANPLAY 1.2.7", 27f, 0xFFFFFFFF.toInt()))
        content.addView(label(
            "PanPlay 1.2.7 • Wine/Proton • Mali / ARM64",
            14f, 0xFFB7C2D0.toInt()
        ))

        content.addView(sectionTitle("1. DISPOSITIVO"))
        deviceText = label("Lendo informações do aparelho...", 14f, 0xFFE1E7EF.toInt())
        content.addView(deviceText)

        content.addView(sectionTitle("2. GPU / VULKAN / OPENGL ES"))
        content.addView(Button(this).apply {
            text = "Atualizar diagnóstico Vulkan"
            setOnClickListener { runVulkanProbe() }
        }, matchWrap())
        vulkanText = label("Consultando Vulkan...", 14f, 0xFFE1E7EF.toInt())
        content.addView(vulkanText)

        content.addView(sectionTitle("3. INSTALAÇÃO DO PES"))
        content.addView(Button(this).apply {
            text = "Selecionar pasta da instalação"
            setOnClickListener { folderPicker.launch(null) }
        }, matchWrap())
        folderText = label("Pasta: não selecionada", 14f, 0xFFFFFFFF.toInt())
        content.addView(folderText)
        scanText = label(
            "A varredura inventaria nomes de EXE, DLL e CPK. Nenhum arquivo é alterado.",
            14f, 0xFFE1E7EF.toInt()
        )
        content.addView(scanText)

        content.addView(sectionTitle("4. EXECUTÁVEL PRINCIPAL / ARQUITETURA PE"))
        content.addView(Button(this).apply {
            text = "Selecionar arquivo .EXE do PES"
            setOnClickListener { exePicker.launch(arrayOf("*/*")) }
        }, matchWrap())
        exeText = label("Nenhum executável selecionado.", 14f, 0xFFE1E7EF.toInt())
        content.addView(exeText)
        content.addView(label(
            "A V0.9.0 lê o cabeçalho PE do executável para identificar se é x86 ou x64 e se o arquivo parece ser um executável Windows válido. Isso não executa o arquivo.",
            13f, 0xFFB7C2D0.toInt()
        ))
        content.addView(label("Análise PE: aguardando seleção.", 14f, 0xFFE1E7EF.toInt()).also {
            peStatusText = it
        })

        content.addView(sectionTitle("5. SUPERFÍCIE GRÁFICA ANDROID — TESTE PRELIMINAR"))
        graphicsProbe = GraphicsSurfaceProbe(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(150)
            ).apply { topMargin = dp(8); bottomMargin = dp(8) }
        }
        content.addView(graphicsProbe)
        graphicsProbeText = label(
            "Criando superfície OpenGL ES 3... Este teste verifica apenas a apresentação de frames pelo Android.",
            13f, 0xFFB7C2D0.toInt()
        )
        content.addView(graphicsProbeText)

        content.addView(sectionTitle("6. MOTOR WINDOWS — PANPLAY 1.2.7"))
        content.addView(Button(this).apply {
            text = "Verificar arquivos do runtime ARM64"
            setOnClickListener { inspectRuntime() }
        }, matchWrap())
        runtimeText = label("Componentes PanPlay ainda não verificados. Diretório esperado: files/contents", 14f, 0xFFE1E7EF.toInt())
        content.addView(runtimeText)
        content.addView(Button(this).apply {
            text = "ABRIR GERENCIADOR PANPLAY 1.2.7"
            setOnClickListener {
                runCatching { PanPlayRuntimeBridge.openManager(this@MainActivity) }
                    .onFailure { runtimeText.text = "Falha ao abrir o motor: ${it.message}" }
            }
        }, matchWrap())
        content.addView(label(
            "O código do PanPlay 1.2.7 está incorporado ao PES PORT: Wine/Proton, FEX/Box64, X Server interno, PanVK, DXVK/VKD3D, áudio e controles. Abra o gerenciador para instalar os componentes. A presença dos fontes não comprova que os runtimes foram compilados ou que o jogo já abre.",
            13f, 0xFFB7C2D0.toInt()
        ))
        content.addView(sectionTitle("7. PRÓXIMAS ETAPAS DE VALIDAÇÃO"))
        content.addView(label(
            "1) Instalar Rootfs, Proton/Wine e FEX pelo gerenciador PanPlay.\n" +
            "2) Instalar/validar PanVK e DXVK.\n" +
            "3) Preparar o contêiner e testar um EXE Windows simples.\n" +
            "4) Conectar a pasta completa do PES 2021 ao lançador.\n" +
            "5) Validar imagem, áudio, controles e estabilidade no aparelho.",
            14f, 0xFFE1E7EF.toInt()
        ))

        content.addView(sectionTitle("8. PERFIL GRÁFICO DE TESTE"))
        val profiles = listOf(
            "Conservador: 640×360 • baixo • 30 FPS",
            "Intermediário: 800×450 • baixo • 30 FPS",
            "Teste: 960×540 • baixo • 30 FPS"
        )
        profileSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                profiles
            )
            setSelection(prefs.getInt("profile_index", 0).coerceIn(0, profiles.lastIndex))
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?, view: android.view.View?,
                    position: Int, id: Long
                ) {
                    prefs.edit().putInt("profile_index", position).apply()
                }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            }
        }
        content.addView(profileSpinner, matchWrap())
        content.addView(label(
            "São valores iniciais para testes manuais no runtime, não configurações aplicadas automaticamente ao jogo.",
            13f, 0xFFB7C2D0.toInt()
        ))

        content.addView(sectionTitle("9. EXPORTAR DIAGNÓSTICO"))
        content.addView(Button(this).apply {
            text = "Salvar relatório completo"
            setOnClickListener { reportSaver.launch("PES2021_PORT_PanPlay_1.2.7_report.txt") }
        }, matchWrap())

        scroll.addView(content)
        outer.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(outer)
    }

    private fun deviceReport(): String = buildString {
        append("Fabricante: ${Build.MANUFACTURER}\n")
        append("Modelo: ${Build.MODEL}\n")
        append("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n")
        append("ABIs suportadas: ${Build.SUPPORTED_ABIS.joinToString()}\n")
        val memory = android.app.ActivityManager.MemoryInfo()
        (getSystemService(ACTIVITY_SERVICE) as? android.app.ActivityManager)?.getMemoryInfo(memory)
        append("RAM disponível no momento: ${memory.availMem / (1024 * 1024)} MiB\n")
        append("RAM baixa segundo Android: ${memory.lowMemory}\n")
        append("Alvo informado: Realme Narzo 50 5G • Dimensity 810 • Mali-G57 MC2 • 6 GB RAM")
    }

    private fun inspectRuntime() {
        runtimeText.text = "Verificando componentes PanPlay..."
        thread(name = "PanPlayRuntimeStatus") {
            val display = runCatching { PanPlayRuntimeBridge.inspect(this) }
                .getOrElse { "Falha ao consultar o motor PanPlay: ${it.message}" }
            runOnUiThread { runtimeText.text = display }
        }
    }





    private fun runVulkanProbe() {
        vulkanText.text = "Consultando Vulkan..."
        thread(name = "VulkanProbe") {
            val result = runCatching { nativeVulkanReport() }
                .getOrElse { "Falha no diagnóstico nativo: ${it.message}" }
            vulkanReport = result
            runOnUiThread { vulkanText.text = result }
        }
    }

    private fun scanSelectedFolder() {
        val uri = selectedTree ?: run {
            folderText.text = "Pasta: não selecionada"
            return
        }
        val root = runCatching { DocumentFile.fromTreeUri(this, uri) }.getOrNull()
        folderText.text = "Pasta selecionada: ${root?.name ?: "acessível"}"
        scanText.text = "Varredura em andamento..."
        thread(name = "GameFolderScan") {
            val result = scanFolder(root)
            scanReport = result
            runOnUiThread { scanText.text = result }
        }
    }

    private fun inspectExecutable(uri: Uri) {
        thread(name = "ExecutableInspection") {
            val name = runCatching {
                contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
            }.getOrNull() ?: uri.lastPathSegment ?: "arquivo selecionado"
            val size = runCatching {
                contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else -1L
                    } ?: -1L
            }.getOrDefault(-1L)
            val mime = runCatching { contentResolver.getType(uri) }.getOrNull() ?: "desconhecido"
            val isExe = name.lowercase(Locale.ROOT).endsWith(".exe")
            val sizeText = if (size >= 0) "%.2f MiB".format(Locale.US, size / (1024.0 * 1024.0)) else "não informado"
            val report = buildString {
                append("Arquivo: $name\nTamanho: $sizeText\nMIME: $mime\n")
                append("Extensão .EXE: ${if (isExe) "sim" else "não confirmado"}\n")
                append("URI persistida: sim (se o provedor permitir)")
                append("\n\nO arquivo não foi executado nem modificado.")
            }
            val pe = if (isExe) inspectPeHeader(uri) else "Análise PE ignorada: o nome não termina em .exe."
            exeReport = report
            peReport = pe
            runOnUiThread {
                exeText.text = report
                peStatusText.text = pe
            }
        }
    }


    /** Reads a bounded prefix and delegates structural parsing to the pure Kotlin parser. */
    private fun inspectPeHeader(uri: Uri): String {
        return runCatching {
            val bytes = contentResolver.openInputStream(uri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var remaining = 16 * 1024 * 1024
                while (remaining > 0) {
                    val read = input.read(buffer, 0, minOf(buffer.size, remaining))
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    remaining -= read
                }
                out.toByteArray()
            } ?: return "Não foi possível abrir o conteúdo do executável."
            PeInspector.inspect(bytes).toDisplayText()
        }.getOrElse { "Falha ao analisar cabeçalho PE: ${it.message ?: "erro desconhecido"}" }
    }

    private data class ScanResult(
        var visited: Int = 0,
        var exe: Int = 0,
        var cpk: Int = 0,
        var dll: Int = 0,
        var totalBytes: Long = 0,
        var truncated: Boolean = false,
        val candidates: MutableList<String> = mutableListOf(),
        val cpkSamples: MutableList<String> = mutableListOf()
    )

    private fun scanFolder(root: DocumentFile?): String {
        if (root == null || !root.isDirectory) return "Não foi possível acessar a pasta selecionada."
        val result = ScanResult()
        val maxEntries = 25000
        val maxDepth = 16

        fun walk(dir: DocumentFile, depth: Int) {
            if (depth > maxDepth || result.visited >= maxEntries) {
                result.truncated = true
                return
            }
            val children = runCatching { dir.listFiles() }.getOrDefault(emptyArray())
            for (item in children) {
                if (result.visited >= maxEntries) {
                    result.truncated = true
                    return
                }
                result.visited++
                if (item.isDirectory) {
                    walk(item, depth + 1)
                    continue
                }
                val name = item.name ?: continue
                val lower = name.lowercase(Locale.ROOT)
                result.totalBytes += item.length().coerceAtLeast(0L)
                when {
                    lower.endsWith(".exe") -> {
                        if (result.candidates.size < 100) result.candidates.add(name)
                    }
                    lower.endsWith(".cpk") -> {
                        result.cpk++
                        if (result.cpkSamples.size < 60) result.cpkSamples.add(name)
                    }
                    lower.endsWith(".dll") -> result.dll++
                }
                if (lower.endsWith(".exe")) result.exe++
            }
        }

        walk(root, 0)
        val likely = result.candidates.filter {
            val n = it.lowercase(Locale.ROOT)
            n.contains("pes") || n.contains("pro evolution") || n.contains("settings")
        }
        val sizeGb = result.totalBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        return buildString {
            append("Itens examinados: ${result.visited}")
            if (result.truncated) append(" (limite de segurança atingido)")
            append("\nTamanho total estimado: %.2f GiB".format(Locale.US, sizeGb))
            append("\n.EXE: ${result.exe} | .DLL: ${result.dll} | .CPK: ${result.cpk}")
            append("\n\nExecutáveis candidatos:\n")
            append((likely.ifEmpty { result.candidates.take(30) })
                .joinToString("\n").ifBlank { "Nenhum executável encontrado." })
            append("\n\nAmostra de CPK:\n")
            append(result.cpkSamples.take(35).joinToString("\n")
                .ifBlank { "Nenhum CPK encontrado." })
            append("\n\nRelatório de nomes e tamanhos; não valida conteúdo, integridade ou compatibilidade.")
        }
    }

    private fun buildFullReport(): String = buildString {
        appendLine("PES 2021 PORT V0.13.0 — PANPLAY 1.2.7 — COMPATIBILITY AUDIT REPORT")
        appendLine("Generated: ${java.time.Instant.now()}")
        appendLine()
        appendLine("[DEVICE]")
        appendLine(deviceReport())
        appendLine()
        appendLine("[VULKAN]")
        appendLine(vulkanReport)
        appendLine()
        appendLine("[GAME FOLDER]")
        appendLine(folderText.text)
        appendLine(scanReport)
        appendLine()
        appendLine("[SELECTED EXECUTABLE]")
        appendLine(exeReport)
        appendLine()
        appendLine("[RUNTIME STATUS]")
        appendLine(runtimeText.text)
        appendLine("Execution status is reported in the runtime section; a successful preflight alone does not prove a game can run.")
        appendLine()
        appendLine("[GRAPHICS PROFILE]")
        appendLine(profileSpinner.selectedItem?.toString() ?: "Not selected")
    }

    private fun label(text: String, size: Float, color: Int) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        setPadding(0, dp(7), 0, dp(7))
    }

    private fun sectionTitle(text: String) = label(text, 16f, 0xFF7FC5FF.toInt())
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private external fun nativeVulkanReport(): String

    companion object {
        init { System.loadLibrary("pesport_native") }
    }
}
