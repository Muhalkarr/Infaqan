package com.example.core.state

import androidx.lifecycle.viewModelScope
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.debug.AppDebugLogger
import com.example.core.directory.AmilDirectoryRepository
import com.example.core.directory.AmilInstitution
import com.example.core.ibadah.IbadahDepositRecord
import com.example.core.ibadah.IbadahGoal
import com.example.core.qardh.QardhInstallment
import com.example.core.qardh.QardhRecord
import com.example.core.qardh.QardhStatus
import com.example.core.qardh.QardhType
import com.example.core.receipt.ReceiptAttachment
import com.example.core.shariah.ShariahDefaultRulings
import com.example.core.shariah.ShariahRulesConfig
import com.example.core.shariah.ShariahRuling
import com.example.core.util.AmanahFormatters
import com.example.core.wallet.WalletAccount
import com.example.core.wallet.WalletMutationRecord
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import java.util.UUID

/**
 * Operasi Multi-Wallet, Tabungan Rencana Ibadah, Hutang/Piutang Qardh Hasan,
 * Direktori Amil, dan Kustomisasi Parameter/Fatwa Syariah.
 */
internal fun AmanahLedgerViewModel.addWalletImpl(wallet: WalletAccount) {
    _uiState.update { it.copy(wallets = it.wallets + wallet) }
    persistWalletAsync(wallet)
    AppDebugLogger.i("AmanahWallet", "Menambahkan kantong rekening baru: '${wallet.name}' (${wallet.type})")
    appStateNotifier.notify(
        title = "Kantong Rekening Dibuat",
        message = "Kantong '${wallet.name}' berhasil ditambahkan ke daftar rekening.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.updateWalletImpl(wallet: WalletAccount) {
    _uiState.update { state ->
        state.copy(wallets = state.wallets.map { if (it.id == wallet.id) wallet else it })
    }
    persistWalletAsync(wallet)
    AppDebugLogger.i("AmanahWallet", "Memperbarui info kantong: '${wallet.name}' (${wallet.type})")
    appStateNotifier.notify(
        title = "Kantong Rekening Diperbarui",
        message = "Data rekening '${wallet.name}' telah disesuaikan.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.saveWalletWithBalanceImpl(wallet: WalletAccount, targetBalance: Double, isEdit: Boolean) {
    if (!isEdit) {
        addWallet(wallet)
        if (targetBalance > 0.0) {
            val cal = Calendar.getInstance()
            val hijri = HijriCalendarEngine.fromGregorian(cal.time)
            val journalId = "j_init_w_${UUID.randomUUID().toString().take(8)}"
            val entry = JournalEntry(
                id = journalId,
                gregorianDate = cal.time,
                hijriYear = hijri.year,
                hijriMonth = hijri.month,
                hijriDay = hijri.day,
                description = "Saldo Awal Kantong: ${wallet.name}",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine(accountId = wallet.linkedAccountId, debit = targetBalance, credit = 0.0),
                    JournalLine(accountId = "acc_equity", debit = 0.0, credit = targetBalance)
                )
            )
            _uiState.update { state ->
                state.copy(journalEntries = listOf(entry) + state.journalEntries)
            }
            persistEntryAsync(entry)
            AppDebugLogger.i("AmanahWallet", "Mencatat saldo awal untuk kantong '${wallet.name}': Rp $targetBalance")
        }
    } else {
        val currentBal = _uiState.value.getWalletBalance(wallet.id)
        updateWallet(wallet)
        val diff = targetBalance - currentBal
        if (kotlin.math.abs(diff) >= 1.0) {
            val cal = Calendar.getInstance()
            val hijri = HijriCalendarEngine.fromGregorian(cal.time)
            val journalId = "j_adj_w_${UUID.randomUUID().toString().take(8)}"
            val lines = if (diff > 0.0) {
                listOf(
                    JournalLine(accountId = wallet.linkedAccountId, debit = diff, credit = 0.0),
                    JournalLine(accountId = "acc_equity", debit = 0.0, credit = diff)
                )
            } else {
                val absDiff = kotlin.math.abs(diff)
                listOf(
                    JournalLine(accountId = "acc_equity", debit = absDiff, credit = 0.0),
                    JournalLine(accountId = wallet.linkedAccountId, debit = 0.0, credit = absDiff)
                )
            }
            val entry = JournalEntry(
                id = journalId,
                gregorianDate = cal.time,
                hijriYear = hijri.year,
                hijriMonth = hijri.month,
                hijriDay = hijri.day,
                description = "Penyesuaian Saldo Kantong: ${wallet.name} (${if (diff > 0) "+" else "-"}Rp ${kotlin.math.abs(diff).toLong()})",
                transactionType = if (diff > 0) "INFLOW" else "EXPENSE",
                lines = lines
            )
            _uiState.update { state ->
                state.copy(journalEntries = listOf(entry) + state.journalEntries)
            }
            persistEntryAsync(entry)
            AppDebugLogger.i("AmanahWallet", "Menyesuaikan saldo kantong '${wallet.name}': diff = $diff")
        }
    }
}

internal fun AmanahLedgerViewModel.deleteWalletImpl(walletId: String) {
    val target = _uiState.value.wallets.firstOrNull { it.id == walletId }
    _uiState.update { state ->
        val updatedCurrency = state.walletCurrencyConfig.removeWallet(walletId)
        persistWalletCurrencyConfigAsync(updatedCurrency)
        state.copy(
            wallets = state.wallets.filterNot { it.id == walletId },
            walletCurrencyConfig = updatedCurrency
        )
    }
    deleteWalletAsync(walletId)
    AppDebugLogger.w("AmanahWallet", "Menghapus kantong rekening: '${target?.name ?: walletId}'")
    appStateNotifier.notify(
        title = "Kantong Rekening Dihapus",
        message = "Kantong '${target?.name ?: walletId}' telah dihapus.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.setWalletCurrencyRateImpl(
    walletId: String,
    currencyCode: String,
    rateToIdr: Double
) {
    _uiState.update { state ->
        val nextCfg = state.walletCurrencyConfig.withWalletRate(walletId, currencyCode, rateToIdr)
        persistWalletCurrencyConfigAsync(nextCfg)
        state.copy(walletCurrencyConfig = nextCfg)
    }
}

internal fun AmanahLedgerViewModel.persistWalletCurrencyConfigAsync(
    config: com.example.core.wallet.WalletCurrencyConfig
) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try {
            roomDatabase?.settingsDao()?.insertOrUpdate(
                com.example.core.database.SettingsEntity("wallet_currency_rates_json", config.toJson())
            )
        } catch (e: Exception) {
            AppDebugLogger.w("AmanahWallet", "Gagal menyimpan kurs mata uang kantong: ${e.message}")
        }
    }
}

internal fun AmanahLedgerViewModel.transferBetweenWalletsImpl(
    fromWalletId: String,
    toWalletId: String,
    amount: Double,
    adminFee: Double = 0.0,
    note: String = "",
    date: Date = Date(),
    receiptAttachment: ReceiptAttachment? = null
) {
    val fromWallet = _uiState.value.getWallet(fromWalletId) ?: return
    val toWallet = _uiState.value.getWallet(toWalletId) ?: return

    val hijri = HijriCalendarEngine.fromGregorian(date)
    val journalId = UUID.randomUUID().toString()

    val lines = mutableListOf(
        // Debit Rekening Tujuan (Aset Bertambah)
        JournalLine(accountId = toWallet.linkedAccountId, debit = amount, credit = 0.0),
        // Kredit Rekening Asal (Aset Berkurang)
        JournalLine(accountId = fromWallet.linkedAccountId, debit = 0.0, credit = amount + adminFee)
    )

    // Biaya Admin Transfer jika ada
    if (adminFee > 0.0) {
        lines.add(JournalLine(accountId = "acc_other_exp", debit = adminFee, credit = 0.0))
    }

    val fullDesc = "Mutasi Antar-Kantong: ${fromWallet.name} ➔ ${toWallet.name}${if (note.isNotBlank()) " ($note)" else ""}"

    val entry = JournalEntry(
        id = journalId,
        gregorianDate = date,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = fullDesc,
        transactionType = "TRANSFER",
        lines = lines,
        receiptAttachment = receiptAttachment
    )

    val mutation = WalletMutationRecord(
        id = UUID.randomUUID().toString(),
        fromWalletId = fromWalletId,
        toWalletId = toWalletId,
        amount = amount,
        adminFee = adminFee,
        note = note,
        timestampMillis = date.time,
        linkedJournalEntryId = journalId,
        receipt = receiptAttachment
    )

    _uiState.update { state ->
        val updatedMutations = listOf(mutation) + state.walletMutations
        persistWalletMutationsAsync(updatedMutations)
        state.copy(
            journalEntries = listOf(entry) + state.journalEntries,
            walletMutations = updatedMutations
        )
    }
    persistEntryAsync(entry)
    AppDebugLogger.i("AmanahWallet", "Mutasi Antar-Kantong: Rp ${amount.toLong()} dari ${fromWallet.name} ke ${toWallet.name} (Admin: Rp ${adminFee.toLong()})")

    appStateNotifier.notify(
        title = "Mutasi Saldo Berhasil",
        message = "Pindah dana Rp ${AmanahFormatters.formatNumber(amount)} dari ${fromWallet.name} ke ${toWallet.name} sukses tercatat.",
        severity = NotificationSeverity.SUCCESS
    )
}

// ==========================================
// IBADAH GOAL PLANNER (QURBAN, HAJI, UMRAH)
// ==========================================

internal fun AmanahLedgerViewModel.addIbadahGoalImpl(goal: IbadahGoal) {
    _uiState.update { it.copy(ibadahGoals = it.ibadahGoals + goal) }
    persistGoalAsync(goal)
    appStateNotifier.notify(
        title = "Rencana Ibadah Dibuat",
        message = "Target ibadah '${goal.title}' dengan target Rp ${AmanahFormatters.formatNumber(goal.targetAmount)} dimulai. Bismillah!",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.updateIbadahGoalImpl(goal: IbadahGoal) {
    _uiState.update { state ->
        state.copy(ibadahGoals = state.ibadahGoals.map { if (it.id == goal.id) goal else it })
    }
    persistGoalAsync(goal)
    appStateNotifier.notify(
        title = "Rencana Ibadah Diperbarui",
        message = "Target ibadah '${goal.title}' telah diperbarui.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.deleteIbadahGoalImpl(goalId: String) {
    val target = _uiState.value.ibadahGoals.firstOrNull { it.id == goalId }
    _uiState.update { state ->
        state.copy(ibadahGoals = state.ibadahGoals.filterNot { it.id == goalId })
    }
    deleteGoalAsync(goalId)
    appStateNotifier.notify(
        title = "Rencana Ibadah Dihapus",
        message = "Target '${target?.title ?: goalId}' telah dihapus.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.depositToIbadahGoalImpl(
    goalId: String,
    amount: Double,
    sourceWalletId: String,
    notes: String = "",
    receipt: ReceiptAttachment? = null
) {
    val goal = _uiState.value.ibadahGoals.firstOrNull { it.id == goalId } ?: return
    val cleanAmount = kotlin.math.round(amount)
    if (cleanAmount <= 0.0) return

    val sourceWallet = _uiState.value.getWallet(sourceWalletId)
    val fromAccountId = sourceWallet?.linkedAccountId
        ?: if (sourceWalletId.startsWith("acc_")) sourceWalletId else "acc_cash"

    val goalLinkedAccount = _uiState.value.getWallet(goal.linkedWalletId)?.linkedAccountId
        ?: if (goal.linkedWalletId.startsWith("acc_")) goal.linkedWalletId else "acc_bank_special"
    val destAccountId = if (goalLinkedAccount == fromAccountId) {
        if (fromAccountId == "acc_bank_special") "acc_other_asset" else "acc_bank_special"
    } else {
        goalLinkedAccount
    }

    val now = Date()
    val hijri = HijriCalendarEngine.fromGregorian(now)
    val transferEntry = JournalEntry(
        id = "j_ibadah_${UUID.randomUUID().toString().take(8)}",
        gregorianDate = now,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = "Setoran Tabungan Ibadah (${goal.title})${if (notes.isNotBlank()) " - $notes" else ""}",
        transactionType = "TRANSFER",
        lines = listOf(
            JournalLine(accountId = destAccountId, debit = cleanAmount, credit = 0.0),
            JournalLine(accountId = fromAccountId, debit = 0.0, credit = cleanAmount)
        ),
        receiptAttachment = receipt
    )

    val depositRecord = IbadahDepositRecord(
        id = UUID.randomUUID().toString(),
        goalId = goalId,
        amount = cleanAmount,
        sourceWalletId = sourceWalletId,
        fromWalletId = sourceWalletId,
        depositDate = now,
        dateMillis = now.time,
        notes = notes,
        note = notes,
        receipt = receipt
    )

    val newAccumulated = goal.currentAccumulated + cleanAmount
    val isNowCompleted = newAccumulated >= goal.targetAmount
    val updatedGoal = goal.copy(
        currentAccumulated = newAccumulated,
        isCompleted = isNowCompleted
    )

    lateinit var updatedDepositsToPersist: List<IbadahDepositRecord>
    _uiState.update { state ->
        val updatedDeposits = listOf(depositRecord) + state.ibadahDeposits
        updatedDepositsToPersist = updatedDeposits
        state.copy(
            ibadahGoals = state.ibadahGoals.map { if (it.id == goalId) updatedGoal else it },
            ibadahDeposits = updatedDeposits,
            journalEntries = listOf(transferEntry) + state.journalEntries
        )
    }
    persistGoalAsync(updatedGoal)
    persistEntryAsync(transferEntry)
    persistIbadahDepositsAsync(updatedDepositsToPersist)

    appStateNotifier.notify(
        title = if (isNowCompleted) "Alhamdulillah! Target Tercapai" else "Setoran Ibadah Tercatat",
        message = "Setoran Rp ${AmanahFormatters.formatNumber(cleanAmount)} untuk '${goal.title}' berhasil disimpan.${if (isNowCompleted) " Target tabungan ibadah telah genap 100%!" else ""}",
        severity = NotificationSeverity.SUCCESS
    )
}

// ==========================================
// QARDH HASAN (HUTANG & PIUTANG KEBAJIKAN)
// ==========================================

internal fun AmanahLedgerViewModel.addQardhRecordImpl(record: QardhRecord) {
    _uiState.update { current ->
        current.copy(qardhRecords = listOf(record) + current.qardhRecords)
    }
    persistQardhAsync(record)
    appStateNotifier.notify(
        title = "Akad Qardh Tercatat",
        message = "Pencatatan ${record.type.badge} sebesar Rp ${record.totalAmount.toLong()} bersama ${record.counterpartyName} berhasil disimpan.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.updateQardhRecordImpl(record: QardhRecord) {
    _uiState.update { current ->
        current.copy(qardhRecords = current.qardhRecords.map { if (it.id == record.id) record else it })
    }
    persistQardhAsync(record)
    appStateNotifier.notify(
        title = "Catatan Akad Diperbarui",
        message = "Perubahan akad bersama ${record.counterpartyName} berhasil disimpan.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.recordQardhInstallmentImpl(
    qardhId: String,
    amount: Double,
    walletId: String,
    note: String,
    receipt: ReceiptAttachment?
) {
    val targetQardh = _uiState.value.qardhRecords.firstOrNull { it.id == qardhId }
    if (targetQardh == null) {
        appStateNotifier.notify(
            title = "Akad Tidak Ditemukan",
            message = "Data akad Qardh tidak ditemukan.",
            severity = NotificationSeverity.ALERT
        )
        return
    }

    val cleanAmount = kotlin.math.round(amount)
    if (cleanAmount <= 0.0) {
        appStateNotifier.notify(
            title = "Nominal Tidak Valid",
            message = "Nominal cicilan harus lebih besar dari Rp 0.",
            severity = NotificationSeverity.WARNING
        )
        return
    }

    if (cleanAmount > targetQardh.remainingAmount) {
        appStateNotifier.notify(
            title = "Nominal Melebihi Sisa Kewajiban",
            message = "Nominal pelunasan (Rp ${cleanAmount.toLong()}) melebihi sisa kewajiban akad (Rp ${targetQardh.remainingAmount.toLong()}).",
            severity = NotificationSeverity.WARNING
        )
        return
    }

    val realWallet = _uiState.value.getWallet(walletId)
    val resolvedAssetAccountId = realWallet?.linkedAccountId ?: if (walletId.startsWith("acc_")) walletId else "acc_cash"

    val now = Date()
    val hijri = HijriCalendarEngine.fromGregorian(now)
    val journalId = UUID.randomUUID().toString()

    val isPiutang = targetQardh.type == QardhType.PIUTANG_SAYA
    val lines = if (isPiutang) {
        listOf(
            JournalLine(accountId = resolvedAssetAccountId, debit = cleanAmount, credit = 0.0),
            JournalLine(accountId = "acc_receivable", debit = 0.0, credit = cleanAmount)
        )
    } else {
        listOf(
            JournalLine(accountId = "acc_debt", debit = cleanAmount, credit = 0.0),
            JournalLine(accountId = resolvedAssetAccountId, debit = 0.0, credit = cleanAmount)
        )
    }

    val entry = JournalEntry(
        id = journalId,
        gregorianDate = now,
        hijriYear = hijri.year,
        hijriMonth = hijri.month,
        hijriDay = hijri.day,
        description = "${if (isPiutang) "Pelunasan Piutang" else "Cicilan Utang"}: ${targetQardh.counterpartyName} - $note",
        transactionType = if (isPiutang) "INCOME" else "EXPENSE",
        lines = lines
    )

    _uiState.update { current ->
        val updatedList = current.qardhRecords.map { q ->
            if (q.id == qardhId) {
                val installment = QardhInstallment(
                    qardhId = qardhId,
                    amount = cleanAmount,
                    fromWalletId = walletId,
                    note = note,
                    receipt = receipt,
                    linkedJournalEntryId = journalId
                )
                val newRemaining = (q.remainingAmount - cleanAmount).coerceAtLeast(0.0)
                val newStatus = if (newRemaining <= 0.0) QardhStatus.LUNAS else QardhStatus.SEBAGIAN_LUNAS
                q.copy(
                    remainingAmount = newRemaining,
                    status = newStatus,
                    installments = q.installments + installment
                )
            } else {
                q
            }
        }
        current.copy(
            qardhRecords = updatedList,
            journalEntries = listOf(entry) + current.journalEntries
        )
    }
    val updatedQ = _uiState.value.qardhRecords.firstOrNull { it.id == qardhId }
    if (updatedQ != null) persistQardhAsync(updatedQ)
    persistEntryAsync(entry)

    appStateNotifier.notify(
        title = "Pembayaran Cicilan Qardh",
        message = "Pembayaran cicilan Rp ${cleanAmount.toLong()} (${targetQardh.counterpartyName}) berhasil dibukukan ke jurnal & dompet.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.forgiveQardhAsSedekahImpl(qardhId: String) {
    _uiState.update { current ->
        val target = current.qardhRecords.firstOrNull { it.id == qardhId }
        if (target != null && target.remainingAmount > 0) {
            val updatedList = current.qardhRecords.map {
                if (it.id == qardhId) it.copy(remainingAmount = 0.0, status = QardhStatus.DIIKHLASKAN_SEDEKAH)
                else it
            }
            current.copy(qardhRecords = updatedList)
        } else current
    }
    val updatedQ = _uiState.value.qardhRecords.firstOrNull { it.id == qardhId }
    if (updatedQ != null) persistQardhAsync(updatedQ)

    appStateNotifier.notify(
        title = "Alhamdulillah (Amal Sedekah)",
        message = "Piutang telah diikhlaskan menjadi sedekah jariyah. Semoga Allah melipatgandakan pahala kebaikan Anda.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.deleteQardhRecordImpl(qardhId: String) {
    _uiState.update { current ->
        current.copy(qardhRecords = current.qardhRecords.filterNot { it.id == qardhId })
    }
    deleteQardhAsync(qardhId)
}

// ==========================================
// DIREKTORI AMIL & PARAMETER SYARIAH
// ==========================================

internal fun AmanahLedgerViewModel.addAmilInstitutionImpl(institution: AmilInstitution) {
    _uiState.update { st ->
        st.copy(amilInstitutions = listOf(institution) + st.amilInstitutions)
    }
    appStateNotifier.notify(
        title = "Lembaga Berhasil Ditambahkan",
        message = "Lembaga '${institution.name}' berhasil disimpan ke direktori.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.updateAmilInstitutionImpl(institution: AmilInstitution) {
    _uiState.update { st ->
        st.copy(
            amilInstitutions = st.amilInstitutions.map {
                if (it.id == institution.id) institution else it
            }
        )
    }
    appStateNotifier.notify(
        title = "Lembaga Diperbarui",
        message = "Data dan rekening '${institution.name}' berhasil diperbarui.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.deleteAmilInstitutionImpl(institutionId: String) {
    val target = _uiState.value.amilInstitutions.firstOrNull { it.id == institutionId }
    _uiState.update { st ->
        st.copy(amilInstitutions = st.amilInstitutions.filter { it.id != institutionId })
    }
    appStateNotifier.notify(
        title = "Lembaga Dihapus",
        message = "Lembaga '${target?.name ?: institutionId}' telah dihapus dari direktori.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.resetAmilInstitutionsToDefaultImpl() {
    _uiState.update { st ->
        st.copy(amilInstitutions = AmilDirectoryRepository.verifiedInstitutions)
    }
    appStateNotifier.notify(
        title = "Direktori Direset",
        message = "Daftar lembaga amil dikembalikan ke data resmi terverifikasi standar.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.updateShariahConfigImpl(config: ShariahRulesConfig) {
    _uiState.update { it.copy(shariahConfig = config) }
    viewModelScope.launch {
        repository?.saveShariahConfig(config)
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
    AppDebugLogger.i("AmanahShariah", "Parameter syariah diperbarui: Nisab ${config.goldNisabGram}g emas (${config.selectedMazhab.displayName})")
    appStateNotifier.notify(
        title = "Parameter Syariah Diperbarui",
        message = "Kaidah hisab nisab ${config.goldNisabGram}g emas (${config.selectedMazhab.displayName}) aktif.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.saveShariahRulingImpl(ruling: ShariahRuling) {
    _uiState.update { st ->
        val exists = st.shariahRulings.any { it.id == ruling.id }
        val updatedList = if (exists) {
            st.shariahRulings.map { if (it.id == ruling.id) ruling else it }
        } else {
            listOf(ruling) + st.shariahRulings
        }
        st.copy(shariahRulings = updatedList)
    }
    viewModelScope.launch {
        repository?.saveShariahRuling(ruling)
    }
    AppDebugLogger.i("AmanahShariah", "Menyimpan Kaidah/Fatwa: '${ruling.title}' (${ruling.authority})")
    appStateNotifier.notify(
        title = "Rujukan Hukum / Fatwa Disimpan",
        message = "${ruling.authority}: '${ruling.title}' berhasil disimpan.",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.deleteShariahRulingImpl(rulingId: String) {
    val target = _uiState.value.shariahRulings.firstOrNull { it.id == rulingId }
    _uiState.update { st ->
        st.copy(shariahRulings = st.shariahRulings.filterNot { it.id == rulingId })
    }
    viewModelScope.launch {
        repository?.deleteShariahRuling(rulingId)
    }
    AppDebugLogger.w("AmanahShariah", "Menghapus rujukan hukum/fatwa: '${target?.title ?: rulingId}'")
    appStateNotifier.notify(
        title = "Rujukan Dihapus",
        message = "Entri rujukan hukum '${target?.title ?: rulingId}' telah dihapus.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.toggleRulingEnabledImpl(rulingId: String) {
    val target = _uiState.value.shariahRulings.firstOrNull { it.id == rulingId } ?: return
    val updated = target.copy(isEnabled = !target.isEnabled)
    AppDebugLogger.i("AmanahShariah", "Mengubah status fatwa '${target.title}' menjadi: ${updated.isEnabled}")
    saveShariahRuling(updated)
}

internal fun AmanahLedgerViewModel.resetShariahRulingsToDefaultImpl() {
    viewModelScope.launch {
        val defaults = ShariahDefaultRulings.defaults
        for (r in defaults) {
            repository?.saveShariahRuling(r)
        }
        _uiState.update { it.copy(shariahRulings = defaults) }
        AppDebugLogger.w("AmanahShariah", "Mereset daftar rujukan fatwa dan dalil ke konfigurasi standar DSN-MUI.")
        appStateNotifier.notify(
            title = "Kaidah & Fatwa Direset",
            message = "Rujukan hukum dan fatwa DSN-MUI dikembalikan ke standar acuan resmi.",
            severity = NotificationSeverity.INFO
        )
    }
}
