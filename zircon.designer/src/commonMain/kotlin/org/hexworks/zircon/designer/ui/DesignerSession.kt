package org.hexworks.zircon.designer.ui

import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.resource.TilesetResource
import org.hexworks.zircon.designer.glyph.FontType
import org.hexworks.zircon.designer.glyph.GlyphCatalog
import org.hexworks.zircon.designer.io.MockupStorage
import org.hexworks.zircon.designer.model.Brush
import org.hexworks.zircon.designer.model.MockupEditor

/**
 * Everything the designer remembers while it runs. The screen is rebuilt whenever the window
 * or the cell size changes (a Zircon grid has a fixed number of cells); the session is what
 * the new screen is built around, so the mockup, the brush and the selections survive.
 */
class DesignerSession(val storage: MockupStorage) {

    val editor: MockupEditor = MockupEditor()
    var brush: Brush = Brush()

    var fontType: FontType = FontType.NERD
    var tileSize: Size = DEFAULT_TILE_SIZE

    /** The font the mockup is drawn with; `null` until the first screen picked one. */
    var tileset: TilesetResource? = null

    /** The file the mockup was opened from or last saved to. */
    var path: String? = null

    var search: String = ""
    val collapsedCategories: MutableSet<String> = HashSet()
    var glyphScroll: Int = 0
    var canvasScroll: Position = Position.ZERO

    private val catalogs = HashMap<FontType, GlyphCatalog>()

    /** The glyphs listed for [fontType]; [loadCatalogs] must have run. */
    fun catalogFor(fontType: FontType): GlyphCatalog = catalogs[fontType] ?: error("The glyph catalogs are not loaded")

    /** Loads the glyph tables of every font type, once. */
    suspend fun loadCatalogs() {
        if (catalogs.isNotEmpty()) return
        FontType.entries.forEach { catalogs[it] = it.loadCatalog() }
    }

    private companion object {
        val DEFAULT_TILE_SIZE = Size(10, 20)
    }
}
