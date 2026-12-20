package com.example

import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.audit.TrialBalanceReconciliationEngine
import com.example.core.grounding.QawaidAndIjmaDatabase
import com.example.core.grounding.QawaidSourceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class QawaidAndReconciliationTest {

    @Test
    fun qawaidAndIjmaDatabase_containsCompleteNonTruncatedEntries() {
        val entries = QawaidAndIjmaDatabase.allEntries
        assertTrue("Expected at least 16 Qawaid/Ijma entries", entries.size >= 16)

        val uniqueIds = entries.map { it.id }.toSet()
        assertEquals("All Qawaid entry IDs must be unique", entries.size, uniqueIds.size)

        QawaidSourceType.entries.forEach { sourceType ->
            assertTrue(
                "Expected at least one entry for $sourceType",
                entries.any { it.sourceType == sourceType }
            )
        }

        entries.forEach { entry ->
            assertTrue("${entry.id} title must not be blank", entry.title.isNotBlank())
            assertTrue("${entry.id} arabicMaxim must not be blank", entry.arabicMaxim.isNotBlank())
            assertTrue("${entry.id} transliteration must not be blank", entry.transliteration.isNotBlank())
            assertTrue("${entry.id} translationId must not be blank", entry.translationId.isNotBlank())
            assertTrue("${entry.id} originBasis must not be blank", entry.originBasis.isNotBlank())
            assertTrue("${entry.id} detailedExplanation must not be blank", entry.detailedExplanation.isNotBlank())
            assertTrue("${entry.id} financialApplication must not be blank", entry.financialApplication.isNotBlank())
            assertTrue("${entry.id} additionalSources must not be empty", entry.additionalSources.isNotEmpty())
            assertFalse("${entry.id} arabicMaxim must not contain ellipsis", entry.arabicMaxim.contains("...") || entry.arabicMaxim.contains("…"))
            assertFalse("${entry.id} translationId must not contain ellipsis", entry.translationId.contains("...") || entry.translationId.contains("…"))
        }
    }

    @Test
    fun trialBalanceReconciliation_verifiesBalancedAndDetectsUnbalancedAndNegativeWallets() {
        val accounts = listOf(
            Account(id = "acc_cash", code = "101", name = "Tunai", category = AccountCategory.ASSET),
            Account(id = "acc_bank", code = "102", name = "Bank Syariah", category = AccountCategory.ASSET),
            Account(id = "acc_salary", code = "401", name = "Gaji", category = AccountCategory.INCOME_KASAB),
            Account(id = "acc_living", code = "501", name = "Konsumsi", category = AccountCategory.EXPENSE),
            Account(id = "acc_vault", code = "201", name = "Infaq Vault", category = AccountCategory.LIABILITY)
        )

        val balancedEntries = listOf(
            JournalEntry(
                id = "j1",
                gregorianDate = Date(),
                hijriYear = 1448,
                hijriMonth = 5,
                hijriDay = 10,
                description = "Gaji Bulanan",
                transactionType = "INCOME",
                lines = listOf(
                    JournalLine(accountId = "acc_cash", debit = 5_000_000.0, credit = 0.0),
                    JournalLine(accountId = "acc_salary", debit = 0.0, credit = 4_875_000.0),
                    JournalLine(accountId = "acc_vault", debit = 0.0, credit = 125_000.0)
                )
            ),
            JournalEntry(
                id = "j2",
                gregorianDate = Date(),
                hijriYear = 1448,
                hijriMonth = 5,
                hijriDay = 12,
                description = "Belanja Harian",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine(accountId = "acc_living", debit = 500_000.0, credit = 0.0),
                    JournalLine(accountId = "acc_cash", debit = 0.0, credit = 500_000.0)
                )
            )
        )

        val cleanReport = TrialBalanceReconciliationEngine.evaluate(accounts, balancedEntries)
        assertTrue(cleanReport.isGloballyBalanced)
        assertEquals(0, cleanReport.unbalancedEntries.size)
        assertEquals(0, cleanReport.negativeAssetCount)
        assertEquals(5_500_000.0, cleanReport.totalDebit, 0.01)
        assertEquals(5_500_000.0, cleanReport.totalCredit, 0.01)
        assertEquals(4_500_000.0, cleanReport.totalLiquidAssets, 0.01)
        assertEquals(125_000.0, cleanReport.totalInfaqVaultBalance, 0.01)
        assertEquals("SEIMBANG & TERVERIFIKASI", cleanReport.summaryStatusLabel)

        val anomalyEntries = balancedEntries + listOf(
            JournalEntry(
                id = "j_overdraft",
                gregorianDate = Date(),
                hijriYear = 1448,
                hijriMonth = 5,
                hijriDay = 13,
                description = "Penarikan Bank Minus",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine(accountId = "acc_living", debit = 200_000.0, credit = 0.0),
                    JournalLine(accountId = "acc_bank", debit = 0.0, credit = 200_000.0)
                )
            )
        )

        val anomalyReport = TrialBalanceReconciliationEngine.evaluate(accounts, anomalyEntries)
        assertTrue(anomalyReport.isGloballyBalanced)
        assertEquals(0, anomalyReport.unbalancedEntries.size)
        assertEquals(1, anomalyReport.negativeAssetCount)
        assertEquals("SEIMBANG (1 DOMPET NEGATIF)", anomalyReport.summaryStatusLabel)
        assertTrue(anomalyReport.walletBalances.first { it.accountId == "acc_bank" }.isNegativeAnomaly)
        assertEquals(-200_000.0, anomalyReport.walletBalances.first { it.accountId == "acc_bank" }.ledgerBalance, 0.01)

        var threwOnUnbalanced = false
        try {
            JournalEntry(
                id = "j_unbalanced",
                gregorianDate = Date(),
                hijriYear = 1448,
                hijriMonth = 5,
                hijriDay = 14,
                description = "Jurnal Selisih Uji",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine(accountId = "acc_living", debit = 100_000.0, credit = 0.0),
                    JournalLine(accountId = "acc_cash", debit = 0.0, credit = 80_000.0)
                )
            )
        } catch (_: IllegalArgumentException) {
            threwOnUnbalanced = true
        }
        assertTrue("Double-entry JournalEntry must reject unbalanced lines", threwOnUnbalanced)
    }
}
