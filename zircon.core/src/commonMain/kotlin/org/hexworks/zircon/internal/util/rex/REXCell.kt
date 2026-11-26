package org.hexworks.zircon.internal.util.rex

import org.hexworks.zircon.api.color.Color

/**
 * Represents one cell of a REX Paint [REXLayer].
 */
public data class REXCell(
    /** The Unicode code point of the cell's glyph. */
    val codePoint: Int,
    val foregroundColor: Color,
    val backgroundColor: Color
)
