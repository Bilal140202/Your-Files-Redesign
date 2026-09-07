package com.yourfiles.manager.utils

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regression coverage for FM-305: the Home search entry navigated with an
 * empty-string path, which used to hit `File("")` and produce
 * "Directory not found: " on an error screen. Blank paths must normalize
 * to the storage root.
 */
class PathUtilsTest {

    private val root = "/storage/emulated/0"

    @Test
    fun `null path normalizes to root`() {
        assertEquals(root, normalizeFolderPath(null, root))
    }

    @Test
    fun `empty string path normalizes to root`() {
        assertEquals(root, normalizeFolderPath("", root))
    }

    @Test
    fun `blank string path normalizes to root`() {
        assertEquals(root, normalizeFolderPath("   ", root))
    }

    @Test
    fun `valid path is kept as-is`() {
        assertEquals("$root/Download", normalizeFolderPath("$root/Download", root))
    }
}
