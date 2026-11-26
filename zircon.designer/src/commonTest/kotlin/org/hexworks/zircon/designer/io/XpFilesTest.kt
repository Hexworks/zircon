package org.hexworks.zircon.designer.io

import io.kotest.matchers.shouldBe
import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.designer.model.Cell
import org.hexworks.zircon.designer.model.Mockup
import kotlin.test.Test

class XpFilesTest {

    private val red = Color.create(200, 10, 20)
    private val blue = Color.create(1, 2, 250)

    @Test
    fun aSavedMockupOpensWithTheSameCells() {
        val mockup = Mockup(Size(5, 3))
        mockup[Position(0, 0)] = Cell('═'.code, red, blue)
        mockup[Position(4, 2)] = Cell(MATERIAL_DESIGN_ACCOUNT, blue, red)

        val opened = mockupFromXp(mockupToXp(mockup))

        opened.size shouldBe Size(5, 3)
        opened.paintedCells() shouldBe mockup.paintedCells()
    }

    @Test
    fun anEmptyMockupOpensEmpty() {
        mockupFromXp(mockupToXp(Mockup(Size(2, 2)))).paintedCells() shouldBe emptyMap()
    }

    private companion object {
        const val MATERIAL_DESIGN_ACCOUNT = 0xF0004
    }
}
