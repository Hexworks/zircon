package org.hexworks.zircon.designer.model

import io.kotest.matchers.shouldBe
import org.hexworks.zircon.api.data.Position
import org.hexworks.zircon.api.data.Size
import kotlin.test.Test

class MockupEditorTest {

    private val brush = Brush(codePoint = 'x'.code)
    private val painted = brush.paint(null)
    private val editor = MockupEditor(Mockup(Size(4, 3)))

    @Test
    fun paintingPutsTheBrushIntoTheCell() {
        editor.paint(Position(1, 2), brush)

        editor.mockup[Position(1, 2)] shouldBe painted
    }

    @Test
    fun paintingOutsideTheMockupChangesNothing() {
        editor.paint(Position(4, 0), brush)
        editor.endStroke()

        editor.mockup.paintedCells() shouldBe emptyMap()
        editor.canUndo shouldBe false
    }

    @Test
    fun erasingEmptiesTheCell() {
        editor.paint(Position(0, 0), brush)
        editor.endStroke()

        editor.erase(Position(0, 0))

        editor.mockup[Position(0, 0)] shouldBe null
    }

    @Test
    fun undoTakesBackAWholeStroke() {
        editor.paint(Position(0, 0), brush)
        editor.paint(Position(1, 0), brush)
        editor.endStroke()

        editor.undo() shouldBe true

        editor.mockup.paintedCells() shouldBe emptyMap()
    }

    @Test
    fun undoTakesBackOnlyTheLastStroke() {
        editor.paint(Position(0, 0), brush)
        editor.endStroke()
        editor.paint(Position(1, 0), brush)
        editor.endStroke()

        editor.undo()

        editor.mockup.paintedCells().keys shouldBe setOf(Position(0, 0))
    }

    @Test
    fun undoRestoresWhatAStrokePaintedOver() {
        editor.paint(Position(0, 0), brush)
        editor.endStroke()
        editor.paint(Position(0, 0), Brush(codePoint = 'y'.code))
        editor.paint(Position(0, 0), Brush(codePoint = 'z'.code))
        editor.endStroke()

        editor.undo()

        editor.mockup[Position(0, 0)] shouldBe painted
    }

    @Test
    fun redoPaintsTheUndoneStrokeAgain() {
        editor.paint(Position(0, 0), brush)
        editor.endStroke()
        editor.undo()

        editor.redo() shouldBe true

        editor.mockup[Position(0, 0)] shouldBe painted
    }

    @Test
    fun aNewStrokeDropsWhatCouldBeRedone() {
        editor.paint(Position(0, 0), brush)
        editor.endStroke()
        editor.undo()

        editor.paint(Position(1, 0), brush)
        editor.endStroke()

        editor.canRedo shouldBe false
    }

    @Test
    fun undoWithoutAStrokeReportsThatNothingHappened() {
        editor.undo() shouldBe false
        editor.redo() shouldBe false
    }

    @Test
    fun aStrokeThatChangesNothingIsNotAnUndoStep() {
        editor.erase(Position(0, 0))
        editor.endStroke()

        editor.canUndo shouldBe false
    }

    @Test
    fun aFreshMockupHasNoUnsavedChanges() {
        editor.hasUnsavedChanges shouldBe false
    }

    @Test
    fun paintingMakesTheMockupUnsavedUntilItIsSaved() {
        editor.paint(Position(0, 0), brush)
        editor.hasUnsavedChanges shouldBe true

        editor.markSaved()

        editor.hasUnsavedChanges shouldBe false
    }

    @Test
    fun undoingPastTheSavedStateIsAnUnsavedChangeAndRedoingBackIsNot() {
        editor.paint(Position(0, 0), brush)
        editor.markSaved()

        editor.undo()
        editor.hasUnsavedChanges shouldBe true

        editor.redo()
        editor.hasUnsavedChanges shouldBe false
    }

    @Test
    fun replacingTheMockupDropsTheHistory() {
        editor.paint(Position(0, 0), brush)
        editor.endStroke()

        editor.replaceWith(Mockup(Size(2, 2)))

        editor.canUndo shouldBe false
        editor.hasUnsavedChanges shouldBe false
        editor.mockup.size shouldBe Size(2, 2)
    }
}
