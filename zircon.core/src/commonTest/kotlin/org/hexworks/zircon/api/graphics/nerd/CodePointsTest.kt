package org.hexworks.zircon.api.graphics.nerd

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class CodePointsTest {

    @Test
    fun aSurrogatePairIsOneCodePoint() {
        "a󰀄b".toCodePoints().toList() shouldBe listOf('a'.code, 0xF0004, 'b'.code)
    }

    @Test
    fun anUnpairedSurrogateIsKeptAsItself() {
        "\uDB80a".toCodePoints().toList() shouldBe listOf(0xDB80, 'a'.code)
    }

    @Test
    fun codePointsSurviveTheRoundTripThroughAString() {
        val codePoints = listOf(0x41, 0xE0B0, 0xF0004, 0x10FFFF)

        codePoints.joinToString("") { codePointToString(it) }.toCodePoints().toList() shouldBe codePoints
    }
}
