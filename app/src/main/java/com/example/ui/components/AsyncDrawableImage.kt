package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private object DrawableBitmapCache {
    private val cache = ConcurrentHashMap<Int, ImageBitmap>()

    fun get(resId: Int): ImageBitmap? = cache[resId]

    suspend fun load(context: Context, resId: Int): ImageBitmap? {
        cache[resId]?.let { return it }
        return withContext(Dispatchers.IO) {
            cache[resId]?.let { return@withContext it }
            val bmp = BitmapFactory.decodeResource(context.resources, resId)
            val imageBitmap = bmp?.asImageBitmap()
            if (imageBitmap != null) {
                cache[resId] = imageBitmap
            }
            imageBitmap
        }
    }
}

@Composable
fun AsyncDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current.applicationContext
    val imageBitmap by produceState<ImageBitmap?>(
        initialValue = DrawableBitmapCache.get(resId),
        key1 = resId
    ) {
        if (value == null) {
            value = DrawableBitmapCache.load(context, resId)
        }
    }

    val loaded = imageBitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}
