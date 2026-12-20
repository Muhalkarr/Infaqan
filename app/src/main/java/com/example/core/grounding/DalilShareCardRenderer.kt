package com.example.core.grounding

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
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Merender kartu gambar dalil/wawasan syariah (1080x1350) yang siap dibagikan
 * ke WhatsApp, Instagram, atau media sosial melalui FileProvider.
 */
object DalilShareCardRenderer {
    private const val WIDTH = 1080
    private const val HEIGHT = 1350

    fun renderBitmap(
        badgeLabel: String,
        title: String,
        bodyText: String,
        reference: String,
        arabicQuote: String? = null,
        studyNote: String = ""
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Emerald background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(
                    Color.rgb(6, 56, 48),
                    Color.rgb(11, 83, 69),
                    Color.rgb(4, 38, 33)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Subtle ornamental outer gold frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.rgb(212, 175, 55)
        }
        canvas.drawRoundRect(RectF(48f, 48f, WIDTH - 48f, HEIGHT - 48f), 42f, 42f, framePaint)

        val innerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(120, 240, 214, 128)
        }
        canvas.drawRoundRect(RectF(66f, 66f, WIDTH - 66f, HEIGHT - 66f), 32f, 32f, innerFramePaint)

        // Badge pill
        val badgeText = badgeLabel.uppercase()
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(48, 212, 175, 55)
        }
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 222, 138)
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val badgeWidth = badgeTextPaint.measureText(badgeText) + 64f
        val badgeLeft = (WIDTH - badgeWidth) / 2f
        canvas.drawRoundRect(RectF(badgeLeft, 120f, badgeLeft + badgeWidth, 184f), 32f, 32f, badgePaint)
        canvas.drawText(badgeText, badgeLeft + 32f, 162f, badgeTextPaint)

        var y = 240f
        val contentWidth = WIDTH - 196

        // Title
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.08f)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(98f, y)
        titleLayout.draw(canvas)
        canvas.restore()
        y += titleLayout.height + 44f

        // Optional Arabic Quote
        if (!arabicQuote.isNullOrBlank()) {
            val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(245, 222, 138)
                textSize = 40f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val safeArabic = arabicQuote.take(240)
            val arLayout = StaticLayout.Builder.obtain(safeArabic, 0, safeArabic.length, arabicPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(12f, 1.25f)
                .setMaxLines(4)
                .build()
            canvas.save()
            canvas.translate(98f, y)
            arLayout.draw(canvas)
            canvas.restore()
            y += arLayout.height + 40f
        }

        // Divider line
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, 212, 175, 55)
            strokeWidth = 3f
        }
        canvas.drawLine(WIDTH / 2f - 140f, y, WIDTH / 2f + 140f, y, divPaint)
        y += 42f

        // Body translation / excerpt
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(232, 245, 242)
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val safeBody = bodyText.take(460)
        val bodyLayout = StaticLayout.Builder.obtain(safeBody, 0, safeBody.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(10f, 1.18f)
            .setMaxLines(9)
            .build()
        canvas.save()
        canvas.translate(98f, y)
        bodyLayout.draw(canvas)
        canvas.restore()
        y += bodyLayout.height + 42f

        // Source reference
        val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 222, 138)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val refLayout = StaticLayout.Builder.obtain("— $reference", 0, reference.length + 2, refPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(98f, y)
        refLayout.draw(canvas)
        canvas.restore()
        y += refLayout.height + 36f

        // Optional personal study note box
        if (studyNote.isNotBlank() && y < HEIGHT - 230f) {
            val noteText = "Catatan: ${studyNote.take(180)}"
            val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(220, 240, 236)
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            }
            val noteLayout = StaticLayout.Builder.obtain(noteText, 0, noteText.length, notePaint, contentWidth - 64)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(3)
                .build()
            val boxTop = y
            val boxBottom = (boxTop + noteLayout.height + 40f).coerceAtMost(HEIGHT - 165f)
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(42, 255, 255, 255)
            }
            canvas.drawRoundRect(RectF(98f, boxTop, WIDTH - 98f, boxBottom), 20f, 20f, boxPaint)
            canvas.save()
            canvas.translate(130f, boxTop + 20f)
            noteLayout.draw(canvas)
            canvas.restore()
        }

        // Footer branding
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 212, 235, 229)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Infaqan Syariah • Literasi Keuangan Islam", WIDTH / 2f, HEIGHT - 104f, footerPaint)

        return bitmap
    }

    fun shareCard(
        context: Context,
        badgeLabel: String,
        title: String,
        bodyText: String,
        reference: String,
        arabicQuote: String? = null,
        studyNote: String = ""
    ): Boolean {
        return runCatching {
            val bitmap = renderBitmap(badgeLabel, title, bodyText, reference, arabicQuote, studyNote)
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val file = File(dir, "dalil_card_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$title — $reference\n\n$bodyText")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Bagikan Kartu Dalil"))
            true
        }.getOrDefault(false)
    }
}
