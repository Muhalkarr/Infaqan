package com.example.core.grounding

import androidx.compose.runtime.Immutable

enum class QuranRevelationType(val label: String) {
    MAKKIYAH("Makkiyah"),
    MADANIYAH("Madaniyah")
}

enum class QuranFinanceCategory(
    val displayName: String,
    val shortName: String
) {
    ZAKAT_DAN_INFAQ("Zakat, Infaq & 8 Asnaf", "Zakat & Infaq"),
    RIBA("Tahapan Pengharaman Riba", "Riba"),
    HUTANG_DAN_AKAD("Hutang, Pencatatan & Qardh Hasan", "Hutang & Qardh"),
    PERNIAGAAN_DAN_KEADILAN("Perniagaan, Akad & Timbangan", "Perniagaan"),
    ISRAF_DAN_KESEIMBANGAN("Israf, Tabdzir & Keseimbangan", "Israf & Belanja"),
    AMANAH_DAN_WARIS("Amanah, Yatim & Waris (Faraidh)", "Amanah & Waris"),
    ETIKA_SEDEKAH("Etika Sedekah & Distribusi Harta", "Etika & Distribusi")
}

/**
 * Representasi lengkap satu ayat atau rangkaian ayat Al-Qur'an terkait keuangan & muamalah,
 * terpisah dari Ensiklopedia Fatwa agar menjadi rujukan mushaf primer yang utuh.
 */
@Immutable
data class QuranFinanceVerse(
    val id: String,
    val surahNumber: Int,
    val surahName: String,
    val ayahRange: String,
    val revelationType: QuranRevelationType,
    val category: QuranFinanceCategory,
    val title: String,
    val arabicText: String,
    val transliteration: String,
    val translationId: String,
    val asbabunNuzul: String,
    val detailedExplanation: String,
    val additionalSources: List<String>,
    val financialApplication: String,
    val tags: List<String>
) {
    val citation: String get() = "QS. $surahName ($surahNumber): $ayahRange"
}

object QuranFinanceVersesDatabase {
    val allVerses: List<QuranFinanceVerse> by lazy {
        buildList {
            addAll(quranZakatAndInfaqVerses)
            addAll(quranRibaAndDebtVerses)
            addAll(quranTradeAndBalanceVerses)
            addAll(quranAmanahAndEthicsVerses)
        }
    }

    val totalSurahCount: Int by lazy {
        allVerses.map { it.surahNumber }.toSet().size
    }

    val makkiyahCount: Int by lazy {
        allVerses.count { it.revelationType == QuranRevelationType.MAKKIYAH }
    }

    val madaniyahCount: Int by lazy {
        allVerses.count { it.revelationType == QuranRevelationType.MADANIYAH }
    }
}
