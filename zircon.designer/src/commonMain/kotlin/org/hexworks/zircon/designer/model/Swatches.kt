package org.hexworks.zircon.designer.model

import org.hexworks.zircon.api.Palettes
import org.hexworks.zircon.api.color.ANSIColor
import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.color.palette.ansi.DefaultAnsiPalette
import org.hexworks.zircon.api.component.theme.PaletteKey

/** A named row of colors the color picker offers. */
data class SwatchGroup(val name: String, val colors: List<Color>)

/**
 * The colors the picker offers without typing a hex value: the sixteen ANSI colors and the
 * distinct colors of every palette bundled with Zircon.
 */
fun bundledSwatches(): List<SwatchGroup> {
    val ansi = SwatchGroup("ANSI", ANSIColor.entries.map { DefaultAnsiPalette[it] }.filterNot { it.isTransparent }.distinct())
    val palettes = Palettes.all().map { palette ->
        SwatchGroup(palette.name, PaletteKey.entries.map { palette[it] }.filterNot { it.isTransparent }.distinct())
    }
    return listOf(ansi) + palettes
}

/** The color as `#RRGGBB`. */
fun Color.toHex(): String = "#" + listOf(red, green, blue).joinToString("") { it.toString(HEX).padStart(2, '0') }.uppercase()

/** The color written as `#RRGGBB` or `RRGGBB`, or `null` when [text] is not one. */
fun colorFromHexOrNull(text: String): Color? {
    val digits = text.trim().removePrefix("#")
    if (digits.length != HEX_DIGITS || digits.any { it.digitToIntOrNull(HEX) == null }) return null
    val (red, green, blue) = digits.chunked(2).map { it.toInt(HEX) }
    return Color.create(red, green, blue)
}

private const val HEX = 16
private const val HEX_DIGITS = 6
