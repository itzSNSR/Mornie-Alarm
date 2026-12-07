package com.mornie.alarm.ui.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.Color
import com.mornie.alarm.ui.theme.Lavender
import com.mornie.alarm.ui.theme.Mint
import com.mornie.alarm.ui.theme.Peach
import com.mornie.alarm.ui.theme.Sunshine
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class BuiltInWallpaper(
    val ref: String,
    val title: String,
    val description: String,
    val top: Color,
    val bottom: Color,
)

object WallpaperCatalog {
    val all = listOf(
        BuiltInWallpaper("builtin:sunshine", "Sunshine", "Warm morning light", Sunshine, Color(0xFFFFE7B0)),
        BuiltInWallpaper("builtin:sunset", "Sunset", "Peach and amber", Peach, Color(0xFFFFD3B8)),
        BuiltInWallpaper("builtin:midnight", "Midnight", "A calm dark sky", Color(0xFF2A2A3E), Color(0xFF15151D)),
        BuiltInWallpaper("builtin:mint", "Mint", "Soft morning green", Mint, Color(0xFFD9F0E1)),
        BuiltInWallpaper("builtin:lavender", "Lavender", "Quiet purple dawn", Lavender, Color(0xFFE4DAFF)),
        BuiltInWallpaper("builtin:dusk", "Dusk", "Sunset into night", Color(0xFFFFB27A), Color(0xFF4B3D62)),
    )

    fun byRef(ref: String?): BuiltInWallpaper? = all.firstOrNull { it.ref == ref }
}

/**
 * Copies a user-chosen image into app-private storage, downscaled so an alarm never
 * has to decode a 50 MP photo at 3 a.m. Files live in filesDir/wallpapers.
 */
object WallpaperStore {

    private const val MAX_DIMENSION = 1440

    fun import(context: Context, uri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
            val target = File(dir, "wp_${UUID.randomUUID()}.jpg")
            val bitmap = decode(context, uri, MAX_DIMENSION) ?: return null
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bitmap.recycle()
            target.absolutePath
        }.getOrNull()
    }

    fun decode(context: Context, ref: String?, maxDimension: Int = MAX_DIMENSION): Bitmap? {
        if (ref.isNullOrBlank()) return null
        return runCatching {
            when {
                ref.startsWith("/") -> decodeFile(ref, maxDimension)
                ref.startsWith("content://") -> decode(context, Uri.parse(ref), maxDimension)
                else -> null
            }
        }.getOrNull()
    }

    private fun decode(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val scale = minOf(
                    maxDimension.toFloat() / info.size.width.coerceAtLeast(1),
                    maxDimension.toFloat() / info.size.height.coerceAtLeast(1),
                    1f,
                )
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream, null, options)
                val scale = minOf(
                    maxDimension.toFloat() / options.outWidth.coerceAtLeast(1),
                    maxDimension.toFloat() / options.outHeight.coerceAtLeast(1),
                    1f,
                )
                options.inSampleSize = scale.toInt().coerceAtLeast(1)
                options.inJustDecodeBounds = false
                context.contentResolver.openInputStream(uri)?.use { second ->
                    BitmapFactory.decodeStream(second, null, options)
                }
            }
        }
    }

    private fun decodeFile(path: String, maxDimension: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        val scale = minOf(
            maxDimension.toFloat() / options.outWidth.coerceAtLeast(1),
            maxDimension.toFloat() / options.outHeight.coerceAtLeast(1),
            1f,
        )
        options.inSampleSize = scale.toInt().coerceAtLeast(1)
        options.inJustDecodeBounds = false
        return BitmapFactory.decodeFile(path, options)
    }

    /** Deletes local wallpaper files no longer referenced by any alarm. */
    fun cleanUnused(context: Context, referenced: Set<String>): Int {
        val dir = File(context.filesDir, "wallpapers")
        if (!dir.exists()) return 0
        var removed = 0
        dir.listFiles()?.forEach { file ->
            if (file.absolutePath !in referenced) {
                if (file.delete()) removed++
            }
        }
        return removed
    }
}
