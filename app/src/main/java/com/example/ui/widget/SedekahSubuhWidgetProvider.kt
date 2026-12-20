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
import androidx.glance.action.actionParametersOf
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class SedekahSubuhWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SedekahSubuhGlanceWidget()
}

class SedekahSubuhGlanceWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_SIZE = DpSize(135.dp, 110.dp)
        private val WIDE_SIZE = DpSize(240.dp, 120.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, WIDE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = AmanahWidgetSnapshotLoader.load(context)
        provideContent {
            SedekahSubuhContent(context = context, snapshot = snapshot)
        }
    }

    @Composable
    private fun SedekahSubuhContent(
        context: Context,
        snapshot: AmanahWidgetSnapshot
    ) {
        val size = LocalSize.current
        val palette = snapshot.themePalette
        val isWide = size.width >= 210.dp
        val fontFamily = if (palette.isTactical) FontFamily.Monospace else FontFamily.SansSerif
        val title = if (palette.isTactical) "FAJAR // SEDEKAH" else "Sedekah Subuh"

        WidgetOuterCard(
            palette = palette,
            onCardClick = launchScreenAction(context, "SEDEKAH_SUBUH")
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        color = ColorProvider(palette.primary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
                WidgetBadgePill(
                    text = if (snapshot.sedekahDoneToday) "SUDAH" else "BELUM",
                    backgroundColor = if (snapshot.sedekahDoneToday) palette.primaryContainer else palette.secondary.copy(alpha = 0.2f),
                    textColor = if (snapshot.sedekahDoneToday) palette.onPrimaryContainer else palette.secondary,
                    isTactical = palette.isTactical
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Streak display
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${snapshot.sedekahStreak}",
                    style = TextStyle(
                        color = ColorProvider(palette.textPrimary),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
                Text(
                    text = "Hari / Target ${snapshot.sedekahTargetDays}h",
                    style = TextStyle(
                        color = ColorProvider(palette.textSecondary),
                        fontSize = 10.sp,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // 7-day consistency indicator strip
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                snapshot.sedekahLast7DaysCompleted.forEachIndexed { idx, done ->
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .height(7.dp)
                            .background(
                                ColorProvider(
                                    when {
                                        done -> palette.primary
                                        idx == 6 -> palette.secondary.copy(alpha = 0.45f)
                                        else -> palette.surfaceVariant
                                    }
                                )
                            )
                            .cornerRadius(if (palette.isTactical) 2.dp else 4.dp)
                    ) {}
                    if (idx < snapshot.sedekahLast7DaysCompleted.lastIndex) {
                        Spacer(modifier = GlanceModifier.width(3.dp))
                    }
                }
            }

            if (isWide) {
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = if (snapshot.sedekahDoneToday) {
                        "Hari ini: ${snapshot.formatMoney(snapshot.sedekahTodayAmount)} • Total: ${snapshot.formatMoney(snapshot.sedekahTotalContributions)}"
                    } else {
                        "Total istiqomah: ${snapshot.formatMoney(snapshot.sedekahTotalContributions)}"
                    },
                    style = TextStyle(
                        color = ColorProvider(palette.textSecondary),
                        fontSize = 10.sp,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())
            Spacer(modifier = GlanceModifier.height(6.dp))

            val lockRequiresAuth = snapshot.isPinEnabled && snapshot.isSessionLocked
            if (isWide && !lockRequiresAuth) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WidgetActionButton(
                        label = "+ Rp 10rb Kilat",
                        backgroundColor = palette.primary,
                        textColor = palette.onPrimary,
                        isTactical = palette.isTactical,
                        onClick = actionRunCallback<QuickSedekahSubuhAction>(
                            actionParametersOf(QuickSedekahSubuhAction.KEY_AMOUNT to 10_000.0)
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    WidgetActionButton(
                        label = "Isi Nominal",
                        backgroundColor = palette.surfaceVariant,
                        textColor = palette.textPrimary,
                        borderColor = palette.border,
                        isTactical = palette.isTactical,
                        onClick = launchScreenAction(context, "SEDEKAH_SUBUH")
                    )
                }
            } else {
                WidgetActionButton(
                    label = if (lockRequiresAuth) "Buka & Catat Subuh" else "+ 10rb Sedekah Subuh",
                    backgroundColor = palette.primary,
                    textColor = palette.onPrimary,
                    isTactical = palette.isTactical,
                    onClick = if (lockRequiresAuth) {
                        launchScreenAction(context, "SEDEKAH_SUBUH")
                    } else {
                        actionRunCallback<QuickSedekahSubuhAction>(
                            actionParametersOf(QuickSedekahSubuhAction.KEY_AMOUNT to 10_000.0)
                        )
                    },
                    modifier = GlanceModifier.fillMaxWidth()
                )
            }
        }
    }
}
