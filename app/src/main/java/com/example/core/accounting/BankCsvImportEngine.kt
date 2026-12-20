package com.example.core.accounting

import com.example.core.calendar.HijriCalendarEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class CsvColumnMapping(
    val dateColumn: Int = 0,
    val descriptionColumn: Int = 1,
    val amountColumn: Int = 2,
    val debitColumn: Int = -1,
    val creditColumn: Int = -1,
    val typeColumn: Int = -1,
    val hasHeaderRow: Boolean = true
)

data class ParsedCsvTransactionRow(
    val rowIndex: Int,
    val date: Date,
    val description: String,
    val amount: Double,
    val isIncome: Boolean,
    val categoryAccountId: String,
    val selected: Boolean = true,
    val rawLine: String = ""
)

data class CsvParseResult(
    val delimiter: Char,
    val headers: List<String>,
    val rawRows: List<List<String>>,
    val mapping: CsvColumnMapping,
    val parsedRows: List<ParsedCsvTransactionRow>,
    val skippedRowCount: Int
)

object BankCsvImportEngine {

    fun parseCsvContent(
        csvContent: String,
        overrideMapping: CsvColumnMapping? = null
    ): CsvParseResult {
        val rawLines = csvContent
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .lines()
            .filter { it.isNotBlank() }

        if (rawLines.isEmpty()) {
            return CsvParseResult(',', emptyList(), emptyList(), CsvColumnMapping(), emptyList(), 0)
        }

        val delimiter = detectDelimiter(rawLines.take(5))
        val tokenized = rawLines.map { splitCsvLine(it, delimiter) }.filter { it.size >= 2 }
        if (tokenized.isEmpty()) {
            return CsvParseResult(delimiter, emptyList(), emptyList(), CsvColumnMapping(), emptyList(), rawLines.size)
        }

        val firstRow = tokenized.first()
        val detectedHasHeader = looksLikeHeader(firstRow)
        val headers = if (detectedHasHeader) {
            firstRow.mapIndexed { idx, col -> col.ifBlank { "Kolom ${idx + 1}" } }
        } else {
            firstRow.indices.map { "Kolom ${it + 1}" }
        }

        val mapping = overrideMapping ?: detectColumnMapping(headers, detectedHasHeader)
        val dataStartIdx = if (mapping.hasHeaderRow && tokenized.size > 1) 1 else 0
        val dataRows = tokenized.drop(dataStartIdx)

        val parsed = mutableListOf<ParsedCsvTransactionRow>()
        var skipped = 0

        dataRows.forEachIndexed { idx, cols ->
            val dateVal = parseFlexibleDate(cols.getOrNull(mapping.dateColumn).orEmpty())
            val descVal = cols.getOrNull(mapping.descriptionColumn)?.trim().orEmpty()

            val (amount, isIncome) = resolveAmountAndDirection(cols, mapping)
            if (dateVal != null && amount > 0.0 && descVal.isNotBlank()) {
                val guessedCategory = guessCategoryAccount(descVal, isIncome)
                parsed.add(
                    ParsedCsvTransactionRow(
                        rowIndex = idx + 1,
                        date = dateVal,
                        description = descVal.take(120),
                        amount = amount,
                        isIncome = isIncome,
                        categoryAccountId = guessedCategory,
                        selected = true,
                        rawLine = rawLines.getOrNull(dataStartIdx + idx).orEmpty()
                    )
                )
            } else {
                skipped++
            }
        }

        return CsvParseResult(
            delimiter = delimiter,
            headers = headers,
            rawRows = dataRows,
            mapping = mapping,
            parsedRows = parsed,
            skippedRowCount = skipped
        )
    }

    fun buildJournalEntries(
        rows: List<ParsedCsvTransactionRow>,
        walletAccountId: String,
        hijriOffsetDays: Int = 0,
        defaultIncomeInfaqRate: Double = 0.05
    ): List<JournalEntry> {
        return rows.filter { it.selected && it.amount > 0.0 }.map { row ->
            val hijri = HijriCalendarEngine.fromGregorian(row.date, manualOffsetDays = hijriOffsetDays)
            val lines = mutableListOf<JournalLine>()
            if (row.isIncome) {
                lines.add(JournalLine(accountId = walletAccountId, debit = row.amount, credit = 0.0))
                lines.add(JournalLine(accountId = row.categoryAccountId, debit = 0.0, credit = row.amount))
                val infaqAmt = kotlin.math.round(row.amount * defaultIncomeInfaqRate.coerceIn(0.0, 1.0))
                if (infaqAmt >= 1.0) {
                    lines.add(JournalLine(accountId = "acc_disbursed", debit = infaqAmt, credit = 0.0))
                    lines.add(JournalLine(accountId = "acc_vault", debit = 0.0, credit = infaqAmt))
                }
            } else {
                lines.add(JournalLine(accountId = row.categoryAccountId, debit = row.amount, credit = 0.0))
                lines.add(JournalLine(accountId = walletAccountId, debit = 0.0, credit = row.amount))
            }

            JournalEntry(
                id = "j_csv_${UUID.randomUUID().toString().take(8)}",
                gregorianDate = row.date,
                hijriYear = hijri.year,
                hijriMonth = hijri.month,
                hijriDay = hijri.day,
                description = "[CSV] ${row.description}",
                transactionType = if (row.isIncome) "INFLOW" else "EXPENSE",
                lines = lines
            )
        }
    }

    private fun detectDelimiter(sampleLines: List<String>): Char {
        val candidates = listOf(';', ',', '\t')
        return candidates.maxByOrNull { delim ->
            sampleLines.sumOf { line -> splitCsvLine(line, delim).size }
        } ?: ','
    }

    internal fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString().trim())
        return result
    }

    private fun looksLikeHeader(cols: List<String>): Boolean {
        val keywords = listOf("tanggal", "tgl", "date", "keterangan", "uraian", "deskripsi", "description", "memo", "nominal", "jumlah", "amount", "debit", "kredit", "credit", "saldo", "tipe", "type")
        val joined = cols.joinToString(" ").lowercase(Locale.US)
        return keywords.any { joined.contains(it) }
    }

    internal fun detectColumnMapping(headers: List<String>, hasHeader: Boolean): CsvColumnMapping {
        if (!hasHeader) {
            return CsvColumnMapping(
                dateColumn = 0,
                descriptionColumn = 1.coerceAtMost(headers.lastIndex),
                amountColumn = 2.coerceAtMost(headers.lastIndex),
                hasHeaderRow = false
            )
        }
        val lowerHeaders = headers.map { it.lowercase(Locale.US) }
        val dateIdx = lowerHeaders.indexOfFirst {
            it.contains("tanggal") || it.contains("tgl") || it.contains("date") || it.contains("waktu")
        }.takeIf { it >= 0 } ?: 0

        val descIdx = lowerHeaders.indexOfFirst {
            it.contains("keterangan") || it.contains("uraian") || it.contains("deskripsi") ||
                it.contains("description") || it.contains("catatan") || it.contains("merchant") || it.contains("memo")
        }.takeIf { it >= 0 } ?: (if (dateIdx == 0 && headers.size > 1) 1 else 0)

        val debitIdx = lowerHeaders.indexOfFirst { it.contains("debit") || it.contains("keluar") || it.contains("out") }
        val creditIdx = lowerHeaders.indexOfFirst { it.contains("kredit") || it.contains("credit") || it.contains("masuk") || it.contains("inflow") }
        val amountIdx = lowerHeaders.indexOfFirst {
            it.contains("nominal") || it.contains("jumlah") || it.contains("amount") || it.contains("nilai") || it.contains("mutasi")
        }.takeIf { it >= 0 } ?: (headers.indices.lastOrNull { it != dateIdx && it != descIdx } ?: 2)

        val typeIdx = lowerHeaders.indexOfFirst {
            it.contains("tipe") || it.contains("type") || it == "db/cr" || it == "dr/cr" || it.contains("jenis")
        }

        return CsvColumnMapping(
            dateColumn = dateIdx,
            descriptionColumn = descIdx,
            amountColumn = amountIdx,
            debitColumn = debitIdx,
            creditColumn = creditIdx,
            typeColumn = typeIdx,
            hasHeaderRow = true
        )
    }

    private fun resolveAmountAndDirection(cols: List<String>, mapping: CsvColumnMapping): Pair<Double, Boolean> {
        if (mapping.debitColumn >= 0 && mapping.creditColumn >= 0) {
            val debitVal = parseMonetaryValue(cols.getOrNull(mapping.debitColumn).orEmpty())
            val creditVal = parseMonetaryValue(cols.getOrNull(mapping.creditColumn).orEmpty())
            if (creditVal > 0.0 && debitVal <= 0.0) return creditVal to true
            if (debitVal > 0.0) return debitVal to false
        }

        val rawAmountStr = cols.getOrNull(mapping.amountColumn).orEmpty()
        val signedVal = parseSignedMonetaryValue(rawAmountStr)
        val typeHint = cols.getOrNull(mapping.typeColumn)?.lowercase(Locale.US).orEmpty()

        val isIncome = when {
            typeHint.contains("cr") || typeHint.contains("kredit") || typeHint.contains("masuk") || typeHint.contains("in") -> true
            typeHint.contains("db") || typeHint.contains("dr") || typeHint.contains("debit") || typeHint.contains("keluar") || typeHint.contains("out") -> false
            signedVal > 0.0 && rawAmountStr.trim().startsWith("+") -> true
            signedVal < 0.0 -> false
            else -> false // Default pengeluaran untuk mutasi tanpa tanda agar aman
        }

        return abs(signedVal) to isIncome
    }

    internal fun parseMonetaryValue(raw: String): Double {
        return abs(parseSignedMonetaryValue(raw))
    }

    internal fun parseSignedMonetaryValue(raw: String): Double {
        var cleaned = raw.trim()
            .replace("Rp", "", ignoreCase = true)
            .replace("IDR", "", ignoreCase = true)
            .replace(" ", "")
        if (cleaned.isBlank() || cleaned == "-") return 0.0

        val isNegative = cleaned.startsWith("-") || (cleaned.startsWith("(") && cleaned.endsWith(")"))
        cleaned = cleaned.trim('+', '-', '(', ')')

        // Deteksi format desimal .00 atau ,00 di akhir
        val dotDecimal = Regex("""^[\d,]+(\.\d{1,2})$""").matches(cleaned)
        val commaDecimal = Regex("""^[\d.]+(,\d{1,2})$""").matches(cleaned)

        val normalized = when {
            dotDecimal -> cleaned.replace(",", "")
            commaDecimal -> cleaned.replace(".", "").replace(",", ".")
            else -> cleaned.replace(".", "").replace(",", "")
        }

        val parsed = normalized.toDoubleOrNull() ?: 0.0
        return if (isNegative) -parsed else parsed
    }

    internal fun parseFlexibleDate(raw: String): Date? {
        val text = raw.trim().substringBefore(" ")
        if (text.isBlank()) return null
        val formats = listOf(
            "dd/MM/yyyy", "dd-MM-yyyy", "yyyy-MM-dd", "yyyy/MM/dd",
            "dd/MM/yy", "dd-MM-yy", "MM/dd/yyyy", "d/M/yyyy"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val date = sdf.parse(text)
                if (date != null) return date
            } catch (_: Exception) {
            }
        }
        return null
    }

    internal fun guessCategoryAccount(description: String, isIncome: Boolean): String {
        val lower = description.lowercase(Locale.forLanguageTag("id-ID"))
        if (isIncome) {
            return when {
                listOf("gaji", "payroll", "salary", "tunjangan", "honor", "fee").any { lower.contains(it) } -> "acc_salary"
                listOf("hadiah", "hibah", "bonus", "reward", "cashback", "transfer masuk").any { lower.contains(it) } -> "acc_gift"
                else -> "acc_trade"
            }
        }
        return when {
            listOf("bbm", "spbu", "pertamina", "shell", "grab", "gojek", "tol", "parkir", "kereta", "tiket").any { lower.contains(it) } -> "acc_transport"
            listOf("pln", "listrik", "pdam", "air", "telkom", "indihome", "pulsa", "paket data", "internet").any { lower.contains(it) } -> "acc_utilities"
            listOf("apotek", "klinik", "rs ", "rumah sakit", "dokter", "obat", "bpjs").any { lower.contains(it) } -> "acc_health"
            listOf("sekolah", "spp", "kampus", "buku", "kursus").any { lower.contains(it) } -> "acc_education"
            listOf("infaq", "zakat", "sedekah", "baznas", "masjid", "qris masjid").any { lower.contains(it) } -> "acc_disbursed"
            else -> "acc_living"
        }
    }
}
