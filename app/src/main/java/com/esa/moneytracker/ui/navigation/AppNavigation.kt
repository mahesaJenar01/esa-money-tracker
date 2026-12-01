package com.esa.moneytracker.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.esa.moneytracker.MoneyTrackerApp
import com.esa.moneytracker.notifications.ReminderDestination
import com.esa.moneytracker.notifications.TransactionAlert
import com.esa.moneytracker.ui.backup.BackupScreen
import com.esa.moneytracker.ui.backup.BackupViewModel
import com.esa.moneytracker.ui.banks.BanksScreen
import com.esa.moneytracker.ui.banks.BanksViewModel
import com.esa.moneytracker.ui.bin.BinScreen
import com.esa.moneytracker.ui.bin.BinViewModel
import com.esa.moneytracker.ui.check.BalanceCheckScreen
import com.esa.moneytracker.ui.check.BalanceCheckViewModel
import com.esa.moneytracker.ui.components.LocalBalancesVisible
import com.esa.moneytracker.ui.edit.EditScreen
import com.esa.moneytracker.ui.edit.EditViewModel
import com.esa.moneytracker.ui.entry.EntryScreen
import com.esa.moneytracker.ui.entry.EntryViewModel
import com.esa.moneytracker.ui.home.HomeScreen
import com.esa.moneytracker.ui.home.HomeViewModel
import com.esa.moneytracker.ui.notifications.NotificationChecklistScreen
import com.esa.moneytracker.ui.notifications.NotificationSettingsScreen
import com.esa.moneytracker.ui.records.RecordsScreen
import com.esa.moneytracker.ui.records.RecordsViewModel
import com.esa.moneytracker.ui.setup.SetupGate
import com.esa.moneytracker.ui.setup.SetupScreen
import com.esa.moneytracker.ui.setup.SetupViewModel
import com.esa.moneytracker.ui.subscriptions.SubscriptionFormScreen
import com.esa.moneytracker.ui.subscriptions.SubscriptionFormViewModel
import com.esa.moneytracker.ui.subscriptions.SubscriptionsScreen
import com.esa.moneytracker.ui.subscriptions.SubscriptionsViewModel
import com.esa.moneytracker.ui.transfer.TransferScreen
import com.esa.moneytracker.ui.transfer.TransferViewModel
import com.esa.moneytracker.ui.transfer.TransfersScreen
import com.esa.moneytracker.ui.transfer.TransfersViewModel
import com.esa.moneytracker.ui.viewer.AttachmentViewerScreen
import com.esa.moneytracker.ui.viewer.AttachmentViewerViewModel
import com.esa.moneytracker.ui.categories.CategoriesScreen
import com.esa.moneytracker.ui.categories.CategoriesViewModel
import com.esa.moneytracker.ui.returns.ReturnScreen
import com.esa.moneytracker.ui.returns.ReturnViewModel

object Routes {
    const val HOME = "home"
    const val CATEGORIES = "categories"
    const val RETURN_ARG = "expenseId"
    const val RETURN_NEW = "return-new/{$RETURN_ARG}"
    fun returnNew(id: String): String = "return-new/$id"
    const val ENTRY = "entry"
    const val NOTIFICATION_CHECKLIST = "notification-checklist"
    const val NOTIFICATION_SETTINGS = "notification-settings"
    const val ALERT_ARG = "alertId"
    const val ALERT_ENTRY = "alert-entry/{$ALERT_ARG}"
    fun alertEntry(id: String): String = "alert-entry/$id"

    /** The full week-by-week history. */
    const val RECORDS = "records"

    /** Catatan terhapus — the 30-day bin. */
    const val BIN = "bin"

    /** Export and import. */
    const val BACKUP = "backup"

    /** The banks the Online pocket is made of. */
    const val BANKS = "banks"

    /** Cek saldo — the reconciliation that leaves a mark in the history. */
    const val CHECK = "balance-check"

    /** Riwayat pindah dana — kept apart from Riwayat on purpose. */
    const val TRANSFERS = "transfers"

    /** The Pindah Dana form, for a move that does not exist yet. */
    const val TRANSFER_NEW = "transfer-new"

    /** Langganan — the recurring bills and what they add up to. */
    const val SUBSCRIPTIONS = "subscriptions"

    /** The plan form, for a bill that does not exist yet. */
    const val SUBSCRIPTION_NEW = "subscription-new"

    const val SUBSCRIPTION_ARG = "subscriptionId"
    const val SUBSCRIPTION_EDIT = "subscription-edit/{$SUBSCRIPTION_ARG}"

    fun subscriptionEdit(subscriptionId: String): String = "subscription-edit/$subscriptionId"

    const val TRANSFER_ARG = "transferId"
    const val TRANSFER_EDIT = "transfer-edit/{$TRANSFER_ARG}"

    fun transferEdit(transferId: String): String = "transfer-edit/$transferId"

    const val EDIT_ARG = "transactionId"
    const val EDIT = "edit/{$EDIT_ARG}"

    fun edit(transactionId: String): String = "edit/$transactionId"

    /**
     * One note's lampiran, full screen, opened at a particular one.
     *
     * The position travels in the route rather than the picture's own id: the
     * viewer reads the note's pictures for itself, so what it needs from the
     * caller is only which of them was tapped.
     */
    const val ATTACHMENT_INDEX_ARG = "index"
    const val ATTACHMENTS = "attachments/{$EDIT_ARG}/{$ATTACHMENT_INDEX_ARG}"

    fun attachments(transactionId: String, index: Int): String =
        "attachments/$transactionId/$index"
}

/**
 * The app either asks for the opening balances or runs normally.
 *
 * The question sits in front of the whole graph rather than inside it: while it
 * is unanswered there is nothing to navigate to, and answering it swaps the
 * screen for the real app without leaving a back-stack entry to return to.
 */
@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    reminderDestination: ReminderDestination? = null,
    onReminderOpened: () -> Unit = {},
) {
    val setupViewModel: SetupViewModel = viewModel(factory = SetupViewModel.Factory)
    val setupState by setupViewModel.state.collectAsStateWithLifecycle()

    when (setupState.gate) {
        // One frame at most, while the database answers. Showing the setup
        // screen here would make it flash on every cold start.
        SetupGate.UNKNOWN -> Box(modifier.fillMaxSize())

        SetupGate.NEEDED -> SetupScreen(
            state = setupState,
            onCashChanged = setupViewModel::onCashChanged,
            onAddBank = setupViewModel::addBank,
            onRemoveBank = setupViewModel::removeBank,
            onSubmit = setupViewModel::submit,
            onImport = setupViewModel::importBackup,
            modifier = modifier,
        )

        SetupGate.READY -> {
            var balancesVisible by remember { mutableStateOf(false) }
            CompositionLocalProvider(LocalBalancesVisible provides balancesVisible) {
                MainNavHost(
                    modifier = modifier,
                    navController = navController,
                    onToggleBalances = { balancesVisible = !balancesVisible },
                )
            }
            LaunchedEffect(reminderDestination) {
                val route = when (reminderDestination) {
                    ReminderDestination.CHECKLIST -> Routes.NOTIFICATION_CHECKLIST
                    ReminderDestination.ENTRY -> Routes.ENTRY
                    null -> return@LaunchedEffect
                }
                navController.navigate(route) { launchSingleTop = true }
                onReminderOpened()
            }
        }
    }
}

@Composable
private fun MainNavHost(
    modifier: Modifier,
    navController: NavHostController,
    onToggleBalances: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as MoneyTrackerApp
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier,
    ) {
        composable(Routes.HOME) {
            val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
            val state by viewModel.state.collectAsStateWithLifecycle()
            val pendingAlerts by remember(app) { app.notificationTracker.dao.observePendingCount() }
                .collectAsStateWithLifecycle(initialValue = 0)

            HomeScreen(
                state = state,
                onSelectPeriod = viewModel::selectPeriod,
                onDismissMessage = viewModel::dismissMessage,
                onAddClick = { navController.navigate(Routes.ENTRY) },
                onEdit = { navController.navigate(Routes.edit(it)) },
                onAddReturn = { navController.navigate(Routes.returnNew(it)) },
                onManageCategories = { navController.navigate(Routes.CATEGORIES) },
                onDelete = viewModel::delete,
                onRestore = viewModel::restore,
                onDeleteCheck = viewModel::deleteCheck,
                onOpenAttachment = { id, index ->
                    navController.navigate(Routes.attachments(id, index))
                },
                onOpenRecords = { navController.navigate(Routes.RECORDS) },
                onOpenBanks = { navController.navigate(Routes.BANKS) },
                onToggleBalances = onToggleBalances,
                onOpenData = { navController.navigate(Routes.BACKUP) },
                onOpenSubscriptions = { navController.navigate(Routes.SUBSCRIPTIONS) },
                pendingAlerts = pendingAlerts,
                onOpenChecklist = { navController.navigate(Routes.NOTIFICATION_CHECKLIST) },
            )
        }

        composable(Routes.NOTIFICATION_CHECKLIST) {
            NotificationChecklistScreen(
                tracker = app.notificationTracker,
                onBack = { navController.popBackStack() },
                onSettings = { navController.navigate(Routes.NOTIFICATION_SETTINGS) },
                onRecord = { navController.navigate(Routes.alertEntry(it)) { launchSingleTop = true } },
            )
        }

        composable(Routes.NOTIFICATION_SETTINGS) {
            NotificationSettingsScreen(app, onBack = { navController.popBackStack() })
        }

        composable(Routes.CATEGORIES) {
            val viewModel: CategoriesViewModel = viewModel(factory = CategoriesViewModel.Factory)
            val state by viewModel.state.collectAsStateWithLifecycle()
            CategoriesScreen(state, { navController.popBackStack() }, viewModel::save, viewModel::archive, viewModel::dismissError)
        }
        composable(Routes.RETURN_NEW, arguments = listOf(navArgument(Routes.RETURN_ARG) { type = NavType.StringType })) { entry ->
            val id = entry.arguments?.getString(Routes.RETURN_ARG).orEmpty()
            val viewModel: ReturnViewModel = viewModel(key = "return-" + id, factory = ReturnViewModel.factory(id))
            val state by viewModel.state.collectAsStateWithLifecycle()
            LaunchedEffect(state.saved) { if (state.saved) navController.popBackStack() }
            ReturnScreen(state, { navController.popBackStack() }, viewModel::chooseKind, viewModel::onAmountChanged,
                viewModel::choosePocket, viewModel::chooseBank, viewModel::addBank, viewModel::onDescriptionChanged,
                viewModel::onOccurredAtChanged, viewModel::resetOccurredAt, viewModel::submit)
        }
        composable(Routes.ENTRY) {
            val viewModel: EntryViewModel = viewModel(factory = EntryViewModel.Factory)
            EntryRoute(navController, viewModel, Routes.ENTRY)
        }

        composable(
            route = Routes.ALERT_ENTRY,
            arguments = listOf(navArgument(Routes.ALERT_ARG) { type = NavType.StringType }),
        ) { entry ->
            val id = entry.arguments?.getString(Routes.ALERT_ARG).orEmpty()
            val dao = app.notificationTracker.dao
            var alert by remember(id) { mutableStateOf<TransactionAlert?>(null) }
            LaunchedEffect(id) {
                val pending = dao.findAlert(id)?.takeUnless { it.checked }
                when {
                    pending == null -> navController.popBackStack()
                    app.repository.hasRecord(pending.recordId()) -> {
                        dao.setChecked(id, true)
                        navController.popBackStack()
                    }
                    else -> alert = pending
                }
            }
            alert?.let { pending ->
                val viewModel: EntryViewModel = viewModel(factory = EntryViewModel.forAlert(pending))
                EntryRoute(navController, viewModel, Routes.ALERT_ENTRY) { dao.setChecked(id, true) }
            }
        }

        composable(Routes.RECORDS) {
            val viewModel: RecordsViewModel = viewModel(factory = RecordsViewModel.Factory)
            val state by viewModel.state.collectAsStateWithLifecycle()

            RecordsScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onOlderWeek = viewModel::showOlderWeek,
                onNewerWeek = viewModel::showNewerWeek,
                onEdit = { navController.navigate(Routes.edit(it)) },
                onAddReturn = { navController.navigate(Routes.returnNew(it)) },
                onManageCategories = { navController.navigate(Routes.CATEGORIES) },
                onDelete = viewModel::delete,
                onRestore = viewModel::restore,
                onDeleteCheck = viewModel::deleteCheck,
                onOpenAttachment = { id, index ->
                    navController.navigate(Routes.attachments(id, index))
                },
                onOpenBin = { navController.navigate(Routes.BIN) },
                onCheckBalance = { navController.navigate(Routes.CHECK) },
                onDismissMessage = viewModel::dismissMessage,
            )
        }

        composable(Routes.BIN) {
            val viewModel: BinViewModel = viewModel(factory = BinViewModel.Factory)
            val state by viewModel.state.collectAsStateWithLifecycle()

            BinScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onRestore = viewModel::restore,
                onDismissMessage = viewModel::dismissMessage,
            )
        }

        composable(Routes.BANKS) {
            val viewModel: BanksViewModel = viewModel(factory = BanksViewModel.Factory)
            val state by viewModel.state.collectAsStateWithLifecycle()

            BanksScreen(
                state = state,
                onToggleBalances = onToggleBalances,
                onBack = { navController.popBackStack() },
                onAddBank = viewModel::addBank,
                onRenameBank = viewModel::renameBank,
                onCorrectBalance = viewModel::correctBalance,
                onCloseBank = viewModel::closeBank,
                onDismissMessage = viewModel::dismissMessage,
                onCheckBalance = { navController.navigate(Routes.CHECK) },
                onOpenTransfers = { navController.navigate(Routes.TRANSFERS) },
            )
        }

        composable(Routes.CHECK) {
            val viewModel: BalanceCheckViewModel = viewModel(factory = BalanceCheckViewModel.Factory)
            val state by viewModel.state.collectAsStateWithLifecycle()

            // Saving lands back wherever the check was started from — the bank
            // page or the full history — and the new mark is already in both.
            LaunchedEffect(state.saved) {
                if (state.saved) navController.popBackStack()
            }

            BalanceCheckScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onBalanceChanged = viewModel::onBalanceChanged,
                onClearBalance = viewModel::onClearBalance,
                onRecordDifferenceChanged = viewModel::onRecordDifferenceChanged,
                onNoteChanged = viewModel::onNoteChanged,
                onCheckedAtChanged = viewModel::onCheckedAtChanged,
                onResetCheckedAt = viewModel::resetCheckedAt,
                onSubmit = viewModel::submit,
            )
        }

        composable(Routes.TRANSFERS) {
            val viewModel: TransfersViewModel = viewModel(factory = TransfersViewModel.Factory)
            val state by viewModel.state.collectAsStateWithLifecycle()

            TransfersScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(Routes.TRANSFER_NEW) },
                onEdit = { navController.navigate(Routes.transferEdit(it)) },
                onDelete = viewModel::delete,
                onRestore = viewModel::restore,
            )
        }

        composable(Routes.SUBSCRIPTIONS) {
            val viewModel: SubscriptionsViewModel =
                viewModel(factory = SubscriptionsViewModel.Factory)
            val state by viewModel.state.collectAsStateWithLifecycle()

            SubscriptionsScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(Routes.SUBSCRIPTION_NEW) },
                onEdit = { navController.navigate(Routes.subscriptionEdit(it)) },
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                onDelete = viewModel::delete,
                onRestore = viewModel::restore,
            )
        }

        composable(Routes.SUBSCRIPTION_NEW) {
            SubscriptionRoute(navController = navController, subscriptionId = null)
        }

        composable(
            route = Routes.SUBSCRIPTION_EDIT,
            arguments = listOf(navArgument(Routes.SUBSCRIPTION_ARG) { type = NavType.StringType }),
        ) { entry ->
            SubscriptionRoute(
                navController = navController,
                subscriptionId = entry.arguments?.getString(Routes.SUBSCRIPTION_ARG).orEmpty(),
            )
        }

        composable(Routes.TRANSFER_NEW) {
            TransferRoute(navController = navController, transferId = null)
        }

        composable(
            route = Routes.TRANSFER_EDIT,
            arguments = listOf(navArgument(Routes.TRANSFER_ARG) { type = NavType.StringType }),
        ) { entry ->
            TransferRoute(
                navController = navController,
                transferId = entry.arguments?.getString(Routes.TRANSFER_ARG).orEmpty(),
            )
        }

        composable(Routes.BACKUP) {
            val viewModel: BackupViewModel = viewModel(factory = BackupViewModel.Factory)
            val state by viewModel.state.collectAsStateWithLifecycle()

            BackupScreen(
                state = state,
                suggestedFileName = viewModel::suggestedFileName,
                suggestedArchiveName = viewModel::suggestedArchiveName,
                onExport = viewModel::export,
                onExportArchive = viewModel::exportArchive,
                onImport = viewModel::importBackup,
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.EDIT,
            arguments = listOf(navArgument(Routes.EDIT_ARG) { type = NavType.StringType }),
        ) { entry ->
            val transactionId = entry.arguments?.getString(Routes.EDIT_ARG).orEmpty()
            val viewModel: EditViewModel = viewModel(
                key = transactionId,
                factory = EditViewModel.factory(transactionId),
            )
            val state by viewModel.state.collectAsStateWithLifecycle()

            LaunchedEffect(state.saved) {
                if (state.saved) navController.popBackStack()
            }

            EditScreen(
                state = state,
                onChooseReturnKind = viewModel::chooseReturnKind,
                onOpenExpense = { navController.navigate(Routes.edit(it)) },
                onAddReturn = { navController.navigate(Routes.returnNew(it)) },
                onEditLinkedReturn = { navController.navigate(Routes.edit(it)) },
                onChooseType = viewModel::chooseType,
                onChooseCategory = viewModel::chooseCategory,
                onManageCategories = { navController.navigate(Routes.CATEGORIES) },
                onChoosePocket = viewModel::choosePocket,
                onChooseBank = viewModel::chooseBank,
                onAddBank = viewModel::addBank,
                onAmountChanged = viewModel::onAmountChanged,
                onDescriptionChanged = viewModel::onDescriptionChanged,
                onOccurredAtChanged = viewModel::onOccurredAtChanged,
                onResetOccurredAt = viewModel::resetOccurredAt,
                onPickAttachment = viewModel::addAttachment,
                onCaptureAttachment = viewModel::addCapture,
                onRemoveAttachment = viewModel::removeAttachment,
                onBack = { navController.popBackStack() },
                onSubmit = viewModel::submit,
            )
        }

        composable(
            route = Routes.ATTACHMENTS,
            arguments = listOf(
                navArgument(Routes.EDIT_ARG) { type = NavType.StringType },
                navArgument(Routes.ATTACHMENT_INDEX_ARG) { type = NavType.IntType },
            ),
        ) { entry ->
            val transactionId = entry.arguments?.getString(Routes.EDIT_ARG).orEmpty()
            val index = entry.arguments?.getInt(Routes.ATTACHMENT_INDEX_ARG) ?: 0
            val viewModel: AttachmentViewerViewModel = viewModel(
                key = "viewer-" + transactionId,
                factory = AttachmentViewerViewModel.factory(transactionId),
            )
            val state by viewModel.state.collectAsStateWithLifecycle()

            AttachmentViewerScreen(
                state = state,
                initialIndex = index,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun EntryRoute(
    navController: NavHostController,
    viewModel: EntryViewModel,
    route: String,
    onSaved: suspend () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) {
        if (state.saved) {
            onSaved()
            navController.popBackStack()
        }
    }
    val goBack: () -> Unit = { if (!viewModel.back()) navController.popBackStack() }
    BackHandler(onBack = goBack)

    EntryScreen(
        state = state,
        onChooseType = viewModel::chooseType,
        onChooseTransfer = {
            navController.navigate(Routes.TRANSFER_NEW) { popUpTo(route) { inclusive = true } }
        },
        onChooseCategory = viewModel::chooseCategory,
        onManageCategories = { navController.navigate(Routes.CATEGORIES) },
        onChoosePocket = viewModel::choosePocket,
        onChooseBank = viewModel::chooseBank,
        onAddBank = viewModel::addBank,
        onAmountChanged = viewModel::onAmountChanged,
        onDescriptionChanged = viewModel::onDescriptionChanged,
        onOccurredAtChanged = viewModel::onOccurredAtChanged,
        onResetOccurredAt = viewModel::resetOccurredAt,
        onPickAttachment = viewModel::addAttachment,
        onCaptureAttachment = viewModel::addCapture,
        onRemoveAttachment = { viewModel.removeAttachment(it.id) },
        onBack = goBack,
        onSubmit = viewModel::submit,
    )
}

/**
 * The Langganan form, whether it is describing a new bill or fixing an old one.
 *
 * Both routes land here for the same reason the transfer ones do: a plan asks
 * the same questions either way, and only the starting answers differ.
 */
@Composable
private fun SubscriptionRoute(
    navController: NavHostController,
    subscriptionId: String?,
) {
    val viewModel: SubscriptionFormViewModel = viewModel(
        key = "subscription-" + (subscriptionId ?: "new"),
        factory = SubscriptionFormViewModel.factory(subscriptionId),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) navController.popBackStack()
    }

    SubscriptionFormScreen(
        state = state,
        onNameChanged = viewModel::onNameChanged,
        onAmountChanged = viewModel::onAmountChanged,
        onChooseCategory = viewModel::chooseCategory,
        onManageCategories = { navController.navigate(Routes.CATEGORIES) },
        onChoosePocket = viewModel::choosePocket,
        onChooseBank = viewModel::chooseBank,
        onAddBank = viewModel::addBank,
        onChooseCycle = viewModel::chooseCycle,
        onChooseDayOfMonth = viewModel::chooseDayOfMonth,
        onChooseDayOfWeek = viewModel::chooseDayOfWeek,
        onTimeChanged = viewModel::onTimeChanged,
        onChooseLimited = viewModel::chooseLimited,
        onCountChanged = viewModel::onCountChanged,
        onStepCount = viewModel::stepCount,
        onBack = { navController.popBackStack() },
        onSubmit = viewModel::submit,
    )
}

/**
 * The Pindah Dana form, whether it is filling in a new move or fixing an old
 * one. Both routes land here because the questions are identical; only the
 * starting answers differ.
 */
@Composable
private fun TransferRoute(
    navController: NavHostController,
    transferId: String?,
) {
    val viewModel: TransferViewModel = viewModel(
        key = "transfer-" + (transferId ?: "new"),
        factory = TransferViewModel.factory(transferId),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) navController.popBackStack()
    }

    TransferScreen(
        state = state,
        onChooseFrom = viewModel::chooseFrom,
        onChooseTo = viewModel::chooseTo,
        onSwap = viewModel::swapEnds,
        onAmountChanged = viewModel::onAmountChanged,
        onUseWholeBalance = viewModel::useWholeBalance,
        onNoteChanged = viewModel::onNoteChanged,
        onOccurredAtChanged = viewModel::onOccurredAtChanged,
        onResetOccurredAt = viewModel::resetOccurredAt,
        onBack = { navController.popBackStack() },
        onSubmit = viewModel::submit,
    )
}
