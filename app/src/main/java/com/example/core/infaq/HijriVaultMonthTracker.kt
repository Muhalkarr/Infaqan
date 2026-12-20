package com.example.core.infaq

import androidx.compose.runtime.Immutable
import com.example.core.accounting.JournalEntry
import com.example.core.calendar.HijriDate
import kotlin.math.abs

/**
 * Representasi saldo & status penunaian Infaq Vault untuk satu bulan Hijriyah tertentu.
 */
@Immutable
data class HijriVaultMonthBucket(
    val hijriYear: Int,
    val hijriMonth: Int,
    val allocatedAmount: Double,
    val disbursedAmount: Double,
    val contributorEntryCount: Int,
    val payoutEntryCount: Int,
    val attributedPayoutCount: Int = 0
) {
    val monthName: String
        get() = HijriDate.monthNames.getOrElse(hijriMonth - 1) { "Bulan $hijriMonth" }

    val shortLabel: String
        get() = "$monthName $hijriYear H"

    val periodKey: Int
        get() = (hijriYear * 100) + hijriMonth

    /** Sisa infaq khusus bulan ini yang belum ditunaikan (>= 0). */
    val remainingAmount: Double
        get() = (allocatedAmount - disbursedAmount).coerceAtLeast(0.0)

    /** Kelebihan penyaluran dibanding pemasukan Vault bulan ini (>= 0). */
    val overDisbursedAmount: Double
        get() = (disbursedAmount - allocatedAmount).coerceAtLeast(0.0)

    val isSettled: Boolean
        get() = allocatedAmount > 0.0 && remainingAmount <= 0.5

    val progressFraction: Float
        get() = if (allocatedAmount <= 0.0) {
            if (disbursedAmount > 0.0) 1f else 0f
        } else {
            (disbursedAmount / allocatedAmount).toFloat().coerceIn(0f, 1f)
        }
}

/**
 * Ringkasan seluruh ember (bucket) bulan Hijriyah untuk Virtual Infaq Vault (`acc_vault`).
 *
 * Mendukung isolasi penunaian lintas bulan: jika sebuah penyaluran (mis. dibayar pada
 * pertengahan Rajab) membawa tag `[Periode Vault: 4/1448]`, maka pemotongan otomatis
 * diatribusikan ke bulan Rabiul Akhir 1448 H tanpa mengganggu saldo bulan Rajab.
 */
object HijriVaultMonthTracker {
    private val PERIOD_TAG_REGEX = Regex("""\[Periode Vault:\s*(\d{1,2})\s*/\s*(\d{4})\s*]""")

    fun formatPeriodTag(hijriYear: Int, hijriMonth: Int): String {
        return "[Periode Vault: $hijriMonth/$hijriYear]"
    }

    fun parsePeriodTag(text: String?): Pair<Int, Int>? {
        if (text.isNullOrBlank()) return null
        val match = PERIOD_TAG_REGEX.find(text) ?: return null
        val month = match.groupValues[1].toIntOrNull() ?: return null
        val year = match.groupValues[2].toIntOrNull() ?: return null
        if (month !in 1..12 || year < 1000) return null
        return year to month
    }

    fun stripPeriodTag(text: String): String {
        return text.replace(PERIOD_TAG_REGEX, "").replace(Regex("""\s{2,}"""), " ").trim()
    }

    fun appendOrReplacePeriodTag(notes: String, target: Pair<Int, Int>?): String {
        val cleaned = stripPeriodTag(notes)
        if (target == null) return cleaned
        val tag = formatPeriodTag(hijriYear = target.first, hijriMonth = target.second)
        return if (cleaned.isNotBlank()) "$cleaned $tag" else tag
    }

    fun computeBuckets(
        journalEntries: List<JournalEntry>,
        distributions: List<InfaqDistributionRecord> = emptyList(),
        excludeDistributionId: String? = null
    ): List<HijriVaultMonthBucket> {
        data class MutableBucket(
            val year: Int,
            val month: Int,
            var allocated: Double = 0.0,
            var disbursed: Double = 0.0,
            var contributorEntries: Int = 0,
            var payoutEntries: Int = 0,
            var attributedPayouts: Int = 0
        )

        val distributionByJournalId = distributions
            .filter { it.linkedJournalEntryId.isNotBlank() }
            .associateBy { it.linkedJournalEntryId }

        val excludedJournalId = excludeDistributionId?.let { exId ->
            distributions.firstOrNull { it.id == exId }?.linkedJournalEntryId?.takeIf { it.isNotBlank() }
        }

        val map = mutableMapOf<Int, MutableBucket>()

        fun bucketFor(year: Int, month: Int): MutableBucket {
            val safeMonth = month.coerceIn(1, 12)
            val safeYear = if (year > 0) year else 1446
            val key = (safeYear * 100) + safeMonth
            return map.getOrPut(key) { MutableBucket(safeYear, safeMonth) }
        }

        for (entry in journalEntries) {
            if (entry.hijriYear <= 0 || entry.hijriMonth !in 1..12) continue

            var vaultCredit = 0.0
            var vaultDebit = 0.0
            for (line in entry.lines) {
                if (line.accountId == "acc_vault") {
                    if (line.credit > 0.0) vaultCredit += line.credit
                    if (line.debit > 0.0) vaultDebit += line.debit
                }
            }

            if (vaultCredit > 0.0) {
                val b = bucketFor(entry.hijriYear, entry.hijriMonth)
                b.allocated += vaultCredit
                b.contributorEntries += 1
            }

            if (vaultDebit > 0.0 && entry.id != excludedJournalId) {
                val linkedDist = distributionByJournalId[entry.id]
                val explicitTarget = parsePeriodTag(linkedDist?.notes)
                    ?: parsePeriodTag(entry.description)
                val targetYear = explicitTarget?.first ?: entry.hijriYear
                val targetMonth = explicitTarget?.second ?: entry.hijriMonth
                val b = bucketFor(targetYear, targetMonth)
                b.disbursed += vaultDebit
                b.payoutEntries += 1
                if (explicitTarget != null) {
                    b.attributedPayouts += 1
                }
            }
        }

        return map.values
            .map {
                HijriVaultMonthBucket(
                    hijriYear = it.year,
                    hijriMonth = it.month,
                    allocatedAmount = it.allocated,
                    disbursedAmount = it.disbursed,
                    contributorEntryCount = it.contributorEntries,
                    payoutEntryCount = it.payoutEntries,
                    attributedPayoutCount = it.attributedPayouts
                )
            }
            .sortedByDescending { it.periodKey }
    }

    /**
     * Mengembalikan daftar bulan yang masih memiliki tunggakan/sisa infaq,
     * diurutkan dari bulan paling lama (FIFO) agar mudah diprioritaskan.
     */
    fun unsettledBucketsOldestFirst(buckets: List<HijriVaultMonthBucket>): List<HijriVaultMonthBucket> {
        return buckets
            .filter { it.remainingAmount > 0.5 }
            .sortedBy { it.periodKey }
    }

    fun formatCompactGap(amount: Double): String {
        val safe = abs(amount)
        return when {
            safe >= 1_000_000.0 -> {
                val jt = safe / 1_000_000.0
                val rounded = if (jt % 1.0 == 0.0) jt.toInt().toString() else String.format(java.util.Locale.US, "%.1f", jt)
                "Rp ${rounded}jt"
            }
            safe >= 1_000.0 -> "Rp ${(safe / 1_000.0).toInt()}rb"
            else -> "Rp ${safe.toLong()}"
        }
    }
}
