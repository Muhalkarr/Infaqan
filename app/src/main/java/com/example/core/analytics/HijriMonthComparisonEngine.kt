package com.example.core.analytics

import androidx.compose.runtime.Immutable
import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.calendar.HijriDate
import java.util.Date
import kotlin.math.round

@Immutable
data class HijriMonthSnapshot(
    val hijriYear: Int,
    val hijriMonth: Int,
    val monthName: String,
    val shortLabel: String,
    val income: Double,
    val expense: Double,
    val infaq: Double,
    val netSavings: Double,
    val transactionCount: Int,
    val incomeMoMPercent: Double? = null,
    val expenseMoMPercent: Double? = null,
    val infaqMoMPercent: Double? = null
)

@Immutable
data class HijriMonthComparisonReport(
    val snapshots: List<HijriMonthSnapshot>,
    val latestMonth: HijriMonthSnapshot?,
    val previousMonth: HijriMonthSnapshot?,
    val maxBarValue: Double,
    val averageMonthlyInfaq: Double,
    val averageMonthlySavings: Double
)

object HijriMonthComparisonEngine {

    private val SHORT_HIJRI_NAMES = arrayOf(
        "", "Muh", "Saf", "R.Aw", "R.Ak", "J.Aw", "J.Ak",
        "Raj", "Sya", "Ram", "Syw", "DzQ", "DzH"
    )

    fun analyze(
        journalEntries: List<JournalEntry>,
        accounts: List<Account>,
        monthsCount: Int = 6,
        hijriOffsetDays: Int = 0,
        anchorDate: Date = Date()
    ): HijriMonthComparisonReport {
        val safeMonths = monthsCount.coerceIn(2, 12)
        val anchorHijri = HijriCalendarEngine.fromGregorian(
            date = anchorDate,
            manualOffsetDays = hijriOffsetDays
        )
        val periodKeys = buildDescendingMonthKeys(anchorHijri, safeMonths).reversed()
        val keySet = periodKeys.toSet()

        val accountMap = accounts.associateBy { it.id }

        class MutableBucket {
            var income = 0.0
            var expense = 0.0
            var infaq = 0.0
            var txCount = 0
        }

        val buckets = periodKeys.associateWith { MutableBucket() }

        for (entry in journalEntries) {
            val hPair = resolveHijriYearMonth(entry, hijriOffsetDays)
            val bucket = buckets[hPair] ?: continue
            if (hPair !in keySet) continue

            bucket.txCount++
            var entryIncome = 0.0
            var entryExpense = 0.0
            var entryInfaq = 0.0

            for (line in entry.lines) {
                val acc = accountMap[line.accountId]
                val cat = acc?.category
                if (entry.transactionType == "INFLOW" && line.credit > 0.0) {
                    if (cat == AccountCategory.INCOME_KASAB || cat == AccountCategory.INCOME_NON_KASAB) {
                        entryIncome += line.credit
                    }
                }
                if (line.accountId == "acc_vault" && line.credit > 0.0) {
                    entryInfaq += line.credit
                }
                if (entry.transactionType == "EXPENSE" && line.debit > 0.0 && cat == AccountCategory.EXPENSE) {
                    if (line.accountId == "acc_disbursed" || line.accountId == "acc_sedekah_extra") {
                        entryInfaq += line.debit
                    } else {
                        entryExpense += line.debit
                    }
                }
                if (entry.transactionType == "INFAQ_PAYOUT" && line.debit > 0.0) {
                    if (line.accountId == "acc_disbursed" ||
                        line.accountId == "acc_sedekah_extra" ||
                        line.accountId == "acc_infaq_expense"
                    ) {
                        entryInfaq += line.debit
                    }
                }
            }

            bucket.income += entryIncome
            bucket.expense += entryExpense
            bucket.infaq += entryInfaq
        }

        val snapshots = mutableListOf<HijriMonthSnapshot>()
        var prevSnapshot: HijriMonthSnapshot? = null

        for ((year, month) in periodKeys) {
            val b = buckets[year to month] ?: MutableBucket()
            val inc = round(b.income)
            val exp = round(b.expense)
            val inf = round(b.infaq)
            val net = round(inc - exp - inf)

            val incDelta = computeMoMPercent(inc, prevSnapshot?.income)
            val expDelta = computeMoMPercent(exp, prevSnapshot?.expense)
            val infDelta = computeMoMPercent(inf, prevSnapshot?.infaq)

            val monthName = HijriDate.monthNames.getOrElse(month - 1) { "Bulan $month" }
            val shortName = SHORT_HIJRI_NAMES.getOrElse(month) { "B$month" }

            val snap = HijriMonthSnapshot(
                hijriYear = year,
                hijriMonth = month,
                monthName = "$monthName $year H",
                shortLabel = "$shortName ${year % 100}",
                income = inc,
                expense = exp,
                infaq = inf,
                netSavings = net,
                transactionCount = b.txCount,
                incomeMoMPercent = incDelta,
                expenseMoMPercent = expDelta,
                infaqMoMPercent = infDelta
            )
            snapshots.add(snap)
            prevSnapshot = snap
        }

        val maxBar = snapshots.maxOfOrNull { maxOf(it.income, it.expense, it.infaq) } ?: 0.0
        val avgInfaq = if (snapshots.isNotEmpty()) round(snapshots.map { it.infaq }.average()) else 0.0
        val avgSavings = if (snapshots.isNotEmpty()) round(snapshots.map { it.netSavings }.average()) else 0.0

        return HijriMonthComparisonReport(
            snapshots = snapshots,
            latestMonth = snapshots.lastOrNull(),
            previousMonth = if (snapshots.size >= 2) snapshots[snapshots.size - 2] else null,
            maxBarValue = maxBar,
            averageMonthlyInfaq = avgInfaq,
            averageMonthlySavings = avgSavings
        )
    }

    private fun resolveHijriYearMonth(entry: JournalEntry, offsetDays: Int): Pair<Int, Int> {
        if (entry.hijriYear > 0 && entry.hijriMonth in 1..12) {
            return entry.hijriYear to entry.hijriMonth
        }
        val derived = HijriCalendarEngine.fromGregorian(
            date = entry.gregorianDate,
            manualOffsetDays = offsetDays
        )
        return derived.year to derived.month
    }

    private fun buildDescendingMonthKeys(anchor: HijriDate, count: Int): List<Pair<Int, Int>> {
        val result = mutableListOf<Pair<Int, Int>>()
        var y = anchor.year
        var m = anchor.month.coerceIn(1, 12)
        repeat(count) {
            result.add(y to m)
            m -= 1
            if (m < 1) {
                m = 12
                y -= 1
            }
        }
        return result
    }

    internal fun computeMoMPercent(current: Double, previous: Double?): Double? {
        if (previous == null) return null
        return when {
            previous > 0.0 -> ((current - previous) / previous) * 100.0
            current > 0.0 -> 100.0
            else -> null
        }
    }
}
