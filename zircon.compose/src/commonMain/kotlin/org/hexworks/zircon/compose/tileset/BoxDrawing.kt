package org.hexworks.zircon.compose.tileset

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Draws the Box Drawing (U+2500 to U+257F) and Block Elements (U+2580 to U+259F) glyphs in
 * code, the way terminals such as kitty and Windows Terminal do. A font's own glyphs are
 * shaped for the font's cell, not the tile's: scaled into a tile they stop short of its
 * edges and borders and shadows break into dashes. Drawn here they fill the cell exactly, so
 * neighbours join at any size and with any font.
 *
 * Everything is white on transparent, like the rasterized glyphs, so the shader tints it.
 */
internal object BoxDrawing {

    fun handles(char: Char): Boolean = char in '─'..'▟'

    /** Draws [char] into the cell at ([left], [top]) of [width] x [height] pixels. */
    fun DrawScope.drawBoxGlyph(char: Char, left: Int, top: Int, width: Int, height: Int) {
        Cell(this, left, top, width, height).draw(char)
    }

    private class Cell(
        val scope: DrawScope,
        val left: Int,
        val top: Int,
        val w: Int,
        val h: Int,
    ) {
        val light = maxOf(1, minOf(w, h) / 8)
        val heavy = light * 2

        fun draw(char: Char) {
            val code = char.code
            when (code) {
                in 0x2504..0x250B -> dashes(code - 0x2504)
                in 0x254C..0x254F -> dashes(code - 0x254C + 8)
                in 0x256D..0x2570 -> arc(code)
                in 0x2571..0x2573 -> diagonals(code)
                in 0x2500..0x257F -> lines(code - 0x2500)
                else -> block(code)
            }
        }

        // ── Lines ────────────────────────────────────────────────────────────────────

        private fun thickness(weight: Int) = when (weight) {
            0 -> 0
            1 -> light
            2 -> heavy
            else -> light * 3
        }

        /** Start of a band of [thickness] centred in [size]. */
        private fun bandStart(size: Int, thickness: Int) = (size - thickness) / 2

        private fun lines(index: Int) {
            val up = ARMS[index * 4] - '0'
            val right = ARMS[index * 4 + 1] - '0'
            val down = ARMS[index * 4 + 2] - '0'
            val leftArm = ARMS[index * 4 + 3] - '0'
            // The band the perpendicular strokes occupy: an arm runs into the centre until it
            // covers it, so corners and tees close.
            val vThick = thickness(maxOf(up, down))
            val hThick = thickness(maxOf(leftArm, right))
            val vStart = if (vThick == 0) w / 2 else bandStart(w, vThick)
            val vEnd = if (vThick == 0) w / 2 else vStart + vThick
            val hStart = if (hThick == 0) h / 2 else bandStart(h, hThick)
            val hEnd = if (hThick == 0) h / 2 else hStart + hThick

            horizontalArm(leftArm, toLeft = true, up, down, vStart, vEnd)
            horizontalArm(right, toLeft = false, up, down, vStart, vEnd)
            verticalArm(up, toTop = true, leftArm, right, hStart, hEnd)
            verticalArm(down, toTop = false, leftArm, right, hStart, hEnd)
        }

        private fun horizontalArm(weight: Int, toLeft: Boolean, up: Int, down: Int, vStart: Int, vEnd: Int) {
            if (weight == 0) return
            if (weight != DOUBLE) {
                val t = thickness(weight)
                val y = bandStart(h, t)
                if (toLeft) rect(0, y, vEnd, y + t) else rect(vStart, y, w, y + t)
                return
            }
            // Two thin lines; where each one stops depends on what meets it on its side.
            val outer = bandStart(h, light * 3)
            val innerX = innerLines(w)
            for ((y, side, other) in listOf(Triple(outer, up, down), Triple(outer + light * 2, down, up))) {
                val (stopLeft, stopRight) = doubleStop(side, other, innerX, vStart, vEnd, w)
                if (toLeft) rect(0, y, stopLeft, y + light) else rect(stopRight, y, w, y + light)
            }
        }

        private fun verticalArm(weight: Int, toTop: Boolean, leftArm: Int, right: Int, hStart: Int, hEnd: Int) {
            if (weight == 0) return
            if (weight != DOUBLE) {
                val t = thickness(weight)
                val x = bandStart(w, t)
                if (toTop) rect(x, 0, x + t, hEnd) else rect(x, hStart, x + t, h)
                return
            }
            val outer = bandStart(w, light * 3)
            val innerY = innerLines(h)
            for ((x, side, other) in listOf(Triple(outer, leftArm, right), Triple(outer + light * 2, right, leftArm))) {
                val (stopTop, stopBottom) = doubleStop(side, other, innerY, hStart, hEnd, h)
                if (toTop) rect(x, 0, x + light, stopTop) else rect(x, stopBottom, x + light, h)
            }
        }

        /** The two lines of a double stroke across [size]: (first line start, second line start). */
        private fun innerLines(size: Int): Pair<Int, Int> {
            val start = bandStart(size, light * 3)
            return start to start + light * 2
        }

        /**
         * Where one line of a double arm ends: (end when the arm goes towards 0, start when
         * it goes towards the far edge). [side] is the perpendicular arm on this line's side,
         * [other] the one on the opposite side.
         */
        private fun doubleStop(side: Int, other: Int, lines: Pair<Int, Int>, bandStart: Int, bandEnd: Int, size: Int): Pair<Int, Int> {
            val (first, second) = lines
            return when {
                // A double line on this side: stop at its nearer line, the corner is inside.
                side == DOUBLE -> (first + light) to second
                // A single line on either side: meet it.
                side != 0 || (other != 0 && other != DOUBLE) -> bandEnd to bandStart
                // A double line only on the other side: run to its far line, the corner is outside.
                other == DOUBLE -> (second + light) to first
                // Nothing crosses: run to the middle and join the opposite arm.
                else -> size / 2 to size / 2
            }
        }

        private fun dashes(index: Int) {
            // 0..7: triple / quadruple dash, light / heavy, horizontal / vertical; 8..11: double dash.
            val count = when {
                index >= 8 -> 2
                index >= 4 -> 4
                else -> 3
            }
            val heavyLine = index % 2 == 1
            val vertical = (index / 2) % 2 == 1
            val t = if (heavyLine) heavy else light
            val length = if (vertical) h else w
            for (i in 0 until count) {
                val from = i * length / count
                val to = (i + 1) * length / count
                val gap = maxOf(1, (to - from) / 4)
                val start = from + gap / 2
                val end = to - (gap - gap / 2)
                if (vertical) {
                    val x = bandStart(w, t)
                    rect(x, start, x + t, end)
                } else {
                    val y = bandStart(h, t)
                    rect(start, y, end, y + t)
                }
            }
        }

        private fun arc(code: Int) {
            // ╭ down and right, ╮ down and left, ╯ up and left, ╰ up and right.
            val dx = if (code == 0x256D || code == 0x2570) 1 else -1
            val dy = if (code == 0x256D || code == 0x256E) 1 else -1
            val xc = bandStart(w, light) + light / 2f
            val yc = bandStart(h, light) + light / 2f
            val r = minOf(w, h) / 2f
            val stroke = light.toFloat()
            line(xc, yc + dy * r, xc, if (dy > 0) h.toFloat() else 0f, stroke)
            line(xc + dx * r, yc, if (dx > 0) w.toFloat() else 0f, yc, stroke)
            val start = if (dx > 0) 180f else 0f
            val end = if (dy > 0) 270f else 90f
            val sweep = ((end - start + 540f) % 360f) - 180f
            scope.drawArc(
                color = Color.White,
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(left + xc + dx * r - r, top + yc + dy * r - r),
                size = Size(r * 2, r * 2),
                style = Stroke(width = stroke),
            )
        }

        private fun diagonals(code: Int) {
            val stroke = light.toFloat()
            if (code != 0x2572) line(w.toFloat(), 0f, 0f, h.toFloat(), stroke)
            if (code != 0x2571) line(0f, 0f, w.toFloat(), h.toFloat(), stroke)
        }

        // ── Block elements ───────────────────────────────────────────────────────────

        /** [k] eighths of [size], rounded the same way everywhere so halves meet. */
        private fun eighths(size: Int, k: Int) = (size * k + 4) / 8

        private fun block(code: Int) {
            when (code) {
                0x2580 -> rect(0, 0, w, eighths(h, 4))
                in 0x2581..0x2588 -> rect(0, eighths(h, 8 - (code - 0x2580)), w, h)
                in 0x2589..0x258F -> rect(0, 0, eighths(w, 0x2590 - code), h)
                0x2590 -> rect(eighths(w, 4), 0, w, h)
                in 0x2591..0x2593 -> rect(0, 0, w, h, alpha = (code - 0x2590) / 4f)
                0x2594 -> rect(0, 0, w, eighths(h, 1))
                0x2595 -> rect(eighths(w, 7), 0, w, h)
                else -> quadrants(QUADRANTS[code - 0x2596])
            }
        }

        private fun quadrants(bits: Int) {
            val mx = eighths(w, 4)
            val my = eighths(h, 4)
            if (bits and UPPER_LEFT != 0) rect(0, 0, mx, my)
            if (bits and UPPER_RIGHT != 0) rect(mx, 0, w, my)
            if (bits and LOWER_LEFT != 0) rect(0, my, mx, h)
            if (bits and LOWER_RIGHT != 0) rect(mx, my, w, h)
        }

        // ── Primitives ───────────────────────────────────────────────────────────────

        private fun rect(x0: Int, y0: Int, x1: Int, y1: Int, alpha: Float = 1f) {
            if (x1 <= x0 || y1 <= y0) return
            scope.drawRect(
                color = Color.White.copy(alpha = alpha),
                topLeft = Offset((left + x0).toFloat(), (top + y0).toFloat()),
                size = Size((x1 - x0).toFloat(), (y1 - y0).toFloat()),
            )
        }

        private fun line(x0: Float, y0: Float, x1: Float, y1: Float, stroke: Float) {
            scope.drawLine(Color.White, Offset(left + x0, top + y0), Offset(left + x1, top + y1), strokeWidth = stroke)
        }
    }

    private const val DOUBLE = 3
    private const val UPPER_LEFT = 1
    private const val UPPER_RIGHT = 2
    private const val LOWER_LEFT = 4
    private const val LOWER_RIGHT = 8

    /** ▖ ▗ ▘ ▙ ▚ ▛ ▜ ▝ ▞ ▟ */
    private val QUADRANTS = intArrayOf(4, 8, 1, 13, 9, 7, 11, 2, 6, 14)

    /**
     * The arms of U+2500 to U+257F, four digits per glyph: up, right, down, left, each 0
     * (none), 1 (light), 2 (heavy) or 3 (double). Generated from the Unicode character
     * names; dashes, arcs and diagonals are zero here and drawn on their own.
     */
    private const val ARMS: String =
        "0101020210102020000000000000000000000000000000000110021001200220" +
            "0011001200210022110012002100220010011002200120021110121021101120" +
            "2120221012202220101110122011102120212012102220220111011202110212" +
            "0121012202210222110111021201120221012102220122021111111212111212" +
            "2111112121212112221111221221221212222122222122220000000000000000" +
            "0303303003100130033000130031003313003100330010033001300313103130" +
            "3330101330313033031301310333130331013303131331313333000000000000" +
            "0000000000000000000110000100001000022000020000200201102001022010"
}
