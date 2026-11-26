package org.hexworks.zircon.designer.glyph

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.hexworks.zircon.api.graphics.nerd.CodiconsGlyphs
import org.hexworks.zircon.api.graphics.nerd.CustomGlyphs
import org.hexworks.zircon.api.graphics.nerd.DeviconsGlyphs
import org.hexworks.zircon.api.graphics.nerd.ExtraGlyphs
import org.hexworks.zircon.api.graphics.nerd.FontAwesomeExtensionGlyphs
import org.hexworks.zircon.api.graphics.nerd.FontAwesomeGlyphs
import org.hexworks.zircon.api.graphics.nerd.IecPowerGlyphs
import org.hexworks.zircon.api.graphics.nerd.IndentGlyphs
import org.hexworks.zircon.api.graphics.nerd.IndentationGlyphs
import org.hexworks.zircon.api.graphics.nerd.LinuxGlyphs
import org.hexworks.zircon.api.graphics.nerd.MaterialDesignGlyphs
import org.hexworks.zircon.api.graphics.nerd.OcticonsGlyphs
import org.hexworks.zircon.api.graphics.nerd.PomiconsGlyphs
import org.hexworks.zircon.api.graphics.nerd.PowerlineExtraGlyphs
import org.hexworks.zircon.api.graphics.nerd.PowerlineGlyphs
import org.hexworks.zircon.api.graphics.nerd.SetiUiGlyphs
import org.hexworks.zircon.api.graphics.nerd.WeatherGlyphs
import org.hexworks.zircon.internal.util.CP437_METADATA
import java.io.File
import kotlin.test.Test

/**
 * The glyph tables in `resources/files/glyphs` are data files written once from core's
 * glyph sets. These tests fail when core gains glyphs the tables do not list.
 */
class GlyphTablesTest {

    private val nerd = GlyphCatalog.parse(File("resources/files/glyphs/nerd_glyphs.tsv").readText())
    private val cp437 = GlyphCatalog.parse(File("resources/files/glyphs/cp437_glyphs.tsv").readText())

    @Test
    fun theCp437TableListsEveryVisibleGlyphOfTheCodePage() {
        val listed = cp437.categories.flatMap { it.glyphs }.map { it.codePoint }.toSet()
        val invisible = setOf(SPACE, NO_BREAK_SPACE)

        listed shouldBe CP437_METADATA.keys.map { it.code }.toSet() - invisible
    }

    @Test
    fun everyGlyphOfTheCp437TableHasAName() {
        cp437.categories.flatMap { it.glyphs }.filter { it.name.isBlank() }.shouldBeEmpty()
    }

    @Test
    fun theNerdTableListsEveryCodePointOfCoresGlyphSets() {
        val listed = nerd.categories.flatMap { it.glyphs }.map { it.codePoint }.toSet()
        val enumSets = listOf(
            CodiconsGlyphs.entries.map { it.codePoint },
            CustomGlyphs.entries.map { it.codePoint },
            DeviconsGlyphs.entries.map { it.codePoint },
            ExtraGlyphs.entries.map { it.codePoint },
            FontAwesomeExtensionGlyphs.entries.map { it.codePoint },
            FontAwesomeGlyphs.entries.map { it.codePoint },
            IecPowerGlyphs.entries.map { it.codePoint },
            IndentGlyphs.entries.map { it.codePoint },
            IndentationGlyphs.entries.map { it.codePoint },
            LinuxGlyphs.entries.map { it.codePoint },
            OcticonsGlyphs.entries.map { it.codePoint },
            PomiconsGlyphs.entries.map { it.codePoint },
            PowerlineExtraGlyphs.entries.map { it.codePoint },
            PowerlineGlyphs.entries.map { it.codePoint },
            SetiUiGlyphs.entries.map { it.codePoint },
            WeatherGlyphs.entries.map { it.codePoint },
        ).flatten()

        (enumSets.toSet() - listed).shouldBeEmpty()
    }

    /** The Material Design set is a sealed class of objects, too large for an enum. */
    @Test
    fun theNerdTableListsEveryMaterialDesignGlyph() {
        val listed = nerd.categories.single { it.name == "Material Design" }.glyphs.map { it.codePoint }.toSet()
        val inCore = MaterialDesignGlyphs::class.java.declaredClasses
            .mapNotNull { it.fields.firstOrNull { field -> field.name == "INSTANCE" }?.get(null) as? MaterialDesignGlyphs }
            .map { it.codePoint }
            .toSet()

        inCore.size shouldBe MATERIAL_DESIGN_GLYPHS
        (inCore - listed).shouldBeEmpty()
    }

    private companion object {
        const val MATERIAL_DESIGN_GLYPHS = 6880
        const val SPACE = 0x20
        const val NO_BREAK_SPACE = 0xA0
    }
}
