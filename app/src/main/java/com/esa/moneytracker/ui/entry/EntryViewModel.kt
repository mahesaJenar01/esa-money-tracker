package com.esa.moneytracker.ui.entry

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esa.moneytracker.MoneyTrackerApp
import com.esa.moneytracker.data.attachment.AttachmentImport
import com.esa.moneytracker.data.model.Attachment
import com.esa.moneytracker.data.model.BankColor
import com.esa.moneytracker.data.model.BankFunding
import com.esa.moneytracker.data.model.Category
import com.esa.moneytracker.data.model.onlinePocketOf
import com.esa.moneytracker.data.model.Pocket
import com.esa.moneytracker.data.model.TransactionType
import com.esa.moneytracker.data.model.parseTags
import com.esa.moneytracker.data.model.normalizeTags
import com.esa.moneytracker.data.repository.TransactionRepository
import com.esa.moneytracker.notifications.TransactionAlert
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Guards against a runaway amount and keeps the formatted value readable. */
private const val MAX_AMOUNT_DIGITS = 12

class EntryViewModel(
    private val repository: TransactionRepository,
    private val zone: ZoneId = ZoneId.systemDefault(),
    alert: TransactionAlert? = null,
) : ViewModel() {

    private val initialType = alert?.typeId?.let(TransactionType::fromId)
    private val alertRecordId = alert?.recordId()
    private val form = MutableStateFlow(EntryUiState(
        nowStamp = LocalDateTime.now(zone),
        step = if (initialType == null) EntryStep.TYPE else EntryStep.CATEGORY,
        type = initialType,
        bankId = alert?.bankId,
        amountDigits = alert?.amount?.toString()?.takeIf { it.length <= MAX_AMOUNT_DIGITS }.orEmpty(),
        occurredAt = alert?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it.postedAt), zone) },
    ))

    val state: StateFlow<EntryUiState> =
        combine(
            form,
            repository.observeBanks(),
            repository.observeAll(),
            repository.observeTransfers(),
            repository.observeCategories(),
        ) { current, banks, transactions, transfers, categories ->
            // Balances, not bare names: the picker is also where a bank gets
            // created, and that dialog has to say what the other banks hold.
            val open = onlinePocketOf(banks, transactions, transfers).banks
            current.copy(
                banks = open,
                categoryOptions = categories,
                category = categories.firstOrNull { it.id == current.category?.id },
                knownTags = normalizeTags(transactions.flatMap { it.tags }),
                // One bank means there is nothing to decide, so it is chosen for
                // the user rather than asked about.
                bankId = current.bankId?.takeIf { id -> open.any { it.id == id } }
                    ?: if (alert == null) open.firstOrNull()?.id else null,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = form.value,
        )

    fun chooseType(type: TransactionType) = form.update {
        it.copy(type = type, category = null, step = EntryStep.CATEGORY)
    }

    fun chooseCategory(category: Category) = form.update {
        it.copy(category = category, step = EntryStep.DETAILS)
    }

    fun choosePocket(pocket: Pocket) = form.update { it.copy(pocket = pocket) }

    fun chooseBank(bankId: String) = form.update { it.copy(bankId = bankId) }

    /** Accepts anything and keeps only the digits, so paste and IME quirks are safe. */
    fun onAmountChanged(raw: String) = form.update {
        val digits = raw.filter(Char::isDigit).trimStart('0').take(MAX_AMOUNT_DIGITS)
        it.copy(amountDigits = digits)
    }

    fun onDescriptionChanged(value: String) = form.update {
        it.copy(description = value)
    }

    fun onTagsChanged(value: String) = form.update { it.copy(tagsText = value) }

    fun onOccurredAtChanged(value: LocalDateTime) = form.update { it.copy(occurredAt = value) }

    /** Back to the plain case: the note happened as it is being written. */
    fun resetOccurredAt() = form.update {
        it.copy(occurredAt = null, nowStamp = LocalDateTime.now(zone))
    }

    /**
     * Creates a bank without leaving the flow.
     *
     * Reaching the details step with no bank to pick would otherwise be a dead
     * end, and sending the user off to another screen mid-entry would lose what
     * they have typed.
     */
    fun addBank(name: String, color: BankColor, amount: Long, funding: BankFunding) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val bank = repository.addBank(name, color, amount, funding)
            form.update { it.copy(bankId = bank.id) }
        }
    }

    /**
     * Turns a picked photo or PDF into pictures, and stages them.
     *
     * The work happens now rather than at submit because it is the slow part —
     * a twelve-megapixel photo has to be decoded and shrunk, and an invoice has
     * to be rendered page by page. Doing it here means the wait lands while the
     * form is still being filled in, and the save stays instant.
     */
    fun addAttachment(uri: Uri) = stage { repository.stageAttachment(uri, allowance()) }

    /** The same, for a photo the camera has just taken. */
    fun addCapture(file: File) = stage { repository.stageCapture(file) }

    /** Takes a staged picture back off, file and all. */
    fun removeAttachment(id: String) {
        val gone = form.value.attachments.filter { it.id == id }
        if (gone.isEmpty()) return
        repository.discardStaged(gone)
        form.update { current ->
            current.copy(attachments = current.attachments.filterNot { it.id == id })
        }
    }

    fun dismissAttachmentMessage() = form.update { it.copy(attachmentMessage = null) }

    private fun allowance(): Int =
        Attachment.MAX_PER_TRANSACTION - form.value.attachments.size

    private fun stage(block: suspend () -> AttachmentImport) {
        if (form.value.attachmentBusy) return
        form.update { it.copy(attachmentBusy = true, attachmentMessage = null) }
        viewModelScope.launch {
            val result = block()
            form.update { current ->
                when (result) {
                    is AttachmentImport.Added -> current.copy(
                        attachmentBusy = false,
                        attachments = current.attachments + result.drafts,
                        attachmentMessage = if (result.pagesLeftOut > 0) {
                            "Hanya " + result.drafts.size + " halaman pertama yang diambil; " +
                                result.pagesLeftOut + " halaman sisanya dilewati."
                        } else {
                            null
                        },
                    )

                    is AttachmentImport.Failed -> current.copy(
                        attachmentBusy = false,
                        attachmentMessage = result.message,
                    )
                }
            }
        }
    }

    /** Returns true when there was a previous step to go back to. */
    fun back(): Boolean {
        val current = form.value
        val previous = when (current.step) {
            EntryStep.TYPE -> return false
            EntryStep.CATEGORY -> EntryStep.TYPE
            EntryStep.DETAILS -> EntryStep.CATEGORY
        }
        form.update { it.copy(step = previous, showErrors = false) }
        return true
    }

    fun submit() {
        if (form.value.saving || form.value.saved) return
        val current = state.value
        val category = current.category
        val type = current.type
        if (type == null || category == null) return
        if (!current.canSubmit) {
            form.update { it.copy(showErrors = true) }
            return
        }

        form.update { it.copy(saving = true, showErrors = true) }
        viewModelScope.launch {
            try {
                val saved = repository.add(
                    type = type,
                    pocket = current.pocket,
                    category = category,
                    bankId = current.bankId,
                    amount = current.amount,
                    description = current.description,
                    tags = parseTags(current.tagsText),
                    // Null when the time was never touched, which is what makes the
                    // note say "this happened as I wrote it" instead of carrying a
                    // backdating mark it did not earn.
                    occurredAt = current.occurredAt?.atZone(zone)?.toInstant(),
                    recordId = alertRecordId,
                )
                // Only now do the staged pictures get a note to belong to. Written
                // after the note itself, so a lampiran can never point at a record
                // that failed to save.
                repository.attach(saved.id, current.attachments)
                form.update { it.copy(saving = false, saved = true) }
            } catch (error: IllegalArgumentException) {
                form.update { it.copy(saving = false, saveMessage = error.message) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MoneyTrackerApp
                EntryViewModel(app.repository)
            }
        }

        fun forAlert(alert: TransactionAlert): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MoneyTrackerApp
                EntryViewModel(app.repository, alert = alert)
            }
        }
    }
}
