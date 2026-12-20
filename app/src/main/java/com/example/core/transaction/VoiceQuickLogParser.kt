package com.example.core.transaction

import java.util.Locale

data class ParsedVoiceTransaction(
    val isIncome: Boolean,
    val amount: Double,
    val description: String,
    val isInfaqHint: Boolean = false
)

/**
 * Parser kalimat suara / teks cepat bahasa Indonesia untuk pengisian transaksi instan.
 * Contoh:
 * - "keluar makan siang 45 ribu" -> EXPENSE, 45000.0, "Makan siang"
 * - "masuk gaji bulanan 7,5 juta" -> INFLOW, 7500000.0, "Gaji bulanan"
 * - "infaq masjid 100rb" -> EXPENSE, 100000.0, "Infaq masjid" (isInfaqHint = true)
 */
object VoiceQuickLogParser {
    private val incomeKeywords = listOf(
        "masuk", "pemasukan", "terima", "dapat", "gaji", "bonus", "pendapatan",
        "transfer masuk", "honor", "fee", "penjualan", "profit", "dividen", "hadiah"
    )
    private val infaqKeywords = listOf(
        "infaq", "infak", "sedekah", "zakat", "wakaf", "donasi", "fidyah", "kafarat", "qurban"
    )
    private val leadingActionWords = setOf(
        "keluar", "pengeluaran", "beli", "bayar", "catat", "tambah", "masuk", "pemasukan",
        "terima", "dapat", "uang", "sebesar", "senilai", "rp", "rupiah"
    )

    private val amountRegex = Regex(
        """(?:rp\.?\s*)?(\d{1,3}(?:[.\s]\d{3})+|\d+(?:[.,]\d+)?)\s*(ribu|rb|k|juta|jt|miliar|m)?\b""",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawTranscript: String): ParsedVoiceTransaction? {
        val cleaned = rawTranscript.trim()
        if (cleaned.isBlank()) return null
        val lower = cleaned.lowercase(Locale.forLanguageTag("id-ID"))

        val isInfaq = infaqKeywords.any { lower.contains(it) }
        val isIncome = !isInfaq && incomeKeywords.any { lower.contains(it) }

        val match = amountRegex.findAll(lower).lastOrNull() ?: return null
        val numberToken = match.groupValues[1]
        val unitToken = match.groupValues[2].lowercase(Locale.US)

        val baseNumber = parseLocalizedNumber(numberToken, hasUnit = unitToken.isNotBlank()) ?: return null
        val multiplier = when (unitToken) {
            "ribu", "rb", "k" -> 1_000.0
            "juta", "jt" -> 1_000_000.0
            "miliar", "m" -> 1_000_000_000.0
            else -> 1.0
        }
        val finalAmount = kotlin.math.round(baseNumber * multiplier)
        if (finalAmount <= 0.0) return null

        val descRaw = cleaned.removeRange(match.range)
            .replace(Regex("""\b(rp\.?|rupiah|sebesar|senilai)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val tokens = descRaw.split(" ")
            .filter { it.isNotBlank() }
            .dropWhile { it.lowercase(Locale.forLanguageTag("id-ID")) in leadingActionWords }

        val description = tokens.joinToString(" ").trim()
            .ifBlank {
                when {
                    isInfaq -> "Infaq & Sedekah"
                    isIncome -> "Pemasukan Cepat"
                    else -> "Pengeluaran Cepat"
                }
            }
            .replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.forLanguageTag("id-ID")) else ch.toString()
            }

        return ParsedVoiceTransaction(
            isIncome = isIncome,
            amount = finalAmount,
            description = description,
            isInfaqHint = isInfaq
        )
    }

    private fun parseLocalizedNumber(raw: String, hasUnit: Boolean): Double? {
        val compact = raw.replace(" ", "")
        return if (hasUnit) {
            compact.replace(",", ".").toDoubleOrNull()
        } else {
            // Treat "150.000" as thousand-separated integer
            val normalized = if (compact.matches(Regex("""\d{1,3}(?:\.\d{3})+"""))) {
                compact.replace(".", "")
            } else {
                compact.replace(",", ".")
            }
            normalized.toDoubleOrNull()
        }
    }
}
