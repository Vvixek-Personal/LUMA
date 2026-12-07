package com.example

import android.net.Uri
import com.example.data.model.MediaPhoto
import com.example.domain.PhotoGrouping
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhotoGroupingTest {

    private fun photo(
        id: Long,
        dateMillis: Long,
        bucketId: Long = 1L,
        bucketName: String = "Camera"
    ): MediaPhoto = MediaPhoto(
        id = id,
        contentUri = Uri.parse("content://media/external/images/media/$id"),
        displayName = "IMG_$id.jpg",
        dateTakenMillis = dateMillis,
        bucketId = bucketId,
        bucketDisplayName = bucketName,
        width = 4000,
        height = 3000,
        sizeBytes = 2_000_000L,
        mimeType = "image/jpeg"
    )

    @Test
    fun `groupPhotosByDate groups today yesterday and older dates accurately`() {
        val tz = TimeZone.getTimeZone("UTC")
        val now = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.DECEMBER, 7, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val todayPhoto = photo(1L, now - 3600_000L)
        val yesterdayPhoto = photo(2L, now - 24L * 3600_000L)
        val lastYearPhoto = photo(
            3L,
            Calendar.getInstance(tz, Locale.US).apply {
                set(2025, Calendar.OCTOBER, 12, 10, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        )

        val sections = PhotoGrouping.groupPhotosByDate(
            photos = listOf(todayPhoto, yesterdayPhoto, lastYearPhoto),
            todayLabel = "Today",
            yesterdayLabel = "Yesterday",
            nowMillis = now,
            timeZone = tz,
            locale = Locale.US
        )

        assertEquals(3, sections.size)
        assertEquals("Today", sections[0].label)
        assertEquals("Yesterday", sections[1].label)
        assertEquals("Oct 12, 2025", sections[2].label)
    }

    @Test
    fun `deriveAlbums aggregates counts and picks newest cover photo`() {
        val photos = listOf(
            photo(id = 10L, dateMillis = 3000L, bucketId = 100L, bucketName = "Camera"),
            photo(id = 9L, dateMillis = 2000L, bucketId = 200L, bucketName = "Screenshots"),
            photo(id = 8L, dateMillis = 1000L, bucketId = 100L, bucketName = "Camera")
        )

        val albums = PhotoGrouping.deriveAlbums(photos, fallbackAlbumName = "Other")

        assertEquals(2, albums.size)
        assertEquals("Camera", albums[0].name)
        assertEquals(2, albums[0].photoCount)
        assertEquals(Uri.parse("content://media/external/images/media/10"), albums[0].coverUri)
        assertEquals("Screenshots", albums[1].name)
        assertEquals(1, albums[1].photoCount)
    }
}
