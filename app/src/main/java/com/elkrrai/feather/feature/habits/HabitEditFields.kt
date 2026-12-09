package com.elkrrai.feather.feature.habits

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.elkrrai.feather.R
import com.elkrrai.feather.domain.habit.DayTime
import com.elkrrai.feather.domain.habit.MAX_STAGES
import com.elkrrai.feather.domain.habit.TimeMode
import com.elkrrai.feather.ui.components.SegmentedSwitch
import com.elkrrai.feather.ui.components.TimeOfDayDialog
import com.elkrrai.feather.ui.format.formatDueTime
import com.elkrrai.feather.ui.rememberHaptics
import com.elkrrai.feather.ui.theme.Space
import java.time.LocalTime
import java.util.Locale
import kotlin.math.abs

/** What the time pickers start from when a time is first turned on: noon. */
private const val NOON = 12 * 60

private fun minuteToTime(minute: Int): LocalTime = LocalTime.of((minute / 60).coerceIn(0, 23), (minute % 60).coerceIn(0, 59))

private fun format(minute: Int, locale: Locale): String = formatDueTime(minuteToTime(minute), locale)

/** A time of day in words: "No time set", one moment, or "4:30 to 6:00 AM". */
@Composable
internal fun describeTime(time: DayTime): String {
    val locale = LocalConfiguration.current.locales[0]
    val start = time.startMinute
    return when {
        !time.isSet || start == null -> stringResource(R.string.habit_time_unset)
        time.mode == TimeMode.WINDOW && time.endMinute != null ->
            stringResource(R.string.habit_time_range, format(start, locale), format(time.endMinute, locale))
        else -> format(start, locale)
    }
}

private enum class TimePart { START, END }

/** The time of a habit or of one of its stages: none, one moment, or a window, with the clock dialogs behind the buttons. */
@Composable
internal fun TimeSetting(
    time: DayTime,
    onChange: (DayTime) -> Unit,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLow,
) {
    val locale = LocalConfiguration.current.locales[0]
    var picking by remember { mutableStateOf<TimePart?>(null) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SegmentedSwitch(
            options = listOf(stringResource(R.string.habit_time_none), stringResource(R.string.habit_time_at), stringResource(R.string.habit_time_window)),
            selected = when (time.mode) {
                TimeMode.NONE -> 0
                TimeMode.AT -> 1
                TimeMode.WINDOW -> 2
            },
            container = container,
            onSelect = { picked ->
                val start = time.startMinute ?: NOON
                onChange(
                    when (picked) {
                        0 -> DayTime()
                        1 -> DayTime(TimeMode.AT, start)
                        else -> DayTime(TimeMode.WINDOW, start, time.endMinute?.takeIf { it > start } ?: (start + 60).coerceAtMost(LAST_MINUTE))
                    },
                )
            },
        )
        val start = time.startMinute
        when {
            time.mode == TimeMode.AT && start != null -> OutlinedButton(onClick = { picking = TimePart.START }) { Text(format(start, locale)) }
            // just the two times, side by side with a dash between: "From" and "To" are only for a screen reader
            time.mode == TimeMode.WINDOW && start != null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val from = stringResource(R.string.habit_time_from, format(start, locale))
                val to = stringResource(R.string.habit_time_to, format(time.endMinute ?: start, locale))
                OutlinedButton(
                    onClick = { picking = TimePart.START },
                    modifier = Modifier.weight(1f).semantics { contentDescription = from },
                ) {
                    Text(format(start, locale), maxLines = 1)
                }
                Text("–", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = { picking = TimePart.END },
                    modifier = Modifier.weight(1f).semantics { contentDescription = to },
                ) {
                    Text(format(time.endMinute ?: start, locale), maxLines = 1)
                }
            }
        }
    }
    picking?.let { part ->
        val initial = if (part == TimePart.START) time.startMinute ?: NOON else time.endMinute ?: NOON
        TimeOfDayDialog(
            initial = minuteToTime(initial),
            onConfirm = { chosen ->
                val minute = chosen.hour * 60 + chosen.minute
                onChange(
                    when (part) {
                        // a window whose end is not after its new start gets an hour
                        TimePart.START -> time.copy(
                            startMinute = minute,
                            endMinute = if (time.mode == TimeMode.WINDOW && (time.endMinute ?: 0) <= minute) {
                                (minute + 60).coerceAtMost(LAST_MINUTE)
                            } else {
                                time.endMinute
                            },
                        )
                        TimePart.END -> time.copy(endMinute = minute)
                    },
                )
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

private const val LAST_MINUTE = 24 * 60 - 1

/**
 * The named times of the day, as rows of one card: shut to its name and time, and open to change them (a check shuts it, a bin removes it), with
 * a button to add another. A row is dragged by its handle to put the times in order. A blank time that was just added opens by itself.
 */
@Composable
internal fun StageList(
    stages: List<StageUi>,
    onName: (key: Long, name: String) -> Unit,
    onTime: (key: Long, time: DayTime) -> Unit,
    onMove: (key: Long, by: Int) -> Unit,
    onRemove: (key: Long) -> Unit,
    onAdd: () -> Long?,
) {
    var open by remember { mutableStateOf<Long?>(null) }
    var dragging by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<Long, Int>() }
    val gap = with(LocalDensity.current) { CARD_GAP.toPx() }
    val haptics = rememberHaptics()
    // a blank time (just added, or made by turning the names on) opens for typing
    LaunchedEffect(stages.size) { open = stages.lastOrNull { it.name.isBlank() }?.key ?: open }

    /** The finger moved [delta] pixels down: once the card is over half of its neighbour it takes that place, and keeps following the finger. */
    fun drag(stageKey: Long, delta: Float) {
        dragOffset += delta
        val index = stages.indexOfFirst { it.key == stageKey }
        val neighbour = (if (dragOffset > 0f) stages.getOrNull(index + 1) else stages.getOrNull(index - 1)) ?: return
        val step = (heights[neighbour.key] ?: return) + gap
        if (abs(dragOffset) > step / 2f) {
            val by = if (dragOffset > 0f) 1 else -1
            onMove(stageKey, by)
            dragOffset -= by * step
            haptics.tick()
        }
    }

    Column(Modifier.padding(vertical = Space.x2), verticalArrangement = Arrangement.spacedBy(CARD_GAP)) {
        stages.forEachIndexed { index, stage ->
            key(stage.key) {
                StageRow(
                    stage = stage,
                    // a card that is being dragged is shut, so cards swap places one for one
                    isOpen = open == stage.key && dragging == null,
                    dragging = dragging == stage.key,
                    dragOffset = if (dragging == stage.key) dragOffset else 0f,
                    canMoveUp = index > 0,
                    canMoveDown = index < stages.lastIndex,
                    onToggle = { open = if (open == stage.key) null else stage.key },
                    onName = { onName(stage.key, it) },
                    onTime = { onTime(stage.key, it) },
                    onMove = { onMove(stage.key, it) },
                    onDragStart = {
                        open = null
                        dragging = stage.key
                        dragOffset = 0f
                        haptics.longPress()
                    },
                    onDrag = { drag(stage.key, it) },
                    onDragEnd = {
                        dragging = null
                        dragOffset = 0f
                    },
                    onHeight = { heights[stage.key] = it },
                )
            }
        }
        // the part being edited can be removed from the same row as the button that adds one
        val editing = stages.firstOrNull { it.key == open && dragging == null }
        if (stages.size < MAX_STAGES || editing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(end = 4.dp)) {
                if (stages.size < MAX_STAGES) {
                    TextButton(onClick = { onAdd()?.let { open = it } }, modifier = Modifier.padding(horizontal = Space.x1)) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.habit_stage_add), modifier = Modifier.padding(start = Space.x2))
                    }
                }
                Spacer(Modifier.weight(1f))
                if (editing != null) {
                    IconButton(onClick = { onRemove(editing.key) }, enabled = stages.size > 1) {
                        Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.habit_stage_remove))
                    }
                }
            }
        }
    }
}

private val CARD_GAP = 0.dp

@Composable
private fun StageRow(
    stage: StageUi,
    isOpen: Boolean,
    dragging: Boolean,
    dragOffset: Float,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: () -> Unit,
    onName: (String) -> Unit,
    onTime: (DayTime) -> Unit,
    onMove: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onHeight: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    // the drag runs in a gesture that outlives recompositions: it must call the latest handlers
    val latestStart by rememberUpdatedState(onDragStart)
    val latestDrag by rememberUpdatedState(onDrag)
    val latestEnd by rememberUpdatedState(onDragEnd)
    val moveUp = stringResource(R.string.habit_stage_move_up)
    val moveDown = stringResource(R.string.habit_stage_move_down)
    Surface(
        // a row of the card; one that is being dragged lifts out of it
        shape = RoundedCornerShape(12.dp),
        color = if (dragging) scheme.surfaceContainerHigh else Color.Transparent,
        shadowElevation = if (dragging) 8.dp else 0.dp,
        modifier = Modifier
            .onSizeChanged { onHeight(it.height) }
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer {
                translationY = if (dragging) dragOffset else 0f
                val lift = if (dragging) 1.02f else 1f
                scaleX = lift
                scaleY = lift
            }
            // for TalkBack, where dragging is hard: the same move as an action
            .semantics {
                customActions = listOfNotNull(
                    if (canMoveUp) CustomAccessibilityAction(moveUp) { onMove(-1); true } else null,
                    if (canMoveDown) CustomAccessibilityAction(moveDown) { onMove(1); true } else null,
                )
            },
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.x2)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle).padding(start = 16.dp, end = 4.dp),
            ) {
                Text(
                    text = stage.name.ifBlank { stringResource(R.string.habit_stage_unnamed) },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (stage.name.isBlank()) scheme.onSurfaceVariant else scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (stage.time.isSet) {
                    Text(describeTime(stage.time), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                if (isOpen) {
                    IconButton(onClick = onToggle) {
                        Icon(painterResource(R.drawable.ic_check), stringResource(R.string.habit_stage_done_editing), tint = scheme.primary)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { latestStart() },
                                onDragEnd = { latestEnd() },
                                onDragCancel = { latestEnd() },
                            ) { change, amount ->
                                change.consume()
                                latestDrag(amount)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_drag_handle),
                        contentDescription = stringResource(R.string.habit_stage_drag),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            if (isOpen) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = Space.x2), verticalArrangement = Arrangement.spacedBy(Space.x2)) {
                    OutlinedTextField(
                        value = stage.name,
                        onValueChange = onName,
                        label = { Text(stringResource(R.string.habit_stage_name)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TimeSetting(stage.time, onTime)
                }
            }
        }
    }
}
