package com.example

import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.analytics.ShariahProjectionEngine
import com.example.core.budget.BudgetAllocation
import com.example.core.scheduler.RecurringFrequency
import com.example.core.scheduler.RecurringTransaction
import com.example.core.scheduler.RecurringType
import com.example.core.state.AmanahLedgerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ShariahProjectionEngineTest {

    private fun baseAccounts(): List<Account> = listOf(
        Account("acc_bank", "101", "Bank Syariah", AccountCategory.ASSET),
        Account("acc_vault", "201", "Virtual Infaq Vault", AccountCategory.LIABILITY),
        Account("acc_salary", "401", "Gaji Kasab", AccountCategory.INCOME_KASAB),
        Account("acc_living", "501", "Kebutuhan Pokok", AccountCategory.EXPENSE)
    )

    @Test
    fun `recurring transactions project monthly net savings, haul balance, and zakat accurately`() {
        val now = 1_770_000_000_000L
        // Saldo awal aset Bank = 80.000.000, Vault = 2.000.000 (bukan milik pribadi)
        val entries = listOf(
            JournalEntry(
                id = "j1",
                gregorianDate = Date(now - 10L * 24 * 60 * 60 * 1000),
                hijriYear = 1448,
                hijriMonth = 6,
                hijriDay = 5,
                description = "Saldo Awal Kas & Vault",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_bank", debit = 82_000_000.0),
                    JournalLine("acc_salary", credit = 80_000_000.0),
                    JournalLine("acc_vault", credit = 2_000_000.0)
                )
            )
        )

        val recurring = listOf(
            RecurringTransaction(
                title = "Gaji Bulanan",
                type = RecurringType.INCOME,
                amount = 15_000_000.0,
                categoryAccountId = "acc_salary",
                assetAccountId = "acc_bank",
                frequency = RecurringFrequency.MONTHLY,
                customInfaqRate = 0.10, // Net 13.500.000, Infaq 1.500.000
                isActive = true
            ),
            RecurringTransaction(
                title = "Biaya Hidup Bulanan",
                type = RecurringType.EXPENSE,
                amount = 5_000_000.0,
                categoryAccountId = "acc_living",
                assetAccountId = "acc_bank",
                frequency = RecurringFrequency.MONTHLY,
                isActive = true
            ),
            RecurringTransaction(
                title = "Tagihan Nonaktif",
                type = RecurringType.EXPENSE,
                amount = 99_000_000.0,
                categoryAccountId = "acc_living",
                assetAccountId = "acc_bank",
                frequency = RecurringFrequency.MONTHLY,
                isActive = false
            )
        )

        val state = AmanahLedgerUiState(
            accounts = baseAccounts(),
            journalEntries = entries,
            recurringTransactions = recurring,
            goldPricePerGram = 1_400_000.0, // 85g * 1.4jt = 119.000.000
            haulStartDate = now - (54L * 24 * 60 * 60 * 1000), // 300 hari tersisa
            budgets = listOf(BudgetAllocation("b1", "acc_living", "Kebutuhan Pokok", 5_000_000.0))
        )

        val proj = ShariahProjectionEngine.compute(state, nowMillis = now)

        assertEquals(13_500_000.0, proj.recurringMonthlyIncome, 1.0)
        assertEquals(1_500_000.0, proj.recurringMonthlyInfaq, 1.0)
        assertEquals(5_000_000.0, proj.recurringMonthlyExpense, 1.0)
        assertEquals(2, proj.activeRecurringCount)
        assertEquals(300, proj.haulDaysRemaining)

        // Karena net savings > 0, proyeksi aset akhir haul melebihi nisab 119jt
        assertEquals(119_000_000.0, proj.nisabThreshold, 1.0)
        assertTrue(proj.projectedAssetsAtHaul > 119_000_000.0)
        assertTrue(proj.willMeetNisabAtHaul)
        assertEquals(proj.projectedAssetsAtHaul * 0.025, proj.projectedZakatLunarAtHaul, 1.0)

        // Dana darurat 6 bulan = 6 * kebutuhan esensial bulanan
        assertTrue(proj.emergencyTarget6Months >= 30_000_000.0)
        assertEquals(4, proj.horizonPoints.size)
    }

    @Test
    fun `negative monthly cashflow projects zero zakat when below nisab and null emergency recovery`() {
        val now = 1_770_000_000_000L
        val entries = listOf(
            JournalEntry(
                id = "j_low",
                gregorianDate = Date(now - 5L * 24 * 60 * 60 * 1000),
                hijriYear = 1448,
                hijriMonth = 6,
                hijriDay = 10,
                description = "Belanja Besar",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine("acc_living", debit = 10_000_000.0),
                    JournalLine("acc_bank", credit = 10_000_000.0)
                )
            )
        )
        val recurring = listOf(
            RecurringTransaction(
                title = "Pemasukan Kecil",
                type = RecurringType.INCOME,
                amount = 2_000_000.0,
                categoryAccountId = "acc_salary",
                assetAccountId = "acc_bank",
                frequency = RecurringFrequency.MONTHLY,
                customInfaqRate = 0.0,
                isActive = true
            ),
            RecurringTransaction(
                title = "Pengeluaran Rutin",
                type = RecurringType.EXPENSE,
                amount = 4_000_000.0,
                categoryAccountId = "acc_living",
                assetAccountId = "acc_bank",
                frequency = RecurringFrequency.MONTHLY,
                isActive = true
            )
        )

        val state = AmanahLedgerUiState(
            accounts = baseAccounts(),
            journalEntries = entries,
            recurringTransactions = recurring,
            goldPricePerGram = 1_200_000.0,
            haulStartDate = null
        )

        val proj = ShariahProjectionEngine.compute(state, nowMillis = now)

        assertTrue(proj.projectedMonthlyNetSavings < 0.0)
        assertFalse(proj.willMeetNisabAtHaul)
        assertEquals(0.0, proj.projectedZakatLunarAtHaul, 0.01)
        assertEquals(null, proj.estimatedMonthsToReachNisab)
        assertEquals(null, proj.monthsToReach6MonthEmergency)
        assertNotNull(proj.horizonPoints.firstOrNull { it.monthsAhead == 6 })
    }
}
