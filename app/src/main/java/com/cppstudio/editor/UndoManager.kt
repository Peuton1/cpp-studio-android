package com.cppstudio.editor

/** Text plus cursor offset. Used for undo and redo steps. */
data class EditSnapshot(val text: String, val selection: Int)

/**
 * Undo/redo history for one editor tab.
 *
 * Consecutive edits inside [debounceMs] are merged into a single step so that typing a
 * word can be undone with one tap. The class has no Android dependency and is unit tested.
 */
class UndoManager(
    private val limit: Int = 300,
    private val debounceMs: Long = 600L
) {
    private val undoStack = ArrayDeque<EditSnapshot>()
    private val redoStack = ArrayDeque<EditSnapshot>()
    private var lastRecordedAt = 0L

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /** Remembers the state *before* an edit. */
    fun record(before: EditSnapshot, now: Long = System.currentTimeMillis(), force: Boolean = false) {
        val merging = !force && undoStack.isNotEmpty() && now - lastRecordedAt < debounceMs
        if (merging) {
            lastRecordedAt = now
            return
        }
        undoStack.addLast(before)
        while (undoStack.size > limit) undoStack.removeFirst()
        redoStack.clear()
        lastRecordedAt = now
    }

    fun undo(current: EditSnapshot): EditSnapshot? {
        val previous = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(current)
        lastRecordedAt = 0L
        return previous
    }

    fun redo(current: EditSnapshot): EditSnapshot? {
        val next = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(current)
        lastRecordedAt = 0L
        return next
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
        lastRecordedAt = 0L
    }
}
