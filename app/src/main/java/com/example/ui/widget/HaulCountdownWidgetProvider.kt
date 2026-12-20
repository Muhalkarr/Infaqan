package com.example.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class HaulCountdownWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HaulCountdownGlanceWidget()
}

class HaulCountdownGlanceWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_SIZE = DpSize(180.dp, 110.dp)
        private val EXPANDED_SIZE = DpSize(270.dp, 130.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, EXPANDED_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = AmanahWidgetSnapshotLoader.load(context)
        provideContent {
            HaulCountdownContent(context = context, snapshot = snapshot)
        }
    }

    @Composable
    private fun HaulCountdownContent(
        context: Context,
        snapshot: AmanahWidgetSnapshot
    ) {
        val size = LocalSize.current
        val palette = snapshot.themePalette
        val isWide = size.width >= 240.dp
        val fontFamily = if (palette.isTactical) FontFamily.Monospace else FontFamily.SansSerif

        val statusBadge = when {
            snapshot.isHaulFulfilled && snapshot.isNisabReached -> "HAUL GENAP"
            snapshot.haulStartDateMillis > 0L -> "${snapshot.haulRemainingDays} HR LAGI"
            else -> "BELUM MULAI"
        }

        val statusHeadline = when {
            snapshot.isHaulFulfilled && snapshot.isNisabReached -> "Wajib Zakat Maal"
            snapshot.haulStartDateMillis > 0L -> "Sisa ${snapshot.haulRemainingDays} hari (${snapshot.haulElapsedDays}/${snapshot.haulTargetDays})"
            else -> "Atur Tanggal Awal Haul"
        }

        WidgetOuterCard(
            palette = palette,
            onCardClick = launchScreenAction(context, "ZAKAT_HUB")
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (palette.isTactical) "HAUL // NISAB" else "Hitung Mundur Haul",
                    style = TextStyle(
                        color = ColorProvider(palette.secondary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                WidgetBadgePill(
                    text = statusBadge,
                    backgroundColor = if (snapshot.isHaulFulfilled && snapshot.isNisabReached) palette.primaryContainer else palette.surfaceVariant,
                    textColor = if (snapshot.isHaulFulfilled && snapshot.isNisabReached) palette.onPrimaryContainer else palette.textSecondary,
                    isTactical = palette.isTactical,
                    onClick = actionRunCallback<ToggleWidgetPrivacyAction>()
                )
            }

            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = snapshot.hijriDateLabel.ifBlank { "Kalender Hijriyah" },
                style = TextStyle(
                    color = ColorProvider(palette.textSecondary),
                    fontSize = 10.sp,
                    fontFamily = fontFamily
                ),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.height(6.dp))
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(ColorProvider(palette.surfaceVariant))
                    .cornerRadius(if (palette.isTactical) 8.dp else 12.dp)
                    .padding(horizontal = 9.dp, vertical = 7.dp)
            ) {
                Text(
                    text = statusHeadline,
                    style = TextStyle(
                        color = ColorProvider(palette.textPrimary),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "Progres Nisab: ${snapshot.nisabProgressPercent}% • Est. ${snapshot.formatMoney(snapshot.zakatMaalEstimate)}",
                    style = TextStyle(
                        color = ColorProvider(if (snapshot.isNisabReached) palette.primary else palette.textSecondary),
                        fontSize = 10.sp,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))
            WidgetSegmentedProgressBar(
                ratio = if (snapshot.haulStartDateMillis > 0L) snapshot.haulProgressRatio else (snapshot.nisabProgressPercent / 100f),
                fillColor = if (snapshot.isHaulFulfilled && snapshot.isNisabReached) palette.primary else palette.secondary,
                trackColor = palette.surfaceVariant,
                isTactical = palette.isTactical,
                totalSegments = if (isWide) 12 else 8,
                barHeight = 5.dp
            )

            Spacer(modifier = GlanceModifier.defaultWeight())
            Spacer(modifier = GlanceModifier.height(6.dp))

            WidgetActionButton(
                label = if (palette.isTactical) "BUKA HISAB & HAUL" else "Buka Hisab & Haul",
                backgroundColor = palette.primary,
                textColor = palette.onPrimary,
                isTactical = palette.isTactical,
                onClick = launchScreenAction(context, "ZAKAT_HUB"),
                modifier = GlanceModifier.fillMaxWidth()
            )
        }
    }
}
