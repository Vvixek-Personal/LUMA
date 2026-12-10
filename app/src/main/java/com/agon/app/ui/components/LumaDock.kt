package com.agon.app.ui.components

import android.view.HapticFeedbackConstants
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.ui.motion.lumaSpring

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
    val itemWidth = 72.dp
    val itemWidthPx = with(density) { itemWidth.toPx() }
    val indicatorX by animateFloatAsState(
        targetValue = itemWidthPx * selectedIndex,
        animationSpec = lumaSpring(damping = 0.78f, stiffness = 260f),
        label = "dock-indicator",
    )
    val view = LocalView.current
    val shape = RoundedCornerShape(40.dp)

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .wrapContentWidth()
                .height(64.dp)
                .shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = 0.28f), spotColor = Color.Black.copy(alpha = 0.4f))
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xCC3A3A3C), Color(0xCC1C1C1E)),
                    ),
                )
                .border(0.6.dp, Color.White.copy(alpha = 0.28f), shape)
                .padding(horizontal = 6.dp, vertical = 5.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(itemWidth)
                    .graphicsLayer { translationX = indicatorX }
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color.White.copy(alpha = 0.16f)),
            )
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == selectedIndex
                    Column(
                        modifier = Modifier
                            .width(itemWidth)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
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
                            tint = if (selected) Color.White else Color(0xB3FFFFFF),
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = tab.label,
                            color = if (selected) Color.White else Color(0x99FFFFFF),
                            fontSize = 11.sp,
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
