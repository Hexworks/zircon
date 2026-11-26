package org.hexworks.zircon.designer.ui

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.runBlocking
import org.hexworks.zircon.api.color.ANSIColor
import org.hexworks.zircon.api.color.palette.ansi.DefaultAnsiPalette
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.resource.Resource
import org.hexworks.zircon.api.resource.ResourceLoader
import org.hexworks.zircon.api.resource.Resources
import org.hexworks.zircon.api.uievent.KeyCode
import org.hexworks.zircon.api.uievent.KeyboardEvent
import org.hexworks.zircon.api.uievent.KeyboardEventType
import org.hexworks.zircon.api.uievent.MouseEvent
import org.hexworks.zircon.api.uievent.MouseEventType
import org.hexworks.zircon.api.uievent.UIEventPhase
import org.hexworks.zircon.designer.glyph.FontType
import org.hexworks.zircon.designer.io.MockupStorage
import org.hexworks.zircon.designer.io.mockupFromXp
import org.hexworks.zircon.designer.model.Brush
import org.hexworks.zircon.internal.grid.InternalTileGrid
import java.io.File
import kotlin.test.Test

/**
 * The designer driven through its grid, the way a renderer feeds it: mouse and keyboard
 * events at grid positions. The positions below are those of the smallest layout
 * ([MIN_SIZE]).
 */
class DesignerScreenTest {

    private val files = HashMap<String, ByteArray>()
    private val session = DesignerSession(object : MockupStorage {
        override fun read(path: String): ByteArray = files[path] ?: error("No such file: $path")
        override fun write(path: String, bytes: ByteArray) {
            files[path] = bytes
        }
    })

    init {
        // The glyph tables next to this module; the launchers have their own loaders.
        Resources.loader = ResourceLoader { resource: Resource ->
            File("resources/files/" + resource.path.trimStart('/')).readBytes()
        }
    }

    private val shown = runBlocking { designerScreen(MIN_SIZE, session) }
    private val grid = shown.grid as InternalTileGrid
    private val firstGlyphs = session.catalogFor(FontType.NERD).categories.first().glyphs

    @Test
    fun clickingAGlyphInTheListMakesItTheBrush() {
        click(glyphInList(2))

        session.brush.codePoint shouldBe firstGlyphs[2].codePoint
    }

    @Test
    fun aLeftClickOnTheCanvasPaintsTheBrush() {
        click(glyphInList(1))

        click(canvasCell(3, 4))

        session.editor.mockup[Position(3, 4)] shouldBe session.brush.paint(null)
        session.editor.mockup.paintedCells().size shouldBe 1
    }

    @Test
    fun draggingPaintsEveryCellOnTheWay() {
        press(canvasCell(2, 2))
        drag(canvasCell(6, 2))
        release(canvasCell(6, 2))

        session.editor.mockup.paintedCells().keys shouldBe (2..6).map { Position(it, 2) }.toSet()
    }

    @Test
    fun aRightClickErasesTheCell() {
        click(canvasCell(3, 4))

        click(canvasCell(3, 4), RIGHT_BUTTON)

        session.editor.mockup[Position(3, 4)] shouldBe null
    }

    @Test
    fun controlZUndoesTheLastStrokeAndControlYRedoesIt() {
        click(canvasCell(3, 4))

        key(KeyCode.KEY_Z, ctrl = true)
        session.editor.mockup[Position(3, 4)] shouldBe null

        key(KeyCode.KEY_Y, ctrl = true)
        session.editor.mockup[Position(3, 4)] shouldBe session.brush.paint(null)
    }

    @Test
    fun typingIntoTheSearchFieldNarrowsTheGlyphList() {
        click(SEARCH_FIELD)
        "smiling".forEach { type(it) }

        click(glyphInList(0))

        session.search shouldBe "smiling"
        session.catalogFor(FontType.NERD).find(session.brush.codePoint)?.name shouldBe "white smiling face"
    }

    @Test
    fun aLeftClickOnASwatchSetsTheForegroundAndARightClickTheBackground() {
        click(swatch(1))
        click(swatch(2), RIGHT_BUTTON)

        session.brush.foreground shouldBe DefaultAnsiPalette[ANSIColor.RED]
        session.brush.background shouldBe DefaultAnsiPalette[ANSIColor.GREEN]
    }

    @Test
    fun xSwapsTheColorsOfTheBrush() {
        key(KeyCode.KEY_X, text = "x")

        session.brush.foreground shouldBe Brush.DEFAULT_BACKGROUND
        session.brush.background shouldBe Brush.DEFAULT_FOREGROUND
    }

    @Test
    fun xTypedIntoTheSearchFieldDoesNotSwapTheColors() {
        click(SEARCH_FIELD)

        type('x')

        session.search shouldBe "x"
        session.brush.foreground shouldBe Brush.DEFAULT_FOREGROUND
    }

    @Test
    fun withPickOnAClickTakesTheGlyphAndColorsOfTheCell() {
        click(swatch(1))
        click(glyphInList(3))
        click(canvasCell(0, 0))
        click(glyphInList(0))
        click(swatch(4))

        click(PICK_TOGGLE)
        click(canvasCell(0, 0))

        session.brush.codePoint shouldBe firstGlyphs[3].codePoint
        session.brush.foreground shouldBe DefaultAnsiPalette[ANSIColor.RED]
        session.editor.mockup.paintedCells().size shouldBe 1
    }

    @Test
    fun controlSAsksForAPathAndEnterSavesTheMockupThere() {
        click(canvasCell(3, 4))

        key(KeyCode.KEY_S, ctrl = true)
        key(KeyCode.ENTER)

        mockupFromXp(checkNotNull(files["mockup.xp"])).paintedCells() shouldBe session.editor.mockup.paintedCells()
        session.editor.hasUnsavedChanges shouldBe false
        session.path shouldBe "mockup.xp"
    }

    @Test
    fun aRebuiltScreenKeepsTheMockupAndTheBrush() {
        click(glyphInList(2))
        click(canvasCell(3, 4))

        runBlocking { designerScreen(MIN_SIZE, session) }

        session.brush.codePoint shouldBe firstGlyphs[2].codePoint
        session.editor.mockup[Position(3, 4)] shouldNotBe null
    }

    @Test
    fun newWithUnsavedChangesAsksBeforeItThrowsThemAway() {
        click(canvasCell(3, 4))

        key(KeyCode.KEY_N, ctrl = true)
        click(CONFIRM_DISCARD_BUTTON)
        click(CREATE_BUTTON)

        session.editor.mockup.paintedCells() shouldBe emptyMap()
        session.editor.hasUnsavedChanges shouldBe false
    }

    @Test
    fun theSizeOfANewMockupIsTypedIntoTheDialog() {
        key(KeyCode.KEY_N, ctrl = true)
        replaceText(NEW_WIDTH_FIELD, "12")
        replaceText(NEW_HEIGHT_FIELD, "7")

        click(CREATE_BUTTON)

        session.editor.mockup.size shouldBe Size(12, 7)
    }

    @Test
    fun enterInASizeFieldCreatesTheMockup() {
        key(KeyCode.KEY_N, ctrl = true)
        replaceText(NEW_WIDTH_FIELD, "20")

        key(KeyCode.ENTER)

        session.editor.mockup.size shouldBe Size(20, 30)
    }

    @Test
    fun lettersTypedIntoASizeFieldAreLeftOut() {
        key(KeyCode.KEY_N, ctrl = true)
        replaceText(NEW_WIDTH_FIELD, "4")
        type('x')

        click(CREATE_BUTTON)

        session.editor.mockup.size shouldBe Size(4, 30)
    }

    @Test
    fun escapeCancelsADialogAndKeepsTheMockup() {
        click(canvasCell(3, 4))

        key(KeyCode.KEY_N, ctrl = true)
        key(KeyCode.ESCAPE)

        session.editor.mockup.paintedCells().keys shouldBe setOf(Position(3, 4))
    }

    @Test
    fun aSavedMockupOpensAgainAfterStartingANewOne() {
        click(canvasCell(3, 4))
        val painted = session.editor.mockup.paintedCells()
        key(KeyCode.KEY_S, ctrl = true)
        key(KeyCode.ENTER)
        key(KeyCode.KEY_N, ctrl = true)
        click(CREATE_BUTTON)

        key(KeyCode.KEY_O, ctrl = true)
        key(KeyCode.ENTER)

        session.editor.mockup.paintedCells() shouldBe painted
        session.editor.hasUnsavedChanges shouldBe false
    }

    @Test
    fun openingAFileThatDoesNotExistKeepsTheMockup() {
        click(canvasCell(3, 4))
        session.editor.markSaved()

        key(KeyCode.KEY_O, ctrl = true)
        key(KeyCode.ENTER)

        session.editor.mockup.paintedCells().keys shouldBe setOf(Position(3, 4))
        session.path shouldBe null
    }

    @Test
    fun exportingWritesKotlinSourceNextToTheMockup() {
        click(canvasCell(0, 0))

        click(EXPORT_BUTTON)
        key(KeyCode.ENTER)

        checkNotNull(files["mockup.kt"]).decodeToString().lines().first() shouldBe
            "// 60x30 mockup, designed with JetBrainsMono Nerd Font."
    }

    // Where things are in the smallest layout.

    /** The glyph at [index] in the first row of the list: every second cell, below the first header. */
    private fun glyphInList(index: Int) = Position(SIDEBAR_CONTENT.x + index * 2, SIDEBAR_CONTENT.y + GLYPH_LIST_ROW + 1)

    /** The mockup is larger than the canvas here, so its cells start in the canvas's corner. */
    private fun canvasCell(x: Int, y: Int) = Position(CANVAS_CONTENT.x + x, CANVAS_CONTENT.y + y)

    /** The swatch at [index] of the first group (ANSI), below the group's name. */
    private fun swatch(index: Int) = Position(BRUSH_CONTENT.x + index * 2, BRUSH_CONTENT.y + SWATCH_ROW + 1)

    // Input, as a renderer sends it. A click is a press followed by a release.

    private fun click(position: Position, button: Int = LEFT_BUTTON) {
        mouse(MouseEventType.MOUSE_MOVED, position, button = 0)
        press(position, button)
        release(position, button)
    }

    private fun press(position: Position, button: Int = LEFT_BUTTON) = mouse(MouseEventType.MOUSE_PRESSED, position, button)

    private fun drag(position: Position) = mouse(MouseEventType.MOUSE_DRAGGED, position, button = 0)

    private fun release(position: Position, button: Int = LEFT_BUTTON) {
        mouse(MouseEventType.MOUSE_RELEASED, position, button)
        mouse(MouseEventType.MOUSE_CLICKED, position, button)
    }

    private fun mouse(type: MouseEventType, position: Position, button: Int) {
        grid.process(MouseEvent(type, button, position), UIEventPhase.TARGET)
    }

    /** Clicks at the end of a two digit field, deletes what is there and types [text]. */
    private fun replaceText(field: Position, text: String) {
        click(field)
        repeat(2) { key(KeyCode.BACKSPACE) }
        text.forEach { digit -> key(KeyCode.valueOf("DIGIT_$digit"), text = digit.toString()) }
    }

    private fun type(character: Char) = key(KeyCode.valueOf("KEY_" + character.uppercaseChar()), text = character.toString())

    private fun key(code: KeyCode, ctrl: Boolean = false, text: String = "") {
        grid.process(KeyboardEvent(KeyboardEventType.KEY_PRESSED, code, text, ctrlDown = ctrl), UIEventPhase.TARGET)
        grid.process(KeyboardEvent(KeyboardEventType.KEY_RELEASED, code, text, ctrlDown = ctrl), UIEventPhase.TARGET)
    }

    private companion object {
        // The top left content cell of the three framed areas: below the toolbar, inside the box.
        val SIDEBAR_CONTENT = Position(1, 2)
        val CANVAS_CONTENT = Position(37, 2)
        val BRUSH_CONTENT = Position(71, 2)

        const val GLYPH_LIST_ROW = 4
        const val SWATCH_ROW = 12
        val SEARCH_FIELD = Position(SIDEBAR_CONTENT.x + 10, SIDEBAR_CONTENT.y + 2)
        val PICK_TOGGLE = Position(BRUSH_CONTENT.x + 16, BRUSH_CONTENT.y + 9)
        val EXPORT_BUTTON = Position(32, 0)

        // Dialogs are centered; their first button is below the content, at the left.
        val CONFIRM_DISCARD_BUTTON = Position(35, 16)
        val CREATE_BUTTON = Position(39, 17)
        val NEW_WIDTH_FIELD = Position(50, 14)
        val NEW_HEIGHT_FIELD = Position(50, 15)
    }
}
