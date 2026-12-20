package com.example.core.zakat

import androidx.compose.runtime.Immutable
import com.example.core.accounting.JournalEntry
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.calendar.HijriDate
import com.example.core.infaq.InfaqDistributionRecord
import com.example.core.infaq.HijriVaultMonthBucket
import com.example.core.infaq.HijriVaultMonthTracker
import java.util.Date

enum class HaulAlertSeverity {
    INFO,
    WARNING,
    URGENT,
    DUE
}

@Immutable
data class HaulCountdownAlert(
    val severity: HaulAlertSeverity,
    val title: String,
    val message: String,
    val isNisabReached: Boolean,
    val isHaulFulfilled: Boolean,
    val daysElapsed: Int,
    val daysRemaining: Int,
    val haulTargetDays: Int,
    val progressFraction: Float,
    val estimatedZakatObligation: Double,
    val reserveShortfallAmount: Double,
    val targetHijriLabel: String
)

@Immutable
data class HijriMonthlyReminderAlert(
    val currentHijriLabel: String,
    val currentHijriDay: Int,
    val unpaidPreviousMonths: List<HijriVaultMonthBucket>,
    val currentMonthBucket: HijriVaultMonthBucket?,
    val totalUnpaidAcrossMonths: Double,
    val upcomingMilestoneTitle: String?,
    val upcomingMilestoneHint: String?
) {
    val hasUnpaidPreviousMonths: Boolean get() = unpaidPreviousMonths.isNotEmpty()
    val hasAnyReminder: Boolean
        get() = unpaidPreviousMonths.isNotEmpty() ||
            (currentMonthBucket?.remainingAmount ?: 0.0) > 1.0 ||
            upcomingMilestoneTitle != null
}

@Immutable
data class HaulAndHijriAlertSummary(
    val haulAlert: HaulCountdownAlert,
    val hijriReminder: HijriMonthlyReminderAlert
)

/**
 * Mesin evaluasi proaktif peringatan hitung mundur Haul Zakat Maal dan
 * pengingat bulanan Hijriyah (termasuk deteksi bulan Hijriyah sebelumnya
 * yang belum tuntas pada Virtual Infaq Vault).
 */
object HaulAndHijriAlertEngine {
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun evaluate(
        summary: ZakatMaalAutoSummary,
        journalEntries: List<JournalEntry>,
        infaqDistributions: List<InfaqDistributionRecord>,
        hijriOffsetDays: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): HaulAndHijriAlertSummary {
        val haulAlert = evaluateHaul(summary, hijriOffsetDays, nowMillis)
        val hijriReminder = evaluateHijriMonthly(
            journalEntries = journalEntries,
            infaqDistributions = infaqDistributions,
            hijriOffsetDays = hijriOffsetDays,
            nowMillis = nowMillis
        )
        return HaulAndHijriAlertSummary(
            haulAlert = haulAlert,
            hijriReminder = hijriReminder
        )
    }

    fun evaluateHaul(
        summary: ZakatMaalAutoSummary,
        hijriOffsetDays: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): HaulCountdownAlert {
        val targetMillis = nowMillis + (summary.haulRemainingDays.coerceAtLeast(0).toLong() * DAY_MS)
        val targetHijri = HijriCalendarEngine.fromGregorian(Date(targetMillis), hijriOffsetDays)
        val targetLabel = "${targetHijri.day} ${targetHijri.monthName} ${targetHijri.year} H"
        val progress = if (summary.haulTargetDays > 0) {
            (summary.haulElapsedDays.toFloat() / summary.haulTargetDays.toFloat()).coerceIn(0f, 1f)
        } else 0f

        val severity: HaulAlertSeverity
        val title: String
        val message: String

        when {
            summary.isNisabReached && summary.isHaulFulfilled -> {
                severity = HaulAlertSeverity.DUE
                title = "Haul Zakat Maal Telah Genap!"
                message = "Masa simpan ${summary.haulTargetDays} hari telah terpenuhi. Segera tunaikan zakat wajib atau pastikan saldo Rekening Khusus Zakat mencukupi."
            }
            summary.isNisabReached && summary.haulRemainingDays <= 7 -> {
                severity = HaulAlertSeverity.URGENT
                title = "Haul Mendesak: ${summary.haulRemainingDays} Hari Lagi"
                message = "Target haul jatuh pada $targetLabel. Periksa kembali kewajiban zakat dan kekurangan cadangan rekening khusus Anda."
            }
            summary.isNisabReached && summary.haulRemainingDays <= 30 -> {
                severity = HaulAlertSeverity.WARNING
                title = "Pengingat Haul: ${summary.haulRemainingDays} Hari Menuju Jatuh Tempo"
                message = "Siapkan dana cadangan di Rekening Zakat Wajib sebelum $targetLabel agar penyaluran tepat waktu."
            }
            summary.isNisabReached -> {
                severity = HaulAlertSeverity.INFO
                title = "Pelacakan Haul Aktif (${summary.haulElapsedDays}/${summary.haulTargetDays} Hari)"
                message = "Harta di atas nisab. Sisa ${summary.haulRemainingDays} hari menuju jadwal haul perkiraan $targetLabel."
            }
            summary.nisabProgressFraction >= 0.8f -> {
                severity = HaulAlertSeverity.WARNING
                val pct = (summary.nisabProgressFraction * 100).toInt()
                title = "Harta Mendekati Nisab ($pct%)"
                message = "Kurang sedikit lagi mencapai ${summary.activeNisabLabel}. Bila melampaui nisab, hitung mundur haul ${summary.haulTargetDays} hari dimulai."
            }
            else -> {
                severity = HaulAlertSeverity.INFO
                val pct = (summary.nisabProgressFraction * 100).toInt()
                title = "Di Bawah Nisab ($pct% Tercapai)"
                message = "Belum wajib Zakat Maal. Teruskan disiplin menabung & menyisihkan infaq bulanan."
            }
        }

        return HaulCountdownAlert(
            severity = severity,
            title = title,
            message = message,
            isNisabReached = summary.isNisabReached,
            isHaulFulfilled = summary.isHaulFulfilled,
            daysElapsed = summary.haulElapsedDays,
            daysRemaining = summary.haulRemainingDays.coerceAtLeast(0),
            haulTargetDays = summary.haulTargetDays,
            progressFraction = if (summary.isNisabReached) progress else summary.nisabProgressFraction.coerceIn(0f, 1f),
            estimatedZakatObligation = summary.totalMandatoryZakatObligation,
            reserveShortfallAmount = summary.reserveShortfallAmount,
            targetHijriLabel = targetLabel
        )
    }

    fun evaluateHijriMonthly(
        journalEntries: List<JournalEntry>,
        infaqDistributions: List<InfaqDistributionRecord>,
        hijriOffsetDays: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): HijriMonthlyReminderAlert {
        val currentHijri = HijriCalendarEngine.fromGregorian(Date(nowMillis), hijriOffsetDays)
        val currentPeriodKey = (currentHijri.year * 100) + currentHijri.month
        val buckets = HijriVaultMonthTracker.computeBuckets(
            journalEntries = journalEntries,
            distributions = infaqDistributions
        )

        val unpaidPrevious = buckets
            .filter { it.periodKey < currentPeriodKey && it.remainingAmount > 1.0 }
            .sortedBy { it.periodKey }

        val currentBucket = buckets.firstOrNull { it.periodKey == currentPeriodKey }
        val totalUnpaid = unpaidPrevious.sumOf { it.remainingAmount } +
            (currentBucket?.remainingAmount ?: 0.0)

        val (milestoneTitle, milestoneHint) = detectHijriMilestone(currentHijri)

        return HijriMonthlyReminderAlert(
            currentHijriLabel = "${currentHijri.day} ${currentHijri.monthName} ${currentHijri.year} H",
            currentHijriDay = currentHijri.day,
            unpaidPreviousMonths = unpaidPrevious,
            currentMonthBucket = currentBucket,
            totalUnpaidAcrossMonths = totalUnpaid,
            upcomingMilestoneTitle = milestoneTitle,
            upcomingMilestoneHint = milestoneHint
        )
    }

    private fun detectHijriMilestone(hijri: HijriDate): Pair<String?, String?> {
        return when {
            hijri.day == 1 ->
                "Awal Bulan ${hijri.monthName} ${hijri.year} H" to
                    "Waktu ideal meninjau tutup buku bulan Hijriyah lalu dan merencanakan infaq awal bulan."
            hijri.day in 12..15 ->
                "Pekan Ayyamul Bidh (${hijri.monthName})" to
                    "Manfaatkan momentum pertengahan bulan Hijriyah untuk menjaga sedekah & audit Vault."
            hijri.month == 9 && hijri.day in 1..20 ->
                "Momentum Ramadhan (${hijri.day} Ramadhan)" to
                    "Mulai hitung & siapkan Zakat Fitrah keluarga serta evaluasi target Zakat Maal."
            hijri.month == 9 && hijri.day >= 21 ->
                "10 Hari Terakhir Ramadhan" to
                    "Pastikan Zakat Fitrah ditunaikan sebelum shalat Idul Fitri dan salurkan sisa Infaq Vault."
            hijri.month == 12 && hijri.day in 1..10 ->
                "10 Hari Awal Dzulhijjah" to
                    "Amalan dan sedekah pada hari-hari ini sangat utama; tinjau rencana ibadah Qurban."
            else -> null to null
        }
    }
}
