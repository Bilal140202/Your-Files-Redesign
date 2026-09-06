package com.yourfiles.manager.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.util.Log
import java.io.File
import java.io.FileOutputStream

object ImageOptimizer {

    const val QUALITY = 80
    internal const val EXIF_MARKER = "cc_optimised"

    /**
     * Re-encode a JPEG at [QUALITY] quality. Returns bytes saved
     * (original − new size), or 0 when the file could not be optimized or
     * recompression was not beneficial.
     *
     * Correctness fixes over the previous implementation:
     *  - EXIF orientation is baked into the output bitmap, so optimized
     *    photos no longer come out rotated (FM-113).
     *  - Files that shrink by less than 5% are left untouched — replacing
     *    them used to mark them "optimised" and re-decode for zero benefit.
     */
    fun optimize(filePath: String): Long {
        val file = File(filePath)
        if (!file.exists()) return 0L
        val originalSize = file.length()

        val tempFile = File("$filePath.tmp")
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, bounds)

            val exif = runCatching { ExifInterface(filePath) }.getOrNull()
            val rotation = when (
                exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                ExifInterface.ORIENTATION_TRANSPOSE -> 90f
                ExifInterface.ORIENTATION_TRANSVERSE -> 270f
                else -> 0f
            }

            val bitmap = BitmapFactory.decodeFile(filePath) ?: return 0L
            val oriented = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                if (rotated != bitmap) bitmap.recycle()
                rotated
            } else bitmap

            FileOutputStream(tempFile).use { out ->
                oriented.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)
            }
            oriented.recycle()

            val newSize = tempFile.length()
            // Only replace the original when the saving is meaningful.
            val minSaving = (originalSize * 0.05).toLong().coerceAtLeast(1024L)
            if (newSize + minSaving <= originalSize) {
                if (!tempFile.renameTo(file)) {
                    tempFile.delete()
                    return 0L
                }
                markAsOptimised(filePath)
                originalSize - newSize
            } else {
                tempFile.delete()
                0L
            }
        } catch (_: OutOfMemoryError) {
            Log.w("YourFiles", "OOM optimizing $filePath, skipping")
            tempFile.delete()
            0L
        } catch (e: Exception) {
            Log.e("YourFiles", "Failed to optimize $filePath", e)
            tempFile.delete()
            0L
        }
    }

    private fun markAsOptimised(filePath: String) {
        try {
            val exif = ExifInterface(filePath)
            exif.setAttribute(ExifInterface.TAG_USER_COMMENT, EXIF_MARKER)
            exif.saveAttributes()
        } catch (e: Exception) {
            Log.w("YourFiles", "Failed to write optimised marker to $filePath", e)
        }
    }

    // Rough estimate: JPEG at 80% quality saves ~50% for typical photos.
    fun estimatedSavings(sizeBytes: Long): Long = (sizeBytes * 0.5).toLong()
}
