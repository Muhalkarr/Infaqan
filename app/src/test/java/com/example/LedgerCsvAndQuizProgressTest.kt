package com.example

import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.grounding.FiqhQuizEngine
import com.example.core.grounding.FiqhQuizProgressState
import com.example.core.grounding.FiqhQuizProgressStore
import com.example.core.infaq.AsnafCategory
import com.example.core.infaq.InfaqDistributionRecord
import com.example.core.report.DocumentExporter
import com.example.core.report.PdfEditorialConfig
import com.example.core.state.AmanahLedgerUiState
import com.example.core.sync.FamilyLedgerGroup
import com.example.core.sync.FamilyLedgerManager
import com.example.core.sync.FamilySharedEntry
import com.example.core.wallet.WalletAccount
import com.example.core.wallet.WalletCurrencyConfig
import com.example.core.wallet.WalletType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LedgerCsvAndQuizProgressTest {

    @Test
    fun pdf_editorial_config_roundtrips_ibadah_and_multicurrency_toggles() {
        val original = PdfEditorialConfig(
            includeIbadahObligationsSummary = false,
            includeMultiCurrencySummary = true
        )
        val json = original.toJson()
        val parsed = PdfEditorialConfig.fromJson(json)
        assertFalse(parsed.includeIbadahObligationsSummary)
        assertTrue(parsed.includeMultiCurrencySummary)

        val flipped = PdfEditorialConfig(
            includeIbadahObligationsSummary = true,
            includeMultiCurrencySummary = false
        )
        val parsedFlipped = PdfEditorialConfig.fromJson(flipped.toJson())
        assertTrue(parsedFlipped.includeIbadahObligationsSummary)
        assertFalse(parsedFlipped.includeMultiCurrencySummary)
    }

    @Test
    fun csv_report_includes_hijri_dates_multicurrency_idr_and_ibadah_obligations() {
        val usdWallet = WalletAccount(
            id = "w_usd",
            name = "Tabungan Umrah USD",
            type = WalletType.BANK_SYARIAH,
            linkedAccountId = "acc_usd",
            accountNumber = "12345"
        )
        val currencyCfg = WalletCurrencyConfig().withWalletRate("w_usd", "USD", 16000.0)
        val entry = JournalEntry(
            id = "j1",
            description = "Setoran Tabungan",
            transactionType = "INFLOW",
            gregorianDate = Date(1766000000000L),
            hijriYear = 1447,
            hijriMonth = 6,
            hijriDay = 26,
            lines = listOf(
                JournalLine("acc_usd", debit = 100.0),
                JournalLine("acc_inc", credit = 100.0)
            )
        )
        val fidyah = InfaqDistributionRecord(
            id = "dist_fidyah",
            amount = 350000.0,
            recipientName = "Dapur Umum Dhuafa",
            asnafCategory = AsnafCategory.FAKIR_MISKIN,
            distributionDate = Date(1766000000000L),
            hijriDateString = "26 Jumadil Akhir 1447 H",
            sourceAccountId = "acc_bank",
            programName = "Fidyah Puasa Ramadhan (7 Hari)"
        )
        val qurban = InfaqDistributionRecord(
            id = "dist_qurban",
            amount = 3200000.0,
            recipientName = "Panitia Qurban Masjid",
            asnafCategory = AsnafCategory.FAKIR_MISKIN,
            distributionDate = Date(1766000000000L),
            hijriDateString = "26 Jumadil Akhir 1447 H",
            sourceAccountId = "acc_bank",
            programName = "Qurban 1/7 Sapi"
        )

        val csv = DocumentExporter.generateCsvReport(
            entries = listOf(entry),
            wallets = listOf(usdWallet),
            accounts = listOf(
                Account("acc_usd", "105", "Tabungan USD", AccountCategory.ASSET),
                Account("acc_inc", "401", "Gaji", AccountCategory.INCOME_KASAB)
            ),
            qardhRecords = emptyList(),
            ibadahGoals = emptyList(),
            getWalletBalance = { if (it == "w_usd") 100.0 else 0.0 },
            hijriOffsetDays = 0,
            walletCurrencyConfig = currencyCfg,
            infaqDistributions = listOf(fidyah, qurban)
        )

        assertTrue(csv.contains("Tanggal Hijriah;"))
        assertTrue(csv.contains("USD"))
        assertTrue(csv.contains("16000"))
        assertTrue(csv.contains("1600000"))
        assertTrue(csv.contains("Fidyah;1;350000"))
        assertTrue(csv.contains("Qurban;1;3200000"))
        assertTrue(csv.contains("TOTAL KEWAJIBAN IBADAH;2;3550000"))

        val txCsv = DocumentExporter.generateTransactionHistoryCsv(
            entries = listOf(entry),
            accounts = listOf(
                Account("acc_usd", "105", "Tabungan USD", AccountCategory.ASSET),
                Account("acc_inc", "401", "Gaji", AccountCategory.INCOME_KASAB)
            ),
            startDate = null,
            endDate = null,
            hijriOffsetDays = 0
        )
        assertTrue(txCsv.contains("Tanggal Masehi;Tanggal Hijriah;Waktu;"))

        val comprehensiveCsv = DocumentExporter.generateComprehensiveFinancialCsv(
            AmanahLedgerUiState(
                wallets = listOf(usdWallet),
                walletCurrencyConfig = currencyCfg,
                infaqDistributions = listOf(fidyah, qurban)
            )
        )
        assertTrue(comprehensiveCsv.contains("Tanggal Hijriah;"))
        assertTrue(comprehensiveCsv.contains("TOTAL KEWAJIBAN IBADAH;2;3550000"))
    }

    @Test
    fun fiqh_quiz_progress_tracks_daily_streak_best_score_and_category_mastery() {
        val sampleQuestions = FiqhQuizEngine.generateQuizSession(4)
        val day1Millis = 1766016000000L // fixed UTC day 1
        val day2Millis = day1Millis + 86_400_000L // next day
        val day5Millis = day1Millis + 4 * 86_400_000L // gap resets streak

        // Answer all correctly on day 1
        val allRight = sampleQuestions.associate { it.id to it.correctIndex }
        val s1 = FiqhQuizProgressStore.applyQuizResult(
            FiqhQuizProgressState(),
            sampleQuestions,
            allRight,
            day1Millis
        )
        assertEquals(1, s1.dailyStreakDays)
        assertEquals(100, s1.bestPercent)
        assertEquals(4, s1.totalCorrect)

        // Same day attempt keeps streak at 1
        val halfRight = sampleQuestions.mapIndexed { idx, q ->
            q.id to if (idx < 2) q.correctIndex else ((q.correctIndex + 1) % q.options.size)
        }.toMap()
        val s1b = FiqhQuizProgressStore.applyQuizResult(s1, sampleQuestions, halfRight, day1Millis + 3600_000L)
        assertEquals(1, s1b.dailyStreakDays)
        assertEquals(100, s1b.bestPercent)
        assertEquals(2, s1b.attempts.size)

        // Next day increments streak to 2
        val s2 = FiqhQuizProgressStore.applyQuizResult(s1b, sampleQuestions, allRight, day2Millis)
        assertEquals(2, s2.dailyStreakDays)
        assertTrue(s2.categoryMasteryList().isNotEmpty())

        // Gap resets streak to 1
        val s3 = FiqhQuizProgressStore.applyQuizResult(s2, sampleQuestions, allRight, day5Millis)
        assertEquals(1, s3.dailyStreakDays)

        // JSON round-trip preserves summary values
        val restored = FiqhQuizProgressStore.fromJson(FiqhQuizProgressStore.toJson(s3))
        assertEquals(s3.bestPercent, restored.bestPercent)
        assertEquals(s3.totalAnswered, restored.totalAnswered)
        assertEquals(s3.dailyStreakDays, restored.dailyStreakDays)
        assertEquals(s3.attempts.size, restored.attempts.size)
    }

    @Test
    fun family_ledger_monthly_budget_and_readonly_roles_work_accurately() {
        val now = System.currentTimeMillis()
        val entries = listOf(
            FamilySharedEntry(
                id = "e1",
                authorUid = "uid_owner",
                authorName = "Ayah",
                title = "Belanja Beras",
                entryType = "EXPENSE",
                amount = 1_500_000.0,
                dateMillis = now
            ),
            FamilySharedEntry(
                id = "e2",
                authorUid = "uid_member",
                authorName = "Ibu",
                title = "Listrik & Air",
                entryType = "EXPENSE",
                amount = 900_000.0,
                dateMillis = now
            ),
            FamilySharedEntry(
                id = "e3",
                authorUid = "uid_owner",
                authorName = "Ayah",
                title = "Infaq Masjid",
                entryType = "INFAQ",
                amount = 250_000.0,
                dateMillis = now
            )
        )
        val summary = FamilyLedgerManager.computeMonthlyBudgetSummary(
            entries = entries,
            monthlyBudgetIdr = 2_000_000.0,
            nowMillis = now
        )
        assertEquals(2_400_000.0, summary.spentThisMonthIdr, 0.01)
        assertEquals(-400_000.0, summary.remainingIdr, 0.01)
        assertTrue(summary.isOverBudget)
        assertEquals(2, summary.memberContributions.size)

        val group = FamilyLedgerGroup(
            id = "fam_1",
            ownerUid = "uid_owner",
            memberUids = listOf("uid_owner", "uid_ro"),
            readOnlyMemberUids = listOf("uid_owner", "uid_ro")
        )
        // Owner can never be treated as read-only even if mislisted
        assertFalse(group.isMemberReadOnly("uid_owner"))
        assertTrue(group.isMemberReadOnly("uid_ro"))
    }
}
