package com.elkrrai.feather.feature.habits

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import com.elkrrai.feather.ui.theme.DebugSeason
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.random.Random

/** How long the sky stays quiet between two strikes while the page is open: one to three minutes, so it is a rare sight. */
private const val QUIET_MIN_MILLIS = 60_000L
private const val QUIET_MAX_MILLIS = 180_000L

/** A debug build that has picked a month to look at does not make the person wait. */
private const val DEBUG_QUIET_MIN_MILLIS = 6_000L
private const val DEBUG_QUIET_MAX_MILLIS = 12_000L

/** The bolt keeps to the outer sixth of the picture on either side and to the upper third, so it never comes down on the tree. */
private const val BAND_WIDTH = 0.16f
private const val BAND_LEFT = 0.06f
private const val BAND_RIGHT = 0.78f
private const val BOLT_END_MIN = 0.24f
private const val BOLT_END_SPAN = 0.10f

private val BoltDark = Color(0xFFE8F0FF)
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
    val looking = DebugSeason.month.collectAsState().value != null
    LaunchedEffect(enabled, moving, looking) {
        if (!enabled || !moving) return@LaunchedEffect
        val random = Random(System.nanoTime())
        while (true) {
            delay(if (looking) random.nextLong(DEBUG_QUIET_MIN_MILLIS, DEBUG_QUIET_MAX_MILLIS) else random.nextLong(QUIET_MIN_MILLIS, QUIET_MAX_MILLIS))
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
        drawBolt(lightning.seed, level, if (lightPage) BoltLight else BoltDark)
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

/** A thin bolt zig-zagging down from the top at one side, with a few short branches leaning away from the tree. */
private fun DrawScope.drawBolt(seed: Int, level: Float, color: Color) {
    val random = Random(seed)
    val u = size.width / 200f
    val v = size.height / 300f
    val left = random.nextBoolean()
    val lo = (if (left) BAND_LEFT else BAND_RIGHT) * size.width
    val hi = lo + BAND_WIDTH * size.width
    val away = if (left) -1f else 1f
    val endY = (BOLT_END_MIN + random.nextFloat() * BOLT_END_SPAN) * size.height
    var x = lo + random.nextFloat() * (hi - lo)
    var y = -4f * v
    val main = mutableListOf(Offset(x, y))
    val branches = mutableListOf<List<Offset>>()
    while (y < endY) {
        x = (x + (random.nextFloat() - 0.5f) * 26f * u).coerceIn(lo, hi)
        y += (10f + random.nextFloat() * 12f) * v
        main += Offset(x, y)
        if (random.nextFloat() < 0.28f && y > 40f * v) {
            var bx = x
            var by = y
            val branch = mutableListOf(Offset(bx, by))
            repeat(3) {
                bx += away * (6f + random.nextFloat() * 10f) * u
                by += (8f + random.nextFloat() * 8f) * v
                branch += Offset(bx.coerceIn(0f, size.width), by)
            }
            branches += branch
        }
    }
    val alpha = min(1f, level * 1.1f)
    for (k in 1 until main.size) drawLine(color.copy(alpha = alpha), main[k - 1], main[k], strokeWidth = 2f * u, cap = StrokeCap.Round)
    for (branch in branches) {
        for (k in 1 until branch.size) drawLine(color.copy(alpha = alpha), branch[k - 1], branch[k], strokeWidth = 1f * u, cap = StrokeCap.Round)
    }
}
