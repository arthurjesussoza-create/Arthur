package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.LocalRatColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HolographicBackdrop(
    holoEnabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val ratColors = LocalRatColors.current
    val bgColor = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val infiniteTransition = rememberInfiniteTransition(label = "holo_bg")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "holo_sweep",
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_rat_wallpaper_1798344056150)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Generated dark obsidian neon wallpaper loaded asynchronously with Coil
        AsyncImage(
            model = R.drawable.img_rat_wallpaper_1798344056150,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alpha = if (holoEnabled) 0.42f else 0.22f,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle atmospheric gradient + perspective grid + slow holographic scanline
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        bgColor.copy(alpha = 0.72f),
                        bgColor.copy(alpha = 0.45f),
                        bgColor.copy(alpha = 0.88f),
                    )
                )
            )
            if (holoEnabled) {
                // Corner ambient neon blooms
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.08f),
                        radius = size.width * 0.65f,
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.08f),
                    radius = size.width * 0.65f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondary.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.85f),
                        radius = size.width * 0.62f,
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.85f),
                    radius = size.width * 0.62f,
                )

                // Ultra-fine technical coordinate grid
                val gridStep = 56.dp.toPx()
                val gridColor = ratColors.holoGrid
                var x = 0f
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += gridStep
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += gridStep
                }

                // Soft moving scan beam
                val beamY = pulse * size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            primary.copy(alpha = 0.055f),
                            Color.Transparent,
                        ),
                        startY = beamY - 90f,
                        endY = beamY + 90f,
                    ),
                    topLeft = Offset(0f, (beamY - 90f).coerceAtLeast(0f)),
                    size = Size(size.width, 180f),
                )
            }
        }

        content()
    }
}

@Composable
fun HoloCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    glowBorder: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    backgroundAlpha: Float = 0.72f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderStroke = if (glowBorder) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.45f),
                    accentColor.copy(alpha = 0.12f),
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.32f),
                )
            ),
        )
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val container = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = backgroundAlpha)

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = container,
            border = borderStroke,
            tonalElevation = 0.dp,
        ) {
            Box(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = container,
            border = borderStroke,
            tonalElevation = 0.dp,
        ) {
            Box(content = content)
        }
    }
}

@Composable
fun TelemetryRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    strokeWidth: Dp = 8.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    centerContent: @Composable BoxScope.() -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "ring_progress",
    )
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Outer faint hairline ring
            drawCircle(
                color = color.copy(alpha = 0.14f),
                radius = (this.size.minDimension / 2f) - 1.dp.toPx(),
                style = Stroke(width = 1.dp.toPx()),
            )
            // Background track
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            // Active neon arc
            if (animatedProgress > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(secondary, color, color),
                    ),
                    startAngle = 135f,
                    sweepAngle = 270f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        centerContent()
    }
}

@Composable
fun SparklineChart(
    samples: List<Float>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
) {
    Canvas(modifier = modifier) {
        val data = if (samples.size < 2) listOf(0.35f, 0.38f) else samples
        val stepX = size.width / (data.size - 1).coerceAtLeast(1)
        val path = Path()
        val fillPath = Path()

        data.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = size.height - (value.coerceIn(0.02f, 0.98f) * size.height)
            if (idx == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        // Horizontal reference lines
        val refColor = lineColor.copy(alpha = 0.1f)
        drawLine(refColor, Offset(0f, size.height * 0.25f), Offset(size.width, size.height * 0.25f), 1f)
        drawLine(refColor, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 1f)
        drawLine(refColor, Offset(0f, size.height * 0.75f), Offset(size.width, size.height * 0.75f), 1f)

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
            ),
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )
        val lastX = size.width
        val lastY = size.height - (data.last().coerceIn(0.02f, 0.98f) * size.height)
        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(lastX, lastY))
    }
}

@Composable
fun HoloOrbVisualizer(
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val infinite = rememberInfiniteTransition(label = "orb_vis")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orb_angle",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orb_pulse",
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension / 2f
        val barCount = 36
        for (i in 0 until barCount) {
            val deg = (i * (360f / barCount) + if (isActive) angle else 0f)
            val rad = Math.toRadians(deg.toDouble())
            val wave = if (isActive) {
                (0.25 + 0.75 * kotlin.math.abs(sin(rad * 4.0 + Math.toRadians(angle.toDouble() * 2.0)))) * pulse
            } else {
                0.15
            }
            val innerR = baseRadius * 0.70f
            val outerR = innerR + (baseRadius * 0.25f * wave.toFloat())
            val start = Offset(
                center.x + (cos(rad) * innerR).toFloat(),
                center.y + (sin(rad) * innerR).toFloat(),
            )
            val end = Offset(
                center.x + (cos(rad) * outerR).toFloat(),
                center.y + (sin(rad) * outerR).toFloat(),
            )
            drawLine(
                color = if (i % 2 == 0) primary else secondary,
                start = start,
                end = end,
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}
