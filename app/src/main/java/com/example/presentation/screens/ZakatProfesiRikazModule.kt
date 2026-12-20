package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.AmanahHapticEngine
import com.example.core.zakat.ZakatProfesiCalculation
import com.example.core.zakat.ZakatProfesiPeriodMode
import com.example.core.zakat.ZakatRikazCalculation
import com.example.core.util.AmanahFormatters

/**
 * Tab Zakat Profesi (Penghasilan) mendukung mode Tahunan (Pendapatan Bersih vs Nisab 85g Emas)
 * dan mode Bulanan (Rincian Gaji vs Nisab 524 kg Beras).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZakatProfesiEnhancedTab(
    calc: ZakatProfesiCalculation,
    goldPricePerGram: Double,
    onUpdate: (ZakatProfesiCalculation) -> Unit,
    onTunaikan: (Double) -> Unit
) {
    val nf = AmanahFormatters.numberFormat()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    // Sinkronkan harga emas global jika berbeda
    val effectiveCalc = remember(calc, goldPricePerGram) {
        if (calc.annualGoldPricePerGram != goldPricePerGram) {
            calc.copy(annualGoldPricePerGram = goldPricePerGram)
        } else {
            calc
        }
    }

    var annualNetText by remember(effectiveCalc.periodMode, effectiveCalc.annualNetIncome) {
        mutableStateOf(
            if (effectiveCalc.annualNetIncome > 0.0) effectiveCalc.annualNetIncome.toLong().toString() else ""
        )
    }
    var monthlySalaryText by remember(effectiveCalc.monthlyGrossSalary) {
        mutableStateOf(effectiveCalc.monthlyGrossSalary.toLong().toString())
    }
    var bonusText by remember(effectiveCalc.monthlyAllowanceAndOther) {
        mutableStateOf(effectiveCalc.monthlyAllowanceAndOther.toLong().toString())
    }
    var basicExpenseText by remember(effectiveCalc.monthlyEssentialExpenses) {
        mutableStateOf(effectiveCalc.monthlyEssentialExpenses.toLong().toString())
    }
    var debtPaymentText by remember(effectiveCalc.monthlyDebtInstallment) {
        mutableStateOf(effectiveCalc.monthlyDebtInstallment.toLong().toString())
    }
    var ricePriceText by remember(effectiveCalc.ricePricePerKg) {
        mutableStateOf(effectiveCalc.ricePricePerKg.toLong().toString())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Mode Selector: Tahunan (Pendapatan Bersih) vs Bulanan
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ZakatProfesiPeriodMode.entries.forEach { mode ->
                    val isSelected = effectiveCalc.periodMode == mode
                    val tag = if (mode == ZakatProfesiPeriodMode.ANNUAL_NET) {
                        "profesi_mode_annual_btn"
                    } else {
                        "profesi_mode_monthly_btn"
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                AmanahHapticEngine.performKeyClick(haptic, context)
                                onUpdate(effectiveCalc.copy(periodMode = mode))
                            }
                            .testTag(tag),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Work,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (mode == ZakatProfesiPeriodMode.ANNUAL_NET) "Tahunan (Netto)" else "Bulanan (Rinci)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Result Banner
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (effectiveCalc.isObligatory) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.dp,
                if (effectiveCalc.isObligatory) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (effectiveCalc.isObligatory) {
                                if (effectiveCalc.periodMode == ZakatProfesiPeriodMode.ANNUAL_NET) {
                                    "WAJIB ZAKAT PROFESI TAHUNAN (2.5%)"
                                } else {
                                    "WAJIB ZAKAT PROFESI BULANAN (2.5%)"
                                }
                            } else {
                                "BELUM MENCAPAI NISAB"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (effectiveCalc.isObligatory) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Rp ${nf.format(effectiveCalc.zakatPayableAmount)}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = if (effectiveCalc.isObligatory) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.testTag("zakat_profesi_payable_text")
                        )
                    }

                    if (effectiveCalc.isObligatory) {
                        Button(
                            onClick = { onTunaikan(effectiveCalc.zakatPayableAmount) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tunaikan_zakat_profesi_btn")
                        ) {
                            Text("Tunaikan", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val nisabProgress = if (effectiveCalc.nisabThreshold > 0.0) {
                    (effectiveCalc.taxableBase / effectiveCalc.nisabThreshold).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
                LinearProgressIndicator(
                    progress = { nisabProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (effectiveCalc.isObligatory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (effectiveCalc.periodMode == ZakatProfesiPeriodMode.ANNUAL_NET) {
                            "Netto/Thn: Rp ${nf.format(effectiveCalc.taxableBase)}"
                        } else {
                            "Netto/Bln: Rp ${nf.format(effectiveCalc.netMonthlyIncome)}"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (effectiveCalc.periodMode == ZakatProfesiPeriodMode.ANNUAL_NET) {
                            "Nisab 85g Emas: Rp ${nf.format(effectiveCalc.annualNisabThreshold)}"
                        } else {
                            "Nisab: Rp ${nf.format(effectiveCalc.nisabThreshold)} (524 kg)"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (effectiveCalc.periodMode == ZakatProfesiPeriodMode.ANNUAL_NET) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (effectiveCalc.isObligatory) {
                            "Setara dicicil Rp ${nf.format(effectiveCalc.monthlyInstallmentEquivalent)} / bulan jika dibayarkan rutin."
                        } else {
                            "Kekurangan menuju Nisab 85g emas: Rp ${nf.format(effectiveCalc.shortageToNisab)}"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (effectiveCalc.periodMode == ZakatProfesiPeriodMode.ANNUAL_NET) {
            Text("Input Pendapatan Bersih Tahunan", fontWeight = FontWeight.Bold, fontSize = 14.sp)

            OutlinedTextField(
                value = annualNetText,
                onValueChange = { input ->
                    val cleaned = input.filter { it.isDigit() }
                    annualNetText = cleaned
                    val annualVal = cleaned.toDoubleOrNull() ?: 0.0
                    onUpdate(effectiveCalc.copy(annualNetIncome = annualVal))
                },
                label = { Text("Pendapatan Bersih Tahunan (Annual Net Income)") },
                supportingText = {
                    Text("Total gaji + tunjangan + bonus setahun setelah dikurangi kebutuhan pokok & cicilan hutang jatuh tempo.")
                },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("zakat_profesi_annual_net_input")
            )

            Text(
                text = "Simulasi Nominal Cepat:",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val presets = listOf(
                    "90 Jt" to 90_000_000.0,
                    "120 Jt" to 120_000_000.0,
                    "150 Jt" to 150_000_000.0,
                    "240 Jt" to 240_000_000.0,
                    "500 Jt" to 500_000_000.0
                )
                presets.forEach { (label, amount) ->
                    val isPresetSelected = effectiveCalc.annualNetIncome.toLong() == amount.toLong()
                    FilterChip(
                        selected = isPresetSelected,
                        onClick = {
                            AmanahHapticEngine.performKeyClick(haptic, context)
                            annualNetText = amount.toLong().toString()
                            onUpdate(effectiveCalc.copy(annualNetIncome = amount))
                        },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
        } else {
            Text("Komponen Pendapatan & Beban Pokok Bulanan", fontWeight = FontWeight.Bold, fontSize = 14.sp)

            OutlinedTextField(
                value = monthlySalaryText,
                onValueChange = {
                    monthlySalaryText = it.filter { ch -> ch.isDigit() }
                    val salary = monthlySalaryText.toDoubleOrNull() ?: 0.0
                    onUpdate(effectiveCalc.copy(monthlyGrossSalary = salary))
                },
                label = { Text("Gaji Pokok & Tunjangan Rutin Bulanan") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = bonusText,
                onValueChange = {
                    bonusText = it.filter { ch -> ch.isDigit() }
                    val bonus = bonusText.toDoubleOrNull() ?: 0.0
                    onUpdate(effectiveCalc.copy(monthlyAllowanceAndOther = bonus))
                },
                label = { Text("Pendapatan Tambahan / Bonus / THR") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = basicExpenseText,
                onValueChange = {
                    basicExpenseText = it.filter { ch -> ch.isDigit() }
                    val basic = basicExpenseText.toDoubleOrNull() ?: 0.0
                    onUpdate(effectiveCalc.copy(monthlyEssentialExpenses = basic))
                },
                label = { Text("Pengeluaran Kebutuhan Pokok Primer (Haajah Ashliyyah)") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = debtPaymentText,
                onValueChange = {
                    debtPaymentText = it.filter { ch -> ch.isDigit() }
                    val debt = debtPaymentText.toDoubleOrNull() ?: 0.0
                    onUpdate(effectiveCalc.copy(monthlyDebtInstallment = debt))
                },
                label = { Text("Cicilan Hutang Jatuh Tempo Bulanan") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = ricePriceText,
                onValueChange = {
                    ricePriceText = it.filter { ch -> ch.isDigit() }
                    val price = ricePriceText.toDoubleOrNull() ?: 15000.0
                    onUpdate(effectiveCalc.copy(ricePricePerKg = price))
                },
                label = { Text("Harga Beras per Kg (Standar Nisab 524 Kg)") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (effectiveCalc.isNetMethod) "Metode Netto (Fatwa MUI)" else "Metode Bruto",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (effectiveCalc.isNetMethod) {
                                "Penghasilan dikurangi kebutuhan pokok & cicilan hutang sebelum dikalikan 2.5%."
                            } else {
                                "Total penghasilan kotor langsung dihisab 2.5% jika mencapai nisab."
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = effectiveCalc.isNetMethod,
                        onCheckedChange = {
                            AmanahHapticEngine.performKeyClick(haptic, context)
                            onUpdate(effectiveCalc.copy(isNetMethod = it))
                        }
                    )
                }
            }
        }

        // Landasan Fiqih Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Landasan Syariah Zakat Profesi (Penghasilan):",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "• QS. Al-Baqarah: 267 & Fatwa MUI No. 3/2003 serta SK Ketua BAZNAS RI: Penghasilan halal yang mencapai nisab tahunan setara 85 gram emas wajib ditunaikan zakatnya sebesar 2.5%.\n" +
                        "• Mode Tahunan menggunakan pendapatan bersih setahun terhadap nisab 85g emas; mode Bulanan menggunakan qiyas hasil bumi 524 kg makanan pokok.",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(36.dp))
    }
}

/**
 * Tab Zakat Rikaz (Barang Temuan / Harta Terpendam / Rezeki Nomplok Windfall).
 * Kewajiban tetap 20% (Al-Khumus) tanpa syarat Nisab maupun Haul.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZakatRikazTab(
    calc: ZakatRikazCalculation,
    onUpdate: (ZakatRikazCalculation) -> Unit,
    onTunaikan: (Double, String) -> Unit
) {
    val nf = AmanahFormatters.numberFormat()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    var amountText by remember(calc.discoveredAmount) {
        mutableStateOf(if (calc.discoveredAmount > 0.0) calc.discoveredAmount.toLong().toString() else "")
    }
    var sourceText by remember(calc.treasureSource) { mutableStateOf(calc.treasureSource) }
    var notesText by remember(calc.notes) { mutableStateOf(calc.notes) }

    val sourcePresets = listOf(
        "Barang Temuan / Harta Terpendam (Rikaz)",
        "Rezeki Nomplok / Windfall Tak Terduga",
        "Bonus / Hadiah Kontes Halal Sekali Terima",
        "Hasil Tambang / Aset Alam Temuan"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Result Banner
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (calc.isObligatory) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.dp,
                if (calc.isObligatory) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (calc.isObligatory) {
                                "WAJIB ZAKAT RIKAZ 20% (AL-KHUMUS)"
                            } else {
                                "TARIF TETAP 20% SEJAK DITERIMA"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Rp ${nf.format(calc.zakatPayableAmount)}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = if (calc.isObligatory) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.testTag("zakat_rikaz_payable_text")
                        )
                    }

                    if (calc.isObligatory) {
                        Button(
                            onClick = { onTunaikan(calc.zakatPayableAmount, calc.treasureSource) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tunaikan_zakat_rikaz_btn")
                        ) {
                            Text("Tunaikan", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RikazExemptBadge(
                        text = "Tanpa Syarat Nisab",
                        modifier = Modifier.weight(1f)
                    )
                    RikazExemptBadge(
                        text = "Tanpa Syarat Haul",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Nilai Temuan: Rp ${nf.format(calc.discoveredAmount)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Hak Bersih (80%): Rp ${nf.format(calc.netRemainingAmount)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Input Nominal
        Text("Kalkulator Harta Rikaz / Windfall (20%)", fontWeight = FontWeight.Bold, fontSize = 14.sp)

        OutlinedTextField(
            value = amountText,
            onValueChange = { input ->
                val cleaned = input.filter { it.isDigit() }
                amountText = cleaned
                val v = cleaned.toDoubleOrNull() ?: 0.0
                onUpdate(calc.copy(discoveredAmount = v))
            },
            label = { Text("Nilai Harta Temuan / Windfall (Rp)") },
            supportingText = {
                Text("Berapa pun nominalnya—walaupun kecil dan baru diperoleh hari ini—langsung wajib dikeluarkan 20%.")
            },
            prefix = { Text("Rp ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("zakat_rikaz_amount_input")
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "500 Rb" to 500_000.0,
                "5 Jt" to 5_000_000.0,
                "25 Jt" to 25_000_000.0,
                "100 Jt" to 100_000_000.0
            ).forEach { (label, valAmt) ->
                val selected = calc.discoveredAmount.toLong() == valAmt.toLong()
                FilterChip(
                    selected = selected,
                    onClick = {
                        AmanahHapticEngine.performKeyClick(haptic, context)
                        amountText = valAmt.toLong().toString()
                        onUpdate(calc.copy(discoveredAmount = valAmt))
                    },
                    label = { Text(label, fontSize = 12.sp) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        OutlinedTextField(
            value = sourceText,
            onValueChange = {
                sourceText = it
                onUpdate(calc.copy(treasureSource = it))
            },
            label = { Text("Sumber / Jenis Harta Rikaz") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("zakat_rikaz_source_input")
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sourcePresets.forEach { preset ->
                val isSelected = sourceText == preset
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        AmanahHapticEngine.performKeyClick(haptic, context)
                        sourceText = preset
                        onUpdate(calc.copy(treasureSource = preset))
                    },
                    label = { Text(preset.substringBefore(" ("), fontSize = 11.sp) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        OutlinedTextField(
            value = notesText,
            onValueChange = {
                notesText = it
                onUpdate(calc.copy(notes = it))
            },
            label = { Text("Catatan Lokasi / Konteks Perolehan (Opsional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Kaidah Fiqih Rikaz
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Kaidah Fiqih Zakat Rikaz (20% / Al-Khumus):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Text(
                    text = "• Dalil HR. Bukhari No. 1499 & Muslim No. 1710: Rasulullah SAW bersabda, \"Wa fir-rikazi al-khumus\" (\"Pada harta temuan rikaz, kewajiban zakatnya adalah seperlima / 20%\").\n" +
                        "• Tanpa Nisab & Tanpa Haul: Menurut jumhur ulama (Malikiyah, Hanafiyah, Hanabilah), kewajiban 20% langsung jatuh seketika harta ditemukan atau rezeki tak terduga diterima, lalu 80% sisanya halal dikelola pemilik.\n" +
                        "• Pastikan terlebih dahulu harta temuan bukan luqathah (barang milik orang tertentu yang tercecer dan masih perlu diumumkan sebelum dimiliki).",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(36.dp))
    }
}

@Composable
private fun RikazExemptBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
