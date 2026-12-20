package com.example.core.scheduler

import androidx.compose.runtime.Immutable
import com.example.core.calendar.HijriCalendarEngine
import java.util.Calendar
import java.util.Date
import java.util.UUID

enum class RecurringType {
    INCOME,
    EXPENSE
}

enum class RecurringFrequency(val label: String) {
    DAILY("Harian"),
    WEEKLY("Mingguan"),
    MONTHLY("Bulanan")
}

@Immutable
data class RecurringTransaction(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val type: RecurringType,
    val amount: Double,
    val categoryAccountId: String,
    val assetAccountId: String,
    val frequency: RecurringFrequency = RecurringFrequency.MONTHLY,
    val dayOfMonthOrWeek: Int = 1, // 1-31 for monthly, 1-7 for weekly
    val customInfaqRate: Double = 0.05,
    val enableRoundUp: Boolean = true,
    val roundUpStep: Double = 5000.0,
    val isActive: Boolean = true,
    val autoExecute: Boolean = true,
    val lastExecutedDate: Date? = null,
    val lastExecutedPeriodKey: String? = null,
    val lastExecutionTimestamp: Long = 0L,
    val nextDueDate: Date = calculateInitialDueDate(frequency, dayOfMonthOrWeek),
    val note: String = "",
    val useHijriMonthlySchedule: Boolean = false,
    val hijriDayOfMonth: Int = 1
) {
    /**
     * Menghasilkan kunci periode unik (misal: "2026-09" untuk bulanan Masehi,
     * "H-1448-04" untuk bulanan Hijriyah, "2026-W37" untuk mingguan, "2026-09-11" untuk harian).
     * Kunci ini mencegah double-posting jika aplikasi dibuka berulang kali pada periode yang sama.
     */
    fun generatePeriodKey(date: Date = Date(), hijriOffsetDays: Int = 0): String {
        if (frequency == RecurringFrequency.MONTHLY && useHijriMonthlySchedule) {
            val hijri = HijriCalendarEngine.fromGregorian(date, manualOffsetDays = hijriOffsetDays)
            return String.format(java.util.Locale.US, "H-%04d-%02d", hijri.year, hijri.month)
        }
        val cal = Calendar.getInstance().apply { time = date }
        val year = cal.get(Calendar.YEAR)
        return when (frequency) {
            RecurringFrequency.MONTHLY -> String.format(java.util.Locale.US, "%04d-%02d", year, cal.get(Calendar.MONTH) + 1)
            RecurringFrequency.WEEKLY -> String.format(java.util.Locale.US, "%04d-W%02d", year, cal.get(Calendar.WEEK_OF_YEAR))
            RecurringFrequency.DAILY -> String.format(java.util.Locale.US, "%04d-%02d-%02d", year, cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        }
    }

    fun isDue(currentDate: Date = Date()): Boolean {
        if (!isActive) return false
        val currentPeriodKey = generatePeriodKey(currentDate)
        if (lastExecutedPeriodKey == currentPeriodKey) return false
        return currentDate.after(nextDueDate) || isSameDay(currentDate, nextDueDate)
    }

    companion object {
        private val HIJRI_TAG_REGEX = Regex("""\[HIJRI_DAY:(\d{1,2})]""")

        fun encodeHijriScheduleTag(note: String, useHijri: Boolean, hijriDay: Int): String {
            val cleaned = stripHijriScheduleTag(note)
            if (!useHijri) return cleaned
            val tag = "[HIJRI_DAY:${hijriDay.coerceIn(1, 29)}]"
            return if (cleaned.isNotBlank()) "$cleaned $tag" else tag
        }

        fun parseHijriScheduleTag(note: String?): Int? {
            if (note.isNullOrBlank()) return null
            val match = HIJRI_TAG_REGEX.find(note) ?: return null
            return match.groupValues[1].toIntOrNull()?.coerceIn(1, 29)
        }

        fun stripHijriScheduleTag(note: String): String {
            return note.replace(HIJRI_TAG_REGEX, "").replace(Regex("""\s{2,}"""), " ").trim()
        }

        fun calculateInitialDueDate(
            frequency: RecurringFrequency,
            dayValue: Int,
            useHijriMonthlySchedule: Boolean = false,
            hijriDayOfMonth: Int = 1,
            referenceDate: Date = Date(),
            hijriOffsetDays: Int = 0
        ): Date {
            if (frequency == RecurringFrequency.MONTHLY && useHijriMonthlySchedule) {
                return calculateNextHijriDueDate(
                    fromDate = referenceDate,
                    targetHijriDay = hijriDayOfMonth.coerceIn(1, 29),
                    includeSameDay = true,
                    hijriOffsetDays = hijriOffsetDays
                )
            }
            val cal = Calendar.getInstance().apply { time = referenceDate }
            when (frequency) {
                RecurringFrequency.MONTHLY -> {
                    val currentDay = cal.get(Calendar.DAY_OF_MONTH)
                    val targetDay = dayValue.coerceIn(1, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                    cal.set(Calendar.DAY_OF_MONTH, targetDay)
                    cal.set(Calendar.HOUR_OF_DAY, 8)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    if (currentDay > targetDay) {
                        cal.add(Calendar.MONTH, 1)
                    }
                }
                RecurringFrequency.WEEKLY -> {
                    val currentDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                    val targetDayOfWeek = dayValue.coerceIn(1, 7) // Calendar.SUNDAY = 1 to SATURDAY = 7
                    cal.set(Calendar.DAY_OF_WEEK, targetDayOfWeek)
                    cal.set(Calendar.HOUR_OF_DAY, 8)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    if (currentDayOfWeek > targetDayOfWeek) {
                        cal.add(Calendar.WEEK_OF_YEAR, 1)
                    }
                }
                RecurringFrequency.DAILY -> {
                    cal.set(Calendar.HOUR_OF_DAY, 8)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                }
            }
            return cal.time
        }

        fun calculateNextDueDate(
            lastDate: Date,
            frequency: RecurringFrequency,
            dayValue: Int,
            useHijriMonthlySchedule: Boolean = false,
            hijriDayOfMonth: Int = 1,
            hijriOffsetDays: Int = 0
        ): Date {
            if (frequency == RecurringFrequency.MONTHLY && useHijriMonthlySchedule) {
                return calculateNextHijriDueDate(
                    fromDate = lastDate,
                    targetHijriDay = hijriDayOfMonth.coerceIn(1, 29),
                    includeSameDay = false,
                    hijriOffsetDays = hijriOffsetDays
                )
            }
            val cal = Calendar.getInstance()
            cal.time = lastDate
            when (frequency) {
                RecurringFrequency.MONTHLY -> {
                    cal.add(Calendar.MONTH, 1)
                    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    cal.set(Calendar.DAY_OF_MONTH, dayValue.coerceIn(1, maxDay))
                }
                RecurringFrequency.WEEKLY -> {
                    cal.add(Calendar.WEEK_OF_YEAR, 1)
                }
                RecurringFrequency.DAILY -> {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            cal.set(Calendar.HOUR_OF_DAY, 8)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.time
        }

        /**
         * Mencari tanggal Masehi berikutnya yang bertepatan dengan tanggal Hijriyah tertentu (1..29)
         * menggunakan iterasi hari di atas HijriCalendarEngine sehingga akurat lintas bulan Qamariyah.
         */
        fun calculateNextHijriDueDate(
            fromDate: Date,
            targetHijriDay: Int,
            includeSameDay: Boolean = false,
            hijriOffsetDays: Int = 0
        ): Date {
            val clampedDay = targetHijriDay.coerceIn(1, 29)
            val baseHijri = HijriCalendarEngine.fromGregorian(fromDate, manualOffsetDays = hijriOffsetDays)
            val cal = Calendar.getInstance().apply {
                time = fromDate
                set(Calendar.HOUR_OF_DAY, 8)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOffset = if (includeSameDay) 0 else 1
            for (step in startOffset..40) {
                val probe = (cal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, step)
                }
                val h = HijriCalendarEngine.fromGregorian(probe.time, manualOffsetDays = hijriOffsetDays)
                val isDifferentMonth = (h.year != baseHijri.year) || (h.month != baseHijri.month)
                if (h.day == clampedDay && (includeSameDay || isDifferentMonth || h.day > baseHijri.day)) {
                    return probe.time
                }
            }
            cal.add(Calendar.DAY_OF_YEAR, 30)
            return cal.time
        }

        private fun isSameDay(d1: Date, d2: Date): Boolean {
            val c1 = Calendar.getInstance().apply { time = d1 }
            val c2 = Calendar.getInstance().apply { time = d2 }
            return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
                c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
        }
    }
}
