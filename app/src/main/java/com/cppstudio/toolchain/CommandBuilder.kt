package com.cppstudio.toolchain

import java.io.File

/**
 * Paths of the bundled on-device toolchain.
 *
 * The compiler binaries are shipped in jniLibs and unpacked by the installer into the
 * native library directory; headers and link libraries are extracted from an asset.
 */
data class ToolchainPaths(
    val nativeLibDir: String,
    val toolchainDir: String,
    val clangVersion: String,
    val apiLevel: Int = 26
) {
    /** Multicall LLVM driver; `clang` is selected by the first argument. */
    val clang: String get() = "$nativeLibDir/libllvmtools.so"

    /** lld; the file name is what makes it run as the GNU linker. */
    val linker: String get() = "$nativeLibDir/libld-gnu-lld.so"

    val resourceDir: String get() = "$toolchainDir/lib-clang/$clangVersion"

    val sysroot: String get() = "$toolchainDir/sysroot"

    val cppLibDir: String get() = "$sysroot/usr/lib/aarch64-linux-android"

    val apiLibDir: String get() = "$cppLibDir/$apiLevel"

    val target: String get() = "aarch64-linux-android$apiLevel"

    /** Library search path for the running program (libc++_shared.so lives in jniLibs). */
    val runtimeLibraryPath: String get() = "$nativeLibDir:$cppLibDir"

    fun isComplete(): Boolean {
        return File(clang).isFile &&
            File(linker).isFile &&
            File(resourceDir, "include").isDirectory &&
            File(sysroot, "usr/include/c++/v1").isDirectory &&
            File(cppLibDir, "libc++_shared.so").isFile
    }

    companion object {
        const val TOOLCHAIN_VERSION = "18.1.8"

        fun from(nativeLibDir: String, toolchainDir: String, apiLevel: Int = 26): ToolchainPaths {
            val versionRoot = File(toolchainDir, "lib-clang")
            val version = versionRoot.listFiles()
                ?.filter { it.isDirectory && File(it, "include").isDirectory }
                ?.maxByOrNull { it.name }
                ?.name
                ?: "18"
            return ToolchainPaths(nativeLibDir, toolchainDir, version, apiLevel)
        }
    }
}

/** Everything needed for one compile run. */
data class CompileOptions(
    val sources: List<String>,
    val output: String,
    val includeDirs: List<String> = emptyList(),
    val standard: String = "17",
    val warnings: Boolean = true
)

/** Builds the exact clang command line. Pure Kotlin so it can be unit tested. */
object CommandBuilder {

    fun build(paths: ToolchainPaths, options: CompileOptions): List<String> {
        val args = mutableListOf<String>()
        args += paths.clang
        args += "clang"
        args += "--driver-mode=g++"
        args += "--target=${paths.target}"
        args += "-resource-dir"
        args += paths.resourceDir
        args += "--sysroot"
        args += paths.sysroot
        args += "--ld-path=${paths.linker}"
        args += "-std=c++${options.standard}"
        args += "-O0"
        args += "-fno-color-diagnostics"
        args += "-fPIE"
        args += "-pie"
        if (options.warnings) {
            args += "-Wall"
            args += "-Wextra"
        }
        options.includeDirs.forEach { args += "-I$it" }
        options.sources.forEach { source ->
            args += "-x"
            args += languageOf(source)
            args += source
        }
        args += "-o"
        args += options.output
        // The bundled clang was built with CLANG_LINK_CLANG_DYLIB and may append
        // `-lclang-cpp` to a link job; the library lives in the native library
        // directory. `--as-needed` drops it again when the program does not use it.
        args += "-Wl,--as-needed"
        args += "-L${paths.cppLibDir}"
        args += "-L${paths.nativeLibDir}"
        // The built program needs libc++_shared.so at start. Android ignores
        // LD_LIBRARY_PATH for apps, so the binary carries the path itself.
        args += "-Wl,-rpath,${paths.nativeLibDir}"
        args += "-lc++_shared"
        return args
    }

    fun languageOf(path: String): String {
        return if (path.lowercase().endsWith(".c")) "c" else "c++"
    }

    /** Library search path for the linker: sysroot first, then the bundled shared libraries. */
    fun librarySearchPaths(paths: ToolchainPaths): List<String> =
        listOf(paths.cppLibDir, paths.nativeLibDir)

    /** Command line for display in the console; long paths are kept readable. */
    fun pretty(command: List<String>): String = command.joinToString(" ")
}
