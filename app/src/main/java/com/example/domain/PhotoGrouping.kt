package com.example.domain

import com.example.data.model.MediaAlbum
import com.example.data.model.MediaPhoto
import com.example.data.model.PhotoDateSection
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object PhotoGrouping {

    fun groupPhotosByDate(
        photos: List<MediaPhoto>,
        todayLabel: String,
        yesterdayLabel: String,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault()
    ): List<PhotoDateSection> {
        if (photos.isEmpty()) return emptyList()

        val todayCal = Calendar.getInstance(timeZone, locale).apply {
            timeInMillis = nowMillis
        }
        val todayKey = dayKey(todayCal)

        val yesterdayCal = (todayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayKey = dayKey(yesterdayCal)
        val currentYear = todayCal.get(Calendar.YEAR)

        val sameYearFormat = SimpleDateFormat("EEEE, MMM d", locale).apply {
            this.timeZone = timeZone
        }
        val otherYearFormat = SimpleDateFormat("MMM d, yyyy", locale).apply {
            this.timeZone = timeZone
        }

        val itemCal = Calendar.getInstance(timeZone, locale)
        val grouped = LinkedHashMap<String, Pair<String, MutableList<MediaPhoto>>>()

        for (photo in photos) {
            itemCal.timeInMillis = photo.dateTakenMillis
            val key = dayKey(itemCal)
            val existing = grouped[key]
            if (existing != null) {
                existing.second.add(photo)
            } else {
                val label = when (key) {
                    todayKey -> todayLabel
                    yesterdayKey -> yesterdayLabel
                    else -> {
                        val date = Date(photo.dateTakenMillis)
                        if (itemCal.get(Calendar.YEAR) == currentYear) {
                            sameYearFormat.format(date)
                        } else {
                            otherYearFormat.format(date)
                        }
                    }
                }
                grouped[key] = label to mutableListOf(photo)
            }
        }

        return grouped.entries.map { (key, value) ->
            PhotoDateSection(
                id = key,
                label = value.first,
                photos = value.second
            )
        }
    }

    fun deriveAlbums(
        photos: List<MediaPhoto>,
        fallbackAlbumName: String
    ): List<MediaAlbum> {
        if (photos.isEmpty()) return emptyList()

        val byBucket = LinkedHashMap<Long, MutableList<MediaPhoto>>()
        for (photo in photos) {
            byBucket.getOrPut(photo.bucketId) { mutableListOf() }.add(photo)
        }

        return byBucket.entries.map { (bucketId, bucketPhotos) ->
            // Photos are sorted descending by dateTakenMillis, so first is newest
            val latest = bucketPhotos.first()
            MediaAlbum(
                bucketId = bucketId,
                name = latest.bucketDisplayName.ifBlank { fallbackAlbumName },
                coverUri = latest.contentUri,
                photoCount = bucketPhotos.size,
                latestDateMillis = latest.dateTakenMillis
            )
        }.sortedByDescending { it.latestDateMillis }
    }

    private fun dayKey(cal: Calendar): String {
        val year = cal.get(Calendar.YEAR)
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        return "$year-$dayOfYear"
    }
}
