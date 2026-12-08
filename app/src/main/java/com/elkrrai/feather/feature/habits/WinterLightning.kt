package com.elkrrai.feather.feature.habits

import android.content.pm.ApplicationInfo
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.random.Random

/** How long the sky stays quiet between two strikes while the page is open: one to three minutes, so it is a rare sight. */
private const val QUIET_MIN_MILLIS = 60_000L
private const val QUIET_MAX_MILLIS = 180_000L

/** A debug build does not make anyone wait: a strike every four to eight seconds, to look at it. */
private const val DEBUG_QUIET_MIN_MILLIS = 4_000L
private const val DEBUG_QUIET_MAX_MILLIS = 8_000L

/** The bolt keeps to the outer sixth of the picture on either side and to the upper third, so it never comes down on the tree. */
private const val BAND_WIDTH = 0.16f
private const val BAND_LEFT = 0.06f
private const val BAND_RIGHT = 0.78f
private const val BOLT_END_MIN = 0.24f
private const val BOLT_END_SPAN = 0.10f

private val BoltDark = Color(0xFFEAF2FF)
private val GlowDark = Color(0xFF9DB8F0)
private val BoltLight = Color(0xFF5B6FA0)
private val WashDark = Color(0xFFA0B9E1)
private val WashLight = Color(0xFF8CA0D0)

/** A flash of lightning: how bright it is now (0 to 1) and which bolt it is. */
@Stable
internal class Lightning {
    val level = Animatable(0f)
    var seed by mutableIntStateOf(0)
}

/**
 * A rare, gentle flash in the winter sky: a bolt that flickers once more, dimmer, with the sky brightening a little. Never
 * more than two pulses, never a bright white screen. It does not happen with reduced motion, with bird animations off, on a
 * struggling phone, or outside [enabled] (winter).
 */
@Composable
internal fun rememberLightning(enabled: Boolean): Lightning {
    val lightning = remember { Lightning() }
    val moving = rememberBirdMotionAllowed()
    val context = LocalContext.current
    val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    LaunchedEffect(enabled, moving, debuggable) {
        if (!enabled || !moving) return@LaunchedEffect
        val random = Random(System.nanoTime())
        while (true) {
            delay(if (debuggable) random.nextLong(DEBUG_QUIET_MIN_MILLIS, DEBUG_QUIET_MAX_MILLIS) else random.nextLong(QUIET_MIN_MILLIS, QUIET_MAX_MILLIS))
            lightning.seed = random.nextInt()
            lightning.level.snapTo(0f)
            lightning.level.animateTo(1f, tween(32))
            lightning.level.animateTo(0f, tween(128))
            delay(100)
            lightning.level.animateTo(0.55f, tween(25))
            lightning.level.animateTo(0f, tween(95))
        }
    }
    return lightning
}

/** The sky behind the tree: a faint wash of light over the upper part of the page, and the bolt. */
@Composable
internal fun LightningSky(lightning: Lightning, lightPage: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.graphicsLayer()) {
        val level = lightning.level.value
        if (level < 0.02f) return@Canvas
        drawRect((if (lightPage) WashLight else WashDark).copy(alpha = 0.10f * level), size = Size(size.width, size.height * 0.7f))
        drawBolt(lightning.seed, level, if (lightPage) BoltLight else BoltDark, if (lightPage) WashLight else GlowDark)
    }
}

/** The light that falls on the tree itself, over it: very faint. */
@Composable
internal fun LightningGlow(lightning: Lightning, lightPage: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.graphicsLayer()) {
        val level = lightning.level.value
        if (level < 0.02f) return@Canvas
        drawRect((if (lightPage) WashLight else Color(0xFFC8DCFF)).copy(alpha = 0.07f * level))
    }
}

/** The points of a sharp zig-zag from ([startX], [startY]) down to [endY]: a jog to one side, then mostly to the other, never leaving [lo] to [hi]. */
private fun zigzag(random: Random, startX: Float, startY: Float, endY: Float, lo: Float, hi: Float, u: Float, v: Float, firstDirection: Float): List<Offset> {
    var x = startX
    var y = startY
    var direction = firstDirection
    val points = mutableListOf(Offset(x, y))
    while (y < endY) {
        val jog = direction * (6f + random.nextFloat() * 12f) * u
        var next = x + jog
        if (next < lo || next > hi) {
            direction = -direction
            next = (x - jog).coerceIn(lo, hi)
        }
        x = next
        y += (8f + random.nextFloat() * 10f) * v
        points += Offset(x, y)
        if (random.nextFloat() < 0.8f) direction = -direction
    }
    return points
}

/** A bolt's body: a ribbon down [points], [top] wide at the first and [tip] at the last, so it has two edges and ends in a point. */
private fun ribbon(points: List<Offset>, top: Float, tip: Float): Path {
    val last = points.size - 1
    fun half(i: Int) = (top + (tip - top) * i / last) / 2f
    return Path().apply {
        for (i in 0..last) {
            if (i == 0) moveTo(points[i].x - half(i), points[i].y) else lineTo(points[i].x - half(i), points[i].y)
        }
        for (i in last downTo 0) lineTo(points[i].x + half(i), points[i].y)
        close()
    }
}

/**
 * A bolt zig-zagging down from the top at one side, a ribbon narrowing to a point with a pale glow around it, and a few short
 * thin branches leaning away from the tree.
 */
private fun DrawScope.drawBolt(seed: Int, level: Float, core: Color, glow: Color) {
    val random = Random(seed)
    val u = size.width / 200f
    val v = size.height / 300f
    val left = random.nextBoolean()
    val lo = (if (left) BAND_LEFT else BAND_RIGHT) * size.width
    val hi = lo + BAND_WIDTH * size.width
    val away = if (left) -1f else 1f
    val endY = (BOLT_END_MIN + random.nextFloat() * BOLT_END_SPAN) * size.height
    val main = zigzag(random, lo + random.nextFloat() * (hi - lo), -4f * v, endY, lo, hi, u, v, if (random.nextBoolean()) -1f else 1f)
    val branches = mutableListOf<List<Offset>>()
    for (i in 3 until main.size - 1) {
        if (random.nextFloat() < 0.3f) {
            var bx = main[i].x
            var by = main[i].y
            val branch = mutableListOf(Offset(bx, by))
            repeat(3) { k ->
                bx += away * (5f + random.nextFloat() * 9f) * (if (k % 2 == 1) 0.5f else 1f) * u
                by += (7f + random.nextFloat() * 8f) * v
                branch += Offset(bx.coerceIn(0f, size.width), by)
            }
            branches += branch
        }
    }
    val alpha = min(1f, level * 1.1f)
    drawPath(ribbon(main, 9f * u, 2.4f * u), glow.copy(alpha = 0.28f * alpha))
    drawPath(ribbon(main, 4.4f * u, 0.5f * u), core.copy(alpha = alpha))
    for (branch in branches) drawPath(ribbon(branch, 2.8f * u, 0.3f * u), core.copy(alpha = alpha))
}
