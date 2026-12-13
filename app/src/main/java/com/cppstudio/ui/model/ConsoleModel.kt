package com.cppstudio.ui.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class LineKind { INFO, COMMAND, OUTPUT, ERROR, INPUT, SUCCESS }

data class ConsoleLine(val text: String, val kind: LineKind)

/** Scrollback for the integrated console. Keeps the partial last line separately. */
class ConsoleModel(private val maxLines: Int = 4000) {

    val lines = mutableStateListOf<ConsoleLine>()

    var partial by mutableStateOf("")
        private set

    private val buffer = StringBuilder()
    private var bufferKind = LineKind.OUTPUT

    @Synchronized
    fun append(text: String, kind: LineKind) {
        if (buffer.isNotEmpty() && kind != bufferKind) flush()
        bufferKind = kind
        for (ch in text) {
            when (ch) {
                '\n' -> flushInternal()
                '\r' -> Unit
                else -> buffer.append(ch)
            }
        }
        partial = buffer.toString()
    }

    @Synchronized
    fun line(text: String, kind: LineKind) {
        flush()
        lines.add(ConsoleLine(text, kind))
        trim()
    }

    /** Writes a pending partial line (e.g. a prompt without newline) to the scrollback. */
    @Synchronized
    fun flushPartial() {
        flush()
    }

    @Synchronized
    fun clear() {
        buffer.setLength(0)
        partial = ""
        lines.clear()
    }

    private fun flush() {
        flushInternal()
        partial = ""
    }

    private fun flushInternal() {
        if (buffer.isEmpty()) return
        lines.add(ConsoleLine(buffer.toString(), bufferKind))
        buffer.setLength(0)
        trim()
    }

    private fun trim() {
        while (lines.size > maxLines) lines.removeAt(0)
    }
}
