package org.hexworks.zircon.designer.model

import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import org.hexworks.zircon.api.color.Color
import kotlin.test.Test

class SwatchesTest {

    @Test
    fun aColorIsWrittenAsSixHexDigits() {
        Color.create(255, 10, 0).toHex() shouldBe "#FF0A00"
    }

    @Test
    fun aHexColorIsReadWithOrWithoutTheHashInAnyCase() {
        colorFromHexOrNull("#ff0a00") shouldBe Color.create(255, 10, 0)
        colorFromHexOrNull(" FF0A00 ") shouldBe Color.create(255, 10, 0)
    }

    @Test
    fun textThatIsNotAColorIsNotRead() {
        colorFromHexOrNull("#FF0A0") shouldBe null
        colorFromHexOrNull("#GG0000") shouldBe null
        colorFromHexOrNull("") shouldBe null
    }

    @Test
    fun theSwatchesStartWithTheAnsiColorsAndHaveNoRepeatsInAGroup() {
        val swatches = bundledSwatches()

        swatches.first().name shouldBe "ANSI"
        swatches.first().colors shouldContain Color.create(255, 255, 255)
        swatches.forEach { group -> group.colors.distinct() shouldBe group.colors }
    }
}
