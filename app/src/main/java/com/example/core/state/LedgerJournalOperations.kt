package com.example.core.state

import androidx.lifecycle.viewModelScope
import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.ExpenseCategoryPreset
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.database.DoubleEntryMappers
import com.example.core.database.SettingsEntity
import com.example.core.debug.AppDebugLogger
import com.example.core.infaq.InfaqDistributionRecord
import com.example.core.qardh.QardhRecord
import com.example.core.qardh.QardhStatus
import com.example.core.receipt.ReceiptAttachment
import com.example.core.receipt.ReceiptImageStorage
import com.example.core.util.AmanahFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Operasi buku besar double-entry (pemasukan, pengeluaran, update/hapus jurnal,
 * paginasi, draf form transaksi, serta manajemen kategori akun aset & pengeluaran).
 */
internal fun AmanahLedgerViewModel.recordIncomeImpl(
    grossAmount: Double,
    incomeAccountId: String,
    depositAccountId: String,
    customInfaqRate: Double,
    description: String,
    date: Date,
    receiptAttachment: ReceiptAttachment? = null
) {
    AppDebugLogger.i("AmanahVM", "Mencatat Pemasukan: Rp ${grossAmount.toLong()} ke akun $depositAccountId ($description)")
    val hijri = HijriCalendarEngine.fromGregorian(date, manualOffsetDays = _uiState.value.selectedHijriOffset)
    val infaqAmount = grossAmount * customInfaqRate
    val journalId = UUID.randomUUID().toString()

    val lines = mutableListOf(
        // 1. Debit Akun Kas/Bank (Aset bertambah)
        JournalLine(accountId = depositAccountId, debit = grossAmount, credit = 0.0),
        // 2. Kredit Akun Pendapatan Kasab/Non-Kasab (Pendapatan bertambah)
        JournalLine(accountId = incomeAccountId, debit = 0.0, credit = grossAmount)
    )

    // 3. Jika ada alokasi infaq, langsung poskan ke Virtual Infaq Vault (Liability Titipan Amanah)
    if (infaqAmount > 0.0) {
        lines.add(JournalLine(accountId = "acc_disbursed", debit = infaqAmount, credit = 0.0))
        lines.add(JournalLine(accountId = "acc_vault", debit = 0.0, credit = infaqAmount))
    }

    val entry = JournalEntry(
        id = journalId,
        gregorianDate = date,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = description,
        transactionType = "INFLOW",
        lines = lines,
        receiptAttachment = receiptAttachment
    )

    _uiState.update { state ->
        state.copy(journalEntries = listOf(entry) + state.journalEntries)
    }
    persistEntryAsync(entry)

    val stateSnapshot = _uiState.value
    val zakatAutoCfg = stateSnapshot.zakatReserveAutoConfig
    val targetZakatWallet = stateSnapshot.zakatMaalAutoSummary.primaryZakatWallet
    val autoZakatReserveAmount = com.example.core.zakat.ZakatMaalAccountEngine.calculateAutoIncomeReserveAmount(
        grossIncome = grossAmount,
        config = zakatAutoCfg
    )
    val shouldAutoReserveZakat = zakatAutoCfg.autoProvisionOnIncome &&
        autoZakatReserveAmount >= 1.0 &&
        grossAmount > infaqAmount + autoZakatReserveAmount &&
        depositAccountId != "acc_zakat_reserve" &&
        (targetZakatWallet == null || targetZakatWallet.linkedAccountId != depositAccountId)

    val targetZakatAccountId = targetZakatWallet?.linkedAccountId ?: "acc_zakat_reserve"

    if (shouldAutoReserveZakat) {
        val reserveEntry = JournalEntry(
            id = "j_zkt_auto_${UUID.randomUUID().toString().take(8)}",
            gregorianDate = date,
            hijriYear = hijri.year,
            hijriMonth = hijri.month,
            hijriDay = hijri.day,
            description = "Penyisihan Otomatis Rekening Zakat: $description",
            transactionType = "TRANSFER",
            lines = listOf(
                JournalLine(accountId = targetZakatAccountId, debit = autoZakatReserveAmount, credit = 0.0),
                JournalLine(accountId = depositAccountId, debit = 0.0, credit = autoZakatReserveAmount)
            )
        )
        _uiState.update { state ->
            state.copy(
                journalEntries = listOf(reserveEntry) + state.journalEntries,
                zakatReserveAutoConfig = state.zakatReserveAutoConfig.copy(
                    lastAutoProvisionMillis = System.currentTimeMillis()
                )
            )
        }
        persistEntryAsync(reserveEntry)
    }

    val infaqPct = customInfaqRate * 100.0
    val infaqPctFormatted = if (infaqPct % 1.0 == 0.0) {
        "${infaqPct.toInt()}%"
    } else {
        "${String.format(Locale.US, "%.1f", infaqPct).replace('.', ',')}%"
    }
    val zakatAutoNote = if (shouldAutoReserveZakat) {
        " & Rp ${AmanahFormatters.formatNumber(autoZakatReserveAmount)} disisihkan ke Rekening Zakat"
    } else ""
    appStateNotifier.notify(
        title = "Pemasukan Berhasil Dicatat",
        message = "Rezeki Rp ${AmanahFormatters.formatNumber(grossAmount)} tercatat dengan alokasi infaq $infaqPctFormatted$zakatAutoNote.",
        severity = NotificationSeverity.SUCCESS
    )
}

/**
 * Memperbarui transaksi pemasukan yang sudah ada dengan perhitungan ulang Double-Entry
 */
internal fun AmanahLedgerViewModel.updateIncomeImpl(
    entryId: String,
    grossAmount: Double,
    incomeAccountId: String,
    depositAccountId: String,
    customInfaqRate: Double,
    description: String,
    date: Date,
    receiptAttachment: ReceiptAttachment? = null
) {
    val hijri = HijriCalendarEngine.fromGregorian(date, manualOffsetDays = _uiState.value.selectedHijriOffset)
    val infaqAmount = grossAmount * customInfaqRate

    val lines = mutableListOf(
        JournalLine(accountId = depositAccountId, debit = grossAmount, credit = 0.0),
        JournalLine(accountId = incomeAccountId, debit = 0.0, credit = grossAmount)
    )

    if (infaqAmount > 0.0) {
        lines.add(JournalLine(accountId = "acc_disbursed", debit = infaqAmount, credit = 0.0))
        lines.add(JournalLine(accountId = "acc_vault", debit = 0.0, credit = infaqAmount))
    }

    val updatedEntry = JournalEntry(
        id = entryId,
        gregorianDate = date,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = description,
        transactionType = "INFLOW",
        lines = lines,
        receiptAttachment = receiptAttachment
    )

    _uiState.update { state ->
        val updatedList = state.journalEntries.map {
            if (it.id == entryId) updatedEntry else it
        }
        state.copy(journalEntries = updatedList)
    }
    persistEntryAsync(updatedEntry)
    AppDebugLogger.i("AmanahVM", "Memperbarui Pemasukan: Rp ${grossAmount.toLong()} (ID: $entryId, '$description')")

    appStateNotifier.notify(
        title = "Pemasukan Diperbarui",
        message = "Catatan pemasukan '$description' telah berhasil diubah.",
        severity = NotificationSeverity.SUCCESS
    )
}

/**
 * Pencatatan Belanja Konsumsi dengan Fitur Round-Up Micro Infaq & Bukti Transaksi
 */
internal fun AmanahLedgerViewModel.recordExpenseImpl(
    amount: Double,
    expenseAccountId: String,
    fromAccountId: String,
    enableRoundUp: Boolean,
    roundUpStep: Double,
    description: String,
    date: Date,
    receiptAttachment: ReceiptAttachment? = null
) {
    AppDebugLogger.i("AmanahVM", "Mencatat Pengeluaran: Rp ${amount.toLong()} dari akun $fromAccountId ($description)")
    val hijri = HijriCalendarEngine.fromGregorian(date, manualOffsetDays = _uiState.value.selectedHijriOffset)
    val journalId = UUID.randomUUID().toString()

    var roundUpAmount = 0.0
    if (enableRoundUp && roundUpStep > 0.0) {
        val remainder = amount % roundUpStep
        if (remainder > 0.0) {
            roundUpAmount = roundUpStep - remainder
        }
    }

    val lines = mutableListOf(
        // Debit Pengeluaran Belanja
        JournalLine(accountId = expenseAccountId, debit = amount, credit = 0.0),
        // Kredit Kas/Bank (dana terbayar ke merchant)
        JournalLine(accountId = fromAccountId, debit = 0.0, credit = amount)
    )

    if (roundUpAmount > 0.0) {
        // Alokasi selisih pembulatan ke Beban Infaq dan Virtual Infaq Vault (Liability)
        lines.add(JournalLine(accountId = "acc_disbursed", debit = roundUpAmount, credit = 0.0))
        lines.add(JournalLine(accountId = "acc_vault", debit = 0.0, credit = roundUpAmount))
    }

    val fullDesc = if (roundUpAmount > 0.0) {
        "$description (Round-up: Rp ${roundUpAmount.toInt()})"
    } else {
        description
    }

    val entry = JournalEntry(
        id = journalId,
        gregorianDate = date,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = fullDesc,
        transactionType = "EXPENSE",
        lines = lines,
        receiptAttachment = receiptAttachment
    )

    _uiState.update { state ->
        state.copy(journalEntries = listOf(entry) + state.journalEntries)
    }
    persistEntryAsync(entry)

    appStateNotifier.notify(
        title = "Pengeluaran Berhasil Dicatat",
        message = "Belanja Rp ${AmanahFormatters.formatNumber(amount)} tercatat.${if (roundUpAmount > 0) " Round-up Rp ${roundUpAmount.toInt()} masuk vault." else ""}",
        severity = NotificationSeverity.SUCCESS
    )
}

/**
 * Memperbarui transaksi pengeluaran yang sudah ada dengan perhitungan ulang Double-Entry
 */
internal fun AmanahLedgerViewModel.updateExpenseImpl(
    entryId: String,
    amount: Double,
    expenseAccountId: String,
    fromAccountId: String,
    enableRoundUp: Boolean,
    roundUpStep: Double,
    description: String,
    date: Date,
    receiptAttachment: ReceiptAttachment? = null
) {
    val hijri = HijriCalendarEngine.fromGregorian(date, manualOffsetDays = _uiState.value.selectedHijriOffset)

    var roundUpAmount = 0.0
    if (enableRoundUp && roundUpStep > 0.0) {
        val remainder = amount % roundUpStep
        if (remainder > 0.0) {
            roundUpAmount = roundUpStep - remainder
        }
    }

    val lines = mutableListOf(
        JournalLine(accountId = expenseAccountId, debit = amount, credit = 0.0),
        JournalLine(accountId = fromAccountId, debit = 0.0, credit = amount)
    )

    if (roundUpAmount > 0.0) {
        lines.add(JournalLine(accountId = "acc_disbursed", debit = roundUpAmount, credit = 0.0))
        lines.add(JournalLine(accountId = "acc_vault", debit = 0.0, credit = roundUpAmount))
    }

    // Clean any existing "(Round-up: ...)" tag in desc
    val cleanDesc = description.replace(Regex("""\s*\(Round-up:.*?\)$"""), "")
    val fullDesc = if (roundUpAmount > 0.0) {
        "$cleanDesc (Round-up: Rp ${roundUpAmount.toInt()})"
    } else {
        cleanDesc
    }

    val updatedEntry = JournalEntry(
        id = entryId,
        gregorianDate = date,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = fullDesc,
        transactionType = "EXPENSE",
        lines = lines,
        receiptAttachment = receiptAttachment
    )

    _uiState.update { state ->
        val updatedList = state.journalEntries.map {
            if (it.id == entryId) updatedEntry else it
        }
        state.copy(journalEntries = updatedList)
    }
    persistEntryAsync(updatedEntry)
    AppDebugLogger.i("AmanahVM", "Memperbarui Pengeluaran: Rp ${amount.toLong()} (ID: $entryId, '$cleanDesc')")

    appStateNotifier.notify(
        title = "Pengeluaran Diperbarui",
        message = "Catatan pengeluaran '$cleanDesc' telah berhasil diubah.",
        severity = NotificationSeverity.SUCCESS
    )
}

/**
 * Memperbarui transaksi khusus (TRANSFER, INFAQ_PAYOUT, ZAKAT, INFAQ_SEDEKAH, QARDH, dll.)
 * termasuk catatan historis lama tanpa merusak struktur pasangan akun double-entry.
 */
internal fun AmanahLedgerViewModel.updateSpecialJournalEntryImpl(
    entryId: String,
    newAmount: Double,
    newDescription: String,
    newDate: Date,
    receiptAttachment: ReceiptAttachment? = null
) {
    val target = _uiState.value.journalEntries.firstOrNull { it.id == entryId } ?: return
    val hijri = HijriCalendarEngine.fromGregorian(newDate, manualOffsetDays = _uiState.value.selectedHijriOffset)
    val cleanDesc = newDescription.trim().ifBlank { target.description }
    val cleanNewAmount = kotlin.math.round(newAmount)
    val oldTotalDebit = target.lines.sumOf { it.debit }
    val updatedLines = if (cleanNewAmount > 0.0 && oldTotalDebit > 0.0) {
        val ratio = cleanNewAmount / oldTotalDebit
        val debitIndices = target.lines.indices.filter { target.lines[it].debit > 0.0 }
        val creditIndices = target.lines.indices.filter { target.lines[it].credit > 0.0 }

        val newDebits = DoubleArray(target.lines.size)
        var runningDebit = 0.0
        debitIndices.forEachIndexed { pos, lineIdx ->
            if (pos == debitIndices.lastIndex) {
                newDebits[lineIdx] = (cleanNewAmount - runningDebit).coerceAtLeast(0.0)
            } else {
                val remaining = (cleanNewAmount - runningDebit).coerceAtLeast(0.0)
                val scaled = kotlin.math.round(target.lines[lineIdx].debit * ratio).coerceIn(0.0, remaining)
                newDebits[lineIdx] = scaled
                runningDebit += scaled
            }
        }

        val newCredits = DoubleArray(target.lines.size)
        var runningCredit = 0.0
        creditIndices.forEachIndexed { pos, lineIdx ->
            if (pos == creditIndices.lastIndex) {
                newCredits[lineIdx] = (cleanNewAmount - runningCredit).coerceAtLeast(0.0)
            } else {
                val remaining = (cleanNewAmount - runningCredit).coerceAtLeast(0.0)
                val scaled = kotlin.math.round(target.lines[lineIdx].credit * ratio).coerceIn(0.0, remaining)
                newCredits[lineIdx] = scaled
                runningCredit += scaled
            }
        }

        target.lines.mapIndexed { idx, line ->
            line.copy(debit = newDebits[idx], credit = newCredits[idx])
        }
    } else {
        target.lines
    }

    val updatedEntry = target.copy(
        gregorianDate = newDate,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = cleanDesc,
        lines = updatedLines,
        receiptAttachment = receiptAttachment
    )

    var updatedDistRecord: InfaqDistributionRecord? = null
    _uiState.update { state ->
        val updatedEntries = state.journalEntries.map {
            if (it.id == entryId) updatedEntry else it
        }
        val updatedDistributions = if (target.transactionType == "INFAQ_PAYOUT") {
            state.infaqDistributions.map { dist ->
                if (dist.linkedJournalEntryId == entryId || "j_${dist.id}" == entryId || dist.id == entryId) {
                    val synced = dist.copy(
                        amount = if (newAmount > 0.0) newAmount else dist.amount,
                        distributionDate = newDate,
                        hijriDateString = "${hijri.day} ${hijri.monthName} ${hijri.year} H",
                        notes = if (dist.notes.isBlank()) cleanDesc else dist.notes,
                        linkedJournalEntryId = dist.linkedJournalEntryId.ifBlank { entryId }
                    )
                    updatedDistRecord = synced
                    synced
                } else {
                    dist
                }
            }
        } else {
            state.infaqDistributions
        }
        state.copy(
            journalEntries = updatedEntries,
            infaqDistributions = updatedDistributions
        )
    }
    persistEntryAsync(updatedEntry)
    updatedDistRecord?.let { rec ->
        viewModelScope.launch(Dispatchers.IO) {
            repository?.saveInfaqDistribution(rec)
        }
    }

    AppDebugLogger.i("AmanahVM", "Memperbarui Transaksi Khusus (${target.transactionType}): Rp ${newAmount.toLong()} (ID: $entryId, '$cleanDesc')")
    appStateNotifier.notify(
        title = "Catatan Transaksi Diperbarui",
        message = "Perubahan catatan '$cleanDesc' berhasil disimpan & disinkronkan.",
        severity = NotificationSeverity.SUCCESS
    )
}

/**
 * Menghapus transaksi jurnal dan memulihkan saldo/posisi neraca
 */
internal fun AmanahLedgerViewModel.deleteJournalEntryImpl(entryId: String) {
    val target = _uiState.value.journalEntries.firstOrNull { it.id == entryId } ?: return
    AppDebugLogger.w("AmanahVM", "Menghapus Transaksi Jurnal ID: $entryId (${target.description})")

    val matchedDistIds = if (target.transactionType == "INFAQ_PAYOUT") {
        _uiState.value.infaqDistributions
            .filter { it.linkedJournalEntryId == entryId || "j_${it.id}" == entryId || it.id == entryId }
            .map { it.id }
    } else {
        emptyList()
    }

    _uiState.update { state ->
        // If it was an infaq distribution, also remove from infaqDistributions list
        val updatedDistributions = if (target.transactionType == "INFAQ_PAYOUT") {
            state.infaqDistributions.filterNot {
                it.linkedJournalEntryId == entryId || "j_${it.id}" == entryId || it.id == entryId
            }
        } else {
            state.infaqDistributions
        }

        // Jika transaksi ini terhubung dengan cicilan Qardh, pulihkan saldo sisa dan status akad
        var qardhRestored: QardhRecord? = null
        val updatedQardhRecords = state.qardhRecords.map { q ->
            val linkedInstallment = q.installments.firstOrNull { it.linkedJournalEntryId == entryId }
            if (linkedInstallment != null) {
                val restoredRemaining = (q.remainingAmount + linkedInstallment.amount).coerceAtMost(q.totalAmount)
                val restoredStatus = if (restoredRemaining >= q.totalAmount) QardhStatus.AKTIF else QardhStatus.SEBAGIAN_LUNAS
                val restoredQ = q.copy(
                    remainingAmount = restoredRemaining,
                    status = restoredStatus,
                    installments = q.installments.filterNot { it.id == linkedInstallment.id }
                )
                qardhRestored = restoredQ
                restoredQ
            } else {
                q
            }
        }
        if (qardhRestored != null) {
            persistQardhAsync(qardhRestored!!)
        }

        state.copy(
            journalEntries = state.journalEntries.filterNot { it.id == entryId },
            infaqDistributions = updatedDistributions,
            qardhRecords = updatedQardhRecords
        )
    }
    deleteEntryAsync(entryId)
    if (target.receiptAttachment?.imagePath != null) {
        ReceiptImageStorage.deleteImageFile(target.receiptAttachment.imagePath)
    }
    if (target.transactionType == "INFAQ_PAYOUT") {
        viewModelScope.launch(Dispatchers.IO) {
            matchedDistIds.forEach { repository?.deleteInfaqDistribution(it) }
            val distId = if (entryId.startsWith("j_")) entryId.removePrefix("j_") else entryId
            repository?.deleteInfaqDistribution(distId)
            repository?.deleteInfaqDistribution(entryId)
        }
    }

    appStateNotifier.notify(
        title = "Transaksi Dihapus",
        message = "Transaksi '${target.description}' telah dihapus dari buku besar syariah.",
        severity = NotificationSeverity.INFO
    )
}

@androidx.compose.runtime.Immutable
data class DeletedJournalSnapshot(
    val entry: JournalEntry,
    val removedDistributions: List<InfaqDistributionRecord>,
    val previousQardhRecords: List<QardhRecord>
)

/**
 * Menghapus transaksi jurnal dengan menyimpan snapshot untuk fitur Urungkan (Undo) via Snackbar.
 */
internal fun AmanahLedgerViewModel.deleteJournalEntryWithUndoSnapshotImpl(entryId: String): DeletedJournalSnapshot? {
    val stateSnapshot = _uiState.value
    val target = stateSnapshot.journalEntries.firstOrNull { it.id == entryId } ?: return null
    AppDebugLogger.w("AmanahVM", "Menghapus Transaksi Jurnal (Undo-ready) ID: $entryId (${target.description})")

    val removedDistributions = if (target.transactionType == "INFAQ_PAYOUT") {
        stateSnapshot.infaqDistributions.filter {
            it.linkedJournalEntryId == entryId || "j_${it.id}" == entryId || it.id == entryId
        }
    } else {
        emptyList()
    }
    val previousQardhRecords = stateSnapshot.qardhRecords.filter { q ->
        q.installments.any { it.linkedJournalEntryId == entryId }
    }

    _uiState.update { state ->
        val updatedDistributions = if (target.transactionType == "INFAQ_PAYOUT") {
            state.infaqDistributions.filterNot {
                it.linkedJournalEntryId == entryId || "j_${it.id}" == entryId || it.id == entryId
            }
        } else {
            state.infaqDistributions
        }

        var qardhRestored: QardhRecord? = null
        val updatedQardhRecords = state.qardhRecords.map { q ->
            val linkedInstallment = q.installments.firstOrNull { it.linkedJournalEntryId == entryId }
            if (linkedInstallment != null) {
                val restoredRemaining = (q.remainingAmount + linkedInstallment.amount).coerceAtMost(q.totalAmount)
                val restoredStatus = if (restoredRemaining >= q.totalAmount) QardhStatus.AKTIF else QardhStatus.SEBAGIAN_LUNAS
                val restoredQ = q.copy(
                    remainingAmount = restoredRemaining,
                    status = restoredStatus,
                    installments = q.installments.filterNot { it.id == linkedInstallment.id }
                )
                qardhRestored = restoredQ
                restoredQ
            } else {
                q
            }
        }
        if (qardhRestored != null) {
            persistQardhAsync(qardhRestored!!)
        }

        state.copy(
            journalEntries = state.journalEntries.filterNot { it.id == entryId },
            infaqDistributions = updatedDistributions,
            qardhRecords = updatedQardhRecords
        )
    }

    deleteEntryAsync(entryId)
    if (target.transactionType == "INFAQ_PAYOUT") {
        viewModelScope.launch(Dispatchers.IO) {
            removedDistributions.forEach { repository?.deleteInfaqDistribution(it.id) }
            val distId = if (entryId.startsWith("j_")) entryId.removePrefix("j_") else entryId
            repository?.deleteInfaqDistribution(distId)
            repository?.deleteInfaqDistribution(entryId)
        }
    }

    return DeletedJournalSnapshot(
        entry = target,
        removedDistributions = removedDistributions,
        previousQardhRecords = previousQardhRecords
    )
}

/**
 * Memulihkan kembali transaksi jurnal dari snapshot Undo.
 */
internal fun AmanahLedgerViewModel.restoreDeletedJournalSnapshotImpl(snapshot: DeletedJournalSnapshot) {
    val restoredEntry = snapshot.entry
    _uiState.update { state ->
        val entries = if (state.journalEntries.any { it.id == restoredEntry.id }) {
            state.journalEntries
        } else {
            (listOf(restoredEntry) + state.journalEntries).sortedByDescending { it.gregorianDate.time }
        }

        val existingDistIds = state.infaqDistributions.map { it.id }.toSet()
        val restoredDistributions = (snapshot.removedDistributions.filterNot { it.id in existingDistIds } + state.infaqDistributions)

        val prevQardhMap = snapshot.previousQardhRecords.associateBy { it.id }
        val restoredQardh = state.qardhRecords.map { q -> prevQardhMap[q.id] ?: q }

        state.copy(
            journalEntries = entries,
            infaqDistributions = restoredDistributions,
            qardhRecords = restoredQardh
        )
    }

    persistEntryAsync(restoredEntry)
    snapshot.previousQardhRecords.forEach { persistQardhAsync(it) }
    if (snapshot.removedDistributions.isNotEmpty()) {
        viewModelScope.launch(Dispatchers.IO) {
            snapshot.removedDistributions.forEach { repository?.saveInfaqDistribution(it) }
        }
    }

    appStateNotifier.notify(
        title = "Transaksi Dipulihkan",
        message = "Catatan '${restoredEntry.description}' berhasil dikembalikan ke buku besar.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.getJournalEntryImpl(entryId: String): JournalEntry? {
    return _uiState.value.journalEntries.firstOrNull { it.id == entryId }
}

/**
 * Skalabilitas Memori: Aliran data transaksi terpaginasi (limit & offset) dari Room DB
 */
internal fun AmanahLedgerViewModel.getPagedJournalEntriesImpl(limit: Int, offset: Int): Flow<List<JournalEntry>> {
    val repo = repository
    return if (repo != null) {
        repo.getPagedTransactionsFlow(limit, offset)
    } else {
        flowOf(_uiState.value.journalEntries.drop(offset).take(limit))
    }
}

internal suspend fun AmanahLedgerViewModel.fetchPagedEntriesImpl(limit: Int, offset: Int): List<JournalEntry> {
    val repo = repository
    return if (repo != null) {
        repo.getPagedTransactions(limit, offset)
    } else {
        _uiState.value.journalEntries.drop(offset).take(limit)
    }
}

internal suspend fun AmanahLedgerViewModel.getTotalEntriesCountImpl(): Int {
    val repo = repository
    return repo?.getTransactionsCount() ?: _uiState.value.journalEntries.size
}

internal fun AmanahLedgerViewModel.loadMoreTransactionsImpl(step: Int = 50) {
    _uiState.update { state ->
        state.copy(transactionDisplayLimit = state.transactionDisplayLimit + step)
    }
}

internal fun AmanahLedgerViewModel.updateTransactionDraftImpl(draft: TransactionDraftState) {
    _transactionDraft.value = draft
}

internal fun AmanahLedgerViewModel.clearTransactionDraftImpl() {
    _transactionDraft.value = TransactionDraftState()
}

internal fun AmanahLedgerViewModel.addNewAssetAccountImpl(name: String, code: String = "", description: String = ""): String {
    val sanitizedId = "acc_custom_" + UUID.randomUUID().toString().take(8)
    val generatedCode = if (code.isNotBlank()) code.trim() else "109.${System.currentTimeMillis() % 1000}"
    val newAccount = Account(
        id = sanitizedId,
        code = generatedCode,
        name = name.trim(),
        category = AccountCategory.ASSET,
        description = if (description.isNotBlank()) description.trim() else "Akun buku besar aset mandiri"
    )
    _uiState.update { state ->
        if (state.accounts.any { it.id == sanitizedId }) state
        else state.copy(accounts = state.accounts + newAccount)
    }
    persistCustomAccountsAsync()
    return sanitizedId
}

internal fun AmanahLedgerViewModel.persistCustomAccountsAsync() {
    viewModelScope.launch(Dispatchers.IO) {
        try {
            val db = roomDatabase ?: return@launch
            val customAccounts = _uiState.value.accounts.filter { it.id.startsWith("acc_custom_") }
            val jsonArr = JSONArray()
            for (acc in customAccounts) {
                val obj = JSONObject()
                obj.put("id", acc.id)
                obj.put("code", acc.code)
                obj.put("name", acc.name)
                obj.put("description", acc.description)
                jsonArr.put(obj)
            }
            db.settingsDao().insertOrUpdate(SettingsEntity("custom_asset_accounts", jsonArr.toString()))
            db.doubleEntryLedgerDao().upsertAccounts(customAccounts.map { DoubleEntryMappers.toEntity(it) })
        } catch (e: Exception) {
            AppDebugLogger.w("AmanahWallet", "Gagal menyimpan akun kustom: ${e.message}")
        }
    }
}

internal fun AmanahLedgerViewModel.toggleExpenseCategoryVisibilityImpl(accountId: String) {
    val currentDisabled = _uiState.value.disabledExpenseAccountIds
    val isCurrentlyDisabled = accountId in currentDisabled
    val allExpense = _uiState.value.accounts.filter { it.category == AccountCategory.EXPENSE }

    if (!isCurrentlyDisabled) {
        val visibleCount = allExpense.count { it.id !in currentDisabled }
        if (visibleCount <= 1) {
            appStateNotifier.notify(
                title = "Batas Minimal Kategori",
                message = "Minimal harus ada 1 kategori pengeluaran yang aktif.",
                severity = NotificationSeverity.WARNING
            )
            return
        }
        val newDisabled = currentDisabled + accountId
        _uiState.update { it.copy(disabledExpenseAccountIds = newDisabled) }
    } else {
        val newDisabled = currentDisabled - accountId
        _uiState.update { it.copy(disabledExpenseAccountIds = newDisabled) }
    }
    persistDisabledExpenseAccountsAsync()
}

internal fun AmanahLedgerViewModel.setExpenseCategoryVisibilityImpl(accountId: String, isVisible: Boolean) {
    val currentDisabled = _uiState.value.disabledExpenseAccountIds
    val allExpense = _uiState.value.accounts.filter { it.category == AccountCategory.EXPENSE }
    if (!isVisible) {
        val visibleCount = allExpense.count { it.id !in currentDisabled }
        if (visibleCount <= 1) {
            appStateNotifier.notify(
                title = "Batas Minimal Kategori",
                message = "Minimal harus ada 1 kategori pengeluaran yang aktif.",
                severity = NotificationSeverity.WARNING
            )
            return
        }
        _uiState.update { it.copy(disabledExpenseAccountIds = currentDisabled + accountId) }
    } else {
        _uiState.update { it.copy(disabledExpenseAccountIds = currentDisabled - accountId) }
    }
    persistDisabledExpenseAccountsAsync()
}

internal fun AmanahLedgerViewModel.applyExpenseCategoryPresetImpl(preset: ExpenseCategoryPreset) {
    val allExpense = _uiState.value.accounts.filter { it.category == AccountCategory.EXPENSE }
    val newDisabled = when (preset) {
        ExpenseCategoryPreset.MINIMAL -> {
            val keepVisible = setOf("acc_living", "acc_transport", "acc_utility", "acc_other_exp")
            allExpense.map { it.id }.filterNot { it in keepVisible || it.startsWith("acc_custom_exp_") }.toSet()
        }
        ExpenseCategoryPreset.FAMILY -> {
            val keepVisible = setOf("acc_living", "acc_transport", "acc_utility", "acc_education", "acc_health", "acc_other_exp")
            allExpense.map { it.id }.filterNot { it in keepVisible || it.startsWith("acc_custom_exp_") }.toSet()
        }
        ExpenseCategoryPreset.FULL -> {
            emptySet()
        }
    }
    _uiState.update { it.copy(disabledExpenseAccountIds = newDisabled) }
    persistDisabledExpenseAccountsAsync()
    appStateNotifier.notify(
        title = "Preset Kategori Diterapkan",
        message = "Preset ${preset.title} berhasil diaktifkan.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.addNewExpenseAccountImpl(name: String, description: String = ""): String {
    val trimmed = name.trim()
    if (trimmed.isBlank()) return ""
    val sanitizedId = "acc_custom_exp_" + UUID.randomUUID().toString().take(8)
    val generatedCode = "509.${System.currentTimeMillis() % 1000}"
    val newAccount = Account(
        id = sanitizedId,
        code = generatedCode,
        name = trimmed,
        category = AccountCategory.EXPENSE,
        description = if (description.isNotBlank()) description.trim() else "Kategori pengeluaran kustom mandiri",
        isCustom = true
    )
    _uiState.update { state ->
        if (state.accounts.any { it.id == sanitizedId }) state
        else state.copy(
            accounts = state.accounts + newAccount,
            disabledExpenseAccountIds = state.disabledExpenseAccountIds - sanitizedId
        )
    }
    persistCustomExpenseAccountsAsync()
    appStateNotifier.notify(
        title = "Kategori Baru Ditambahkan",
        message = "Kategori pengeluaran '$trimmed' siap digunakan.",
        severity = NotificationSeverity.INFO
    )
    return sanitizedId
}

internal fun AmanahLedgerViewModel.deleteCustomExpenseCategoryImpl(accountId: String) {
    val target = _uiState.value.accounts.firstOrNull { it.id == accountId }
    if (target == null || (!target.isCustom && !target.id.startsWith("acc_custom_exp_"))) {
        return
    }
    _uiState.update { state ->
        state.copy(
            accounts = state.accounts.filterNot { it.id == accountId },
            disabledExpenseAccountIds = state.disabledExpenseAccountIds - accountId
        )
    }
    persistCustomExpenseAccountsAsync()
    persistDisabledExpenseAccountsAsync()
    viewModelScope.launch(Dispatchers.IO) {
        try {
            roomDatabase?.doubleEntryLedgerDao()?.setAccountActive(accountId, false)
        } catch (_: Exception) {}
    }
    appStateNotifier.notify(
        title = "Kategori Dihapus",
        message = "Kategori '${target.name}' telah dihapus.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.resetExpenseCategoriesToDefaultImpl() {
    _uiState.update { it.copy(disabledExpenseAccountIds = emptySet()) }
    persistDisabledExpenseAccountsAsync()
    appStateNotifier.notify(
        title = "Kategori Direset",
        message = "Seluruh kategori pengeluaran bawaan kembali ditampilkan.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.persistDisabledExpenseAccountsAsync() {
    viewModelScope.launch(Dispatchers.IO) {
        try {
            val db = roomDatabase ?: return@launch
            val jsonArr = JSONArray()
            for (id in _uiState.value.disabledExpenseAccountIds) {
                jsonArr.put(id)
            }
            db.settingsDao().insertOrUpdate(SettingsEntity("disabled_expense_account_ids", jsonArr.toString()))
        } catch (e: Exception) {
            AppDebugLogger.w("AmanahExpense", "Gagal menyimpan konfigurasi kategori: ${e.message}")
        }
    }
}

internal fun AmanahLedgerViewModel.persistCustomExpenseAccountsAsync() {
    viewModelScope.launch(Dispatchers.IO) {
        try {
            val db = roomDatabase ?: return@launch
            val customExpense = _uiState.value.accounts.filter {
                it.category == AccountCategory.EXPENSE && (it.isCustom || it.id.startsWith("acc_custom_exp_"))
            }
            val jsonArr = JSONArray()
            for (acc in customExpense) {
                val obj = JSONObject()
                obj.put("id", acc.id)
                obj.put("code", acc.code)
                obj.put("name", acc.name)
                obj.put("description", acc.description)
                jsonArr.put(obj)
            }
            db.settingsDao().insertOrUpdate(SettingsEntity("custom_expense_accounts", jsonArr.toString()))
            db.doubleEntryLedgerDao().upsertAccounts(customExpense.map { DoubleEntryMappers.toEntity(it) })
        } catch (e: Exception) {
            AppDebugLogger.w("AmanahExpense", "Gagal menyimpan kategori kustom: ${e.message}")
        }
    }
}

data class SplitCategoryAllocation(
    val accountId: String,
    val amount: Double
)

/**
 * Pencatatan satu pengeluaran yang dipecah ke beberapa kategori akuntansi secara sekaligus
 * dalam satu Jurnal Berpasangan yang seimbang (Total Debit == Total Kredit).
 */
internal fun AmanahLedgerViewModel.recordSplitExpenseImpl(
    allocations: List<SplitCategoryAllocation>,
    fromAccountId: String,
    enableRoundUp: Boolean,
    roundUpStep: Double,
    description: String,
    date: Date,
    receiptAttachment: ReceiptAttachment? = null
) {
    val validParts = allocations.filter { it.amount > 0.0 }
    if (validParts.isEmpty()) return

    val totalAmount = validParts.sumOf { it.amount }
    val hijri = HijriCalendarEngine.fromGregorian(date, manualOffsetDays = _uiState.value.selectedHijriOffset)
    val journalId = UUID.randomUUID().toString()

    var roundUpAmount = 0.0
    if (enableRoundUp && roundUpStep > 0.0) {
        val remainder = totalAmount % roundUpStep
        if (remainder > 0.0) {
            roundUpAmount = roundUpStep - remainder
        }
    }

    val lines = mutableListOf<JournalLine>()
    // Debit masing-masing pos pengeluaran yang di-split
    for (part in validParts) {
        lines.add(JournalLine(accountId = part.accountId, debit = part.amount, credit = 0.0))
    }
    // Kredit tunggal dari dompet / rekening kas
    lines.add(JournalLine(accountId = fromAccountId, debit = 0.0, credit = totalAmount))

    if (roundUpAmount > 0.0) {
        lines.add(JournalLine(accountId = "acc_disbursed", debit = roundUpAmount, credit = 0.0))
        lines.add(JournalLine(accountId = "acc_vault", debit = 0.0, credit = roundUpAmount))
    }

    val categorySummary = validParts.mapNotNull { _uiState.value.getAccount(it.accountId)?.name }
        .distinct()
        .joinToString(" + ")
    val baseDesc = description.ifBlank { "Belanja Split ($categorySummary)" }
    val fullDesc = if (roundUpAmount > 0.0) {
        "$baseDesc [Split ${validParts.size} pos] (Round-up: Rp ${roundUpAmount.toInt()})"
    } else {
        "$baseDesc [Split ${validParts.size} pos]"
    }

    val entry = JournalEntry(
        id = journalId,
        gregorianDate = date,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = fullDesc,
        transactionType = "EXPENSE",
        lines = lines,
        receiptAttachment = receiptAttachment
    )

    _uiState.update { state ->
        state.copy(journalEntries = listOf(entry) + state.journalEntries)
    }
    persistEntryAsync(entry)

    appStateNotifier.notify(
        title = "Transaksi Split Tersimpan",
        message = "Belanja Rp ${AmanahFormatters.formatNumber(totalAmount)} dibagi ke ${validParts.size} kategori.${if (roundUpAmount > 0) " Round-up Rp ${roundUpAmount.toInt()} masuk vault." else ""}",
        severity = NotificationSeverity.SUCCESS
    )
}

/**
 * Mengimpor sekumpulan JournalEntry hasil pemetaan CSV Bank/E-Wallet secara batch.
 */
internal fun AmanahLedgerViewModel.importBatchJournalEntriesImpl(entries: List<JournalEntry>): Int {
    if (entries.isEmpty()) return 0
    _uiState.update { state ->
        val merged = (entries + state.journalEntries)
            .distinctBy { it.id }
            .sortedByDescending { it.gregorianDate.time }
        state.copy(journalEntries = merged)
    }
    entries.forEach { persistEntryAsync(it) }
    appStateNotifier.notify(
        title = "Impor CSV Selesai",
        message = "${entries.size} transaksi mutasi rekening berhasil dibukukan ke jurnal berpasangan.",
        severity = NotificationSeverity.SUCCESS
    )
    return entries.size
}

