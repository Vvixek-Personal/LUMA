package com.agon.app.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MediaDimensionsCache {
    private val cache = object : LruCache<String, Float>(512) {}

    fun get(key: String): Float? = synchronized(cache) {
        cache.get(key)
    }

    fun put(key: String, ratio: Float) {
        if (!ratio.isFinite() || ratio <= 0f) return
        synchronized(cache) {
            cache.put(key, ratio)
        }
    }
}

fun Photo.knownAspectRatio(): Float? {
    if (width > 0 && height > 0) {
        return width.toFloat() / height.toFloat()
    }
    return MediaDimensionsCache.get(key)
}

suspend fun resolveMediaAspectRatio(context: Context, photo: Photo): Float? {
    if (photo.width > 0 && photo.height > 0) {
        val ratio = photo.width.toFloat() / photo.height.toFloat()
        if (ratio.isFinite() && ratio > 0f) {
            MediaDimensionsCache.put(photo.key, ratio)
            return ratio
        }
    }
    MediaDimensionsCache.get(photo.key)?.let { return it }

    val resolved = withContext(Dispatchers.IO) {
        if (photo.isVideo) {
            resolveVideoAspectRatio(context, photo)
        } else {
            resolveImageAspectRatio(context, photo)
        }
    }
    if (resolved != null && resolved.isFinite() && resolved > 0f) {
        MediaDimensionsCache.put(photo.key, resolved)
        return resolved
    }
    return null
}

private fun resolveImageAspectRatio(context: Context, photo: Photo): Float? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    try {
        context.contentResolver.openInputStream(photo.uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
    } catch (_: Exception) {
        return null
    }
    var w = bounds.outWidth
    var h = bounds.outHeight
    if (w <= 0 || h <= 0) return null

    val orientation = try {
        context.contentResolver.openInputStream(photo.uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (_: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }

    val swap = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
        orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
        orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
        orientation == ExifInterface.ORIENTATION_TRANSVERSE
    if (swap) {
        val tmp = w
        w = h
        h = tmp
    }
    return w.toFloat() / h.toFloat()
}

private fun resolveVideoAspectRatio(context: Context, photo: Photo): Float? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, photo.uri)
        var w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            ?.toIntOrNull() ?: 0
        var h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            ?.toIntOrNull() ?: 0
        val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
            ?.toIntOrNull() ?: 0
        if (w <= 0 || h <= 0) return null
        if (rotation % 180 != 0) {
            val tmp = w
            w = h
            h = tmp
        }
        w.toFloat() / h.toFloat()
    } catch (_: Exception) {
        null
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}
