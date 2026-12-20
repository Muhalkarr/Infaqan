package com.example.core.sync

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Dekoder QR Code ISO/IEC 18004 (Version 1–6, Byte / Alphanumeric / Numeric) murni Kotlin
 * untuk membaca kartu undangan Kas Keluarga (`INFAQAN-FAMILY:<KODE>`) dari foto kamera maupun galeri,
 * dilengkapi fallback OCR ML Kit jika gambar kartu terfoto miring atau buram.
 */
object FamilyInviteQrDecoder {

    private data class FinderCluster(
        var sumX: Float,
        var sumY: Float,
        var sumModulePx: Float,
        var count: Int
    ) {
        val x: Float get() = sumX / count
        val y: Float get() = sumY / count
        val modulePx: Float get() = sumModulePx / count
    }

    private data class Pt(val x: Float, val y: Float, val modulePx: Float)

    // Standard ISO/IEC 18004 15-bit format info for ECC L(01), M(00), Q(11), H(10) and mask 0..7
    private val FORMAT_L = intArrayOf(0x77C4, 0x72F3, 0x7DAA, 0x789D, 0x662F, 0x6318, 0x6C41, 0x6976)
    private val FORMAT_M = intArrayOf(0x5412, 0x5125, 0x5E7C, 0x5B4B, 0x45F9, 0x40CE, 0x4F97, 0x4AA0)
    private val FORMAT_Q = intArrayOf(0x355F, 0x3068, 0x3F31, 0x3A06, 0x24B4, 0x2183, 0x2EDA, 0x2BED)
    private val FORMAT_H = intArrayOf(0x1689, 0x13BE, 0x1CE7, 0x19D0, 0x0762, 0x0255, 0x0D0C, 0x083B)

    private data class FormatCandidate(val eccLevel: Int, val maskId: Int, val code: Int)

    private val ALL_FORMATS: List<FormatCandidate> by lazy {
        buildList {
            FORMAT_L.forEachIndexed { m, c -> add(FormatCandidate(0, m, c)) }
            FORMAT_M.forEachIndexed { m, c -> add(FormatCandidate(1, m, c)) }
            FORMAT_Q.forEachIndexed { m, c -> add(FormatCandidate(2, m, c)) }
            FORMAT_H.forEachIndexed { m, c -> add(FormatCandidate(3, m, c)) }
        }
    }

    private data class VersionLayout(val version: Int, val dataBytesL: Int, val alignCenters: IntArray)

    private val VERSION_LAYOUTS = listOf(
        VersionLayout(1, 19, intArrayOf()),
        VersionLayout(2, 34, intArrayOf(6, 18)),
        VersionLayout(3, 55, intArrayOf(6, 22)),
        VersionLayout(4, 80, intArrayOf(6, 26)),
        VersionLayout(5, 108, intArrayOf(6, 30)),
        VersionLayout(6, 136, intArrayOf(6, 34))
    )

    private val ALPHANUM_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ \$%*+-./:"

    private val BLOCKED_OCR_WORDS = setOf(
        "INFAQAN", "FAMILY", "UNDANGAN", "KELUARGA", "KARAKTER", "SYARIAH",
        "AMANAH", "GABUNG", "KODE", "BUKA", "SINKRON"
    )

    /**
     * Mengekstrak kode undangan Kas Keluarga dari teks hasil decode QR maupun teks OCR kartu.
     */
    fun extractInviteCode(raw: String): String? {
        val normalized = raw.trim().uppercase()
        if (normalized.isBlank()) return null

        val prefixMatch = Regex("INFAQAN[-_\\s]*FAMILY[:\\s-]+([A-Z0-9]{4,12})").find(normalized)
        if (prefixMatch != null) {
            return prefixMatch.groupValues[1].trim()
        }

        val pureCodeMatch = Regex("^[A-Z0-9]{4,12}$").matchEntire(normalized)
        if (pureCodeMatch != null && normalized !in BLOCKED_OCR_WORDS) {
            return normalized
        }

        // Cari token kode alfanumerik (mengandung angka atau persis 6 karakter di luar kata umum)
        val tokens = Regex("\\b([A-Z0-9]{5,10})\\b")
            .findAll(normalized)
            .map { it.groupValues[1] }
            .filter { it !in BLOCKED_OCR_WORDS }
            .toList()

        return tokens.firstOrNull { token -> token.any { it.isDigit() } }
            ?: tokens.firstOrNull { it.length == 6 }
    }

    /**
     * Membaca dan mendekode QR Code dari [Uri] gambar (kamera atau galeri).
     * Mengembalikan kode undangan siap pakai atau string mentah QR jika valid.
     */
    suspend fun decodeFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val bitmap = loadScaledBitmap(context, uri, maxDimension = 1400) ?: return@withContext null
        try {
            val qrPayload = decodeQrFromBitmap(bitmap)
            if (!qrPayload.isNullOrBlank()) {
                return@withContext extractInviteCode(qrPayload) ?: qrPayload.trim()
            }
            val ocrText = recognizeTextWithMlKit(bitmap)
            if (!ocrText.isNullOrBlank()) {
                return@withContext extractInviteCode(ocrText)
            }
            null
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Mendekode payload string dari bitmap QR Code ISO/IEC 18004 secara sinkron.
     */
    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 21 || h < 21) return null

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val lum = IntArray(w * h)
        for (i in pixels.indices) {
            val p = pixels[i]
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            lum[i] = (r * 77 + g * 150 + b * 29) ushr 8
        }

        val otsu = computeOtsuThreshold(lum)
        val candidates = listOf(otsu, (otsu + 128) / 2, 128).distinct()
        for (thresh in candidates) {
            val dark = BooleanArray(w * h) { lum[it] <= thresh }
            val result = decodeFromBinaryImage(dark, w, h)
            if (!result.isNullOrBlank()) return result
        }
        return null
    }

    private fun computeOtsuThreshold(lum: IntArray): Int {
        val hist = IntArray(256)
        for (v in lum) hist[v.coerceIn(0, 255)]++
        val total = lum.size
        var sum = 0.0
        for (i in 0..255) sum += i * hist[i].toDouble()

        var sumB = 0.0
        var wB = 0
        var maxVar = -1.0
        var best = 128
        for (t in 0..255) {
            wB += hist[t]
            if (wB == 0) continue
            val wF = total - wB
            if (wF == 0) break
            sumB += t * hist[t].toDouble()
            val mB = sumB / wB
            val mF = (sum - sumB) / wF
            val between = wB.toDouble() * wF.toDouble() * (mB - mF) * (mB - mF)
            if (between > maxVar) {
                maxVar = between
                best = t
            }
        }
        return best
    }

    private fun decodeFromBinaryImage(dark: BooleanArray, w: Int, h: Int): String? {
        val clusters = detectFinderClusters(dark, w, h)
        if (clusters.size < 3) return null

        val topClusters = clusters.sortedByDescending { it.count }.take(8)
        for (i in topClusters.indices) {
            for (j in i + 1 until topClusters.size) {
                for (k in j + 1 until topClusters.size) {
                    val triple = orderFinderTriple(
                        Pt(topClusters[i].x, topClusters[i].y, topClusters[i].modulePx),
                        Pt(topClusters[j].x, topClusters[j].y, topClusters[j].modulePx),
                        Pt(topClusters[k].x, topClusters[k].y, topClusters[k].modulePx)
                    ) ?: continue
                    val (tl, tr, bl) = triple
                    val dTop = hypot((tr.x - tl.x).toDouble(), (tr.y - tl.y).toDouble()).toFloat()
                    val dLeft = hypot((bl.x - tl.x).toDouble(), (bl.y - tl.y).toDouble()).toFloat()
                    val avgDist = (dTop + dLeft) / 2f
                    val avgMod = (tl.modulePx + tr.modulePx + bl.modulePx) / 3f
                    if (avgMod <= 0.5f) continue

                    val estN = (avgDist / avgMod) + 7f
                    val estVersion = ((estN - 17f) / 4f).roundToInt().coerceIn(1, 6)
                    val tryVersions = listOf(estVersion, estVersion - 1, estVersion + 1)
                        .filter { it in 1..6 }
                        .distinct()

                    for (ver in tryVersions) {
                        val matrix = sampleQrMatrix(dark, w, h, tl, tr, bl, ver)
                        val decoded = decodeMatrix(matrix, ver)
                        if (!decoded.isNullOrBlank()) return decoded
                    }
                }
            }
        }
        return null
    }

    private fun detectFinderClusters(dark: BooleanArray, w: Int, h: Int): List<FinderCluster> {
        val clusters = mutableListOf<FinderCluster>()
        val step = (minOf(w, h) / 240).coerceIn(1, 4)

        var y = 0
        while (y < h) {
            val rowOffset = y * w
            val runs = IntArray(5)
            var runCount = 0
            var x = 0
            while (x < w && !dark[rowOffset + x]) x++

            while (x < w) {
                val isDarkRun = dark[rowOffset + x]
                val start = x
                while (x < w && dark[rowOffset + x] == isDarkRun) x++
                val len = x - start
                if (isDarkRun) {
                    when (runCount) {
                        0 -> {
                            runs[0] = len
                            runCount = 1
                        }
                        2 -> {
                            runs[2] = len
                            runCount = 3
                        }
                        4 -> {
                            runs[4] = len
                            if (matchesFinderRatio(runs)) {
                                val total = runs[0] + runs[1] + runs[2] + runs[3] + runs[4]
                                val centerX = x - runs[4] - runs[3] - runs[2] / 2f
                                val vert = verifyVerticalFinder(dark, w, h, centerX.roundToInt(), y, total)
                                if (vert != null) {
                                    val (cy, vertTotal) = vert
                                    val modPx = ((total + vertTotal) / 2f) / 7f
                                    addFinderCandidate(clusters, centerX, cy, modPx)
                                }
                            }
                            runs[0] = runs[2]
                            runs[1] = runs[3]
                            runs[2] = runs[4]
                            runCount = 3
                        }
                        else -> {
                            runs[0] = len
                            runCount = 1
                        }
                    }
                } else {
                    when (runCount) {
                        1 -> {
                            runs[1] = len
                            runCount = 2
                        }
                        3 -> {
                            runs[3] = len
                            runCount = 4
                        }
                        else -> runCount = 0
                    }
                }
            }
            y += step
        }
        return clusters
    }

    private fun matchesFinderRatio(runs: IntArray): Boolean {
        val total = runs[0] + runs[1] + runs[2] + runs[3] + runs[4]
        if (total < 7) return false
        val u = total / 7f
        val tolLow = u * 0.42f
        val tolHigh = u * 1.65f
        return runs[0] in tolLow.toInt()..tolHigh.toInt() &&
            runs[1] in tolLow.toInt()..tolHigh.toInt() &&
            runs[3] in tolLow.toInt()..tolHigh.toInt() &&
            runs[4] in tolLow.toInt()..tolHigh.toInt() &&
            runs[2] >= (u * 1.9f) && runs[2] <= (u * 4.2f)
    }

    private fun verifyVerticalFinder(
        dark: BooleanArray,
        w: Int,
        h: Int,
        cx: Int,
        cyHint: Int,
        horizTotal: Int
    ): Pair<Float, Int>? {
        if (cx !in 0 until w || cyHint !in 0 until h) return null
        if (!dark[cyHint * w + cx]) return null

        // Walk up/down from center dark run
        var top = cyHint
        while (top > 0 && dark[(top - 1) * w + cx]) top--
        var bot = cyHint
        while (bot < h - 1 && dark[(bot + 1) * w + cx]) bot++
        val r2 = bot - top + 1

        var i = top - 1
        while (i >= 0 && !dark[i * w + cx]) i--
        val r1 = (top - 1) - i
        val d0End = i
        while (i >= 0 && dark[i * w + cx]) i--
        val r0 = d0End - i

        var j = bot + 1
        while (j < h && !dark[j * w + cx]) j++
        val r3 = j - (bot + 1)
        val d4Start = j
        while (j < h && dark[j * w + cx]) j++
        val r4 = j - d4Start

        val runs = intArrayOf(r0, r1, r2, r3, r4)
        if (!matchesFinderRatio(runs)) return null
        val vertTotal = runs.sum()
        if (abs(vertTotal - horizTotal) > maxOf(horizTotal, vertTotal) * 0.45f) return null
        val centerY = (top + bot + 1) / 2f
        return centerY to vertTotal
    }

    private fun addFinderCandidate(
        clusters: MutableList<FinderCluster>,
        x: Float,
        y: Float,
        modulePx: Float
    ) {
        val existing = clusters.firstOrNull {
            hypot((it.x - x).toDouble(), (it.y - y).toDouble()) <= maxOf(it.modulePx, modulePx) * 3.5f
        }
        if (existing != null) {
            existing.sumX += x
            existing.sumY += y
            existing.sumModulePx += modulePx
            existing.count += 1
        } else {
            clusters.add(FinderCluster(x, y, modulePx, 1))
        }
    }

    private fun orderFinderTriple(p0: Pt, p1: Pt, p2: Pt): Triple<Pt, Pt, Pt>? {
        val d01 = hypot((p1.x - p0.x).toDouble(), (p1.y - p0.y).toDouble()).toFloat()
        val d12 = hypot((p2.x - p1.x).toDouble(), (p2.y - p1.y).toDouble()).toFloat()
        val d02 = hypot((p2.x - p0.x).toDouble(), (p2.y - p0.y).toDouble()).toFloat()
        if (d01 < 14f || d12 < 14f || d02 < 14f) return null

        // Longest side is the hypotenuse opposite Top-Left
        val (tl, a, b, legA, legB) = when {
            d12 >= d01 && d12 >= d02 -> listOf(p0, p1, p2, d01, d02)
            d02 >= d01 && d02 >= d12 -> listOf(p1, p0, p2, d01, d12)
            else -> listOf(p2, p0, p1, d02, d12)
        }.let { list ->
            val t = list[0] as Pt
            val pa = list[1] as Pt
            val pb = list[2] as Pt
            val la = list[3] as Float
            val lb = list[4] as Float
            FinderOrderTmp(t, pa, pb, la, lb)
        }

        val maxLeg = maxOf(legA, legB)
        if (abs(legA - legB) > maxLeg * 0.35f) return null

        // Check right angle at TL using dot product
        val ux = a.x - tl.x
        val uy = a.y - tl.y
        val vx = b.x - tl.x
        val vy = b.y - tl.y
        val cosAngle = (ux * vx + uy * vy) / (legA * legB)
        if (abs(cosAngle) > 0.35f) return null

        // Cross product (TR - TL) x (BL - TL) > 0 in screen coords (Y down)
        val cross = ux * vy - uy * vx
        return if (cross > 0f) Triple(tl, a, b) else Triple(tl, b, a)
    }

    private data class FinderOrderTmp(val tl: Pt, val a: Pt, val b: Pt, val legA: Float, val legB: Float)

    private fun sampleQrMatrix(
        dark: BooleanArray,
        w: Int,
        h: Int,
        tl: Pt,
        tr: Pt,
        bl: Pt,
        version: Int
    ): Array<BooleanArray> {
        val n = 17 + 4 * version
        val span = (n - 7).toFloat()
        val vxX = (tr.x - tl.x) / span
        val vxY = (tr.y - tl.y) / span
        val vyX = (bl.x - tl.x) / span
        val vyY = (bl.y - tl.y) / span

        val matrix = Array(n) { BooleanArray(n) }
        for (r in 0 until n) {
            for (c in 0 until n) {
                val dc = (c + 0.5f) - 3.5f
                val dr = (r + 0.5f) - 3.5f
                val px = (tl.x + dc * vxX + dr * vyX).roundToInt().coerceIn(0, w - 1)
                val py = (tl.y + dc * vxY + dr * vyY).roundToInt().coerceIn(0, h - 1)
                matrix[r][c] = dark[py * w + px]
            }
        }
        return matrix
    }

    private fun decodeMatrix(matrix: Array<BooleanArray>, version: Int): String? {
        val layout = VERSION_LAYOUTS.firstOrNull { it.version == version } ?: return null
        val n = matrix.size

        // Read primary format string around top-left finder
        var fmt1 = 0
        for (i in 0..5) fmt1 = (fmt1 shl 1) or if (matrix[8][i]) 1 else 0
        fmt1 = (fmt1 shl 1) or if (matrix[8][7]) 1 else 0
        fmt1 = (fmt1 shl 1) or if (matrix[8][8]) 1 else 0
        fmt1 = (fmt1 shl 1) or if (matrix[7][8]) 1 else 0
        for (i in 5 downTo 0) fmt1 = (fmt1 shl 1) or if (matrix[i][8]) 1 else 0

        // Read secondary format string around BL/TR finders
        var fmt2 = 0
        for (i in 0..6) fmt2 = (fmt2 shl 1) or if (matrix[n - 1 - i][8]) 1 else 0
        for (i in 0..7) fmt2 = (fmt2 shl 1) or if (matrix[8][n - 8 + i]) 1 else 0

        var bestFormat: FormatCandidate? = null
        var bestDist = 4 // ISO allows up to 3 bit errors in BCH(15,5)
        for (cand in ALL_FORMATS) {
            val d1 = Integer.bitCount(fmt1 xor cand.code)
            val d2 = Integer.bitCount(fmt2 xor cand.code)
            val d = minOf(d1, d2)
            if (d < bestDist) {
                bestDist = d
                bestFormat = cand
            }
        }
        val format = bestFormat ?: return null

        // Build function module mask matching ISO 18004 layout
        val isFunc = buildFunctionMask(n, layout.alignCenters)

        // Read data bits with unmasking
        val bits = ArrayList<Int>(n * n)
        var col = n - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            val rows = if (upward) (n - 1 downTo 0) else (0 until n)
            for (r in rows) {
                for (dc in 0..1) {
                    val c = col - dc
                    if (!isFunc[r][c]) {
                        val rawDark = matrix[r][c]
                        val unmasked = if (isMasked(format.maskId, r, c)) !rawDark else rawDark
                        bits.add(if (unmasked) 1 else 0)
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // Convert to byte array (for ECC L single-block versions 1-2 or un-interleaved codewords)
        val totalCw = bits.size / 8
        if (totalCw < 4) return null
        val codewords = IntArray(totalCw) { cw ->
            var v = 0
            for (b in 0..7) v = (v shl 1) or bits[cw * 8 + b]
            v
        }

        val dataBitStream = buildDataBitStream(codewords, layout, format.eccLevel)
        return parseQrBitStream(dataBitStream)
    }

    private fun buildDataBitStream(codewords: IntArray, layout: VersionLayout, eccLevel: Int): List<Int> {
        // Version 1-4 ECC L and Version 1-2 M/Q/H use 1 block; Version 3+ M/Q/H or 5-6 L use interleaved blocks.
        // Handle 1-block and 2-block de-interleaving cleanly for versions 1..4
        val dataBytesCount = when {
            eccLevel == 0 -> layout.dataBytesL
            layout.version == 1 -> when (eccLevel) { 1 -> 16; 2 -> 13; else -> 9 }
            layout.version == 2 -> when (eccLevel) { 1 -> 28; 2 -> 22; else -> 16 }
            layout.version == 3 -> when (eccLevel) { 1 -> 44; 2 -> 34; else -> 26 }
            layout.version == 4 -> when (eccLevel) { 1 -> 64; 2 -> 48; else -> 36 }
            else -> layout.dataBytesL
        }
        val numBlocks = when {
            eccLevel == 0 && layout.version <= 4 -> 1
            eccLevel == 1 && layout.version <= 2 -> 1
            eccLevel == 2 && layout.version == 1 -> 1
            eccLevel == 3 && layout.version == 1 -> 1
            eccLevel == 0 && layout.version == 5 -> 1
            eccLevel == 0 && layout.version == 6 -> 2
            else -> 2
        }
        val orderedBytes = if (numBlocks == 1) {
            codewords.take(minOf(dataBytesCount, codewords.size))
        } else {
            val perBlock = dataBytesCount / numBlocks
            val list = ArrayList<Int>(dataBytesCount)
            for (b in 0 until numBlocks) {
                for (i in 0 until perBlock) {
                    val idx = i * numBlocks + b
                    if (idx < codewords.size) list.add(codewords[idx])
                }
            }
            list
        }
        return buildList(orderedBytes.size * 8) {
            orderedBytes.forEach { cw ->
                for (i in 7 downTo 0) add((cw ushr i) and 1)
            }
        }
    }

    private fun parseQrBitStream(bits: List<Int>): String? {
        var pos = 0
        fun readBits(count: Int): Int? {
            if (pos + count > bits.size) return null
            var v = 0
            repeat(count) { v = (v shl 1) or bits[pos++] }
            return v
        }

        val out = StringBuilder()
        while (pos + 4 <= bits.size) {
            val mode = readBits(4) ?: break
            if (mode == 0) break // Terminator
            when (mode) {
                0b0100 -> { // Byte mode (Version 1-9 uses 8-bit count)
                    val len = readBits(8) ?: return null
                    if (len <= 0 || pos + len * 8 > bits.size) return null
                    val bytes = ByteArray(len) {
                        (readBits(8) ?: return null).toByte()
                    }
                    out.append(String(bytes, Charsets.UTF_8))
                }
                0b0010 -> { // Alphanumeric mode (Version 1-9 uses 9-bit count)
                    var remaining = readBits(9) ?: return null
                    while (remaining >= 2) {
                        val v = readBits(11) ?: return null
                        val c1 = v / 45
                        val c2 = v % 45
                        if (c1 !in ALPHANUM_CHARS.indices || c2 !in ALPHANUM_CHARS.indices) return null
                        out.append(ALPHANUM_CHARS[c1]).append(ALPHANUM_CHARS[c2])
                        remaining -= 2
                    }
                    if (remaining == 1) {
                        val c1 = readBits(6) ?: return null
                        if (c1 !in ALPHANUM_CHARS.indices) return null
                        out.append(ALPHANUM_CHARS[c1])
                    }
                }
                0b0001 -> { // Numeric mode (Version 1-9 uses 10-bit count)
                    var remaining = readBits(10) ?: return null
                    while (remaining >= 3) {
                        val v = readBits(10) ?: return null
                        out.append(v.toString().padStart(3, '0'))
                        remaining -= 3
                    }
                    if (remaining == 2) {
                        val v = readBits(7) ?: return null
                        out.append(v.toString().padStart(2, '0'))
                    } else if (remaining == 1) {
                        val v = readBits(4) ?: return null
                        out.append(v.toString())
                    }
                }
                else -> break
            }
        }
        val text = out.toString().trim()
        return text.takeIf { it.isNotEmpty() }
    }

    private fun buildFunctionMask(n: Int, alignCenters: IntArray): Array<BooleanArray> {
        val isFunc = Array(n) { BooleanArray(n) }

        fun markFinder(row: Int, col: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val rr = row + dr
                    val cc = col + dc
                    if (rr in 0 until n && cc in 0 until n) isFunc[rr][cc] = true
                }
            }
        }
        markFinder(0, 0)
        markFinder(0, n - 7)
        markFinder(n - 7, 0)

        for (i in 8 until n - 8) {
            isFunc[6][i] = true
            isFunc[i][6] = true
        }

        for (ar in alignCenters) {
            for (ac in alignCenters) {
                if ((ar == 6 && ac == 6) || (ar == 6 && ac == n - 7) || (ar == n - 7 && ac == 6)) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        if (ar + dr in 0 until n && ac + dc in 0 until n) {
                            isFunc[ar + dr][ac + dc] = true
                        }
                    }
                }
            }
        }

        // Format info + dark module
        for (i in 0..8) {
            isFunc[8][i] = true
            isFunc[i][8] = true
        }
        for (i in 0..7) {
            isFunc[8][n - 1 - i] = true
            isFunc[n - 1 - i][8] = true
        }
        return isFunc
    }

    private fun isMasked(maskId: Int, r: Int, c: Int): Boolean = when (maskId) {
        0 -> (r + c) % 2 == 0
        1 -> r % 2 == 0
        2 -> c % 3 == 0
        3 -> (r + c) % 3 == 0
        4 -> ((r / 2) + (c / 3)) % 2 == 0
        5 -> ((r * c) % 2) + ((r * c) % 3) == 0
        6 -> (((r * c) % 2) + ((r * c) % 3)) % 2 == 0
        7 -> (((r + c) % 2) + ((r * c) % 3)) % 2 == 0
        else -> false
    }

    private fun loadScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? = runCatching {
        val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, optsBounds)
        }
        var sampleSize = 1
        while (
            optsBounds.outWidth / sampleSize > maxDimension ||
            optsBounds.outHeight / sampleSize > maxDimension
        ) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }.getOrNull()

    private suspend fun recognizeTextWithMlKit(bitmap: Bitmap): String? =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    recognizer.close()
                    if (cont.isActive) cont.resume(visionText.text)
                }
                .addOnFailureListener {
                    recognizer.close()
                    if (cont.isActive) cont.resume(null)
                }
        }
}
