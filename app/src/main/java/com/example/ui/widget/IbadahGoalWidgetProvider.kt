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
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class IbadahGoalWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = IbadahGoalGlanceWidget()
}

class IbadahGoalGlanceWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_SIZE = DpSize(180.dp, 110.dp)
        private val WIDE_SIZE = DpSize(270.dp, 125.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, WIDE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = AmanahWidgetSnapshotLoader.load(context)
        provideContent {
            IbadahGoalContent(context = context, snapshot = snapshot)
        }
    }

    @Composable
    private fun IbadahGoalContent(
        context: Context,
        snapshot: AmanahWidgetSnapshot
    ) {
        val size = LocalSize.current
        val palette = snapshot.themePalette
        val isWide = size.width >= 240.dp
        val fontFamily = if (palette.isTactical) FontFamily.Monospace else FontFamily.SansSerif
        val goal = snapshot.selectedGoal
        val header = if (palette.isTactical) "GOALS // TARGET IBADAH" else "Target Tabungan Ibadah"

        WidgetOuterCard(
            palette = palette,
            onCardClick = launchScreenAction(context, "IBADAH_GOALS")
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = header,
                    style = TextStyle(
                        color = ColorProvider(palette.primary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                if (snapshot.goals.size > 1) {
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    WidgetBadgePill(
                        text = "<",
                        backgroundColor = palette.surfaceVariant,
                        textColor = palette.textPrimary,
                        isTactical = palette.isTactical,
                        onClick = actionRunCallback<CycleIbadahGoalAction>(
                            actionParametersOf(CycleIbadahGoalAction.KEY_DIRECTION to -1)
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    WidgetBadgePill(
                        text = "${snapshot.selectedGoalIndex + 1}/${snapshot.goals.size}",
                        backgroundColor = palette.primaryContainer,
                        textColor = palette.onPrimaryContainer,
                        isTactical = palette.isTactical
                    )
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    WidgetBadgePill(
                        text = ">",
                        backgroundColor = palette.surfaceVariant,
                        textColor = palette.textPrimary,
                        isTactical = palette.isTactical,
                        onClick = actionRunCallback<CycleIbadahGoalAction>(
                            actionParametersOf(CycleIbadahGoalAction.KEY_DIRECTION to 1)
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            if (goal != null) {
                val pct = (goal.progressRatio * 100f).toInt().coerceIn(0, 100)
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = goal.title,
                            style = TextStyle(
                                color = ColorProvider(palette.textPrimary),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = "${goal.category.displayName} • ${goal.targetHijriYearMonth}",
                            style = TextStyle(
                                color = ColorProvider(palette.textSecondary),
                                fontSize = 10.sp,
                                fontFamily = fontFamily
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = "$pct%",
                        style = TextStyle(
                            color = ColorProvider(if (goal.isCompleted) palette.primary else palette.secondary),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        ),
                        maxLines = 1
                    )
                }

                Spacer(modifier = GlanceModifier.height(7.dp))

                WidgetSegmentedProgressBar(
                    ratio = goal.progressRatio,
                    fillColor = if (goal.isCompleted) palette.primary else palette.secondary,
                    trackColor = palette.surfaceVariant,
                    isTactical = palette.isTactical,
                    totalSegments = if (isWide) 12 else 8
                )

                Spacer(modifier = GlanceModifier.height(6.dp))

                Text(
                    text = "Terkumpul ${snapshot.formatMoney(goal.currentAccumulated)} / ${snapshot.formatMoney(goal.targetAmount)}",
                    style = TextStyle(
                        color = ColorProvider(palette.textSecondary),
                        fontSize = 10.sp,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1
                )
            } else {
                Text(
                    text = "Belum ada target ibadah aktif",
                    style = TextStyle(
                        color = ColorProvider(palette.textPrimary),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    maxLines = 1
                )
                Text(
                    text = "Mulai rencanakan Qurban, Umroh, atau Dana Darurat.",
                    style = TextStyle(
                        color = ColorProvider(palette.textSecondary),
                        fontSize = 10.sp,
                        fontFamily = fontFamily
                    ),
                    maxLines = 2
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())
            Spacer(modifier = GlanceModifier.height(6.dp))

            WidgetActionButton(
                label = if (goal != null) "+ Setor / Kelola Target" else "+ Buat Target Ibadah",
                backgroundColor = palette.primary,
                textColor = palette.onPrimary,
                isTactical = palette.isTactical,
                onClick = launchScreenAction(context, "IBADAH_GOALS"),
                modifier = GlanceModifier.fillMaxWidth()
            )
        }
    }
}
