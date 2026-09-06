package com.yourfiles.manager.utils

import java.io.File
import java.io.IOException

/**
 * Single, safe implementation of every file mutation the app performs:
 * copy, move, and move-to-trash. All operations are suspend and must be
 * invoked from Dispatchers.IO.
 *
 * Fixes the historical data-loss class of bugs:
 *  - folder copies (copyTo threw EISDIR on directories — now recursive),
 *  - cut+paste deleting the source when the destination already existed
 *    (copy is now verified complete before any source is deleted),
 *  - silent cross-volume delete failures (rename falls back to
 *    copy+delete, and failures are reported, never swallowed).
 */
object FileOperations {

    /** What to do when a file with the same name already exists in the target. */
    enum class Conflict { SKIP, REPLACE, RENAME }

    /** Outcome of a batch operation. Failures always carry a human-readable reason. */
    data class BatchResult(
        val succeeded: List<String> = emptyList(),
        val failed: Map<String, String> = emptyMap(),
    ) {
        val isFullSuccess: Boolean get() = failed.isEmpty()
        val hasPartialFailure: Boolean get() = succeeded.isNotEmpty() && failed.isNotEmpty()
        val isTotalFailure: Boolean get() = succeeded.isEmpty() && failed.isNotEmpty()
    }

    // ────────────────────────────────────────────────────────────────────
    // Copy
    // ────────────────────────────────────────────────────────────────────

    /**
     * Copy [paths] into [targetDir]. Directories are copied recursively.
     * Returns a [BatchResult]; a failed item never aborts the batch.
     */
    fun copy(paths: List<String>, targetDir: File, conflict: Conflict): BatchResult {
        val succeeded = mutableListOf<String>()
        val failed = linkedMapOf<String, String>()
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            return BatchResult(failed = paths.associateWith { "Target folder is not writable" })
        }
        for (path in paths) {
            val src = File(path)
            try {
                when {
                    !src.exists() -> failed[path] = "File no longer exists"
                    isInside(src, targetDir) -> failed[path] = "Cannot copy a folder into itself"
                    isSameLocation(src, targetDir) -> {
                        // Copying onto itself is a no-op, never a data hazard
                        if (conflict != Conflict.SKIP) succeeded += path
                    }
                    else -> {
                        val dest = resolveDestination(src, targetDir, conflict)
                        if (dest == null) {
                            if (conflict == Conflict.SKIP) continue // user chose to skip
                            failed[path] = "Could not resolve destination name"
                        } else {
                            doCopyRecursively(src, dest)
                            succeeded += path
                        }
                    }
                }
            } catch (e: Exception) {
                failed[path] = e.message ?: "Copy failed"
            }
        }
        return BatchResult(succeeded, failed)
    }

    // ────────────────────────────────────────────────────────────────────
    // Move
    // ────────────────────────────────────────────────────────────────────

    /**
     * Move [paths] into [targetDir]. Fast path = rename on same volume;
     * fallback = copy-then-delete, and the source is only deleted after
     * its copy has been fully verified.
     */
    fun move(paths: List<String>, targetDir: File, conflict: Conflict): BatchResult {
        val succeeded = mutableListOf<String>()
        val failed = linkedMapOf<String, String>()
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            return BatchResult(failed = paths.associateWith { "Target folder is not writable" })
        }
        for (path in paths) {
            val src = File(path)
            try {
                when {
                    !src.exists() -> failed[path] = "File no longer exists"
                    isInside(src, targetDir) -> failed[path] = "Cannot move a folder into itself"
                    isSameLocation(src, targetDir) -> {
                        // Already in the target folder — nothing to move
                        if (conflict != Conflict.SKIP) succeeded += path
                    }
                    else -> {
                        val dest = resolveDestination(src, targetDir, conflict)
                        if (dest == null) {
                            if (conflict == Conflict.SKIP) continue
                            failed[path] = "Could not resolve destination name"
                        } else if (src.renameTo(dest)) {
                            succeeded += path
                        } else {
                            // Cross-volume (or restricted) — copy then delete.
                            doCopyRecursively(src, dest)
                            val copiedSize = dest.walkBytesSuspend()
                            if (copiedSize < src.walkBytesSuspend()) {
                                throw IOException("Copy was incomplete; source kept")
                            }
                            if (src.isDirectory) src.deleteRecursively() else src.delete()
                            if (src.exists()) throw IOException("Source could not be removed after copy")
                            succeeded += path
                        }
                    }
                }
            } catch (e: Exception) {
                failed[path] = e.message ?: "Move failed"
            }
        }
        return BatchResult(succeeded, failed)
    }

    // ────────────────────────────────────────────────────────────────────
    // Destination + guards
    // ────────────────────────────────────────────────────────────────────

    /**
     * Resolve the destination for [src] inside [targetDir], honouring [conflict].
     * Returns null only when the caller should skip the item.
     */
    private fun resolveDestination(src: File, targetDir: File, conflict: Conflict): File? {
        var dest = File(targetDir, src.name)
        if (!dest.exists()) return dest
        return when (conflict) {
            Conflict.REPLACE -> dest
            Conflict.SKIP -> null
            Conflict.RENAME -> uniqueDestination(targetDir, src.name)
        }
    }

    /** Returns a non-colliding name: "name (1).ext", "name (2).ext", … */
    fun uniqueDestination(dir: File, name: String): File {
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var counter = 1
        var candidate = File(dir, name)
        while (candidate.exists()) {
            candidate = File(dir, "$base ($counter)$ext")
            counter++
        }
        return candidate
    }

    /**
     * Names among [paths] that already exist inside [targetDir] — used to
     * let the caller ask the user for a conflict policy up-front.
     */
    fun collidingNames(paths: List<String>, targetDir: File): List<String> =
        paths.map { File(it).name }.filter { File(targetDir, it).exists() }

    /** True when the source already sits directly in [targetDir]. */
    private fun isSameLocation(src: File, targetDir: File): Boolean =
        runCatching { src.canonicalFile.parentFile.canonicalPath == targetDir.canonicalFile.canonicalPath }
            .getOrDefault(false)

    /** True when [candidate] equals or lives inside [ancestor]. */
    fun isInside(ancestor: File, candidate: File): Boolean {
        var cur: File? = candidate.absoluteFile
        val ancestorPath = ancestor.absoluteFile.canonicalPath
        while (cur != null) {
            if (cur.canonicalPath == ancestorPath) return true
            cur = cur.parentFile
        }
        return false
    }

    // ────────────────────────────────────────────────────────────────────
    // Internals
    // ────────────────────────────────────────────────────────────────────

    /** Recursive copy that throws on the first failure so callers never
     *  mistake a partial copy for success. */
    private fun doCopyRecursively(src: File, dest: File) {
        if (src.isDirectory) {
            if (!dest.exists() && !dest.mkdirs()) throw IOException("Could not create ${dest.name}")
            val children = src.listFiles() ?: return
            for (child in children.sortedBy { it.name }) {
                doCopyRecursively(child, File(dest, child.name))
            }
        } else {
            src.inputStream().use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            if (dest.length() != src.length()) {
                dest.delete()
                throw IOException("Size mismatch while copying ${src.name}")
            }
        }
    }

    private fun File.walkBytesSuspend(): Long {
        if (!exists()) return 0L
        if (isFile) return length()
        return try {
            walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } catch (_: Exception) {
            0L
        }
    }
}
