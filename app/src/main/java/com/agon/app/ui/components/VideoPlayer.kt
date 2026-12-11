package com.agon.app.ui.components

import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.agon.app.ui.motion.lumaSpring
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

private val Speeds = floatArrayOf(0.5f, 1f, 1.5f, 2f)

fun createGalleryPlayer(context: Context): ExoPlayer {
    val audio = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
        .build()
    return ExoPlayer.Builder(context)
        .setAudioAttributes(audio, true)
        .build()
        .apply { volume = 1f }
}

private fun normalizeDurationMs(rawDuration: Long): Long {
    return if (rawDuration == C.TIME_UNSET || rawDuration <= 0L) 0L else rawDuration
}

@OptIn(UnstableApi::class)
@Composable
fun VideoSurface(
    player: ExoPlayer,
    modifier: Modifier = Modifier,
    fillFrame: Boolean = false,
) {
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                resizeMode = if (fillFrame) {
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                } else {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                setKeepContentOnPlayerReset(true)
                isClickable = false
                isFocusable = false
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                this.player = player
            }
        },
        update = { view ->
            if (view.player !== player) view.player = player
        },
        onRelease = { view -> view.player = null },
        modifier = modifier.fillMaxSize(),
    )
}

@Composable
fun VideoEditorControls(
    player: ExoPlayer,
    visible: Boolean,
    onToggleChrome: () -> Unit,
    onScaleChange: (Float) -> Unit,
    onUserAction: () -> Unit,
    modifier: Modifier = Modifier,
    loopDefault: Boolean = false,
    mediaKey: String = "",
    onTimelineInteractionChange: (Boolean) -> Unit = {},
) {
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(player.isPlaying) }
    var isBuffering by remember { mutableStateOf(player.playbackState == Player.STATE_BUFFERING) }
    var isEnded by remember { mutableStateOf(player.playbackState == Player.STATE_ENDED) }
    var looping by remember { mutableStateOf(loopDefault) }
    var muted by remember { mutableStateOf(player.volume < 0.05f) }
    var speed by remember { mutableFloatStateOf(player.playbackParameters.speed) }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var isHovering by remember { mutableStateOf(false) }
    var hoverFraction by remember { mutableFloatStateOf(0f) }

    var rippleSide by remember { mutableStateOf<Boolean?>(null) }
    val rippleAlpha = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = rememberLumaHaptics()

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(1f, 4.5f)
        scale = newScale
        onScaleChange(newScale)
        if (newScale <= 1f) {
            offset = Offset.Zero
        } else {
            val maxX = (containerSize.width * (newScale - 1f) / 2f).coerceAtLeast(0f)
            val maxY = (containerSize.height * (newScale - 1f) / 2f).coerceAtLeast(0f)
            offset = Offset(
                x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                y = (offset.y + panChange.y).coerceIn(-maxY, maxY),
            )
        }
    }

    LaunchedEffect(loopDefault) {
        looping = loopDefault
        player.repeatMode = if (loopDefault) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    LaunchedEffect(mediaKey) {
        scale = 1f
        offset = Offset.Zero
        onScaleChange(1f)
        isScrubbing = false
        isHovering = false
        scrubFraction = 0f
        hoverFraction = 0f
        muted = player.volume < 0.05f
        speed = player.playbackParameters.speed
        duration = normalizeDurationMs(player.duration)
        position = player.currentPosition.coerceAtLeast(0L)
        buffered = player.bufferedPosition.coerceAtLeast(0L)
        isBuffering = player.playbackState == Player.STATE_BUFFERING
        isEnded = player.playbackState == Player.STATE_ENDED
    }

    LaunchedEffect(isScrubbing, isHovering) {
        onTimelineInteractionChange(isScrubbing || isHovering)
    }

    DisposableEffect(Unit) {
        onDispose { onTimelineInteractionChange(false) }
    }

    fun syncFromPlayer() {
        duration = normalizeDurationMs(player.duration)
        if (!isScrubbing) {
            position = player.currentPosition.coerceAtLeast(0L)
        }
        buffered = player.bufferedPosition.coerceAtLeast(0L)
        playing = player.isPlaying
        isBuffering = player.playbackState == Player.STATE_BUFFERING
        isEnded = player.playbackState == Player.STATE_ENDED
        muted = player.volume < 0.05f
        speed = player.playbackParameters.speed
        looping = player.repeatMode == Player.REPEAT_MODE_ONE
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        var resumeOnReturn = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    isScrubbing = false
                    isHovering = false
                    resumeOnReturn = player.isPlaying
                    if (player.isPlaying) player.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (resumeOnReturn) {
                        resumeOnReturn = false
                        player.play()
                    }
                    syncFromPlayer()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                if (isPlaying) isEnded = false
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                looping = repeatMode == Player.REPEAT_MODE_ONE
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                speed = playbackParameters.speed
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                duration = normalizeDurationMs(player.duration)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                isScrubbing = false
                isHovering = false
                syncFromPlayer()
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (!isScrubbing) {
                    position = player.currentPosition.coerceAtLeast(0L)
                    buffered = player.bufferedPosition.coerceAtLeast(0L)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                duration = normalizeDurationMs(player.duration)
                buffered = player.bufferedPosition.coerceAtLeast(0L)
                isBuffering = playbackState == Player.STATE_BUFFERING
                isEnded = playbackState == Player.STATE_ENDED
                if (!isScrubbing) {
                    position = player.currentPosition.coerceAtLeast(0L)
                }
            }
        }
        player.addListener(listener)
        syncFromPlayer()
        onDispose { player.removeListener(listener) }
    }

    // Event-driven when paused; lightweight 65ms ticker only while actively playing and not scrubbing
    LaunchedEffect(player, playing, isScrubbing, mediaKey) {
        syncFromPlayer()
        if (!playing || isScrubbing) return@LaunchedEffect
        while (isActive) {
            duration = normalizeDurationMs(player.duration)
            position = player.currentPosition.coerceAtLeast(0L)
            buffered = player.bufferedPosition.coerceAtLeast(0L)
            delay(65)
        }
    }

    fun seekBy(deltaMs: Long) {
        val dur = normalizeDurationMs(player.duration)
        val rawNext = player.currentPosition + deltaMs
        val next = if (dur > 0L) rawNext.coerceIn(0L, dur) else rawNext.coerceAtLeast(0L)
        player.seekTo(next)
        position = next
        if (dur > 0L && next < dur) isEnded = false
        onUserAction()
    }

    fun showRipple(left: Boolean) {
        rippleSide = left
        scope.launch {
            rippleAlpha.snapTo(0.55f)
            rippleAlpha.animateTo(0f, lumaSpring(damping = 0.9f, stiffness = 180f))
        }
    }

    val controlState = PlaybackControlState(
        positionMs = position,
        durationMs = duration,
        bufferedMs = buffered,
        isPlaying = playing,
        isBuffering = isBuffering,
        isEnded = isEnded,
        isMuted = muted,
        isLooping = looping,
        playbackSpeed = speed,
        dockMode = if (visible || !playing) VideoDockMode.Expanded else VideoDockMode.Minimal,
        isScrubbing = isScrubbing,
        scrubFraction = scrubFraction,
        isHovering = isHovering,
        hoverFraction = hoverFraction,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { containerSize = it },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        ) {
            VideoSurface(player = player)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .transformable(state = transformState, canPan = { scale > 1.01f })
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onToggleChrome() },
                        onDoubleTap = { tapOffset ->
                            val left = tapOffset.x < size.width / 2f
                            seekBy(if (left) -10_000L else 10_000L)
                            showRipple(left)
                        },
                    )
                },
        )

        // Subtle buffering indicator in center when stalled in minimal state
        AnimatedVisibility(
            visible = isBuffering && !visible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            CircularProgressIndicator(
                color = Color.White.copy(alpha = 0.85f),
                strokeWidth = 2.6.dp,
                modifier = Modifier.size(34.dp),
            )
        }

        // Double-tap ±10s skip feedback
        Box(
            modifier = Modifier
                .align(if (rippleSide != false) Alignment.CenterStart else Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.42f)
                .graphicsLayer { alpha = rippleAlpha.value }
                .background(
                    Brush.horizontalGradient(
                        if (rippleSide != false) {
                            listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)
                        } else {
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.22f))
                        },
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (rippleAlpha.value > 0.02f) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (rippleSide != false) Icons.Outlined.FastRewind else Icons.Outlined.FastForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("10s", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        AdaptiveVideoTimeline(
            state = controlState,
            onPlayPause = {
                haptics.tick()
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                    player.play()
                    isEnded = false
                } else if (player.isPlaying) {
                    player.pause()
                } else {
                    player.play()
                }
                onUserAction()
            },
            onToggleMute = {
                haptics.tick()
                muted = !muted
                player.volume = if (muted) 0f else 1f
                onUserAction()
            },
            onCycleSpeed = {
                haptics.tick()
                val idx = Speeds.indexOfFirst { abs(it - speed) < 0.05f }.let { if (it < 0) 1 else it }
                val next = Speeds[(idx + 1) % Speeds.size]
                speed = next
                player.setPlaybackSpeed(next)
                onUserAction()
            },
            onToggleLoop = {
                haptics.tick()
                looping = !looping
                player.repeatMode = if (looping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                onUserAction()
            },
            onScrubStart = { fraction ->
                isScrubbing = true
                scrubFraction = fraction
                if (visible) onUserAction()
            },
            onScrubMove = { fraction ->
                scrubFraction = fraction
            },
            onScrubCommit = { fraction ->
                val target = sanitizeSeekTargetMs(fraction, duration)
                player.seekTo(target)
                position = target
                isEnded = duration > 0L && target >= duration
                isScrubbing = false
                if (visible) onUserAction()
            },
            onScrubCancel = {
                isScrubbing = false
            },
            onHoverMove = { fraction ->
                isHovering = true
                hoverFraction = fraction
            },
            onHoverExit = {
                isHovering = false
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
