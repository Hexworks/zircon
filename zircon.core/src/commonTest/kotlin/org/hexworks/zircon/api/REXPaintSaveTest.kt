package org.hexworks.zircon.api

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.hexworks.zircon.api.builder.data.characterTile
import org.hexworks.zircon.api.builder.data.withStyleSet
import org.hexworks.zircon.api.builder.graphics.layer
import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.data.CharacterTile
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.graphics.Layer
import org.hexworks.zircon.internal.util.compression.Gzip
import kotlin.test.Test

class REXPaintSaveTest {

    private val tileset = CP437TilesetResources.rexPaint16x16()
    private val red = Color.create(200, 10, 20)
    private val blue = Color.create(1, 2, 250)

    @Test
    fun aSavedLayerLoadsBackWithItsGlyphsAndColors() {
        val layer = emptyLayer(Size(3, 2))
        layer.draw(tile('A'.code, red, blue), Position(0, 0))
        layer.draw(tile('═'.code, blue, red), Position(2, 1))

        val loaded = loadREXFile(saveREXFile(listOf(layer))).toLayerList(tileset).single()

        loaded.size shouldBe Size(3, 2)
        loaded.getTileAtOrNull(Position(0, 0)) shouldBe tile('A'.code, red, blue)
        loaded.getTileAtOrNull(Position(2, 1)) shouldBe tile('═'.code, blue, red)
    }

    @Test
    fun aGlyphOutsideCodePage437LoadsBackAsTheSameCodePoint() {
        val layer = emptyLayer(Size(2, 1))
        layer.draw(tile(POWERLINE_ARROW, red, blue), Position(0, 0))
        layer.draw(tile(MATERIAL_DESIGN_ACCOUNT, red, blue), Position(1, 0))

        val loaded = loadREXFile(saveREXFile(listOf(layer))).toLayerList(tileset).single()

        (loaded.getTileAtOrNull(Position(0, 0)) as CharacterTile).codePoint shouldBe POWERLINE_ARROW
        (loaded.getTileAtOrNull(Position(1, 0)) as CharacterTile).codePoint shouldBe MATERIAL_DESIGN_ACCOUNT
    }

    @Test
    fun aCellWithoutATileLoadsBackEmpty() {
        val layer = emptyLayer(Size(2, 2))
        layer.draw(tile('A'.code, red, blue), Position(0, 0))

        val loaded = loadREXFile(saveREXFile(listOf(layer))).toLayerList(tileset).single()

        loaded.tiles.keys shouldBe setOf(Position(0, 0))
    }

    @Test
    fun aGlyphOnATransparentBackgroundIsSavedOnBlack() {
        val layer = emptyLayer(Size(1, 1))
        layer.draw(tile('A'.code, red, Color.TRANSPARENT), Position(0, 0))

        val loaded = loadREXFile(saveREXFile(listOf(layer))).toLayerList(tileset).single()

        loaded.getTileAtOrNull(Position(0, 0)) shouldBe tile('A'.code, red, Color.create(0, 0, 0))
    }

    @Test
    fun theFileHasTheLayoutREXPaintWrites() {
        val layer = emptyLayer(Size(1, 2))
        layer.draw(tile('═'.code, red, blue), Position(0, 1))

        val raw = Gzip.decompress(saveREXFile(listOf(layer)))

        // version -1, 1 layer, width 1, height 2; an empty cell; CP437 index 205 with its colors
        raw.toHex() shouldBe "ffffffff" + "01000000" + "01000000" + "02000000" +
            "00000000" + "000000" + "ff00ff" +
            "cd000000" + "c80a14" + "0102fa"
    }

    @Test
    fun everyLayerIsSaved() {
        val bottom = emptyLayer(Size(1, 1)).apply { draw(tile('a'.code, red, blue), Position(0, 0)) }
        val top = emptyLayer(Size(1, 1)).apply { draw(tile('b'.code, blue, red), Position(0, 0)) }

        val loaded = loadREXFile(saveREXFile(listOf(bottom, top))).toLayerList(tileset)

        loaded.map { (it.getTileAtOrNull(Position(0, 0)) as CharacterTile).character } shouldBe listOf('a', 'b')
    }

    @Test
    fun layersOfDifferentSizesAreRejected() {
        shouldThrow<IllegalArgumentException> {
            saveREXFile(listOf(emptyLayer(Size(1, 1)), emptyLayer(Size(2, 1))))
        }
    }

    private fun emptyLayer(size: Size): Layer = layer {
        this.size = size
        tileset = this@REXPaintSaveTest.tileset
    }

    private fun tile(codePoint: Int, foreground: Color, background: Color) = characterTile {
        this.codePoint = codePoint
        withStyleSet {
            foregroundColor = foreground
            backgroundColor = background
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

    private companion object {
        const val POWERLINE_ARROW = 0xE0B0
        const val MATERIAL_DESIGN_ACCOUNT = 0xF0004
    }
}
