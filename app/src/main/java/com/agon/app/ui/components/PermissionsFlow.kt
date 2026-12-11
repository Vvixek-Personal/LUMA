package com.agon.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Pinch
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agon.app.data.ThemeMode
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.motion.pressScale
import com.agon.app.ui.theme.ShapeExtraLarge
import com.agon.app.ui.theme.ShapeFull
import com.agon.app.ui.theme.ShapeLarge
import com.agon.app.ui.theme.ThemePalettes
import com.agon.app.ui.theme.getSegmentShape

@Composable
fun PermissionsFlow(
    permanentlyDenied: Boolean,
    themeMode: ThemeMode,
    colorPreset: String,
    amoledBlack: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onColorPresetChange: (String) -> Unit,
    onAmoledChange: (Boolean) -> Unit,
    onGrant: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by rememberSaveable { mutableIntStateOf(if (permanentlyDenied) 2 else 0) }
    val haptics = rememberLumaHaptics()

    Box(modifier = modifier.fillMaxSize()) {
        FloatingGalleryBackground(intensity = 1f)

        // Floating corner watermark with 6500ms vertical float + 8200ms angular sway
        FloatingCornerWatermark(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 48.dp, end = 12.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            // Top bar with Back + 3-step stadium indicator + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            step--
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }

                SetupStepIndicator(currentStep = step, totalSteps = 3)

                if (step < 2) {
                    TextButton(
                        onClick = {
                            haptics.tick()
                            step = 2
                        },
                    ) {
                        Text("Skip")
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState >= initialState
                    val slideIn = slideInHorizontally(
                        animationSpec = tween(
                            durationMillis = MotionTokens.Durations.Long,
                            easing = MotionTokens.EmphasizedEasing,
                        ),
                    ) { width -> if (forward) (width * 0.28f).toInt() else -(width * 0.28f).toInt() } +
                        fadeIn(
                            tween(
                                durationMillis = MotionTokens.Durations.Medium,
                                easing = MotionTokens.EmphasizedDecelerateEasing,
                            ),
                        )
                    val slideOut = slideOutHorizontally(
                        animationSpec = tween(
                            durationMillis = MotionTokens.Durations.Long,
                            easing = MotionTokens.EmphasizedEasing,
                        ),
                    ) { width -> if (forward) -(width * 0.28f).toInt() else (width * 0.28f).toInt() } +
                        fadeOut(
                            tween(durationMillis = MotionTokens.Durations.Short),
                        )
                    slideIn togetherWith slideOut
                },
                label = "onboarding-step",
            ) { page ->
                when (page) {
                    0 -> SetupIntroPage(
                        onContinue = {
                            haptics.tap()
                            step = 1
                        },
                    )
                    1 -> SetupLooksFeelPage(
                        themeMode = themeMode,
                        colorPreset = colorPreset,
                        amoledBlack = amoledBlack,
                        onThemeModeChange = onThemeModeChange,
                        onColorPresetChange = onColorPresetChange,
                        onAmoledChange = onAmoledChange,
                        onContinue = {
                            haptics.tap()
                            step = 2
                        },
                    )
                    else -> SetupPermissionsPage(
                        permanentlyDenied = permanentlyDenied,
                        onGrant = onGrant,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupStepIndicator(
    currentStep: Int,
    totalSteps: Int,
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(totalSteps) { index ->
            val selected = index == currentStep
            val past = index < currentStep
            val width by animateDpAsState(
                targetValue = if (selected) 28.dp else 8.dp,
                animationSpec = MotionTokens.gentleSpring(),
                label = "step-width-$index",
            )
            val color by animateColorAsState(
                targetValue = when {
                    selected -> primary
                    past -> primary.copy(alpha = 0.55f)
                    else -> primary.copy(alpha = 0.22f)
                },
                animationSpec = MotionTokens.fastEffectsSpec(),
                label = "step-color-$index",
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
private fun FloatingCornerWatermark(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "watermark")
    val driftY by transition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(6500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "watermark-y",
    )
    val swayDeg by transition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(8200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "watermark-rot",
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = driftY
                rotationZ = swayDeg
            }
            .alpha(0.16f),
    ) {
        LumaLogo(size = 112.dp)
    }
}

@Composable
private fun SetupIntroPage(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.padding(top = 12.dp)) {
            LumaLogo(size = 54.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Your memories,\nframed in glass.",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "A calm, photo-first gallery with fluid spring motion, adaptive palettes, and private on-device albums.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            FeatureHighlightCard(
                icon = Icons.Outlined.AutoAwesome,
                title = "Liquid glass surfaces",
                subtitle = "Translucent floating dock, specular rims, and a living backdrop.",
            )
            Spacer(Modifier.height(10.dp))
            FeatureHighlightCard(
                icon = Icons.Outlined.Pinch,
                title = "Pinch across time",
                subtitle = "Glide smoothly between years, months, and days in your library.",
            )
            Spacer(Modifier.height(10.dp))
            FeatureHighlightCard(
                icon = Icons.Outlined.Lock,
                title = "Private space & reels",
                subtitle = "PIN-locked hidden items, vertical reels, and instant non-destructive edits.",
            )
        }
        Spacer(Modifier.height(20.dp))
        ExpressiveButton(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .testTag("onboarding_get_started_button"),
            shape = ShapeFull,
        ) {
            Text(
                text = "Get started",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun FeatureHighlightCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    LiquidGlassSurface(
        shape = ShapeLarge,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SetupLooksFeelPage(
    themeMode: ThemeMode,
    colorPreset: String,
    amoledBlack: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onColorPresetChange: (String) -> Unit,
    onAmoledChange: (Boolean) -> Unit,
    onContinue: () -> Unit,
) {
    val haptics = rememberLumaHaptics()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = "Look & feel",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tune your palette and glass contrast. You can change this anytime in Settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            // Live Glass Preview Card
            val previewBg by animateColorAsState(
                targetValue = MaterialTheme.colorScheme.surfaceContainer,
                animationSpec = MotionTokens.fastEffectsSpec(),
                label = "preview-bg",
            )
            LiquidGlassSurface(
                shape = ShapeExtraLarge,
                tint = previewBg,
                accentHighlight = true,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Live theme preview",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer,
                            MaterialTheme.colorScheme.tertiaryContainer,
                        ).forEachIndexed { idx, tileColor ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(tileColor, tileColor.copy(alpha = 0.65f)),
                                        ),
                                    ),
                            ) {
                                if (idx == 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "Today",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Connected segmented theme mode pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val modes = ThemeMode.entries
                modes.forEachIndexed { index, mode ->
                    val selected = themeMode == mode
                    val interaction = remember { MutableInteractionSource() }
                    val bg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        animationSpec = MotionTokens.fastEffectsSpec(),
                        label = "mode-bg",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .pressScale(interactionSource = interaction, pressedScale = 0.94f)
                            .clip(getSegmentShape(index, modes.size))
                            .background(bg)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = {
                                    haptics.tick()
                                    onThemeModeChange(mode)
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = mode.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(ThemePalettes.all, key = { it.id }) { palette ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FourQuadrantColorSwatch(
                            palette = palette,
                            selected = colorPreset == palette.id,
                            onClick = {
                                haptics.tick()
                                onColorPresetChange(palette.id)
                            },
                        )
                        Text(
                            text = palette.name.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (colorPreset == palette.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            LiquidGlassSurface(shape = ShapeLarge, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AMOLED pure black", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "True black canvas in dark mode.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = amoledBlack,
                        onCheckedChange = {
                            haptics.tick()
                            onAmoledChange(it)
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        ExpressiveButton(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = ShapeFull,
        ) {
            Text(
                text = "Continue",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SetupPermissionsPage(
    permanentlyDenied: Boolean,
    onGrant: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LiquidGlassSurface(
                shape = CircleShape,
                accentHighlight = true,
                modifier = Modifier.size(92.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Your library, on this device",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(12.dp))
            LiquidGlassSurface(
                shape = ShapeExtraLarge,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (permanentlyDenied) {
                        "Media access is turned off for Luma. Open system settings, tap Permissions, and allow Photos and Videos so your library can appear."
                    } else {
                        "Luma reads photos and videos stored locally on this device to build your timeline and albums. Nothing leaves your device unless you choose to share it."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
        ExpressiveButton(
            onClick = if (permanentlyDenied) onOpenSettings else onGrant,
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .testTag("grant_media_permission_button"),
            shape = ShapeFull,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = if (permanentlyDenied) "Open settings" else "Allow media access",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
