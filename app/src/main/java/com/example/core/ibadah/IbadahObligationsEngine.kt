package com.example.core.ibadah

import androidx.compose.runtime.Immutable
import com.example.core.infaq.AsnafCategory
import kotlin.math.round

enum class IbadahObligationTab(
    val title: String,
    val shortTitle: String,
    val asnafDefault: AsnafCategory
) {
    FIDYAH("Fidyah Puasa", "Fidyah", AsnafCategory.FAKIR_MISKIN),
    KAFARAT("Kafarat Pelanggaran", "Kafarat", AsnafCategory.FAKIR_MISKIN),
    WAKAF("Wakaf Produktif", "Wakaf", AsnafCategory.FISABILILLAH),
    QURBAN("Planner Qurban", "Qurban", AsnafCategory.UMUM)
}

@Immutable
data class FidyahCalculation(
    val missedDays: Int,
    val mealCostPerDayIdr: Double,
    val riceKgPerDay: Double,
    val totalIdr: Double,
    val totalRiceKg: Double,
    val dalilReference: String,
    val guidance: String
)

enum class KafaratType(
    val displayName: String,
    val recipientCount: Int,
    val description: String,
    val dalilReference: String
) {
    SUMPAH_YAMIN(
        displayName = "Kafarat Sumpah (Al-Yamin)",
        recipientCount = 10,
        description = "Memberi makan atau pakaian layak kepada 10 orang miskin (atau berpuasa 3 hari jika tidak mampu).",
        dalilReference = "QS. Al-Ma'idah: 89"
    ),
    JIMAK_RAMADAN(
        displayName = "Kafarat Jimak Siang Ramadan",
        recipientCount = 60,
        description = "Puasa 2 bulan berturut-turut, atau jika uzur syar'i memberi makan 60 orang miskin.",
        dalilReference = "HR. al-Bukhari No. 1936 & Muslim No. 1111"
    ),
    ZIHAR(
        displayName = "Kafarat Zihar",
        recipientCount = 60,
        description = "Puasa 2 bulan berturut-turut atau memberi makan 60 orang miskin sebelum menggauli istri.",
        dalilReference = "QS. Al-Mujadilah: 3–4"
    ),
    NADZAR(
        displayName = "Kafarat Batal Nadzar",
        recipientCount = 10,
        description = "Hukum kafarat pembatalan nadzar ketaatan disamakan dengan kafarat sumpah: 10 orang miskin.",
        dalilReference = "HR. Muslim No. 1645"
    )
}

@Immutable
data class KafaratCalculation(
    val type: KafaratType,
    val costPerRecipientIdr: Double,
    val recipientCount: Int,
    val totalCostIdr: Double
)

enum class WakafBeneficiarySector(val displayName: String, val description: String) {
    MASJID_PENDIDIKAN("Masjid, Pesantren & Tahfidz", "Hasil pengelolaan menopang operasional dakwah & beasiswa santri."),
    AIR_BERSIH("Sumur Bor & Sanitasi Umat", "Akses air bersih berkelanjutan bagi wilayah kekeringan & masjid."),
    EKONOMI_DHUAFA("Modal Mikro Bebas Riba", "Dana bergulir Qardhul Hasan produktif untuk UMKM dhuafa."),
    KESEHATAN_UMAT("Klinik & Ambulans Gratis", "Layanan kesehatan gratis yang didanai imbal hasil aset wakaf.")
}

@Immutable
data class WakafProduktifPlan(
    val sector: WakafBeneficiarySector,
    val principalIdr: Double,
    val annualYieldPercent: Double,
    val durationYears: Int,
    val annualBenefitIdr: Double,
    val monthlyBenefitIdr: Double,
    val cumulativeBenefitIdr: Double
)

enum class QurbanAnimalOption(
    val displayName: String,
    val maxShares: Int,
    val defaultTotalPriceIdr: Double
) {
    KAMBING_DOMBA("Kambing / Domba (1 Orang)", 1, 3_250_000.0),
    SAPI_PATUNGAN("Sapi / Kerbau (Patungan 1/7)", 7, 24_500_000.0),
    UNTA_PATUNGAN("Unta (Patungan 1/7)", 7, 42_000_000.0)
}

@Immutable
data class QurbanShareCalculation(
    val option: QurbanAnimalOption,
    val animalPriceIdr: Double,
    val mySharesCount: Int,
    val pricePerShareIdr: Double,
    val totalPayableIdr: Double,
    val monthsUntilIdulAdha: Int,
    val monthlySavingNeededIdr: Double
)

object IbadahObligationsEngine {

    const val DEFAULT_FIDYAH_MEAL_IDR = 35_000.0
    const val DEFAULT_RICE_KG_PER_DAY = 0.75
    const val DEFAULT_KAFARAT_MEAL_IDR = 35_000.0

    fun calculateFidyah(
        missedDays: Int,
        mealCostPerDayIdr: Double = DEFAULT_FIDYAH_MEAL_IDR,
        riceKgPerDay: Double = DEFAULT_RICE_KG_PER_DAY
    ): FidyahCalculation {
        val safeDays = missedDays.coerceIn(0, 3650)
        val safeMealCost = mealCostPerDayIdr.coerceAtLeast(0.0)
        val safeRiceKg = riceKgPerDay.coerceAtLeast(0.5)
        val totalIdr = round(safeDays * safeMealCost)
        val totalRiceKg = round(safeDays * safeRiceKg * 100.0) / 100.0

        return FidyahCalculation(
            missedDays = safeDays,
            mealCostPerDayIdr = safeMealCost,
            riceKgPerDay = safeRiceKg,
            totalIdr = totalIdr,
            totalRiceKg = totalRiceKg,
            dalilReference = "QS. Al-Baqarah: 184 & Fatwa SK BAZNAS",
            guidance = "Wajib bagi lansia uzur tetap, sakit menahun tanpa harapan sembuh, atau ibu hamil/menyusui yang mengkhawatirkan bayinya (1 mud ~750g beras atau 1 porsi makan layak per hari)."
        )
    }

    fun calculateKafarat(
        type: KafaratType,
        costPerRecipientIdr: Double = DEFAULT_KAFARAT_MEAL_IDR
    ): KafaratCalculation {
        val safeUnitCost = costPerRecipientIdr.coerceAtLeast(0.0)
        val total = round(type.recipientCount * safeUnitCost)
        return KafaratCalculation(
            type = type,
            costPerRecipientIdr = safeUnitCost,
            recipientCount = type.recipientCount,
            totalCostIdr = total
        )
    }

    fun calculateWakafProduktif(
        sector: WakafBeneficiarySector,
        principalIdr: Double,
        annualYieldPercent: Double,
        durationYears: Int
    ): WakafProduktifPlan {
        val safePrincipal = principalIdr.coerceAtLeast(0.0)
        val safeYield = annualYieldPercent.coerceIn(0.0, 50.0)
        val safeYears = durationYears.coerceIn(1, 50)

        val annualBenefit = round(safePrincipal * (safeYield / 100.0))
        val monthlyBenefit = round(annualBenefit / 12.0)
        val cumulativeBenefit = round(annualBenefit * safeYears)

        return WakafProduktifPlan(
            sector = sector,
            principalIdr = safePrincipal,
            annualYieldPercent = safeYield,
            durationYears = safeYears,
            annualBenefitIdr = annualBenefit,
            monthlyBenefitIdr = monthlyBenefit,
            cumulativeBenefitIdr = cumulativeBenefit
        )
    }

    fun calculateQurbanShare(
        option: QurbanAnimalOption,
        animalPriceIdr: Double,
        mySharesCount: Int = 1,
        monthsUntilIdulAdha: Int = 1
    ): QurbanShareCalculation {
        val safeAnimalPrice = animalPriceIdr.coerceAtLeast(0.0)
        val safeShares = mySharesCount.coerceIn(1, option.maxShares)
        val safeMonths = monthsUntilIdulAdha.coerceIn(1, 12)

        val pricePerShare = round(safeAnimalPrice / option.maxShares)
        val totalPayable = round(pricePerShare * safeShares)
        val monthlySaving = round(totalPayable / safeMonths)

        return QurbanShareCalculation(
            option = option,
            animalPriceIdr = safeAnimalPrice,
            mySharesCount = safeShares,
            pricePerShareIdr = pricePerShare,
            totalPayableIdr = totalPayable,
            monthsUntilIdulAdha = safeMonths,
            monthlySavingNeededIdr = monthlySaving
        )
    }
}
