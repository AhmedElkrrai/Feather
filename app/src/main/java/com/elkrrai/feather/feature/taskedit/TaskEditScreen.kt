package com.elkrrai.feather.feature.taskedit

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.model.Priority
import com.elkrrai.feather.domain.model.Subtask
import com.elkrrai.feather.domain.model.Tag
import com.elkrrai.feather.domain.model.possibleParentsOf
import com.elkrrai.feather.domain.recurrence.Recurrence
import com.elkrrai.feather.domain.text.findLinks
import com.elkrrai.feather.feature.tags.ParentDialog
import com.elkrrai.feather.feature.tasklist.NameDialog
import com.elkrrai.feather.reminders.ReminderHealth
import com.elkrrai.feather.reminders.startActivitySafely
import com.elkrrai.feather.ui.components.CardDivider
import com.elkrrai.feather.ui.components.CardRow
import com.elkrrai.feather.ui.components.DurationDialog
import com.elkrrai.feather.ui.components.FeatherConfettiOverlay
import com.elkrrai.feather.ui.components.FieldSection
import com.elkrrai.feather.ui.components.FormCard
import com.elkrrai.feather.ui.components.FormHint
import com.elkrrai.feather.ui.components.MenuAction
import com.elkrrai.feather.ui.components.MiniRing
import com.elkrrai.feather.ui.components.OverflowButton
import com.elkrrai.feather.ui.components.ReminderWarning
import com.elkrrai.feather.ui.components.SectionTitle
import com.elkrrai.feather.ui.components.SegmentedSwitch
import com.elkrrai.feather.ui.components.SwitchRow
import com.elkrrai.feather.ui.components.TimeOfDayDialog
import com.elkrrai.feather.ui.components.rememberConfettiController
import com.elkrrai.feather.ui.components.rememberLeaveGuard
import com.elkrrai.feather.ui.components.rememberReminderHealth
import com.elkrrai.feather.ui.format.formatDueDate
import com.elkrrai.feather.ui.format.formatDueTime
import com.elkrrai.feather.ui.format.label
import com.elkrrai.feather.ui.format.offsetLabel
import com.elkrrai.feather.ui.theme.featherColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** Everything the editor can ask its ViewModel to do. */
class TaskEditActions(
    val onBack: () -> Unit,
    val onSave: () -> Unit,
    val onTitleChange: (String) -> Unit,
    val onNotesChange: (String) -> Unit,
    val onDueDateChange: (LocalDate?) -> Unit,
    val onDueTimeChange: (LocalTime?) -> Unit,
    val onPriorityChange: (Priority) -> Unit,
    val onTagToggle: (Tag) -> Unit,
    val onCreateTag: (String) -> Unit,
    val onSetTagParent: (tagId: String, parentId: String?) -> Unit = { _, _ -> },
    val onPinnedChange: (Boolean) -> Unit,
    val onCounterToggle: (Boolean) -> Unit = {},
    val onCounterTargetChange: (String) -> Unit = {},
    val onCounterStepChange: (String) -> Unit = {},
    val onCounterDoneChange: (String) -> Unit = {},
    val onAddSubtask: (String) -> Unit,
    val onSubtaskToggle: (String) -> Unit,
    val onSubtaskTitleChange: (id: String, title: String) -> Unit,
    val onSubtaskRemove: (String) -> Unit,
    val onAddBeforeDue: (minutes: Int) -> Unit,
    val onAddAtTime: (LocalDateTime) -> Unit,
    val onRemoveReminder: (String) -> Unit,
    val onOpenReliability: () -> Unit,
    val onRecurrenceChange: (Recurrence?) -> Unit = {},
    val onDuplicate: () -> Unit = {},
    val onFocus: () -> Unit = {},
)

@Composable
fun TaskEditScreen(
    onBack: () -> Unit,
    onOpenReliability: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenTask: (taskId: String) -> Unit = {},
    onOpenFocus: (taskId: String) -> Unit = {},
    viewModel: TaskEditViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val health by rememberReminderHealth()
    val context = LocalContext.current

    // Asked for when the user starts adding a reminder; the answer shows up in [health] on return.
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    val requestNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(state.finished) {
        if (state.finished) onBack()
    }
    val hasChanges by viewModel.hasChanges.collectAsStateWithLifecycle()
    val leave = rememberLeaveGuard(hasChanges && !state.finished, onBack)
    LaunchedEffect(state.duplicatedId) {
        state.duplicatedId?.let(onOpenTask)
    }
    val copyTitle = stringResource(R.string.duplicate_title, state.title)

    TaskEditContent(
        state = state,
        actions = TaskEditActions(
            onBack = leave,
            onSave = viewModel::save,
            onTitleChange = viewModel::onTitleChange,
            onNotesChange = viewModel::onNotesChange,
            onDueDateChange = viewModel::onDueDateChange,
            onDueTimeChange = viewModel::onDueTimeChange,
            onPriorityChange = viewModel::onPriorityChange,
            onTagToggle = viewModel::onTagToggle,
            onCreateTag = viewModel::onCreateTag,
            onSetTagParent = viewModel::onSetTagParent,
            onPinnedChange = viewModel::onPinnedChange,
            onCounterToggle = viewModel::onCounterToggle,
            onCounterTargetChange = viewModel::onCounterTargetChange,
            onCounterStepChange = viewModel::onCounterStepChange,
            onCounterDoneChange = viewModel::onCounterDoneChange,
            onAddSubtask = viewModel::onAddSubtask,
            onSubtaskToggle = viewModel::onSubtaskToggle,
            onSubtaskTitleChange = viewModel::onSubtaskTitleChange,
            onSubtaskRemove = viewModel::onSubtaskRemove,
            onAddBeforeDue = viewModel::onAddBeforeDue,
            onAddAtTime = viewModel::onAddAtTime,
            onRemoveReminder = viewModel::onRemoveReminder,
            onOpenReliability = onOpenReliability,
            onRecurrenceChange = viewModel::onRecurrenceChange,
            onDuplicate = { viewModel.duplicate(copyTitle) },
            onFocus = { viewModel.currentTaskId?.let(onOpenFocus) },
        ),
        health = health,
        onRequestNotificationPermission = requestNotificationPermission,
        modifier = modifier,
    )
}

/** Stateless editor, so it can be previewed and screenshot-tested. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditContent(
    state: TaskEditUiState,
    actions: TaskEditActions,
    modifier: Modifier = Modifier,
    health: ReminderHealth = ReminderHealth(),
    onRequestNotificationPermission: () -> Unit = {},
    today: LocalDate = LocalDate.now(),
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showRecurrence by rememberSaveable { mutableStateOf(false) }
    var showNewTag by rememberSaveable { mutableStateOf(false) }
    var movingTagId by rememberSaveable { mutableStateOf<String?>(null) }
    var showReminders by rememberSaveable { mutableStateOf(false) }
    var reminderStep by remember { mutableStateOf<ReminderStep>(ReminderStep.None) }
    val confetti = rememberConfettiController()

    Box(modifier = modifier) {
    Scaffold(
        modifier = Modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (state.isNew) R.string.edit_title_new else R.string.edit_title_existing
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        // The drawable is autoMirrored, so the arrow flips in RTL languages.
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    // Focus is for the open tasks of today only.
                    if (!state.isNew && !state.isCompleted && state.dueDate == today) {
                        IconButton(onClick = actions.onFocus) {
                            Icon(
                                painter = painterResource(R.drawable.ic_timer),
                                contentDescription = stringResource(R.string.focus_action),
                            )
                        }
                    }
                    if (!state.isNew) {
                        OverflowButton(
                            actions = listOf(
                                MenuAction(stringResource(R.string.action_duplicate)) { actions.onDuplicate() },
                            ),
                        )
                    }
                    TextButton(onClick = actions.onSave, enabled = state.canSave) {
                        Text(stringResource(R.string.action_save))
                    }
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
                value = state.title,
                onValueChange = actions.onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.field_title)) },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
            )

            // one line until there is more to say
            OutlinedTextField(
                value = state.notes,
                onValueChange = actions.onNotesChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.field_notes)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            // Web addresses in the notes can be opened from here; the field itself stays plain text.
            val links = remember(state.notes) { findLinks(state.notes) }
            if (links.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    links.forEach { link ->
                        AssistChip(
                            onClick = {
                                context.startActivitySafely(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                            },
                            label = { Text(link.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_link),
                                    contentDescription = stringResource(R.string.open_link, link.label),
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                    }
                }
            }

            SectionTitle(stringResource(R.string.task_section_when))
            FormCard {
                ValueRow(
                    label = stringResource(R.string.task_date),
                    value = state.dueDate?.let { formatDueDate(context, it, today, locale) } ?: stringResource(R.string.task_none),
                    onClick = { showDatePicker = true },
                    onClear = state.dueDate?.let { { actions.onDueDateChange(null) } },
                )
                CardDivider()
                // A time needs a date to attach to.
                ValueRow(
                    label = stringResource(R.string.task_time),
                    value = state.dueTime?.let { formatDueTime(it, locale) }
                        ?: stringResource(if (state.dueDate == null) R.string.task_needs_date else R.string.task_none),
                    enabled = state.dueDate != null,
                    onClick = { showTimePicker = true },
                    onClear = state.dueTime?.let { { actions.onDueTimeChange(null) } },
                )
                CardDivider()
                ValueRow(
                    label = stringResource(R.string.field_repeat),
                    value = state.recurrence?.label(state.dueDate ?: today) ?: stringResource(R.string.task_repeat_never),
                    onClick = { showRecurrence = true },
                )
                CardDivider()
                ValueRow(
                    label = stringResource(R.string.task_reminder),
                    value = when (state.reminders.size) {
                        0 -> stringResource(R.string.task_none)
                        1 -> state.reminders.first().label(today)
                        else -> pluralStringResource(R.plurals.task_reminder_count, state.reminders.size, state.reminders.size)
                    },
                    onClick = {
                        // with none yet there is no list to show: straight to adding one
                        if (state.reminders.isEmpty()) {
                            showReminders = false
                            onRequestNotificationPermission()
                            reminderStep = ReminderStep.Picker
                        } else {
                            showReminders = true
                        }
                    },
                )
            }
            if (state.reminders.isNotEmpty() && !health.canDeliverOnTime) {
                ReminderWarning(onFix = actions.onOpenReliability)
            }

            SectionTitle(stringResource(R.string.task_section_organize))
            FormCard {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FieldSection(label = stringResource(R.string.field_priority)) {
                        val feather = MaterialTheme.featherColors
                        SegmentedSwitch(
                            options = Priority.entries.map { it.label() },
                            selected = state.priority.ordinal,
                            onSelect = { actions.onPriorityChange(Priority.entries[it]) },
                            container = MaterialTheme.colorScheme.surfaceContainerLow,
                            lit = {
                                when (Priority.entries[it]) {
                                    Priority.NONE -> null
                                    Priority.LOW -> feather.prioLowTint to feather.prioLowOn
                                    Priority.MEDIUM -> feather.prioMedTint to feather.prioMedOn
                                    Priority.HIGH -> feather.prioHighTint to feather.prioHighOn
                                }
                            },
                        )
                    }
                    FieldSection(label = stringResource(R.string.field_tags)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.availableTags.forEach { tag ->
                                TagChip(
                                    tag = tag,
                                    selected = state.tags.any { it.id == tag.id },
                                    onClick = { actions.onTagToggle(tag) },
                                    onMove = { movingTagId = tag.id },
                                )
                            }
                            AssistChip(
                                onClick = { showNewTag = true },
                                label = { Text(stringResource(R.string.new_tag_short), color = MaterialTheme.colorScheme.primary) },
                                shape = CircleShape,
                            )
                        }
                    }
                }
                CardDivider()
                SwitchRow(
                    label = stringResource(R.string.pin_to_top),
                    checked = state.isPinned,
                    onCheckedChange = actions.onPinnedChange,
                    modifier = CardRow,
                )
            }

            // A task has steps or a counter, not both.
            SectionTitle(stringResource(R.string.task_section_steps))
            FormCard {
                if (state.counterOn) {
                    CounterEditor(state, actions)
                } else {
                    StepsEditor(state.subtasks, actions, onCelebrate = confetti::celebrate)
                }
            }
        }
    }
    FeatherConfettiOverlay(confetti)
    }

    if (showDatePicker) {
        DueDatePickerDialog(
            initial = state.dueDate ?: today,
            onConfirm = {
                actions.onDueDateChange(it)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }

    if (showTimePicker) {
        TimeOfDayDialog(
            initial = state.dueTime ?: LocalTime.of(9, 0),
            onConfirm = {
                actions.onDueTimeChange(it)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false },
        )
    }

    if (showRecurrence) {
        RecurrenceDialog(
            initial = state.recurrence,
            reference = state.dueDate ?: today,
            onConfirm = {
                actions.onRecurrenceChange(it)
                showRecurrence = false
            },
            onDismiss = { showRecurrence = false },
        )
    }

    if (showReminders && state.reminders.isNotEmpty() && reminderStep == ReminderStep.None) {
        AlertDialog(
            onDismissRequest = { showReminders = false },
            title = { Text(stringResource(R.string.field_reminders)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    state.reminders.forEach { reminder ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(reminder.label(today), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            IconButton(onClick = { actions.onRemoveReminder(reminder.id) }) {
                                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.remove_reminder))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showReminders = false }) { Text(stringResource(R.string.action_ok)) } },
            dismissButton = {
                TextButton(
                    onClick = {
                        onRequestNotificationPermission()
                        reminderStep = ReminderStep.Picker
                    },
                ) { Text(stringResource(R.string.add_reminder)) }
            },
        )
    }

    ReminderDialogs(
        step = reminderStep,
        hasDueDate = state.dueDate != null,
        today = today,
        onStepChange = { reminderStep = it },
        onAddBeforeDue = actions.onAddBeforeDue,
        onAddAtTime = actions.onAddAtTime,
    )

    state.availableTags.firstOrNull { it.id == movingTagId }?.let { moving ->
        ParentDialog(
            tag = moving,
            options = state.availableTags.possibleParentsOf(moving.id),
            onPick = { parentId ->
                actions.onSetTagParent(moving.id, parentId)
                movingTagId = null
            },
            onDismiss = { movingTagId = null },
        )
    }

    if (showNewTag) {
        NameDialog(
            title = stringResource(R.string.new_tag),
            label = stringResource(R.string.tag_name),
            initial = "",
            confirmLabel = stringResource(R.string.action_create),
            onConfirm = {
                actions.onCreateTag(it)
                showNewTag = false
            },
            onDismiss = { showNewTag = false },
        )
    }
}

/**
 * A tag to pick for the task. A long press asks which tag it goes under, the same as on the Tags
 * screen; the tap that ends a long press does not also pick the tag.
 */
@Composable
private fun TagChip(tag: Tag, selected: Boolean, onClick: () -> Unit, onMove: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val longPressMillis = LocalViewConfiguration.current.longPressTimeoutMillis
    val currentMove by rememberUpdatedState(onMove)
    var longPressed by remember { mutableStateOf(false) }
    LaunchedEffect(interactions, longPressMillis) {
        interactions.interactions.collectLatest { interaction ->
            if (interaction is PressInteraction.Press) {
                longPressed = false
                delay(longPressMillis)
                longPressed = true
                currentMove()
            }
        }
    }
    val moveLabel = stringResource(R.string.tag_move_under)
    FilterChip(
        selected = selected,
        onClick = { if (!longPressed) onClick() },
        label = { Text(tag.name) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        interactionSource = interactions,
        modifier = Modifier.semantics { onLongClick(label = moveLabel) { onMove(); true } },
    )
}

/** One row of a card: its name, what it is set to, and a chevron to change it or a cross to clear it. */
@Composable
private fun ValueRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    onClear: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val fade = if (enabled) 1f else 0.45f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(start = 16.dp, end = if (onClear == null) 16.dp else 4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface.copy(alpha = fade))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.primary.copy(alpha = fade),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
        if (onClear != null) {
            IconButton(onClick = onClear) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.task_clear, label), tint = scheme.onSurfaceVariant)
            }
        } else {
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val ink = scheme.onSurfaceVariant.copy(alpha = fade)
            Canvas(Modifier.size(8.dp, 14.dp)) {
                val tip = if (rtl) 0f else size.width
                val back = size.width - tip
                val line = 2.dp.toPx()
                drawLine(ink, Offset(back, 0f), Offset(tip, size.height / 2f), line, StrokeCap.Round)
                drawLine(ink, Offset(tip, size.height / 2f), Offset(back, size.height), line, StrokeCap.Round)
            }
        }
    }
}

/** The fields of a task that counts toward a target, and the way back to steps. */
@Composable
private fun CounterEditor(state: TaskEditUiState, actions: TaskEditActions) {
    val target = state.counterTarget.toIntOrNull()
    val step = state.counterStep.toIntOrNull()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = CardRow) {
        OutlinedTextField(
            value = state.counterTarget,
            onValueChange = actions.onCounterTargetChange,
            label = { Text(stringResource(R.string.counter_target)) },
            isError = target == null || target < 1,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = state.counterStep,
            onValueChange = actions.onCounterStepChange,
            label = { Text(stringResource(R.string.counter_step)) },
            isError = step != null && target != null && step > target,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        if (!state.isNew) {
            OutlinedTextField(
                value = state.counterDone,
                onValueChange = actions.onCounterDoneChange,
                label = { Text(stringResource(R.string.counter_set_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
    }
    CardDivider()
    TextButton(onClick = { actions.onCounterToggle(false) }, modifier = Modifier.padding(4.dp)) {
        Text(stringResource(R.string.task_steps_instead))
    }
}

/** The steps (subtasks): tick, rename or remove them, add more; or count toward a target instead. */
@Composable
private fun StepsEditor(
    subtasks: List<Subtask>,
    actions: TaskEditActions,
    onCelebrate: (Offset, Float) -> Unit,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var newTitle by rememberSaveable { mutableStateOf("") }
    var inTheWay by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }

    fun addNew() {
        if (newTitle.isBlank()) {
            adding = false
            return
        }
        actions.onAddSubtask(newTitle)
        newTitle = ""
    }

    subtasks.forEach { subtask ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp, end = 4.dp)) {
            MiniRing(
                checked = subtask.isCompleted,
                onCheckedChange = { actions.onSubtaskToggle(subtask.id) },
                contentDescription = subtask.title,
                onCelebrate = { origin -> onCelebrate(origin, 0.6f) },
            )
            BasicTextField(
                value = subtask.title,
                onValueChange = { actions.onSubtaskTitleChange(subtask.id, it) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = if (subtask.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            IconButton(onClick = { actions.onSubtaskRemove(subtask.id) }) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.remove_subtask))
            }
        }
    }
    if (adding) {
        OutlinedTextField(
            value = newTitle,
            onValueChange = { newTitle = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).focusRequester(focus),
            label = { Text(stringResource(R.string.task_add_step)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { addNew() }),
            trailingIcon = {
                IconButton(onClick = ::addNew) {
                    Icon(painterResource(R.drawable.ic_add), stringResource(R.string.task_add_step))
                }
            },
        )
        LaunchedEffect(Unit) { focus.requestFocus() }
    } else {
        TextButton(onClick = { adding = true }, modifier = Modifier.padding(horizontal = 4.dp)) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.task_add_step), modifier = Modifier.padding(start = 8.dp))
        }
    }
    CardDivider()
    TextButton(
        onClick = { if (subtasks.isEmpty()) actions.onCounterToggle(true) else inTheWay = true },
        modifier = Modifier.padding(4.dp),
    ) { Text(stringResource(R.string.task_counter_instead)) }
    if (inTheWay && subtasks.isNotEmpty()) {
        FormHint(stringResource(R.string.counter_needs_empty_checklist), Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
    }
}

/** Only today and later can be picked as a due date; the picker hands out UTC midnights. */
@OptIn(ExperimentalMaterial3Api::class)
/** Dates from [first] on can be picked; the days before it are greyed out. */
internal class FromDate(private val first: LocalDate) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        utcTimeMillis >= first.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    override fun isSelectableYear(year: Int): Boolean = year >= first.year
}

internal object TodayOrLater : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        utcTimeMillis >= LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    override fun isSelectableYear(year: Int): Boolean = year >= LocalDate.now().year
}

/** The Material date picker works in UTC millis; a due date is a plain local date. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DueDatePickerDialog(
    initial: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = TodayOrLater,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
                enabled = pickerState.selectedDateMillis != null,
            ) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

/** Where the "add reminder" flow currently is. */
private sealed interface ReminderStep {
    data object None : ReminderStep
    data object Picker : ReminderStep
    data object CustomOffset : ReminderStep
    data object PickDate : ReminderStep
    data class PickTime(val date: LocalDate) : ReminderStep
}

/** Offsets offered as one-tap choices, in minutes before the due moment. */
private val offsetPresets = listOf(0, 10, 30, 60, 24 * 60)

@Composable
private fun ReminderDialogs(
    step: ReminderStep,
    hasDueDate: Boolean,
    today: LocalDate,
    onStepChange: (ReminderStep) -> Unit,
    onAddBeforeDue: (Int) -> Unit,
    onAddAtTime: (LocalDateTime) -> Unit,
) {
    val close = { onStepChange(ReminderStep.None) }
    when (step) {
        ReminderStep.None -> Unit

        ReminderStep.Picker -> AlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(R.string.add_reminder)) },
            text = {
                Column {
                    if (!hasDueDate) {
                        Text(
                            text = stringResource(R.string.reminder_needs_due_date),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    offsetPresets.forEach { minutes ->
                        PickerRow(offsetLabel(minutes), enabled = hasDueDate) {
                            onAddBeforeDue(minutes)
                            close()
                        }
                    }
                    PickerRow(stringResource(R.string.reminder_custom_before), enabled = hasDueDate) {
                        onStepChange(ReminderStep.CustomOffset)
                    }
                    PickerRow(stringResource(R.string.reminder_at_specific_time), enabled = true) {
                        onStepChange(ReminderStep.PickDate)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = close) { Text(stringResource(R.string.action_cancel)) }
            },
        )

        ReminderStep.CustomOffset -> DurationDialog(
            title = stringResource(R.string.reminder_custom_title),
            confirmLabel = stringResource(R.string.action_add),
            onConfirm = { minutes ->
                onAddBeforeDue(minutes.toInt())
                close()
            },
            onDismiss = close,
        )

        ReminderStep.PickDate -> DueDatePickerDialog(
            initial = today,
            onConfirm = { onStepChange(ReminderStep.PickTime(it)) },
            onDismiss = close,
        )

        is ReminderStep.PickTime -> TimeOfDayDialog(
            initial = LocalTime.of(9, 0),
            onConfirm = {
                onAddAtTime(LocalDateTime.of(step.date, it))
                close()
            },
            onDismiss = close,
        )
    }
}

@Composable
private fun PickerRow(label: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        color = if (enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
    )
}

