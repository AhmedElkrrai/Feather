package com.elkrrai.feather.feature.habits

import com.elkrrai.feather.feature.tasklist.ReorderState
import com.elkrrai.feather.feature.tasklist.DragHandle
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.habit.DAYS_IN_WEEK
import com.elkrrai.feather.domain.habit.DayProgress
import com.elkrrai.feather.domain.habit.HabitKind
import com.elkrrai.feather.domain.habit.HabitState
import com.elkrrai.feather.domain.habit.MAX_DAILY_TARGET
import com.elkrrai.feather.domain.habit.MAX_HABIT_TARGET
import com.elkrrai.feather.domain.habit.canLog
import com.elkrrai.feather.domain.habit.forWeek
import com.elkrrai.feather.domain.habit.queuedAfter
import com.elkrrai.feather.domain.habit.stagesDoneOn
import com.elkrrai.feather.domain.habit.stagesFor
import com.elkrrai.feather.domain.habit.week
import com.elkrrai.feather.domain.habit.usualAmounts
import com.elkrrai.feather.domain.habit.weekStartOf
import com.elkrrai.feather.domain.habit.weeksMetInARow
import com.elkrrai.feather.domain.view.TaskScope
import com.elkrrai.feather.feature.tasklist.ConfirmDialog
import com.elkrrai.feather.feature.tasklist.DrawerActions
import com.elkrrai.feather.feature.tasklist.TaskDrawerContent
import com.elkrrai.feather.ui.LocalPermanentMenu
import com.elkrrai.feather.feature.tasklist.TaskListUiState
import com.elkrrai.feather.ui.brand.BirdMood
import com.elkrrai.feather.feature.rhythm.WeekFeatherButton
import com.elkrrai.feather.ui.components.EmptyState
import com.elkrrai.feather.ui.components.MenuAction
import com.elkrrai.feather.ui.components.OverflowButton
import com.elkrrai.feather.ui.components.SubtaskProgressBar
import com.elkrrai.feather.ui.firstDayOfWeek
import com.elkrrai.feather.ui.rememberHaptics
import com.elkrrai.feather.ui.theme.Space
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * The Habits screen: a card for each habit with its week, where days are logged. It is one of the
 * places the menu leads to, like Today and Goals, so it has the same menu (the burger) and not a back
 * arrow. [listState] is the task list's state, for the counts in the menu.
 */
@Composable
fun HabitsScreen(
    listState: TaskListUiState,
    onSelectScope: (TaskScope) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenRhythm: () -> Unit,
    onOpenNest: () -> Unit,
    onOpenSettings: () -> Unit,
    onNewHabit: () -> Unit,
    onEditHabit: (habitId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitsViewModel = hiltViewModel(),
) {
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    fun closeDrawer() {
        coroutineScope.launch { drawerState.close() }
    }

    // Back closes the menu first, before it leaves the screen.
    BackHandler(enabled = drawerState.currentValue == DrawerValue.Open) { closeDrawer() }

    val drawerActions = DrawerActions(
        onSelect = onSelectScope,
        onOpenTrash = onOpenTrash,
        onOpenHabits = ::closeDrawer,
        onOpenSettings = onOpenSettings,
        onOpenRhythm = onOpenRhythm,
        onOpenNest = onOpenNest,
        onClose = ::closeDrawer,
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                TaskDrawerContent(
                    state = listState,
                    actions = drawerActions,
                    highlightScope = false,
                    habitsSelected = true,
                )
            }
        },
        modifier = modifier,
    ) {
        HabitsContent(
            habits = habits,
            onMenuClick = { coroutineScope.launch { drawerState.open() } },
            onNewHabit = onNewHabit,
            onEditHabit = onEditHabit,
            onSetStageDone = viewModel::setStageDone,
            onSetAmount = viewModel::setAmount,
            onAddLog = viewModel::addLog,
            onChangeLog = viewModel::changeLog,
            onDeleteLog = viewModel::deleteLog,
            onReorder = viewModel::reorder,
            onDelete = viewModel::delete,
        )
    }
}

private sealed interface HabitDialog {
    data class Delete(val id: String) : HabitDialog
    data class Stages(val id: String, val date: LocalDate) : HabitDialog
    data class SetAmount(val id: String, val date: LocalDate) : HabitDialog
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HabitsContent(
    habits: List<HabitState>?,
    onMenuClick: () -> Unit,
    onNewHabit: () -> Unit,
    onEditHabit: (habitId: String) -> Unit,
    onSetAmount: (String, LocalDate, Int) -> Unit,
    onSetStageDone: (habitId: String, date: LocalDate, stageId: String, done: Boolean) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
    onReorder: (List<String>) -> Unit = {},
    today: LocalDate = LocalDate.now(),
    onAddLog: (habitId: String, date: LocalDate, amount: Int) -> Unit = { _, _, _ -> },
    onChangeLog: (habitId: String, logId: String, amount: Int) -> Unit = { _, _, _ -> },
    onDeleteLog: (habitId: String, logId: String) -> Unit = { _, _ -> },
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = firstDayOfWeek(locale)
    val weekStart = weekStartOf(today, firstDay)
    var dialog by remember { mutableStateOf<HabitDialog?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.habits_title), style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    if (!LocalPermanentMenu.current) {
                        IconButton(onClick = onMenuClick) {
                            Icon(painterResource(R.drawable.ic_menu), stringResource(R.string.action_open_menu))
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            WeekFeatherButton(description = stringResource(R.string.habit_new), onClick = onNewHabit)
        },
    ) { padding ->
        when {
            habits == null -> Box(Modifier.fillMaxSize().padding(padding))

            habits.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    title = stringResource(R.string.habits_empty_title),
                    body = stringResource(R.string.habits_empty_body),
                    mood = BirdMood.IDLE,
                )
            }

            else -> {
                // Cards can be dragged into any order: the list shows a local copy of the saved order, which the drag rearranges,
                // and the new order of ids goes to the saved habits when the finger lifts.
                val listState = rememberLazyListState()
                val haptics = rememberHaptics()
                // The copy outlives a new saved list, so a log or an edit that arrives mid-drag does not cancel the drag.
                val order = remember { mutableStateListOf<HabitState>().apply { addAll(habits) } }
                val currentOnReorder by rememberUpdatedState(onReorder)
                val reorder = remember(listState, order, haptics) {
                    ReorderState(listState, order, { it.habit.id }, haptics) { ids -> currentOnReorder(ids) }
                }
                // a new saved list replaces the copy, but not while a card is held
                LaunchedEffect(habits) {
                    snapshotFlow { reorder.draggingId }.first { it == null }
                    order.clear()
                    order.addAll(habits)
                }
                // one card has nothing to be put before or after
                val canReorder = order.size > 1
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Space.gutter,
                        end = Space.gutter,
                        top = padding.calculateTopPadding() + Space.x2,
                        bottom = padding.calculateBottomPadding() + 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Space.x3),
                ) {
                    items(order, key = { it.habit.id }) { state ->
                        val id = state.habit.id
                        val index = order.indexOfFirst { it.habit.id == id }
                        Box(
                            if (reorder.draggingId == id) {
                                Modifier.zIndex(1f).graphicsLayer { translationY = reorder.offset }
                            } else {
                                Modifier.animateItem()
                            },
                        ) {
                            HabitCard(
                                state = state,
                                today = today,
                                weekStart = weekStart,
                                locale = locale,
                                onLog = { date, amount -> onSetAmount(id, date, amount) },
                                onPickAmount = { date -> dialog = HabitDialog.SetAmount(id, date) },
                                onPickStages = { date -> dialog = HabitDialog.Stages(id, date) },
                                onEdit = { onEditHabit(id) },
                                onDelete = { dialog = HabitDialog.Delete(id) },
                                dragHandle = if (canReorder) ({ DragHandle(reorder, id) }) else null,
                                onMoveUp = if (canReorder && index > 0) ({ reorder.moveBy(id, -1) }) else null,
                                onMoveDown = if (canReorder && index < order.lastIndex) ({ reorder.moveBy(id, 1) }) else null,
                            )
                        }
                    }
                }
            }
        }
    }

    when (val open = dialog) {
        null -> Unit

        is HabitDialog.Delete -> habits?.firstOrNull { it.habit.id == open.id }?.let { state ->
            ConfirmDialog(
                title = stringResource(R.string.habit_delete_title),
                message = stringResource(R.string.habit_delete_message, state.habit.name),
                onConfirm = {
                    onDelete(state.habit.id)
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
        }

        is HabitDialog.Stages -> habits?.firstOrNull { it.habit.id == open.id }?.let { state ->
            StageChecklistDialog(
                title = stringResource(
                    R.string.habit_amount_title,
                    state.habit.name,
                    open.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                ),
                stages = state.stagesFor(weekStart),
                done = state.stagesDoneOn(open.date),
                onToggle = { stage, done -> onSetStageDone(state.habit.id, open.date, stage.id, done) },
                onDismiss = { dialog = null },
            )
        }

        is HabitDialog.SetAmount -> habits?.firstOrNull { it.habit.id == open.id }?.let { state ->
            if (state.habit.kind == HabitKind.AMOUNT) {
                val progress = state.week(weekStart)
                HabitLogDialog(
                    title = state.habit.name,
                    weekday = open.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                    isToday = open.date == today,
                    dayTotal = state.entries[open.date] ?: 0,
                    weekTotal = progress.total,
                    weekTarget = progress.target,
                    logs = state.logs[open.date].orEmpty(),
                    usual = state.usualAmounts(),
                    onAdd = { onAddLog(state.habit.id, open.date, it) },
                    onChange = { logId, amount -> onChangeLog(state.habit.id, logId, amount) },
                    onDelete = { onDeleteLog(state.habit.id, it) },
                    onDismiss = { dialog = null },
                )
            } else {
                AmountDialog(
                    title = stringResource(
                        R.string.habit_amount_title,
                        state.habit.unit.ifBlank { state.habit.name },
                        open.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                    ),
                    initial = state.entries[open.date] ?: 0,
                    onSet = { amount ->
                        onSetAmount(state.habit.id, open.date, amount)
                        dialog = null
                    },
                    onDismiss = { dialog = null },
                )
            }
        }
    }
}

/** One habit: its name, how far this week is, the seven days to log, and a quiet line about weeks in a row. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitCard(
    state: HabitState,
    today: LocalDate,
    weekStart: LocalDate,
    locale: Locale,
    onLog: (LocalDate, Int) -> Unit,
    onPickAmount: (LocalDate) -> Unit,
    onPickStages: (LocalDate) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    /** The grip that drags the card, shown only when there is more than one card. */
    dragHandle: (@Composable () -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val moveUpLabel = stringResource(R.string.action_move_up)
    val moveDownLabel = stringResource(R.string.action_move_down)
    val progress = state.week(weekStart)
    val goal = progress.goal
    val queued = state.goals.queuedAfter(weekStart)
    val inARow = state.weeksMetInARow(weekStart)
    val daily = goal?.dailyTarget ?: 1
    // a habit with named times is logged by ticking them, not by counting taps
    val staged = state.stagesFor(weekStart).isNotEmpty()

    Surface(
        modifier = Modifier.semantics {
            // TalkBack: the same moves as the drag, without a finger
            customActions = buildList {
                if (onMoveUp != null) add(CustomAccessibilityAction(moveUpLabel) { onMoveUp(); true })
                if (onMoveDown != null) add(CustomAccessibilityAction(moveDownLabel) { onMoveDown(); true })
            }
        },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(Modifier.padding(start = Space.x4, end = Space.x1, top = Space.x2, bottom = Space.x4)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(vertical = Space.x2),
                )
                dragHandle?.invoke()
                OverflowButton(
                    actions = listOf(
                        MenuAction(stringResource(R.string.habit_edit)) { onEdit() },
                        MenuAction(stringResource(R.string.action_delete)) { onDelete() },
                    ),
                )
            }
            Column(Modifier.padding(end = Space.x3)) {
                Text(
                    text = if (state.habit.kind == HabitKind.DAYS) {
                        pluralStringResource(R.plurals.habit_progress_days, progress.target, progress.total, progress.target)
                    } else {
                        stringResource(R.string.habit_progress_amount, progress.total, progress.target, state.habit.unit).trim()
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                if (state.habit.kind == HabitKind.DAYS && daily > 1) {
                    val parts = state.stagesFor(weekStart).size
                    Text(
                        text = if (parts > daily) {
                            stringResource(R.string.habit_daily_needs_parts, daily, parts)
                        } else {
                            pluralStringResource(R.plurals.habit_daily_needs, daily, daily)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(Space.x2))
                SubtaskProgressBar(done = progress.total.coerceAtMost(progress.target), total = progress.target)
                Spacer(Modifier.height(Space.x3))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    progress.days.forEach { day ->
                        DayCell(
                            day = day,
                            isToday = day.date == today,
                            enabled = canLog(day.date, weekStart, today),
                            dailyTarget = daily,
                            amountHabit = state.habit.kind == HabitKind.AMOUNT,
                            label = day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                            fullName = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                            onTap = {
                                when {
                                    staged -> onPickStages(day.date)
                                    state.habit.kind == HabitKind.AMOUNT -> onPickAmount(day.date)
                                    daily <= 1 -> onLog(day.date, if (day.amount > 0) 0 else 1)
                                    else -> onLog(day.date, if (day.amount >= daily) 0 else day.amount + 1)
                                }
                            },
                            onLongTap = { if (staged) onPickStages(day.date) else onPickAmount(day.date) },
                        )
                    }
                }
                if (inARow >= 2) {
                    Spacer(Modifier.height(Space.x3))
                    Text(
                        text = pluralStringResource(R.plurals.habit_weeks_in_a_row, inARow, inARow),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                if (queued != null) {
                    Spacer(Modifier.height(Space.x1))
                    Text(
                        text = if (state.habit.kind == HabitKind.DAYS) {
                            if (queued.dailyTarget > 1) {
                                pluralStringResource(R.plurals.habit_next_week_days_times, queued.target, queued.target, queued.dailyTarget)
                            } else {
                                pluralStringResource(R.plurals.habit_next_week_days, queued.target, queued.target)
                            }
                        } else {
                            stringResource(R.string.habit_next_week_amount, queued.target, state.habit.unit).trim()
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** A day of the week: a round mark that is filled when the day counts, with the weekday letter under it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DayCell(
    day: DayProgress,
    isToday: Boolean,
    enabled: Boolean,
    dailyTarget: Int,
    amountHabit: Boolean,
    label: String,
    fullName: String,
    onTap: () -> Unit,
    onLongTap: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val description = if (day.done) {
        stringResource(R.string.habit_day_done, fullName)
    } else {
        stringResource(R.string.habit_day_open, fullName)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .semantics { contentDescription = description }
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptics.tick()
                    onTap()
                },
                onLongClick = {
                    haptics.longPress()
                    onLongTap()
                },
            )
            .padding(vertical = Space.x1),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(if (day.done) scheme.primary else scheme.surface, CircleShape)
                .then(
                    if (day.done) {
                        Modifier
                    } else {
                        Modifier.border(BorderStroke(1.5.dp, if (isToday) scheme.primary else scheme.outlineVariant), CircleShape)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                day.done && !amountHabit && dailyTarget <= 1 ->
                    Icon(painterResource(R.drawable.ic_check), null, Modifier.size(20.dp), tint = scheme.onPrimary)

                day.amount > 0 -> Text(
                    text = day.amount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (day.done) scheme.onPrimary else scheme.onSurface,
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (enabled) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.4f),
        )
    }
}

/** The amount logged on a day, as a number to set (0 clears the day). */
@Composable
internal fun AmountDialog(title: String, initial: Int, onSet: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(if (initial > 0) initial.toString() else "") }
    val value = text.toIntOrNull() ?: if (text.isEmpty()) 0 else null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter(Char::isDigit).trimStart('0').take(5) },
                label = { Text(stringResource(R.string.habit_amount_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { value?.let(onSet) }, enabled = value != null) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
