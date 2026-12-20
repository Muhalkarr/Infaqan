package com.example.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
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

class CashSummaryWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CashSummaryGlanceWidget()
}

class CashSummaryGlanceWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_SIZE = DpSize(140.dp, 110.dp)
        private val MEDIUM_SIZE = DpSize(220.dp, 120.dp)
        private val EXPANDED_SIZE = DpSize(300.dp, 140.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, MEDIUM_SIZE, EXPANDED_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = AmanahWidgetSnapshotLoader.load(context)
        provideContent {
            CashSummaryContent(context = context, snapshot = snapshot)
        }
    }

    @Composable
    private fun CashSummaryContent(
        context: Context,
        snapshot: AmanahWidgetSnapshot
    ) {
        val size = LocalSize.current
        val palette = snapshot.themePalette
        val isWide = size.width >= 250.dp
        val isCompact = size.width < 200.dp
        val fontFamily = if (palette.isTactical) FontFamily.Monospace else FontFamily.SansSerif
        val headerLabel = if (palette.isTactical) "SYS // KAS SYARIAH" else "Ringkasan Kas Syariah"

        val privacyLabel = when {
            snapshot.isPinEnabled && snapshot.isSessionLocked -> "TERKUNCI"
            snapshot.isMaskBalance -> "DISENSOR"
            else -> "PRIVASI"
        }

        WidgetOuterCard(
            palette = palette,
            onCardClick = launchScreenAction(context, "DASHBOARD")
        ) {
            // Top bar: Title + Privacy / Sync Pills
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerLabel,
                    style = TextStyle(
                        color = ColorProvider(palette.primary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                WidgetBadgePill(
                    text = privacyLabel,
                    backgroundColor = if (snapshot.shouldMaskAmounts) palette.secondary.copy(alpha = 0.22f) else palette.surfaceVariant,
                    textColor = if (snapshot.shouldMaskAmounts) palette.secondary else palette.textSecondary,
                    isTactical = palette.isTactical,
                    onClick = actionRunCallback<ToggleWidgetPrivacyAction>()
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Primary Hero Balance
            Text(
                text = if (isCompact) "Total Aset" else "Total Aset Bersih (Non-Vault)",
                style = TextStyle(
                    color = ColorProvider(palette.textSecondary),
                    fontSize = 10.sp,
                    fontFamily = fontFamily
                ),
                maxLines = 1
            )
            Text(
                text = snapshot.formatMoney(snapshot.totalAssets),
                style = TextStyle(
                    color = ColorProvider(palette.textPrimary),
                    fontSize = if (isCompact) 17.sp else 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                ),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Cashflow + Vault mini telemetry strip
            if (!isCompact) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ColorProvider(palette.surfaceVariant))
                        .cornerRadius(if (palette.isTactical) 8.dp else 12.dp)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = if (palette.isTactical) "INFLOW BLN" else "Masuk Bln",
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 9.sp, fontFamily = fontFamily),
                            maxLines = 1
                        )
                        Text(
                            text = snapshot.formatSignedCompact(snapshot.monthlyIncome),
                            style = TextStyle(color = ColorProvider(palette.primary), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = if (palette.isTactical) "VAULT INFAQ" else "Vault Infaq",
                            style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 9.sp, fontFamily = fontFamily),
                            maxLines = 1
                        )
                        Text(
                            text = snapshot.formatSignedCompact(snapshot.virtualInfaqVault),
                            style = TextStyle(color = ColorProvider(palette.secondary), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily),
                            maxLines = 1
                        )
                    }
                    if (isWide) {
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = if (palette.isTactical) "BEBAN BLN" else "Keluar Bln",
                                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 9.sp, fontFamily = fontFamily),
                                maxLines = 1
                            )
                            Text(
                                text = snapshot.formatSignedCompact(snapshot.monthlyExpense),
                                style = TextStyle(color = ColorProvider(palette.warningAccent), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = GlanceModifier.defaultWeight())
            Spacer(modifier = GlanceModifier.height(6.dp))

            // Quick Actions Row
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetActionButton(
                    label = if (palette.isTactical) "+ CATAT" else "+ Transaksi",
                    backgroundColor = palette.primary,
                    textColor = palette.onPrimary,
                    isTactical = palette.isTactical,
                    onClick = launchScreenAction(context, "ADD_TRANSACTION_EXPENSE"),
                    modifier = GlanceModifier.defaultWeight()
                )
                if (!isCompact) {
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    WidgetActionButton(
                        label = "Sync ${snapshot.lastUpdatedTimeText}",
                        backgroundColor = palette.surfaceVariant,
                        textColor = palette.textPrimary,
                        borderColor = palette.border,
                        isTactical = palette.isTactical,
                        onClick = actionRunCallback<RefreshWidgetsAction>()
                    )
                }
            }
        }
    }
}
