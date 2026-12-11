package com.agon.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Custom thin-stroke outline icons matching the LUMA Studio reference toolbar.
 */
@Composable
fun StudioToolIcon(
    tool: EditorTool,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 23.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(
            width = w * 0.078f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        when (tool) {
            EditorTool.Filters -> {
                val r = w * 0.21f
                drawCircle(tint, radius = r, center = Offset(w * 0.50f, h * 0.35f), style = stroke)
                drawCircle(tint, radius = r, center = Offset(w * 0.36f, h * 0.61f), style = stroke)
                drawCircle(tint, radius = r, center = Offset(w * 0.64f, h * 0.61f), style = stroke)
            }
            EditorTool.Retouch -> {
                // Magic wand + 2 small star sparkles
                drawLine(
                    color = tint,
                    start = Offset(w * 0.20f, h * 0.80f),
                    end = Offset(w * 0.68f, h * 0.32f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.53f, h * 0.47f),
                    end = Offset(w * 0.61f, h * 0.55f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round,
                )
                drawSpark(Offset(w * 0.32f, h * 0.26f), w * 0.10f, tint, stroke.width)
                drawSpark(Offset(w * 0.78f, h * 0.66f), w * 0.08f, tint, stroke.width)
                drawSpark(Offset(w * 0.76f, h * 0.24f), w * 0.06f, tint, stroke.width)
            }
            EditorTool.Adjust -> {
                val ys = floatArrayOf(h * 0.27f, h * 0.50f, h * 0.73f)
                val knobs = floatArrayOf(w * 0.35f, w * 0.66f, w * 0.44f)
                val kr = w * 0.085f
                for (i in 0..2) {
                    val y = ys[i]
                    val kx = knobs[i]
                    drawLine(tint, Offset(w * 0.14f, y), Offset(kx - kr, y), stroke.width, StrokeCap.Round)
                    drawLine(tint, Offset(kx + kr, y), Offset(w * 0.86f, y), stroke.width, StrokeCap.Round)
                    drawCircle(tint, radius = kr, center = Offset(kx, y), style = stroke)
                }
            }
            EditorTool.LumiAI -> {
                drawSpark(Offset(w * 0.58f, h * 0.42f), w * 0.24f, tint, stroke.width)
                drawSpark(Offset(w * 0.26f, h * 0.28f), w * 0.11f, tint, stroke.width)
                drawSpark(Offset(w * 0.32f, h * 0.74f), w * 0.13f, tint, stroke.width)
            }
            EditorTool.Stickers -> {
                val r = w * 0.34f
                val cx = w * 0.50f
                val cy = h * 0.50f
                val path = Path().apply {
                    arcTo(
                        rect = Rect(cx - r, cy - r, cx + r, cy + r),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = 270f,
                        forceMoveTo = true,
                    )
                    quadraticTo(cx + r * 0.15f, cy + r * 0.15f, cx, cy + r)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            EditorTool.Text -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.34f, h * 0.36f), Offset(w * 0.66f, h * 0.36f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.50f, h * 0.66f), stroke.width, StrokeCap.Round)
            }
            EditorTool.Crop -> {
                // Classic crop brackets
                val path = Path().apply {
                    moveTo(w * 0.28f, h * 0.14f)
                    lineTo(w * 0.28f, h * 0.72f)
                    lineTo(w * 0.86f, h * 0.72f)
                    moveTo(w * 0.14f, h * 0.28f)
                    lineTo(w * 0.72f, h * 0.28f)
                    lineTo(w * 0.72f, h * 0.86f)
                }
                drawPath(path, tint, style = stroke)
            }
            EditorTool.Draw -> {
                val path = Path().apply {
                    moveTo(w * 0.20f, h * 0.80f)
                    lineTo(w * 0.26f, h * 0.60f)
                    lineTo(w * 0.68f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.32f)
                    lineTo(w * 0.40f, h * 0.74f)
                    close()
                }
                drawPath(path, tint, style = stroke)
                drawLine(tint, Offset(w * 0.60f, h * 0.26f), Offset(w * 0.74f, h * 0.40f), stroke.width, StrokeCap.Round)
            }
            EditorTool.Frames -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.18f),
                    size = Size(w * 0.72f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    style = stroke,
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.28f, h * 0.30f),
                    size = Size(w * 0.44f, h * 0.40f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    style = stroke,
                )
            }
            EditorTool.Blur -> {
                val path = Path().apply {
                    moveTo(w * 0.50f, h * 0.15f)
                    cubicTo(w * 0.72f, h * 0.44f, w * 0.78f, h * 0.56f, w * 0.78f, h * 0.66f)
                    arcTo(
                        rect = Rect(w * 0.22f, h * 0.40f, w * 0.78f, h * 0.88f),
                        startAngleDegrees = 0f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false,
                    )
                    cubicTo(w * 0.22f, h * 0.56f, w * 0.28f, h * 0.44f, w * 0.50f, h * 0.15f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSpark(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float,
) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.4f, center.y - inner * 0.4f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.4f, center.y + inner * 0.4f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.4f, center.y + inner * 0.4f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.4f, center.y - inner * 0.4f, center.x, center.y - radius)
        close()
    }
    drawPath(path, color, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
}

@Composable
fun BeforeAfterSplitIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val dashed = Stroke(
            width = sw,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.13f, w * 0.10f), 0f),
        )
        // Center vertical divider
        drawLine(tint, Offset(w * 0.50f, h * 0.08f), Offset(w * 0.50f, h * 0.92f), sw, StrokeCap.Round)
        // Left solid half box
        val leftPath = Path().apply {
            moveTo(w * 0.42f, h * 0.22f)
            lineTo(w * 0.20f, h * 0.22f)
            quadraticTo(w * 0.14f, h * 0.22f, w * 0.14f, h * 0.28f)
            lineTo(w * 0.14f, h * 0.72f)
            quadraticTo(w * 0.14f, h * 0.78f, w * 0.20f, h * 0.78f)
            lineTo(w * 0.42f, h * 0.78f)
            close()
        }
        drawPath(leftPath, tint)
        // Right dashed outline half box
        val rightPath = Path().apply {
            moveTo(w * 0.58f, h * 0.22f)
            lineTo(w * 0.80f, h * 0.22f)
            quadraticTo(w * 0.86f, h * 0.22f, w * 0.86f, h * 0.28f)
            lineTo(w * 0.86f, h * 0.72f)
            quadraticTo(w * 0.86f, h * 0.78f, w * 0.80f, h * 0.78f)
            lineTo(w * 0.58f, h * 0.78f)
        }
        drawPath(rightPath, tint, style = dashed)
    }
}

@Composable
fun NoFilterSlashIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val sw = w * 0.10f
        drawCircle(
            color = tint,
            radius = w * 0.36f,
            center = Offset(w * 0.5f, w * 0.5f),
            style = Stroke(width = sw),
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.26f, w * 0.74f),
            end = Offset(w * 0.74f, w * 0.26f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}
