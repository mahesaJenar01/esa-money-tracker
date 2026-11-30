package com.esa.moneytracker.ui.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.esa.moneytracker.data.model.TransactionType
import com.esa.moneytracker.notifications.NotificationTracker
import com.esa.moneytracker.notifications.TransactionAlert
import com.esa.moneytracker.ui.components.SoftCard
import com.esa.moneytracker.util.CurrencyFormatter
import com.esa.moneytracker.util.IndonesianDates
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

@Composable
fun NotificationChecklistScreen(
    tracker: NotificationTracker,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onRecord: (String) -> Unit,
) {
    var checked by rememberSaveable { mutableStateOf(false) }
    val sources by remember(tracker) { tracker.dao.observeSources() }.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()

    Scaffold(topBar = {
        NotificationsTopBar("Checklist transaksi", onBack, actions = {
            TextButton(onClick = onSettings) { Text("Atur") }
        })
    }) { padding ->
        key(checked) {
            val alerts by remember(tracker, checked) { tracker.dao.observeAlerts(checked) }
                .collectAsStateWithLifecycle(initialValue = null)
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !checked, onClick = { checked = false }, label = { Text("Belum selesai") })
                        FilterChip(selected = checked, onClick = { checked = true }, label = { Text("Selesai") })
                    }
                }

                if (alerts?.isEmpty() == true) {
                    item {
                        if (!checked && sources?.isEmpty() == true) {
                            Text("Daftarkan aplikasi bank atau e-wallet untuk mulai menerima indikasi transaksi.")
                            TextButton(onClick = onSettings) { Text("Atur notifikasi") }
                        } else {
                            Text(if (checked) "Belum ada indikasi yang ditandai selesai." else "Belum ada indikasi transaksi yang perlu diperiksa.")
                        }
                    }
                }

                items(alerts.orEmpty(), key = { it.id }) { alert ->
                    AlertRow(
                        alert = alert,
                        onChecked = { value -> scope.launch { tracker.dao.setChecked(alert.id, value) } },
                        onRecord = { onRecord(alert.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertRow(alert: TransactionAlert, onChecked: (Boolean) -> Unit, onRecord: () -> Unit) {
    var showDetails by rememberSaveable { mutableStateOf(false) }
    val type = alert.typeId?.let(TransactionType::fromId)
    val at = Instant.ofEpochMilli(alert.postedAt).atZone(ZoneId.systemDefault()).toLocalDateTime()
    val action = if (alert.checked) "Tandai belum selesai" else "Tandai selesai"
    SoftCard(contentPadding = PaddingValues(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Checkbox(
                checked = alert.checked,
                onCheckedChange = onChecked,
                modifier = Modifier.semantics { contentDescription = action },
            )
            Column(Modifier.weight(1f).padding(top = 4.dp, end = 4.dp)) {
                Text(text = "${alert.bankName} · ${CurrencyFormatter.rupiah(alert.amount)}", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = when (type) {
                        TransactionType.INCOME -> "Indikasi uang masuk"
                        TransactionType.EXPENSE -> "Indikasi uang keluar"
                        null -> "Arah transaksi perlu diperiksa"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "${alert.appLabel} · ${IndonesianDates.shortDate(at.toLocalDate())}, ${IndonesianDates.time(at)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { showDetails = !showDetails }, modifier = Modifier.weight(1f, fill = false)) {
                Text(if (showDetails) "Tutup detail" else "Lihat notifikasi")
            }
            if (!alert.checked) TextButton(onClick = onRecord) { Text("Catat") }
        }
        if (showDetails) {
            Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (alert.title.isNotBlank()) Text(alert.title, style = MaterialTheme.typography.titleSmall)
                if (alert.body.isNotBlank()) Text(alert.body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsTopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali") }
        },
        actions = { actions() },
    )
}
