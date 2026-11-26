package org.hexworks.zircon.designer.glyph

/** A glyph the palette offers: its Unicode [codePoint] and the [name] it is searched by. */
data class Glyph(val codePoint: Int, val name: String) {

    /** The code point the way Unicode writes it: `U+E0B0`. */
    val label: String get() = "U+" + codePoint.toString(HEX).uppercase().padStart(4, '0')

    private companion object {
        const val HEX = 16
    }
}

/** A named group of glyphs: an icon set of the Nerd Fonts or a part of Code Page 437. */
data class GlyphCategory(val name: String, val glyphs: List<Glyph>)

/**
 * The glyphs the palette lists for a font, by category.
 */
class GlyphCatalog(val categories: List<GlyphCategory>) {

    private val byCodePoint: Map<Int, Glyph> by lazy {
        // The first category that has a code point names it; later ones are aliases.
        categories.flatMap { it.glyphs }.asReversed().associateBy { it.codePoint }
    }

    /** The glyph with [codePoint], or `null` when the catalog has no name for it. */
    fun find(codePoint: Int): Glyph? = byCodePoint[codePoint]

    /**
     * The categories narrowed to the glyphs that match [query]; categories without a match
     * are left out. A glyph matches when its name contains every word of the query, in any
     * order and case, or when the query is its code point (`e0b0`, `U+E0B0`). A blank query
     * matches everything.
     */
    fun search(query: String): List<GlyphCategory> {
        val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return categories
        val codePoint = words.singleOrNull()?.removePrefix("u+")?.toIntOrNull(HEX)
        return categories.mapNotNull { category ->
            val matching = category.glyphs.filter { glyph ->
                glyph.codePoint == codePoint || words.all { glyph.name.contains(it) }
            }
            if (matching.isEmpty()) null else GlyphCategory(category.name, matching)
        }
    }

    /** This catalog followed by the categories of [other]. */
    operator fun plus(other: GlyphCatalog): GlyphCatalog = GlyphCatalog(categories + other.categories)

    companion object {
        private const val HEX = 16
        private const val COLUMNS = 3

        /**
         * Reads a glyph table: one glyph per line as `category<TAB>name<TAB>code point in hex`.
         * Categories keep the order they first appear in; blank lines are skipped.
         */
        fun parse(table: String): GlyphCatalog {
            val glyphs = LinkedHashMap<String, MutableList<Glyph>>()
            table.lineSequence().filter { it.isNotBlank() }.forEach { line ->
                val columns = line.split('\t')
                require(columns.size == COLUMNS) { "Expected category, name and code point, got: $line" }
                val (category, name, hex) = columns
                val codePoint = requireNotNull(hex.trim().toIntOrNull(HEX)) { "Not a hexadecimal code point: $line" }
                glyphs.getOrPut(category) { ArrayList() } += Glyph(codePoint, name)
            }
            return GlyphCatalog(glyphs.map { (name, list) -> GlyphCategory(name, list) })
        }
    }
}
