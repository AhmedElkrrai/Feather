package com.elkrrai.feather.ui.brand.scenes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.elkrrai.feather.ui.brand.smoothStep
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/*
 * The third to seventh stages of the Zen journey, the meadow: a coast slides in over the sea, stretches of meadow follow it, rabbits
 * sit and hop there and sparrows take off from the grass, trees follow (see [drawWoods]), then a forest (see
 * [addForest]), then empty meadow again and a poor village (see [addVillage]), a lively one (see [addTown]) and a castle beyond
 * old ruins (see [addCastle]), and a far coast leaves it behind. Times are in seconds since
 * the second stage began, so that the coast can arrive while that stage ends. Places are on the 200 unit board, [across]
 * from its left and [down] under the horizon, as in the rest of the journey; nothing appears or vanishes in place,
 * everything comes in over the right edge and leaves over the left.
 */

/** When the coast shows at the right edge, and how long the land then takes to go by, whatever the screen's width. */
internal const val LAND_ENTERS = 9f
private const val LAND_SECONDS = 190.82f

/** When the open sea is all there is again, which ends the journey's round. */
internal const val LAND_GONE = LAND_ENTERS + LAND_SECONDS + HOME_LOST + HOME_TAIL + 0.1f

/** The meadow's drawings have the horizon this many pixels down, and this many below it. */
private const val LAND_HORIZON = 12f
private const val LAND_WIDE = 1152f
private const val LAND_DEPTH = 648f

/** How far each drawing lies over the end of the one before, in pixels; the far coast's sand ends this far across it. */
private const val LAND_OVERLAP = 110f
private const val COAST_ENDS = 0.865f

private const val LAND_UNITS = HORIZON_UP * SEA_UNITS / LAND_DEPTH
private const val LAND_STEP = (LAND_WIDE - LAND_OVERLAP) * LAND_UNITS

/** How fast the land goes by on a screen whose half is [halfWidth] units: the last coast is off its far edge in time. */
internal fun landSpeed(halfWidth: Float): Float =
    (2f * halfWidth + LAND_STEP * (LAND_ORDER.size - 1) + LAND_WIDE * LAND_UNITS * COAST_ENDS) / LAND_SECONDS

/** The land's time at which the far coast, the last stretch of it, has its left edge at [left] on the board. */
internal fun lastStretchAt(left: Float, halfWidth: Float): Float =
    LAND_ENTERS + (100f + halfWidth + LAND_STEP * (LAND_ORDER.size - 1) - left) / landSpeed(halfWidth)

/** Units for one pixel of the rabbit and sparrow drawings, and where in them the animal's place is. */
private const val RABBIT_UNITS = 0.157f
private val RabbitFeet = Offset(107.1f, 205.8f)
private const val SPARROW_UNITS = 0.14f
internal val SparrowPlace = Offset(91f, 118f)

/** How far the shallows reach out past the coast's picture, in the picture's pixels (see art/zen/shore_shallows.py). */
private const val SHORE_PAD = 400f

/** How long the shore's foam takes to go round: it holds, melts quickly into the other drawing, holds, and melts back (as the sea does). */
private const val SHORE_SECONDS = 4f

/** How much of the second foam drawing shows [time] seconds in: none, then all of it, held, with short melts between. */
private fun shoreMelt(time: Float): Float {
    val phase = (time / SHORE_SECONDS) % 1f
    return smoothStep(0.40f, 0.50f, phase) - smoothStep(0.90f, 1f, phase)
}

/** How long one hop takes. */
private const val HOP_SECONDS = 0.55f

/*
 * Animals keep to places in the meadow, so that none ever stands or hops on the stream: a place is how far past the right
 * edge it was when the coast came in, and it goes by with the ground from there. The stream lies from about 460 to 550.
 */

/** A sparrow in the flock: its place in the meadow, and how deep in it it feeds. */
private class Sparrow(val place: Float, val deep: Float)

private val FLOCK = listOf(Sparrow(383f, 72f), Sparrow(401f, 92f), Sparrow(415f, 60f), Sparrow(434f, 100f), Sparrow(450f, 80f))

/**
 * The meadow [u] seconds after the second stage began, the horizon [horizon] units down a board [boardWidth] wide, its
 * sizes scaled by [size].
 */
internal fun DrawScope.drawLand(
    art: JourneyArt,
    time: Float,
    u: Float,
    size: Float,
    boardWidth: Float,
    horizon: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
) {
    if (u < LAND_ENTERS) return
    // in the 200 unit board's terms: the right edge of the screen, however wide it is
    val halfWidth = boardWidth / (2f * size)
    val edge = 100f + halfWidth
    val units = LAND_UNITS
    val wide = LAND_WIDE * units
    val step = LAND_STEP
    // the last coast is off the far edge when the time is up, however much screen there is to cross
    val speed = landSpeed(halfWidth)
    // a picture is asked for only while it shows
    repeat(art.land.size) { index ->
        val left = edge - speed * (u - LAND_ENTERS) + index * step
        if (left < edge && left + wide > 100f - halfWidth - HOME_PAN) {
            val x = at(left, 0f).x
            val y = horizon - LAND_HORIZON * units * size
            val shore = when (LAND_ORDER[index]) { 0 -> 0; 6 -> 1; else -> -1 }
            // the sea's waves flatten out in calm shallows before they reach the sand, and do not stop dead at the foam
            // (the coast's band reaches to the left of its picture, the far coast's to the right)
            if (shore >= 0) picture(art.shore[2 + shore], if (shore == 0) x - SHORE_PAD * units * size else x, y, units * size, shade)
            picture(art.land[index], x, y, units * size, shade)
            // the foam moves: it slides forward over the wet sand and back, each held, melting quickly between (a slow fade shows two sets)
            if (shore >= 0) picture(art.shore[shore], x, y, units * size, shade, alpha = shoreMelt(time))
        }
    }
    drawRabbits(art.rabbit, u, size, edge, speed, at, shade)
    drawWoods(art, time, u, size, edge, speed, horizon, at, shade)
    drawSparrows(art.sparrow, u, size, edge, speed, at, shade)
}

private fun DrawScope.drawRabbits(
    drawings: List<ImageBitmap>,
    u: Float,
    size: Float,
    edge: Float,
    speed: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
) {
    // frames 0 to 3 are a hop; 4 sits, 5 sits up, 7 looks out at us
    fun rabbit(frame: Int, across: Float, down: Float) {
        if (across > edge + 30f || across < 100f - (edge - 100f) - 30f) return
        val units = RABBIT_UNITS * (0.7f + 0.5f * down.coerceAtLeast(0f) / 100f) * size
        val place = at(across, down)
        picture(drawings[frame], place.x - RabbitFeet.x * units, place.y - RabbitFeet.y * units, units, shade)
    }
    fun hop(since: Float, across: Float, down: Float) {
        val p = (since / HOP_SECONDS) % 1f
        val frame = if (p < 0.2f) 0 else if (p < 0.4f) 1 else if (p < 0.75f) 2 else 3
        val lift = 9f * sin(PI.toFloat() * ((p - 0.2f) / 0.75f).coerceIn(0f, 1f))
        rabbit(frame, across, down - lift)
    }
    fun ground(place: Float) = edge + place - speed * (u - LAND_ENTERS)
    // each hops a little way on, then settles and is left behind
    // a small one far off
    if (u >= 17f) {
        val across = ground(310f) + 22f * (min(u, 21f) - 17f)
        if (u < 21f) hop(u - 17f, across, 36f) else rabbit(4, across, 36f)
    }
    // one among the flowers sits up, looks at the owl and goes
    val a = ground(282f)
    when {
        u < 18.2f -> rabbit(4, a, 62f)
        u < 18.8f -> rabbit(5, a, 62f)
        u < 19.2f -> rabbit(7, a, 62f)
        u < 22.2f -> hop(u - 19.2f, a + 28f * (u - 19.2f), 62f)
        else -> rabbit(4, a + 28f * 3f, 62f)
    }
    // one in front bounds off ahead
    val c = ground(354f)
    when {
        u < 19.4f -> rabbit(4, c, 96f)
        u < 20.9f -> hop(u - 19.4f, c + 50f * (u - 19.4f), 96f)
        else -> rabbit(4, c + 50f * 1.5f, 96f)
    }
}

private fun DrawScope.drawSparrows(
    drawings: List<ImageBitmap>,
    u: Float,
    size: Float,
    edge: Float,
    speed: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
) {
    fun sparrow(frame: Int, across: Float, down: Float) {
        if (across > edge + 30f) return
        val units = SPARROW_UNITS * (0.7f + 0.5f * down.coerceAtLeast(0f) / 100f) * size
        val place = at(across, down)
        picture(drawings[frame], place.x - SparrowPlace.x * units, place.y - SparrowPlace.y * units, units, shade)
    }
    FLOCK.forEachIndexed { i, bird ->
        val rises = 22f + 0.18f * i
        fun ground(time: Float) = edge + bird.place - speed * (time - LAND_ENTERS)
        // feeding in the grass it goes by with the ground: frames 0 to 3, standing, pecking, head up, crouched
        if (u < rises) {
            val frame = if (u > rises - 0.25f) 3 else intArrayOf(0, 1, 1, 2, 0)[(u * 3.3f + i * 1.7f).toInt() % 5]
            sparrow(frame, ground(u), bird.deep)
        } else {
            // then up and away: frames 4 to 7 are a wing beat
            val gone = u - rises
            val climbing = min(gone, 3.9f)
            // slower than the ground goes by, so it is left behind
            val across = ground(rises) - (24f - 2f * i) * gone
            val down = bird.deep - 14f - (55f * climbing - 7f * climbing * climbing)
            sparrow(4 + (gone / 0.09f + i).toInt() % 4, across, down)
        }
    }
}

/** How far down (0 to 1) the owl is toward its look at the rabbits, the deer, the stag, the donkey or the dog, [u] seconds after the second stage began. */
internal fun landDip(u: Float): Float =
    smoothStep(18f, 19.2f, u) - smoothStep(21f, 22.4f, u) + smoothStep(31.8f, 33f, u) - smoothStep(34.8f, 36.2f, u) +
        smoothStep(56.4f, 57.6f, u) - smoothStep(59.2f, 60.6f, u) +
        smoothStep(109.55f, 110.75f, u) - smoothStep(112.45f, 113.85f, u) +
        smoothStep(133.3f, 134.5f, u) - smoothStep(136.3f, 137.7f, u) +
        smoothStep(157.4f, 158.6f, u) - smoothStep(161f, 162.4f, u) +
        smoothStep(167f, 168.2f, u) - smoothStep(171f, 172.4f, u)
