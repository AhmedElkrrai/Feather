package com.elkrrai.feather.ui.brand.scenes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.elkrrai.feather.feature.habits.UnitSparkle
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private val StarLight = Color(0xFFEAF2FF)

/** One round of the stars' sparkling, in seconds: gentle, as in the menu. */
private const val SPARKLE_SECONDS = 16f

/** How many square units of sky there are to a star, as a rule. */
private const val SKY_PER_STAR = 800f

/**
 * The stars of a stretch of night sky [width] by [height] units with its top left at [from], each brightening and dimming at its own pace, one in five a four-ray
 * sparkle that flares; none within [clear] units of the moon at [moon]. [time] is in seconds: held at zero, they hold still.
 * [seed] sets where they fall, and there is one to each [perStar] square units.
 */
internal fun DrawScope.drawNightStars(
    width: Float,
    height: Float,
    time: Float,
    moon: Offset,
    clear: Float,
    from: Offset = Offset.Zero,
    seed: Int = 7,
    perStar: Float = SKY_PER_STAR,
) {
    val random = Random(seed)
    val count = (width * height / perStar).toInt().coerceIn(24, 110)
    repeat(count) { star ->
        val x = from.x + 4f + random.nextFloat() * (width - 8f)
        val y = from.y + 5f + random.nextFloat() * (height - 10f)
        val radius = 0.35f + random.nextFloat() * 0.5f
        val alpha = 0.43f + random.nextFloat() * 0.47f
        val spare = random.nextFloat()
        if (hypot(x - moon.x, y - moon.y) < clear) return@repeat
        // whole turns a round, so that it never jumps
        val wave = 0.5f + 0.5f * sin(2f * PI.toFloat() * ((1 + star % 2) * time / SPARKLE_SECONDS + spare))
        val at = Offset(x, y)
        if (star % 5 == 0) {
            val flare = wave * wave
            val reach = 2f + 1.1f * flare
            drawCircle(StarLight.copy(alpha = 0.06f + 0.1f * flare), reach * 0.9f, at)
            withTransform({
                translate(x, y)
                scale(reach, reach, pivot = Offset.Zero)
            }) {
                drawPath(UnitSparkle, StarLight.copy(alpha = 0.5f + 0.4f * flare))
            }
            drawCircle(StarLight.copy(alpha = 0.7f + 0.3f * wave), radius, at)
        } else {
            val strength = alpha * (0.6f + 0.4f * wave)
            drawCircle(StarLight.copy(alpha = strength * 0.2f), radius * 2.4f, at)
            drawCircle(StarLight.copy(alpha = strength), radius, at)
        }
    }
}
