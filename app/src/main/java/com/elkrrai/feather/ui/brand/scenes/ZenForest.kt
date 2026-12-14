package com.elkrrai.feather.ui.brand.scenes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/*
 * The fifth stage of the Zen journey, the forest: a far treeline, then a deep stretch of trees and a glade. A squirrel runs
 * up an oak, birds take off from the treetops, a squirrel hops down off a fallen log, a stag looks up at the owl, and dark
 * trees pass close by in front. At night fireflies drift among the trunks. Times are in seconds since the second stage
 * began, as for the meadow (see [drawLand]), and as there everything comes in over the right edge and leaves over the left.
 */

/** When the forest comes in over the right edge, and by when it has all gone by. */
private const val FOREST_ENTERS = 36f
private const val FOREST_GONE = 85f

/** Units for one pixel of the forest's drawings and of the far treeline's. */
private const val FOREST_UNITS = 0.33f
private const val TREELINE_UNITS = 0.30f

/** How far under the horizon the forest and the treeline stand. */
private const val FOREST_FOOT = 66f
private const val TREELINE_FOOT = 14f

/** How much of the forest the glade's drawing lies over, and how fast the far treeline goes by. */
private const val GLADE_OVERLAP = 21f
private const val TREELINE_PACE = 24f

private const val STAG_UNITS = 0.165f / 0.9f
private val StagFeet = Offset(109f, 301.5f)

/** Units for one pixel of the squirrel drawn one unit to one, and where its feet are. */
private const val SQUIRREL_UNITS = 2f
private val SquirrelFeet = Offset(80f, 123.5f)

/** The treetops the birds sit on, in the forest drawing's pixels. */
private val PERCHES_IN_FOREST = listOf(
    Offset(268f, 133f), Offset(485f, 122f), Offset(830f, 112f), Offset(1010f, 134f), Offset(1140f, 126f),
)

/** A dark tree close by: which drawing, when it comes in, its size, how low it stands, and whether it is turned round. */
private class Near(val kind: Int, val enters: Float, val units: Float, val down: Float, val turned: Boolean = false)

private val NEAR_TREES = listOf(
    Near(2, 39.5f, 0.17f, 128f),
    Near(0, 47.5f, 0.15f, 134f, turned = true),
    Near(1, 56.5f, 0.18f, 128f),
)

/** What the near trees are darkened to, by day and under the night's own shade. */
private val NearShade = ColorFilter.tint(Color(0xFF8C8C8C), BlendMode.Modulate)
private val NearNightShade = ColorFilter.tint(Color(0xFF2F3E4F), BlendMode.Modulate)

private const val FIREFLIES = 48
private val Glow = Color(0xFFE8FF8A)

/**
 * Adds the forest [u] seconds after the second stage began to [things], each with how deep it is. [edge] is the right edge
 * of the screen in the 200 unit board's terms and [speed] the land's; [night] also lets out the fireflies.
 */
internal fun DrawScope.addForest(
    things: MutableList<Pair<Float, () -> Unit>>,
    art: JourneyArt,
    time: Float,
    u: Float,
    size: Float,
    edge: Float,
    speed: Float,
    horizon: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
    night: Boolean,
) {
    // how much sooner or later than timed the forest comes in on this screen, and with it all that happens in it
    val late = LAND_ENTERS + 36f * (FOREST_ENTERS - LAND_ENTERS) / speed - FOREST_ENTERS
    val now = u - late
    val since = now - FOREST_ENTERS
    if (since < 0f || now > FOREST_GONE) return

    val leftEdge = 200f - edge
    val wide = art.forest.width * FOREST_UNITS
    val left = edge - speed * since
    val glade = left + wide - GLADE_OVERLAP

    fun band(drawing: ImageBitmap, x: Float, foot: Float, units: Float) {
        if (x < edge && x + drawing.width * units > leftEdge) {
            val place = at(x, foot)
            picture(drawing, place.x, place.y - drawing.height * units * size, units * size, shade)
        }
    }

    fun stand(drawing: ImageBitmap, feet: Offset, x: Float, down: Float, units: Float) {
        if (x > edge + 30f || x < leftEdge - 30f) return
        val place = at(x, down)
        picture(drawing, place.x - feet.x * units * size, place.y - feet.y * units * size, units * size, shade)
    }

    fun squirrel(frame: Int, x: Float, down: Float, units: Float) =
        stand(art.squirrel[frame], SquirrelFeet, x, down, units * SQUIRREL_UNITS)

    // nibbling: the first two drawings by turns
    val nibble = if ((now * 4f).toInt() % 2 == 1) 0 else 1

    things += 8f to { band(art.treeline, edge - TREELINE_PACE * since, TREELINE_FOOT, TREELINE_UNITS) }
    things += 65.9f to {
        band(art.forest, left, FOREST_FOOT, FOREST_UNITS)
        band(art.clearing, glade, FOREST_FOOT, FOREST_UNITS)
    }

    // sits at the foot of the first oak, runs up its trunk and sits in the fork
    things += 70f to {
        val x = left + 262f * FOREST_UNITS
        when {
            now < 41.6f -> squirrel(nibble, x, 54f, 0.06f)
            now < 43.4f -> {
                val k = (now - 41.6f) / 1.8f
                val foot = at(x + 4f * k, 54f - 48f * k)
                rotate(degrees = -80f, pivot = foot) {
                    squirrel(4 + ((now - 41.6f) / 0.11f).toInt() % 4, x + 4f * k, 54f - 48f * k, 0.06f)
                }
            }
            else -> squirrel(2, x + 4f, 7f, 0.06f)
        }
    }

    // eats on the fallen log, looks up, and hops down into the glade
    things += 70.1f to {
        val x = glade + 520f * FOREST_UNITS
        when {
            now < 56.4f -> squirrel(nibble, x, 39f, 0.07f)
            now < 57.6f -> squirrel(2, x, 39f, 0.07f)
            now < 58.8f -> {
                val k = (now - 57.6f) / 1.2f
                val frame = 4 + ((now - 57.6f) / 0.12f).toInt() % 4
                squirrel(frame, x + 34f * k, 39f + 34f * k - 16f * sin(PI.toFloat() * k), 0.07f)
            }
            else -> squirrel(nibble, x + 34f, 73f, 0.07f)
        }
    }

    // the stag grazes, raises its head, looks up at the owl, then walks on and is left behind
    things += 70.2f to {
        val looks = 56.2f
        val walks = 58.8f
        val x = glade + 800f * FOREST_UNITS + 22f * (now - walks).coerceAtLeast(0f)
        val frame = when {
            now < looks -> 0
            now < looks + 0.3f -> 1
            now < looks + 0.9f -> 2
            now < walks -> 3
            else -> 4 + ((now - walks) / 0.22f).toInt() % 4
        }
        stand(art.stag[frame], StagFeet, x, 62f, STAG_UNITS)
    }

    // perched on the treetops, then off, falling behind
    things += 70.3f to {
        PERCHES_IN_FOREST.forEachIndexed { k, perch ->
            val rises = 43f + 0.25f * k
            val down = FOREST_FOOT - (641f - perch.y) * FOREST_UNITS + 1f
            if (now < rises) {
                val x = left + perch.x * FOREST_UNITS
                val frame = if ((now * 3f + k).toInt() % 3 != 0) 0 else 2
                stand(art.sparrow[frame], SparrowPlace, x, down, 0.12f)
            } else {
                val gone = now - rises
                val start = edge - speed * (rises - FOREST_ENTERS) + perch.x * FOREST_UNITS
                val climbing = min(gone, 2.5f)
                val frame = 4 + (gone / 0.09f + k).toInt() % 4
                stand(art.sparrow[frame], SparrowPlace, start - (22f - 2f * k) * gone, down - 12f * climbing + 1.6f * climbing * climbing, 0.12f)
            }
        }
    }

    // a squirrel running through the grass, slower than the ground goes by
    things += 110f to {
        squirrel(4 + (now / 0.12f).toInt() % 4, edge + 25f - 17f * (now - 44f), 92f, 0.08f)
    }

    // dark trees close by, passing quicker than the forest behind them
    things += 130f to {
        NEAR_TREES.forEach { tree ->
            val x = edge + 420f * tree.units - 52f * (now - tree.enters)
            if (x > leftEdge - 420f * tree.units && x < edge + 420f * tree.units) {
                val foot = at(x, tree.down)
                val units = tree.units / 0.8f * size
                val feet = TreeFeet[tree.kind]
                scale(scaleX = if (tree.turned) -1f else 1f, scaleY = 1f, pivot = foot) {
                    picture(art.trees[tree.kind], foot.x - feet.x * units, foot.y - feet.y * units, units, if (night) NearNightShade else NearShade)
                }
            }
        }
    }

    // fireflies among the trunks: each has its place in the forest and goes by with it, wandering, its light never quite out
    if (night) things += 120f to {
        val random = Random(11)
        val span = wide * 2f - GLADE_OVERLAP - 40f
        repeat(FIREFLIES) { fly ->
            val place = 20f + random.nextFloat() * span
            val deep = -40f + random.nextFloat() * 120f
            val spare = random.nextFloat() * 2f * PI.toFloat()
            val x = left + place + 4f * sin(time * 0.7f + spare)
            if (x > leftEdge - 4f && x < edge + 4f) {
                val center = at(x, deep + 3f * cos(time * 0.9f + spare * 1.7f))
                val glow = 0.72f + 0.28f * sin(time * (1.6f + fly % 3 * 0.4f) + spare)
                drawCircle(Glow.copy(alpha = 0.22f * glow), 2.4f * size, center)
                drawCircle(Glow.copy(alpha = 0.95f * glow), 0.65f * size, center)
            }
        }
    }
}
