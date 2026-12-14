package com.elkrrai.feather.ui.brand.scenes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * The sixth stage of the Zen journey, the poor village: patched huts with smoking chimneys and washing on a line, hens in the
 * path, and a well where a donkey looks up at the owl and walks on. At night the windows and the lantern are lit. Times are
 * in seconds since the second stage began, as for the meadow (see [drawLand]), and as there everything comes in over the
 * right edge and leaves over the left.
 */

/** When the village comes in over the right edge, three screens of empty meadow after the forest. */
private const val VILLAGE_ENTERS = 79.47f

/** Units for one pixel of the village's two drawings, and how far under the horizon they stand. */
private const val VILLAGE_UNITS = 0.31f
private const val VILLAGE_FOOT = 102f

/** The height the drawings' pixels are counted in; what is above their rooftops has been cut away. */
private const val VILLAGE_PIXELS = 640f

private const val TREELINE_UNITS = 0.30f
private const val TREELINE_FOOT = 14f
private const val TREELINE_PACE = 24f

/** How much of the first drawing the second lies over. */
private const val WELL_OVERLAP = 20f

/** A cloth on the line: its top left corner and width in the drawing's pixels. */
private class Cloth(val x: Float, val y: Float, val wide: Float)

private val CLOTHS = listOf(Cloth(527f, 408f, 29f), Cloth(561f, 411f, 28f), Cloth(593f, 413f, 27f), Cloth(623f, 409f, 18f))

/** A lit pane: which drawing it is in (the huts or the well), and its top left corner there. */
private class Pane(val atWell: Boolean, val x: Float, val y: Float)

private val PANES = listOf(
    Pane(false, 150f, 425f), Pane(false, 719f, 421f), Pane(false, 1331f, 430f), Pane(true, 1102f, 424f), Pane(true, 640f, 415f),
)

/** The chimney tops, in the huts' pixels and in the well's. */
private val HUT_CHIMNEYS = listOf(Offset(250f, 264f), Offset(861f, 268f), Offset(1290f, 270f))
private val WELL_CHIMNEYS = listOf(Offset(250f, 264f), Offset(1255f, 265f))

private const val PUFFS = 26
private val Smoke = Color(0xFFD6CCCE)
private val NightSmoke = Color(0xFF475A73)
private val Lamp = Color(0xFFFFC45C)

private const val DONKEY_UNITS = 0.148f / 0.85f
private val DonkeyFeet = Offset(102.8f, 249f)
private const val HEN_UNITS = 0.07f / 0.4f
private val HenFeet = Offset(46.4f, 108.4f)

/** The drawings a standing hen goes through: mostly looking about, now and then pecking. */
private val PECKS = intArrayOf(0, 1, 1, 0, 2, 1)

/** A hen: where it stands (from which drawing's left, in its pixels), how low, when it takes fright, and its own rhythm. */
private class Hen(val atWell: Boolean, val x: Float, val down: Float, val runs: Float, val beat: Int)

private val HENS = listOf(
    Hen(false, 450f, 90f, 83.1f, 4),
    Hen(false, 960f, 94f, 86.9f, 5),
    Hen(true, 1030f, 92f, 103.9f, 0),
    Hen(true, 1100f, 99f, 104.12f, 1),
    Hen(true, 1180f, 88f, 104.34f, 2),
    Hen(true, 1240f, 97f, 104.56f, 3),
)

/**
 * Adds the village [u] seconds after the second stage began to [things], each with how deep it is. [edge] is the right edge
 * of the screen in the 200 unit board's terms and [speed] the land's; [time] sways the smoke and the washing; [night] lights
 * the windows.
 */
internal fun DrawScope.addVillage(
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
    // how much sooner or later than timed the village comes in on this screen, and with it all that happens in it
    val late = LAND_ENTERS + 36f * (VILLAGE_ENTERS - LAND_ENTERS) / speed - VILLAGE_ENTERS
    val now = u - late
    val since = now - VILLAGE_ENTERS
    if (since < 0f) return

    val leftEdge = 200f - edge
    val huts = edge - speed * since
    val well = huts + art.huts.width * VILLAGE_UNITS - WELL_OVERLAP

    /** Where a pixel of the huts' drawing or the well's falls. */
    fun spot(atWell: Boolean, x: Float, y: Float) =
        Offset((if (atWell) well else huts) + x * VILLAGE_UNITS, VILLAGE_FOOT - (VILLAGE_PIXELS - y) * VILLAGE_UNITS)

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

    // trees far off behind the roofs
    things += 8f to { band(art.treeline, edge - TREELINE_PACE * since, TREELINE_FOOT, TREELINE_UNITS) }

    things += 71f to {
        band(art.huts, huts, VILLAGE_FOOT, VILLAGE_UNITS)

        // the washing, swinging from the line
        CLOTHS.forEachIndexed { k, cloth ->
            val hung = spot(false, cloth.x + cloth.wide / 2f, cloth.y)
            if (hung.x > leftEdge - 10f && hung.x < edge + 10f) {
                val pivot = at(hung.x, hung.y)
                rotate(degrees = -(7f * sin(time * 3.1f + k * 1.3f) + 4f), pivot = pivot) {
                    picture(art.cloths[k], pivot.x - cloth.wide / 2f * VILLAGE_UNITS * size, pivot.y, VILLAGE_UNITS * size, shade)
                }
            }
        }

        band(art.well, well, VILLAGE_FOOT, VILLAGE_UNITS)

        if (night) {
            PANES.forEachIndexed { k, pane ->
                val corner = spot(pane.atWell, pane.x, pane.y)
                if (corner.x > leftEdge - 20f && corner.x < edge + 20f) {
                    val drawing = art.glows[k]
                    val place = at(corner.x, corner.y)
                    val center = at(corner.x + drawing.width * VILLAGE_UNITS / 2f, corner.y + drawing.height * VILLAGE_UNITS / 2f)
                    val flicker = 0.92f + 0.08f * sin(time * (5f + k) + k * 2f)
                    val reach = (if (k == PANES.lastIndex) 20f else 14f) * size
                    drawCircle(
                        Brush.radialGradient(listOf(Lamp.copy(alpha = 0.34f * flicker), Color.Transparent), center, reach),
                        reach,
                        center,
                    )
                    picture(drawing, place.x, place.y, VILLAGE_UNITS * size, null, alpha = flicker)
                }
            }
        }

        // smoke rising from the chimneys and leaning back as the village goes by
        val smoke = if (night) NightSmoke else Smoke
        val chimneys = HUT_CHIMNEYS.map { spot(false, it.x, it.y) } + WELL_CHIMNEYS.map { spot(true, it.x, it.y) }
        chimneys.forEachIndexed { k, chimney ->
            if (chimney.x > leftEdge - 20f && chimney.x < edge + 30f) {
                repeat(PUFFS) { puff ->
                    val s = puff / (PUFFS - 1f)
                    val x = chimney.x - 15f * s * s + 3.2f * s * sin(s * 8f - time * 2.2f + k * 2f)
                    val radius = 0.9f + 3.2f * s
                    // the puffs lie over one another, the wide ones more, so each is the fainter for it
                    val alpha = (105f * (1f - s) + 10f) / 255f / max(1f, 2f * radius / 1.7f)
                    drawCircle(smoke.copy(alpha = alpha), radius * size, at(x, chimney.y - 2f - 42f * s))
                }
            }
        }
    }

    // pecking about, then off in a flutter as the owl comes over
    HENS.forEach { hen ->
        things += hen.down to {
            var x = (if (hen.atWell) well else huts) + hen.x * VILLAGE_UNITS
            val gone = now - hen.runs
            val frame = when {
                gone < 0f -> PECKS[(now * 1.3f + hen.beat * 1.7f).toInt() % PECKS.size]
                gone < 1.6f -> 4 + (gone / 0.11f).toInt() % 3
                else -> (now * 1.1f + hen.beat).toInt() % 2
            }
            if (gone > 0f) x += 30f * min(gone, 1.6f)
            stand(art.hen[frame], HenFeet, x, hen.down, HEN_UNITS)
        }
    }

    // the donkey grazes by the well, raises its head, looks up at the owl, then walks on and is left behind
    things += 84f to {
        val looks = 97.6f
        val walks = 100.6f
        val x = well + 555f * VILLAGE_UNITS + 20f * (now - walks).coerceAtLeast(0f)
        val frame = when {
            now < looks -> 0
            now < looks + 0.5f -> 1
            now < looks + 1.2f -> 2
            now < walks -> 3
            else -> 4 + ((now - walks) / 0.26f).toInt() % 4
        }
        stand(art.donkey[frame], DonkeyFeet, x, 84f, DONKEY_UNITS)
    }
}
