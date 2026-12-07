package com.example.data.model

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class MediaPhoto(
    val id: Long,
    val contentUri: Uri,
    val displayName: String,
    val dateTakenMillis: Long,
    val bucketId: Long,
    val bucketDisplayName: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val mimeType: String
)

@Immutable
data class MediaAlbum(
    val bucketId: Long,
    val name: String,
    val coverUri: Uri,
    val photoCount: Int,
    val latestDateMillis: Long
)

@Immutable
data class PhotoDateSection(
    val id: String,
    val label: String,
    val photos: List<MediaPhoto>
)

enum class MediaAccessStatus {
    GrantedFull,
    GrantedLimited,
    Denied
}
