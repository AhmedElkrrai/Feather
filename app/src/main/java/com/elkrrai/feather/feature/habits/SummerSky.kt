package com.elkrrai.feather.feature.habits

import android.content.pm.ApplicationInfo
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import com.elkrrai.feather.ui.theme.DayPhase
import com.elkrrai.feather.ui.theme.DebugSeason
import com.elkrrai.feather.ui.theme.Season
import com.elkrrai.feather.ui.theme.seasonFor
import com.elkrrai.feather.ui.theme.snowFor
import com.elkrrai.feather.ui.today.dayPhaseFor
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val TAU = (2.0 * PI).toFloat()

/** How long the sky stays quiet between two happenings of a tree page (a gust, a shower, a rainbow, a shooting star, the owl, a flare, lightning). */
internal const val EVENT_QUIET_MIN_MILLIS = 10_000L
internal const val EVENT_QUIET_MAX_MILLIS = 20_000L

/** The slow movement of the sky (the sun's breathing, the bees, the stars, the fireflies) goes round once in this long; all of it joins up. */
private const val SKY_MILLIS = 36_000

/** A summer shower: it fades in, rains, and fades out, and what follows after (the rainbow) is timed from its start. */
private const val SHOWER_MILLIS = 8_500
private const val SHOWER_RISE = 1_500f
private const val SHOWER_HOLD = 5_000f
private const val SHOWER_FALL = 2_000f
private const val SHOWER_SECONDS = SHOWER_MILLIS / 1000f

/** The rainbow starts when the rain is at its fullest and lingers after it. */
private const val RAINBOW_DELAY = 5_000L
private const val RAINBOW_MILLIS = 10_200
private const val RAINBOW_RISE = 2_200f
private const val RAINBOW_HOLD = 5_000f
private const val RAINBOW_FALL = 3_000f

private const val STAR_MILLIS = 900

private val Rainbow = listOf(Color(0xFFE24B4A), Color(0xFFEF9F27), Color(0xFFF2D35E), Color(0xFF639922), Color(0xFF378ADD), Color(0xFF7F77DD))
private val ShaftDark = Color(0xFFFFE9A8)
private val ShaftLight = Color(0xFFFFD36A)
private val RainDark = Color(0xFFB4CCEE)
private val RainLight = Color(0xFF7F9BC8)
private val StarWhite = Color(0xFFEAF2FF)
private val FireflyDark = Color(0xFFF2D35E)
private val FireflyLight = Color(0xFFD9A000)
private val WingPale = Color(0xFFEAF2FF)
private val BeeYellow = Color(0xFFF2C230)
private val BeeStripe = Color(0xFF2C2C2A)

private class Drop(val x: Float, val y: Float, val speed: Float, val length: Float, val strength: Float)
private class Firefly(val x: Float, val y: Float, val phase: Float)

/** A star: where it is (0 to 1 across, and 0 to 1 down the upper part of the sky), how big (0 to 1), whether it is one of the few bright sparkles, and when it twinkles. */
private class Star(val x: Float, val y: Float, val size: Float, val sparkle: Boolean, val phase: Float)

/** [count] stars at random places, none too close to another, so they scatter and do not fall into rows or columns. */
private fun scatterStars(seed: Int, count: Int): List<Star> {
    val random = Random(seed + 41)
    val stars = mutableListOf<Star>()
    var tries = 0
    while (stars.size < count && tries < 2_000) {
        tries++
        val x = random.nextFloat()
        val y = random.nextFloat()
        // the sky is taller than it is wide, so a step down counts for more than a step across
        if (stars.any { s -> (s.x - x) * (s.x - x) + (s.y - y) * (s.y - y) * 2.25f * 0.33f < 0.0049f }) continue
        stars += Star(x, y, random.nextFloat(), random.nextFloat() > 0.9f, random.nextFloat())
    }
    return stars
}

/** Whether this app is a debug build, which shows the events of the sky often so they can be looked at. */
@Composable
internal fun rememberDebuggable(): Boolean {
    val context = LocalContext.current
    return remember(context) { (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0 }
}

/** The hour of the day, with the minutes as a fraction; a debug build can pick one in Settings. */
internal fun currentHour(): Float = DebugSeason.hour.value ?: LocalTime.now().let { it.hour + it.minute / 60f }

/** The hour the sky turns to night in autumn and winter, when it is dark early. */
private const val EARLY_NIGHT_HOUR = 18

/** Night is the header's night phase; in autumn and winter it also starts earlier, at [EARLY_NIGHT_HOUR]. */
private fun isNight(hour: Float): Boolean {
    val at = hour.toInt().coerceIn(0, 23)
    if (dayPhaseFor(LocalTime.of(at, 0)) == DayPhase.Night) return true
    // the season the page shows, which a debug build can pick
    val today = LocalDate.now()
    val date = DebugSeason.month.value?.let { today.withDayOfMonth(1).withMonth(it.value) } ?: today
    val darkEarly = seasonFor(date) == Season.Autumn || snowFor(date) != null
    return darkEarly && at >= EARLY_NIGHT_HOUR
}

/** How strong something is [progress] of the way through [total] milliseconds: up over [rise], full for [hold], down over [fall]. */
private fun envelope(progress: Float, total: Float, rise: Float, hold: Float, fall: Float): Float {
    val at = progress * total
    return when {
        at < rise -> at / rise
        at < rise + hold -> 1f
        at < rise + hold + fall -> 1f - (at - rise - hold) / fall
        else -> 0f
    }
}

/** The summer sky: whether it is night, the slow round of everything that moves in it, and the three things that happen now and then. */
@Stable
internal class SummerSky {
    var phase: State<Float> = mutableFloatStateOf(0.37f)
    val shower = Animatable(0f)
    val rainbow = Animatable(0f)
    val star = Animatable(0f)
    var starSeed by mutableIntStateOf(0)
    var night by mutableStateOf(false)
    var hour by mutableFloatStateOf(12f)
}

/**
 * By day, soft sun, bees, now and then a light shower with a rainbow after it; by night, fireflies, a few stars and a shooting
 * star now and then. Both come ten to twenty seconds apart while the page is open.
 * With reduced motion, bird animations off or a struggling phone nothing happens: the picture hangs still.
 */
@Composable
internal fun rememberSummerSky(enabled: Boolean): SummerSky {
    val sky = remember { SummerSky() }
    val moving = rememberBirdMotionAllowed()
    val debuggable = rememberDebuggable()
    sky.phase = if (moving) {
        rememberInfiniteTransition(label = "summer").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SKY_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "summerPhase",
        )
    } else {
        remember { mutableFloatStateOf(0.37f) }
    }
    LaunchedEffect(enabled, debuggable) {
        if (!enabled) return@LaunchedEffect
        while (true) {
            sky.hour = currentHour()
            sky.night = isNight(sky.hour)
            delay(if (debuggable) 1_000L else 60_000L)
        }
    }
    LaunchedEffect(enabled, moving) {
        if (!enabled || !moving) return@LaunchedEffect
        val random = Random(System.nanoTime())
        while (true) {
            delay(random.nextLong(EVENT_QUIET_MIN_MILLIS, EVENT_QUIET_MAX_MILLIS))
            if (sky.night) continue
            sky.shower.snapTo(0f)
            coroutineScope {
                launch {
                    delay(RAINBOW_DELAY)
                    sky.rainbow.snapTo(0f)
                    sky.rainbow.animateTo(1f, tween(RAINBOW_MILLIS, easing = LinearEasing))
                    sky.rainbow.snapTo(0f)
                }
                sky.shower.animateTo(1f, tween(SHOWER_MILLIS, easing = LinearEasing))
            }
            sky.shower.snapTo(0f)
        }
    }
    LaunchedEffect(enabled, moving) {
        if (!enabled || !moving) return@LaunchedEffect
        val random = Random(System.nanoTime() + 1)
        while (true) {
            delay(random.nextLong(EVENT_QUIET_MIN_MILLIS, EVENT_QUIET_MAX_MILLIS))
            if (!sky.night) continue
            sky.starSeed = random.nextInt()
            sky.star.snapTo(0f)
            sky.star.animateTo(1f, tween(STAR_MILLIS, easing = LinearEasing))
            sky.star.snapTo(0f)
        }
    }
    return sky
}

/** The sky of spring: now and then a rainbow, ten to twenty seconds apart while the page is open. Still with reduced motion, bird animations off or a struggling phone. */
@Stable
internal class SpringSky {
    val rainbow = Animatable(0f)
}

@Composable
internal fun rememberSpringSky(enabled: Boolean): SpringSky {
    val sky = remember { SpringSky() }
    val moving = rememberBirdMotionAllowed()
    LaunchedEffect(enabled, moving) {
        if (!enabled || !moving) return@LaunchedEffect
        val random = Random(System.nanoTime() + 2)
        while (true) {
            delay(random.nextLong(EVENT_QUIET_MIN_MILLIS, EVENT_QUIET_MAX_MILLIS))
            sky.rainbow.snapTo(0f)
            sky.rainbow.animateTo(1f, tween(RAINBOW_MILLIS, easing = LinearEasing))
            sky.rainbow.snapTo(0f)
        }
    }
    return sky
}

/** The rainbow behind the spring tree. */
@Composable
internal fun SpringBackdrop(sky: SpringSky, modifier: Modifier = Modifier) {
    Canvas(modifier.graphicsLayer()) {
        drawRainbow(envelope(sky.rainbow.value, RAINBOW_MILLIS.toFloat(), RAINBOW_RISE, RAINBOW_HOLD, RAINBOW_FALL))
    }
}

/** What is behind the tree: the rainbow and the one big sun shaft by day, the shooting star by night. */
@Composable
internal fun SummerBackdrop(
    sky: SummerSky,
    seed: Int,
    lightPage: Boolean,
    modifier: Modifier = Modifier,
    /** Where the page's sun is, down from the top of this picture (above it, so less than 0); null when the page draws no sun. */
    sunY: (() -> Float)? = null,
) {
    Canvas(modifier.graphicsLayer()) {
        val p = sky.phase.value
        if (!sky.night) {
            val rain = envelope(sky.shower.value, SHOWER_MILLIS.toFloat(), SHOWER_RISE, SHOWER_HOLD, SHOWER_FALL)
            drawRainbow(envelope(sky.rainbow.value, RAINBOW_MILLIS.toFloat(), RAINBOW_RISE, RAINBOW_HOLD, RAINBOW_FALL))
            drawShaft(p, rain, lightPage, sky.hour, sunY?.invoke())
        } else if (!lightPage) {
            // white would not show on a light page
            drawShootingStar(sky.starSeed, sky.star.value)
        }
    }
}

/** What is in front of the tree: the bees and the rain by day, the fireflies by night. */
@Composable
internal fun SummerAir(sky: SummerSky, seed: Int, lightPage: Boolean, modifier: Modifier = Modifier) {
    val drops = remember(seed) {
        val random = Random(seed + 21)
        List(14) { Drop(random.nextFloat(), random.nextFloat(), 0.5f + random.nextFloat() * 0.23f, 0.017f + random.nextFloat() * 0.013f, 0.6f + random.nextFloat() * 0.4f) }
    }
    val fireflies = remember(seed) {
        val random = Random(seed + 31)
        List(9) { Firefly(random.nextFloat(), random.nextFloat(), random.nextFloat()) }
    }
    Canvas(modifier.graphicsLayer()) {
        val p = sky.phase.value
        if (sky.night) {
            drawFireflies(fireflies, p, if (lightPage) FireflyLight else FireflyDark)
        } else {
            drawBee(p, 0f)
            drawBee(p, 0.382f)
            val rain = envelope(sky.shower.value, SHOWER_MILLIS.toFloat(), SHOWER_RISE, SHOWER_HOLD, SHOWER_FALL)
            if (rain > 0.02f) {
                drawRain(drops, sky.shower.value * SHOWER_SECONDS, rain, if (lightPage) RainLight else RainDark)
                // the tree darkens a very little while it rains
                drawRect(Color.Black.copy(alpha = 0.04f * rain))
            }
        }
    }
}

/**
 * The rainbow behind the tree: six bands of one arc, faint. Its middle is high in the picture (a fifth of the way down) and it
 * leaves the picture at the sides above the forest, so the finished trees, which stand in front of it, do not hide it.
 */
private fun DrawScope.drawRainbow(level: Float) {
    if (level < 0.02f) return
    val u = size.width / 200f
    Rainbow.forEachIndexed { i, color ->
        val radius = (120f - i * 4.2f) * u
        drawArc(
            color = color.copy(alpha = 0.26f * level),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(size.width / 2f - radius, size.height * 0.6f - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 4.2f * u),
        )
    }
}

/**
 * One big soft shaft of sun, a wide faint layer round a brighter core, breathing slowly, dimmer in rain. It follows the sun:
 * in the morning (from 5) it comes from the top right and leans down to the left, at midday it comes straight down from the
 * top, and toward the evening (to 20) it comes from the top left and leans down to the right. Where the page draws its sun
 * ([sunY]), the shaft starts at the sun, as narrow as it, and fades on its way down.
 */
private fun DrawScope.drawShaft(p: Float, rain: Float, lightPage: Boolean, hour: Float, sunY: Float?) {
    val strength = (if (lightPage) 0.22f else 0.17f) * (1f - 0.4f * rain) * (0.8f + 0.2f * sin(TAU * 3f * p))
    val color = if (lightPage) ShaftLight else ShaftDark
    val sx = size.width / 200f
    val sy = size.height / 300f
    // -1 in the morning, 0 at midday, 1 in the evening
    val lean = ((hour - 5f) / 15f).coerceIn(0f, 1f) * 2f - 1f
    val top = 100f - 70f * lean
    val bottom = top + 95f * lean
    fun shaft(topHalf: Float, bottomHalf: Float) = Path().apply {
        moveTo((top - topHalf) * sx, 0f)
        lineTo((top + topHalf) * sx, 0f)
        lineTo((bottom + bottomHalf) * sx, 285f * sy)
        lineTo((bottom - bottomHalf) * sx, 285f * sy)
        close()
    }
    if (sunY != null) {
        // not yet known on the first frame
        if (sunY.isNaN()) return
        val sunX = sunAcross(hour) * size.width
        fun cone(sunHalf: Float, groundHalf: Float) = Path().apply {
            moveTo(sunX - sunHalf * sx, sunY)
            lineTo(sunX + sunHalf * sx, sunY)
            lineTo((bottom + groundHalf) * sx, 285f * sy)
            lineTo((bottom - groundHalf) * sx, 285f * sy)
            close()
        }
        fun fading(alpha: Float) = Brush.verticalGradient(
            listOf(color.copy(alpha = alpha * 1.6f), color.copy(alpha = alpha * 0.35f)),
            startY = sunY,
            endY = 285f * sy,
        )
        drawPath(cone(22f, 85f), fading(strength * 0.55f))
        drawPath(cone(15f, 52f), fading(strength))
        return
    }
    drawPath(shaft(74f, 85f), color.copy(alpha = strength * 0.55f))
    drawPath(shaft(49f, 52f), color.copy(alpha = strength))
}

/** A bee looping very slowly round the canopy, its wings a blur; [offset] sets where in its loop it starts. */
private fun DrawScope.drawBee(p: Float, offset: Float) {
    val u = size.width / 200f
    val v = size.height / 300f
    val x = (100f + 72f * sin(TAU * (1f * p + offset)) + 22f * sin(TAU * (3f * p + offset))) * u
    val y = (150f + 46f * sin(TAU * (2f * p + 2f * offset)) + 14f * sin(TAU * 4f * p)) * v
    val flap = abs(sin(TAU * (1800f * p + offset)))
    drawOval(WingPale.copy(alpha = 0.6f), topLeft = Offset(x - 3.7f * u, y - (3f + 3.2f * flap + 0.6f) * u), size = Size(4.4f * u, (6.4f * flap + 1.2f) * u))
    drawOval(WingPale.copy(alpha = 0.6f), topLeft = Offset(x - 0.7f * u, y - (3f + 3.2f * flap + 0.6f) * u), size = Size(4.4f * u, (6.4f * flap + 1.2f) * u))
    drawOval(BeeYellow, topLeft = Offset(x - 4.2f * u, y - 2.8f * u), size = Size(8.4f * u, 5.6f * u))
    drawRect(BeeStripe, topLeft = Offset(x - 1.2f * u, y - 2.6f * u), size = Size(1.2f * u, 5.2f * u))
    drawRect(BeeStripe, topLeft = Offset(x + 1.4f * u, y - 2.4f * u), size = Size(1.1f * u, 4.8f * u))
}

/** A few thin, faint drops falling nearly straight: a light summer shower, [seconds] into it. */
private fun DrawScope.drawRain(drops: List<Drop>, seconds: Float, level: Float, color: Color) {
    val u = size.width / 200f
    for (d in drops) {
        val y = ((d.y + seconds * d.speed) % 1.1f - 0.05f) * size.height
        val x = d.x * size.width
        val length = d.length * size.height
        drawLine(color.copy(alpha = 0.3f * level * d.strength), Offset(x + length * 0.05f, y - length), Offset(x, y), strokeWidth = 0.8f * u)
    }
}

/** A four-ray sparkle, 1 from its middle to a tip: thin rays that curve in toward the middle. */
internal val UnitSparkle: Path = Path().apply {
    moveTo(0f, -1f)
    quadraticTo(0.07f, -0.07f, 1f, 0f)
    quadraticTo(0.07f, 0.07f, 0f, 1f)
    quadraticTo(-0.07f, 0.07f, -1f, 0f)
    quadraticTo(-0.07f, -0.07f, 0f, -1f)
    close()
}

/** Whether it is night right now, looked at again every minute (a debug build looks every second, as its hour can be picked). */
@Composable
internal fun rememberNight(): Boolean {
    val debuggable = rememberDebuggable()
    var night by remember { mutableStateOf(isNight(currentHour())) }
    LaunchedEffect(debuggable) {
        while (true) {
            night = isNight(currentHour())
            delay(if (debuggable) 1_000L else 60_000L)
        }
    }
    return night
}

/**
 * The Milky Way of a summer night, a soft slanting band across the upper sky with its own dust of small stars. It does not move. Not on
 * a light page. Sizes are in units of a 200 wide drawing.
 */
@Composable
internal fun MilkyWay(enabled: Boolean, lightPage: Boolean, modifier: Modifier = Modifier) {
    if (!enabled || lightPage) return
    if (!rememberNight()) return
    val dust = remember { milkyDust() }
    Canvas(modifier.graphicsLayer()) {
        // the band's length follows the width; its thickness does not swell on a wide screen
        val along = size.width / 200f
        val across = minOf(size.width, size.height * 0.65f) / 200f
        val middle = Offset(size.width / 2f, size.height * 0.30f)
        rotate(-34f, middle) {
            for (cloud in MilkyClouds) {
                val at = middle + Offset(cloud.x * along, cloud.y * across)
                val length = cloud.length * along
                scale(1f, cloud.thickness * across / length, pivot = at) {
                    drawCircle(
                        Brush.radialGradient(0f to MilkyHeart, 0.6f to MilkyEdge, 1f to MilkyEdge.copy(alpha = 0f), center = at, radius = length),
                        length,
                        at,
                    )
                }
            }
            for (speck in dust) {
                drawCircle(MilkyStar.copy(alpha = speck.alpha), speck.radius * across, middle + Offset(speck.x * along, speck.y * across))
            }
        }
    }
}

/** One soft cloud of the band: where it sits from the middle, and half its length and thickness. */
private class MilkyCloud(val x: Float, val y: Float, val length: Float, val thickness: Float)

private val MilkyClouds = listOf(MilkyCloud(0f, 0f, 170f, 42f), MilkyCloud(-24f, -4f, 90f, 24f), MilkyCloud(50f, 6f, 70f, 20f))

private class Speck(val x: Float, val y: Float, val radius: Float, val alpha: Float)

/** The small stars of the band, thickest along its middle; the same every time. */
private fun milkyDust(): List<Speck> {
    val random = Random(11)
    return List(190) {
        Speck(
            x = (random.nextFloat() - 0.5f) * 300f,
            y = (random.nextFloat() + random.nextFloat() + random.nextFloat() - 1.5f) * 34f,
            radius = 0.35f + random.nextFloat() * 0.65f,
            alpha = 0.25f + random.nextFloat() * 0.6f,
        )
    }
}

private val MilkyHeart = Color(0x33C9D6F5)
private val MilkyEdge = Color(0x17B7A8E0)
private val MilkyStar = Color(0xFFDCE6FF)

/**
 * The stars of the night sky, behind the tree, in every season: forty faint dots that twinkle, each with a soft halo,
 * and among them a few brighter four-ray sparkles. Only at night (see [isNight]); not on a light page, where white would not show.
 */
@Composable
internal fun NightStars(enabled: Boolean, seed: Int, lightPage: Boolean, modifier: Modifier = Modifier, still: Boolean = false) {
    if (!enabled || lightPage) return
    val stars = remember(seed) { scatterStars(seed, 40) }
    val moving = rememberBirdMotionAllowed() && !still
    if (!rememberNight()) return
    val phase: State<Float> = if (moving) {
        rememberInfiniteTransition(label = "stars").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SKY_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "starsPhase",
        )
    } else {
        remember { mutableFloatStateOf(0.37f) }
    }
    Canvas(modifier.graphicsLayer()) { drawStars(stars, phase.value) }
}

private fun DrawScope.drawStars(stars: List<Star>, p: Float) {
    for (star in stars) {
        val x = star.x * size.width
        val y = star.y * size.height * 0.57f
        val twinkle = 0.45f + 0.45f * abs(sin(TAU * (5f * p + star.phase * 5f)))
        if (star.sparkle) {
            val radius = (5f + star.size * 3f).dp.toPx()
            drawCircle(StarWhite.copy(alpha = twinkle * 0.16f), radius * 0.9f, Offset(x, y))
            withTransform({
                translate(x, y)
                scale(radius, radius, pivot = Offset.Zero)
            }) {
                drawPath(UnitSparkle, StarWhite.copy(alpha = twinkle * 0.9f))
            }
            drawCircle(StarWhite.copy(alpha = twinkle), radius * 0.16f, Offset(x, y))
        } else {
            val core = (0.7f + star.size * 0.7f).dp.toPx()
            val strength = (0.5f + star.size * 0.3f) * twinkle
            drawCircle(StarWhite.copy(alpha = strength * 0.22f), core * 2.6f, Offset(x, y))
            drawCircle(StarWhite.copy(alpha = strength), core, Offset(x, y))
        }
    }
}

/** A shooting star crossing the upper sky from one side: a big bright head with two soft halos, and a tail that narrows to a point. */
private fun DrawScope.drawShootingStar(seed: Int, progress: Float) {
    if (progress <= 0f || progress >= 1f) return
    val random = Random(seed)
    val u = size.width / 200f
    val left = random.nextBoolean()
    val startX = (if (left) 14f + random.nextFloat() * 40f else 146f + random.nextFloat() * 40f) / 200f * size.width
    val startY = (14f + random.nextFloat() * 50f) / 300f * size.height
    val dx = (if (left) 100f else -100f) / 200f * size.width
    val dy = (55f + random.nextFloat() * 25f) / 300f * size.height
    val x = startX + dx * progress
    val y = startY + dy * progress
    val fade = sin(PI.toFloat() * progress)
    val length = sqrt(dx * dx + dy * dy)
    val ux = dx / length
    val uy = dy / length
    val nx = -uy
    val ny = ux
    val tail = 34f * u
    fun wedge(half: Float, reach: Float) = Path().apply {
        moveTo(x + nx * half, y + ny * half)
        lineTo(x - ux * reach, y - uy * reach)
        lineTo(x - nx * half, y - ny * half)
        close()
    }
    drawPath(wedge(5f * u, tail * 1.15f), StarWhite.copy(alpha = fade * 0.22f))
    drawPath(wedge(2.6f * u, tail), StarWhite.copy(alpha = fade * 0.7f))
    drawCircle(StarWhite.copy(alpha = fade * 0.18f), 9f * u, Offset(x, y))
    drawCircle(StarWhite.copy(alpha = fade * 0.35f), 5.4f * u, Offset(x, y))
    drawCircle(StarWhite.copy(alpha = fade), 3.2f * u, Offset(x, y))
}

/** Fireflies that wander over the tree and glow in and out. */
private fun DrawScope.drawFireflies(fireflies: List<Firefly>, p: Float, color: Color) {
    val u = size.width / 200f
    for (f in fireflies) {
        val x = (0.18f + f.x * 0.64f + 0.07f * sin(TAU * (p * 2f + f.phase))) * size.width
        val y = (0.55f + f.y * 0.35f + 0.04f * cos(TAU * (p * 3f + f.phase))) * size.height
        val glow = 0.5f + 0.5f * sin(TAU * (p * 6f + f.phase * 3f))
        val strength = glow * glow
        drawCircle(color.copy(alpha = strength * 0.28f), 6f * u, Offset(x, y))
        drawCircle(color.copy(alpha = 0.25f + strength * 0.75f), 1.8f * u, Offset(x, y))
    }
}
