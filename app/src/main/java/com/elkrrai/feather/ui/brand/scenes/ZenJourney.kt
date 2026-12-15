package com.elkrrai.feather.ui.brand.scenes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntSize
import com.elkrrai.feather.ui.brand.smoothStep
import kotlin.math.min
import kotlin.math.sin

/*
 * The land and sea the owl flies over in Zen mode: a journey in stages, the first of them [STAGE_SECONDS] long, that starts again when it
 * ends. It has nine: the open sea, where a whale surfaces and dolphins leap; the sea off the coast, where
 * mountains come into sight, gulls sit on rocks and small boats sail by; the meadow (see [drawLand]); and
 * the meadow with a few trees (see [drawWoods]); a forest
 * (see [addForest]); a poor village (see [addVillage]); a lively one (see [addTown]); old ruins and a castle (see
 * [addCastle]); and the owl's home in a great tree by the sea (see [drawHome]). Everything is measured on a board 200 units wide, from the middle and from the
 * horizon, so it stands the same on a wider screen and shrinks together on a short one.
 */

/** How long the open sea lasts, the first stage: a ship far away, the whale, the dolphins, a lighthouse far away and an abandoned ship go by in it. */
internal const val STAGE_SECONDS = 70f

// The open sea's visitors, in seconds since the journey began. The foreground ones (the whale, the dolphins, the abandoned ship) are
// spread out, each with the sea to itself; the two far ones are small and slow, and cross the whole screen.
private const val SHIP_FROM = 8f
private const val SHIP_TO = 30f
private const val WHALE_AT = 16f
private const val DOLPHINS_FIRST = 29f
private const val LIGHT_FROM = 40f
private const val LIGHT_TO = 56f
private const val WRECK_FROM = 46f
private const val WRECK_TO = 60f

/** The dolphins come again this long after the abandoned ship has gone by. */
private const val DOLPHINS_SECOND = WRECK_TO + 3f

/** How wide the far ship, the far lighthouse and the abandoned ship are, in board units. */
private const val FAR_SHIP_WIDE = 16f
private const val LIGHTHOUSE_WIDE = 30f
private const val WRECK_WIDE = 140f
// the meadow is left behind for the open sea again, until there are stages to go on to
internal const val JOURNEY_SECONDS = STAGE_SECONDS + LAND_GONE

/** How much lower the owl flies, in units, while it looks down at something: only a little. */
private const val OWL_DIP = 19f

/** How far down (0 to 1) the owl is toward its look at the whale, the rabbits or the deer, [time] seconds into the journey. */
internal fun owlDip(time: Float): Float {
    val s = time % JOURNEY_SECONDS
    // in the open sea the owl looks down only at the whale
    val look = s - (WHALE_AT - 1.2f)
    return if (s >= STAGE_SECONDS) landDip(s - STAGE_SECONDS) else smoothStep(1.9f, 3.1f, look) - smoothStep(4.7f, 6.1f, look)
}

/** The same, in board units. */
internal fun owlDipUnits(time: Float): Float = OWL_DIP * owlDip(time)

/** Units for one pixel of the sea drawings. */
internal const val SEA_UNITS = 4.3f / 5.4f

/** How wide the range is drawn on the 200 unit board, and how many units a second it drifts. */
private const val MOUNTAINS_WIDE = 255f

/** When the last of the mountains has left, in seconds since the second stage began. */
private const val MOUNTAINS_GONE = 75f
// the range is the drawing three times over, their sloping ends lying over one another
private const val MOUNTAINS = 3
private const val MOUNTAINS_OVERLAP = 330f

/** The sea's horizon is this many of its drawing's pixels above its foot. */
internal const val HORIZON_UP = 158f

/** A screen shorter than this many units shows everything on the sea smaller, to keep it well under the owl. */
private const val FULL_HEIGHT = 420f

/** How much smaller than usual everything on the sea is drawn on a board [boardHeight] units tall. */
internal fun sceneSize(boardHeight: Float): Float = min(1f, boardHeight / FULL_HEIGHT)

/** The sea's drawings in the order they are shown: high only far out, and wherever there is land the gentle two (8 and 9). */
private val CALM_SEA = intArrayOf(0, 3, 7, 0, 7, 3)
private val HIGH_SEA = intArrayOf(1, 2, 4, 5, 6, 4, 2, 1, 3, 7, 0, 3, 7, 0, 7, 3, 0, 3)

// the high drawings come only late, after the abandoned ship has gone by; before and after them the sea is calm
private const val HIGH_FROM_STEP = 108
private const val OPEN_SEA_DRAWINGS = 130
private val OPEN_SEA = IntArray(OPEN_SEA_DRAWINGS) { step ->
    if (step in HIGH_FROM_STEP until HIGH_FROM_STEP + HIGH_SEA.size) HIGH_SEA[step - HIGH_FROM_STEP] else CALM_SEA[step % CALM_SEA.size]
}

// off the coast and along the land: only the gentle two, with no ridges, no breaking waves and nothing over the horizon
private val LAND_SEA = intArrayOf(8, 8, 9, 9, 8, 8, 9, 9, 8, 8, 9, 9, 8, 8, 9, 9, 8, 8, 9, 9, 8, 8, 9, 9)

/** The first part of the order is the open sea's, the rest goes round off the coast. */
private val SEA_ORDER = OPEN_SEA + LAND_SEA

/** How long a drawing of the sea holds, as it always did (the open sea is longer now, but its drawings are not slower). */
private const val SEA_STEP = 2 * 13f / 48

private fun drawingAt(s: Float): Int = if (s < STAGE_SECONDS) {
    SEA_ORDER[(s / SEA_STEP).toInt() % OPEN_SEA_DRAWINGS]
} else {
    SEA_ORDER[OPEN_SEA_DRAWINGS + ((s - STAGE_SECONDS) / SEA_STEP).toInt() % (SEA_ORDER.size - OPEN_SEA_DRAWINGS)]
}

/** The first drawings of the order are all calm: they are the sea before the journey is under way. */
private const val CALM_DRAWINGS = 6
private const val SEA_SPEED = 29f

/** The rocks go by as fast as the land behind them, so it never reaches them; by this long all is past. */
private const val ROCK_SPEED = 36f
private const val ROCKS_GONE = 20f

/** The land has covered the boats' water by now, this long after the second stage began. */
private const val BOATS_GONE = 17f

private val WHALE_SECONDS = floatArrayOf(0.5f, 0.5f, 0.5f, 0.5f, 0.8f, 0.8f, 0.6f, 0.6f)

/** A rock: where it is behind the first, how far under the horizon it sits, and in its drawing where its foot and top are. */
private class Rock(val behind: Float, val deep: Float, val foot: Float, val top: Float)

private val ROCKS = listOf(Rock(0f, 71f, 56f, 11f), Rock(62f, 60f, 46f, 11f), Rock(100f, 83f, 28f, 9f))
private const val ROCK_UNITS = 0.639f

/** A gull takes off at [leaves]; the first one looks about and calls at [calls] before that. */
private class GullPerch(val leaves: Float, val calls: Float)

private val PERCHES = listOf(GullPerch(10.6f, 7.6f), GullPerch(9.4f, 99f), GullPerch(10.4f, 99f))
private const val GULL_UNITS = 0.1333f
private val STANDING_FEET = Offset(190f, 352f)
private val FLYING_BODY = listOf(Offset(190f, 244f), Offset(184f, 222f), Offset(198f, 177f), Offset(172f, 207f))

/**
 * A boat far out: how wide it is, how far under the horizon it floats, when in the second stage its bow first shows at the
 * right edge, how far it drifts a second, and which of its four rocking drawings it starts on.
 */
private class Boat(val wide: Float, val deep: Float, val enters: Float, val drift: Float, val turn: Int)

// quick enough to be gone before the coast reaches them
private val SAILBOAT = Boat(wide = 28f, deep = 10f, enters = 3.5f, drift = 18f, turn = 2)
private val FISHING_BOAT = Boat(wide = 46f, deep = 32f, enters = 5.5f, drift = 23f, turn = 0)

/** By night the one set of drawings is darkened toward the sky's blue. */
private val NightShade = ColorFilter.tint(Color(0xFF55708F), BlendMode.Modulate)
private val Foam = Color(0xFFEBF8FA)

/**
 * The journey as it is [time] seconds after it began, on a board [boardWidth] by [boardHeight] units, the sea having been
 * travelling for [travelling] seconds. Until it is [underWay] there is only the calm sea: nothing comes by yet.
 */
internal fun DrawScope.drawJourney(
    art: JourneyArt,
    time: Float,
    travelling: Float,
    boardWidth: Float,
    boardHeight: Float,
    night: Boolean,
    underWay: Boolean,
    flyer: Flyer,
) {
    val shade = if (night) NightShade else null
    val s = if (underWay) time % JOURNEY_SECONDS else 0f
    // in the first stage this is negative; after it, the time since the second began
    val u = s - STAGE_SECONDS
    val size = sceneSize(boardHeight)
    val seaUnits = SEA_UNITS * size
    val horizon = boardHeight - HORIZON_UP * seaUnits

    // a place on the 200 unit board, [across] from its left and [down] under the horizon
    fun at(across: Float, down: Float) = Offset(boardWidth / 2f + (across - 100f) * size, horizon + down * size)

    // the right edge of the screen in the 200 unit board's terms
    val edge = 100f + boardWidth / (2f * size)

    // at home the world stops for a while: the land goes by its own time, and the view climbs the tree
    val begins = homeBegins(edge - 100f)
    val ground = if (underWay && u >= 0f) landTime(u, begins) else u
    val h = if (underWay) u - begins else -1f
    val far = homeFarLift(h) * size
    val pan = homePan(h)
    // how long the world has stood still altogether, over every round
    val stood = if (underWay) (time / JOURNEY_SECONDS).toInt() * HOME_LOST + if (u > 0f) u - ground else 0f else 0f

    // off the coast the mountains rise from behind the horizon, as land does to someone sailing toward it, and sink behind it
    // again when the journey turns to the open sea; the water, drawn after them, hides what is still below
    if (u >= 0f && u < MOUNTAINS_GONE) drawMountains(art.mountains, u, size, boardWidth, horizon, shade)
    // behind the sea and the land, as the mountains are
    drawFarmHills(art, u, size, edge, ::at, shade)
    drawAqueduct(art, u, size, edge, ::at, shade)

    // the sea: each drawing holds, then melts into the next, while the whole of it travels past
    val step = (if (underWay) s else travelling) / SEA_STEP
    val now = if (underWay) drawingAt(s) else SEA_ORDER[step.toInt() % CALM_DRAWINGS]
    val next = if (underWay) drawingAt((s + SEA_STEP) % JOURNEY_SECONDS) else SEA_ORDER[(step.toInt() + 1) % CALM_DRAWINGS]
    // a short melt: a long one shows two sets of waves at once
    val melt = ((step % 1f - 0.8f) / 0.2f).coerceIn(0f, 1f)
    val tile = art.sea[0].width * seaUnits
    val height = art.sea[0].height * seaUnits
    val travelled = ((travelling - stood).coerceAtLeast(0f) * SEA_SPEED * size) % tile
    fun sea(drawing: ImageBitmap, alpha: Float, blend: BlendMode) {
        // each drawing was made to run on into itself
        var x = -travelled
        while (x < boardWidth) {
            picture(drawing, x, boardHeight - height + far, seaUnits, shade, alpha = alpha, blend = blend)
            x += tile
        }
    }
    if (melt == 0f) {
        sea(art.sea[now], 1f, BlendMode.SrcOver)
    } else {
        // the two are added together, so no sky shows through the water while one turns into the other
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(0f, boardHeight - height + far, boardWidth, boardHeight + far), Paint())
            sea(art.sea[now], 1f - melt, BlendMode.SrcOver)
            sea(art.sea[next], melt, BlendMode.Plus)
            canvas.restore()
        }
    }

    if (!underWay) return
    if (u < 0f) {
        // farthest first: the far ship and the far lighthouse on the horizon, then the visitors, then the abandoned ship
        drawFarShip(art.shipFar, s, size, boardWidth, ::at, shade)
        drawLighthouse(art.lighthouse, s, size, boardWidth, ::at, shade)
        drawDolphins(art, s - DOLPHINS_FIRST + 7.6f, size, ::at, shade)
        drawDolphins(art, s - DOLPHINS_SECOND + 7.6f, size, ::at, shade)
        drawWhale(art, s - WHALE_AT + 1.2f, size, ::at, shade)
        drawWreck(art.wreck, s, size, boardWidth, ::at, shade)
        return
    }
    // farthest first: the boats out on the water, then the rocks, then the land that comes over them all
    if (u < BOATS_GONE) {
        drawBoat(art.sailboat, SAILBOAT, u, size, boardWidth, ::at, shade)
        drawBoat(art.fishingBoat, FISHING_BOAT, u, size, boardWidth, ::at, shade)
    }
    if (u < ROCKS_GONE) drawRocksAndGulls(art, time, u, size, edge, ::at, shade, aloft = false)
    drawLand(art, time, ground, size, boardWidth, horizon + far, { across, down -> at(across + pan, down) + Offset(0f, far) }, shade)
    // a gull on the wing is over whatever comes after the rocks
    if (u < ROCKS_GONE) drawRocksAndGulls(art, time, u, size, edge, ::at, shade, aloft = true)
    // home stands over the land, and has the owl while it is there
    val way = landSpeed(edge - 100f) * (begins + HOME_STOPS - ground)
    if (way < edge + HOME_REACH) drawHome(art, time, h, way, size, boardWidth, boardHeight, flyer, night, shade)
}

/** What is far away is hazed a third of the way toward the sky's colour. */
private val HazeShade = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.65f, 0f, 0f, 0f, 52.5f,
            0f, 0.65f, 0f, 0f, 57.75f,
            0f, 0f, 0.65f, 0f, 64.75f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

/**
 * Where, across the board, the middle of a thing [width] wide is [s] seconds in, when it comes in over the right edge at [from] and is
 * off the left edge at [to]: however wide the screen, it crosses all of it in that time.
 */
private fun crossing(width: Float, from: Float, to: Float, s: Float, boardWidth: Float, size: Float): Float {
    val screen = boardWidth / size
    return 100f + screen / 2f + width / 2f + 2f - (screen + width + 4f) * (s - from) / (to - from)
}

/** A ship far out on the horizon, small and slow, bobbing a little. */
private fun DrawScope.drawFarShip(
    drawing: ImageBitmap,
    s: Float,
    size: Float,
    boardWidth: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
) {
    if (s < SHIP_FROM || s > SHIP_TO) return
    val units = FAR_SHIP_WIDE * size / drawing.width
    val water = at(crossing(FAR_SHIP_WIDE, SHIP_FROM, SHIP_TO, s, boardWidth, size), 2.5f + 0.4f * sin(s * 1.1f))
    picture(drawing, water.x - drawing.width * units / 2f, water.y - drawing.height * units, units, shade ?: HazeShade)
}

/** A lighthouse on a rock far out on the horizon, going by as slowly as the far ship. */
private fun DrawScope.drawLighthouse(
    drawing: ImageBitmap,
    s: Float,
    size: Float,
    boardWidth: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
) {
    if (s < LIGHT_FROM || s > LIGHT_TO) return
    val units = LIGHTHOUSE_WIDE * size / drawing.width
    val water = at(crossing(LIGHTHOUSE_WIDE, LIGHT_FROM, LIGHT_TO, s, boardWidth, size), 3.5f)
    picture(drawing, water.x - drawing.width * units / 2f, water.y - drawing.height * units, units, shade ?: HazeShade)
}

/** An old ship with nobody aboard, adrift near the screen: it rocks on its four drawings as it goes by. */
private fun DrawScope.drawWreck(
    drawings: List<ImageBitmap>,
    s: Float,
    size: Float,
    boardWidth: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
) {
    if (s < WRECK_FROM || s > WRECK_TO) return
    val drawing = drawings[(s / 0.55f).toInt() % drawings.size]
    val units = WRECK_WIDE * size / drawing.width
    val water = at(crossing(WRECK_WIDE, WRECK_FROM, WRECK_TO, s, boardWidth, size), 88f)
    // the foam at its waterline reaches a little under the water
    picture(drawing, water.x - drawing.width * units / 2f, water.y - drawing.height * units * 0.97f, units, shade)
}

/**
 * The range [since] seconds after the second stage began: it comes in over the right edge, crosses the screen, far
 * slower than the land before it, and its end is off the left edge before the village comes.
 */
private fun DrawScope.drawMountains(
    drawing: ImageBitmap,
    since: Float,
    size: Float,
    boardWidth: Float,
    horizon: Float,
    shade: ColorFilter?,
) {
    val units = MOUNTAINS_WIDE * size / drawing.width
    val wide = drawing.width * units
    val step = (drawing.width - MOUNTAINS_OVERLAP) * units
    val span = wide + step * (MOUNTAINS - 1)
    val left = boardWidth - (boardWidth + span) * since / MOUNTAINS_GONE
    val top = horizon + 1.7f * size - drawing.height * units
    repeat(MOUNTAINS) { index ->
        val x = left + index * step
        if (x < boardWidth && x + wide > 0f) picture(drawing, x, top, units, shade)
    }
}

private fun DrawScope.drawDolphins(art: JourneyArt, t: Float, size: Float, at: (Float, Float) -> Offset, shade: ColorFilter?) {
    if (t < 7.6f || t >= 10f) return
    val drawing = art.dolphins[((t - 7.6f) / 0.4f).toInt().coerceAtMost(art.dolphins.lastIndex)]
    val sunk = 16.7f * (1f - smoothStep(7.6f, 7.85f, t)) + 25f * smoothStep(9.7f, 10f, t)
    val water = at(132f - (t - 7.6f) * 14f, 77.8f)
    visitor(drawing, water, foot = 296f, units = 0.3056f * size, sunk = sunk * size, shade = shade)
}

private fun DrawScope.drawWhale(art: JourneyArt, t: Float, size: Float, at: (Float, Float) -> Offset, shade: ColorFilter?) {
    if (t < 1.2f || t >= 6f) return
    var into = t - 1.2f
    var frame = 0
    while (frame < WHALE_SECONDS.lastIndex && into >= WHALE_SECONDS[frame]) {
        into -= WHALE_SECONDS[frame]
        frame++
    }
    val sunk = 16.7f * (1f - smoothStep(1.2f, 1.6f, t)) + 72.2f * smoothStep(5.6f, 6f, t)
    val water = at(128f - (t - 1.2f) * 12f, 83.3f)
    visitor(art.whale[frame], water, foot = 268f, units = 0.5185f * size, sunk = sunk * size, shade = shade)
}

/** A creature whose waterline, [foot] pixels down its drawing, is at [water]; [sunk] under it, it is cut off there. */
private fun DrawScope.visitor(drawing: ImageBitmap, water: Offset, foot: Float, units: Float, sunk: Float, shade: ColorFilter?) {
    val top = water.y - foot * units + sunk
    val showing = (drawing.height - sunk / units).toInt().coerceIn(1, drawing.height)
    translate(water.x - drawing.width * units / 2f, top) {
        scale(units, units, pivot = Offset.Zero) {
            drawImage(
                drawing,
                srcSize = IntSize(drawing.width, showing),
                dstSize = IntSize(drawing.width, showing),
                colorFilter = shade,
                filterQuality = FilterQuality.High,
            )
        }
    }
}

private fun DrawScope.drawRocksAndGulls(
    art: JourneyArt,
    time: Float,
    t: Float,
    size: Float,
    edge: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
    aloft: Boolean,
) {
    val units = ROCK_UNITS * size
    val feet = ROCKS.map { rock ->
        at(edge + 44.4f - (t - 3.5f) * ROCK_SPEED + rock.behind, rock.deep)
    }
    // the farther rocks first
    if (!aloft) ROCKS.indices.sortedBy { ROCKS[it].deep }.forEach { i ->
        val rock = ROCKS[i]
        val drawing = art.rocks[i]
        val water = feet[i]
        picture(drawing, water.x - drawing.width * units / 2f, water.y - rock.foot * units, units, shade)
        // water breaking round its foot
        val half = drawing.width * units * 0.40f
        listOf(1f to 0.78f, 1.3f to 0.47f).forEachIndexed { ring, (wide, strength) ->
            val g = wide + 0.08f * sin(time * 3.4f + i + ring * 2)
            val topLeft = Offset(water.x - half * g, water.y - 3.9f * size * g)
            val box = Size(2f * half * g, 7.8f * size * g)
            val colour = Foam.copy(alpha = strength)
            drawArc(colour, 5f, 65f, useCenter = false, topLeft = topLeft, size = box, style = Stroke(1.1f * size))
            drawArc(colour, 95f, 80f, useCenter = false, topLeft = topLeft, size = box, style = Stroke(1.1f * size))
        }
    }
    val gull = GULL_UNITS * size
    PERCHES.forEachIndexed { i, perch ->
        val rock = ROCKS[i]
        val perched = Offset(feet[i].x, feet[i].y - (rock.foot - rock.top) * units + 2.2f * size)
        if (!aloft && t < perch.leaves) {
            val frame = when {
                t >= perch.leaves - 0.6f -> 3
                t < perch.calls -> 0
                t < perch.calls + 0.5f -> 1
                t < perch.calls + 1.3f -> 2
                else -> 0
            }
            picture(art.gulls[frame], perched.x - STANDING_FEET.x * gull, perched.y - STANDING_FEET.y * gull, gull, shade)
        } else if (aloft && t >= perch.leaves) {
            val gone = t - perch.leaves
            val beat = (gone / 0.13f).toInt() % 4
            val x = perched.x + (34f * gone + 10f) / 1.8f * size
            val y = perched.y + (-22f - 62f * min(gone, 1.2f) + 4f * sin(gone * 5f)) / 1.8f * size
            val body = FLYING_BODY[beat]
            picture(art.gulls[4 + beat], x - body.x * gull, y - body.y * gull, gull, shade)
        }
    }
}

/**
 * A boat rocking as it goes by, nobody aboard: in over the right edge of the board and out over the left. [since] is how
 * long ago the second stage began.
 */
private fun DrawScope.drawBoat(
    drawings: List<ImageBitmap>,
    boat: Boat,
    since: Float,
    size: Float,
    boardWidth: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
) {
    if (since < boat.enters) return
    val drawing = drawings[((since / 0.45f).toInt() + boat.turn) % drawings.size]
    val units = boat.wide * size / drawing.width
    // just past the right edge of the screen, however wide it is, in the 200 unit board's terms
    val edge = 100f + boardWidth / (2f * size) + boat.wide / 2f
    val water = at(edge - (since - boat.enters) * boat.drift, boat.deep + 0.7f * sin(since * 2.6f + boat.turn))
    // the foam at its waterline reaches a little under the water
    picture(drawing, water.x - drawing.width * units / 2f, water.y - drawing.height * units + 1.6f * size, units, shade)
}

/** [drawing] with its top left at [x], [y], each of its pixels [units] wide. */
internal fun DrawScope.picture(
    drawing: ImageBitmap,
    x: Float,
    y: Float,
    units: Float,
    shade: ColorFilter?,
    alpha: Float = 1f,
    blend: BlendMode = BlendMode.SrcOver,
) {
    translate(x, y) {
        scale(units, units, pivot = Offset.Zero) {
            drawImage(
                drawing,
                dstSize = IntSize(drawing.width, drawing.height),
                alpha = alpha,
                colorFilter = shade,
                blendMode = blend,
                filterQuality = FilterQuality.High,
            )
        }
    }
}
