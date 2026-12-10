package com.elkrrai.feather.feature.habits

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.elkrrai.feather.ui.brand.SideOwlFlight
import com.elkrrai.feather.ui.brand.flapAt
import com.elkrrai.feather.ui.brand.foldAt
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** How long the owl takes to cross the sky, and one beat of its wings. */
private const val PASS_MILLIS = 4_500
private const val BEAT_MILLIS = 455f

/** Where the middle of the owl's body is across its artboard, once it is turned to fly to the left. */
private const val BODY_ACROSS = 0.56f

/**
 * The owl of a spring night, which only flies past: now and then it crosses the upper sky from right to left. Every three to six
 * minutes while the page is open (a debug build shows it often). Not on a light page, and not there when nothing moves.
 */
@Composable
internal fun NightOwl(enabled: Boolean, lightPage: Boolean, modifier: Modifier = Modifier) {
    if (!enabled || lightPage) return
    if (!rememberNight()) return
    if (!rememberBirdMotionAllowed()) return
    val debuggable = rememberDebuggable()
    val pass = remember { Animatable(0f) }
    var flying by remember { mutableStateOf(false) }
    LaunchedEffect(debuggable) {
        val random = Random(System.nanoTime() + 3)
        while (true) {
            delay(if (debuggable) random.nextLong(8_000L, 16_000L) else random.nextLong(180_000L, 360_000L))
            pass.snapTo(0f)
            flying = true
            pass.animateTo(1f, tween(PASS_MILLIS, easing = LinearEasing))
            flying = false
        }
    }
    if (!flying) return
    // the art is placed from the left edge in both reading directions
    BoxWithConstraints(modifier.clipToBounds(), contentAlignment = AbsoluteAlignment.TopLeft) {
        val side = min(maxWidth * 0.30f, 130.dp)
        val phase = { (pass.value * PASS_MILLIS / BEAT_MILLIS) % 1f }
        Box(
            Modifier
                .size(side)
                .graphicsLayer {
                    val across = constraints.maxWidth.toFloat()
                    val down = constraints.maxHeight.toFloat()
                    // from just past the right edge to just past the left one, rising and falling a little
                    val x = across + size.width - pass.value * (across + 2f * size.width)
                    val y = down * (0.24f + 0.03f * sin(3f * PI.toFloat() * pass.value))
                    translationX = x - BODY_ACROSS * size.width
                    translationY = y - 0.5f * size.height
                    // the art faces right
                    scaleX = -1f
                },
        ) {
            SideOwlFlight(flap = { flapAt(phase()) }, fold = { foldAt(phase()) })
        }
    }
}
