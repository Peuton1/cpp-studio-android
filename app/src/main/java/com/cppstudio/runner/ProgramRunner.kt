package com.cppstudio.runner

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader

interface RunCallbacks {
    fun onStdout(text: String)
    fun onStderr(text: String)
    fun onExit(code: Int)
}

/**
 * Runs a compiled program in its own process.
 *
 * The process is a child of the app, so the app never blocks. Output is streamed as soon
 * as it arrives (not line by line), which is required for prompts written without a
 * newline. stdin stays open, so interactive programs work.
 */
class ProgramRunner(
    private val binary: File,
    private val workDir: File,
    private val environment: Map<String, String>,
    private val callbacks: RunCallbacks
) {
    @Volatile
    private var process: Process? = null

    @Volatile
    private var stopped = false

    val isRunning: Boolean get() = process?.isAlive == true

    fun start(): Boolean {
        val attempts = listOf(
            listOf(binary.absolutePath),
            // Fallback for devices that block exec() from the app data directory.
            listOf("/system/bin/linker64", binary.absolutePath)
        )
        var lastError: Exception? = null
        var started: Process? = null
        for (command in attempts) {
            try {
                val builder = ProcessBuilder(command)
                builder.directory(workDir)
                builder.environment().putAll(environment)
                started = builder.start()
                break
            } catch (e: IOException) {
                lastError = e
            } catch (e: SecurityException) {
                lastError = e
            }
        }
        val p = started
        if (p == null) {
            callbacks.onStderr("Das Programm konnte nicht gestartet werden: ${lastError?.message}\n")
            callbacks.onExit(-1)
            return false
        }
        process = p
        Thread({ pump(p.inputStream, callbacks::onStdout) }, "stdout-pump").start()
        Thread({ pump(p.errorStream, callbacks::onStderr) }, "stderr-pump").start()
        Thread({
            val code = try {
                p.waitFor()
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                -1
            }
            closeQuietly(p)
            process = null
            callbacks.onExit(if (stopped) 130 else code)
        }, "wait-pump").start()
        return true
    }

    fun sendInput(line: String) {
        val p = process ?: return
        Thread({
            try {
                p.outputStream.write((line + "\n").toByteArray())
                p.outputStream.flush()
            } catch (e: IOException) {
                // The program is gone; nothing to do.
            }
        }, "stdin-write").start()
    }

    fun stop() {
        stopped = true
        val p = process ?: return
        p.destroy()
        Thread({
            try {
                Thread.sleep(400)
                if (p.isAlive) p.destroyForcibly()
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }, "killer").start()
    }

    private fun pump(input: InputStream, sink: (String) -> Unit) {
        try {
            InputStreamReader(input, Charsets.UTF_8).use { reader ->
                val buffer = CharArray(2048)
                while (true) {
                    val read = reader.read(buffer)
                    if (read < 0) break
                    if (read > 0) sink(String(buffer, 0, read))
                }
            }
        } catch (e: IOException) {
            // Stream closed because the process ended.
        }
    }

    private fun closeQuietly(p: Process) {
        try {
            p.inputStream.close()
        } catch (e: Exception) {
            // Ignore.
        }
        try {
            p.errorStream.close()
        } catch (e: Exception) {
            // Ignore.
        }
        try {
            p.outputStream.close()
        } catch (e: Exception) {
            // Ignore.
        }
    }
}
