package com.example.core.sync

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Encoder QR Code standar ISO/IEC 18004 (Byte Mode, Version 1–4, ECC Level L) murni Kotlin
 * tanpa dependensi pihak ketiga, plus renderer kartu undangan Kas Keluarga PNG (900x1120).
 */
object FamilyInviteQrRenderer {

    private val EXP_TABLE = IntArray(512)
    private val LOG_TABLE = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            EXP_TABLE[i] = x
            LOG_TABLE[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            EXP_TABLE[i] = EXP_TABLE[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return EXP_TABLE[LOG_TABLE[a] + LOG_TABLE[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = EXP_TABLE[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun computeEcc(data: IntArray, ecCount: Int): IntArray {
        val gen = rsGeneratorPoly(ecCount)
        val buffer = IntArray(data.size + ecCount)
        System.arraycopy(data, 0, buffer, 0, data.size)
        for (i in data.indices) {
            val factor = buffer[i]
            if (factor != 0) {
                for (j in gen.indices) {
                    buffer[i + j] = buffer[i + j] xor gfMul(gen[j], factor)
                }
            }
        }
        return buffer.copyOfRange(data.size, buffer.size)
    }

    private data class VersionSpec(val version: Int, val dataBytes: Int, val ecBytes: Int, val alignCenters: IntArray)

    private val specs = listOf(
        VersionSpec(1, 19, 7, intArrayOf()),
        VersionSpec(2, 34, 10, intArrayOf(6, 18)),
        VersionSpec(3, 55, 15, intArrayOf(6, 22)),
        VersionSpec(4, 80, 20, intArrayOf(6, 26))
    )

    // Precomputed BCH(15,5) format strings for ECC L (01) and masks 0..7
    private val FORMAT_L = intArrayOf(
        0x77C4, 0x72F3, 0x7DAA, 0x789D, 0x662F, 0x6318, 0x6C41, 0x6976
    )

    fun encodeQrMatrix(content: String): Array<BooleanArray> {
        val rawBytes = content.toByteArray(Charsets.UTF_8)
        val spec = specs.firstOrNull { rawBytes.size + 2 <= it.dataBytes } ?: specs.last()
        val payload = if (rawBytes.size + 2 <= spec.dataBytes) rawBytes else rawBytes.copyOf(spec.dataBytes - 2)
        val size = 17 + 4 * spec.version

        // 1. Build bit stream: Byte mode (0100), 8-bit length, payload, terminator, pad bytes
        val bits = ArrayList<Int>(spec.dataBytes * 8)
        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add((value ushr i) and 1)
        }
        pushBits(0b0100, 4)
        pushBits(payload.size, 8)
        payload.forEach { b -> pushBits(b.toInt() and 0xFF, 8) }
        val maxBits = spec.dataBytes * 8
        repeat(minOf(4, maxBits - bits.size)) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)
        val dataCw = IntArray(spec.dataBytes)
        var cwIdx = 0
        var bitPos = 0
        while (bitPos < bits.size && cwIdx < spec.dataBytes) {
            var v = 0
            repeat(8) { v = (v shl 1) or bits[bitPos++] }
            dataCw[cwIdx++] = v
        }
        var padToggle = true
        while (cwIdx < spec.dataBytes) {
            dataCw[cwIdx++] = if (padToggle) 0xEC else 0x11
            padToggle = !padToggle
        }

        val ecCw = computeEcc(dataCw, spec.ecBytes)
        val finalBits = ArrayList<Int>((dataCw.size + ecCw.size) * 8)
        (dataCw + ecCw).forEach { cw ->
            for (i in 7 downTo 0) finalBits.add((cw ushr i) and 1)
        }

        // 2. Initialize matrix & function mask
        val modules = Array(size) { BooleanArray(size) }
        val isFunc = Array(size) { BooleanArray(size) }

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                modules[r][c] = dark
                isFunc[r][c] = true
            }
        }

        fun drawFinder(row: Int, col: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val rr = row + dr
                    val cc = col + dc
                    if (rr !in 0 until size || cc !in 0 until size) continue
                    val inBox = dr in 0..6 && dc in 0..6
                    val dark = inBox && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 ||
                            (dr in 2..4 && dc in 2..4)
                        )
                    setFunc(rr, cc, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = (i % 2 == 0)
            setFunc(6, i, dark)
            setFunc(i, 6, dark)
        }

        // Alignment patterns (v2+)
        for (ar in spec.alignCenters) {
            for (ac in spec.alignCenters) {
                if ((ar == 6 && ac == 6) || (ar == 6 && ac == size - 7) || (ar == size - 7 && ac == 6)) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                        setFunc(ar + dr, ac + dc, dist != 1)
                    }
                }
            }
        }

        // Dark module
        setFunc(4 * spec.version + 9, 8, true)

        // Reserve format info modules
        for (i in 0..8) {
            if (!isFunc[8][i]) isFunc[8][i] = true
            if (!isFunc[i][8]) isFunc[i][8] = true
        }
        for (i in 0..7) {
            isFunc[8][size - 1 - i] = true
            isFunc[size - 1 - i][8] = true
        }

        // 3. Place data bits in upward/downward zigzag
        var idx = 0
        var c = size - 1
        var upward = true
        while (c > 0) {
            if (c == 6) c--
            val rows = if (upward) (size - 1 downTo 0) else (0 until size)
            for (r in rows) {
                for (dc in 0..1) {
                    val col = c - dc
                    if (!isFunc[r][col]) {
                        val bit = if (idx < finalBits.size) finalBits[idx++] == 1 else false
                        modules[r][col] = bit
                    }
                }
            }
            upward = !upward
            c -= 2
        }

        // 4. Apply mask 0 ((r + c) % 2 == 0)
        val maskId = 0
        for (r in 0 until size) {
            for (col in 0 until size) {
                if (!isFunc[r][col] && ((r + col) % 2 == 0)) {
                    modules[r][col] = !modules[r][col]
                }
            }
        }

        // 5. Write format info bits
        val fmt = FORMAT_L[maskId]
        for (i in 0..5) modules[8][i] = ((fmt ushr (14 - i)) and 1) == 1
        modules[8][7] = ((fmt ushr 8) and 1) == 1
        modules[8][8] = ((fmt ushr 7) and 1) == 1
        modules[7][8] = ((fmt ushr 6) and 1) == 1
        for (i in 0..5) modules[5 - i][8] = ((fmt ushr (5 - i)) and 1) == 1

        for (i in 0..6) modules[size - 1 - i][8] = ((fmt ushr (14 - i)) and 1) == 1
        for (i in 0..7) modules[8][size - 8 + i] = ((fmt ushr (7 - i)) and 1) == 1

        return modules
    }

    fun renderQrBitmap(content: String, pixelSize: Int = 520): Bitmap {
        val matrix = encodeQrMatrix(content)
        val n = matrix.size
        val quiet = 4
        val total = n + quiet * 2
        val cell = (pixelSize / total).coerceAtLeast(2)
        val actualSize = cell * total
        val bmp = Bitmap.createBitmap(actualSize, actualSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        val darkPaint = Paint().apply { color = Color.rgb(6, 56, 48) }
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (matrix[r][c]) {
                    val left = (c + quiet) * cell.toFloat()
                    val top = (r + quiet) * cell.toFloat()
                    canvas.drawRect(left, top, left + cell, top + cell, darkPaint)
                }
            }
        }
        return bmp
    }

    fun renderInviteCardBitmap(familyName: String, inviteCode: String): Bitmap {
        val w = 900
        val h = 1120
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.rgb(6, 56, 48), Color.rgb(11, 83, 69), Color.rgb(4, 38, 33)),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = Color.rgb(212, 175, 55)
        }
        canvas.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 36f, 36f, borderPaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 222, 138)
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("UNDANGAN KAS KELUARGA", w / 2f, 118f, headerPaint)

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(familyName.take(28), w / 2f, 180f, namePaint)

        val qrBmp = renderQrBitmap("INFAQAN-FAMILY:$inviteCode", pixelSize = 520)
        val cardLeft = (w - (qrBmp.width + 48)) / 2f
        val cardTop = 230f
        val qrCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(
            RectF(cardLeft, cardTop, cardLeft + qrBmp.width + 48, cardTop + qrBmp.height + 48),
            28f, 28f, qrCardPaint
        )
        canvas.drawBitmap(qrBmp, cardLeft + 24f, cardTop + 24f, null)

        val codeLabelY = cardTop + qrBmp.height + 128f
        val codeLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 240, 236)
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Kode Undangan 6 Karakter", w / 2f, codeLabelY, codeLabelPaint)

        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 222, 138)
            textSize = 58f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.16f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(inviteCode, w / 2f, codeLabelY + 66f, codePaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 212, 235, 229)
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Buka Infaqan Syariah → Sinkronisasi → Kas Keluarga → Gabung", w / 2f, h - 84f, footerPaint)

        return bmp
    }

    fun shareInviteCard(context: Context, familyName: String, inviteCode: String): Boolean = runCatching {
        val bmp = renderInviteCardBitmap(familyName, inviteCode)
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "kas_keluarga_qr_${inviteCode}.png")
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Undangan Kas Keluarga '$familyName' di Infaqan Syariah.\nKode undangan: $inviteCode")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Kartu QR Kas Keluarga"))
        true
    }.getOrDefault(false)
}
