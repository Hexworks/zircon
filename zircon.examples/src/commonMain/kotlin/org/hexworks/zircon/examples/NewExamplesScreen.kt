package org.hexworks.zircon.examples

import org.hexworks.cobalt.databinding.api.property.Property
import org.hexworks.cobalt.databinding.api.value.ObservableValue
import org.hexworks.zircon.api.component.theme.ComponentPalette
import org.hexworks.zircon.api.component.theme.ComponentTheme
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.fragment.MatrixTabBar
import org.hexworks.zircon.api.grid.TileGrid
import org.hexworks.zircon.api.resource.TilesetResource

/**
 * A built examples screen. A launcher needs three things: the [grid] to render, [onFrame]
 * to call before every frame, and [tileSizeProperty] to know when the grid has to be
 * rebuilt. Everything else is a test hook, see [ExamplesTestApi].
 */
class NewExamplesScreen(
    val grid: TileGrid,
    /**
     * The cell size the user picked. Changing it is the one selection that cannot be
     * applied to a running grid: the number of cells that fit the window changes with it, so
     * the launcher builds a new screen (passing this one as `previous` to keep the rest of
     * the selection). Tileset and palette changes within the same cell size are applied in
     * place.
     */
    val tileSizeProperty: ObservableValue<Size>,
    /**
     * Called by the renderer right before every frame, on the thread that renders. Zircon
     * has no loop of its own: the host (Compose's frame clock, the terminal's tick) drives
     * the frames and this is the app's hook into that loop. Here it counts the frame for
     * the fps display and forwards to the shown example's [ExampleView.onFrame], where
     * per-frame logic (game ticks, benchmarks) lives.
     */
    val onFrame: () -> Unit,
    /** The tileset the grid and its components draw with; carried over to a rebuilt screen. */
    internal val tilesetProperty: Property<TilesetResource>,
    /** The palette in effect, the screen's own; setting it is picking that palette. */
    internal val paletteProperty: Property<ComponentPalette>,
    /** What the palette selector shows: `System` or a bundled palette; carried over to a rebuilt screen. */
    internal val paletteChoiceProperty: Property<PaletteChoice>,
    /** The component theme (shape); carried over to a rebuilt screen. */
    internal val themeProperty: Property<ComponentTheme>,
    /** The groups the app shows (with `isTerminal`, only those with a text-only example). */
    @ExamplesTestApi val packages: List<ExampleGroup>,
    /** Groups across the top, the selected group's examples down the left. */
    @ExamplesTestApi val tabBar: MatrixTabBar,
    /** Examples whose build threw, as "group / example" to the error; the app shows the message instead. */
    @ExamplesTestApi val buildFailures: List<Pair<String, Throwable>>,
    /** Errors Zircon contained while running, as source to the error; the latest shows in the footer. */
    @ExamplesTestApi val runtimeErrors: List<Pair<String, Throwable>>,
)

/**
 * Builds the examples app into a grid of [size]: tile size, tileset, palette and component
 * theme selectors on top (only palette and theme in a terminal), then a matrix tab bar with the groups as horizontal
 * tabs and the selected group's examples as vertical tabs, an fps counter in the corner
 * and the latest contained error in the bottom row. Examples are built the first time
 * they are shown.
 *
 * Picking a palette or a tileset of the same cell size applies at once. The palette
 * selector's `System` entry follows the host (`Screen.followSystemPalette`): the terminal's
 * own colors, or on the desktop the light / dark member of the family picked last; in a
 * terminal the app starts on it. Picking another
 * cell size only updates [ExamplesScreen.tileSizeProperty]; the launcher then builds a
 * new screen with the previous one as [previous], which starts from the previous one's
 * tile size, tileset, palette and selected example. With [isTerminal] the examples that
 * need graphical tiles and the tileset selectors are left out. [startAt] names the
 * example to show first; it wins over [previous].
 */
@OptIn(ExamplesTestApi::class)
suspend fun newExamplesScreen(
    size: Size,
    isTerminal: Boolean = false,
    previous: ExamplesScreen? = null,
    startAt: String? = null,
): ExamplesScreen {
    require(size.width >= MIN_SIZE.width && size.height >= MIN_SIZE.height) {
        "The examples need at least ${MIN_SIZE.width}x${MIN_SIZE.height} cells, got ${size.width}x${size.height}"
    }

    TODO()
}
