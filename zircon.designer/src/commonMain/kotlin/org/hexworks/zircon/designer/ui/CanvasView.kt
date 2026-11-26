package org.hexworks.zircon.designer.ui

import org.hexworks.zircon.api.component.Panel
import org.hexworks.zircon.api.component.theme.ComponentPalette
import org.hexworks.zircon.api.component.theme.background
import org.hexworks.zircon.api.component.theme.border
import org.hexworks.zircon.api.component.theme.surfaceSunken
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.graphics.DrawWindow
import org.hexworks.zircon.api.uievent.MouseEventType
import org.hexworks.zircon.designer.model.Cell
import kotlin.math.abs

/**
 * The canvas in the middle of the screen: shows the mockup and paints on it. Left button
 * paints with the brush, right button erases, middle button drags the view, the wheel
 * scrolls. While [isPicking] a left click picks the cell's glyph and colors instead.
 */
internal class CanvasView(
    private val viewSize: Size,
    viewPosition: Position,
    private val session: DesignerSession,
    private val onStrokeEnded: () -> Unit,
    private val onHovered: (Position?) -> Unit,
    private val onPicked: (Cell) -> Unit,
) {

    /** `true` while the next left click picks instead of painting (the eyedropper). */
    var isPicking: Boolean = false

    private var viewport = newViewport()
    private var hovered: Position? = null
    private var gesture = Gesture.NONE
    private var lastCell: Position? = null
    private var lastViewPosition = Position.ZERO

    val panel: Panel = drawnPanel(viewSize, viewPosition, ::draw)

    init {
        panel.processMouseEvents(MouseEventType.MOUSE_PRESSED) { event, _ ->
            val position = panel.localPositionOf(event)
            lastViewPosition = position
            lastCell = null
            gesture = when {
                event.button == MIDDLE_BUTTON -> Gesture.PAN
                event.button == RIGHT_BUTTON -> Gesture.ERASE
                isPicking -> Gesture.PICK
                else -> Gesture.PAINT
            }
            apply(position)
        }
        panel.processMouseEvents(MouseEventType.MOUSE_DRAGGED) { event, _ -> apply(panel.localPositionOf(event)) }
        panel.processMouseEvents(MouseEventType.MOUSE_RELEASED) { _, _ ->
            val ended = gesture
            gesture = Gesture.NONE
            if (ended == Gesture.PAINT || ended == Gesture.ERASE) {
                session.editor.endStroke()
                onStrokeEnded()
            }
        }
        panel.processMouseEvents(MouseEventType.MOUSE_MOVED) { event, _ -> hover(viewport.toMockup(panel.localPositionOf(event))) }
        panel.processMouseEvents(MouseEventType.MOUSE_EXITED) { _, _ -> hover(null) }
        panel.processMouseEvents(MouseEventType.MOUSE_WHEEL_ROTATED_UP) { _, _ -> scrollBy(Position(0, -WHEEL_ROWS)) }
        panel.processMouseEvents(MouseEventType.MOUSE_WHEEL_ROTATED_DOWN) { _, _ -> scrollBy(Position(0, WHEEL_ROWS)) }
    }

    /** Call after the editor got another mockup (new, open): the view starts over. */
    fun mockupReplaced() {
        session.canvasScroll = Position.ZERO
        viewport = newViewport()
        hovered = null
        panel.redraw()
    }

    fun redraw() = panel.redraw()

    private fun newViewport() = CanvasViewport(viewSize, session.editor.mockup.size).apply { scrollTo(session.canvasScroll) }

    private fun apply(viewPosition: Position) {
        when (gesture) {
            Gesture.NONE -> return
            Gesture.PAN -> scrollBy(Position(lastViewPosition.x - viewPosition.x, lastViewPosition.y - viewPosition.y))
            Gesture.PICK -> viewport.toMockup(viewPosition)?.let { session.editor.mockup[it] }?.let(onPicked)
            Gesture.PAINT, Gesture.ERASE -> viewport.toMockup(viewPosition)?.let { cell ->
                // A fast drag skips cells: fill in the line from the last one.
                cellsBetween(lastCell ?: cell, cell).forEach { position ->
                    if (gesture == Gesture.PAINT) session.editor.paint(position, session.brush) else session.editor.erase(position)
                }
                lastCell = cell
                hovered = cell
            }
        }
        lastViewPosition = viewPosition
        panel.redraw()
    }

    private fun scrollBy(delta: Position) {
        viewport.scrollBy(delta)
        session.canvasScroll = viewport.scroll
        panel.redraw()
    }

    private fun hover(cell: Position?) {
        if (cell == hovered) return
        hovered = cell
        onHovered(cell)
        panel.redraw()
    }

    private fun draw(window: DrawWindow, palette: ComponentPalette) {
        val mockup = session.editor.mockup
        for (y in 0 until viewSize.height) {
            for (x in 0 until viewSize.width) {
                val position = viewport.toMockup(Position(x, y))
                if (position == null) {
                    window.fillCell(Position(x, y), palette.surfaceSunken)
                    continue
                }
                val painted = mockup[position]
                // The cell under the cursor shows what a click would paint.
                val shown = if (position == hovered && !isPicking && gesture == Gesture.NONE) session.brush.paint(painted) else painted
                if (shown == null) {
                    window.drawGlyph(EMPTY_CELL_MARKER, at = Position(x, y), ink = Ink(palette.border, palette.background))
                } else {
                    window.drawGlyph(shown.codePoint, at = Position(x, y), ink = Ink(shown.foreground, shown.background))
                }
            }
        }
    }

    private enum class Gesture { NONE, PAINT, ERASE, PICK, PAN }

    private companion object {
        const val WHEEL_ROWS = 3
        const val EMPTY_CELL_MARKER = '·'.code

        /** The cells of the straight line from [from] to [to], both included (Bresenham). */
        fun cellsBetween(from: Position, to: Position): List<Position> {
            val cells = ArrayList<Position>()
            val dx = abs(to.x - from.x)
            val dy = -abs(to.y - from.y)
            val stepX = if (from.x < to.x) 1 else -1
            val stepY = if (from.y < to.y) 1 else -1
            var error = dx + dy
            var x = from.x
            var y = from.y
            while (true) {
                cells += Position(x, y)
                if (x == to.x && y == to.y) return cells
                val doubled = 2 * error
                if (doubled >= dy) {
                    error += dy
                    x += stepX
                }
                if (doubled <= dx) {
                    error += dx
                    y += stepY
                }
            }
        }
    }
}
