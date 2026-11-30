package com.esa.moneytracker.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.esa.moneytracker.MoneyTrackerApp
import com.esa.moneytracker.data.local.MoneyDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BankNotificationListener : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(posted: StatusBarNotification) {
        if (posted.packageName == packageName) return
        val notification = posted.notification
        if (notification.flags and (Notification.FLAG_GROUP_SUMMARY or Notification.FLAG_ONGOING_EVENT) != 0) return

        scope.launch {
            try {
                val tracker = (application as MoneyTrackerApp).notificationTracker
                val source = tracker.dao.findSource(posted.packageName) ?: return@launch
                val extras = notification.extras ?: return@launch
                val title = listOf(
                    extras.getCharSequence(Notification.EXTRA_TITLE_BIG),
                    extras.getCharSequence(Notification.EXTRA_TITLE),
                ).firstOrNull { !it.isNullOrBlank() }?.toString().orEmpty().trim().take(160)
                val body = listOf(
                    extras.getCharSequence(Notification.EXTRA_BIG_TEXT),
                    extras.getCharSequence(Notification.EXTRA_TEXT),
                    extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n"),
                ).filterNotNull().maxByOrNull { it.length }?.toString().orEmpty().trim().take(1_000)
                val detection = TransactionNotificationParser.detect(title, body) ?: return@launch
                val bank = MoneyDatabase.get(this@BankNotificationListener).bankDao().findById(source.bankId)
                    ?.takeIf { it.archivedAt == null } ?: return@launch

                if (tracker.capture(source, bank.name, posted.key, posted.postTime, title, body, detection)) {
                    MoneyNotifications.showTransactionAlert(this@BankNotificationListener)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("NotificationTracker", "Could not process a bank notification (${error.javaClass.simpleName})")
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
