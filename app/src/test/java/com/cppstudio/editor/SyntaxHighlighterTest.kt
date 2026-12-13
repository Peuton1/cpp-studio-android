package com.cppstudio.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntaxHighlighterTest {

    private fun tokenAt(source: String, text: String): TokenSpan? {
        val index = source.indexOf(text)
        return SyntaxHighlighter.tokenize(source).firstOrNull { it.start == index }
    }

    @Test
    fun `keywords and types are recognised`() {
        val source = "int main() { return 0; }"
        assertEquals(TokenKind.TYPE, tokenAt(source, "int")?.kind)
        assertEquals(TokenKind.KEYWORD, tokenAt(source, "return")?.kind)
        assertEquals(TokenKind.NUMBER, tokenAt(source, "0")?.kind)
    }

    @Test
    fun `strings are one token including escapes`() {
        val source = "std::cout << \"Hallo \\\"Welt\\\"\";"
        val span = tokenAt(source, "\"Hallo")
        assertEquals(TokenKind.STRING, span?.kind)
        assertEquals("\"Hallo \\\"Welt\\\"\"", source.substring(span!!.start, span.end))
    }

    @Test
    fun `line and block comments are recognised`() {
        val source = "// Kommentar\nint x; /* mehr\nmehr */"
        assertEquals(TokenKind.COMMENT, tokenAt(source, "// Kommentar")?.kind)
        val block = SyntaxHighlighter.tokenize(source).first { it.kind == TokenKind.COMMENT && it.start > 10 }
        assertTrue(source.substring(block.start, block.end).startsWith("/*"))
        assertTrue(source.substring(block.start, block.end).endsWith("*/"))
    }

    @Test
    fun `preprocessor lines are recognised`() {
        val source = "#include <iostream>\nint main() {}"
        val span = tokenAt(source, "#include")
        assertEquals(TokenKind.PREPROCESSOR, span?.kind)
        assertTrue(source.substring(span!!.start, span.end) == "#include <iostream>")
    }

    @Test
    fun `hash inside a line is not a directive`() {
        val source = "int x = 1; // #include <fake>"
        val spans = SyntaxHighlighter.tokenize(source)
        assertTrue(spans.none { it.kind == TokenKind.PREPROCESSOR })
    }

    @Test
    fun `unterminated strings and comments do not throw`() {
        SyntaxHighlighter.tokenize("\"offen")
        SyntaxHighlighter.tokenize("/* offen")
        SyntaxHighlighter.tokenize("'x")
        SyntaxHighlighter.tokenize("")
    }

    @Test
    fun `token positions stay inside the text`() {
        val source = "#include <vector>\nint main() {\n  std::vector<int> v{1, 2, 3};\n}\n"
        for (span in SyntaxHighlighter.tokenize(source)) {
            assertTrue(span.start >= 0)
            assertTrue(span.end <= source.length)
            assertTrue(span.start < span.end)
        }
    }

    @Test
    fun `line starts match the number of lines`() {
        val starts = SyntaxHighlighter.lineStarts("a\nbb\nccc")
        assertEquals(3, starts.size)
        assertEquals(0, starts[0])
        assertEquals(2, starts[1])
        assertEquals(5, starts[2])
        assertEquals(1, SyntaxHighlighter.lineStarts("").size)
    }
}
