package org.hexworks.zircon.api.builder.data

import org.hexworks.zircon.api.builder.Builder
import org.hexworks.zircon.api.builder.graphics.StyleSetBuilder
import org.hexworks.zircon.api.data.CharacterTile
import org.hexworks.zircon.api.dsl.ZirconDsl
import org.hexworks.zircon.api.graphics.StyleSet
import org.hexworks.zircon.api.resource.TilesetResource

/**
 * Builds [CharacterTile]s.
 * Defaults:
 * - Default character is a space
 * - Default [StyleSet] comes from [StyleSet.defaultStyle]
 */
@ZirconDsl
public class CharacterTileBuilder : Builder<CharacterTile> {

    /**
     * The Unicode code point of the glyph. Set this for glyphs above `U+FFFF` (Nerd Font
     * icons such as Material Design), which a [Char] cannot hold.
     */
    public var codePoint: Int = ' '.code

    /**
     * The glyph as a [Char]; setting it sets [codePoint]. Reads as `U+FFFD` when the code
     * point does not fit into a [Char].
     */
    public var character: Char
        get() = if (codePoint <= Char.MAX_VALUE.code) codePoint.toChar() else '\uFFFD'
        set(value) {
            codePoint = value.code
        }
    public var styleSet: StyleSet = StyleSet.defaultStyle()

    /**
     * The tileset the tile draws with. The default, [TilesetResource.Companion.UNKNOWN], means the
     * tileset of the layer the tile is drawn on.
     */
    public var tileset: TilesetResource = TilesetResource.Companion.UNKNOWN

    override fun build(): CharacterTile {
        return CharacterTile(
            codePoint = codePoint,
            styleSet = styleSet,
            tileset = tileset,
        )
    }

    public operator fun Char.unaryPlus() {
        character = this
    }
}

public fun characterTile(init: CharacterTileBuilder.() -> Unit): CharacterTile {
    return CharacterTileBuilder().apply(init).build()
}

public fun CharacterTileBuilder.withStyleSet(init: StyleSetBuilder.() -> Unit) {
    this.styleSet = StyleSetBuilder().apply(init).build()
}
