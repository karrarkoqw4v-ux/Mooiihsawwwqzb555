package com.devicecare.app.core

import android.content.Context
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/** Loads the real launcher icon of an installed app (cached). */
object AppIcons {
    private val cache = LruCache<String, ImageBitmap>(120)

    fun load(ctx: Context, pkg: String, px: Int = 128): ImageBitmap? {
        cache.get(pkg)?.let { return it }
        return try {
            val d = ctx.packageManager.getApplicationIcon(pkg)
            val bmp = d.toBitmap(px, px).asImageBitmap()
            cache.put(pkg, bmp)
            bmp
        } catch (e: Exception) {
            null
        }
    }
}
