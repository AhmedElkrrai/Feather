package com.elkrrai.feather.feature.tasklist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.elkrrai.feather.R
import kotlin.random.Random
import kotlinx.coroutines.delay

/**
 * How much larger than the sitting picture the canvas of every frame is, with room above for a hop and beside for the
 * wings. The sitting chick is at the bottom middle of it, [CHICK_FRAME_FOOT] of the canvas's height above its lower edge.
 */
internal const val CHICK_FRAME_SCALE = 1.4f
internal const val CHICK_FRAME_FOOT = 4f / 280f

/** A move of the chick: its pictures in order, each with the time it is held. */
private class ChickMove(vararg val frames: Pair<Int, Long>)

private val Hop = ChickMove(
    R.drawable.chick_hop_1 to 200L,
    R.drawable.chick_hop_2 to 280L,
    R.drawable.chick_hop_3 to 220L,
)

private val Flutter = ChickMove(
    R.drawable.chick_flutter_1 to 130L,
    R.drawable.chick_flutter_2 to 170L,
    R.drawable.chick_flutter_3 to 130L,
    R.drawable.chick_flutter_2 to 170L,
    R.drawable.chick_flutter_3 to 130L,
    R.drawable.chick_flutter_1 to 130L,
)

private val Chirp = ChickMove(
    R.drawable.chick_chirp_1 to 200L,
    R.drawable.chick_chirp_2 to 350L,
    R.drawable.chick_chirp_1 to 180L,
    R.drawable.chick_chirp_2 to 350L,
    R.drawable.chick_chirp_3 to 600L,
)

private val Blink = ChickMove(
    R.drawable.chick_blink_1 to 70L,
    R.drawable.chick_blink_2 to 110L,
    R.drawable.chick_blink_1 to 70L,
)

private val Moves = listOf(Hop, Flutter, Chirp)

/**
 * The picture an awake chick shows while it blinks or moves, or null while it just sits. It blinks every few seconds and
 * now and then does one of its moves, all of them in a random order before any comes again. Nothing happens unless
 * [active], or while the screen is not in front.
 */
@Composable
internal fun rememberChickFrame(active: Boolean): State<Int?> {
    val frame = remember { mutableStateOf<Int?>(null) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(active, owner) {
        frame.value = null
        if (!active) return@LaunchedEffect
        suspend fun play(move: ChickMove) {
            for ((picture, millis) in move.frames) {
                frame.value = picture
                delay(millis)
            }
            frame.value = null
        }
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            frame.value = null
            val left = ArrayDeque<ChickMove>()
            var last: ChickMove? = null
            while (true) {
                // sitting: a blink now and then, until it is time to move
                var wait = Random.nextLong(5_000, 8_001)
                var blinkIn = 1_200L
                while (wait > blinkIn) {
                    delay(blinkIn)
                    play(Blink)
                    wait -= blinkIn
                    blinkIn = Random.nextLong(2_000, 3_001)
                }
                delay(wait)
                if (left.isEmpty()) {
                    left.addAll(Moves.shuffled())
                    // not the same move twice in a row where one round meets the next
                    if (left.first() === last) left.addLast(left.removeFirst())
                }
                val move = left.removeFirst()
                last = move
                play(move)
            }
        }
    }
    return frame
}
