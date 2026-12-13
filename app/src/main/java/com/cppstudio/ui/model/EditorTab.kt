package com.cppstudio.ui.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import com.cppstudio.editor.EditSnapshot
import com.cppstudio.editor.UndoManager
import java.io.File

/** One open file with its own text, cursor and undo history. */
class EditorTab(
    val id: Long,
    val file: File,
    initialText: String,
    val undo: UndoManager = UndoManager()
) {
    var value by mutableStateOf(TextFieldValue(initialText))
    var savedText by mutableStateOf(initialText)

    val isDirty: Boolean get() = value.text != savedText

    val name: String get() = file.name

    val path: String get() = file.absolutePath

    fun snapshot(): EditSnapshot = EditSnapshot(value.text, value.selection.start)
}
