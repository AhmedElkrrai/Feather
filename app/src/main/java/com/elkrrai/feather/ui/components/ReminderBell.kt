package com.elkrrai.feather.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.elkrrai.feather.R
import com.elkrrai.feather.reminders.ReminderAlert
import com.elkrrai.feather.reminders.ReminderChannels
import com.elkrrai.feather.reminders.ReminderHealth
import com.elkrrai.feather.ui.rememberReduceMotion

/** The reminder health of the phone for the bells in the lists: read once at the root, not by every row. */
val LocalReminderHealth = compositionLocalOf { ReminderHealth() }

/**
 * The bell of a task or a habit that has a reminder. Plain when the reminder will ring on time, amber when it can be late, red and glowing
 * when it will not show at all. A tap on an amber or red bell asks for what is missing.
 */
@Composable
fun ReminderBell(
    /** What TalkBack says for the plain bell. */
    description: String,
    /** The reminder's time, for the question the tap opens; null when there is no one time to name. */
    time: String?,
    modifier: Modifier = Modifier,
    habit: Boolean = false,
) {
    val current = LocalReminderHealth.current
    val health = if (habit) current.forHabits() else current
    val alert = health.alert
    var asking by remember { mutableStateOf(false) }
    // once nothing is missing the question is over; it does not come back by itself if the permission is taken away again
    LaunchedEffect(alert) { if (alert == ReminderAlert.NONE) asking = false }

    if (alert == ReminderAlert.NONE) {
        Icon(
            painterResource(R.drawable.ic_notification),
            contentDescription = description,
            modifier = modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }

    val blocked = alert == ReminderAlert.BLOCKED
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val color = when {
        !blocked -> MaterialTheme.colorScheme.secondary
        dark -> Color(0xFFFF6257)
        else -> Color(0xFFC62828)
    }
    // the glow breathes, unless the phone or the app asks for less motion; it is read while drawing, so a row is not recomposed for it
    val pulse = if (blocked && !rememberReduceMotion()) {
        rememberInfiniteTransition(label = "bell").animateFloat(
            initialValue = 0.25f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(tween(1_200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bellGlow",
        )
    } else {
        null
    }
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button) { asking = true }
            .drawBehind {
                if (blocked) {
                    val radius = size.minDimension * 0.48f
                    val glow = color.copy(alpha = pulse?.value ?: 0.45f)
                    drawCircle(Brush.radialGradient(listOf(glow, Color.Transparent), center, radius), radius)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_notification),
            contentDescription = stringResource(if (blocked) R.string.reminder_bell_blocked else R.string.reminder_bell_late),
            modifier = Modifier.size(20.dp),
            tint = color,
        )
    }
    if (asking) {
        ReminderPermissionDialog(
            time = time,
            health = health,
            onNotNow = { asking = false },
            onDismiss = { asking = false },
            channel = if (habit) ReminderChannels.HABITS else ReminderChannels.REMINDERS,
        )
    }
}
