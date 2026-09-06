package com.yourfiles.manager.domain.interactors

import android.text.format.Formatter
import com.yourfiles.manager.app.App
import com.yourfiles.manager.data.model.LocalFile
import com.yourfiles.manager.data.model.toLocalFile
import com.yourfiles.manager.domain.repository.LocalFilesRepo
import com.yourfiles.manager.utils.getMimeType
import com.yourfiles.manager.utils.partialMd5
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import android.util.Log
import java.io.File
import java.util.Date

/**
 * Meaningful size thresholds. The old "large" filter was >5,000 BYTES (5 KB),
 * which listed nearly every file on the device (FM-103).
 */
object SizeThresholds {
    const val LARGE_FILE_BYTES: Long = 10L * 1024 * 1024      // 10 MB
    const val LARGE_IMAGE_BYTES: Long = 5L * 1024 * 1024      // 5 MB
    const val OPTIMIZABLE_IMAGE_BYTES: Long = 1L * 1024 * 1024 // 1 MB
}

/** Max concurrent directory recursions (FM-121: was unbounded). */
private val IO_SEMAPHORE = Semaphore(permits = 8)

class FileUseCases(private val repo: LocalFilesRepo) {

    suspend fun insertFile(localFile: LocalFile) {
        repo.insertFile(localFile)
    }

    suspend fun countFiles(directoryName: String): Int = withContext(Dispatchers.IO) {
        suspend fun countDir(dir: File): Int = coroutineScope {
            val entries = dir.listFiles() ?: return@coroutineScope 0
            var fileCount = 0
            val subdirs = mutableListOf<File>()
            for (entry in entries) {
                when {
                    entry.isFile -> fileCount++
                    entry.isDirectory -> subdirs.add(entry)
                }
            }
            val subCounts = subdirs.map { async {
                IO_SEMAPHORE.withPermit { countDir(it) }
            } }.awaitAll()
            fileCount + subCounts.sum()
        }

        val root = File(directoryName)
        if (root.exists() && root.isDirectory) countDir(root) else 0
    }

    suspend fun syncAllFilesToDb(
        directoryName: String,
        onFileProcessed: (suspend () -> Unit)? = null,
    ) = coroutineScope {
        val channel = Channel<List<LocalFile>>(capacity = Channel.BUFFERED)

        // Producer: traverse directories (bounded concurrency), compute partial MD5 inline
        launch {
            traverseDir(File(directoryName), channel)
            channel.close()
        }

        // Consumer: each batch is its own Room transaction (no long-lived lock)
        for (batch in channel) {
            repo.insertAll(batch)
            repeat(batch.size) { onFileProcessed?.invoke() }
        }
    }

    private suspend fun traverseDir(dir: File, channel: Channel<List<LocalFile>>) {
        if (!dir.exists() || !dir.isDirectory) return
        val entries = dir.listFiles() ?: return
        val fileList = mutableListOf<File>()
        val subDirs = mutableListOf<File>()
        for (entry in entries) {
            when {
                entry.isFile -> fileList.add(entry)
                entry.isDirectory -> subDirs.add(entry)
            }
        }

        if (fileList.isNotEmpty()) {
            val batch = coroutineScope {
                fileList.map { file ->
                    async(Dispatchers.IO) {
                        IO_SEMAPHORE.withPermit { file.toLocalFile(md5 = file.partialMd5()) }
                    }
                }.awaitAll()
            }
            channel.send(batch)
        }

        coroutineScope {
            subDirs.forEach { subDir -> launch {
                IO_SEMAPHORE.withPermit { traverseDir(subDir, channel) }
            } }
        }
    }

    suspend fun getFileById(fileId: String): LocalFile? {
        return repo.getFileById(fileId)
    }

    suspend fun deleteFile(fileIdentity: String) {
        return repo.deleteFile(fileIdentity)
    }

    suspend fun deleteFiles(ids: List<String>) {
        return repo.deleteFiles(ids)
    }

    fun getMediaFiles(): Flow<List<LocalFile>> {
        return repo.getFilesViaQuery("SELECT * FROM localfile WHERE mimeType LIKE 'image/%' OR mimeType LIKE 'video/%' ORDER BY id")
    }

    fun getLargeFiles(): Flow<List<LocalFile>> {
        return repo.getFilesViaQuery(
            "SELECT * FROM localfile WHERE size > ${SizeThresholds.LARGE_FILE_BYTES} ORDER BY size DESC"
        )
    }

    fun getVideoFiles(): Flow<List<LocalFile>> {
        return repo.getFilesViaQuery("SELECT * FROM localfile WHERE mimeType LIKE 'video/%' ORDER BY size DESC")
    }

    fun getImageFiles(): Flow<List<LocalFile>> {
        return repo.getFilesViaQuery("SELECT * FROM localfile WHERE mimeType LIKE 'image/%' ORDER BY size DESC")
    }

    fun getLargeImageFiles(): Flow<List<LocalFile>> {
        return repo.getFilesViaQuery(
            "SELECT * FROM localfile WHERE mimeType LIKE 'image/%' AND size > ${SizeThresholds.LARGE_IMAGE_BYTES} ORDER BY size DESC"
        )
    }

    fun getDuplicateMediaFiles(): Flow<Map<String, List<LocalFile>>> {
        return repo.getDuplicateMediaFiles()
            .map { files -> files.groupBy { it.md5CheckSum!! } }
    }

    fun getDuplicateCopies(): Flow<List<LocalFile>> {
        return repo.getDuplicateCopies()
    }

    fun getFilesByCategory(category: String): Flow<List<LocalFile>> {
        return when (category) {
            "category_images" -> getImageFiles()
            "category_videos" -> getVideoFiles()
            "category_large_files" -> getLargeFiles()
            "category_screenshots" -> getScreenshotFiles()
            "category_duplicates" -> getDuplicateCopies()
            else -> flowOf(emptyList())
        }
    }

    /**
     * Files grouped by identical checksum. The md5 value originates from our
     * own index, but the query binds it as a parameter so no interpolation
     * can ever reach SQL text (FM-119).
     */
    fun getFilesByMd5(md5: String): Flow<List<LocalFile>> {
        return repo.getFilesViaQueryWithArgs(
            "SELECT * FROM localfile WHERE md5 = ?",
            listOf(md5),
        )
    }

    fun getScreenshotFiles(): Flow<List<LocalFile>> {
        return repo.getFilesViaQuery(
            "SELECT * FROM localfile WHERE mimeType LIKE 'image/%' AND id LIKE '%screenshot%' ORDER BY modifiedTime DESC"
        ).flowOn(Dispatchers.IO)
    }

    fun getOptimizableImages(): Flow<List<LocalFile>> {
        return repo.getFilesViaQuery(
            "SELECT * FROM localfile WHERE mimeType = 'image/jpeg' AND size > ${SizeThresholds.OPTIMIZABLE_IMAGE_BYTES} AND isOptimised = 0 ORDER BY size DESC"
        ).flowOn(Dispatchers.IO)
    }

    suspend fun applyOptimisationResults(results: List<Pair<String, Long>>) {
        repo.applyOptimisationResults(results)
    }
}

/**
 * Human-readable summary of a file for the viewer info sheet.
 * Must be called off the main thread (it stats the file).
 */
fun getFileInfo(fileId: String): String {
    val file = File(fileId)
    if (!file.exists()) return "-"

    val context = App.instance
    val formattedSize = Formatter.formatFileSize(context, file.length())

    return "File size : $formattedSize" +
            "\nFile Type : ${getMimeType(fileId)}" +
            "\nFile Name : ${file.name}" +
            "\nLocation : $fileId" +
            "\nLast Modified : ${
                file.lastModified().run {
                    java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
                        .format(Date(this))
                }
            }"
}
