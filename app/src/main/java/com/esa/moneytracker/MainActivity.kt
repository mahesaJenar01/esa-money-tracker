package com.esa.moneytracker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.esa.moneytracker.notifications.MoneyNotifications
import com.esa.moneytracker.notifications.ReminderDestination
import com.esa.moneytracker.ui.navigation.AppNavigation
import com.esa.moneytracker.ui.theme.MoneyTrackerTheme

class MainActivity : ComponentActivity() {
    private var pendingReminder by mutableStateOf<ReminderDestination?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // The balance header runs under the status bar, so the app draws edge to edge.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        pendingReminder = reminderFrom(
            if (savedInstanceState == null) intent.getStringExtra(MoneyNotifications.DESTINATION_EXTRA)
            else savedInstanceState.getString(MoneyNotifications.DESTINATION_EXTRA),
        )

        setContent {
            MoneyTrackerTheme {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    AppNavigation(
                        reminderDestination = pendingReminder,
                        onReminderOpened = { pendingReminder = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingReminder = reminderFrom(intent.getStringExtra(MoneyNotifications.DESTINATION_EXTRA))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(MoneyNotifications.DESTINATION_EXTRA, pendingReminder?.name)
        super.onSaveInstanceState(outState)
    }

    private fun reminderFrom(value: String?): ReminderDestination? =
        ReminderDestination.entries.firstOrNull { it.name == value }

    /**
     * Coming back to the app is the moment to check the recurring bills.
     *
     * The process survives being backgrounded for days, so `Application.onCreate`
     * alone would leave a bill unwritten until the app was killed and started
     * again. Nothing here can double-charge: a plan's watermark is what decides
     * whether a due moment has already been written.
     */
    override fun onStart() {
        super.onStart()
        val app = application as MoneyTrackerApp
        app.catchUpSubscriptions()
        app.dailyReminder.restoreIfMissing()
    }
}
