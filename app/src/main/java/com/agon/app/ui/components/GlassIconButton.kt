package com.agon.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.agon.app.ui.motion.pressScale

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    accent: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val primary = MaterialTheme.colorScheme.primary
    val fillBrush = if (accent) {
        Brush.verticalGradient(
            listOf(primary.copy(alpha = 0.42f), primary.copy(alpha = 0.24f)),
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0x782C2E35), Color(0x8A14151A)),
        )
    }
    val rimBrush = if (accent) {
        Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.65f), primary.copy(alpha = 0.8f)),
            start = Offset.Zero,
            end = Offset(120f, 120f),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.12f)),
            start = Offset.Zero,
            end = Offset(120f, 120f),
        )
    }

    IconButton(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .pressScale(interactionSource = interaction, pressedScale = 0.90f)
            .size(44.dp)
            .shadow(8.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.35f))
            .clip(CircleShape)
            .background(fillBrush)
            .border(width = 0.85.dp, brush = rimBrush, shape = CircleShape),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}
