package org.hexworks.zircon.designer.ui

import kotlinx.collections.immutable.toPersistentList
import org.hexworks.cobalt.databinding.api.collection.ListProperty
import org.hexworks.cobalt.databinding.api.extension.toProperty
import org.hexworks.cobalt.databinding.api.property.Property
import org.hexworks.zircon.api.ComponentDecorations.box
import org.hexworks.zircon.api.builder.component.button
import org.hexworks.zircon.api.builder.component.hBox
import org.hexworks.zircon.api.builder.component.input
import org.hexworks.zircon.api.builder.component.label
import org.hexworks.zircon.api.builder.component.panel
import org.hexworks.zircon.api.builder.component.toggleButton
import org.hexworks.zircon.api.builder.fragment.selector
import org.hexworks.zircon.api.color.Color
import org.hexworks.zircon.api.component.BinarySelector
import org.hexworks.zircon.api.component.Input
import org.hexworks.zircon.api.component.Label
import org.hexworks.zircon.api.component.Panel
import org.hexworks.zircon.api.component.builder.base.decorations
import org.hexworks.zircon.api.component.extensions.addFragment
import org.hexworks.zircon.api.component.theme.ComponentPalette
import org.hexworks.zircon.api.component.theme.error
import org.hexworks.zircon.api.component.theme.onSurface
import org.hexworks.zircon.api.component.theme.surface
import org.hexworks.zircon.api.component.theme.textMuted
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.graphics.DrawWindow
import org.hexworks.zircon.api.resource.TilesetResource
import org.hexworks.zircon.api.screen.Screen
import org.hexworks.zircon.api.uievent.KeyCode
import org.hexworks.zircon.api.uievent.KeyboardEvent
import org.hexworks.zircon.api.uievent.KeyboardEventType
import org.hexworks.zircon.api.uievent.Pass
import org.hexworks.zircon.api.uievent.Processed
import org.hexworks.zircon.api.uievent.UIEventPhase
import org.hexworks.zircon.api.uievent.UIEventResponse
import org.hexworks.zircon.designer.glyph.FontType
import org.hexworks.zircon.designer.glyph.Glyph
import org.hexworks.zircon.designer.io.mockupFromXp
import org.hexworks.zircon.designer.io.mockupToKotlin
import org.hexworks.zircon.designer.io.mockupToXp
import org.hexworks.zircon.designer.model.Brush
import org.hexworks.zircon.designer.model.Mockup
import org.hexworks.zircon.designer.model.bundledSwatches
import org.hexworks.zircon.designer.model.colorFromHexOrNull
import org.hexworks.zircon.designer.model.toHex
import org.hexworks.zircon.internal.screen.TileGridScreen

/**
 * Lays the designer out on [screen] and wires its parts to the [session]: every change of
 * the brush, the mockup or the font goes through here, so the parts that show it redraw.
 */
internal class DesignerUi(
    private val screen: Screen,
    private val session: DesignerSession,
    private val tileSizeProperty: Property<Size>,
) {

    private val gridSize = screen.size
    private val bodyHeight = gridSize.height - TOOLBAR_HEIGHT - STATUS_HEIGHT
    private val canvasWidth = gridSize.width - SIDEBAR_WIDTH - BRUSH_PANEL_WIDTH
    private val dialogs = Dialogs(screen)

    private var statusText = "Pick a glyph on the left, paint with the left button, erase with the right one"
    private var statusIsError = false
    private var isAltDown = false

    private lateinit var glyphList: GlyphListView
    private lateinit var canvas: CanvasView
    private lateinit var brushInfo: Panel
    private lateinit var statusLine: Panel
    private lateinit var title: Label
    private lateinit var foregroundInput: Input
    private lateinit var backgroundInput: Input
    private lateinit var glyphToggle: BinarySelector
    private lateinit var foregroundToggle: BinarySelector
    private lateinit var backgroundToggle: BinarySelector
    private lateinit var pickToggle: BinarySelector
    private lateinit var searchInput: Input

    fun build() {
        buildToolbar()
        buildSidebar()
        buildCanvas()
        buildBrushPanel()
        statusLine = drawnPanel(Size(gridSize.width, STATUS_HEIGHT), Position(0, gridSize.height - STATUS_HEIGHT), ::drawStatus)
        screen.addComponent(statusLine)
        screen.handleKeyboardEvents(KeyboardEventType.KEY_PRESSED, ::onKeyPressed)
        screen.handleKeyboardEvents(KeyboardEventType.KEY_RELEASED) { event, _ ->
            trackAlt(event)
            Pass
        }
        refreshTitle()
    }

    // Toolbar: the file actions, undo and redo, then what is open.

    private fun buildToolbar() {
        val toolbar = hBox {
            preferredSize = Size(gridSize.width, TOOLBAR_HEIGHT)
            spacing = 1
        }
        fun action(text: String, run: () -> Unit) {
            toolbar.addComponent(button { +text }.apply { onActivated { run() } })
        }
        action("New", ::newMockup)
        action("Open", ::openMockup)
        action("Save", ::saveMockup)
        action("Save as", ::saveMockupAs)
        action("Export Kotlin", ::exportKotlin)
        action("Undo", ::undo)
        action("Redo", ::redo)
        title = label { preferredSize = Size(TITLE_WIDTH, 1) }
        toolbar.addComponent(title)
        screen.addComponent(toolbar)
    }

    // Sidebar: the font, the search field and the glyphs of the font.

    private fun buildSidebar() {
        val frame = panel {
            preferredSize = Size(SIDEBAR_WIDTH, bodyHeight)
            position = Position(0, TOOLBAR_HEIGHT)
            decorations { +box(title = "Glyphs") }
        }
        screen.addComponent(frame)
        val width = SIDEBAR_WIDTH - FRAME

        val fontTypeProperty = session.fontType.toProperty()
        val tilesetProperty = checkNotNull(session.tileset).toProperty()
        frame.addFragment(selector {
            this.width = width
            valueList = FontType.entries
            selectedProperty = fontTypeProperty
            toStringMethod = { it.label }
        })
        val tileSizes: ListProperty<Size> = frame.addSelector(
            at = Position(0, 1),
            selectorWidth = TILE_SIZE_SELECTOR_WIDTH,
            values = session.fontType.tileSizes,
            selected = tileSizeProperty,
            describe = { "${it.width}x${it.height}" },
        )
        val fonts: ListProperty<TilesetResource> = frame.addSelector(
            at = Position(TILE_SIZE_SELECTOR_WIDTH + 1, 1),
            selectorWidth = width - TILE_SIZE_SELECTOR_WIDTH - 1,
            values = session.fontType.tilesetsFor(session.tileSize),
            selected = tilesetProperty,
            describe = { it.title.removeSuffix(NERD_FONT_SUFFIX) },
        )

        frame.addComponent(label { +SEARCH_LABEL; position = Position(0, 2) })
        searchInput = input {
            position = Position(SEARCH_LABEL.length + 1, 2)
            this.width = width - SEARCH_LABEL.length - 2
            text = session.search
        }
        frame.addComponent(searchInput)

        glyphList = GlyphListView(
            viewSize = Size(width, bodyHeight - FRAME - SIDEBAR_HEADER_ROWS),
            viewPosition = Position(0, SIDEBAR_HEADER_ROWS),
            session = session,
            onPicked = { glyph -> changeBrush(session.brush.copy(codePoint = glyph.codePoint)) },
            onHovered = { glyph -> if (glyph != null) showStatus(describe(glyph)) },
        )
        frame.addComponent(glyphList.panel)
        frame.addComponent(glyphList.scrollBar)
        glyphList.show(session.catalogFor(session.fontType).search(session.search), scrollTo = session.glyphScroll)

        searchInput.textProperty.onChange { (_, text) ->
            session.search = text
            glyphList.show(session.catalogFor(session.fontType).search(text))
        }
        // A screen's tileset and its component tree's are separate: `Screen.tileset` is the
        // grid's, the components follow their root container, which only the screen
        // implementation exposes.
        val root = (screen as TileGridScreen).root
        tilesetProperty.onChange { (_, font) ->
            session.tileset = font
            screen.tileset = font
            root.tileset = font
        }
        tileSizeProperty.onChange { (_, tileSize) -> session.tileSize = tileSize }
        // A size the new type has keeps the grid and only swaps the font; otherwise the
        // closest size of that type is picked, and the launcher rebuilds the screen for it.
        fontTypeProperty.onChange { (_, type) ->
            session.fontType = type
            tileSizes.value = type.tileSizes.toPersistentList()
            val current = tileSizeProperty.value
            if (current in type.tileSizes) {
                val ofType = type.tilesetsFor(current)
                fonts.value = ofType.toPersistentList()
                tilesetProperty.value = ofType.first()
                glyphList.show(session.catalogFor(type).search(session.search))
            } else {
                tileSizeProperty.value = type.nearestSize(current)
            }
        }
    }

    private fun <T : Any> Panel.addSelector(
        at: Position,
        selectorWidth: Int,
        values: List<T>,
        selected: Property<T>,
        describe: (T) -> String,
    ): ListProperty<T> {
        val selector = selector<T> {
            position = at
            width = selectorWidth
            valueList = values
            selectedProperty = selected
            toStringMethod = describe
        }
        addFragment(selector)
        return selector.valuesProperty
    }

    // Canvas: the mockup.

    private fun buildCanvas() {
        val frame = panel {
            preferredSize = Size(canvasWidth, bodyHeight)
            position = Position(SIDEBAR_WIDTH, TOOLBAR_HEIGHT)
            decorations { +box(title = "Canvas") }
        }
        screen.addComponent(frame)
        canvas = CanvasView(
            viewSize = Size(canvasWidth - FRAME, bodyHeight - FRAME),
            viewPosition = Position.ZERO,
            session = session,
            onStrokeEnded = ::refreshTitle,
            onHovered = { position -> if (position != null) showStatus(describe(position)) },
            onPicked = { cell ->
                pickToggle.isSelected = false
                changeBrush(session.brush.pickedFrom(cell))
            },
        )
        frame.addComponent(canvas.panel)
    }

    // Brush panel: what the brush is, what it applies, and the colors to pick from.

    private fun buildBrushPanel() {
        val frame = panel {
            preferredSize = Size(BRUSH_PANEL_WIDTH, bodyHeight)
            position = Position(SIDEBAR_WIDTH + canvasWidth, TOOLBAR_HEIGHT)
            decorations { +box(title = "Brush") }
        }
        screen.addComponent(frame)
        val width = BRUSH_PANEL_WIDTH - FRAME
        val brush = session.brush

        brushInfo = drawnPanel(Size(width, BRUSH_INFO_ROWS), Position.ZERO, ::drawBrushInfo)
        frame.addComponent(brushInfo)

        glyphToggle = frame.addToggle(text = "Glyph", row = GLYPH_ROW, selected = brush.appliesGlyph) {
            session.brush.copy(appliesGlyph = it)
        }
        foregroundToggle = frame.addToggle(text = "Fore", row = FOREGROUND_ROW, selected = brush.appliesForeground) {
            session.brush.copy(appliesForeground = it)
        }
        backgroundToggle = frame.addToggle(text = "Back", row = BACKGROUND_ROW, selected = brush.appliesBackground) {
            session.brush.copy(appliesBackground = it)
        }
        foregroundInput = frame.addHexInput(row = FOREGROUND_ROW, color = brush.foreground) { session.brush.copy(foreground = it) }
        backgroundInput = frame.addHexInput(row = BACKGROUND_ROW, color = brush.background) { session.brush.copy(background = it) }

        val swap = button { +"Swap (X)"; position = Position(0, ACTION_ROW) }
        swap.onActivated { swapColors() }
        frame.addComponent(swap)
        pickToggle = toggleButton { +"Pick"; position = Position(HEX_COLUMN, ACTION_ROW) }
        pickToggle.selectedProperty.onChange { refreshPicking() }
        frame.addComponent(pickToggle)

        frame.addComponent(label { +"Left: fore, right: back"; position = Position(0, SWATCH_HINT_ROW) })
        val swatches = SwatchView(
            viewSize = Size(width, bodyHeight - FRAME - SWATCH_ROW),
            viewPosition = Position(0, SWATCH_ROW),
            groups = bundledSwatches(),
            onForegroundPicked = { changeBrush(session.brush.copy(foreground = it)) },
            onBackgroundPicked = { changeBrush(session.brush.copy(background = it)) },
            onHovered = { color -> if (color != null) showStatus(color.toHex()) },
        )
        frame.addComponent(swatches.panel)
    }

    private fun Panel.addToggle(text: String, row: Int, selected: Boolean, change: (Boolean) -> Brush): BinarySelector {
        val toggle = toggleButton {
            +text
            position = Position(0, row)
            isSelected = selected
        }
        toggle.selectedProperty.onChange { (_, isOn) -> changeBrush(change(isOn)) }
        addComponent(toggle)
        return toggle
    }

    private fun Panel.addHexInput(row: Int, color: Color, change: (Color) -> Brush): Input {
        val hex = input {
            position = Position(HEX_COLUMN, row)
            width = HEX_INPUT_WIDTH
            maxLength = HEX_INPUT_WIDTH - 1
            text = color.toHex()
        }
        // Half-typed values are not colors yet; the brush changes once the text is one.
        hex.textProperty.onChange { (_, text) -> colorFromHexOrNull(text)?.let { changeBrush(change(it)) } }
        addComponent(hex)
        return hex
    }

    // Changes.

    private fun changeBrush(brush: Brush) {
        if (brush == session.brush) return
        session.brush = brush
        glyphToggle.isSelected = brush.appliesGlyph
        foregroundToggle.isSelected = brush.appliesForeground
        backgroundToggle.isSelected = brush.appliesBackground
        if (colorFromHexOrNull(foregroundInput.text) != brush.foreground) foregroundInput.text = brush.foreground.toHex()
        if (colorFromHexOrNull(backgroundInput.text) != brush.background) backgroundInput.text = brush.background.toHex()
        glyphList.redraw()
        canvas.redraw()
        brushInfo.redraw()
    }

    private fun swapColors() = changeBrush(session.brush.withSwappedColors())

    private fun refreshPicking() {
        canvas.isPicking = pickToggle.isSelected || isAltDown
        canvas.redraw()
    }

    private fun undo() {
        if (session.editor.undo()) mockupChanged()
    }

    private fun redo() {
        if (session.editor.redo()) mockupChanged()
    }

    private fun mockupChanged() {
        canvas.redraw()
        refreshTitle()
    }

    private fun newMockup() = discardingChanges {
        dialogs.askForSize(session.editor.mockup.size) { size ->
            session.editor.replaceWith(Mockup(size))
            session.path = null
            canvas.mockupReplaced()
            refreshTitle()
            showStatus("New ${size.width}x${size.height} mockup")
        }
    }

    private fun openMockup() = discardingChanges {
        dialogs.askForPath(title = "Open", initial = session.path ?: DEFAULT_PATH, confirmLabel = "Open") { path ->
            reportingFailure("Could not open $path") {
                session.editor.replaceWith(mockupFromXp(session.storage.read(path)))
                session.path = path
                canvas.mockupReplaced()
                refreshTitle()
                showStatus("Opened $path. The file does not say which font it was made with: pick it on the left.")
            }
        }
    }

    private fun saveMockup() {
        val path = session.path
        if (path == null) saveMockupAs() else saveTo(path)
    }

    private fun saveMockupAs() = dialogs.askForPath(
        title = "Save as",
        initial = session.path ?: DEFAULT_PATH,
        confirmLabel = "Save",
        onConfirmed = ::saveTo,
    )

    private fun saveTo(path: String) = reportingFailure("Could not save $path") {
        session.storage.write(path, mockupToXp(session.editor.mockup))
        session.editor.markSaved()
        session.path = path
        refreshTitle()
        showStatus("Saved $path")
    }

    private fun exportKotlin() {
        val suggested = (session.path ?: DEFAULT_PATH).substringBeforeLast('.') + ".kt"
        dialogs.askForPath(title = "Export Kotlin", initial = suggested, confirmLabel = "Export") { path ->
            reportingFailure("Could not export $path") {
                val source = mockupToKotlin(session.editor.mockup, fontName = checkNotNull(session.tileset).title)
                session.storage.write(path, source.encodeToByteArray())
                showStatus("Exported $path")
            }
        }
    }

    /** Runs [action], after asking when it would throw unsaved changes away. */
    private fun discardingChanges(action: () -> Unit) {
        if (session.editor.hasUnsavedChanges) {
            dialogs.confirm(
                title = "Unsaved changes",
                message = "The mockup has unsaved changes.",
                confirmLabel = "Discard them",
                onConfirmed = action,
            )
        } else {
            action()
        }
    }

    // Reading and writing files fails for reasons the user can fix (a wrong path, a file that
    // is not an .xp), so the failure is shown instead of ending the app.
    private fun reportingFailure(what: String, action: () -> Unit) {
        try {
            action()
        } catch (e: Exception) {
            showError("$what: ${e.message ?: e::class.simpleName}")
        }
    }

    // Keyboard.

    private fun onKeyPressed(event: KeyboardEvent, @Suppress("UNUSED_PARAMETER") phase: UIEventPhase): UIEventResponse {
        trackAlt(event)
        if (dialogs.isOpen) return Pass
        val handled = when {
            event.ctrlDown -> onShortcut(event)
            event.code == KeyCode.KEY_X && !isTyping() -> {
                swapColors()
                true
            }
            else -> false
        }
        return if (handled) Processed else Pass
    }

    private fun onShortcut(event: KeyboardEvent): Boolean {
        when (event.code) {
            KeyCode.KEY_Z -> if (event.shiftDown) redo() else undo()
            KeyCode.KEY_Y -> redo()
            KeyCode.KEY_S -> saveMockup()
            KeyCode.KEY_O -> openMockup()
            KeyCode.KEY_N -> newMockup()
            KeyCode.KEY_F -> searchInput.requestFocus()
            else -> return false
        }
        return true
    }

    private fun isTyping(): Boolean = searchInput.hasFocus || foregroundInput.hasFocus || backgroundInput.hasFocus

    private fun trackAlt(event: KeyboardEvent) {
        if (event.altDown == isAltDown) return
        isAltDown = event.altDown
        refreshPicking()
    }

    // What the user is told.

    private fun refreshTitle() {
        val mockup = session.editor.mockup
        val unsaved = if (session.editor.hasUnsavedChanges) "*" else ""
        title.text = " ${session.path ?: "untitled"}$unsaved  ${mockup.size.width}x${mockup.size.height}".take(TITLE_WIDTH)
    }

    private fun describe(glyph: Glyph): String = "${glyph.label}  ${glyph.name}"

    private fun describe(position: Position): String {
        val cell = session.editor.mockup[position] ?: return "${position.x}, ${position.y}"
        val glyph = session.catalogFor(session.fontType).find(cell.codePoint) ?: Glyph(cell.codePoint, "")
        return "${position.x}, ${position.y}  ${describe(glyph)}  ${cell.foreground.toHex()} on ${cell.background.toHex()}"
    }

    private fun showStatus(text: String) {
        statusText = text
        statusIsError = false
        statusLine.redraw()
    }

    private fun showError(text: String) {
        statusText = text
        statusIsError = true
        statusLine.redraw()
    }

    private fun drawStatus(window: DrawWindow, palette: ComponentPalette) {
        window.fillWith(palette.surface)
        val color = if (statusIsError) palette.error else palette.textMuted
        window.drawText(" $statusText", at = Position.ZERO, ink = Ink(color, palette.surface))
    }

    private fun drawBrushInfo(window: DrawWindow, palette: ComponentPalette) {
        val brush = session.brush
        val glyph = session.catalogFor(session.fontType).find(brush.codePoint) ?: Glyph(brush.codePoint, "")
        window.fillWith(palette.surface)
        // The glyph as it paints, with a cell of its background on both sides.
        for (x in 0 until SAMPLE_WIDTH) window.fillCell(Position(x, 0), brush.background)
        window.drawGlyph(brush.codePoint, at = Position(1, 0), ink = Ink(brush.foreground, brush.background))
        window.drawText(glyph.label, at = Position(SAMPLE_WIDTH + 1, 0), ink = Ink(palette.onSurface, palette.surface))
        if (glyph.name.isNotEmpty()) {
            window.drawWrappedText(glyph.name, fromRow = 1, ink = Ink(palette.textMuted, palette.surface))
        }
    }

    private companion object {
        const val TOOLBAR_HEIGHT = 1
        const val STATUS_HEIGHT = 1
        const val SIDEBAR_WIDTH = 36
        const val BRUSH_PANEL_WIDTH = 30
        const val FRAME = 2
        const val TITLE_WIDTH = 40
        const val TILE_SIZE_SELECTOR_WIDTH = 9
        const val SIDEBAR_HEADER_ROWS = 4
        const val SEARCH_LABEL = "Find"
        const val DEFAULT_PATH = "mockup.xp"

        // Every Nerd Font's title ends with it; the selector is too narrow to repeat it.
        const val NERD_FONT_SUFFIX = " Nerd Font"

        const val BRUSH_INFO_ROWS = 4
        const val SAMPLE_WIDTH = 3
        const val GLYPH_ROW = 5
        const val FOREGROUND_ROW = 6
        const val BACKGROUND_ROW = 7
        const val ACTION_ROW = 9
        const val SWATCH_HINT_ROW = 11
        const val SWATCH_ROW = 12
        const val HEX_COLUMN = 14
        const val HEX_INPUT_WIDTH = 8
    }
}
