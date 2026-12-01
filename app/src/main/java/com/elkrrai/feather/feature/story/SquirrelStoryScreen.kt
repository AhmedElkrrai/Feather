package com.elkrrai.feather.feature.story

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.habit.STORY_CHAPTERS
import com.elkrrai.feather.domain.habit.storyChapterOpen
import com.elkrrai.feather.domain.habit.storyStartChapter
import com.elkrrai.feather.domain.habit.storyWeeksFor
import com.elkrrai.feather.ui.brand.rememberBirdMotionAllowed
import com.elkrrai.feather.ui.theme.DayPhase
import com.elkrrai.feather.ui.theme.NestShapes
import com.elkrrai.feather.ui.theme.Space
import com.elkrrai.feather.ui.theme.featherColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The line under each chapter. */
private val StoryLines = intArrayOf(
    R.string.story_line_1, R.string.story_line_2, R.string.story_line_3, R.string.story_line_4,
    R.string.story_line_5, R.string.story_line_6, R.string.story_line_7, R.string.story_line_8,
    R.string.story_line_9, R.string.story_line_10, R.string.story_line_11, R.string.story_line_12,
)

/** The chapter in which the two sleep, and which of its pictures that is: it gets a small z. */
private const val SLEEP_CHAPTER = 6
private const val SLEEP_PICTURE = 3

/** The squirrel family: a chapter to a page, its little scene playing; swipe for the one before or after. */
@Composable
fun SquirrelStoryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SquirrelStoryViewModel = hiltViewModel(),
) {
    val best by viewModel.bestWeeksMet.collectAsStateWithLifecycle()
    SquirrelStoryContent(best, onBack, modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SquirrelStoryContent(bestWeeksMet: Int?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.squirrel_title), style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        if (bestWeeksMet == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        val pager = rememberPagerState(initialPage = storyStartChapter(bestWeeksMet)) { STORY_CHAPTERS }
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HorizontalPager(state = pager) { page ->
                ChapterPage(pager, page, storyChapterOpen(page, bestWeeksMet))
            }
            Dots(pager.currentPage, bestWeeksMet)
            val open = storyChapterOpen(pager.currentPage, bestWeeksMet)
            Text(
                text = if (open) {
                    stringResource(R.string.story_swipe)
                } else {
                    stringResource(R.string.story_locked_hint, storyWeeksFor(pager.currentPage))
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Space.gutter, vertical = Space.x4),
            )
        }
    }
}

@Composable
private fun ChapterPage(pager: PagerState, page: Int, open: Boolean) {
    val (top, bottom) = MaterialTheme.featherColors.sky.getValue(DayPhase.Day)
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.x4)
                .height(340.dp)
                .clip(NestShapes.extraLarge)
                .background(Brush.verticalGradient(listOf(top, bottom))),
        ) {
            StoryScene(page, open, playing = pager.settledPage == page, modifier = Modifier.fillMaxSize())
            if (page > 0) {
                Arrow("‹", stringResource(R.string.story_previous), Modifier.align(Alignment.CenterStart)) {
                    scope.launch { pager.animateScrollToPage(page - 1) }
                }
            }
            if (page < STORY_CHAPTERS - 1) {
                Arrow("›", stringResource(R.string.story_next), Modifier.align(Alignment.CenterEnd)) {
                    scope.launch { pager.animateScrollToPage(page + 1) }
                }
            }
        }
        Text(
            text = stringResource(R.string.story_chapter, page + 1, STORY_CHAPTERS),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space.x4),
        )
        Text(
            text = stringResource(if (open) StoryLines[page] else R.string.story_not_yet),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Space.gutter, vertical = Space.x1),
        )
    }
}

/** An arrow at the side of the card; mirrored by itself where the pages run right to left. */
@Composable
private fun Arrow(mark: String, description: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(mark, fontSize = 30.sp, color = Color(0x73F6ECD8))
    }
}

/** One dot for each chapter: the current one long, the open ones bright, the rest dim. */
@Composable
private fun Dots(current: Int, bestWeeksMet: Int) {
    Row(Modifier.padding(top = Space.x3), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        repeat(STORY_CHAPTERS) { index ->
            val color = when {
                index == current -> MaterialTheme.colorScheme.primary
                storyChapterOpen(index, bestWeeksMet) -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Box(
                Modifier
                    .size(width = if (index == current) 20.dp else 8.dp, height = 8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

/**
 * The little scene of a chapter: its pictures one after another, over and over, while its page is the one on show. A chapter
 * not yet open is only the grey shape of its last picture. With motion off it stands at that last picture.
 */
@Composable
private fun StoryScene(chapter: Int, open: Boolean, playing: Boolean, modifier: Modifier = Modifier) {
    val art = STORY_ART[chapter]
    val resources = LocalContext.current.resources
    val images = remember(chapter) { art.pictures.map { ImageBitmap.imageResource(resources, it.res) } }
    val moving = rememberBirdMotionAllowed()
    val last = art.pictures.lastIndex
    var index by remember(chapter) { mutableIntStateOf(0) }
    LaunchedEffect(chapter, open, playing, moving) {
        if (!open || !moving) {
            index = last
            return@LaunchedEffect
        }
        index = 0
        if (!playing) return@LaunchedEffect
        while (true) {
            delay(if (index == last) HOLD_LAST_MILLIS else HOLD_MILLIS)
            index = if (index == last) 0 else index + 1
        }
    }
    val measurer = rememberTextMeasurer()
    Crossfade(targetState = index, animationSpec = tween(BLEND_MILLIS), label = "story", modifier = modifier) { shown ->
        Canvas(Modifier.fillMaxSize()) {
            val ground = size.height - 34.dp.toPx()
            drawLine(Color(0xFF1A3848), Offset(0f, ground + 3.dp.toPx()), Offset(size.width, ground + 3.dp.toPx()), 2.dp.toPx())
            // one size for the whole chapter: it fits the card, and an adult is never taller than 170dp
            val widest = art.pictures.maxOf { it.width }
            val tallest = art.pictures.maxOf { it.height }
            val unit = minOf(
                size.width * 0.94f / widest,
                (ground - 12.dp.toPx()) / tallest,
                170.dp.toPx() / STORY_ADULT_PIXELS,
            )
            val picture = art.pictures[shown]
            val width = picture.width * unit
            val height = picture.height * unit
            // where the home stands to the right, the pictures line up by that side so it stays put
            val left = if (art.holdRight) (size.width + widest * unit) / 2f - width else (size.width - width) / 2f
            drawPicture(images[shown], left, ground - height, width, height, open)
            if (open && chapter == SLEEP_CHAPTER && shown == SLEEP_PICTURE) {
                val style = TextStyle(color = Color(0xFFCFD8DC), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                drawText(measurer, "z", Offset(size.width / 2f + 6.dp.toPx(), ground - height - 4.dp.toPx()), style)
                drawText(measurer, "z", Offset(size.width / 2f + 20.dp.toPx(), ground - height - 18.dp.toPx()), style.copy(fontSize = 13.sp))
            }
        }
    }
}

private fun DrawScope.drawPicture(image: ImageBitmap, left: Float, top: Float, width: Float, height: Float, open: Boolean) {
    drawImage(
        image = image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset(left.toInt(), top.toInt()),
        dstSize = IntSize(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1)),
        alpha = if (open) 1f else 0.75f,
        colorFilter = if (open) null else ColorFilter.tint(Color(0xFF3B4248)),
        filterQuality = FilterQuality.Medium,
    )
}

private const val HOLD_MILLIS = 750L
private const val HOLD_LAST_MILLIS = 1_500L
private const val BLEND_MILLIS = 150
