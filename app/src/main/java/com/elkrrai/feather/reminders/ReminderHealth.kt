package com.elkrrai.feather.reminders

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat

/**
 * What currently stands between a reminder and the user, as far as the app can tell.
 * Phone makers add their own restrictions (auto-launch, background limits) that no API reveals;
 * the reliability helper tells the user about those separately.
 */
data class ReminderHealth(
    /** The app may post notifications at all (the runtime permission on Android 13+, or the system toggle). */
    val notificationsEnabled: Boolean = true,
    /** The "Reminders" notification channel has not been switched off. */
    val reminderChannelEnabled: Boolean = true,
    /** The "Habits" notification channel has not been switched off. */
    val habitChannelEnabled: Boolean = true,
    /** "Alarms & reminders" is allowed, so reminders fire at the exact minute. */
    val exactAlarmsAllowed: Boolean = true,
    /** The app is exempt from battery optimization, so the phone will not delay or drop alarms. */
    val batteryUnrestricted: Boolean = true,
) {
    /** True if a reminder will reach the user, even if it might arrive a little late. */
    val canNotify: Boolean get() = notificationsEnabled && reminderChannelEnabled

    /** True if reminders will arrive at the right minute. */
    val canDeliverOnTime: Boolean get() = canNotify && exactAlarmsAllowed

    /** The same health as a habit's reminder meets it: its notifications have their own channel. */
    fun forHabits(): ReminderHealth = copy(reminderChannelEnabled = habitChannelEnabled)

    /** What to warn about next to a reminder. */
    val alert: ReminderAlert
        get() = when {
            !canNotify -> ReminderAlert.BLOCKED
            !exactAlarmsAllowed -> ReminderAlert.LATE
            else -> ReminderAlert.NONE
        }
}

/** How a reminder stands: it will ring on time, it can be late, or it will not show at all. */
enum class ReminderAlert { NONE, LATE, BLOCKED }

fun readReminderHealth(context: Context): ReminderHealth {
    val notifications = NotificationManagerCompat.from(context)
    val channel = notifications.getNotificationChannel(ReminderChannels.REMINDERS)
    val habits = notifications.getNotificationChannel(ReminderChannels.HABITS)
    val alarmManager = context.getSystemService(AlarmManager::class.java)
    val powerManager = context.getSystemService(PowerManager::class.java)

    return ReminderHealth(
        notificationsEnabled = notifications.areNotificationsEnabled(),
        // A channel that does not exist yet counts as enabled: it is created on first use.
        reminderChannelEnabled = channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE,
        habitChannelEnabled = habits == null || habits.importance != NotificationManager.IMPORTANCE_NONE,
        exactAlarmsAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms(),
        batteryUnrestricted = powerManager.isIgnoringBatteryOptimizations(context.packageName),
    )
}
