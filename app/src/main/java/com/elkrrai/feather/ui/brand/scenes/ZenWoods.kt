package com.elkrrai.feather.ui.brand.scenes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/*
 * The fourth stage of the Zen journey, a few trees: single trees go by over the meadow, a doe and her fawn graze under an
 * oak, look up and bound a few steps, and butterflies rise by a tree in blossom. Times are in seconds since the second stage
 * began, as for the meadow (see [drawLand]), and as there everything comes in over the right edge and leaves over the left.
 */

/** A tree: which drawing, how deep in the meadow it stands, when it comes in, and whether it is turned round. */
private class Tree(val kind: Int, val deep: Float, val enters: Float, val turned: Boolean = false)

private const val OAK = 0
private const val BIRCH = 1
private const val PINE = 2
private const val BLOSSOM = 3

private val TREES = listOf(
    Tree(PINE, 14f, 25f),
    Tree(BIRCH, 38f, 26.6f),
    Tree(OAK, 52f, 29.4f),
    Tree(PINE, 24f, 31.6f, turned = true),
    Tree(BIRCH, 12f, 33f, turned = true),
    Tree(BLOSSOM, 66f, 34.2f),
    Tree(OAK, 18f, 35.8f, turned = true),
    Tree(BIRCH, 80f, 37.6f),
)

/** The oak the deer graze under, and the tree the butterflies rise by. */
private const val DEER_TREE = 2
private const val BUTTERFLY_TREE = 5

/** Where the foot of each tree is in its drawing: oak, birch, pine, blossom. */
internal val TreeFeet = listOf(Offset(315f, 953f), Offset(274f, 960f), Offset(238f, 973f), Offset(312f, 954f))

/** Units for one pixel of a tree standing at the very front; farther ones are smaller. */
private const val TREE_UNITS = 0.18f / 0.8f

private fun treeUnits(deep: Float) = TREE_UNITS * (0.35f + 0.65f * deep / 100f)

private const val DOE_UNITS = 0.12f / 0.7f
private val DoeFeet = Offset(120f, 200f)
private const val FAWN_UNITS = 0.075f / 0.5f
private val FawnFeet = Offset(86f, 141.5f)
private const val BUTTERFLY_UNITS = 0.028f / 0.25f
private val ButterflyPlace = Offset(48f, 50f)

/** A butterfly: how deep in the meadow it starts, and how far to the side of its tree. */
private class Butterfly(val deep: Float, val beside: Float)

private val BUTTERFLIES = listOf(
    Butterfly(86f, -16f), Butterfly(78f, 8f), Butterfly(92f, 20f), Butterfly(74f, -28f),
    Butterfly(96f, 30f), Butterfly(82f, -6f), Butterfly(90f, 40f),
)

/** By this long after the second stage began, the few trees and their animals have all gone by. */
private const val WOODS_GONE = 65f

/** The pace over the ground that the stage is timed by; a wider screen passes by faster and is timed to match. */
private const val TIMED_PACE = 36f

/**
 * The trees, the deer, the butterflies, and the forest and village after them [u] seconds after the second stage began, the land going by at [speed]; [time]
 * sways the trees. [edge] is the right edge of the screen in the 200 unit board's terms.
 */
internal fun DrawScope.drawWoods(
    art: JourneyArt,
    time: Float,
    u: Float,
    size: Float,
    edge: Float,
    speed: Float,
    horizon: Float,
    at: (Float, Float) -> Offset,
    shade: ColorFilter?,
) {
    // when a thing timed to come in at [enters] does so on this screen: at the same place in the meadow
    fun comes(enters: Float) = LAND_ENTERS + TIMED_PACE * (enters - LAND_ENTERS) / speed

    // where the foot of a tree is: the far ones go by a little slower than the ground
    fun across(tree: Tree): Float {
        val pace = min(1f, 0.7f + 0.6f * tree.deep / 100f)
        return edge + 420f * treeUnits(tree.deep) * 0.8f - pace * speed * (u - comes(tree.enters))
    }

    val left = 200f - edge
    fun stand(drawing: ImageBitmap, feet: Offset, x: Float, down: Float, units: Float) {
        val place = at(x, down)
        picture(drawing, place.x - feet.x * units * size, place.y - feet.y * units * size, units * size, shade)
    }

    // (how deep, how to draw it), the farthest drawn first
    val things = ArrayList<Pair<Float, () -> Unit>>(TREES.size + BUTTERFLIES.size + 2)

    if (u < WOODS_GONE) TREES.forEachIndexed { i, tree ->
        val x = across(tree)
        val drawing = art.trees[tree.kind]
        val feet = TreeFeet[tree.kind]
        val units = treeUnits(tree.deep)
        val reach = drawing.width * units
        if (x - reach < edge && x + reach > left) {
            things += tree.deep to {
                val foot = at(x, tree.deep)
                rotate(degrees = 0.8f * sin(time * 1.7f + i * 2f), pivot = foot) {
                    scale(scaleX = if (tree.turned) -1f else 1f, scaleY = 1f, pivot = foot) {
                        stand(drawing, feet, x, tree.deep, units)
                    }
                }
            }
        }
    }

    // grazing, then head up, a look round, a few bounds ahead, and grazing again as the ground takes them back
    val oak = across(TREES[DEER_TREE])
    val late = comes(TREES[DEER_TREE].enters) - TREES[DEER_TREE].enters
    fun deer(drawings: List<ImageBitmap>, feet: Offset, units: Float, from: Float, deep: Float, looks: Float, goes: Float) {
        val now = u - late
        val bounded = (now - goes).coerceIn(0f, 1.5f)
        val x = from + 70f * bounded
        if (x > edge + 40f || x < left - 30f) return
        var frame = 0
        var lift = 0f
        if (now >= goes + 1.5f) {
            frame = if (now < goes + 2.3f) 1 else 0
        } else if (now >= goes) {
            val p = ((now - goes) / 0.6f) % 1f
            frame = 4 + (p * 4f).toInt()
            lift = 7f * sin(PI.toFloat() * p)
        } else if (now >= looks) {
            frame = if (now < looks + 0.3f) 1 else if (now < looks + 0.8f) 2 else 3
        }
        stand(drawings[frame], feet, x, deep - lift, units * (0.7f + 0.5f * deep / 100f))
    }
    things += 60f to { deer(art.doe, DoeFeet, DOE_UNITS, oak + 24f, 60f, looks = 32.3f, goes = 33.9f) }
    things += 72f to { deer(art.fawn, FawnFeet, FAWN_UNITS, oak - 6f, 72f, looks = 32.6f, goes = 34.2f) }

    // resting in the grass by the blossom, then up and away, falling behind
    val blossom = TREES[BUTTERFLY_TREE]
    val start = edge + 420f * treeUnits(blossom.deep) * 0.8f
    val since = u - comes(blossom.enters)
    BUTTERFLIES.forEachIndexed { k, butterfly ->
        var x = start + butterfly.beside - speed * since
        var down = butterfly.deep - 6f
        var frame = 0
        val gone = since - (2.1f + 0.22f * k)
        if (gone >= 0f) {
            x += (8f + 4f * (k % 3)) * gone + 5f * sin(gone * 5f + k)
            val climbing = min(gone, 2.2f)
            down -= (26f + 3f * k) * climbing - 3f * climbing * climbing + 6f * sin(gone * 8f + k * 2f) * min(1f, gone)
            frame = (gone / 0.09f + k).toInt() % 4
        }
        if (x > left - 20f && x < edge + 30f) {
            // the first four drawings are one butterfly's wing beat, the rest another's
            things += butterfly.deep to { stand(art.butterfly[frame + 4 * (k % 2)], ButterflyPlace, x, down, BUTTERFLY_UNITS) }
        }
    }

    addForest(things, art, time, u, size, edge, speed, horizon, at, shade, night = shade != null)

    addVillage(things, art, time, u, size, edge, speed, horizon, at, shade, night = shade != null)

    things.sortBy { it.first }
    things.forEach { it.second() }
}
