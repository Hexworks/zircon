package org.hexworks.zircon.fonts

import androidx.compose.ui.graphics.asComposeCanvas
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.hexworks.zircon.api.NerdFontResources
import org.hexworks.zircon.api.builder.data.characterTile
import org.hexworks.zircon.api.builder.data.withStyleSet
import org.hexworks.zircon.api.builder.grid.tileGrid
import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.compose.ComposeRenderer
import org.hexworks.zircon.compose.ComposeResourceLoader
import org.hexworks.zircon.compose.FrameData
import org.hexworks.zircon.compose.shader.TileShader
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Surface
import kotlin.test.Test

/**
 * The Material Design icons sit above `U+FFFF`, where a glyph is a surrogate pair in a
 * string. A tile holds the code point itself, and the renderer has to draw that.
 */
class GlyphsAboveTheBasicPlaneTest {

    @Test
    fun aMaterialDesignIconDrawsInk() {
        inkOf(MATERIAL_DESIGN_ACCOUNT) shouldBeGreaterThan 0
    }

    @Test
    fun twoMaterialDesignIconsDrawDifferently() {
        (pixelsOf(MATERIAL_DESIGN_ACCOUNT).contentEquals(pixelsOf(MATERIAL_DESIGN_ALARM))) shouldBe false
    }

    private fun inkOf(codePoint: Int): Int = pixelsOf(codePoint).count { it != BACKGROUND_ARGB }

    private fun pixelsOf(codePoint: Int): IntArray {
        ComposeResourceLoader.install()
        NerdFonts.install()
        val grid = tileGrid {
            size = Size(1, 1)
            tileset = NerdFontResources.all(HEIGHT).first()
        }
        grid.draw(
            characterTile {
                this.codePoint = codePoint
                withStyleSet {
                    foregroundColor = Color.create(255, 255, 255)
                    backgroundColor = Color.create(0, 0, 0)
                }
            },
            Position(0, 0),
        )
        val renderer = ComposeRenderer(grid)
        val frame = FrameData(1, 1)
        val shader = TileShader(grid.tileset.width, grid.tileset.height)
        try {
            runBlocking {
                renderer.registry.loadTilesetFrom(grid.tileset)
                renderer.registry.loadPending()
                repeat(2) {
                    renderer.render(frame)
                    renderer.registry.loadPending()
                }
            }
            val surface = Surface.makeRasterN32Premul(grid.widthInPixels, grid.heightInPixels)
            shader.draw(surface.canvas.asComposeCanvas(), frame, renderer.registry.atlases())
            val bitmap = Bitmap.makeFromImage(surface.makeImageSnapshot())
            return IntArray(bitmap.width * bitmap.height) { bitmap.getColor(it % bitmap.width, it / bitmap.width) }
        } finally {
            shader.close()
            renderer.close()
        }
    }

    private companion object {
        const val HEIGHT = 24
        const val MATERIAL_DESIGN_ACCOUNT = 0xF0004
        const val MATERIAL_DESIGN_ALARM = 0xF0020
        const val BACKGROUND_ARGB = 0xFF000000.toInt()
    }
}
