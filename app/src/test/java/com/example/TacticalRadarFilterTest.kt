package com.example

import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.budget.BudgetAllocation
import com.example.core.ibadah.IbadahDepositRecord
import com.example.core.state.AmanahLedgerUiState
import com.example.presentation.screens.tactical.RadarIsrafStatus
import com.example.presentation.screens.tactical.TacticalRadarCategory
import com.example.presentation.screens.tactical.TacticalRadarEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class TacticalRadarFilterTest {

    private fun sampleState(): AmanahLedgerUiState {
        val accounts = listOf(
            Account("acc_cash", "101", "Kas Tunai", AccountCategory.ASSET),
            Account("acc_bank", "102", "Bank Syariah", AccountCategory.ASSET),
            Account("acc_bank_special", "103", "Tabungan Khusus", AccountCategory.ASSET),
            Account("acc_vault", "201", "Virtual Infaq Vault", AccountCategory.LIABILITY),
            Account("acc_living", "501", "Biaya Hidup", AccountCategory.EXPENSE),
            Account("acc_disbursed", "502", "Infaq Tersalurkan", AccountCategory.EXPENSE),
            Account("acc_salary", "401", "Gaji Kasab", AccountCategory.INCOME_KASAB)
        )

        val now = 1_770_000_000_000L
        val entries = listOf(
            // 1. Operasional + kontribusi Infaq Vault otomatis
            JournalEntry(
                id = "e_inflow",
                gregorianDate = Date(now - 4_000_000L),
                hijriYear = 1448,
                hijriMonth = 6,
                hijriDay = 10,
                description = "Gaji Bulanan",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_bank", debit = 10_000_000.0),
                    JournalLine("acc_salary", credit = 9_500_000.0),
                    JournalLine("acc_vault", credit = 500_000.0)
                )
            ),
            // 2. Operasional belanja
            JournalEntry(
                id = "e_ops",
                gregorianDate = Date(now - 3_000_000L),
                hijriYear = 1448,
                hijriMonth = 6,
                hijriDay = 11,
                description = "Belanja Kebutuhan Pokok",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine("acc_living", debit = 250_000.0),
                    JournalLine("acc_cash", credit = 250_000.0)
                )
            ),
            // 3. Penyaluran Infaq langsung
            JournalEntry(
                id = "e_infaq",
                gregorianDate = Date(now - 2_000_000L),
                hijriYear = 1448,
                hijriMonth = 6,
                hijriDay = 12,
                description = "Penyaluran Infaq Anak Yatim",
                transactionType = "INFAQ_PAYOUT",
                lines = listOf(
                    JournalLine("acc_disbursed", debit = 300_000.0),
                    JournalLine("acc_bank", credit = 300_000.0)
                )
            ),
            // 4. Penyaluran Zakat
            JournalEntry(
                id = "e_zakat",
                gregorianDate = Date(now - 1_000_000L),
                hijriYear = 1448,
                hijriMonth = 6,
                hijriDay = 13,
                description = "Pembayaran Zakat Maal Tahunan",
                transactionType = "ZAKAT",
                lines = listOf(
                    JournalLine("acc_zakat_payable", debit = 2_500_000.0),
                    JournalLine("acc_bank", credit = 2_500_000.0)
                )
            ),
            // 5. Mutasi Tabungan
            JournalEntry(
                id = "e_tabungan",
                gregorianDate = Date(now - 500_000L),
                hijriYear = 1448,
                hijriMonth = 6,
                hijriDay = 14,
                description = "Transfer ke Tabungan Khusus",
                transactionType = "TRANSFER",
                lines = listOf(
                    JournalLine("acc_bank_special", debit = 1_500_000.0),
                    JournalLine("acc_bank", credit = 1_500_000.0)
                )
            )
        )

        val ibadahDeposit = IbadahDepositRecord(
            id = "dep_1",
            goalId = "goal_qurban",
            amount = 750_000.0,
            dateMillis = now - 100_000L,
            notes = "Setoran Tabungan Qurban"
        )

        return AmanahLedgerUiState(
            accounts = accounts,
            journalEntries = entries,
            ibadahDeposits = listOf(ibadahDeposit)
        )
    }

    @Test
    fun `filter Semua plots all categories and counts accurately`() {
        val snapshot = TacticalRadarEngine.buildSnapshot(
            state = sampleState(),
            selectedCategory = TacticalRadarCategory.ALL
        )

        assertEquals(6, snapshot.matchingCount)
        assertEquals(6, snapshot.blips.size)
        assertEquals(2, snapshot.categoryCounts[TacticalRadarCategory.INFAQ]) // e_infaq + vault credit from e_inflow
        assertEquals(1, snapshot.categoryCounts[TacticalRadarCategory.ZAKAT])
        assertEquals(2, snapshot.categoryCounts[TacticalRadarCategory.OPERASIONAL])
        assertEquals(2, snapshot.categoryCounts[TacticalRadarCategory.TABUNGAN])
        assertTrue(snapshot.blips.all { it.normalizedRadius in 0.16f..0.86f })
    }

    @Test
    fun `filter Infaq includes direct infaq payout and vault allocations`() {
        val snapshot = TacticalRadarEngine.buildSnapshot(
            state = sampleState(),
            selectedCategory = TacticalRadarCategory.INFAQ
        )

        assertEquals(2, snapshot.matchingCount)
        assertEquals(800_000.0, snapshot.totalFilteredAmount, 0.01)
        assertTrue(snapshot.blips.all { it.category == TacticalRadarCategory.INFAQ })
    }

    @Test
    fun `filter Zakat isolates zakat entries only`() {
        val snapshot = TacticalRadarEngine.buildSnapshot(
            state = sampleState(),
            selectedCategory = TacticalRadarCategory.ZAKAT
        )

        assertEquals(1, snapshot.matchingCount)
        assertEquals(2_500_000.0, snapshot.totalFilteredAmount, 0.01)
        assertEquals(TacticalRadarCategory.ZAKAT, snapshot.blips.single().category)
    }

    @Test
    fun `filter Operasional isolates operational inflow and expense entries`() {
        val snapshot = TacticalRadarEngine.buildSnapshot(
            state = sampleState(),
            selectedCategory = TacticalRadarCategory.OPERASIONAL
        )

        assertEquals(2, snapshot.matchingCount)
        assertEquals(10_250_000.0, snapshot.totalFilteredAmount, 0.01)
        assertTrue(snapshot.blips.all { it.category == TacticalRadarCategory.OPERASIONAL })
    }

    @Test
    fun `filter Tabungan captures transfers and ibadah savings deposits`() {
        val snapshot = TacticalRadarEngine.buildSnapshot(
            state = sampleState(),
            selectedCategory = TacticalRadarCategory.TABUNGAN
        )

        assertEquals(2, snapshot.matchingCount)
        assertEquals(2_250_000.0, snapshot.totalFilteredAmount, 0.01)
        assertTrue(snapshot.blips.all { it.category == TacticalRadarCategory.TABUNGAN })
    }

    @Test
    fun `buildInspectionReport flags over-budget israf deviation and filters transactions`() {
        val now = System.currentTimeMillis()
        val accounts = listOf(
            Account("acc_cash", "101", "Kas Tunai", AccountCategory.ASSET),
            Account("acc_living", "501", "Biaya Hidup", AccountCategory.EXPENSE),
            Account("acc_disbursed", "502", "Infaq Tersalurkan", AccountCategory.EXPENSE)
        )
        val entries = listOf(
            JournalEntry(
                id = "e_over",
                gregorianDate = Date(now - 60_000L),
                hijriYear = 1448,
                hijriMonth = 6,
                hijriDay = 15,
                description = "Belanja Melebihi Pagu",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine("acc_living", debit = 1_250_000.0),
                    JournalLine("acc_cash", credit = 1_250_000.0)
                )
            ),
            JournalEntry(
                id = "e_inf",
                gregorianDate = Date(now - 30_000L),
                hijriYear = 1448,
                hijriMonth = 6,
                hijriDay = 15,
                description = "Sedekah Yatim",
                transactionType = "INFAQ_PAYOUT",
                lines = listOf(
                    JournalLine("acc_disbursed", debit = 200_000.0),
                    JournalLine("acc_cash", credit = 200_000.0)
                )
            )
        )
        val budgets = listOf(
            BudgetAllocation(
                id = "b_living",
                accountId = "acc_living",
                categoryName = "Biaya Hidup",
                monthlyLimit = 1_000_000.0
            )
        )
        val state = AmanahLedgerUiState(
            accounts = accounts,
            journalEntries = entries,
            budgets = budgets,
            israfWarningThresholdPercent = 80
        )

        val opsReport = TacticalRadarEngine.buildInspectionReport(
            state = state,
            selectedCategory = TacticalRadarCategory.OPERASIONAL,
            nowMillis = now
        )

        assertEquals(1, opsReport.filteredTransactions.size)
        assertTrue(opsReport.filteredTransactions.single().isIsrafFlagged)
        assertEquals(1, opsReport.overBudgetCount)
        assertEquals(250_000.0, opsReport.totalExcessIsrafAmount, 0.01)
        assertEquals(RadarIsrafStatus.OVER_BUDGET, opsReport.budgetDeviations.single().status)

        val infaqReport = TacticalRadarEngine.buildInspectionReport(
            state = state,
            selectedCategory = TacticalRadarCategory.INFAQ,
            nowMillis = now
        )
        assertEquals(1, infaqReport.filteredTransactions.size)
        assertEquals("Sedekah Yatim", infaqReport.filteredTransactions.single().title)
    }
}
