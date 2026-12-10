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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import com.elkrrai.feather.ui.brand.smoothStep
import com.elkrrai.feather.ui.theme.Season
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** One thing drifting in the air: where it starts (0 to 1 across and down), how often it goes round, its own phase, which colour it is. */
private class Mote(val x: Float, val y: Float, val rounds: Int, val phase: Float, val spin: Float, val color: Int)

/** One leaf the wind sweeps across: its height, speed (pictures a second), how far outside the edge it starts, and how it bobs and turns. */
private class Sweep(val y: Float, val speed: Float, val start: Float, val bob: Float, val rotation: Float, val spin: Float, val color: Int)

private const val TAU = (2.0 * PI).toFloat()

/** How long one round of each season's movement takes. Everything below is a whole number of rounds in it, so it joins up with no jump. */
private const val SPRING_MILLIS = 16_000
private const val AUTUMN_MILLIS = 14_000

/** A gust of wind in autumn lasts this long, from the first push to the last leaf gone. */
private const val GUST_MILLIS = 4_600
private const val GUST_SECONDS = GUST_MILLIS / 1000f

private val PetalDark = Color(0xFFF4C0D1)
private val PetalLight = Color(0xFFE090A8)
private val WingAmber = Color(0xFFEF9F27)
private val BodyBrown = Color(0xFF412402)
private val AutumnLeaves = listOf(Color(0xFFD9822B), Color(0xFFC5532A), Color(0xFFE5A532), Color(0xFFA8431F))

/** A gust of wind: how far along it is (0 when there is none, up to 1) and which gust it is, which says the side it blows from. */
@Stable
internal class Wind {
    val gust = Animatable(0f)
    var seed by mutableIntStateOf(0)
}

/**
 * Now and then a gust in autumn, every 20 to 40 seconds while the page is open: it pushes the falling leaves sideways, sweeps
 * more across, and stirs the ones on the ground. It does not blow with reduced motion, bird animations off or a struggling phone.
 */
@Composable
internal fun rememberWind(enabled: Boolean): Wind {
    val wind = remember { Wind() }
    val moving = rememberBirdMotionAllowed()
    val debuggable = rememberDebuggable()
    LaunchedEffect(enabled, moving, debuggable) {
        if (!enabled || !moving) return@LaunchedEffect
        val random = Random(System.nanoTime())
        while (true) {
            delay(if (debuggable) random.nextLong(4_000L, 8_000L) else random.nextLong(20_000L, 40_000L))
            wind.seed = random.nextInt()
            wind.gust.snapTo(0f)
            wind.gust.animateTo(1f, tween(GUST_MILLIS, easing = LinearEasing))
            wind.gust.snapTo(0f)
        }
    }
    return wind
}

/**
 * What lives in the air of the habit tree page in spring (petals and now and then a butterfly) and autumn (falling leaves, and
 * the wind that blows them). Summer has its own sky, and winter its snow. Only a few at a time, in front of the tree, redrawn as
 * they move; with no motion (reduced motion, bird animations off, a struggling phone) they hang still, and the butterfly is not there.
 */
@Composable
internal fun SeasonAmbience(season: Season, seed: Int, lightPage: Boolean, modifier: Modifier = Modifier, wind: Wind? = null) {
    val moving = rememberBirdMotionAllowed()
    // butterflies are for the day; the night has moths
    val night = rememberNight()
    val period = if (season == Season.Autumn) AUTUMN_MILLIS else SPRING_MILLIS
    val round = if (moving) {
        rememberInfiniteTransition(label = "ambience").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(period, easing = LinearEasing), RepeatMode.Restart),
            label = "round",
        )
    } else {
        null
    }
    val motes = remember(seed, season) {
        val random = Random(seed + 11)
        val count = if (season == Season.Autumn) 8 else 9
        List(count) {
            Mote(
                x = random.nextFloat(),
                y = random.nextFloat(),
                rounds = if (random.nextFloat() < 0.35f) 2 else 1,
                phase = random.nextFloat(),
                spin = if (random.nextBoolean()) 1f else -1f,
                color = random.nextInt(AutumnLeaves.size),
            )
        }
    }
    // each gust has its own side and its own leaves
    val windSeed = wind?.seed ?: 0
    val direction = remember(windSeed) { if (Random(windSeed).nextBoolean()) 1f else -1f }
    val sweep = remember(windSeed) {
        val random = Random(windSeed + 5)
        List(10) {
            Sweep(
                y = 0.1f + random.nextFloat() * 0.7f,
                speed = 0.4f + random.nextFloat() * 0.35f,
                start = 0.05f + random.nextFloat() * 0.25f,
                bob = random.nextFloat(),
                rotation = random.nextFloat() * 6f,
                spin = (random.nextFloat() - 0.5f) * 8f,
                color = random.nextInt(AutumnLeaves.size),
            )
        }
    }
    Canvas(modifier.graphicsLayer()) {
        // a still picture shows them part of the way, not all bunched at the start
        val p = round?.value ?: 0.37f
        when (season) {
            Season.Spring -> drawSpring(motes, p, moving && !night, if (lightPage) PetalLight else PetalDark)
            Season.Autumn -> drawAutumn(motes, p, wind?.gust?.value ?: 0f, direction, sweep)
            Season.Other -> Unit
        }
    }
}

/** Petals drifting down and to the right, turning, and by day a butterfly crossing for a little over half of every round. */
private fun DrawScope.drawSpring(motes: List<Mote>, p: Float, butterfly: Boolean, petal: Color) {
    val u = size.width / 170f
    for (m in motes) {
        val fall = (m.y + p * m.rounds) % 1f
        val x = (m.x * 0.9f + 0.12f * fall) * size.width + sin(TAU * (p * 2f + m.phase)) * 8f * u
        val y = (fall * 1.1f - 0.05f) * size.height
        withTransform({
            translate(x, y)
            rotate(fall * 540f * m.spin, pivot = Offset.Zero)
        }) {
            drawOval(petal.copy(alpha = 0.95f), topLeft = Offset(-2.8f * u, -1.55f * u), size = Size(5.6f * u, 3.1f * u))
        }
    }
    if (!butterfly || p >= 0.62f) return
    val v = p / 0.62f
    val bx = (-0.07f + v * 1.14f) * size.width
    val by = (0.355f + 0.06f * sin(9f * v) + 0.037f * sin(3f * v)) * size.height
    val flap = abs(sin(TAU * 35f * p))
    val reach = (3.2f * flap + 0.4f) * u
    val spread = (2.2f * flap + 1f) * u
    drawOval(WingAmber, topLeft = Offset(bx - spread - reach, by - u - 4f * u), size = Size(reach * 2f, 8f * u))
    drawOval(WingAmber, topLeft = Offset(bx + spread - reach, by - u - 4f * u), size = Size(reach * 2f, 8f * u))
    drawRect(BodyBrown, topLeft = Offset(bx - 0.6f * u, by - 4f * u), size = Size(1.2f * u, 8f * u))
}

/** Where the leaves that have already come down lie, across the picture and a little either side of the ground line. */
private val LeavesOnTheGround = listOf(
    Triple(0.34f, 0.4f, 0), Triple(0.61f, -0.6f, 1), Triple(0.45f, 1.2f, 2), Triple(0.73f, 2.1f, 3),
)

/**
 * Leaves of the tree's own colours coming down, turning as they go and fading at the ground, and four lying under the tree.
 * In a [gust] (0 when there is none, up to 1) from [direction] (1 from the left, -1 from the right) the falling leaves are
 * pushed sideways and ease back, the [sweep] leaves cross the picture, and the ones on the ground tumble a little.
 */
private fun DrawScope.drawAutumn(motes: List<Mote>, p: Float, gust: Float, direction: Float, sweep: List<Sweep>) {
    val u = size.width / 170f
    // how hard the wind pushes now: it rises quickly, holds, and lets go slowly
    val push = smoothStep(0f, 0.3f, gust) * (1f - smoothStep(0.55f, 1f, gust))
    LeavesOnTheGround.forEachIndexed { index, (across, angle, color) ->
        val stir = sin(TAU * (20f * p + across))
        drawLeaf(
            across * size.width + direction * 3f * u * push * stir,
            size.height * 0.97f + (index - 1.5f) * 1.5f * u - 2f * u * push * abs(sin(TAU * (16f * p + across))),
            3.2f * u,
            angle * 57.3f + push * 52f * sin(TAU * (17f * p + across)),
            AutumnLeaves[color],
        )
    }
    for (m in motes) {
        val fall = (m.y + p * m.rounds) % 1f
        val alpha = min(1f, fall / 0.06f) * min(1f, (1f - fall) / 0.08f)
        val x = (m.x * 0.85f + 0.075f) * size.width + sin(TAU * (p * 2f + m.phase)) * 14f * u + direction * 0.3f * size.width * push
        val y = (-0.03f + fall * 0.9f) * size.height
        drawLeaf(x, y, 3.4f * u, fall * 540f * m.spin + direction * push * 200f, AutumnLeaves[m.color].copy(alpha = alpha))
    }
    if (gust <= 0f) return
    val seconds = gust * GUST_SECONDS
    val fade = min(1f, (1f - gust) / 0.15f)
    for (s in sweep) {
        val across = if (direction > 0f) -s.start + s.speed * seconds else 1f + s.start - s.speed * seconds
        val y = (s.y + 0.02f * seconds + 0.045f * sin(TAU * (s.bob + 0.5f * seconds))) * size.height
        drawLeaf(across * size.width, y, 3.4f * u, (s.rotation + s.spin * seconds) * 57.3f, AutumnLeaves[s.color].copy(alpha = fade))
    }
}

/** One leaf of [length] centered on ([x], [y]), turned [degrees]. */
private fun DrawScope.drawLeaf(x: Float, y: Float, length: Float, degrees: Float, color: Color) {
    withTransform({
        translate(x, y)
        rotate(degrees, pivot = Offset.Zero)
        scale(length, length, pivot = Offset.Zero)
        translate(0f, 0.5f)
    }) {
        drawPath(LeafPath, color)
    }
}
