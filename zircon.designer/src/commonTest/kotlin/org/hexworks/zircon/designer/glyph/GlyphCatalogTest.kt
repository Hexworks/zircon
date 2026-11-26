package org.hexworks.zircon.designer.glyph

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class GlyphCatalogTest {

    private val catalog = GlyphCatalog.parse(
        """
        Box drawing	double horizontal	2550
        Box drawing	light vertical and horizontal	253C
        Powerline	left hard divider / arrow right	E0B0
        Material Design	account box	F0004
        """.trimIndent()
    )

    @Test
    fun parsingKeepsTheCategoriesInTheOrderOfTheTable() {
        catalog.categories.map { it.name } shouldBe listOf("Box drawing", "Powerline", "Material Design")
        catalog.categories.first().glyphs shouldBe listOf(
            Glyph(0x2550, "double horizontal"),
            Glyph(0x253C, "light vertical and horizontal"),
        )
    }

    @Test
    fun aLineWithoutThreeColumnsIsRejected() {
        shouldThrow<IllegalArgumentException> { GlyphCatalog.parse("Box drawing\t2550") }
    }

    @Test
    fun aBlankQueryMatchesEverything() {
        catalog.search("  ") shouldBe catalog.categories
    }

    @Test
    fun aQueryNarrowsTheGlyphsAndLeavesOutCategoriesWithoutAMatch() {
        catalog.search("horizontal") shouldBe listOf(
            GlyphCategory("Box drawing", listOf(Glyph(0x2550, "double horizontal"), Glyph(0x253C, "light vertical and horizontal"))),
        )
    }

    @Test
    fun everyWordOfTheQueryHasToMatchInAnyOrderAndCase() {
        catalog.search("Horizontal LIGHT").single().glyphs shouldBe listOf(Glyph(0x253C, "light vertical and horizontal"))
    }

    @Test
    fun anAliasOfAGlyphMatchesToo() {
        catalog.search("arrow").single().glyphs.single().codePoint shouldBe 0xE0B0
    }

    @Test
    fun aCodePointFindsItsGlyph() {
        catalog.search("f0004").single().glyphs.single().name shouldBe "account box"
        catalog.search("U+E0B0").single().glyphs.single().codePoint shouldBe 0xE0B0
    }

    @Test
    fun aQueryWithoutAMatchGivesNoCategories() {
        catalog.search("zebra") shouldBe emptyList()
    }

    @Test
    fun aGlyphIsFoundByItsCodePoint() {
        catalog.find(0xF0004) shouldBe Glyph(0xF0004, "account box")
        catalog.find(0x41) shouldBe null
    }

    @Test
    fun whenTwoCategoriesHaveACodePointTheFirstNamesIt() {
        val both = GlyphCatalog.parse("First\tone\t41") + GlyphCatalog.parse("Second\tother\t41")

        both.find(0x41) shouldBe Glyph(0x41, "one")
    }

    @Test
    fun theLabelIsTheCodePointAsUnicodeWritesIt() {
        Glyph(0x41, "a").label shouldBe "U+0041"
        Glyph(0xF0004, "account").label shouldBe "U+F0004"
    }
}
