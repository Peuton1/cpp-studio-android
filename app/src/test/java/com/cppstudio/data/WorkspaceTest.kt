package com.cppstudio.data

import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WorkspaceTest {

    private lateinit var root: File
    private lateinit var workspace: Workspace

    @Before
    fun setUp() {
        root = Files.createTempDirectory("cppstudio-test").toFile()
        workspace = Workspace(root)
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `default project contains a main cpp`() {
        val project = workspace.ensureDefaultProject()
        val main = File(project, "main.cpp")
        assertTrue(project.isDirectory)
        assertTrue(main.isFile)
        assertTrue(main.readText().contains("Hello World"))
    }

    @Test
    fun `files can be created read written renamed and deleted`() {
        val dir = File(root, "P").also { it.mkdirs() }
        val file = workspace.createFile(dir, "main.cpp", "int main(){}")
        assertEquals("int main(){}", workspace.read(file))

        workspace.write(file, "// neu")
        assertEquals("// neu", workspace.read(file))

        val renamed = workspace.rename(file, "app.cpp")
        assertTrue(renamed.isFile)
        assertFalse(file.exists())

        assertTrue(workspace.delete(renamed))
        assertFalse(renamed.exists())
    }

    @Test
    fun `invalid names are rejected`() {
        val dir = File(root, "P").also { it.mkdirs() }
        assertFalse(workspace.isValidName(""))
        assertFalse(workspace.isValidName("a/b.cpp"))
        assertFalse(workspace.isValidName(".."))
        assertFalse(workspace.isValidName(".hidden"))
        assertTrue(workspace.isValidName("main.cpp"))
    }

    @Test(expected = IOException::class)
    fun `creating a duplicate file fails`() {
        val dir = File(root, "P").also { it.mkdirs() }
        workspace.createFile(dir, "main.cpp")
        workspace.createFile(dir, "main.cpp")
    }

    @Test
    fun `folders can be created`() {
        val folder = workspace.createFolder(root, "NeuesProjekt")
        assertTrue(folder.isDirectory)
    }

    @Test
    fun `imports do not overwrite existing files`() {
        val dir = File(root, "P").also { it.mkdirs() }
        File(dir, "main.cpp").writeText("alt")
        val imported = workspace.importStream(ByteArrayInputStream("neu".toByteArray()), dir, "main.cpp")
        assertEquals("main-1.cpp", imported.name)
        assertEquals("neu", imported.readText())
        assertEquals("alt", File(dir, "main.cpp").readText())
    }

    @Test
    fun `only cpp and c files are compile sources`() {
        val dir = File(root, "P").also { it.mkdirs() }
        File(dir, "main.cpp").writeText("")
        File(dir, "funktionen.cpp").writeText("")
        File(dir, "legacy.c").writeText("")
        File(dir, "funktionen.h").writeText("")
        File(dir, "notes.txt").writeText("")
        val sources = workspace.sourceFiles(dir).map { it.name }
        assertEquals(listOf("funktionen.cpp", "legacy.c", "main.cpp"), sources)
    }

    @Test
    fun `paths outside the root are detected`() {
        val inside = File(root, "P/main.cpp")
        val outside = File(root.parentFile, "other.cpp")
        assertTrue(workspace.isInsideRoot(inside))
        assertFalse(workspace.isInsideRoot(outside))
    }

    @Test
    fun `children are sorted with folders first`() {
        val dir = File(root, "P").also { it.mkdirs() }
        File(dir, "z.cpp").writeText("")
        File(dir, "a.cpp").writeText("")
        File(dir, "Unterordner").mkdirs()
        val names = workspace.children(dir).map { it.name }
        assertEquals("Unterordner", names.first())
        assertEquals(listOf("a.cpp", "z.cpp"), names.drop(1))
    }

    @Test
    fun `writing is durable`() {
        val dir = File(root, "P").also { it.mkdirs() }
        val file = File(dir, "main.cpp")
        workspace.write(file, "int main() { return 0; }")
        assertNotNull(Workspace(root).read(file))
    }
}
