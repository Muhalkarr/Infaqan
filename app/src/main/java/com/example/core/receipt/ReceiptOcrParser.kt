package com.example.core.receipt

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class ParsedReceiptOcrResult(
    val rawText: String = "",
    val merchantName: String = "",
    val detectedAmount: Double? = null,
    val referenceNumber: String = "",
    val detectedDateMillis: Long? = null,
    val suggestedCategoryAccountId: String = "acc_living",
    val confidenceNotes: String = ""
)

object ReceiptOcrParser {

    /**
     * Memindai gambar struk dari Uri Photo Picker secara on-device (tanpa mengirim data ke server).
     */
    suspend fun recognizeReceiptFromUri(context: Context, uri: Uri): ParsedReceiptOcrResult {
        val image = InputImage.fromFilePath(context, uri)
        val rawText = recognizeText(image)
        return parseReceiptText(rawText)
    }

    /**
     * Memindai gambar struk dari file lokal yang sudah tersimpan di internal storage.
     */
    suspend fun recognizeReceiptFromFile(context: Context, filePath: String): ParsedReceiptOcrResult {
        val file = File(filePath)
        val image = InputImage.fromFilePath(context, Uri.fromFile(file))
        val rawText = recognizeText(image)
        return parseReceiptText(rawText)
    }

    private suspend fun recognizeText(image: InputImage): String =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    recognizer.close()
                    if (cont.isActive) cont.resume(visionText.text)
                }
                .addOnFailureListener { e ->
                    recognizer.close()
                    if (cont.isActive) cont.resumeWithException(e)
                }
            cont.invokeOnCancellation {
                try {
                    recognizer.close()
                } catch (_: Exception) {
                }
            }
        }

    /**
     * Parser teks struk belanja/transfer Indonesia berbasis heuristik (murni Kotlin, mudah diuji di JVM).
     */
    fun parseReceiptText(rawText: String): ParsedReceiptOcrResult {
        if (rawText.isBlank()) {
            return ParsedReceiptOcrResult(confidenceNotes = "Tidak ada teks terbaca pada gambar.")
        }
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val merchant = extractMerchantName(lines)
        val amount = extractTotalAmount(lines)
        val refNo = extractReferenceNumber(lines)
        val dateMillis = extractDateMillis(lines)
        val suggestedCategory = guessExpenseCategory(rawText)

        val notes = buildList {
            if (merchant.isNotBlank()) add("Merchant: $merchant")
            if (amount != null) add("Nominal: Rp ${amount.toLong()}")
            if (refNo.isNotBlank()) add("Ref: $refNo")
        }.joinToString(" • ").ifBlank { "Teks struk dipindai (${lines.size} baris)" }

        return ParsedReceiptOcrResult(
            rawText = rawText,
            merchantName = merchant,
            detectedAmount = amount,
            referenceNumber = refNo,
            detectedDateMillis = dateMillis,
            suggestedCategoryAccountId = suggestedCategory,
            confidenceNotes = notes
        )
    }

    internal fun extractMerchantName(lines: List<String>): String {
        val noisePrefixes = listOf(
            "jl.", "jalan ", "npwp", "telp", "tlp", "fax", "struk", "nota",
            "receipt", "kasir", "tanggal", "tgl", "waktu", "selamat", "terima kasih",
            "nmid", "qris", "merchant pan", "transaksi berhasil", "pembayaran berhasil",
            "transfer berhasil", "resi", "no.", "ref", "trx", "id:", "kode", "total"
        )
        return lines.firstOrNull { line ->
            val lower = line.lowercase(Locale.forLanguageTag("id-ID"))
            val hasLetters = line.any { it.isLetter() }
            val notMostlyDigits = line.count { it.isDigit() } <= line.length / 2
            val notNoise = noisePrefixes.none { lower.startsWith(it) }
            hasLetters && notMostlyDigits && notNoise && line.length in 3..45
        } ?: ""
    }

    internal fun extractTotalAmount(lines: List<String>): Double? {
        val priorityKeywords = listOf(
            "grand total", "total bayar", "total tagihan", "total belanja",
            "jumlah bayar", "total harga", "total", "nominal", "amount", "bayar", "qris"
        )
        val ignoreKeywords = listOf(
            "kembali", "kembalian", "change", "tunai", "cash", "diskon", "hemat", "pajak", "ppn", "dpp", "qty", "no.", "ref", "npwp", "telp"
        )

        var bestPriorityAmount: Double? = null
        var bestPriorityScore = -1
        val allCandidates = mutableListOf<Double>()

        for (line in lines) {
            val lower = line.lowercase(Locale.forLanguageTag("id-ID"))
            val nums = extractMonetaryNumbers(line)
            if (nums.isEmpty()) continue
            allCandidates.addAll(nums)

            if (ignoreKeywords.any { lower.contains(it) } && !lower.contains("total")) {
                continue
            }

            val keywordScore = priorityKeywords.indexOfFirst { lower.contains(it) }
            if (keywordScore >= 0) {
                val score = priorityKeywords.size - keywordScore
                val candidate = nums.maxOrNull() ?: continue
                if (score > bestPriorityScore || (score == bestPriorityScore && candidate > (bestPriorityAmount ?: 0.0))) {
                    bestPriorityScore = score
                    bestPriorityAmount = candidate
                }
            }
        }

        if (bestPriorityAmount != null) return bestPriorityAmount

        // Fallback: ambil angka nominal masuk akal terbesar (Rp 500 .. Rp 500.000.000)
        return allCandidates
            .filter { it in 500.0..500_000_000.0 }
            .maxOrNull()
    }

    internal fun extractMonetaryNumbers(line: String): List<Double> {
        val regex = Regex("""(?:(?:rp\.?|idr)\s*)?(\d{1,3}(?:[.,]\d{3})+|\d{4,9})(?:[.,](?:\d{2}|-))?""", RegexOption.IGNORE_CASE)
        val results = mutableListOf<Double>()
        for (match in regex.findAll(line)) {
            val rawInt = match.groupValues[1]
            // Abaikan nomor seri/telepon panjang atau tahun berdiri sendiri jika tidak bertitik
            val digitsOnly = rawInt.replace(".", "").replace(",", "")
            if (digitsOnly.length in 3..9) {
                val value = digitsOnly.toDoubleOrNull()
                if (value != null && value >= 100.0 && value !in 1990.0..2099.0) {
                    results.add(value)
                }
            }
        }
        return results
    }

    internal fun extractReferenceNumber(lines: List<String>): String {
        val refRegex = Regex(
            """(?:no\.?\s*(?:ref|resi|trx|struk|invoice|inv|nota)|ref\s*(?:no)?|inv|trx|id)\s*[:#\-]?\s*([A-Z0-9\-\/]{4,24})""",
            RegexOption.IGNORE_CASE
        )
        for (line in lines) {
            val match = refRegex.find(line)
            if (match != null) {
                return match.groupValues[1].trim()
            }
        }
        return ""
    }

    private val INDONESIAN_MONTHS = mapOf(
        "jan" to 1, "januari" to 1, "january" to 1,
        "feb" to 2, "februari" to 2, "february" to 2,
        "mar" to 3, "maret" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "mei" to 5, "may" to 5,
        "jun" to 6, "juni" to 6, "june" to 6,
        "jul" to 7, "juli" to 7, "july" to 7,
        "agu" to 8, "agt" to 8, "agustus" to 8, "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "okt" to 10, "oktober" to 10, "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "des" to 12, "desember" to 12, "dec" to 12, "december" to 12
    )

    internal fun extractDateMillis(lines: List<String>): Long? {
        val patterns = listOf(
            Regex("""\b(\d{1,2})[/\-](\d{1,2})[/\-](20\d{2})\b""") to "dd/MM/yyyy",
            Regex("""\b(20\d{2})[/\-](\d{1,2})[/\-](\d{1,2})\b""") to "yyyy/MM/dd",
            Regex("""\b(\d{1,2})[/\-](\d{1,2})[/\-](\d{2})\b""") to "dd/MM/yy"
        )
        val textMonthRegex = Regex(
            """\b(\d{1,2})\s+(jan(?:uari|uary)?|feb(?:ruari|ruary)?|mar(?:et|ch)?|apr(?:il)?|mei|may|jun(?:i|e)?|jul(?:i|y)?|agu(?:stus)?|agt|aug(?:ust)?|sep(?:t|tember)?|okt(?:ober)?|oct(?:ober)?|nov(?:ember)?|des(?:ember)?|dec(?:ember)?)\s+(20\d{2})\b""",
            RegexOption.IGNORE_CASE
        )

        for (line in lines) {
            for ((regex, fmt) in patterns) {
                val m = regex.find(line) ?: continue
                val normalized = when (fmt) {
                    "dd/MM/yyyy" -> "${m.groupValues[1].padStart(2, '0')}/${m.groupValues[2].padStart(2, '0')}/${m.groupValues[3]}"
                    "yyyy/MM/dd" -> "${m.groupValues[1]}/${m.groupValues[2].padStart(2, '0')}/${m.groupValues[3].padStart(2, '0')}"
                    else -> "${m.groupValues[1].padStart(2, '0')}/${m.groupValues[2].padStart(2, '0')}/20${m.groupValues[3]}"
                }
                val parseFmt = if (fmt == "yyyy/MM/dd") "yyyy/MM/dd" else "dd/MM/yyyy"
                try {
                    val sdf = SimpleDateFormat(parseFmt, Locale.US).apply { isLenient = false }
                    val parsed = sdf.parse(normalized)
                    if (parsed != null) return parsed.time
                } catch (_: Exception) {
                }
            }

            val tm = textMonthRegex.find(line)
            if (tm != null) {
                val day = tm.groupValues[1].padStart(2, '0')
                val monthKey = tm.groupValues[2].lowercase(Locale.ROOT)
                val monthNum = INDONESIAN_MONTHS[monthKey] ?: continue
                val year = tm.groupValues[3]
                try {
                    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
                    val parsed = sdf.parse("$day/${monthNum.toString().padStart(2, '0')}/$year")
                    if (parsed != null) return parsed.time
                } catch (_: Exception) {
                }
            }
        }
        return null
    }

    internal fun guessExpenseCategory(text: String): String {
        val lower = text.lowercase(Locale.forLanguageTag("id-ID"))
        return when {
            listOf("pertamina", "shell", "bensin", "bbm", "pertalite", "pertamax", "gojek", "grab", "parkir", "tol", "kereta", "kai", "spbu").any { lower.contains(it) } -> "acc_transport"
            listOf("pln", "pdam", "listrik", "air", "telkom", "indihome", "wifi", "pulsa", "kuota", "token").any { lower.contains(it) } -> "acc_utilities"
            listOf("apotek", "klinik", "rumah sakit", "rsud", "kimia farma", "obat", "dokter", "halodoc").any { lower.contains(it) } -> "acc_health"
            listOf("sekolah", "spp", "kuliah", "buku", "gramedia", "kursus", "bimbel").any { lower.contains(it) } -> "acc_education"
            listOf("infaq", "sedekah", "zakat", "baznas", "lazis", "masjid", "wakaf").any { lower.contains(it) } -> "acc_disbursed"
            else -> "acc_living"
        }
    }
}
