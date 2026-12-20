package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.accounting.Account
import com.example.core.accounting.JournalEntry
import com.example.core.analytics.HijriMonthComparisonEngine
import com.example.core.util.AmanahFormatters
import java.util.Date
import java.util.Locale

@Composable
fun HijriMonthComparisonCard(
    journalEntries: List<JournalEntry>,
    accounts: List<Account>,
    hijriOffsetDays: Int,
    anchorDate: Date,
    isMasked: Boolean,
    isTactical: Boolean
) {
    var monthsWindow by remember { mutableIntStateOf(6) }
    val report = remember(journalEntries, accounts, monthsWindow, hijriOffsetDays, anchorDate) {
        HijriMonthComparisonEngine.analyze(
            journalEntries = journalEntries,
            accounts = accounts,
            monthsCount = monthsWindow,
            hijriOffsetDays = hijriOffsetDays,
            anchorDate = anchorDate
        )
    }

    val cardShape = if (isTactical) CutCornerShape(8.dp) else RoundedCornerShape(14.dp)
    val incomeColor = MaterialTheme.colorScheme.primary
    val expenseColor = MaterialTheme.colorScheme.error
    val infaqColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hijri_mom_comparison_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = cardShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Perbandingan Bulan Hijriah (MoM)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Perubahan arus kas, belanja & infaq antarbulan Qamariyah",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 6).forEach { count ->
                        FilterChip(
                            selected = monthsWindow == count,
                            onClick = { monthsWindow = count },
                            label = { Text("${count} Bln", fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("hijri_mom_window_$count")
                        )
                    }
                }
            }

            // Ringkasan Delta MoM Bulan Terbaru
            val latest = report.latestMonth
            if (latest != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DeltaBadgePill(
                        label = "Pemasukan",
                        deltaPercent = latest.incomeMoMPercent,
                        accent = incomeColor,
                        modifier = Modifier.weight(1f)
                    )
                    DeltaBadgePill(
                        label = "Belanja",
                        deltaPercent = latest.expenseMoMPercent,
                        accent = expenseColor,
                        modifier = Modifier.weight(1f)
                    )
                    DeltaBadgePill(
                        label = "Infaq",
                        deltaPercent = latest.infaqMoMPercent,
                        accent = infaqColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Legend
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = incomeColor, label = "Masuk")
                LegendDot(color = expenseColor, label = "Belanja")
                LegendDot(color = infaqColor, label = "Infaq/Zakat")
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Grouped Bar Chart (Canvas uses DrawScope size dynamically)
            val snapshots = report.snapshots
            val maxVal = report.maxBarValue.coerceAtLeast(1.0)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val width = size.width
                val height = size.height
                val slotCount = snapshots.size.coerceAtLeast(1)
                val slotWidth = width / slotCount

                // Horizontal reference lines
                for (step in 1..3) {
                    val y = height - (height * step / 4f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                snapshots.forEachIndexed { index, snap ->
                    val slotStart = index * slotWidth
                    val groupPadding = slotWidth * 0.16f
                    val usableWidth = (slotWidth - groupPadding * 2f).coerceAtLeast(12f)
                    val barGap = usableWidth * 0.08f
                    val singleBarWidth = ((usableWidth - barGap * 2f) / 3f).coerceAtLeast(4f)

                    val values = listOf(
                        snap.income to incomeColor,
                        snap.expense to expenseColor,
                        snap.infaq to infaqColor
                    )

                    values.forEachIndexed { barIdx, (value, color) ->
                        val ratio = (value / maxVal).toFloat().coerceIn(0f, 1f)
                        val barHeight = (height * 0.92f) * ratio
                        val x = slotStart + groupPadding + barIdx * (singleBarWidth + barGap)
                        val y = height - barHeight
                        if (barHeight > 0f) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x, y),
                                size = Size(singleBarWidth, barHeight),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }
            }

            // Label sumbu X
            Row(modifier = Modifier.fillMaxWidth()) {
                snapshots.forEach { snap ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = snap.shortLabel,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))

            // Daftar ringkas 3 bulan terakhir
            snapshots.reversed().take(4).forEach { snap ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snap.monthName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${snap.transactionCount} mutasi • Bersih: ${if (isMasked) "Rp •••" else AmanahFormatters.formatRupiah(snap.netSavings)}",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isMasked) "+Rp •••" else "+${AmanahFormatters.formatRupiah(snap.income)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = incomeColor
                        )
                        Text(
                            text = if (isMasked) "-Rp ••• | Infaq •••" else "-${AmanahFormatters.formatRupiah(snap.expense)} • Infaq ${AmanahFormatters.formatRupiah(snap.infaq)}",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeltaBadgePill(
    label: String,
    deltaPercent: Double?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val formatted = if (deltaPercent == null) {
        "Baru"
    } else {
        val sign = if (deltaPercent >= 0) "+" else ""
        "$sign${String.format(Locale.US, "%.1f", deltaPercent)}%"
    }
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = formatted, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
