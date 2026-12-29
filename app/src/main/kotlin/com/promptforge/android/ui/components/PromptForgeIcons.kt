package com.promptforge.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.promptforge.android.domain.TargetPlatform

@Composable
fun BrandSparkIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val outer = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.61f, h * 0.39f)
            lineTo(w * 0.92f, h * 0.50f)
            lineTo(w * 0.61f, h * 0.61f)
            lineTo(w * 0.50f, h * 0.92f)
            lineTo(w * 0.39f, h * 0.61f)
            lineTo(w * 0.08f, h * 0.50f)
            lineTo(w * 0.39f, h * 0.39f)
            close()
        }
        drawPath(
            path = outer,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFDDD6FE), Color(0xFFA78BFA), Color(0xFF7C3AED)),
                start = Offset(0f, 0f),
                end = Offset(w, h),
            ),
        )
        val inner = Path().apply {
            moveTo(w * 0.50f, h * 0.28f)
            lineTo(w * 0.555f, h * 0.445f)
            lineTo(w * 0.72f, h * 0.50f)
            lineTo(w * 0.555f, h * 0.555f)
            lineTo(w * 0.50f, h * 0.72f)
            lineTo(w * 0.445f, h * 0.555f)
            lineTo(w * 0.28f, h * 0.50f)
            lineTo(w * 0.445f, h * 0.445f)
            close()
        }
        drawPath(path = inner, color = Color(0x8C0F0C1B))
    }
}

@Composable
fun SparkSolidIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val star = Path().apply {
            moveTo(w * 0.50f, h * 0.09f)
            lineTo(w * 0.60f, h * 0.40f)
            lineTo(w * 0.91f, h * 0.50f)
            lineTo(w * 0.60f, h * 0.60f)
            lineTo(w * 0.50f, h * 0.91f)
            lineTo(w * 0.40f, h * 0.60f)
            lineTo(w * 0.09f, h * 0.50f)
            lineTo(w * 0.40f, h * 0.40f)
            close()
        }
        drawPath(path = star, color = tint)
    }
}

@Composable
fun BoltIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val bolt = Path().apply {
            moveTo(w * 0.55f, h * 0.08f)
            lineTo(w * 0.18f, h * 0.58f)
            lineTo(w * 0.45f, h * 0.58f)
            lineTo(w * 0.41f, h * 0.92f)
            lineTo(w * 0.82f, h * 0.42f)
            lineTo(w * 0.55f, h * 0.42f)
            close()
        }
        drawPath(path = bolt, color = tint)
    }
}

@Composable
fun InfoCircleIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = this.size.minDimension * 0.11f, cap = StrokeCap.Round)
        val r = this.size.minDimension * 0.40f
        drawCircle(color = tint, radius = r, style = stroke)
        drawLine(
            color = tint,
            start = Offset(center.x, center.y - r * 0.05f),
            end = Offset(center.x, center.y + r * 0.48f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = tint,
            radius = stroke.width * 0.65f,
            center = Offset(center.x, center.y - r * 0.42f),
        )
    }
}

@Composable
fun CheckMarkIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 13.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.18f, h * 0.52f)
            lineTo(w * 0.41f, h * 0.75f)
            lineTo(w * 0.82f, h * 0.28f)
        }
        drawPath(
            path = p,
            color = tint,
            style = Stroke(width = this.size.minDimension * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun UndoArrowIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.11f
        val arrow = Path().apply {
            moveTo(w * 0.36f, h * 0.26f)
            lineTo(w * 0.18f, h * 0.45f)
            lineTo(w * 0.36f, h * 0.64f)
        }
        drawPath(arrow, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val curve = Path().apply {
            moveTo(w * 0.20f, h * 0.45f)
            lineTo(w * 0.60f, h * 0.45f)
            cubicTo(w * 0.82f, h * 0.45f, w * 0.82f, h * 0.82f, w * 0.60f, h * 0.82f)
            lineTo(w * 0.40f, h * 0.82f)
        }
        drawPath(curve, tint, style = Stroke(width = sw, cap = StrokeCap.Round))
    }
}

@Composable
fun RedoArrowIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.11f
        val arrow = Path().apply {
            moveTo(w * 0.64f, h * 0.26f)
            lineTo(w * 0.82f, h * 0.45f)
            lineTo(w * 0.64f, h * 0.64f)
        }
        drawPath(arrow, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val curve = Path().apply {
            moveTo(w * 0.80f, h * 0.45f)
            lineTo(w * 0.40f, h * 0.45f)
            cubicTo(w * 0.18f, h * 0.45f, w * 0.18f, h * 0.82f, w * 0.40f, h * 0.82f)
            lineTo(w * 0.60f, h * 0.82f)
        }
        drawPath(curve, tint, style = Stroke(width = sw, cap = StrokeCap.Round))
    }
}

@Composable
fun CopySheetsIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.10f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.32f, h * 0.30f),
            size = Size(w * 0.50f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.08f),
            style = Stroke(width = sw),
        )
        val back = Path().apply {
            moveTo(w * 0.18f, h * 0.68f)
            lineTo(w * 0.18f, h * 0.22f)
            lineTo(w * 0.64f, h * 0.22f)
        }
        drawPath(back, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun FolderSimpleIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.10f
        val p = Path().apply {
            moveTo(w * 0.12f, h * 0.26f)
            lineTo(w * 0.38f, h * 0.26f)
            lineTo(w * 0.48f, h * 0.36f)
            lineTo(w * 0.88f, h * 0.36f)
            lineTo(w * 0.88f, h * 0.80f)
            lineTo(w * 0.12f, h * 0.80f)
            close()
        }
        drawPath(p, tint, style = Stroke(width = sw, join = StrokeJoin.Round))
    }
}

@Composable
fun SaveDiskIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.10f
        val p = Path().apply {
            moveTo(w * 0.16f, h * 0.16f)
            lineTo(w * 0.70f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.30f)
            lineTo(w * 0.84f, h * 0.84f)
            lineTo(w * 0.16f, h * 0.84f)
            close()
        }
        drawPath(p, tint, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.32f, h * 0.56f),
            size = Size(w * 0.36f, h * 0.28f),
            style = Stroke(width = sw),
        )
    }
}

@Composable
fun RefreshCycleIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.11f
        drawArc(
            color = tint,
            startAngle = 35f,
            sweepAngle = 285f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        val head = Path().apply {
            moveTo(w * 0.82f, h * 0.16f)
            lineTo(w * 0.82f, h * 0.38f)
            lineTo(w * 0.60f, h * 0.38f)
        }
        drawPath(head, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun SettingsGearIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val sw = this.size.minDimension * 0.11f
        val rOuter = this.size.minDimension * 0.34f
        val rInner = this.size.minDimension * 0.15f
        drawCircle(color = tint, radius = rOuter, style = Stroke(width = sw))
        drawCircle(color = tint, radius = rInner, style = Stroke(width = sw))
        for (deg in listOf(0, 60, 120, 180, 240, 300)) {
            val rad = Math.toRadians(deg.toDouble())
            val cos = kotlin.math.cos(rad).toFloat()
            val sin = kotlin.math.sin(rad).toFloat()
            drawLine(
                color = tint,
                start = Offset(center.x + cos * rOuter, center.y + sin * rOuter),
                end = Offset(center.x + cos * (rOuter + sw * 0.9f), center.y + sin * (rOuter + sw * 0.9f)),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun KeyVaultIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.11f
        drawCircle(
            color = tint,
            radius = this.size.minDimension * 0.18f,
            center = Offset(w * 0.32f, h * 0.64f),
            style = Stroke(width = sw),
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.45f, h * 0.51f),
            end = Offset(w * 0.86f, h * 0.12f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.66f, h * 0.31f),
            end = Offset(w * 0.78f, h * 0.43f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun ShieldVerifiedIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.10f
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.84f, h * 0.24f)
            lineTo(w * 0.84f, h * 0.52f)
            cubicTo(w * 0.84f, h * 0.74f, w * 0.68f, h * 0.86f, w * 0.50f, h * 0.92f)
            cubicTo(w * 0.32f, h * 0.86f, w * 0.16f, h * 0.74f, w * 0.16f, h * 0.52f)
            lineTo(w * 0.16f, h * 0.24f)
            close()
        }
        drawPath(shield, tint, style = Stroke(width = sw, join = StrokeJoin.Round))
        val check = Path().apply {
            moveTo(w * 0.36f, h * 0.52f)
            lineTo(w * 0.46f, h * 0.62f)
            lineTo(w * 0.66f, h * 0.40f)
        }
        drawPath(check, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun UploadTrayIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.10f
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.66f),
            end = Offset(w * 0.50f, h * 0.20f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        val arrow = Path().apply {
            moveTo(w * 0.32f, h * 0.38f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(arrow, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val tray = Path().apply {
            moveTo(w * 0.18f, h * 0.68f)
            lineTo(w * 0.18f, h * 0.84f)
            lineTo(w * 0.82f, h * 0.84f)
            lineTo(w * 0.82f, h * 0.68f)
        }
        drawPath(tray, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun PlatformGlyphIcon(
    platform: TargetPlatform,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.10f
        when (platform) {
            TargetPlatform.ANDROID -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.26f, h * 0.12f),
                    size = Size(w * 0.48f, h * 0.76f),
                    cornerRadius = CornerRadius(w * 0.10f),
                    style = Stroke(width = sw),
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.42f, h * 0.75f),
                    end = Offset(w * 0.58f, h * 0.75f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round,
                )
            }
            TargetPlatform.WEB_APP -> {
                drawCircle(color = tint, radius = w * 0.38f, style = Stroke(width = sw))
                drawLine(
                    color = tint,
                    start = Offset(w * 0.14f, h * 0.50f),
                    end = Offset(w * 0.86f, h * 0.50f),
                    strokeWidth = sw,
                )
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.32f, h * 0.12f),
                    size = Size(w * 0.36f, h * 0.76f),
                    style = Stroke(width = sw),
                )
            }
            TargetPlatform.WINDOWS -> {
                val gap = w * 0.05f
                val box = w * 0.33f
                drawRect(tint, Offset(w * 0.14f, h * 0.14f), Size(box, box))
                drawRect(tint, Offset(w * 0.14f + box + gap, h * 0.14f), Size(box, box))
                drawRect(tint, Offset(w * 0.14f, h * 0.14f + box + gap), Size(box, box))
                drawRect(tint, Offset(w * 0.14f + box + gap, h * 0.14f + box + gap), Size(box, box))
            }
            TargetPlatform.UBUNTU -> {
                drawCircle(color = tint, radius = w * 0.28f, style = Stroke(width = sw))
                drawCircle(color = tint, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.18f))
                drawCircle(color = tint, radius = w * 0.08f, center = Offset(w * 0.78f, h * 0.68f))
                drawCircle(color = tint, radius = w * 0.08f, center = Offset(w * 0.22f, h * 0.68f))
            }
        }
    }
}
