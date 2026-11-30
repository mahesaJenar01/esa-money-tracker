package com.esa.moneytracker.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.esa.moneytracker.MoneyTrackerApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

data class ReminderSchedule(val enabled: Boolean, val time: LocalTime)

internal fun nextReminderAt(now: Instant, zone: ZoneId, time: LocalTime): Instant {
    val date = now.atZone(zone).toLocalDate()
    val today = date.atTime(time).atZone(zone).toInstant()
    return if (today > now) today else date.plusDays(1).atTime(time).atZone(zone).toInstant()
}

class DailyReminder(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("daily_reminder", Context.MODE_PRIVATE)
    private val alarms = appContext.getSystemService(AlarmManager::class.java)
    private val schedule = MutableStateFlow(ReminderSchedule(
        enabled = preferences.getBoolean("enabled", false),
        time = LocalTime.ofSecondOfDay(preferences.getInt("minute_of_day", 20 * 60).toLong() * 60),
    ))
    val state = schedule.asStateFlow()

    fun update(value: ReminderSchedule) {
        preferences.edit()
            .putBoolean("enabled", value.enabled)
            .putInt("minute_of_day", value.time.hour * 60 + value.time.minute)
            .apply()
        schedule.value = value
        reschedule()
    }

    fun restoreIfMissing() {
        if (schedule.value.enabled && alarmIntent(PendingIntent.FLAG_NO_CREATE) == null) reschedule()
    }

    fun reschedule(now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()) {
        val current = schedule.value
        if (!current.enabled) {
            preferences.edit().remove(TRIGGER_TIME).apply()
            alarmIntent(PendingIntent.FLAG_NO_CREATE)?.let {
                alarms.cancel(it)
                it.cancel()
            }
            return
        }

        val next = nextReminderAt(now, zone, current.time).toEpochMilli()
        preferences.edit().putLong(TRIGGER_TIME, next).apply()
        val operation = alarmIntent(PendingIntent.FLAG_UPDATE_CURRENT, next) ?: return
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, operation)
    }

    fun deliver(triggerTime: Long) {
        if (!schedule.value.enabled || triggerTime <= 0 || triggerTime != preferences.getLong(TRIGGER_TIME, 0)) return
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val due = Instant.ofEpochMilli(triggerTime)
        reschedule(now, zone)
        if (now >= due && now.atZone(zone).toLocalDate() == due.atZone(zone).toLocalDate()) {
            MoneyNotifications.showDailyReminder(appContext)
        }
    }

    private fun alarmIntent(flags: Int, triggerTime: Long = 0): PendingIntent? {
        val intent = Intent(appContext, DailyReminderReceiver::class.java)
            .setAction(REMIND)
            .putExtra(TRIGGER_TIME, triggerTime)
        return PendingIntent.getBroadcast(appContext, 0, intent, PendingIntent.FLAG_IMMUTABLE or flags)
    }

    companion object {
        const val REMIND = "com.esa.moneytracker.DAILY_REMINDER"
        const val TRIGGER_TIME = "trigger_time"
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminder = (context.applicationContext as MoneyTrackerApp).dailyReminder
        when (intent.action) {
            DailyReminder.REMIND -> reminder.deliver(intent.getLongExtra(DailyReminder.TRIGGER_TIME, 0))
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED -> reminder.reschedule()
        }
    }
}
