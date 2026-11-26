package org.hexworks.zircon.api.data

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.hexworks.zircon.api.builder.data.characterTile
import org.hexworks.zircon.api.builder.graphics.characterTileString
import kotlin.test.Test

class CharacterTileCodePointTest {

    @Test
    fun aTileBuiltFromACharHoldsItsCodePoint() {
        val tile = characterTile { character = 'x' }

        tile.codePoint shouldBe 'x'.code
        tile.character shouldBe 'x'
        tile.text shouldBe "x"
    }

    @Test
    fun aCodePointAboveTheBasicPlaneReadsAsASurrogatePair() {
        val tile = characterTile { codePoint = MATERIAL_DESIGN_ACCOUNT }

        tile.codePoint shouldBe MATERIAL_DESIGN_ACCOUNT
        tile.text shouldBe "󰀄"
    }

    @Test
    fun aCodePointAboveTheBasicPlaneReadsAsTheReplacementCharacter() {
        val tile = characterTile { codePoint = MATERIAL_DESIGN_ACCOUNT }

        tile.character shouldBe '�'
    }

    @Test
    fun tilesWithDifferentCodePointsAboveTheBasicPlaneAreNotEqual() {
        val account = CharacterTile(codePoint = MATERIAL_DESIGN_ACCOUNT)
        val other = CharacterTile(codePoint = MATERIAL_DESIGN_ACCOUNT + 1)

        (account == other) shouldBe false
        (account.cacheKey == other.cacheKey) shouldBe false
    }

    @Test
    fun aCodePointOutsideUnicodeIsRejected() {
        shouldThrow<IllegalArgumentException> { CharacterTile(codePoint = 0x110000) }
    }

    @Test
    fun withCharacterReplacesTheCodePoint() {
        val tile = CharacterTile(codePoint = MATERIAL_DESIGN_ACCOUNT).withCharacter('a')

        tile.codePoint shouldBe 'a'.code
    }

    @Test
    fun aTileStringTurnsASurrogatePairIntoOneTile() {
        val string = characterTileString { text = "a󰀄b" }

        string.characterTiles.map { it.codePoint } shouldBe listOf('a'.code, MATERIAL_DESIGN_ACCOUNT, 'b'.code)
    }

    private companion object {
        const val MATERIAL_DESIGN_ACCOUNT = 0xF0004
    }
}
