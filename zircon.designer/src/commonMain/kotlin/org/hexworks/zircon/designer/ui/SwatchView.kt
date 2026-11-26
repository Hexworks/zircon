package org.hexworks.zircon.designer.ui

import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.component.Panel
import org.hexworks.zircon.api.component.theme.ComponentPalette
import org.hexworks.zircon.api.component.theme.surface
import org.hexworks.zircon.api.component.theme.textMuted
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.graphics.DrawWindow
import org.hexworks.zircon.api.uievent.MouseEventType
import org.hexworks.zircon.designer.model.SwatchGroup

/**
 * The color swatches of the brush panel: every group's name, then its colors as blocks. A
 * left click picks the foreground, a right click the background, the wheel scrolls.
 */
internal class SwatchView(
    private val viewSize: Size,
    viewPosition: Position,
    groups: List<SwatchGroup>,
    private val onForegroundPicked: (Color) -> Unit,
    private val onBackgroundPicked: (Color) -> Unit,
    private val onHovered: (Color?) -> Unit,
) {

    // A row is a group's name or some of its colors.
    private val rows: List<Any> = groups.flatMap { group ->
        listOf<Any>(group.name) + group.colors.chunked(maxOf(1, viewSize.width / SWATCH_WIDTH))
    }
    private var firstRow = 0
    private var hovered: Color? = null

    val panel: Panel = drawnPanel(viewSize, viewPosition, ::draw)

    init {
        panel.processMouseEvents(MouseEventType.MOUSE_WHEEL_ROTATED_UP) { _, _ -> scrollBy(-WHEEL_ROWS) }
        panel.processMouseEvents(MouseEventType.MOUSE_WHEEL_ROTATED_DOWN) { _, _ -> scrollBy(WHEEL_ROWS) }
        panel.processMouseEvents(MouseEventType.MOUSE_MOVED) { event, _ -> hover(colorAt(panel.localPositionOf(event))) }
        panel.processMouseEvents(MouseEventType.MOUSE_EXITED) { _, _ -> hover(null) }
        panel.processMouseEvents(MouseEventType.MOUSE_RELEASED) { event, _ ->
            val color = colorAt(panel.localPositionOf(event)) ?: return@processMouseEvents
            if (event.button == RIGHT_BUTTON) onBackgroundPicked(color) else onForegroundPicked(color)
        }
    }

    private fun colorAt(position: Position): Color? {
        if (position.x !in 0 until viewSize.width || position.y !in 0 until viewSize.height) return null
        val colors = rows.getOrNull(firstRow + position.y) as? List<*> ?: return null
        return colors.getOrNull(position.x / SWATCH_WIDTH) as? Color
    }

    private fun scrollBy(delta: Int) {
        firstRow = (firstRow + delta).coerceIn(0, maxOf(0, rows.size - viewSize.height))
        panel.redraw()
    }

    private fun hover(color: Color?) {
        if (color == hovered) return
        hovered = color
        onHovered(color)
    }

    private fun draw(window: DrawWindow, palette: ComponentPalette) {
        window.fillWith(palette.surface)
        for (y in 0 until viewSize.height) {
            when (val row = rows.getOrNull(firstRow + y) ?: break) {
                is String -> window.drawText(row, at = Position(0, y), ink = Ink(palette.textMuted, palette.surface))
                is List<*> -> row.filterIsInstance<Color>().forEachIndexed { index, color ->
                    repeat(SWATCH_WIDTH) { window.fillCell(Position(index * SWATCH_WIDTH + it, y), color) }
                }
            }
        }
    }

    private companion object {
        const val SWATCH_WIDTH = 2
        const val WHEEL_ROWS = 2
    }
}
