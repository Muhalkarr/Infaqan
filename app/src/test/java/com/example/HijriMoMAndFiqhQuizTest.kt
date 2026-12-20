package com.example

import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.analytics.HijriMonthComparisonEngine
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.grounding.FiqhQuizEngine
import com.example.core.grounding.FiqhStudySourceFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class HijriMoMAndFiqhQuizTest {

    @Test
    fun `hijri month comparison handles year boundary rollover and computes MoM deltas`() {
        val accounts = listOf(
            Account("acc_cash", "101", "Kas Tunai", AccountCategory.ASSET),
            Account("acc_salary", "401", "Gaji", AccountCategory.INCOME_KASAB),
            Account("acc_living", "501", "Belanja", AccountCategory.EXPENSE),
            Account("acc_disbursed", "590", "Infaq", AccountCategory.EXPENSE),
            Account("acc_vault", "201", "Vault", AccountCategory.LIABILITY)
        )

        // Anchor in Muharram 1448 H -> 3 month window: Dzulqa'dah 1447, Dzulhijjah 1447, Muharram 1448
        val muharram1448Date = HijriCalendarEngine.toGregorian(1448, 1, 10)

        val entries = listOf(
            // Dzulqa'dah 1447: income 10jt, infaq 500rb, expense 4jt
            JournalEntry(
                id = "j_dzq_in",
                gregorianDate = Date(),
                hijriYear = 1447,
                hijriMonth = 11,
                hijriDay = 5,
                description = "Gaji Dzulqa'dah",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_cash", debit = 10_000_000.0),
                    JournalLine("acc_salary", credit = 10_000_000.0),
                    JournalLine("acc_disbursed", debit = 500_000.0),
                    JournalLine("acc_vault", credit = 500_000.0)
                )
            ),
            JournalEntry(
                id = "j_dzq_out",
                gregorianDate = Date(),
                hijriYear = 1447,
                hijriMonth = 11,
                hijriDay = 8,
                description = "Belanja Dzulqa'dah",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine("acc_living", debit = 4_000_000.0),
                    JournalLine("acc_cash", credit = 4_000_000.0)
                )
            ),
            // Dzulhijjah 1447: income 12jt (+20%), infaq 600rb (+20%), expense 5jt (+25%)
            JournalEntry(
                id = "j_dzh_in",
                gregorianDate = Date(),
                hijriYear = 1447,
                hijriMonth = 12,
                hijriDay = 5,
                description = "Gaji Dzulhijjah",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_cash", debit = 12_000_000.0),
                    JournalLine("acc_salary", credit = 12_000_000.0),
                    JournalLine("acc_disbursed", debit = 600_000.0),
                    JournalLine("acc_vault", credit = 600_000.0)
                )
            ),
            JournalEntry(
                id = "j_dzh_out",
                gregorianDate = Date(),
                hijriYear = 1447,
                hijriMonth = 12,
                hijriDay = 12,
                description = "Belanja Dzulhijjah",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine("acc_living", debit = 5_000_000.0),
                    JournalLine("acc_cash", credit = 5_000_000.0)
                )
            ),
            // Muharram 1448: income 9jt (-25%), infaq 900rb (+50%), expense 3jt (-40%)
            JournalEntry(
                id = "j_muh_in",
                gregorianDate = Date(),
                hijriYear = 1448,
                hijriMonth = 1,
                hijriDay = 3,
                description = "Gaji Muharram",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_cash", debit = 9_000_000.0),
                    JournalLine("acc_salary", credit = 9_000_000.0),
                    JournalLine("acc_disbursed", debit = 900_000.0),
                    JournalLine("acc_vault", credit = 900_000.0)
                )
            ),
            JournalEntry(
                id = "j_muh_out",
                gregorianDate = Date(),
                hijriYear = 1448,
                hijriMonth = 1,
                hijriDay = 6,
                description = "Belanja Muharram",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine("acc_living", debit = 3_000_000.0),
                    JournalLine("acc_cash", credit = 3_000_000.0)
                )
            )
        )

        val report = HijriMonthComparisonEngine.analyze(
            journalEntries = entries,
            accounts = accounts,
            monthsCount = 3,
            anchorDate = muharram1448Date
        )

        assertEquals(3, report.snapshots.size)
        val dzQ = report.snapshots[0]
        val dzH = report.snapshots[1]
        val muh = report.snapshots[2]

        assertEquals(1447 to 11, dzQ.hijriYear to dzQ.hijriMonth)
        assertNull(dzQ.incomeMoMPercent)
        assertEquals(1447 to 12, dzH.hijriYear to dzH.hijriMonth)
        assertEquals(20.0, dzH.incomeMoMPercent ?: 0.0, 0.01)
        assertEquals(25.0, dzH.expenseMoMPercent ?: 0.0, 0.01)
        assertEquals(20.0, dzH.infaqMoMPercent ?: 0.0, 0.01)

        assertEquals(1448 to 1, muh.hijriYear to muh.hijriMonth)
        assertEquals(-25.0, muh.incomeMoMPercent ?: 0.0, 0.01)
        assertEquals(-40.0, muh.expenseMoMPercent ?: 0.0, 0.01)
        assertEquals(50.0, muh.infaqMoMPercent ?: 0.0, 0.01)
        assertEquals(5_100_000.0, muh.netSavings, 0.01)
        assertNotNull(report.latestMonth)
        assertNotNull(report.previousMonth)
    }

    @Test
    fun `fiqh quiz engine builds complete flashcards, valid bank, deterministic session and exact score`() {
        val allCards = FiqhQuizEngine.buildFlashcards(FiqhStudySourceFilter.ALL)
        val quranCards = FiqhQuizEngine.buildFlashcards(FiqhStudySourceFilter.QURAN)
        val hadithCards = FiqhQuizEngine.buildFlashcards(FiqhStudySourceFilter.HADITH)
        val qawaidCards = FiqhQuizEngine.buildFlashcards(FiqhStudySourceFilter.QAWAID)
        val glossaryCards = FiqhQuizEngine.buildFlashcards(FiqhStudySourceFilter.GLOSSARY)

        assertTrue(quranCards.isNotEmpty())
        assertTrue(hadithCards.isNotEmpty())
        assertTrue(qawaidCards.isNotEmpty())
        assertTrue(glossaryCards.isNotEmpty())
        assertEquals(quranCards.size + hadithCards.size + qawaidCards.size + glossaryCards.size, allCards.size)

        assertTrue(FiqhQuizEngine.masterQuizBank.size >= 15)
        for (q in FiqhQuizEngine.masterQuizBank) {
            assertTrue(q.options.size >= 3)
            assertTrue("Invalid correctIndex on ${q.id}", q.correctIndex in q.options.indices)
            assertTrue(q.dalilReference.isNotBlank())
        }

        val sessionA = FiqhQuizEngine.generateQuizSession(count = 8, seed = 42L)
        val sessionB = FiqhQuizEngine.generateQuizSession(count = 8, seed = 42L)
        assertEquals(8, sessionA.size)
        assertEquals(sessionA.map { it.id }, sessionB.map { it.id })

        val answers = sessionA.mapIndexed { idx, q ->
            q.id to if (idx < 6) q.correctIndex else (q.correctIndex + 1) % q.options.size
        }.toMap()
        val (correct, total) = FiqhQuizEngine.evaluateScore(answers, sessionA)
        assertEquals(6, correct)
        assertEquals(8, total)
    }
}
