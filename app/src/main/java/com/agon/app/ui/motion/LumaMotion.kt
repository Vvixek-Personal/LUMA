package com.agon.app.ui.motion

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

fun <T> lumaSpring(
    damping: Float = 0.78f,
    stiffness: Float = 420f,
) = spring<T>(
    dampingRatio = damping,
    stiffness = stiffness,
)

fun <T> lumaSnappy() = spring<T>(
    dampingRatio = 0.86f,
    stiffness = Spring.StiffnessMedium,
)

fun <T> lumaBouncy() = spring<T>(
    dampingRatio = 0.62f,
    stiffness = 380f,
)

fun lumaEnter() = fadeIn(lumaSpring()) +
    scaleIn(initialScale = 0.96f, animationSpec = lumaSpring()) +
    slideInVertically(animationSpec = lumaSpring()) { it / 10 }

@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = lumaSpring(damping = 0.7f, stiffness = 500f),
        label = "press-scale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
