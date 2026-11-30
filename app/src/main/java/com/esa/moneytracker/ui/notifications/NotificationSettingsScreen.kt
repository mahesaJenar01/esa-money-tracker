package com.esa.moneytracker.ui.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.esa.moneytracker.MoneyTrackerApp
import com.esa.moneytracker.data.model.Bank
import com.esa.moneytracker.notifications.MoneyNotifications
import com.esa.moneytracker.notifications.NotificationSource
import com.esa.moneytracker.ui.components.Hairline
import com.esa.moneytracker.ui.components.SectionHeader
import com.esa.moneytracker.ui.components.TimeDialog
import com.esa.moneytracker.util.IndonesianDates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NotificationSettingsScreen(app: MoneyTrackerApp, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = app.notificationTracker.dao
    val reminder by app.dailyReminder.state.collectAsStateWithLifecycle()
    val sources by remember(dao) { dao.observeSources() }.collectAsStateWithLifecycle(initialValue = null)
    val banks by remember(app) { app.repository.observeBanks() }.collectAsStateWithLifecycle(initialValue = null)
    val openBanks = banks.orEmpty().filter { it.archivedAt == null }
    val scope = rememberCoroutineScope()

    var permissions by remember { mutableStateOf(readPermissions(context)) }
    var askedToPost by rememberSaveable { mutableStateOf(false) }
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissions = readPermissions(context)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { permissions = readPermissions(context) }

    var appPickerOpen by rememberSaveable { mutableStateOf(false) }
    var timePickerOpen by rememberSaveable { mutableStateOf(false) }
    var selectedPackage by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedAppLabel by rememberSaveable { mutableStateOf("") }
    var bankId by rememberSaveable { mutableStateOf<String?>(null) }

    if (timePickerOpen) {
        TimeDialog(
            initial = reminder.time,
            onDismiss = { timePickerOpen = false },
            onPicked = { time ->
                app.dailyReminder.update(app.dailyReminder.state.value.copy(time = time))
                timePickerOpen = false
            },
        )
    }

    if (appPickerOpen) {
        SourceAppPicker(
            registered = sources.orEmpty().map { it.packageName }.toSet(),
            onDismiss = { appPickerOpen = false },
            onSelect = { choice ->
                appPickerOpen = false
                selectedPackage = choice.packageName
                selectedAppLabel = choice.label
                bankId = openBanks.singleOrNull()?.id
            },
        )
    }

    selectedPackage?.let { packageName ->
        SourceBankPicker(
            appLabel = selectedAppLabel,
            banks = openBanks,
            selectedId = bankId,
            onChoose = { bankId = it },
            onDismiss = { selectedPackage = null },
            onSave = { id ->
                val source = NotificationSource(packageName, selectedAppLabel, id)
                scope.launch {
                    dao.saveSource(source)
                    selectedPackage = null
                }
            },
        )
    }

    Scaffold(topBar = { NotificationsTopBar("Pengaturan notifikasi", onBack) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionHeader("Pengingat Money Tracker")
                if (!permissions.canPost) {
                    SettingExplanation("Izinkan Money Tracker mengirim pemberitahuan transaksi dan pengingat harian.")
                    TextButton(onClick = {
                        if (Build.VERSION.SDK_INT >= 33 && !askedToPost) {
                            askedToPost = true
                            requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                        }
                    }) { Text("Izinkan notifikasi") }
                } else {
                    if (!permissions.transactionChannel) {
                        ChannelSetting(context, MoneyNotifications.TRANSACTIONS, "Aktifkan pemberitahuan transaksi")
                    }
                    if (!permissions.dailyChannel) {
                        ChannelSetting(context, MoneyNotifications.DAILY, "Aktifkan pemberitahuan harian")
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Pengingat harian", style = MaterialTheme.typography.titleSmall)
                        SettingExplanation("Ingatkan aku mencatat pemasukan dan pengeluaran.")
                    }
                    Switch(
                        checked = reminder.enabled,
                        onCheckedChange = { app.dailyReminder.update(reminder.copy(enabled = it)) },
                        modifier = Modifier.semantics { contentDescription = "Pengingat harian" },
                    )
                }
                TextButton(onClick = { timePickerOpen = true }) {
                    Text("Ubah jam · ${IndonesianDates.time(reminder.time)}")
                }
                SettingExplanation("Android dapat menunda pengiriman setelah jam yang dipilih.")
            }

            item { Hairline() }

            item {
                SectionHeader("Aplikasi yang dipantau")
                SettingExplanation("Tautkan aplikasi bank atau e-wallet ke rekening di Money Tracker. Teks notifikasi yang terdeteksi disimpan di perangkat ini.")
                if (!permissions.listenerAccess) {
                    TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) {
                        Text("Beri akses baca notifikasi")
                    }
                } else {
                    SettingExplanation("Akses baca notifikasi aktif.")
                }
            }

            items(sources.orEmpty(), key = { it.packageName }) { source ->
                val bank = openBanks.firstOrNull { it.id == source.bankId }
                ListItem(
                    modifier = Modifier.clickable(enabled = openBanks.isNotEmpty(), role = Role.Button) {
                        selectedAppLabel = source.appLabel
                        bankId = bank?.id
                        selectedPackage = source.packageName
                    },
                    headlineContent = { Text(source.appLabel) },
                    supportingContent = { Text(bank?.name ?: "Tautkan ke rekening aktif") },
                    trailingContent = {
                        IconButton(onClick = { scope.launch { dao.removeSource(source.packageName) } }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Berhenti memantau ${source.appLabel}")
                        }
                    },
                )
            }

            item {
                if (banks != null && openBanks.isEmpty()) {
                    SettingExplanation("Tambahkan rekening aktif di menu Bank sebelum mendaftarkan aplikasi.")
                }
                Button(onClick = { appPickerOpen = true }, enabled = openBanks.isNotEmpty() && sources != null) {
                    Text("Tambah aplikasi")
                }
            }
        }
    }
}

private data class NotificationPermissions(
    val listenerAccess: Boolean,
    val canPost: Boolean,
    val transactionChannel: Boolean,
    val dailyChannel: Boolean,
)

private fun readPermissions(context: Context) = NotificationPermissions(
    listenerAccess = MoneyNotifications.hasListenerAccess(context),
    canPost = MoneyNotifications.canPost(context),
    transactionChannel = MoneyNotifications.isChannelEnabled(context, MoneyNotifications.TRANSACTIONS),
    dailyChannel = MoneyNotifications.isChannelEnabled(context, MoneyNotifications.DAILY),
)

@Composable
private fun ChannelSetting(context: Context, channel: String, label: String) {
    TextButton(onClick = {
        context.startActivity(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, channel))
    }) { Text(label) }
}

@Composable
private fun SettingExplanation(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private data class SourceApp(val packageName: String, val label: String)

@Composable
private fun SourceAppPicker(registered: Set<String>, onDismiss: () -> Unit, onSelect: (SourceApp) -> Unit) {
    val context = LocalContext.current
    val apps by produceState<List<SourceApp>?>(null, context) {
        value = withContext(Dispatchers.IO) { installedApps(context) }
    }
    var query by rememberSaveable { mutableStateOf("") }
    val matching = apps.orEmpty().filter {
        it.packageName !in registered && (it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih aplikasi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Cari aplikasi") }, singleLine = true)
                if (apps == null || matching.isEmpty()) {
                    SettingExplanation(if (apps == null) "Memuat aplikasi…" else "Tidak ada aplikasi yang cocok.")
                }
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(matching, key = { it.packageName }) { choice ->
                        ListItem(
                            modifier = Modifier.clickable(role = Role.Button) { onSelect(choice) },
                            headlineContent = { Text(choice.label) },
                            supportingContent = { Text(choice.packageName) },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Suppress("DEPRECATION")
private fun installedApps(context: Context): List<SourceApp> {
    val manager = context.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return manager.queryIntentActivities(launcher, 0)
        .map { it.activityInfo.applicationInfo }
        .filter { it.packageName != context.packageName }
        .distinctBy { it.packageName }
        .map { SourceApp(it.packageName, it.loadLabel(manager).toString()) }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
}

@Composable
private fun SourceBankPicker(
    appLabel: String,
    banks: List<Bank>,
    selectedId: String?,
    onChoose: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tautkan rekening") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingExplanation("Pilih rekening yang sesuai dengan $appLabel.")
                LazyColumn(Modifier.heightIn(max = 300.dp).selectableGroup()) {
                    items(banks, key = { it.id }) { bank ->
                        ListItem(
                            modifier = Modifier.selectable(
                                selected = selectedId == bank.id,
                                role = Role.RadioButton,
                                onClick = { onChoose(bank.id) },
                            ),
                            headlineContent = { Text(bank.name) },
                            leadingContent = { RadioButton(selected = selectedId == bank.id, onClick = null) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            val id = selectedId?.takeIf { selected -> banks.any { it.id == selected } }
            TextButton(onClick = { id?.let(onSave) }, enabled = id != null) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
