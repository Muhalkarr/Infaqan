package com.example.core.report

import androidx.compose.runtime.Immutable
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

/**
 * Preset gaya bahasa & redaksi dokumen PDF agar pengguna tidak terpaku pada
 * gaya redaksi tema UI aplikasi (misalnya tema Taktis/Sci-Fi) saat mengekspor
 * laporan keuangan formal atau sederhana.
 */
enum class PdfEditorialStyle(
    val title: String,
    val description: String,
    val badge: String
) {
    SIMPLE_FORMAL(
        title = "Keuangan Sederhana & Resmi",
        description = "Bahasa lugas, netral, dan mudah dibaca untuk catatan pribadi atau keluarga tanpa istilah taktis.",
        badge = "Sederhana"
    ),
    SYARIAH_RESMI(
        title = "Akuntansi Syariah Resmi",
        description = "Menggunakan istilah resmi muamalah syariah (Kasab, Tathhir, ZISWAF, Qardhul Hasan, 8 Asnaf).",
        badge = "Syariah"
    ),
    KORPORAT_USAHA(
        title = "Laporan Bisnis & Usaha",
        description = "Redaksi profesional untuk pembukuan UMKM, toko, atau laporan kas usaha.",
        badge = "Bisnis"
    ),
    IKUTI_TEMA(
        title = "Ikuti Gaya Tema Aplikasi",
        description = "Mengikuti gaya bahasa tema aktif (termasuk gaya Taktis jika tema Taktis sedang dipilih).",
        badge = "Tema"
    )
}

/**
 * Preset periode bawaan (default) yang otomatis diterapkan setiap kali pengguna
 * membuka menu Ekspor Laporan atau mengekspor PDF cepat.
 */
enum class PdfDefaultDatePreset(
    val label: String,
    val shortLabel: String
) {
    ALL_TIME("Semua Waktu", "Semua Waktu"),
    THIS_MONTH_MASEHI("Bulan Ini (Masehi)", "Bulan Ini"),
    LAST_30_DAYS("30 Hari Terakhir", "30 Hari"),
    THIS_YEAR_MASEHI("Tahun Ini (Masehi)", "Tahun Ini"),
    THIS_MONTH_HIJRI("Bulan Ini (Hijriah)", "Bulan Hijriah"),
    THIS_YEAR_HIJRI("Tahun Ini (Hijriah)", "Tahun Hijriah");

    fun toPdfDateRange(
        hijriOffset: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): PdfDateRange {
        return when (this) {
            ALL_TIME -> PdfDateRange.allTime(PdfCalendarMode.MASEHI)
            THIS_MONTH_MASEHI -> PdfDateRange.forCurrentGregorianMonth(hijriOffset, nowMillis)
            LAST_30_DAYS -> PdfDateRange.forLast30Days(hijriOffset, nowMillis)
            THIS_YEAR_MASEHI -> PdfDateRange.forCurrentGregorianYear(hijriOffset, nowMillis)
            THIS_MONTH_HIJRI -> PdfDateRange.forCurrentHijriMonth(hijriOffset, nowMillis)
            THIS_YEAR_HIJRI -> {
                val h = com.example.core.calendar.HijriCalendarEngine.fromGregorian(
                    date = java.util.Date(nowMillis),
                    maghribHour = 24,
                    manualOffsetDays = hijriOffset
                )
                PdfDateRange.forHijriYear(h.year, hijriOffset)
            }
        }
    }
}

/**
 * Daftar bagian konten yang dapat dinamai ulang atau dipilih/disembunyikan
 * oleh pengguna sebagai default isi laporan PDF.
 */
enum class PdfSectionKey(
    val labelInEditor: String,
    val defaultSimpleTitle: String,
    val defaultSyariahTitle: String,
    val defaultBusinessTitle: String,
    val defaultTacticalTitle: String
) {
    WALLETS(
        labelInEditor = "Daftar Kantong Kas & Rekening",
        defaultSimpleTitle = "Saldo Dompet & Rekening Bank",
        defaultSyariahTitle = "Neraca Saldo Kantong Kas, Rekening & Mutasi Internal",
        defaultBusinessTitle = "Posisi Saldo Kas & Rekening Usaha",
        defaultTacticalTitle = "Matriks Saldo Kantong Kas & Mutasi Internal"
    ),
    CASHFLOW_KASAB(
        labelInEditor = "Rincian Pemasukan & Pengeluaran",
        defaultSimpleTitle = "Rincian Pemasukan, Pengeluaran & Tabungan Bersih",
        defaultSyariahTitle = "Rincian Arus Dana: Pemasukan Kasab vs Non-Kasab & Belanja Kategori",
        defaultBusinessTitle = "Laporan Arus Kas Masuk, Beban Operasional & Selisih Bersih",
        defaultTacticalTitle = "Aliran Dana Kasab, Non-Kasab & Konsumsi Kategori"
    ),
    BUDGETS(
        labelInEditor = "Realisasi Anggaran Bulanan",
        defaultSimpleTitle = "Realisasi Batas Anggaran Bulanan",
        defaultSyariahTitle = "Realisasi & Kepatuhan Batas Anggaran Bulanan",
        defaultBusinessTitle = "Realisasi & Pengendalian Anggaran Operasional",
        defaultTacticalTitle = "Kepatuhan Batas Anggaran Siklus Bulanan"
    ),
    SLI_ANALYSIS(
        labelInEditor = "Analisa Infaq & Kedermawanan (SLI)",
        defaultSimpleTitle = "Ringkasan Rasio Infaq terhadap Pendapatan & Belanja",
        defaultSyariahTitle = "Analisa Spiritual Liquidity Index (SLI) & Audit Kewajiban Infaq",
        defaultBusinessTitle = "Evaluasi Rasio Dana Sosial / CSR & Infaq Usaha",
        defaultTacticalTitle = "Audit Spiritual Liquidity Index (SLI) & Kewajiban Infaq"
    ),
    ZAKAT_MAAL_FITRAH(
        labelInEditor = "Zakat Maal, Fitrah & Dana Syubhat",
        defaultSimpleTitle = "Ringkasan Zakat Maal, Zakat Fitrah & Pembersihan Dana",
        defaultSyariahTitle = "Rekapitulasi Zakat Maal & Haul, Zakat Fitrah serta Dana Syubhat",
        defaultBusinessTitle = "Rekapitulasi Kewajiban Zakat Aset & Fitrah",
        defaultTacticalTitle = "Rekapitulasi Zakat Maal, Fitrah & Karantina Syubhat"
    ),
    ZAKAT_PROFESI_PERNIAGAAN(
        labelInEditor = "Zakat Profesi & Zakat Usaha",
        defaultSimpleTitle = "Perhitungan Zakat Penghasilan & Zakat Usaha",
        defaultSyariahTitle = "Kalkulasi Zakat Profesi (Penghasilan) & Zakat Perniagaan (Usaha)",
        defaultBusinessTitle = "Perhitungan Zakat Penghasilan & Zakat Perniagaan",
        defaultTacticalTitle = "Hisab Zakat Profesi & Zakat Perniagaan"
    ),
    SEDEKAH_SUBUH(
        labelInEditor = "Catatan Sedekah Subuh Harian",
        defaultSimpleTitle = "Catatan Konsistensi Sedekah Subuh Harian",
        defaultSyariahTitle = "Aktivitas & Streak Sedekah Subuh Harian",
        defaultBusinessTitle = "Catatan Sedekah Pagi / Subuh Harian",
        defaultTacticalTitle = "Log Aktivitas & Streak Sedekah Subuh Harian"
    ),
    REZEKI_NON_TUNAI(
        labelInEditor = "Catatan Rezeki Non-Tunai / Hadiah",
        defaultSimpleTitle = "Catatan Pemberian & Rezeki Non-Tunai",
        defaultSyariahTitle = "Catatan Rezeki Non-Tunai / Hadiah & Syukur Infaq",
        defaultBusinessTitle = "Catatan Aset / Pemberian Non-Tunai",
        defaultTacticalTitle = "Log Rezeki Non-Tunai & Alokasi Syukur"
    ),
    ASNAF_DISTRIBUTION(
        labelInEditor = "Riwayat Penyaluran Infaq & Zakat",
        defaultSimpleTitle = "Daftar Penyaluran Infaq & Zakat kepada Penerima",
        defaultSyariahTitle = "Riwayat Penyaluran Infaq & Tathhir ke 8 Asnaf",
        defaultBusinessTitle = "Riwayat Penyaluran Dana Zakat & Sosial",
        defaultTacticalTitle = "Riwayat Distribusi Infaq & Tathhir ke 8 Asnaf"
    ),
    IBADAH_GOALS(
        labelInEditor = "Target Tabungan & Rencana Ibadah",
        defaultSimpleTitle = "Daftar Target Tabungan & Rencana Ibadah",
        defaultSyariahTitle = "Program Target Tabungan Ibadah",
        defaultBusinessTitle = "Cadangan Dana & Target Rencana Ibadah",
        defaultTacticalTitle = "Target Tabungan Ibadah & Progres Capaian"
    ),
    QARDH_HASAN(
        labelInEditor = "Catatan Hutang & Piutang",
        defaultSimpleTitle = "Daftar Catatan Hutang & Piutang",
        defaultSyariahTitle = "Rekapitulasi Buku Piutang & Hutang Syariah (Qardhul Hasan)",
        defaultBusinessTitle = "Daftar Piutang & Kewajiban Hutang Usaha",
        defaultTacticalTitle = "Rekapitulasi Buku Piutang & Hutang (Qardhul Hasan)"
    ),
    RULES_RECURRING_AUDIT(
        labelInEditor = "Aturan Otomatis, Jadwal & Audit",
        defaultSimpleTitle = "Aturan Infaq Otomatis, Jadwal Berulang & Ringkasan Audit",
        defaultSyariahTitle = "Aturan Pemotongan Infaq Otomatis & Jadwal Transaksi Berulang",
        defaultBusinessTitle = "Otomasi Transaksi Berulang & Ringkasan Audit Pembukuan",
        defaultTacticalTitle = "Aturan Infaq Otomatis, Jadwal & Ringkasan Audit"
    ),
    JOURNAL_LEDGER(
        labelInEditor = "Daftar Transaksi / Buku Besar",
        defaultSimpleTitle = "Daftar Riwayat Transaksi Lengkap (Debit & Kredit)",
        defaultSyariahTitle = "Buku Besar Jurnal Berpasangan Lengkap (Rincian Akun Debit/Kredit)",
        defaultBusinessTitle = "Buku Besar Jurnal Akuntansi (Debit & Kredit)",
        defaultTacticalTitle = "Buku Besar Jurnal Berpasangan Lengkap"
    );

    fun defaultTitleFor(style: PdfEditorialStyle, isAppTactical: Boolean): String {
        return when (style) {
            PdfEditorialStyle.SIMPLE_FORMAL -> defaultSimpleTitle
            PdfEditorialStyle.SYARIAH_RESMI -> defaultSyariahTitle
            PdfEditorialStyle.KORPORAT_USAHA -> defaultBusinessTitle
            PdfEditorialStyle.IKUTI_TEMA -> if (isAppTactical) defaultTacticalTitle else defaultSyariahTitle
        }
    }
}

/**
 * Preset cepat default isi laporan PDF agar pengguna cukup memilih 1 kali sesuai
 * kebutuhan dokumennya (lengkap, ringkas kas, ZISWAF, atau audit buku besar).
 */
enum class PdfContentPreset(
    val title: String,
    val shortLabel: String,
    val description: String,
    val includedSections: Set<PdfSectionKey>,
    val includeExecutiveKpis: Boolean = true,
    val includeJournalDebitCreditDetail: Boolean = true
) {
    LENGKAP(
        title = "Lengkap Semua (13 Bagian)",
        shortLabel = "Lengkap",
        description = "Sertakan seluruh 13 bagian laporan, 4 kartu KPI, dan detail akun Debit/Kredit.",
        includedSections = PdfSectionKey.entries.toSet(),
        includeExecutiveKpis = true,
        includeJournalDebitCreditDetail = true
    ),
    RINGKAS_KAS(
        title = "Ringkas Kas & Anggaran",
        shortLabel = "Ringkas Kas",
        description = "Fokus pada saldo dompet, pemasukan/pengeluaran, anggaran, hutang-piutang & ringkasan transaksi.",
        includedSections = setOf(
            PdfSectionKey.WALLETS,
            PdfSectionKey.CASHFLOW_KASAB,
            PdfSectionKey.BUDGETS,
            PdfSectionKey.QARDH_HASAN,
            PdfSectionKey.JOURNAL_LEDGER
        ),
        includeExecutiveKpis = true,
        includeJournalDebitCreditDetail = false
    ),
    FOKUS_ZISWAF(
        title = "Fokus Zakat, Infaq & Ibadah",
        shortLabel = "ZISWAF",
        description = "Saldo kas, analisa SLI, 4 jenis zakat, Sedekah Subuh, Rezeki Non-Tunai, 8 Asnaf & target ibadah.",
        includedSections = setOf(
            PdfSectionKey.WALLETS,
            PdfSectionKey.SLI_ANALYSIS,
            PdfSectionKey.ZAKAT_MAAL_FITRAH,
            PdfSectionKey.ZAKAT_PROFESI_PERNIAGAAN,
            PdfSectionKey.SEDEKAH_SUBUH,
            PdfSectionKey.REZEKI_NON_TUNAI,
            PdfSectionKey.ASNAF_DISTRIBUTION,
            PdfSectionKey.IBADAH_GOALS
        ),
        includeExecutiveKpis = true,
        includeJournalDebitCreditDetail = true
    ),
    AUDIT_LEDGER(
        title = "Audit & Buku Besar",
        shortLabel = "Audit",
        description = "Saldo kas, arus kas, analisa SLI, aturan otomatis, skor audit & buku besar Debit/Kredit.",
        includedSections = setOf(
            PdfSectionKey.WALLETS,
            PdfSectionKey.CASHFLOW_KASAB,
            PdfSectionKey.SLI_ANALYSIS,
            PdfSectionKey.RULES_RECURRING_AUDIT,
            PdfSectionKey.JOURNAL_LEDGER
        ),
        includeExecutiveKpis = true,
        includeJournalDebitCreditDetail = true
    )
}

@Immutable
data class PdfSectionCustomization(
    val included: Boolean = true,
    val customTitle: String = ""
)

/**
 * Konfigurasi lengkap default isi, opsi detail, redaksi & penamaan konten PDF.
 * Disimpan permanen di DataStore & ikut dicadangkan di BackupEngine.
 */
@Immutable
data class PdfEditorialConfig(
    val stylePreset: PdfEditorialStyle = PdfEditorialStyle.SIMPLE_FORMAL,
    val documentTitleOverride: String = "",
    val headerBrandTitle: String = "",
    val headerSubtitle: String = "",
    val ownerLabel: String = "",
    val ownerNameOverride: String = "",
    val customFileNamePrefix: String = "",
    val footerText: String = "",
    val closingNote: String = "",
    val includeHijriDate: Boolean = true,
    val includeExecutiveKpis: Boolean = true,
    // Opsi default isi & detail PDF
    val defaultDateRangePreset: PdfDefaultDatePreset = PdfDefaultDatePreset.ALL_TIME,
    val maxJournalEntries: Int = 0, // 0 = semua entri dalam periode
    val includeJournalDebitCreditDetail: Boolean = true,
    val includeZeroBalanceWallets: Boolean = true,
    val includeQuranHadithQuotes: Boolean = true,
    val includeHijriVaultBreakdown: Boolean = true,
    val includeCommodityAuditHistory: Boolean = true,
    val includeReconciliationSummary: Boolean = true,
    val includeIbadahObligationsSummary: Boolean = true,
    val includeMultiCurrencySummary: Boolean = true,
    // Kustomisasi istilah arus kas & KPI
    val kasabLabel: String = "",
    val nonKasabLabel: String = "",
    val expenseLabel: String = "",
    val netSavingsLabel: String = "",
    val kpiNetWorthLabel: String = "",
    val kpiCashBalanceLabel: String = "",
    val kpiIncomeLabel: String = "",
    val kpiSecondaryLabel: String = "",
    // Kustomisasi per bagian konten (aktifkan/sembunyikan & ubah judul bebas)
    val sectionCustomizations: Map<PdfSectionKey, PdfSectionCustomization> = emptyMap()
) {
    fun isTacticalTextEnabled(isAppTactical: Boolean): Boolean =
        stylePreset == PdfEditorialStyle.IKUTI_TEMA && isAppTactical

    fun resolveDocumentTitle(defaultDocTitle: String): String =
        documentTitleOverride.trim().ifBlank { defaultDocTitle }

    fun resolveHeaderBrand(isAppTactical: Boolean, defaultSimpleBrand: String = "LAPORAN KEUANGAN PRIBADI"): String {
        val custom = headerBrandTitle.trim()
        if (custom.isNotEmpty()) return custom
        return when (stylePreset) {
            PdfEditorialStyle.SIMPLE_FORMAL -> defaultSimpleBrand
            PdfEditorialStyle.SYARIAH_RESMI -> "AMANAH LEDGER SYARIAH"
            PdfEditorialStyle.KORPORAT_USAHA -> "LAPORAN KEUANGAN USAHA"
            PdfEditorialStyle.IKUTI_TEMA -> if (isAppTactical) "DOSIR KEUANGAN TAKTIS AMANAH" else "AMANAH LEDGER SYARIAH"
        }
    }

    fun resolveHeaderSubtitle(isAppTactical: Boolean, defaultFallback: String): String {
        val custom = headerSubtitle.trim()
        if (custom.isNotEmpty()) return custom
        return when (stylePreset) {
            PdfEditorialStyle.SIMPLE_FORMAL -> defaultFallback
            PdfEditorialStyle.SYARIAH_RESMI -> defaultFallback
            PdfEditorialStyle.KORPORAT_USAHA -> "Ringkasan Kas, Arus Dana, Piutang/Kewajiban & Buku Besar"
            PdfEditorialStyle.IKUTI_TEMA -> if (isAppTactical) "AUDIT TRAIL DOUBLE-ENTRY & KEPATUHAN SYARIAH" else defaultFallback
        }
    }

    fun resolveOwnerLabel(isAppTactical: Boolean): String {
        val custom = ownerLabel.trim()
        if (custom.isNotEmpty()) return custom
        return when (stylePreset) {
            PdfEditorialStyle.SIMPLE_FORMAL -> "Pemilik:"
            PdfEditorialStyle.SYARIAH_RESMI -> "Pemilik Kas:"
            PdfEditorialStyle.KORPORAT_USAHA -> "Entitas Usaha:"
            PdfEditorialStyle.IKUTI_TEMA -> if (isAppTactical) "OPERATOR:" else "Pemilik:"
        }
    }

    fun resolveOwnerName(stateUserName: String): String =
        ownerNameOverride.trim().ifBlank { stateUserName }

    fun resolveOwnerLine(
        stateUserName: String,
        isAppTactical: Boolean,
        hijriDateText: String,
        extraSuffix: String = ""
    ): String {
        val prefix = resolveOwnerLabel(isAppTactical)
        val ownerName = resolveOwnerName(stateUserName)
        return buildString {
            append("$prefix $ownerName")
            if (includeHijriDate && hijriDateText.isNotBlank()) {
                append(" • $hijriDateText")
            }
            if (extraSuffix.isNotBlank()) {
                append(" • $extraSuffix")
            }
        }
    }

    fun resolveFooterText(isAppTactical: Boolean): String {
        val custom = footerText.trim()
        if (custom.isNotEmpty()) return custom
        return when (stylePreset) {
            PdfEditorialStyle.SIMPLE_FORMAL -> "Laporan Keuangan Pribadi • Dihasilkan oleh Amanah Ledger"
            PdfEditorialStyle.SYARIAH_RESMI -> "Laporan Resmi Amanah Ledger Syariah • Prinsip Keseimbangan Debit-Kredit & Transparansi"
            PdfEditorialStyle.KORPORAT_USAHA -> "Laporan Pembukuan Keuangan Resmi • Disusun Otomatis oleh Sistem Buku Kas"
            PdfEditorialStyle.IKUTI_TEMA -> if (isAppTactical) {
                "PROTOKOL AMANAH KEUANGAN SYARIAH • INTEGRITAS TERVERIFIKASI • SHA-256 SECURE"
            } else {
                "Laporan Resmi Amanah Ledger Syariah • Prinsip Bebas Riba, Keseimbangan Debit-Kredit & Transparansi"
            }
        }
    }

    fun resolveContinuationHeader(docTitle: String, isAppTactical: Boolean): String {
        val effectiveTitle = resolveDocumentTitle(docTitle)
        val brand = resolveHeaderBrand(isAppTactical)
        return if (isTacticalTextEnabled(isAppTactical)) {
            "$brand • $effectiveTitle [SEC//LOG]"
        } else {
            "$brand • $effectiveTitle (Lanjutan)"
        }
    }

    fun isSectionIncluded(key: PdfSectionKey): Boolean =
        sectionCustomizations[key]?.included ?: true

    fun resolveSectionTitle(key: PdfSectionKey, isAppTactical: Boolean, numberPrefix: String = ""): String {
        val custom = sectionCustomizations[key]?.customTitle?.trim().orEmpty()
        val rawTitle = custom.ifBlank { key.defaultTitleFor(stylePreset, isAppTactical) }
        return if (numberPrefix.isNotBlank()) "$numberPrefix $rawTitle" else rawTitle
    }

    fun withSectionIncluded(key: PdfSectionKey, included: Boolean): PdfEditorialConfig {
        val current = sectionCustomizations[key] ?: PdfSectionCustomization()
        val updated = sectionCustomizations.toMutableMap()
        if (included && current.customTitle.isBlank()) {
            updated.remove(key)
        } else {
            updated[key] = current.copy(included = included)
        }
        return copy(sectionCustomizations = updated)
    }

    fun withAllSectionsIncluded(included: Boolean): PdfEditorialConfig {
        val updated = mutableMapOf<PdfSectionKey, PdfSectionCustomization>()
        for (key in PdfSectionKey.entries) {
            val existingTitle = sectionCustomizations[key]?.customTitle.orEmpty()
            if (!included || existingTitle.isNotBlank()) {
                updated[key] = PdfSectionCustomization(included = included, customTitle = existingTitle)
            }
        }
        return copy(sectionCustomizations = updated)
    }

    fun withContentPreset(preset: PdfContentPreset): PdfEditorialConfig {
        val updated = mutableMapOf<PdfSectionKey, PdfSectionCustomization>()
        for (key in PdfSectionKey.entries) {
            val shouldInclude = key in preset.includedSections
            val existingTitle = sectionCustomizations[key]?.customTitle.orEmpty()
            if (!shouldInclude || existingTitle.isNotBlank()) {
                updated[key] = PdfSectionCustomization(included = shouldInclude, customTitle = existingTitle)
            }
        }
        return copy(
            includeExecutiveKpis = preset.includeExecutiveKpis,
            includeJournalDebitCreditDetail = preset.includeJournalDebitCreditDetail,
            sectionCustomizations = updated
        )
    }

    fun detectContentPreset(): PdfContentPreset? {
        val enabledSet = PdfSectionKey.entries.filter { isSectionIncluded(it) }.toSet()
        return PdfContentPreset.entries.firstOrNull { preset ->
            enabledSet == preset.includedSections &&
                includeExecutiveKpis == preset.includeExecutiveKpis &&
                includeJournalDebitCreditDetail == preset.includeJournalDebitCreditDetail
        }
    }

    fun resolveKasabLabel(): String = kasabLabel.trim().ifBlank {
        when (stylePreset) {
            PdfEditorialStyle.SIMPLE_FORMAL -> "Pemasukan Utama (Kasab)"
            PdfEditorialStyle.KORPORAT_USAHA -> "Pendapatan Usaha"
            else -> "Pemasukan Kasab (Aktif)"
        }
    }

    fun resolveNonKasabLabel(): String = nonKasabLabel.trim().ifBlank {
        when (stylePreset) {
            PdfEditorialStyle.SIMPLE_FORMAL -> "Pemasukan Lainnya"
            PdfEditorialStyle.KORPORAT_USAHA -> "Pendapatan Lain-Lain"
            else -> "Pemasukan Non-Kasab"
        }
    }

    fun resolveExpenseLabel(): String = expenseLabel.trim().ifBlank {
        when (stylePreset) {
            PdfEditorialStyle.SIMPLE_FORMAL -> "Pengeluaran"
            PdfEditorialStyle.KORPORAT_USAHA -> "Beban & Pengeluaran"
            else -> "Konsumsi Beban"
        }
    }

    fun resolveNetSavingsLabel(): String = netSavingsLabel.trim().ifBlank {
        when (stylePreset) {
            PdfEditorialStyle.SIMPLE_FORMAL -> "Selisih / Tabungan Bersih"
            PdfEditorialStyle.KORPORAT_USAHA -> "Surplus / Laba Bersih"
            else -> "Tabungan Bersih"
        }
    }

    fun resolveKpiLabels(): List<String> {
        val defaults = when (stylePreset) {
            PdfEditorialStyle.SIMPLE_FORMAL -> listOf("KEKAYAAN BERSIH", "TOTAL SALDO KAS", "TOTAL PEMASUKAN", "RASIO INFAQ / AUDIT")
            PdfEditorialStyle.KORPORAT_USAHA -> listOf("EKUITAS BERSIH", "SALDO KAS & BANK", "TOTAL PENDAPATAN", "AUDIT / RASIO SOSIAL")
            else -> listOf("KEKAYAAN BERSIH", "TOTAL SALDO KAS", "TOTAL PEMASUKAN", "SKOR SYARIAH / SLI")
        }
        return listOf(
            kpiNetWorthLabel.trim().ifBlank { defaults[0] },
            kpiCashBalanceLabel.trim().ifBlank { defaults[1] },
            kpiIncomeLabel.trim().ifBlank { defaults[2] },
            kpiSecondaryLabel.trim().ifBlank { defaults[3] }
        )
    }

    fun resolveFilePrefix(defaultBaseName: String): String {
        val raw = customFileNamePrefix.trim()
        if (raw.isEmpty()) return defaultBaseName
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\- ]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
        return cleaned.ifBlank { defaultBaseName }
    }

    fun activeSectionCount(): Int = PdfSectionKey.entries.count { isSectionIncluded(it) }

    fun buildDefaultSummaryText(): String {
        val journalPart = if (maxJournalEntries > 0) "Maks $maxJournalEntries Jurnal" else "Semua Jurnal"
        val presetName = detectContentPreset()?.shortLabel ?: "Kustom"
        return "$presetName (${activeSectionCount()}/${PdfSectionKey.entries.size} Bagian) • ${defaultDateRangePreset.shortLabel} • $journalPart"
    }

    fun toJson(): String {
        val secMap = linkedMapOf<String, Map<String, Any>>()
        for ((key, custom) in sectionCustomizations) {
            secMap[key.name] = mapOf(
                "included" to custom.included,
                "customTitle" to custom.customTitle
            )
        }
        val payload = linkedMapOf<String, Any>(
            "stylePreset" to stylePreset.name,
            "documentTitleOverride" to documentTitleOverride,
            "headerBrandTitle" to headerBrandTitle,
            "headerSubtitle" to headerSubtitle,
            "ownerLabel" to ownerLabel,
            "ownerNameOverride" to ownerNameOverride,
            "customFileNamePrefix" to customFileNamePrefix,
            "footerText" to footerText,
            "closingNote" to closingNote,
            "includeHijriDate" to includeHijriDate,
            "includeExecutiveKpis" to includeExecutiveKpis,
            "defaultDateRangePreset" to defaultDateRangePreset.name,
            "maxJournalEntries" to maxJournalEntries,
            "includeJournalDebitCreditDetail" to includeJournalDebitCreditDetail,
            "includeZeroBalanceWallets" to includeZeroBalanceWallets,
            "includeQuranHadithQuotes" to includeQuranHadithQuotes,
            "includeHijriVaultBreakdown" to includeHijriVaultBreakdown,
            "includeCommodityAuditHistory" to includeCommodityAuditHistory,
            "includeReconciliationSummary" to includeReconciliationSummary,
            "includeIbadahObligationsSummary" to includeIbadahObligationsSummary,
            "includeMultiCurrencySummary" to includeMultiCurrencySummary,
            "kasabLabel" to kasabLabel,
            "nonKasabLabel" to nonKasabLabel,
            "expenseLabel" to expenseLabel,
            "netSavingsLabel" to netSavingsLabel,
            "kpiNetWorthLabel" to kpiNetWorthLabel,
            "kpiCashBalanceLabel" to kpiCashBalanceLabel,
            "kpiIncomeLabel" to kpiIncomeLabel,
            "kpiSecondaryLabel" to kpiSecondaryLabel,
            "sectionCustomizations" to secMap
        )
        return mapAdapter.toJson(payload)
    }

    companion object {
        private val moshi by lazy { Moshi.Builder().build() }
        private val mapAdapter by lazy {
            val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
            moshi.adapter<Map<String, Any?>>(type)
        }

        fun fromJson(jsonStr: String?): PdfEditorialConfig {
            if (jsonStr.isNullOrBlank()) return PdfEditorialConfig()
            return try {
                val map = mapAdapter.fromJson(jsonStr) ?: return PdfEditorialConfig()
                val styleName = (map["stylePreset"] as? String) ?: PdfEditorialStyle.SIMPLE_FORMAL.name
                val style = try {
                    PdfEditorialStyle.valueOf(styleName)
                } catch (_: Exception) {
                    PdfEditorialStyle.SIMPLE_FORMAL
                }
                val datePresetName = (map["defaultDateRangePreset"] as? String) ?: PdfDefaultDatePreset.ALL_TIME.name
                val datePreset = try {
                    PdfDefaultDatePreset.valueOf(datePresetName)
                } catch (_: Exception) {
                    PdfDefaultDatePreset.ALL_TIME
                }
                val maxEntries = ((map["maxJournalEntries"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)

                val secMap = mutableMapOf<PdfSectionKey, PdfSectionCustomization>()
                val rawSecMap = map["sectionCustomizations"] as? Map<*, *>
                if (rawSecMap != null) {
                    for (key in PdfSectionKey.entries) {
                        val item = rawSecMap[key.name] as? Map<*, *>
                        if (item != null) {
                            secMap[key] = PdfSectionCustomization(
                                included = (item["included"] as? Boolean) ?: true,
                                customTitle = (item["customTitle"] as? String).orEmpty()
                            )
                        }
                    }
                }
                PdfEditorialConfig(
                    stylePreset = style,
                    documentTitleOverride = (map["documentTitleOverride"] as? String).orEmpty(),
                    headerBrandTitle = (map["headerBrandTitle"] as? String).orEmpty(),
                    headerSubtitle = (map["headerSubtitle"] as? String).orEmpty(),
                    ownerLabel = (map["ownerLabel"] as? String).orEmpty(),
                    ownerNameOverride = (map["ownerNameOverride"] as? String).orEmpty(),
                    customFileNamePrefix = (map["customFileNamePrefix"] as? String).orEmpty(),
                    footerText = (map["footerText"] as? String).orEmpty(),
                    closingNote = (map["closingNote"] as? String).orEmpty(),
                    includeHijriDate = (map["includeHijriDate"] as? Boolean) ?: true,
                    includeExecutiveKpis = (map["includeExecutiveKpis"] as? Boolean) ?: true,
                    defaultDateRangePreset = datePreset,
                    maxJournalEntries = maxEntries,
                    includeJournalDebitCreditDetail = (map["includeJournalDebitCreditDetail"] as? Boolean) ?: true,
                    includeZeroBalanceWallets = (map["includeZeroBalanceWallets"] as? Boolean) ?: true,
                    includeQuranHadithQuotes = (map["includeQuranHadithQuotes"] as? Boolean) ?: true,
                    includeHijriVaultBreakdown = (map["includeHijriVaultBreakdown"] as? Boolean) ?: true,
                    includeCommodityAuditHistory = (map["includeCommodityAuditHistory"] as? Boolean) ?: true,
                    includeReconciliationSummary = (map["includeReconciliationSummary"] as? Boolean) ?: true,
                    includeIbadahObligationsSummary = (map["includeIbadahObligationsSummary"] as? Boolean) ?: true,
                    includeMultiCurrencySummary = (map["includeMultiCurrencySummary"] as? Boolean) ?: true,
                    kasabLabel = (map["kasabLabel"] as? String).orEmpty(),
                    nonKasabLabel = (map["nonKasabLabel"] as? String).orEmpty(),
                    expenseLabel = (map["expenseLabel"] as? String).orEmpty(),
                    netSavingsLabel = (map["netSavingsLabel"] as? String).orEmpty(),
                    kpiNetWorthLabel = (map["kpiNetWorthLabel"] as? String).orEmpty(),
                    kpiCashBalanceLabel = (map["kpiCashBalanceLabel"] as? String).orEmpty(),
                    kpiIncomeLabel = (map["kpiIncomeLabel"] as? String).orEmpty(),
                    kpiSecondaryLabel = (map["kpiSecondaryLabel"] as? String).orEmpty(),
                    sectionCustomizations = secMap
                )
            } catch (_: Exception) {
                PdfEditorialConfig()
            }
        }

        /**
         * Menerapkan preset gaya bahasa redaksi tanpa menghapus pilihan isi bagian
         * default, batas jurnal, periode default, maupun catatan penutup pengguna.
         */
        fun forPreset(style: PdfEditorialStyle, keepOwnerAndClosingNoteFrom: PdfEditorialConfig? = null): PdfEditorialConfig {
            val prev = keepOwnerAndClosingNoteFrom
            return PdfEditorialConfig(
                stylePreset = style,
                ownerNameOverride = prev?.ownerNameOverride.orEmpty(),
                closingNote = prev?.closingNote.orEmpty(),
                includeHijriDate = prev?.includeHijriDate ?: (style != PdfEditorialStyle.KORPORAT_USAHA),
                includeExecutiveKpis = prev?.includeExecutiveKpis ?: true,
                defaultDateRangePreset = prev?.defaultDateRangePreset ?: PdfDefaultDatePreset.ALL_TIME,
                maxJournalEntries = prev?.maxJournalEntries ?: 0,
                includeJournalDebitCreditDetail = prev?.includeJournalDebitCreditDetail ?: true,
                includeZeroBalanceWallets = prev?.includeZeroBalanceWallets ?: true,
                includeQuranHadithQuotes = prev?.includeQuranHadithQuotes ?: true,
                includeHijriVaultBreakdown = prev?.includeHijriVaultBreakdown ?: true,
                includeCommodityAuditHistory = prev?.includeCommodityAuditHistory ?: true,
                includeReconciliationSummary = prev?.includeReconciliationSummary ?: true,
                includeIbadahObligationsSummary = prev?.includeIbadahObligationsSummary ?: true,
                includeMultiCurrencySummary = prev?.includeMultiCurrencySummary ?: true,
                sectionCustomizations = prev?.sectionCustomizations.orEmpty()
            )
        }
    }
}
