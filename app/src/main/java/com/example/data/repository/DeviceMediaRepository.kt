package com.example.data.repository

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.example.data.model.MediaPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext

class DeviceMediaRepository(
    private val context: Context,
    private val fallbackAlbumName: String
) : MediaRepository {

    private val contentResolver: ContentResolver = context.contentResolver

    override suspend fun loadPhotos(): List<MediaPhoto> = withContext(Dispatchers.IO) {
        val photos = mutableListOf<MediaPhoto>()
        val collection: Uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DATE_MODIFIED,
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.MIME_TYPE
        )

        val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC, ${MediaStore.Images.Media.DATE_ADDED} DESC"

        contentResolver.query(
            collection,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
            val dateTakenCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
            val dateAddedCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
            val dateModifiedCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)
            val bucketIdCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_ID)
            val bucketNameCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val widthCol = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH)
            val heightCol = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT)
            val sizeCol = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
            val mimeTypeCol = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val contentUri = ContentUris.withAppendedId(collection, id)
                val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""

                val dateTaken = if (dateTakenCol >= 0) cursor.getLong(dateTakenCol) else 0L
                val dateModified = if (dateModifiedCol >= 0) cursor.getLong(dateModifiedCol) * 1000L else 0L
                val dateAdded = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol) * 1000L else 0L
                val effectiveDateMillis = when {
                    dateTaken > 0L -> dateTaken
                    dateModified > 0L -> dateModified
                    else -> dateAdded
                }

                val bucketId = if (bucketIdCol >= 0) cursor.getLong(bucketIdCol) else 0L
                val bucketName = if (bucketNameCol >= 0) {
                    cursor.getString(bucketNameCol)?.takeIf { it.isNotBlank() } ?: fallbackAlbumName
                } else {
                    fallbackAlbumName
                }
                val width = if (widthCol >= 0) cursor.getInt(widthCol) else 0
                val height = if (heightCol >= 0) cursor.getInt(heightCol) else 0
                val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                val mimeType = if (mimeTypeCol >= 0) {
                    cursor.getString(mimeTypeCol)?.takeIf { it.isNotBlank() } ?: "image/*"
                } else {
                    "image/*"
                }

                photos.add(
                    MediaPhoto(
                        id = id,
                        contentUri = contentUri,
                        displayName = displayName,
                        dateTakenMillis = effectiveDateMillis,
                        bucketId = bucketId,
                        bucketDisplayName = bucketName,
                        width = width,
                        height = height,
                        sizeBytes = sizeBytes,
                        mimeType = mimeType
                    )
                )
            }
        }

        // Ensure strict descending order by effective timestamp regardless of OEM MediaStore quirks
        photos.sortByDescending { it.dateTakenMillis }
        photos
    }

    override fun observeMediaChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            observer
        )
        awaitClose {
            contentResolver.unregisterContentObserver(observer)
        }
    }.conflate()
}
