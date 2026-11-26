package org.hexworks.zircon.designer.glyph

import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.resource.Resource
import org.hexworks.zircon.api.resource.ResourceType
import org.hexworks.zircon.api.resource.TilesetResource
import org.hexworks.zircon.api.resource.loadBytes
import org.hexworks.zircon.internal.resource.BuiltInCP437TilesetResource.entries as CP437_TILESETS
import org.hexworks.zircon.internal.resource.BuiltInNerdFontResource.entries as NERD_FONTS
import org.hexworks.zircon.internal.resource.BuiltInTrueTypeFontResource.entries as TTF_FONTS

/**
 * The kinds of font a mockup can be drawn with. Picking one narrows the cell sizes and the
 * fonts to that kind and decides which glyphs the palette lists. The same three kinds as in
 * the examples app, copied because the designer will move to its own repository.
 */
enum class FontType(val label: String) {
    CP437("CP437"),
    RETRO("Retro Fonts"),
    NERD("Nerd Fonts");

    /**
     * The bundled fonts of this kind with cells of [size]. Kept per size: a font resource
     * is created per call and compares by identity, and the selectors look the selected one
     * up in their value lists, also after a rebuild.
     */
    fun tilesetsFor(size: Size): List<TilesetResource> = bySize.getOrPut(size) {
        when (this) {
            CP437 -> CP437_TILESETS.filter { it.size == size }
            RETRO -> TTF_FONTS.map { it.toTilesetResource(size.height) }.filter { it.width == size.width }
            NERD -> NERD_FONTS.map { it.toTilesetResource(size.height) }.filter { it.width == size.width }
        }
    }

    private val bySize = HashMap<Size, List<TilesetResource>>()

    /** The cell sizes with at least one font of this kind, smallest first. */
    val tileSizes: List<Size> by lazy { CANDIDATE_SIZES.filter { tilesetsFor(it).isNotEmpty() } }

    /** The size of this kind closest to [size]: the same height first, then the same width. */
    fun nearestSize(size: Size): Size =
        tileSizes.minBy { kotlin.math.abs(it.height - size.height) * HEIGHT_WEIGHT + kotlin.math.abs(it.width - size.width) }

    /**
     * Loads the glyphs the palette lists for this kind. The Code Page 437 sheets and the
     * retro fonts have the 253 visible glyphs of that code page; a Nerd Font has its icon
     * sets and, for boxes and shades, the same 253.
     */
    suspend fun loadCatalog(): GlyphCatalog {
        val cp437 = loadGlyphTable("cp437_glyphs.tsv")
        return when (this) {
            CP437, RETRO -> cp437
            NERD -> cp437 + loadGlyphTable("nerd_glyphs.tsv")
        }
    }

    private companion object {
        const val HEIGHT_WEIGHT = 1000
        const val MAX_TILE_HEIGHT = 24

        // The CP437 sheets' sizes and, for the fonts (which render at any height), the 1:2
        // terminal shapes and the 2:1 shapes of the wide fonts.
        val CANDIDATE_SIZES: List<Size> = (
            CP437_TILESETS.map { it.size } +
                listOf(Size(6, 12), Size(8, 16), Size(10, 20), Size(12, 24)) +
                listOf(Size(16, 8), Size(24, 12))
            )
            .filter { it.height <= MAX_TILE_HEIGHT }
            .distinct()
            .sortedWith(compareBy({ it.height }, { it.width }))

        suspend fun loadGlyphTable(name: String): GlyphCatalog =
            GlyphCatalog.parse(Resource.create("/glyphs/$name", ResourceType.PROJECT).loadBytes().decodeToString())
    }
}
