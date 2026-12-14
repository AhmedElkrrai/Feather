package com.elkrrai.feather.feature.habits

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.elkrrai.feather.R
import com.elkrrai.feather.ui.theme.DayPhase
import com.elkrrai.feather.ui.theme.Season
import com.elkrrai.feather.ui.theme.rememberSeason
import com.elkrrai.feather.ui.theme.rememberSnow
import com.elkrrai.feather.ui.today.dayPhaseFor
import java.time.LocalTime
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** The colours of the tree page's sky by day: its top, down by the ground, and the ground itself. */
internal data class DaySkyColors(val top: Color, val bottom: Color, val ground: Color, val hour: Float)

/** How far down the page the sun stands, as a share of the page's height. */
internal const val SUN_DOWN = 100f / 540f

/** How far across the sun stands, as a share of the width: to the right in the morning, overhead at midday, left toward evening. */
internal fun sunAcross(hour: Float): Float {
    val lean = ((hour - 5f) / 15f).coerceIn(0f, 1f) * 2f - 1f
    return (100f - 70f * lean) / 200f
}

/** How wide the sun is with its rays, in the units of the 300 wide drawing. */
private const val SUN_ACROSS_UNITS = 120f

private val SunGlow = Color(0xFFFFF0BD)

/** Writing on the pale ground of a day sky. */
internal val DayGroundInk = Color(0xFF14303D)

/**
 * The sky behind a habit's tree by day, or null when there is none: at night the page keeps its dark with the stars, and a
 * light page reads as day already. The colours go by the season, and are warm near the ground at dawn and dusk.
 */
@Composable
internal fun rememberDaySky(lightPage: Boolean): DaySkyColors? {
    val night = rememberNight()
    val debuggable = rememberDebuggable()
    var hour by remember { mutableFloatStateOf(currentHour()) }
    LaunchedEffect(debuggable) {
        while (true) {
            hour = currentHour()
            delay(if (debuggable) 1_000L else 60_000L)
        }
    }
    val season = rememberSeason()
    val snow = rememberSnow()
    if (lightPage || night) return null

    val (top, bottom, ground) = when {
        snow != null -> Triple(Color(0xFF3A5A72), Color(0xFF8CA9BB), Color(0xFFC5D6E1))
        season == Season.Autumn -> Triple(Color(0xFF486580), Color(0xFFC3B7A2), Color(0xFFC2A478))
        season == Season.Spring -> Triple(Color(0xFF2F6894), Color(0xFF9CCBE0), Color(0xFFA9C39A))
        else -> Triple(Color(0xFF28618F), Color(0xFF93C4E2), Color(0xFF9DB98A))
    }
    return when (dayPhaseFor(LocalTime.of(hour.toInt().coerceIn(0, 23), 0))) {
        DayPhase.Dawn -> DaySkyColors(top, Color(0xFFE3B49C), ground, hour)
        DayPhase.Dusk -> DaySkyColors(Color(0xFF454873), Color(0xFFD39673), ground, hour)
        else -> DaySkyColors(top, bottom, ground, hour)
    }
}

/**
 * The whole page by day: the sky, a big soft sun (the summer's shaft of light comes from it, see [sunAcross]), two faint
 * clouds, and the ground. [groundY] is the growing tree's ground line and
 * [farY] that of the farthest finished tree behind it, both in this picture's pixels; not a number before the tree is placed,
 * and [farY] also when there is no finished tree. The ground is one piece from the farthest tree down, so no tree stands apart.
 */
@Composable
internal fun DaySkyBackground(sky: DaySkyColors, groundY: () -> Float, farY: () -> Float, modifier: Modifier = Modifier) {
    // the app's one sun: its warm one by dawn and dusk
    val low = dayPhaseFor(LocalTime.of(sky.hour.toInt().coerceIn(0, 23), 0)).let { it == DayPhase.Dawn || it == DayPhase.Dusk }
    val picture = ImageBitmap.imageResource(if (low) R.drawable.sun_dusk else R.drawable.sun_day)
    Canvas(modifier) {
        // the units of a 300 wide drawing, 540 high
        val u = size.width / 300f
        val v = size.height / 540f
        drawRect(Brush.verticalGradient(listOf(sky.top, sky.bottom)))

        val sun = Offset(sunAcross(sky.hour) * size.width, SUN_DOWN * size.height)
        val glow = Brush.radialGradient(
            0f to SunGlow.copy(alpha = 0.55f),
            0.45f to SunGlow.copy(alpha = 0.45f),
            1f to SunGlow.copy(alpha = 0f),
            center = sun,
            radius = 80f * u,
        )
        drawCircle(glow, radius = 80f * u, center = sun)
        val across = SUN_ACROSS_UNITS * u
        drawImage(
            picture,
            dstOffset = IntOffset((sun.x - across / 2f).roundToInt(), (sun.y - across / 2f).roundToInt()),
            dstSize = IntSize(across.roundToInt(), across.roundToInt()),
            filterQuality = FilterQuality.High,
        )

        val cloud = Color.White.copy(alpha = 0.2f)
        fun puff(x: Float, y: Float, rx: Float, ry: Float) =
            drawOval(cloud, topLeft = Offset((x - rx) * u, y * v - ry * u), size = Size(2f * rx * u, 2f * ry * u))
        puff(68f, 128f, 44f, 13f)
        puff(92f, 117f, 26f, 15f)
        puff(236f, 162f, 38f, 11f)
        puff(219f, 153f, 20f, 12f)

        // the far ground, a little paler, its top above every far tree's feet; the near ground lies over its lower part
        val far = farY()
        if (!far.isNaN()) {
            val rise = Path().apply {
                moveTo(0f, far - 10f * u)
                quadraticTo(75f * u, far - 26f * u, 150f * u, far - 9f * u)
                quadraticTo(225f * u, far - 22f * u, size.width, far - 12f * u)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(rise, lerp(sky.ground, sky.bottom, 0.35f))
        }

        val line = groundY()
        val g = if (line.isNaN()) size.height * 0.8f else line
        val hill = Path().apply {
            moveTo(0f, g - 8f * u)
            quadraticTo(80f * u, g - 30f * u, 160f * u, g - 10f * u)
            quadraticTo(240f * u, g + 10f * u, size.width, g - 18f * u)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(hill, sky.ground)
    }
}
