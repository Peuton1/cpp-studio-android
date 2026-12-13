package com.cppstudio.data

import android.content.Context

/** Small persistent settings store (SharedPreferences). */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("cppstudio", Context.MODE_PRIVATE)

    var cppStandard: String
        get() = prefs.getString(KEY_STANDARD, "17") ?: "17"
        set(value) = prefs.edit().putString(KEY_STANDARD, value).apply()

    var fontSize: Int
        get() = prefs.getInt(KEY_FONT_SIZE, 14)
        set(value) = prefs.edit().putInt(KEY_FONT_SIZE, value).apply()

    var themeMode: String
        get() = prefs.getString(KEY_THEME, "system") ?: "system"
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    var projectBuild: Boolean
        get() = prefs.getBoolean(KEY_PROJECT_BUILD, true)
        set(value) = prefs.edit().putBoolean(KEY_PROJECT_BUILD, value).apply()

    var consoleVisible: Boolean
        get() = prefs.getBoolean(KEY_CONSOLE, true)
        set(value) = prefs.edit().putBoolean(KEY_CONSOLE, value).apply()

    var explorerVisible: Boolean
        get() = prefs.getBoolean(KEY_EXPLORER, true)
        set(value) = prefs.edit().putBoolean(KEY_EXPLORER, value).apply()

    var lastOpenFiles: List<String>
        get() = prefs.getString(KEY_OPEN_FILES, "")?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()
        set(value) = prefs.edit().putString(KEY_OPEN_FILES, value.joinToString("\n")).apply()

    var lastActiveFile: String?
        get() = prefs.getString(KEY_ACTIVE_FILE, null)
        set(value) = prefs.edit().putString(KEY_ACTIVE_FILE, value).apply()

    private companion object {
        const val KEY_STANDARD = "standard"
        const val KEY_FONT_SIZE = "font_size"
        const val KEY_THEME = "theme"
        const val KEY_PROJECT_BUILD = "project_build"
        const val KEY_CONSOLE = "console_visible"
        const val KEY_EXPLORER = "explorer_visible"
        const val KEY_OPEN_FILES = "open_files"
        const val KEY_ACTIVE_FILE = "active_file"
    }
}
