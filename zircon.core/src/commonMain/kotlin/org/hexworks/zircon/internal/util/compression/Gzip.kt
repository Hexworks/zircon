package org.hexworks.zircon.internal.util.compression

import org.hexworks.zircon.internal.util.io.ByteReader
import org.hexworks.zircon.internal.util.io.ByteWriter

/**
 * gzip (RFC 1952) container around [Inflate]. The trailer's CRC is not verified; the
 * stored uncompressed size is used to pre-size the output and to sanity-check it.
 *
 * [compress] writes a valid stream without compressing: the data goes into stored deflate
 * blocks. Zircon only writes small files (a REXPaint image is ten bytes per cell), and a
 * deflate encoder is a lot of code for that.
 */
internal object Gzip {

    fun isGzip(data: ByteArray): Boolean =
        data.size >= 2 && data[0] == 0x1f.toByte() && data[1] == 0x8b.toByte()

    fun decompress(data: ByteArray): ByteArray {
        val reader = ByteReader(data)
        check(reader.readUByte() == 0x1f && reader.readUByte() == 0x8b) { "Not a gzip stream" }
        check(reader.readUByte() == 8) { "Unsupported gzip compression method" }
        val flags = reader.readUByte()
        reader.skip(6) // mtime, xfl, os
        if (flags and FEXTRA != 0) reader.skip(reader.readUShortLE())
        if (flags and FNAME != 0) reader.readCString()
        if (flags and FCOMMENT != 0) reader.readCString()
        if (flags and FHCRC != 0) reader.skip(2)

        val trailer = ByteReader(data, data.size - 8)
        trailer.skip(4) // crc32
        val size = trailer.readIntLE()
        val result = Inflate.inflate(data, reader.position, sizeHint = size)
        check(size < 0 || result.size == size) { "gzip size mismatch: expected $size, got ${result.size}" }
        return result
    }

    fun compress(data: ByteArray): ByteArray {
        val blocks = maxOf(1, (data.size + MAX_STORED_BLOCK - 1) / MAX_STORED_BLOCK)
        val out = ByteWriter(HEADER.size + data.size + blocks * STORED_BLOCK_HEADER + TRAILER_SIZE)
        out.writeBytes(HEADER)
        var offset = 0
        for (block in 0 until blocks) {
            val length = minOf(MAX_STORED_BLOCK, data.size - offset)
            out.writeUByte(if (block == blocks - 1) FINAL_STORED_BLOCK else STORED_BLOCK)
            out.writeUShortLE(length)
            out.writeUShortLE(length.inv() and 0xFFFF)
            out.writeBytes(data, offset, length)
            offset += length
        }
        out.writeIntLE(crc32(data))
        out.writeIntLE(data.size)
        return out.toByteArray()
    }

    private fun crc32(data: ByteArray): Int {
        var crc = -1
        for (byte in data) {
            crc = CRC_TABLE[(crc xor byte.toInt()) and 0xFF] xor (crc ushr 8)
        }
        return crc.inv()
    }

    private val CRC_TABLE = IntArray(256) { index ->
        var value = index
        repeat(8) {
            value = if (value and 1 != 0) CRC_POLYNOMIAL xor (value ushr 1) else value ushr 1
        }
        value
    }

    // Magic, deflate, no flags, no mtime, no extra flags, unknown OS.
    private val HEADER = byteArrayOf(0x1f, 0x8b.toByte(), 8, 0, 0, 0, 0, 0, 0, 0xff.toByte())
    private const val TRAILER_SIZE = 8
    private const val STORED_BLOCK = 0
    private const val FINAL_STORED_BLOCK = 1
    private const val STORED_BLOCK_HEADER = 5
    private const val MAX_STORED_BLOCK = 0xFFFF
    private const val CRC_POLYNOMIAL = 0xEDB88320.toInt()

    private const val FHCRC = 0x02
    private const val FEXTRA = 0x04
    private const val FNAME = 0x08
    private const val FCOMMENT = 0x10
}
