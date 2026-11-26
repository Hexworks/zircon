package org.hexworks.zircon.designer.model

import org.hexworks.zircon.api.data.Position

/**
 * Edits a [Mockup] in strokes that can be undone. A stroke is everything painted or erased
 * between two [endStroke] calls (one press, drag and release of the mouse) and is undone as
 * one step.
 */
class MockupEditor(mockup: Mockup = Mockup(Mockup.DEFAULT_SIZE)) {

    var mockup: Mockup = mockup
        private set

    private val undoable = ArrayDeque<Stroke>()
    private val redoable = ArrayDeque<Stroke>()
    private var open = Stroke()

    // The last stroke that is part of what was saved; null when nothing was painted then.
    private var saved: Stroke? = null

    val canUndo: Boolean get() = undoable.isNotEmpty() || open.isNotEmpty()
    val canRedo: Boolean get() = redoable.isNotEmpty()

    /** `true` when the mockup differs from what was last saved, opened or created. */
    val hasUnsavedChanges: Boolean get() = open.isNotEmpty() || undoable.lastOrNull() !== saved

    /** Paints [position] with [brush] as part of the open stroke. */
    fun paint(position: Position, brush: Brush) = change(position, brush.paint(mockup[position]))

    /** Empties [position] as part of the open stroke. */
    fun erase(position: Position) = change(position, null)

    /** Closes the open stroke, making it one undo step. A stroke that changed nothing is dropped. */
    fun endStroke() {
        if (open.isNotEmpty()) {
            undoable.addLast(open)
            redoable.clear()
        }
        open = Stroke()
    }

    /** Takes back the last stroke; returns `false` when there is none. */
    fun undo(): Boolean {
        endStroke()
        val stroke = undoable.removeLastOrNull() ?: return false
        stroke.changes.forEach { (position, change) -> mockup[position] = change.before }
        redoable.addLast(stroke)
        return true
    }

    /** Paints the last undone stroke again; returns `false` when there is none. */
    fun redo(): Boolean {
        val stroke = redoable.removeLastOrNull() ?: return false
        stroke.changes.forEach { (position, change) -> mockup[position] = change.after }
        undoable.addLast(stroke)
        return true
    }

    /** Records that the mockup as it is now is what is on disk. */
    fun markSaved() {
        endStroke()
        saved = undoable.lastOrNull()
    }

    /** Starts over with [mockup] (a new or an opened one): the history is dropped. */
    fun replaceWith(mockup: Mockup) {
        this.mockup = mockup
        undoable.clear()
        redoable.clear()
        open = Stroke()
        saved = null
    }

    private fun change(position: Position, after: Cell?) {
        if (position !in mockup) return
        val before = mockup[position]
        if (before == after) return
        mockup[position] = after
        open.record(position, before, after)
    }

    private class Change(val before: Cell?, var after: Cell?)

    private class Stroke {
        val changes = LinkedHashMap<Position, Change>()

        fun isNotEmpty(): Boolean = changes.isNotEmpty()

        // A cell painted twice in one stroke keeps its first `before`; back to it means no change.
        fun record(position: Position, before: Cell?, after: Cell?) {
            val change = changes[position]
            when {
                change == null -> changes[position] = Change(before, after)
                change.before == after -> changes.remove(position)
                else -> change.after = after
            }
        }
    }
}
