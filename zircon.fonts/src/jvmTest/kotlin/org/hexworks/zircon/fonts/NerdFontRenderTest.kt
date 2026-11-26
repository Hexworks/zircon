package org.hexworks.zircon.fonts

import androidx.compose.ui.graphics.asComposeCanvas
import io.kotest.matchers.collections.shouldBeEmpty
import kotlinx.coroutines.runBlocking
import org.hexworks.zircon.api.ComponentThemes
import org.hexworks.zircon.api.NerdFontResources
import org.hexworks.zircon.api.Palettes
import org.hexworks.zircon.api.builder.grid.tileGrid
import org.hexworks.zircon.api.component.theme.ThemeMode
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.extensions.toScreen
import org.hexworks.zircon.api.resource.TilesetResource
import org.hexworks.zircon.compose.ComposeRenderer
import org.hexworks.zircon.compose.ComposeResourceLoader
import org.hexworks.zircon.compose.FrameData
import org.hexworks.zircon.compose.shader.TileShader
import org.hexworks.zircon.compose.tileset.PlaceholderTileset
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import java.io.File
import kotlin.test.Test

class NerdFontRenderTest {

    /**
     * Every bundled font loads (no placeholder) and draws the neobrutalism theme. The
     * rendering of each lands in `build/nerd_fonts/` for inspection.
     */
    @Test
    fun everyNerdFontLoadsAndDrawsTheNeobrutalismTheme() {
        ComposeResourceLoader.install()
        NerdFonts.install()
        val failed = NerdFontResources.all(HEIGHT).filterNot { render(it) }

        failed.shouldBeEmpty()
    }

    private fun render(font: TilesetResource): Boolean {
        val grid = tileGrid {
            size = Size(40, 16)
            tileset = font
        }
        val screen = grid.toScreen()
        val theme = ComponentThemes.neobrutalism()
        val components = theme.componentFactory
        val content = components.vBox { preferredSize = Size(38, 16) }
        screen.addComponent(content)
        content.addComponent(components.label { +"$font" })
        content.addComponent(components.label { +"Icons: \uF00C \uF096 \uF046 \uE0B0 \uF071 \uF05A \uE795" })
        content.addComponent(components.button { +"Save" })
        content.addComponent(components.checkBox { +"Unchecked" })
        content.addComponent(components.checkBox { +"Checked" }.apply { isSelected = true })
        screen.componentTheme = theme
        screen.componentPalette = Palettes.neobrutalism(ThemeMode.LIGHT)
        screen.display()

        val renderer = ComposeRenderer(grid)
        val frame = FrameData(grid.size.width, grid.size.height)
        val shader = TileShader(grid.tileset.width, grid.tileset.height)
        try {
            val tileset = runBlocking {
                val tileset = renderer.registry.loadTilesetFrom(grid.tileset)
                renderer.registry.loadPending()
                renderer.render(frame)
                renderer.registry.loadPending()
                renderer.render(frame)
                tileset
            }
            val surface = Surface.makeRasterN32Premul(grid.widthInPixels, grid.heightInPixels)
            shader.draw(surface.canvas.asComposeCanvas(), frame, renderer.registry.atlases())
            val png = checkNotNull(surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)).bytes
            File("build/nerd_fonts").apply { mkdirs() }.resolve("${font.path.substringAfterLast('/')}.png").writeBytes(png)
            return tileset !is PlaceholderTileset
        } finally {
            shader.close()
            renderer.close()
        }
    }

    private companion object {
        const val HEIGHT = 16
    }
}
