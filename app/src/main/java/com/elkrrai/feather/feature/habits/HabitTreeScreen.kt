package com.elkrrai.feather.feature.habits

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as GraphicsCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.habit.FOREST_MAX_BEHIND
import com.elkrrai.feather.domain.habit.HabitState
import com.elkrrai.feather.domain.habit.TREE_HEIGHT_ROOM
import com.elkrrai.feather.domain.habit.TREE_ROOTS
import com.elkrrai.feather.domain.habit.TREE_ROOT_WIDTH
import com.elkrrai.feather.domain.habit.TREE_STAGES
import com.elkrrai.feather.domain.habit.TreeBranch
import com.elkrrai.feather.domain.habit.TreeLook
import com.elkrrai.feather.domain.habit.TreeProgress
import com.elkrrai.feather.domain.habit.TreeRandom
import com.elkrrai.feather.domain.habit.TreeShape
import com.elkrrai.feather.domain.habit.overview
import com.elkrrai.feather.domain.habit.treeProgress
import com.elkrrai.feather.domain.habit.treeSeed
import com.elkrrai.feather.domain.habit.treeShape
import com.elkrrai.feather.domain.habit.weekStartOf
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import com.elkrrai.feather.ui.components.BackButton
import com.elkrrai.feather.ui.firstDayOfWeek
import com.elkrrai.feather.ui.rememberLowEndMode
import com.elkrrai.feather.ui.rememberReduceMotion
import com.elkrrai.feather.ui.theme.Season
import com.elkrrai.feather.ui.theme.Snow
import com.elkrrai.feather.ui.theme.Space
import com.elkrrai.feather.ui.theme.featherColors
import com.elkrrai.feather.ui.theme.leafColor
import com.elkrrai.feather.ui.theme.rememberSeason
import com.elkrrai.feather.ui.theme.rememberSnow
import java.time.LocalDate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.elkrrai.feather.domain.habit.pauseOn
import androidx.compose.material3.Button
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The tree of one habit. It grows a stage for every week that met the goal, and grows from a seed up to its
 * stage each time the page opens. When it is full the next met week starts a new tree, and the finished ones
 * stand behind it, a forest.
 */
@Composable
fun HabitTreeScreen(
    onBack: () -> Unit,
    onEditHabit: (habitId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitTreeViewModel = hiltViewModel(),
) {
    val habit by viewModel.habit.collectAsStateWithLifecycle()
    HabitTreeContent(
        habit = habit,
        onBack = onBack,
        onSeen = viewModel::markSeen,
        modifier = modifier,
        onResume = { viewModel.resume(LocalDate.now()) },
        menu = { state ->
            HabitPageMenu(
                state = state,
                today = LocalDate.now(),
                onEdit = { onEditHabit(state.habit.id) },
                onPause = { viewModel.pause(LocalDate.now(), it) },
                onComplete = { viewModel.complete(LocalDate.now()) },
                onResume = { viewModel.resume(LocalDate.now()) },
                onDelete = {
                    viewModel.delete()
                    onBack()
                },
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HabitTreeContent(
    habit: HabitState?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSeen: (metWeeks: Int) -> Unit = {},
    today: LocalDate = LocalDate.now(),
    onResume: () -> Unit = {},
    menu: @Composable (HabitState) -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = firstDayOfWeek(locale)
    val scheme = MaterialTheme.colorScheme
    // by day, in the dark theme, the whole page is a sky with the ground under the tree
    val day = rememberDaySky(lightPage = scheme.background.luminance() > 0.5f)
    var pageTop by remember { mutableFloatStateOf(0f) }
    var pageHeight by remember { mutableFloatStateOf(0f) }
    var treeTop by remember { mutableFloatStateOf(Float.NaN) }
    var treeHeight by remember { mutableFloatStateOf(0f) }
    // where the farthest finished tree stands, as a share of the picture's height
    var farLine by remember { mutableFloatStateOf(Float.NaN) }
    Box(
        modifier.fillMaxSize().onGloballyPositioned {
            pageTop = it.positionInRoot().y
            pageHeight = it.size.height.toFloat()
        },
    ) {
        if (day != null) {
            DaySkyBackground(
                day,
                groundY = { treeTop + treeHeight * TREE_GROUND_LINE - pageTop },
                farY = { treeTop + treeHeight * farLine - pageTop },
                modifier = Modifier.matchParentSize(),
            )
        }
        Scaffold(
            containerColor = if (day != null) Color.Transparent else scheme.background,
            contentColor = scheme.onBackground,
            topBar = {
                TopAppBar(
                    colors = if (day != null) {
                        TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent)
                    } else {
                        TopAppBarDefaults.topAppBarColors()
                    },
                    title = { Text(habit?.habit?.name.orEmpty(), style = MaterialTheme.typography.headlineSmall, maxLines = 1) },
                    navigationIcon = {
                        BackButton(onClick = onBack)
                    },
                    actions = { habit?.let { menu(it) } },
                )
            },
        ) { padding ->
            if (habit == null) {
                Box(Modifier.fillMaxSize().padding(padding))
                return@Scaffold
            }
            val all = remember(habit, today, firstDay) { habit.overview(weekStartOf(today, firstDay), firstDay) }
            val progress = treeProgress(all.weeksMet)
            // a paused habit's tree sleeps
            val rest = habit.pauseOn(today)
            val asleep = rest != null && !rest.completed
            val completed = rest?.completed == true
            val met = if (completed) {
                pluralStringResource(R.plurals.habit_grown_over, all.weeksMet, all.weeksMet)
            } else {
                pluralStringResource(R.plurals.habit_tree_met, all.weeksMet, all.weeksMet)
            }
            // looking at the tree is seeing its growth: the card on Your rhythm stops saying it grew
            LaunchedEffect(all.weeksMet) { onSeen(all.weeksMet) }
        val farthest = ForestSpots.take(min(progress.tree, FOREST_MAX_BEHIND)).minOfOrNull { it.ground } ?: Float.NaN
        SideEffect { farLine = farthest }

            Column(
                modifier = Modifier.fillMaxSize().padding(padding).navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Tree(
                    habitSeed = habit.habit.id.hashCode(),
                    progress = progress,
                    description = met,
                    // the ground of the sky lies at the tree's own ground line, near the foot of its picture
                    modifier = Modifier.fillMaxWidth().weight(1f).onGloballyPositioned {
                        treeTop = it.positionInRoot().y
                        treeHeight = it.size.height.toFloat()
                    },
                    asleep = asleep,
                    day = day,
                    // the sun is the page's, above the tree's own picture
                    sunY = if (day != null) {
                        { pageHeight * SUN_DOWN - (treeTop - pageTop) }
                    } else {
                        null
                    },
                )
                // Just "3 weeks met": that each week met grows the tree is seen by watching it grow. Two moments still get a line,
                // as the tree cannot show them: the empty seed, and the full tree (a new one sprouts beside it).
                val hint = when {
                    rest != null -> null
                    all.weeksMet == 0 -> stringResource(R.string.habit_tree_empty)
                    progress.stage == TREE_STAGES -> stringResource(R.string.habit_tree_full)
                    else -> null
                }
                Text(
                    text = met,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (day != null) DayGroundInk else Color.Unspecified,
                    modifier = Modifier.padding(bottom = if (hint == null) Space.x4 else 0.dp),
                )
                if (hint != null) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (day != null) DayGroundInk.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(start = Space.gutter, end = Space.gutter, top = Space.x1, bottom = Space.x2),
                    )
                }
                if (asleep) {
                    Button(onClick = onResume, modifier = Modifier.padding(bottom = Space.x4)) {
                        Text(stringResource(R.string.habit_resume))
                    }
                }
            }
        }
    }
}

/** Where the growing tree stands, as a share of its picture's height. */
private const val TREE_GROUND_LINE = 0.97f

/** How long the tree takes to grow from the seed to its stage, when the page opens. */
private const val GROW_MILLIS = 2600

private val Trunk = Color(0xFF8A6A4A)
private val TrunkShade = Color(40, 28, 18, 70)
private val Midrib = Color(0x781E461E)
private val SleepingLeaf = Color(0xFF4A5A58)

// winter: cooler leaves under the snow, and the snow with its blue shadow
private val WinterLeaf = Color(112, 146, 128)
private val DeepWinterLeaf = Color(96, 128, 118)
private val SnowWhite = Color(236, 244, 250)
private val SnowShade = Color(190, 212, 230)

/** Flakes on a light page, where white ones would not show. */
private val DayFlake = Color(150, 180, 205)

/**
 * Where a finished tree stands in the forest, the latest finished one first: how far across the picture (0 to 1), where
 * its ground line is (0 to 1 down), how big it is next to the growing tree, and how pale the air makes it.
 */
private class ForestSpot(val across: Float, val ground: Float, val size: Float, val haze: Float)

/** One for each of [FOREST_MAX_BEHIND]. The farther ones are higher up, smaller and paler. */
private val ForestSpots = listOf(
    ForestSpot(0.25f, 0.80f, 0.50f, 0.50f),
    ForestSpot(0.80f, 0.78f, 0.44f, 0.58f),
    ForestSpot(0.50f, 0.74f, 0.34f, 0.68f),
    ForestSpot(0.12f, 0.73f, 0.28f, 0.74f),
    ForestSpot(0.88f, 0.72f, 0.26f, 0.78f),
)

@Composable
private fun Tree(
    habitSeed: Int,
    progress: TreeProgress,
    description: String,
    modifier: Modifier = Modifier,
    asleep: Boolean = false,
    day: DaySkyColors? = null,
    sunY: (() -> Float)? = null,
) {
    val snow = rememberSnow()
    val season = rememberSeason()
    val seasonLeaf = MaterialTheme.featherColors.leafColor(season)
    val awakeLeaf = when (snow) {
        Snow.Light -> WinterLeaf
        Snow.Heavy -> DeepWinterLeaf
        null -> seasonLeaf
    }
    // asleep, the leaves lose most of their color and the air around the tree is still
    val leaf = if (asleep) lerp(awakeLeaf, SleepingLeaf, 0.7f) else awakeLeaf
    val still = rememberReduceMotion()
    // a phone that is struggling shows half of the leaves, a little larger
    val thin = rememberLowEndMode()
    // far trees fade toward this, the colour of the air
    val scheme = MaterialTheme.colorScheme
    val air = day?.bottom ?: lerp(scheme.background, scheme.onSurfaceVariant, 0.2f)

    // the tree that is growing, and the finished ones behind it, the latest nearest
    val shape = remember(habitSeed, progress.tree) { treeShape(treeSeed(habitSeed, progress.tree)) }
    val behind = remember(habitSeed, progress.tree) {
        (0 until min(progress.tree, FOREST_MAX_BEHIND)).map { k -> treeShape(treeSeed(habitSeed, progress.tree - 1 - k)) }
    }

    // 0 to 1: how far the tree has grown toward its stage
    val grown = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(progress.stage, still) {
        if (still) grown.snapTo(1f) else grown.animateTo(1f, tween(GROW_MILLIS, easing = FastOutSlowInEasing))
    }

    val lightPage = scheme.background.luminance() > 0.5f
    // by day, now and then and rarely, a gentle flash in the winter sky; the bolt is behind the tree, at the sides
    val night = rememberNight()
    val storm = snow != null && !night && !asleep
    val lightning = rememberLightning(enabled = storm)
    // summer has a sky of its own (sun, bees, a shower, a rainbow by day; fireflies and a shooting star by night), autumn its wind
    val summer = snow == null && season == Season.Other
    val summerSky = rememberSummerSky(enabled = summer)
    val wind = rememberWind(enabled = snow == null && season == Season.Autumn)
    val spring = snow == null && season == Season.Spring
    // a rainbow is for the day
    val springSky = rememberSpringSky(enabled = spring && !night)

    Box(modifier.semantics { contentDescription = description }) {
        if (storm) LightningSky(lightning, lightPage, Modifier.fillMaxSize())
        // a winter night has the aurora instead, faint and still over a sleeping tree
        Aurora(enabled = snow != null, lightPage = lightPage, moving = !asleep, modifier = Modifier.fillMaxSize())
        // summer nights have the Milky Way, over a sleeping tree too
        MilkyWay(enabled = summer, lightPage = lightPage, modifier = Modifier.fillMaxSize())
        // the stars of the night sky; over a sleeping tree they hold still
        NightStars(
            enabled = true,
            seed = habitSeed,
            lightPage = lightPage,
            modifier = Modifier.fillMaxSize(),
            still = asleep,
        )
        // autumn nights have a moon that fills with the habit's met weeks, and clouds that pass it
        AutumnMoon(
            enabled = snow == null && season == Season.Autumn,
            lightPage = lightPage,
            weeksMet = progress.tree * TREE_STAGES + progress.stage,
            moving = !asleep,
            modifier = Modifier.fillMaxSize(),
        )
        if (summer && !asleep) SummerBackdrop(summerSky, habitSeed, lightPage, Modifier.fillMaxSize(), sunY)
        if (spring && !asleep && !night) SpringBackdrop(springSky, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    // the forest does not move: it is drawn once into a picture, which is shown again and again
                    val forest = if (behind.isEmpty() || size.minDimension < 1f) {
                        null
                    } else {
                        val picture = ImageBitmap(size.width.toInt(), size.height.toInt())
                        CanvasDrawScope().draw(this, LayoutDirection.Ltr, GraphicsCanvas(picture), size) {
                            drawForest(behind, leaf, air, thin, snow, ground = day == null)
                        }
                        picture
                    }
                    onDrawBehind {
                        forest?.let { drawImage(it) }
                        drawTree(shape, TreeLook(progress.stage * grown.value), habitSeed, leaf, thin, snow = snow)
                    }
                },
        )
        // on a spring night some blossoms give light, over a sleeping tree too
        BlossomGlow(
            enabled = spring,
            lightPage = lightPage,
            moving = !asleep,
            shape = shape,
            stage = progress.stage,
            thin = thin,
            grown = { grown.value },
            modifier = Modifier.fillMaxSize(),
        )
        Moths(enabled = spring && !asleep, lightPage = lightPage, modifier = Modifier.fillMaxSize())
        // and now and then the owl flies past
        NightOwl(enabled = spring && !asleep, lightPage = lightPage, modifier = Modifier.fillMaxSize())
        if (snow != null && !asleep) {
            if (storm) LightningGlow(lightning, lightPage, Modifier.fillMaxSize())
            Snowfall(snow, habitSeed, if (lightPage) DayFlake else SnowWhite, Modifier.fillMaxSize())
        } else if (!asleep) {
            // outside winter the air has its own small life: petals in spring, the sky of summer, leaves and wind in autumn
            if (summer) {
                SummerAir(summerSky, habitSeed, lightPage, Modifier.fillMaxSize())
            } else {
                SeasonAmbience(season, habitSeed, lightPage, Modifier.fillMaxSize(), wind)
            }
        }
    }
}

/** A completed habit's tree, still, for the celebration. */
@Composable
internal fun FinishedTree(habitId: String, weeksMet: Int, modifier: Modifier = Modifier) {
    val leaf = MaterialTheme.featherColors.leafColor(rememberSeason())
    val seed = habitId.hashCode()
    val progress = treeProgress(weeksMet)
    val shape = remember(seed, progress.tree) { treeShape(treeSeed(seed, progress.tree)) }
    // the finished trees behind it, as on the habit's own page
    val behind = remember(seed, progress.tree) {
        (0 until min(progress.tree, FOREST_MAX_BEHIND)).map { k -> treeShape(treeSeed(seed, progress.tree - 1 - k)) }
    }
    val scheme = MaterialTheme.colorScheme
    val air = lerp(scheme.background, scheme.onSurfaceVariant, 0.2f)
    Canvas(modifier.clip(RoundedCornerShape(16.dp))) {
        if (behind.isNotEmpty()) drawForest(behind, leaf, air, thin = false, snow = null)
        val look = TreeLook(progress.stage.toFloat())
        drawTree(shape, look, seed, leaf, thin = false)
    }
}

/** The flakes in front of the tree, falling slowly; they hang still when nothing moves. Only they are redrawn as they fall. */
@Composable
private fun Snowfall(snow: Snow, seed: Int, color: Color, modifier: Modifier = Modifier) {
    val fall = if (rememberBirdMotionAllowed()) {
        rememberInfiniteTransition(label = "snow").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(FALL_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "fall",
        )
    } else {
        null
    }
    Canvas(modifier.graphicsLayer()) {
        val phase = fall?.value ?: 0f
        val u = size.width / 290f
        val random = TreeRandom(seed + 5)
        repeat(if (snow == Snow.Light) 26 else 60) {
            val x = random.nextFloat()
            val y = random.nextFloat()
            val radius = (0.9f + random.nextFloat() * 1.4f) * u
            val alpha = (110f + random.nextFloat() * 110f) / 255f
            // each falls the height once or twice in a round, so the round joins up without a jump
            val rounds = if (random.nextFloat() < 0.6f) 1 else 2
            val sway = sin(2f * PI.toFloat() * (phase * 2f + x * 7f)) * 4f * u * (if (fall == null) 0f else 1f)
            val down = (y * 0.9f + phase * rounds) % 1f
            drawCircle(color.copy(alpha = alpha), radius, Offset(x * size.width + sway, down * size.height))
        }
    }
}

/** The finished trees: two bands of ground, then each tree full grown, the farthest first, smaller and paler. */
private fun DrawScope.drawForest(
    trees: List<TreeShape>,
    leaf: Color,
    air: Color,
    thin: Boolean,
    snow: Snow?,
    // off when the page's own sky has the ground under the trees
    ground: Boolean = true,
) {
    if (ground) {
        drawOval(
            air.copy(alpha = 0.27f),
            topLeft = Offset(-size.width * 0.2f, size.height * 0.76f),
            size = Size(size.width * 1.4f, size.height * 0.14f),
        )
        drawOval(
            Trunk.copy(alpha = 0.235f),
            topLeft = Offset(-size.width * 0.1f, size.height * 0.90f),
            size = Size(size.width * 1.2f, size.height * 0.16f),
        )
    }
    for (k in trees.indices.reversed()) {
        val spot = ForestSpots[k]
        withTransform({
            // the tree is drawn on the whole picture and then shrunk and moved so its ground line lands where it should
            translate(spot.across * size.width - spot.size * size.width / 2f, spot.ground * size.height - 0.97f * size.height * spot.size)
            scale(spot.size, spot.size, Offset.Zero)
        }) {
            drawTree(trees[k], TreeLook(TREE_STAGES.toFloat()), 0, leaf, thin, ground = false, haze = spot.haze, hazeTo = air, snow = snow)
        }
    }
}

/** One leaf, 1 long, its foot at the origin and its tip straight up (y is negative). */
internal val LeafPath: Path = Path().apply {
    val half = 0.36f
    for (k in 0..8) {
        val t = k / 8f
        val x = sin(PI.toFloat() * t.pow(0.8f)) * half
        if (k == 0) moveTo(x, -t) else lineTo(x, -t)
    }
    for (k in 8 downTo 0) {
        val t = k / 8f
        lineTo(-sin(PI.toFloat() * t.pow(0.8f)) * half * 0.85f, -t)
    }
    close()
}

private fun DrawScope.drawTree(
    shape: TreeShape,
    look: TreeLook,
    seed: Int,
    leaf: Color,
    thin: Boolean,
    ground: Boolean = true,
    haze: Float = 0f,
    hazeTo: Color = Color.Unspecified,
    snow: Snow? = null,
) {
    // a far tree fades toward the colour of the air
    fun tint(color: Color) = if (haze > 0f) lerp(color, hazeTo.copy(alpha = color.alpha), haze) else color
    val trunk = tint(Trunk)
    val shadeColor = tint(TrunkShade)
    val midrib = tint(Midrib)
    val leafTint = tint(leaf)
    // sizes below are in the units of a 250 wide drawing; this is one of them
    val u = size.width / 250f
    val centreX = size.width / 2f
    val groundY = size.height * TREE_GROUND_LINE
    val scale = min(size.height * 0.90f / TREE_HEIGHT_ROOM, size.width * 0.47f / shape.halfWidth) * look.size
    fun px(x: Float) = centreX + x * scale
    fun py(y: Float) = groundY - y * scale

    val branches = look.place(shape)

    // the ground, and tufts of grass (the forest has its own ground)
    if (ground) {
        drawOval(
            Trunk.copy(alpha = 0.2f),
            topLeft = Offset(centreX - scale * 0.45f, groundY - 9 * u),
            size = Size(scale * 0.9f, 20 * u),
        )
        val grass = Color(leaf.red * 0.7f, leaf.green * 0.85f, leaf.blue * 0.7f, 0.8f)
        val random = TreeRandom(seed + 1)
        repeat(32) {
            val x = centreX + (random.nextFloat() - 0.5f) * scale * 0.85f
            val height = (8 + random.nextFloat() * 14) * u
            val bend = (random.nextFloat() - 0.5f) * 8 * u
            drawLine(grass, Offset(x, groundY + 3 * u), Offset(x + bend, groundY + 3 * u - height), strokeWidth = 2 * u, cap = StrokeCap.Round)
        }
    }

    val snowWhite = tint(SnowWhite)
    val snowShade = tint(SnowShade)

    // a drift of snow on the ground, drawn before the roots and the trunk so the foot of the tree stands clear of it
    if (snow != null && ground) {
        val deep = if (snow == Snow.Heavy) 1.35f else 1f
        val w = size.width / 290f
        for ((dx, rx, ry, white) in Drift) {
            val half = scale * rx * deep
            val top = groundY - ry * deep * w * 0.75f
            drawOval(
                if (white) snowWhite else snowShade,
                topLeft = Offset(centreX + dx * scale - half, top),
                size = Size(half * 2f, ry * deep * w * 1.35f),
            )
        }
    }

    // the roots: a few thick arms that thin to a point, flowing out of the foot of the trunk
    val rootGrow = 0.45f + 0.55f * look.roots
    for ((side, reach) in TREE_ROOTS) {
        val outline = Path()
        val steps = 10
        for (k in 0..steps) {
            val t = k / steps.toFloat()
            val x = side * reach * rootGrow * t
            val y = 0.035f * (1 - t).pow(1.5f) * (0.6f + 0.4f * rootGrow) - 0.004f * t
            val w = branches[0].width * TREE_ROOT_WIDTH * look.girth(0) * (1 - t).pow(0.9f) * rootGrow + 0.0015f
            if (k == 0) outline.moveTo(px(x), py(y + w / 2)) else outline.lineTo(px(x), py(y + w / 2))
        }
        for (k in steps downTo 0) {
            val t = k / steps.toFloat()
            val x = side * reach * rootGrow * t
            val y = 0.035f * (1 - t).pow(1.5f) * (0.6f + 0.4f * rootGrow) - 0.004f * t
            val w = branches[0].width * TREE_ROOT_WIDTH * look.girth(0) * (1 - t).pow(0.9f) * rootGrow + 0.0015f
            outline.lineTo(px(x), py(y - w / 2))
        }
        outline.close()
        drawPath(outline, trunk)
    }

    // the trunk and the branches, each a curved strip that thins toward its tip. First every body, so they join
    // into one shape; then the dark sides on top, each fading in from nothing where a limb leaves the trunk
    // (and out at the top of the trunk), so no flat end shows where they meet.
    val steps = 14
    val left = FloatArray((steps + 1) * 2)
    val right = FloatArray((steps + 1) * 2)
    fun strip(index: Int, b: TreeBranch, g: Float) {
        for (k in 0..steps) {
            val t = g * k / steps
            var width = b.widthAt(t)
            if (index == 0) {
                val flare = max(0f, 1f - t / 0.2f)
                width *= 1f + flare * flare
            }
            width *= look.girth(b.depth) * (0.5f + 0.5f * g)
            val a = b.angle(t)
            val nx = kotlin.math.cos(a)
            val ny = -sin(a)
            val x = b.x(t)
            val y = b.y(t)
            left[k * 2] = px(x - nx * width / 2)
            left[k * 2 + 1] = py(y - ny * width / 2)
            right[k * 2] = px(x + nx * width / 2)
            right[k * 2 + 1] = py(y + ny * width / 2)
        }
    }
    branches.forEachIndexed { index, b ->
        val g = look.branchGrowth(b.depth)
        if (g <= 0.001f) return@forEachIndexed
        strip(index, b, g)
        val body = Path()
        for (k in 0..steps) {
            if (k == 0) body.moveTo(left[0], left[1]) else body.lineTo(left[k * 2], left[k * 2 + 1])
        }
        for (k in steps downTo 0) body.lineTo(right[k * 2], right[k * 2 + 1])
        body.close()
        drawPath(body, trunk)
        if (b.depth >= 2) {
            val footWidth = b.widthAt(0f) * look.girth(b.depth) * (0.5f + 0.5f * g)
            drawCircle(trunk, radius = footWidth * scale / 2, center = Offset(px(b.x(0f)), py(b.y(0f))))
        }
    }
    branches.forEachIndexed { index, b ->
        val g = look.branchGrowth(b.depth)
        if (g <= 0.001f) return@forEachIndexed
        strip(index, b, g)
        // the side away from the light is a little darker
        val shade = Path()
        for (k in 0..steps) {
            val fade = if (index == 0) min(1f, (steps - k) / (steps * 0.3f)) else min(1f, k / (steps * 0.3f))
            val toLeft = 0.35f * fade
            val x = left[k * 2] * toLeft + right[k * 2] * (1f - toLeft)
            val y = left[k * 2 + 1] * toLeft + right[k * 2 + 1] * (1f - toLeft)
            if (k == 0) shade.moveTo(x, y) else shade.lineTo(x, y)
        }
        for (k in steps downTo 0) shade.lineTo(right[k * 2], right[k * 2 + 1])
        shade.close()
        drawPath(shade, shadeColor)
    }

    // snow lying along the top of the limbs: not where a branch stands upright, nor at a limb's foot over the trunk
    if (snow != null) {
        val thickness = if (snow == Snow.Light) 0.34f else 0.55f
        val deepest = if (snow == Snow.Light) 2 else 3
        branches.forEach { b ->
            val g = look.branchGrowth(b.depth)
            if (g <= 0.001f || b.depth > deepest) return@forEach
            var last: Offset? = null
            var lastWidth = 0f
            for (k in 0..steps) {
                val t = g * k / steps
                val a = b.angle(t)
                val lean = kotlin.math.abs(sin(a))
                if (lean <= 0.35f || (b.depth == 1 && t < 0.42f)) {
                    last = null
                    continue
                }
                val width = b.widthAt(t) * look.girth(b.depth)
                // the side of the branch that faces up
                val up = if (-sin(a) < 0f) -1f else 1f
                val at = Offset(px(b.x(t) + up * kotlin.math.cos(a) * width * 0.38f), py(b.y(t) - up * sin(a) * width * 0.38f))
                val lies = max(1f, width * scale * thickness * min(1f, (lean - 0.35f) * 3f))
                last?.let { drawLine(snowWhite, it, at, strokeWidth = (lies + lastWidth) / 2f, cap = StrokeCap.Round) }
                last = at
                lastWidth = lies
            }
        }
    }

    // the leaves
    val capped = if (snow == Snow.Heavy) 0.62f else 0.34f
    val capSize = if (snow == Snow.Heavy) 0.44f else 0.30f
    val leafLength = scale * look.leafSize * (if (thin) 1.3f else 1f)
    shape.spots.forEachIndexed { index, spot ->
        if (thin && index % 2 == 1) return@forEachIndexed
        val b = branches[spot.branch]
        val g = look.branchGrowth(b.depth)
        val growth = look.leafGrowth(spot, g)
        if (growth <= 0f) return@forEachIndexed
        val length = leafLength * spot.size * growth
        val k = 0.78f + 0.3f * spot.shade
        val foot = Offset(px(b.x(spot.along * g)), py(b.y(spot.along * g)))
        drawLeaf(
            foot,
            length,
            spot.angle,
            Color(min(1f, leafTint.red * k), min(1f, leafTint.green * k), min(1f, leafTint.blue * k)),
            midrib,
        )
        // a cap of snow on the upper part of some leaves; which ones follows the leaf's own numbers, so it never flickers
        if (snow != null && (spot.rank * 7.31f + spot.shade * 3.17f) % 1f < capped) {
            val mx = foot.x + sin(spot.angle) * length * 0.62f
            val my = foot.y - kotlin.math.cos(spot.angle) * length * 0.62f
            val rx = length * capSize
            val ry = rx * 0.62f
            drawOval(snowShade, topLeft = Offset(mx - rx, my - ry * 1.15f), size = Size(rx * 2f, ry * 1.7f))
            drawOval(snowWhite, topLeft = Offset(mx - rx * 0.9f, my - ry * 1.3f), size = Size(rx * 1.8f, ry * 1.5f))
        }
    }

    // before the first week: a sprout with two small leaves
    if (look.share < 0.04f) {
        val trunk = branches[0]
        val g = look.branchGrowth(0)
        val tip = Offset(px(trunk.x(g)), py(trunk.y(g)))
        for (turn in floatArrayOf(-0.7f, 0.7f)) drawLeaf(tip, leafLength * 0.9f, turn, leafTint, midrib)
    }
}

/** One patch of the drift: how far from the middle and how wide (shares of the tree's scale), how tall, and white or shadow. */
private data class Patch(val across: Float, val half: Float, val height: Float, val white: Boolean)

private val Drift = listOf(
    Patch(0f, 0.47f, 12f, false),
    Patch(-0.14f, 0.27f, 11f, true),
    Patch(0.17f, 0.24f, 9f, true),
    Patch(0f, 0.2f, 8f, true),
)

private const val FALL_MILLIS = 16_000

/** A leaf [length] long with its foot at [at], turned [angle] radians clockwise from straight up. */
private fun DrawScope.drawLeaf(at: Offset, length: Float, angle: Float, color: Color, midrib: Color) {
    withTransform({
        translate(at.x, at.y)
        rotate(angle * 180f / PI.toFloat(), Offset.Zero)
        scale(length, length, Offset.Zero)
    }) {
        drawPath(LeafPath, color)
        drawLine(midrib, Offset.Zero, Offset(0f, -0.92f), strokeWidth = 0.05f)
    }
}
