package com.elkrrai.feather.ui.brand.scenes

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.elkrrai.feather.R
import com.elkrrai.feather.ui.brand.rememberAmbientPhase
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The empty Completed view: a hungry owl with a thought of berries. It breathes and blinks, now once, now twice, while the
 * thought bobs over it and the berries glow. All its layers are cut from one drawing, so they share one box.
 */

/** The layers' box in the drawing's pixels, and how far down it the owl's feet are. */
private const val BOX_WIDE = 775f
private const val BOX_TALL = 860f
private const val FEET = 850f / BOX_TALL

/** How tall the picture is for each unit of its width. */
internal const val HUNGRY_OWL_SHAPE = BOX_TALL / BOX_WIDE

private const val ROUND_SECONDS = 5f
private const val BLINK_FRAMES_PER_SECOND = 20f
private const val BREATH = 0.012f
private const val BOB = 0.0156f

/** The frames of a round in which the eyes are half shut, and shut. */
private val HALF_SHUT = setOf(30, 33, 78, 80, 83, 85)
private val SHUT = setOf(31, 32, 79, 84)

@Composable
internal fun HungryOwlScene(size: Dp, modifier: Modifier = Modifier) = SceneFrame(size, modifier, height = size * HUNGRY_OWL_SHAPE) {
    val moving = rememberBirdMotionAllowed()
    val phase = rememberAmbientPhase((ROUND_SECONDS * 1000).toInt(), enabled = moving)
    fun seconds() = if (moving) phase.value * ROUND_SECONDS else 0f
    fun frame() = (seconds() * BLINK_FRAMES_PER_SECOND).roundToInt()
    fun wave(period: Float, shift: Float = 0f) = sin(2f * PI.toFloat() * seconds() / period + shift)

    // the owl swells a little with each breath, standing where it stands
    fun breathing(alpha: () -> Float = { 1f }) = Modifier.fillMaxSize().graphicsLayer {
        transformOrigin = TransformOrigin(0.5f, FEET)
        scaleY = 1f + BREATH * (1f - cos(2f * PI.toFloat() * seconds() / 2.5f)) / 2f
        this.alpha = alpha()
    }

    fun bobbing(alpha: () -> Float = { 1f }) = Modifier.fillMaxSize().graphicsLayer {
        translationY = if (moving) wave(2.5f, 1.3f) * BOB * this.size.width else 0f
        this.alpha = alpha()
    }

    @Composable
    fun layer(drawable: Int, modifier: Modifier) =
        Image(painterResource(drawable), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = modifier)

    layer(R.drawable.hungry_owl, breathing())
    // the eyelids stay loaded and are shown in their frames, so a blink never waits for a picture
    layer(R.drawable.hungry_owl_half, breathing { if (frame() in HALF_SHUT) 1f else 0f })
    layer(R.drawable.hungry_owl_shut, breathing { if (frame() in SHUT) 1f else 0f })
    layer(R.drawable.hungry_thought, bobbing())
    layer(R.drawable.hungry_thought_glow, bobbing { 0.5f + 0.5f * wave(1.25f) })
}
