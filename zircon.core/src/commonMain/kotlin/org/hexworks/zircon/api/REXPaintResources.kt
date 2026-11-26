package org.hexworks.zircon.api

import org.hexworks.zircon.api.color.Color.Companion.create as color
import org.hexworks.zircon.api.resource.Resource
import org.hexworks.zircon.api.resource.ResourceType
import org.hexworks.zircon.api.resource.loadBytes
import org.hexworks.zircon.api.resource.REXPaintResource
import org.hexworks.zircon.internal.util.compression.Gzip
import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.data.CharacterTile
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Tile
import org.hexworks.zircon.api.graphics.TileGraphics
import org.hexworks.zircon.internal.util.CP437IndexOrNull
import org.hexworks.zircon.internal.util.convertCp437toUnicode
import org.hexworks.zircon.internal.util.io.ByteReader
import org.hexworks.zircon.internal.util.io.ByteWriter
import org.hexworks.zircon.internal.util.rex.REX_TRANSPARENT_BACKGROUND
import org.hexworks.zircon.internal.util.rex.REXCell
import org.hexworks.zircon.internal.util.rex.REXFile
import org.hexworks.zircon.internal.util.rex.REXLayer

// -----------------------------------------------------------------
// Appendix B: .xp Format Specification (and Import Libraries)
// -----------------------------------------------------------------
//
// If you are making a console/grid-based game with ASCII graphics, such as a traditional roguelike, by importing .xp files directly you will save both development time
// and huge amounts of space due to the highly compressed format (even smaller than PNGs of the same image/dimensions). This is the original intent behind REXPaint's design:
// a tool for drawing lots of ASCII art or maps for use in roguelikes.
//
// The .xp files are deflated with zlib (specifically they are gzipped files created via gzofstream); once decompressed the format is binary, and data is stored in the following
// order (bit size in parenthesis, 32 referring to integers and 8 to unsigned chars):
//
//  #-----xp format version (32)
// A-----number of layers (32)
//  /----image width (32)
//  |    image height (32)
//  |  /-ASCII code (32) (little-endian!)
// B|  | foreground color red (8)
//  |  | foreground color green (8)
//  |  | foreground color blue (8)
//  | C| background color red (8)
//  |  | background color green (8)
//  \--\-background color blue (8)

// The file begins with the internal .xp format version number, You can ignore this value, as it is only used by REXPaint itself (in case future changes to the format are required).
// Note that because pre-R9 versions of REXPaint did not include an .xp version number, it's actually stored as a negative value to differentiate old image files
// (which begin with a positive layer count) in order to detect and automatically update them.

// The actual image data begins with A, the number of image layers (always a number from 1 to 9 in the current version), followed by a section B for each layer
// (the image width/height is stored for every layer due to the method of serialization used, but will always be the same values for every layer).

// Section C is then repeated for each cell in the image, storing the image's 2D matrix in 1D array format. I.e., the length of that matrix would equal width*height,
// and if you need them you can get the x-value with "index/height", and y-value with "index%height" (my own matrix class stores its data in a 1D array so I just read all the cells straight in).
// Note that this means the image data happens to be stored in column-major order!

// One thing to remember about directly reading .xp files is that undrawn (empty) cells on any layer (even the base layer) are considered transparent,
// which is identified by the background color 255,0,255.
// Thus to rebuild the image as seen in REXPaint, always first test a cell's background color and skip drawing those cells which are transparent, while converting any visible
// (i.e., non-covered) transparent cells on the lowest layer to black.

// If you don't like working with binary, an alternative is to export images to one of the available text-based formats: TXT, CSV, or XML (see Appendix E).

/**
 * Loads a REXPaint file using the given [Resource].
 */
public suspend fun loadREXFile(resource: Resource): REXPaintResource {
    return loadREXFile(resource.loadBytes())
}

/**
 * Loads a REXPaint file from the given path.
 */
public suspend fun loadREXFile(path: String, resourceType: ResourceType = ResourceType.FILESYSTEM): REXPaintResource {
    return loadREXFile(Resource.create(path, resourceType))
}

/**
 * Loads a REXPaint file from the given [ByteArray]. The bytes may be the gzip stream
 * exactly as REXPaint writes it, or an already decompressed `.xp` payload.
 */
public fun loadREXFile(source: ByteArray): REXPaintResource {
    val raw = if (Gzip.isGzip(source)) Gzip.decompress(source) else source
    return REXPaintResource(raw.toREXFile())
}

/**
 * Saves [layers] as a REXPaint `.xp` file and returns its bytes, which [loadREXFile] reads
 * back. All layers must have the same size; REXPaint itself opens at most nine.
 *
 * What a cell holds:
 * - A [CharacterTile] with a background: its glyph and colors. A transparent background
 *   under a visible glyph is written as black, since the format has no such cell.
 * - Anything else (no tile, a tile that is not a character tile, a blank transparent tile):
 *   REXPaint's transparent cell, which [loadREXFile] skips.
 *
 * A glyph of Code Page 437 is written as its CP437 index, as REXPaint does. Any other
 * glyph (a Nerd Font icon for example) is written as its Unicode code point: Zircon reads
 * it back, REXPaint shows a wrong glyph for it. The exception are the code points below
 * 256 that are not in Code Page 437 (`©` for example): they would be read as a CP437
 * index, so they are written as `?`.
 */
public fun saveREXFile(layers: List<TileGraphics>): ByteArray {
    require(layers.isNotEmpty()) { "A REXPaint file needs at least one layer" }
    val size = layers.first().size
    require(layers.all { it.size == size }) { "All layers of a REXPaint file must have the same size" }

    val out = ByteWriter(XP_HEADER_SIZE + layers.size * (XP_LAYER_HEADER_SIZE + size.width * size.height * XP_CELL_SIZE))
    out.writeIntLE(XP_VERSION)
    out.writeIntLE(layers.size)
    for (layer in layers) {
        out.writeIntLE(size.width)
        out.writeIntLE(size.height)
        // Column-major, like the reader.
        for (x in 0 until size.width) {
            for (y in 0 until size.height) {
                out.writeRexCell(layer.getTileAtOrNull(Position(x, y)))
            }
        }
    }
    return Gzip.compress(out.toByteArray())
}

private fun ByteWriter.writeRexCell(tile: Tile?) {
    val character = tile as? CharacterTile
    val isBlank = character == null || character.codePoint == ' '.code || character.foregroundColor.isTransparent
    if (character == null || (character.backgroundColor.isTransparent && isBlank)) {
        writeIntLE(0)
        writeColor(XP_BLACK)
        writeColor(REX_TRANSPARENT_BACKGROUND)
        return
    }
    writeIntLE(if (character.foregroundColor.isTransparent) ' '.code else character.codePoint.codePointToXpCode())
    writeColor(if (character.foregroundColor.isTransparent) XP_BLACK else character.foregroundColor)
    writeColor(if (character.backgroundColor.isTransparent) XP_BLACK else character.backgroundColor)
}

private fun ByteWriter.writeColor(color: Color) {
    writeUByte(color.red)
    writeUByte(color.green)
    writeUByte(color.blue)
}

private fun Int.codePointToXpCode(): Int {
    val cp437Index = if (this <= Char.MAX_VALUE.code) toChar().CP437IndexOrNull() else null
    return when {
        cp437Index != null -> cp437Index
        this < CP437_SIZE -> '?'.code
        else -> this
    }
}

/**
 * Factory method for [REXFile]. It takes an uncompressed [ByteArray] argument and reads out the REX Paint
 * [REXFile] object as defined in the <a href="http://www.gridsagegames.com/rexpaint/manual.txt">REX
 * Paint manual</a>.
 */
internal fun ByteArray.toREXFile(): REXFile {
    val stream = ByteReader(this)

    val version = stream.readIntLE()
    val numberOfLayers = stream.readIntLE()

    return REXFile(
        version = version,
        numberOfLayers = numberOfLayers,
        layers = 0.until(numberOfLayers).map {
            stream.nextRexLayer()
        }
    )
}

internal fun ByteReader.nextRexLayer(): REXLayer {
    val width = readIntLE()
    val height = readIntLE()
    return REXLayer(
        width = width,
        height = height,
        cells = 0.until(width*height).map {
            nextRexCell()
        }
    )
}

internal fun ByteReader.nextRexCell(): REXCell {
    return REXCell(
        codePoint = readIntLE().xpCodeToCodePoint(),
        foregroundColor = color(readUByte(), readUByte(), readUByte()),
        backgroundColor = color(readUByte(), readUByte(), readUByte())
    )
}

/**
 * REXPaint writes the CP437 index of a glyph. Zircon also saves glyphs that are not in
 * Code Page 437 (see [saveREXFile]), as their Unicode code point; those are all above
 * the 256 indices, so the two cannot be mixed up.
 */
private fun Int.xpCodeToCodePoint(): Int = when {
    this in 0 until CP437_SIZE -> convertCp437toUnicode().code
    this in CP437_SIZE..MAX_CODE_POINT -> this
    else -> ' '.code
}

// Negative since REXPaint R9, to tell the file from the older ones that start with the layer count.
private const val XP_VERSION = -1
private const val XP_HEADER_SIZE = 8
private const val XP_LAYER_HEADER_SIZE = 8
private const val XP_CELL_SIZE = 10
private val XP_BLACK = color(0, 0, 0)
private const val CP437_SIZE = 256
private const val MAX_CODE_POINT = 0x10FFFF
