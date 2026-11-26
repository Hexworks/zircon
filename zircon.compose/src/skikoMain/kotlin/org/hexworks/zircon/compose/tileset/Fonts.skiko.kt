package org.hexworks.zircon.compose.tileset

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.FontHinting
import androidx.compose.ui.text.FontRasterizationSettings
import androidx.compose.ui.text.FontSmoothing
import androidx.compose.ui.text.PlatformParagraphStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

internal actual fun fontFamilyFromBytes(name: String, bytes: ByteArray): FontFamily =
    FontFamily(Font(identity = name, data = bytes))

internal actual fun createTextMeasurer(): TextMeasurer =
    TextMeasurer(createFontFamilyResolver(), Density(1f), LayoutDirection.Ltr)

@OptIn(ExperimentalTextApi::class)
private val ATLAS_RASTERIZATION = FontRasterizationSettings(
    smoothing = FontSmoothing.AntiAlias,
    hinting = FontHinting.Full,
    subpixelPositioning = false,
    autoHintingForced = false,
)

@OptIn(ExperimentalTextApi::class)
internal actual fun pixelAligned(style: TextStyle): TextStyle =
    style.copy(platformStyle = PlatformTextStyle(null, PlatformParagraphStyle(ATLAS_RASTERIZATION)))
