package com.example.core.state

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.budget.BudgetAllocation
import com.example.core.budget.BudgetCapSuggestion
import com.example.core.budget.FinancialGoalMode
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.calendar.HijriDate
import com.example.core.database.EntityMappers
import com.example.core.debug.AppDebugLogger
import com.example.core.infaq.AsnafCategory
import com.example.core.infaq.HijriVaultMonthTracker
import com.example.core.infaq.InfaqDistributionRecord
import com.example.core.infaq.InfaqRule
import com.example.core.infaq.InfaqVaultReminderConfig
import com.example.core.infaq.SedekahSubuhState
import com.example.core.infaq.SedekahSubuhStreakEngine
import com.example.core.notification.AmanahNotificationConfig
import com.example.core.notification.NotificationCategoryType
import com.example.core.qardh.QardhStatus
import com.example.core.qardh.QardhType
import com.example.core.receipt.ReceiptAttachment
import com.example.core.receipt.ReceiptImageStorage
import com.example.core.rezeki.RezekiCategory
import com.example.core.rezeki.RezekiInfaqAction
import com.example.core.rezeki.RezekiNonTunaiRecord
import com.example.core.scheduler.RecurringTransaction
import com.example.core.scheduler.RecurringType
import com.example.core.shariah.HaulCalculationMethod
import com.example.core.util.AmanahFormatters
import com.example.core.worker.AmanahReminderWorker
import com.example.core.worker.InfaqVaultReminderWorker
import com.example.core.zakat.ZakatFitrahDependent
import com.example.core.zakat.ZakatFitrahFamilyCalculation
import com.example.core.zakat.ZakatMaalCalculation
import com.example.core.zakat.ZakatPerniagaanCalculation
import com.example.core.zakat.ZakatProfesiCalculation
import com.example.core.zakat.ZakatRikazCalculation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.UUID

/**
 * Operasi Virtual Infaq Vault (penyaluran & CRUD), Tathhir, Audit Syariah, Sedekah Subuh,
 * Rezeki Non-Tunai, Anggaran & Aturan Infaq, Transaksi Rutin, Harga Emas, Zakat Hub, dan Notifikasi.
 */
internal fun AmanahLedgerViewModel.disburseInfaqImpl(
    amount: Double,
    fromAccountId: String,
    mustahiqDescription: String,
    date: Date = Date(),
    asnafCategory: AsnafCategory = AsnafCategory.UMUM,
    programName: String = "Penyaluran Infaq",
    notes: String = ""
) {
    disburseInfaqWithDetails(
        amount = amount,
        fromAccountId = fromAccountId,
        recipientName = mustahiqDescription,
        asnafCategory = asnafCategory,
        programName = programName,
        notes = notes,
        date = date
    )
}

internal fun AmanahLedgerViewModel.disburseInfaqWithDetailsImpl(
    amount: Double,
    fromAccountId: String,
    recipientName: String,
    asnafCategory: AsnafCategory = AsnafCategory.UMUM,
    programName: String = "Penyaluran Infaq Mandiri",
    notes: String = "",
    date: Date = Date(),
    explicitHijriDate: HijriDate? = null
) {
    val cleanAmount = kotlin.math.round(amount)
    if (cleanAmount <= 0.0) {
        appStateNotifier.notify(
            title = "Gagal Menyalurkan Infaq",
            message = "Nominal penyaluran harus lebih besar dari Rp 0.",
            severity = NotificationSeverity.WARNING
        )
        return
    }

    val currentVaultBalance = _uiState.value.virtualInfaqVaultBalance
    val vaultPortion = minOf(cleanAmount, maxOf(0.0, currentVaultBalance))
    val extraSedekah = maxOf(0.0, cleanAmount - vaultPortion)

    // Resolusi dompet riil: pastikan akun kas/bank/dompet digital riil yang dipotong
    val realWallet = _uiState.value.getWallet(fromAccountId)
    val resolvedAssetAccountId = realWallet?.linkedAccountId ?: fromAccountId

    val hijri = explicitHijriDate ?: HijriCalendarEngine.fromGregorian(
        date = date,
        manualOffsetDays = _uiState.value.selectedHijriOffset
    )
    val journalId = UUID.randomUUID().toString()
    val distId = "dist_${UUID.randomUUID().toString().take(8)}"
    val receiptNo = "INV-VAULT-${AmanahFormatters.formatCompactYmd(date)}-${(1000..9999).random()}"

    val lines = mutableListOf<JournalLine>()
    if (vaultPortion > 0.0) {
        // 1. Debit Virtual Vault (Kewajiban amanah terlaksana & lunas)
        lines.add(JournalLine(accountId = "acc_vault", debit = vaultPortion, credit = 0.0))
    }
    if (extraSedekah > 0.0) {
        // 2. Debit Penyaluran Sedekah Ekstra (Tabarru' sukarela melebihi kewajiban vault)
        lines.add(JournalLine(accountId = "acc_disbursed", debit = extraSedekah, credit = 0.0))
    }
    // 3. Kredit Kas/Bank/Dompet Digital riil (Uang fisik benar-benar keluar dari rekening dompet riil pengguna)
    lines.add(JournalLine(accountId = resolvedAssetAccountId, debit = 0.0, credit = cleanAmount))

    val periodTarget = HijriVaultMonthTracker.parsePeriodTag(notes)
    val periodDescTag = if (periodTarget != null) {
        " ${HijriVaultMonthTracker.formatPeriodTag(periodTarget.first, periodTarget.second)}"
    } else ""
    val descExtraTag = if (extraSedekah > 0.0) {
        " [Sedekah Ekstra: Rp ${AmanahFormatters.formatNumber(extraSedekah.toLong())}]"
    } else ""

    val entry = JournalEntry(
        id = journalId,
        gregorianDate = date,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = "Penyaluran Infaq: $recipientName (${asnafCategory.displayName})$periodDescTag$descExtraTag",
        transactionType = "INFAQ_PAYOUT",
        lines = lines
    )

    val cleanBaseNotes = notes.replace(Regex("""\s*\[Sedekah Ekstra:[^\]]*\]"""), "").trim()
    val updatedNotes = if (extraSedekah > 0.0) {
        val tag = "[Sedekah Ekstra: Rp ${AmanahFormatters.formatNumber(extraSedekah.toLong())}]"
        if (cleanBaseNotes.isNotBlank()) "$cleanBaseNotes $tag" else tag
    } else {
        cleanBaseNotes
    }

    val distRecord = InfaqDistributionRecord(
        id = distId,
        amount = cleanAmount,
        recipientName = recipientName,
        asnafCategory = asnafCategory,
        distributionDate = date,
        hijriDateString = "${hijri.day} ${hijri.monthName} ${hijri.year} H",
        sourceAccountId = resolvedAssetAccountId,
        programName = programName.ifBlank { "Penyaluran Tabarru'" },
        receiptNumber = receiptNo,
        notes = updatedNotes,
        isVerified = true,
        linkedJournalEntryId = journalId
    )

    _uiState.update { state ->
        state.copy(
            journalEntries = listOf(entry) + state.journalEntries,
            infaqDistributions = listOf(distRecord) + state.infaqDistributions
        )
    }
    persistEntryAsync(entry)
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveInfaqDistribution(distRecord)
    }
    AppDebugLogger.i("AmanahInfaq", "Penyaluran Infaq: Rp ${cleanAmount.toLong()} (Vault: ${vaultPortion.toLong()}, Sedekah Ekstra: ${extraSedekah.toLong()}) ke $recipientName via $resolvedAssetAccountId")

    val notifyMsg = if (extraSedekah > 0.0) {
        "Dana Rp ${AmanahFormatters.formatNumber(cleanAmount)} disalurkan ke $recipientName (Vault: Rp ${AmanahFormatters.formatNumber(vaultPortion.toLong())} + Sedekah Ekstra: Rp ${AmanahFormatters.formatNumber(extraSedekah.toLong())})"
    } else {
        "Dana Rp ${AmanahFormatters.formatNumber(cleanAmount)} disalurkan ke $recipientName (${asnafCategory.displayName})"
    }

    appStateNotifier.notify(
        title = "Penyaluran Infaq Berhasil",
        message = notifyMsg,
        severity = NotificationSeverity.SUCCESS
    )
}

/**
 * Resolusi relasi antara InfaqDistributionRecord dan JournalEntry di buku besar.
 */
internal fun AmanahLedgerViewModel.findLinkedJournalEntryForDistribution(
    record: InfaqDistributionRecord,
    entries: List<JournalEntry>
): JournalEntry? {
    if (record.linkedJournalEntryId.isNotBlank()) {
        entries.firstOrNull { it.id == record.linkedJournalEntryId }?.let { return it }
    }
    entries.firstOrNull { it.id == "j_${record.id}" || it.id == record.id }?.let { return it }

    return entries
        .filter {
            it.transactionType == "INFAQ_PAYOUT" &&
                kotlin.math.abs(it.totalDebit - record.amount) < 1.0 &&
                it.description.contains(record.recipientName, ignoreCase = true)
        }
        .minByOrNull { kotlin.math.abs(it.gregorianDate.time - record.distributionDate.time) }
}

/**
 * Memperbarui catatan penyaluran Infaq Vault (CRUD Update), termasuk mengoreksi bulan/tanggal
 * Hijriyah & Masehi apabila terjadi kesalahan input waktu (mis. Jumadil Akhir -> Jumadil Awwal).
 */
internal fun AmanahLedgerViewModel.updateInfaqDistributionRecordImpl(
    recordId: String,
    amount: Double,
    fromAccountId: String,
    recipientName: String,
    asnafCategory: AsnafCategory,
    programName: String,
    notes: String,
    distributionDate: Date,
    explicitHijriDate: HijriDate? = null
) {
    val cleanAmount = kotlin.math.round(amount)
    if (cleanAmount <= 0.0) {
        appStateNotifier.notify(
            title = "Nominal Tidak Valid",
            message = "Nominal penyaluran harus lebih besar dari Rp 0.",
            severity = NotificationSeverity.WARNING
        )
        return
    }

    val currentState = _uiState.value
    val existingRecord = currentState.infaqDistributions.firstOrNull { it.id == recordId } ?: return
    val linkedEntry = findLinkedJournalEntryForDistribution(existingRecord, currentState.journalEntries)

    val hijri = explicitHijriDate ?: HijriCalendarEngine.fromGregorian(
        date = distributionDate,
        manualOffsetDays = currentState.selectedHijriOffset
    )
    val cleanRecipient = recipientName.trim().ifBlank { existingRecord.recipientName }
    val cleanProgram = programName.trim().ifBlank { existingRecord.programName.ifBlank { "Penyaluran Tabarru'" } }
    val realWallet = currentState.getWallet(fromAccountId)
    val resolvedAssetAccountId = realWallet?.linkedAccountId ?: fromAccountId
    val baseNotes = notes.replace(Regex("""\s*\[Sedekah Ekstra:[^\]]*\]"""), "").trim()

    var updatedEntry: JournalEntry? = null
    var finalNotes = baseNotes

    if (linkedEntry != null) {
        val stateWithoutEntry = currentState.copy(
            journalEntries = currentState.journalEntries.filterNot { it.id == linkedEntry.id }
        )
        val isTathhir = existingRecord.id.startsWith("tathhir_") ||
            linkedEntry.lines.any { it.accountId == "acc_syubhat" }
        val isZakat = existingRecord.receiptNumber.startsWith("ZAKAT-") ||
            linkedEntry.description.startsWith("Penyaluran Zakat:")

        val (newLines, newDesc) = when {
            isTathhir -> {
                val syubhatAvail = stateWithoutEntry.quarantineSyubhatBalance.coerceAtLeast(0.0)
                val syubhatUsed = minOf(cleanAmount, syubhatAvail)
                val extraDisbursed = maxOf(0.0, cleanAmount - syubhatUsed)
                val tLines = buildList {
                    if (syubhatUsed > 0.0) {
                        add(JournalLine(accountId = "acc_syubhat", debit = syubhatUsed, credit = 0.0))
                    }
                    if (extraDisbursed > 0.0) {
                        add(JournalLine(accountId = "acc_disbursed", debit = extraDisbursed, credit = 0.0))
                    }
                    add(JournalLine(accountId = resolvedAssetAccountId, debit = 0.0, credit = cleanAmount))
                }
                tLines to "Tathhir Dana Non-Halal: $cleanRecipient"
            }
            isZakat -> {
                val zLines = listOf(
                    JournalLine(accountId = "acc_disbursed", debit = cleanAmount, credit = 0.0),
                    JournalLine(accountId = resolvedAssetAccountId, debit = 0.0, credit = cleanAmount)
                )
                zLines to "Penyaluran Zakat: $cleanProgram - $cleanRecipient (${asnafCategory.displayName})"
            }
            else -> {
                val vaultAvail = stateWithoutEntry.virtualInfaqVaultBalance.coerceAtLeast(0.0)
                val vaultPortion = minOf(cleanAmount, vaultAvail)
                val extraSedekah = maxOf(0.0, cleanAmount - vaultPortion)
                val iLines = mutableListOf<JournalLine>().apply {
                    if (vaultPortion > 0.0) {
                        add(JournalLine(accountId = "acc_vault", debit = vaultPortion, credit = 0.0))
                    }
                    if (extraSedekah > 0.0) {
                        add(JournalLine(accountId = "acc_disbursed", debit = extraSedekah, credit = 0.0))
                    }
                    add(JournalLine(accountId = resolvedAssetAccountId, debit = 0.0, credit = cleanAmount))
                }
                val periodTarget = HijriVaultMonthTracker.parsePeriodTag(baseNotes)
                val periodDescTag = if (periodTarget != null) {
                    " ${HijriVaultMonthTracker.formatPeriodTag(periodTarget.first, periodTarget.second)}"
                } else ""
                val descExtraTag = if (extraSedekah > 0.0) {
                    val tag = "[Sedekah Ekstra: Rp ${AmanahFormatters.formatNumber(extraSedekah.toLong())}]"
                    finalNotes = if (baseNotes.isNotBlank()) "$baseNotes $tag" else tag
                    " $tag"
                } else {
                    ""
                }
                iLines to "Penyaluran Infaq: $cleanRecipient (${asnafCategory.displayName})$periodDescTag$descExtraTag"
            }
        }

        updatedEntry = linkedEntry.copy(
            gregorianDate = distributionDate,
            hijriYear = hijri.year,
            hijriMonth = hijri.month,
            hijriDay = hijri.day,
            description = newDesc,
            lines = newLines
        )
    }

    val updatedRecord = existingRecord.copy(
        amount = cleanAmount,
        recipientName = cleanRecipient,
        asnafCategory = asnafCategory,
        distributionDate = distributionDate,
        hijriDateString = "${hijri.day} ${hijri.monthName} ${hijri.year} H",
        sourceAccountId = resolvedAssetAccountId,
        programName = cleanProgram,
        notes = finalNotes,
        linkedJournalEntryId = updatedEntry?.id ?: existingRecord.linkedJournalEntryId
    )

    _uiState.update { state ->
        val updatedEntries = if (updatedEntry != null) {
            state.journalEntries.map { if (it.id == updatedEntry.id) updatedEntry else it }
        } else {
            state.journalEntries
        }
        val updatedDists = state.infaqDistributions.map {
            if (it.id == recordId) updatedRecord else it
        }
        state.copy(
            journalEntries = updatedEntries,
            infaqDistributions = updatedDists
        )
    }

    updatedEntry?.let { persistEntryAsync(it) }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveInfaqDistribution(updatedRecord)
    }

    AppDebugLogger.i("AmanahInfaq", "Memperbarui Penyaluran ID: $recordId -> $cleanRecipient (${updatedRecord.hijriDateString}, Rp ${cleanAmount.toLong()})")
    appStateNotifier.notify(
        title = "Riwayat Penyaluran Diperbarui",
        message = "Penyaluran ke $cleanRecipient diperbarui (${updatedRecord.hijriDateString}, Rp ${AmanahFormatters.formatNumber(cleanAmount.toLong())}).",
        severity = NotificationSeverity.SUCCESS
    )
}

/**
 * Menghapus catatan penyaluran Infaq Vault beserta entri jurnal & double-entry terkait.
 */
internal fun AmanahLedgerViewModel.deleteInfaqDistributionRecordImpl(recordId: String) {
    val currentState = _uiState.value
    val targetRecord = currentState.infaqDistributions.firstOrNull { it.id == recordId } ?: return
    val linkedEntry = findLinkedJournalEntryForDistribution(targetRecord, currentState.journalEntries)

    _uiState.update { state ->
        state.copy(
            infaqDistributions = state.infaqDistributions.filterNot { it.id == recordId },
            journalEntries = if (linkedEntry != null) {
                state.journalEntries.filterNot { it.id == linkedEntry.id }
            } else {
                state.journalEntries
            }
        )
    }

    viewModelScope.launch(Dispatchers.IO) {
        repository?.deleteInfaqDistribution(recordId)
    }
    if (linkedEntry != null) {
        deleteEntryAsync(linkedEntry.id)
        if (linkedEntry.receiptAttachment?.imagePath != null) {
            ReceiptImageStorage.deleteImageFile(linkedEntry.receiptAttachment.imagePath)
        }
    }

    AppDebugLogger.w("AmanahInfaq", "Menghapus Riwayat Penyaluran ID: $recordId (${targetRecord.recipientName})")
    appStateNotifier.notify(
        title = "Riwayat Penyaluran Dihapus",
        message = "Catatan penyaluran ke ${targetRecord.recipientName} telah dihapus & saldo dipulihkan.",
        severity = NotificationSeverity.INFO
    )
}

/**
 * Pembersihan Dana Non-Halal / Bunga Bank (Tathhir Fund Cleansing)
 * Berdasarkan Fatwa DSN-MUI No. 123/DSN-MUI/XI/2018.
 */
internal fun AmanahLedgerViewModel.disburseTathhirFundImpl(
    amount: Double,
    publicPurpose: String,
    fromWalletId: String,
    notes: String = ""
) {
    val cleanAmount = amount.coerceAtLeast(0.0)
    if (cleanAmount <= 0.0) {
        appStateNotifier.notify(
            title = "Nominal Tidak Valid",
            message = "Masukkan nominal dana pembersihan yang sah.",
            severity = NotificationSeverity.WARNING
        )
        return
    }

    val date = Date()
    val hijri = HijriCalendarEngine.fromGregorian(date)
    val journalId = UUID.randomUUID().toString()
    val distId = "tathhir_${UUID.randomUUID().toString().take(8)}"
    val receiptNo = "TATHHIR-${AmanahFormatters.formatCompactYmd(date)}-${(1000..9999).random()}"

    val realWallet = _uiState.value.getWallet(fromWalletId)
    val resolvedAssetAccountId = realWallet?.linkedAccountId ?: fromWalletId
    val quarantineBal = _uiState.value.quarantineSyubhatBalance.coerceAtLeast(0.0)
    val syubhatUsed = minOf(cleanAmount, quarantineBal)
    val remainingDisbursed = (cleanAmount - syubhatUsed).coerceAtLeast(0.0)

    val lines = buildList {
        if (syubhatUsed > 0.0) {
            add(JournalLine(accountId = "acc_syubhat", debit = syubhatUsed, credit = 0.0))
        }
        if (remainingDisbursed > 0.0) {
            add(JournalLine(accountId = "acc_disbursed", debit = remainingDisbursed, credit = 0.0))
        }
        add(JournalLine(accountId = resolvedAssetAccountId, debit = 0.0, credit = cleanAmount))
    }

    val entry = JournalEntry(
        id = journalId,
        gregorianDate = date,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = "Tathhir Dana Non-Halal: $publicPurpose",
        transactionType = "INFAQ_PAYOUT",
        lines = lines
    )

    val distRecord = InfaqDistributionRecord(
        id = distId,
        amount = cleanAmount,
        recipientName = publicPurpose,
        asnafCategory = AsnafCategory.FISABILILLAH,
        distributionDate = date,
        hijriDateString = "${hijri.day} ${hijri.monthName} ${hijri.year} H",
        sourceAccountId = resolvedAssetAccountId,
        programName = "Tathhir (Pembersihan Dana Non-Halal / Bunga Bank)",
        receiptNumber = receiptNo,
        notes = "${notes.trim()} [Penyaluran dana non-halal/syubhat untuk kemaslahatan umum sesuai Fatwa DSN-MUI No. 123/2018]".trim(),
        isVerified = true,
        linkedJournalEntryId = journalId
    )

    _uiState.update { state ->
        state.copy(
            journalEntries = listOf(entry) + state.journalEntries,
            infaqDistributions = listOf(distRecord) + state.infaqDistributions
        )
    }
    persistEntryAsync(entry)
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveInfaqDistribution(distRecord)
    }

    appStateNotifier.notify(
        title = "Tathhir Berhasil Dilaksanakan",
        message = "Dana penyucian Rp ${AmanahFormatters.formatNumber(cleanAmount)} berhasil disalurkan untuk fasilitas umum ($publicPurpose) tanpa mengganggu Virtual Infaq Vault.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.purifyFlaggedTransactionImpl(
    entryId: String,
    amount: Double,
    publicPurpose: String,
    fromWalletId: String,
    notes: String = ""
) {
    val cleanAmount = amount.coerceAtLeast(0.0)
    if (cleanAmount <= 0.0) {
        appStateNotifier.notify(
            title = "Nominal Tidak Valid",
            message = "Masukkan nominal dana penyucian yang lebih dari 0.",
            severity = NotificationSeverity.WARNING
        )
        return
    }
    val targetDesc = getJournalEntry(entryId)?.description.orEmpty()
    val combinedNotes = buildString {
        if (notes.isNotBlank()) append(notes.trim()).append(" • ")
        if (targetDesc.isNotBlank()) append("Penyucian catatan: $targetDesc")
    }
    disburseTathhirFund(
        amount = cleanAmount,
        publicPurpose = publicPurpose,
        fromWalletId = fromWalletId,
        notes = combinedNotes
    )
    markAuditEntryAsCleared(entryId, isPurification = true)
}

internal fun AmanahLedgerViewModel.markAuditEntryAsClearedImpl(
    entryId: String,
    isPurification: Boolean = false
) {
    _uiState.update { state ->
        state.copy(purifiedAuditEntryIds = state.purifiedAuditEntryIds + entryId)
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.markAuditEntryPurified(entryId)
    }
    if (!isPurification) {
        appStateNotifier.notify(
            title = "Status Audit Diperbarui",
            message = "Catatan telah ditandai aman / diklarifikasi non-riba pada Audit Syariah.",
            severity = NotificationSeverity.INFO
        )
    }
}

/**
 * Pencatatan Sedekah Subuh Harian & Pembaruan Streak
 */
internal fun AmanahLedgerViewModel.recordSedekahSubuhImpl(
    amount: Double,
    note: String = "Sedekah Subuh Berkah Fajar",
    fromAccountId: String = "acc_cash",
    date: Date = Date()
) {
    val hijri = HijriCalendarEngine.fromGregorian(date)
    val journalId = UUID.randomUUID().toString()

    // 1. Jurnal Entry: Infaq Beban (Debit) dan Kas/Bank (Kredit)
    val lines = listOf(
        JournalLine(accountId = "acc_disbursed", debit = amount, credit = 0.0),
        JournalLine(accountId = fromAccountId, debit = 0.0, credit = amount)
    )

    val entry = JournalEntry(
        id = journalId,
        gregorianDate = date,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = "Sedekah Subuh: $note",
        transactionType = "EXPENSE",
        lines = lines
    )

    // 2. Update Streak Map
    val todayKey = AmanahFormatters.formatIsoDateKey(date)
    val currentHistory = _uiState.value.sedekahSubuhState.historyMap.toMutableMap()
    currentHistory[todayKey] = (currentHistory[todayKey] ?: 0.0) + amount

    val updatedStreakState = SedekahSubuhStreakEngine.calculateStreak(
        historyMap = currentHistory,
        baseBadges = _uiState.value.sedekahSubuhState.badges.ifEmpty { SedekahSubuhState.getDefaultBadges() }
    )

    _uiState.update { state ->
        state.copy(
            journalEntries = listOf(entry) + state.journalEntries,
            sedekahSubuhState = updatedStreakState
        )
    }
    persistEntryAsync(entry)
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveSedekahSubuh(updatedStreakState)
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
    AppDebugLogger.i("AmanahSedekah", "Sedekah Subuh tercatat: Rp ${amount.toLong()} via $fromAccountId (Streak: hari ke-${updatedStreakState.currentStreak})")

    appStateNotifier.notify(
        title = "Sedekah Subuh Tercatat",
        message = "Alhamdulillah, sedekah Rp ${AmanahFormatters.formatNumber(amount)} tercatat. Streak hari ke-${updatedStreakState.currentStreak}!",
        severity = NotificationSeverity.SUCCESS
    )
}

/**
 * Pencatatan Rezeki Non-Tunai (Hadiah, Traktiran, Bingkisan, Manfaat)
 */
internal fun AmanahLedgerViewModel.recordRezekiNonTunaiImpl(
    title: String,
    giverName: String = "",
    category: RezekiCategory = RezekiCategory.FOOD_BEVERAGE,
    estimatedValue: Double,
    suggestedInfaqRate: Double = 0.05,
    notes: String = "",
    dateMillis: Long = System.currentTimeMillis(),
    infaqAction: RezekiInfaqAction = RezekiInfaqAction.ALLOCATE_TO_VAULT,
    targetWalletId: String? = null,
    customInfaqAmount: Double? = null,
    onSuccess: ((RezekiNonTunaiRecord) -> Unit)? = null
) {
    val actualInfaq = customInfaqAmount ?: (estimatedValue * suggestedInfaqRate)
    val hijriDate = HijriCalendarEngine.fromGregorian(Date(dateMillis))
    val hijriStr = hijriDate.toString()

    var finalIsPaidInfaq = false
    var finalPaidJournalEntryId: String? = null
    var finalNotes = notes
    var generatedJournalEntry: JournalEntry? = null

    when (infaqAction) {
        RezekiInfaqAction.ALLOCATE_TO_VAULT -> {
            if (actualInfaq > 0) {
                val entryId = "vault_entry_${UUID.randomUUID().toString().take(8)}"
                val desc = "Infaq Syukur atas ${title.ifBlank { "Rezeki" }} [Infaq Vault]"
                val lines = listOf(
                    JournalLine(accountId = "acc_infaq_expense", debit = actualInfaq, credit = 0.0),
                    JournalLine(accountId = "acc_vault", debit = 0.0, credit = actualInfaq)
                )
                val entry = JournalEntry(
                    id = entryId,
                    gregorianDate = Date(dateMillis),
                    hijriYear = hijriDate.year,
                    hijriMonth = hijriDate.month,
                    hijriDay = hijriDate.day,
                    description = desc,
                    transactionType = "INFAQ_PAYOUT",
                    lines = lines
                )
                persistEntryAsync(entry)
                generatedJournalEntry = entry
                finalIsPaidInfaq = true
                finalPaidJournalEntryId = entryId
                finalNotes = if (notes.isBlank()) "[Infaq Vault]" else "$notes\n[Infaq Vault]"
            }
        }
        RezekiInfaqAction.PAY_DIRECT_NOW -> {
            if (actualInfaq > 0) {
                val targetWallet = _uiState.value.wallets.find { it.id == targetWalletId }
                    ?: _uiState.value.wallets.firstOrNull()
                if (targetWallet != null) {
                    val entryId = UUID.randomUUID().toString()
                    val desc = "Infaq Syukur atas ${title.ifBlank { "Rezeki" }} (${targetWallet.name})"
                    val lines = listOf(
                        JournalLine(accountId = "acc_infaq_expense", debit = actualInfaq, credit = 0.0),
                        JournalLine(accountId = targetWallet.linkedAccountId, debit = 0.0, credit = actualInfaq)
                    )
                    val entry = JournalEntry(
                        id = entryId,
                        gregorianDate = Date(dateMillis),
                        hijriYear = hijriDate.year,
                        hijriMonth = hijriDate.month,
                        hijriDay = hijriDate.day,
                        description = desc,
                        transactionType = "INFAQ_PAYOUT",
                        lines = lines
                    )
                    persistEntryAsync(entry)
                    generatedJournalEntry = entry
                    finalIsPaidInfaq = true
                    finalPaidJournalEntryId = entryId
                }
            }
        }
        RezekiInfaqAction.SKIP_FOR_NOW -> {
            // Tidak ada jurnal infaq seketika
        }
    }

    val record = RezekiNonTunaiRecord(
        title = title.ifBlank { "Rezeki Pemberian" },
        giverName = giverName,
        category = category,
        estimatedValue = estimatedValue,
        suggestedInfaqRate = suggestedInfaqRate,
        suggestedInfaqAmount = actualInfaq,
        isPaidInfaq = finalIsPaidInfaq,
        paidJournalEntryId = finalPaidJournalEntryId,
        dateMillis = dateMillis,
        hijriDateString = hijriStr,
        notes = finalNotes
    )

    val db = roomDatabase
    viewModelScope.launch(Dispatchers.IO) {
        try {
            db?.rezekiNonTunaiDao()?.insertOrUpdate(EntityMappers.toEntity(record))
        } catch (e: Exception) {
            android.util.Log.e("AmanahLedgerVM", "Gagal menyimpan rezeki non-tunai", e)
        }
        _uiState.update { current ->
            val newEntries = if (generatedJournalEntry != null) {
                listOf(generatedJournalEntry) + current.journalEntries
            } else {
                current.journalEntries
            }
            current.copy(
                journalEntries = newEntries,
                rezekiNonTunaiList = listOf(record) + current.rezekiNonTunaiList.filter { it.id != record.id }
            )
        }
        withContext(Dispatchers.Main) {
            onSuccess?.invoke(record)
        }
    }

    val notifyMsg = when (infaqAction) {
        RezekiInfaqAction.ALLOCATE_TO_VAULT ->
            "Alhamdulillah, rezeki '${record.title}' tercatat. Infaq syukur Rp ${AmanahFormatters.formatNumber(actualInfaq.toLong())} telah ditambahkan ke Infaq Vault bulanan Anda."
        RezekiInfaqAction.PAY_DIRECT_NOW ->
            "Alhamdulillah, rezeki '${record.title}' tercatat dan infaq syukur Rp ${AmanahFormatters.formatNumber(actualInfaq.toLong())} berhasil ditunaikan secara tunai."
        RezekiInfaqAction.SKIP_FOR_NOW ->
            "Alhamdulillah, rezeki '${record.title}' (taksiran Rp ${AmanahFormatters.formatNumber(estimatedValue.toLong())}) berhasil dicatat."
    }

    appStateNotifier.notify(
        title = if (infaqAction == RezekiInfaqAction.ALLOCATE_TO_VAULT) "Rezeki & Infaq Vault Tersimpan" else "Rezeki Dicatat",
        message = notifyMsg,
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.deleteRezekiNonTunaiImpl(id: String) {
    val target = _uiState.value.rezekiNonTunaiList.find { it.id == id }
    val db = roomDatabase
    val journalId = target?.paidJournalEntryId

    viewModelScope.launch(Dispatchers.IO) {
        if (journalId != null) {
            try {
                db?.journalDao()?.deleteById(journalId)
                db?.doubleEntryLedgerDao()?.deleteTransactionById(journalId)
            } catch (e: Exception) {
                android.util.Log.e("AmanahLedgerVM", "Gagal menghapus entri jurnal terkait rezeki", e)
            }
        }
        try {
            db?.rezekiNonTunaiDao()?.deleteById(id)
        } catch (e: Exception) {
            android.util.Log.e("AmanahLedgerVM", "Gagal menghapus rezeki non-tunai", e)
        }
        _uiState.update { current ->
            current.copy(
                rezekiNonTunaiList = current.rezekiNonTunaiList.filter { it.id != id },
                journalEntries = if (journalId != null) current.journalEntries.filter { it.id != journalId } else current.journalEntries
            )
        }
        withContext(Dispatchers.Main) {
            appStateNotifier.notify(
                title = "Catatan Rezeki Dihapus",
                message = "Catatan '${target?.title ?: "Rezeki"}' berhasil dihapus.${if (journalId != null) " Entri jurnal infaq terkait telah disesuaikan." else ""}",
                severity = NotificationSeverity.INFO
            )
        }
    }
}

internal fun AmanahLedgerViewModel.updateRezekiNonTunaiImpl(
    id: String,
    title: String,
    giverName: String,
    category: RezekiCategory,
    estimatedValue: Double,
    suggestedInfaqRate: Double = 0.05,
    notes: String = "",
    dateMillis: Long = System.currentTimeMillis(),
    onSuccess: (() -> Unit)? = null
) {
    val currentRecord = _uiState.value.rezekiNonTunaiList.find { it.id == id } ?: return
    val newInfaqAmount = estimatedValue * suggestedInfaqRate

    val updatedRecord = currentRecord.copy(
        title = title.trim(),
        giverName = giverName.trim(),
        category = category,
        estimatedValue = estimatedValue,
        suggestedInfaqRate = suggestedInfaqRate,
        suggestedInfaqAmount = newInfaqAmount,
        notes = notes.trim(),
        dateMillis = dateMillis
    )

    val journalId = updatedRecord.paidJournalEntryId
    val isVaultAllocated = updatedRecord.isVaultAllocated
    val db = roomDatabase

    viewModelScope.launch(Dispatchers.IO) {
        var updatedEntries = _uiState.value.journalEntries
        if (journalId != null && isVaultAllocated) {
            val existingEntry = updatedEntries.find { it.id == journalId }
            if (existingEntry != null) {
                val updatedLines = existingEntry.lines.map { line ->
                    if (line.accountId == "acc_infaq_expense") {
                        line.copy(debit = newInfaqAmount)
                    } else if (line.accountId == "acc_vault") {
                        line.copy(credit = newInfaqAmount)
                    } else {
                        line
                    }
                }
                val updatedEntry = existingEntry.copy(
                    description = "Infaq Syukur atas ${updatedRecord.title} [Infaq Vault]",
                    lines = updatedLines
                )
                try {
                    db?.journalDao()?.insertOrUpdate(EntityMappers.toEntity(updatedEntry))
                    db?.doubleEntryLedgerDao()?.mirrorJournalEntries(listOf(updatedEntry))
                } catch (e: Exception) {
                    android.util.Log.e("AmanahLedgerVM", "Gagal memperbarui entri jurnal vault rezeki", e)
                }
                updatedEntries = updatedEntries.map { if (it.id == journalId) updatedEntry else it }
            }
        }

        try {
            db?.rezekiNonTunaiDao()?.insertOrUpdate(EntityMappers.toEntity(updatedRecord))
        } catch (e: Exception) {
            android.util.Log.e("AmanahLedgerVM", "Gagal memperbarui rezeki non-tunai di DB", e)
        }

        _uiState.update { current ->
            current.copy(
                rezekiNonTunaiList = current.rezekiNonTunaiList.map { if (it.id == id) updatedRecord else it },
                journalEntries = updatedEntries
            )
        }

        withContext(Dispatchers.Main) {
            onSuccess?.invoke()
            appStateNotifier.notify(
                title = "Rezeki Berhasil Diperbarui",
                message = "Catatan rezeki '${updatedRecord.title}' (Taksiran Rp ${AmanahFormatters.formatNumber(estimatedValue.toLong())}) berhasil diperbarui.",
                severity = NotificationSeverity.SUCCESS
            )
        }
    }
}

internal fun AmanahLedgerViewModel.tunaikanInfaqSyukurImpl(
    rezekiId: String,
    walletId: String,
    infaqAmount: Double,
    note: String = "",
    isAllocateToVault: Boolean = false
) {
    val rezeki = _uiState.value.rezekiNonTunaiList.find { it.id == rezekiId } ?: return
    val actualInfaq = if (infaqAmount > 0) infaqAmount else rezeki.suggestedInfaqAmount
    if (actualInfaq <= 0) return

    val now = Date()
    val hijriDate = HijriCalendarEngine.fromGregorian(now)

    val entry = if (isAllocateToVault) {
        val entryId = "vault_entry_${UUID.randomUUID().toString().take(8)}"
        val desc = if (note.isNotBlank()) note else "Infaq Syukur atas ${rezeki.title} [Infaq Vault]"
        val lines = listOf(
            JournalLine(accountId = "acc_infaq_expense", debit = actualInfaq, credit = 0.0),
            JournalLine(accountId = "acc_vault", debit = 0.0, credit = actualInfaq)
        )
        JournalEntry(
            id = entryId,
            gregorianDate = now,
            hijriYear = hijriDate.year,
            hijriMonth = hijriDate.month,
            hijriDay = hijriDate.day,
            description = desc,
            transactionType = "INFAQ_PAYOUT",
            lines = lines
        )
    } else {
        val targetWallet = _uiState.value.wallets.find { it.id == walletId }
            ?: _uiState.value.wallets.firstOrNull()
            ?: return
        val entryId = UUID.randomUUID().toString()
        val desc = if (note.isNotBlank()) note else "Infaq Syukur atas ${rezeki.title}"
        val lines = listOf(
            JournalLine(accountId = "acc_infaq_expense", debit = actualInfaq, credit = 0.0),
            JournalLine(accountId = targetWallet.linkedAccountId, debit = 0.0, credit = actualInfaq)
        )
        JournalEntry(
            id = entryId,
            gregorianDate = now,
            hijriYear = hijriDate.year,
            hijriMonth = hijriDate.month,
            hijriDay = hijriDate.day,
            description = desc,
            transactionType = "INFAQ_PAYOUT",
            lines = lines
        )
    }

    persistEntryAsync(entry)
    val db = roomDatabase
    viewModelScope.launch(Dispatchers.IO) {
        try {
            db?.rezekiNonTunaiDao()?.markInfaqPaid(rezekiId, entry.id)
        } catch (e: Exception) {
            android.util.Log.e("AmanahLedgerVM", "Gagal menandai infaq rezeki", e)
        }
    }

    _uiState.update { current ->
        current.copy(
            journalEntries = listOf(entry) + current.journalEntries,
            rezekiNonTunaiList = current.rezekiNonTunaiList.map {
                if (it.id == rezekiId) it.copy(isPaidInfaq = true, paidJournalEntryId = entry.id) else it
            }
        )
    }

    val successMsg = if (isAllocateToVault) {
        "Infaq syukur Rp ${AmanahFormatters.formatNumber(actualInfaq.toLong())} berhasil ditambahkan ke saldo Infaq Vault bulanan."
    } else {
        val wName = _uiState.value.wallets.find { it.id == walletId }?.name ?: "Kantong Kas"
        "Infaq syukur Rp ${AmanahFormatters.formatNumber(actualInfaq.toLong())} dari $wName berhasil disalurkan."
    }

    appStateNotifier.notify(
        title = if (isAllocateToVault) "Masuk Infaq Vault" else "Infaq Syukur Berhasil",
        message = successMsg,
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.setFinancialGoalModeImpl(mode: FinancialGoalMode) {
    _uiState.update { it.copy(selectedGoalMode = mode) }
}

internal fun AmanahLedgerViewModel.applyBudgetCapSuggestionsImpl(suggestions: List<BudgetCapSuggestion>) {
    _uiState.update { state ->
        val updatedBudgets = state.budgets.map { b ->
            val suggestion = suggestions.firstOrNull { it.accountId == b.accountId }
            if (suggestion != null) {
                b.copy(monthlyLimit = suggestion.suggestedCap)
            } else b
        }
        state.copy(budgets = updatedBudgets)
    }
    appStateNotifier.notify(
        title = "Pagu Anggaran Diperbarui",
        message = "Saran optimasi pagu syariah berhasil diterapkan untuk ${suggestions.size} kategori.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.applySingleBudgetCapSuggestionImpl(suggestion: BudgetCapSuggestion) {
    _uiState.update { state ->
        val updatedBudgets = state.budgets.map { b ->
            if (b.accountId == suggestion.accountId) {
                b.copy(monthlyLimit = suggestion.suggestedCap)
            } else b
        }
        state.copy(budgets = updatedBudgets)
    }
    appStateNotifier.notify(
        title = "Pagu ${suggestion.categoryName} Disesuaikan",
        message = "Pagu baru Rp ${AmanahFormatters.formatNumber(suggestion.suggestedCap)} berhasil disetel.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.setBudgetImpl(
    accountId: String,
    categoryName: String,
    monthlyLimit: Double,
    alertThresholdPercent: Double = 0.8,
    iconKey: String = "shopping"
) {
    _uiState.update { state ->
        val existing = state.budgets.firstOrNull { it.accountId == accountId }
        val updatedBudgets = if (existing != null) {
            state.budgets.map {
                if (it.accountId == accountId) {
                    it.copy(
                        categoryName = categoryName,
                        monthlyLimit = monthlyLimit,
                        alertThresholdPercent = alertThresholdPercent,
                        iconKey = iconKey
                    )
                } else it
            }
        } else {
            val newBudget = BudgetAllocation(
                id = "b_${UUID.randomUUID()}",
                accountId = accountId,
                categoryName = categoryName,
                monthlyLimit = monthlyLimit,
                iconKey = iconKey,
                alertThresholdPercent = alertThresholdPercent
            )
            state.budgets + newBudget
        }
        state.copy(budgets = updatedBudgets)
    }
    val budgetToPersist = _uiState.value.budgets.firstOrNull { it.accountId == accountId }
    if (budgetToPersist != null) persistBudgetAsync(budgetToPersist)
    AppDebugLogger.i("AmanahBudget", "Pagu Anggaran '$categoryName' disetel: Rp ${monthlyLimit.toLong()} (Ambang: ${(alertThresholdPercent * 100).toInt()}%)")
}

internal fun AmanahLedgerViewModel.deleteBudgetImpl(budgetId: String) {
    val target = _uiState.value.budgets.firstOrNull { it.id == budgetId }
    _uiState.update { state ->
        state.copy(budgets = state.budgets.filterNot { it.id == budgetId })
    }
    deleteBudgetAsync(budgetId)
    AppDebugLogger.w("AmanahBudget", "Menghapus alokasi anggaran: ${target?.categoryName ?: budgetId}")
}

internal fun AmanahLedgerViewModel.addRuleImpl(rule: InfaqRule) {
    _uiState.update { state ->
        state.copy(rules = state.rules + rule)
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveInfaqRule(rule)
    }
}

internal fun AmanahLedgerViewModel.deleteRuleImpl(id: String) {
    _uiState.update { state ->
        state.copy(rules = state.rules.filterNot { it.id == id })
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.deleteInfaqRule(id)
    }
}

internal fun AmanahLedgerViewModel.updateRuleImpl(rule: InfaqRule) {
    _uiState.update { state ->
        state.copy(rules = state.rules.map { if (it.id == rule.id) rule else it })
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveInfaqRule(rule)
    }
    appStateNotifier.notify(
        title = "Aturan Infaq Diperbarui",
        message = "Aturan '${rule.title}' berhasil disesuaikan.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.addRecurringTransactionImpl(recurring: RecurringTransaction) {
    _uiState.update { state ->
        state.copy(recurringTransactions = state.recurringTransactions + recurring)
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveRecurringTransaction(recurring)
    }
    appStateNotifier.notify(
        title = "Jadwal Baru Ditambahkan",
        message = "Transaksi rutin '${recurring.title}' dijadwalkan otomatis.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.updateRecurringTransactionImpl(recurring: RecurringTransaction) {
    _uiState.update { state ->
        val updated = state.recurringTransactions.map {
            if (it.id == recurring.id) recurring else it
        }
        state.copy(recurringTransactions = updated)
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveRecurringTransaction(recurring)
    }
    appStateNotifier.notify(
        title = "Jadwal Diperbarui",
        message = "Transaksi rutin '${recurring.title}' berhasil disesuaikan.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.deleteRecurringTransactionImpl(id: String) {
    val target = _uiState.value.recurringTransactions.firstOrNull { it.id == id }
    _uiState.update { state ->
        state.copy(recurringTransactions = state.recurringTransactions.filterNot { it.id == id })
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.deleteRecurringTransaction(id)
    }
    if (target != null) {
        appStateNotifier.notify(
            title = "Jadwal Dihapus",
            message = "Transaksi rutin '${target.title}' telah dihapus dari antrian.",
            severity = NotificationSeverity.INFO
        )
    }
}

internal fun AmanahLedgerViewModel.toggleRecurringTransactionImpl(id: String) {
    var updatedItem: RecurringTransaction? = null
    _uiState.update { state ->
        val updated = state.recurringTransactions.map {
            if (it.id == id) {
                val item = it.copy(isActive = !it.isActive)
                updatedItem = item
                item
            } else it
        }
        state.copy(recurringTransactions = updated)
    }
    updatedItem?.let { item ->
        viewModelScope.launch(Dispatchers.IO) {
            repository?.saveRecurringTransaction(item)
        }
    }
}

internal fun AmanahLedgerViewModel.executeRecurringTransactionImpl(id: String, date: Date = Date()): Pair<Boolean, Double> {
    val target = _uiState.value.recurringTransactions.firstOrNull { it.id == id } ?: return Pair(false, 0.0)
    var infaqAmount = 0.0

    if (target.type == RecurringType.INCOME) {
        infaqAmount = target.amount * target.customInfaqRate
        recordIncome(
            grossAmount = target.amount,
            incomeAccountId = target.categoryAccountId,
            depositAccountId = target.assetAccountId,
            customInfaqRate = target.customInfaqRate,
            description = "${target.title} (Otomatis)",
            date = date
        )
    } else {
        val currentBal = _uiState.value.getAccountBalance(target.assetAccountId)
        if (_uiState.value.isDeficitProtectionEnabled && target.amount > currentBal) {
            AppDebugLogger.w("AmanahVM", "Transaksi rutin '${target.title}' tertunda karena saldo akun '${target.assetAccountId}' tidak mencukupi (Saldo: $currentBal, Dibutuhkan: ${target.amount})")
            appStateNotifier.notify(
                title = "Transaksi Rutin Tertunda",
                message = "Saldo kas/bank tidak mencukupi untuk transaksi rutin '${target.title}' (Tersedia: Rp ${AmanahFormatters.formatNumber(currentBal)}).",
                severity = NotificationSeverity.WARNING
            )
            return Pair(false, 0.0)
        }
        val roundUp = if (target.enableRoundUp && target.roundUpStep > 0) {
            val rem = target.amount % target.roundUpStep
            if (rem > 0) target.roundUpStep - rem else 0.0
        } else 0.0
        infaqAmount = roundUp
        recordExpense(
            amount = target.amount,
            expenseAccountId = target.categoryAccountId,
            fromAccountId = target.assetAccountId,
            enableRoundUp = target.enableRoundUp,
            roundUpStep = target.roundUpStep,
            description = "${target.title} (Otomatis)",
            date = date
        )
    }

    val hijriOffset = _uiState.value.selectedHijriOffset
    val nextDue = RecurringTransaction.calculateNextDueDate(
        lastDate = date,
        frequency = target.frequency,
        dayValue = target.dayOfMonthOrWeek,
        useHijriMonthlySchedule = target.useHijriMonthlySchedule,
        hijriDayOfMonth = target.hijriDayOfMonth,
        hijriOffsetDays = hijriOffset
    )

    val updatedTarget = target.copy(
        lastExecutedDate = date,
        lastExecutedPeriodKey = target.generatePeriodKey(date, hijriOffset),
        lastExecutionTimestamp = date.time,
        nextDueDate = nextDue
    )

    _uiState.update { state ->
        val updated = state.recurringTransactions.map {
            if (it.id == id) updatedTarget else it
        }
        state.copy(recurringTransactions = updated)
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveRecurringTransaction(updatedTarget)
    }

    return Pair(true, infaqAmount)
}

internal fun AmanahLedgerViewModel.processAllDueRecurringTransactionsImpl(): Int {
    val dueList = _uiState.value.recurringTransactions.filter { it.isDue() && it.isActive && it.autoExecute }
    if (dueList.isEmpty()) return 0

    return appStateNotifier.handleScheduledTasks(dueTasks = dueList) { task ->
        executeRecurringTransaction(task.id)
    }
}

internal fun AmanahLedgerViewModel.updateGoldPriceImpl(newPrice: Double) {
    updateGoldPriceWithMetadata(newPrice, "Input Manual Pengguna", System.currentTimeMillis())
}

internal fun AmanahLedgerViewModel.updateGoldPriceWithMetadataImpl(
    newPrice: Double,
    source: String = "Antam / Standar BAZNAS",
    timestampMillis: Long = System.currentTimeMillis()
) {
    val cleanPrice = kotlin.math.round(newPrice)
    if (cleanPrice > 0) {
        _uiState.update { state ->
            state.copy(
                goldPricePerGram = cleanPrice,
                goldPriceSource = source,
                goldPriceLastUpdatedMillis = timestampMillis,
                zakatPerniagaan = state.zakatPerniagaan.copy(goldPricePerGram = cleanPrice),
                zakatProfesi = state.zakatProfesi.copy(annualGoldPricePerGram = cleanPrice)
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository?.saveGoldPriceWithMetadata(cleanPrice, source, timestampMillis)
            appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
        }
        appStateNotifier.notify(
            title = "Harga Emas Diperbarui",
            message = "Acuan hisab zakat: Rp ${cleanPrice.toLong()}/gram ($source)",
            severity = NotificationSeverity.INFO
        )
    }
}

// ==========================================
// ZAKAT HUB & PENGINGAT NOTIFIKASI
// ==========================================

internal fun AmanahLedgerViewModel.updateZakatProfesiImpl(calc: ZakatProfesiCalculation) {
    _uiState.update { it.copy(zakatProfesi = calc) }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveCustomSetting("zakat_hub_profesi", ZakatStateSerializer.serializeZakatProfesi(calc))
    }
}

internal fun AmanahLedgerViewModel.updateZakatRikazImpl(calc: ZakatRikazCalculation) {
    _uiState.update { it.copy(zakatRikaz = calc) }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveCustomSetting("zakat_hub_rikaz", ZakatStateSerializer.serializeZakatRikaz(calc))
    }
}

internal fun AmanahLedgerViewModel.updateZakatPerniagaanImpl(calc: ZakatPerniagaanCalculation) {
    _uiState.update { it.copy(zakatPerniagaan = calc) }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveCustomSetting("zakat_hub_perniagaan", ZakatStateSerializer.serializeZakatPerniagaan(calc))
    }
}

internal fun AmanahLedgerViewModel.updateZakatFitrahImpl(calc: ZakatFitrahFamilyCalculation) {
    _uiState.update { it.copy(zakatFitrah = calc) }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveCustomSetting("zakat_hub_fitrah", ZakatStateSerializer.serializeZakatFitrah(calc))
    }
}

internal fun AmanahLedgerViewModel.addZakatFitrahDependentImpl(name: String, relation: String = "Anggota Keluarga") {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return
    val newDep = ZakatFitrahDependent(
        id = "dep_${UUID.randomUUID().toString().take(6)}",
        name = trimmed,
        relation = relation.ifBlank { "Anggota Keluarga" },
        isIncluded = true
    )
    val updatedDeps = _uiState.value.zakatFitrah.dependents + newDep
    val updatedCalc = _uiState.value.zakatFitrah.copy(
        dependents = updatedDeps,
        familyMembersCount = updatedDeps.count { it.isIncluded }
    )
    updateZakatFitrah(updatedCalc)
}

internal fun AmanahLedgerViewModel.toggleZakatFitrahDependentImpl(dependentId: String) {
    val updatedDeps = _uiState.value.zakatFitrah.dependents.map {
        if (it.id == dependentId) it.copy(isIncluded = !it.isIncluded) else it
    }
    val updatedCalc = _uiState.value.zakatFitrah.copy(
        dependents = updatedDeps,
        familyMembersCount = updatedDeps.count { it.isIncluded }
    )
    updateZakatFitrah(updatedCalc)
}

internal fun AmanahLedgerViewModel.removeZakatFitrahDependentImpl(dependentId: String) {
    val updatedDeps = _uiState.value.zakatFitrah.dependents.filterNot { it.id == dependentId }
    val updatedCalc = _uiState.value.zakatFitrah.copy(
        dependents = updatedDeps,
        familyMembersCount = updatedDeps.count { it.isIncluded }
    )
    updateZakatFitrah(updatedCalc)
}

internal fun AmanahLedgerViewModel.updateZakatMaalImpl(calc: ZakatMaalCalculation) {
    _uiState.update {
        it.copy(
            zakatMaal = calc,
            haulStartDate = if (calc.haulStartDateMillis > 0L) calc.haulStartDateMillis else it.haulStartDate
        )
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveCustomSetting("zakat_hub_maal", ZakatStateSerializer.serializeZakatMaal(calc))
    }
}

internal fun AmanahLedgerViewModel.updateHaulStartDateImpl(timestampMillis: Long, syncFulfilledFromDuration: Boolean = true) {
    val currentMaal = _uiState.value.zakatMaal
    val updatedBase = currentMaal.copy(haulStartDateMillis = timestampMillis)
    val fulfilled = if (syncFulfilledFromDuration && timestampMillis > 0L) {
        updatedBase.remainingHaulDays() == 0
    } else {
        updatedBase.isHaulFulfilled
    }
    val finalMaal = updatedBase.copy(isHaulFulfilled = fulfilled)
    _uiState.update {
        it.copy(
            haulStartDate = if (timestampMillis > 0L) timestampMillis else null,
            zakatMaal = finalMaal
        )
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveHaulStartDateMillis(timestampMillis)
        repository?.saveCustomSetting("zakat_hub_maal", ZakatStateSerializer.serializeZakatMaal(finalMaal))
        appContext?.getSharedPreferences("amanah_zakat_reminders", Context.MODE_PRIVATE)
            ?.edit()
            ?.apply {
                if (timestampMillis > 0L) putLong("haul_start_date_ts", timestampMillis)
                else remove("haul_start_date_ts")
            }
            ?.apply()
    }
}

internal fun AmanahLedgerViewModel.updateInfaqVaultReminderConfigImpl(config: InfaqVaultReminderConfig) {
    _uiState.update { it.copy(infaqVaultReminderConfig = config) }
    appContext?.let { ctx ->
        InfaqVaultReminderWorker.scheduleOrUpdate(ctx, config)
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveInfaqVaultReminderConfig(config)
    }
}

internal fun AmanahLedgerViewModel.sendTestInfaqVaultNotificationImpl(
    context: Context,
    onComplete: (Boolean) -> Unit = {}
) {
    viewModelScope.launch {
        val sent = InfaqVaultReminderWorker.sendImmediateTestNotification(context.applicationContext)
        onComplete(sent)
    }
}

internal fun AmanahLedgerViewModel.updateNotificationConfigImpl(config: AmanahNotificationConfig) {
    lastScheduledNotificationConfig = config
    _uiState.update { it.copy(notificationConfig = config) }
    appContext?.let { ctx ->
        AmanahReminderWorker.scheduleFromConfig(ctx, config)
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveNotificationConfig(config)
    }
}

internal fun AmanahLedgerViewModel.sendTestNotificationImpl(
    context: Context,
    category: NotificationCategoryType,
    onComplete: (Boolean) -> Unit = {}
) {
    viewModelScope.launch {
        val sent = if (category == NotificationCategoryType.INFAQ_VAULT) {
            InfaqVaultReminderWorker.sendImmediateTestNotification(context.applicationContext)
        } else {
            AmanahReminderWorker.sendImmediateTestNotification(context.applicationContext, category)
        }
        onComplete(sent)
    }
}

/**
 * Menghitung dan menyinkronkan Zakat Maal secara otomatis berdasarkan total aset kas & rekening
 * (mengecualikan Rekening Khusus Zakat Wajib & kantong non-zakat), tabungan target ibadah,
 * serta piutang/hutang jangka pendek yang tersimpan secara riil di Room Database.
 */
internal fun AmanahLedgerViewModel.syncZakatMaalFromDatabaseImpl() {
    val currentState = _uiState.value
    val summary = com.example.core.zakat.ZakatMaalAccountEngine.evaluate(
        wallets = currentState.wallets,
        accountBalances = currentState.accountBalances,
        ibadahGoals = currentState.ibadahGoals,
        qardhRecords = currentState.qardhRecords,
        zakatMaal = currentState.zakatMaal,
        zakatProfesi = currentState.zakatProfesi,
        zakatPerniagaan = currentState.zakatPerniagaan,
        zakatFitrah = currentState.zakatFitrah,
        zakatRikaz = currentState.zakatRikaz,
        goldPricePerGram = currentState.goldPricePerGram,
        shariahConfig = currentState.shariahConfig,
        haulStartDateMillis = currentState.haulStartDate,
        config = currentState.zakatReserveAutoConfig,
        commodities = currentState.zakatCommodities
    )

    val effectiveHaulStart = currentState.zakatMaal.haulStartDateMillis.takeIf { it > 0L }
        ?: currentState.haulStartDate
        ?: 0L

    val previousMaal = currentState.zakatMaal
    val updatedMaal = previousMaal.copy(
        totalWalletSavings = summary.zakatableWalletsBalance,
        totalIbadahSavings = summary.ibadahGoalsIncludedBalance,
        tradeableReceivables = summary.qardhReceivablesBalance,
        shortTermLiabilities = summary.shortTermDebtDeduction,
        goldPricePerGram = currentState.goldPricePerGram,
        isLunarCalendar = currentState.shariahConfig.haulCalculationMethod != HaulCalculationMethod.MASEHI,
        haulStartDateMillis = effectiveHaulStart,
        lastSyncedFromDatabaseMillis = System.currentTimeMillis()
    )
    _uiState.update { it.copy(zakatMaal = updatedMaal) }
}

internal fun AmanahLedgerViewModel.updateZakatReserveAutoConfigImpl(
    config: com.example.core.zakat.ZakatReserveAutoConfig,
    showNotification: Boolean = false
) {
    _uiState.update { it.copy(zakatReserveAutoConfig = config) }
    syncZakatMaalFromDatabaseImpl()
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveCustomSetting("zakat_reserve_auto_config", config.toJson())
    }
    if (showNotification) {
        appStateNotifier.notify(
            title = "Konfigurasi Nisab & Rekening Zakat Disimpan",
            message = "Parameter perhitungan nisab otomatis dan rekening zakat wajib telah diperbarui.",
            severity = NotificationSeverity.SUCCESS
        )
    }
}

internal fun AmanahLedgerViewModel.updateZakatCommoditiesImpl(
    commodities: com.example.core.zakat.ZakatCommoditiesState,
    showNotification: Boolean = false
) {
    _uiState.update { it.copy(zakatCommodities = commodities) }
    syncZakatMaalFromDatabaseImpl()
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveCustomSetting("zakat_commodities_config", commodities.toJson())
    }
    if (showNotification) {
        appStateNotifier.notify(
            title = "Zakat Komoditas & Aset Diperbarui",
            message = "Data perak fisik, pertanian, peternakan, tambang, dan mustaghallat telah disimpan.",
            severity = NotificationSeverity.SUCCESS
        )
    }
}

internal fun AmanahLedgerViewModel.setWalletZakatRoleImpl(
    walletId: String,
    role: com.example.core.zakat.ZakatWalletRole
) {
    val current = _uiState.value.zakatReserveAutoConfig
    val nextReserveIds = current.zakatReserveWalletIds.toMutableSet()
    val nextExcludedIds = current.excludedWalletIds.toMutableSet()
    var nextPrimary = current.primaryZakatWalletId

    when (role) {
        com.example.core.zakat.ZakatWalletRole.ZAKAT_MANDATORY_RESERVE -> {
            nextReserveIds.add(walletId)
            nextExcludedIds.remove(walletId)
            if (nextPrimary.isBlank()) nextPrimary = walletId
        }
        com.example.core.zakat.ZakatWalletRole.EXCLUDED_EARMARKED -> {
            nextReserveIds.remove(walletId)
            nextExcludedIds.add(walletId)
            if (nextPrimary == walletId) nextPrimary = nextReserveIds.firstOrNull().orEmpty()
        }
        com.example.core.zakat.ZakatWalletRole.ZAKATABLE_WEALTH -> {
            nextReserveIds.remove(walletId)
            nextExcludedIds.remove(walletId)
            if (nextPrimary == walletId) nextPrimary = nextReserveIds.firstOrNull().orEmpty()
        }
    }

    val updatedWallet = _uiState.value.getWallet(walletId)?.let { w ->
        when {
            role == com.example.core.zakat.ZakatWalletRole.ZAKAT_MANDATORY_RESERVE && w.type != com.example.core.wallet.WalletType.ZAKAT_MANDATORY -> {
                w.copy(type = com.example.core.wallet.WalletType.ZAKAT_MANDATORY)
            }
            role != com.example.core.zakat.ZakatWalletRole.ZAKAT_MANDATORY_RESERVE && w.type == com.example.core.wallet.WalletType.ZAKAT_MANDATORY -> {
                w.copy(type = com.example.core.wallet.WalletType.SPECIAL_SAVINGS)
            }
            else -> null
        }
    }
    if (updatedWallet != null) {
        updateWallet(updatedWallet)
    }

    updateZakatReserveAutoConfigImpl(
        current.copy(
            primaryZakatWalletId = nextPrimary,
            zakatReserveWalletIds = nextReserveIds,
            excludedWalletIds = nextExcludedIds
        ),
        showNotification = false
    )
}

internal fun AmanahLedgerViewModel.createOrDesignateZakatAccountImpl(
    accountName: String = "Rekening Khusus Zakat Wajib & Maal",
    institutionName: String = "Bank Syariah / Escrow Zakat",
    accountNumber: String = "ZKT-MAAL-01",
    initialDepositFromWalletId: String? = null,
    initialAmount: Double = 0.0
): com.example.core.wallet.WalletAccount {
    val state = _uiState.value
    val isReserveAccTaken = state.wallets.any { it.linkedAccountId == "acc_zakat_reserve" }
    val targetLinkedAccountId = if (!isReserveAccTaken) {
        "acc_zakat_reserve"
    } else {
        addNewAssetAccount(
            name = accountName.trim().ifBlank { "Rekening Zakat Wajib" },
            description = "Rekening khusus penyisihan otomatis kewajiban Zakat Wajib & Maal"
        )
    }

    val newWallet = com.example.core.wallet.WalletAccount(
        id = "w_zakat_${UUID.randomUUID().toString().take(8)}",
        name = accountName.trim().ifBlank { "Rekening Khusus Zakat Wajib & Maal" },
        type = com.example.core.wallet.WalletType.ZAKAT_MANDATORY,
        institutionName = institutionName.trim().ifBlank { "Escrow Zakat Syariah" },
        accountNumber = accountNumber.trim(),
        linkedAccountId = targetLinkedAccountId,
        colorHex = 0xFFD97706,
        isDefault = false,
        notes = "Rekening penampung khusus Zakat Wajib & Maal (dikecualikan dari objek harta wajib zakat agar tidak terjadi zakat ganda)."
    )

    addWallet(newWallet)

    val nextConfig = state.zakatReserveAutoConfig.copy(
        primaryZakatWalletId = newWallet.id,
        zakatReserveWalletIds = state.zakatReserveAutoConfig.zakatReserveWalletIds + newWallet.id,
        excludedWalletIds = state.zakatReserveAutoConfig.excludedWalletIds - newWallet.id
    )
    updateZakatReserveAutoConfigImpl(nextConfig, showNotification = false)

    val cleanDeposit = kotlin.math.round(initialAmount)
    if (!initialDepositFromWalletId.isNullOrBlank() && cleanDeposit > 0.0) {
        transferBetweenWallets(
            fromWalletId = initialDepositFromWalletId,
            toWalletId = newWallet.id,
            amount = cleanDeposit,
            adminFee = 0.0,
            note = "Setoran Awal Cadangan Zakat Wajib & Maal"
        )
        syncZakatMaalFromDatabaseImpl()
    }

    appStateNotifier.notify(
        title = "Rekening Zakat Wajib Aktif",
        message = "'${newWallet.name}' siap menampung penyisihan zakat maal secara otomatis.",
        severity = NotificationSeverity.SUCCESS
    )
    return newWallet
}

internal fun AmanahLedgerViewModel.autoProvisionToZakatAccountImpl(
    sourceWalletId: String,
    amount: Double,
    note: String = "Penyisihan Otomatis Cadangan Zakat Maal & Wajib"
): Boolean {
    val cleanAmount = kotlin.math.round(amount)
    if (cleanAmount <= 0.0) return false

    val state = _uiState.value
    val sourceWallet = state.getWallet(sourceWalletId) ?: return false
    val summary = state.zakatMaalAutoSummary
    val targetZakatWallet = summary.primaryZakatWallet ?: createOrDesignateZakatAccountImpl()

    if (sourceWallet.id == targetZakatWallet.id) return false

    transferBetweenWallets(
        fromWalletId = sourceWallet.id,
        toWalletId = targetZakatWallet.id,
        amount = cleanAmount,
        adminFee = 0.0,
        note = note.ifBlank { "Penyisihan Otomatis Zakat Maal" }
    )

    val updatedConfig = _uiState.value.zakatReserveAutoConfig.copy(
        primaryZakatWalletId = targetZakatWallet.id,
        zakatReserveWalletIds = _uiState.value.zakatReserveAutoConfig.zakatReserveWalletIds + targetZakatWallet.id,
        lastAutoProvisionMillis = System.currentTimeMillis()
    )
    updateZakatReserveAutoConfigImpl(updatedConfig, showNotification = false)
    syncZakatMaalFromDatabaseImpl()

    appStateNotifier.notify(
        title = "Cadangan Zakat Terisi Otomatis",
        message = "Sebesar Rp ${AmanahFormatters.formatNumber(cleanAmount)} dipindahkan ke '${targetZakatWallet.name}'.",
        severity = NotificationSeverity.SUCCESS
    )
    return true
}

internal fun AmanahLedgerViewModel.disburseFromZakatAccountImpl(
    title: String,
    amount: Double,
    asnafCategory: AsnafCategory,
    recipientName: String,
    notes: String,
    sourceAccountIdOverride: String? = null,
    receipt: ReceiptAttachment? = null
) {
    val cleanAmount = kotlin.math.round(amount)
    if (cleanAmount <= 0.0) return
    val resolvedSourceAccountId = sourceAccountIdOverride?.takeIf { it.isNotBlank() }
        ?: _uiState.value.zakatMaalAutoSummary.primaryZakatWallet?.linkedAccountId
        ?: "acc_zakat_reserve"

    disburseZakatImpl(
        title = title,
        amount = cleanAmount,
        asnafCategory = asnafCategory,
        sourceAccountId = resolvedSourceAccountId,
        recipientName = recipientName,
        notes = notes,
        receipt = receipt
    )
    syncZakatMaalFromDatabaseImpl()
}

internal fun AmanahLedgerViewModel.disburseZakatImpl(
    title: String,
    amount: Double,
    asnafCategory: AsnafCategory,
    sourceAccountId: String,
    recipientName: String,
    notes: String,
    receipt: ReceiptAttachment? = null
) {
    val now = Date()
    val hijri = HijriCalendarEngine.fromGregorian(now)
    val journalId = UUID.randomUUID().toString()

    val periodTarget = com.example.core.infaq.HijriVaultMonthTracker.parsePeriodTag(notes)
    val periodDescTag = periodTarget?.let {
        " ${com.example.core.infaq.HijriVaultMonthTracker.formatPeriodTag(it.first, it.second)}"
    } ?: ""

    val jEntry = JournalEntry(
        id = journalId,
        gregorianDate = now,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = "Penyaluran Zakat: $title - $recipientName (${asnafCategory.displayName})$periodDescTag",
        transactionType = "INFAQ_PAYOUT",
        lines = listOf(
            JournalLine(accountId = "acc_disbursed", debit = amount, credit = 0.0),
            JournalLine(accountId = sourceAccountId, debit = 0.0, credit = amount)
        ),
        receiptAttachment = receipt
    )

    val dist = InfaqDistributionRecord(
        id = UUID.randomUUID().toString(),
        amount = amount,
        recipientName = recipientName,
        asnafCategory = asnafCategory,
        distributionDate = now,
        hijriDateString = "${hijri.day} ${hijri.monthName} ${hijri.year} H",
        sourceAccountId = sourceAccountId,
        programName = title,
        receiptNumber = receipt?.referenceNumber ?: "ZAKAT-${System.currentTimeMillis() % 100000}",
        notes = notes,
        isVerified = true,
        linkedJournalEntryId = journalId
    )

    _uiState.update { state ->
        state.copy(
            journalEntries = listOf(jEntry) + state.journalEntries,
            infaqDistributions = listOf(dist) + state.infaqDistributions
        )
    }
    persistEntryAsync(jEntry)
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveInfaqDistribution(dist)
    }

    appStateNotifier.notify(
        title = "Tunaikan Zakat Sukses",
        message = "Penyaluran zakat Rp ${AmanahFormatters.formatNumber(amount)} kepada $recipientName (${asnafCategory.displayName}) telah dibukukan.",
        severity = NotificationSeverity.SUCCESS
    )
}
