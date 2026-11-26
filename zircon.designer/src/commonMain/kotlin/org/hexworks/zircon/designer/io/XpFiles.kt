package org.hexworks.zircon.designer.io

import org.hexworks.zircon.api.CP437TilesetResources
import org.hexworks.zircon.api.builder.data.characterTile
import org.hexworks.zircon.api.builder.data.withStyleSet
import org.hexworks.zircon.api.builder.graphics.tileGraphics
import org.hexworks.zircon.api.data.CharacterTile
import org.hexworks.zircon.api.loadREXFile
import org.hexworks.zircon.api.saveREXFile
import org.hexworks.zircon.designer.model.Cell
import org.hexworks.zircon.designer.model.Mockup

/**
 * [mockup] as the bytes of a REXPaint `.xp` file with one layer. Empty cells are
 * REXPaint's transparent cells. The font is not part of the format.
 */
fun mockupToXp(mockup: Mockup): ByteArray {
    val graphics = tileGraphics {
        size = mockup.size
        tileset = ANY_TILESET
        tiles = mockup.paintedCells().mapValues { (_, cell) ->
            characterTile {
                codePoint = cell.codePoint
                withStyleSet {
                    foregroundColor = cell.foreground
                    backgroundColor = cell.background
                }
            }
        }
    }
    return saveREXFile(listOf(graphics))
}

/**
 * Reads the bytes of an `.xp` file into a mockup. The designer has one layer, so the
 * layers of the file are flattened: a cell shows the topmost layer that painted it.
 */
fun mockupFromXp(bytes: ByteArray): Mockup {
    val layers = loadREXFile(bytes).toLayerList(ANY_TILESET)
    require(layers.isNotEmpty()) { "The file has no layers" }
    val mockup = Mockup(layers.first().size)
    for (layer in layers) {
        for ((position, tile) in layer.tiles) {
            if (tile is CharacterTile) {
                mockup[position] = Cell(codePoint = tile.codePoint, foreground = tile.foregroundColor, background = tile.backgroundColor)
            }
        }
    }
    return mockup
}

// Tile graphics need a tileset; which one does not matter for reading and writing cells.
private val ANY_TILESET = CP437TilesetResources.rexPaint16x16()
