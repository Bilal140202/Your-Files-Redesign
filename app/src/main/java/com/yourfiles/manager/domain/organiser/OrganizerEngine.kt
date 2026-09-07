package com.yourfiles.manager.domain.organiser

import java.io.File

/**
 * Pure planning logic for the Folder Organizer workflow (FM-301).
 *
 * The organizer moves loose top-level files of the selected categories into
 * per-category subfolders inside the organized folder. Planning is separated
 * from execution so the whole classification/destination/collision model is
 * unit-testable without Android.
 *
 * Rules (pinned by tests):
 *  - Only loose FILES at the top level of the folder participate.
 *    Subfolders are never touched — moving user folder structures is destructive
 *    and was never part of the feature's intent.
 *  - Destination subfolder names are stable, user-facing English names
 *    ("Images", "Videos", ...) independent of UI locale so a folder organized
 *    on one device/language is still recognized on another.
 *  - Files whose name already matches the destination naming pattern for the
 *    same category are treated as already-organized when they sit in their
 *    target dir — top-level files always move, so idempotency comes from the
 *    fact that organized files are no longer top-level.
 *  - Collision policy is delegated to the executor (FileOperations), but the
 *    planner reports how many destinations already exist so the UI can warn.
 */
object OrganizerEngine {

    /** Categories the organizer can file things into. Kept UI-independent. */
    enum class Category(val dirName: String) {
        IMAGES("Images"),
        VIDEOS("Videos"),
        AUDIO("Audio"),
        DOCUMENTS("Documents"),
        APKs("APKs"),
        ARCHIVES("Archives"),
    }

    /** One planned move. */
    data class PlanEntry(
        val sourcePath: String,
        val fileName: String,
        val size: Long,
        val category: Category,
        val destinationDir: String,
        val destinationFile: String,
        /** True when a file with the same name already exists at the destination. */
        val collides: Boolean,
    )

    data class Plan(
        val entries: List<PlanEntry>,
        /** Counts per category for the summary UI. */
        val perCategory: Map<Category, Int>,
    ) {
        val totalFiles: Int get() = entries.size
        val collisions: Int get() = entries.count { it.collides }
        val totalBytes: Long get() = entries.sumOf { it.size }
    }

    /** Map a lowercase extension to its category; null when uncategorized. */
    fun categoryForExtension(extension: String): Category? {
        val ext = extension.lowercase()
        return when {
            ext in IMG_EXTS -> Category.IMAGES
            ext in VID_EXTS -> Category.VIDEOS
            ext in AUD_EXTS -> Category.AUDIO
            ext in DOC_EXTS -> Category.DOCUMENTS
            ext == "apk" -> Category.APKs
            ext in ARC_EXTS -> Category.ARCHIVES
            else -> null
        }
    }

    /**
     * Build a move plan for the loose files of [folderDir].
     *
     * @param selected only files whose category is in this set are planned.
     * @param directChildren the top-level entries of [folderDir] (injected so the
     *        caller can reuse an already-listed directory; tests pass fixtures).
     */
    fun buildPlan(
        folderDir: File,
        selected: Set<Category>,
        directChildren: List<File>,
    ): Plan {
        val entries = mutableListOf<PlanEntry>()
        for (file in directChildren) {
            if (!file.isFile) continue
            if (file.name.startsWith(".")) continue
            val category = categoryForExtension(file.extension) ?: continue
            if (category !in selected) continue

            val destDir = File(folderDir, category.dirName)
            val destFile = File(destDir, file.name)
            entries.add(
                PlanEntry(
                    sourcePath = file.absolutePath,
                    fileName = file.name,
                    size = file.length(),
                    category = category,
                    destinationDir = destDir.absolutePath,
                    destinationFile = destFile.absolutePath,
                    collides = destFile.exists(),
                )
            )
        }

        val perCategory = entries.groupingBy { it.category }.eachCount()
        return Plan(entries.sortedWith(
            compareBy({ it.category.ordinal }, { it.fileName.lowercase() })
        ), perCategory)
    }

    // Extension sets mirror FolderOrganiserViewModel's display classification.
    private val IMG_EXTS = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "svg", "heic", "heif", "raw", "tiff")
    private val VID_EXTS = setOf("mp4", "mkv", "avi", "mov", "3gp", "flv", "wmv", "webm", "ts", "m4v")
    private val AUD_EXTS = setOf("mp3", "wav", "flac", "aac", "ogg", "wma", "m4a", "opus", "amr")
    private val DOC_EXTS = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
        "txt", "csv", "rtf", "html", "htm", "xml", "json",
    )
    private val ARC_EXTS = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso", "dmg")
}
