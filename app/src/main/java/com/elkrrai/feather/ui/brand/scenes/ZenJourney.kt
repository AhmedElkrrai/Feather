package com.elkrrai.feather.ui.brand.scenes

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntSize
import com.elkrrai.feather.R
import com.elkrrai.feather.ui.brand.smoothStep
import kotlin.math.min
import kotlin.math.sin

/*
 * The land and sea the owl flies over in Zen mode: a journey in stages, each [STAGE_SECONDS] long, that starts again when it
 * ends. So far it has seven: the open sea, where dolphins leap and a whale surfaces; the sea off the coast, where
 * mountains come into sight, gulls sit on rocks and small boats sail by; the meadow (see [drawLand]); and
 * the meadow with a few trees (see [drawWoods]); a forest
 * (see [addForest]); a poor village (see [addVillage]); and a lively one (see [addTown]). Everything is measured on a board 200 units wide, from the middle and from the
 * horizon, so it stands the same on a wider screen and shrinks together on a short one.
 */

internal const val STAGE_SECONDS = 13f
// the meadow is left behind for the open sea again, until there are stages to go on to
private const val JOURNEY_SECONDS = STAGE_SECONDS + LAND_GONE

/** How much lower the owl flies, in units, while it looks down at something: only a little. */
private const val OWL_DIP = 19f

/** How far down (0 to 1) the owl is toward its look at the whale, the rabbits or the deer, [time] seconds into the journey. */
internal fun owlDip(time: Float): Float {
    val s = time % JOURNEY_SECONDS
    return if (s >= STAGE_SECONDS) landDip(s - STAGE_SECONDS) else smoothStep(7.1f, 8.3f, s) - smoothStep(9.9f, 11.3f, s)
}

/** The same, in board units. */
internal fun owlDipUnits(time: Float): Float = OWL_DIP * owlDip(time)

/** The drawings, loaded once. */
internal class JourneyArt(
    val sea: List<ImageBitmap>,
    val mountains: ImageBitmap,
    val whale: List<ImageBitmap>,
    val dolphins: List<ImageBitmap>,
    val rocks: List<ImageBitmap>,
    val gulls: List<ImageBitmap>,
    val sailboat: List<ImageBitmap>,
    val fishingBoat: List<ImageBitmap>,
    val land: List<ImageBitmap>,
    val trees: List<ImageBitmap>,
    val doe: List<ImageBitmap>,
    val fawn: List<ImageBitmap>,
    val butterfly: List<ImageBitmap>,
    val forest: ImageBitmap,
    val clearing: ImageBitmap,
    val treeline: ImageBitmap,
    val stag: List<ImageBitmap>,
    val squirrel: List<ImageBitmap>,
    val entry: ImageBitmap,
    val hills: ImageBitmap,
    val huts: ImageBitmap,
    val well: ImageBitmap,
    val cloths: List<ImageBitmap>,
    val glows: List<ImageBitmap>,
    val donkey: List<ImageBitmap>,
    val hen: List<ImageBitmap>,
    val mill: ImageBitmap,
    val market: ImageBitmap,
    val marketEnd: ImageBitmap,
    val millGlow: ImageBitmap,
    val marketGlow: ImageBitmap,
    val marketEndGlow: ImageBitmap,
    val wheel: ImageBitmap,
    val duck: List<ImageBitmap>,
    val dog: List<ImageBitmap>,
    val rabbit: List<ImageBitmap>,
    val sparrow: List<ImageBitmap>,
)

@Composable
private fun pictures(@DrawableRes vararg ids: Int): List<ImageBitmap> = ids.map { ImageBitmap.imageResource(it) }

@Composable
internal fun journeyArt(): JourneyArt = JourneyArt(
    sea = pictures(
        R.drawable.zen_sea_1, R.drawable.zen_sea_2, R.drawable.zen_sea_3, R.drawable.zen_sea_4,
        R.drawable.zen_sea_5, R.drawable.zen_sea_6, R.drawable.zen_sea_7, R.drawable.zen_sea_8,
    ),
    mountains = ImageBitmap.imageResource(R.drawable.zen_mountains),
    whale = pictures(
        R.drawable.zen_whale_1, R.drawable.zen_whale_2, R.drawable.zen_whale_3, R.drawable.zen_whale_4,
        R.drawable.zen_whale_5, R.drawable.zen_whale_6, R.drawable.zen_whale_7, R.drawable.zen_whale_8,
    ),
    dolphins = pictures(
        R.drawable.zen_dolphin_1, R.drawable.zen_dolphin_2, R.drawable.zen_dolphin_3,
        R.drawable.zen_dolphin_4, R.drawable.zen_dolphin_5, R.drawable.zen_dolphin_6,
    ),
    rocks = pictures(R.drawable.zen_rock_1, R.drawable.zen_rock_2, R.drawable.zen_rock_3),
    gulls = pictures(
        R.drawable.zen_gull_1, R.drawable.zen_gull_2, R.drawable.zen_gull_3, R.drawable.zen_gull_4,
        R.drawable.zen_gull_5, R.drawable.zen_gull_6, R.drawable.zen_gull_7, R.drawable.zen_gull_8,
    ),
    sailboat = pictures(R.drawable.zen_sail_1, R.drawable.zen_sail_2, R.drawable.zen_sail_3, R.drawable.zen_sail_4),
    fishingBoat = pictures(R.drawable.zen_fish_1, R.drawable.zen_fish_2, R.drawable.zen_fish_3, R.drawable.zen_fish_4),
    // in the order they go by: the coast, twenty five stretches of meadow, each shown more than once, the far coast
    land = pictures(
        R.drawable.zen_land_coast, R.drawable.zen_land_flowers, R.drawable.zen_land_stream,
        R.drawable.zen_land_boulders, R.drawable.zen_land_plain, R.drawable.zen_land_back, R.drawable.zen_land_leave,
    ).let { listOf(0, 1, 2, 3, 4, 5, 4, 3, 1, 4, 5, 4, 5, 4, 3, 1, 4, 5, 4, 5, 4, 5, 4, 5, 4, 5, 6).map(it::get) },
    forest = ImageBitmap.imageResource(R.drawable.zen_forest),
    clearing = ImageBitmap.imageResource(R.drawable.zen_clearing),
    treeline = ImageBitmap.imageResource(R.drawable.zen_treeline),
    stag = pictures(
        R.drawable.zen_stag_1, R.drawable.zen_stag_2, R.drawable.zen_stag_3, R.drawable.zen_stag_4,
        R.drawable.zen_stag_5, R.drawable.zen_stag_6, R.drawable.zen_stag_7, R.drawable.zen_stag_8,
    ),
    squirrel = pictures(
        R.drawable.zen_squirrel_1, R.drawable.zen_squirrel_2, R.drawable.zen_squirrel_3, R.drawable.zen_squirrel_4,
        R.drawable.zen_squirrel_5, R.drawable.zen_squirrel_6, R.drawable.zen_squirrel_7, R.drawable.zen_squirrel_8,
    ),
    entry = ImageBitmap.imageResource(R.drawable.zen_village_entry),
    hills = ImageBitmap.imageResource(R.drawable.zen_farm_hills),
    huts = ImageBitmap.imageResource(R.drawable.zen_village_huts),
    well = ImageBitmap.imageResource(R.drawable.zen_village_well),
    cloths = pictures(R.drawable.zen_cloth_1, R.drawable.zen_cloth_2, R.drawable.zen_cloth_3, R.drawable.zen_cloth_4),
    glows = pictures(
        R.drawable.zen_glow_1, R.drawable.zen_glow_2, R.drawable.zen_glow_3, R.drawable.zen_glow_4, R.drawable.zen_glow_5,
    ),
    donkey = pictures(
        R.drawable.zen_donkey_1, R.drawable.zen_donkey_2, R.drawable.zen_donkey_3, R.drawable.zen_donkey_4,
        R.drawable.zen_donkey_5, R.drawable.zen_donkey_6, R.drawable.zen_donkey_7, R.drawable.zen_donkey_8,
    ),
    hen = pictures(
        R.drawable.zen_hen_1, R.drawable.zen_hen_2, R.drawable.zen_hen_3, R.drawable.zen_hen_4,
        R.drawable.zen_hen_5, R.drawable.zen_hen_6, R.drawable.zen_hen_7, R.drawable.zen_hen_8,
    ),
    mill = ImageBitmap.imageResource(R.drawable.zen_town_mill),
    market = ImageBitmap.imageResource(R.drawable.zen_town_market),
    marketEnd = ImageBitmap.imageResource(R.drawable.zen_town_market_end),
    millGlow = ImageBitmap.imageResource(R.drawable.zen_glow_mill),
    marketGlow = ImageBitmap.imageResource(R.drawable.zen_glow_market),
    marketEndGlow = ImageBitmap.imageResource(R.drawable.zen_glow_market_end),
    wheel = ImageBitmap.imageResource(R.drawable.zen_mill_wheel),
    duck = pictures(
        R.drawable.zen_duck_1, R.drawable.zen_duck_2, R.drawable.zen_duck_3, R.drawable.zen_duck_4,
        R.drawable.zen_duck_5, R.drawable.zen_duck_6, R.drawable.zen_duck_7, R.drawable.zen_duck_8,
    ),
    dog = pictures(
        R.drawable.zen_dog_1, R.drawable.zen_dog_2, R.drawable.zen_dog_3, R.drawable.zen_dog_4,
        R.drawable.zen_dog_5, R.drawable.zen_dog_6, R.drawable.zen_dog_7, R.drawable.zen_dog_8,
    ),
    // oak, birch, pine, blossom
    trees = pictures(
        R.drawable.zen_tree_oak, R.drawable.zen_tree_birch, R.drawable.zen_tree_pine, R.drawable.zen_tree_blossom,
    ),
    doe = pictures(
        R.drawable.zen_doe_1, R.drawable.zen_doe_2, R.drawable.zen_doe_3, R.drawable.zen_doe_4,
        R.drawable.zen_doe_5, R.drawable.zen_doe_6, R.drawable.zen_doe_7, R.drawable.zen_doe_8,
    ),
    fawn = pictures(
        R.drawable.zen_fawn_1, R.drawable.zen_fawn_2, R.drawable.zen_fawn_3, R.drawable.zen_fawn_4,
        R.drawable.zen_fawn_5, R.drawable.zen_fawn_6, R.drawable.zen_fawn_7, R.drawable.zen_fawn_8,
    ),
    butterfly = pictures(
        R.drawable.zen_butterfly_1, R.drawable.zen_butterfly_2, R.drawable.zen_butterfly_3, R.drawable.zen_butterfly_4,
        R.drawable.zen_butterfly_5, R.drawable.zen_butterfly_6, R.drawable.zen_butterfly_7, R.drawable.zen_butterfly_8,
    ),
    rabbit = pictures(
        R.drawable.zen_rabbit_1, R.drawable.zen_rabbit_2, R.drawable.zen_rabbit_3, R.drawable.zen_rabbit_4,
        R.drawable.zen_rabbit_5, R.drawable.zen_rabbit_6, R.drawable.zen_rabbit_7, R.drawable.zen_rabbit_8,
    ),
    sparrow = pictures(
        R.drawable.zen_sparrow_1, R.drawable.zen_sparrow_2, R.drawable.zen_sparrow_3, R.drawable.zen_sparrow_4,
        R.drawable.zen_sparrow_5, R.drawable.zen_sparrow_6, R.drawable.zen_sparrow_7, R.drawable.zen_sparrow_8,
    ),
)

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

/** The sea's eight drawings in the order they are shown: calm most of the way and wherever there is land, high only far out. */
private val SEA_ORDER = intArrayOf(
    // the open sea
    0, 3, 7, 0, 7, 3, 1, 2, 4, 5, 6, 4, 2, 1, 3, 7, 0, 3, 7, 0, 7, 3, 0, 3,
    // off the coast and along the land: only the calm three, with no breaking waves and nothing over the horizon
    0, 3, 7, 0, 7, 3, 0, 3, 7, 0, 3, 7, 0, 7, 3, 0, 3, 7, 0, 3, 7, 0, 3, 7,
)
private const val SEA_STEP = 2 * STAGE_SECONDS / 48

/** The first half of the order is the open sea's, the rest goes round off the coast. */
private const val OPEN_SEA_DRAWINGS = 24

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
) {
    val shade = if (night) NightShade else null
    val s = if (underWay) time % JOURNEY_SECONDS else 0f
    // in the first stage, its own time; after it, the time since the second began
    val u = s - STAGE_SECONDS
    val t = if (u < 0f) s else u
    val size = min(1f, boardHeight / FULL_HEIGHT)
    val seaUnits = SEA_UNITS * size
    val horizon = boardHeight - HORIZON_UP * seaUnits

    // a place on the 200 unit board, [across] from its left and [down] under the horizon
    fun at(across: Float, down: Float) = Offset(boardWidth / 2f + (across - 100f) * size, horizon + down * size)

    // the right edge of the screen in the 200 unit board's terms
    val edge = 100f + boardWidth / (2f * size)

    // off the coast the mountains rise from behind the horizon, as land does to someone sailing toward it, and sink behind it
    // again when the journey turns to the open sea; the water, drawn after them, hides what is still below
    if (u >= 0f) drawMountains(art.mountains, u, size, boardWidth, horizon, shade)
    // behind the sea and the land, as the mountains are
    if (u >= 0f) drawFarmHills(art.hills, u, size, edge, ::at, shade)

    // the sea: each drawing holds, then melts into the next, while the whole of it travels past
    val step = (if (underWay) s else travelling) / SEA_STEP
    val now = if (underWay) drawingAt(s) else SEA_ORDER[step.toInt() % CALM_DRAWINGS]
    val next = if (underWay) drawingAt((s + SEA_STEP) % JOURNEY_SECONDS) else SEA_ORDER[(step.toInt() + 1) % CALM_DRAWINGS]
    // a short melt: a long one shows two sets of waves at once
    val melt = ((step % 1f - 0.8f) / 0.2f).coerceIn(0f, 1f)
    val tile = art.sea[0].width * seaUnits
    val height = art.sea[0].height * seaUnits
    val travelled = (travelling * SEA_SPEED * size) % tile
    fun sea(drawing: ImageBitmap, alpha: Float, blend: BlendMode) {
        // each drawing was made to run on into itself
        var x = -travelled
        while (x < boardWidth) {
            picture(drawing, x, boardHeight - height, seaUnits, shade, alpha = alpha, blend = blend)
            x += tile
        }
    }
    if (melt == 0f) {
        sea(art.sea[now], 1f, BlendMode.SrcOver)
    } else {
        // the two are added together, so no sky shows through the water while one turns into the other
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(0f, boardHeight - height, boardWidth, boardHeight), Paint())
            sea(art.sea[now], 1f - melt, BlendMode.SrcOver)
            sea(art.sea[next], melt, BlendMode.Plus)
            canvas.restore()
        }
    }

    if (!underWay) return
    if (u < 0f) {
        drawDolphins(art, t, size, ::at, shade)
        drawWhale(art, t, size, ::at, shade)
        return
    }
    // farthest first: the boats out on the water, then the rocks, then the land that comes over them all
    if (u < BOATS_GONE) {
        drawBoat(art.sailboat, SAILBOAT, u, size, boardWidth, ::at, shade)
        drawBoat(art.fishingBoat, FISHING_BOAT, u, size, boardWidth, ::at, shade)
    }
    if (u < ROCKS_GONE) drawRocksAndGulls(art, time, u, size, edge, ::at, shade, aloft = false)
    drawLand(art, time, u, size, boardWidth, horizon, ::at, shade)
    // a gull on the wing is over whatever comes after the rocks
    if (u < ROCKS_GONE) drawRocksAndGulls(art, time, u, size, edge, ::at, shade, aloft = true)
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
    if (t < 1.2f || t >= 3.6f) return
    val drawing = art.dolphins[((t - 1.2f) / 0.4f).toInt().coerceAtMost(art.dolphins.lastIndex)]
    val sunk = 16.7f * (1f - smoothStep(1.2f, 1.45f, t)) + 25f * smoothStep(3.3f, 3.6f, t)
    val water = at(132f - (t - 1.2f) * 14f, 77.8f)
    visitor(drawing, water, foot = 296f, units = 0.3056f * size, sunk = sunk * size, shade = shade)
}

private fun DrawScope.drawWhale(art: JourneyArt, t: Float, size: Float, at: (Float, Float) -> Offset, shade: ColorFilter?) {
    if (t < 6.4f || t >= 11.2f) return
    var into = t - 6.4f
    var frame = 0
    while (frame < WHALE_SECONDS.lastIndex && into >= WHALE_SECONDS[frame]) {
        into -= WHALE_SECONDS[frame]
        frame++
    }
    val sunk = 16.7f * (1f - smoothStep(6.4f, 6.8f, t)) + 72.2f * smoothStep(10.8f, 11.2f, t)
    val water = at(128f - (t - 6.4f) * 12f, 83.3f)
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
