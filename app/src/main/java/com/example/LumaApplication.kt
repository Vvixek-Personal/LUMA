package com.example

import android.app.Application
import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.util.Size
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.memory.MemoryCache
import coil.request.Options
import coil.size.Dimension
import kotlinx.coroutines.CancellationException
import java.io.IOException

class LumaApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .components {
                add(MediaStoreThumbnailFetcher.Factory(applicationContext))
            }
            .crossfade(150)
            .build()
    }

    companion object {
        const val PARAM_GRID_THUMBNAIL = "luma_grid_thumbnail"
    }
}

private class MediaStoreThumbnailFetcher(
    private val context: Context,
    private val uri: Uri,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val targetWidth = (options.size.width as? Dimension.Pixels)?.px ?: DEFAULT_THUMBNAIL_PX
        val targetHeight = (options.size.height as? Dimension.Pixels)?.px ?: DEFAULT_THUMBNAIL_PX

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val bitmap = context.contentResolver.loadThumbnail(
                    uri,
                    Size(targetWidth, targetHeight),
                    null
                )
                return DrawableResult(
                    drawable = BitmapDrawable(context.resources, bitmap),
                    isSampled = true,
                    dataSource = DataSource.DISK
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Fall back to sampled stream decode below
            }
        }

        val sampledBitmap = decodeSampledBitmap(uri, targetWidth, targetHeight)
            ?: throw IOException("Unable to decode thumbnail for $uri")

        return DrawableResult(
            drawable = BitmapDrawable(context.resources, sampledBitmap),
            isSampled = true,
            dataSource = DataSource.DISK
        )
    }

    private fun decodeSampledBitmap(uri: Uri, reqWidth: Int, reqHeight: Int): Bitmap? {
        val resolver = context.contentResolver
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: return null

        val inSample = calculateInSampleSize(boundsOptions, reqWidth, reqHeight)
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = inSample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    class Factory(private val context: Context) : Fetcher.Factory<Uri> {
        override fun create(
            data: Uri,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher? {
            val isGridThumbnail = options.parameters.value<Boolean>(LumaApplication.PARAM_GRID_THUMBNAIL) == true
            if (!isGridThumbnail) return null
            if (data.scheme != ContentResolver.SCHEME_CONTENT) return null
            return MediaStoreThumbnailFetcher(context, data, options)
        }
    }

    companion object {
        private const val DEFAULT_THUMBNAIL_PX = 320
    }
}
