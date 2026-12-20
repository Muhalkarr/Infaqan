package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.analytics.ShariahProjectionEngine
import com.example.core.state.AmanahLedgerUiState
import com.example.core.util.AmanahFormatters
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.isTactical
import java.util.Locale
import kotlin.math.abs

@Composable
fun HaulAndCashflowProjectionCard(
    state: AmanahLedgerUiState,
    isMasked: Boolean = state.securityConfig.isMaskBalance,
    modifier: Modifier = Modifier
) {
    val projection = remember(
        state.recurringTransactions,
        state.journalEntries,
        state.accounts,
        state.budgets,
        state.wallets,
        state.haulStartDate,
        state.nisabThreshold,
        state.isPeriodScoped,
        state.scopedVaultCarryOverBalance
    ) {
        ShariahProjectionEngine.compute(state)
    }

    val isTactical = state.themeMode.isTactical
    val cardShape = if (isTactical) CutCornerShape(10.dp) else RoundedCornerShape(16.dp)
    val subShape = if (isTactical) CutCornerShape(6.dp) else RoundedCornerShape(10.dp)
    val pillShape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(8.dp)
    val titleFont = if (isTactical) ChakraPetchFontFamily else null
    val monoFont = if (isTactical) ShareTechMonoFontFamily else null
    val nf = remember { AmanahFormatters.numberFormat() }
    val idLocale = remember { Locale.forLanguageTag("id-ID") }

    var selectedEmergencyMonths by rememberSaveable { mutableIntStateOf(6) }

    fun maskRp(value: Double, signed: Boolean = false): String {
        if (isMasked) return "Rp ••••••"
        val prefix = when {
            signed && value > 0.0 -> "+Rp "
            value < 0.0 -> "-Rp "
            else -> "Rp "
        }
        return "$prefix${nf.format(abs(value).toLong())}"
    }

    val selectedEmergencyTarget = when (selectedEmergencyMonths) {
        3 -> projection.emergencyTarget3Months
        12 -> projection.emergencyTarget12Months
        else -> projection.emergencyTarget6Months
    }
    val emergencyRatio = if (selectedEmergencyTarget > 0.0) {
        (projection.netUsableLiquidCash / selectedEmergencyTarget).toFloat().coerceIn(0f, 1f)
    } else if (projection.netUsableLiquidCash > 0.0) {
        1f
    } else {
        0f
    }
    val selectedHorizonPoint = projection.horizonPoints.firstOrNull { it.monthsAhead == selectedEmergencyMonths }
        ?: projection.horizonPoints.lastOrNull()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("haul_cashflow_projection_card"),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isTactical) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(pillShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoGraph,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isTactical) "// PROYEKSI HAUL 354H & DANA DARURAT" else "Proyeksi Haul 354 Hari & Arus Kas",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = titleFont,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Berbasis ${projection.activeRecurringCount} transaksi rutin aktif & rata-rata ${projection.activeHistoryMonths} bln histori",
                        fontSize = 11.sp,
                        fontFamily = monoFont,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Proyeksi Arus Kas Bulanan
            Surface(
                shape = subShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Baseline Proyeksi Arus Kas / Bulan",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = titleFont,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ProjectionRow(
                        label = "Proyeksi Pemasukan (Rutin ${maskRp(projection.recurringMonthlyIncome)} • Avg ${maskRp(projection.historicalAvgMonthlyIncome)})",
                        value = maskRp(projection.projectedMonthlyIncome),
                        valueColor = MaterialTheme.colorScheme.primary,
                        monoFont = monoFont
                    )
                    ProjectionRow(
                        label = "Proyeksi Belanja (Rutin ${maskRp(projection.recurringMonthlyExpense)} • Avg ${maskRp(projection.historicalAvgMonthlyExpense)})",
                        value = maskRp(projection.projectedMonthlyExpense),
                        valueColor = MaterialTheme.colorScheme.error,
                        monoFont = monoFont
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ProjectionRow(
                        label = if (projection.projectedMonthlyNetSavings >= 0.0) "Estimasi Surplus / Akumulasi per Bulan" else "Estimasi Defisit Arus Kas per Bulan",
                        value = maskRp(projection.projectedMonthlyNetSavings, signed = true),
                        valueColor = if (projection.projectedMonthlyNetSavings >= 0.0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        monoFont = monoFont
                    )
                }
            }

            // 2. Proyeksi Saldo Saat Haul 354 Hari Terpenuhi
            Surface(
                shape = subShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Proyeksi Saldo Saat Haul Genap",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = titleFont,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = pillShape,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "${projection.haulDaysRemaining} Hari Lagi",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = monoFont,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    ProjectionRow(
                        label = "Estimasi Total Aset di Akhir Haul 354 Hari",
                        value = maskRp(projection.projectedAssetsAtHaul),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        monoFont = monoFont
                    )
                    ProjectionRow(
                        label = "Estimasi Kewajiban Zakat Maal (2,5% Lunar)",
                        value = if (projection.willMeetNisabAtHaul) maskRp(projection.projectedZakatLunarAtHaul) else "Belum Wajib (< Nisab)",
                        valueColor = if (projection.willMeetNisabAtHaul) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        monoFont = monoFont
                    )

                    if (!projection.willMeetNisabAtHaul && projection.estimatedMonthsToReachNisab != null && projection.estimatedMonthsToReachNisab > 0) {
                        Text(
                            text = "Dengan laju surplus saat ini, ambang Nisab diproyeksikan tercapai dalam ±${projection.estimatedMonthsToReachNisab} bulan.",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (projection.willMeetNisabAtHaul) {
                        Text(
                            text = "Status Proyeksi: Tetap di atas Nisab (85g Emas) saat Haul genap. Siapkan dana Zakat sejak dini agar arus kas tidak tertekan.",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. Proyeksi Kebutuhan Dana Darurat (3, 6, 12 Bulan)
            Surface(
                shape = subShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Proyeksi Kebutuhan Dana Darurat",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = titleFont,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Horizon selector (3 / 6 / 12 Bulan)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(3, 6, 12).forEach { months ->
                            val selected = selectedEmergencyMonths == months
                            Surface(
                                shape = pillShape,
                                color = if (selected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.2.dp else 0.8.dp,
                                    color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(pillShape)
                                    .clickable { selectedEmergencyMonths = months }
                                    .testTag("projection_horizon_${months}m")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$months Bulan",
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontFamily = monoFont,
                                        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    ProjectionRow(
                        label = "Kas Bersih Tersedia (di luar hak Infaq Vault)",
                        value = maskRp(projection.netUsableLiquidCash),
                        valueColor = MaterialTheme.colorScheme.primary,
                        monoFont = monoFont
                    )
                    ProjectionRow(
                        label = "Target Dana Darurat ($selectedEmergencyMonths × Belanja Pokok/Bln)",
                        value = maskRp(selectedEmergencyTarget),
                        valueColor = MaterialTheme.colorScheme.secondary,
                        monoFont = monoFont
                    )
                    if (selectedHorizonPoint != null) {
                        ProjectionRow(
                            label = "Proyeksi Kas Bersih dalam $selectedEmergencyMonths Bulan ke Depan",
                            value = maskRp(selectedHorizonPoint.projectedLiquidCash),
                            valueColor = if (selectedHorizonPoint.isEmergencyCovered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            monoFont = monoFont
                        )
                    }

                    LinearProgressIndicator(
                        progress = { emergencyRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(pillShape),
                        color = if (emergencyRatio >= 1f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(14.dp)
                                .padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val covStr = String.format(idLocale, "%.1f", projection.currentCoverageMonths)
                        val infoMsg = when {
                            projection.monthlyEssentialNeed <= 0.0 -> "Catat anggaran atau transaksi belanja agar proyeksi kebutuhan dana darurat dapat dihitung otomatis."
                            projection.netUsableLiquidCash >= selectedEmergencyTarget -> "Ketahanan kas saat ini ±$covStr bulan — sudah memenuhi cadangan dana darurat $selectedEmergencyMonths bulan."
                            projection.monthsToReach6MonthEmergency != null && projection.monthsToReach6MonthEmergency > 0 && selectedEmergencyMonths == 6 ->
                                "Ketahanan saat ini ±$covStr bulan. Target 6 bulan dapat tercapai dalam ±${projection.monthsToReach6MonthEmergency} bulan dengan laju surplus berjalan."
                            else -> "Ketahanan kas bersih saat ini ±$covStr bulan. Pertahankan alokasi tabungan rutin atau pangkas belanja non-primer."
                        }
                        Text(
                            text = infoMsg,
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectionRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    monoFont: androidx.compose.ui.text.font.FontFamily?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = monoFont,
            color = valueColor
        )
    }
}
