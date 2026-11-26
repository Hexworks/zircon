package org.hexworks.zircon.designer.desktop

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.use
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.uievent.KeyCode
import org.hexworks.zircon.api.uievent.KeyboardEvent
import org.hexworks.zircon.api.uievent.KeyboardEventType
import org.hexworks.zircon.api.uievent.UIEventPhase
import org.hexworks.zircon.compose.TileGridView
import org.hexworks.zircon.designer.glyph.FontType
import org.hexworks.zircon.designer.io.MockupStorage
import org.hexworks.zircon.designer.ui.DesignerSession
import org.hexworks.zircon.designer.ui.designerScreen
import org.hexworks.zircon.designer.ui.gridSizeFor
import org.hexworks.zircon.internal.grid.InternalTileGrid
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/**
 * The designer in a headless Compose scene, with the real fonts and glyph tables and real
 * pointer events. Every test leaves a screenshot in `build/designer/` for inspection.
 */
@OptIn(ExperimentalComposeUiApi::class)
class DesignerAppTest {

    private val session = DesignerSession(object : MockupStorage {
        override fun read(path: String): ByteArray = error("No such file: $path")
        override fun write(path: String, bytes: ByteArray) = Unit
    })

    @Test
    fun pickingAGlyphAndClickingTheCanvasPaintsIt() = inScene("painted") { scene ->
        val firstGlyph = session.catalogFor(FontType.NERD).categories.first().glyphs.first()

        scene.click(FIRST_GLYPH)
        scene.click(CANVAS_CORNER)

        session.brush.codePoint shouldBe firstGlyph.codePoint
        session.editor.mockup.paintedCells().values.map { it.codePoint } shouldBe listOf(firstGlyph.codePoint)
    }

    @Test
    fun aRightClickErasesWhatWasPainted() = inScene("erased") { scene ->
        scene.click(CANVAS_CORNER)

        scene.click(CANVAS_CORNER, PointerButton.Secondary)

        session.editor.mockup.paintedCells() shouldBe emptyMap()
    }

    /** Not an assertion on pixels: the screenshots show the glyphs above `U+FFFF` and a dialog. */
    @Test
    fun showsTheMaterialDesignIconsAndTheSaveDialog() {
        session.search = "account"
        inScene("material-design-and-dialog") { _ ->
            val grid = shownGrid
            grid.process(KeyboardEvent(KeyboardEventType.KEY_PRESSED, KeyCode.KEY_S, "", ctrlDown = true), UIEventPhase.TARGET)

            session.catalogFor(FontType.NERD).search("account").map { it.name }.contains("Material Design") shouldBe true
        }
    }

    /** For the eye as well: the screenshot shows the two size fields of the dialog. */
    @Test
    fun showsTheNewMockupDialog() = inScene("new-mockup-dialog") { _ ->
        shownGrid.process(KeyboardEvent(KeyboardEventType.KEY_PRESSED, KeyCode.KEY_N, "", ctrlDown = true), UIEventPhase.TARGET)

        session.editor.mockup.size shouldBe Size(60, 30)
    }

    private lateinit var shownGrid: InternalTileGrid
    private var time = 0L

    private fun inScene(screenshot: String, test: (ImageComposeScene) -> Unit) {
        installResources()
        val shown = runBlocking { designerScreen(gridSizeFor(session.tileSize, WIDTH, HEIGHT), session) }
        shownGrid = shown.grid as InternalTileGrid
        ImageComposeScene(width = WIDTH, height = HEIGHT) { TileGridView(shown.grid) }.use { scene ->
            scene.frames(5)
            try {
                test(scene)
            } finally {
                scene.frames(5)
                val png = checkNotNull(scene.render(nanoTime = time).encodeToData(EncodedImageFormat.PNG)).bytes
                File("build/designer").apply { mkdirs() }.resolve("$screenshot.png").writeBytes(png)
            }
        }
    }

    private fun ImageComposeScene.frames(count: Int) = repeat(count) {
        render(nanoTime = time)
        time += FRAME_NANOS
    }

    private fun ImageComposeScene.click(cell: Position, button: PointerButton = PointerButton.Primary) {
        val at = Offset((cell.x + 0.5f) * session.tileSize.width, (cell.y + 0.5f) * session.tileSize.height)
        sendPointerEvent(PointerEventType.Move, at)
        frames(1)
        sendPointerEvent(PointerEventType.Press, at, button = button)
        frames(1)
        sendPointerEvent(PointerEventType.Release, at, button = button)
        frames(3)
    }

    private companion object {
        const val WIDTH = 1600
        const val HEIGHT = 900
        const val FRAME_NANOS = 16_000_000L

        // Below the toolbar, inside the sidebar's box, under the selectors and the first header.
        val FIRST_GLYPH = Position(1, 7)

        // The 60x30 mockup is centered in the canvas of a 160x45 grid.
        val CANVAS_CORNER = Position(53, 7)
    }
}
