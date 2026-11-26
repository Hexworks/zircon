package org.hexworks.zircon.compose.tileset

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import org.hexworks.zircon.api.data.CharacterTile
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Tile
import org.hexworks.zircon.api.graphics.nerd.codePointToString
import org.hexworks.zircon.api.resource.TilesetResource
import org.hexworks.zircon.api.resource.loadBytes
import org.hexworks.zircon.compose.FrameData
import org.hexworks.zircon.compose.shader.AtlasInfo

/**
 * A monospace TrueType font turned into a glyph atlas on demand: the first time a
 * character is drawn it is rasterized (white on transparent) into the next free cell of
 * the atlas, and the atlas version bumps so the shader re-uploads it. The atlas starts small
 * and doubles its rows when it fills up, up to [MAX_ROWS]: an icon picker scrolling through
 * the Nerd Font sets draws thousands of glyphs, ordinary text a few dozen. The box drawing and
 * block element glyphs are drawn in code instead ([BoxDrawing]), so borders and shadows
 * join whatever the font's own cell looks like.
 */
public class TrueTypeTileset(resource: TilesetResource) : ComposeTileset(resource) {

    private var atlasId: Int = FrameData.NO_ATLAS
    private var atlas: ImageBitmap? = null
    private var version = 0
    private var rows = INITIAL_ROWS
    private val slots = HashMap<Int, Int>()
    private val density = Density(1f)
    private lateinit var style: TextStyle
    private lateinit var measurer: TextMeasurer

    override suspend fun load() {
        if (loaded) return
        val family = fontFamilyFromBytes(resource.path.substringAfterLast('/'), resource.loadBytes())
        measurer = createTextMeasurer()
        // Size by the cell height, then shrink until a wide glyph and its line height fit the
        // slot: a glyph that spills over would land in the neighbouring slots of the atlas.
        val nominal = pixelAligned(TextStyle(fontFamily = family, fontSize = (height * FONT_SIZE_RATIO).sp, color = Color.White))
        val probe = measurer.measure(PROBE_TEXT, nominal, density = density).size
        val fit = minOf(1f, width.toFloat() / probe.width, height.toFloat() / probe.height)
        style = nominal.copy(fontSize = (height * FONT_SIZE_RATIO * fit).sp)
        atlas = ImageBitmap(COLUMNS * width, rows * height)
        atlasId = putAtlas(AtlasInfo(atlas!!, width, height, version))
        loaded = true
    }

    override fun drawTile(tile: Tile, context: FrameData, position: Position) {
        val characterTile = tile as? CharacterTile ?: return
        if (!loaded) {
            context.writeBackground(position, characterTile.backgroundColor)
            return
        }
        val slot = slotFor(characterTile.codePoint)
        context.writeGlyph(
            position = position,
            atlasId = atlasId,
            slotX = slot % COLUMNS,
            slotY = slot / COLUMNS,
            foreground = characterTile.foregroundColor,
            background = characterTile.backgroundColor,
        )
    }

    private fun slotFor(codePoint: Int): Int = slots[codePoint] ?: rasterize(codePoint)

    private fun rasterize(codePoint: Int): Int {
        // Past the last slot every new glyph shares it: wrong glyphs instead of a crash.
        val slot = slots.size.coerceAtMost(COLUMNS * MAX_ROWS - 1)
        slots[codePoint] = slot
        if (slot >= COLUMNS * rows) grow()
        if (codePoint == ' '.code) return slot
        // Box drawing and block elements are all below U+FFFF.
        val char = if (codePoint <= Char.MAX_VALUE.code) codePoint.toChar() else null
        val image = atlas ?: return slot
        val slotLeft = (slot % COLUMNS * width).toFloat()
        val slotTop = (slot / COLUMNS * height).toFloat()
        val boxGlyph = char?.takeIf { BoxDrawing.handles(it) }
        val layout = if (boxGlyph != null) null else measurer.measure(codePointToString(codePoint), style, density = density)
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(image.width.toFloat(), image.height.toFloat())) {
            // Clipped to the slot: whatever still overhangs must not bleed into other glyphs.
            clipRect(slotLeft, slotTop, slotLeft + width, slotTop + height) {
                if (boxGlyph != null) {
                    with(BoxDrawing) { drawBoxGlyph(boxGlyph, slotLeft.toInt(), slotTop.toInt(), width, height) }
                } else if (layout != null) {
                    // Whole pixels: a fractional origin smears every stem over two columns.
                    val x = slotLeft + (width - layout.size.width) / 2
                    val y = slotTop + (height - layout.size.height) / 2
                    drawText(layout, topLeft = Offset(x, y))
                }
            }
        }
        version++
        putAtlas(AtlasInfo(image, width, height, version), atlasId)
        return slot
    }

    /** Doubles the rows of the atlas, keeping every slot where it is. */
    private fun grow() {
        val old = atlas ?: return
        rows = (rows * 2).coerceAtMost(MAX_ROWS)
        val grown = ImageBitmap(COLUMNS * width, rows * height)
        Canvas(grown).drawImage(old, Offset.Zero, Paint())
        atlas = grown
    }

    private companion object {
        const val COLUMNS = 64
        const val INITIAL_ROWS = 16

        /** A slot's column and row travel to the shader as one byte each. */
        const val MAX_ROWS = 256
        const val FONT_SIZE_RATIO = 1.0f
        const val PROBE_TEXT = "W"
    }
}

/**
 * Loads a font from its bytes; platform-specific because font parsing is.
 */
internal expect fun fontFamilyFromBytes(name: String, bytes: ByteArray): FontFamily

/**
 * [style] rasterized for a glyph atlas drawn 1:1 on screen: full hinting and glyphs on whole
 * pixels. The platform default (slight hinting, subpixel positioning) suits text that is
 * laid out freely, but blurs a glyph that always sits at the same spot of its cell, and pixel
 * fonts (Gohu, Terminess, BigBlueTerm) lose their pixel grid with it.
 */
internal expect fun pixelAligned(style: TextStyle): TextStyle

/**
 * A text measurer with the platform's default font resolver, usable outside composition.
 */
internal expect fun createTextMeasurer(): TextMeasurer
