package com.example

import com.example.core.report.PdfCalendarMode
import com.example.core.report.PdfContentPreset
import com.example.core.report.PdfDateRange
import com.example.core.report.PdfDefaultDatePreset
import com.example.core.report.PdfEditorialConfig
import com.example.core.report.PdfEditorialStyle
import com.example.core.report.PdfSectionCustomization
import com.example.core.report.PdfSectionKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfDefaultContentConfigTest {

    @Test
    fun `forPreset preserves default content selections, date preset, limits, and closing note`() {
        val customized = PdfEditorialConfig(
            stylePreset = PdfEditorialStyle.SIMPLE_FORMAL,
            ownerNameOverride = "Keluarga Ahmad",
            closingNote = "Disetujui Bendahara",
            includeHijriDate = false,
            includeExecutiveKpis = false,
            defaultDateRangePreset = PdfDefaultDatePreset.LAST_30_DAYS,
            maxJournalEntries = 100,
            includeJournalDebitCreditDetail = false,
            includeZeroBalanceWallets = false,
            sectionCustomizations = mapOf(
                PdfSectionKey.WALLETS to PdfSectionCustomization(included = true, customTitle = "Dompet Utama"),
                PdfSectionKey.SEDEKAH_SUBUH to PdfSectionCustomization(included = false, customTitle = "")
            )
        )

        val switched = PdfEditorialConfig.forPreset(
            style = PdfEditorialStyle.SYARIAH_RESMI,
            keepOwnerAndClosingNoteFrom = customized
        )

        assertEquals(PdfEditorialStyle.SYARIAH_RESMI, switched.stylePreset)
        assertEquals("Keluarga Ahmad", switched.ownerNameOverride)
        assertEquals("Disetujui Bendahara", switched.closingNote)
        assertFalse(switched.includeHijriDate)
        assertFalse(switched.includeExecutiveKpis)
        assertEquals(PdfDefaultDatePreset.LAST_30_DAYS, switched.defaultDateRangePreset)
        assertEquals(100, switched.maxJournalEntries)
        assertFalse(switched.includeJournalDebitCreditDetail)
        assertFalse(switched.includeZeroBalanceWallets)
        assertTrue(switched.isSectionIncluded(PdfSectionKey.WALLETS))
        assertEquals("Dompet Utama", switched.sectionCustomizations[PdfSectionKey.WALLETS]?.customTitle)
        assertFalse(switched.isSectionIncluded(PdfSectionKey.SEDEKAH_SUBUH))
    }

    @Test
    fun `content presets toggle expected sections and detectContentPreset matches accurately`() {
        val base = PdfEditorialConfig(
            sectionCustomizations = mapOf(
                PdfSectionKey.WALLETS to PdfSectionCustomization(included = true, customTitle = "Kas Keluarga")
            )
        )

        val ringkas = base.withContentPreset(PdfContentPreset.RINGKAS_KAS)
        assertEquals(PdfContentPreset.RINGKAS_KAS, ringkas.detectContentPreset())
        assertEquals(5, ringkas.activeSectionCount())
        assertTrue(ringkas.isSectionIncluded(PdfSectionKey.WALLETS))
        assertTrue(ringkas.isSectionIncluded(PdfSectionKey.CASHFLOW_KASAB))
        assertTrue(ringkas.isSectionIncluded(PdfSectionKey.BUDGETS))
        assertTrue(ringkas.isSectionIncluded(PdfSectionKey.QARDH_HASAN))
        assertTrue(ringkas.isSectionIncluded(PdfSectionKey.JOURNAL_LEDGER))
        assertFalse(ringkas.isSectionIncluded(PdfSectionKey.ZAKAT_MAAL_FITRAH))
        assertFalse(ringkas.includeJournalDebitCreditDetail)
        assertEquals("Kas Keluarga", ringkas.sectionCustomizations[PdfSectionKey.WALLETS]?.customTitle)

        val ziswaf = ringkas.withContentPreset(PdfContentPreset.FOKUS_ZISWAF)
        assertEquals(PdfContentPreset.FOKUS_ZISWAF, ziswaf.detectContentPreset())
        assertEquals(8, ziswaf.activeSectionCount())
        assertTrue(ziswaf.isSectionIncluded(PdfSectionKey.ZAKAT_MAAL_FITRAH))
        assertTrue(ziswaf.isSectionIncluded(PdfSectionKey.SEDEKAH_SUBUH))
        assertTrue(ziswaf.includeJournalDebitCreditDetail)

        val audit = ziswaf.withContentPreset(PdfContentPreset.AUDIT_LEDGER)
        assertEquals(PdfContentPreset.AUDIT_LEDGER, audit.detectContentPreset())
        assertEquals(5, audit.activeSectionCount())
        assertTrue(audit.isSectionIncluded(PdfSectionKey.RULES_RECURRING_AUDIT))

        val lengkap = audit.withContentPreset(PdfContentPreset.LENGKAP)
        assertEquals(PdfContentPreset.LENGKAP, lengkap.detectContentPreset())
        assertEquals(PdfSectionKey.entries.size, lengkap.activeSectionCount())

        // Toggling a single section off drops preset match to null (Custom mode)
        val custom = lengkap.withSectionIncluded(PdfSectionKey.IBADAH_GOALS, false)
        assertNull(custom.detectContentPreset())
        assertEquals(PdfSectionKey.entries.size - 1, custom.activeSectionCount())
        assertEquals("Kas Keluarga", custom.sectionCustomizations[PdfSectionKey.WALLETS]?.customTitle)
    }

    @Test
    fun `toJson and fromJson round-trip preserves all default pdf config fields and handles edge inputs`() {
        val original = PdfEditorialConfig(
            stylePreset = PdfEditorialStyle.KORPORAT_USAHA,
            documentTitleOverride = "Laporan Kas Bulanan Toko",
            headerBrandTitle = "TOKO AMANAH SEJAHTERA",
            headerSubtitle = "Rekap Operasional",
            ownerLabel = "Unit Usaha:",
            ownerNameOverride = "CV Amanah",
            customFileNamePrefix = "Kas_CV_Amanah",
            footerText = "Dokumen Internal",
            closingNote = "Diperiksa oleh Manajer Keuangan",
            includeHijriDate = false,
            includeExecutiveKpis = false,
            defaultDateRangePreset = PdfDefaultDatePreset.THIS_MONTH_HIJRI,
            maxJournalEntries = 250,
            includeJournalDebitCreditDetail = false,
            includeZeroBalanceWallets = false,
            kasabLabel = "Omzet",
            nonKasabLabel = "Hibah",
            expenseLabel = "Beban",
            netSavingsLabel = "Surplus",
            sectionCustomizations = mapOf(
                PdfSectionKey.WALLETS to PdfSectionCustomization(included = true, customTitle = "Rekening Bank & Kas"),
                PdfSectionKey.REZEKI_NON_TUNAI to PdfSectionCustomization(included = false, customTitle = "Hadiah")
            )
        )

        val json = original.toJson()
        val parsed = PdfEditorialConfig.fromJson(json)
        assertEquals(original, parsed)

        // Legacy/partial JSON without new fields falls back to safe defaults
        val legacyJson = """{"stylePreset":"SYARIAH_RESMI","includeHijriDate":true}"""
        val legacyParsed = PdfEditorialConfig.fromJson(legacyJson)
        assertEquals(PdfEditorialStyle.SYARIAH_RESMI, legacyParsed.stylePreset)
        assertEquals(PdfDefaultDatePreset.ALL_TIME, legacyParsed.defaultDateRangePreset)
        assertEquals(0, legacyParsed.maxJournalEntries)
        assertTrue(legacyParsed.includeJournalDebitCreditDetail)
        assertTrue(legacyParsed.includeZeroBalanceWallets)

        // Null, blank, or malformed JSON returns safe default config
        assertEquals(PdfEditorialConfig(), PdfEditorialConfig.fromJson(null))
        assertEquals(PdfEditorialConfig(), PdfEditorialConfig.fromJson("   "))
        assertEquals(PdfEditorialConfig(), PdfEditorialConfig.fromJson("{invalid-json"))
    }

    @Test
    fun `default date presets build expected PdfDateRange instances`() {
        val fixedNow = 1763352000000L

        val allTime = PdfDefaultDatePreset.ALL_TIME.toPdfDateRange(0, fixedNow)
        assertFalse(allTime.isCustomEnabled)
        assertEquals(PdfDateRange.PRESET_ALL_TIME, allTime.presetTag)

        val thisMonthMasehi = PdfDefaultDatePreset.THIS_MONTH_MASEHI.toPdfDateRange(0, fixedNow)
        assertTrue(thisMonthMasehi.isCustomEnabled)
        assertEquals(PdfCalendarMode.MASEHI, thisMonthMasehi.calendarMode)
        assertEquals(PdfDateRange.PRESET_MASEHI_THIS_MONTH, thisMonthMasehi.presetTag)
        assertNotNull(thisMonthMasehi.startMillis)
        assertNotNull(thisMonthMasehi.endMillis)

        val last30 = PdfDefaultDatePreset.LAST_30_DAYS.toPdfDateRange(0, fixedNow)
        assertTrue(last30.isCustomEnabled)
        assertEquals(PdfDateRange.PRESET_MASEHI_LAST_30D, last30.presetTag)

        val thisYearMasehi = PdfDefaultDatePreset.THIS_YEAR_MASEHI.toPdfDateRange(0, fixedNow)
        assertTrue(thisYearMasehi.isCustomEnabled)
        assertEquals(PdfDateRange.PRESET_MASEHI_THIS_YEAR, thisYearMasehi.presetTag)

        val thisMonthHijri = PdfDefaultDatePreset.THIS_MONTH_HIJRI.toPdfDateRange(0, fixedNow)
        assertTrue(thisMonthHijri.isCustomEnabled)
        assertEquals(PdfCalendarMode.HIJRIYAH, thisMonthHijri.calendarMode)
        assertEquals(PdfDateRange.PRESET_HIJRI_THIS_MONTH, thisMonthHijri.presetTag)

        val thisYearHijri = PdfDefaultDatePreset.THIS_YEAR_HIJRI.toPdfDateRange(0, fixedNow)
        assertTrue(thisYearHijri.isCustomEnabled)
        assertEquals(PdfCalendarMode.HIJRIYAH, thisYearHijri.calendarMode)
        assertEquals(PdfDateRange.PRESET_HIJRI_THIS_YEAR, thisYearHijri.presetTag)
    }

    @Test
    fun `buildDefaultSummaryText reflects preset, active sections, period, and journal cap`() {
        val cfg = PdfEditorialConfig()
            .withContentPreset(PdfContentPreset.RINGKAS_KAS)
            .copy(
                defaultDateRangePreset = PdfDefaultDatePreset.THIS_MONTH_MASEHI,
                maxJournalEntries = 50
            )
        val summary = cfg.buildDefaultSummaryText()
        assertTrue(summary.contains("Ringkas Kas"))
        assertTrue(summary.contains("5/13"))
        assertTrue(summary.contains("Bulan Ini"))
        assertTrue(summary.contains("Maks 50 Jurnal"))
    }
}
