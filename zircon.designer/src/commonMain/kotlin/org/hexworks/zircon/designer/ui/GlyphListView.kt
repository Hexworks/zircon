package org.hexworks.zircon.designer.ui

import org.hexworks.zircon.api.behavior.Scrollable
import org.hexworks.zircon.api.builder.component.verticalScrollBar
import org.hexworks.zircon.api.component.Panel
import org.hexworks.zircon.api.component.ScrollBar
import org.hexworks.zircon.api.component.theme.ComponentPalette
import org.hexworks.zircon.api.component.theme.onPrimary
import org.hexworks.zircon.api.component.theme.onSelection
import org.hexworks.zircon.api.component.theme.onSurface
import org.hexworks.zircon.api.component.theme.onSurfaceRaised
import org.hexworks.zircon.api.component.theme.primary
import org.hexworks.zircon.api.component.theme.selection
import org.hexworks.zircon.api.component.theme.surface
import org.hexworks.zircon.api.component.theme.surfaceRaised
import org.hexworks.zircon.api.component.theme.textMuted
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.graphics.DrawWindow
import org.hexworks.zircon.api.uievent.MouseEventType
import org.hexworks.zircon.designer.glyph.Glyph
import org.hexworks.zircon.designer.glyph.GlyphCategory

/**
 * The glyph list of the sidebar: category headers with their glyphs as an icon grid, a
 * scroll bar on the right. A click on a glyph picks it, a click on a header collapses the
 * category, the wheel scrolls.
 */
internal class GlyphListView(
    viewSize: Size,
    viewPosition: Position,
    private val session: DesignerSession,
    private val onPicked: (Glyph) -> Unit,
    private val onHovered: (Glyph?) -> Unit,
) {

    private val listSize = Size(viewSize.width - SCROLL_BAR_WIDTH, viewSize.height)
    private var categories: List<GlyphCategory> = emptyList()
    private var layout = GlyphListLayout(categories, session.collapsedCategories, listSize.width)
    private var hovered: Glyph? = null

    private val scrollable = Scrollable.create(visibleSize = Size(1, listSize.height), actualSize = Size(1, listSize.height))

    val panel: Panel = drawnPanel(listSize, viewPosition, ::draw)

    val scrollBar: ScrollBar = verticalScrollBar(scrollable) {
        position = Position(viewPosition.x + listSize.width, viewPosition.y)
    }

    private var firstRow: Int
        get() = scrollable.visibleOffset.y
        set(value) {
            val last = maxOf(0, layout.rows.size - listSize.height)
            scrollable.visibleOffset = Position(0, value.coerceIn(0, last))
        }

    init {
        scrollable.visibleOffsetProperty.onChange {
            session.glyphScroll = firstRow
            panel.redraw()
        }
        panel.processMouseEvents(MouseEventType.MOUSE_WHEEL_ROTATED_UP) { _, _ -> firstRow -= WHEEL_ROWS }
        panel.processMouseEvents(MouseEventType.MOUSE_WHEEL_ROTATED_DOWN) { _, _ -> firstRow += WHEEL_ROWS }
        panel.processMouseEvents(MouseEventType.MOUSE_MOVED) { event, _ ->
            val position = panel.localPositionOf(event)
            hover(layout.glyphAt(position.x, firstRow + position.y))
        }
        panel.processMouseEvents(MouseEventType.MOUSE_EXITED) { _, _ -> hover(null) }
        panel.processMouseEvents(MouseEventType.MOUSE_RELEASED) { event, _ ->
            val position = panel.localPositionOf(event)
            val row = firstRow + position.y
            val glyph = layout.glyphAt(position.x, row)
            val header = layout.headerAt(row)
            if (glyph != null) {
                onPicked(glyph)
            } else if (header != null && position.x in 0 until listSize.width && position.y in 0 until listSize.height) {
                toggle(header)
            }
        }
    }

    /** Shows [categories], keeping the scroll position [scrollTo] when it still exists. */
    fun show(categories: List<GlyphCategory>, scrollTo: Int = 0) {
        this.categories = categories
        relayout(scrollTo)
    }

    fun redraw() = panel.redraw()

    private fun toggle(category: String) {
        if (!session.collapsedCategories.remove(category)) session.collapsedCategories += category
        relayout(firstRow)
    }

    private fun relayout(scrollTo: Int) {
        layout = GlyphListLayout(categories, session.collapsedCategories, listSize.width)
        // Back to the top first: the offset must stay inside the new height.
        scrollable.visibleOffset = Position.ZERO
        scrollable.actualSize = Size(1, maxOf(listSize.height, layout.rows.size))
        firstRow = scrollTo
        session.glyphScroll = firstRow
        hovered = null
        panel.redraw()
    }

    private fun hover(glyph: Glyph?) {
        if (glyph == hovered) return
        hovered = glyph
        onHovered(glyph)
        panel.redraw()
    }

    private fun draw(window: DrawWindow, palette: ComponentPalette) {
        window.fillWith(palette.surface)
        if (layout.rows.isEmpty()) {
            window.drawText("No glyph matches", at = Position(1, 1), ink = Ink(palette.textMuted, palette.surface))
            return
        }
        for (y in 0 until listSize.height) {
            when (val row = layout.rows.getOrNull(firstRow + y) ?: break) {
                is GlyphListRow.Header -> drawHeader(window, palette, row, y)
                is GlyphListRow.Glyphs -> drawGlyphs(window, palette, row, y)
            }
        }
    }

    private fun drawHeader(window: DrawWindow, palette: ComponentPalette, row: GlyphListRow.Header, y: Int) {
        window.fillRow(y, palette.surfaceRaised)
        val marker = if (row.isCollapsed) COLLAPSED_MARKER else EXPANDED_MARKER
        val header = "$marker ${row.category} (${row.glyphCount})"
        window.drawText(header, at = Position(0, y), ink = Ink(palette.onSurfaceRaised, palette.surfaceRaised))
    }

    private fun drawGlyphs(window: DrawWindow, palette: ComponentPalette, row: GlyphListRow.Glyphs, y: Int) {
        row.glyphs.forEachIndexed { index, glyph ->
            val ink = when {
                glyph.codePoint == session.brush.codePoint -> Ink(palette.onPrimary, palette.primary)
                glyph == hovered -> Ink(palette.onSelection, palette.selection)
                else -> Ink(palette.onSurface, palette.surface)
            }
            window.drawGlyph(glyph.codePoint, at = Position(index * GlyphListLayout.CELLS_PER_GLYPH, y), ink = ink)
        }
    }

    private companion object {
        const val SCROLL_BAR_WIDTH = 1
        const val WHEEL_ROWS = 3
        const val EXPANDED_MARKER = '▼'
        const val COLLAPSED_MARKER = '►'
    }
}
