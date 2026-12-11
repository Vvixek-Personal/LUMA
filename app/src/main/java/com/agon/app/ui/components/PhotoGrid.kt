package com.agon.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.agon.app.data.DateZoom
import com.agon.app.data.Photo
import com.agon.app.data.groupedBy
import com.agon.app.ui.motion.MotionTokens
import kotlin.math.roundToInt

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
    val staggeredState = rememberLazyStaggeredGridState()
    var lastAspectMode by remember { mutableStateOf(keepAspectRatio) }

    LaunchedEffect(keepAspectRatio) {
        if (lastAspectMode != keepAspectRatio) {
            if (keepAspectRatio) {
                val idx = state.firstVisibleItemIndex
                val offset = state.firstVisibleItemScrollOffset
                if (idx > 0 || offset > 0) {
                    staggeredState.scrollToItem(idx, offset)
                }
            } else {
                val idx = staggeredState.firstVisibleItemIndex
                val offset = staggeredState.firstVisibleItemScrollOffset
                if (idx > 0 || offset > 0) {
                    state.scrollToItem(idx, offset)
                }
            }
            lastAspectMode = keepAspectRatio
        }
    }

    val pinchModifier = if (pinchEnabled) {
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
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val availableWidthDp = maxWidth
        val tablet = availableWidthDp >= 600.dp
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current

        val masonryColumns = remember(availableWidthDp, dateZoom, gridMinSize, tablet) {
            computeMasonryColumnCount(
                availableWidth = availableWidthDp,
                dateZoom = dateZoom,
                gridMinSize = gridMinSize,
                tablet = tablet,
            )
        }
        val masonryGap = when (dateZoom) {
            DateZoom.Years -> 5.dp
            DateZoom.Months -> 5.dp
            DateZoom.Days -> 6.dp
        }
        val masonryCorner = when (dateZoom) {
            DateZoom.Years -> 10.dp
            DateZoom.Months -> 12.dp
            DateZoom.Days -> 14.dp
        }
        val masonryEdge = if (tablet) 12.dp else 8.dp

        val squareMinSize = when (dateZoom) {
            DateZoom.Years -> if (tablet) 84.dp else 72.dp
            DateZoom.Months -> if (tablet) 112.dp else 100.dp
            DateZoom.Days -> if (tablet) 140.dp else 128.dp.coerceAtLeast(gridMinSize)
        }
        val squareGap = when (dateZoom) {
            DateZoom.Years -> 6.dp
            DateZoom.Months -> 4.dp
            DateZoom.Days -> 3.dp
        }
        val squareCorner = when (dateZoom) {
            DateZoom.Years -> 16.dp
            DateZoom.Months -> 12.dp
            DateZoom.Days -> 8.dp
        }

        val masonryColumnWidthPx = with(density) {
            val totalGap = masonryGap * (masonryColumns - 1)
            val horizontalPad = masonryEdge * 2
            ((availableWidthDp - totalGap - horizontalPad) / masonryColumns)
                .toPx()
                .roundToInt()
                .coerceAtLeast(160)
        }

        val squareColumnWidthPx = with(density) {
            val cols = ((availableWidthDp + squareGap) / (squareMinSize + squareGap))
                .toInt()
                .coerceAtLeast(1)
            val totalGap = squareGap * (cols - 1)
            ((availableWidthDp - totalGap) / cols)
                .toPx()
                .roundToInt()
                .coerceAtLeast(160)
        }

        AnimatedContent(
            targetState = keepAspectRatio,
            transitionSpec = {
                val duration = if (MotionTokens.isStandardMotion) 180 else 280
                fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))
            },
            label = "grid-aspect-mode",
            modifier = Modifier.fillMaxSize(),
        ) { isMasonry ->
            if (isMasonry) {
                val masonryPadding = PaddingValues(
                    start = contentPadding.calculateStartPadding(layoutDirection) + masonryEdge,
                    top = contentPadding.calculateTopPadding(),
                    end = contentPadding.calculateEndPadding(layoutDirection) + masonryEdge,
                    bottom = contentPadding.calculateBottomPadding(),
                )
                val headerStartPad = (20.dp - masonryEdge).coerceAtLeast(4.dp)
                val headerEndPad = (16.dp - masonryEdge).coerceAtLeast(4.dp)

                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(masonryColumns),
                    state = staggeredState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("photo_masonry_grid")
                        .then(pinchModifier),
                    contentPadding = masonryPadding,
                    verticalItemSpacing = masonryGap,
                    horizontalArrangement = Arrangement.spacedBy(masonryGap),
                ) {
                    if (showWordmark || title != null) {
                        item(span = StaggeredGridItemSpan.FullLine, key = "title") {
                            if (showWordmark) {
                                LumaWordmark(
                                    subtitle = when (dateZoom) {
                                        DateZoom.Years -> "Years"
                                        DateZoom.Months -> "Months"
                                        DateZoom.Days -> title ?: "Library"
                                    },
                                    modifier = Modifier.padding(
                                        start = headerStartPad,
                                        end = headerEndPad,
                                        top = 6.dp,
                                        bottom = 0.dp,
                                    ),
                                )
                            } else {
                                Text(
                                    text = title.orEmpty(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(
                                        start = headerStartPad,
                                        end = headerEndPad,
                                        top = 8.dp,
                                        bottom = 4.dp,
                                    ),
                                )
                            }
                        }
                    }
                    if (header != null) {
                        item(span = StaggeredGridItemSpan.FullLine, key = "header") {
                            header()
                        }
                    }
                    groups.forEach { (date, dayPhotos) ->
                        item(span = StaggeredGridItemSpan.FullLine, key = "date-$date-${dateZoom.name}") {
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
                                    start = headerStartPad,
                                    end = headerEndPad,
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
                                keepAspectRatio = true,
                                showDate = showDate,
                                contentDescription = photo.name.ifBlank { "Photo from $date" },
                                onContextAction = onContextAction?.let { handler -> { action -> handler(photo, action) } },
                                cornerRadius = masonryCorner,
                                columnWidthPx = masonryColumnWidthPx,
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = squareMinSize),
                    state = state,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("photo_square_grid")
                        .then(pinchModifier),
                    contentPadding = contentPadding,
                    verticalArrangement = Arrangement.spacedBy(squareGap),
                    horizontalArrangement = Arrangement.spacedBy(squareGap),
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
                                keepAspectRatio = false,
                                showDate = showDate,
                                contentDescription = photo.name.ifBlank { "Photo from $date" },
                                onContextAction = onContextAction?.let { handler -> { action -> handler(photo, action) } },
                                cornerRadius = squareCorner,
                                columnWidthPx = squareColumnWidthPx,
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun computeMasonryColumnCount(
    availableWidth: Dp,
    dateZoom: DateZoom,
    gridMinSize: Dp,
    tablet: Boolean,
): Int {
    val isCompactGrid = gridMinSize <= 96.dp
    return if (!tablet) {
        when (dateZoom) {
            DateZoom.Days -> when {
                availableWidth < 340.dp -> 2
                isCompactGrid -> 3
                else -> 2
            }
            DateZoom.Months -> if (isCompactGrid) 4 else 3
            DateZoom.Years -> if (isCompactGrid) 5 else 4
        }
    } else {
        when (dateZoom) {
            DateZoom.Days -> {
                val targetTileWidth = (gridMinSize * 1.45f).coerceAtLeast(175.dp)
                (availableWidth / targetTileWidth).toInt().coerceIn(3, 5)
            }
            DateZoom.Months -> (availableWidth / 145.dp).toInt().coerceIn(4, 6)
            DateZoom.Years -> (availableWidth / 110.dp).toInt().coerceIn(5, 8)
        }
    }
}
