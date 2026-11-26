package org.hexworks.zircon.designer.model

import io.kotest.matchers.shouldBe
import org.hexworks.zircon.api.color.Color
import kotlin.test.Test

class BrushTest {

    private val red = Color.create(255, 0, 0)
    private val green = Color.create(0, 255, 0)
    private val blue = Color.create(0, 0, 255)
    private val existing = Cell(codePoint = 'a'.code, foreground = blue, background = green)

    @Test
    fun aFullBrushReplacesTheCell() {
        val brush = Brush(codePoint = 'x'.code, foreground = red, background = blue)

        brush.paint(existing) shouldBe Cell('x'.code, red, blue)
    }

    @Test
    fun withTheGlyphOffTheBrushOnlyRecolors() {
        val brush = Brush(codePoint = 'x'.code, foreground = red, background = blue, appliesGlyph = false)

        brush.paint(existing) shouldBe Cell('a'.code, red, blue)
    }

    @Test
    fun withTheColorsOffTheBrushOnlySwapsTheGlyph() {
        val brush = Brush(codePoint = 'x'.code, foreground = red, background = red, appliesForeground = false, appliesBackground = false)

        brush.paint(existing) shouldBe Cell('x'.code, blue, green)
    }

    @Test
    fun onAnEmptyCellThePartsNotAppliedComeFromTheBlankCell() {
        val brush = Brush(codePoint = 'x'.code, foreground = red, background = blue, appliesBackground = false)

        brush.paint(null) shouldBe Cell('x'.code, red, Brush.BLANK.background)
    }

    @Test
    fun aBrushThatAppliesNothingLeavesAnEmptyCellEmpty() {
        val brush = Brush(appliesGlyph = false, appliesForeground = false, appliesBackground = false)

        brush.paint(null) shouldBe null
    }

    @Test
    fun pickingFromACellKeepsWhatTheBrushApplies() {
        val brush = Brush(appliesGlyph = false)

        brush.pickedFrom(existing) shouldBe Brush('a'.code, blue, green, appliesGlyph = false)
    }

    @Test
    fun swappingExchangesForegroundAndBackground() {
        Brush(foreground = red, background = blue).withSwappedColors() shouldBe Brush(foreground = blue, background = red)
    }
}
