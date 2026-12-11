package com.agon.app.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.agon.app.ui.motion.MotionTokens
import kotlin.math.cos
import kotlin.math.sin

private const val LIQUID_MESH_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float4 color1;
uniform float4 color2;
uniform float4 color3;
uniform float4 color4;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uResolution, float2(1.0, 1.0));
    float t = uTime * 0.65;

    // Multi-frequency domain warping
    float2 p = uv * 2.0 - 1.0;
    float w1 = sin(p.x * 1.9 + t * 0.7) * cos(p.y * 1.7 - t * 0.5);
    float w2 = cos(p.x * 2.6 - t * 0.4 + w1 * 0.8) * sin(p.y * 2.3 + t * 0.6);
    float2 warped = uv + float2(w1, w2) * 0.14;

    float f1 = smoothstep(0.08, 0.92, length(warped - float2(0.28 + 0.14 * sin(t * 0.42), 0.32 + 0.12 * cos(t * 0.37))));
    float f2 = smoothstep(0.05, 0.95, length(warped - float2(0.75 + 0.12 * cos(t * 0.35), 0.68 + 0.14 * sin(t * 0.45))));
    float f3 = smoothstep(0.10, 0.90, 0.5 + 0.5 * sin(warped.x * 3.1 - warped.y * 2.4 + t * 0.55));

    half4 col = mix(half4(color2), half4(color1), half(f1));
    col = mix(col, half4(color3), half((1.0 - f2) * 0.72));
    col = mix(col, half4(color4), half(f3 * 0.45));

    // Ridge sheen
    float ridge = pow(max(0.0, 1.0 - abs(w1 + w2) * 0.85), 3.0);
    col.rgb += half3(ridge * 0.055);

    // Subtle edge vignette
    float dist = length(uv - float2(0.5, 0.5));
    float vig = smoothstep(0.85, 0.18, dist);
    col = mix(half4(color1), col, half(0.45 + 0.55 * vig));

    // 2.5% interleaved gradient film grain
    float grain = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715))));
    col.rgb += half3((grain - 0.5) * 0.025);
    col.rgb = clamp(col.rgb, half3(0.0), half3(1.0));
    col.a = half(1.0);

    return col;
}
"""

@Composable
fun FloatingGalleryBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val baseColor = scheme.background
    val c1 = baseColor
    val c2 = lerp(baseColor, scheme.primaryContainer, (if (isDark) 0.82f else 0.78f) * intensity)
    val c3 = lerp(baseColor, scheme.tertiaryContainer, (if (isDark) 0.72f else 0.68f) * intensity)
    val c4 = lerp(baseColor, scheme.secondaryContainer, (if (isDark) 0.64f else 0.60f) * intensity)

    var elapsed by remember { mutableFloatStateOf(0f) }
    val animate = !MotionTokens.isStandardMotion

    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsed += dt
                }
                lastNanos = frameNanos
            }
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        LiquidShaderCanvas(
            elapsed = elapsed,
            c1 = c1,
            c2 = c2,
            c3 = c3,
            c4 = c4,
            modifier = modifier.fillMaxSize(),
        )
    } else {
        FallbackGradientCanvas(
            elapsed = elapsed,
            c1 = c1,
            c2 = c2,
            c3 = c3,
            modifier = modifier.fillMaxSize(),
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun LiquidShaderCanvas(
    elapsed: Float,
    c1: Color,
    c2: Color,
    c3: Color,
    c4: Color,
    modifier: Modifier = Modifier,
) {
    val shader = remember {
        runCatching { RuntimeShader(LIQUID_MESH_AGSL) }.getOrNull()
    }
    if (shader == null) {
        FallbackGradientCanvas(elapsed, c1, c2, c3, modifier)
        return
    }
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            shader.setFloatUniform("uResolution", size.width, size.height)
            shader.setFloatUniform("uTime", elapsed)
            shader.setFloatUniform("color1", c1.red, c1.green, c1.blue, c1.alpha)
            shader.setFloatUniform("color2", c2.red, c2.green, c2.blue, c2.alpha)
            shader.setFloatUniform("color3", c3.red, c3.green, c3.blue, c3.alpha)
            shader.setFloatUniform("color4", c4.red, c4.green, c4.blue, c4.alpha)
            drawRect(brush = ShaderBrush(shader))
        }
    }
}

@Composable
private fun FallbackGradientCanvas(
    elapsed: Float,
    c1: Color,
    c2: Color,
    c3: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val driftX = sin(elapsed * 0.35f) * size.width * 0.20f
        val driftY = cos(elapsed * 0.28f) * size.height * 0.20f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(c2, c1, c3),
                start = Offset(driftX, driftY),
                end = Offset(size.width - driftX, size.height - driftY),
            ),
        )
    }
}
