package com.gramly.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

object Media {
    private val cache = object : LruCache<String, Bitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /** Copies a picked content Uri into app private storage and returns the file path. */
    fun import(ctx: Context, uri: Uri): String? = try {
        val dir = File(ctx.filesDir, "media").apply { mkdirs() }
        val f = File(dir, "m_${System.currentTimeMillis()}.jpg")
        ctx.contentResolver.openInputStream(uri)?.use { input -> f.outputStream().use { input.copyTo(it) } }
        if (f.length() > 0) f.absolutePath else null
    } catch (e: Exception) {
        null
    }

    fun load(path: String, maxDim: Int = 1080): ImageBitmap? {
        cache.get(path)?.let { return it.asImageBitmap() }
        return try {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, o)
            var s = 1
            while (o.outWidth / (s * 2) >= maxDim && o.outHeight / (s * 2) >= maxDim) s *= 2
            val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s }) ?: return null
            cache.put(path, bmp)
            bmp.asImageBitmap()
        } catch (e: Throwable) {
            null
        }
    }
}
