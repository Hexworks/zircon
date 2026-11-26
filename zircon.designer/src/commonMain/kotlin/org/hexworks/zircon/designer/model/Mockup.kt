package org.hexworks.zircon.designer.model

import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size

/**
 * One painted cell of a [Mockup]: a glyph by its Unicode [codePoint] and the two colors it
 * is drawn with. Which font draws the glyph is not part of the cell: a mockup has one font.
 */
data class Cell(
    val codePoint: Int,
    val foreground: Color,
    val background: Color,
)

/**
 * The picture being designed: a grid of [size] where every position holds a [Cell] or
 * nothing. An empty position is transparent, as in REXPaint.
 */
class Mockup(val size: Size) {

    private val cells = arrayOfNulls<Cell>(size.width * size.height)

    init {
        require(size.width > 0 && size.height > 0) { "A mockup needs at least one cell, got $size" }
    }

    operator fun contains(position: Position): Boolean =
        position.x in 0 until size.width && position.y in 0 until size.height

    /** The cell at [position], or `null` when it is empty or outside the mockup. */
    operator fun get(position: Position): Cell? = if (position in this) cells[indexOf(position)] else null

    /** Puts [cell] at [position]; `null` empties it. A position outside the mockup is ignored. */
    operator fun set(position: Position, cell: Cell?) {
        if (position in this) cells[indexOf(position)] = cell
    }

    /** Every painted cell by its position. */
    fun paintedCells(): Map<Position, Cell> {
        val painted = LinkedHashMap<Position, Cell>()
        for (y in 0 until size.height) {
            for (x in 0 until size.width) {
                val position = Position(x, y)
                this[position]?.let { painted[position] = it }
            }
        }
        return painted
    }

    private fun indexOf(position: Position): Int = position.y * size.width + position.x

    companion object {
        /** The size a new mockup starts with. */
        val DEFAULT_SIZE: Size = Size(60, 30)
    }
}
