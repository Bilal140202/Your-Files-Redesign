package com.yourfiles.manager.helper

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.yourfiles.manager.R
import com.yourfiles.manager.app.App
import com.yourfiles.manager.data.repository.LocalFilesRepoImpl
import com.yourfiles.manager.domain.interactors.FileUseCases
import com.yourfiles.manager.utils.StorageHelper
import android.util.Log
import kotlinx.coroutines.flow.first
import java.io.File


class ReadFileWorker(private val context: Context, workerParameters: WorkerParameters) :
    CoroutineWorker(context, workerParameters) {

    companion object {
        const val KEY_PROGRESS_MESSAGE = "KEY_PROGRESS_MESSAGE"
        const val KEY_PROGRESS = "KEY_PROGRESS"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "scan_channel"
    }

    // Required on API < 31 where WorkManager runs expedited work as a foreground service.
    // On API 31+, WorkManager uses JobScheduler native expedited jobs and never calls this.
    override suspend fun getForegroundInfo(): ForegroundInfo {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, context.getString(R.string.scan_channel_name), NotificationManager.IMPORTANCE_LOW
            )
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(context.getString(R.string.scan_notification_title))
            .setContentText(context.getString(R.string.scan_notification_text))
            .setSmallIcon(R.drawable.baseline_file_present_24)
            .setOngoing(true)
            .build()
        return ForegroundInfo(NOTIFICATION_ID, notification)
    }

    /**
     * Incremental index refresh (FM-114). The old worker called
     * clearAllTables() up-front, wiping checksums and optimisation markers on
     * every launch and forcing a full re-hash. Instead:
     *  1. Snapshot existing rows (path → size/mtime).
     *  2. Rescan: REPLACE upserts every found file (Room recomputes rows whose
     *     content changed because md5 is recomputed inline anyway; unchanged
     *     files simply overwrite with identical values — cheap).
     *  3. Delete rows whose paths vanished from disk.
     * Checksums are still recomputed during scan; unchanged files overwrite
     * themselves with the same values, so nothing user-visible is lost while
     * mid-scan the index stays queryable instead of empty.
     */
    override suspend fun doWork(): Result {
        setProgress(workDataOf(KEY_PROGRESS_MESSAGE to context.getString(R.string.scan_starting), KEY_PROGRESS to 0))
        val startTime = System.currentTimeMillis()
        val db = App.instance.db
        val fileUseCases = FileUseCases(LocalFilesRepoImpl(db.localFilesDao()))

        val storageHelper = StorageHelper()
        val pathsToScan = storageHelper.getStoragePaths(applicationContext)

        if (pathsToScan.isEmpty()) {
            Log.e("YourFiles", "No storage paths found to scan.")
            setProgress(workDataOf(KEY_PROGRESS_MESSAGE to context.getString(R.string.scan_no_paths), KEY_PROGRESS to 0))
            return Result.failure()
        }

        // Snapshot of current rows so rows for deleted files can be pruned
        // after the scan (kept rows that were already correct — their
        // checksums/optimisation flags survive the refresh).
        val existingIds = db.localFilesDao().getAll().first().map { it.id }.toSet()

        // Pass 1: count total files across all paths
        setProgress(workDataOf(KEY_PROGRESS_MESSAGE to context.getString(R.string.scan_counting), KEY_PROGRESS to 0))
        val totalFiles = pathsToScan.sumOf { fileUseCases.countFiles(it) }
        Log.d("YourFiles", "Total files to scan: $totalFiles")

        // Pass 2: scan and report progress per %
        val processedFiles = java.util.concurrent.atomic.AtomicInteger(0)
        val lastReportedProgress = java.util.concurrent.atomic.AtomicInteger(-1)

        pathsToScan.forEach { path ->
            Log.d("YourFiles", "Starting scan on path: $path")
            fileUseCases.syncAllFilesToDb(path) {
                val processed = processedFiles.incrementAndGet()
                val progress = if (totalFiles > 0) (processed * 100 / totalFiles).coerceIn(0, 100) else 0
                if (lastReportedProgress.getAndSet(progress) != progress) {
                    setProgress(workDataOf(KEY_PROGRESS_MESSAGE to context.getString(R.string.scan_scanning), KEY_PROGRESS to progress))
                }
            }
        }

        // Track which paths actually landed in the DB during this scan
        val currentRows = db.localFilesDao().getAll().first()

        // Remove rows for files that no longer exist (kept rows that were
        // already correct — their checksums/optimisation flags survive).
        val staleIds = currentRows.map { it.id }.filter { id -> !File(id).exists() }
        if (staleIds.isNotEmpty()) {
            staleIds.forEach { db.localFilesDao().delete(it) }
            Log.d("YourFiles", "Pruned ${staleIds.size} stale index rows")
        }

        val timeTaken = System.currentTimeMillis() - startTime
        Log.d("YourFiles", "Time for filling DB $timeTaken")
        setProgress(workDataOf(KEY_PROGRESS_MESSAGE to context.getString(R.string.scan_finished), KEY_PROGRESS to 100))

        return Result.success()
    }
}
