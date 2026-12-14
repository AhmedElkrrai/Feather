package com.elkrrai.feather.feature.habits

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.habit.DayTime
import com.elkrrai.feather.domain.habit.HabitKind
import com.elkrrai.feather.domain.habit.MAX_DAILY_TARGET
import com.elkrrai.feather.domain.habit.MAX_STAGES
import com.elkrrai.feather.domain.habit.StageMode
import com.elkrrai.feather.ui.components.BackButton
import com.elkrrai.feather.ui.components.CardDivider
import com.elkrrai.feather.ui.components.CardRow
import com.elkrrai.feather.ui.components.FieldSection
import com.elkrrai.feather.ui.components.FormCard
import com.elkrrai.feather.ui.components.FormHint
import com.elkrrai.feather.ui.components.ReminderWarning
import com.elkrrai.feather.ui.components.SectionTitle
import com.elkrrai.feather.ui.components.SegmentedSwitch
import com.elkrrai.feather.ui.components.SwitchRow
import com.elkrrai.feather.ui.components.rememberLeaveGuard
import com.elkrrai.feather.ui.components.rememberReminderHealth
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.ui.platform.LocalConfiguration
import com.elkrrai.feather.domain.reminders.closeReminderMinute
import com.elkrrai.feather.ui.components.DurationDialog
import com.elkrrai.feather.ui.format.formatDueTime
import java.time.LocalTime

/** What the habit form can change; the stateful screen supplies them. */
internal class HabitEditActions(
    val onBack: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onNameChange: (String) -> Unit = {},
    val onKindChange: (HabitKind) -> Unit = {},
    val onTargetChange: (String) -> Unit = {},
    val onDailyChange: (String) -> Unit = {},
    val onUnitChange: (String) -> Unit = {},
    val onNamedChange: (Boolean) -> Unit = {},
    val onStageName: (key: Long, name: String) -> Unit = { _, _ -> },
    val onStageTime: (key: Long, time: DayTime) -> Unit = { _, _ -> },
    val onStageMove: (key: Long, by: Int) -> Unit = { _, _ -> },
    val onStageRemove: (key: Long) -> Unit = {},
    val onStageAdd: () -> Long? = { null },
    val onNeededChange: (Int) -> Unit = {},
    val onShowInTodayChange: (Boolean) -> Unit = {},
    val onTodayFromStartChange: (Boolean) -> Unit = {},
    val onKeepAfterCountedChange: (Boolean) -> Unit = {},
    val onStageModeChange: (StageMode) -> Unit = {},
    val onTimeChange: (DayTime) -> Unit = {},
    val onRemindChange: (Boolean) -> Unit = {},
    val onCloseRemindChange: (Int?) -> Unit = {},
    val onRequestNotificationPermission: () -> Unit = {},
    val onOpenReliability: () -> Unit = {},
)

/** The screen that makes a habit or edits one. It replaces the dialog the Habits screen used to open. */
@Composable
fun HabitEditScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenReliability: () -> Unit = {},
    viewModel: HabitEditViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Asked for when a reminder is switched on; the answer shows up in the reminder health on return.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val requestNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(state.finished) { if (state.finished) onBack() }
    val hasChanges by viewModel.hasChanges.collectAsStateWithLifecycle()
    val leave = rememberLeaveGuard(hasChanges && !state.finished, onBack)
    HabitEditContent(
        state = state,
        actions = HabitEditActions(
            onBack = leave,
            onSave = viewModel::save,
            onNameChange = viewModel::onNameChange,
            onKindChange = viewModel::onKindChange,
            onTargetChange = viewModel::onTargetChange,
            onDailyChange = viewModel::onDailyChange,
            onUnitChange = viewModel::onUnitChange,
            onNamedChange = viewModel::onNamedChange,
            onStageName = viewModel::onStageNameChange,
            onStageTime = viewModel::onStageTimeChange,
            onStageMove = viewModel::moveStage,
            onStageRemove = viewModel::removeStage,
            onStageAdd = viewModel::addStage,
            onNeededChange = viewModel::onNeededChange,
            onShowInTodayChange = viewModel::onShowInTodayChange,
            onTodayFromStartChange = viewModel::onTodayFromStartChange,
            onKeepAfterCountedChange = viewModel::onKeepAfterCountedChange,
            onStageModeChange = viewModel::onStageModeChange,
            onTimeChange = viewModel::onTimeChange,
            onRemindChange = viewModel::onRemindChange,
            onCloseRemindChange = viewModel::onCloseRemindChange,
            onRequestNotificationPermission = requestNotificationPermission,
            onOpenReliability = onOpenReliability,
        ),
        modifier = modifier,
    )
}

/**
 * The form, in cards: the goal, the parts when they are named, Today and the reminder. A number is set with − and +, so
 * there is nothing to type wrong; what a day needs of its parts is behind a link until it is wanted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HabitEditContent(
    state: HabitEditUiState,
    actions: HabitEditActions,
    modifier: Modifier = Modifier,
) {
    val days = state.kind == HabitKind.DAYS
    val health by rememberReminderHealth()
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (state.isNew) R.string.habit_new else R.string.habit_edit)) },
                navigationIcon = {
                    BackButton(onClick = actions.onBack)
                },
                actions = {
                    TextButton(onClick = actions.onSave, enabled = state.canSave) { Text(stringResource(R.string.action_save)) }
                },
            )
        },
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = actions.onNameChange,
                label = { Text(stringResource(R.string.habit_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            TypeLine(state, actions.onKindChange)

            SectionTitle(stringResource(R.string.habit_section_goal))
            GoalCard(state, actions)

            if (state.staged) {
                SectionTitle(stringResource(R.string.habit_stages_label))
                PartsCard(state, actions)
            }

            SectionTitle(stringResource(R.string.habit_section_today))
            TodayCard(state, actions)

            if (days) {
                SectionTitle(stringResource(R.string.habit_section_reminder))
                FormCard {
                    val note = when {
                        !state.canRemind -> stringResource(R.string.habit_remind_no_time)
                        state.remind && state.staged -> stringResource(R.string.habit_remind_each_part)
                        state.remind -> stringResource(R.string.habit_remind_at_start)
                        else -> null
                    }
                    SwitchRow(
                        label = stringResource(R.string.habit_remind_label),
                        checked = state.remind,
                        // one that is on can always be turned off, even when its time has since been taken away
                        enabled = state.canRemind || state.remind,
                        onCheckedChange = { on ->
                            actions.onRemindChange(on)
                            if (on) actions.onRequestNotificationPermission()
                        },
                        hint = note,
                        modifier = CardRow,
                    )
                    CardDivider()
                    CloseReminderRows(state, actions)
                }
                val reminding = (state.remind && state.canRemind) || (state.closeRemindMinutes != null && state.canRemindClose)
                if (reminding && !health.canDeliverOnTime) ReminderWarning(onFix = actions.onOpenReliability)
            }
        }
    }
}

/** The minutes offered for the reminder before a window closes; any other is typed. */
private val CLOSE_CHOICES = listOf(5, 10, 15, 30)
private const val DEFAULT_CLOSE_MINUTES = 10

/** The switch for a reminder shortly before the window closes and, when it is on, how long before. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloseReminderRows(state: HabitEditUiState, actions: HabitEditActions) {
    val minutes = state.closeRemindMinutes
    val locale = LocalConfiguration.current.locales[0]
    var typing by rememberSaveable { mutableStateOf(false) }
    // a habit with parts has a window for each, so there is no one time to name
    val at = if (state.staged || minutes == null) null else closeReminderMinute(state.time, minutes)
    val note = when {
        !state.canRemindClose -> stringResource(R.string.habit_close_no_window)
        at != null -> stringResource(R.string.habit_close_at, formatDueTime(LocalTime.of(at / 60, at % 60), locale))
        else -> null
    }
    SwitchRow(
        label = stringResource(if (state.staged) R.string.habit_close_label_parts else R.string.habit_close_label),
        checked = minutes != null,
        // one that is on can always be turned off, even when its window has since been taken away
        enabled = state.canRemindClose || minutes != null,
        onCheckedChange = { on ->
            actions.onCloseRemindChange(if (on) DEFAULT_CLOSE_MINUTES else null)
            if (on) actions.onRequestNotificationPermission()
        },
        hint = note,
        modifier = CardRow,
    )
    if (minutes != null && state.canRemindClose) {
        FlowRow(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CLOSE_CHOICES.forEach { choice ->
                FilterChip(
                    selected = minutes == choice,
                    onClick = { actions.onCloseRemindChange(choice) },
                    label = { Text(stringResource(R.string.habit_close_minutes, choice)) },
                )
            }
            FilterChip(
                selected = minutes !in CLOSE_CHOICES,
                onClick = { typing = true },
                label = { Text(stringResource(R.string.habit_close_custom)) },
            )
        }
    }
    if (typing) {
        DurationDialog(
            title = stringResource(R.string.reminder_custom_title),
            confirmLabel = stringResource(R.string.action_add),
            onConfirm = { typed ->
                // a window lies within one day
                actions.onCloseRemindChange(typed.coerceAtMost(24 * 60L - 1).toInt())
                typing = false
            },
            onDismiss = { typing = false },
        )
    }
}

/** The kind of habit: chosen under the name when it is new, only named once it exists. */
@Composable
private fun TypeLine(state: HabitEditUiState, onKind: (HabitKind) -> Unit) {
    val days = state.kind == HabitKind.DAYS
    if (state.isNew) {
        SegmentedSwitch(
            options = listOf(stringResource(R.string.habit_kind_days), stringResource(R.string.habit_kind_amount)),
            selected = if (days) 0 else 1,
            onSelect = { onKind(if (it == 0) HabitKind.DAYS else HabitKind.AMOUNT) },
            modifier = Modifier.padding(top = 4.dp),
        )
        FormHint(stringResource(if (days) R.string.habit_type_days_line else R.string.habit_type_amount_line), Modifier.padding(horizontal = 8.dp))
    } else {
        FormHint(stringResource(if (days) R.string.habit_kind_days else R.string.habit_kind_amount), Modifier.padding(horizontal = 8.dp))
    }
}

@Composable
private fun GoalCard(state: HabitEditUiState, actions: HabitEditActions) {
    FormCard {
        if (state.kind == HabitKind.DAYS) {
            val target = state.targetValue ?: 1
            StepperRow(
                label = stringResource(R.string.habit_target_days),
                value = target.toString(),
                canLess = target > 1,
                canMore = target < DAYS_A_WEEK,
                onLess = { actions.onTargetChange((target - 1).toString()) },
                onMore = { actions.onTargetChange((target + 1).toString()) },
            )
            CardDivider()
            // with named parts this number is how many there are: it follows the list, and changing it changes the list
            val parts = if (state.staged) state.stages.size else state.dailyValue
            StepperRow(
                label = stringResource(R.string.habit_daily_target),
                value = parts.toString(),
                canLess = parts > 1,
                canMore = parts < if (state.staged) MAX_STAGES else MAX_DAILY_TARGET,
                onLess = { actions.onDailyChange((parts - 1).toString()) },
                onMore = { actions.onDailyChange((parts + 1).toString()) },
            )
            // one part needs no names
            if (state.named || parts >= 2) {
                CardDivider()
                SwitchRow(
                    label = stringResource(R.string.habit_named_label),
                    checked = state.named,
                    onCheckedChange = actions.onNamedChange,
                    modifier = CardRow,
                )
            }
        } else {
            // a total can run to thousands: it is typed
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = CardRow) {
                OutlinedTextField(
                    value = state.target,
                    onValueChange = actions.onTargetChange,
                    label = { Text(stringResource(R.string.habit_target_week_short)) },
                    isError = !state.targetValid,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = state.unit,
                    onValueChange = actions.onUnitChange,
                    label = { Text(stringResource(R.string.habit_unit_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (state.goalChanged) CardNote(stringResource(R.string.habit_starts_next_week))
    }
}

/** The named parts, and under them how many of them a day needs, behind a link while it is all of them. */
@Composable
private fun PartsCard(state: HabitEditUiState, actions: HabitEditActions) {
    var wanted by rememberSaveable { mutableStateOf(false) }
    // every part counts here, named or not, so the choice is there from the start
    val count = state.stages.size
    FormCard {
        StageList(
            stages = state.stages,
            onName = actions.onStageName,
            onTime = actions.onStageTime,
            onMove = actions.onStageMove,
            onRemove = actions.onStageRemove,
            onAdd = actions.onStageAdd,
        )
        if (count >= 2 || state.neededReset) {
            CardDivider()
            if (state.needed == null && !wanted && !state.neededReset) {
                TextButton(onClick = { wanted = true }, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                    Text(stringResource(R.string.habit_needed_fewer))
                }
            } else {
                val needed = state.dailyTarget
                StepperRow(
                    label = stringResource(R.string.habit_needed_row),
                    value = if (needed >= count) {
                        stringResource(R.string.habit_needed_all, count)
                    } else {
                        stringResource(R.string.habit_needed_some, needed, count)
                    },
                    canLess = needed > 1,
                    canMore = needed < count,
                    onLess = { actions.onNeededChange(needed - 1) },
                    onMore = { actions.onNeededChange(needed + 1) },
                )
            }
        }
        when {
            state.neededReset -> CardNote(stringResource(R.string.habit_needed_removed, count))
            state.partsChanged -> CardNote(stringResource(R.string.habit_starts_next_week))
        }
    }
}

@Composable
private fun TodayCard(state: HabitEditUiState, actions: HabitEditActions) {
    FormCard {
        SwitchRow(
            label = stringResource(R.string.habit_today_show),
            checked = state.showInToday,
            onCheckedChange = actions.onShowInTodayChange,
            modifier = CardRow,
        )
        if (!state.showInToday) return@FormCard
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val inCard = MaterialTheme.colorScheme.surfaceContainerLow
            FieldSection(label = stringResource(R.string.habit_today_when)) {
                SegmentedSwitch(
                    options = listOf(stringResource(R.string.habit_today_all_day), stringResource(R.string.habit_today_from_time)),
                    selected = if (state.todayFromStart) 1 else 0,
                    onSelect = { actions.onTodayFromStartChange(it == 1) },
                    container = inCard,
                    // waiting for a time needs a time to wait for
                    enabled = { it == 0 || state.hasTime },
                )
            }
            if (state.staged) {
                FieldSection(label = stringResource(R.string.habit_row_style)) {
                    SegmentedSwitch(
                        options = listOf(stringResource(R.string.habit_row_one), stringResource(R.string.habit_row_checklist)),
                        selected = if (state.stageMode == StageMode.ALL) 1 else 0,
                        onSelect = { actions.onStageModeChange(if (it == 1) StageMode.ALL else StageMode.ORDERED) },
                        container = inCard,
                    )
                }
            } else {
                FieldSection(label = stringResource(R.string.habit_own_time)) {
                    TimeSetting(state.time, actions.onTimeChange, container = inCard)
                }
            }
            if (state.canKeep) {
                FieldSection(label = stringResource(if (state.staged) R.string.habit_after_counts else R.string.habit_after_week)) {
                    SegmentedSwitch(
                        options = listOf(
                            stringResource(R.string.habit_after_hide),
                            stringResource(if (state.staged) R.string.habit_after_keep_parts else R.string.habit_after_keep),
                        ),
                        selected = if (state.keepAfterCounted) 1 else 0,
                        onSelect = { actions.onKeepAfterCountedChange(it == 1) },
                        container = inCard,
                    )
                    FormHint(
                        when {
                            state.staged && state.keepAfterCounted -> stringResource(R.string.habit_after_hint_parts, state.dailyTarget, state.namedStages.size)
                            state.staged -> stringResource(R.string.habit_after_hint_parts_hide, state.dailyTarget, state.namedStages.size)
                            !state.keepAfterCounted -> stringResource(R.string.habit_after_hint_hide)
                            state.kind == HabitKind.AMOUNT -> stringResource(R.string.habit_after_hint_amount)
                            else -> stringResource(R.string.habit_after_hint_days)
                        },
                        Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CardNote(text: String) {
    FormHint(text, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
}

/** A number with − and + beside it. Holding a button goes on stepping, for the large numbers. */
@Composable
private fun StepperRow(
    label: String,
    value: String,
    canLess: Boolean,
    canMore: Boolean,
    onLess: () -> Unit,
    onMore: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        StepButton(more = false, enabled = canLess, description = stringResource(R.string.habit_step_less, label), onStep = onLess)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 48.dp).padding(horizontal = 4.dp),
        )
        StepButton(more = true, enabled = canMore, description = stringResource(R.string.habit_step_more, label), onStep = onMore)
    }
}

@Composable
private fun StepButton(more: Boolean, enabled: Boolean, description: String, onStep: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // a held button outlives the recompositions each step causes: it must call the latest handler and see the latest limit
    val step by rememberUpdatedState(onStep)
    val allowed by rememberUpdatedState(enabled)
    val ink = scheme.onSurface.copy(alpha = if (enabled) 1f else 0.35f)
    val ring = if (enabled) scheme.outline else scheme.outlineVariant
    Box(
        modifier = Modifier
            .size(48.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        if (!allowed) return@detectTapGestures
                        coroutineScope {
                            var repeated = false
                            val holding = launch {
                                delay(HOLD_BEFORE_REPEAT_MILLIS)
                                while (allowed) {
                                    repeated = true
                                    step()
                                    delay(REPEAT_MILLIS)
                                }
                            }
                            // a press that turns into a scroll steps nothing
                            val released = tryAwaitRelease()
                            holding.cancel()
                            if (released && !repeated && allowed) step()
                        }
                    },
                )
            }
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
                if (!enabled) disabled()
                onClick { if (allowed) step(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(32.dp)) {
            val line = 2.dp.toPx()
            val arm = 7.dp.toPx()
            drawCircle(ring, radius = size.minDimension / 2f - 1.dp.toPx(), style = Stroke(1.4.dp.toPx()))
            drawLine(ink, Offset(center.x - arm, center.y), Offset(center.x + arm, center.y), line, StrokeCap.Round)
            if (more) drawLine(ink, Offset(center.x, center.y - arm), Offset(center.x, center.y + arm), line, StrokeCap.Round)
        }
    }
}

private const val DAYS_A_WEEK = 7
private const val HOLD_BEFORE_REPEAT_MILLIS = 450L
private const val REPEAT_MILLIS = 90L
