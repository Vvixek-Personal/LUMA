package com.agon.app.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.motion.pressScale

enum class ContextualBarMode {
    Hidden,
    Compact,
    Overflow,
}

enum class ViewerContextualAction {
    Edit,
    Details,
    Slideshow,
    Wallpaper,
    Copy,
    CopyName,
    OpenWith,
    Hide,
    Delete,
}

@Immutable
data class ContextualActionBarState(
    val mode: ContextualBarMode = ContextualBarMode.Hidden,
    val isVideo: Boolean = false,
    val isSlideshowActive: Boolean = false,
) {
    val isCompactVisible: Boolean
        get() = mode == ContextualBarMode.Compact && !isVideo

    val isOverflowVisible: Boolean
        get() = mode == ContextualBarMode.Overflow
}

@Composable
fun OverflowDismissScrim(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onDismiss() })
            }
            .testTag("viewer_overflow_dismiss_scrim"),
    )
}

@Composable
fun LiquidGlassContextualActionBar(
    state: ContextualActionBarState,
    onAction: (ViewerContextualAction) -> Unit,
    onOpenOverflow: () -> Unit,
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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val overflowMaxHeight = (maxHeight - 116.dp).coerceAtLeast(220.dp)

        // Compact mode: floating slim vertical liquid-glass bar on the right edge (image tap)
        AnimatedVisibility(
            visible = state.isCompactVisible,
            enter = if (reducedMotion) {
                fadeIn(MotionTokens.fastEffectsSpec())
            } else {
                fadeIn(tween(150)) +
                    scaleIn(
                        initialScale = 0.90f,
                        transformOrigin = TransformOrigin(1f, 0.5f),
                        animationSpec = MotionTokens.snappySpring(),
                    ) +
                    slideInHorizontally(MotionTokens.snappySpring()) { it / 5 }
            },
            exit = if (reducedMotion) {
                fadeOut(MotionTokens.fastEffectsSpec())
            } else {
                fadeOut(tween(120)) +
                    scaleOut(
                        targetScale = 0.92f,
                        transformOrigin = TransformOrigin(1f, 0.5f),
                        animationSpec = tween(120),
                    ) +
                    slideOutHorizontally(tween(130)) { it / 5 }
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical),
                )
                .padding(end = 12.dp),
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .widthIn(min = 58.dp, max = 66.dp)
                    .testTag("viewer_compact_action_bar"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    CompactBarItem(
                        icon = Icons.Outlined.Tune,
                        label = "Edit",
                        onClick = { onAction(ViewerContextualAction.Edit) },
                        testTag = "compact_action_edit",
                    )
                    CompactBarItem(
                        icon = Icons.Outlined.Info,
                        label = "Info",
                        onClick = { onAction(ViewerContextualAction.Details) },
                        testTag = "compact_action_details",
                    )
                    CompactBarItem(
                        icon = Icons.Outlined.Slideshow,
                        label = if (state.isSlideshowActive) "Stop" else "Play",
                        selected = state.isSlideshowActive,
                        onClick = { onAction(ViewerContextualAction.Slideshow) },
                        testTag = "compact_action_slideshow",
                    )
                    CompactBarItem(
                        icon = Icons.Outlined.MoreHoriz,
                        label = "More",
                        onClick = onOpenOverflow,
                        testTag = "compact_action_more",
                    )
                }
            }
        }

        // Overflow mode: same styled compact liquid-glass action bar anchored beneath More button
        AnimatedVisibility(
            visible = state.isOverflowVisible,
            enter = if (reducedMotion) {
                fadeIn(MotionTokens.fastEffectsSpec())
            } else {
                fadeIn(tween(150)) +
                    scaleIn(
                        initialScale = 0.90f,
                        transformOrigin = TransformOrigin(0.88f, 0f),
                        animationSpec = MotionTokens.snappySpring(),
                    ) +
                    slideInVertically(MotionTokens.snappySpring()) { -it / 10 }
            },
            exit = if (reducedMotion) {
                fadeOut(MotionTokens.fastEffectsSpec())
            } else {
                fadeOut(tween(120)) +
                    scaleOut(
                        targetScale = 0.92f,
                        transformOrigin = TransformOrigin(0.88f, 0f),
                        animationSpec = tween(120),
                    ) +
                    slideOutVertically(tween(120)) { -it / 12 }
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End))
                .padding(top = 60.dp, end = 14.dp, start = 14.dp),
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .widthIn(min = 192.dp, max = 216.dp)
                    .heightIn(max = overflowMaxHeight)
                    .testTag("viewer_overflow_action_bar"),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    OverflowBarItem(
                        icon = Icons.Outlined.Slideshow,
                        label = if (state.isSlideshowActive) "Stop slideshow" else "Slideshow",
                        selected = state.isSlideshowActive,
                        onClick = { onAction(ViewerContextualAction.Slideshow) },
                        testTag = "overflow_action_slideshow",
                    )
                    if (!state.isVideo) {
                        OverflowBarItem(
                            icon = Icons.Outlined.Tune,
                            label = "Edit",
                            onClick = { onAction(ViewerContextualAction.Edit) },
                            testTag = "overflow_action_edit",
                        )
                    }
                    OverflowBarItem(
                        icon = Icons.Outlined.Info,
                        label = "Details",
                        onClick = { onAction(ViewerContextualAction.Details) },
                        testTag = "overflow_action_details",
                    )
                    if (!state.isVideo) {
                        OverflowBarItem(
                            icon = Icons.Outlined.Wallpaper,
                            label = "Set wallpaper",
                            onClick = { onAction(ViewerContextualAction.Wallpaper) },
                            testTag = "overflow_action_wallpaper",
                        )
                    }
                    OverflowBarItem(
                        icon = Icons.Outlined.ContentCopy,
                        label = "Copy",
                        onClick = { onAction(ViewerContextualAction.Copy) },
                        testTag = "overflow_action_copy",
                    )
                    OverflowBarItem(
                        icon = Icons.Outlined.TextFields,
                        label = "Copy name",
                        onClick = { onAction(ViewerContextualAction.CopyName) },
                        testTag = "overflow_action_copy_name",
                    )
                    OverflowBarItem(
                        icon = Icons.Outlined.OpenInNew,
                        label = "Open with",
                        onClick = { onAction(ViewerContextualAction.OpenWith) },
                        testTag = "overflow_action_open_with",
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )

                    OverflowBarItem(
                        icon = Icons.Outlined.VisibilityOff,
                        label = "Hide",
                        onClick = { onAction(ViewerContextualAction.Hide) },
                        testTag = "overflow_action_hide",
                    )
                    OverflowBarItem(
                        icon = Icons.Outlined.Delete,
                        label = "Delete",
                        destructive = true,
                        onClick = { onAction(ViewerContextualAction.Delete) },
                        testTag = "overflow_action_delete",
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactBarItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    selected: Boolean = false,
    testTag: String,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer.copy(alpha = 0.85f) else Color.Transparent,
        animationSpec = MotionTokens.fastEffectsSpec(),
        label = "compact-item-bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
        animationSpec = MotionTokens.fastEffectsSpec(),
        label = "compact-item-fg",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource = interaction, pressedScale = 0.91f)
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = 7.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun OverflowBarItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    selected: Boolean = false,
    destructive: Boolean = false,
    testTag: String,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer.copy(alpha = 0.82f) else Color.Transparent,
        animationSpec = MotionTokens.fastEffectsSpec(),
        label = "overflow-item-bg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            destructive -> scheme.error
            selected -> scheme.onPrimaryContainer
            else -> scheme.onSurface
        },
        animationSpec = MotionTokens.fastEffectsSpec(),
        label = "overflow-item-fg",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressScale(interactionSource = interaction, pressedScale = 0.96f)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            color = contentColor,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
