package com.agon.app.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.agon.app.data.formatDuration
import com.agon.app.ui.motion.lumaSpring
import com.agon.app.ui.theme.PlayerAccent
import com.agon.app.ui.theme.PlayerScrim
import com.agon.app.ui.theme.PlayerTrack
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
) {
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(player.isPlaying) }
    var looping by remember { mutableStateOf(loopDefault) }
    var muted by remember { mutableStateOf(player.volume < 0.05f) }
    LaunchedEffect(loopDefault) {
        looping = loopDefault
        player.repeatMode = if (loopDefault) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }
    var speed by remember { mutableFloatStateOf(player.playbackParameters.speed) }
    var seeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }
    var rippleSide by remember { mutableStateOf<Boolean?>(null) }
    val rippleAlpha = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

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

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                looping = repeatMode == Player.REPEAT_MODE_ONE
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                duration = player.duration.coerceAtLeast(0L)
                buffered = player.bufferedPosition.coerceAtLeast(0L)
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player) {
        while (isActive) {
            if (!seeking) {
                duration = player.duration.coerceAtLeast(0L)
                position = player.currentPosition.coerceAtLeast(0L)
                buffered = player.bufferedPosition.coerceAtLeast(0L)
                playing = player.isPlaying
            }
            delay(60)
        }
    }

    val progress = if (duration > 0L) {
        (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val bufferedFrac = if (duration > 0L) {
        (buffered.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayed = if (seeking) seekFraction else progress

    val chromeAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = lumaSpring(damping = 0.9f, stiffness = 380f),
        label = "chrome-alpha",
    )
    val chromeOffset by animateDpAsState(
        targetValue = if (visible) 0.dp else 18.dp,
        animationSpec = lumaSpring(damping = 0.86f, stiffness = 420f),
        label = "chrome-offset",
    )
    val chromeOffsetPx = with(LocalDensity.current) { chromeOffset.toPx() }
    val playScale by animateFloatAsState(
        targetValue = if (visible || !playing) 1f else 0.6f,
        animationSpec = lumaSpring(damping = 0.7f, stiffness = 420f),
        label = "play-scale",
    )
    val playAlpha by animateFloatAsState(
        targetValue = if (visible || !playing) 1f else 0f,
        animationSpec = lumaSpring(damping = 0.9f, stiffness = 500f),
        label = "play-alpha",
    )

    fun seekBy(deltaMs: Long) {
        val dur = player.duration.coerceAtLeast(0L)
        val next = (player.currentPosition + deltaMs).coerceIn(0L, if (dur > 0) dur else Long.MAX_VALUE)
        player.seekTo(next)
        position = next
        onUserAction()
    }

    fun showRipple(left: Boolean) {
        rippleSide = left
        scope.launch {
            rippleAlpha.snapTo(0.55f)
            rippleAlpha.animateTo(0f, lumaSpring(damping = 0.9f, stiffness = 180f))
        }
    }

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

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(68.dp)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                    alpha = playAlpha
                }
                .clip(CircleShape)
                .background(PlayerScrim),
            contentAlignment = Alignment.Center,
        ) {
            IconButton(
                onClick = {
                    if (player.isPlaying) player.pause() else player.play()
                    onUserAction()
                },
                modifier = Modifier.size(68.dp),
            ) {
                AnimatedContent(
                    targetState = playing,
                    transitionSpec = {
                        (fadeIn(lumaSpring()) + scaleIn(initialScale = 0.7f, animationSpec = lumaSpring())) togetherWith
                            fadeOut(lumaSpring())
                    },
                    label = "play-pause",
                ) { isPlaying ->
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = chromeAlpha
                    translationY = chromeOffsetPx
                }
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                    ),
                )
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 10.dp, top = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        val idx = Speeds.indexOfFirst { abs(it - speed) < 0.05f }.let { if (it < 0) 1 else it }
                        val next = Speeds[(idx + 1) % Speeds.size]
                        speed = next
                        player.setPlaybackSpeed(next)
                        onUserAction()
                    },
                ) {
                    Icon(Icons.Outlined.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (speed == 1f) "1x" else "${speed}x",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                IconButton(
                    onClick = {
                        muted = !muted
                        player.volume = if (muted) 0f else 1f
                        onUserAction()
                    },
                ) {
                    Icon(
                        imageVector = if (muted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                        contentDescription = if (muted) "Unmute" else "Mute",
                        tint = Color.White,
                    )
                }
                IconButton(
                    onClick = {
                        looping = !looping
                        player.repeatMode = if (looping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                        onUserAction()
                    },
                ) {
                    Icon(
                        imageVector = if (looping) Icons.Filled.RepeatOn else Icons.Outlined.Repeat,
                        contentDescription = "Loop",
                        tint = if (looping) PlayerAccent else Color.White,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = (if (seeking) (seekFraction * duration).toLong() else position).formatDuration(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.width(48.dp),
                )
                Spacer(Modifier.width(8.dp))
                PlaybackLine(
                    progress = displayed,
                    buffered = bufferedFrac,
                    immersive = false,
                    onScrub = { value ->
                        seeking = true
                        seekFraction = value
                        onUserAction()
                    },
                    onScrubEnd = { value ->
                        val target = (value * duration).toLong().coerceAtLeast(0L)
                        player.seekTo(target)
                        position = target
                        seeking = false
                    },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = duration.formatDuration(),
                    color = Color.White.copy(alpha = 0.86f),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.width(48.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer { alpha = 1f - chromeAlpha }
                .padding(bottom = 2.dp),
        ) {
            PlaybackLine(
                progress = displayed,
                buffered = bufferedFrac,
                immersive = true,
                onScrub = { value ->
                    seeking = true
                    seekFraction = value
                },
                onScrubEnd = { value ->
                    val target = (value * duration).toLong().coerceAtLeast(0L)
                    player.seekTo(target)
                    position = target
                    seeking = false
                    onToggleChrome()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PlaybackLine(
    progress: Float,
    buffered: Float,
    immersive: Boolean,
    onScrub: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var widthPx by remember { mutableIntStateOf(1) }
    var lastFrac by remember { mutableFloatStateOf(progress) }
    val barHeight by animateDpAsState(
        targetValue = if (immersive) 3.dp else 4.dp,
        animationSpec = lumaSpring(damping = 0.9f, stiffness = 500f),
        label = "bar-height",
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (immersive) 0f else 1f,
        animationSpec = lumaSpring(damping = 0.75f, stiffness = 500f),
        label = "thumb",
    )
    val hitHeight = if (immersive) 22.dp else 28.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(hitHeight)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(widthPx) {
                detectTapGestures { offset ->
                    val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                    lastFrac = frac
                    onScrub(frac)
                    onScrubEnd(frac)
                }
            }
            .pointerInput(widthPx) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                        lastFrac = frac
                        onScrub(frac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                        lastFrac = frac
                        onScrub(frac)
                    },
                    onDragEnd = { onScrubEnd(lastFrac) },
                    onDragCancel = { onScrubEnd(lastFrac) },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(50))
                .background(PlayerTrack),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(buffered.coerceIn(0f, 1f))
                .height(barHeight)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.28f)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(barHeight)
                .clip(RoundedCornerShape(50))
                .background(PlayerAccent),
        )
        Box(
            modifier = Modifier
                .padding(start = with(density) { ((widthPx * progress.coerceIn(0f, 1f)) - 6.dp.toPx()).coerceAtLeast(0f).toDp() })
                .size(12.dp)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .clip(CircleShape)
                .background(PlayerAccent),
        )
    }
}
