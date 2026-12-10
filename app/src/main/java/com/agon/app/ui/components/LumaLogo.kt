package com.agon.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.ui.motion.lumaSpring
import com.agon.app.ui.theme.Bronze
import com.agon.app.ui.theme.Gold

@Composable
fun LumaLogo(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
) {
    BoxMark(modifier = modifier, size = size)
}

@Composable
private fun BoxMark(modifier: Modifier, size: Dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Gold, Bronze))),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.42f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.92f)),
        )
        Box(
            modifier = Modifier
                .size(size * 0.16f)
                .align(Alignment.TopCenter)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.5f)),
        )
    }
}

@Composable
fun LumaWordmark(
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LumaLogo(size = 30.dp)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "Luma",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.6).sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            AnimatedContent(
                targetState = subtitle,
                transitionSpec = { fadeIn(lumaSpring()) togetherWith fadeOut(lumaSpring()) },
                label = "wordmark-sub",
            ) { text ->
                if (text != null) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
