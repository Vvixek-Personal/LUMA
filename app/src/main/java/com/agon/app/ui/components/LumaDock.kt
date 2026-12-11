package com.agon.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.motion.pressScale
import kotlin.math.abs

enum class DockTab(val route: String, val label: String) {
    Photos("photos", "Photos"),
    Albums("albums", "Albums"),
    Favorites("favorites", "Favorites"),
    Settings("settings", "Settings"),
}

@Composable
fun LumaDock(
    currentRoute: String,
    onTabSelected: (DockTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = DockTab.entries
    val selectedIndex = tabs.indexOfFirst { currentRoute.startsWith(it.route) }.coerceAtLeast(0)
    val density = LocalDensity.current
    val itemWidth = 76.dp
    val itemWidthPx = with(density) { itemWidth.toPx() }
    val targetX = itemWidthPx * selectedIndex
    val indicatorX by animateFloatAsState(
        targetValue = targetX,
        animationSpec = MotionTokens.bouncySpring(),
        label = "dock-indicator",
    )
    // Liquid droplet stretch during travel
    val travelProgress = (abs(targetX - indicatorX) / itemWidthPx).coerceIn(0f, 1.4f)
    val stretchScaleX = 1f + travelProgress * 0.16f
    val stretchScaleY = 1f - travelProgress * 0.08f

    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val view = LocalView.current
    val shape = RoundedCornerShape(40.dp)

    val glassTop = if (isDark) Color(0xD6262933) else scheme.surfaceContainerLowest.copy(alpha = 0.88f)
    val glassBottom = if (isDark) Color(0xDC14161C) else scheme.surfaceContainerHigh.copy(alpha = 0.82f)
    val rimStart = if (isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.92f)
    val rimEnd = if (isDark) Color.White.copy(alpha = 0.10f) else scheme.outlineVariant.copy(alpha = 0.45f)

    val pillStart = scheme.primary.copy(alpha = if (isDark) 0.30f else 0.18f)
    val pillEnd = scheme.primaryContainer.copy(alpha = if (isDark) 0.52f else 0.72f)
    val pillRim = scheme.primary.copy(alpha = if (isDark) 0.55f else 0.38f)

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .wrapContentWidth()
                .height(66.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.18f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.24f),
                )
                .clip(shape)
                .background(Brush.verticalGradient(listOf(glassTop, glassBottom)))
                .border(
                    width = 0.9.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(rimStart, Color.White.copy(alpha = if (isDark) 0.14f else 0.45f), rimEnd),
                        start = Offset.Zero,
                        end = Offset(600f, 300f),
                    ),
                    shape = shape,
                )
                .padding(horizontal = 6.dp, vertical = 5.dp),
        ) {
            // Morphing liquid glass pill indicator
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(itemWidth)
                    .graphicsLayer {
                        translationX = indicatorX
                        scaleX = stretchScaleX
                        scaleY = stretchScaleY
                    }
                    .clip(RoundedCornerShape(32.dp))
                    .background(Brush.verticalGradient(listOf(pillStart, pillEnd)))
                    .border(
                        width = 0.75.dp,
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = if (isDark) 0.42f else 0.85f), pillRim),
                        ),
                        shape = RoundedCornerShape(32.dp),
                    ),
            )
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == selectedIndex
                    val interaction = remember { MutableInteractionSource() }
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.12f else 1f,
                        animationSpec = MotionTokens.bouncySpring(),
                        label = "dock-icon-scale",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = when {
                            selected && isDark -> Color.White
                            selected && !isDark -> scheme.onPrimaryContainer
                            isDark -> Color(0xB8FFFFFF)
                            else -> scheme.onSurfaceVariant
                        },
                        animationSpec = MotionTokens.fastEffectsSpec(),
                        label = "dock-tint",
                    )
                    Column(
                        modifier = Modifier
                            .testTag("dock_tab_${tab.route}")
                            .pressScale(interactionSource = interaction, pressedScale = 0.90f)
                            .width(itemWidth)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onTabSelected(tab)
                                },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = dockIcon(tab, selected),
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        Text(
                            text = tab.label,
                            color = contentColor,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun dockIcon(tab: DockTab, selected: Boolean): ImageVector {
    return when (tab) {
        DockTab.Photos -> if (selected) Icons.Filled.Photo else Icons.Outlined.Photo
        DockTab.Albums -> if (selected) Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary
        DockTab.Favorites -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
        DockTab.Settings -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    }
}
