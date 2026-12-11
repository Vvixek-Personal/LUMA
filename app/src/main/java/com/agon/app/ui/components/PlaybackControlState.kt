package com.agon.app.ui.components

import androidx.compose.runtime.Immutable
import com.agon.app.data.formatDuration
import kotlin.math.roundToLong

enum class VideoDockMode {
    Expanded,
    Minimal,
}

@Immutable
data class PlaybackControlState(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val isMuted: Boolean = false,
    val isLooping: Boolean = false,
    val playbackSpeed: Float = 1f,
    val dockMode: VideoDockMode = VideoDockMode.Expanded,
    val isScrubbing: Boolean = false,
    val scrubFraction: Float = 0f,
    val isHovering: Boolean = false,
    val hoverFraction: Float = 0f,
) {
    val hasDuration: Boolean
        get() = durationMs > 0L

    val playbackProgress: Float
        get() = if (hasDuration) {
            (positionMs.coerceAtLeast(0L).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val bufferedProgress: Float
        get() = if (hasDuration) {
            (bufferedMs.coerceAtLeast(0L).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val displayedProgress: Float
        get() = if (isScrubbing && hasDuration) scrubFraction.coerceIn(0f, 1f) else playbackProgress

    val isInteracting: Boolean
        get() = isScrubbing || isHovering

    val isPreviewVisible: Boolean
        get() = hasDuration && (isScrubbing || isHovering)

    val previewFraction: Float
        get() = when {
            isScrubbing -> scrubFraction
            isHovering -> hoverFraction
            else -> playbackProgress
        }.coerceIn(0f, 1f)

    val previewPositionMs: Long
        get() = sanitizeSeekTargetMs(previewFraction, durationMs)

    val displayedElapsedMs: Long
        get() = if (isScrubbing && hasDuration) previewPositionMs else positionMs.coerceAtLeast(0L)

    val elapsedLabel: String
        get() = displayedElapsedMs.formatDuration()

    val durationLabel: String
        get() = if (hasDuration) durationMs.formatDuration() else "--:--"

    val previewLabel: String
        get() = if (hasDuration) previewPositionMs.formatDuration() else "--:--"
}

fun sanitizeSeekTargetMs(fraction: Float, durationMs: Long): Long {
    if (durationMs <= 0L) return 0L
    val clamped = fraction.coerceIn(0f, 1f)
    return (clamped * durationMs.toDouble()).roundToLong().coerceIn(0L, durationMs)
}

fun computePreviewPillOffsetPx(
    anchorX: Float,
    pillWidth: Float,
    containerWidth: Float,
    edgePadding: Float,
): Float {
    val maxOffset = (containerWidth - pillWidth - edgePadding).coerceAtLeast(edgePadding)
    return (anchorX - pillWidth / 2f).coerceIn(edgePadding, maxOffset)
}
