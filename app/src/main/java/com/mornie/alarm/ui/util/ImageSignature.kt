package com.mornie.alarm.ui.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/**
 * Tiny average-hash signature used by the photo mission. It is intentionally simple:
 * it can tell "roughly the same scene" from "a completely different one", and nothing
 * more. It is never presented as object recognition.
 */
object ImageSignature {

    fun fromBitmap(bitmap: Bitmap): String {
        val small = Bitmap.createScaledBitmap(bitmap, 8, 8, true)
        val values = IntArray(64)
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val pixel = small.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                values[y * 8 + x] = (r * 299 + g * 587 + b * 114) / 1000
            }
        }
        if (small !== bitmap) small.recycle()
        val average = values.average()
        return values.joinToString("") { if (it >= average) "1" else "0" }
    }

    fun fromFile(path: String, maxDimension: Int = 720): String? = runCatching {
        val file = File(path)
        if (!file.exists()) return null
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        val scale = maxOf(options.outWidth, options.outHeight).coerceAtLeast(1) / maxDimension.toFloat()
        options.inSampleSize = scale.toInt().coerceAtLeast(1)
        options.inJustDecodeBounds = false
        val bitmap = BitmapFactory.decodeFile(path, options) ?: return null
        val signature = fromBitmap(bitmap)
        bitmap.recycle()
        signature
    }.getOrNull()

    fun distance(a: String, b: String): Int {
        if (a.length != b.length || a.isEmpty()) return a.length.coerceAtLeast(b.length)
        return a.indices.count { a[it] != b[it] }
    }
}
