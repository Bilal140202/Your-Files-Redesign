package com.yourfiles.manager.domain.search

import java.io.File
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Pure, cancellable filename search engine (FM-304).
 *
 * Design notes:
 *  - BFS traversal so shallow matches appear before deep ones (perceived speed).
 *  - Case-insensitive substring match against file AND folder names.
 *  - Extension token: typing "pdf" (no dot) matches files whose extension is "pdf";
 *    ".pdf" also works. This repairs the old behaviour where only names matched.
 *  - Hidden entries (leading dot) are skipped, matching the browser listing rules.
 *  - Hard caps on results and scanned directories bound the work on huge trees.
 *  - Fully cooperative: checks for cancellation between directories, so a newer
 *    query's job always wins and a cancelled run can never deliver stale results.
 *
 * No Android imports: unit-testable on the JVM.
 */
object SearchEngine {

    /** A single search hit. */
    data class Hit(
        val name: String,
        val path: String,
        val isDirectory: Boolean,
        val size: Long,
        val lastModified: Long,
    )

    data class Progress(
        val directoriesScanned: Int,
        val hits: Int,
    )

    data class Limits(
        val maxResults: Int = 500,
        val maxDirectories: Int = 5_000,
    )

    /**
     * Search [root] recursively for names matching [query].
     *
     * @param matchFolders whether folder names can match (always true in this app;
     *        kept as a parameter so tests can pin the contract).
     * @param onProgress invoked after every scanned directory (cheap, best-effort).
     * @return the hits, folders first then files, each group sorted by name —
     *         the same ordering rule the file browser uses.
     * @throws kotlinx.coroutines.CancellationException when the caller's job is cancelled.
     */
    suspend fun search(
        root: File,
        query: String,
        limits: Limits = Limits(),
        matchFolders: Boolean = true,
        onProgress: (Progress) -> Unit = {},
    ): List<Hit> {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || !root.exists() || !root.isDirectory) return emptyList()
        val q = trimmed.lowercase()
        val extQuery = trimmed.removePrefix(".").lowercase()

        val folderHits = mutableListOf<Hit>()
        val fileHits = mutableListOf<Hit>()
        var scanned = 0

        val queue = ArrayDeque<File>()
        queue.add(root)

        while (queue.isNotEmpty()) {
            currentCoroutineContext().ensureActive() // cooperative cancellation

            if (scanned >= limits.maxDirectories) break
            val dir = queue.removeFirst()
            val children = dir.listFiles() ?: continue
            scanned++
            if (scanned % 20 == 0 || queue.isEmpty()) {
                onProgress(Progress(scanned, folderHits.size + fileHits.size))
            }

            for (child in children) {
                val name = child.name
                if (name.startsWith(".")) continue // hidden — consistent with browser

                if (child.isDirectory) {
                    if (matchFolders && name.lowercase().contains(q)) {
                        folderHits.add(child.toHit())
                        if (isFull(folderHits, fileHits, limits)) return sortAndCap(folderHits, fileHits, limits)
                    }
                    queue.add(child)
                } else {
                    val matches = name.lowercase().contains(q) ||
                        child.extension.lowercase().let { it.isNotEmpty() && it == extQuery }
                    if (matches) {
                        fileHits.add(child.toHit())
                        if (isFull(folderHits, fileHits, limits)) return sortAndCap(folderHits, fileHits, limits)
                    }
                }
            }
        }

        onProgress(Progress(scanned, folderHits.size + fileHits.size))
        return sortAndCap(folderHits, fileHits, limits)
    }

    private fun File.toHit() = Hit(
        name = name,
        path = absolutePath,
        isDirectory = isDirectory,
        size = length(),
        lastModified = lastModified(),
    )

    private fun isFull(folders: List<Hit>, files: List<Hit>, limits: Limits) =
        folders.size + files.size >= limits.maxResults

    /** Folders first (browser rule), name-sorted, capped at [Limits.maxResults]. */
    private fun sortAndCap(folders: MutableList<Hit>, files: MutableList<Hit>, limits: Limits): List<Hit> {
        val sortedFolders = folders.sortedBy { it.name.lowercase() }
        val sortedFiles = files.sortedBy { it.name.lowercase() }
        val capacity = limits.maxResults - sortedFolders.size.coerceAtMost(limits.maxResults)
        return sortedFolders + sortedFiles.take(capacity.coerceAtLeast(0))
    }
}
