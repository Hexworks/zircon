package org.hexworks.zircon.examples

import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.resource.TilesetResource
import org.hexworks.zircon.internal.resource.BuiltInCP437TilesetResource.entries as CP437_TILESETS
import org.hexworks.zircon.internal.resource.BuiltInTrueTypeFontResource.entries as TTF_FONTS
import org.hexworks.zircon.internal.resource.BuiltInNerdFontResource.entries as NERD_FONTS
import org.hexworks.zircon.api.Palettes
import org.hexworks.zircon.api.component.theme.ComponentPalette
import org.hexworks.zircon.api.ComponentThemes
import org.hexworks.zircon.api.component.theme.ComponentTheme
import org.hexworks.zircon.api.component.theme.ThemeMode

/**
 * The kinds of tileset the app offers, one selector apart: picking one narrows the tile
 * sizes and tilesets to that kind.
 */
enum class FontType(val label: String) {
    CP437("CP437"),
    RETRO("Retro Fonts"),
    NERD("Nerd Fonts");

    /**
     * The bundled tilesets of this kind with cells of [size]. Kept per size: a font resource
     * is created per call and compares by identity, and the selectors look the selected one
     * up in their value lists, also after a rebuild.
     */
    fun tilesetsFor(size: Size): List<TilesetResource> = bySize.getOrPut(size) {
        when (this) {
            CP437 -> CP437_TILESETS.filter { it.size == size }
            RETRO -> TTF_FONTS.map { it.toTilesetResource(size.height) }.filter { it.width == size.width }
            NERD -> NERD_FONTS.map { it.toTilesetResource(size.height) }.filter { it.width == size.width }
        }
    }

    private val bySize = HashMap<Size, List<TilesetResource>>()

    /** The cell sizes with at least one tileset of this kind, smallest first. */
    val tileSizes: List<Size> by lazy { CANDIDATE_SIZES.filter { tilesetsFor(it).isNotEmpty() } }

    /** The size of this kind closest to [size]: the same height first, then the same width. */
    fun nearestSize(size: Size): Size =
        tileSizes.minBy { kotlin.math.abs(it.height - size.height) * 1000 + kotlin.math.abs(it.width - size.width) }

    companion object {
        /** The kind [tileset] belongs to. */
        fun of(tileset: TilesetResource): FontType = entries.firstOrNull { tileset in it.tilesetsFor(tileset.size) } ?: CP437
    }
}

/**
 * Every cell size the app can offer: the bundled CP437 sheets' and, for the fonts (which
 * render at any height), the 1:2 terminal shapes and the 2:1 shapes of the wide fonts. Bigger
 * cells than [MAX_TILE_HEIGHT] leave too few of them in a window for the app's layout
 * ([MIN_SIZE]).
 */
private val CANDIDATE_SIZES: List<Size> = (
    CP437_TILESETS.map { it.size } +
        listOf(Size(6, 12), Size(8, 16), Size(10, 20), Size(12, 24)) +
        listOf(Size(16, 8), Size(24, 12))
    )
    .filter { it.height <= MAX_TILE_HEIGHT }
    .distinct()
    .sortedWith(compareBy({ it.height }, { it.width }))

/** Every palette the app offers: the bundled ones. */
val PALETTES: List<ComponentPalette> = Palettes.all()

val DEFAULT_PALETTE: ComponentPalette = Palettes.catppuccin()

/**
 * What the palette selector offers: [System], the host's palette (the terminal's own colors,
 * or the light / dark member of the last picked family after the desktop setting), then every
 * bundled palette as a [Fixed] pick.
 */
sealed interface PaletteChoice {
    val name: String

    object System : PaletteChoice {
        override val name: String = "System"
    }

    data class Fixed(val palette: ComponentPalette) : PaletteChoice {
        override val name: String get() = palette.name
    }
}

val PALETTE_CHOICES: List<PaletteChoice> = listOf(PaletteChoice.System) + PALETTES.map { PaletteChoice.Fixed(it) }

/**
 * The light / dark pair [palette] belongs to (Catppuccin Latte / Mocha, Tokyo Night Day /
 * Night, Kanagawa Lotus / Wave, Solarized, Gruvbox, Neobrutalism light / dark), what [PaletteChoice.System] shows
 * where the host has no colors of its own. Catppuccin for anything else.
 */
fun paletteFamilyOf(palette: ComponentPalette): (ThemeMode) -> ComponentPalette = when {
    palette.name.startsWith("Tokyo Night") -> { mode -> Palettes.tokyoNight(mode) }
    palette.name.startsWith("Kanagawa") -> { mode -> Palettes.kanagawa(mode) }
    palette.name.startsWith("Solarized") -> { mode -> Palettes.solarized(mode) }
    palette.name.startsWith("Gruvbox") -> { mode -> Palettes.gruvbox(mode) }
    palette.name.startsWith("Neobrutalism") -> { mode -> Palettes.neobrutalism(mode) }
    else -> { mode -> Palettes.catppuccin(mode) }
}

/** The component themes (shapes) the app offers; the stock look first. */
val COMPONENT_THEMES: List<ComponentTheme> = listOf(ComponentThemes.default(), ComponentThemes.neobrutalism())

/** Every bundled tileset with cells of [size], of every [FontType]. */
fun tilesetsFor(size: Size): List<TilesetResource> = FontType.entries.flatMap { it.tilesetsFor(size) }

private const val MAX_TILE_HEIGHT = 24
