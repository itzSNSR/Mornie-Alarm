package com.mornie.alarm.ui.util

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.mornie.alarm.ui.wallpaper.WallpaperStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Decodes app-private wallpapers off the main thread at a bounded size. A missing or
 * corrupt file returns null and the caller draws its default background instead.
 */
@Composable
fun LocalBitmapImage(
    path: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    maxDimension: Int = 1440,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, path, maxDimension) {
        value = withContext(Dispatchers.IO) {
            WallpaperStore.decode(context, path, maxDimension)
        }
    }
    bitmap?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
        )
    }
}
