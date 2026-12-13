package com.cppstudio.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoManagerTest {

    @Test
    fun `undo restores the previous text and redo restores the change`() {
        val undo = UndoManager()
        undo.record(EditSnapshot("ab", 2), now = 0)
        val restored = undo.undo(EditSnapshot("abc", 3))
        assertEquals("ab", restored?.text)
        assertTrue(undo.canRedo)

        val forward = undo.redo(EditSnapshot("ab", 2))
        assertEquals("abc", forward?.text)
        assertFalse(undo.canRedo)
    }

    @Test
    fun `typing inside the debounce window is one undo step`() {
        val undo = UndoManager(debounceMs = 600)
        undo.record(EditSnapshot("a", 1), now = 1_000)
        undo.record(EditSnapshot("ab", 2), now = 1_200)
        undo.record(EditSnapshot("abc", 3), now = 1_400)
        assertEquals("a", undo.undo(EditSnapshot("abcd", 4))?.text)
        assertNull(undo.undo(EditSnapshot("a", 1)))
    }

    @Test
    fun `a pause creates a new undo step`() {
        val undo = UndoManager(debounceMs = 600)
        undo.record(EditSnapshot("a", 1), now = 0)
        undo.record(EditSnapshot("ab", 2), now = 5_000)
        val first = undo.undo(EditSnapshot("abc", 3))
        assertEquals("ab", first?.text)
        val second = undo.undo(EditSnapshot("ab", 2))
        assertEquals("a", second?.text)
    }

    @Test
    fun `forced records always create a step`() {
        val undo = UndoManager(debounceMs = 10_000)
        undo.record(EditSnapshot("a", 1), now = 0)
        undo.record(EditSnapshot("b", 1), now = 10, force = true)
        assertEquals("b", undo.undo(EditSnapshot("c", 1))?.text)
        assertEquals("a", undo.undo(EditSnapshot("b", 1))?.text)
    }

    @Test
    fun `undo on an empty history returns null`() {
        val undo = UndoManager()
        assertNull(undo.undo(EditSnapshot("a", 0)))
        assertFalse(undo.canUndo)
        assertFalse(undo.canRedo)
    }

    @Test
    fun `history is capped`() {
        val undo = UndoManager(limit = 2, debounceMs = 0)
        undo.record(EditSnapshot("a", 1), now = 1)
        undo.record(EditSnapshot("b", 1), now = 2)
        undo.record(EditSnapshot("c", 1), now = 3)
        assertEquals("c", undo.undo(EditSnapshot("d", 1))?.text)
        assertEquals("b", undo.undo(EditSnapshot("c", 1))?.text)
        assertNull(undo.undo(EditSnapshot("b", 1)))
    }
}
