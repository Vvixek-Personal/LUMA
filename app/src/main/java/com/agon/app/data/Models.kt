package com.agon.app.data

import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class Photo(
    val id: Long,
    val uri: Uri,
    val name: String,
    val dateTaken: Long,
    val bucketId: String,
    val bucketName: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val isVideo: Boolean = false,
    val durationMs: Long = 0L,
) {
    val key: String get() = if (isVideo) "v$id" else "i$id"

    fun isReel(): Boolean {
        if (!isVideo) return false
        val labeled = "$name $bucketName".lowercase().let { label ->
            listOf("reel", "reels", "short", "shorts", "tiktok", "instagram", "snapchat", "status")
                .any { token -> label.contains(token) }
        }
        val portrait = width > 0 && height > 0 && height.toFloat() / width.toFloat() >= 1.4f
        val duration = durationMs
        if (labeled && duration in 1_000L..180_000L && (portrait || height >= width)) return true
        if (portrait && duration in 1_500L..90_000L) return true
        return false
    }
}

enum class MediaFilter {
    All,
    Photos,
    Videos,
}

data class Album(
    val id: String,
    val name: String,
    val coverUri: Uri,
    val photoCount: Int,
    val lastModified: Long,
    val coverIsVideo: Boolean = false,
    val videoCount: Int = 0,
    val isUser: Boolean = false,
    val mediaKeys: List<String> = emptyList(),
)

data class MediaLibrary(
    val photos: List<Photo> = emptyList(),
    val albums: List<Album> = emptyList(),
)

fun Long.toDateHeader(): String {
    if (this <= 0L) return "Unknown date"
    val photoCal = Calendar.getInstance().apply { timeInMillis = this@toDateHeader }
    val now = Calendar.getInstance()
    if (sameDay(now, photoCal)) return "Today"
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (sameDay(yesterday, photoCal)) return "Yesterday"
    val pattern = if (now.get(Calendar.YEAR) == photoCal.get(Calendar.YEAR)) {
        "EEEE, MMMM d"
    } else {
        "MMMM d, yyyy"
    }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(this))
}

enum class DateZoom {
    Years,
    Months,
    Days,
    ;

    fun zoomIn(): DateZoom = when (this) {
        Years -> Months
        Months -> Days
        Days -> Days
    }

    fun zoomOut(): DateZoom = when (this) {
        Days -> Months
        Months -> Years
        Years -> Years
    }
}

fun Long.toMonthHeader(): String {
    if (this <= 0L) return "Unknown"
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(this))
}

fun Long.toYearHeader(): String {
    if (this <= 0L) return "Unknown"
    return SimpleDateFormat("yyyy", Locale.getDefault()).format(Date(this))
}

fun List<Photo>.groupedByDate(): List<Pair<String, List<Photo>>> = groupedBy(DateZoom.Days)

fun List<Photo>.groupedBy(zoom: DateZoom): List<Pair<String, List<Photo>>> {
    if (isEmpty()) return emptyList()
    val groups = linkedMapOf<String, MutableList<Photo>>()
    forEach { photo ->
        val key = when (zoom) {
            DateZoom.Days -> photo.dateTaken.toDateHeader()
            DateZoom.Months -> photo.dateTaken.toMonthHeader()
            DateZoom.Years -> photo.dateTaken.toYearHeader()
        }
        groups.getOrPut(key) { mutableListOf() }.add(photo)
    }
    return groups.map { it.key to it.value }
}

private fun sameDay(a: Calendar, b: Calendar): Boolean {
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

fun Long.formatDuration(): String {
    val totalSec = (coerceAtLeast(0L) / 1000L).toInt()
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun List<Photo>.filtered(mediaFilter: MediaFilter): List<Photo> {
    return when (mediaFilter) {
        MediaFilter.All -> this
        MediaFilter.Photos -> filter { !it.isVideo }
        MediaFilter.Videos -> filter { it.isVideo }
    }
}

fun List<Photo>.itemCountLabel(): String {
    val videos = count { it.isVideo }
    val photos = size - videos
    return when {
        size == 0 -> "0 items"
        photos == 0 && videos == 1 -> "1 video"
        photos == 0 -> "$videos videos"
        videos == 0 && photos == 1 -> "1 photo"
        videos == 0 -> "$photos photos"
        else -> "$size items"
    }
}
