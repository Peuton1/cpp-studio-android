package com.cppstudio.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.cppstudio.editor.TokenKind

/** Colours used by the code editor. */
data class EditorColors(
    val plain: Color,
    val keyword: Color,
    val type: Color,
    val string: Color,
    val char: Color,
    val number: Color,
    val comment: Color,
    val preprocessor: Color,
    val function: Color,
    val gutter: Color,
    val gutterLine: Color,
    val cursor: Color,
    val selection: Color
) {
    fun forKind(kind: TokenKind): Color = when (kind) {
        TokenKind.PLAIN -> plain
        TokenKind.KEYWORD -> keyword
        TokenKind.TYPE -> type
        TokenKind.STRING -> string
        TokenKind.CHAR -> char
        TokenKind.NUMBER -> number
        TokenKind.COMMENT -> comment
        TokenKind.PREPROCESSOR -> preprocessor
        TokenKind.FUNCTION -> function
    }
}

private val LightEditor = EditorColors(
    plain = Color(0xFF1B1F22),
    keyword = Color(0xFF7B2FBF),
    type = Color(0xFF005F87),
    string = Color(0xFF146C2E),
    char = Color(0xFF146C2E),
    number = Color(0xFF9A4A00),
    comment = Color(0xFF64707A),
    preprocessor = Color(0xFF8A3B00),
    function = Color(0xFF1A4FA0),
    gutter = Color(0xFF7A848B),
    gutterLine = Color(0x14000000),
    cursor = Color(0xFF00696B),
    selection = Color(0x3300A0A2)
)

private val DarkEditor = EditorColors(
    plain = Color(0xFFE3E6E4),
    keyword = Color(0xFFC792EA),
    type = Color(0xFF82AAFF),
    string = Color(0xFFB5E08C),
    char = Color(0xFFB5E08C),
    number = Color(0xFFF2A65A),
    comment = Color(0xFF7F8C98),
    preprocessor = Color(0xFFFFCB6B),
    function = Color(0xFF7FC6FF),
    gutter = Color(0xFF6B7780),
    gutterLine = Color(0x14FFFFFF),
    cursor = Color(0xFF80D4D5),
    selection = Color(0x4460A8A9)
)

val LocalEditorColors = staticCompositionLocalOf { LightEditor }
val LocalIsDark = staticCompositionLocalOf { false }

private val LightScheme = lightColorScheme(
    primary = Color(0xFF00696B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9CF1F0),
    onPrimaryContainer = Color(0xFF002020),
    secondary = Color(0xFF4A6363),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E7),
    onSecondaryContainer = Color(0xFF051F1F),
    tertiary = Color(0xFF4B607C),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAFDFC),
    onBackground = Color(0xFF191C1C),
    surface = Color(0xFFFAFDFC),
    onSurface = Color(0xFF191C1C),
    surfaceVariant = Color(0xFFDAE4E4),
    onSurfaceVariant = Color(0xFF3F4949),
    outline = Color(0xFF6F7979),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF80D4D5),
    onPrimary = Color(0xFF003737),
    primaryContainer = Color(0xFF004F50),
    onPrimaryContainer = Color(0xFF9CF1F0),
    secondary = Color(0xFFB0CCCC),
    onSecondary = Color(0xFF1B3535),
    secondaryContainer = Color(0xFF324B4B),
    onSecondaryContainer = Color(0xFFCCE8E7),
    tertiary = Color(0xFFB3C8E8),
    onTertiary = Color(0xFF1C314B),
    background = Color(0xFF111414),
    onBackground = Color(0xFFE0E3E2),
    surface = Color(0xFF111414),
    onSurface = Color(0xFFE0E3E2),
    surfaceVariant = Color(0xFF3F4949),
    onSurfaceVariant = Color(0xFFBEC8C8),
    outline = Color(0xFF899393),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun CppStudioTheme(mode: String, content: @Composable () -> Unit) {
    val dark = when (mode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    CompositionLocalProvider(
        LocalIsDark provides dark,
        LocalEditorColors provides if (dark) DarkEditor else LightEditor
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            content = content
        )
    }
}
