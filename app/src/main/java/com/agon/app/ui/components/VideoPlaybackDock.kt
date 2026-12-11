package com.agon.app.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import kotlinx.coroutines.CancellationException
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.motion.pressScale
import com.agon.app.ui.theme.ShapeFull
import kotlin.math.roundToInt

private val GlassLightTop = Color(0xD8F4EFE6)
private val GlassLightBottom = Color(0xC6E5DFD3)
private val GlassInk = Color(0xFF151619)
private val GlassInkMuted = Color(0xB8151619)
private val ExpandedTrackBase = Color(0x3B1A1B1F)
private val ExpandedTrackBuffer = Color(0x521A1B1F)
private val ExpandedTrackFill = Color(0xEB151619)
private val MinimalTrackBase = Color(0x47FFFFFF)
private val MinimalTrackBuffer = Color(0x70FFFFFF)
private val MinimalTrackFill = Color(0xF5FFFFFF)

@Composable
fun AdaptiveVideoTimeline(
    state: PlaybackControlState,
    onPlayPause: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubCommit: (Float) -> Unit,
    onScrubCancel: () -> Unit,
    onHoverMove: (Float) -> Unit,
    onHoverExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val systemReducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    val reducedMotion = MotionTokens.isStandardMotion || systemReducedMotion

    val morphProgress by animateFloatAsState(
        targetValue = if (state.dockMode == VideoDockMode.Expanded) 1f else 0f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 140)
        } else {
            spring(dampingRatio = 0.88f, stiffness = 340f)
        },
        label = "dock-morph",
    )

    val interactionProgress by animateFloatAsState(
        targetValue = if (state.isInteracting) 1f else 0f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 90)
        } else {
            spring(dampingRatio = 0.86f, stiffness = 500f)
        },
        label = "dock-interaction",
    )

    val density = LocalDensity.current
    var dockOriginX by remember { mutableFloatStateOf(0f) }
    var dockWidthPx by remember { mutableFloatStateOf(1f) }
    var trackLeftInDock by remember { mutableFloatStateOf(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Subtle bottom gradient scrim so both minimal and expanded states remain legible
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(lerp(68.dp, 164.dp, morphProgress))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = lerp(0.30f, 0.56f, morphProgress)),
                        ),
                    ),
                ),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    horizontal = lerp(12.dp, 16.dp, morphProgress),
                    vertical = lerp(4.dp, 14.dp, morphProgress),
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val dockModifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    dockOriginX = coords.positionInRoot().x
                    dockWidthPx = coords.size.width.toFloat().coerceAtLeast(1f)
                }

            Column(
                modifier = dockModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Interactive Liquid Glass Time Preview overlay — does not force expanded state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    InteractiveTimePreview(
                        visible = state.isPreviewVisible,
                        previewLabel = state.previewLabel,
                        durationLabel = state.durationLabel,
                        fraction = state.previewFraction,
                        anchorX = trackLeftInDock + (trackWidthPx * state.previewFraction),
                        containerWidthPx = dockWidthPx,
                        reducedMotion = reducedMotion,
                    )
                }

                // Compact secondary playback controls (Speed, Mute, Loop) visible only while expanded
                if (morphProgress > 0.03f) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = lerp(0.dp, 10.dp, morphProgress))
                            .graphicsLayer {
                                alpha = ((morphProgress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                translationY = (1f - morphProgress) * with(density) { 14.dp.toPx() }
                                val s = lerp(0.94f, 1f, morphProgress)
                                scaleX = s
                                scaleY = s
                            },
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StudioGlassChip(
                            onClick = onCycleSpeed,
                            enabled = morphProgress > 0.4f,
                            testTag = "video_speed_chip",
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Speed,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (state.playbackSpeed == 1f) "1x" else "${state.playbackSpeed}x",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        StudioGlassChip(
                            onClick = onToggleMute,
                            enabled = morphProgress > 0.4f,
                            active = state.isMuted,
                            testTag = "video_mute_chip",
                        ) {
                            Icon(
                                imageVector = if (state.isMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                                contentDescription = if (state.isMuted) "Unmute" else "Mute",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        StudioGlassChip(
                            onClick = onToggleLoop,
                            enabled = morphProgress > 0.4f,
                            active = state.isLooping,
                            testTag = "video_loop_chip",
                        ) {
                            Icon(
                                imageVector = if (state.isLooping) Icons.Filled.RepeatOn else Icons.Outlined.Repeat,
                                contentDescription = if (state.isLooping) "Disable loop" else "Enable loop",
                                tint = if (state.isLooping) MaterialTheme.colorScheme.primaryContainer else Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                // Coordinated Dock Row: Wide Liquid Glass Timeline Pill <-> Thin Minimal Dock + Play/Pause Circle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MorphingTimelinePill(
                        state = state,
                        morphProgress = morphProgress,
                        interactionProgress = interactionProgress,
                        onScrubStart = onScrubStart,
                        onScrubMove = onScrubMove,
                        onScrubCommit = onScrubCommit,
                        onScrubCancel = onScrubCancel,
                        onHoverMove = onHoverMove,
                        onHoverExit = onHoverExit,
                        onTrackBoundsChanged = { rootLeft, width ->
                            trackLeftInDock = (rootLeft - dockOriginX).coerceAtLeast(0f)
                            trackWidthPx = width.coerceAtLeast(1f)
                        },
                        modifier = Modifier.weight(1f),
                    )

                    val buttonSlotWidth = lerp(0.dp, 74.dp, morphProgress)
                    if (buttonSlotWidth > 1.dp) {
                        Box(
                            modifier = Modifier
                                .width(buttonSlotWidth)
                                .height(64.dp),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            LiquidPlayPauseButton(
                                isPlaying = state.isPlaying,
                                isBuffering = state.isBuffering,
                                isEnded = state.isEnded,
                                morphProgress = morphProgress,
                                enabled = morphProgress > 0.35f,
                                onClick = onPlayPause,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MorphingTimelinePill(
    state: PlaybackControlState,
    morphProgress: Float,
    interactionProgress: Float,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubCommit: (Float) -> Unit,
    onScrubCancel: () -> Unit,
    onHoverMove: (Float) -> Unit,
    onHoverExit: () -> Unit,
    onTrackBoundsChanged: (left: Float, width: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f)
    val pillHeight = lerp(40.dp, 64.dp, morphProgress)
    val cornerRadius = lerp(12.dp, 32.dp, morphProgress)
    val shape = RoundedCornerShape(cornerRadius)
    val glassAlpha = morphProgress.coerceIn(0f, 1f)
    val scaleBoost = lerp(1f, 1.015f, interactionProgress * morphProgress)

    val topGlassColor = lerp(
        Color.Transparent,
        lerp(GlassLightTop, Color.White, 0.08f),
        glassAlpha,
    )
    val bottomGlassColor = lerp(
        Color.Transparent,
        lerp(GlassLightBottom, accentTint.copy(alpha = 0.85f), 0.12f),
        glassAlpha,
    )

    val containerModifier = modifier
        .height(pillHeight)
        .graphicsLayer {
            scaleX = scaleBoost
            scaleY = scaleBoost
        }
        .then(
            if (glassAlpha > 0.04f) {
                Modifier
                    .shadow(
                        elevation = (10f * glassAlpha).dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.32f * glassAlpha),
                        spotColor = Color.Black.copy(alpha = 0.38f * glassAlpha),
                    )
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(topGlassColor, bottomGlassColor),
                        ),
                    )
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.30f * glassAlpha),
                                Color.Transparent,
                                Color.White.copy(alpha = 0.08f * glassAlpha),
                            ),
                            start = Offset.Zero,
                            end = Offset(600f, 220f),
                        ),
                    )
                    .border(
                        width = 0.9.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.72f * glassAlpha),
                                Color.White.copy(alpha = 0.24f * glassAlpha),
                                Color.White.copy(alpha = 0.45f * glassAlpha),
                            ),
                            start = Offset.Zero,
                            end = Offset(720f, 240f),
                        ),
                        shape = shape,
                    )
            } else {
                Modifier
            },
        )
        .semantics {
            contentDescription = "Playback timeline"
            stateDescription = "${state.elapsedLabel} of ${state.durationLabel}"
        }
        .testTag("video_timeline_dock")

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center,
    ) {
        val innerHPad = lerp(4.dp, 20.dp, morphProgress)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = innerHPad),
            verticalArrangement = Arrangement.Center,
        ) {
            // Expanded state timestamps (elapsed on left, duration on right above track)
            if (morphProgress > 0.08f) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(lerp(0.dp, 24.dp, morphProgress))
                        .graphicsLayer { alpha = ((morphProgress - 0.15f) / 0.85f).coerceIn(0f, 1f) },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.elapsedLabel,
                        color = GlassInk,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                        modifier = Modifier.testTag("timeline_elapsed_text"),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(11.dp),
                                strokeWidth = 1.6.dp,
                                color = GlassInkMuted,
                            )
                        }
                        Text(
                            text = state.durationLabel,
                            color = GlassInk,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                            modifier = Modifier.testTag("timeline_duration_text"),
                        )
                    }
                }
            }

            // Minimal state quiet duration readout (no glass container); fades instead of unmounting to prevent track jump
            val minimalAlpha = (1f - morphProgress * 1.4f).coerceIn(0f, 1f)
            if (minimalAlpha > 0.04f) {
                val labelAlpha by animateFloatAsState(
                    targetValue = if (state.isPreviewVisible) 0f else minimalAlpha * 0.82f,
                    animationSpec = tween(durationMillis = 110),
                    label = "minimal-duration-alpha",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp)
                        .graphicsLayer { alpha = labelAlpha },
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${state.elapsedLabel} / ${state.durationLabel}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            shadow = androidx.compose.ui.graphics.Shadow(
                                color = Color.Black.copy(alpha = 0.65f),
                                offset = Offset(0f, 1f),
                                blurRadius = 4f,
                            ),
                        ),
                        maxLines = 1,
                        modifier = Modifier.testTag("minimal_duration_text"),
                    )
                }
            }

            InteractiveProgressTrack(
                progress = state.displayedProgress,
                bufferedProgress = state.bufferedProgress,
                previewFraction = if (state.isHovering && !state.isScrubbing) state.hoverFraction else null,
                hasDuration = state.hasDuration,
                morphProgress = morphProgress,
                interactionProgress = interactionProgress,
                onScrubStart = onScrubStart,
                onScrubMove = onScrubMove,
                onScrubCommit = onScrubCommit,
                onScrubCancel = onScrubCancel,
                onHoverMove = onHoverMove,
                onHoverExit = onHoverExit,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        onTrackBoundsChanged(coords.positionInRoot().x, coords.size.width.toFloat())
                    },
            )
        }
    }
}

@Composable
private fun InteractiveProgressTrack(
    progress: Float,
    bufferedProgress: Float,
    previewFraction: Float?,
    hasDuration: Boolean,
    morphProgress: Float,
    interactionProgress: Float,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubCommit: (Float) -> Unit,
    onScrubCancel: () -> Unit,
    onHoverMove: (Float) -> Unit,
    onHoverExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val trackHeight = lerp(3.5.dp, 5.dp, morphProgress) + (2.5.dp * interactionProgress)

    val trackBaseColor = lerp(MinimalTrackBase, ExpandedTrackBase, morphProgress)
    val trackBufferColor = lerp(MinimalTrackBuffer, ExpandedTrackBuffer, morphProgress)
    val trackFillColor = lerp(MinimalTrackFill, ExpandedTrackFill, morphProgress)
    val thumbColor = lerp(Color.White, GlassInk, morphProgress)

    Box(
        modifier = modifier
            .height(lerp(30.dp, 26.dp, morphProgress))
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            // Hover listener (desktop/trackpad/stylus)
            .pointerInput(hasDuration, widthPx) {
                if (!hasDuration) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val pos = event.changes.firstOrNull()?.position
                        when (event.type) {
                            PointerEventType.Enter, PointerEventType.Move -> {
                                if (pos != null && !event.changes.any { it.pressed }) {
                                    val frac = (pos.x / widthPx.toFloat()).coerceIn(0f, 1f)
                                    onHoverMove(frac)
                                }
                            }
                            PointerEventType.Exit -> onHoverExit()
                            else -> Unit
                        }
                    }
                }
            }
            // Touch press, drag, tap & cancel scrubbing
            .pointerInput(hasDuration, widthPx) {
                if (!hasDuration) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var lastFrac = (down.position.x / widthPx.toFloat()).coerceIn(0f, 1f)
                    onScrubStart(lastFrac)
                    try {
                        var cancelled = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null) {
                                cancelled = true
                                break
                            }
                            if (!change.pressed) {
                                lastFrac = (change.position.x / widthPx.toFloat()).coerceIn(0f, 1f)
                                change.consume()
                                break
                            }
                            if (change.position != change.previousPosition) {
                                lastFrac = (change.position.x / widthPx.toFloat()).coerceIn(0f, 1f)
                                onScrubMove(lastFrac)
                                change.consume()
                            }
                        }
                        if (cancelled) {
                            onScrubCancel()
                        } else {
                            onScrubCommit(lastFrac)
                        }
                    } catch (e: CancellationException) {
                        onScrubCancel()
                        throw e
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp),
        ) {
            val barH = trackHeight.toPx()
            val cy = size.height / 2f
            val top = cy - barH / 2f
            val r = CornerRadius(barH / 2f, barH / 2f)

            // Remaining track
            drawRoundRect(
                color = trackBaseColor,
                topLeft = Offset(0f, top),
                size = Size(size.width, barH),
                cornerRadius = r,
            )

            // Buffered region
            val bufW = (size.width * bufferedProgress.coerceIn(0f, 1f)).coerceAtLeast(0f)
            if (bufW > 0.5f) {
                drawRoundRect(
                    color = trackBufferColor,
                    topLeft = Offset(0f, top),
                    size = Size(bufW, barH),
                    cornerRadius = r,
                )
            }

            // Hover ghost indicator if hovering without dragging
            if (previewFraction != null) {
                val hoverW = (size.width * previewFraction.coerceIn(0f, 1f)).coerceAtLeast(0f)
                drawRoundRect(
                    color = trackFillColor.copy(alpha = 0.42f),
                    topLeft = Offset(0f, top),
                    size = Size(hoverW, barH),
                    cornerRadius = r,
                )
            }

            // Played progress
            val fillW = (size.width * progress.coerceIn(0f, 1f)).coerceAtLeast(0f)
            if (fillW > 0.5f) {
                drawRoundRect(
                    color = trackFillColor,
                    topLeft = Offset(0f, top),
                    size = Size(fillW, barH),
                    cornerRadius = r,
                )
            }

            // Scrubber bead (subtly visible when expanded, enlarged smoothly when scrubbing/hovering)
            val thumbFrac = previewFraction ?: progress
            val thumbVis = maxOf(morphProgress * 0.55f, interactionProgress)
            if (hasDuration && thumbVis > 0.05f) {
                val radius = lerp(3.5.dp.toPx(), 6.5.dp.toPx(), interactionProgress) *
                    lerp(0.65f, 1f, thumbVis)
                val cx = (size.width * thumbFrac.coerceIn(0f, 1f)).coerceIn(radius, (size.width - radius).coerceAtLeast(radius))
                drawCircle(
                    color = Color.Black.copy(alpha = 0.22f * thumbVis),
                    radius = radius + 1.5.dp.toPx(),
                    center = Offset(cx, cy + 0.5.dp.toPx()),
                )
                drawCircle(
                    color = thumbColor,
                    radius = radius,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

@Composable
private fun LiquidPlayPauseButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    isEnded: Boolean,
    morphProgress: Float,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = lerp(0.68f, 1f, morphProgress)

    Box(
        modifier = Modifier
            .size(64.dp)
            .graphicsLayer {
                alpha = ((morphProgress - 0.12f) / 0.88f).coerceIn(0f, 1f)
                scaleX = scale
                scaleY = scale
            }
            .pressScale(interactionSource = interaction, pressedScale = 0.90f)
            .shadow(
                elevation = (10f * morphProgress).dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.34f * morphProgress),
            )
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(GlassLightTop, GlassLightBottom),
                ),
            )
            .background(
                Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(140f, 140f),
                ),
            )
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.78f), Color.White.copy(alpha = 0.22f)),
                    start = Offset.Zero,
                    end = Offset(140f, 140f),
                ),
                shape = CircleShape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .testTag("video_play_pause_button"),
        contentAlignment = Alignment.Center,
    ) {
        if (isBuffering && !isPlaying) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.4.dp,
                color = GlassInk,
            )
        } else {
            val iconState = when {
                isEnded && !isPlaying -> 2
                isPlaying -> 1
                else -> 0
            }
            AnimatedContent(
                targetState = iconState,
                transitionSpec = {
                    (fadeIn(MotionTokens.fastEffectsSpec()) +
                        scaleIn(initialScale = 0.75f, animationSpec = MotionTokens.snappySpring())) togetherWith
                        fadeOut(MotionTokens.fastEffectsSpec())
                },
                label = "liquid-play-pause-icon",
            ) { state ->
                val icon = when (state) {
                    1 -> Icons.Rounded.Pause
                    2 -> Icons.Rounded.Replay
                    else -> Icons.Rounded.PlayArrow
                }
                val description = when (state) {
                    1 -> "Pause"
                    2 -> "Replay"
                    else -> "Play"
                }
                Icon(
                    imageVector = icon,
                    contentDescription = description,
                    tint = GlassInk,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}

@Composable
private fun InteractiveTimePreview(
    visible: Boolean,
    previewLabel: String,
    durationLabel: String,
    fraction: Float,
    anchorX: Float,
    containerWidthPx: Float,
    reducedMotion: Boolean,
) {
    var pillWidthPx by remember { mutableFloatStateOf(160f) }
    val density = LocalDensity.current
    val edgePadPx = with(density) { 4.dp.toPx() }
    val offsetX = computePreviewPillOffsetPx(
        anchorX = anchorX,
        pillWidth = pillWidthPx,
        containerWidth = containerWidthPx,
        edgePadding = edgePadPx,
    )

    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion) {
            fadeIn(tween(90))
        } else {
            fadeIn(tween(110)) +
                scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f)) +
                slideInVertically(spring(dampingRatio = 0.86f, stiffness = 480f)) { it / 4 }
        },
        exit = if (reducedMotion) {
            fadeOut(tween(90))
        } else {
            fadeOut(tween(120)) + scaleOut(targetScale = 0.94f, animationSpec = tween(120))
        },
        modifier = Modifier.offset { IntOffset(offsetX.roundToInt(), 0) },
    ) {
        Column(
            modifier = Modifier
                .onSizeChanged { pillWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .shadow(
                    elevation = 12.dp,
                    shape = ShapeFull,
                    ambientColor = Color.Black.copy(alpha = 0.36f),
                )
                .clip(ShapeFull)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xE8F6F2EA),
                            Color(0xDAE7E1D5),
                        ),
                    ),
                )
                .border(
                    width = 0.9.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.28f)),
                        start = Offset.Zero,
                        end = Offset(220f, 100f),
                    ),
                    shape = ShapeFull,
                )
                .padding(horizontal = 14.dp, vertical = 7.dp)
                .testTag("timeline_preview_pill"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = previewLabel,
                    color = GlassInk,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
                Text(
                    text = "/ $durationLabel",
                    color = GlassInkMuted,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(68.dp)
                    .height(2.5.dp)
                    .clip(ShapeFull)
                    .background(ExpandedTrackBase),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .height(2.5.dp)
                        .clip(ShapeFull)
                        .background(ExpandedTrackFill),
                )
            }
        }
    }
}

@Composable
private fun StudioGlassChip(
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean = false,
    testTag: String,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val fill = if (active) {
        Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.50f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
            ),
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0x88292B32), Color(0x9C15161B)),
        )
    }
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource = interaction, pressedScale = 0.93f)
            .shadow(6.dp, ShapeFull, ambientColor = Color.Black.copy(alpha = 0.28f))
            .clip(ShapeFull)
            .background(fill)
            .border(
                width = 0.8.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.14f)),
                    start = Offset.Zero,
                    end = Offset(120f, 60f),
                ),
                shape = ShapeFull,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(PaddingValues(horizontal = 12.dp, vertical = 7.dp))
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        content = content,
    )
}
