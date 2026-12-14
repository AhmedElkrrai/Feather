package com.elkrrai.feather.ui.brand.scenes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.elkrrai.feather.ui.brand.SIDE_BOB
import com.elkrrai.feather.ui.brand.sideBeatAt
import com.elkrrai.feather.ui.brand.smoothStep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/*
 * The ninth and last stage of the Zen journey: home. A great tree on a headland, the owl's emblem and runes glowing on its
 * trunk, rides in from the right and the world comes to a stop under it. The owl settles into its nest at the end of a long
 * branch, preens, yawns, sleeps and stretches, then circles up the trunk as the view climbs with it, clears the top and flies
 * on, and the open sea comes back.
 *
 * Times here are in seconds since the world began to slow (see [homeSeconds]). Places are on the 200 unit board, [across]
 * from its left, and up from the foot of the screen, where the tree stands.
 */

/** How long the world takes to stop, and as long again to get going; and how long it stands still. */
private const val SLOW = 3f
private const val REST = 29f

/** The land's time, after the world begins to slow, at which it stands. */
internal const val HOME_STOPS = SLOW / 2f

/** How far past its place, on the board, the tree has wholly left any screen's right edge behind. */
internal const val HOME_REACH = 200f

/** How much later everything after home comes, and how long the open sea is left to itself before the round starts again. */
internal const val HOME_LOST = REST + SLOW
internal const val HOME_TAIL = 4f

/** Where the far coast's left edge stands, on the board, while the world is stopped. */
private const val COAST_AT_REST = -68f

/** The owl is drawn here, not by the scene, from when the world stops until it has flown back to its place. */
private const val OWL_AWAY = SLOW
private const val OWL_BACK = 37f

/** Board units for one pixel of the tree's picture, its size in pixels, and where it stands: the trunk left of the middle. */
private const val TREE_UNITS = 0.52f
private const val TREE_WIDE = 864f
private const val TREE_TALL = 1152f
private const val TRUNK = 425f
private const val TREE_LEFT = 26f - TRUNK * TREE_UNITS

/** The nest's top left corner in the tree's picture, its width there, and in its own picture the hollow the owl sits in. */
private val NestCorner = Offset(630f, 485f)
private const val NEST_WIDE = 140f * TREE_UNITS
private val NestHollow = Offset(575f / 1152f, 445f / 1152f)

/** How far the tree sinks as the view climbs it, and how far the view moves across to have the trunk in the middle. */
private const val CLIMB = 215f
internal const val HOME_PAN = 67f

/** How much of the climb the sea and the land behind the tree take part in: being further off, less. */
private const val FAR_SHARE = 0.45f

/** The boxes the owl's pictures are drawn in: flying seen from the side (as the scene has it), sitting, and facing us. */
private const val FLYING_BOX = 87f
private const val SITTING_BOX = 54f
private const val FACING_BOX = 70f

/** The owl as the scene is flying it: the middle of its box, its tilt, and where in a wing beat it is. */
internal class Flyer(val centre: Offset, val tilt: Float, val beat: Float)

/** When the world begins to slow, in seconds since the second stage began, on a screen whose half is [halfWidth] units. */
internal fun homeBegins(halfWidth: Float): Float = lastStretchAt(COAST_AT_REST, halfWidth) - SLOW / 2f

/** How far into the stay at home the journey is, [time] seconds after it began; below zero before it. */
internal fun homeSeconds(time: Float, boardWidth: Float, boardHeight: Float): Float {
    val halfWidth = boardWidth / (2f * sceneSize(boardHeight))
    return time % JOURNEY_SECONDS - STAGE_SECONDS - homeBegins(halfWidth)
}

/** Whether the owl is at home, and so drawn with the tree. */
internal fun homeHasOwl(h: Float): Boolean = h >= OWL_AWAY && h < OWL_BACK

/** The time the land goes by at [u] seconds: its own, but for slowing to a stop at home and getting going again. */
internal fun landTime(u: Float, begins: Float): Float {
    val x = u - begins
    val y = x - SLOW - REST
    return when {
        x <= 0f -> u
        x <= SLOW -> begins + x - x * x / (2f * SLOW)
        y <= 0f -> begins + SLOW / 2f
        y <= SLOW -> begins + SLOW / 2f + y * y / (2f * SLOW)
        else -> u - HOME_LOST
    }
}

/** How far the tree has sunk, [h] seconds into the stay: the view climbs with the owl, then settles back. */
internal fun homeLift(h: Float): Float = CLIMB * (smoothStep(20.5f, 29.5f, h) - smoothStep(32f, 38f, h))

/** How much of that the sea and the far land take part in. */
internal fun homeFarLift(h: Float): Float = FAR_SHARE * homeLift(h)

/** How far right the view has moved things, to have the trunk in its middle while the owl goes round it. */
internal fun homePan(h: Float): Float = HOME_PAN * (smoothStep(20.4f, 23.5f, h) - smoothStep(31.5f, 35f, h))

/** [drawing] stretched over a box [wide] by [tall] with its top left at [corner]. */
private fun DrawScope.boxed(
    drawing: ImageBitmap,
    corner: Offset,
    wide: Float,
    tall: Float,
    shade: ColorFilter? = null,
    alpha: Float = 1f,
) {
    scale(wide / drawing.width, tall / drawing.height, pivot = corner) {
        picture(drawing, corner.x, corner.y, 1f, shade, alpha = alpha)
    }
}

/**
 * Home as it is [h] seconds into the stay, [way] board units of land still to come before the tree stands in its place (below
 * zero once it has gone past), on a board [boardWidth] by [boardHeight] units with sizes scaled by [size]. [flyer] is the owl
 * as the scene is flying it, which home takes over and gives back; [time] keeps the runes breathing.
 */
internal fun DrawScope.drawHome(
    art: JourneyArt,
    time: Float,
    h: Float,
    way: Float,
    size: Float,
    boardWidth: Float,
    boardHeight: Float,
    flyer: Flyer,
    night: Boolean,
    shade: ColorFilter?,
) {
    val lift = homeLift(h) * size
    val pan = homePan(h)
    fun x(across: Float) = boardWidth / 2f + (across - 100f) * size

    val treeLeft = x(TREE_LEFT + way + pan)
    val wide = TREE_WIDE * TREE_UNITS * size
    val tall = TREE_TALL * TREE_UNITS * size
    val treeCorner = Offset(treeLeft, boardHeight - tall + lift)
    val treeShows = treeLeft < boardWidth && treeLeft + wide > 0f

    val nestCorner = treeCorner + NestCorner * (TREE_UNITS * size)
    val nestWide = NEST_WIDE * size
    val perch = nestCorner + NestHollow * nestWide

    // the owl's way up the trunk, round and round
    val s = ((h - 20.4f) / 9.3f).coerceIn(0f, 1f)
    val turn = PI.toFloat() + s * s * (3f - 2f * s) * 2.5f * 2f * PI.toFloat()
    val near = sin(turn)
    val circling = h >= 20.4f && h < 29.7f
    val roundX = x(TREE_LEFT + way + pan + TRUNK * TREE_UNITS - 75f * cos(turn))
    val roundY = flyer.centre.y + (25f - 75f * s + 8f * near * min(1f, 6f * s)) * size
    // it leaves the nest and joins its circle
    val off = smoothStep(20.4f, 21.4f, h)
    val spinX = perch.x + (roundX - perch.x) * off
    val spinY = perch.y - 44f * size + (roundY - perch.y + 44f * size) * off

    val owl = homeHasOwl(h)
    val beating = (h * 1.5f) % 1f

    /** The owl seen from the side with the middle of its box at [centre]; [mirrored], it flies to the left. */
    fun side(centre: Offset, beat: Float, box: Float = FLYING_BOX, tilt: Float = 0f, mirrored: Boolean = false) {
        val drawing = art.sideBeat[sideBeatAt(beat)]
        val bob = box * SIDE_BOB * sin(2f * PI.toFloat() * beat)
        rotate(tilt, pivot = centre) {
            scale(if (mirrored) -1f else 1f, 1f, pivot = centre) {
                boxed(drawing, Offset(centre.x - box / 2f, centre.y - box / 2f - bob), box, box)
            }
        }
    }

    /** Going round, the middle of the side drawing's box is a little to one side of the owl's own middle. */
    fun rounding(grow: Float) {
        val mirrored = near < 0f
        val centre = Offset(spinX + (if (mirrored) -5.2f else 5.2f) * grow * size, spinY)
        side(centre, beating, FLYING_BOX * grow, mirrored = mirrored)
    }

    // the far side of its circle is behind the tree
    if (owl && circling && near < 0f) rounding(0.82f + 0.12f * near)

    if (treeShows) {
        boxed(art.homeTree, treeCorner, wide, tall, shade)
        if (night) boxed(art.homeLamps, treeCorner, wide, tall)
        // the runes breathe, and a brighter swell climbs the trunk along with the owl
        val runes = art.homeRunes
        boxed(runes, treeCorner, wide, tall, alpha = (0.55f + 0.35f * sin(time * 2.2f)).coerceIn(0f, 1f))
        if (circling) {
            val middle = treeCorner.y + tall * (0.86f - 0.66f * s)
            val reach = 60f * size
            val whole = Rect(maxOf(0f, treeLeft), maxOf(0f, middle - reach), min(boardWidth, treeLeft + wide), min(boardHeight, middle + reach))
            if (!whole.isEmpty) {
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(whole, Paint())
                    boxed(runes, treeCorner, wide, tall)
                    drawRect(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.White, Color.Transparent),
                            startY = middle - reach,
                            endY = middle + reach,
                        ),
                        topLeft = whole.topLeft,
                        size = whole.size,
                        blendMode = BlendMode.DstIn,
                    )
                    canvas.restore()
                }
            }
        }
        val nest = art.homeNest
        boxed(nest, nestCorner, nestWide, nestWide * nest.height / nest.width, shade)
    }

    if (owl && h >= 5.8f && h < 19.6f) sitting(art, h, perch, size)

    // the near side of the nest lies over its feet
    if (treeShows) {
        val front = art.homeNestFront
        boxed(front, nestCorner, nestWide, nestWide * front.height / front.width, shade)
    }

    if (!owl) return

    /** The owl facing us on spread wings, its claws at [feet]. */
    fun facing(feet: Offset, frame: Int) {
        val box = FACING_BOX * size
        val corner = Offset(feet.x - box / 2f, feet.y - 0.855f * box)
        art.facingWings[frame].forEach { boxed(it, corner, box, box) }
        art.facingBody.forEach { boxed(it, corner, box, box) }
    }
    // lowered, curled, fanned and raised, down and up again
    val wing = FACING_BEAT[(h * 9f).toInt() % FACING_BEAT.size]

    when {
        h < 4.4f -> {
            // up and over towards the nest, from wherever the flight had it
            val k = smoothStep(3f, 4.4f, h)
            val to = Offset(perch.x - 8.8f * size, perch.y - 50f * size)
            side(
                flyer.centre + (to - flyer.centre) * k,
                if (k < 0.3f) flyer.beat else beating,
                FLYING_BOX,
                tilt = flyer.tilt * (1f - k),
            )
        }
        h < 5.8f -> {
            // it turns to face us and lets itself down on beating wings, slower the nearer it gets
            val left = 1f - (h - 4.4f) / 1.4f
            val k = 1f - left * left
            val feet = Offset(perch.x - 14f * size * (1f - k), perch.y - 24f * size * (1f - k))
            facing(feet, if (h > 5.45f) 3 else wing)
        }
        h >= 19.6f && h < 20.4f -> {
            val k = (h - 19.6f) / 0.8f
            facing(Offset(perch.x, perch.y - 40f * size * k * k), wing)
        }
        circling -> if (near >= 0f) rounding(0.94f + 0.2f * near)
        h >= 29.7f -> {
            // over the top, and back to its place in the sky
            val k = smoothStep(32f, 37f, h)
            val topX = spinX + (x(100f) - spinX) * smoothStep(29.7f, 31f, h)
            val top = Offset(topX + 5.2f * size, spinY + sin(h * PI.toFloat()) * 4f * size)
            side(
                top + (flyer.centre - top) * k,
                if (k > 0.7f) flyer.beat else beating,
                FLYING_BOX,
                tilt = flyer.tilt * k,
            )
        }
    }
}

/** The owl in its nest, [h] seconds into the stay: it looks about, preens, yawns, sleeps and stretches. */
private fun DrawScope.sitting(art: JourneyArt, h: Float, perch: Offset, size: Float) {
    val box = SITTING_BOX * size
    // it sinks into its feet as it lands, and again as it gathers itself to go
    val squash = when {
        h < 6.15f -> 0.12f * sin(PI.toFloat() * (h - 5.8f) / 0.35f)
        h >= 19.3f -> 0.12f * smoothStep(19.3f, 19.6f, h)
        else -> 0f
    }
    val asleep = h >= 12f && h < 17.2f
    val breathe = if (asleep) 0.012f * (1f - cos((h - 12f) * 2.1f)) else 0f
    val wide = box * (1f + 0.5f * squash)
    val tall = box * (1f + breathe - squash)
    val corner = Offset(perch.x - 0.478f * wide, perch.y - 0.953f * tall)
    fun drawn(drawing: ImageBitmap) = boxed(drawing, corner, wide, tall)

    when {
        h >= 7f && h < 10f -> drawn(art.preen[PREEN_STEPS[((h - 7f) / 0.34f).toInt() % PREEN_STEPS.size]])
        h >= 10f && h < 12f -> drawn(art.yawn[((h - 10f) / 0.65f).toInt().coerceAtMost(2)])
        asleep -> {
            drawn(art.asleep)
            // two z letters drifting up beside its head
            repeat(2) { k ->
                val p = (h * 0.45f + k * 0.5f) % 1f
                val x = perch.x + (12f + 8f * p) * size
                val y = perch.y - (42f + 22f * p) * size
                val side = (3f + 3f * p) * size
                val color = Color.White.copy(alpha = 0.86f * sin(PI.toFloat() * p))
                val stroke = 1.1f * size
                drawLine(color, Offset(x, y), Offset(x + side, y), stroke, StrokeCap.Round)
                drawLine(color, Offset(x + side, y), Offset(x, y + side), stroke, StrokeCap.Round)
                drawLine(color, Offset(x, y + side), Offset(x + side, y + side), stroke, StrokeCap.Round)
            }
        }
        h >= 17.2f && h < 19.3f -> drawn(art.stretch[((h - 17.2f) / 0.7f).toInt().coerceAtMost(2)])
        else -> {
            val blinks = h >= 6.4f && h < 6.65f
            art.perched.forEach { drawn(it) }
            drawn(if (blinks) art.eyesShut else art.eyesOpen)
        }
    }
}

private val PREEN_STEPS = intArrayOf(0, 1, 2, 3, 4, 3, 4, 2, 5)
private val FACING_BEAT = intArrayOf(3, 2, 1, 0, 1, 2)
