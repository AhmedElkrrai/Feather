package com.elkrrai.feather.ui.brand.scenes

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/*
 * The eighth stage of the Zen journey, what an older kingdom left behind: an old road with a chapel beside it, ruins with
 * autumn leaves drifting over them, and a castle with its moat and flags, an aqueduct far off behind. It follows straight on
 * from the lively village's market (see [addTown]), so it goes by that village's times. At night the windows are lit, torches
 * burn at the gate and the moon glints on the moat.
 *
 * The drawings are three pieces of one long picture that starts with the market; places below are in that picture's pixels,
 * or, for the castle's flags, torches and water, in the castle's own.
 */

/** Where each piece starts in the long picture, and how wide it is. */
internal const val ROAD_AT = 1131f
private const val RUINS_AT = 2440f
private const val CASTLE_AT = 3746f
private const val ROAD_WIDE = 1311f
private const val RUINS_WIDE = 1308f
private const val CASTLE_WIDE = 1491f

/** The aqueduct: units for one pixel of it, its width in pixels, how far under the horizon its foot is, when it comes and goes. */
private const val AQUEDUCT_UNITS = 0.25f
private const val AQUEDUCT_WIDE = 1491f
private const val AQUEDUCT_FOOT = 5f
private const val AQUEDUCT_ENTERS = 153f
private const val AQUEDUCT_GONE = 187f

/** The flags' top left corners in the castle, in the order of their drawings. */
private val FLAGS = listOf(
    Offset(319f, 249f), Offset(551f, 192f), Offset(722f, 147f), Offset(946f, 139f),
    Offset(1012f, 187f), Offset(1134f, 217f), Offset(1236f, 283f),
)
private const val FLAG_COLUMNS = 10
private const val FLAG_WAVE = 5f
private val FlagPaint = Paint(Paint.FILTER_BITMAP_FLAG)

private val TORCHES = listOf(Offset(451f, 420f), Offset(611f, 420f))
private val MOAT_GLINTS = listOf(
    Offset(190f, 500f), Offset(640f, 560f), Offset(760f, 592f), Offset(905f, 566f),
    Offset(1010f, 590f), Offset(1260f, 505f), Offset(560f, 545f),
)
private val MoonGlint = Color(0xFFCFE4FF)

/** A leaf: where it starts falling in the long picture, how fast it goes round its fall, and where in it it begins. */
private class Leaf(val x: Float, val y: Float, val rate: Float, val begins: Float)

private val LEAVES = Random(7).let { random ->
    List(22) {
        Leaf(2450f + 1450f * random.nextFloat(), 230f + 190f * random.nextFloat(), 0.11f + 0.09f * random.nextFloat(), random.nextFloat())
    }
}
private val LeafColours = listOf(Color(0xFFC46C2C), Color(0xFFD68C32), Color(0xFFAA5C28))

/** The far aqueduct, [u] seconds after the second stage began; the sea and the land are drawn over its foot. */
internal fun DrawScope.drawAqueduct(
    art: JourneyArt,
    u: Float,
    size: Float,
    edge: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
) {
    if (u < AQUEDUCT_ENTERS || u >= AQUEDUCT_GONE) return
    // however wide the screen, it has left before the journey comes round again
    val way = 2f * edge - 200f + AQUEDUCT_WIDE * AQUEDUCT_UNITS
    val left = edge - way * (u - AQUEDUCT_ENTERS) / (AQUEDUCT_GONE - AQUEDUCT_ENTERS)
    val drawing = art.aqueduct
    val place = at(left, AQUEDUCT_FOOT)
    picture(drawing, place.x, place.y - drawing.height * AQUEDUCT_UNITS * size, AQUEDUCT_UNITS * size, shade)
}

/** Adds the road, the ruins and the castle, the long picture starting [from] across the 200 unit board, to [things]. */
internal fun DrawScope.addCastle(
    things: MutableList<Pair<Float, () -> Unit>>,
    art: JourneyArt,
    time: Float,
    from: Float,
    size: Float,
    edge: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
    night: Boolean,
) {
    val leftEdge = 200f - edge
    fun across(x: Float) = from + x * VILLAGE_UNITS

    /** How far under the horizon a row of the long picture falls. */
    fun low(row: Float) = VILLAGE_FOOT - (VILLAGE_PIXELS - row) * VILLAGE_UNITS

    fun shows(start: Float, wide: Float) = across(start) < edge && across(start + wide) > leftEdge
    fun near(x: Float) = x > leftEdge - 15f && x < edge + 15f

    things += 70.87f to {
        if (shows(ROAD_AT, ROAD_WIDE)) standing(art.road, across(ROAD_AT), art.roadGlow.takeIf { night }, time, size, at, shade)
    }
    things += 70.88f to {
        if (shows(RUINS_AT, RUINS_WIDE)) standing(art.ruins, across(RUINS_AT), null, time, size, at, shade)
    }
    things += 70.89f to {
        if (shows(CASTLE_AT, CASTLE_WIDE)) {
            standing(art.castle, across(CASTLE_AT), art.castleGlow.takeIf { night }, time, size, at, shade)
            FLAGS.forEachIndexed { k, flag ->
                val x = across(CASTLE_AT + flag.x)
                if (near(x)) {
                    val place = at(x, low(flag.y))
                    wave(art.flags[k], place, VILLAGE_UNITS * size, time, k, shade)
                }
            }
            MOAT_GLINTS.forEachIndexed { k, glint ->
                val x = across(CASTLE_AT + glint.x)
                val shine = sin(time * 2.3f + k * 2.4f)
                if (shine > 0f && near(x)) {
                    val place = at(x, low(glint.y))
                    val half = 3f * shine * size
                    drawLine(
                        if (night) MoonGlint else Color.White,
                        Offset(place.x - half, place.y),
                        Offset(place.x + half, place.y),
                        strokeWidth = 0.9f * size,
                        cap = StrokeCap.Round,
                        alpha = 0.75f * shine,
                    )
                }
            }
            if (night) {
                TORCHES.forEachIndexed { k, torch ->
                    val x = across(CASTLE_AT + torch.x)
                    if (near(x)) flame(at(x, low(torch.y)), size, time, k)
                }
            }
        }
    }

    // autumn leaves turning as they fall across the ruins
    things += 101f to {
        val leaf = Path()
        LEAVES.forEachIndexed { k, one ->
            val life = (time * one.rate + one.begins) % 1f
            val x = across(one.x - 260f * life + 40f * sin(time * 2f + k))
            if (near(x)) {
                val place = at(x, low(one.y + 230f * life) + 3f * sin(time * 3f + k * 2f))
                val turn = time * 3f + k
                val dx = 2.1f * size * cos(turn)
                val dy = 1.26f * size * sin(turn)
                leaf.reset()
                leaf.moveTo(place.x + dx, place.y + dy)
                leaf.lineTo(place.x - dy * 0.6f, place.y + dx * 0.4f)
                leaf.lineTo(place.x - dx, place.y - dy)
                leaf.lineTo(place.x + dy * 0.6f, place.y - dx * 0.4f)
                leaf.close()
                drawPath(leaf, LeafColours[k % LeafColours.size], alpha = min(1f, 6f * min(life, 1f - life)))
            }
        }
    }
}

/** A flag flying from [place], its columns lifted and dropped by a wave that runs out from the pole. */
private fun DrawScope.wave(flag: ImageBitmap, place: Offset, units: Float, time: Float, turn: Int, shade: ColorFilter?) {
    val corners = FloatArray((FLAG_COLUMNS + 1) * 4)
    for (row in 0..1) {
        for (column in 0..FLAG_COLUMNS) {
            val across = flag.width * column / FLAG_COLUMNS.toFloat()
            val lift = FLAG_WAVE * column / FLAG_COLUMNS * sin(time * 8f - across * 0.2f + turn * 1.7f)
            val i = (row * (FLAG_COLUMNS + 1) + column) * 2
            corners[i] = across
            corners[i + 1] = row * flag.height + lift
        }
    }
    FlagPaint.colorFilter = shade?.asAndroidColorFilter()
    translate(place.x, place.y) {
        scale(units, units, pivot = Offset.Zero) {
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawBitmapMesh(flag.asAndroidBitmap(), FLAG_COLUMNS, 1, corners, 0, null, 0, FlagPaint)
            }
        }
    }
}

/** A torch's flame at [place], with the light it throws, never quite still. */
private fun DrawScope.flame(place: Offset, size: Float, time: Float, turn: Int) {
    val flicker = 0.8f + 0.12f * sin(time * 11f + turn * 2f) + 0.08f * sin(time * 17f + turn * PI.toFloat())
    val reach = 13f * size * flicker
    drawCircle(
        Brush.radialGradient(listOf(Color(0x99FFA040), Color.Transparent), center = place, radius = reach),
        radius = reach,
        center = place,
    )
    val high = 4.6f * size * flicker
    drawOval(Color(0xFFFF8A24), Offset(place.x - 1.3f * size, place.y - high), androidx.compose.ui.geometry.Size(2.6f * size, high + size))
    drawOval(Color(0xFFFFE08A), Offset(place.x - 0.6f * size, place.y - high * 0.6f), androidx.compose.ui.geometry.Size(1.2f * size, high * 0.6f + size * 0.6f))
}
