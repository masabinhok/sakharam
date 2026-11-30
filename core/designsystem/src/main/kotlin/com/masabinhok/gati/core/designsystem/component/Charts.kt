package com.masabinhok.gati.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.masabinhok.gati.core.designsystem.motion.GatiMotion

/*
 * Two small, hand-drawn charts. Drawing on a Canvas ourselves (instead of a
 * chart library) keeps them light, smooth, and exactly in the Gati style.
 * Both grow in with a spring the first time they appear.
 */

/**
 * A smooth line with a soft fill below, plus an optional dashed reference line
 * (e.g. the claimed 48 km/l). [labels] are shown under the first and last point.
 */
@Composable
fun LineChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    reference: Float? = null,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    startLabel: String? = null,
    endLabel: String? = null,
) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(values) { grow.animateTo(1f, GatiMotion.standard()) }
    val grid = MaterialTheme.colorScheme.outlineVariant
    val refColor = MaterialTheme.colorScheme.secondary

    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            if (values.size < 2) return@Canvas
            val all = values + listOfNotNull(reference)
            val min = all.min() * 0.95f
            val max = all.max() * 1.05f
            val span = (max - min).takeIf { it > 0 } ?: 1f
            fun y(v: Float) = size.height - (v - min) / span * size.height
            val stepX = size.width / (values.size - 1)

            // Faint horizontal grid
            repeat(3) { i ->
                val gy = size.height * (i + 1) / 4
                drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
            }
            reference?.let {
                drawLine(
                    refColor, Offset(0f, y(it)), Offset(size.width, y(it)), strokeWidth = 1.5.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                )
            }

            // Smooth curve through the points (cubic between midpoints).
            val pts = values.mapIndexed { i, v -> Offset(i * stepX, size.height - (size.height - y(v)) * grow.value) }
            val line = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val cur = pts[i]
                    val midX = (prev.x + cur.x) / 2
                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                }
            }
            val fill = Path().apply {
                addPath(line)
                lineTo(pts.last().x, size.height)
                lineTo(pts.first().x, size.height)
                close()
            }
            drawPath(fill, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)))
            drawPath(line, lineColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(lineColor, 5.dp.toPx(), pts.last())
        }
        if (startLabel != null || endLabel != null) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(startLabel.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(endLabel.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** One bar of a stacked bar chart: a label and coloured segments. */
data class StackedBar(val label: String, val segments: List<Pair<Color, Float>>)

/** Vertical bars made of coloured segments (e.g. monthly costs by category). */
@Composable
fun StackedBarChart(
    bars: List<StackedBar>,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(bars) { grow.animateTo(1f, GatiMotion.standard()) }
    val maxTotal = bars.maxOfOrNull { b -> b.segments.sumOf { it.second.toDouble() } }?.toFloat()?.takeIf { it > 0 } ?: 1f

    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            if (bars.isEmpty()) return@Canvas
            val slot = size.width / bars.size
            val barWidth = (slot * 0.56f).coerceAtMost(36.dp.toPx())
            val radius = CornerRadius(6.dp.toPx())
            bars.forEachIndexed { i, bar ->
                var top = size.height
                val x = i * slot + (slot - barWidth) / 2
                bar.segments.forEach { (color, value) ->
                    val h = value / maxTotal * size.height * grow.value
                    top -= h
                    drawRoundRect(color, Offset(x, top), Size(barWidth, h), radius)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            bars.forEach {
                Text(
                    it.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * A circular progress ring, like a fitness ring: full = healthy.
 * Colour follows the tone (green / amber / red).
 */
@Composable
fun HealthRing(
    fraction: Float?,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    stroke: Dp = 8.dp,
    center: @Composable () -> Unit = {},
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(fraction) { anim.animateTo(fraction ?: 0f, GatiMotion.standard()) }
    val tone = when {
        fraction == null -> Tone.NEUTRAL
        fraction < 0.15f -> Tone.BAD
        fraction < 0.4f -> Tone.ATTENTION
        else -> Tone.GOOD
    }
    val color = tone.color()
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(modifier.size(size), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val d = minOf(this.size.width, this.size.height)
            val strokePx = stroke.toPx()
            val topLeft = Offset(strokePx / 2, strokePx / 2)
            val arcSize = Size(d - strokePx, d - strokePx)
            drawArc(track, -90f, 360f, false, topLeft, arcSize, style = Stroke(strokePx))
            drawArc(color, -90f, 360f * anim.value, false, topLeft, arcSize, style = Stroke(strokePx, cap = StrokeCap.Round))
        }
        center()
    }
}
