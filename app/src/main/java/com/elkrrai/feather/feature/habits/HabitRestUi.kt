package com.elkrrai.feather.feature.habits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.habit.HabitKind
import com.elkrrai.feather.domain.habit.HabitState
import com.elkrrai.feather.domain.habit.overview
import com.elkrrai.feather.domain.habit.pauseOn
import com.elkrrai.feather.domain.habit.weekStartOf
import com.elkrrai.feather.feature.taskedit.DueDatePickerDialog
import com.elkrrai.feather.feature.tasklist.ConfirmDialog
import com.elkrrai.feather.ui.brand.BirdIllustration
import com.elkrrai.feather.ui.brand.BirdMood
import com.elkrrai.feather.ui.components.MenuAction
import com.elkrrai.feather.ui.components.OverflowButton
import com.elkrrai.feather.ui.firstDayOfWeek
import com.elkrrai.feather.ui.theme.Space
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** What is being asked about resting a habit: how long to pause it, whether to complete it, or the celebration after. */
internal enum class HabitRest { PAUSE, COMPLETE, CELEBRATE }

/** The menu of a habit, on its card and its pages: Edit, Pause and Mark complete (a resting habit offers the way back), Delete. */
@Composable
internal fun habitMenuActions(
    state: HabitState,
    today: LocalDate,
    onEdit: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onComplete: () -> Unit,
    onDelete: () -> Unit,
): List<MenuAction> {
    val rest = state.pauseOn(today)
    val edit = stringResource(R.string.habit_edit)
    val middle = when {
        rest == null -> stringResource(R.string.habit_pause)
        rest.completed -> stringResource(R.string.habit_start_again)
        else -> stringResource(R.string.habit_resume)
    }
    val complete = stringResource(R.string.habit_complete)
    val delete = stringResource(R.string.action_delete)
    return buildList {
        add(MenuAction(edit, icon = R.drawable.ic_edit, onClick = onEdit))
        if (rest == null) {
            add(MenuAction(middle, icon = R.drawable.ic_pause, onClick = onPause))
        } else {
            add(MenuAction(middle, icon = R.drawable.ic_check, onClick = onResume))
        }
        if (rest?.completed != true) add(MenuAction(complete, icon = R.drawable.ic_check, onClick = onComplete))
        add(MenuAction(delete, icon = R.drawable.ic_delete, danger = true, onClick = onDelete))
    }
}

/** The menu in the top bar of a habit's own pages, with everything it opens. Deleting leaves the page. */
@Composable
internal fun HabitPageMenu(
    state: HabitState,
    today: LocalDate,
    onEdit: () -> Unit,
    onPause: (until: LocalDate?) -> Unit,
    onComplete: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
) {
    var resting by remember { mutableStateOf<HabitRest?>(null) }
    var deleting by remember { mutableStateOf(false) }
    OverflowButton(
        actions = habitMenuActions(
            state = state,
            today = today,
            onEdit = onEdit,
            onPause = { resting = HabitRest.PAUSE },
            onResume = onResume,
            onComplete = { resting = HabitRest.COMPLETE },
            onDelete = { deleting = true },
        ),
    )
    resting?.let { rest ->
        HabitRestDialogs(rest, state, today, onPause = onPause, onComplete = onComplete, onNext = { resting = it })
    }
    if (deleting) {
        ConfirmDialog(
            title = stringResource(R.string.habit_delete_title),
            message = stringResource(R.string.habit_delete_message, state.habit.name),
            onConfirm = {
                deleting = false
                onDelete()
            },
            onDismiss = { deleting = false },
        )
    }
}

/** The pause sheet, the question before completing and the celebration after it, for the habit [state]. */
@Composable
internal fun HabitRestDialogs(
    rest: HabitRest,
    state: HabitState,
    today: LocalDate,
    onPause: (until: LocalDate?) -> Unit,
    onComplete: () -> Unit,
    onNext: (HabitRest?) -> Unit,
) {
    when (rest) {
        HabitRest.PAUSE -> PauseSheet(
            name = state.habit.name,
            today = today,
            onPause = { until ->
                onPause(until)
                onNext(null)
            },
            onDismiss = { onNext(null) },
        )

        HabitRest.COMPLETE -> AlertDialog(
            onDismissRequest = { onNext(null) },
            title = { Text(stringResource(R.string.habit_complete_title, state.habit.name)) },
            text = { Text(stringResource(R.string.habit_complete_body)) },
            confirmButton = {
                Button(onClick = {
                    onComplete()
                    onNext(HabitRest.CELEBRATE)
                }) { Text(stringResource(R.string.habit_complete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { onNext(null) }) { Text(stringResource(R.string.action_cancel)) }
            },
        )

        HabitRest.CELEBRATE -> Celebration(state = state, today = today, onDone = { onNext(null) })
    }
}

/** A short date such as "11 Jan" in the app's language. */
@Composable
internal fun habitDate(date: LocalDate, pattern: String = "d MMM"): String =
    DateTimeFormatter.ofPattern(pattern, LocalConfiguration.current.locales[0]).format(date)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PauseSheet(name: String, today: LocalDate, onPause: (LocalDate?) -> Unit, onDismiss: () -> Unit) {
    var dated by rememberSaveable { mutableStateOf(false) }
    var day by rememberSaveable { mutableStateOf(today.plusWeeks(1).toEpochDay()) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val until = LocalDate.ofEpochDay(day)
    val scheme = MaterialTheme.colorScheme

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = Space.gutter, end = Space.gutter, bottom = Space.x4)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Space.x3),
        ) {
            Text(stringResource(R.string.habit_pause_title, name), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.habit_pause_body), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            Column(Modifier.selectableGroup()) {
                PauseChoice(stringResource(R.string.habit_pause_open), selected = !dated) { dated = false }
                PauseChoice(stringResource(R.string.habit_pause_until), selected = dated) { dated = true }
                if (dated) {
                    OutlinedButton(onClick = { picking = true }, modifier = Modifier.padding(start = Space.x8)) {
                        Icon(painterResource(R.drawable.ic_calendar), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(Space.x2))
                        Text(habitDate(until, "EEE, d MMM"))
                    }
                }
            }
            Text(stringResource(R.string.habit_pause_week_note), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.x2, Alignment.End)) {
                OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                Button(onClick = { onPause(until.takeIf { dated }) }) { Text(stringResource(R.string.habit_pause)) }
            }
        }
    }
    if (picking) {
        DueDatePickerDialog(
            initial = until,
            onConfirm = {
                // a pause ends after the day it begins
                day = maxOf(it, today.plusDays(1)).toEpochDay()
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun PauseChoice(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = Space.x3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(Space.x3))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Shown once, when a habit has just been marked complete: its tree, the owl and what it added up to. */
@Composable
private fun Celebration(state: HabitState, today: LocalDate, onDone: () -> Unit) {
    val firstDay = firstDayOfWeek(LocalConfiguration.current.locales[0])
    val all = state.overview(weekStartOf(today, firstDay), firstDay)
    val since = state.entries.keys.minOrNull() ?: all.weeks.first().weekStart
    val total = if (state.habit.kind == HabitKind.DAYS) {
        pluralStringResource(R.plurals.habit_stats_days, all.total, all.total)
    } else {
        "${all.total} ${state.habit.unit}".trim()
    }
    val stats = listOf(
        pluralStringResource(R.plurals.habit_stats_weeks, all.weeksMet, all.weeksMet),
        total,
        stringResource(R.string.habit_stats_since, habitDate(since)),
    ).joinToString(" · ")

    Dialog(onDismissRequest = onDone) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(Space.x6),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.x2),
            ) {
                Box(Modifier.size(220.dp), contentAlignment = Alignment.BottomEnd) {
                    FinishedTree(state.habit.id, all.weeksMet, Modifier.size(220.dp))
                    BirdIllustration(modifier = Modifier.size(72.dp), mood = BirdMood.HAPPY)
                }
                Text(
                    stringResource(R.string.habit_completed_title, state.habit.name),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stats,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Space.x2))
                Button(onClick = onDone, modifier = Modifier.width(160.dp)) { Text(stringResource(R.string.habit_log_done)) }
            }
        }
    }
}
