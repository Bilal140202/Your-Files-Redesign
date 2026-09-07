package com.yourfiles.manager.domain.organiser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Regression coverage for the organizer planner (FM-301).
 * The old "organizer" never moved anything — these tests pin the plan model:
 * classification, destinations, collision detection, folder safety.
 */
class OrganizerEngineTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun touch(dir: File, name: String, content: String = "x"): File {
        val f = File(dir, name)
        f.parentFile?.mkdirs()
        f.writeText(content)
        return f
    }

    private val all = OrganizerEngine.Category.entries.toSet()

    @Test
    fun `classifies common extensions`() {
        assertEquals(OrganizerEngine.Category.IMAGES, OrganizerEngine.categoryForExtension("jpg"))
        assertEquals(OrganizerEngine.Category.IMAGES, OrganizerEngine.categoryForExtension("HEIC"))
        assertEquals(OrganizerEngine.Category.VIDEOS, OrganizerEngine.categoryForExtension("mp4"))
        assertEquals(OrganizerEngine.Category.AUDIO, OrganizerEngine.categoryForExtension("opus"))
        assertEquals(OrganizerEngine.Category.DOCUMENTS, OrganizerEngine.categoryForExtension("pdf"))
        assertEquals(OrganizerEngine.Category.APKs, OrganizerEngine.categoryForExtension("apk"))
        assertEquals(OrganizerEngine.Category.ARCHIVES, OrganizerEngine.categoryForExtension("zip"))
        assertEquals(null, OrganizerEngine.categoryForExtension("xyzunknown"))
        assertEquals(null, OrganizerEngine.categoryForExtension(""))
    }

    @Test
    fun `plan moves only selected categories into their subfolders`() {
        val folder = tmp.newFolder("media")
        val img = touch(folder, "photo.jpg")
        val vid = touch(folder, "clip.mp4")
        val unk = touch(folder, "data.blob")

        val plan = OrganizerEngine.buildPlan(folder, setOf(OrganizerEngine.Category.IMAGES), folder.listFiles()!!.toList())

        assertEquals(1, plan.entries.size)
        assertEquals(img.absolutePath, plan.entries[0].sourcePath)
        assertEquals("Images", File(plan.entries[0].destinationDir).name)
        assertEquals(File(folder, "Images/photo.jpg").absolutePath, plan.entries[0].destinationFile)
        // untouched files stay where they are
        assertTrue(vid.exists() && vid.parentFile == folder)
        assertTrue(unk.exists() && unk.parentFile == folder)
    }

    @Test
    fun `subfolders are never planned for moves`() {
        val folder = tmp.newFolder("media")
        val sub = File(folder, "MySubfolder")
        sub.mkdirs()
        touch(sub, "nested.jpg")
        touch(folder, "loose.png")

        val plan = OrganizerEngine.buildPlan(folder, all, folder.listFiles()!!.toList())

        assertEquals(1, plan.entries.size)
        assertEquals("loose.png", plan.entries[0].fileName)
    }

    @Test
    fun `hidden files are not planned`() {
        val folder = tmp.newFolder("media")
        touch(folder, ".nomedia")
        touch(folder, ".hidden.jpg")
        touch(folder, "visible.jpg")

        val plan = OrganizerEngine.buildPlan(folder, all, folder.listFiles()!!.toList())

        assertEquals(1, plan.entries.size)
        assertEquals("visible.jpg", plan.entries[0].fileName)
    }

    @Test
    fun `collision is detected when destination exists`() {
        val folder = tmp.newFolder("media")
        touch(folder, "photo.jpg")
        File(folder, "Images").mkdirs()
        touch(File(folder, "Images"), "photo.jpg", "existing")
        val fresh = touch(folder, "fresh.png")

        val plan = OrganizerEngine.buildPlan(folder, all, folder.listFiles()!!.filter { it.isFile })

        val collisions = plan.entries.filter { it.collides }
        assertEquals(1, collisions.size)
        assertEquals("photo.jpg", collisions[0].fileName)
        assertFalse(plan.entries.first { it.fileName == "fresh.png" }.collides)
    }

    @Test
    fun `plan is idempotent after a simulated run`() {
        val folder = tmp.newFolder("media")
        touch(folder, "photo.jpg")
        touch(folder, "clip.mp4")

        val children1 = folder.listFiles()!!.toList()
        val plan1 = OrganizerEngine.buildPlan(folder, all, children1)
        assertEquals(2, plan1.totalFiles)

        // Simulate execution: move files into their destinations
        plan1.entries.forEach { e ->
            val destDir = File(e.destinationDir)
            destDir.mkdirs()
            File(e.sourcePath).renameTo(File(e.destinationFile))
        }

        // Second pass: files are no longer loose — nothing to do
        val children2 = folder.listFiles()!!.filter { it.isFile }.toList()
        val plan2 = OrganizerEngine.buildPlan(folder, all, children2)
        assertEquals(0, plan2.totalFiles)
    }

    @Test
    fun `per-category counts are correct`() {
        val folder = tmp.newFolder("media")
        touch(folder, "a.jpg")
        touch(folder, "b.png")
        touch(folder, "c.mp4")
        touch(folder, "d.zip")

        val plan = OrganizerEngine.buildPlan(folder, all, folder.listFiles()!!.toList())

        assertEquals(2, plan.perCategory[OrganizerEngine.Category.IMAGES])
        assertEquals(1, plan.perCategory[OrganizerEngine.Category.VIDEOS])
        assertEquals(1, plan.perCategory[OrganizerEngine.Category.ARCHIVES])
        assertEquals(4, plan.totalFiles)
    }

    @Test
    fun `directories inside selection set are safe`() {
        // A folder literally named "Images" at top level must never move
        val folder = tmp.newFolder("media")
        val imagesDir = File(folder, "Images")
        imagesDir.mkdirs()
        touch(imagesDir, "inner.jpg")
        touch(folder, "loose.jpg")

        val plan = OrganizerEngine.buildPlan(folder, all, folder.listFiles()!!.toList())

        assertEquals(1, plan.entries.size)
        assertEquals("loose.jpg", plan.entries[0].fileName)
        assertTrue(imagesDir.isDirectory && imagesDir.exists())
    }
}
