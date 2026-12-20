package com.example.core.report

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.core.accounting.JournalEntry
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.infaq.HijriVaultMonthTracker
import com.example.core.infaq.InfaqCalculationType
import com.example.core.state.AmanahLedgerUiState
import com.example.core.util.AmanahFormatters
import java.util.Date
import java.util.Locale

/**
 * Kumpulan modul penulis bagian laporan PDF terstandarisasi A4.
 * Digunakan bersama oleh Laporan Bulanan, Laporan Zakat/Infaq, Buku Besar,
 * Neraca Komprehensif, dan Laporan Utama All-in-One agar tidak ada data yang terlewat.
 */
object PdfSectionWriters {

    fun drawSectionTitle(
        session: FinancialPdfGenerator.PdfPageSession,
        title: String,
        emeraldDark: Int
    ) {
        session.ensureSpace(34f)
        session.paint.color = emeraldDark
        session.paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        session.paint.textSize = 10.5f
        session.canvas.drawText(title, 32f, session.y, session.paint)
        session.y += 14f
    }

    /**
     * Rincian Pemasukan Kasab vs Non-Kasab, Pengeluaran per Kategori & Tabungan Bersih.
     */
    fun drawCashflowKasabAndExpenseSection(
        session: FinancialPdfGenerator.PdfPageSession,
        state: AmanahLedgerUiState,
        sectionTitle: String,
        emeraldDark: Int,
        emeraldPrimary: Int,
        coralRed: Int,
        goldAccent: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int,
        editorialConfig: PdfEditorialConfig = state.pdfEditorialConfig,
        scopedData: PdfScopedData? = null
    ) {
        drawSectionTitle(session, sectionTitle, emeraldDark)

        val kasabLabel = editorialConfig.resolveKasabLabel()
        val nonKasabLabel = editorialConfig.resolveNonKasabLabel()
        val expenseLabel = editorialConfig.resolveExpenseLabel()
        val netSavingsLabel = editorialConfig.resolveNetSavingsLabel()

        val effIncomeKasab = scopedData?.totalIncomeKasab ?: state.totalIncomeKasab
        val effIncomeNonKasab = scopedData?.totalIncomeNonKasab ?: state.totalIncomeNonKasab
        val effConsumption = scopedData?.totalConsumptionExpense ?: state.totalConsumptionExpense
        val effNetSavings = scopedData?.netSavingsAmount ?: state.netSavingsAmount

        // 1. Kartu ringkas 4 angka arus kas
        session.ensureSpace(58f)
        val paint = session.paint
        paint.color = bgLight
        session.canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 46f), 6f, 6f, paint)
        val colW = 126f
        FinancialPdfGenerator.drawMiniStat(
            session.canvas, paint, 42f, session.y,
            kasabLabel.uppercase(Locale.forLanguageTag("id-ID")).take(22), "Rp ${FinancialPdfGenerator.formatRp(effIncomeKasab)}", emeraldDark
        )
        FinancialPdfGenerator.drawMiniStat(
            session.canvas, paint, 42f + colW + 6f, session.y,
            nonKasabLabel.uppercase(Locale.forLanguageTag("id-ID")).take(22), "Rp ${FinancialPdfGenerator.formatRp(effIncomeNonKasab)}", emeraldPrimary
        )
        FinancialPdfGenerator.drawMiniStat(
            session.canvas, paint, 42f + (colW + 6f) * 2, session.y,
            expenseLabel.uppercase(Locale.forLanguageTag("id-ID")).take(22), "Rp ${FinancialPdfGenerator.formatRp(effConsumption)}", coralRed
        )
        FinancialPdfGenerator.drawMiniStat(
            session.canvas, paint, 42f + (colW + 6f) * 3, session.y,
            netSavingsLabel.uppercase(Locale.forLanguageTag("id-ID")).take(22), "Rp ${FinancialPdfGenerator.formatRp(effNetSavings)}",
            if (effNetSavings >= 0) goldAccent else coralRed
        )
        session.y += 56f

        val kasabList = scopedData?.kasabBreakdown ?: state.getKasabBreakdown()
        val nonKasabList = scopedData?.nonKasabBreakdown ?: state.getNonKasabBreakdown()
        val expenseList = scopedData?.expenseBreakdown ?: state.getExpenseBreakdown()
        val totalAllIncome = (effIncomeKasab + effIncomeNonKasab).coerceAtLeast(1.0)
        val totalExp = effConsumption.coerceAtLeast(1.0)

        fun drawCategoryHeader(c: Canvas, topY: Float): Float {
            paint.color = emeraldPrimary
            c.drawRoundRect(RectF(32f, topY, 563f, topY + 18f), 4f, 4f, paint)
            paint.color = Color.WHITE
            paint.textSize = 8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            c.drawText("Kelompok", 40f, topY + 12f, paint)
            c.drawText("Nama Akun / Pos Arus Dana", 130f, topY + 12f, paint)
            c.drawText("Porsi", 385f, topY + 12f, paint)
            c.drawText("Total Nominal (Rp)", 455f, topY + 12f, paint)
            return topY + 22f
        }

        val rows = buildList {
            for ((acc, amount) in kasabList) {
                val pct = String.format(Locale.forLanguageTag("id-ID"), "%.1f%%", (amount / totalAllIncome) * 100.0)
                add(Triple(kasabLabel.take(16), "${acc.code} - ${acc.name}", Pair(pct, amount)))
            }
            for ((acc, amount) in nonKasabList) {
                val pct = String.format(Locale.forLanguageTag("id-ID"), "%.1f%%", (amount / totalAllIncome) * 100.0)
                add(Triple(nonKasabLabel.take(16), "${acc.code} - ${acc.name}", Pair(pct, amount)))
            }
            for ((acc, amount) in expenseList) {
                val pct = String.format(Locale.forLanguageTag("id-ID"), "%.1f%%", (amount / totalExp) * 100.0)
                add(Triple(expenseLabel.take(16), "${acc.code} - ${acc.name}", Pair(pct, amount)))
            }
        }

        session.ensureSpace(36f)
        session.y = drawCategoryHeader(session.canvas, session.y)

        if (rows.isEmpty()) {
            paint.color = textMuted
            paint.textSize = 8.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            session.canvas.drawText("Belum ada rincian pemasukan maupun pengeluaran pada periode ini.", 40f, session.y + 12f, paint)
            session.y += 24f
        } else {
            val kasabTag = kasabLabel.take(16)
            val nonKasabTag = nonKasabLabel.take(16)
            for ((idx, row) in rows.withIndex()) {
                val (groupLabel, accName, metric) = row
                val (pctStr, nominal) = metric
                paint.textSize = 8f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                val nameLines = FinancialPdfGenerator.wrapText(accName, paint, 240f)
                val rowHeight = 16f + (nameLines.size - 1) * 11f + 4f

                session.ensureSpace(rowHeight) { c, topY -> drawCategoryHeader(c, topY) }

                paint.color = if (idx % 2 == 0) bgLight else Color.WHITE
                session.canvas.drawRect(RectF(32f, session.y, 563f, session.y + rowHeight), paint)

                paint.color = when (groupLabel) {
                    kasabTag -> emeraldDark
                    nonKasabTag -> emeraldPrimary
                    else -> coralRed
                }
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                session.canvas.drawText(groupLabel, 40f, session.y + 11f, paint)

                paint.color = textDark
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                for (i in nameLines.indices) {
                    session.canvas.drawText(nameLines[i], 130f, session.y + 11f + (i * 11f), paint)
                }

                paint.color = textMuted
                session.canvas.drawText(pctStr, 385f, session.y + 11f, paint)

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.color = if (groupLabel != kasabTag && groupLabel != nonKasabTag) coralRed else emeraldDark
                session.canvas.drawText("Rp ${FinancialPdfGenerator.formatRp(nominal)}", 455f, session.y + 11f, paint)

                session.y += rowHeight
            }
            session.y += 12f
        }
    }

    /**
     * Analisa Spiritual Liquidity Index (SLI) Komprehensif:
     * Membedah perbedaan SLI berbasis konsumsi vs % total pendapatan serta audit target aturan infaq.
     */
    fun drawComprehensiveSliAnalysisSection(
        session: FinancialPdfGenerator.PdfPageSession,
        state: AmanahLedgerUiState,
        sectionTitle: String,
        emeraldDark: Int,
        emeraldPrimary: Int,
        goldAccent: Int,
        coralRed: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int,
        bgCard: Int,
        scopedData: PdfScopedData? = null
    ) {
        drawSectionTitle(session, sectionTitle, emeraldDark)
        val sli = scopedData?.sliAnalysis ?: state.infaqSliAnalysis
        val paint = session.paint
        fun fmtPct(v: Double): String = String.format(Locale.forLanguageTag("id-ID"), "%.2f%%", v)

        data class PdfTextLine(val lines: List<String>, val color: Int, val bold: Boolean, val italic: Boolean = false, val indent: Float = 48f, val stepY: Float = 11.5f)

        paint.textSize = 7.8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val maxW = 502f

        val entries = listOf(
            PdfTextLine(
                lines = FinancialPdfGenerator.wrapText("A. Perbandingan Rasio Kedermawanan (Konsumsi vs Total Pendapatan):", paint, maxW),
                color = emeraldDark, bold = true, indent = 44f
            ),
            PdfTextLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• SLI Berbasis Konsumsi: ${fmtPct(sli.sliConsumptionBasedPercent)} (Infaq Vault Rp ${FinancialPdfGenerator.formatRp(sli.totalAllocatedToVault)} / Belanja Rp ${FinancialPdfGenerator.formatRp(sli.totalConsumptionExpense)})",
                    paint, maxW
                ),
                color = goldAccent, bold = true
            ),
            PdfTextLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Rasio Infaq Vault vs Total Pendapatan (Kasab + Non-Kasab): ${fmtPct(sli.infaqToTotalIncomePercent)} (Rp ${FinancialPdfGenerator.formatRp(sli.totalAllocatedToVault)} / Rp ${FinancialPdfGenerator.formatRp(sli.totalAllIncome)})",
                    paint, maxW
                ),
                color = emeraldDark, bold = true
            ),
            PdfTextLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Rasio Seluruh Kanal (Vault + Sedekah Subuh + Ekstra) / Pendapatan: ${fmtPct(sli.allChannelsToTotalIncomePercent)} (Total Rp ${FinancialPdfGenerator.formatRp(sli.totalInfaqAllChannels)})",
                    paint, maxW
                ),
                color = emeraldPrimary, bold = false
            ),
            PdfTextLine(
                lines = FinancialPdfGenerator.wrapText("B. Sumber Pembentuk Infaq & Audit Kewajiban Aturan Aktif:", paint, maxW),
                color = emeraldDark, bold = true, indent = 44f
            ),
            PdfTextLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Masuk Vault: Potong Pemasukan Rp ${FinancialPdfGenerator.formatRp(sli.infaqFromIncomeAllocation)} | Round-Up Rp ${FinancialPdfGenerator.formatRp(sli.infaqFromExpenseRoundUp)} | Rezeki Non-Tunai Rp ${FinancialPdfGenerator.formatRp(sli.infaqFromNonCashRezekiVault)}",
                    paint, maxW
                ),
                color = textDark, bold = false
            ),
            PdfTextLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Kanal Langsung: Sedekah Subuh Rp ${FinancialPdfGenerator.formatRp(sli.directSedekahSubuhAmount)} | Infaq Ekstra Rp ${FinancialPdfGenerator.formatRp(sli.directExtraAndRezekiInfaqAmount)} | Zakat Rp ${FinancialPdfGenerator.formatRp(sli.zakatDisbursedAmount)}",
                    paint, maxW
                ),
                color = textDark, bold = false
            ),
            PdfTextLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Target Aturan Aktif (Kasab ${fmtPct(sli.kasabRuleRatePercent)}, Non-Kasab ${fmtPct(sli.nonKasabRuleRatePercent)}, Blended ${fmtPct(sli.expectedBlendedIncomeRatePercent)}): Rp ${FinancialPdfGenerator.formatRp(sli.expectedTotalInfaqFromIncomeRules)}",
                    paint, maxW
                ),
                color = emeraldDark, bold = false
            ),
            PdfTextLine(
                lines = FinancialPdfGenerator.wrapText(
                    buildString {
                        if (sli.isCustomPeriodScoped) {
                            append("• Saldo Bawaan Vault (Sebelum Periode): Rp ${FinancialPdfGenerator.formatRp(sli.carryOverVaultBalance)} | ")
                            append("Sisa Akhir Vault: Rp ${FinancialPdfGenerator.formatRp(sli.vaultRemainingPayable)} | Kekurangan Alokasi Aturan: Rp ${FinancialPdfGenerator.formatRp(sli.underAllocationShortfall)}")
                        } else {
                            append("• Sisa Vault Belum Disalurkan: Rp ${FinancialPdfGenerator.formatRp(sli.vaultRemainingPayable)} | Kekurangan Alokasi Aturan: Rp ${FinancialPdfGenerator.formatRp(sli.underAllocationShortfall)}")
                        }
                    },
                    paint, maxW
                ),
                color = textDark, bold = false
            ),
            PdfTextLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Total Kewajiban Infaq Perlu Ditunaikan (Sisa Vault + Kekurangan Target): Rp ${FinancialPdfGenerator.formatRp(sli.combinedMustPayAmount)}",
                    paint, maxW
                ),
                color = if (sli.combinedMustPayAmount > 0.0) coralRed else emeraldPrimary, bold = true
            ),
            PdfTextLine(
                lines = FinancialPdfGenerator.wrapText(
                    "Catatan: SLI mengukur infaq terhadap belanja konsumsi. Jika pendapatan melebihi belanja (ada tabungan), persentase terhadap total pendapatan secara matematis lebih kecil daripada SLI konsumsi.",
                    paint, maxW
                ),
                color = textMuted, bold = false, italic = true, stepY = 10f
            )
        )

        val contentH = entries.sumOf { (it.lines.size * it.stepY + 2.0) }.toFloat()
        val boxHeight = contentH + 18f
        session.ensureSpace(boxHeight + 10f)

        paint.color = bgCard
        session.canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + boxHeight), 6f, 6f, paint)
        paint.color = goldAccent
        session.canvas.drawRoundRect(RectF(32f, session.y, 36f, session.y + boxHeight), 2f, 2f, paint)

        var lineY = session.y + 15f
        for (item in entries) {
            paint.color = item.color
            paint.textSize = if (item.italic) 7.2f else 7.8f
            paint.typeface = when {
                item.bold -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                item.italic -> Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                else -> Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            for (l in item.lines) {
                session.canvas.drawText(l, item.indent, lineY, paint)
                lineY += item.stepY
            }
            lineY += 2f
        }

        session.y += boxHeight + 14f
    }

    /**
     * Rincian Zakat Profesi (Penghasilan) & Zakat Perniagaan (Usaha/Bisnis).
     */
    fun drawZakatProfesiAndPerniagaanSection(
        session: FinancialPdfGenerator.PdfPageSession,
        state: AmanahLedgerUiState,
        sectionTitle: String,
        emeraldDark: Int,
        emeraldPrimary: Int,
        goldAccent: Int,
        coralRed: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int
    ) {
        drawSectionTitle(session, sectionTitle, emeraldDark)
        val paint = session.paint
        val zp = state.zakatProfesi
        val zpn = state.zakatPerniagaan

        data class ZakatLine(val lines: List<String>, val color: Int, val bold: Boolean, val indent: Float = 48f)

        paint.textSize = 7.8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val maxW = 502f

        val rows = listOf(
            ZakatLine(
                lines = FinancialPdfGenerator.wrapText(
                    "A. Zakat Profesi / Penghasilan (Metode ${if (zp.isNetMethod) "Neto" else "Bruto"} • Nisab 524 kg Beras @ Rp ${FinancialPdfGenerator.formatRp(zp.ricePricePerKg)}):",
                    paint, maxW
                ),
                color = emeraldDark, bold = true, indent = 44f
            ),
            ZakatLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Gaji Pokok Rp ${FinancialPdfGenerator.formatRp(zp.monthlyGrossSalary)} + Tunjangan/Bonus Rp ${FinancialPdfGenerator.formatRp(zp.monthlyAllowanceAndOther)} = Bruto Rp ${FinancialPdfGenerator.formatRp(zp.totalIncome)}",
                    paint, maxW
                ),
                color = textDark, bold = false
            ),
            ZakatLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Pengurang (Kebutuhan Rp ${FinancialPdfGenerator.formatRp(zp.monthlyEssentialExpenses)} + Cicilan Rp ${FinancialPdfGenerator.formatRp(zp.monthlyDebtInstallment)}) | Dasar Zakat: Rp ${FinancialPdfGenerator.formatRp(zp.taxableBase)}",
                    paint, maxW
                ),
                color = textDark, bold = false
            ),
            ZakatLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Ambang Nisab: Rp ${FinancialPdfGenerator.formatRp(zp.nisabMonthly)} -> Status: ${if (zp.isObligatory) "WAJIB ZAKAT" else "Belum Nisab"} | Zakat Profesi (2,5%): Rp ${FinancialPdfGenerator.formatRp(zp.zakatAmount)}",
                    paint, maxW
                ),
                color = if (zp.isObligatory) emeraldPrimary else textMuted, bold = true
            ),
            ZakatLine(
                lines = FinancialPdfGenerator.wrapText(
                    "B. Zakat Perniagaan / Usaha (Tarif ${if (zpn.isLunarCalendar) "2,5% Hijriah" else "2,577% Masehi"} • Nisab 85g Emas):",
                    paint, maxW
                ),
                color = emeraldDark, bold = true, indent = 44f
            ),
            ZakatLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Kas Bisnis Rp ${FinancialPdfGenerator.formatRp(zpn.currentCashInBusiness)} + Persediaan/Stok Rp ${FinancialPdfGenerator.formatRp(zpn.inventoryValue)} + Piutang Lancar Rp ${FinancialPdfGenerator.formatRp(zpn.receivableCollectible)}",
                    paint, maxW
                ),
                color = textDark, bold = false
            ),
            ZakatLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Total Aset Lancar Rp ${FinancialPdfGenerator.formatRp(zpn.totalCurrentAssets)} - Hutang Jatuh Tempo Rp ${FinancialPdfGenerator.formatRp(zpn.shortTermPayable)} = Bersih Rp ${FinancialPdfGenerator.formatRp(zpn.netTaxableAssets)}",
                    paint, maxW
                ),
                color = textDark, bold = false
            ),
            ZakatLine(
                lines = FinancialPdfGenerator.wrapText(
                    "• Ambang Nisab: Rp ${FinancialPdfGenerator.formatRp(zpn.nisabGold85g)} -> Status: ${if (zpn.isObligatory) "WAJIB ZAKAT" else "Belum Nisab"} | Zakat Perniagaan: Rp ${FinancialPdfGenerator.formatRp(zpn.zakatAmount)}",
                    paint, maxW
                ),
                color = if (zpn.isObligatory) goldAccent else coralRed, bold = true
            )
        )

        val boxH = rows.sumOf { it.lines.size * 11.5 + 3.0 }.toFloat() + 16f
        session.ensureSpace(boxH + 10f)
        paint.color = bgLight
        session.canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + boxH), 6f, 6f, paint)

        var lineY = session.y + 15f
        paint.textSize = 7.8f
        for ((idx, item) in rows.withIndex()) {
            if (idx == 4) {
                paint.color = Color.rgb(205, 215, 213)
                session.canvas.drawLine(44f, lineY - 4f, 550f, lineY - 4f, paint)
                lineY += 4f
            }
            paint.color = item.color
            paint.typeface = Typeface.create(Typeface.DEFAULT, if (item.bold) Typeface.BOLD else Typeface.NORMAL)
            for (l in item.lines) {
                session.canvas.drawText(l, item.indent, lineY, paint)
                lineY += 11.5f
            }
            lineY += 2.5f
        }

        session.y += boxH + 14f
    }

    /**
     * Aktivitas & Streak Sedekah Subuh Harian + Lencana + Riwayat Tanggal.
     */
    fun drawSedekahSubuhSection(
        session: FinancialPdfGenerator.PdfPageSession,
        state: AmanahLedgerUiState,
        sectionTitle: String,
        emeraldDark: Int,
        emeraldPrimary: Int,
        goldAccent: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int,
        scopedData: PdfScopedData? = null
    ) {
        drawSectionTitle(session, sectionTitle, emeraldDark)
        val subuh = scopedData?.filteredSubuhState ?: state.sedekahSubuhState
        val paint = session.paint

        session.ensureSpace(58f)
        paint.color = bgLight
        session.canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 46f), 6f, 6f, paint)
        val colW = 126f
        FinancialPdfGenerator.drawMiniStat(
            session.canvas, paint, 42f, session.y,
            "STREAK SAAT INI", "${subuh.currentStreak} / ${state.sedekahSubuhTargetDays} Hari", emeraldPrimary
        )
        FinancialPdfGenerator.drawMiniStat(
            session.canvas, paint, 42f + colW + 6f, session.y,
            "REKOR TERPANJANG", "${subuh.longestStreak} Hari (${subuh.totalDaysGiven}x)", emeraldDark
        )
        FinancialPdfGenerator.drawMiniStat(
            session.canvas, paint, 42f + (colW + 6f) * 2, session.y,
            "TOTAL SEDEKAH SUBUH", "Rp ${FinancialPdfGenerator.formatRp(subuh.totalContributions)}", goldAccent
        )
        val unlockedCount = subuh.badges.count { it.isUnlocked }
        FinancialPdfGenerator.drawMiniStat(
            session.canvas, paint, 42f + (colW + 6f) * 3, session.y,
            "LENCANA TERBUKA", "$unlockedCount / ${subuh.badges.size} Lencana", emeraldDark
        )
        session.y += 56f

        val sortedHistory = subuh.historyMap.entries
            .filter { it.value > 0.0 }
            .sortedByDescending { it.key }

        fun drawSubuhHeader(c: Canvas, topY: Float): Float {
            paint.color = emeraldPrimary
            c.drawRoundRect(RectF(32f, topY, 563f, topY + 18f), 4f, 4f, paint)
            paint.color = Color.WHITE
            paint.textSize = 8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            c.drawText("Tanggal Subuh", 42f, topY + 12f, paint)
            c.drawText("Status Harian", 180f, topY + 12f, paint)
            c.drawText("Nominal Sedekah (Rp)", 420f, topY + 12f, paint)
            return topY + 22f
        }

        session.ensureSpace(34f)
        session.y = drawSubuhHeader(session.canvas, session.y)

        if (sortedHistory.isEmpty()) {
            paint.color = textMuted
            paint.textSize = 8.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            session.canvas.drawText("Belum ada riwayat setoran harian Sedekah Subuh yang tercatat.", 42f, session.y + 12f, paint)
            session.y += 24f
        } else {
            for ((idx, item) in sortedHistory.withIndex()) {
                session.ensureSpace(17f) { c, topY -> drawSubuhHeader(c, topY) }
                paint.color = if (idx % 2 == 0) bgLight else Color.WHITE
                session.canvas.drawRect(RectF(32f, session.y, 563f, session.y + 16f), paint)

                paint.textSize = 8f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.color = textDark
                session.canvas.drawText(item.key, 42f, session.y + 11f, paint)
                paint.color = emeraldPrimary
                session.canvas.drawText("Tercatat Tepat Waktu", 180f, session.y + 11f, paint)
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.color = emeraldDark
                session.canvas.drawText("Rp ${FinancialPdfGenerator.formatRp(item.value)}", 420f, session.y + 11f, paint)
                session.y += 16f
            }
            session.y += 12f
        }
    }

    /**
     * Tabel Jurnal Transaksi Lengkap dengan detail pasangan akun Debit & Kredit
     * serta metadata lampiran struk (bila tersedia).
     */
    fun drawJournalEntriesWithLinesTable(
        session: FinancialPdfGenerator.PdfPageSession,
        state: AmanahLedgerUiState,
        entries: List<JournalEntry>,
        sectionTitle: String,
        emeraldDark: Int,
        emeraldPrimary: Int,
        coralRed: Int,
        blueInfo: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int,
        editorialConfig: PdfEditorialConfig = state.pdfEditorialConfig
    ) {
        drawSectionTitle(session, sectionTitle, emeraldDark)
        val paint = session.paint
        val accountMap = state.accounts.associateBy { it.id }

        fun drawJournalHeader(c: Canvas, topY: Float): Float {
            paint.color = Color.rgb(60, 80, 85)
            c.drawRoundRect(RectF(32f, topY, 563f, topY + 18f), 4f, 4f, paint)
            paint.color = Color.WHITE
            paint.textSize = 8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            c.drawText(if (editorialConfig.includeHijriDate) "Tanggal (M/H)" else "Tanggal", 38f, topY + 12f, paint)
            c.drawText("Deskripsi & Pasangan Akun (Debit / Kredit)", 112f, topY + 12f, paint)
            c.drawText("Tipe", 358f, topY + 12f, paint)
            c.drawText("Debit (Rp)", 422f, topY + 12f, paint)
            c.drawText("Kredit (Rp)", 495f, topY + 12f, paint)
            return topY + 22f
        }

        session.ensureSpace(36f)
        session.y = drawJournalHeader(session.canvas, session.y)

        if (entries.isEmpty()) {
            paint.color = textMuted
            paint.textSize = 8.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            session.canvas.drawText("Belum ada entri jurnal yang tercatat.", 40f, session.y + 12f, paint)
            session.y += 24f
            return
        }

        val sortedEntries = entries.sortedByDescending { it.gregorianDate }
        val maxEntries = editorialConfig.maxJournalEntries
        val displayedEntries = if (maxEntries > 0 && sortedEntries.size > maxEntries) {
            sortedEntries.take(maxEntries)
        } else {
            sortedEntries
        }
        val truncatedCount = (sortedEntries.size - displayedEntries.size).coerceAtLeast(0)

        for ((idx, e) in displayedEntries.withIndex()) {
            val hDate = HijriCalendarEngine.fromGregorian(e.gregorianDate)
            val dateLine1 = AmanahFormatters.formatDateCompactSlash(e.gregorianDate)
            val dateLine2 = "(${hDate.day}/${hDate.month}H)"

            val debitDetail = if (editorialConfig.includeJournalDebitCreditDetail) {
                e.lines.filter { it.debit > 0.0 }
                    .joinToString("; ") { line ->
                        val name = accountMap[line.accountId]?.name ?: line.accountId
                        "$name (Rp ${FinancialPdfGenerator.formatRp(line.debit)})"
                    }
            } else ""
            val creditDetail = if (editorialConfig.includeJournalDebitCreditDetail) {
                e.lines.filter { it.credit > 0.0 }
                    .joinToString("; ") { line ->
                        val name = accountMap[line.accountId]?.name ?: line.accountId
                        "$name (Rp ${FinancialPdfGenerator.formatRp(line.credit)})"
                    }
            } else ""
            val receiptInfo = e.receiptAttachment?.let { r ->
                val merchantPart = r.merchantName.ifBlank { r.title }.ifBlank { r.receiptType.displayName }
                val refPart = if (r.referenceNumber.isNotBlank()) " #${r.referenceNumber}" else ""
                val photoPart = if (!r.imagePath.isNullOrBlank()) " [Foto Struk Tersimpan]" else ""
                "Bukti: $merchantPart$refPart$photoPart"
            }

            paint.textSize = 7.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val descLines = FinancialPdfGenerator.wrapText(e.description, paint, 236f)

            paint.textSize = 6.8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val acctDetailText = buildString {
                if (editorialConfig.includeJournalDebitCreditDetail) {
                    if (debitDetail.isNotEmpty()) append("D: $debitDetail")
                    if (creditDetail.isNotEmpty()) {
                        if (isNotEmpty()) append(" | ")
                        append("K: $creditDetail")
                    }
                }
                if (receiptInfo != null) {
                    if (isNotEmpty()) append("\n")
                    append(receiptInfo)
                }
            }
            val acctLines = if (acctDetailText.isNotEmpty()) {
                FinancialPdfGenerator.wrapText(acctDetailText, paint, 236f)
            } else emptyList()

            val leftContentHeight = (descLines.size * 10f) + (acctLines.size * 8.8f) + 8f
            val rowHeight = maxOf(24f, leftContentHeight)

            session.ensureSpace(rowHeight) { c, topY -> drawJournalHeader(c, topY) }

            paint.color = if (idx % 2 == 0) bgLight else Color.WHITE
            session.canvas.drawRect(RectF(32f, session.y, 563f, session.y + rowHeight), paint)

            // Tanggal M/H
            paint.textSize = 7.3f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.color = textDark
            session.canvas.drawText(dateLine1, 38f, session.y + 11f, paint)
            if (editorialConfig.includeHijriDate) {
                paint.color = textMuted
                paint.textSize = 6.8f
                session.canvas.drawText(dateLine2, 38f, session.y + 20f, paint)
            }

            // Deskripsi
            var curY = session.y + 11f
            paint.textSize = 7.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = textDark
            for (dl in descLines) {
                session.canvas.drawText(dl, 112f, curY, paint)
                curY += 10f
            }

            // Detail Akun Debit/Kredit + Bukti
            paint.textSize = 6.8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.color = textMuted
            for (al in acctLines) {
                session.canvas.drawText(al, 112f, curY, paint)
                curY += 8.8f
            }

            // Tipe & Nominal
            val typeLabel = when (e.transactionType) {
                "INFLOW" -> "Pemasukan"
                "EXPENSE" -> "Beban"
                "INFAQ_PAYOUT" -> "Infaq"
                "TRANSFER" -> "Transfer"
                else -> e.transactionType
            }
            paint.textSize = 7.3f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.color = when (e.transactionType) {
                "INFLOW" -> emeraldDark
                "INFAQ_PAYOUT" -> emeraldPrimary
                "TRANSFER" -> blueInfo
                else -> coralRed
            }
            session.canvas.drawText(typeLabel, 358f, session.y + 11f, paint)

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = emeraldDark
            session.canvas.drawText(FinancialPdfGenerator.formatRp(e.totalDebit), 422f, session.y + 11f, paint)

            paint.color = if (e.transactionType == "INFLOW") emeraldDark else coralRed
            session.canvas.drawText(FinancialPdfGenerator.formatRp(e.totalCredit), 495f, session.y + 11f, paint)

            session.y += rowHeight
        }
        if (truncatedCount > 0) {
            session.ensureSpace(18f)
            paint.color = textMuted
            paint.textSize = 7.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            session.canvas.drawText(
                "Menampilkan ${displayedEntries.size} dari ${sortedEntries.size} entri terbaru sesuai batas default (${maxEntries} entri).",
                40f,
                session.y + 11f,
                paint
            )
            session.y += 16f
        }
        session.y += 10f
    }

    /**
     * Daftar Aturan Infaq Aktif & Jadwal Transaksi Berulang.
     */
    fun drawRulesAndRecurringSection(
        session: FinancialPdfGenerator.PdfPageSession,
        state: AmanahLedgerUiState,
        sectionTitle: String,
        emeraldDark: Int,
        emeraldPrimary: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int
    ) {
        drawSectionTitle(session, sectionTitle, emeraldDark)
        val paint = session.paint
        val accountMap = state.accounts.associateBy { it.id }

        // A. Aturan Infaq Otomatis
        session.ensureSpace(24f)
        paint.color = emeraldPrimary
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        session.canvas.drawText("Aturan Pemotongan Infaq Otomatis (${state.rules.size} Aturan):", 32f, session.y, paint)
        session.y += 12f

        if (state.rules.isEmpty()) {
            paint.color = textMuted
            paint.textSize = 8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            session.canvas.drawText("Tidak ada aturan infaq khusus yang dikonfigurasi.", 40f, session.y + 10f, paint)
            session.y += 18f
        } else {
            for ((idx, rule) in state.rules.withIndex()) {
                val rateLabel = when (rule.calculationType) {
                    InfaqCalculationType.FLAT -> "Rp ${FinancialPdfGenerator.formatRp(rule.fixedAmount)}"
                    InfaqCalculationType.ROUND_UP -> "Kelipatan Rp ${FinancialPdfGenerator.formatRp(rule.roundUpStep)}"
                    else -> String.format(Locale.forLanguageTag("id-ID"), "%.1f%%", rule.rate * 100.0)
                }
                val bonusFlags = buildList {
                    if (rule.enableFridayMultiplier) add("Berkah Jumat")
                    if (rule.enableRamadanMultiplier) add("2x Ramadhan")
                }.joinToString(", ").ifBlank { "Standar" }
                val lineText = "• ${rule.title} (${rule.targetCategory.displayName}) — ${rule.calculationType.displayName}: $rateLabel [$bonusFlags]"
                paint.textSize = 7.8f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                val wrapped = FinancialPdfGenerator.wrapText(lineText, paint, 515f)
                val h = wrapped.size * 10.5f + 4f
                session.ensureSpace(h)
                paint.color = if (idx % 2 == 0) bgLight else Color.WHITE
                session.canvas.drawRect(RectF(32f, session.y, 563f, session.y + h), paint)
                paint.color = textDark
                for ((i, l) in wrapped.withIndex()) {
                    session.canvas.drawText(l, 38f, session.y + 10f + (i * 10.5f), paint)
                }
                session.y += h
            }
            session.y += 8f
        }

        // B. Jadwal Transaksi Berulang
        session.ensureSpace(24f)
        paint.color = emeraldPrimary
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        session.canvas.drawText("Jadwal Transaksi Berulang (${state.recurringTransactions.size} Jadwal):", 32f, session.y, paint)
        session.y += 12f

        if (state.recurringTransactions.isEmpty()) {
            paint.color = textMuted
            paint.textSize = 8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            session.canvas.drawText("Belum ada jadwal transaksi otomatis yang terdaftar.", 40f, session.y + 10f, paint)
            session.y += 18f
        } else {
            for ((idx, rec) in state.recurringTransactions.withIndex()) {
                val catName = accountMap[rec.categoryAccountId]?.name ?: rec.categoryAccountId
                val statusStr = if (rec.isActive) "Aktif" else "Nonaktif"
                val lineText = "• ${rec.title} (${rec.frequency.label}, $statusStr) — Rp ${FinancialPdfGenerator.formatRp(rec.amount)} [$catName] • Berikutnya: ${AmanahFormatters.formatDateSlash(rec.nextDueDate)}"
                paint.textSize = 7.8f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                val wrapped = FinancialPdfGenerator.wrapText(lineText, paint, 515f)
                val h = wrapped.size * 10.5f + 4f
                session.ensureSpace(h)
                paint.color = if (idx % 2 == 0) bgLight else Color.WHITE
                session.canvas.drawRect(RectF(32f, session.y, 563f, session.y + h), paint)
                paint.color = textDark
                for ((i, l) in wrapped.withIndex()) {
                    session.canvas.drawText(l, 38f, session.y + 10f + (i * 10.5f), paint)
                }
                session.y += h
            }
            session.y += 10f
        }
    }

    /**
     * Catatan Penutup / Tanda Tangan Kustom dari Redaksi Pengguna (bila diisi).
     */
    fun drawClosingNoteSection(
        session: FinancialPdfGenerator.PdfPageSession,
        editorialConfig: PdfEditorialConfig,
        emeraldDark: Int,
        textDark: Int,
        bgLight: Int
    ) {
        val note = editorialConfig.closingNote.trim()
        if (note.isEmpty()) return

        val paint = session.paint
        paint.textSize = 8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val wrapped = FinancialPdfGenerator.wrapText(note, paint, 505f)
        val boxH = (wrapped.size * 11.5f) + 28f
        session.ensureSpace(boxH + 8f)

        paint.color = bgLight
        session.canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + boxH), 6f, 6f, paint)
        paint.color = emeraldDark
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        session.canvas.drawText("Catatan / Keterangan Tambahan:", 42f, session.y + 15f, paint)

        paint.color = textDark
        paint.textSize = 8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        var cy = session.y + 28f
        for (line in wrapped) {
            session.canvas.drawText(line, 42f, cy, paint)
            cy += 11.5f
        }
        session.y += boxH + 10f
    }

    /**
     * Rincian Ekstensi Zakat Komoditas & Aset: Perak Fisik, Pertanian (Zira'ah),
     * Peternakan (An'am), Tambang (Ma'din 2,5%), Sewa Produktif (Mustaghallat),
     * serta tabel Riwayat Multi-Entri tersimpan.
     */
    fun drawZakatCommoditiesSection(
        session: FinancialPdfGenerator.PdfPageSession,
        state: AmanahLedgerUiState,
        sectionTitle: String,
        emeraldDark: Int,
        emeraldPrimary: Int,
        goldAccent: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int
    ) {
        val c = state.zakatCommodities
        val cfg = state.zakatReserveAutoConfig
        val goldPrice = state.goldPricePerGram
        val silverPrice = cfg.silverPricePerGram
        val silverVal = c.physicalSilverValue(silverPrice)
        val standaloneTotal = c.totalStandaloneCommodityZakat(goldPrice)
        val hasAnyData = silverVal > 0.0 ||
            c.agriculture.harvestWeightKg > 0.0 ||
            c.livestock.goatCount > 0 || c.livestock.cattleCount > 0 || c.livestock.camelCount > 0 ||
            c.mining.extractedValueRupiah > 0.0 ||
            c.mustaghallat.annualGrossRentalIncome > 0.0 ||
            c.savedEntries.isNotEmpty()

        drawSectionTitle(session, sectionTitle, emeraldDark)
        val paint = session.paint

        if (!hasAnyData) {
            session.ensureSpace(26f)
            paint.color = textMuted
            paint.textSize = 8.2f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            session.canvas.drawText(
                "Belum ada data perak fisik, pertanian, peternakan, tambang, atau properti sewa produktif.",
                40f, session.y + 10f, paint
            )
            session.y += 22f
            return
        }

        paint.textSize = 7.8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val maxW = 502f
        val agri = c.agriculture
        val ls = c.livestock
        val mn = c.mining
        val ms = c.mustaghallat

        data class ComLine(val lines: List<String>, val color: Int, val bold: Boolean)
        val rows = listOf(
            ComLine(
                FinancialPdfGenerator.wrapText(
                    "• Perak Fisik (${c.physicalSilverWeightGrams}g @ Rp ${FinancialPdfGenerator.formatRp(silverPrice)}/g): Rp ${FinancialPdfGenerator.formatRp(silverVal)} [${if (cfg.includePhysicalSilverInMaal) "Masuk Harta Maal - Bebas Hitung Ganda" else "Dikecualikan"}]",
                    paint, maxW
                ),
                if (silverVal > 0.0) emeraldDark else textMuted,
                silverVal > 0.0
            ),
            ComLine(
                FinancialPdfGenerator.wrapText(
                    "• Pertanian / Zira'ah (${agri.cropType.displayName}, ${agri.harvestWeightKg} kg, ${agri.irrigationType.displayName}): ${if (agri.isObligatory) "Zakat ${agri.zakatWeightKg} kg = Rp ${FinancialPdfGenerator.formatRp(agri.zakatRupiah)}" else "Belum Nisab (${agri.nisabKg.toInt()} kg)"} [${if (cfg.includeAgricultureInTarget) "Tersambung" else "Terpisah"}]",
                    paint, maxW
                ),
                if (agri.isObligatory) goldAccent else textDark,
                agri.isObligatory
            ),
            ComLine(
                FinancialPdfGenerator.wrapText(
                    "• Peternakan / An'am (${ls.goatCount}K / ${ls.cattleCount}S / ${ls.camelCount}U, Haul: ${if (ls.isHaulFulfilled) "Genap" else "Belum"}): Est. Rp ${FinancialPdfGenerator.formatRp(ls.totalEstimatedZakatRupiah)} [${if (cfg.includeLivestockInTarget) "Tersambung" else "Terpisah"}]",
                    paint, maxW
                ),
                if (ls.isAnyObligatory) goldAccent else textDark,
                ls.isAnyObligatory
            ),
            ComLine(
                FinancialPdfGenerator.wrapText(
                    "• Tambang / Ma'din 2,5% (${mn.mineralSourceName}, ${if (mn.isNetOfExtractionCost) "Neto" else "Bruto"} Rp ${FinancialPdfGenerator.formatRp(mn.taxableBase)}): Rp ${FinancialPdfGenerator.formatRp(mn.zakatAmount(goldPrice))} [${if (cfg.includeMiningInTarget) "Tersambung" else "Terpisah"}]",
                    paint, maxW
                ),
                if (mn.isObligatory(goldPrice)) emeraldPrimary else textDark,
                mn.isObligatory(goldPrice)
            ),
            ComLine(
                FinancialPdfGenerator.wrapText(
                    "• Sewa Produktif / Mustaghallat (${ms.assetName}, ${ms.method.displayName}, Dasar Rp ${FinancialPdfGenerator.formatRp(ms.taxableBase)}): Rp ${FinancialPdfGenerator.formatRp(ms.zakatAmount(goldPrice))} [${if (cfg.includeMustaghallatInTarget) "Tersambung" else "Terpisah"}]",
                    paint, maxW
                ),
                if (ms.isObligatory(goldPrice)) emeraldPrimary else textDark,
                ms.isObligatory(goldPrice)
            ),
            ComLine(
                FinancialPdfGenerator.wrapText(
                    "Total Zakat Komoditas Aktif: Rp ${FinancialPdfGenerator.formatRp(standaloneTotal)} | Terhubung ke Rekening Zakat Wajib: Rp ${FinancialPdfGenerator.formatRp(state.zakatMaalAutoSummary.commoditiesMandatoryZakat)}",
                    paint, maxW
                ),
                emeraldDark,
                true
            )
        )

        val boxH = rows.sumOf { it.lines.size * 11.5 + 3.0 }.toFloat() + 16f
        session.ensureSpace(boxH + 8f)
        paint.color = bgLight
        session.canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + boxH), 6f, 6f, paint)
        var lineY = session.y + 15f
        for (item in rows) {
            paint.color = item.color
            paint.typeface = Typeface.create(Typeface.DEFAULT, if (item.bold) Typeface.BOLD else Typeface.NORMAL)
            for (l in item.lines) {
                session.canvas.drawText(l, 42f, lineY, paint)
                lineY += 11.5f
            }
            lineY += 3f
        }
        session.y += boxH + 10f

        if (c.savedEntries.isNotEmpty()) {
            fun drawHistoryHeader(cv: Canvas, topY: Float): Float {
                paint.color = emeraldPrimary
                cv.drawRoundRect(RectF(32f, topY, 563f, topY + 18f), 4f, 4f, paint)
                paint.color = Color.WHITE
                paint.textSize = 7.6f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                cv.drawText("Kategori", 38f, topY + 12f, paint)
                cv.drawText("Entri Komoditas", 125f, topY + 12f, paint)
                cv.drawText("Rincian", 250f, topY + 12f, paint)
                cv.drawText("Status", 425f, topY + 12f, paint)
                cv.drawText("Nominal (Rp)", 480f, topY + 12f, paint)
                return topY + 21f
            }

            session.ensureSpace(34f)
            paint.color = emeraldDark
            paint.textSize = 8.4f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            session.canvas.drawText(
                "Riwayat Multi-Entri Komoditas (${c.savedEntries.size} entri • Belum Lunas: Rp ${FinancialPdfGenerator.formatRp(c.savedHistoryUnpaidTotal())})",
                32f, session.y + 6f, paint
            )
            session.y += 14f
            session.y = drawHistoryHeader(session.canvas, session.y)

            for ((idx, entry) in c.savedEntries.withIndex()) {
                paint.textSize = 7.2f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                val titleLines = FinancialPdfGenerator.wrapText(entry.title, paint, 118f)
                val nisabAuditLine = buildList {
                    if (entry.nisabStatusLabel.isNotBlank()) add(entry.nisabStatusLabel)
                    entry.nisabThresholdRupiah?.let { add("Nisab Rp ${FinancialPdfGenerator.formatRp(it)}") }
                    if (entry.rateLabel.isNotBlank()) add(entry.rateLabel)
                }.joinToString(" • ")
                val combinedDetail = if (nisabAuditLine.isNotBlank()) "${entry.detailSummary} | $nisabAuditLine" else entry.detailSummary
                val detailLines = FinancialPdfGenerator.wrapText(combinedDetail, paint, 168f)
                val rowH = 14f + (maxOf(titleLines.size, detailLines.size) - 1) * 10f + 4f
                session.ensureSpace(rowH) { cv, topY -> drawHistoryHeader(cv, topY) }

                paint.color = if (idx % 2 == 0) bgLight else Color.WHITE
                session.canvas.drawRect(RectF(32f, session.y, 563f, session.y + rowH), paint)

                paint.color = emeraldDark
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                session.canvas.drawText(entry.category.displayName.take(15), 38f, session.y + 10.5f, paint)

                paint.color = textDark
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                for ((i, l) in titleLines.withIndex()) {
                    session.canvas.drawText(l, 125f, session.y + 10.5f + (i * 10f), paint)
                }
                for ((i, l) in detailLines.withIndex()) {
                    session.canvas.drawText(l, 250f, session.y + 10.5f + (i * 10f), paint)
                }

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.color = if (entry.isPaid) emeraldPrimary else goldAccent
                session.canvas.drawText(if (entry.isPaid) "Lunas" else "Belum", 425f, session.y + 10.5f, paint)
                paint.color = textDark
                session.canvas.drawText(FinancialPdfGenerator.formatRp(entry.amountRupiah), 480f, session.y + 10.5f, paint)
                session.y += rowH
            }
            session.y += 10f
        }
    }

    /**
     * Rincian Isolasi Virtual Infaq Vault per Bulan Hijriyah (`HijriVaultMonthTracker`).
     * Memudahkan audit sisa penunaian per bulan lintas-bulan (mis. melunasi Rabiul Akhir di bulan Rajab).
     */
    fun drawHijriVaultMonthlyBreakdownSection(
        session: FinancialPdfGenerator.PdfPageSession,
        state: AmanahLedgerUiState,
        sectionTitle: String,
        emeraldDark: Int,
        emeraldPrimary: Int,
        goldAccent: Int,
        coralRed: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int
    ) {
        val buckets = HijriVaultMonthTracker.computeBuckets(
            journalEntries = state.journalEntries,
            distributions = state.infaqDistributions
        )
        drawSectionTitle(session, sectionTitle, emeraldDark)
        val paint = session.paint

        if (buckets.isEmpty()) {
            session.ensureSpace(26f)
            paint.color = textMuted
            paint.textSize = 8.2f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            session.canvas.drawText("Belum ada alokasi maupun penyaluran Virtual Infaq Vault bertanggal Hijriyah.", 40f, session.y + 10f, paint)
            session.y += 22f
            return
        }

        fun drawHeader(cv: Canvas, topY: Float): Float {
            paint.color = emeraldPrimary
            cv.drawRoundRect(RectF(32f, topY, 563f, topY + 18f), 4f, 4f, paint)
            paint.color = Color.WHITE
            paint.textSize = 7.8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            cv.drawText("Bulan Hijriyah", 38f, topY + 12f, paint)
            cv.drawText("Alokasi Vault (Rp)", 170f, topY + 12f, paint)
            cv.drawText("Disalurkan (Rp)", 275f, topY + 12f, paint)
            cv.drawText("Sisa (Rp)", 380f, topY + 12f, paint)
            cv.drawText("Status", 475f, topY + 12f, paint)
            return topY + 21f
        }

        session.ensureSpace(36f)
        session.y = drawHeader(session.canvas, session.y)

        var totalAlloc = 0.0
        var totalDisb = 0.0
        var totalRem = 0.0
        for ((idx, b) in buckets.withIndex()) {
            totalAlloc += b.allocatedAmount
            totalDisb += b.disbursedAmount
            totalRem += b.remainingAmount

            session.ensureSpace(17f) { cv, topY -> drawHeader(cv, topY) }
            paint.color = if (idx % 2 == 0) bgLight else Color.WHITE
            session.canvas.drawRect(RectF(32f, session.y, 563f, session.y + 16f), paint)

            paint.textSize = 7.6f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = textDark
            val tagMark = if (b.attributedPayoutCount > 0) " *" else ""
            session.canvas.drawText("${b.shortLabel}$tagMark", 38f, session.y + 11f, paint)

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            session.canvas.drawText(FinancialPdfGenerator.formatRp(b.allocatedAmount), 170f, session.y + 11f, paint)
            session.canvas.drawText(FinancialPdfGenerator.formatRp(b.disbursedAmount), 275f, session.y + 11f, paint)

            paint.color = if (b.remainingAmount > 0.5) coralRed else emeraldPrimary
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            session.canvas.drawText(FinancialPdfGenerator.formatRp(b.remainingAmount), 380f, session.y + 11f, paint)

            val statusText = when {
                b.overDisbursedAmount > 0.5 -> "Lebih Kuota"
                b.isSettled -> "Lunas"
                b.allocatedAmount > 0.0 -> "Belum Lunas"
                else -> "Penyaluran"
            }
            paint.color = when {
                b.isSettled -> emeraldPrimary
                b.overDisbursedAmount > 0.5 -> goldAccent
                else -> coralRed
            }
            session.canvas.drawText(statusText, 475f, session.y + 11f, paint)
            session.y += 16f
        }

        // Baris total
        session.ensureSpace(24f)
        paint.color = emeraldDark
        session.canvas.drawRect(RectF(32f, session.y, 563f, session.y + 17f), paint)
        paint.color = Color.WHITE
        paint.textSize = 7.6f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        session.canvas.drawText("TOTAL (${buckets.size} BULAN)", 38f, session.y + 11.5f, paint)
        session.canvas.drawText(FinancialPdfGenerator.formatRp(totalAlloc), 170f, session.y + 11.5f, paint)
        session.canvas.drawText(FinancialPdfGenerator.formatRp(totalDisb), 275f, session.y + 11.5f, paint)
        session.canvas.drawText(FinancialPdfGenerator.formatRp(totalRem), 380f, session.y + 11.5f, paint)
        session.canvas.drawText(if (totalRem <= 0.5) "Lunas" else "Sisa Aktif", 475f, session.y + 11.5f, paint)
        session.y += 22f

        paint.color = textMuted
        paint.textSize = 7f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        session.canvas.drawText(
            "* Tanda bintang menunjukkan terdapat penyaluran lintas-bulan yang ditag khusus via [Periode Vault: B/T].",
            34f, session.y + 4f, paint
        )
        session.y += 14f
    }

    /**
     * Ringkasan Audit Trial Balance & Rekonsiliasi Multi-Dompet pada PDF.
     */
    fun drawReconciliationAuditSummarySection(
        session: FinancialPdfGenerator.PdfPageSession,
        state: AmanahLedgerUiState,
        sectionTitle: String,
        emeraldDark: Int,
        emeraldPrimary: Int,
        coralRed: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int
    ) {
        val report = com.example.core.audit.TrialBalanceReconciliationEngine.evaluate(
            accounts = state.accounts,
            journalEntries = state.journalEntries
        )
        drawSectionTitle(session, sectionTitle, emeraldDark)
        val paint = session.paint
        session.ensureSpace(64f)
        paint.color = bgLight
        session.canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 52f), 6f, 6f, paint)
        paint.color = if (report.isGloballyBalanced) emeraldPrimary else coralRed
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 8.4f
        session.canvas.drawText(
            "Status Integritas: ${report.summaryStatusLabel} (${report.totalEntriesChecked} Jurnal)",
            42f, session.y + 16f, paint
        )
        paint.color = textDark
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 7.8f
        session.canvas.drawText(
            "Total Debit: Rp ${FinancialPdfGenerator.formatRp(report.totalDebit)} | Total Kredit: Rp ${FinancialPdfGenerator.formatRp(report.totalCredit)} | Selisih: Rp ${FinancialPdfGenerator.formatRp(report.globalVariance)}",
            42f, session.y + 30f, paint
        )
        paint.color = textMuted
        session.canvas.drawText(
            "Total Aset Likuid: Rp ${FinancialPdfGenerator.formatRp(report.totalLiquidAssets)} | Amanah Infaq Vault: Rp ${FinancialPdfGenerator.formatRp(report.totalInfaqVaultBalance)} | Dompet Negatif: ${report.negativeAssetCount}",
            42f, session.y + 43f, paint
        )
        session.y += 62f
    }

    /**
     * Footer kutipan ayat Al-Qur'an & Hadits Shahih Muamalah sebagai pengingat amanah.
     */
    fun drawQuranHadithQuotesFooter(
        session: FinancialPdfGenerator.PdfPageSession,
        emeraldDark: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int
    ) {
        val quran = com.example.core.grounding.QuranFinanceVersesDatabase.allVerses
            .firstOrNull { it.citation.contains("282") }
            ?: com.example.core.grounding.QuranFinanceVersesDatabase.allVerses.firstOrNull()
        val hadith = com.example.core.grounding.HadithFinanceDatabase.allHadiths.firstOrNull()
        if (quran == null && hadith == null) return

        val paint = session.paint
        paint.textSize = 7.4f
        val qText = quran?.let { "\"${it.translationId.take(210)}\" (${it.citation})" }.orEmpty()
        val hText = hadith?.let { "\"${it.translationId.take(190)}\" (${it.citation})" }.orEmpty()
        val qLines = if (qText.isNotEmpty()) FinancialPdfGenerator.wrapText(qText, paint, 505f) else emptyList()
        val hLines = if (hText.isNotEmpty()) FinancialPdfGenerator.wrapText(hText, paint, 505f) else emptyList()
        val boxH = 26f + (qLines.size + hLines.size) * 10.5f + 12f

        session.ensureSpace(boxH + 8f)
        paint.color = bgLight
        session.canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + boxH), 6f, 6f, paint)
        paint.color = emeraldDark
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 8f
        session.canvas.drawText("Landasan Syariah (Al-Qur'an & Hadits Shahih)", 42f, session.y + 15f, paint)

        var y = session.y + 27f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        paint.textSize = 7.3f
        paint.color = textDark
        qLines.forEach { line ->
            session.canvas.drawText(line, 42f, y, paint)
            y += 10.5f
        }
        if (hLines.isNotEmpty()) {
            y += 3f
            paint.color = textMuted
            hLines.forEach { line ->
                session.canvas.drawText(line, 42f, y, paint)
                y += 10.5f
            }
        }
        session.y += boxH + 10f
    }

    /**
     * Ringkasan Kewajiban Ibadah & Sosial (Fidyah, Kafarat, Wakaf Produktif, Qurban)
     * yang diekstrak dari riwayat penyaluran infaq/sosial.
     */
    fun drawIbadahObligationsSummarySection(
        session: FinancialPdfGenerator.PdfPageSession,
        state: AmanahLedgerUiState,
        sectionTitle: String,
        emeraldDark: Int,
        emeraldPrimary: Int,
        goldAccent: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int
    ) {
        val prefixes = listOf("Fidyah", "Kafarat", "Wakaf", "Qurban")
        val records = state.infaqDistributions.filter { rec ->
            prefixes.any { rec.programName.startsWith(it, ignoreCase = true) }
        }
        drawSectionTitle(session, sectionTitle, emeraldDark)
        val paint = session.paint

        val grouped = prefixes.map { key ->
            val items = records.filter { it.programName.startsWith(key, ignoreCase = true) }
            Triple(key, items.size, items.sumOf { it.amount })
        }
        val grandTotal = grouped.sumOf { it.third }

        // Header bar
        session.ensureSpace(24f)
        paint.color = emeraldPrimary
        session.canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 18f), 4f, 4f, paint)
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 7.8f
        session.canvas.drawText("Kategori Ibadah / Sosial", 40f, session.y + 12f, paint)
        session.canvas.drawText("Jumlah Catatan", 250f, session.y + 12f, paint)
        session.canvas.drawText("Total Nilai (Rp)", 370f, session.y + 12f, paint)
        session.canvas.drawText("Status", 495f, session.y + 12f, paint)
        session.y += 20f

        grouped.forEachIndexed { idx, (label, count, total) ->
            session.ensureSpace(17f)
            paint.color = if (idx % 2 == 0) bgLight else Color.WHITE
            session.canvas.drawRect(RectF(32f, session.y, 563f, session.y + 16f), paint)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = textDark
            paint.textSize = 7.8f
            session.canvas.drawText(label, 40f, session.y + 11f, paint)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.color = textMuted
            session.canvas.drawText("$count penyaluran", 250f, session.y + 11f, paint)
            paint.color = if (total > 0.0) emeraldDark else textMuted
            paint.typeface = Typeface.create(Typeface.DEFAULT, if (total > 0.0) Typeface.BOLD else Typeface.NORMAL)
            session.canvas.drawText("Rp ${FinancialPdfGenerator.formatRp(total)}", 370f, session.y + 11f, paint)
            paint.color = if (count > 0) emeraldPrimary else textMuted
            paint.textSize = 7.3f
            session.canvas.drawText(if (count > 0) "Tercatat" else "Belum Ada", 495f, session.y + 11f, paint)
            session.y += 16f
        }

        // Total row
        session.ensureSpace(22f)
        paint.color = goldAccent
        session.canvas.drawLine(32f, session.y + 1f, 563f, session.y + 1f, paint)
        paint.color = bgLight
        session.canvas.drawRect(RectF(32f, session.y + 2f, 563f, session.y + 18f), paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 8f
        paint.color = emeraldDark
        session.canvas.drawText("TOTAL KEWAJIBAN IBADAH & SOSIAL", 40f, session.y + 13f, paint)
        session.canvas.drawText("${records.size} catatan", 250f, session.y + 13f, paint)
        session.canvas.drawText("Rp ${FinancialPdfGenerator.formatRp(grandTotal)}", 370f, session.y + 13f, paint)
        session.y += 28f
    }

    /**
     * Ringkasan Dompet Multi-Mata Uang (Valas) beserta kurs editable ke IDR dan total likuiditas IDR.
     */
    fun drawMultiCurrencyWalletsSection(
        session: FinancialPdfGenerator.PdfPageSession,
        state: AmanahLedgerUiState,
        sectionTitle: String,
        emeraldDark: Int,
        emeraldPrimary: Int,
        textDark: Int,
        textMuted: Int,
        bgLight: Int
    ) {
        val cfg = state.walletCurrencyConfig
        val foreignWallets = state.wallets.filter { cfg.isForeignCurrency(it.id) }
        drawSectionTitle(session, sectionTitle, emeraldDark)
        val paint = session.paint

        if (foreignWallets.isEmpty()) {
            session.ensureSpace(28f)
            paint.color = bgLight
            session.canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 22f), 4f, 4f, paint)
            paint.color = textMuted
            paint.textSize = 7.8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            val totalIdr = state.wallets.sumOf { cfg.toIdrEquivalent(it.id, state.getWalletBalance(it.id)) }
            session.canvas.drawText(
                "Seluruh ${state.wallets.size} dompet saat ini menggunakan mata uang IDR • Total Likuiditas: Rp ${FinancialPdfGenerator.formatRp(totalIdr)}",
                42f, session.y + 14f, paint
            )
            session.y += 30f
            return
        }

        session.ensureSpace(24f)
        paint.color = emeraldPrimary
        session.canvas.drawRoundRect(RectF(32f, session.y, 563f, session.y + 18f), 4f, 4f, paint)
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 7.6f
        session.canvas.drawText("Dompet Valas", 40f, session.y + 12f, paint)
        session.canvas.drawText("Valuta", 185f, session.y + 12f, paint)
        session.canvas.drawText("Saldo Asli", 235f, session.y + 12f, paint)
        session.canvas.drawText("Kurs ke IDR", 345f, session.y + 12f, paint)
        session.canvas.drawText("Ekuivalen IDR", 455f, session.y + 12f, paint)
        session.y += 20f

        var foreignIdrTotal = 0.0
        foreignWallets.forEachIndexed { idx, wallet ->
            session.ensureSpace(17f)
            val rate = cfg.getForWallet(wallet.id)
            val nativeBal = state.getWalletBalance(wallet.id)
            val idrEq = cfg.toIdrEquivalent(wallet.id, nativeBal)
            foreignIdrTotal += idrEq

            paint.color = if (idx % 2 == 0) bgLight else Color.WHITE
            session.canvas.drawRect(RectF(32f, session.y, 563f, session.y + 16f), paint)
            paint.textSize = 7.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = textDark
            session.canvas.drawText(wallet.name.take(26), 40f, session.y + 11f, paint)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.color = textMuted
            session.canvas.drawText(rate.currencyCode, 185f, session.y + 11f, paint)
            paint.color = textDark
            session.canvas.drawText(cfg.formatNativeAmount(wallet.id, nativeBal), 235f, session.y + 11f, paint)
            paint.color = textMuted
            session.canvas.drawText("Rp ${FinancialPdfGenerator.formatRp(rate.rateToIdr)}", 345f, session.y + 11f, paint)
            paint.color = emeraldDark
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            session.canvas.drawText("Rp ${FinancialPdfGenerator.formatRp(idrEq)}", 455f, session.y + 11f, paint)
            session.y += 16f
        }

        val grandIdrTotal = state.wallets.sumOf { cfg.toIdrEquivalent(it.id, state.getWalletBalance(it.id)) }
        session.ensureSpace(26f)
        paint.color = bgLight
        session.canvas.drawRoundRect(RectF(32f, session.y + 2f, 563f, session.y + 22f), 4f, 4f, paint)
        paint.textSize = 7.7f
        paint.color = emeraldDark
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        session.canvas.drawText(
            "Subtotal Valas (${foreignWallets.size} dompet): Rp ${FinancialPdfGenerator.formatRp(foreignIdrTotal)}  |  Total Likuiditas IDR: Rp ${FinancialPdfGenerator.formatRp(grandIdrTotal)}",
            40f, session.y + 15f, paint
        )
        session.y += 30f
    }
}
