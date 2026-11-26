package org.hexworks.zircon.designer.ui

import org.hexworks.zircon.api.ComponentDecorations.box
import org.hexworks.zircon.api.builder.component.button
import org.hexworks.zircon.api.builder.component.input
import org.hexworks.zircon.api.builder.component.label
import org.hexworks.zircon.api.builder.component.modal
import org.hexworks.zircon.api.builder.component.panel
import org.hexworks.zircon.api.component.Input
import org.hexworks.zircon.api.component.Panel
import org.hexworks.zircon.api.component.builder.base.decorations
import org.hexworks.zircon.api.component.modal.Modal
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import org.hexworks.zircon.api.screen.Screen
import org.hexworks.zircon.api.uievent.KeyCode
import org.hexworks.zircon.api.uievent.KeyboardEventType
import org.hexworks.zircon.api.uievent.Pass
import org.hexworks.zircon.api.uievent.Processed
import org.hexworks.zircon.internal.component.modal.EmptyModalResult

/**
 * The designer's dialogs, as Zircon modals on [screen]. Each one calls its `onConfirmed`
 * after it closed; cancelling (the button or `Esc`) does nothing.
 */
internal class Dialogs(private val screen: Screen) {

    /** `true` while a dialog is open, so the screen's shortcuts can stand back. */
    var isOpen: Boolean = false
        private set

    /** Asks for a file path, starting from [initial]. `Enter` in the field confirms. */
    fun askForPath(title: String, initial: String, confirmLabel: String, onConfirmed: (String) -> Unit) {
        val width = (screen.size.width - DIALOG_MARGIN).coerceIn(MIN_PATH_WIDTH, MAX_PATH_WIDTH)
        open(title = title, contentSize = Size(width, PATH_DIALOG_HEIGHT), confirmLabel = confirmLabel) { content, confirm ->
            content.addComponent(label { +"File, relative to where the designer was started:" })
            val path = input {
                position = Position(0, 1)
                this.width = width - 1
                text = initial
            }
            content.addComponent(path)
            path.handleKeyboardEvents(KeyboardEventType.KEY_PRESSED) { event, _ ->
                if (event.code == KeyCode.ENTER) {
                    confirm()
                    Processed
                } else Pass
            }
            path.requestFocus()
            val result: () -> Unit = { path.text.trim().takeIf { it.isNotEmpty() }?.let(onConfirmed) }
            result
        }
    }

    /**
     * Asks for the width and height of a new mockup, starting from [initial]. `Enter` in a
     * field confirms. A field that holds no number keeps the initial value, and a number
     * outside 1..[MAX_MOCKUP_SIDE] is brought into it.
     */
    fun askForSize(initial: Size, onConfirmed: (Size) -> Unit) {
        open(title = "New mockup", contentSize = Size(SIZE_DIALOG_WIDTH, SIZE_DIALOG_HEIGHT), confirmLabel = "Create") { content, confirm ->
            val width = content.addNumberField(label = "Width", row = 0, initial = initial.width, confirm = confirm)
            val height = content.addNumberField(label = "Height", row = 1, initial = initial.height, confirm = confirm)
            width.requestFocus()
            val result: () -> Unit = {
                onConfirmed(Size(sideFrom(width.text, initial.width), sideFrom(height.text, initial.height)))
            }
            result
        }
    }

    // A plain text field that takes digits only: core's number input does not take typing yet.
    private fun Panel.addNumberField(label: String, row: Int, initial: Int, confirm: () -> Unit): Input {
        addComponent(label { +label; position = Position(0, row) })
        val field = input {
            position = Position(NUMBER_COLUMN, row)
            width = NUMBER_FIELD_WIDTH
            maxLength = MAX_MOCKUP_SIDE.toString().length
            text = initial.toString()
        }
        addComponent(field)
        field.textProperty.onChange { (_, typed) ->
            val digits = typed.filter { it.isDigit() }
            if (digits != typed) field.text = digits
        }
        field.handleKeyboardEvents(KeyboardEventType.KEY_PRESSED) { event, _ ->
            if (event.code == KeyCode.ENTER) {
                confirm()
                Processed
            } else Pass
        }
        return field
    }

    private fun sideFrom(text: String, fallback: Int): Int = (text.toIntOrNull() ?: fallback).coerceIn(1, MAX_MOCKUP_SIDE)

    /** Shows [message] and runs [onConfirmed] when the user picks [confirmLabel]. */
    fun confirm(title: String, message: String, confirmLabel: String, onConfirmed: () -> Unit) {
        val contentSize = Size(maxOf(message.length, MIN_CONFIRM_WIDTH), CONFIRM_DIALOG_HEIGHT)
        open(title = title, contentSize = contentSize, confirmLabel = confirmLabel) { content, _ ->
            content.addComponent(label { +message })
            onConfirmed
        }
    }

    /**
     * Opens a dialog with [contentSize] room above its button row. [fill] adds the content
     * and returns what confirming does; it is handed a function that confirms from code.
     */
    private fun open(
        title: String,
        contentSize: Size,
        confirmLabel: String,
        fill: (content: Panel, confirm: () -> Unit) -> () -> Unit,
    ) {
        val frame = panel {
            preferredSize = Size(contentSize.width + FRAME, contentSize.height + BUTTON_ROWS + FRAME)
            decorations { +box(title = title) }
        }
        val dialog: Modal<EmptyModalResult> = modal {
            centeredDialog = true
            preferredSize = screen.size
            // A modal has no parent, so it needs its own palette and tileset.
            componentPalette = screen.componentPalette
            tileset = screen.tileset
            darkenPercent = BACKDROP_DARKENING
            contentComponent = frame
        }
        fun close() {
            isOpen = false
            dialog.close(EmptyModalResult)
        }
        var onConfirmed: () -> Unit = {}
        val confirm: () -> Unit = {
            close()
            onConfirmed()
        }
        isOpen = true
        screen.openModal(dialog)
        onConfirmed = fill(frame, confirm)

        val buttonRow = contentSize.height + 1
        val confirmButton = button { +confirmLabel; position = Position(0, buttonRow) }
        val cancelButton = button { +"Cancel"; position = Position(confirmButton.size.width + 1, buttonRow) }
        frame.addComponent(confirmButton)
        frame.addComponent(cancelButton)
        confirmButton.onActivated { confirm() }
        cancelButton.onActivated { close() }
        dialog.handleKeyboardEvents(KeyboardEventType.KEY_PRESSED) { event, _ ->
            if (event.code == KeyCode.ESCAPE) {
                close()
                Processed
            } else Pass
        }
    }

    private companion object {
        const val FRAME = 2
        const val BUTTON_ROWS = 2
        const val BACKDROP_DARKENING = 0.4
        const val DIALOG_MARGIN = 10
        const val MIN_PATH_WIDTH = 50
        const val MAX_PATH_WIDTH = 80
        const val PATH_DIALOG_HEIGHT = 2
        const val SIZE_DIALOG_WIDTH = 24
        const val SIZE_DIALOG_HEIGHT = 2
        const val NUMBER_COLUMN = 8
        const val NUMBER_FIELD_WIDTH = 5
        const val MAX_MOCKUP_SIDE = 500
        const val MIN_CONFIRM_WIDTH = 24
        const val CONFIRM_DIALOG_HEIGHT = 1
    }
}
