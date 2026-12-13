package com.cppstudio.toolchain

import android.content.Context
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts headers and link libraries from `assets/toolchain.zip` into the app's data
 * directory. The compiler itself is not extracted here: it lives in jniLibs, because
 * Android only allows executing files from the native library directory.
 */
class ToolchainInstaller(private val context: Context) {

    val toolchainDir: File = File(context.filesDir, "toolchain")
    private val marker = File(toolchainDir, ".installed")

    fun paths(): ToolchainPaths =
        ToolchainPaths.from(context.applicationInfo.nativeLibraryDir, toolchainDir.absolutePath)

    fun isReady(): Boolean = marker.isFile && paths().isComplete()

    suspend fun ensureInstalled(progress: (String) -> Unit): Boolean = withContext(Dispatchers.IO) {
        if (isReady()) return@withContext true
        progress("Toolchain wird entpackt (einmalig, ca. 50 MB) ...")
        if (toolchainDir.exists()) toolchainDir.deleteRecursively()
        toolchainDir.mkdirs()
        var count = 0
        try {
            context.assets.open("toolchain.zip").use { raw ->
                ZipInputStream(BufferedInputStream(raw, 1 shl 16)).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (!name.contains("..")) {
                            val target = File(toolchainDir, name)
                            if (entry.isDirectory) {
                                target.mkdirs()
                            } else {
                                target.parentFile?.mkdirs()
                                BufferedOutputStream(FileOutputStream(target), 1 shl 16).use { out ->
                                    zip.copyTo(out, 1 shl 16)
                                }
                            }
                            count++
                            if (count % 500 == 0) progress("Entpacke ... $count Dateien")
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }
            marker.writeText(ToolchainPaths.TOOLCHAIN_VERSION)
            val ready = paths().isComplete()
            progress(if (ready) "Toolchain bereit." else "Toolchain unvollständig.")
            ready
        } catch (e: IOException) {
            progress("Fehler beim Entpacken: ${e.message}")
            false
        }
    }
}
