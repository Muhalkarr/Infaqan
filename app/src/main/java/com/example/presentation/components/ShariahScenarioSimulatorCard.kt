package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.analytics.ScenarioInput
import com.example.core.analytics.ShariahFinancialProjection
import com.example.core.analytics.ShariahScenarioSimulatorEngine
import com.example.core.util.AmanahFormatters
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Kartu Simulasi "What-If" Arus Kas, Harga Emas, dan Proyeksi Zakat Maal saat Haul.
 */
@Composable
fun ShariahScenarioSimulatorCard(
    projection: ShariahFinancialProjection,
    currentGoldPricePerGram: Double,
    currencySymbol: String = "Rp",
    isMasked: Boolean = false
) {
    val nf = AmanahFormatters.numberFormat()
    var extraSavingMillion by remember { mutableFloatStateOf(0f) } // 0..10 jt/bln (step 0.5)
    var goldDeltaPct by remember { mutableFloatStateOf(0f) } // -30..+50%
    var expenseReductionPct by remember { mutableFloatStateOf(0f) } // 0..50%

    val scenarioInput = remember(extraSavingMillion, goldDeltaPct, expenseReductionPct) {
        ScenarioInput(
            extraMonthlySavingIdr = extraSavingMillion.toDouble() * 1_000_000.0,
            goldPriceChangePercent = goldDeltaPct.toDouble(),
            expenseReductionPercent = expenseReductionPct.toDouble()
        )
    }
    val simResult = remember(projection, currentGoldPricePerGram, scenarioInput) {
        ShariahScenarioSimulatorEngine.simulate(
            baseline = projection,
            currentGoldPricePerGram = currentGoldPricePerGram,
            input = scenarioInput
        )
    }

    fun formatMoney(amount: Double): String {
        return if (isMasked) "$currencySymbol •••••" else "$currencySymbol ${nf.format(amount.toLong())}"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shariah_scenario_simulator_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Simulator What-If Arus Kas & Zakat",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Uji skenario tabungan ekstra, efisiensi belanja, dan naik-turun harga emas.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = {
                        extraSavingMillion = 0f
                        goldDeltaPct = 0f
                        expenseReductionPct = 0f
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("simulator_reset_button")
                ) {
                    Text("Reset", fontSize = 11.5.sp)
                }
            }

            // Quick Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        extraSavingMillion = 1.5f
                        expenseReductionPct = 15f
                        goldDeltaPct = 0f
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("simulator_preset_hemat")
                ) {
                    Text("Hemat 15% + Tabung 1,5jt", fontSize = 11.sp)
                }
                FilledTonalButton(
                    onClick = {
                        extraSavingMillion = 0f
                        expenseReductionPct = 0f
                        goldDeltaPct = 20f
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("simulator_preset_gold_up")
                ) {
                    Text("Emas +20%", fontSize = 11.sp)
                }
                FilledTonalButton(
                    onClick = {
                        extraSavingMillion = 3.0f
                        expenseReductionPct = 20f
                        goldDeltaPct = 10f
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("simulator_preset_akselerasi")
                ) {
                    Text("Akselerasi Halal", fontSize = 11.sp)
                }
            }

            // Sliders
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tambahan Tabungan / Bulan", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (isMasked) "••••" else "+$currencySymbol ${nf.format((extraSavingMillion * 1_000_000f).toLong())}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = extraSavingMillion,
                    onValueChange = { extraSavingMillion = (it * 2f).roundToInt() / 2f },
                    valueRange = 0f..10f,
                    modifier = Modifier.testTag("simulator_slider_extra_saving")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Efisiensi Pengeluaran Bulanan", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = "-${expenseReductionPct.roundToInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = expenseReductionPct,
                    onValueChange = { expenseReductionPct = it.roundToInt().toFloat() },
                    valueRange = 0f..50f,
                    modifier = Modifier.testTag("simulator_slider_expense_cut")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Perubahan Harga Emas (Nisab)", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    val pctInt = goldDeltaPct.roundToInt()
                    Text(
                        text = "${if (pctInt > 0) "+" else ""}$pctInt%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Slider(
                    value = goldDeltaPct,
                    onValueChange = { goldDeltaPct = it.roundToInt().toFloat() },
                    valueRange = -30f..50f,
                    modifier = Modifier.testTag("simulator_slider_gold_delta")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Simulation Results Summary
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("simulator_result_summary")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Proyeksi Aset Saat Haul", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = formatMoney(simResult.simulatedAssetsAtHaul),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Selisih vs Baseline", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val deltaPrefix = if (simResult.haulAssetsDelta >= 0.0) "+" else ""
                        Text(
                            text = if (isMasked) "••••" else "$deltaPrefix$currencySymbol ${nf.format(simResult.haulAssetsDelta.toLong())}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (simResult.haulAssetsDelta >= 0.0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Nisab Emas 85g Simulasi", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatMoney(simResult.simulatedNisabThreshold), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Estimasi Zakat Maal (2,5%)", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (simResult.simulatedWillMeetNisab) {
                                formatMoney(simResult.simulatedZakatAtHaul)
                            } else {
                                "Belum Wajib (Di Bawah Nisab)"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (simResult.simulatedWillMeetNisab) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ketahanan Dana Darurat", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = String.format(
                                Locale.forLanguageTag("id-ID"),
                                "%.1f bln (awal %.1f bln)",
                                simResult.simulatedCoverageMonths,
                                simResult.baselineCoverageMonths
                            ),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
