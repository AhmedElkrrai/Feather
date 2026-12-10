package com.elkrrai.feather.feature.habits

import com.elkrrai.feather.ui.components.BackButton
import java.time.format.TextStyle
import com.elkrrai.feather.domain.habit.stagesDoneOn
import com.elkrrai.feather.domain.habit.stagesFor
import android.text.format.DateUtils
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.habit.DAYS_IN_WEEK
import com.elkrrai.feather.domain.habit.HabitKind
import com.elkrrai.feather.domain.habit.HabitState
import com.elkrrai.feather.domain.habit.coveringFrom
import com.elkrrai.feather.domain.habit.firstWeekStart
import com.elkrrai.feather.domain.habit.week
import com.elkrrai.feather.domain.habit.weekStartOf
import com.elkrrai.feather.ui.firstDayOfWeek
import com.elkrrai.feather.ui.theme.Space
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first

/** One habit looked back on week by week: a page for each week, each a leaf of seven days. */
@Composable
fun HabitDetailScreen(
    onBack: () -> Unit,
    onEditHabit: (habitId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitDetailViewModel = hiltViewModel(),
) {
    val habit by viewModel.habit.collectAsStateWithLifecycle()
    val swipeHint by viewModel.swipeHint.collectAsStateWithLifecycle()
    HabitDetailContent(
        habit = habit,
        initialWeek = viewModel.initialWeek,
        showSwipeHint = swipeHint,
        onCheckSwipeHint = viewModel::decideSwipeHint,
        onBack = onBack,
        modifier = modifier,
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
internal fun HabitDetailContent(
    habit: HabitState?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialWeek: LocalDate? = null,
    showSwipeHint: Boolean = false,
    onCheckSwipeHint: (hasEarlierWeek: Boolean, thisWeek: LocalDate) -> Unit = { _, _ -> },
    today: LocalDate = LocalDate.now(),
    menu: @Composable (HabitState) -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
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
        WeeksPager(
            habit = habit,
            today = today,
            initialWeek = initialWeek,
            showSwipeHint = showSwipeHint,
            onCheckSwipeHint = onCheckSwipeHint,
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
private fun WeeksPager(
    habit: HabitState,
    today: LocalDate,
    initialWeek: LocalDate?,
    showSwipeHint: Boolean,
    onCheckSwipeHint: (hasEarlierWeek: Boolean, thisWeek: LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val context = LocalContext.current
    val firstDay = firstDayOfWeek(locale)
    val currentStart = weekStartOf(today, firstDay)

    // From the week the habit began to this week; a goal counts from the first page on.
    val firstStart = remember(habit, firstDay) { habit.firstWeekStart(currentStart, firstDay) }
    val pageCount = (ChronoUnit.WEEKS.between(firstStart, currentStart) + 1).toInt().coerceAtLeast(1)
    // This week, or the week a tap in the all-time view asked for.
    val startPage = initialWeek
        ?.let { ChronoUnit.WEEKS.between(firstStart, weekStartOf(it, firstDay)).toInt().coerceIn(0, pageCount - 1) }
        ?: (pageCount - 1)
    val pager = rememberPagerState(initialPage = startPage) { pageCount }
    // The first goal also covers a first page that starts a little before it (a changed week start).
    val shown = remember(habit, firstStart) { habit.coveringFrom(firstStart) }
    val zone = remember { ZoneId.systemDefault() }
    // the day whose parts are open in a dialog
    var partsDay by remember { mutableStateOf<LocalDate?>(null) }

    // A hint that there are earlier weeks to swipe to, now and then (see shouldShowSwipeHint).
    LaunchedEffect(pageCount > 1) { onCheckSwipeHint(pageCount > 1, currentStart) }
    var swiped by remember { mutableStateOf(false) }
    LaunchedEffect(showSwipeHint) {
        if (showSwipeHint) {
            snapshotFlow { pager.currentPage }.drop(1).first()
            swiped = true
        }
    }

    Column(modifier.fillMaxSize()) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().weight(1f)) { page ->
            val weekStart = firstStart.plusWeeks(page.toLong())
            val progress = shown.week(weekStart)
            val range = DateUtils.formatDateRange(
                context,
                weekStart.atStartOfDay(zone).toInstant().toEpochMilli(),
                // the last moment of the last day: a range that ends at midnight is shown without that day
                weekStart.plusDays(DAYS_IN_WEEK.toLong()).atStartOfDay(zone).toInstant().toEpochMilli() - 1,
                DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH,
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = Space.gutter, end = Space.gutter, bottom = Space.x6),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.x2),
            ) {
                Spacer(Modifier.height(Space.x4))
                Text(text = range, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(
                    text = if (weekStart == currentStart) stringResource(R.string.habit_this_week) else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.height(20.dp),
                )
                Spacer(Modifier.height(Space.x2))
                // the leaf takes all the room between the header and the summary
                // a habit with parts: a tap on a day shows which parts were done that day (history is looked at, not changed)
                WeekLeaf(
                    week = progress,
                    today = today,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    style = leafStyleFor(habit.habit),
                    onDayClick = if (habit.stagesFor(weekStart).isNotEmpty()) ({ date -> partsDay = date }) else null,
                )
                Spacer(Modifier.height(Space.x2))

                val goal = progress.goal
                Text(
                    text = if (habit.habit.kind == HabitKind.DAYS) {
                        pluralStringResource(R.plurals.habit_progress_days, progress.target, progress.total, progress.target)
                    } else {
                        stringResource(R.string.habit_progress_amount, progress.total, progress.target, habit.habit.unit).trim()
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (goal != null) {
                    Text(
                        text = when {
                            habit.habit.kind == HabitKind.AMOUNT ->
                                stringResource(R.string.habit_goal_amount, goal.target, habit.habit.unit).trim()
                            goal.dailyTarget > 1 -> pluralStringResource(R.plurals.habit_goal_days_times, goal.target, goal.target, goal.dailyTarget)
                            else -> pluralStringResource(R.plurals.habit_goal_days, goal.target, goal.target)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (progress.met) {
                    Text(
                        text = stringResource(R.string.habit_week_met),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().navigationBarsPadding()) {
            if (showSwipeHint) SwipeHint(visible = !swiped)
        }
    }

    partsDay?.let { date ->
        StageHistoryDialog(
            title = stringResource(
                R.string.habit_amount_title,
                habit.habit.name,
                date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
            ),
            stages = habit.stagesFor(weekStartOf(date, firstDay)),
            done = habit.stagesDoneOn(date),
            onDismiss = { partsDay = null },
        )
    }
}

/** A quiet line under the leaf: swipe to see the weeks before. It fades once the person has swiped. */
@Composable
private fun SwipeHint(visible: Boolean) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, label = "swipeHint")
    Row(
        modifier = Modifier.fillMaxWidth().alpha(alpha).padding(bottom = Space.x4),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // the arrow points toward the earlier weeks, and turns round in a right-to-left language
        Icon(
            painterResource(R.drawable.ic_arrow_back),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(Space.x2))
        Text(
            text = stringResource(R.string.habit_swipe_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
