package com.example.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.accounting.JournalEntry
import com.example.core.budget.BudgetAllocation
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.calendar.HijriDate
import com.example.core.report.PdfCalendarMode
import com.example.core.util.AmanahFormatters
import com.example.ui.theme.EmeraldDark
import java.util.Calendar
import java.util.Date
import kotlin.math.max

@Immutable
data class MonthlyDataPoint(
    val monthIndex: Int, // 0..11 (Masehi) or 1..12 (Hijriyah)
    val monthLabel: String,
    val incomeAmount: Double,
    val expenseAmount: Double,
    val budgetLimit: Double,
    val fullPeriodLabel: String = monthLabel,
    val year: Int = 0
)

object TrendChartAggregator {
    val HIJRI_SHORT_NAMES = listOf(
        "Muh", "Saf", "Rab I", "Rab II",
        "Jum I", "Jum II", "Raj", "Sya'b",
        "Ram", "Syw", "Dzulq", "Dzulh"
    )

    fun buildSixMonthTrend(
        journalEntries: List<JournalEntry>,
        budgets: List<BudgetAllocation>,
        calendarMode: PdfCalendarMode = PdfCalendarMode.MASEHI,
        hijriOffsetDays: Int = 0,
        anchorDate: Date = Date()
    ): List<MonthlyDataPoint> {
        val list = mutableListOf<MonthlyDataPoint>()
        val totalBudget = budgets.sumOf { it.monthlyLimit }

        if (calendarMode == PdfCalendarMode.HIJRIYAH) {
            val anchorHijri = HijriCalendarEngine.fromGregorian(
                date = anchorDate,
                manualOffsetDays = hijriOffsetDays
            )
            for (i in 5 downTo 0) {
                var targetMonth = anchorHijri.month - i
                var targetYear = anchorHijri.year
                while (targetMonth <= 0) {
                    targetMonth += 12
                    targetYear -= 1
                }
                val shortLabel = HIJRI_SHORT_NAMES.getOrElse(targetMonth - 1) { "Bln $targetMonth" }
                val fullName = HijriDate.monthNames.getOrElse(targetMonth - 1) { "Bulan $targetMonth" }
                val fullPeriodLabel = "$fullName $targetYear H"

                var income = 0.0
                var expense = 0.0

                for (entry in journalEntries) {
                    val (entryHYear, entryHMonth) = if (entry.hijriYear > 0 && entry.hijriMonth in 1..12) {
                        entry.hijriYear to entry.hijriMonth
                    } else {
                        val h = HijriCalendarEngine.fromGregorian(
                            date = entry.gregorianDate,
                            manualOffsetDays = hijriOffsetDays
                        )
                        h.year to h.month
                    }

                    if (entryHYear == targetYear && entryHMonth == targetMonth) {
                        val (inc, exp) = extractIncomeAndExpense(entry)
                        income += inc
                        expense += exp
                    }
                }

                list.add(
                    MonthlyDataPoint(
                        monthIndex = targetMonth,
                        monthLabel = shortLabel,
                        incomeAmount = income,
                        expenseAmount = expense,
                        budgetLimit = totalBudget,
                        fullPeriodLabel = fullPeriodLabel,
                        year = targetYear
                    )
                )
            }
        } else {
            val cal = Calendar.getInstance().apply { time = anchorDate }

            for (i in 5 downTo 0) {
                val mCal = Calendar.getInstance().apply {
                    time = cal.time
                    add(Calendar.MONTH, -i)
                }
                val mIdx = mCal.get(Calendar.MONTH)
                val yIdx = mCal.get(Calendar.YEAR)
                val shortLabel = AmanahFormatters.formatMonthShort(mCal.time)
                val fullPeriodLabel = "${AmanahFormatters.formatMonthYear(mCal.time)} M"

                var income = 0.0
                var expense = 0.0

                for (entry in journalEntries) {
                    val eCal = Calendar.getInstance().apply { time = entry.gregorianDate }
                    if (eCal.get(Calendar.MONTH) == mIdx && eCal.get(Calendar.YEAR) == yIdx) {
                        val (inc, exp) = extractIncomeAndExpense(entry)
                        income += inc
                        expense += exp
                    }
                }

                list.add(
                    MonthlyDataPoint(
                        monthIndex = mIdx,
                        monthLabel = shortLabel,
                        incomeAmount = income,
                        expenseAmount = expense,
                        budgetLimit = totalBudget,
                        fullPeriodLabel = fullPeriodLabel,
                        year = yIdx
                    )
                )
            }
        }
        return list
    }

    private fun extractIncomeAndExpense(entry: JournalEntry): Pair<Double, Double> {
        return if (entry.transactionType == "INFLOW") {
            val inc = entry.lines.filter {
                it.accountId.startsWith("rev_") || it.accountId.startsWith("inc_") ||
                    it.accountId.startsWith("acc_sal") || it.accountId.startsWith("acc_trade") ||
                    it.accountId.startsWith("acc_gift")
            }.sumOf { it.credit }.let { if (it > 0) it else entry.totalDebit }
            inc to 0.0
        } else if (entry.transactionType == "EXPENSE") {
            val expDebit = entry.lines.filter {
                it.accountId.startsWith("exp_") || it.accountId.startsWith("cons_") ||
                    it.accountId.startsWith("acc_living") || it.accountId.startsWith("acc_trans") ||
                    it.accountId.startsWith("acc_util") || it.accountId.startsWith("acc_edu") ||
                    it.accountId.startsWith("acc_health") || it.accountId.startsWith("acc_other_exp")
            }.sumOf { it.debit }
            val exp = if (expDebit > 0) expDebit else entry.totalDebit
            0.0 to exp
        } else {
            0.0 to 0.0
        }
    }
}

@Composable
fun SpendingTrendLineChart(
    journalEntries: List<JournalEntry>,
    budgets: List<BudgetAllocation>,
    isMasked: Boolean = false,
    isTactical: Boolean = false,
    calendarMode: PdfCalendarMode = PdfCalendarMode.MASEHI,
    hijriOffsetDays: Int = 0,
    anchorDate: Date = Date(),
    onCalendarModeChange: ((PdfCalendarMode) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val numberFormat = remember { AmanahFormatters.integerFormat() }

    var activeCalendarMode by remember(calendarMode) { mutableStateOf(calendarMode) }
    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }

    val monthlyData = remember(journalEntries, budgets, activeCalendarMode, hijriOffsetDays, anchorDate) {
        TrendChartAggregator.buildSixMonthTrend(
            journalEntries = journalEntries,
            budgets = budgets,
            calendarMode = activeCalendarMode,
            hijriOffsetDays = hijriOffsetDays,
            anchorDate = anchorDate
        )
    }

    val maxAmount = remember(monthlyData) {
        val peak = monthlyData.maxOfOrNull { max(it.incomeAmount, max(it.expenseAmount, it.budgetLimit)) } ?: 1000000.0
        if (peak <= 0.0) 1000000.0 else peak * 1.25
    }

    val animationProgress = remember { Animatable(0f) }
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    LaunchedEffect(journalEntries.size, activeCalendarMode, anchorDate) {
        animationProgress.snapTo(0f)
        animationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900)
        )
    }

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val errorColor = MaterialTheme.colorScheme.error

    val cardShape = if (isTactical) CutCornerShape(8.dp) else RoundedCornerShape(16.dp)
    val badgeShape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(8.dp)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("spending_trend_line_chart_card"),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Title & Mode Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tren Pengeluaran & Pendapatan",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Visualisasi 6 Bulan ${activeCalendarMode.label} Terakhir & Batas Anggaran",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = badgeShape,
                    color = EmeraldDark.copy(alpha = 0.3f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = activeCalendarMode.label.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Dual-calendar Toggle Chips (Masehi / Hijriyah)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PdfCalendarMode.entries.forEach { mode ->
                    val selected = activeCalendarMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (activeCalendarMode != mode) {
                                activeCalendarMode = mode
                                selectedPointIndex = null
                                onCalendarModeChange?.invoke(mode)
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Mode Kalender ${mode.label}",
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "Kalender ${mode.label}",
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = badgeShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primaryColor.copy(alpha = 0.16f),
                            selectedLabelColor = primaryColor,
                            selectedLeadingIconColor = primaryColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag(
                                if (mode == PdfCalendarMode.HIJRIYAH) "trend_chart_mode_hijri"
                                else "trend_chart_mode_masehi"
                            )
                    )
                }
            }

            // Legend indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(primaryColor))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pendapatan", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(errorColor))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pengeluaran", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Batas Anggaran", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Selected data tooltip if tapped
            if (selectedPointIndex != null && selectedPointIndex in monthlyData.indices) {
                val point = monthlyData[selectedPointIndex!!]
                Surface(
                    shape = badgeShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("trend_chart_tooltip")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Bulan ${point.fullPeriodLabel}:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isMasked) "Masuk: Rp •••" else "Masuk: Rp ${numberFormat.format(point.incomeAmount)}",
                                fontSize = 11.sp,
                                color = primaryColor,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isMasked) "Keluar: Rp •••" else "Keluar: Rp ${numberFormat.format(point.expenseAmount)}",
                                fontSize = 11.sp,
                                color = errorColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            val axisTextColorArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

            // Interactive Line Chart Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(monthlyData) {
                            detectTapGestures { offset ->
                                val hPad = 18.dp.toPx()
                                val usableW = (size.width - hPad * 2f).coerceAtLeast(1f)
                                val stepX = usableW / (monthlyData.size - 1).coerceAtLeast(1)
                                val tappedIndex = (((offset.x - hPad) + stepX / 2f) / stepX)
                                    .toInt()
                                    .coerceIn(0, monthlyData.size - 1)
                                selectedPointIndex = tappedIndex
                            }
                        }
                ) {
                    val width = size.width
                    val height = size.height
                    val horizontalPadding = 18.dp.toPx()
                    val usableWidth = (width - horizontalPadding * 2f).coerceAtLeast(1f)
                    val paddingBottom = 26.dp.toPx()
                    val paddingTop = 12.dp.toPx()
                    val chartHeight = height - paddingBottom - paddingTop
                    val count = monthlyData.size
                    val stepX = if (count > 1) usableWidth / (count - 1) else usableWidth
                    val labelPaint = android.graphics.Paint().apply {
                        color = axisTextColorArgb
                        textSize = 24f
                        textAlign = android.graphics.Paint.Align.CENTER
                    }

                    val yLines = 4
                    for (i in 0..yLines) {
                        val y = paddingTop + (chartHeight / yLines) * i
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        )
                    }

                    // 2. Budget Limit Line (Gold Dotted)
                    if (monthlyData.isNotEmpty() && monthlyData[0].budgetLimit > 0.0) {
                        val budgetY = paddingTop + chartHeight * (1f - (monthlyData[0].budgetLimit / maxAmount).toFloat().coerceIn(0f, 1f))
                        drawLine(
                            color = secondaryColor.copy(alpha = 0.7f),
                            start = Offset(0f, budgetY),
                            end = Offset(width, budgetY),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    }

                    // 3. Construct Smooth Paths for Income & Expense
                    val incomePoints = mutableListOf<Offset>()
                    val expensePoints = mutableListOf<Offset>()

                    for (i in 0 until count) {
                        val x = horizontalPadding + i * stepX
                        val item = monthlyData[i]

                        val normIncome = (item.incomeAmount / maxAmount).toFloat().coerceIn(0f, 1f) * animationProgress.value
                        val normExpense = (item.expenseAmount / maxAmount).toFloat().coerceIn(0f, 1f) * animationProgress.value

                        val yIncome = paddingTop + chartHeight * (1f - normIncome)
                        val yExpense = paddingTop + chartHeight * (1f - normExpense)

                        incomePoints.add(Offset(x, yIncome))
                        expensePoints.add(Offset(x, yExpense))

                        // Draw Month Label on X-axis
                        drawContext.canvas.nativeCanvas.drawText(
                            item.monthLabel,
                            x,
                            height - 4.dp.toPx(),
                            labelPaint
                        )
                    }

                    // Helper to draw smooth bezier path
                    fun drawSmoothCurve(points: List<Offset>, strokeColor: Color, fillColor: Color) {
                        if (points.isEmpty()) return

                        val strokePath = Path().apply {
                            moveTo(points[0].x, points[0].y)
                            for (i in 0 until points.size - 1) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val cx = (p0.x + p1.x) / 2f
                                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                            }
                        }

                        val fillPath = Path().apply {
                            addPath(strokePath)
                            lineTo(points.last().x, paddingTop + chartHeight)
                            lineTo(points.first().x, paddingTop + chartHeight)
                            close()
                        }

                        // Gradient fill
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(fillColor.copy(alpha = 0.35f), fillColor.copy(alpha = 0.02f)),
                                startY = paddingTop,
                                endY = paddingTop + chartHeight
                            )
                        )

                        // Stroke line
                        drawPath(
                            path = strokePath,
                            color = strokeColor,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Data points
                        for ((idx, p) in points.withIndex()) {
                            val isSelected = selectedPointIndex == idx
                            drawCircle(color = onSurfaceColor, radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                                center = p
                            )
                            drawCircle(
                                color = strokeColor,
                                radius = if (isSelected) 4.5.dp.toPx() else 3.dp.toPx(),
                                center = p
                            )
                            if (isSelected) {
                                drawCircle(color = onSurfaceColor,
                                    
                                    radius = 2.dp.toPx(),
                                    center = p
                                )
                            }
                        }
                    }

                    // Draw Income Curve (Emerald)
                    drawSmoothCurve(incomePoints, primaryColor, primaryColor)

                    // Draw Expense Curve (Coral Red)
                    drawSmoothCurve(expensePoints, errorColor, errorColor)
                }
            }
        }
    }
}
