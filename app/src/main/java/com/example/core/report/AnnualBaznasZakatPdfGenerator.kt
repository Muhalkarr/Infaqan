package com.example.core.report

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.core.accounting.AccountCategory
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.state.AmanahLedgerUiState
import com.example.core.util.AmanahFormatters
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.example.ui.theme.isTactical

object AnnualBaznasZakatPdfGenerator {

    fun generateAnnualBaznasZakatReportPdf(
        context: Context,
        state: AmanahLedgerUiState,
        muzakkiName: String = "Hamba Allah (Muzakki Amanah)",
        editorialConfig: PdfEditorialConfig = state.pdfEditorialConfig,
        dateRange: PdfDateRange = PdfDateRange()
    ): File {
        val document = PdfDocument()
        val isTactical = state.themeMode.isTactical
        val resolvedTitle = editorialConfig.resolveDocumentTitle("Lembar Penetapan Zakat Maal BAZNAS")
        val session = FinancialPdfGenerator.PdfPageSession(
            document = document,
            documentTitle = resolvedTitle,
            subtitle = editorialConfig.resolveHeaderSubtitle(isTactical, "Hisab Tahunan Berbasis SK BAZNAS & Multi-Wallet"),
            isTactical = isTactical,
            editorialConfig = editorialConfig
        )

        val canvas = session.canvas
        val paint = session.paint

        val emeraldDark = session.emeraldDark
        val emeraldPrimary = session.emeraldPrimary
        val goldAccent = session.goldAccent
        val textDark = if (isTactical) Color.rgb(15, 25, 22) else Color.rgb(20, 30, 32)
        val textMuted = session.textMuted
        val bgCard = if (isTactical) Color.rgb(235, 243, 240) else Color.rgb(238, 245, 243)
        val borderLight = if (isTactical) Color.rgb(180, 215, 205) else Color.rgb(200, 220, 215)

        val cal = Calendar.getInstance()
        val hijriDate = HijriCalendarEngine.fromGregorian(cal.time, manualOffsetDays = state.selectedHijriOffset)
        val printDateStr = AmanahFormatters.formatDateLong(Date())
        val nf = AmanahFormatters.numberFormat()

        val effectiveOwnerName = editorialConfig.resolveOwnerName(muzakkiName)
        val headerTitle = editorialConfig.headerBrandTitle.trim().ifBlank { resolvedTitle.uppercase(Locale.forLanguageTag("id-ID")) }
        val headerSub = editorialConfig.resolveHeaderSubtitle(isTactical, "STANDAR BADAN AMIL ZAKAT NASIONAL (BAZNAS) & DSN-MUI")
        val hijriYearStr = if (editorialConfig.includeHijriDate) "${hijriDate.year} H / " else ""

        // 1. OFFICIAL BAZNAS-STYLE HEADER
        paint.color = emeraldDark
        canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 78f), 8f, 8f, paint)
        paint.color = goldAccent
        canvas.drawRect(RectF(32f, session.y + 74f, 563f, session.y + 78f), paint)

        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 13.5f
        canvas.drawText(headerTitle.take(48), 46f, session.y + 26f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 9f
        paint.color = Color.rgb(220, 245, 242)
        canvas.drawText(headerSub.take(70), 46f, session.y + 42f, paint)

        paint.color = goldAccent
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 9f
        val bannerLine3 = if (dateRange.isCustomEnabled) {
            "${dateRange.formatPdfHeaderPeriod()} • Cetak: $printDateStr"
        } else {
            "Tahun Buku: ${hijriYearStr}${cal.get(Calendar.YEAR)} M • Diterbitkan: $printDateStr"
        }
        canvas.drawText(bannerLine3.take(86), 46f, session.y + 62f, paint)

        session.y += 92f

        // 2. MUZAKKI IDENTITY & HAUL STATUS BOX
        paint.color = bgCard
        canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 55f), 6f, 6f, paint)
        paint.color = borderLight
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 55f), 6f, 6f, paint)
        paint.style = Paint.Style.FILL

        paint.color = textDark
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 10f
        canvas.drawText("IDENTITAS MUZAKKI & STATUS HAUL SYARIAH", 44f, session.y + 18f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 9f
        paint.color = textMuted
        val ownerLbl = editorialConfig.resolveOwnerLabel(isTactical).trimEnd(':')
        canvas.drawText("$ownerLbl : $effectiveOwnerName", 44f, session.y + 32f, paint)
        canvas.drawText("Mata Uang Acuan : ${state.primaryCurrencyCode} (${state.primaryCurrencySymbol})", 44f, session.y + 45f, paint)

        val goldPrice = state.goldPricePerGram
        val nisab85g = goldPrice * 85.0
        canvas.drawText("Harga Emas BAZNAS : Rp ${nf.format(goldPrice.toLong())} / gram", 320f, session.y + 32f, paint)
        canvas.drawText("Nisab 85g Emas : Rp ${nf.format(nisab85g.toLong())}", 320f, session.y + 45f, paint)

        session.y += 68f

        // 3. MULTI-WALLET BREAKDOWN TABLE
        val assetAccounts = state.accounts.filter { it.category == AccountCategory.ASSET }
        val totalAssetAmount = assetAccounts.sumOf { state.getAccountBalance(it.id) }
        val visibleAssetAccounts = if (editorialConfig.includeZeroBalanceWallets) {
            assetAccounts
        } else {
            assetAccounts.filter { kotlin.math.abs(state.getAccountBalance(it.id)) > 0.001 }
        }

        if (editorialConfig.isSectionIncluded(PdfSectionKey.WALLETS) && visibleAssetAccounts.isNotEmpty()) {
            session.ensureSpace(120f)
            paint.color = emeraldDark
            canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 22f), 4f, 4f, paint)
            paint.color = Color.WHITE
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 9f
            canvas.drawText("RINCIAN HARTA KAS PER KANTONG / REKENING AKTIF", 44f, session.y + 15f, paint)
            canvas.drawText("SALDO BUKU", 380f, session.y + 15f, paint)
            canvas.drawText("ZAKAT (2.5%)", 480f, session.y + 15f, paint)

            session.y += 26f

            for (acc in visibleAssetAccounts) {
                session.ensureSpace(20f)
                val balance = state.getAccountBalance(acc.id)
                val zakatShare = if (balance > 0) balance * 0.025 else 0.0

                paint.color = textDark
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.textSize = 8.5f
                canvas.drawText("${acc.name} (${acc.code})", 44f, session.y + 13f, paint)

                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText("Rp ${nf.format(balance.toLong())}", 445f, session.y + 13f, paint)
                paint.color = emeraldDark
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("Rp ${nf.format(zakatShare.toLong())}", 550f, session.y + 13f, paint)
                paint.textAlign = Paint.Align.LEFT

                paint.color = borderLight
                canvas.drawLine(32f, session.y + 18f, 563f, session.y + 18f, paint)
                session.y += 20f
            }
        }

        // 3B. KOMODITAS & PERAK FISIK (bila ada)
        val silverVal = state.zakatMaalAutoSummary.physicalSilverValue
        val commodityZakat = state.zakatMaalAutoSummary.commoditiesMandatoryZakat
        if (silverVal > 0.0 || commodityZakat > 0.0) {
            session.ensureSpace(46f)
            paint.color = bgCard
            canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 38f), 5f, 5f, paint)
            paint.color = textDark
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 8.5f
            canvas.drawText(
                "Ekstensi Perak Fisik (masuk harta Maal): Rp ${nf.format(silverVal.toLong())}  •  Zakat Komoditas Tersambung: Rp ${nf.format(commodityZakat.toLong())}",
                44f, session.y + 16f, paint
            )
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 7.6f
            paint.color = textMuted
            canvas.drawText(
                "Mencakup Pertanian (Zira'ah), Peternakan (An'am), Tambang (Ma'din 2,5%) & Sewa Produktif (Mustaghallat).",
                44f, session.y + 29f, paint
            )
            session.y += 46f
        }

        // 4. TOTAL REKAPITULASI & KELAYAKAN
        session.ensureSpace(70f)
        val isEligible = (totalAssetAmount + silverVal) >= nisab85g
        val totalZakatObligation = (if (isEligible) (totalAssetAmount + silverVal) * 0.025 else 0.0) + commodityZakat

        paint.color = if (isEligible) Color.rgb(230, 248, 243) else Color.rgb(255, 248, 235)
        canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 55f), 6f, 6f, paint)
        paint.color = if (isEligible) emeraldDark else goldAccent
        paint.style = Paint.Style.STROKE
        canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 55f), 6f, 6f, paint)
        paint.style = Paint.Style.FILL

        paint.color = textDark
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 10f
        canvas.drawText("TOTAL ASSET LIKUID : Rp ${nf.format(totalAssetAmount.toLong())}", 44f, session.y + 20f, paint)

        paint.textSize = 9f
        paint.color = if (isEligible) emeraldDark else textMuted
        canvas.drawText(
            if (isEligible) "STATUS: MELEWATI AMBANG NISAB 85G EMAS (WAJIB DITUNAIKAN)"
            else "STATUS: DI BAWAH BATAS NISAB 85G EMAS (DIANJURKAN INFAQ)",
            44f,
            session.y + 35f,
            paint
        )

        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = 12f
        paint.color = if (isEligible) emeraldDark else textMuted
        canvas.drawText("Zakat Bersih: Rp ${nf.format(totalZakatObligation.toLong())}", 550f, session.y + 32f, paint)
        paint.textAlign = Paint.Align.LEFT

        session.y += 70f

        // 5. NIAT IKHLAS BERZAKAT & TANDA TANGAN
        session.ensureSpace(120f)
        paint.color = bgCard
        canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 40f), 6f, 6f, paint)
        paint.color = emeraldDark
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 9f
        canvas.drawText("Lafaz Niat Zakat Maal (HR. Bukhari & Muslim):", 44f, session.y + 16f, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        paint.textSize = 8.5f
        paint.color = textDark
        canvas.drawText("نَوَيْتُ أَنْ أُخْرِجَ زَكَاةَ مَالِي فَرْضًا لِلَّهِ تَعَالَى — Aku berniat mengeluarkan zakat hartaku fardhu karena Allah Ta'ala.", 44f, session.y + 30f, paint)

        session.y += 50f

        // Signatures column
        session.ensureSpace(70f)
        paint.color = textDark
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 8.5f
        canvas.drawText("Muzakki Pembayar Zakat,", 60f, session.y + 12f, paint)
        canvas.drawText("Petugas Amil Penerima (BAZNAS/LAZ),", 360f, session.y + 12f, paint)

        canvas.drawLine(60f, session.y + 50f, 180f, session.y + 50f, paint)
        canvas.drawLine(360f, session.y + 50f, 500f, session.y + 50f, paint)

        paint.textSize = 8f
        paint.color = textMuted
        canvas.drawText("( $effectiveOwnerName )", 60f, session.y + 60f, paint)
        canvas.drawText("( Amil Terverifikasi BAZNAS )", 360f, session.y + 60f, paint)

        session.y += 72f
        if (editorialConfig.includeIbadahObligationsSummary) {
            PdfSectionWriters.drawIbadahObligationsSummarySection(
                session = session,
                state = state,
                sectionTitle = "Ringkasan Kewajiban Ibadah & Sosial (Fidyah, Kafarat, Wakaf, Qurban)",
                emeraldDark = emeraldDark,
                emeraldPrimary = emeraldPrimary,
                goldAccent = goldAccent,
                textDark = textDark,
                textMuted = textMuted,
                bgLight = bgCard
            )
        }

        if (editorialConfig.includeMultiCurrencySummary) {
            PdfSectionWriters.drawMultiCurrencyWalletsSection(
                session = session,
                state = state,
                sectionTitle = "Ringkasan Dompet Valas & Ekuivalen IDR",
                emeraldDark = emeraldDark,
                emeraldPrimary = emeraldPrimary,
                textDark = textDark,
                textMuted = textMuted,
                bgLight = bgCard
            )
        }

        PdfSectionWriters.drawClosingNoteSection(session, editorialConfig, emeraldDark, textDark, bgCard)

        session.finish()

        val outputDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val basePrefix = editorialConfig.resolveFilePrefix("Penetapan_Zakat_BAZNAS")
        val finalPrefix = if (dateRange.isCustomEnabled) "${basePrefix}_${dateRange.formatShortFileTag()}" else basePrefix
        val outputFile = File(outputDir, "${finalPrefix}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outputFile).use { out ->
            document.writeTo(out)
        }
        document.close()

        return outputFile
    }
}
