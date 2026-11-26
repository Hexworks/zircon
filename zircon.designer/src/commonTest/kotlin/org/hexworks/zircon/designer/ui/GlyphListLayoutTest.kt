package org.hexworks.zircon.designer.ui

import io.kotest.matchers.shouldBe
import org.hexworks.zircon.designer.glyph.Glyph
import org.hexworks.zircon.designer.glyph.GlyphCategory
import kotlin.test.Test

class GlyphListLayoutTest {

    private val letters = GlyphCategory("Letters", listOf(Glyph('a'.code, "a"), Glyph('b'.code, "b"), Glyph('c'.code, "c")))
    private val digits = GlyphCategory("Digits", listOf(Glyph('1'.code, "one")))

    // Four cells hold two glyphs: each glyph has a gap after it.
    private val layout = GlyphListLayout(listOf(letters, digits), collapsed = emptySet(), width = 4)

    @Test
    fun everyCategoryIsAHeaderFollowedByRowsOfItsGlyphs() {
        layout.rows shouldBe listOf(
            GlyphListRow.Header("Letters", glyphCount = 3, isCollapsed = false),
            GlyphListRow.Glyphs(letters.glyphs.take(2)),
            GlyphListRow.Glyphs(letters.glyphs.drop(2)),
            GlyphListRow.Header("Digits", glyphCount = 1, isCollapsed = false),
            GlyphListRow.Glyphs(digits.glyphs),
        )
    }

    @Test
    fun aCollapsedCategoryShowsOnlyItsHeader() {
        val collapsed = GlyphListLayout(listOf(letters, digits), collapsed = setOf("Letters"), width = 4)

        collapsed.rows shouldBe listOf(
            GlyphListRow.Header("Letters", glyphCount = 3, isCollapsed = true),
            GlyphListRow.Header("Digits", glyphCount = 1, isCollapsed = false),
            GlyphListRow.Glyphs(digits.glyphs),
        )
    }

    @Test
    fun aGlyphSitsOnEverySecondCell() {
        layout.glyphAt(x = 0, row = 1) shouldBe Glyph('a'.code, "a")
        layout.glyphAt(x = 2, row = 1) shouldBe Glyph('b'.code, "b")
        layout.glyphAt(x = 0, row = 2) shouldBe Glyph('c'.code, "c")
    }

    @Test
    fun gapsHeadersAndEmptySpaceHoldNoGlyph() {
        layout.glyphAt(x = 1, row = 1) shouldBe null
        layout.glyphAt(x = 0, row = 0) shouldBe null
        layout.glyphAt(x = 2, row = 2) shouldBe null
        layout.glyphAt(x = 0, row = 9) shouldBe null
    }

    @Test
    fun aHeaderRowNamesItsCategory() {
        layout.headerAt(3) shouldBe "Digits"
        layout.headerAt(1) shouldBe null
    }
}
