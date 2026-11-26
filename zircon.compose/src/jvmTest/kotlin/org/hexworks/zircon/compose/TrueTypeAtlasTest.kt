package org.hexworks.zircon.compose

import io.kotest.matchers.shouldBe
import org.hexworks.zircon.api.TrueTypeFontResources
import org.hexworks.zircon.api.builder.data.characterTile
import org.hexworks.zircon.api.builder.data.withStyleSet
import org.hexworks.zircon.api.builder.grid.tileGrid
import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.test.Test

class TrueTypeAtlasTest {

    /**
     * The atlas starts with room for 1024 glyphs. The full block is drawn in code, so its
     * cell is all foreground whatever the font has: it only shows when its slot exists.
     */
    @Test
    fun aGlyphDrawnAfterTheInitialAtlasIsFullStillRenders() {
        val grid = tileGrid {
            size = Size(GRID_WIDTH, 20)
            tileset = TrueTypeFontResources.ibmBios(CELL)
        }
        val fullBlockIndex = 1100
        repeat(fullBlockIndex) { index -> grid.put(FIRST_FILLER + index, index) }
        grid.put('█'.code, fullBlockIndex)

        val image = ImageIO.read(ByteArrayInputStream(renderToPng(grid, ticks = 2)))

        val x = fullBlockIndex % GRID_WIDTH * CELL + CELL / 2
        val y = fullBlockIndex / GRID_WIDTH * CELL + CELL / 2
        (image.getRGB(x, y) and 0xFFFFFF) shouldBe 0xFFDC78
    }

    private fun org.hexworks.zircon.api.grid.TileGrid.put(codePoint: Int, index: Int) = draw(
        characterTile {
            this.codePoint = codePoint
            withStyleSet {
                foregroundColor = Color.create(255, 220, 120)
                backgroundColor = Color.create(20, 30, 50)
            }
        },
        Position(index % GRID_WIDTH, index / GRID_WIDTH),
    )

    private companion object {
        const val GRID_WIDTH = 64
        const val CELL = 16

        // Any run of distinct code points does; whether the font has them does not matter.
        const val FIRST_FILLER = 0x4E00
    }
}
