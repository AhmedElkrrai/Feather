package com.elkrrai.feather.feature.tasklist

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import com.elkrrai.feather.ui.LocalPermanentMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.domain.habit.ChickState
import com.elkrrai.feather.R
import com.elkrrai.feather.ui.brand.BirdIllustration
import com.elkrrai.feather.ui.brand.BirdMood
import com.elkrrai.feather.ui.brand.periodMillis
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import com.elkrrai.feather.ui.brand.rememberAmbientPhase
import com.elkrrai.feather.ui.components.MenuAction
import com.elkrrai.feather.ui.components.OverflowButton
import com.elkrrai.feather.ui.components.drawLeaf
import com.elkrrai.feather.ui.components.leafShape
import com.elkrrai.feather.ui.components.moonShape
import com.elkrrai.feather.ui.theme.DayPhase
import com.elkrrai.feather.ui.theme.LightFeatherColors
import com.elkrrai.feather.ui.theme.Nest
import com.elkrrai.feather.ui.theme.NightSkyText
import com.elkrrai.feather.ui.theme.Space
import com.elkrrai.feather.ui.theme.featherColors
import com.elkrrai.feather.ui.today.Greeting
import com.elkrrai.feather.ui.today.TodayStatus
import com.elkrrai.feather.ui.today.dayPhaseFor
import com.elkrrai.feather.ui.today.greetingFor
import com.elkrrai.feather.ui.today.leavesFilled
import com.elkrrai.feather.ui.today.showsMoon
import com.elkrrai.feather.ui.today.todayBirdMood
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.elkrrai.feather.ui.DisplayPrefs
import com.elkrrai.feather.ui.rememberHaptics
import com.elkrrai.feather.ui.rememberReduceMotion
import com.elkrrai.feather.ui.theme.Dur
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.elkrrai.feather.ui.rememberLowEndMode
import com.elkrrai.feather.ui.theme.Ease
import com.elkrrai.feather.ui.theme.leafColor
import com.elkrrai.feather.ui.theme.rememberSeason

/** The header is this tall (below the status bar) when open, and this tall when scrolled away. */
private val HeaderOpenHeight = 236.dp
private val HeaderClosedHeight = 64.dp

/** How far the header can be pushed up. */
val HeaderRange: Dp = HeaderOpenHeight - HeaderClosedHeight

private val NestLip = 24.dp
private const val LEAF_COUNT = 5

/**
 * How far the Today header has been pushed up by scrolling the list: 0 when open, down to
 * `-rangePx` when closed. The header and the nested scroll connection share it.
 */
@Stable
class HeaderCollapseState(val rangePx: Float) {
    var offset by mutableFloatStateOf(0f)

    /** 0 when open, 1 when closed. */
    val fraction: Float get() = if (rangePx <= 0f) 0f else (-offset / rangePx).coerceIn(0f, 1f)
}

/** The state and the scroll connection that drives it; put the connection on the header's parent. */
class HeaderCollapse(val state: HeaderCollapseState, val connection: NestedScrollConnection)

@Composable
fun rememberHeaderCollapse(): HeaderCollapse {
    val rangePx = with(LocalDensity.current) { HeaderRange.toPx() }
    val state = remember(rangePx) { HeaderCollapseState(rangePx) }
    val connection = remember(state) {
        object : NestedScrollConnection {
            // Scrolling the list up: the header closes first, and the list moves with what is left over.
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f) return Offset.Zero
                val before = state.offset
                state.offset = (before + available.y).coerceIn(-state.rangePx, 0f)
                return Offset(0f, state.offset - before)
            }

            // Pulling down once the list is at its top: the header opens again.
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f) return Offset.Zero
                val before = state.offset
                state.offset = (before + available.y).coerceIn(-state.rangePx, 0f)
                return Offset(0f, state.offset - before)
            }
        }
    }
    return remember(state, connection) { HeaderCollapse(state, connection) }
}

/**
 * The top of the Today view: a sky that follows the time of day, a greeting, the date, how many
 * things are left, five leaves for how much is done, and the bird on its branch. Its bottom edge
 * is a shallow scoop, the nest's lip. It closes to a 64dp bar as the list scrolls, leaving only the
 * title and the menu, search and sort buttons.
 */
@Composable
fun TodayHeader(
    status: TodayStatus,
    date: LocalDate,
    time: LocalTime,
    collapse: HeaderCollapseState,
    title: String,
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    /** False when there is nothing to search: the button is left out. */
    showSearch: Boolean = true,
    sortActions: List<MenuAction>,
    modifier: Modifier = Modifier,
    /** Counts up each time the last open task of the day is finished (once a day); it starts the celebration. */
    celebration: Int = 0,
    /** Called with the bird's position (window pixels) when the celebration starts, to throw the warm feathers. */
    onWarmFeathers: (Offset) -> Unit = {},
    /** The chick on the branch beside the owl: the habits (not there, awake while one is open, asleep when all are met). */
    chick: ChickState = ChickState.NONE,
) {
    val feather = MaterialTheme.featherColors
    val phase = remember(time.hour) { dayPhaseFor(time) }
    val reduceMotion = rememberReduceMotion()
    val haptics = rememberHaptics()
    // 0 to 1 over the 1.1 s celebration: the header warms and a halo opens (the bird's lap lasts longer: see FLIGHT_MILLIS).
    val flourish = remember { Animatable(0f) }
    // Only a celebration that starts while this header is on screen plays: coming back to Today later
    // (from Goals, say) must not replay one that already happened.
    val baseline = remember { celebration }
    val fresh = (celebration - baseline).coerceAtLeast(0)
    var birdCenter by remember { mutableStateOf(Offset.Zero) }
    val currentOnWarmFeathers by rememberUpdatedState(onWarmFeathers)
    LaunchedEffect(celebration) {
        if (fresh > 0) {
            haptics.confirm()
            if (reduceMotion) {
                delay(LAST_TASK_TICK_MILLIS)
                haptics.tick()
            } else {
                currentOnWarmFeathers(birdCenter)
                launch {
                    delay(LAST_TASK_TICK_MILLIS)
                    haptics.tick()
                }
                flourish.snapTo(0f)
                flourish.animateTo(1f, tween(Dur.LastTask, easing = LinearEasing))
                flourish.snapTo(0f)
            }
        }
    }
    val (targetTop, targetBottom) = feather.sky.getValue(phase)
    // The night wash is dark even in the light theme, so its text is cream there.
    val targetInk = if (phase == DayPhase.Night && feather.skyText == LightFeatherColors.skyText) NightSkyText else feather.skyText
    // When the part of the day changes while the screen is open, the sky cross-fades over 600 ms (it just changes
    // with reduced motion, and on a phone in low-end mode).
    val lowEnd = rememberLowEndMode()
    val skyFade = if (reduceMotion || lowEnd) snap<Color>() else tween(SKY_FADE_MILLIS, easing = Ease.InOut)
    val skyTop by animateColorAsState(targetTop, skyFade, label = "skyTop")
    val skyBottom by animateColorAsState(targetBottom, skyFade, label = "skyBottom")
    val ink by animateColorAsState(targetInk, skyFade, label = "skyInk")

    val insetTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val openHeightPx = with(LocalDensity.current) { (insetTop + HeaderOpenHeight).toPx() }
    val lipPx = with(LocalDensity.current) { NestLip.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val height = (openHeightPx + collapse.offset).roundToInt().coerceAtLeast(0)
                val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                layout(placeable.width, height) { placeable.place(0, 0) }
            }
            .drawBehind {
                // A flat wash with a scooped bottom edge: the middle of the edge is 24dp higher than the corners.
                val lip = lipPx * (1f - collapse.fraction)
                val wash = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height)
                    quadraticTo(size.width / 2f, size.height - 2f * lip, 0f, size.height)
                    close()
                }
                drawPath(wash, Brush.verticalGradient(listOf(skyTop, skyBottom)))
            }
            .clipToBounds(),
    ) {
        if (DisplayPrefs.celebrations && !reduceMotion) {
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            Canvas(Modifier.matchParentSize()) {
                val p = flourish.value
                if (p <= 0f) return@Canvas
                // The sky warms by 15 percent amber and cools again; a soft halo opens behind the bird.
                val bell = sin(PI * p).toFloat()
                drawRect(Nest.Amber.copy(alpha = 0.15f * bell))
                val gutter = Space.gutter.toPx()
                val centerX = if (rtl) gutter + 78.dp.toPx() else size.width - gutter - 150.dp.toPx() + 78.dp.toPx()
                val center = Offset(centerX, size.height - 79.dp.toPx())
                val radius = (44f + 18f * p).dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Nest.Amber.copy(alpha = 0.38f * (1f - p)), Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
            }
        }
        CompositionLocalProvider(LocalContentColor provides ink) {
            // The bird's scene drifts up at 0.4 times the scroll, shrinks to 0.6 and fades out.
            TodayScene(
                status = status,
                phase = phase,
                flightTrigger = fresh,
                chick = chick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .onGloballyPositioned {
                        birdCenter = it.positionInRoot() + Offset(it.size.width * 0.52f, it.size.height * 0.54f)
                    }
                    .padding(end = Space.gutter, bottom = NestLip + Space.x1)
                    .graphicsLayer {
                        val fraction = collapse.fraction
                        translationY = collapse.offset * 0.4f
                        val scale = 1f - 0.4f * fraction
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        alpha = (1f - fraction * 1.25f).coerceIn(0f, 1f)
                    },
            )

            Column(
                modifier = Modifier
                    .padding(start = Space.gutter, top = insetTop + 56.dp)
                    .widthIn(max = 230.dp)
                    .graphicsLayer { alpha = (1f - collapse.fraction * 2f).coerceIn(0f, 1f) },
            ) {
                // When the day is done the greeting gives way to "All done."
                Crossfade(
                    targetState = status.allDone,
                    animationSpec = tween(if (reduceMotion) Dur.Short2 else Dur.Medium1),
                    label = "headline",
                ) { done ->
                    Text(
                        text = stringResource(if (done) R.string.today_all_done else greetingFor(time).label()),
                        style = MaterialTheme.typography.displaySmall,
                        color = ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                Text(
                    text = rememberDateLine(date),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ink.copy(alpha = 0.8f),
                )
                Text(
                    text = todayCountLine(status),
                    style = MaterialTheme.typography.titleSmall,
                    color = ink,
                    modifier = Modifier.padding(top = Space.x2),
                )
                DecorativeLeaves(
                    filled = leavesFilled(status, LEAF_COUNT),
                    color = MaterialTheme.colorScheme.primary,
                    outline = ink.copy(alpha = 0.45f),
                    modifier = Modifier.padding(top = Space.x2),
                )
            }

            // The bar: menu, the title (it fades in as the greeting fades out), search, sort.
            Row(
                modifier = Modifier
                    .padding(top = insetTop)
                    .height(56.dp)
                    .fillMaxWidth()
                    .padding(horizontal = Space.x1),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (LocalPermanentMenu.current) {
                    Spacer(Modifier.width(Space.x2))
                } else {
                    IconButton(onClick = onMenuClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_menu),
                            contentDescription = stringResource(R.string.action_open_menu),
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { alpha = ((collapse.fraction - 0.5f) * 2f).coerceIn(0f, 1f) },
                )
                if (showSearch) {
                    IconButton(onClick = onSearchClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = stringResource(R.string.action_search),
                        )
                    }
                }
                OverflowButton(actions = sortActions)
            }
        }
    }
}

private fun Greeting.label(): Int = when (this) {
    Greeting.Morning -> R.string.greeting_morning
    Greeting.Afternoon -> R.string.greeting_afternoon
    Greeting.Evening -> R.string.greeting_evening
    Greeting.Night -> R.string.greeting_night
}

/** "Wednesday, October 14" in the app's language and the locale's own order. */
@Composable
private fun rememberDateLine(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(date, locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, "EEEEMMMMd")
        DateTimeFormatter.ofPattern(pattern, locale).format(date)
    }
}

/** "3 things left · 2 done", "All done." or "Nothing planned today". */
@Composable
private fun todayCountLine(status: TodayStatus): String {
    val resources = LocalContext.current.resources
    return when {
        status.planned == 0 -> stringResource(R.string.today_nothing_planned)
        status.left == 0 -> stringResource(R.string.today_done_count, status.done)
        status.done == 0 -> resources.getQuantityString(R.plurals.today_left, status.left, status.left)
        else -> resources.getQuantityString(R.plurals.today_left, status.left, status.left) +
            " · " + stringResource(R.string.today_done_count, status.done)
    }
}

/** Five leaves: filled for the share of today that is done. Decoration only. */
@Composable
private fun DecorativeLeaves(filled: Int, color: Color, outline: Color, modifier: Modifier = Modifier) {
    val leaf = remember { leafShape() }
    Row(
        modifier = modifier.clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(LEAF_COUNT) { index ->
            Canvas(Modifier.size(16.dp)) {
                scale(this.size.width, pivot = Offset.Zero) {
                    drawLeaf(leaf, if (index < filled) color else outline, filled = index < filled)
                }
            }
        }
    }
}

private val SceneWidth = 150.dp
private val SceneHeight = 110.dp

// The branch picture is 2 to 1; it is as wide as the scene and hangs 56.5 dp down, which puts its
// top edge under the owl's feet at about 96 dp. Its lower part reaches past the scene's bottom, into
// the header's lip, which is clear.
private val BranchHeight = 75.dp
private val BranchTop = 56.5.dp

/** Where each egg's bottom sits (in the scene's 150 by 110 units): the branch's top edge is not level. */
private val EggBaseY = floatArrayOf(95.5f, 98.5f, 100f, 100.5f, 100f)

/**
 * The bird on a branch with a sun or a moon, and eggs on the branch when everything is done. The
 * picture is not mirrored in right-to-left languages (only where it sits is). Decoration only.
 */
@Composable
private fun TodayScene(status: TodayStatus, phase: DayPhase, flightTrigger: Int, chick: ChickState, modifier: Modifier = Modifier) {
    val feather = MaterialTheme.featherColors
    val mood = todayBirdMood(status)
    val moon = showsMoon(phase)
    val moonPath = remember { moonShape() }
    val leaf = remember { leafShape() }
    val leafColor = feather.leafColor(rememberSeason())
    // The sun and the moon swap with the sky.
    val moonness by animateFloatAsState(
        targetValue = if (moon) 1f else 0f,
        animationSpec = if (rememberReduceMotion() || rememberLowEndMode()) snap() else tween(SKY_FADE_MILLIS, easing = Ease.InOut),
        label = "moonness",
    )
    // Five eggs settle onto the branch, one after another, when the day is done. Already done when the
    // screen opens: they are just there.
    val reduceMotion = rememberReduceMotion()
    val settle = remember { Animatable(if (status.allDone) 1f else 0f) }
    LaunchedEffect(status.allDone, reduceMotion) {
        if (status.allDone) {
            if (settle.value < 1f) settle.animateTo(1f, tween(if (reduceMotion) Dur.Short2 else EGG_SETTLE_MILLIS, easing = LinearEasing))
        } else {
            settle.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .size(SceneWidth, SceneHeight)
            .clearAndSetSemantics { },
    ) {
        // The pictures are not mirrored, so what is placed on them must not be either: in a
        // right-to-left language offset() would move the owl and the chick to the branch's other end.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.size(SceneWidth, SceneHeight)) {
                Canvas(Modifier.size(SceneWidth, SceneHeight)) {
                    // Everything below is drawn in dp units on a 150 by 110 board.
                    scale(size.width / 150f, pivot = Offset.Zero) {
                        if (moonness > 0f) {
                            translateAndScale(124f, 0f, 26f) { drawPath(moonPath, Nest.Cream.copy(alpha = moonness)) }
                        }
                    }
                }
                // The sun, in the corner where the moon is: the dark one at dusk. It fades as the moon comes in.
                if (moonness < 1f) {
                    Image(
                        painter = painterResource(if (phase == DayPhase.Dusk) R.drawable.sun_dusk else R.drawable.sun_day),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        alpha = 1f - moonness,
                        modifier = Modifier
                            .offset(x = SceneWidth * (SUN_CENTER_X - SUN_UNITS / 2f) / 150f, y = SceneWidth * (SUN_CENTER_Y - SUN_UNITS / 2f) / 150f)
                            .size(SceneWidth * SUN_UNITS / 150f),
                    )
                }
                // The branch the owl sits on: its top edge is at about y 96 under the owl's feet.
                Image(
                    painter = painterResource(R.drawable.perch_branch),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .size(SceneWidth, BranchHeight)
                        .offset(y = BranchTop),
                )
                Canvas(Modifier.size(SceneWidth, SceneHeight)) {
                    scale(size.width / 150f, pivot = Offset.Zero) {
                        // a leaf on the top twig
                        translateAndScale(126f, 63f, 16f) { drawLeaf(leaf, leafColor, filled = true) }
                        // eggs on the branch, each settled onto its top edge
                        val total = settle.value * EGG_SETTLE_MILLIS
                        repeat(EGGS) { index ->
                            val t = if (reduceMotion) settle.value else ((total - index * EGG_STAGGER_MILLIS) / EGG_POP_MILLIS).coerceIn(0f, 1f)
                            if (t > 0f) {
                                val x = 6f + index * 10.5f
                                val pop = if (reduceMotion) 1f else EggPop.transform(t)
                                translateAndScale(x + 5.5f, EggBaseY[index], 1f) {
                                    scale(pop, pop, pivot = Offset.Zero) {
                                        translate(left = -5.5f, top = -14f) { drawEgg(Offset.Zero, alpha = t) }
                                    }
                                }
                            }
                        }
                    }
                }
                BirdIllustration(
                    modifier = Modifier
                        .size(84.dp)
                        // 3 dp lower than the old branch needed: this one rises to the right, and the owl's
                        // far foot would hang in the air.
                        .offset(x = 36.dp, y = 20.dp),
                    mood = mood,
                    flightTrigger = flightTrigger,
                )
                // The chick for the habits stands on the branch at the owl's right, in front of the top twig: awake, or asleep with two small z.
                if (chick != ChickState.NONE) {
                    // An awake chick rocks while a habit is open, more slowly than the owlet in the nest screen; an asleep one breathes slowly, as the sleeping
                    // owl does, and its z float up and fade. All still when bird animations are off or motion is reduced.
                    val moving = rememberBirdMotionAllowed()
                    val asleep = chick == ChickState.ASLEEP
                    val phase = rememberAmbientPhase(if (asleep) periodMillis(BirdMood.SLEEPING) else CHICK_WIGGLE_MILLIS, enabled = moving)
                    Image(
                        painter = painterResource(if (asleep) R.drawable.chick_sleep else R.drawable.chick_2),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(ChickWidth, ChickHeight)
                            .offset(x = SceneWidth * CHICK_X / 150f, y = SceneWidth * CHICK_Y / 150f)
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                if (!moving) return@graphicsLayer
                                if (asleep) {
                                    val breath = 0.5f - 0.5f * cos(2f * PI.toFloat() * phase.value)
                                    scaleX = 1f + CHICK_BREATH_X * breath
                                    scaleY = 1f + CHICK_BREATH_Y * breath
                                    // a slow nod on the same breath: a chick this small shows life by turning more than by swelling
                                    rotationZ = CHICK_NOD_DEGREES * sin(2f * PI.toFloat() * phase.value)
                                } else {
                                    val turn = 2f * PI.toFloat() * (phase.value + CHICK_WIGGLE_START)
                                    rotationZ = CHICK_WIGGLE_DEGREES * sin(turn)
                                    // it rises a touch as it rocks past upright, as the owlet in the nest does
                                    val rise = sin(2f * turn)
                                    scaleY = 1f + CHICK_WIGGLE_STRETCH * rise
                                    scaleX = 1f - CHICK_WIGGLE_STRETCH * 0.5f * rise
                                }
                            },
                    )
                    if (asleep) {
                        val zColor = LocalContentColor.current
                        Canvas(Modifier.size(SceneWidth, SceneHeight)) {
                            scale(size.width / 150f, pivot = Offset.Zero) {
                                if (!moving) {
                                    // at rest: two small z, standing
                                    drawZ(zColor.copy(alpha = 0.75f), x = 133f, y = 43f, side = 5f)
                                    drawZ(zColor.copy(alpha = 0.75f), x = 139f, y = 36f, side = 3.6f)
                                } else {
                                    // two z, half a round apart, each drifting up and to the right while it grows, and fading in and out
                                    for (index in 0..1) {
                                        val t = (phase.value + index * 0.5f) % 1f
                                        drawZ(
                                            color = zColor.copy(alpha = 0.8f * sin(PI.toFloat() * t)),
                                            x = CHICK_Z_X + CHICK_Z_DRIFT * t,
                                            y = CHICK_Z_Y - CHICK_Z_RISE * t,
                                            side = CHICK_Z_SIZE + CHICK_Z_GROWTH * t,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A small z, drawn with three strokes: its top, its slant and its foot, [side] units wide. */
private fun DrawScope.drawZ(color: Color, x: Float, y: Float, side: Float) {
    val width = 0.9f
    drawLine(color, Offset(x, y), Offset(x + side, y), width, StrokeCap.Round)
    drawLine(color, Offset(x + side, y), Offset(x, y + side), width, StrokeCap.Round)
    drawLine(color, Offset(x, y + side), Offset(x + side, y + side), width, StrokeCap.Round)
}

/** Draws with the origin moved to ([x], [y]) and a unit box scaled to [size]. */
private fun DrawScope.translateAndScale(x: Float, y: Float, size: Float, block: DrawScope.() -> Unit) {
    translate(left = x, top = y) {
        scale(size, pivot = Offset.Zero, block = block)
    }
}

private fun DrawScope.drawEgg(topLeft: Offset, alpha: Float = 1f) {
    drawOval(Nest.Cream.copy(alpha = alpha), topLeft = topLeft, size = androidx.compose.ui.geometry.Size(11f, 14f))
    drawCircle(Nest.Amber.copy(alpha = 0.5f * alpha), radius = 0.9f, center = Offset(topLeft.x + 4f, topLeft.y + 5f))
    drawCircle(Nest.Coral.copy(alpha = 0.5f * alpha), radius = 0.8f, center = Offset(topLeft.x + 7f, topLeft.y + 9f))
}

private const val EGGS = 5

/** The chick's place on the 150 by 110 board (its top left), and its size in dp. */
private const val CHICK_X = 112f
private const val CHICK_Y = 52f
private val ChickWidth = 26.dp
private val ChickHeight = 33.dp

/** The rocking of an awake chick: the owlet in the nest screen swings every 2.1 seconds; this one is slower, every 3.2 seconds, 5 degrees to each side. */
private const val CHICK_WIGGLE_MILLIS = 3_200
private const val CHICK_WIGGLE_DEGREES = 5f
private const val CHICK_WIGGLE_START = 0.3f
private const val CHICK_WIGGLE_STRETCH = 0.012f

/** The sleeping chick breathes on the sleeping owl's slow cycle, more deeply because it is so small, and its z float up from beside its head (units of the 150 by 110 board). */
private const val CHICK_BREATH_X = 0.04f
private const val CHICK_BREATH_Y = 0.09f
private const val CHICK_NOD_DEGREES = 2f
private const val CHICK_Z_X = 131f
private const val CHICK_Z_DRIFT = 8f
private const val CHICK_Z_Y = 46f
private const val CHICK_Z_RISE = 14f
private const val CHICK_Z_SIZE = 3f
private const val CHICK_Z_GROWTH = 3f

/** Where the sun picture sits in the scene's 150 by 110 units, and how wide it is (rays included). */
private const val SUN_CENTER_X = 128f
private const val SUN_CENTER_Y = 12f
private const val SUN_UNITS = 40f

/** The sky, the sun and the moon change over this long. */
private const val SKY_FADE_MILLIS = 600
private const val EGG_STAGGER_MILLIS = 60f
private const val EGG_POP_MILLIS = 260f
private const val EGG_SETTLE_MILLIS = 560

/** The second tick of the celebration's haptics, this long after the first. */
private const val LAST_TASK_TICK_MILLIS = 420L

/** A little overshoot, so an egg pops into place. */
private val EggPop = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
