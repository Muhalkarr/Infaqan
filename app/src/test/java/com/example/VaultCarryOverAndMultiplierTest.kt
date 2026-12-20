package com.example

import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.infaq.InfaqCalculationType
import com.example.core.infaq.InfaqRule
import com.example.core.infaq.InfaqSliAnalysisCalculator
import com.example.core.infaq.VaultContributorSource
import com.example.core.report.PdfDateRange
import com.example.core.report.PdfPeriodFilterHelper
import com.example.core.rezeki.RezekiCategory
import com.example.core.rezeki.RezekiNonTunaiRecord
import com.example.core.state.AmanahLedgerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class VaultCarryOverAndMultiplierTest {

    private val testAccounts = listOf(
        Account("acc_bank", "102", "Bank Syariah", AccountCategory.ASSET, ""),
        Account("acc_salary", "401", "Gaji", AccountCategory.INCOME_KASAB, ""),
        Account("acc_living", "501", "Biaya Hidup", AccountCategory.EXPENSE, ""),
        Account("acc_infaq_expense", "509", "Beban Infaq", AccountCategory.EXPENSE, ""),
        Account("acc_disbursed", "599", "Penyaluran Infaq", AccountCategory.EXPENSE, ""),
        Account("acc_vault", "201", "Virtual Infaq Vault", AccountCategory.LIABILITY, "")
    )

    private fun dateOf(year: Int, monthZeroBased: Int, day: Int, hour: Int = 12): Date {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }

    @Test
    fun `custom date range Masehi carries over prior Vault balance into remaining payable`() {
        val octIncomeDate = dateOf(2026, Calendar.OCTOBER, 15)
        val novIncomeDate = dateOf(2026, Calendar.NOVEMBER, 5)
        val novDisburseDate = dateOf(2026, Calendar.NOVEMBER, 12)

        val hOct = HijriCalendarEngine.fromGregorian(octIncomeDate)
        val hNovInc = HijriCalendarEngine.fromGregorian(novIncomeDate)
        val hNovDisb = HijriCalendarEngine.fromGregorian(novDisburseDate)

        // Oct: +500.000 masuk vault
        val octIncome = JournalEntry(
            id = "e_oct_inc",
            gregorianDate = octIncomeDate,
            hijriYear = hOct.year,
            hijriMonth = hOct.month,
            hijriDay = hOct.day,
            description = "Gaji Oktober",
            transactionType = "INFLOW",
            lines = listOf(
                JournalLine("acc_bank", 10_000_000.0, 0.0),
                JournalLine("acc_salary", 0.0, 10_000_000.0),
                JournalLine("acc_disbursed", 500_000.0, 0.0),
                JournalLine("acc_vault", 0.0, 500_000.0)
            )
        )

        // Nov: +200.000 masuk vault, -600.000 disalurkan dari vault
        // Tanpa carry-over: 200k - 600k = -400k -> ter-clamp 0 (salah)
        // Dengan carry-over: 500k (bawaan) + 200k - 600k = 100k wajib disalurkan (benar!)
        val novIncome = JournalEntry(
            id = "e_nov_inc",
            gregorianDate = novIncomeDate,
            hijriYear = hNovInc.year,
            hijriMonth = hNovInc.month,
            hijriDay = hNovInc.day,
            description = "Bonus November",
            transactionType = "INFLOW",
            lines = listOf(
                JournalLine("acc_bank", 4_000_000.0, 0.0),
                JournalLine("acc_salary", 0.0, 4_000_000.0),
                JournalLine("acc_disbursed", 200_000.0, 0.0),
                JournalLine("acc_vault", 0.0, 200_000.0)
            )
        )

        val novDisburse = JournalEntry(
            id = "e_nov_disb",
            gregorianDate = novDisburseDate,
            hijriYear = hNovDisb.year,
            hijriMonth = hNovDisb.month,
            hijriDay = hNovDisb.day,
            description = "Penyaluran Infaq",
            transactionType = "INFAQ_PAYOUT",
            lines = listOf(
                JournalLine("acc_vault", 600_000.0, 0.0),
                JournalLine("acc_bank", 0.0, 600_000.0)
            )
        )

        val state = AmanahLedgerUiState(
            accounts = testAccounts,
            journalEntries = listOf(novDisburse, novIncome, octIncome)
        )

        val novRange = PdfDateRange.forGregorianMonth(Calendar.NOVEMBER, 2026)
        val scoped = PdfPeriodFilterHelper.compute(state, novRange)

        assertEquals(500_000.0, scoped.carryOverVaultBalance, 0.01)
        assertEquals(200_000.0, scoped.totalPurifiedInfaq, 0.01)
        assertEquals(600_000.0, scoped.sliAnalysis.vaultDisbursedAmount, 0.01)
        assertEquals(100_000.0, scoped.sliAnalysis.vaultRemainingPayable, 0.01)
        assertEquals(100_000.0, scoped.endingVaultBalanceWithCarryOver, 0.01)
        assertTrue(scoped.sliAnalysis.isCustomPeriodScoped)
    }

    @Test
    fun `custom date range Hijriyah carries over prior Vault balance accurately`() {
        val month1Date = HijriCalendarEngine.toGregorian(1448, 5, 15) // Jumadil Awwal 1448 H
        val month2Date = HijriCalendarEngine.toGregorian(1448, 6, 5)  // Jumadil Akhir 1448 H

        val e1 = JournalEntry(
            id = "h_m1",
            gregorianDate = month1Date,
            hijriYear = 1448,
            hijriMonth = 5,
            hijriDay = 15,
            description = "Gaji Jumadil Awwal",
            transactionType = "INFLOW",
            lines = listOf(
                JournalLine("acc_bank", 5_000_000.0, 0.0),
                JournalLine("acc_salary", 0.0, 5_000_000.0),
                JournalLine("acc_disbursed", 250_000.0, 0.0),
                JournalLine("acc_vault", 0.0, 250_000.0)
            )
        )
        val e2 = JournalEntry(
            id = "h_m2",
            gregorianDate = month2Date,
            hijriYear = 1448,
            hijriMonth = 6,
            hijriDay = 5,
            description = "Penyaluran Jumadil Akhir",
            transactionType = "INFAQ_PAYOUT",
            lines = listOf(
                JournalLine("acc_vault", 100_000.0, 0.0),
                JournalLine("acc_bank", 0.0, 100_000.0)
            )
        )

        val state = AmanahLedgerUiState(accounts = testAccounts, journalEntries = listOf(e2, e1))
        val jumadilAkhirRange = PdfDateRange.forHijriMonth(1448, 6)
        val scoped = PdfPeriodFilterHelper.compute(state, jumadilAkhirRange)

        assertEquals(250_000.0, scoped.carryOverVaultBalance, 0.01)
        assertEquals(150_000.0, scoped.sliAnalysis.vaultRemainingPayable, 0.01)
    }

    @Test
    fun `vaultContributors extracts income, round-up, and non-cash rezeki with effective rate`() {
        val d1 = dateOf(2026, Calendar.NOVEMBER, 1)
        val d2 = dateOf(2026, Calendar.NOVEMBER, 2)
        val d3 = dateOf(2026, Calendar.NOVEMBER, 3)

        val eIncome = JournalEntry(
            id = "c_inc",
            gregorianDate = d1,
            hijriYear = 1448, hijriMonth = 5, hijriDay = 20,
            description = "Gaji Bulanan",
            transactionType = "INFLOW",
            lines = listOf(
                JournalLine("acc_bank", 8_000_000.0, 0.0),
                JournalLine("acc_salary", 0.0, 8_000_000.0),
                JournalLine("acc_disbursed", 600_000.0, 0.0),
                JournalLine("acc_vault", 0.0, 600_000.0)
            )
        )
        val eExpense = JournalEntry(
            id = "c_exp",
            gregorianDate = d2,
            hijriYear = 1448, hijriMonth = 5, hijriDay = 21,
            description = "Belanja Harian (Round-up: Rp 3000)",
            transactionType = "EXPENSE",
            lines = listOf(
                JournalLine("acc_living", 97_000.0, 0.0),
                JournalLine("acc_bank", 0.0, 97_000.0),
                JournalLine("acc_disbursed", 3_000.0, 0.0),
                JournalLine("acc_vault", 0.0, 3_000.0)
            )
        )
        val eRezeki = JournalEntry(
            id = "c_rez",
            gregorianDate = d3,
            hijriYear = 1448, hijriMonth = 5, hijriDay = 22,
            description = "Infaq Syukur atas Parcel [Infaq Vault]",
            transactionType = "INFAQ_PAYOUT",
            lines = listOf(
                JournalLine("acc_infaq_expense", 50_000.0, 0.0),
                JournalLine("acc_vault", 0.0, 50_000.0)
            )
        )
        val rezekiRecord = RezekiNonTunaiRecord(
            id = "rz_1",
            title = "Parcel Buah",
            category = RezekiCategory.FOOD_BEVERAGE,
            estimatedValue = 500_000.0,
            suggestedInfaqRate = 0.10,
            isPaidInfaq = true,
            paidJournalEntryId = "c_rez"
        )

        val analysis = InfaqSliAnalysisCalculator.analyze(
            accounts = testAccounts,
            journalEntries = listOf(eIncome, eExpense, eRezeki),
            rules = emptyList(),
            totalIncomeKasab = 8_000_000.0,
            totalIncomeNonKasab = 0.0,
            totalConsumptionExpense = 97_000.0,
            totalPurifiedInfaq = 653_000.0,
            virtualInfaqVaultBalance = 653_000.0,
            rezekiNonTunaiList = listOf(rezekiRecord)
        )

        assertEquals(3, analysis.vaultContributors.size)
        val rezItem = analysis.vaultContributors.first { it.sourceType == VaultContributorSource.NON_CASH_REZEKI }
        val expItem = analysis.vaultContributors.first { it.sourceType == VaultContributorSource.EXPENSE_ROUND_UP }
        val incItem = analysis.vaultContributors.first { it.sourceType == VaultContributorSource.INCOME_ALLOCATION }

        assertEquals(7.5, incItem.effectiveRatePercent, 0.01)
        assertEquals(600_000.0, incItem.infaqAmount, 0.01)

        assertEquals("Belanja Harian", expItem.description)
        assertEquals(3_000.0, expItem.infaqAmount, 0.01)
        assertEquals(97_000.0, expItem.baseAmount, 0.01)

        assertEquals(10.0, rezItem.effectiveRatePercent, 0.01)
        assertEquals(50_000.0, rezItem.infaqAmount, 0.01)
        assertEquals(500_000.0, rezItem.baseAmount, 0.01)
    }

    @Test
    fun `InfaqRule multiplier calculates Friday and Ramadan rates consistently`() {
        val rule = InfaqRule(
            id = "r1",
            title = "Gaji 5%",
            targetCategory = AccountCategory.INCOME_KASAB,
            calculationType = InfaqCalculationType.PERCENTAGE,
            rate = 0.05,
            enableFridayMultiplier = true,
            enableRamadanMultiplier = true
        )

        assertEquals(5_000.0, rule.calculateObligation(100_000.0, isFriday = false, isRamadan = false), 0.01)
        assertEquals(7_500.0, rule.calculateObligation(100_000.0, isFriday = true, isRamadan = false), 0.01)
        assertEquals(10_000.0, rule.calculateObligation(100_000.0, isFriday = false, isRamadan = true), 0.01)
        assertEquals(12_500.0, rule.calculateObligation(100_000.0, isFriday = true, isRamadan = true), 0.01)
    }

    @Test
    fun `single-pass AmanahLedgerUiState aggregates match exact double-entry totals`() {
        val d = dateOf(2026, Calendar.NOVEMBER, 15)
        val h = HijriCalendarEngine.fromGregorian(d)
        val extraAccounts = testAccounts + listOf(
            Account("acc_cash", "101", "Kas Tunai", AccountCategory.ASSET, ""),
            Account("acc_gift", "451", "Hibah", AccountCategory.INCOME_NON_KASAB, ""),
            Account("acc_syubhat", "453", "Syubhat", AccountCategory.INCOME_NON_KASAB, "")
        )
        val entries = listOf(
            JournalEntry(
                id = "e1",
                gregorianDate = d,
                hijriYear = h.year,
                hijriMonth = h.month,
                hijriDay = h.day,
                description = "Gaji",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_bank", 5_000_000.0, 0.0),
                    JournalLine("acc_salary", 0.0, 5_000_000.0),
                    JournalLine("acc_disbursed", 250_000.0, 0.0),
                    JournalLine("acc_vault", 0.0, 250_000.0)
                )
            ),
            JournalEntry(
                id = "e2",
                gregorianDate = d,
                hijriYear = h.year,
                hijriMonth = h.month,
                hijriDay = h.day,
                description = "Hibah & Syubhat",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_cash", 1_100_000.0, 0.0),
                    JournalLine("acc_gift", 0.0, 1_000_000.0),
                    JournalLine("acc_syubhat", 0.0, 100_000.0)
                )
            ),
            JournalEntry(
                id = "e3",
                gregorianDate = d,
                hijriYear = h.year,
                hijriMonth = h.month,
                hijriDay = h.day,
                description = "Belanja",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine("acc_living", 400_000.0, 0.0),
                    JournalLine("acc_cash", 0.0, 400_000.0)
                )
            ),
            JournalEntry(
                id = "e4",
                gregorianDate = d,
                hijriYear = h.year,
                hijriMonth = h.month,
                hijriDay = h.day,
                description = "Transfer",
                transactionType = "TRANSFER",
                lines = listOf(
                    JournalLine("acc_cash", 300_000.0, 0.0),
                    JournalLine("acc_bank", 0.0, 300_000.0)
                )
            ),
            JournalEntry(
                id = "e5",
                gregorianDate = d,
                hijriYear = h.year,
                hijriMonth = h.month,
                hijriDay = h.day,
                description = "Penyaluran",
                transactionType = "INFAQ_PAYOUT",
                lines = listOf(
                    JournalLine("acc_vault", 150_000.0, 0.0),
                    JournalLine("acc_bank", 0.0, 150_000.0)
                )
            )
        )

        val state = AmanahLedgerUiState(
            accounts = extraAccounts,
            journalEntries = entries
        )

        assertEquals(5_000_000.0, state.totalIncomeKasab, 0.01)
        assertEquals(1_100_000.0, state.totalIncomeNonKasab, 0.01)
        assertEquals(400_000.0, state.totalConsumptionExpense, 0.01)
        assertEquals(250_000.0, state.totalPurifiedInfaq, 0.01)
        assertEquals(150_000.0, state.totalDisbursedInfaq, 0.01)
        assertEquals(300_000.0, state.totalInternalTransfer, 0.01)
        assertEquals(100_000.0, state.quarantineSyubhatBalance, 0.01)
        assertEquals(100_000.0, state.virtualInfaqVaultBalance, 0.01)
        assertEquals(5_450_000.0, state.netSavingsAmount, 0.01)

        assertEquals(1, state.getKasabBreakdown().size)
        assertEquals(5_000_000.0, state.getKasabBreakdown().first().second, 0.01)
        assertEquals(2, state.getNonKasabBreakdown().size)
        assertEquals(1_000_000.0, state.getNonKasabBreakdown().first().second, 0.01)
        assertEquals(1, state.getExpenseBreakdown().size)
        assertEquals(400_000.0, state.getExpenseBreakdown().first().second, 0.01)
        assertEquals("Bank Syariah", state.getAccount("acc_bank")?.name)
    }
}
