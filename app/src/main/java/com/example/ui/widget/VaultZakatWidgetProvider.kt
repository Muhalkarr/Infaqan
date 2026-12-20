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

class VaultZakatWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VaultZakatGlanceWidget()
}

class VaultZakatGlanceWidget : GlanceAppWidget() {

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
            VaultZakatContent(context = context, snapshot = snapshot)
        }
    }

    @Composable
    private fun VaultZakatContent(
        context: Context,
        snapshot: AmanahWidgetSnapshot
    ) {
        val size = LocalSize.current
        val palette = snapshot.themePalette
        val isWide = size.width >= 240.dp
        val fontFamily = if (palette.isTactical) FontFamily.Monospace else FontFamily.SansSerif
        val title = if (palette.isTactical) "VAULT // HISAB ZAKAT" else "Brankas Infaq & Zakat"

        WidgetOuterCard(
            palette = palette,
            onCardClick = launchScreenAction(context, "ZAKAT_HUB")
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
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
                    text = if (snapshot.isNisabReached) "WAJIB ZAKAT" else "NISAB ${snapshot.nisabProgressPercent}%",
                    backgroundColor = if (snapshot.isNisabReached) palette.primaryContainer else palette.surfaceVariant,
                    textColor = if (snapshot.isNisabReached) palette.onPrimaryContainer else palette.textSecondary,
                    isTactical = palette.isTactical,
                    onClick = actionRunCallback<ToggleWidgetPrivacyAction>()
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(ColorProvider(palette.surfaceVariant))
                    .cornerRadius(if (palette.isTactical) 8.dp else 12.dp)
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = if (palette.isTactical) "INFAQ VAULT" else "Saldo Vault",
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 9.sp, fontFamily = fontFamily),
                        maxLines = 1
                    )
                    Text(
                        text = snapshot.formatMoney(snapshot.virtualInfaqVault),
                        style = TextStyle(color = ColorProvider(palette.secondary), fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = if (snapshot.isNisabReached) "Est. Zakat 2.5%" else "Ambang Nisab",
                        style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 9.sp, fontFamily = fontFamily),
                        maxLines = 1
                    )
                    Text(
                        text = if (snapshot.isNisabReached) {
                            snapshot.formatMoney(snapshot.zakatMaalEstimate)
                        } else {
                            snapshot.formatMoney(snapshot.nisabThreshold)
                        },
                        style = TextStyle(
                            color = ColorProvider(if (snapshot.isNisabReached) palette.primary else palette.textPrimary),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            WidgetSegmentedProgressBar(
                ratio = (snapshot.nisabProgressPercent / 100f).coerceIn(0f, 1f),
                fillColor = if (snapshot.isNisabReached) palette.primary else palette.secondary,
                trackColor = palette.surfaceVariant,
                isTactical = palette.isTactical,
                totalSegments = if (isWide) 12 else 8,
                barHeight = 5.dp
            )

            Spacer(modifier = GlanceModifier.defaultWeight())
            Spacer(modifier = GlanceModifier.height(6.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetActionButton(
                    label = if (palette.isTactical) "SALURKAN VAULT" else "Salurkan Vault",
                    backgroundColor = palette.secondary,
                    textColor = palette.onPrimary,
                    isTactical = palette.isTactical,
                    onClick = launchScreenAction(context, "VAULT_HISTORY"),
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                WidgetActionButton(
                    label = if (palette.isTactical) "HISAB" else "Cek Zakat",
                    backgroundColor = palette.surfaceVariant,
                    textColor = palette.textPrimary,
                    borderColor = palette.border,
                    isTactical = palette.isTactical,
                    onClick = launchScreenAction(context, "ZAKAT_HUB")
                )
            }
        }
    }
}
