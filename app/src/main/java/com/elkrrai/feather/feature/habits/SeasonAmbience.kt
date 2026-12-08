package com.elkrrai.feather.feature.habits

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import com.elkrrai.feather.ui.theme.Season
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** One thing drifting in the air: where it starts (0 to 1 across and down), how often it goes round, its own phase, which colour it is. */
private class Mote(val x: Float, val y: Float, val rounds: Int, val phase: Float, val spin: Float, val color: Int)

private const val TAU = (2.0 * PI).toFloat()

/** How long one round of each season's movement takes. Everything below is a whole number of rounds in it, so it joins up with no jump. */
private const val SPRING_MILLIS = 16_000
private const val SUMMER_MILLIS = 24_000
private const val AUTUMN_MILLIS = 14_000

private val PetalDark = Color(0xFFF4C0D1)
private val PetalLight = Color(0xFFE090A8)
private val WingAmber = Color(0xFFEF9F27)
private val BodyBrown = Color(0xFF412402)
private val SeedDark = Color(0xFFF3E7C9)
private val SeedLight = Color(0xFFA89F86)
private val FireflyDark = Color(0xFFF2D35E)
private val FireflyLight = Color(0xFFD9A000)
private val AutumnLeaves = listOf(Color(0xFFD9822B), Color(0xFFC5532A), Color(0xFFE5A532), Color(0xFFA8431F))

/**
 * What lives in the air of the habit tree page outside winter (winter has its snow): petals and now and then a butterfly in
 * spring, drifting seeds and fireflies in summer, falling leaves in autumn. Only a few at a time, in front of the tree, redrawn
 * as they move; with no motion (reduced motion, bird animations off, a struggling phone) they hang still, and the butterfly is not there.
 */
@Composable
internal fun SeasonAmbience(season: Season, seed: Int, lightPage: Boolean, modifier: Modifier = Modifier) {
    val moving = rememberBirdMotionAllowed()
    val period = when (season) {
        Season.Spring -> SPRING_MILLIS
        Season.Autumn -> AUTUMN_MILLIS
        Season.Other -> SUMMER_MILLIS
    }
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
        val count = when (season) {
            Season.Spring -> 9
            Season.Autumn -> 8
            Season.Other -> 14
        }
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
    Canvas(modifier.graphicsLayer()) {
        // a still picture shows them part of the way, not all bunched at the start
        val p = round?.value ?: 0.37f
        when (season) {
            Season.Spring -> drawSpring(motes, p, moving, if (lightPage) PetalLight else PetalDark)
            Season.Other -> drawSummer(motes, p, if (lightPage) SeedLight else SeedDark, if (lightPage) FireflyLight else FireflyDark)
            Season.Autumn -> drawAutumn(motes, p)
        }
    }
}

/** Petals drifting down and to the right, turning, and a butterfly crossing for a little over half of every round. */
private fun DrawScope.drawSpring(motes: List<Mote>, p: Float, moving: Boolean, petal: Color) {
    val u = size.width / 170f
    for (m in motes) {
        val fall = (m.y + p * m.rounds) % 1f
        val x = (m.x * 0.9f + 0.12f * fall) * size.width + sin(TAU * (p * 2f + m.phase)) * 8f * u
        val y = (fall * 1.1f - 0.05f) * size.height
        withTransform({
            translate(x, y)
            rotate(fall * 540f * m.spin, pivot = Offset.Zero)
        }) {
            drawOval(petal.copy(alpha = 0.95f), topLeft = Offset(-4f * u, -2.2f * u), size = Size(8f * u, 4.4f * u))
        }
    }
    if (!moving || p >= 0.62f) return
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

/** A few seeds blown slowly across, and fireflies that wander over the tree and glow in and out. */
private fun DrawScope.drawSummer(motes: List<Mote>, p: Float, seed: Color, firefly: Color) {
    val u = size.width / 170f
    for ((index, m) in motes.withIndex()) {
        if (index < 8) {
            val x = (((m.x + p * m.rounds) % 1f) * 1.1f - 0.05f) * size.width
            val y = (m.y * 0.75f + 0.1f + 0.03f * sin(TAU * (p * 3f + m.phase))) * size.height
            drawLine(seed.copy(alpha = 0.7f), Offset(x, y), Offset(x - 3f * u, y + 3f * u), strokeWidth = 0.6f * u)
            drawCircle(seed.copy(alpha = 0.85f), 1.6f * u, Offset(x, y))
        } else {
            val x = (0.18f + m.x * 0.64f + 0.07f * sin(TAU * (p * 2f + m.phase))) * size.width
            val y = (0.55f + m.y * 0.35f + 0.04f * cos(TAU * (p * 3f + m.phase))) * size.height
            val glow = 0.5f + 0.5f * sin(TAU * (p * 6f + m.phase * 3f))
            val strength = glow * glow
            drawCircle(firefly.copy(alpha = strength * 0.28f), 6f * u, Offset(x, y))
            drawCircle(firefly.copy(alpha = 0.25f + strength * 0.75f), 1.8f * u, Offset(x, y))
        }
    }
}

/** Where the leaves that have already come down lie, across the picture and a little either side of the ground line. */
private val LeavesOnTheGround = listOf(
    Triple(0.34f, 0.4f, 0), Triple(0.61f, -0.6f, 1), Triple(0.45f, 1.2f, 2), Triple(0.73f, 2.1f, 3),
)

/** Leaves of the tree's own colours coming down, turning as they go and fading at the ground, and four lying under the tree. */
private fun DrawScope.drawAutumn(motes: List<Mote>, p: Float) {
    val u = size.width / 170f
    LeavesOnTheGround.forEachIndexed { index, (across, angle, color) ->
        drawLeaf(across * size.width, size.height * 0.97f + (index - 1.5f) * 1.5f * u, 4.5f * u, angle * 57.3f, AutumnLeaves[color])
    }
    for (m in motes) {
        val fall = (m.y + p * m.rounds) % 1f
        val alpha = min(1f, fall / 0.06f) * min(1f, (1f - fall) / 0.08f)
        val x = (m.x * 0.85f + 0.075f) * size.width + sin(TAU * (p * 2f + m.phase)) * 14f * u
        val y = (-0.03f + fall * 0.9f) * size.height
        drawLeaf(x, y, 4.8f * u, fall * 540f * m.spin, AutumnLeaves[m.color].copy(alpha = alpha))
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
