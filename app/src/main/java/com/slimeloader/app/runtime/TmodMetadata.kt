package com.slimeloader.app.runtime

import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.InputStream

internal data class TmodMetadata(
    val modName: String,
    val modVersion: String,
    val tmodLoaderVersion: String,
    val fileCount: Int,
    val dllCount: Int
)

/**
 * Reads only the public container table of a tModLoader .tmod file.
 * It does not decompress, load, verify, or execute any contained assembly.
 */
internal fun parseTmodMetadata(source: InputStream): TmodMetadata {
    val input = DataInputStream(BufferedInputStream(source))
    fun read7BitEncodedInt(): Int {
        var result = 0
        var shift = 0
        while (shift < 35) {
            val value = input.readUnsignedByte()
            result = result or ((value and 0x7f) shl shift)
            if ((value and 0x80) == 0) return result
            shift += 7
        }
        error("Invalid 7-bit encoded string length")
    }
    fun readTmodString(): String {
        val length = read7BitEncodedInt()
        require(length in 0..4096) { "Invalid or oversized string in .tmod" }
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return String(bytes, Charsets.UTF_8)
    }
    fun skipFully(length: Int) {
        var remaining = length
        while (remaining > 0) {
            val skipped = input.skipBytes(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else {
                if (input.read() < 0) error("Truncated .tmod payload")
                remaining--
            }
        }
    }

    val header = ByteArray(4)
    input.readFully(header)
    require(String(header, Charsets.US_ASCII) == "TMOD") { "Invalid .tmod header" }
    val loaderVersion = readTmodString()
    skipFully(20) // Stored hash; this parser does not verify it.
    skipFully(256) // Mod Browser signature; this parser does not verify it.
    val declaredDataLength = input.readInt().toLong() and 0xffffffffL
    require(declaredDataLength <= 256L * 1024 * 1024) { ".tmod data section is too large" }

    val modName = readTmodString()
    val modVersion = readTmodString()
    require(modName.isNotBlank() && modName.length <= 120) { "Invalid mod name" }
    require(modVersion.isNotBlank() && modVersion.length <= 40) { "Invalid mod version" }

    val count = input.readInt()
    require(count in 0..10000) { "Invalid .tmod file count" }
    var dllCount = 0
    var totalCompressed = 0L
    val compressedLengths = ArrayList<Int>(count)

    repeat(count) {
        val path = readTmodString()
        val unpackedLength = input.readInt()
        val compressedLength = input.readInt()
        require(
            path.isNotBlank() &&
                !path.startsWith("/") &&
                !path.contains('\\') &&
                !path.contains(':') &&
                !path.contains('\u0000') &&
                !path.split('/').any { it.isBlank() || it == ".." || it == "." }
        ) { "Unsafe path in .tmod" }
        require(unpackedLength >= 0 && compressedLength >= 0) { "Invalid entry length in .tmod" }
        require(
            unpackedLength <= 128 * 1024 * 1024 &&
                compressedLength <= 128 * 1024 * 1024
        ) { "A .tmod entry exceeds the size limit" }
        totalCompressed += compressedLength.toLong()
        require(totalCompressed <= 256L * 1024 * 1024) { ".tmod payload exceeds the size limit" }
        if (path.endsWith(".dll", ignoreCase = true)) dllCount++
        compressedLengths += compressedLength
    }

    // The format stores all entry records first, followed by the payloads.
    compressedLengths.forEach(::skipFully)

    return TmodMetadata(
        modName = modName,
        modVersion = modVersion,
        tmodLoaderVersion = loaderVersion,
        fileCount = count,
        dllCount = dllCount
    )
}
