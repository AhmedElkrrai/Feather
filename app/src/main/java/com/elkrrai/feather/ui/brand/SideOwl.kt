package com.elkrrai.feather.ui.brand

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import com.elkrrai.feather.R
import kotlin.math.PI
import kotlin.math.sin

/**
 * The owl in flight seen from the side, facing right: six drawings of one wing beat (`owl_side_beat_1` to `6`), each
 * the whole owl on the same artboard with its head and body in one place.
 *
 * [beat] says where in a beat the owl is, 0 to 1: at 0 its wings are level, as it glides; then they go down, through
 * the bottom, up over the top and back to level. The owl rises a little with its wings down and sinks with them up.
 * [beat] is read while drawing, so a beating owl is not recomposed.
 */
@Composable
internal fun SideOwlFlight(beat: () -> Float, modifier: Modifier = Modifier) {
    val drawings = BeatDrawings.map { painterResource(it.first) }
    Canvas(modifier.fillMaxSize()) {
        val phase = beat()
        translate(top = -size.height * SIDE_BOB * sin(2f * PI.toFloat() * phase)) {
            with(drawings[sideBeatAt(phase)]) { draw(size) }
        }
    }
}

/** The drawings in the order of a beat that starts at level wings, each with its share of it: quick going down, slower up. */
internal val BeatDrawings = listOf(
    R.drawable.owl_side_beat_3 to 70,
    R.drawable.owl_side_beat_4 to 90,
    R.drawable.owl_side_beat_5 to 100,
    R.drawable.owl_side_beat_6 to 100,
    R.drawable.owl_side_beat_1 to 90,
    R.drawable.owl_side_beat_2 to 70,
)

private val BeatShares = BeatDrawings.sumOf { it.second }

/** Which of [BeatDrawings] shows at [phase] of a beat. */
internal fun sideBeatAt(phase: Float): Int {
    var passed = 0
    for (index in BeatDrawings.indices) {
        passed += BeatDrawings[index].second
        if (phase * BeatShares < passed) return index
    }
    return 0
}

/** How far the owl rises and sinks with each beat, as a share of its height. */
internal const val SIDE_BOB = 0.02f
