package com.pes2021.port

import org.junit.Assert.*
import org.junit.Test

class PeInspectorTest {
    private fun sample(machine: Int = 0x8664, magic: Int = 0x20B): ByteArray {
        val b = ByteArray(512)
        b[0] = 0x4D; b[1] = 0x5A
        b[0x3C] = 0x80.toByte()
        b[0x80] = 0x50; b[0x81] = 0x45
        b[0x82] = 0; b[0x83] = 0
        b[0x84] = (machine and 0xFF).toByte()
        b[0x85] = ((machine shr 8) and 0xFF).toByte()
        b[0x98] = (magic and 0xFF).toByte()
        b[0x99] = ((magic shr 8) and 0xFF).toByte()
        b[0xD4] = 2; b[0xD5] = 0
        return b
    }

    @Test fun recognizesX64Pe32Plus() {
        val result = PeInspector.inspect(sample())
        assertTrue(result.valid)
        assertEquals(0x8664, result.machine)
        assertEquals(0x20B, result.optionalMagic)
        assertTrue(result.toDisplayText().contains("x86-64"))
    }

    @Test fun recognizesX86Pe32() {
        val result = PeInspector.inspect(sample(0x014C, 0x10B))
        assertTrue(result.valid)
        assertTrue(result.toDisplayText().contains("x86 de 32 bits"))
    }

    @Test fun rejectsMissingMz() {
        assertFalse(PeInspector.inspect(ByteArray(128)).valid)
    }

    @Test fun rejectsOutOfRangePeOffset() {
        val b = sample()
        b[0x3C] = 0x7F
        b[0x3D] = 0x7F
        b[0x3E] = 0x7F
        b[0x3F] = 0x7F
        assertFalse(PeInspector.inspect(b).valid)
    }

    @Test fun rejectsBadPeSignature() {
        val b = sample()
        b[0x80] = 0
        assertFalse(PeInspector.inspect(b).valid)
    }
}
