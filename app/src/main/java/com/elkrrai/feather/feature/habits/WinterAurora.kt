package com.elkrrai.feather.feature.habits

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.elkrrai.feather.R
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/** How long the curtains take to sway one way and back. */
private const val DRIFT_MILLIS = 40_000

/** A flare: this long to brighten, held, then as long to fade. */
private const val FLARE_FADE_MILLIS = 8_000
private const val FLARE_HOLD_MILLIS = 14_000L

/** How strong the aurora is most of the time, and at the top of a flare. */
private const val AURORA_REST = 0.42f
private const val AURORA_FLARE = 0.85f

/**
 * The aurora of a winter night, behind the stars and the tree: a curtain of light that stays faint and flares up every few minutes, with a
 * fainter copy swaying the other way behind it. Not on a light page. With [moving] false, reduced motion or a struggling phone it holds
 * still and faint. The art is made by art/aurora/make.py.
 */
@Composable
internal fun Aurora(enabled: Boolean, lightPage: Boolean, moving: Boolean, modifier: Modifier = Modifier) {
    if (!enabled || lightPage) return
    if (!rememberNight()) return
    val art = ImageBitmap.imageResource(R.drawable.aurora)
    val moves = rememberBirdMotionAllowed() && moving
    val debuggable = rememberDebuggable()
    val drift: State<Float> = if (moves) {
        rememberInfiniteTransition(label = "aurora").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(DRIFT_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "auroraDrift",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    // 0 at rest, 1 at the top of a flare
    val flare = remember { Animatable(0f) }
    LaunchedEffect(moves, debuggable) {
        flare.snapTo(0f)
        if (!moves) return@LaunchedEffect
        val random = Random(System.nanoTime())
        while (true) {
            // a debug build does not make you wait minutes to see one
            delay(if (debuggable) random.nextLong(8_000L, 16_000L) else random.nextLong(180_000L, 360_000L))
            flare.animateTo(1f, tween(FLARE_FADE_MILLIS))
            delay(FLARE_HOLD_MILLIS)
            flare.animateTo(0f, tween(FLARE_FADE_MILLIS))
        }
    }
    Canvas(modifier.graphicsLayer()) {
        val strength = AURORA_REST + (AURORA_FLARE - AURORA_REST) * flare.value
        val sway = sin(2f * PI.toFloat() * drift.value)
        // wider than the screen, so its faded sides lie outside it
        val width = size.width * 1.39f
        val height = minOf(width * art.height / art.width, size.height * 0.5f)
        drawCurtain(art, size.width * (-0.30f - 0.08f * sway), 0f, width * 1.12f, height * 0.9f, strength * 0.45f)
        drawCurtain(art, size.width * (-0.195f + 0.04f * sway), size.height * 0.02f, width, height, strength)
    }
}

private fun DrawScope.drawCurtain(art: ImageBitmap, x: Float, y: Float, width: Float, height: Float, strength: Float) {
    drawImage(art, dstOffset = IntOffset(x.toInt(), y.toInt()), dstSize = IntSize(width.toInt(), height.toInt()), alpha = strength)
}
