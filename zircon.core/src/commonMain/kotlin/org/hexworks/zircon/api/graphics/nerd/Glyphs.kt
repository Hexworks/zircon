package org.hexworks.zircon.api.graphics.nerd

/**
 * Turns a Unicode code point into the string that renders it. Nerd Font glyphs above
 * U+FFFF need a surrogate pair, which a single [Char] cannot hold.
 */
public fun codePointToString(codePoint: Int): String {
    require(codePoint in 0..0x10FFFF) { "Invalid code point: $codePoint" }
    if (codePoint < 0x10000) return codePoint.toChar().toString()
    val offset = codePoint - 0x10000
    val high = (0xD800 + (offset shr 10)).toChar()
    val low = (0xDC00 + (offset and 0x3FF)).toChar()
    return "$high$low"
}

/**
 * The Unicode code points of this string, in order: a surrogate pair counts as the one
 * code point it encodes, an unpaired surrogate as itself.
 */
public fun String.toCodePoints(): IntArray {
    val result = IntArray(length)
    var count = 0
    var index = 0
    while (index < length) {
        val high = this[index]
        val low = if (index + 1 < length) this[index + 1] else null
        if (high.isHighSurrogate() && low != null && low.isLowSurrogate()) {
            result[count++] = 0x10000 + ((high.code - 0xD800) shl 10) + (low.code - 0xDC00)
            index += 2
        } else {
            result[count++] = high.code
            index++
        }
    }
    return result.copyOf(count)
}
