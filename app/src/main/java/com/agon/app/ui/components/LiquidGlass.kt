package com.agon.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.motion.pressScale
import com.agon.app.ui.theme.ShapeFull
import com.agon.app.ui.theme.ShapeLarge
import com.agon.app.ui.theme.ThemePalette
import com.agon.app.ui.theme.lumaColors

@Composable
fun Modifier.liquidGlass(
    shape: Shape = ShapeLarge,
    tint: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    alpha: Float? = null,
    borderWidth: Dp = 0.85.dp,
    shadowElevation: Dp = 10.dp,
    accentHighlight: Boolean = false,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val luma = MaterialTheme.lumaColors
    val isDark = scheme.background.luminance() < 0.5f
    val isAmoled = isDark && scheme.background == Color.Black
    val baseTint = if (isAmoled) lerp(tint, luma.glassFill, 0.50f) else tint
    val resolvedAlpha = alpha ?: if (isDark) 0.78f else 0.84f
    val topSheen = if (isDark) {
        Color.White.copy(alpha = if (accentHighlight) 0.13f else 0.08f)
    } else {
        Color.White.copy(alpha = if (accentHighlight) 0.56f else 0.44f)
    }
    val bottomTint = baseTint.copy(alpha = resolvedAlpha)
    val rimStart = if (accentHighlight) {
        scheme.primary.copy(alpha = if (isDark) 0.62f else 0.52f)
    } else {
        Color.White.copy(alpha = if (isDark) 0.30f else 0.80f)
    }
    val rimMid = luma.glassHighlight.copy(alpha = if (isDark) 0.12f else 0.32f)
    val rimEnd = if (accentHighlight) {
        scheme.tertiary.copy(alpha = 0.28f)
    } else {
        scheme.outlineVariant.copy(alpha = if (isDark) 0.36f else 0.50f)
    }

    return this
        .then(
            if (shadowElevation > 0.dp) {
                Modifier.shadow(
                    elevation = shadowElevation,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.38f else 0.15f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.46f else 0.18f),
                )
            } else {
                Modifier
            },
        )
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    baseTint.copy(alpha = (resolvedAlpha + 0.07f).coerceAtMost(0.95f)),
                    bottomTint,
                ),
            ),
        )
        .background(
            Brush.linearGradient(
                colors = listOf(topSheen, Color.Transparent),
                start = Offset.Zero,
                end = Offset(420f, 420f),
            ),
        )
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(rimStart, rimMid, rimEnd),
                start = Offset.Zero,
                end = Offset(500f, 500f),
            ),
            shape = shape,
        )
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = ShapeLarge,
    tint: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    alpha: Float? = null,
    shadowElevation: Dp = 8.dp,
    accentHighlight: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.liquidGlass(
            shape = shape,
            tint = tint,
            alpha = alpha,
            shadowElevation = shadowElevation,
            accentHighlight = accentHighlight,
        ),
        content = content,
    )
}

@Composable
fun LiquidGlassPill(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val targetTint by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        animationSpec = MotionTokens.fastEffectsSpec(),
        label = "pill-tint",
    )
    Row(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .pressScale(interactionSource = interaction, pressedScale = 0.94f)
                        .liquidGlass(
                            shape = ShapeFull,
                            tint = targetTint,
                            shadowElevation = if (selected) 8.dp else 4.dp,
                            accentHighlight = selected,
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = onClick,
                        )
                } else {
                    Modifier.liquidGlass(
                        shape = ShapeFull,
                        tint = targetTint,
                        shadowElevation = 4.dp,
                        accentHighlight = selected,
                    )
                },
            )
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

@Composable
fun ExpressiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ShapeFull,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.pressScale(interactionSource = interactionSource, pressedScale = 0.95f),
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun ExpressiveFilledIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ShapeFull,
    colors: IconButtonColors = IconButtonDefaults.filledIconButtonColors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = modifier.pressScale(interactionSource = interactionSource, pressedScale = 0.90f),
        enabled = enabled,
        shape = shape,
        colors = colors,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun FourQuadrantColorSwatch(
    palette: ThemePalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val ringColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = MotionTokens.fastEffectsSpec(),
        label = "swatch-ring",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource = interaction, pressedScale = 0.92f)
            .size(size + 8.dp)
            .clip(CircleShape)
            .border(width = 2.dp, color = ringColor, shape = CircleShape)
            .padding(4.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val halfW = this.size.width / 2f
            val halfH = this.size.height / 2f
            drawRect(palette.swatchTL, Offset.Zero, Size(halfW, halfH))
            drawRect(palette.swatchTR, Offset(halfW, 0f), Size(halfW, halfH))
            drawRect(palette.swatchBL, Offset(0f, halfH), Size(halfW, halfH))
            drawRect(palette.swatchBR, Offset(halfW, halfH), Size(halfW, halfH))
        }
    }
}
