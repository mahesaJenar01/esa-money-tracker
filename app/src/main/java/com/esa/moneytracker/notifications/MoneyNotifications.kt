package com.esa.moneytracker.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.esa.moneytracker.MainActivity
import com.esa.moneytracker.R

enum class ReminderDestination { CHECKLIST, ENTRY }

object MoneyNotifications {
    const val DESTINATION_EXTRA = "com.esa.moneytracker.REMINDER_DESTINATION"
    const val TRANSACTIONS = "transaction_alerts"
    const val DAILY = "daily_logging_reminder"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(listOf(
            NotificationChannel(TRANSACTIONS, "Indikasi transaksi", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(DAILY, "Pengingat harian", NotificationManager.IMPORTANCE_DEFAULT),
        ))
    }

    fun hasListenerAccess(context: Context): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

    fun canPost(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun isChannelEnabled(context: Context, channel: String): Boolean =
        context.getSystemService(NotificationManager::class.java).getNotificationChannel(channel)
            ?.importance != NotificationManager.IMPORTANCE_NONE

    fun showTransactionAlert(context: Context) = show(
        context, TRANSACTIONS, 1, ReminderDestination.CHECKLIST,
        "Ada indikasi transaksi", "Buka checklist untuk memeriksa dan mencatatnya.",
    )

    fun showDailyReminder(context: Context) = show(
        context, DAILY, 2, ReminderDestination.ENTRY,
        "Waktunya mencatat", "Catat pemasukan dan pengeluaranmu hari ini.",
    )

    @SuppressLint("MissingPermission") // canPost checks the permission on Android 13+.
    private fun show(
        context: Context,
        channel: String,
        id: Int,
        destination: ReminderDestination,
        title: String,
        text: String,
    ) {
        if (!canPost(context)) return
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(DESTINATION_EXTRA, destination.name)
        val tap = PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // The user can revoke permission between the check and delivery.
        }
    }
}
