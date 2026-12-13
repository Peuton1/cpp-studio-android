package com.cppstudio.toolchain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandBuilderTest {

    private val paths = ToolchainPaths(
        nativeLibDir = "/data/app/lib/arm64",
        toolchainDir = "/data/user/0/com.cppstudio/files/toolchain",
        clangVersion = "18"
    )

    @Test
    fun `command uses the multicall driver and a relocatable resource dir`() {
        val command = CommandBuilder.build(
            paths,
            CompileOptions(
                sources = listOf("/projects/Demo/main.cpp"),
                output = "/files/build/Demo/program",
                includeDirs = listOf("/projects/Demo"),
                standard = "17"
            )
        )
        assertEquals("/data/app/lib/arm64/libllvmtools.so", command.first())
        assertEquals("clang", command[1])
        assertEquals("--driver-mode=g++", command[2])
        assertTrue(command.contains("--target=aarch64-linux-android26"))
        assertTrue(command.contains("-resource-dir"))
        assertTrue(command.contains("/data/user/0/com.cppstudio/files/toolchain/lib-clang/18"))
        assertTrue(command.contains("--sysroot"))
        assertTrue(command.contains("/data/user/0/com.cppstudio/files/toolchain/sysroot"))
        assertTrue(command.contains("--ld-path=/data/app/lib/arm64/libld-gnu-lld.so"))
        assertTrue(command.contains("-std=c++17"))
        assertTrue(command.contains("-I/projects/Demo"))
        assertTrue(command.contains("-o"))
        assertTrue(command.contains("/files/build/Demo/program"))
        assertTrue(command.contains("-lc++_shared"))
    }

    /**
     * The bundled clang appends `-lclang-cpp` to every link because it was built with
     * CLANG_LINK_CLANG_DYLIB. Without the native library directory on the search path
     * the linker fails with `library "libclang-cpp.so" not found`.
     */
    @Test
    fun `linker searches the native library directory and drops unused clang libraries`() {
        val command = CommandBuilder.build(
            paths,
            CompileOptions(listOf("/p/main.cpp"), "/p/program")
        )
        assertTrue(command.contains("-L/data/app/lib/arm64"))
        assertTrue(command.contains("-Wl,--as-needed"))
        // Android ignores LD_LIBRARY_PATH for apps, so the program needs a runpath.
        assertTrue(command.contains("-Wl,-rpath,/data/app/lib/arm64"))
        assertEquals(
            listOf(
                "/data/user/0/com.cppstudio/files/toolchain/sysroot/usr/lib/aarch64-linux-android",
                "/data/app/lib/arm64"
            ),
            CommandBuilder.librarySearchPaths(paths)
        )
        // The native path must come after the sysroot so libc++_shared resolves as before.
        assertTrue(
            command.indexOf("-L/data/app/lib/arm64") >
                command.indexOf("-L/data/user/0/com.cppstudio/files/toolchain/sysroot/usr/lib/aarch64-linux-android")
        )
    }

    @Test
    fun `selected standard reaches clang`() {
        for (standard in listOf("17", "20", "23")) {
            val command = CommandBuilder.build(
                paths,
                CompileOptions(listOf("/p/a.cpp"), "/p/a", standard = standard)
            )
            assertTrue("C++$standard missing", command.contains("-std=c++$standard"))
        }
    }

    @Test
    fun `multiple sources are all passed with their language`() {
        val command = CommandBuilder.build(
            paths,
            CompileOptions(
                sources = listOf("/p/main.cpp", "/p/funktionen.cpp", "/p/legacy.c"),
                output = "/p/program"
            )
        )
        val mainIndex = command.indexOf("/p/main.cpp")
        val funktionenIndex = command.indexOf("/p/funktionen.cpp")
        val cIndex = command.indexOf("/p/legacy.c")
        assertTrue(mainIndex > 0)
        assertTrue(funktionenIndex > 0)
        assertTrue(cIndex > 0)
        assertEquals("c++", command[mainIndex - 1])
        assertEquals("c++", command[funktionenIndex - 1])
        assertEquals("c", command[cIndex - 1])
    }

    @Test
    fun `language is derived from the file extension`() {
        assertEquals("c", CommandBuilder.languageOf("/p/legacy.c"))
        assertEquals("c++", CommandBuilder.languageOf("/p/main.cpp"))
        assertEquals("c++", CommandBuilder.languageOf("/p/header.hpp"))
    }

    @Test
    fun `toolchain paths discover the clang version directory`() {
        val discovered = ToolchainPaths.from("/native", "/tc")
        assertEquals("18", discovered.clangVersion)
        assertEquals("/tc/lib-clang/18", discovered.resourceDir)
        assertEquals("/tc/sysroot/usr/lib/aarch64-linux-android/26", discovered.apiLibDir)
    }
}
