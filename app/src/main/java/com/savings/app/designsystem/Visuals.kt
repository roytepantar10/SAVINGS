package com.savings.app.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** The UVault monogram: a U holding a dial. */
@Composable
fun VaultMark(size: Dp, color: Color, accent: Color) = Canvas(Modifier.size(size)) {
    val u = this.size.width / 48f
    val stroke = Stroke(5f * u, cap = StrokeCap.Butt)
    drawLine(color, Offset(11f * u, 7f * u), Offset(11f * u, 27f * u), stroke.width)
    drawLine(color, Offset(37f * u, 7f * u), Offset(37f * u, 27f * u), stroke.width)
    drawArc(color, 0f, 180f, false, Offset(11f * u, 14f * u), Size(26f * u, 26f * u), style = stroke)
    drawCircle(accent, 4.5f * u, Offset(24f * u, 20f * u))
}

/** Progress as a safe dial: 60 ticks, filled clockwise. A tick lights only once it is fully earned. */
@Composable
fun VaultDial(
    fraction: Float, description: String, modifier: Modifier = Modifier,
    color: Color, track: Color, content: @Composable () -> Unit,
) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(fraction) { shown.animateTo(fraction.coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing)) }
    Box(modifier.semantics(mergeDescendants = true) { contentDescription = description }, Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val value = shown.value
            var lit = (value * 60f + 0.001f).toInt()
            if (lit == 0 && value > 0f) lit = 1
            val radius = size.minDimension / 2f
            val long = radius * 0.17f
            val short = radius * 0.11f
            repeat(60) { i ->
                val angle = Math.toRadians(i * 6.0 - 90.0)
                val dx = cos(angle).toFloat()
                val dy = sin(angle).toFloat()
                val length = if (i % 5 == 0) long else short
                drawLine(
                    if (i < lit) color else track,
                    Offset(center.x + dx * (radius - length), center.y + dy * (radius - length)),
                    Offset(center.x + dx * radius, center.y + dy * radius),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round,
                )
            }
        }
        content()
    }
}

@Composable
fun ProgressLine(fraction: Float, color: Color, track: Color, modifier: Modifier = Modifier) =
    Canvas(modifier.fillMaxWidth().height(4.dp)) {
        val round = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(track, cornerRadius = round)
        val w = size.width * fraction.coerceIn(0f, 1f)
        if (w > 0f) drawRoundRect(color, size = Size(maxOf(w, size.height), size.height), cornerRadius = round)
    }

/** Column chart. Drawn on one canvas so any number of bars fits. */
@Composable
fun Bars(values: List<Long>, color: Color, baseline: Color, description: String, modifier: Modifier = Modifier) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(values) { grow.snapTo(0f); grow.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
    Canvas(modifier.fillMaxWidth().height(132.dp).semantics { contentDescription = description }) {
        val max = values.maxOrNull()?.takeIf { it > 0 } ?: 1L
        val slot = size.width / values.size.coerceAtLeast(1)
        val width = minOf(slot * 0.66f, 28.dp.toPx())
        values.forEachIndexed { i, v ->
            val h = (size.height - 1.dp.toPx()) * (v.toFloat() / max) * grow.value
            drawRect(color, Offset(i * slot + (slot - width) / 2, size.height - h), Size(width, h))
        }
        drawLine(baseline, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
    }
}
