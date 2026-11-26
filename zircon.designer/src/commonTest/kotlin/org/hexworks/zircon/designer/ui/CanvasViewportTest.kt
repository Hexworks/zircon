package org.hexworks.zircon.designer.ui

import io.kotest.matchers.shouldBe
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import kotlin.test.Test

class CanvasViewportTest {

    @Test
    fun aMockupSmallerThanTheViewIsCentered() {
        val viewport = CanvasViewport(viewSize = Size(10, 6), mockupSize = Size(4, 2))

        viewport.toMockup(Position(3, 2)) shouldBe Position(0, 0)
        viewport.toMockup(Position(6, 3)) shouldBe Position(3, 1)
    }

    @Test
    fun theViewAroundACenteredMockupMapsToNothing() {
        val viewport = CanvasViewport(viewSize = Size(10, 6), mockupSize = Size(4, 2))

        viewport.toMockup(Position(2, 2)) shouldBe null
        viewport.toMockup(Position(7, 2)) shouldBe null
        viewport.toMockup(Position(3, 4)) shouldBe null
    }

    @Test
    fun aMockupLargerThanTheViewStartsAtItsTopLeftCorner() {
        val viewport = CanvasViewport(viewSize = Size(10, 6), mockupSize = Size(30, 20))

        viewport.toMockup(Position(0, 0)) shouldBe Position(0, 0)
        viewport.toMockup(Position(9, 5)) shouldBe Position(9, 5)
    }

    @Test
    fun scrollingMovesTheViewOverTheMockup() {
        val viewport = CanvasViewport(viewSize = Size(10, 6), mockupSize = Size(30, 20))

        viewport.scrollBy(Position(5, 3))

        viewport.toMockup(Position(0, 0)) shouldBe Position(5, 3)
    }

    @Test
    fun scrollingStopsAtTheEdgesOfTheMockup() {
        val viewport = CanvasViewport(viewSize = Size(10, 6), mockupSize = Size(30, 20))

        viewport.scrollBy(Position(100, 100))
        viewport.scroll shouldBe Position(20, 14)

        viewport.scrollBy(Position(-100, -100))
        viewport.scroll shouldBe Position(0, 0)
    }

    @Test
    fun anAxisWhereTheMockupFitsDoesNotScroll() {
        val viewport = CanvasViewport(viewSize = Size(10, 6), mockupSize = Size(30, 2))

        viewport.scrollBy(Position(0, 5))

        viewport.scroll shouldBe Position(0, 0)
    }
}
