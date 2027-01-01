package com.pes2021.port

/** Structural PE-header inspection only. It does not establish safety or runtime compatibility. */
object PeInspector {
    data class Result(
        val valid: Boolean,
        val message: String,
        val machine: Int? = null,
        val optionalMagic: Int? = null,
        val subsystem: Int? = null
    ) {
        fun toDisplayText(): String {
            if (!valid) return message
            val machineName = when (machine) {
                0x8664 -> "AMD64 / x86-64"
                0x014C -> "Intel 386 / x86 de 32 bits"
                0xAA64 -> "ARM64"
                0x01C4 -> "ARM Thumb-2"
                else -> "Desconhecida (0x${machine?.toString(16)})"
            }
            val format = when (optionalMagic) {
                0x20B -> "PE32+ (normalmente 64 bits)"
                0x10B -> "PE32 (normalmente 32 bits)"
                else -> "Formato opcional desconhecido (0x${optionalMagic?.toString(16)})"
            }
            val subsystemName = when (subsystem) {
                2 -> "Windows GUI"
                3 -> "Windows Console"
                10 -> "EFI application"
                null -> "Não disponível"
                else -> "Outro / desconhecido ($subsystem)"
            }
            val interpretation = when {
                machine == 0x8664 && optionalMagic == 0x20B -> "executável Windows x64."
                machine == 0x014C && optionalMagic == 0x10B -> "executável Windows x86 de 32 bits."
                else -> "combinação identificada; compatibilidade com Wine/Box64 ainda precisa ser testada."
            }
            return "Assinatura MZ: encontrada\nAssinatura PE: encontrada\nArquitetura declarada: $machineName\nFormato: $format\nSubsistema: $subsystemName\nInterpretação: $interpretation\n\nLimite: cabeçalho PE não prova integridade, legitimidade, dependências nem compatibilidade."
        }
    }

    fun inspect(bytes: ByteArray): Result {
        if (bytes.size < 64) return Result(false, "Arquivo muito pequeno para conter um cabeçalho PE válido.")
        if (bytes[0] != 0x4D.toByte() || bytes[1] != 0x5A.toByte()) {
            return Result(false, "Assinatura MZ ausente: não parece ser um executável PE do Windows.")
        }
        fun u16(offset: Int): Int = (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8)
        fun u32(offset: Int): Long = (u16(offset).toLong() or (u16(offset + 2).toLong() shl 16))
        val peOffsetLong = u32(0x3C)
        if (peOffsetLong > Int.MAX_VALUE) return Result(false, "Deslocamento do cabeçalho PE inválido.")
        val pe = peOffsetLong.toInt()
        if (pe < 64 || pe > bytes.size - 26) {
            return Result(false, "Cabeçalho PE fora da área lida ou deslocamento inválido.")
        }
        if (bytes[pe] != 0x50.toByte() || bytes[pe + 1] != 0x45.toByte() ||
            bytes[pe + 2] != 0.toByte() || bytes[pe + 3] != 0.toByte()) {
            return Result(false, "Assinatura PE\u0000\u0000 ausente: arquivo não reconhecido como PE.")
        }
        val machine = u16(pe + 4)
        val optionalMagic = u16(pe + 24)
        val subsystemOffset = when (optionalMagic) {
            0x10B -> pe + 24 + 68
            0x20B -> pe + 24 + 68
            else -> -1
        }
        val subsystem = if (subsystemOffset >= 0 && subsystemOffset + 2 <= bytes.size) u16(subsystemOffset) else null
        return Result(true, "", machine, optionalMagic, subsystem)
    }
}
