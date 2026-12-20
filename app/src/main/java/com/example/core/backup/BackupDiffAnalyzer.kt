package com.example.core.backup

import androidx.compose.runtime.Immutable
import com.example.core.accounting.JournalEntry
import com.example.core.budget.BudgetAllocation
import com.example.core.ibadah.IbadahGoal
import com.example.core.infaq.InfaqDistributionRecord
import com.example.core.qardh.QardhRecord
import com.example.core.sync.CloudRestorePayload
import com.example.core.wallet.WalletAccount
import com.example.core.wallet.WalletCurrencyConfig
import kotlin.math.abs

@Immutable
data class BackupDiffSummary(
    val sourceTitle: String,
    val replaceMode: Boolean,
    val currentEntriesCount: Int,
    val incomingEntriesCount: Int,
    val addedEntriesCount: Int,
    val updatedEntriesCount: Int,
    val removedEntriesCount: Int,
    val currentWalletsCount: Int,
    val incomingWalletsCount: Int,
    val addedWalletsCount: Int,
    val removedWalletsCount: Int,
    val addedGoalsCount: Int,
    val addedQardhCount: Int,
    val addedBudgetsCount: Int,
    val addedDistributionsCount: Int,
    val currentTotalIncome: Double,
    val incomingTotalIncome: Double,
    val currentTotalExpense: Double,
    val incomingTotalExpense: Double,
    val currencyConfigsChangedCount: Int,
    val preferencesWillUpdate: Boolean,
    val highlights: List<String> = emptyList()
) {
    val netIncomeDelta: Double get() = incomingTotalIncome - currentTotalIncome
    val netExpenseDelta: Double get() = incomingTotalExpense - currentTotalExpense
    val totalChangesCount: Int
        get() = addedEntriesCount + updatedEntriesCount + removedEntriesCount +
            addedWalletsCount + removedWalletsCount + addedGoalsCount +
            addedQardhCount + addedBudgetsCount + addedDistributionsCount +
            currencyConfigsChangedCount + if (preferencesWillUpdate) 1 else 0
}

data class LocalLedgerSnapshotForDiff(
    val entries: List<JournalEntry>,
    val wallets: List<WalletAccount>,
    val goals: List<IbadahGoal>,
    val qardhRecords: List<QardhRecord>,
    val budgets: List<BudgetAllocation>,
    val distributions: List<InfaqDistributionRecord>,
    val walletCurrencyConfig: WalletCurrencyConfig = WalletCurrencyConfig()
)

object BackupDiffAnalyzer {

    fun analyzeLocalRestore(
        current: LocalLedgerSnapshotForDiff,
        restoreSuccess: RestoreResult.Success
    ): BackupDiffSummary {
        return computeDiff(
            sourceTitle = "Cadangan JSON Lokal (v${restoreSuccess.manifest.schemaVersion})",
            replaceMode = true,
            current = current,
            incomingEntries = restoreSuccess.restoredEntries,
            incomingWallets = if (restoreSuccess.restoredWallets.isNotEmpty()) restoreSuccess.restoredWallets else current.wallets,
            incomingGoals = if (restoreSuccess.restoredGoals.isNotEmpty()) restoreSuccess.restoredGoals else current.goals,
            incomingQardh = if (restoreSuccess.restoredQardh.isNotEmpty()) restoreSuccess.restoredQardh else current.qardhRecords,
            incomingBudgets = if (restoreSuccess.restoredBudgets.isNotEmpty()) restoreSuccess.restoredBudgets else current.budgets,
            incomingDistributions = if (restoreSuccess.restoredDistributions.isNotEmpty()) restoreSuccess.restoredDistributions else current.distributions,
            incomingPreferences = restoreSuccess.restoredPreferences
        )
    }

    fun analyzeCloudRestore(
        current: LocalLedgerSnapshotForDiff,
        cloudPayload: CloudRestorePayload,
        replaceMode: Boolean
    ): BackupDiffSummary {
        return computeDiff(
            sourceTitle = if (replaceMode) "Cloud Firestore (Ganti Total)" else "Cloud Firestore (Gabungkan)",
            replaceMode = replaceMode,
            current = current,
            incomingEntries = cloudPayload.entries,
            incomingWallets = cloudPayload.wallets,
            incomingGoals = cloudPayload.goals,
            incomingQardh = cloudPayload.qardh,
            incomingBudgets = cloudPayload.budgets,
            incomingDistributions = cloudPayload.distributions,
            incomingPreferences = cloudPayload.preferences
        )
    }

    private fun computeDiff(
        sourceTitle: String,
        replaceMode: Boolean,
        current: LocalLedgerSnapshotForDiff,
        incomingEntries: List<JournalEntry>,
        incomingWallets: List<WalletAccount>,
        incomingGoals: List<IbadahGoal>,
        incomingQardh: List<QardhRecord>,
        incomingBudgets: List<BudgetAllocation>,
        incomingDistributions: List<InfaqDistributionRecord>,
        incomingPreferences: BackupPreferencesSnapshot?
    ): BackupDiffSummary {
        val currentEntryById = current.entries.associateBy { it.id }
        val incomingEntryById = incomingEntries.associateBy { it.id }

        var addedEntries = 0
        var updatedEntries = 0
        for (entry in incomingEntries) {
            val prev = currentEntryById[entry.id]
            if (prev == null) {
                addedEntries++
            } else if (
                prev.description != entry.description ||
                prev.transactionType != entry.transactionType ||
                prev.gregorianDate.time != entry.gregorianDate.time ||
                abs(prev.totalDebit - entry.totalDebit) > 0.01
            ) {
                updatedEntries++
            }
        }
        val removedEntries = if (replaceMode) {
            current.entries.count { !incomingEntryById.containsKey(it.id) }
        } else {
            0
        }

        val effectiveEntries = if (replaceMode) {
            incomingEntries
        } else {
            (currentEntryById + incomingEntryById).values.toList()
        }

        val currentWalletIds = current.wallets.map { it.id }.toSet()
        val incomingWalletIds = incomingWallets.map { it.id }.toSet()
        val addedWallets = incomingWallets.count { it.id !in currentWalletIds }
        val removedWallets = if (replaceMode && incomingWallets.isNotEmpty()) {
            current.wallets.count { it.id !in incomingWalletIds }
        } else {
            0
        }

        val currentGoalIds = current.goals.map { it.id }.toSet()
        val addedGoals = incomingGoals.count { it.id !in currentGoalIds }

        val currentQardhIds = current.qardhRecords.map { it.id }.toSet()
        val addedQardh = incomingQardh.count { it.id !in currentQardhIds }

        val currentBudgetIds = current.budgets.map { it.id }.toSet()
        val addedBudgets = incomingBudgets.count { it.id !in currentBudgetIds }

        val currentDistIds = current.distributions.map { it.id }.toSet()
        val addedDistributions = incomingDistributions.count { it.id !in currentDistIds }

        val curIncome = sumEntriesByType(current.entries, setOf("INCOME", "INCOME_KASAB", "INCOME_NON_KASAB"))
        val incIncome = sumEntriesByType(effectiveEntries, setOf("INCOME", "INCOME_KASAB", "INCOME_NON_KASAB"))

        val curExpense = sumEntriesByType(current.entries, setOf("EXPENSE", "INFAQ_SEDEKAH", "ZAKAT_PAYMENT"))
        val incExpense = sumEntriesByType(effectiveEntries, setOf("EXPENSE", "INFAQ_SEDEKAH", "ZAKAT_PAYMENT"))

        val incomingCurrencyConfig = incomingPreferences?.walletCurrencyRatesJson
            ?.let { WalletCurrencyConfig.fromJson(it) }
        val currencyChanges = if (incomingCurrencyConfig != null) {
            val allKeys = current.walletCurrencyConfig.ratesByWalletId.keys + incomingCurrencyConfig.ratesByWalletId.keys
            allKeys.count { key ->
                current.walletCurrencyConfig.ratesByWalletId[key] != incomingCurrencyConfig.ratesByWalletId[key]
            }
        } else {
            0
        }

        val highlights = buildList {
            if (addedEntries > 0) add("+$addedEntries transaksi baru akan ditambahkan")
            if (updatedEntries > 0) add("~$updatedEntries transaksi mengalami perubahan nominal/deskripsi")
            if (removedEntries > 0) add("-$removedEntries transaksi lokal tidak ada di cadangan & akan diganti")
            if (addedWallets > 0 || removedWallets > 0) add("Kantong rekening: +$addedWallets baru / -$removedWallets dihapus")
            if (addedGoals > 0) add("+$addedGoals target tabungan ibadah baru")
            if (addedQardh > 0) add("+$addedQardh catatan Qardh Hasan baru")
            if (addedBudgets > 0) add("+$addedBudgets pos anggaran baru")
            if (addedDistributions > 0) add("+$addedDistributions riwayat penyaluran Infaq/Zakat baru")
            if (currencyChanges > 0) add("$currencyChanges pengaturan kurs multi-mata uang kantong berubah")
            if (incomingPreferences != null) add("Preferensi aplikasi, aturan syariah & jadwal notifikasi akan disinkronkan")
            if (isEmpty()) add("Data cadangan identik dengan catatan lokal saat ini")
        }

        return BackupDiffSummary(
            sourceTitle = sourceTitle,
            replaceMode = replaceMode,
            currentEntriesCount = current.entries.size,
            incomingEntriesCount = effectiveEntries.size,
            addedEntriesCount = addedEntries,
            updatedEntriesCount = updatedEntries,
            removedEntriesCount = removedEntries,
            currentWalletsCount = current.wallets.size,
            incomingWalletsCount = if (replaceMode) incomingWallets.size else (currentWalletIds + incomingWalletIds).size,
            addedWalletsCount = addedWallets,
            removedWalletsCount = removedWallets,
            addedGoalsCount = addedGoals,
            addedQardhCount = addedQardh,
            addedBudgetsCount = addedBudgets,
            addedDistributionsCount = addedDistributions,
            currentTotalIncome = curIncome,
            incomingTotalIncome = incIncome,
            currentTotalExpense = curExpense,
            incomingTotalExpense = incExpense,
            currencyConfigsChangedCount = currencyChanges,
            preferencesWillUpdate = incomingPreferences != null,
            highlights = highlights
        )
    }

    private fun sumEntriesByType(entries: List<JournalEntry>, types: Set<String>): Double {
        return entries.filter { it.transactionType in types }.sumOf { it.totalDebit }
    }
}
