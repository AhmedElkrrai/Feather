package com.elkrrai.feather.feature.habits

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import com.elkrrai.feather.ui.theme.DebugSeason

/** How long a cloud takes to cross past the moon. */
private const val CLOUD_MILLIS = 22_000

/** How many shapes the moon has: a crescent, a half, three quarters and full. */
private const val MOON_PHASES = 4

/** How many faint outlines make the glow, and the color of one. */
private const val GLOW_RINGS = 8
private val MoonGlow = Color(0x08E9DFC4)
private val MoonFace = Color(0xFFE4DCC4)
private val MoonCrater = Color(0xFFCFC6AD)
private val CloudHeart = Color(0xC73D4358)
private val CloudEdge = Color(0x8C3D4358)

/**
 * The shape of the moon after [weeksMet] met weeks, 0 (a crescent) to 3 (full): each met week fills it a step, the fourth gives a full
 * moon, and the next starts again. Before the first met week it is a crescent too.
 */
internal fun moonPhase(weeksMet: Int): Int = if (weeksMet <= 0) 0 else (weeksMet - 1) % MOON_PHASES

/**
 * The moon of an autumn night, high in the middle of the sky and behind the tree, with thin clouds drifting past it. Only its lit part is
 * drawn, with a soft glow. Not on a light page. With [moving] false the clouds hold still.
 */
@Composable
internal fun AutumnMoon(enabled: Boolean, lightPage: Boolean, weeksMet: Int, moving: Boolean, modifier: Modifier = Modifier) {
    if (!enabled || lightPage) return
    if (!rememberNight()) return
    val moves = rememberBirdMotionAllowed() && moving
    val drift: State<Float> = if (moves) {
        rememberInfiniteTransition(label = "clouds").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(CLOUD_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "cloudDrift",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    // a debug build can pick the week in Settings
    val picked by DebugSeason.moonWeek.collectAsState()
    val phase = picked?.let { it - 1 } ?: moonPhase(weeksMet)
    Canvas(modifier.graphicsLayer()) {
        val radius = minOf(size.width * 0.19f, size.height * 0.12f, 76.dp.toPx())
        val at = Offset(size.width / 2f, size.height * 0.22f)
        drawMoon(phase, at, radius)
        // cloud sizes are in units of the moon, which is 40 of them across half
        val unit = radius / 40f
        for (cloud in Clouds) {
            val x = if (moves) ((drift.value + cloud.start) % 1f) * 460f - 230f else cloud.rest
            drawCloud(at + Offset(x * unit, cloud.y * unit), cloud.length * unit, cloud.thickness * unit)
        }
    }
}

/** The lit part of the moon in [phase], with the craters that fall on it. The crescent is lit from the left, the rest from the right. */
private fun DrawScope.drawMoon(phase: Int, at: Offset, radius: Float) {
    val disc = Rect(at, radius)
    // the edge between light and dark is half of a narrower oval
    val edge = Rect(at.x - radius * 0.55f, disc.top, at.x + radius * 0.55f, disc.bottom)
    val lit = Path().apply {
        when (phase) {
            0 -> {
                arcTo(disc, -90f, -180f, forceMoveTo = true)
                arcTo(edge, 90f, 180f, forceMoveTo = false)
            }
            1 -> arcTo(disc, -90f, 180f, forceMoveTo = true)
            2 -> {
                arcTo(disc, -90f, 180f, forceMoveTo = true)
                arcTo(edge, 90f, 180f, forceMoveTo = false)
            }
            else -> addOval(disc)
        }
        close()
    }
    // the glow follows the lit shape: ever wider, faint outlines under it, so no dark disc shows around a crescent
    for (ring in GLOW_RINGS downTo 1) {
        drawPath(lit, MoonGlow, style = Stroke(width = radius * 0.11f * ring, join = StrokeJoin.Round))
    }
    drawPath(lit, MoonFace)
    val side = if (phase == 0) -1f else 1f
    clipPath(lit) {
        for ((dx, dy, size) in Craters) {
            drawCircle(MoonCrater, radius * size, at + Offset(dx * side * radius, dy * radius))
        }
    }
}

/** Where each crater sits from the middle of the moon, and how big it is, in radii. */
private val Craters = listOf(
    Triple(-0.375f, -0.275f, 0.21f),
    Triple(0.375f, 0.2f, 0.25f),
    Triple(-0.175f, 0.5f, 0.125f),
    Triple(0.425f, -0.45f, 0.1f),
)

/** A thin cloud: how far below the moon's middle, half its length and thickness, where in its round it starts, and where it rests. */
private class Cloud(val y: Float, val length: Float, val thickness: Float, val start: Float, val rest: Float)

private val Clouds = listOf(
    Cloud(y = -14f, length = 70f, thickness = 7f, start = 0.41f, rest = 0f),
    Cloud(y = 20f, length = 56f, thickness = 6f, start = 0.77f, rest = -32f),
    Cloud(y = -34f, length = 44f, thickness = 4f, start = 0.14f, rest = 24f),
)

/** One cloud: a long soft puff with a shorter one at each side of it. */
private fun DrawScope.drawCloud(at: Offset, length: Float, thickness: Float) {
    drawPuff(at, length, thickness)
    drawPuff(at + Offset(-length * 0.37f, thickness * 0.6f), length * 0.6f, thickness * 0.9f)
    drawPuff(at + Offset(length * 0.4f, -thickness * 0.45f), length * 0.45f, thickness * 0.8f)
}

private fun DrawScope.drawPuff(at: Offset, length: Float, thickness: Float) {
    // a little larger than it reads, as its edge fades away
    val radius = length * 1.1f
    scale(1f, thickness * 1.5f / radius, pivot = at) {
        drawCircle(
            Brush.radialGradient(0f to CloudHeart, 0.6f to CloudEdge, 1f to CloudEdge.copy(alpha = 0f), center = at, radius = radius),
            radius,
            at,
        )
    }
}
