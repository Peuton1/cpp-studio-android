package com.cppstudio.editor

/** Kind of a highlighted token. The UI maps these to colours. */
enum class TokenKind { PLAIN, KEYWORD, TYPE, STRING, CHAR, NUMBER, COMMENT, PREPROCESSOR, FUNCTION }

/** A range [start, end) inside the edited text with its highlight kind. */
data class TokenSpan(val start: Int, val end: Int, val kind: TokenKind)

/**
 * A small, dependency-free C++ tokenizer used for syntax highlighting.
 *
 * It is deliberately forgiving: half-written strings and unterminated comments must not
 * throw, because the colouring runs on every keystroke.
 */
object SyntaxHighlighter {

    val keywords: Set<String> = setOf(
        "alignas", "alignof", "and", "asm", "auto", "bitand", "bitor", "break",
        "case", "catch", "class", "compl", "concept", "const", "consteval", "constexpr",
        "constinit", "const_cast", "continue", "co_await", "co_return", "co_yield",
        "decltype", "default", "delete", "do", "dynamic_cast", "else", "enum", "explicit",
        "export", "extern", "false", "final", "for", "friend", "goto", "if", "inline",
        "mutable", "namespace", "new", "noexcept", "not", "nullptr", "operator", "or",
        "override", "private", "protected", "public", "register", "reinterpret_cast",
        "requires", "return", "sizeof", "static", "static_assert", "static_cast", "struct",
        "switch", "template", "this", "throw", "true", "try", "typedef", "typeid",
        "typename", "union", "using", "virtual", "volatile", "while", "xor"
    )

    val types: Set<String> = setOf(
        "bool", "char", "char8_t", "char16_t", "char32_t", "double", "float", "int",
        "long", "short", "signed", "unsigned", "void", "wchar_t", "size_t", "ssize_t",
        "int8_t", "int16_t", "int32_t", "int64_t", "uint8_t", "uint16_t", "uint32_t",
        "uint64_t", "ptrdiff_t", "string", "vector", "map", "set", "unordered_map",
        "unordered_set", "pair", "tuple", "array", "deque", "list", "queue", "stack",
        "shared_ptr", "unique_ptr", "weak_ptr", "optional", "variant", "function",
        "string_view", "span", "cout", "cin", "cerr", "clog", "endl", "std", "FILE"
    )

    fun tokenize(source: String): List<TokenSpan> {
        val spans = ArrayList<TokenSpan>()
        val n = source.length
        var i = 0
        var lineStart = true

        while (i < n) {
            val c = source[i]
            when {
                c == '\n' -> {
                    lineStart = true
                    i++
                }

                c == ' ' || c == '\t' || c == '\r' -> i++

                lineStart && c == '#' -> {
                    var end = i
                    while (end < n && source[end] != '\n') {
                        if (source[end] == '\\' && end + 1 < n && source[end + 1] == '\n') end++
                        end++
                    }
                    spans.add(TokenSpan(i, end, TokenKind.PREPROCESSOR))
                    i = end
                    lineStart = false
                }

                c == '/' && i + 1 < n && source[i + 1] == '/' -> {
                    var end = i + 2
                    while (end < n && source[end] != '\n') end++
                    spans.add(TokenSpan(i, end, TokenKind.COMMENT))
                    i = end
                    lineStart = false
                }

                c == '/' && i + 1 < n && source[i + 1] == '*' -> {
                    var end = i + 2
                    while (end < n - 1 && !(source[end] == '*' && source[end + 1] == '/')) end++
                    val close = if (end < n - 1) end + 2 else n
                    spans.add(TokenSpan(i, close, TokenKind.COMMENT))
                    i = close
                    lineStart = false
                }

                c == '\"' -> {
                    var end = i + 1
                    while (end < n) {
                        val ch = source[end]
                        if (ch == '\\' && end + 1 < n) {
                            end += 2
                        } else if (ch == '\"') {
                            end++
                            break
                        } else if (ch == '\n') {
                            break
                        } else {
                            end++
                        }
                    }
                    spans.add(TokenSpan(i, minOf(end, n), TokenKind.STRING))
                    i = end
                    lineStart = false
                }

                c == '\'' -> {
                    var end = i + 1
                    while (end < n) {
                        val ch = source[end]
                        if (ch == '\\' && end + 1 < n) {
                            end += 2
                        } else if (ch == '\'') {
                            end++
                            break
                        } else if (ch == '\n') {
                            break
                        } else {
                            end++
                        }
                    }
                    spans.add(TokenSpan(i, minOf(end, n), TokenKind.CHAR))
                    i = end
                    lineStart = false
                }

                c.isDigit() -> {
                    var end = i
                    while (end < n) {
                        val ch = source[end]
                        val exponentSign = (ch == '+' || ch == '-') && end > i &&
                            (source[end - 1] == 'e' || source[end - 1] == 'E' ||
                                source[end - 1] == 'p' || source[end - 1] == 'P')
                        if (ch.isLetterOrDigit() || ch == '.' || ch == '\'' || exponentSign) end++ else break
                    }
                    spans.add(TokenSpan(i, end, TokenKind.NUMBER))
                    i = end
                    lineStart = false
                }

                c.isLetter() || c == '_' -> {
                    var end = i + 1
                    while (end < n && (source[end].isLetterOrDigit() || source[end] == '_')) end++
                    val word = source.substring(i, end)
                    val kind = when {
                        keywords.contains(word) -> TokenKind.KEYWORD
                        types.contains(word) -> TokenKind.TYPE
                        isCall(source, end) -> TokenKind.FUNCTION
                        else -> TokenKind.PLAIN
                    }
                    if (kind != TokenKind.PLAIN) spans.add(TokenSpan(i, end, kind))
                    i = end
                    lineStart = false
                }

                else -> {
                    lineStart = false
                    i++
                }
            }
        }
        return spans
    }

    private fun isCall(source: String, from: Int): Boolean {
        var i = from
        while (i < source.length && (source[i] == ' ' || source[i] == '\t')) i++
        return i < source.length && source[i] == '('
    }

    /** Offsets of every line start, used by the line-number gutter. */
    fun lineStarts(source: String): IntArray {
        val starts = ArrayList<Int>(64)
        starts.add(0)
        for (i in source.indices) if (source[i] == '\n') starts.add(i + 1)
        return starts.toIntArray()
    }
}
