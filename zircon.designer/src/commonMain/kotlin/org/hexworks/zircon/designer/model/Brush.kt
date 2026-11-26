package org.hexworks.zircon.designer.model

import org.hexworks.zircon.api.color.Color

/**
 * What a click on the canvas paints: a glyph and two colors, each of which can be switched
 * off. With the glyph off the brush recolors what is there; with the colors off it swaps
 * the glyph and keeps the colors.
 */
data class Brush(
    val codePoint: Int = DEFAULT_GLYPH,
    val foreground: Color = DEFAULT_FOREGROUND,
    val background: Color = DEFAULT_BACKGROUND,
    val appliesGlyph: Boolean = true,
    val appliesForeground: Boolean = true,
    val appliesBackground: Boolean = true,
) {

    /**
     * The cell that results from painting over [existing]. The parts this brush does not
     * apply are kept; on an empty cell they come from [BLANK]. A brush that applies nothing
     * leaves the cell as it is.
     */
    fun paint(existing: Cell?): Cell? {
        if (!appliesGlyph && !appliesForeground && !appliesBackground) return existing
        val base = existing ?: BLANK
        return Cell(
            codePoint = if (appliesGlyph) codePoint else base.codePoint,
            foreground = if (appliesForeground) foreground else base.foreground,
            background = if (appliesBackground) background else base.background,
        )
    }

    /** This brush with the glyph and colors of [cell], keeping what it applies. */
    fun pickedFrom(cell: Cell): Brush =
        copy(codePoint = cell.codePoint, foreground = cell.foreground, background = cell.background)

    /** This brush with foreground and background swapped. */
    fun withSwappedColors(): Brush = copy(foreground = background, background = foreground)

    companion object {
        const val DEFAULT_GLYPH: Int = '#'.code
        val DEFAULT_FOREGROUND: Color = Color.create(255, 255, 255)
        val DEFAULT_BACKGROUND: Color = Color.create(0, 0, 0)

        /** What an empty cell counts as for the parts a brush does not apply. */
        val BLANK: Cell = Cell(codePoint = ' '.code, foreground = DEFAULT_FOREGROUND, background = DEFAULT_BACKGROUND)
    }
}
