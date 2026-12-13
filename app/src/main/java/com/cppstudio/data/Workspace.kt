package com.cppstudio.data

import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * File operations for one project root. Everything stays inside the app's private
 * storage, so no storage permission is needed and files survive restarts.
 */
class Workspace(val root: File) {

    fun ensureDefaultProject(): File {
        if (!root.exists()) root.mkdirs()
        val project = File(root, DEFAULT_PROJECT)
        if (!project.exists()) {
            project.mkdirs()
            File(project, "main.cpp").writeText(DEFAULT_MAIN)
        }
        return project
    }

    fun children(dir: File): List<File> {
        val files = dir.listFiles() ?: return emptyList()
        return files.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    fun isValidName(name: String): Boolean {
        val trimmed = name.trim()
        return trimmed.isNotEmpty() &&
            trimmed.length <= 100 &&
            !trimmed.contains('/') &&
            !trimmed.contains('\\') &&
            !trimmed.startsWith(".") &&
            trimmed != ".."
    }

    fun isInsideRoot(file: File): Boolean {
        return try {
            val rootPath = root.canonicalPath + File.separator
            file.canonicalPath.startsWith(rootPath)
        } catch (e: IOException) {
            false
        }
    }

    fun createFile(dir: File, name: String, content: String = ""): File {
        require(isValidName(name)) { "Ungültiger Dateiname: $name" }
        val file = File(dir, name.trim())
        if (file.exists()) throw IOException("Die Datei existiert bereits: ${file.name}")
        file.parentFile?.mkdirs()
        file.writeText(content)
        return file
    }

    fun createFolder(dir: File, name: String): File {
        require(isValidName(name)) { "Ungültiger Ordnername: $name" }
        val folder = File(dir, name.trim())
        if (folder.exists()) throw IOException("Der Ordner existiert bereits: ${folder.name}")
        if (!folder.mkdirs()) throw IOException("Ordner konnte nicht erstellt werden.")
        return folder
    }

    fun rename(file: File, newName: String): File {
        require(isValidName(newName)) { "Ungültiger Name: $newName" }
        val target = File(file.parentFile, newName.trim())
        if (target.exists()) throw IOException("Der Name ist schon vergeben: ${target.name}")
        if (!file.renameTo(target)) throw IOException("Umbenennen fehlgeschlagen.")
        return target
    }

    fun delete(file: File): Boolean = file.deleteRecursively()

    fun read(file: File): String {
        if (file.length() > MAX_FILE_BYTES) {
            throw IOException("Die Datei ist zu groß (${file.length() / 1024 / 1024} MB).")
        }
        if (looksBinary(file)) {
            throw IOException("Das ist keine Textdatei: ${file.name}")
        }
        return file.readText()
    }

    /** Refuses files with NUL bytes in the first block; opening them as text would destroy them. */
    private fun looksBinary(file: File): Boolean {
        return try {
            file.inputStream().use { input ->
                val buffer = ByteArray(4096)
                val read = input.read(buffer)
                if (read <= 0) return false
                for (i in 0 until read) if (buffer[i] == 0.toByte()) return true
                false
            }
        } catch (e: IOException) {
            false
        }
    }

    fun write(file: File, text: String) {
        val parent = file.parentFile ?: throw IOException("Kein Ordner für ${file.name}")
        parent.mkdirs()
        val tmp = File(parent, ".${file.name}.tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) {
            file.writeText(text)
            tmp.delete()
        }
    }

    fun importStream(input: InputStream, dir: File, name: String): File {
        val safeName = if (isValidName(name)) name.trim() else "imported.cpp"
        var target = File(dir, safeName)
        var counter = 1
        while (target.exists()) {
            val stem = safeName.substringBeforeLast('.', safeName)
            val ext = safeName.substringAfterLast('.', "")
            val suffix = if (ext.isEmpty()) "" else ".$ext"
            target = File(dir, "$stem-$counter$suffix")
            counter++
        }
        dir.mkdirs()
        input.use { source ->
            target.outputStream().use { out -> source.copyTo(out) }
        }
        return target
    }

    fun sourceFiles(dir: File): List<File> {
        return dir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in SOURCE_EXTENSIONS }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
    }

    companion object {
        const val DEFAULT_PROJECT = "MeinProjekt"
        const val MAX_FILE_BYTES = 20L * 1024 * 1024

        val SUPPORTED_EXTENSIONS = setOf("cpp", "c", "h", "hpp", "txt", "cmake", "mk")
        val SOURCE_EXTENSIONS = setOf("cpp", "c")

        val DEFAULT_MAIN = """
            |#include <iostream>
            |
            |int main() {
            |    std::cout << "Hello World!" << std::endl;
            |    return 0;
            |}
            |""".trimMargin()
    }
}
