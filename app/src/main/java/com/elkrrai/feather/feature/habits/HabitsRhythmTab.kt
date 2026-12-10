package com.elkrrai.feather.feature.habits

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.habit.HabitState
import com.elkrrai.feather.domain.habit.history
import com.elkrrai.feather.domain.habit.overview
import com.elkrrai.feather.domain.habit.weeksMetInARow
import com.elkrrai.feather.ui.LocalPermanentMenu
import com.elkrrai.feather.ui.brand.BirdMood
import com.elkrrai.feather.ui.components.EmptyState
import com.elkrrai.feather.ui.theme.Space
import com.elkrrai.feather.ui.theme.featherColors
import com.elkrrai.feather.ui.theme.leafColor
import com.elkrrai.feather.ui.theme.rememberSeason
import java.time.DayOfWeek
import java.time.LocalDate
import com.elkrrai.feather.domain.habit.pauseOn
import com.elkrrai.feather.domain.habit.WeekProgress
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.alpha

/** How many weeks the Habits tab of Your rhythm looks back. */
private const val WEEKS_SHOWN = 8

/**
 * The Habits tab of Your rhythm: for each habit the last eight weeks, one bar a week that rises with
 * how much of that week's goal was reached (a week that met it is the full colour), and a quiet line
 * about weeks in a row. A week that was not met is only a shorter bar: no red, no "you missed". Tapping
 * a card opens the tree of that habit; a card whose tree has grown since it was last opened says so.
 */
@Composable
fun HabitsRhythmTab(
    habits: List<HabitState>?,
    weekStart: LocalDate,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onOpenHabit: (habitId: String) -> Unit = {},
    onOpenOverview: (habitId: String) -> Unit = {},
    onOpenTree: (habitId: String) -> Unit = {},
    /** For each habit: how many met weeks its tree had when it was last opened. */
    treesSeen: Map<String, Int> = emptyMap(),
    firstDay: DayOfWeek = DayOfWeek.MONDAY,
) {
    when {
        habits == null -> Box(modifier.fillMaxSize().padding(contentPadding))

        habits.isEmpty() -> Box(modifier.fillMaxSize().padding(contentPadding)) {
            EmptyState(
                title = stringResource(R.string.habits_rhythm_empty_title),
                body = stringResource(R.string.habits_rhythm_empty_body),
                mood = BirdMood.IDLE,
            )
        }

        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Space.gutter,
                end = Space.gutter,
                top = contentPadding.calculateTopPadding() + Space.x2,
                bottom = contentPadding.calculateBottomPadding() + Space.x8,
            ),
            verticalArrangement = Arrangement.spacedBy(Space.x3),
        ) {
            // active habits first, then the paused ones, then the completed ones
            val today = LocalDate.now()
            val ordered = habits.sortedBy { state -> state.pauseOn(today)?.let { if (it.completed) 2 else 1 } ?: 0 }
            items(ordered, key = { it.habit.id }) { state ->
                val rest = state.pauseOn(today)
                if (rest != null) {
                    RestingHistoryCard(state, weekStart, firstDay, rest.completed, onOpenTree = { onOpenTree(state.habit.id) })
                    return@items
                }
                val metWeeks = remember(state, weekStart, firstDay) { state.overview(weekStart, firstDay).weeksMet }
                HabitHistoryCard(
                    state = state,
                    weekStart = weekStart,
                    treeGrew = metWeeks > (treesSeen[state.habit.id] ?: 0),
                    onOpenWeek = { onOpenHabit(state.habit.id) },
                    onOpenOverview = { onOpenOverview(state.habit.id) },
                    onOpenTree = { onOpenTree(state.habit.id) },
                )
            }
        }
    }
}

@Composable
private fun HabitHistoryCard(
    state: HabitState,
    weekStart: LocalDate,
    treeGrew: Boolean,
    onOpenWeek: () -> Unit,
    onOpenOverview: () -> Unit,
    onOpenTree: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    // on a tablet the card is taller, its bars higher and its buttons roomier
    val tablet = LocalPermanentMenu.current
    val weeks = state.history(weekStart, WEEKS_SHOWN)
    // a skipped week (paused, and not met) is not one of the weeks counted
    val existed = weeks.filter { it.goal != null && !it.skipped }
    val met = existed.count { it.met }
    val inARow = state.weeksMetInARow(weekStart)
    val summary = pluralStringResource(R.plurals.habit_history_summary, existed.size, met, existed.size)

    // the card opens the habit's tree; the two buttons in it open the weeks
    Surface(
        onClick = onOpenTree,
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainer,
        modifier = Modifier.border(androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant), RoundedCornerShape(20.dp)),
    ) {
        Column(Modifier.padding(if (tablet) Space.x6 else Space.x4)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(text = state.habit.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
                if (treeGrew) {
                    Spacer(Modifier.width(Space.x2))
                    TreeGrewBadge()
                }
            }
            Spacer(Modifier.height(Space.x3))
            WeekBars(weeks, summary, tablet)
            if (inARow >= 2) {
                Spacer(Modifier.height(Space.x3))
                Text(
                    text = pluralStringResource(R.plurals.habit_weeks_in_a_row, inARow, inARow),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(if (tablet) Space.x4 else Space.x3))
            // on a tablet the buttons keep a comfortable size side by side, instead of stretching across the whole card
            val buttonSize = if (tablet) Modifier.heightIn(min = 68.dp).widthIn(min = 220.dp) else Modifier
            Row(horizontalArrangement = Arrangement.spacedBy(if (tablet) Space.x4 else Space.x2)) {
                OutlinedButton(
                    onClick = onOpenWeek,
                    modifier = (if (tablet) Modifier else Modifier.weight(1f)).then(buttonSize),
                    contentPadding = if (tablet) PaddingValues(horizontal = 40.dp, vertical = 16.dp) else ButtonDefaults.ContentPadding,
                ) {
                    Text(stringResource(R.string.habit_btn_this_week), style = if (tablet) MaterialTheme.typography.titleMedium else LocalTextStyle.current)
                }
                OutlinedButton(
                    onClick = onOpenOverview,
                    modifier = (if (tablet) Modifier else Modifier.weight(1f)).then(buttonSize),
                    contentPadding = if (tablet) PaddingValues(horizontal = 40.dp, vertical = 16.dp) else ButtonDefaults.ContentPadding,
                ) {
                    Text(stringResource(R.string.habit_btn_all_time), style = if (tablet) MaterialTheme.typography.titleMedium else LocalTextStyle.current)
                }
            }
        }
    }
}

/** One bar a week; a week that was skipped for a pause is only a dashed outline, so it does not look missed. */
@Composable
private fun WeekBars(weeks: List<WeekProgress>, summary: String, tablet: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val track = scheme.surfaceVariant
    val full = scheme.primary
    val partial = scheme.primary.copy(alpha = 0.45f)
    val outline = scheme.onSurfaceVariant
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(if (tablet) 128.dp else 56.dp)
            .semantics { contentDescription = summary },
    ) {
        val gap = 6.dp.toPx()
        val barWidth = (size.width - gap * (weeks.size - 1)) / weeks.size
        // on a tablet the bars are much wider, so their corners stay a fixed size instead of swelling into blobs
        val radius = CornerRadius(if (tablet) minOf(barWidth / 3f, 10.dp.toPx()) else barWidth / 3f)
        val line = 1.dp.toPx()
        val dashed = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
        weeks.forEachIndexed { index, week ->
            val x = index * (barWidth + gap)
            if (week.goal == null) return@forEachIndexed
            if (week.skipped) {
                drawRoundRect(outline, Offset(x + line / 2f, line / 2f), Size(barWidth - line, size.height - line), radius, style = dashed)
                return@forEachIndexed
            }
            drawRoundRect(track, topLeft = Offset(x, 0f), size = Size(barWidth, size.height), cornerRadius = radius)
            if (week.fraction > 0f) {
                val height = maxOf(size.height * week.fraction, 4.dp.toPx())
                drawRoundRect(
                    color = if (week.met) full else partial,
                    topLeft = Offset(x, size.height - height),
                    size = Size(barWidth, height),
                    cornerRadius = radius,
                )
            }
        }
    }
}

/** A paused or completed habit, dimmed: its numbers, and for a paused one its weeks. A tap opens its tree. */
@Composable
private fun RestingHistoryCard(state: HabitState, weekStart: LocalDate, firstDay: DayOfWeek, completed: Boolean, onOpenTree: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val all = remember(state, weekStart, firstDay) { state.overview(weekStart, firstDay) }
    val summary = pluralStringResource(R.plurals.habit_history_all, all.weeksSoFar, all.weeksMet, all.weeksSoFar)
    Surface(
        onClick = onOpenTree,
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainer,
        modifier = Modifier
            .alpha(0.55f)
            .border(androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant), RoundedCornerShape(20.dp)),
    ) {
        Column(Modifier.fillMaxWidth().padding(Space.x4)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(state.habit.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(if (completed) R.string.habit_state_completed else R.string.habit_state_paused),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            if (!completed) {
                Spacer(Modifier.height(Space.x3))
                WeekBars(state.history(weekStart, WEEKS_SHOWN), summary, LocalPermanentMenu.current)
            }
        }
    }
}

/**
 * A small leaf-coloured pill on a habit's card: its tree has grown since the person last looked, so the card is worth
 * a tap. It goes away once the tree has been opened.
 */
@Composable
private fun TreeGrewBadge() {
    val leaf = MaterialTheme.featherColors.leafColor(rememberSeason())
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(leaf.copy(alpha = 0.18f), RoundedCornerShape(percent = 50))
            .padding(horizontal = Space.x2, vertical = Space.x1),
    ) {
        Box(Modifier.size(8.dp).background(leaf, CircleShape))
        Spacer(Modifier.width(Space.x1))
        Text(
            text = stringResource(R.string.habit_tree_new_growth),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
