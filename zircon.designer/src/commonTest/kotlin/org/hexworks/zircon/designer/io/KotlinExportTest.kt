package org.hexworks.zircon.designer.io

import io.kotest.matchers.shouldBe
import org.hexworks.zircon.api.CP437TilesetResources
import org.hexworks.zircon.api.builder.graphics.styleSet
import org.hexworks.zircon.api.builder.graphics.tileGraphics
import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.data.CharacterTile
import org.hexworks.zircon.api.extensions.toCharacterTileString
import org.hexworks.zircon.api.graphics.DrawSurface
import org.hexworks.zircon.api.graphics.extensions.draw
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.designer.model.Cell
import org.hexworks.zircon.designer.model.Mockup
import kotlin.test.Test

class KotlinExportTest {

    private val white = Color.create(255, 255, 255)
    private val black = Color.create(0, 0, 0)
    private val red = Color.create(255, 0, 0)

    @Test
    fun cellsWithTheSameColorsNextToEachOtherBecomeOneString() {
        val mockup = Mockup(Size(4, 2))
        mockup[Position(1, 0)] = Cell('O'.code, white, black)
        mockup[Position(2, 0)] = Cell('K'.code, white, black)

        mockupToKotlin(mockup, fontName = "Test Font") shouldBe """
            // 4x2 mockup, designed with Test Font.
            fun drawMockup(surface: DrawSurface, offset: Position = Position.ZERO) {
                val style0 = styleSet {
                    foregroundColor = Color.create(255, 255, 255)
                    backgroundColor = Color.create(0, 0, 0)
                }
                surface.draw("OK".toCharacterTileString(style0), offset + Position(1, 0))
            }

        """.trimIndent()
    }

    @Test
    fun aChangeOfColorOrAnEmptyCellStartsANewString() {
        val mockup = Mockup(Size(5, 1))
        mockup[Position(0, 0)] = Cell('a'.code, white, black)
        mockup[Position(1, 0)] = Cell('b'.code, red, black)
        mockup[Position(3, 0)] = Cell('c'.code, white, black)

        val lines = mockupToKotlin(mockup, fontName = "Test Font").lines().filter { it.contains("surface.draw") }

        lines.map { it.trim() } shouldBe listOf(
            "surface.draw(\"a\".toCharacterTileString(style0), offset + Position(0, 0))",
            "surface.draw(\"b\".toCharacterTileString(style1), offset + Position(1, 0))",
            "surface.draw(\"c\".toCharacterTileString(style0), offset + Position(3, 0))",
        )
    }

    @Test
    fun glyphsOutsideAsciiAndCharactersAStringNeedsEscapedAreWrittenAsEscapes() {
        val mockup = Mockup(Size(5, 1))
        listOf('"'.code, '$'.code, '\\'.code, '═'.code, 0xF0004).forEachIndexed { x, codePoint ->
            mockup[Position(x, 0)] = Cell(codePoint, white, black)
        }

        val line = mockupToKotlin(mockup, fontName = "Test Font").lines().single { it.contains("surface.draw") }

        line.trim() shouldBe "surface.draw(\"\\\"\\$\\\\\\u2550\\uDB80\\uDC04\".toCharacterTileString(style0), offset + Position(0, 0))"
    }

    @Test
    fun theFunctionCanBeNamed() {
        val source = mockupToKotlin(Mockup(Size(1, 1)), fontName = "Test Font", functionName = "drawButton")

        source.lines()[1] shouldBe "fun drawButton(surface: DrawSurface, offset: Position = Position.ZERO) {"
    }

    /**
     * The exported source is only text to the designer. This is the source the first test
     * expects, compiled: it fails to build when the export names an API that Zircon does
     * not have.
     */
    @Test
    fun theExportedSourceDrawsTheMockupWithZirconsApi() {
        val graphics = tileGraphics {
            size = Size(4, 2)
            tileset = CP437TilesetResources.rexPaint16x16()
        }

        drawMockup(graphics)

        (graphics.getTileAtOrNull(Position(1, 0)) as CharacterTile).character shouldBe 'O'
        (graphics.getTileAtOrNull(Position(2, 0)) as CharacterTile).backgroundColor shouldBe black
    }

    private fun drawMockup(surface: DrawSurface, offset: Position = Position.ZERO) {
        val style0 = styleSet {
            foregroundColor = Color.create(255, 255, 255)
            backgroundColor = Color.create(0, 0, 0)
        }
        surface.draw("OK".toCharacterTileString(style0), offset + Position(1, 0))
    }
}
