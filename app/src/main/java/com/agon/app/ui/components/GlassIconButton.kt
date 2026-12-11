package com.agon.app.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
    tint: Color? = null,
    accent: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val scheme = MaterialTheme.colorScheme
    val resolvedTint = tint ?: if (accent) scheme.onPrimaryContainer else scheme.onSurface
    val glassTint = if (accent) scheme.primaryContainer else scheme.surfaceContainerHigh

    IconButton(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource = interaction, pressedScale = 0.90f)
            .size(44.dp)
            .liquidGlass(
                shape = CircleShape,
                tint = glassTint,
                shadowElevation = 8.dp,
                accentHighlight = accent,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(20.dp),
        )
    }
}
