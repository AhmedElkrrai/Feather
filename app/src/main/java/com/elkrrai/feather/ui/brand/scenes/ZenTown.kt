package com.elkrrai.feather.ui.brand.scenes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.sin

/*
 * The seventh stage of the Zen journey, the lively village: a wall and a bridge over a stream with ducks on it, a watermill
 * with its wheel turning, a market square, and a dog that barks up at the owl and runs along below it. A track leads back
 * out into the meadow. At night the windows and lanterns are lit and the stream glints. It follows straight on from the
 * poor village (see [addVillage]) and goes by its times.
 */

/** The drawings' widths in pixels, known without asking for them. */
private const val MILL_WIDE = 1493f
private const val MARKET_WIDE = 1258f
private const val END_WIDE = 308f
private const val WAY_WIDE = 1493f

/** How much of each drawing lies over the one before it. */
private const val MARKET_OVERLAP = 120f
private const val END_OVERLAP = 6f
private const val WAY_OUT_OVERLAP = 40f

/** The wheel: its axle in the mill's drawing, the line in the drawing where the stream takes it, and how fast it turns. */
private val Axle = Offset(947f, 512f)
private const val WATERLINE = 588f
private const val WHEEL_TURN_DEGREES_PER_SECOND = 40f
private const val WHEEL_UNITS = VILLAGE_UNITS * 0.217f / 0.4f

private const val DUCK_UNITS = 0.08f / 0.45f
private val DuckFeet = Offset(63.9f, 80.1f)
private const val DOG_UNITS = 0.1f / 0.55f
private val DogFeet = Offset(91.3f, 143f)

/** Where the ducks paddle about, and where the night glints on the water, in the mill's pixels. */
private val DUCKS = listOf(Offset(700f, 585f), Offset(775f, 618f), Offset(1035f, 628f))
private val GLINTS = listOf(Offset(705f, 572f), Offset(760f, 600f), Offset(835f, 622f), Offset(985f, 634f), Offset(1075f, 622f))
private val Glint = Color(0xFFCFE4FF)

/** Where the dog sits in the market's drawing. */
private const val DOG_SEAT = 465f

/**
 * Adds the lively village, its mill's drawing starting [from] across the 200 unit board, to [things], each with how deep it
 * is. [now] is the village's own time, [edge] the right edge of the screen in the board's terms and [speed] the land's.
 */
internal fun DrawScope.addTown(
    things: MutableList<Pair<Float, () -> Unit>>,
    art: JourneyArt,
    time: Float,
    now: Float,
    from: Float,
    size: Float,
    edge: Float,
    speed: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
    night: Boolean,
) {
    // nothing of it shows yet
    if (from >= edge) return

    val leftEdge = 200f - edge
    val milled = from
    val squared = milled + (MILL_WIDE - MARKET_OVERLAP) * VILLAGE_UNITS
    val ended = squared + (MARKET_WIDE - END_OVERLAP) * VILLAGE_UNITS
    val out = ended + (END_WIDE - WAY_OUT_OVERLAP) * VILLAGE_UNITS

    /** Whether a drawing [wide] pixels, standing from [x], shows: only then is it asked for. */
    fun shows(wide: Float, x: Float) = x < edge && x + wide * VILLAGE_UNITS > leftEdge

    /** A drawing standing on the ground from [x], and, at night, its lights, painted half its size. */
    fun band(drawing: ImageBitmap, x: Float, glow: ImageBitmap? = null) {
        val place = at(x, VILLAGE_FOOT)
        picture(drawing, place.x, place.y - drawing.height * VILLAGE_UNITS * size, VILLAGE_UNITS * size, shade)
        if (night && glow != null) {
            val units = VILLAGE_UNITS * 2f * size
            picture(glow, place.x, place.y - glow.height * units, units, null, alpha = 0.95f + 0.05f * sin(time * 4f + x * 0.01f))
        }
    }

    fun stand(drawing: ImageBitmap, feet: Offset, x: Float, down: Float, units: Float) {
        if (x > edge + 30f || x < leftEdge - 30f) return
        val place = at(x, down)
        picture(drawing, place.x - feet.x * units * size, place.y - feet.y * units * size, units * size, shade)
    }

    /** How far under the horizon a row of the mill's drawing falls. */
    fun low(row: Float) = VILLAGE_FOOT - (VILLAGE_PIXELS - row) * VILLAGE_UNITS

    // the way back out to the meadow is the way in, turned round
    things += 70.6f to {
        if (shows(WAY_WIDE, out)) {
            val middle = out + WAY_WIDE * VILLAGE_UNITS / 2f
            scale(scaleX = -1f, scaleY = 1f, pivot = at(middle, VILLAGE_FOOT)) { band(art.entry, out) }
        }
    }
    things += 70.7f to { if (shows(END_WIDE, ended)) band(art.marketEnd, ended, art.marketEndGlow) }
    things += 70.8f to { if (shows(MILL_WIDE, milled)) band(art.mill, milled, art.millGlow) }

    // the wheel, turning, the stream taking its foot
    things += 70.82f to {
        val x = milled + Axle.x * VILLAGE_UNITS
        if (x > leftEdge - 40f && x < edge + 40f) {
            val middle = at(x, low(Axle.y))
            val half = art.wheel.width / 2f * WHEEL_UNITS * size
            clipRect(bottom = at(x, low(WATERLINE)).y) {
                rotate(degrees = now * WHEEL_TURN_DEGREES_PER_SECOND, pivot = middle) {
                    picture(art.wheel, middle.x - half, middle.y - half, WHEEL_UNITS * size, shade)
                }
            }
        }
    }

    // ducks paddling about, now and then one with its head under
    things += 70.84f to {
        if (night) {
            GLINTS.forEachIndexed { k, glint ->
                val x = milled + (glint.x + 10f * sin(time * 0.6f + k)) * VILLAGE_UNITS
                if (x > leftEdge - 10f && x < edge + 10f) {
                    val alpha = 0.3f + 0.3f * sin(time * 2.3f + k * 1.9f)
                    val wide = 4.5f * size
                    val place = at(x, low(glint.y))
                    drawOval(Glint.copy(alpha = alpha), Offset(place.x - wide / 2f, place.y), Size(wide, 0.7f * size))
                }
            }
        }
        if (shows(MILL_WIDE, milled)) DUCKS.forEachIndexed { k, duck ->
            val x = milled + (duck.x + 24f * sin(now * 0.5f + k * 2f)) * VILLAGE_UNITS
            val down = low(duck.y + 3f * sin(now * 2.4f + k))
            val beat = (now * 0.45f + k * 0.37f) % 3f
            val frame = when {
                beat < 0.25f -> 4
                beat < 0.5f -> 5
                else -> (now * 2.5f + k).toInt() % 4
            }
            stand(art.duck[frame], DuckFeet, x, down, DUCK_UNITS)
        }
    }

    things += 70.86f to { if (shows(MARKET_WIDE, squared)) band(art.market, squared, art.marketGlow) }

    // the dog sits in the square, looks up, barks, runs along below the owl, then stops and is left behind
    things += 96f to {
        val looks = 132.8f
        val barks = 133.6f
        val runs = 134.8f
        val stops = 139f
        val x = squared + DOG_SEAT * VILLAGE_UNITS + (speed - 10f) * (now - runs).coerceIn(0f, stops - runs)
        val frame = when {
            now < looks -> 7
            now < barks -> 5
            now < runs -> if (((now - barks) * 4f).toInt() % 2 == 0) 6 else 5
            now < stops -> ((now - runs) / 0.11f).toInt() % 4
            now < stops + 1.2f -> 4
            else -> 7
        }
        if (x < edge + 30f && x > leftEdge - 30f) stand(art.dog[frame], DogFeet, x, 92f, DOG_UNITS)
    }
}
