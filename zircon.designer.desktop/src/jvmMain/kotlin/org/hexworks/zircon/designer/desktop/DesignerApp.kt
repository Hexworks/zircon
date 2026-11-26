package org.hexworks.zircon.designer.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import org.hexworks.zircon.compose.ComposeResourceLoader
import org.hexworks.zircon.compose.TileGridView
import org.hexworks.zircon.designer.desktop.resources.Res
import org.hexworks.zircon.designer.ui.DesignerScreen
import org.hexworks.zircon.designer.ui.DesignerSession
import org.hexworks.zircon.designer.ui.designerScreen
import org.hexworks.zircon.designer.ui.gridSizeFor
import org.hexworks.zircon.fonts.NerdFonts

/**
 * The designer in a grid that fills the available space. A Zircon grid has a fixed number
 * of cells of a fixed size, so the screen is built again when the window changes size, when
 * the user picks another cell size, and when [rebuildKey] changes (the launcher bumps it
 * after a hot reload). The [session] carries the mockup and the selections from one screen
 * to the next.
 */
@Composable
fun DesignerApp(session: DesignerSession, rebuildKey: Any? = null) {
    // Bumped when the cell size changes; a produceState key, so bumping it rebuilds the screen.
    var generation by remember { mutableIntStateOf(0) }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val widthPx = constraints.maxWidth
        val heightPx = constraints.maxHeight

        val shown by produceState<DesignerScreen?>(null, generation, rebuildKey, widthPx, heightPx) {
            delay(RESIZE_DEBOUNCE_MS) // a window drag reports many sizes; build the last one
            installResources()
            val screen = designerScreen(gridSizeFor(session.tileSize, widthPx, heightPx), session)
            screen.tileSizeProperty.onChange { generation++ }
            value = screen
        }
        shown?.let { screen -> TileGridView(screen.grid) }
    }
}

/**
 * Routes the glyph tables and the Nerd Fonts through core's resource loader, next to
 * Zircon's bundled tilesets. Safe to call again.
 */
fun installResources() {
    ComposeResourceLoader.install()
    NerdFonts.install()
    if (resourcesInstalled) return
    resourcesInstalled = true
    ComposeResourceLoader.addProjectResources { path -> Res.readBytes(path) }
}

private var resourcesInstalled = false
private const val RESIZE_DEBOUNCE_MS = 150L
