package com.agon.app.data

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onStart

class MediaRepository(private val context: Context) {

    fun observeLibrary(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }

            override fun onChange(selfChange: Boolean, uri: Uri?) {
                trySend(Unit)
            }
        }
        val resolver = context.contentResolver
        resolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            observer,
        )
        resolver.registerContentObserver(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            true,
            observer,
        )
        awaitClose {
            resolver.unregisterContentObserver(observer)
        }
    }
        .onStart { emit(Unit) }
        .debounce(350)

    fun loadLibrary(): MediaLibrary {
        val photos = queryImages() + queryVideos()
        val items = photos.sortedByDescending { it.dateTaken }
        val albums = items
            .groupBy { it.bucketId }
            .map { (bucketId, group) ->
                val cover = group.first()
                Album(
                    id = bucketId,
                    name = cover.bucketName.ifBlank { "Untitled" },
                    coverUri = cover.uri,
                    photoCount = group.size,
                    lastModified = group.maxOf { it.dateTaken },
                    coverIsVideo = cover.isVideo,
                    videoCount = group.count { it.isVideo },
                )
            }
            .sortedByDescending { it.lastModified }
        return MediaLibrary(photos = items, albums = albums)
    }

    private fun queryImages(): List<Photo> {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        return queryMedia(
            collection = collection,
            isVideo = false,
            idColumn = MediaStore.Images.Media._ID,
            nameColumn = MediaStore.Images.Media.DISPLAY_NAME,
            takenColumn = MediaStore.Images.Media.DATE_TAKEN,
            addedColumn = MediaStore.Images.Media.DATE_ADDED,
            bucketIdColumn = MediaStore.Images.Media.BUCKET_ID,
            bucketNameColumn = MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            widthColumn = MediaStore.Images.Media.WIDTH,
            heightColumn = MediaStore.Images.Media.HEIGHT,
            sizeColumn = MediaStore.Images.Media.SIZE,
            durationColumn = null,
            orientationColumn = MediaStore.Images.Media.ORIENTATION,
        )
    }

    private fun queryVideos(): List<Photo> {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        return queryMedia(
            collection = collection,
            isVideo = true,
            idColumn = MediaStore.Video.Media._ID,
            nameColumn = MediaStore.Video.Media.DISPLAY_NAME,
            takenColumn = MediaStore.Video.Media.DATE_TAKEN,
            addedColumn = MediaStore.Video.Media.DATE_ADDED,
            bucketIdColumn = MediaStore.Video.Media.BUCKET_ID,
            bucketNameColumn = MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            widthColumn = MediaStore.Video.Media.WIDTH,
            heightColumn = MediaStore.Video.Media.HEIGHT,
            sizeColumn = MediaStore.Video.Media.SIZE,
            durationColumn = MediaStore.Video.Media.DURATION,
            orientationColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.MediaColumns.ORIENTATION
            } else {
                null
            },
        )
    }

    private fun queryMedia(
        collection: Uri,
        isVideo: Boolean,
        idColumn: String,
        nameColumn: String,
        takenColumn: String,
        addedColumn: String,
        bucketIdColumn: String,
        bucketNameColumn: String,
        widthColumn: String,
        heightColumn: String,
        sizeColumn: String,
        durationColumn: String?,
        orientationColumn: String?,
    ): List<Photo> {
        val projection = buildList {
            add(idColumn)
            add(nameColumn)
            add(takenColumn)
            add(addedColumn)
            add(bucketIdColumn)
            add(bucketNameColumn)
            add(widthColumn)
            add(heightColumn)
            add(sizeColumn)
            if (durationColumn != null) add(durationColumn)
            if (orientationColumn != null) add(orientationColumn)
        }.toTypedArray()

        val sortOrder = "$takenColumn DESC, $addedColumn DESC"
        val items = ArrayList<Photo>(128)

        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            sortOrder,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(idColumn)
            val nameCol = cursor.getColumnIndexOrThrow(nameColumn)
            val takenCol = cursor.getColumnIndexOrThrow(takenColumn)
            val addedCol = cursor.getColumnIndexOrThrow(addedColumn)
            val bucketIdCol = cursor.getColumnIndexOrThrow(bucketIdColumn)
            val bucketNameCol = cursor.getColumnIndexOrThrow(bucketNameColumn)
            val widthCol = cursor.getColumnIndexOrThrow(widthColumn)
            val heightCol = cursor.getColumnIndexOrThrow(heightColumn)
            val sizeCol = cursor.getColumnIndexOrThrow(sizeColumn)
            val durationCol = durationColumn?.let { cursor.getColumnIndex(it) } ?: -1
            val orientationCol = orientationColumn?.let { cursor.getColumnIndex(it) } ?: -1

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val dateTaken = cursor.getLong(takenCol)
                val dateAddedSeconds = cursor.getLong(addedCol)
                val resolvedDate = when {
                    dateTaken > 0L -> dateTaken
                    dateAddedSeconds > 0L -> dateAddedSeconds * 1000L
                    else -> 0L
                }
                var rawWidth = cursor.getInt(widthCol)
                var rawHeight = cursor.getInt(heightCol)
                val orientation = if (orientationCol >= 0) cursor.getInt(orientationCol) else 0
                if (orientation % 180 != 0 && rawWidth > 0 && rawHeight > 0) {
                    val tmp = rawWidth
                    rawWidth = rawHeight
                    rawHeight = tmp
                }
                items.add(
                    Photo(
                        id = id,
                        uri = ContentUris.withAppendedId(collection, id),
                        name = cursor.getString(nameCol).orEmpty(),
                        dateTaken = resolvedDate,
                        bucketId = cursor.getString(bucketIdCol) ?: "0",
                        bucketName = cursor.getString(bucketNameCol).orEmpty().ifBlank { "Untitled" },
                        width = rawWidth,
                        height = rawHeight,
                        sizeBytes = cursor.getLong(sizeCol),
                        isVideo = isVideo,
                        durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L,
                    ),
                )
            }
        }

        return items
    }
}
