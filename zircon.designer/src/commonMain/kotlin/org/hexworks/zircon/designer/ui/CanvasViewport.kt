package org.hexworks.zircon.designer.ui

import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size

/**
 * Maps between the cells of the canvas area on screen and the cells of a mockup of
 * [mockupSize] shown in it. Along an axis where the mockup fits the view it is centered;
 * where it does not, the view scrolls over it.
 */
class CanvasViewport(val viewSize: Size, val mockupSize: Size) {

    /** The mockup cell in the top left corner of the view, along the axes that scroll. */
    var scroll: Position = Position.ZERO
        private set

    private val maxScroll = Position(
        maxOf(0, mockupSize.width - viewSize.width),
        maxOf(0, mockupSize.height - viewSize.height),
    )

    // Where the mockup's top left cell is drawn when it is smaller than the view.
    private val margin = Position(
        maxOf(0, (viewSize.width - mockupSize.width) / 2),
        maxOf(0, (viewSize.height - mockupSize.height) / 2),
    )

    /** Scrolls by [delta] cells, stopping at the edges of the mockup. */
    fun scrollBy(delta: Position) = scrollTo(Position(scroll.x + delta.x, scroll.y + delta.y))

    fun scrollTo(position: Position) {
        scroll = Position(position.x.coerceIn(0, maxScroll.x), position.y.coerceIn(0, maxScroll.y))
    }

    /** The mockup cell shown at [viewPosition], or `null` when the mockup does not reach there. */
    fun toMockup(viewPosition: Position): Position? {
        val position = Position(viewPosition.x - margin.x + scroll.x, viewPosition.y - margin.y + scroll.y)
        val inside = position.x in 0 until mockupSize.width && position.y in 0 until mockupSize.height
        return if (inside) position else null
    }
}
