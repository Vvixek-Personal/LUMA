package com.agon.app.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.agon.app.data.DateZoom
import com.agon.app.data.Photo
import com.agon.app.data.groupedBy

@Composable
fun PhotoGrid(
    photos: List<Photo>,
    onPhotoClick: (Photo) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    header: @Composable (() -> Unit)? = null,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(bottom = 108.dp),
    gridMinSize: Dp = 112.dp,
    selectedKeys: Set<String> = emptySet(),
    selectionMode: Boolean = false,
    favoritedKeys: Set<String> = emptySet(),
    onPhotoLongClick: (Photo) -> Unit = {},
    dateZoom: DateZoom = DateZoom.Days,
    onDateZoomChange: (DateZoom) -> Unit = {},
    showWordmark: Boolean = false,
    pinchEnabled: Boolean = true,
    keepAspectRatio: Boolean = true,
    showDate: Boolean = false,
    onContextAction: ((Photo, PhotoAction) -> Unit)? = null,
) {
    val groups = remember(photos, dateZoom) { photos.groupedBy(dateZoom) }
    val haptics = rememberLumaHaptics()
    val widthDp = LocalConfiguration.current.screenWidthDp
    val tablet = widthDp >= 600
    val minSize = when (dateZoom) {
        DateZoom.Years -> if (tablet) 84.dp else 72.dp
        DateZoom.Months -> if (tablet) 112.dp else 100.dp
        DateZoom.Days -> if (tablet) 140.dp else 128.dp.coerceAtLeast(gridMinSize)
    }
    val gap = when (dateZoom) {
        DateZoom.Years -> 6.dp
        DateZoom.Months -> 4.dp
        DateZoom.Days -> 3.dp
    }
    val corner = when (dateZoom) {
        DateZoom.Years -> 16.dp
        DateZoom.Months -> 12.dp
        DateZoom.Days -> 8.dp
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minSize),
        state = state,
        modifier = modifier
            .fillMaxSize()
            .then(
                if (pinchEnabled) {
                    Modifier.pointerInput(dateZoom) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var zoom = 1f
                            var pinched = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.count { it.pressed }
                                if (pressed < 2) {
                                    if (pinched) break else continue
                                }
                                val factor = event.calculateZoom()
                                if (factor != 1f) {
                                    zoom *= factor
                                    pinched = true
                                    event.changes.forEach { it.consume() }
                                }
                            }
                            if (pinched) {
                                when {
                                    zoom > 1.12f -> {
                                        val next = dateZoom.zoomIn()
                                        if (next != dateZoom) {
                                            haptics.gesture()
                                            onDateZoomChange(next)
                                        }
                                    }
                                    zoom < 0.9f -> {
                                        val next = dateZoom.zoomOut()
                                        if (next != dateZoom) {
                                            haptics.gesture()
                                            onDateZoomChange(next)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                },
            ),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (showWordmark || title != null) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "title") {
                if (showWordmark) {
                    LumaWordmark(
                        subtitle = when (dateZoom) {
                            DateZoom.Years -> "Years"
                            DateZoom.Months -> "Months"
                            DateZoom.Days -> title ?: "Library"
                        },
                        modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 6.dp, bottom = 0.dp),
                    )
                } else {
                    Text(
                        text = title.orEmpty(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                }
            }
        }
        if (header != null) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "header") {
                header()
            }
        }
        groups.forEach { (date, dayPhotos) ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "date-$date-${dateZoom.name}") {
                Text(
                    text = date,
                    style = when (dateZoom) {
                        DateZoom.Years -> MaterialTheme.typography.headlineSmall
                        DateZoom.Months -> MaterialTheme.typography.titleLarge
                        DateZoom.Days -> MaterialTheme.typography.titleSmall
                    },
                    fontWeight = if (dateZoom == DateZoom.Days) FontWeight.Medium else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = 20.dp,
                        end = 16.dp,
                        top = if (dateZoom == DateZoom.Days) 14.dp else 16.dp,
                        bottom = 6.dp,
                    ),
                )
            }
            items(
                items = dayPhotos,
                key = { it.key },
            ) { photo ->
                PhotoThumbnail(
                    photo = photo,
                    onClick = { onPhotoClick(photo) },
                    onLongClick = {
                        haptics.press()
                        onPhotoLongClick(photo)
                    },
                    selected = photo.key in selectedKeys,
                    selectionMode = selectionMode,
                    favorited = photo.key in favoritedKeys,
                    keepAspectRatio = keepAspectRatio,
                    showDate = showDate,
                    contentDescription = photo.name.ifBlank { "Photo from $date" },
                    onContextAction = onContextAction?.let { handler -> { action -> handler(photo, action) } },
                    cornerRadius = corner,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}
