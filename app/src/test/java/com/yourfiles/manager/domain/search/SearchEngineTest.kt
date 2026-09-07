package com.yourfiles.manager.domain.search

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Regression coverage for the rebuilt search engine (FM-304).
 * The old implementation was a current-folder list filter — these tests pin
 * the recursive, cancellable, capped behaviour that replaces it.
 */
class SearchEngineTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun touch(dir: File, name: String, content: String = "x"): File {
        val f = File(dir, name)
        f.parentFile.mkdirs()
        f.writeText(content)
        return f
    }

    @Test
    fun `finds files in nested subfolders`() = runBlocking {
        val root = tmp.newFolder("root")
        touch(root, "a/b/c/quarterly-report.pdf")

        val hits = SearchEngine.search(root, "quarterly")

        assertEquals(1, hits.size)
        assertTrue(hits[0].path.endsWith("quarterly-report.pdf"))
    }

    @Test
    fun `matching is case-insensitive`() = runBlocking {
        val root = tmp.newFolder("root")
        touch(root, "Photos/IMG_2024.JPG")

        val hits = SearchEngine.search(root, "img_2024.jpg")

        assertEquals(1, hits.size)
    }

    @Test
    fun `extension token matches files by extension`() = runBlocking {
        val root = tmp.newFolder("root")
        touch(root, "docs/notes.txt")
        touch(root, "docs/report.pdf")
        touch(root, "docs/scan.PDF")

        val hits = SearchEngine.search(root, "pdf")

        assertEquals(2, hits.size)
        assertTrue(hits.all { it.name.endsWith(".pdf", ignoreCase = true) })
    }

    @Test
    fun `folder names match too and come first`() = runBlocking {
        val root = tmp.newFolder("root")
        val target = File(root, "Vacation")
        target.mkdirs()
        touch(target, "photo.jpg")
        touch(root, "vacation-plan.txt")

        val hits = SearchEngine.search(root, "vacat")

        // "Vacation" folder + "vacation-plan.txt"
        assertEquals(2, hits.size)
        assertTrue(hits[0].isDirectory)
        assertTrue(!hits[1].isDirectory)
    }

    @Test
    fun `hidden files are skipped`() = runBlocking {
        val root = tmp.newFolder("root")
        touch(root, ".secret-cache")
        touch(root, "visible.txt")

        val hits = SearchEngine.search(root, "cret")
        assertEquals(0, hits.size)

        val visible = SearchEngine.search(root, "visible")
        assertEquals(1, visible.size)
    }

    @Test
    fun `empty or blank query returns nothing`() = runBlocking {
        val root = tmp.newFolder("root")
        touch(root, "file.txt")
        assertTrue(SearchEngine.search(root, "").isEmpty())
        assertTrue(SearchEngine.search(root, "   ").isEmpty())
    }

    @Test
    fun `nonexistent root returns nothing`() = runBlocking {
        assertTrue(SearchEngine.search(File("/definitely/not/here"), "x").isEmpty())
    }

    @Test
    fun `result cap is respected`() = runBlocking {
        val root = tmp.newFolder("root")
        repeat(30) { touch(root, "match-$it.txt") }

        val hits = SearchEngine.search(root, "match", limits = SearchEngine.Limits(maxResults = 10))

        assertEquals(10, hits.size)
    }

    @Test
    fun `progress callback reports scan state`() = runBlocking {
        val root = tmp.newFolder("root")
        touch(root, "a/x.txt")
        touch(root, "a/b/y.txt")

        var lastProgress: SearchEngine.Progress? = null
        SearchEngine.search(root, "x") { lastProgress = it }

        assertTrue(lastProgress != null && lastProgress!!.directoriesScanned >= 1)
    }
}
