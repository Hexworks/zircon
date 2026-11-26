package org.hexworks.zircon.api

import org.hexworks.zircon.api.resource.TilesetResource
import org.hexworks.zircon.internal.resource.BuiltInNerdFontResource

/**
 * The bundled Nerd Fonts (https://www.nerdfonts.com), patched with the Nerd Font icons and
 * with the box drawing and block element glyphs the neobrutalism theme draws with. Each one
 * is the "Nerd Font Mono" Regular cut, and every cell is half as wide as it is tall, so
 * [height] should be even.
 *
 * The font files are in the `zircon.fonts` module: add it as a dependency and call
 * `NerdFonts.install()` once before a grid uses one of these. Only icons in the Basic
 * Multilingual Plane can be drawn, since a tile holds one `Char`; that leaves out the
 * Material Design set (U+F0001 and up).
 */
@Suppress("SpellCheckingInspection")
public object NerdFontResources {

    /** Big Blue Terminal (the Plus cut), after the DOS-era terminal fonts. CC BY-SA 4.0. */
    public fun bigBlueTerm(height: Int): TilesetResource = BuiltInNerdFontResource.BIG_BLUE_TERM.toTilesetResource(height)

    /** Cascadia Mono, Microsoft's terminal font. OFL. */
    public fun caskaydiaMono(height: Int): TilesetResource = BuiltInNerdFontResource.CASKAYDIA_MONO.toTilesetResource(height)

    /** Departure Mono, a pixel font. OFL. */
    public fun departureMono(height: Int): TilesetResource = BuiltInNerdFontResource.DEPARTURE_MONO.toTilesetResource(height)

    /** Fantasque Sans Mono, a handwriting-flavored font. OFL. */
    public fun fantasqueSansMono(height: Int): TilesetResource =
        BuiltInNerdFontResource.FANTASQUE_SANS_MONO.toTilesetResource(height)

    /** Fira Mono, Mozilla's monospace font. OFL. */
    public fun firaMono(height: Int): TilesetResource = BuiltInNerdFontResource.FIRA_MONO.toTilesetResource(height)

    /** Gohu (the Unicode 14px cut), a bitmap font. WTFPL. */
    public fun gohuFont(height: Int): TilesetResource = BuiltInNerdFontResource.GOHU_FONT.toTilesetResource(height)

    /** Iosevka Term, a narrow font with the widest glyph coverage of the set. OFL. */
    public fun iosevkaTerm(height: Int): TilesetResource = BuiltInNerdFontResource.IOSEVKA_TERM.toTilesetResource(height)

    /** JetBrains Mono. OFL. */
    public fun jetBrainsMono(height: Int): TilesetResource = BuiltInNerdFontResource.JETBRAINS_MONO.toTilesetResource(height)

    /** Monaspace Argon, GitHub's humanist sans. OFL. */
    public fun monaspaceArgon(height: Int): TilesetResource = BuiltInNerdFontResource.MONASPACE_ARGON.toTilesetResource(height)

    /** Monaspace Krypton, GitHub's mechanical sans. OFL. */
    public fun monaspaceKrypton(height: Int): TilesetResource =
        BuiltInNerdFontResource.MONASPACE_KRYPTON.toTilesetResource(height)

    /** Monaspace Neon, GitHub's neo-grotesque sans. OFL. */
    public fun monaspaceNeon(height: Int): TilesetResource = BuiltInNerdFontResource.MONASPACE_NEON.toTilesetResource(height)

    /** Monaspace Radon, GitHub's handwriting font. OFL. */
    public fun monaspaceRadon(height: Int): TilesetResource = BuiltInNerdFontResource.MONASPACE_RADON.toTilesetResource(height)

    /** Monaspace Xenon, GitHub's slab serif. OFL. */
    public fun monaspaceXenon(height: Int): TilesetResource = BuiltInNerdFontResource.MONASPACE_XENON.toTilesetResource(height)

    /** Monoid. MIT / OFL. */
    public fun monoid(height: Int): TilesetResource = BuiltInNerdFontResource.MONOID.toTilesetResource(height)

    /** OpenDyslexic Mono, shaped for readers with dyslexia. Bitstream Vera license. */
    public fun openDyslexicMono(height: Int): TilesetResource =
        BuiltInNerdFontResource.OPEN_DYSLEXIC_MONO.toTilesetResource(height)

    /** Overpass Mono, after the Highway Gothic road signs. OFL. */
    public fun overpassMono(height: Int): TilesetResource = BuiltInNerdFontResource.OVERPASS_MONO.toTilesetResource(height)

    /** ProggyClean, a bitmap programming font. MIT. */
    public fun proggyClean(height: Int): TilesetResource = BuiltInNerdFontResource.PROGGY_CLEAN.toTilesetResource(height)

    /** Rec Mono (the Linear cut of Recursive). OFL. */
    public fun recMono(height: Int): TilesetResource = BuiltInNerdFontResource.REC_MONO.toTilesetResource(height)

    /** Roboto Mono. Apache 2.0. */
    public fun robotoMono(height: Int): TilesetResource = BuiltInNerdFontResource.ROBOTO_MONO.toTilesetResource(height)

    /** Source Code Pro, Adobe's monospace font. OFL. */
    public fun sauceCodePro(height: Int): TilesetResource = BuiltInNerdFontResource.SAUCE_CODE_PRO.toTilesetResource(height)

    /** Share Tech Mono. OFL. */
    public fun shureTechMono(height: Int): TilesetResource = BuiltInNerdFontResource.SHURE_TECH_MONO.toTilesetResource(height)

    /** Terminus, a bitmap terminal font. OFL. */
    public fun terminess(height: Int): TilesetResource = BuiltInNerdFontResource.TERMINESS.toTilesetResource(height)

    /** Every bundled Nerd Font at [height]. */
    public fun all(height: Int): List<TilesetResource> = BuiltInNerdFontResource.entries.map { it.toTilesetResource(height) }
}
