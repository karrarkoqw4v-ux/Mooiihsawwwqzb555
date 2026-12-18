package com.appbuilder.app.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File

object IconUtil {
    /** يقرأ صورة من المعرض، يقصّها مربعة من المنتصف، يصغّرها، ويحفظها PNG حقيقي. */
    fun cropAndSave(ctx: Context, uri: Uri, target: File): Boolean {
        val input = ctx.contentResolver.openInputStream(uri) ?: return false
        val original = input.use { BitmapFactory.decodeStream(it) } ?: return false
        val side = minOf(original.width, original.height)
        val x = (original.width - side) / 2
        val y = (original.height - side) / 2
        val square = Bitmap.createBitmap(original, x, y, side, side)
        val scaled = Bitmap.createScaledBitmap(square, 512, 512, true)
        target.parentFile?.mkdirs()
        target.outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return true
    }
}
