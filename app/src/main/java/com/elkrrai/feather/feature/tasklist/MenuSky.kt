package com.elkrrai.feather.feature.tasklist

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.elkrrai.feather.feature.habits.UnitSparkle
import com.elkrrai.feather.feature.habits.currentHour
import com.elkrrai.feather.feature.habits.rememberDebuggable
import com.elkrrai.feather.feature.habits.rememberNight
import com.elkrrai.feather.feature.tip.findActivity
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import com.elkrrai.feather.ui.theme.Season
import com.elkrrai.feather.ui.theme.rememberSeason
import com.elkrrai.feather.ui.theme.rememberSnow
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/** The menu's sky at this hour: the colours from its top to its bottom, whether it is light (dark writing on it), and whether it is night. */
internal class MenuSky(val stops: Array<Pair<Float, Color>>, val light: Boolean, val night: Boolean)

private val Ink = Color(0xFF14303D)
private val Cream = Color(0xFFF6ECD8)
private val StarLight = Color(0xFFEAF2FF)

/** One round of the menu stars' sparkling. */
private const val SPARKLE_MILLIS = 6_000

/** The palest blue, in the morning, and the deepest the day gets before sunset, top and bottom. Dark writing reads on all of it. */
private val MorningTop = Color(0xFFC9E7F6)
private val MorningBottom = Color(0xFFDCF0F9)
private val LateTop = Color(0xFF85B3D0)
private val LateBottom = Color(0xFFA6CBE0)

/** The hour of the palest blue. */
private const val PALEST_HOUR = 6

/**
 * By day a light blue that deepens a step each hour; for the two hours before night, blue turning red toward the bottom; then a
 * night sky. Night comes when it does on a habit's tree: at 6 PM in autumn and winter, else at 8 PM.
 */
@Composable
internal fun rememberMenuSky(): MenuSky {
    val night = rememberNight()
    val debuggable = rememberDebuggable()
    var hour by remember { mutableFloatStateOf(currentHour()) }
    LaunchedEffect(debuggable) {
        while (true) {
            hour = currentHour()
            delay(if (debuggable) 1_000L else 60_000L)
        }
    }
    val darkEarly = rememberSeason() == Season.Autumn || rememberSnow() != null
    val sunset = (if (darkEarly) 18 else 20) - 2
    return when {
        night -> MenuSky(arrayOf(0f to Color(0xFF0B1826), 1f to Color(0xFF1B3346)), light = false, night = true)
        hour.toInt() >= sunset -> MenuSky(
            arrayOf(0f to Color(0xFF2F4670), 0.55f to Color(0xFF5A4A72), 1f to Color(0xFF9A4A42)),
            light = false,
            night = false,
        )
        else -> {
            val deep = ((hour.toInt() - PALEST_HOUR).toFloat() / (sunset - 1 - PALEST_HOUR)).coerceIn(0f, 1f)
            MenuSky(arrayOf(0f to lerp(MorningTop, LateTop, deep), 1f to lerp(MorningBottom, LateBottom, deep)), light = true, night = false)
        }
    }
}

/** The slide-out menu under its sky. [content] is given the modifier that keeps it clear of the system bars; the sky runs behind them. */
@Composable
internal fun MenuSheet(drawerState: DrawerState, content: @Composable (Modifier) -> Unit) {
    val sky = rememberMenuSky()
    StatusBarOverSky(open = drawerState.targetValue == DrawerValue.Open, darkIcons = sky.light)
    ModalDrawerSheet(
        modifier = Modifier.menuWidth(),
        drawerContainerColor = Color.Transparent,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        val insets = DrawerDefaults.windowInsets
        // the stars move only while the menu is out: closed, it is still there, off the screen
        val open = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
        UnderMenuSky(sky, shown = open) { content(Modifier.windowInsetsPadding(insets)) }
    }
}

/** Draws the sky and, over it, [content] with writing and marks that read on it. The stars of a night sky sparkle while it is [shown]. */
@Composable
internal fun UnderMenuSky(sky: MenuSky, shown: Boolean = true, content: @Composable () -> Unit) {
    val ink = if (sky.light) Ink else Cream
    val scheme = MaterialTheme.colorScheme.copy(
        onSurface = ink,
        onBackground = ink,
        onSurfaceVariant = ink,
        // the selected line is a soft white pill
        secondaryContainer = Color.White.copy(alpha = if (sky.light) 0.5f else 0.17f),
        onSecondaryContainer = ink,
        surfaceVariant = Color.White.copy(alpha = if (sky.light) 0.35f else 0.14f),
        outlineVariant = ink.copy(alpha = 0.24f),
        primary = if (sky.light) Color(0xFF1F6C88) else Color(0xFF86C8DE),
        onPrimary = if (sky.light) Color.White else Color(0xFF0C2B3A),
    )
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.matchParentSize()) { drawRect(Brush.verticalGradient(colorStops = sky.stops)) }
        if (sky.night) MenuStars(shown, Modifier.matchParentSize())
        MaterialTheme(colorScheme = scheme) {
            CompositionLocalProvider(LocalContentColor provides ink, content = content)
        }
    }
}

/** The stars of a night menu, on their own layer, so that their sparkling redraws nothing else. */
@Composable
private fun MenuStars(shown: Boolean, modifier: Modifier) {
    val phase: State<Float> = if (shown && rememberBirdMotionAllowed()) {
        rememberInfiniteTransition(label = "menuStars").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SPARKLE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "menuStarsPhase",
        )
    } else {
        remember { mutableFloatStateOf(0.37f) }
    }
    Canvas(modifier.graphicsLayer()) { drawStars(phase.value) }
}

/**
 * Stars kept off the writing, each brightening and dimming at its own pace, one in five a four-ray sparkle that flares.
 * [phase] goes from 0 to 1 and round again.
 */
private fun DrawScope.drawStars(phase: Float) {
    val random = Random(7)
    val narrow = size.width < 150.dp.toPx()
    repeat(70) { star ->
        var x = 8.dp.toPx() + random.nextFloat() * (size.width - 16.dp.toPx())
        val y = 36.dp.toPx() + random.nextFloat() * (size.height - 44.dp.toPx())
        val radius = (0.6f + random.nextFloat() * 0.9f) * 1.dp.toPx()
        val alpha = 0.43f + random.nextFloat() * 0.47f
        val spare = random.nextFloat()
        val beside = y > 100.dp.toPx() && y < size.height - 60.dp.toPx()
        if (narrow) {
            // the pictures fill the middle of a narrow menu
            if (beside && x > 20.dp.toPx() && x < size.width - 20.dp.toPx()) return@repeat
        } else if (beside && x < size.width - 85.dp.toPx()) {
            x = size.width - 75.dp.toPx() + spare * 67.dp.toPx()
        }
        // whole turns a round, so that the loop joins up
        val wave = 0.5f + 0.5f * sin(2f * PI.toFloat() * ((1 + star % 3) * phase + spare))
        val at = Offset(x, y)
        if (star % 5 == 0) {
            val flare = wave * wave * wave
            val reach = (3f + 4.5f * flare) * 1.dp.toPx()
            drawCircle(StarLight.copy(alpha = 0.05f + 0.2f * flare), reach * 0.9f, at)
            withTransform({
                translate(x, y)
                scale(reach, reach, pivot = Offset.Zero)
            }) {
                drawPath(UnitSparkle, StarLight.copy(alpha = 0.35f + 0.65f * flare))
            }
            drawCircle(StarLight.copy(alpha = 0.6f + 0.4f * wave), radius, at)
        } else {
            val strength = alpha * (0.2f + 0.8f * wave) / 0.9f
            drawCircle(StarLight.copy(alpha = strength * 0.2f), radius * 2.4f, at)
            drawCircle(StarLight.copy(alpha = strength), radius, at)
        }
    }
}

/** While the menu is open, the status bar's icons are made to read on its sky; what they were is put back when it closes. */
@Composable
private fun StatusBarOverSky(open: Boolean, darkIcons: Boolean) {
    val view = LocalView.current
    DisposableEffect(open, darkIcons) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightStatusBars
        if (open) controller?.isAppearanceLightStatusBars = darkIcons
        onDispose {
            if (open && before != null) controller?.isAppearanceLightStatusBars = before
        }
    }
}
