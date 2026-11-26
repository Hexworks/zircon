package org.hexworks.zircon.internal.resource

import org.hexworks.zircon.api.behavior.HasTitle
import org.hexworks.zircon.api.resource.ResourceType
import org.hexworks.zircon.api.resource.TilesetResource

/**
 * The bundled Nerd Fonts: the "Nerd Font Mono" Regular cut of each family from Nerd Fonts
 * v3.5.1 (https://www.nerdfonts.com), whose icons are one cell wide. The font files ship in
 * the `zircon.fonts` module, which has to be installed (`NerdFonts.install()`) before one of
 * these is loaded. Every font is narrow: a cell is half as wide as it is tall.
 *
 * Each font keeps its own license, next to the files in `nerd_fonts/licenses`.
 */
@Suppress("SpellCheckingInspection")
public enum class BuiltInNerdFontResource(
    private val fileName: String,
    override val title: String,
) : HasTitle {

    BIG_BLUE_TERM("big_blue_term.ttf", "BigBlueTerm"),
    CASKAYDIA_MONO("caskaydia_mono.ttf", "CaskaydiaMono"),
    DEPARTURE_MONO("departure_mono.otf", "DepartureMono"),
    FANTASQUE_SANS_MONO("fantasque_sans_mono.ttf", "FantasqueSansM"),
    FIRA_MONO("fira_mono.otf", "FiraMono"),
    GOHU_FONT("gohu_font.ttf", "GohuFont"),
    IOSEVKA_TERM("iosevka_term.ttf", "IosevkaTerm"),
    JETBRAINS_MONO("jetbrains_mono.ttf", "JetBrainsMono"),
    MONASPACE_ARGON("monaspace_argon.otf", "Monaspace Argon"),
    MONASPACE_KRYPTON("monaspace_krypton.otf", "Monaspace Krypton"),
    MONASPACE_NEON("monaspace_neon.otf", "Monaspace Neon"),
    MONASPACE_RADON("monaspace_radon.otf", "Monaspace Radon"),
    MONASPACE_XENON("monaspace_xenon.otf", "Monaspace Xenon"),
    MONOID("monoid.ttf", "Monoid"),
    OPEN_DYSLEXIC_MONO("open_dyslexic_mono.otf", "OpenDyslexicM"),
    OVERPASS_MONO("overpass_mono.otf", "OverpassM"),
    PROGGY_CLEAN("proggy_clean.ttf", "ProggyClean"),
    REC_MONO("rec_mono.ttf", "RecMono"),
    ROBOTO_MONO("roboto_mono.ttf", "RobotoMono"),
    SAUCE_CODE_PRO("sauce_code_pro.ttf", "SauceCodePro"),
    SHURE_TECH_MONO("shure_tech_mono.ttf", "ShureTechMono"),
    TERMINESS("terminess.ttf", "Terminess");

    public fun toTilesetResource(height: Int): TilesetResource = TrueTypeTilesetResource(
        path = "$FONTS_DIR/$fileName",
        width = height / 2,
        height = height,
        resourceType = ResourceType.PROJECT,
        title = "$title Nerd Font",
    )

    public companion object {
        public const val FONTS_DIR: String = "/nerd_fonts"
    }
}
