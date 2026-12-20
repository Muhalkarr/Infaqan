package com.example

import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.zakat.HaulAlertSeverity
import com.example.core.zakat.HaulAndHijriAlertEngine
import com.example.core.zakat.ZakatMaalAutoSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class HaulAndHijriAlertEngineTest {

    private fun baseSummary(
        isNisabReached: Boolean = true,
        isHaulFulfilled: Boolean = false,
        nisabProgressFraction: Float = 1.0f,
        haulElapsedDays: Int = 340,
        haulRemainingDays: Int = 14,
        haulTargetDays: Int = 354,
        totalMandatoryZakatObligation: Double = 3_500_000.0,
        reserveShortfallAmount: Double = 1_000_000.0
    ): ZakatMaalAutoSummary = ZakatMaalAutoSummary(
        nisabGoldThreshold = 127_500_000.0,
        nisabSilverThreshold = 10_710_000.0,
        activeNisabThreshold = 127_500_000.0,
        activeNisabLabel = "Nisab Emas (85g)",
        zakatableWalletsBalance = 140_000_000.0,
        zakatReserveAccountBalance = 2_500_000.0,
        excludedWalletsBalance = 0.0,
        ibadahGoalsIncludedBalance = 0.0,
        physicalGoldValue = 0.0,
        physicalSilverValue = 0.0,
        qardhReceivablesBalance = 0.0,
        shortTermDebtDeduction = 0.0,
        grossZakatableWealth = 140_000_000.0,
        netZakatableWealth = 140_000_000.0,
        nisabProgressFraction = nisabProgressFraction,
        isNisabReached = isNisabReached,
        shortageToNisab = 0.0,
        haulTargetDays = haulTargetDays,
        haulElapsedDays = haulElapsedDays,
        haulRemainingDays = haulRemainingDays,
        isHaulFulfilled = isHaulFulfilled,
        applicableRatePercent = 2.5,
        calculatedZakatMaalAnnual = 3_500_000.0,
        additionalMandatoryZakat = 0.0,
        commoditiesMandatoryZakat = 0.0,
        totalMandatoryZakatObligation = totalMandatoryZakatObligation,
        reserveCoverageRatio = 0.7f,
        reserveShortfallAmount = reserveShortfallAmount,
        reserveSurplusAmount = 0.0,
        recommendedMonthlyAutoSave = 300_000.0,
        walletClassifications = emptyList(),
        primaryZakatWallet = null
    )

    @Test
    fun evaluateHaul_returnsCorrectSeverityThresholds() {
        val due = HaulAndHijriAlertEngine.evaluateHaul(baseSummary(isHaulFulfilled = true, haulRemainingDays = 0))
        assertEquals(HaulAlertSeverity.DUE, due.severity)

        val urgent = HaulAndHijriAlertEngine.evaluateHaul(baseSummary(haulRemainingDays = 5))
        assertEquals(HaulAlertSeverity.URGENT, urgent.severity)

        val warn = HaulAndHijriAlertEngine.evaluateHaul(baseSummary(haulRemainingDays = 20))
        assertEquals(HaulAlertSeverity.WARNING, warn.severity)

        val info = HaulAndHijriAlertEngine.evaluateHaul(baseSummary(haulRemainingDays = 120))
        assertEquals(HaulAlertSeverity.INFO, info.severity)

        val approaching = HaulAndHijriAlertEngine.evaluateHaul(
            baseSummary(isNisabReached = false, nisabProgressFraction = 0.85f)
        )
        assertEquals(HaulAlertSeverity.WARNING, approaching.severity)
    }

    @Test
    fun evaluateHijriMonthly_detectsUnpaidPreviousHijriMonth() {
        val nowMillis = System.currentTimeMillis()
        val currentHijri = HijriCalendarEngine.fromGregorian(Date(nowMillis))
        val prevMonth = if (currentHijri.month > 1) currentHijri.month - 1 else 12
        val prevYear = if (currentHijri.month > 1) currentHijri.year else currentHijri.year - 1

        val entries = listOf(
            JournalEntry(
                id = "j_vault_prev",
                gregorianDate = Date(nowMillis - 35L * 86_400_000L),
                hijriDay = 10,
                hijriMonth = prevMonth,
                hijriYear = prevYear,
                description = "Alokasi Infaq Vault Bulan Lalu",
                transactionType = "INCOME",
                lines = listOf(
                    JournalLine(accountId = "acc_infaq_expense", debit = 250_000.0, credit = 0.0),
                    JournalLine(accountId = "acc_vault", debit = 0.0, credit = 250_000.0)
                )
            )
        )

        val alert = HaulAndHijriAlertEngine.evaluateHijriMonthly(
            journalEntries = entries,
            infaqDistributions = emptyList(),
            hijriOffsetDays = 0,
            nowMillis = nowMillis
        )

        assertTrue("Expected previous unpaid Hijri month to be detected", alert.hasUnpaidPreviousMonths)
        assertEquals(1, alert.unpaidPreviousMonths.size)
        assertEquals(250_000.0, alert.unpaidPreviousMonths.first().remainingAmount, 0.01)
    }
}
