package org.hexworks.zircon.designer.ui

import org.hexworks.cobalt.databinding.api.extension.toProperty
import org.hexworks.cobalt.databinding.api.value.ObservableValue
import org.hexworks.zircon.api.ComponentThemes
import org.hexworks.zircon.api.Palettes
import org.hexworks.zircon.api.builder.grid.tileGrid
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.extensions.toScreen
import org.hexworks.zircon.api.grid.TileGrid

/**
 * A built designer screen. A launcher needs two things: the [grid] to render and
 * [tileSizeProperty] to know when the grid has to be rebuilt.
 */
class DesignerScreen(
    val grid: TileGrid,
    /**
     * The cell size the user picked. A grid has a fixed number of cells, so another cell size
     * needs a new screen: the launcher calls [designerScreen] again with the same session.
     */
    val tileSizeProperty: ObservableValue<Size>,
)

/**
 * The grid size that fills [widthPx] x [heightPx] with cells of [tileSize], at least
 * [MIN_SIZE].
 */
fun gridSizeFor(tileSize: Size, widthPx: Int, heightPx: Int): Size = Size(
    maxOf(widthPx / tileSize.width, MIN_SIZE.width),
    maxOf(heightPx / tileSize.height, MIN_SIZE.height),
)

/**
 * Builds the designer into a grid of [size] around [session]: a toolbar on top, the glyph
 * list on the left, the canvas in the middle, the brush and its colors on the right and a
 * status line at the bottom. Everything is a Zircon component; the whole screen, the mockup
 * included, is drawn with the font picked in the sidebar.
 */
suspend fun designerScreen(size: Size, session: DesignerSession): DesignerScreen {
    require(size.width >= MIN_SIZE.width && size.height >= MIN_SIZE.height) {
        "The designer needs at least ${MIN_SIZE.width}x${MIN_SIZE.height} cells, got ${size.width}x${size.height}"
    }
    session.loadCatalogs()

    // The session's font is kept when it still fits its font type and cell size.
    if (session.tileSize !in session.fontType.tileSizes) session.tileSize = session.fontType.nearestSize(session.tileSize)
    val fonts = session.fontType.tilesetsFor(session.tileSize)
    val font = session.tileset?.takeIf { it in fonts } ?: fonts.firstOrNull { it.title.startsWith(PREFERRED_FONT) } ?: fonts.first()
    session.tileset = font

    val grid = tileGrid {
        this.size = size
        tileset = font
    }
    val screen = grid.toScreen()
    screen.componentPalette = Palettes.catppuccin()
    screen.componentTheme = ComponentThemes.default()

    val tileSizeProperty = session.tileSize.toProperty()
    DesignerUi(screen, session, tileSizeProperty).build()
    screen.display()
    return DesignerScreen(grid, tileSizeProperty)
}

/** The smallest grid the designer lays out in. */
val MIN_SIZE: Size = Size(100, 32)

private const val PREFERRED_FONT = "JetBrainsMono"
