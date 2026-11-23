package com.elkrrai.feather.ui.brand.scenes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.elkrrai.feather.domain.habit.SquirrelVisit
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import kotlinx.coroutines.delay

/**
 * A squirrel on the ground of a picture, in front of whatever is drawn under it: one of two short scenes (see
 * [SquirrelVisit]) played from pictures laid out by a timeline. The scene starts after [startDelayMillis], plays once,
 * fades out, rests for a few seconds and plays again. With bird animations off (or reduced motion) it stands still at
 * the end of its scene instead. Decoration only.
 *
 * [groundFraction] is how far down the picture (0 to 1) the squirrel's feet stand. The scenes are drawn on a stage
 * [STAGE_ACROSS] sprite pixels wide that fills the width.
 */
@Composable
fun SquirrelScene(
    visit: SquirrelVisit,
    modifier: Modifier = Modifier,
    groundFraction: Float = 0.97f,
    startDelayMillis: Long = 0L,
) {
    if (visit == SquirrelVisit.NONE) return
    val steps = if (visit == SquirrelVisit.RUNS_IN_AND_BURIES) SQUIRREL_ONE_STEPS else SQUIRREL_TWO_STEPS
    val total = if (visit == SquirrelVisit.RUNS_IN_AND_BURIES) SQUIRREL_ONE_MILLIS else SQUIRREL_TWO_MILLIS
    val timeline = remember(visit) { Timeline(steps) }
    val resources = LocalContext.current.resources
    val sprites = remember(visit) {
        val used = timeline.spritesUsed()
        // only the pictures this scene needs are loaded
        arrayOfNulls<ImageBitmap>(SQUIRREL_SPRITE_IDS.size).also { all ->
            for (i in used) all[i] = ImageBitmap.imageResource(resources, SQUIRREL_SPRITE_IDS[i])
        }
    }
    val moving = rememberBirdMotionAllowed()
    var now by remember(visit) { mutableLongStateOf(if (moving) -1L else total.toLong()) }

    LaunchedEffect(visit, moving) {
        if (!moving) {
            now = total.toLong()
            return@LaunchedEffect
        }
        delay(startDelayMillis)
        val round = total + FADE_OUT_MILLIS + REST_MILLIS
        while (true) {
            var start = -1L
            now = 0L
            while (true) {
                val frame = withFrameNanos { it }
                if (start < 0) start = frame
                val t = (frame - start) / 1_000_000L
                if (t >= round) break
                now = t
            }
        }
    }

    Canvas(modifier.fillMaxSize().clipToBounds().clearAndSetSemantics { }) {
        if (now < 0L) return@Canvas
        val k = size.width / STAGE_ACROSS
        val originY = size.height * groundFraction - SQUIRREL_GROUND * k
        val t = now.coerceAtMost(total.toLong())
        // after the scene its last picture fades out
        val fade = if (moving && now > total) (1f - (now - total) / FADE_OUT_MILLIS.toFloat()).coerceIn(0f, 1f) else 1f
        if (fade <= 0f) return@Canvas
        drawStep(timeline, timeline.stepAt(t), sprites, k, originY, fade)
    }
}

/** The steps of a scene, with where each starts. */
private class Timeline(private val flat: IntArray) {
    private val offsets: IntArray
    private val starts: IntArray

    init {
        val o = ArrayList<Int>()
        val s = ArrayList<Int>()
        var i = 0
        var time = 0
        while (i < flat.size) {
            o.add(i)
            s.add(time)
            time += flat[i]
            i += 2 + flat[i + 1] * LAYER
        }
        offsets = o.toIntArray()
        starts = s.toIntArray()
    }

    fun stepAt(time: Long): Int {
        var lo = 0
        var hi = offsets.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (starts[mid] <= time) lo = mid else hi = mid - 1
        }
        return lo
    }

    fun layers(step: Int): Int = flat[offsets[step] + 1]

    /** Field [field] (0 sprite, 1 x, 2 y, 3 opacity percent, 4 size per mille) of layer [layer] of [step]. */
    fun value(step: Int, layer: Int, field: Int): Int = flat[offsets[step] + 2 + layer * LAYER + field]

    fun spritesUsed(): Set<Int> {
        val used = HashSet<Int>()
        for (step in offsets.indices) for (layer in 0 until layers(step)) used.add(value(step, layer, 0))
        return used
    }
}

private fun DrawScope.drawStep(timeline: Timeline, step: Int, sprites: Array<ImageBitmap?>, k: Float, originY: Float, fade: Float) {
    for (layer in 0 until timeline.layers(step)) {
        val image = sprites[timeline.value(step, layer, 0)] ?: continue
        val x = timeline.value(step, layer, 1) * k
        val y = originY + timeline.value(step, layer, 2) * k
        val opacity = timeline.value(step, layer, 3) / 100f * fade
        val grow = timeline.value(step, layer, 4) / 1000f
        val width = image.width * k * grow
        val height = image.height * k * grow
        // a changed size grows from the feet: the middle of the bottom edge stays put
        val left = x + image.width * k * (1f - grow) / 2f
        val top = y + image.height * k * (1f - grow)
        drawImage(
            image = image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(image.width, image.height),
            dstOffset = IntOffset(left.toInt(), top.toInt()),
            dstSize = IntSize(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1)),
            alpha = opacity,
            filterQuality = FilterQuality.Medium,
        )
    }
}

/** How many numbers describe one layer of a step. */
private const val LAYER = 5

/** The stage is a little wider than the scenes need, so the squirrel is smaller than the picture it stands on. */
private const val STAGE_ACROSS = 1100f

private const val FADE_OUT_MILLIS = 700
private const val REST_MILLIS = 3500
