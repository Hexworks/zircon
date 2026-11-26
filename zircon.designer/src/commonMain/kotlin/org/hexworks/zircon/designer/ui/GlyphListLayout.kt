package org.hexworks.zircon.designer.ui

import org.hexworks.zircon.designer.glyph.Glyph
import org.hexworks.zircon.designer.glyph.GlyphCategory

/** One row of the glyph list in the sidebar. */
sealed interface GlyphListRow {

    /** The header of a category; a click on it collapses or expands the category. */
    data class Header(val category: String, val glyphCount: Int, val isCollapsed: Boolean) : GlyphListRow

    /** Glyphs of the category above, one per [GlyphListLayout.CELLS_PER_GLYPH] cells. */
    data class Glyphs(val glyphs: List<Glyph>) : GlyphListRow
}

/**
 * Lays [categories] out as the rows of the glyph list, [width] cells wide: a header per
 * category, then its glyphs as an icon grid unless the category is in [collapsed].
 */
class GlyphListLayout(categories: List<GlyphCategory>, collapsed: Set<String>, width: Int) {

    private val glyphsPerRow = maxOf(1, width / CELLS_PER_GLYPH)

    val rows: List<GlyphListRow> = categories.flatMap { category ->
        val isCollapsed = category.name in collapsed
        val header = GlyphListRow.Header(category.name, category.glyphs.size, isCollapsed)
        if (isCollapsed) listOf(header) else listOf(header) + category.glyphs.chunked(glyphsPerRow).map { GlyphListRow.Glyphs(it) }
    }

    /** The glyph drawn at column [x] of row [row], or `null` for a gap, a header or nothing. */
    fun glyphAt(x: Int, row: Int): Glyph? {
        val glyphs = (rows.getOrNull(row) as? GlyphListRow.Glyphs)?.glyphs ?: return null
        return if (x >= 0 && x % CELLS_PER_GLYPH == 0) glyphs.getOrNull(x / CELLS_PER_GLYPH) else null
    }

    /** The category whose header is row [row], or `null` when that row is not a header. */
    fun headerAt(row: Int): String? = (rows.getOrNull(row) as? GlyphListRow.Header)?.category

    companion object {
        /** A glyph and the gap after it. */
        const val CELLS_PER_GLYPH: Int = 2
    }
}
