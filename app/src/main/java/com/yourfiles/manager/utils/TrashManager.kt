package com.yourfiles.manager.utils

import android.content.Context
import android.content.SharedPreferences
import com.yourfiles.manager.app.App
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject

/**
 * Holds metadata about the current trash contents.
 */
data class TrashInfo(val fileCount: Int, val totalSize: Long)

/**
 * Result of a move-to-trash batch. Failures are always reported — the UI
 * must never pretend a delete succeeded when it did not (FM-003).
 */
data class TrashResult(
    val moved: Map<String, String> = emptyMap(),
    val failed: Map<String, String> = emptyMap(),
) {
    val isFullSuccess: Boolean get() = failed.isEmpty()
    val hasPartialFailure: Boolean get() = moved.isNotEmpty() && failed.isNotEmpty()
}

/**
 * Singleton utility for safely moving deleted files to a trash folder instead of
 * permanently deleting them. Files are stored under the app's external files directory
 * so they survive across app restarts but are cleaned up when the app is uninstalled.
 *
 * Trash location: /Android/data/com.yourfiles.manager/files/Trash/
 *
 * Original paths are persisted in SharedPreferences so restore works across app restarts.
 */
object TrashManager {

    private const val TRASH_DIR_NAME = "Trash"
    private const val TRASH_RETENTION_DAYS = 30L
    private const val PREFS_NAME = "trash_records"
    private const val KEY_RECORDS = "records"

    private val _trashInfo = MutableStateFlow(TrashInfo(fileCount = 0, totalSize = 0L))

    /** Flow that emits the current trash state (count + size) whenever it changes. */
    val trashInfo: StateFlow<TrashInfo> = _trashInfo.asStateFlow()

    // ────────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ────────────────────────────────────────────────────────────────────────────

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Persist the full trash record map to SharedPreferences as JSON.
     * Format: {"records": [{"originalPath":"...","trashPath":"...","timestamp":123}, ...]}
     */
    private fun saveRecords(context: Context, records: Map<String, TrashRecord>) {
        val arr = JSONArray()
        for ((_, record) in records) {
            val obj = JSONObject()
            obj.put("originalPath", record.originalPath)
            obj.put("trashPath", record.trashPath)
            obj.put("timestamp", record.timestamp)
            arr.put(obj)
        }
        getPrefs(context).edit().putString(KEY_RECORDS, arr.toString()).apply()
    }

    /**
     * Load all persisted trash records from SharedPreferences.
     * Returns a map keyed by trashPath for easy lookup.
     */
    private fun loadRecords(context: Context): Map<String, TrashRecord> {
        val json = getPrefs(context).getString(KEY_RECORDS, null) ?: return emptyMap()
        val result = mutableMapOf<String, TrashRecord>()
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val record = TrashRecord(
                    originalPath = obj.getString("originalPath"),
                    trashPath = obj.getString("trashPath"),
                    timestamp = obj.optLong("timestamp", 0L),
                )
                result[record.trashPath] = record
            }
        } catch (_: Exception) {}
        return result
    }

    /**
     * Returns the trash directory, creating it if it does not yet exist.
     */
    private fun getTrashDir(context: Context): File? {
        val baseDir = context.getExternalFilesDir(null) ?: return null
        val trashDir = File(baseDir, TRASH_DIR_NAME)
        if (!trashDir.exists()) {
            val created = trashDir.mkdirs()
            if (!created) return null
        }
        return trashDir
    }

    /**
     * Generates a unique filename inside trash to avoid collisions.
     * Format: `<timestamp_ms>_<originalFileName>`
     */
    private fun uniqueTrashName(file: File): String {
        return "${System.currentTimeMillis()}_${file.name}"
    }

    /**
     * Refreshes the [_trashInfo] state flow with current trash contents
     * (directory sizes included via recursive walk).
     */
    private fun refreshTrashInfo() {
        val context = App.instance
        val files = getTrashFiles(context)
        val count = files.size
        val size = files.sumOf { sizeOf(it) }
        _trashInfo.value = TrashInfo(fileCount = count, totalSize = size)
    }

    /** Recursive size of a file or directory. */
    fun sizeOf(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return try {
            file.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } catch (_: Exception) {
            0L
        }
    }

    // ────────────────────────────────────────────────────────────────────────────
    // Public API
    // ────────────────────────────────────────────────────────────────────────────

    /**
     * Move files to trash. Original paths are persisted so restore works across
     * restarts. Cross-volume items (e.g. SD card → internal trash) fall back to
     * copy-then-delete; items that cannot be moved are returned in
     * [TrashResult.failed] so the caller can tell the user.
     *
     * Must run on Dispatchers.IO.
     */
    suspend fun moveToTrash(filePaths: Set<String>): TrashResult {
        val context = App.instance
        val trashDir = getTrashDir(context)
            ?: return TrashResult(failed = filePaths.associateWith { "Trash folder unavailable" })

        val existingRecords = loadRecords(context).toMutableMap()
        val moved = mutableMapOf<String, String>()
        val failed = linkedMapOf<String, String>()
        val now = System.currentTimeMillis()

        for (filePath in filePaths) {
            val source = File(filePath)
            if (!source.exists()) continue

            var trashFile = File(trashDir, uniqueTrashName(source))
            var ok = source.renameTo(trashFile)

            if (!ok) {
                // Cross-volume or rename refused: copy into trash, then remove original
                // only once the copy is complete. Partial copies are rolled back.
                trashFile = File(trashDir, uniqueTrashName(source))
                try {
                    copyInto(source, trashFile)
                    if (source.isDirectory) source.deleteRecursively() else source.delete()
                    ok = !source.exists()
                    if (!ok) {
                        trashFile.deleteRecursively()
                        failed[filePath] = "Could not remove original after copying to Trash"
                        continue
                    }
                } catch (e: Exception) {
                    trashFile.deleteRecursively()
                    failed[filePath] = e.message ?: "Could not move to Trash"
                    continue
                }
            }

            moved[filePath] = trashFile.absolutePath
            existingRecords[trashFile.absolutePath] = TrashRecord(
                originalPath = filePath,
                trashPath = trashFile.absolutePath,
                timestamp = now,
            )
        }

        saveRecords(context, existingRecords)
        refreshTrashInfo()
        return TrashResult(moved, failed)
    }

    /** Recursive copy used by the trash fallback; throws on partial copies. */
    private fun copyInto(src: File, dest: File) {
        if (src.isDirectory) {
            if (!dest.exists() && !dest.mkdirs()) throw java.io.IOException("Could not create ${dest.name}")
            src.listFiles()?.forEach { child ->
                copyInto(child, File(dest, child.name))
            }
        } else {
            src.inputStream().use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            if (dest.length() != src.length()) {
                dest.delete()
                throw java.io.IOException("Size mismatch while copying ${src.name}")
            }
        }
    }

    /**
     * Restore a single trashed file to its original location using persisted records.
     *
     * @param trashFile the File object in the trash directory
     * @return true if restored successfully
     */
    suspend fun restoreFile(trashFile: File): Boolean {
        val context = App.instance
        val records = loadRecords(context)
        val record = records[trashFile.absolutePath]

        val originalPath = record?.originalPath ?: reconstructOriginalPath(trashFile)
        val originalFile = File(originalPath)

        if (!trashFile.exists()) return false

        // Make sure parent directory exists
        val parentDir = originalFile.parentFile
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs()
        }

        // If something already sits at the original path, restore alongside it
        // rather than silently destroying the occupier.
        val target = if (originalFile.exists()) {
            FileOperations.uniqueDestination(originalFile.parentFile ?: return false, originalFile.name)
        } else originalFile

        val restored = trashFile.renameTo(target)
        if (!restored) {
            // Cross-volume restore: copy back, then purge from trash
            try {
                copyInto(trashFile, target)
                trashFile.deleteRecursively()
            } catch (_: Exception) {
                target.deleteRecursively()
                return false
            }
        }
        val updatedRecords = loadRecords(context).toMutableMap()
        updatedRecords.remove(trashFile.absolutePath)
        saveRecords(context, updatedRecords)
        refreshTrashInfo()
        return true
    }

    /**
     * Undo the last trash operation — move files back to their original locations.
     *
     * @param trashEntries Map of original path -> trash path.
     * @return the number of files that were successfully restored.
     */
    suspend fun undoTrash(trashEntries: Map<String, String>): Int {
        var restoredCount = 0

        for ((originalPath, trashPath) in trashEntries) {
            val trashFile = File(trashPath)
            val originalFile = File(originalPath)

            if (!trashFile.exists()) continue

            val parentDir = originalFile.parentFile
            if (parentDir != null && !parentDir.exists()) {
                if (!parentDir.mkdirs()) continue
            }

            val target = if (originalFile.exists()) {
                FileOperations.uniqueDestination(originalFile.parentFile ?: continue, originalFile.name)
            } else originalFile

            val restored = trashFile.renameTo(target)
            if (restored || runCatching {
                    copyInto(trashFile, target)
                    trashFile.deleteRecursively()
                }.isSuccess
            ) {
                restoredCount++
                val context = App.instance
                val updatedRecords = loadRecords(context).toMutableMap()
                updatedRecords.remove(trashPath)
                saveRecords(context, updatedRecords)
            }
        }

        refreshTrashInfo()
        return restoredCount
    }

    /**
     * Delete files that have been in the trash for longer than [TRASH_RETENTION_DAYS].
     * Uses recursive deletion so trashed folders are actually removed (FM-006).
     */
    suspend fun cleanupOldTrash(context: Context): Int {
        val trashDir = getTrashDir(context) ?: return 0
        val cutoffMillis = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(TRASH_RETENTION_DAYS)
        val trashFiles = trashDir.listFiles()
        var deletedCount = 0
        val records = loadRecords(context).toMutableMap()

        if (trashFiles != null) {
            for (file in trashFiles) {
                if (file.lastModified() < cutoffMillis) {
                    val deleted = if (file.isDirectory) file.deleteRecursively() else file.delete()
                    if (deleted) {
                        deletedCount++
                        records.remove(file.absolutePath)
                    }
                }
            }
        }

        saveRecords(context, records)
        refreshTrashInfo()
        return deletedCount
    }

    /**
     * List all items currently in the trash directory, newest first.
     */
    fun getTrashFiles(context: Context): List<File> {
        val trashDir = getTrashDir(context) ?: return emptyList()
        val files = trashDir.listFiles()
        return files?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    /**
     * Get the persisted original path for a trashed item.
     * Falls back to reconstructing from filename if no record exists.
     */
    fun getOriginalPath(context: Context, trashFile: File): String {
        val records = loadRecords(context)
        return records[trashFile.absolutePath]?.originalPath
            ?: reconstructOriginalPath(trashFile)
    }

    /**
     * Permanently delete every item in the trash directory (folders included).
     */
    suspend fun emptyTrash(context: Context): Int {
        val trashDir = getTrashDir(context) ?: return 0
        val trashFiles = trashDir.listFiles()
        var deletedCount = 0

        if (trashFiles != null) {
            for (file in trashFiles) {
                val deleted = if (file.isDirectory) file.deleteRecursively() else file.delete()
                if (deleted) deletedCount++
            }
        }

        // Clear all persisted records
        saveRecords(context, emptyMap())
        refreshTrashInfo()
        return deletedCount
    }

    /**
     * Permanently remove a single trashed item (folders included).
     */
    suspend fun purgeTrashItem(trashFile: File): Boolean {
        val deleted = if (trashFile.isDirectory) trashFile.deleteRecursively() else trashFile.delete()
        if (deleted) {
            val context = App.instance
            val updatedRecords = loadRecords(context).toMutableMap()
            updatedRecords.remove(trashFile.absolutePath)
            saveRecords(context, updatedRecords)
            refreshTrashInfo()
        }
        return deleted
    }

    /**
     * Reconstruct the original path from a trash item name when no record exists.
     * Trash items are named: `<timestamp_ms>_<originalFileName>` — everything after
     * the first underscore is the original name (later underscores belong to it).
     */
    private fun reconstructOriginalPath(trashFile: File): String {
        val originalName = trashFile.name.substringAfter("_", trashFile.name)
        // Best-effort: restore to Download folder
        val downloadDir = File(
            android.os.Environment.getExternalStorageDirectory(),
            "Download"
        )
        if (downloadDir.exists()) {
            return File(downloadDir, originalName).absolutePath
        }
        return File(trashFile.parentFile ?: trashFile, originalName).absolutePath
    }
}

/** Persistent record for a trashed item. */
data class TrashRecord(
    val originalPath: String,
    val trashPath: String,
    val timestamp: Long = System.currentTimeMillis(),
)
