package org.hexworks.zircon.designer.io

import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.designer.model.Cell
import org.hexworks.zircon.designer.model.Mockup

/**
 * [mockup] as Kotlin source: a function called [functionName] that draws it onto a
 * `DrawSurface` (a tile graphics, a layer, a grid), for pasting into a renderer or a
 * decoration. Cells next to each other with the same colors become one string; empty cells
 * are not drawn. [fontName] goes into the comment, since the glyphs only look right in it.
 */
fun mockupToKotlin(mockup: Mockup, fontName: String, functionName: String = "drawMockup"): String {
    val runs = runsOf(mockup)
    val styles = runs.map { it.foreground to it.background }.distinct()
    return buildString {
        appendLine("// ${mockup.size.width}x${mockup.size.height} mockup, designed with $fontName.")
        appendLine("fun $functionName(surface: DrawSurface, offset: Position = Position.ZERO) {")
        styles.forEachIndexed { index, (foreground, background) ->
            appendLine("    val style$index = styleSet {")
            appendLine("        foregroundColor = ${foreground.toKotlin()}")
            appendLine("        backgroundColor = ${background.toKotlin()}")
            appendLine("    }")
        }
        runs.forEach { run ->
            val style = styles.indexOf(run.foreground to run.background)
            val position = "offset + Position(${run.start.x}, ${run.start.y})"
            appendLine("    surface.draw(\"${run.text}\".toCharacterTileString(style$style), $position)")
        }
        appendLine("}")
    }
}

private class Run(val start: Position, val foreground: Color, val background: Color, val text: String)

private fun runsOf(mockup: Mockup): List<Run> {
    val runs = ArrayList<Run>()
    for (y in 0 until mockup.size.height) {
        var x = 0
        while (x < mockup.size.width) {
            val first = mockup[Position(x, y)]
            if (first == null) {
                x++
                continue
            }
            val start = x
            val text = StringBuilder()
            var cell: Cell? = first
            while (cell != null && cell.foreground == first.foreground && cell.background == first.background) {
                text.append(cell.codePoint.toKotlinLiteral())
                x++
                cell = mockup[Position(x, y)]
            }
            runs += Run(start = Position(start, y), foreground = first.foreground, background = first.background, text = text.toString())
        }
    }
    return runs
}

private fun Color.toKotlin(): String = "Color.create($red, $green, $blue)"

/**
 * The code point as it is written inside a Kotlin string: printable ASCII as itself
 * (escaped where the string needs it), everything else as `\uXXXX` escapes, so the source
 * does not depend on the editor's font or encoding. Above `U+FFFF` that is a surrogate pair.
 */
private fun Int.toKotlinLiteral(): String = when {
    this == '"'.code -> "\\\""
    this == '\\'.code -> "\\\\"
    this == '$'.code -> "\\$"
    this in PRINTABLE_ASCII -> toChar().toString()
    this <= Char.MAX_VALUE.code -> escaped(this)
    else -> {
        val offset = this - SUPPLEMENTARY_START
        escaped(HIGH_SURROGATE_START + (offset shr SURROGATE_BITS)) + escaped(LOW_SURROGATE_START + (offset and SURROGATE_MASK))
    }
}

private fun escaped(unit: Int): String = "\\u" + unit.toString(HEX).uppercase().padStart(UNIT_DIGITS, '0')

private val PRINTABLE_ASCII = 0x20..0x7E
private const val HEX = 16
private const val UNIT_DIGITS = 4
private const val SUPPLEMENTARY_START = 0x10000
private const val HIGH_SURROGATE_START = 0xD800
private const val LOW_SURROGATE_START = 0xDC00
private const val SURROGATE_BITS = 10
private const val SURROGATE_MASK = 0x3FF
