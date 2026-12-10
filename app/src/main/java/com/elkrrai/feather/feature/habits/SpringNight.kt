package com.elkrrai.feather.feature.habits

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.domain.habit.TREE_HEIGHT_ROOM
import com.elkrrai.feather.domain.habit.TreeLook
import com.elkrrai.feather.domain.habit.TreeShape
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val TAU = (2 * PI).toFloat()

/** One round of the blossoms' breathing and the moths' wandering. */
private const val NIGHT_MILLIS = 28_000

/** At most this many blossoms light up, spread over the crown. */
private const val GLOWING_BLOSSOMS = 18

private val BlossomHeart = Color(0xFFFFE3EC)
private val BlossomGlowInner = Color(0xBFFFD3E0)
private val BlossomGlowOuter = Color(0x47E8A0B5)
private val MothWing = Color(0xE6DDE3EA)
private val MothBody = Color(0xFF9A94A8)

/** The round of a spring night, 0 to 1 again and again; it stands still when [moves] is false. */
@Composable
private fun rememberRound(moves: Boolean): State<Float> = if (moves) {
    rememberInfiniteTransition(label = "springNight").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(NIGHT_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "springNightRound",
    )
} else {
    remember { mutableFloatStateOf(0.1f) }
}

/**
 * The blossoms of a spring night that give a soft light, drawn over the tree: some of the tree's own leaves, at the places the tree
 * draws them. Not on a light page. [grown] holds them back until the tree has finished growing; with [moving] false they do not
 * breathe.
 */
@Composable
internal fun BlossomGlow(
    enabled: Boolean,
    lightPage: Boolean,
    moving: Boolean,
    shape: TreeShape,
    stage: Int,
    thin: Boolean,
    grown: () -> Float,
    modifier: Modifier = Modifier,
) {
    if (!enabled || lightPage) return
    if (!rememberNight()) return
    val moves = rememberBirdMotionAllowed() && moving
    val round = rememberRound(moves)
    Spacer(
        modifier.graphicsLayer().drawWithCache {
            // where the blossoms are does not change while the page is open: only their light does
            val look = TreeLook(stage.toFloat())
            val scale = min(size.height * 0.90f / TREE_HEIGHT_ROOM, size.width * 0.47f / shape.halfWidth) * look.size
            val branches = look.place(shape)
            val leafLength = scale * look.leafSize * (if (thin) 1.3f else 1f)
            val leaves = shape.spots.mapIndexedNotNull { index, spot ->
                if (thin && index % 2 == 1) return@mapIndexedNotNull null
                val branch = branches[spot.branch]
                val reach = look.branchGrowth(branch.depth)
                if (look.leafGrowth(spot, reach) < 0.9f) return@mapIndexedNotNull null
                val length = leafLength * spot.size
                val along = spot.along * reach
                Offset(
                    size.width / 2f + branch.x(along) * scale + sin(spot.angle) * length * 0.7f,
                    size.height * 0.97f - branch.y(along) * scale - cos(spot.angle) * length * 0.7f,
                )
            }
            val step = maxOf(1, leaves.size / GLOWING_BLOSSOMS)
            val blossoms = leaves.filterIndexed { index, _ -> index % step == 0 }.take(GLOWING_BLOSSOMS)
            val core = maxOf(leafLength * 0.42f, 2.dp.toPx())
            val halo = core * 3.4f
            val lights = blossoms.map { at ->
                Brush.radialGradient(
                    0f to BlossomGlowInner,
                    0.4f to BlossomGlowOuter,
                    1f to BlossomGlowOuter.copy(alpha = 0f),
                    center = at,
                    radius = halo,
                )
            }
            onDrawBehind {
                if (grown() < 0.99f) return@onDrawBehind
                blossoms.forEachIndexed { index, at ->
                    val breath = if (moves) 0.65f + 0.35f * sin(TAU * (7f * round.value + index * 0.37f)) else 0.65f
                    drawCircle(lights[index], halo, at, alpha = breath)
                    drawCircle(BlossomHeart, core, at)
                }
            }
        },
    )
}

/** Three pale moths wandering about the tree on a spring night. Not on a light page, and not there when nothing moves. */
@Composable
internal fun Moths(enabled: Boolean, lightPage: Boolean, modifier: Modifier = Modifier) {
    if (!enabled || lightPage) return
    if (!rememberNight()) return
    if (!rememberBirdMotionAllowed()) return
    val round = rememberRound(true)
    Canvas(modifier.graphicsLayer()) {
        val p = round.value
        for ((index, home) in MothHomes.withIndex()) {
            val phase = index * 0.31f
            val at = Offset(
                (home.x + 0.07f * sin(TAU * (3f * p + phase))) * size.width,
                (home.y + 0.04f * sin(TAU * (5f * p + phase * 2f))) * size.height,
            )
            drawMoth(at, flap = abs(sin(PI.toFloat() * (62f * p + phase))), lean = 14f * sin(TAU * (4f * p + phase)))
        }
    }
}

/** Where each moth wanders, as parts of the picture. */
private val MothHomes = listOf(Offset(0.23f, 0.55f), Offset(0.76f, 0.59f), Offset(0.66f, 0.47f))

private fun DrawScope.drawMoth(at: Offset, flap: Float, lean: Float) {
    val u = size.width / 200f
    val reach = (2.2f + 3.6f * flap) * u
    rotate(lean, at) {
        for (side in listOf(-1f, 1f)) {
            val left = if (side < 0f) at.x - reach else at.x
            drawOval(MothWing, Offset(left, at.y - 3.6f * u), Size(reach, 4.6f * u))
            drawOval(MothWing, Offset(if (side < 0f) at.x - reach * 0.7f else at.x, at.y - 0.2f * u), Size(reach * 0.7f, 3f * u))
        }
        drawOval(MothBody, Offset(at.x - 0.6f * u, at.y - 3f * u), Size(1.2f * u, 6f * u))
    }
}
