package com.example.core.sync

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.core.util.AmanahFormatters
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generator laporan PDF & CSV khusus Buku Kas Keluarga Bersama (termasuk anggaran bulanan,
 * target tabungan bersama, kontribusi anggota, dan status persetujuan transaksi).
 */
object FamilyLedgerExporter {

    private fun csvEscape(value: String): String {
        val sanitized = value.replace("\"", "\"\"")
        return if (sanitized.contains(",") || sanitized.contains("\"") || sanitized.contains("\n")) {
            "\"$sanitized\""
        } else sanitized
    }

    fun generateCsv(
        group: FamilyLedgerGroup,
        entries: List<FamilySharedEntry>,
        goals: List<FamilySharedGoal>,
        generatedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.forLanguageTag("id-ID"))
        val activeEntries = entries.filter { !it.isRejected }
        val budgetSummary = FamilyLedgerManager.computeMonthlyBudgetSummary(activeEntries, group.monthlyBudgetIdr)

        return buildString {
            appendLine("LAPORAN KAS KELUARGA BERSAMA - INFAQAN SYARIAH")
            appendLine("Nama Grup,${csvEscape(group.name)}")
            appendLine("Pengurus,${csvEscape(group.ownerName)}")
            appendLine("Kode Undangan,${csvEscape(group.inviteCode)}")
            appendLine("Tanggal Cetak,${csvEscape(dateFmt.format(Date(generatedAtMillis)))}")
            appendLine("Anggaran Bulanan (IDR),${budgetSummary.monthlyBudgetIdr.toLong()}")
            appendLine("Terpakai Bulan Ini (IDR),${budgetSummary.spentThisMonthIdr.toLong()}")
            appendLine("Sisa Anggaran (IDR),${budgetSummary.remainingIdr.toLong()}")
            appendLine("Ambang Persetujuan Pengurus (IDR),${group.approvalThresholdIdr.toLong()}")
            appendLine()
            appendLine("TARGET TABUNGAN BERSAMA")
            appendLine("Judul,Terkumpul (IDR),Target (IDR),Progres (%),Target Hijriyah,Status")
            goals.forEach { g ->
                val pct = (g.progressRatio * 100f).toInt()
                val status = if (g.isCompleted) "Tercapai" else "Berjalan"
                appendLine(
                    listOf(
                        csvEscape(g.title),
                        g.currentAmount.toLong().toString(),
                        g.targetAmount.toLong().toString(),
                        pct.toString(),
                        csvEscape(g.targetHijri),
                        status
                    ).joinToString(",")
                )
            }
            appendLine()
            appendLine("KONTRIBUSI ANGGOTA BULAN INI")
            appendLine("Anggota,Jumlah Catatan,Pemasukan (IDR),Pengeluaran (IDR),Infaq (IDR)")
            budgetSummary.memberContributions.forEach { mc ->
                appendLine(
                    listOf(
                        csvEscape(mc.displayName),
                        mc.entryCount.toString(),
                        mc.incomeTotal.toLong().toString(),
                        mc.expenseTotal.toLong().toString(),
                        mc.infaqTotal.toLong().toString()
                    ).joinToString(",")
                )
            }
            appendLine()
            appendLine("RIWAYAT TRANSAKSI KELUARGA")
            appendLine("Tanggal Masehi,Tanggal Hijriyah,Tipe,Judul,Kategori,Anggota,Dompet,Nominal,Mata Uang,Status Persetujuan")
            entries.forEach { e ->
                appendLine(
                    listOf(
                        csvEscape(dateFmt.format(Date(e.dateMillis))),
                        csvEscape(e.hijriDateString),
                        csvEscape(e.entryType),
                        csvEscape(e.title),
                        csvEscape(e.categoryLabel),
                        csvEscape(e.authorName),
                        csvEscape(e.walletName),
                        e.amount.toLong().toString(),
                        csvEscape(e.currencyCode),
                        csvEscape(e.approvalStatus)
                    ).joinToString(",")
                )
            }
        }
    }

    fun exportAndShareCsv(
        context: Context,
        group: FamilyLedgerGroup,
        entries: List<FamilySharedEntry>,
        goals: List<FamilySharedGoal>
    ): Boolean = runCatching {
        val csv = generateCsv(group, entries, goals)
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "kas_keluarga_${System.currentTimeMillis()}.csv")
        file.writeText(csv, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Laporan CSV Kas Keluarga - ${group.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan CSV Kas Keluarga"))
        true
    }.getOrDefault(false)

    fun exportAndSharePdf(
        context: Context,
        group: FamilyLedgerGroup,
        entries: List<FamilySharedEntry>,
        goals: List<FamilySharedGoal>
    ): Boolean = runCatching {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 48f

        val emerald = Color.rgb(11, 83, 69)
        val muted = Color.rgb(90, 100, 100)
        val dark = Color.rgb(24, 30, 30)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 17f
            isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 242, 236)
            textSize = 10f
        }
        val h2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald
            textSize = 12f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dark
            textSize = 9.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 8.5f
        }

        // Header Banner
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 88f, bannerPaint)
        canvas.drawText("Laporan Kas Keluarga • ${group.name}", margin, 38f, titlePaint)
        val dateStr = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.forLanguageTag("id-ID")).format(Date())
        canvas.drawText("Pengurus: ${group.ownerName}  |  Kode: ${group.inviteCode}  |  Dicetak: $dateStr", margin, 60f, subPaint)
        y = 114f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 48f) {
                pdf.finishPage(page)
                pageNum += 1
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
        }

        val activeEntries = entries.filter { !it.isRejected }
        val summary = FamilyLedgerManager.computeMonthlyBudgetSummary(activeEntries, group.monthlyBudgetIdr)
        val totalIncome = activeEntries.filter { it.entryType == "INCOME" }.sumOf { it.amount }
        val totalExpense = activeEntries.filter { it.entryType == "EXPENSE" }.sumOf { it.amount }
        val totalInfaq = activeEntries.filter { it.entryType == "INFAQ" }.sumOf { it.amount }

        canvas.drawText("Ringkasan Keuangan & Anggaran Bulanan", margin, y, h2Paint)
        y += 18f
        canvas.drawText("• Total Pemasukan Bersama: Rp ${AmanahFormatters.formatInteger(totalIncome)}", margin, y, bodyPaint); y += 14f
        canvas.drawText("• Total Pengeluaran Bersama: Rp ${AmanahFormatters.formatInteger(totalExpense)}", margin, y, bodyPaint); y += 14f
        canvas.drawText("• Total Infaq Keluarga: Rp ${AmanahFormatters.formatInteger(totalInfaq)}", margin, y, bodyPaint); y += 14f
        canvas.drawText("• Anggaran Bulanan: Rp ${AmanahFormatters.formatInteger(summary.monthlyBudgetIdr)} | Terpakai: Rp ${AmanahFormatters.formatInteger(summary.spentThisMonthIdr)}", margin, y, bodyPaint); y += 14f
        canvas.drawText("• Ambang Persetujuan Pengurus: Rp ${AmanahFormatters.formatInteger(group.approvalThresholdIdr)}", margin, y, bodyPaint); y += 22f

        if (goals.isNotEmpty()) {
            ensureSpace(36f)
            canvas.drawText("Target Tabungan Bersama (${goals.size})", margin, y, h2Paint); y += 16f
            goals.forEach { g ->
                ensureSpace(16f)
                val pct = (g.progressRatio * 100f).toInt()
                canvas.drawText(
                    "• ${g.title}: Rp ${AmanahFormatters.formatInteger(g.currentAmount)} / Rp ${AmanahFormatters.formatInteger(g.targetAmount)} ($pct%)",
                    margin,
                    y,
                    bodyPaint
                )
                y += 14f
            }
            y += 10f
        }

        if (summary.memberContributions.isNotEmpty()) {
            ensureSpace(36f)
            canvas.drawText("Kontribusi Anggota Bulan Ini", margin, y, h2Paint); y += 16f
            summary.memberContributions.forEach { mc ->
                ensureSpace(16f)
                canvas.drawText(
                    "• ${mc.displayName} (${mc.entryCount} catatan) — Masuk: Rp ${AmanahFormatters.formatInteger(mc.incomeTotal)} | Keluar: Rp ${AmanahFormatters.formatInteger(mc.expenseTotal)} | Infaq: Rp ${AmanahFormatters.formatInteger(mc.infaqTotal)}",
                    margin,
                    y,
                    bodyPaint
                )
                y += 14f
            }
            y += 10f
        }

        ensureSpace(36f)
        canvas.drawText("Riwayat Transaksi Keluarga (${entries.size})", margin, y, h2Paint); y += 16f
        val rowDateFmt = SimpleDateFormat("dd/MM/yy", Locale.forLanguageTag("id-ID"))
        entries.take(80).forEach { e ->
            ensureSpace(22f)
            val d = rowDateFmt.format(Date(e.dateMillis))
            canvas.drawText(
                "$d • ${e.entryType} • ${e.title.take(36)} — ${e.currencyCode} ${AmanahFormatters.formatInteger(e.amount)} [${e.approvalStatus}]",
                margin,
                y,
                bodyPaint
            )
            y += 12f
            canvas.drawText(
                "   Oleh ${e.authorName} • ${e.categoryLabel} • ${e.hijriDateString}",
                margin,
                y,
                mutedPaint
            )
            y += 13f
        }

        pdf.finishPage(page)
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "kas_keluarga_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Laporan PDF Kas Keluarga - ${group.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan PDF Kas Keluarga"))
        true
    }.getOrDefault(false)
}
