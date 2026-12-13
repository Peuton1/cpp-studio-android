package com.cppstudio.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.cppstudio.ui.EditorColors

/**
 * Colours keywords, types, strings, numbers and comments without changing the text,
 * so cursor positions and selection keep working unchanged.
 */
class HighlightTransformation(private val colors: EditorColors) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val source = text.text
        val annotated = buildAnnotatedString {
            append(source)
            for (span in SyntaxHighlighter.tokenize(source)) {
                val color: Color = colors.forKind(span.kind)
                addStyle(SpanStyle(color = color), span.start, span.end)
            }
        }
        return TransformedText(annotated, OffsetMapping.Identity)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HighlightTransformation) return false
        return colors == other.colors
    }

    override fun hashCode(): Int = colors.hashCode()
}
