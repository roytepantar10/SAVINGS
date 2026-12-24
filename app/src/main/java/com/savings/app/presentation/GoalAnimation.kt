package com.savings.app.presentation

import androidx.compose.animation.core.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

private const val TURN = (2 * PI).toFloat()
private const val COINS = 6
private val COIN = Color(0xFFF2C14E)
private val COIN_RIM = Color(0xFFFFE29A)

/**
 * The goal card fills like a jar: two slow waves stand higher as more is saved,
 * and coins drop into them whenever the total goes up.
 * Animated values are read only while drawing, so the card is not recomposed each frame.
 */
fun Modifier.savingsTide(fraction: Float, saved: Long, color: Color): Modifier = composed {
    val phase = rememberInfiniteTransition(label = "tide").animateFloat(
        0f, TURN, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "phase")
    val level = remember { Animatable(0f) }
    LaunchedEffect(fraction) { level.animateTo(fraction, tween(1200, easing = FastOutSlowInEasing)) }

    var previous by rememberSaveable { mutableLongStateOf(saved) }
    var dropping by rememberSaveable { mutableStateOf(false) }
    val drop = remember { Animatable(0f) }
    LaunchedEffect(saved) {
        if (saved > previous) dropping = true
        previous = saved
        if (dropping) {
            drop.snapTo(0f)
            drop.animateTo(1f, tween(1300, easing = LinearEasing))
            dropping = false
        }
    }
    val path = remember { Path() }

    drawBehind {
        // A small pool stays visible at 0%; a full goal nearly reaches the top.
        val surface = size.height * (1f - (0.10f + 0.82f * level.value))
        fun wave(shift: Float, height: Float, alpha: Float) {
            path.reset()
            path.moveTo(0f, size.height)
            val steps = 40
            for (i in 0..steps) {
                val x = size.width * i / steps
                path.lineTo(x, surface + height * sin(TURN * 1.3f * i / steps + phase.value + shift))
            }
            path.lineTo(size.width, size.height)
            path.close()
            drawPath(path, color.copy(alpha = alpha))
        }
        wave(TURN / 2, 7.dp.toPx(), 0.10f)
        wave(0f, 5.dp.toPx(), 0.14f)

        if (dropping) repeat(COINS) { i ->
            // Each coin starts a little after the one before it and fades as it lands.
            val t = ((drop.value - i * 0.08f) / 0.55f)
            if (t > 0f && t < 1f) {
                val centre = Offset(size.width * (0.14f + 0.72f * ((i * 3) % COINS) / (COINS - 1)), surface * t * t)
                val fade = if (t > 0.8f) (1f - t) * 5f else 1f
                drawCircle(COIN, 6.dp.toPx(), centre, alpha = fade)
                drawCircle(COIN_RIM, 3.dp.toPx(), centre, alpha = fade)
            }
        }
    }
}

/** The goal's emoji, gently bobbing with the water. */
@Composable
fun FloatingEmoji(emoji: String) {
    val bob = rememberInfiniteTransition(label = "bob").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y")
    Text(emoji, Modifier.graphicsLayer {
        translationY = bob.value * 3.dp.toPx()
        rotationZ = bob.value * 5f
    }, fontSize = 28.sp)
}
