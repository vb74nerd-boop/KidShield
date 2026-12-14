package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.model.CustomMediaSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object CustomMediaStorage {

    private fun mediaDir(context: Context): File {
        return File(context.filesDir, "custom_media").apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun savePickedImage(
        context: Context,
        uri: Uri,
        slot: CustomMediaSlot,
        maxDimensionPx: Int = 1024
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val rawW = boundsOpts.outWidth.coerceAtLeast(1)
            val rawH = boundsOpts.outHeight.coerceAtLeast(1)
            var sampleSize = 1
            while (rawW / sampleSize > maxDimensionPx || rawH / sampleSize > maxDimensionPx) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val targetFile = File(mediaDir(context), slot.fileName)
            FileOutputStream(targetFile).use { out ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            targetFile.absolutePath
        }.getOrNull()
    }

    suspend fun deleteSlotFile(context: Context, slot: CustomMediaSlot) = withContext(Dispatchers.IO) {
        val target = File(mediaDir(context), slot.fileName)
        if (target.exists()) {
            target.delete()
        }
    }

    fun decodeFileBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }
}
