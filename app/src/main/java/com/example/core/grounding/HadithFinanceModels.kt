package com.example.core.grounding

import androidx.compose.runtime.Immutable

enum class HadithAuthenticityGrade(val label: String, val badgeShort: String) {
    MUTTAFAQ_ALAIH("Muttafaq 'Alaih (Bukhari & Muslim)", "Muttafaq 'Alaih"),
    SHAHIH_BUKHARI("Shahih al-Bukhari", "Shahih Bukhari"),
    SHAHIH_MUSLIM("Shahih Muslim", "Shahih Muslim"),
    SHAHIH("Shahih (Sunan / Ahmad)", "Shahih"),
    HASAN_SHAHIH("Hasan Shahih", "Hasan Shahih")
}

enum class HadithFinanceCategory(
    val displayName: String,
    val shortName: String
) {
    ZAKAT_DAN_NISAB("Zakat, Nisab & Komoditas", "Zakat & Nisab"),
    SEDEKAH_DAN_INFAQ("Sedekah, Infaq & Subuh", "Sedekah & Infaq"),
    RIBA_DAN_HUTANG("Riba, Qardh & Pelunasan Hutang", "Riba & Hutang"),
    JUAL_BELI_DAN_AKAD("Jual Beli, Gharar & Penimbunan", "Jual Beli & Akad"),
    NAFKAH_DAN_ISRAF("Nafkah, Qana'ah & Anti-Israf", "Nafkah & Israf"),
    AMANAH_DAN_WARIS("Amanah, Upah, Wasiat & Waris", "Amanah & Waris")
}

/**
 * Representasi lengkap satu Hadits Nabawi terkait keuangan & muamalah,
 * terpisah dari Ensiklopedia Fatwa dan Tab Al-Qur'an, dilengkapi rantai sanad,
 * matan Arab lengkap, transliterasi, terjemahan, Asbabul Wurud, serta syarah fiqih.
 */
@Immutable
data class HadithFinanceEntry(
    val id: String,
    val title: String,
    val collection: String,
    val bookAndNumber: String,
    val grade: HadithAuthenticityGrade,
    val category: HadithFinanceCategory,
    val companionNarrator: String,
    val sanadChain: String,
    val arabicText: String,
    val transliteration: String,
    val translationId: String,
    val asbabulWurud: String,
    val detailedExplanation: String,
    val additionalSources: List<String>,
    val financialApplication: String,
    val tags: List<String>
) {
    val citation: String get() = "$collection ($bookAndNumber)"
}

object HadithFinanceDatabase {
    val allHadiths: List<HadithFinanceEntry> by lazy {
        buildList {
            addAll(hadithZakatAndInfaqEntries)
            addAll(hadithRibaAndTradeEntries)
            addAll(hadithAmanahAndEthicsEntries)
        }
    }

    val totalCollectionsCount: Int by lazy {
        allHadiths.map { it.collection }.toSet().size
    }

    val muttafaqAlaihCount: Int by lazy {
        allHadiths.count { it.grade == HadithAuthenticityGrade.MUTTAFAQ_ALAIH }
    }

    val shahihBukhariOrMuslimCount: Int by lazy {
        allHadiths.count {
            it.grade == HadithAuthenticityGrade.MUTTAFAQ_ALAIH ||
                it.grade == HadithAuthenticityGrade.SHAHIH_BUKHARI ||
                it.grade == HadithAuthenticityGrade.SHAHIH_MUSLIM
        }
    }
}
