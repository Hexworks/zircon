package org.hexworks.zircon.designer.ui

import org.hexworks.zircon.api.builder.component.panel
import org.hexworks.zircon.api.builder.data.characterTile
import org.hexworks.zircon.api.builder.data.withStyleSet
import org.hexworks.zircon.api.builder.graphics.styleSet
import org.hexworks.zircon.api.behavior.Boundable
import org.hexworks.zircon.api.graphics.TextWrap
import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.component.Component
import org.hexworks.zircon.api.component.Panel
import org.hexworks.zircon.api.component.builder.base.withComponentRenderer
import org.hexworks.zircon.api.component.theme.ComponentPalette
import org.hexworks.zircon.api.component.theme.ComponentRole
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.graphics.DrawWindow
import org.hexworks.zircon.api.graphics.nerd.toCodePoints
import org.hexworks.zircon.api.uievent.MouseEvent
import org.hexworks.zircon.internal.component.InternalComponent

/**
 * A panel without a look of its own that shows whatever [draw] puts into it: the canvas, the
 * glyph list and the color swatches are drawn cell by cell from the designer's own state.
 * Zircon caches what a component drew, so call [redraw] when that state changed.
 */
internal fun drawnPanel(
    areaSize: Size,
    areaPosition: Position,
    draw: (window: DrawWindow, palette: ComponentPalette) -> Unit,
): Panel = panel {
    preferredSize = areaSize
    position = areaPosition
    role = ComponentRole.NONE
    withComponentRenderer { window, context -> draw(window, context.palette) }
}

/**
 * Makes the component draw itself again on the next frame. Core only has this on its internal
 * component type so far, hence the cast.
 */
internal fun Component.redraw() = (this as InternalComponent).invalidateRender()

/** Where [event] happened, in cells from the top left corner of this component's content. */
internal fun Component.localPositionOf(event: MouseEvent): Position = Position(
    event.position.x - absolutePosition.x - contentOffset.x,
    event.position.y - absolutePosition.y - contentOffset.y,
)

/** The two colors a glyph is drawn with. */
internal data class Ink(val foreground: Color, val background: Color)

/** Draws the glyph [codePoint] at [at]; a position outside the window is ignored. */
internal fun DrawWindow.drawGlyph(codePoint: Int, at: Position, ink: Ink) {
    if (at.x !in 0 until size.width || at.y !in 0 until size.height) return
    draw(
        characterTile {
            this.codePoint = codePoint
            withStyleSet {
                foregroundColor = ink.foreground
                backgroundColor = ink.background
            }
        },
        at,
    )
}

/** Draws [text] from [at] to the right, cut at the edge of the window. */
internal fun DrawWindow.drawText(text: String, at: Position, ink: Ink) {
    text.toCodePoints().forEachIndexed { index, codePoint -> drawGlyph(codePoint, at = Position(at.x + index, at.y), ink = ink) }
}

/** Fills the cell at [at] with [color]. */
internal fun DrawWindow.fillCell(at: Position, color: Color) = drawGlyph(' '.code, at = at, ink = Ink(color, color))

/** Fills row [y] with [color]. */
internal fun DrawWindow.fillRow(y: Int, color: Color) {
    for (x in 0 until size.width) fillCell(Position(x, y), color)
}

/** Fills the whole window with [color]. */
internal fun DrawWindow.fillWith(color: Color) {
    for (y in 0 until size.height) fillRow(y, color)
}

/**
 * Draws [text] word-wrapped into the rows from [fromRow] down, with core's own line
 * breaker, so the designer wraps text the way every component does.
 */
internal fun DrawWindow.drawWrappedText(text: String, fromRow: Int, ink: Ink) {
    val area = Boundable.create(position = Position(0, fromRow), size = Size(size.width, size.height - fromRow))
    val style = styleSet {
        foregroundColor = ink.foreground
        backgroundColor = ink.background
    }
    toDrawWindow(area).fillWithText(text, style, TextWrap.WORD_WRAP)
}

internal const val LEFT_BUTTON = 1
internal const val MIDDLE_BUTTON = 2
internal const val RIGHT_BUTTON = 3
