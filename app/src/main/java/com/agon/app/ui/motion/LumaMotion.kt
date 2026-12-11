package com.agon.app.ui.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

object MotionTokens {
    @Volatile
    var isStandardMotion: Boolean = false

    val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    object Durations {
        const val Short = 150
        const val Medium = 250
        const val Long = 350
        const val XLong = 500
        const val CrossfadeDuration = 150
    }

    fun <T> bouncySpring(): FiniteAnimationSpec<T> = if (isStandardMotion) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    } else {
        spring(dampingRatio = 0.62f, stiffness = 420f)
    }

    fun <T> snappySpring(): FiniteAnimationSpec<T> = if (isStandardMotion) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
    } else {
        spring(dampingRatio = 0.82f, stiffness = 500f)
    }

    fun <T> gentleSpring(): FiniteAnimationSpec<T> = if (isStandardMotion) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    } else {
        spring(dampingRatio = 0.85f, stiffness = 260f)
    }

    fun <T> sharedElementSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = tween(
        durationMillis = Durations.Short,
        easing = StandardEasing,
    )

    fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = tween(
        durationMillis = Durations.Medium,
        easing = EmphasizedDecelerateEasing,
    )

    fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = tween(
        durationMillis = Durations.Long,
        easing = EmphasizedEasing,
    )
}

fun <T> lumaSpring(
    damping: Float = 0.78f,
    stiffness: Float = 420f,
) = spring<T>(
    dampingRatio = if (MotionTokens.isStandardMotion) Spring.DampingRatioNoBouncy else damping,
    stiffness = stiffness,
)

fun <T> lumaSnappy(): FiniteAnimationSpec<T> = MotionTokens.snappySpring()

fun <T> lumaBouncy(): FiniteAnimationSpec<T> = MotionTokens.bouncySpring()

fun lumaEnter() = fadeIn(MotionTokens.snappySpring()) +
    scaleIn(initialScale = 0.96f, animationSpec = MotionTokens.snappySpring()) +
    slideInVertically(animationSpec = MotionTokens.snappySpring()) { it / 10 }

@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    selected: Boolean = false,
    pressedScale: Float = 0.95f,
    selectedScale: Float = 0.88f,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val target = when {
        selected -> selectedScale
        pressed && !MotionTokens.isStandardMotion -> pressedScale
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = target,
        animationSpec = MotionTokens.bouncySpring(),
        label = "press-scale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
