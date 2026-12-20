package com.example

import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.notification.AmanahNotificationConfig
import com.example.core.notification.NotificationEvaluator
import com.example.core.notification.ZakatHaulReminderConfig
import com.example.core.report.PdfEditorialConfig
import com.example.core.scheduler.RecurringFrequency
import com.example.core.scheduler.RecurringTransaction
import com.example.core.scheduler.RecurringType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class HijriRecurringAndBookmarkTest {

    @Test
    fun hijriRecurringSchedule_generatesHijriPeriodKeyEncodesTagAndAdvancesHijriDay() {
        val recurring = RecurringTransaction(
            id = "rec_hijri_1",
            title = "Infaq Rutin Ayyamul Bidh",
            type = RecurringType.EXPENSE,
            amount = 150_000.0,
            categoryAccountId = "acc_living",
            assetAccountId = "acc_cash",
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonthOrWeek = 1,
            useHijriMonthlySchedule = true,
            hijriDayOfMonth = 15,
            note = "Sedekah tanggal 15 Hijriyah"
        )

        val now = Date(1763352000000L)
        val periodKey = recurring.generatePeriodKey(now)
        val expectedHijri = HijriCalendarEngine.fromGregorian(now)
        assertTrue(periodKey.startsWith("H-${expectedHijri.year}-"))
        assertEquals(
            String.format(java.util.Locale.US, "H-%04d-%02d", expectedHijri.year, expectedHijri.month),
            periodKey
        )

        val encoded = RecurringTransaction.encodeHijriScheduleTag("Catatan rutin", useHijri = true, hijriDay = 45)
        assertEquals("Catatan rutin [HIJRI_DAY:29]", encoded)
        assertEquals(29, RecurringTransaction.parseHijriScheduleTag(encoded))
        assertEquals("Catatan rutin", RecurringTransaction.stripHijriScheduleTag(encoded))
        assertNull(RecurringTransaction.parseHijriScheduleTag("Catatan biasa tanpa tag"))

        val nextDue = RecurringTransaction.calculateNextHijriDueDate(
            fromDate = now,
            targetHijriDay = 15,
            includeSameDay = false
        )
        assertTrue("Next Hijri due date must be strictly after fromDate", nextDue.after(now))
        val nextHijri = HijriCalendarEngine.fromGregorian(nextDue)
        assertEquals(15, nextHijri.day)
    }

    @Test
    fun notificationEvaluator_evaluateHijriVaultMonthly_detectsUnpaidMonths() {
        val nowMillis = System.currentTimeMillis()
        val nowHijri = HijriCalendarEngine.fromGregorian(Date(nowMillis))
        val prevMonth = if (nowHijri.month > 1) nowHijri.month - 1 else 12
        val prevYear = if (nowHijri.month > 1) nowHijri.year else nowHijri.year - 1

        val entries = listOf(
            JournalEntry(
                id = "j_vault_1",
                gregorianDate = Date(nowMillis - 35L * 86_400_000L),
                hijriYear = prevYear,
                hijriMonth = prevMonth,
                hijriDay = 5,
                description = "Setoran Vault Bulan Lalu",
                transactionType = "INCOME",
                lines = listOf(
                    JournalLine(accountId = "acc_infaq_expense", debit = 300_000.0, credit = 0.0),
                    JournalLine(accountId = "acc_vault", debit = 0.0, credit = 300_000.0)
                )
            )
        )

        val enabledConfig = AmanahNotificationConfig(
            isMasterEnabled = true,
            zakatHaul = ZakatHaulReminderConfig(enabled = true)
        )
        val eval = NotificationEvaluator.evaluateHijriVaultMonthly(
            config = enabledConfig,
            journalEntries = entries,
            infaqDistributions = emptyList(),
            nowMillis = nowMillis
        )
        assertTrue(eval.shouldNotify)
        assertEquals(1, eval.unpaidPreviousMonths.size)
        assertEquals(300_000.0, eval.totalUnpaidPreviousAmount, 0.01)
        assertTrue(eval.shortBody.contains("Tersisa"))

        val disabledEval = NotificationEvaluator.evaluateHijriVaultMonthly(
            config = AmanahNotificationConfig(isMasterEnabled = false),
            journalEntries = entries,
            infaqDistributions = emptyList(),
            nowMillis = nowMillis
        )
        assertFalse(disabledEval.shouldNotify)
    }

    @Test
    fun pdfEditorialConfig_preservesNewCustomPdfSectionTogglesInJsonAndPresets() {
        val customConfig = PdfEditorialConfig(
            includeQuranHadithQuotes = false,
            includeHijriVaultBreakdown = true,
            includeCommodityAuditHistory = false,
            includeReconciliationSummary = false
        )
        val json = customConfig.toJson()
        val parsed = PdfEditorialConfig.fromJson(json)
        assertEquals(customConfig, parsed)
        assertFalse(parsed.includeQuranHadithQuotes)
        assertTrue(parsed.includeHijriVaultBreakdown)
        assertFalse(parsed.includeCommodityAuditHistory)
        assertFalse(parsed.includeReconciliationSummary)

        val switchedPreset = PdfEditorialConfig.forPreset(
            style = com.example.core.report.PdfEditorialStyle.SYARIAH_RESMI,
            keepOwnerAndClosingNoteFrom = customConfig
        )
        assertFalse(switchedPreset.includeQuranHadithQuotes)
        assertTrue(switchedPreset.includeHijriVaultBreakdown)
        assertFalse(switchedPreset.includeCommodityAuditHistory)
        assertFalse(switchedPreset.includeReconciliationSummary)
    }
}
