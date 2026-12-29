package com.slimeloader.app.runtime

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TmodMetadataParserTest {
    @Test
    fun parsesMetadataAndEntryTableBeforePayloads() {
        val result = parseTmodMetadata(ByteArrayInputStream(validTmod()))

        assertEquals("ExampleMod", result.modName)
        assertEquals("1.2.3", result.modVersion)
        assertEquals("2026.10", result.tmodLoaderVersion)
        assertEquals(2, result.fileCount)
        assertEquals(1, result.dllCount)
    }

    @Test
    fun rejectsInvalidHeader() {
        assertThrows(IllegalArgumentException::class.java) {
            parseTmodMetadata(ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)))
        }
    }

    @Test
    fun rejectsUnsafeEntryPath() {
        assertThrows(IllegalArgumentException::class.java) {
            parseTmodMetadata(ByteArrayInputStream(validTmod("../escape.dll")))
        }
    }

    private fun validTmod(firstPath: String = "assemblies/ExampleMod.dll"): ByteArray {
        val bytes = ByteArrayOutputStream()
        val out = DataOutputStream(bytes)
        out.writeBytes("TMOD")
        writeString(out, "2026.10")
        out.write(ByteArray(20))
        out.write(ByteArray(256))
        out.writeInt(1024) // Declared data section size; bounded by the parser.
        writeString(out, "ExampleMod")
        writeString(out, "1.2.3")
        out.writeInt(2)

        // Entry table: both records precede either payload.
        writeString(out, firstPath)
        out.writeInt(3)
        out.writeInt(3)
        writeString(out, "content/icon.png")
        out.writeInt(2)
        out.writeInt(2)

        // Payload blocks in the same order as the entry table.
        out.write(byteArrayOf(1, 2, 3))
        out.write(byteArrayOf(4, 5))
        out.flush()
        return bytes.toByteArray()
    }

    private fun writeString(out: DataOutputStream, value: String) {
        val encoded = value.toByteArray(Charsets.UTF_8)
        var remaining = encoded.size
        while (remaining >= 0x80) {
            out.writeByte((remaining and 0x7f) or 0x80)
            remaining = remaining ushr 7
        }
        out.writeByte(remaining)
        out.write(encoded)
    }
}
