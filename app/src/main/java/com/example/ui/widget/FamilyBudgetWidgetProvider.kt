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
import com.example.core.sync.FamilyLedgerManager
import com.example.core.util.AmanahFormatters

class FamilyBudgetWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FamilyBudgetGlanceWidget()
}

class FamilyBudgetGlanceWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_SIZE = DpSize(180.dp, 110.dp)
        private val EXPANDED_SIZE = DpSize(270.dp, 130.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, EXPANDED_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = AmanahWidgetSnapshotLoader.load(context)
        val cached = FamilyLedgerManager.readWidgetCache(context)
        provideContent {
            FamilyBudgetContent(context = context, snapshot = snapshot, cached = cached)
        }
    }

    @Composable
    private fun FamilyBudgetContent(
        context: Context,
        snapshot: AmanahWidgetSnapshot,
        cached: FamilyLedgerManager.Companion.CachedFamilyBudget
    ) {
        val size = LocalSize.current
        val palette = snapshot.themePalette
        val isWide = size.width >= 240.dp
        val fontFamily = if (palette.isTactical) FontFamily.Monospace else FontFamily.SansSerif
        val budgetRatio = if (cached.monthlyBudgetIdr > 0.0) {
            (cached.spentThisMonthIdr / cached.monthlyBudgetIdr).toFloat().coerceIn(0f, 1f)
        } else 0f
        val isOverBudget = cached.monthlyBudgetIdr > 0.0 && cached.spentThisMonthIdr > cached.monthlyBudgetIdr

        WidgetOuterCard(
            palette = palette,
            onCardClick = launchScreenAction(context, "BACKUP_RESTORE")
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (cached.hasActiveFamily && cached.familyName.isNotBlank()) cached.familyName else "Kas Keluarga",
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
                val badgeText = when {
                    !cached.hasActiveFamily -> "OFFLINE"
                    cached.pendingApprovals > 0 -> "${cached.pendingApprovals} PENDING"
                    else -> "${cached.memberCount} ANGGOTA"
                }
                WidgetBadgePill(
                    text = badgeText,
                    backgroundColor = if (cached.pendingApprovals > 0) palette.warningAccent else palette.surfaceVariant,
                    textColor = if (cached.pendingApprovals > 0) palette.onPrimary else palette.textSecondary,
                    isTactical = palette.isTactical
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            if (!cached.hasActiveFamily) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ColorProvider(palette.surfaceVariant))
                        .cornerRadius(if (palette.isTactical) 8.dp else 12.dp)
                        .padding(horizontal = 9.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "Belum terhubung ke grup keluarga",
                        style = TextStyle(
                            color = ColorProvider(palette.textPrimary),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = "Buat atau gabung lewat kode undangan di Sinkronisasi.",
                        style = TextStyle(
                            color = ColorProvider(palette.textSecondary),
                            fontSize = 9.5.sp,
                            fontFamily = fontFamily
                        ),
                        maxLines = 2
                    )
                }
            } else {
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ColorProvider(palette.surfaceVariant))
                        .cornerRadius(if (palette.isTactical) 8.dp else 12.dp)
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                ) {
                    val spentStr = if (snapshot.shouldMaskAmounts) "${snapshot.currencySymbol} ••••••"
                    else "Rp ${AmanahFormatters.formatInteger(cached.spentThisMonthIdr)}"
                    val budgetStr = if (cached.monthlyBudgetIdr > 0.0) {
                        if (snapshot.shouldMaskAmounts) "••••" else "Rp ${AmanahFormatters.formatInteger(cached.monthlyBudgetIdr)}"
                    } else "Belum diatur"

                    Text(
                        text = "Terpakai Bulan Ini: $spentStr",
                        style = TextStyle(
                            color = ColorProvider(if (isOverBudget) palette.warningAccent else palette.textPrimary),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = "Anggaran: $budgetStr (${(budgetRatio * 100).toInt()}%)",
                        style = TextStyle(
                            color = ColorProvider(palette.textSecondary),
                            fontSize = 9.5.sp,
                            fontFamily = fontFamily
                        ),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.height(6.dp))
                WidgetSegmentedProgressBar(
                    ratio = budgetRatio,
                    fillColor = if (isOverBudget) palette.warningAccent else palette.primary,
                    trackColor = palette.surfaceVariant,
                    isTactical = palette.isTactical,
                    totalSegments = if (isWide) 12 else 8,
                    barHeight = 5.dp
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())
            Spacer(modifier = GlanceModifier.height(6.dp))

            WidgetActionButton(
                label = if (cached.pendingApprovals > 0) "Tinjau Persetujuan (${cached.pendingApprovals})" else "Buka Kas Keluarga",
                backgroundColor = palette.primary,
                textColor = palette.onPrimary,
                isTactical = palette.isTactical,
                onClick = launchScreenAction(context, "BACKUP_RESTORE"),
                modifier = GlanceModifier.fillMaxWidth()
            )
        }
    }
}
