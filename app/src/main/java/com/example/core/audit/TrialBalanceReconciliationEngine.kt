package com.example.core.audit

import androidx.compose.runtime.Immutable
import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import kotlin.math.abs

@Immutable
data class UnbalancedEntryIssue(
    val entryId: String,
    val description: String,
    val totalDebit: Double,
    val totalCredit: Double,
    val variance: Double
)

@Immutable
data class WalletLedgerVariance(
    val accountId: String,
    val accountName: String,
    val ledgerBalance: Double,
    val isNegativeAnomaly: Boolean
)

@Immutable
data class TrialBalanceReconciliationReport(
    val totalEntriesChecked: Int,
    val totalDebit: Double,
    val totalCredit: Double,
    val globalVariance: Double,
    val isGloballyBalanced: Boolean,
    val unbalancedEntries: List<UnbalancedEntryIssue>,
    val walletBalances: List<WalletLedgerVariance>,
    val negativeAssetCount: Int,
    val totalLiquidAssets: Double,
    val totalInfaqVaultBalance: Double,
    val summaryStatusLabel: String
)

/**
 * Mesin audit pembukuan berpasangan (double-entry trial balance) & rekonsiliasi saldo dompet.
 * Memverifikasi kesetimbangan Debit == Kredit secara global maupun per-jurnal,
 * sekaligus mendeteksi potensi saldo aset negatif atau selisih tak wajar.
 */
object TrialBalanceReconciliationEngine {
    private const val TOLERANCE = 0.5

    fun evaluate(
        accounts: List<Account>,
        journalEntries: List<JournalEntry>
    ): TrialBalanceReconciliationReport {
        var totalDebit = 0.0
        var totalCredit = 0.0
        val balanceByAccount = mutableMapOf<String, Double>()
        val unbalanced = mutableListOf<UnbalancedEntryIssue>()

        for (entry in journalEntries) {
            var entryDebit = 0.0
            var entryCredit = 0.0
            for (line in entry.lines) {
                entryDebit += line.debit
                entryCredit += line.credit
                totalDebit += line.debit
                totalCredit += line.credit
                val current = balanceByAccount[line.accountId] ?: 0.0
                balanceByAccount[line.accountId] = current + (line.debit - line.credit)
            }
            val diff = entryDebit - entryCredit
            if (abs(diff) > TOLERANCE) {
                unbalanced += UnbalancedEntryIssue(
                    entryId = entry.id,
                    description = entry.description.ifBlank { "(Tanpa Keterangan)" },
                    totalDebit = entryDebit,
                    totalCredit = entryCredit,
                    variance = diff
                )
            }
        }

        val assetAccounts = accounts.filter { it.category == AccountCategory.ASSET }
        val walletVariances = assetAccounts.map { acc ->
            val bal = balanceByAccount[acc.id] ?: 0.0
            WalletLedgerVariance(
                accountId = acc.id,
                accountName = acc.name,
                ledgerBalance = bal,
                isNegativeAnomaly = bal < -TOLERANCE
            )
        }.sortedBy { it.accountName }

        val negativeAssets = walletVariances.count { it.isNegativeAnomaly }
        val globalVariance = totalDebit - totalCredit
        val isBalanced = abs(globalVariance) <= TOLERANCE && unbalanced.isEmpty()

        // Virtual Infaq Vault (`acc_vault`) is a Liability/Trust fund: credit - debit
        val vaultRaw = balanceByAccount["acc_vault"] ?: 0.0
        val vaultBalance = (-vaultRaw).coerceAtLeast(0.0)
        val totalLiquidAssets = walletVariances.sumOf { it.ledgerBalance }

        val statusLabel = when {
            isBalanced && negativeAssets == 0 -> "SEIMBANG & TERVERIFIKASI"
            isBalanced && negativeAssets > 0 -> "SEIMBANG (${negativeAssets} DOMPET NEGATIF)"
            else -> "PERLU REKONSILIASI (${unbalanced.size} JURNAL)"
        }

        return TrialBalanceReconciliationReport(
            totalEntriesChecked = journalEntries.size,
            totalDebit = totalDebit,
            totalCredit = totalCredit,
            globalVariance = globalVariance,
            isGloballyBalanced = isBalanced,
            unbalancedEntries = unbalanced,
            walletBalances = walletVariances,
            negativeAssetCount = negativeAssets,
            totalLiquidAssets = totalLiquidAssets,
            totalInfaqVaultBalance = vaultBalance,
            summaryStatusLabel = statusLabel
        )
    }
}
