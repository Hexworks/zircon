package org.hexworks.zircon.internal.util.io

/**
 * Sequential little-endian writer into a [ByteArray] that grows as needed; the
 * counterpart of [ByteReader].
 */
internal class ByteWriter(initialCapacity: Int = 64) {

    private var bytes = ByteArray(maxOf(initialCapacity, 1))
    private var size = 0

    fun writeUByte(value: Int) {
        ensure(1)
        bytes[size++] = value.toByte()
    }

    fun writeUShortLE(value: Int) {
        writeUByte(value and 0xFF)
        writeUByte((value ushr 8) and 0xFF)
    }

    fun writeIntLE(value: Int) {
        writeUShortLE(value and 0xFFFF)
        writeUShortLE(value ushr 16)
    }

    fun writeBytes(source: ByteArray, offset: Int = 0, length: Int = source.size) {
        ensure(length)
        source.copyInto(bytes, destinationOffset = size, startIndex = offset, endIndex = offset + length)
        size += length
    }

    fun toByteArray(): ByteArray = bytes.copyOf(size)

    private fun ensure(extra: Int) {
        if (size + extra > bytes.size) {
            bytes = bytes.copyOf(maxOf(bytes.size * 2, size + extra))
        }
    }
}
