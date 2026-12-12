package com.elkrrai.feather.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.elkrrai.feather.R
import com.elkrrai.feather.reminders.ReminderChannels
import com.elkrrai.feather.reminders.ReminderHealth
import com.elkrrai.feather.reminders.SettingsIntents
import com.elkrrai.feather.reminders.startActivitySafely

/**
 * Asked when a time was given to a task and the reminder for it could not reach the person: it lists only what is missing.
 * [onAllow] opens the system's permission question or setting for the first missing thing; the list shrinks as [health] is read
 * again on return, and the caller closes the dialog when nothing is missing. [onNotNow] keeps the time as it is.
 */
@Composable
fun ReminderPermissionDialog(
    /** When the reminder is for, or null when there is no one time to name. */
    time: String?,
    health: ReminderHealth,
    onNotNow: () -> Unit,
    onDismiss: () -> Unit,
    /** The notification channel the reminder comes on. */
    channel: String = ReminderChannels.REMINDERS,
) {
    val context = LocalContext.current
    // the system's own question is asked once; after that "Allow" goes to the settings, where a refusal can still be changed
    var asked by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun allow() {
        when {
            !health.notificationsEnabled -> {
                val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !asked &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                if (canAsk) {
                    asked = true
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.startActivitySafely(SettingsIntents.notifications(context), SettingsIntents.appDetails(context))
                }
            }
            !health.reminderChannelEnabled ->
                context.startActivitySafely(SettingsIntents.reminderChannel(context, channel), SettingsIntents.appDetails(context))
            else -> context.startActivitySafely(SettingsIntents.exactAlarms(context), SettingsIntents.appDetails(context))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder_permission_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (time.isNullOrEmpty()) {
                        stringResource(R.string.reminder_permission_intro_no_time)
                    } else {
                        stringResource(R.string.reminder_permission_intro, time)
                    },
                )
                if (!health.canNotify) {
                    Missing(R.drawable.ic_bell, R.string.reliability_notifications_title, R.string.reminder_permission_notifications)
                }
                if (!health.exactAlarmsAllowed) {
                    Missing(R.drawable.ic_clock, R.string.reliability_exact_title, R.string.reminder_permission_exact)
                }
            }
        },
        confirmButton = { TextButton(onClick = ::allow) { Text(stringResource(R.string.action_allow)) } },
        dismissButton = { TextButton(onClick = onNotNow) { Text(stringResource(R.string.action_not_now)) } },
    )
}

@Composable
private fun Missing(@DrawableRes icon: Int, title: Int, body: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
        Column {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(stringResource(body), style = MaterialTheme.typography.bodySmall)
        }
    }
}
