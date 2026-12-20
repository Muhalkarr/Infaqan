package com.example.core.zakat

import androidx.compose.runtime.Immutable
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlin.math.floor
import kotlin.math.round

enum class AgricultureCropType(
    val displayName: String,
    val nisabKg: Double,
    val defaultPricePerKg: Double,
    val unitNote: String
) {
    GABAH_BERAS("Padi / Gabah Berkulit", 653.0, 7_000.0, "Nisab 5 wasaq = 653 kg gabah"),
    BERAS_BERSIH("Beras Bersih (Tanpa Kulit)", 524.0, 15_000.0, "Nisab 5 wasaq = 524 kg beras"),
    GANDUM_JAGUNG("Gandum / Jagung / Biji-bijian", 524.0, 10_000.0, "Nisab 5 wasaq = 524 kg"),
    KURMA_KISMIS("Kurma / Kismis Kering", 524.0, 45_000.0, "Nisab 5 wasaq = 524 kg")
}

enum class IrrigationType(
    val displayName: String,
    val rate: Double,
    val description: String
) {
    RAIN_FED("Tadah Hujan / Alami (10%)", 0.10, "Tanpa biaya pengairan (al-'usyr)"),
    MIXED("Campuran Alami & Irigasi (7,5%)", 0.075, "Sebagian tadah hujan, sebagian pompa/berbiaya"),
    IRRIGATED("Irigasi Berbiaya / Pompa (5%)", 0.05, "Memerlukan biaya pengairan (nishful 'usyr)")
}

/**
 * Zakat Pertanian / Zira'ah — wajib tiap panen tanpa syarat haul.
 */
@Immutable
data class ZakatAgricultureCalculation(
    val cropType: AgricultureCropType = AgricultureCropType.GABAH_BERAS,
    val harvestWeightKg: Double = 0.0,
    val pricePerKg: Double = 7_000.0,
    val irrigationType: IrrigationType = IrrigationType.IRRIGATED
) {
    val nisabKg: Double get() = cropType.nisabKg
    val isObligatory: Boolean get() = harvestWeightKg > 0.0 && harvestWeightKg >= nisabKg
    val shortageKg: Double get() = (nisabKg - harvestWeightKg).coerceAtLeast(0.0)
    val zakatWeightKg: Double get() = if (isObligatory) round(harvestWeightKg * irrigationType.rate * 100.0) / 100.0 else 0.0
    val zakatRupiah: Double get() = if (isObligatory) round(zakatWeightKg * pricePerKg.coerceAtLeast(0.0)) else 0.0
    val grossHarvestValueRupiah: Double get() = round(harvestWeightKg.coerceAtLeast(0.0) * pricePerKg.coerceAtLeast(0.0))
}

@Immutable
data class LivestockZakatResult(
    val isObligatory: Boolean,
    val summaryText: String,
    val estimatedRupiah: Double,
    val shortageHeads: Int
)

/**
 * Zakat Peternakan / An'am — Kambing/Domba, Sapi/Kerbau, dan Unta (syarat Haul 1 tahun).
 */
@Immutable
data class ZakatLivestockCalculation(
    val goatCount: Int = 0,
    val cattleCount: Int = 0,
    val camelCount: Int = 0,
    val estimatedGoatPrice: Double = 3_500_000.0,
    val estimatedCattlePrice: Double = 18_000_000.0,
    val estimatedCamelPrice: Double = 35_000_000.0,
    val isHaulFulfilled: Boolean = true
) {
    fun evaluateGoats(): LivestockZakatResult {
        val count = goatCount.coerceAtLeast(0)
        if (count < 40) {
            return LivestockZakatResult(false, "Belum mencapai nisab (min. 40 ekor)", 0.0, 40 - count)
        }
        val heads = when {
            count <= 120 -> 1
            count <= 200 -> 2
            count <= 300 -> 3
            else -> floor(count / 100.0).toInt()
        }
        val est = if (isHaulFulfilled) round(heads * estimatedGoatPrice.coerceAtLeast(0.0)) else 0.0
        return LivestockZakatResult(
            isObligatory = isHaulFulfilled,
            summaryText = "$heads ekor kambing/domba",
            estimatedRupiah = est,
            shortageHeads = 0
        )
    }

    fun evaluateCattle(): LivestockZakatResult {
        val count = cattleCount.coerceAtLeast(0)
        if (count < 30) {
            return LivestockZakatResult(false, "Belum mencapai nisab (min. 30 ekor)", 0.0, 30 - count)
        }
        var bestTabi = 0
        var bestMusinnah = 0
        var bestRemainder = Int.MAX_VALUE
        var bestTotal = Int.MAX_VALUE

        val maxMusinnah = count / 40
        for (m in 0..maxMusinnah) {
            val left = count - (m * 40)
            val t = left / 30
            val rem = left - (t * 30)
            val total = t + m
            if (rem < bestRemainder || (rem == bestRemainder && total < bestTotal)) {
                bestRemainder = rem
                bestTotal = total
                bestTabi = t
                bestMusinnah = m
            }
        }

        val parts = buildList {
            if (bestTabi > 0) add("$bestTabi tabi' (1 thn)")
            if (bestMusinnah > 0) add("$bestMusinnah musinnah (2 thn)")
        }
        val approxUnitMultiplier = (bestTabi * 0.65) + (bestMusinnah * 1.0)
        val est = if (isHaulFulfilled) round(approxUnitMultiplier * estimatedCattlePrice.coerceAtLeast(0.0)) else 0.0
        return LivestockZakatResult(
            isObligatory = isHaulFulfilled,
            summaryText = parts.joinToString(" + "),
            estimatedRupiah = est,
            shortageHeads = 0
        )
    }

    fun evaluateCamels(): LivestockZakatResult {
        val count = camelCount.coerceAtLeast(0)
        if (count < 5) {
            return LivestockZakatResult(false, "Belum mencapai nisab (min. 5 ekor)", 0.0, 5 - count)
        }
        val goatPrice = estimatedGoatPrice.coerceAtLeast(0.0)
        val camelPrice = estimatedCamelPrice.coerceAtLeast(0.0)
        val (text, estRaw) = when (count) {
            in 5..9 -> "1 ekor kambing" to goatPrice
            in 10..14 -> "2 ekor kambing" to (2 * goatPrice)
            in 15..19 -> "3 ekor kambing" to (3 * goatPrice)
            in 20..24 -> "4 ekor kambing" to (4 * goatPrice)
            in 25..35 -> "1 bintu makhad (1 thn)" to (0.55 * camelPrice)
            in 36..45 -> "1 bintu labun (2 thn)" to (0.75 * camelPrice)
            in 46..60 -> "1 hiqqah (3 thn)" to (1.0 * camelPrice)
            in 61..75 -> "1 jadza'ah (4 thn)" to (1.2 * camelPrice)
            in 76..90 -> "2 bintu labun (2 thn)" to (1.5 * camelPrice)
            in 91..120 -> "2 hiqqah (3 thn)" to (2.0 * camelPrice)
            else -> {
                var bestLabun = 0
                var bestHiqqah = 0
                var bestRem = Int.MAX_VALUE
                var bestTotal = Int.MAX_VALUE
                val maxHiqqah = count / 50
                for (h in 0..maxHiqqah) {
                    val left = count - (h * 50)
                    val l = left / 40
                    val rem = left - (l * 40)
                    val total = h + l
                    if (rem < bestRem || (rem == bestRem && total < bestTotal)) {
                        bestRem = rem
                        bestTotal = total
                        bestLabun = l
                        bestHiqqah = h
                    }
                }
                val parts = buildList {
                    if (bestLabun > 0) add("$bestLabun bintu labun (2 thn)")
                    if (bestHiqqah > 0) add("$bestHiqqah hiqqah (3 thn)")
                }
                parts.joinToString(" + ") to (((bestLabun * 0.75) + (bestHiqqah * 1.0)) * camelPrice)
            }
        }
        return LivestockZakatResult(
            isObligatory = isHaulFulfilled,
            summaryText = text,
            estimatedRupiah = if (isHaulFulfilled) round(estRaw) else 0.0,
            shortageHeads = 0
        )
    }

    val totalEstimatedZakatRupiah: Double
        get() = round(
            evaluateGoats().estimatedRupiah +
                evaluateCattle().estimatedRupiah +
                evaluateCamels().estimatedRupiah
        )

    val isAnyObligatory: Boolean
        get() = evaluateGoats().isObligatory || evaluateCattle().isObligatory || evaluateCamels().isObligatory
}

/**
 * Zakat Barang Tambang / Ma'din — tarif 2,5% saat diperoleh (tanpa haul).
 */
@Immutable
data class ZakatMiningCalculation(
    val mineralSourceName: String = "Hasil Tambang / Mineral",
    val extractedValueRupiah: Double = 0.0,
    val extractionCostDeduction: Double = 0.0,
    val isNetOfExtractionCost: Boolean = true,
    val requireNisab85g: Boolean = true
) {
    val rate: Double get() = 0.025
    val taxableBase: Double
        get() = if (isNetOfExtractionCost) {
            (extractedValueRupiah - extractionCostDeduction).coerceAtLeast(0.0)
        } else {
            extractedValueRupiah.coerceAtLeast(0.0)
        }

    fun nisabThreshold(goldPricePerGram: Double): Double = round(85.0 * goldPricePerGram.coerceAtLeast(1_000.0))

    fun isObligatory(goldPricePerGram: Double): Boolean {
        if (taxableBase <= 0.0) return false
        return if (requireNisab85g) taxableBase >= nisabThreshold(goldPricePerGram) else true
    }

    fun zakatAmount(goldPricePerGram: Double): Double {
        return if (isObligatory(goldPricePerGram)) round(taxableBase * rate) else 0.0
    }
}

enum class MustaghallatMethod(
    val displayName: String,
    val rate: Double,
    val isGrossBased: Boolean,
    val description: String
) {
    PROFIT_2_5_PERCENT("Pendapatan Bersih × 2,5% (Jumhur)", 0.025, false, "Qiyas zakat mal / profesi atas laba bersih sewa tahunan"),
    CROP_ANALOGY_5_PERCENT("Pendapatan Bersih × 5% (Qiyas Zira'ah)", 0.05, false, "Menyamakan aset produktif dengan tanah pertanian beririgasi"),
    CROP_ANALOGY_10_PERCENT("Pendapatan Kotor × 10% (Qiyas Tadah Hujan)", 0.10, true, "Pendekatan kehati-hatian atas hasil sewa kotor tahunan")
}

/**
 * Zakat Sewa / Properti & Aset Produktif (Mustaghallat).
 */
@Immutable
data class ZakatMustaghallatCalculation(
    val assetName: String = "Properti / Aset Sewa Produktif",
    val annualGrossRentalIncome: Double = 0.0,
    val annualMaintenanceAndExpenses: Double = 0.0,
    val method: MustaghallatMethod = MustaghallatMethod.PROFIT_2_5_PERCENT
) {
    val netIncome: Double get() = (annualGrossRentalIncome - annualMaintenanceAndExpenses).coerceAtLeast(0.0)
    val taxableBase: Double get() = if (method.isGrossBased) annualGrossRentalIncome.coerceAtLeast(0.0) else netIncome

    fun nisabThreshold(goldPricePerGram: Double): Double = round(85.0 * goldPricePerGram.coerceAtLeast(1_000.0))

    fun isObligatory(goldPricePerGram: Double): Boolean {
        return taxableBase > 0.0 && taxableBase >= nisabThreshold(goldPricePerGram)
    }

    fun zakatAmount(goldPricePerGram: Double): Double {
        return if (isObligatory(goldPricePerGram)) round(taxableBase * method.rate) else 0.0
    }
}

enum class CommodityCategory(val displayName: String) {
    SILVER("Perak Fisik"),
    AGRICULTURE("Pertanian (Zira'ah)"),
    LIVESTOCK("Peternakan (An'am)"),
    MINING("Tambang (Ma'din)"),
    MUSTAGHALLAT("Mustaghallat (Sewa)")
}

/**
 * Entri riwayat tersimpan untuk setiap komoditas agar pengguna dapat mencatat
 * lebih dari satu panen, kelompok ternak, hasil tambang, atau properti sewa.
 */
@Immutable
data class CommodityHistoryEntry(
    val id: String,
    val category: CommodityCategory,
    val title: String,
    val detailSummary: String,
    val amountRupiah: Double,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val isPaid: Boolean = false,
    val baseValueRupiah: Double? = null,
    val nisabThresholdRupiah: Double? = null,
    val nisabStatusLabel: String = "",
    val rateLabel: String = "",
    val auditNote: String = ""
)

/**
 * Wadah gabungan seluruh ekstensi komoditas Zakat Maal & kepemilikan Perak Fisik.
 * Diserialisasi dengan Moshi ke `app_settings` dan `BackupPreferencesSnapshot`.
 */
@Immutable
data class ZakatCommoditiesState(
    val physicalSilverWeightGrams: Double = 0.0,
    val agriculture: ZakatAgricultureCalculation = ZakatAgricultureCalculation(),
    val livestock: ZakatLivestockCalculation = ZakatLivestockCalculation(),
    val mining: ZakatMiningCalculation = ZakatMiningCalculation(),
    val mustaghallat: ZakatMustaghallatCalculation = ZakatMustaghallatCalculation(),
    val savedEntries: List<CommodityHistoryEntry> = emptyList()
) {
    fun physicalSilverValue(silverPricePerGram: Double): Double {
        return round(physicalSilverWeightGrams.coerceAtLeast(0.0) * silverPricePerGram.coerceAtLeast(1_000.0))
    }

    fun totalStandaloneCommodityZakat(goldPricePerGram: Double): Double {
        return round(
            agriculture.zakatRupiah +
                livestock.totalEstimatedZakatRupiah +
                mining.zakatAmount(goldPricePerGram) +
                mustaghallat.zakatAmount(goldPricePerGram)
        )
    }

    fun savedHistoryUnpaidTotal(category: CommodityCategory? = null): Double {
        return round(
            savedEntries
                .filter { !it.isPaid && (category == null || it.category == category) }
                .sumOf { it.amountRupiah.coerceAtLeast(0.0) }
        )
    }

    fun savedHistoryPaidTotal(category: CommodityCategory? = null): Double {
        return round(
            savedEntries
                .filter { it.isPaid && (category == null || it.category == category) }
                .sumOf { it.amountRupiah.coerceAtLeast(0.0) }
        )
    }

    fun toJson(): String = try {
        adapter.toJson(this)
    } catch (_: Exception) {
        "{}"
    }

    companion object {
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        private val adapter = moshi.adapter(ZakatCommoditiesState::class.java)

        fun fromJson(jsonStr: String?): ZakatCommoditiesState {
            if (jsonStr.isNullOrBlank()) return ZakatCommoditiesState()
            return try {
                val parsed = adapter.fromJson(jsonStr) ?: ZakatCommoditiesState()
                parsed.copy(
                    physicalSilverWeightGrams = parsed.physicalSilverWeightGrams.coerceAtLeast(0.0)
                )
            } catch (_: Exception) {
                ZakatCommoditiesState()
            }
        }
    }
}
