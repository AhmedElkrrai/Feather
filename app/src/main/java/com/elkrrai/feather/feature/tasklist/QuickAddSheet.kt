package com.elkrrai.feather.feature.tasklist

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.annotation.StringRes
import androidx.annotation.DrawableRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.ui.DisplayPrefs
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.quickadd.ParsedQuickAdd
import com.elkrrai.feather.domain.quickadd.QuickAddEdits
import com.elkrrai.feather.domain.quickadd.QuickAddField
import com.elkrrai.feather.domain.quickadd.QuickAddHint
import com.elkrrai.feather.domain.quickadd.QuickAddParser
import com.elkrrai.feather.ui.format.formatDueDate
import com.elkrrai.feather.ui.format.formatDueTime
import com.elkrrai.feather.ui.format.label
import com.elkrrai.feather.ui.rememberHaptics
import com.elkrrai.feather.ui.theme.FabShape
import com.elkrrai.feather.ui.theme.SheetShape
import com.elkrrai.feather.ui.theme.Space
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import com.elkrrai.feather.ui.components.ReminderPermissionDialog
import com.elkrrai.feather.ui.components.TimeOfDayDialog
import com.elkrrai.feather.ui.components.rememberReminderHealth
import java.time.ZoneOffset
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.heightIn
import com.elkrrai.feather.domain.model.Priority
import com.elkrrai.feather.domain.recurrence.Frequency
import com.elkrrai.feather.domain.recurrence.Recurrence
import androidx.compose.material3.AlertDialog
import com.elkrrai.feather.domain.model.Counter
import com.elkrrai.feather.domain.model.Tag
import com.elkrrai.feather.domain.model.asTagPath

/** How many tasks have been added from the sheet, to know when the example hint can go. */
private class QuickAddHintStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("feather_ui_hints", Context.MODE_PRIVATE)

    fun count(): Int = prefs.getInt(KEY, 0)

    fun recordAdd() {
        prefs.edit().putInt(KEY, count() + 1).apply()
    }

    private companion object {
        const val KEY = "quick_add_adds"
    }
}

/**
 * Quick add with understanding: the text is parsed as it is typed ("Call mom tomorrow 5pm
 * !high #family") and each part that was understood shows as a badge under the text field, which
 * can be tapped away. The tools (date, priority, repeat) do not write into the text: what they
 * choose appears as a badge too. [onAdd] gets the parsed task.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    tags: List<Tag>,
    onDismiss: () -> Unit,
    onAdd: (parsed: ParsedQuickAdd) -> Unit,
    initialText: String = "",
    /** Called when something was dictated into the sheet. */
    onVoiceUsed: () -> Unit = {},
    /** False where tasks have no date (the Goals view): the date tool is left out. */
    showDateTool: Boolean = true,
    /** The first day the date tool lets you pick: today, or tomorrow in the Upcoming view. */
    firstDate: LocalDate = LocalDate.now(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val haptics = rememberHaptics()
    var text by rememberSaveable { mutableStateOf(initialText) }
    var ignored by remember { mutableStateOf(emptySet<QuickAddField>()) }
    // What the tools chose; it shows as a badge and wins over what the text says.
    var toolDate by remember { mutableStateOf<LocalDate?>(null) }
    var toolPriority by remember { mutableStateOf<Priority?>(null) }
    var toolRepeat by remember { mutableStateOf<Frequency?>(null) }
    var toolTags by remember { mutableStateOf(emptyList<String>()) }
    var toolCounter by remember { mutableStateOf<Counter?>(null) }
    var toolTime by remember { mutableStateOf<LocalTime?>(null) }
    var showTimePicker by remember { mutableStateOf(false) }
    // A time comes with a reminder. If that reminder could not reach the person, the sheet asks once: right after the time tool, or
    // when a task with a typed time is sent (then [sendAfterAsk] is set, and the task is added once the question is over).
    val health by rememberReminderHealth()
    var asking by remember { mutableStateOf(false) }
    var sendAfterAsk by remember { mutableStateOf(false) }
    var askedAlready by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val hintStore = remember { QuickAddHintStore(context) }
    var addsSoFar by remember { mutableIntStateOf(hintStore.count()) }

    // Dictation goes through the phone's own speech recognizer (no microphone permission here);
    // what it hears is added to the text and understood like anything typed.
    val voiceUnavailable = stringResource(R.string.voice_unavailable)
    val voicePrompt = stringResource(R.string.voice_prompt)
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                text = if (text.isBlank()) spoken else text.trimEnd() + " " + spoken
                onVoiceUsed()
            }
        }
    }

    fun startVoice() {
        // The language is the one chosen in Settings, never the phone's region: a phone in English as spoken in Tunisia ("en-TN") made the
        // recognizer say that voice search is not available.
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, DisplayPrefs.voiceTag)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, voicePrompt)
        try {
            voiceLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, voiceUnavailable, Toast.LENGTH_SHORT).show()
        }
    }

    // There are no lists to name with `@`, so the parser is given none.
    val fromText = remember(text, ignored) {
        QuickAddParser.parse(text, LocalDateTime.now(), emptyList(), ignored)
    }
    val parsed = remember(fromText, toolDate, toolPriority, toolRepeat, toolTags, toolCounter, toolTime) {
        fromText.withTools(toolDate, toolPriority, toolRepeat, toolTags, toolCounter, toolTime)
    }
    val today = LocalDate.now()

    fun send() {
        haptics.thud()
        hintStore.recordAdd()
        addsSoFar = hintStore.count()
        onAdd(parsed)
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    fun submit() {
        if (parsed.title.isBlank()) return
        if (parsed.dueTime != null && showDateTool && !askedAlready && !health.canDeliverOnTime) {
            sendAfterAsk = true
            asking = true
            askedAlready = true
        } else {
            send()
        }
    }

    /** The question is over: nothing is missing any more, or the person said not now. */
    fun endAsking() {
        asking = false
        if (sendAfterAsk) {
            sendAfterAsk = false
            send()
        }
    }

    /** A tool chose a value: that part must not stay switched off from an earlier tap on its badge. */
    fun chosen(field: QuickAddField) {
        ignored = ignored - field
    }

    /** A badge was tapped away: the tool's choice goes, and so does what the text said about it. */
    fun dismissed(field: QuickAddField) {
        when (field) {
            QuickAddField.DATE -> toolDate = null
            QuickAddField.PRIORITY -> toolPriority = null
            QuickAddField.REPEAT -> toolRepeat = null
            QuickAddField.TAGS -> toolTags = emptyList()
            QuickAddField.COUNTER -> toolCounter = null
            QuickAddField.TIME -> toolTime = null
            else -> Unit
        }
        ignored = ignored + field
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    // allowed on the system's screens: the question goes away by itself
    LaunchedEffect(asking, health) { if (asking && health.canDeliverOnTime) endAsking() }

    if (showTimePicker) {
        TimeOfDayDialog(
            initial = parsed.dueTime ?: LocalTime.now().plusHours(1).withMinute(0),
            onConfirm = { time ->
                showTimePicker = false
                toolTime = time.withSecond(0).withNano(0)
                chosen(QuickAddField.TIME)
                if (!health.canDeliverOnTime) {
                    asking = true
                    askedAlready = true
                }
            },
            onDismiss = { showTimePicker = false },
        )
    }
    if (asking && !health.canDeliverOnTime) {
        ReminderPermissionDialog(
            time = parsed.dueTime?.let { formatDueTime(it, locale) }.orEmpty(),
            health = health,
            onNotNow = ::endAsking,
            onDismiss = {
                asking = false
                sendAfterAsk = false
            },
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, shape = SheetShape) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = Space.gutter, end = Space.gutter, bottom = Space.x2),
            verticalArrangement = Arrangement.spacedBy(Space.x2),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.x3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        if (it.isBlank()) ignored = emptySet()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    shape = RoundedCornerShape(20.dp),
                    label = { Text(stringResource(R.string.quick_add_hint)) },
                    supportingText = if (text.isBlank() && QuickAddHint.isVisible(addsSoFar)) {
                        { Text(stringResource(R.string.quick_add_example)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    trailingIcon = {
                        IconButton(onClick = ::startVoice) {
                            Icon(
                                painterResource(R.drawable.ic_mic),
                                contentDescription = stringResource(R.string.voice_input),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
                FilledIconButton(
                    onClick = ::submit,
                    enabled = parsed.title.isNotBlank(),
                    shape = FabShape,
                    modifier = Modifier.size(56.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_send),
                        contentDescription = stringResource(R.string.action_add_task),
                    )
                }
            }

            val chips = buildList {
                val date = parsed.dueDate
                if (date != null && !parsed.dateIsImplied) {
                    add(QuickAddChip(QuickAddField.DATE, formatDueDate(context, date, today, locale)))
                }
                parsed.dueTime?.let { time ->
                    val clock = formatDueTime(time, locale)
                    val shown = if (date != null && parsed.dateIsImplied) {
                        "${formatDueDate(context, date, today, locale)}, $clock"
                    } else {
                        clock
                    }
                    add(QuickAddChip(QuickAddField.TIME, shown))
                }
                parsed.recurrence?.let { add(QuickAddChip(QuickAddField.REPEAT, it.label(parsed.dueDate))) }
                if (parsed.priority.level > 0) add(QuickAddChip(QuickAddField.PRIORITY, parsed.priority.label()))
                if (parsed.tags.isNotEmpty()) {
                    add(QuickAddChip(QuickAddField.TAGS, parsed.tags.joinToString(", ") { it.asTagPath() }))
                }
                parsed.counter?.let { add(QuickAddChip(QuickAddField.COUNTER, stringResource(R.string.counter_chip, it.target, it.step))) }
            }
            QuickAddChips(
                chips = chips,
                onIgnore = ::dismissed,
            )

            QuickAddTools(
                showDateTool = showDateTool,
                onTime = { showTimePicker = true },
                firstDate = firstDate,
                onDate = { date ->
                    toolDate = date
                    chosen(QuickAddField.DATE)
                },
                onPriority = { priority ->
                    toolPriority = priority
                    chosen(QuickAddField.PRIORITY)
                },
                onRepeat = { frequency ->
                    toolRepeat = frequency
                    chosen(QuickAddField.REPEAT)
                },
                counter = toolCounter,
                onCounter = { counter ->
                    toolCounter = counter
                    chosen(QuickAddField.COUNTER)
                },
                tags = tags,
                chosenTags = toolTags,
                onTagToggle = { name ->
                    toolTags = if (toolTags.any { it.equals(name, ignoreCase = true) }) {
                        toolTags.filterNot { it.equals(name, ignoreCase = true) }
                    } else {
                        toolTags + name
                    }
                    chosen(QuickAddField.TAGS)
                },
            )
        }
    }
}

/**
 * Date, time, priority, tag, repeat and target: named buttons, three to a row (two where tasks have no date, so no date and time).
 * What each chooses is handed up and shown as a badge.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAddTools(
    showDateTool: Boolean,
    onTime: () -> Unit,
    firstDate: LocalDate,
    onDate: (LocalDate) -> Unit,
    onPriority: (Priority) -> Unit,
    onRepeat: (Frequency) -> Unit,
    counter: Counter?,
    onCounter: (Counter?) -> Unit,
    tags: List<Tag>,
    chosenTags: List<String>,
    onTagToggle: (String) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var priorityMenu by remember { mutableStateOf(false) }
    var repeatMenu by remember { mutableStateOf(false) }
    var tagMenu by remember { mutableStateOf(false) }
    var newTagDialog by remember { mutableStateOf(false) }
    var counterDialog by remember { mutableStateOf(false) }

    val buttons = buildList<@Composable (Modifier) -> Unit> {
        if (showDateTool) {
            add { modifier ->
                ToolButton(R.drawable.ic_calendar, R.string.tool_label_date, { showDatePicker = true }, modifier)
            }
            add { modifier -> ToolButton(R.drawable.ic_clock, R.string.tool_label_time, onTime, modifier) }
        }
        add { modifier ->
            Box(modifier) {
                ToolButton(R.drawable.ic_flag, R.string.tool_label_priority, { priorityMenu = true }, Modifier.fillMaxWidth())
                DropdownMenu(expanded = priorityMenu, onDismissRequest = { priorityMenu = false }) {
                    val levels = listOf(
                        R.string.priority_high to Priority.HIGH,
                        R.string.priority_medium to Priority.MEDIUM,
                        R.string.priority_low to Priority.LOW,
                        R.string.priority_none to Priority.NONE,
                    )
                    levels.forEach { (label, priority) ->
                        DropdownMenuItem(
                            text = { Text(stringResource(label)) },
                            onClick = {
                                priorityMenu = false
                                onPriority(priority)
                            },
                        )
                    }
                }
            }
        }
        add { modifier ->
            Box(modifier) {
                ToolButton(R.drawable.ic_tag, R.string.tool_label_tag, { tagMenu = true }, Modifier.fillMaxWidth())
                DropdownMenu(expanded = tagMenu, onDismissRequest = { tagMenu = false }) {
                    tags.forEach { tag ->
                        val picked = chosenTags.any { it.equals(tag.name, ignoreCase = true) }
                        DropdownMenuItem(
                            text = { Text(tag.name) },
                            trailingIcon = if (picked) {
                                { Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(18.dp)) }
                            } else {
                                null
                            },
                            onClick = {
                                tagMenu = false
                                onTagToggle(tag.name)
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.new_tag)) },
                        onClick = {
                            tagMenu = false
                            newTagDialog = true
                        },
                    )
                }
            }
        }
        add { modifier ->
            Box(modifier) {
                ToolButton(R.drawable.ic_repeat, R.string.tool_label_repeat, { repeatMenu = true }, Modifier.fillMaxWidth())
                DropdownMenu(expanded = repeatMenu, onDismissRequest = { repeatMenu = false }) {
                    val options = listOf(
                        R.string.repeat_freq_daily to Frequency.DAILY,
                        R.string.repeat_freq_weekly to Frequency.WEEKLY,
                        R.string.repeat_freq_monthly to Frequency.MONTHLY,
                        R.string.repeat_freq_yearly to Frequency.YEARLY,
                    )
                    options.forEach { (label, frequency) ->
                        DropdownMenuItem(
                            text = { Text(stringResource(label)) },
                            onClick = {
                                repeatMenu = false
                                onRepeat(frequency)
                            },
                        )
                    }
                }
            }
        }
        add { modifier -> ToolButton(R.drawable.ic_counter, R.string.tool_label_target, { counterDialog = true }, modifier) }
    }
    // three to a row; with four (no date and time) two to a row, so none is left alone
    val perRow = if (buttons.size == 4) 2 else 3
    Column(
        modifier = Modifier.padding(top = Space.x2),
        verticalArrangement = Arrangement.spacedBy(Space.x2),
    ) {
        buttons.chunked(perRow).forEach { line ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.x2)) {
                line.forEach { button -> button(Modifier.weight(1f)) }
            }
        }
    }

    if (counterDialog) {
        CounterSetupDialog(
            current = counter,
            onSet = {
                onCounter(it)
                counterDialog = false
            },
            onRemove = {
                onCounter(null)
                counterDialog = false
            },
            onDismiss = { counterDialog = false },
        )
    }

    if (newTagDialog) {
        var name by rememberSaveable { mutableStateOf("") }
        val clean = name.trim().trimStart('#').trim()
        AlertDialog(
            onDismissRequest = { newTagDialog = false },
            title = { Text(stringResource(R.string.new_tag)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.tag_name)) },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = clean.isNotEmpty(),
                    onClick = {
                        onTagToggle(clean)
                        newTagDialog = false
                    },
                ) { Text(stringResource(R.string.action_add)) }
            },
            dismissButton = {
                TextButton(onClick = { newTagDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(selectableDates = remember(firstDate) { com.elkrrai.feather.feature.taskedit.FromDate(firstDate) })
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            // The picker works in UTC midnights; the date written is the day that was tapped.
                            val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onDate(date)
                        }
                        showDatePicker = false
                    },
                ) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/** One named tool: an outlined button with its icon and name. */
@Composable
private fun ToolButton(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The tools' choices on top of what the text said; a repeat with no date starts today, a time with no date today or tomorrow, tags are added. */
private fun ParsedQuickAdd.withTools(
    date: LocalDate?,
    priority: Priority?,
    repeat: Frequency?,
    extraTags: List<String>,
    counter: Counter?,
    time: LocalTime?,
): ParsedQuickAdd {
    var result = this
    if (counter != null) result = result.copy(counter = counter)
    if (extraTags.isNotEmpty()) {
        result = result.copy(tags = (result.tags + extraTags).distinctBy { it.lowercase() })
    }
    if (date != null) result = result.copy(dueDate = date, dateIsImplied = false)
    if (priority != null) result = result.copy(priority = priority)
    if (repeat != null) {
        val due = result.dueDate ?: LocalDate.now()
        result = result.copy(
            dueDate = due,
            dateIsImplied = result.dueDate == null || result.dateIsImplied,
            recurrence = Recurrence(repeat),
        )
    }
    if (time != null) {
        // as for a typed time: with no day given it is today if the time is still ahead, otherwise tomorrow
        val implied = if (time.isAfter(LocalTime.now())) LocalDate.now() else LocalDate.now().plusDays(1)
        result = result.copy(
            dueTime = time,
            dueDate = result.dueDate ?: implied,
            dateIsImplied = result.dueDate == null || result.dateIsImplied,
        )
    }
    return result
}
