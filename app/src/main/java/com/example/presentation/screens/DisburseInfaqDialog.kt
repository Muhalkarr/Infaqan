package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.accounting.JournalEntry
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.calendar.HijriDate
import com.example.core.infaq.AsnafCategory
import com.example.core.infaq.HijriVaultMonthBucket
import com.example.core.infaq.HijriVaultMonthTracker
import com.example.core.infaq.InfaqDistributionRecord
import com.example.core.report.PdfDateRange
import com.example.core.util.MonetaryPrecisionHelper
import com.example.core.wallet.WalletAccount
import com.example.presentation.components.HijriDatePickerDialog
import com.example.core.util.AmanahFormatters
import java.util.Date

private fun parseHijriDateStringOrFallback(
    raw: String,
    fallbackDate: Date,
    hijriOffsetDays: Int
): HijriDate {
    val cleaned = raw.replace(" H", "", ignoreCase = true).trim()
    val tokens = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
    val day = tokens.firstOrNull()?.toIntOrNull()
    val year = tokens.lastOrNull()?.toIntOrNull()
    if (day != null && year != null && tokens.size >= 3) {
        val monthPart = tokens.subList(1, tokens.size - 1).joinToString(" ")
        val monthIdx = HijriDate.monthNames.indexOfFirst {
            it.equals(monthPart, ignoreCase = true) ||
                (it.equals("Rabiul Awwal", true) && monthPart.equals("Rabiul Awal", true)) ||
                (it.equals("Jumadil Awwal", true) && monthPart.equals("Jumadil Awal", true)) ||
                (it.equals("Syawwal", true) && monthPart.equals("Syawal", true))
        }
        if (monthIdx >= 0) {
            return HijriDate(year = year, month = monthIdx + 1, day = day.coerceIn(1, 30))
        }
    }
    return HijriCalendarEngine.fromGregorian(fallbackDate, manualOffsetDays = hijriOffsetDays)
}

private fun stripAutoSedekahTag(notes: String): String {
    return notes.replace(Regex("""\s*\[Sedekah Ekstra:[^\]]*\]"""), "").trim()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisburseInfaqDialog(
    vaultBalance: Double,
    wallets: List<WalletAccount> = emptyList(),
    getWalletBalance: ((String) -> Double)? = null,
    existingRecord: InfaqDistributionRecord? = null,
    journalEntries: List<JournalEntry> = emptyList(),
    infaqDistributions: List<InfaqDistributionRecord> = emptyList(),
    initialSelectedBucketKey: Int? = null,
    hijriOffsetDays: Int = 0,
    isTactical: Boolean = false,
    onDismiss: () -> Unit,
    onConfirmWithDetails: (
        amount: Double,
        recipientName: String,
        asnafCategory: AsnafCategory,
        sourceAccountId: String,
        programName: String,
        notes: String,
        distributionDate: Date,
        hijriDate: HijriDate
    ) -> Unit
) {
    val isEditMode = existingRecord != null
    val initialDate = remember(existingRecord) { existingRecord?.distributionDate ?: Date() }
    val initialHijri = remember(existingRecord, hijriOffsetDays) {
        if (existingRecord != null) {
            parseHijriDateStringOrFallback(
                raw = existingRecord.hijriDateString,
                fallbackDate = initialDate,
                hijriOffsetDays = hijriOffsetDays
            )
        } else {
            HijriCalendarEngine.fromGregorian(initialDate, manualOffsetDays = hijriOffsetDays)
        }
    }

    val monthlyBuckets = remember(journalEntries, infaqDistributions, existingRecord) {
        if (journalEntries.isEmpty()) emptyList()
        else {
            val all = HijriVaultMonthTracker.computeBuckets(
                journalEntries = journalEntries,
                distributions = infaqDistributions,
                excludeDistributionId = existingRecord?.id
            )
            // Prioritaskan bulan yang masih memiliki sisa/tunggakan dari paling lama, lalu bulan lunas terbaru
            val unsettled = all.filter { it.remainingAmount > 0.5 }.sortedBy { it.periodKey }
            val settled = all.filter { it.remainingAmount <= 0.5 }.sortedByDescending { it.periodKey }
            unsettled + settled
        }
    }

    var selectedBucketKey by remember(existingRecord, initialSelectedBucketKey) {
        val parsedTarget = HijriVaultMonthTracker.parsePeriodTag(existingRecord?.notes)
        mutableStateOf(parsedTarget?.let { (it.first * 100) + it.second } ?: initialSelectedBucketKey)
    }
    val selectedBucket: HijriVaultMonthBucket? = remember(monthlyBuckets, selectedBucketKey) {
        selectedBucketKey?.let { key -> monthlyBuckets.firstOrNull { it.periodKey == key } }
    }

    var amountText by remember(existingRecord) {
        mutableStateOf(
            existingRecord?.amount?.toLong()?.toString()
                ?: if (vaultBalance > 0) vaultBalance.toLong().toString() else ""
        )
    }
    var recipientName by remember(existingRecord) { mutableStateOf(existingRecord?.recipientName ?: "") }
    var selectedAsnaf by remember(existingRecord) {
        mutableStateOf(existingRecord?.asnafCategory ?: AsnafCategory.YATIM_DHUAFA)
    }
    var selectedSourceAccount by remember(existingRecord, wallets) {
        val initialAcc = existingRecord?.let { rec ->
            wallets.firstOrNull {
                it.id == rec.sourceAccountId || it.linkedAccountId == rec.sourceAccountId
            }?.id ?: rec.sourceAccountId
        } ?: wallets.firstOrNull()?.id ?: "acc_bank"
        mutableStateOf(initialAcc)
    }
    var programName by remember(existingRecord) { mutableStateOf(existingRecord?.programName ?: "") }
    var notesText by remember(existingRecord) {
        mutableStateOf(
            existingRecord?.let {
                HijriVaultMonthTracker.stripPeriodTag(stripAutoSedekahTag(it.notes))
            } ?: ""
        )
    }
    var selectedDate by remember(existingRecord) { mutableStateOf(initialDate) }
    var selectedHijriDate by remember(existingRecord) { mutableStateOf(initialHijri) }
    var showHijriPicker by remember { mutableStateOf(false) }
    var showGregorianPicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val effectiveVaultBalance = remember(vaultBalance, existingRecord) {
        if (existingRecord != null) vaultBalance + existingRecord.amount else vaultBalance
    }
    val quickBasisAmount = remember(selectedBucket, effectiveVaultBalance) {
        selectedBucket?.remainingAmount?.takeIf { it > 0.0 } ?: effectiveVaultBalance
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.VolunteerActivism,
                contentDescription = if (isEditMode) "Edit Penyaluran Infaq" else "Penyaluran Infaq",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (isEditMode) "Perbarui Catatan Penyaluran" else "Salurkan Dana Infaq & Titipan Amanah",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Vault Balance Info
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isEditMode) "Kapasitas Vault (Termasuk Entri Ini)" else "Saldo Vault Tersedia",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Rp ${formatRupiah(effectiveVaultBalance)}",
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 0A. Isolasi Akumulasi Per Bulan Hijriyah (Tunggakan Lintas Bulan)
                if (monthlyBuckets.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selectedBucket != null) MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("disburse_hijri_isolation_card")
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
                                Text(
                                    text = "Isolasi Bulan Hijriyah",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    color = if (selectedBucket != null) {
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = selectedBucket?.shortLabel ?: "GLOBAL",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedBucket != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Pilih bulan tertentu untuk mengisolasi sisa infaq bulan itu saja tanpa tercampur bulan berjalan.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item {
                                    val isGlobal = selectedBucketKey == null
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isGlobal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isGlobal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable {
                                                selectedBucketKey = null
                                                errorMessage = null
                                            }
                                            .testTag("isolate_month_chip_all")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "Semua Bulan",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isGlobal) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = HijriVaultMonthTracker.formatCompactGap(effectiveVaultBalance),
                                                fontSize = 9.sp,
                                                color = if (isGlobal) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                items(monthlyBuckets, key = { it.periodKey }) { bucket ->
                                    val isSelected = selectedBucketKey == bucket.periodKey
                                    val statusLabel = if (bucket.isSettled) {
                                        "Lunas"
                                    } else if (bucket.remainingAmount > 0.5) {
                                        "Sisa ${HijriVaultMonthTracker.formatCompactGap(bucket.remainingAmount)}"
                                    } else {
                                        "Rp 0"
                                    }
                                    val statusColor = when {
                                        isSelected -> MaterialTheme.colorScheme.onSecondary
                                        bucket.isSettled -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.secondary
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.secondary
                                                !bucket.isSettled && bucket.remainingAmount > 0.5 -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable {
                                                selectedBucketKey = bucket.periodKey
                                                errorMessage = null
                                            }
                                            .testTag("isolate_month_chip_${bucket.hijriYear}_${bucket.hijriMonth}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = bucket.shortLabel,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = statusLabel,
                                                fontSize = 9.sp,
                                                fontWeight = if (!bucket.isSettled && bucket.remainingAmount > 0.5) FontWeight.Bold else FontWeight.Normal,
                                                color = statusColor
                                            )
                                        }
                                    }
                                }
                            }

                            selectedBucket?.let { bucket ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Masuk (${bucket.contributorEntryCount} trx)",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Rp ${formatRupiah(bucket.allocatedAmount)}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Sudah Ditunaikan",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Rp ${formatRupiah(bucket.disbursedAmount)}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Sisa ${bucket.monthName}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (bucket.isSettled) "LUNAS" else "Rp ${formatRupiah(bucket.remainingAmount)}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (bucket.isSettled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                            )
                                        }

                                        LinearProgressIndicator(
                                            progress = { bucket.progressFraction },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp),
                                            color = if (bucket.isSettled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        )

                                        if (bucket.remainingAmount > 0.5) {
                                            Button(
                                                onClick = {
                                                    amountText = bucket.remainingAmount.toLong().toString()
                                                    errorMessage = null
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("autofill_isolated_month_button"),
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.secondary,
                                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                                )
                                            ) {
                                                Text(
                                                    text = "Isi Sisa ${bucket.monthName} (Rp ${formatRupiah(bucket.remainingAmount)})",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        if (selectedHijriDate.year != bucket.hijriYear || selectedHijriDate.month != bucket.hijriMonth) {
                                            OutlinedButton(
                                                onClick = {
                                                    val targetHijri = HijriDate(year = bucket.hijriYear, month = bucket.hijriMonth, day = 28)
                                                    selectedHijriDate = targetHijri
                                                    selectedDate = HijriCalendarEngine.toGregorian(
                                                        hijriYear = targetHijri.year,
                                                        hijriMonth = targetHijri.month,
                                                        hijriDay = targetHijri.day,
                                                        manualOffsetDays = hijriOffsetDays
                                                    )
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("sync_date_to_isolated_month_button"),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Text(
                                                    text = "Ubah tanggal catat ke ${bucket.shortLabel}",
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }

                                        Text(
                                            text = "Tanggal bayar tetap boleh memakai hari ini. Sistem otomatis menandai ${HijriVaultMonthTracker.formatPeriodTag(bucket.hijriYear, bucket.hijriMonth)} agar sisa bulan ${bucket.monthName} terlacak lunas tanpa memotong kuota bulan lain.",
                                            fontSize = 9.5.sp,
                                            lineHeight = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 0. Pemilih Tanggal Dual-Kalender (Hijriyah & Masehi)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("disburse_date_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Tanggal Penyaluran",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Tanggal & Bulan Penunaian (Hijriyah & Masehi)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column {
                            Text(
                                text = "${selectedHijriDate.day} ${selectedHijriDate.monthName} ${selectedHijriDate.year} H",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("disburse_selected_hijri_text")
                            )
                            Text(
                                text = "Masehi: ${AmanahFormatters.formatDateFullDayShortMonth(selectedDate)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("disburse_selected_gregorian_text")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showHijriPicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("disburse_pick_hijri_button"),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                            ) {
                                Text("Ubah Hijriyah", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showGregorianPicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("disburse_pick_gregorian_button"),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text("Ubah Masehi", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Text(
                            text = "Pastikan bulan Hijriyah (mis. Jumadil Awwal vs Jumadil Akhir) sesuai dengan niat penunaian.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Quick percentage pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.25 to "25%", 0.50 to "50%", 1.00 to "100%").forEach { (ratio, label) ->
                        OutlinedButton(
                            onClick = {
                                val calc = (quickBasisAmount * ratio).toLong()
                                amountText = calc.toString()
                                errorMessage = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 1. Amount Field
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter { char -> char.isDigit() }
                        errorMessage = null
                    },
                    label = { Text("Nominal Penyaluran (Rp)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    prefix = { Text("Rp ", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("disburse_amount_input")
                )

                // Fitur Pembulatan (Round-up) & Sedekah Ekstra Fleksibel
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Pembulatan (Round-up) & Sedekah Ekstra",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val additions = listOf(100L, 500L, 1000L, 5000L, 10000L)
                        items(additions) { addVal ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .clickable {
                                        val cur = amountText.toDoubleOrNull() ?: (if (effectiveVaultBalance > 0) effectiveVaultBalance else 0.0)
                                        val updated = (cur + addVal).toLong()
                                        amountText = updated.toString()
                                        errorMessage = null
                                    }
                            ) {
                                Text(
                                    text = "+Rp ${formatRupiah(addVal.toDouble())}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val roundSteps = listOf(1000L to "Ke 1.000", 5000L to "Ke 5.000", 10000L to "Ke 10.000")
                        items(roundSteps) { (step, label) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .clickable {
                                        val cur = amountText.toDoubleOrNull() ?: (if (effectiveVaultBalance > 0) effectiveVaultBalance else 0.0)
                                        val nextMultiple = if (cur <= 0.0) step.toDouble() else {
                                            val rem = cur % step
                                            if (rem == 0.0) cur + step else cur + (step - rem)
                                        }
                                        amountText = nextMultiple.toLong().toString()
                                        errorMessage = null
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VolunteerActivism,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Bulatkan $label",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Kalkulasi Pemisahan Saldo Vault vs Sedekah Ekstra Dinamis
                val enteredAmt = amountText.toDoubleOrNull() ?: 0.0
                val vaultPortion = minOf(enteredAmt, maxOf(0.0, effectiveVaultBalance))
                val extraSedekah = maxOf(0.0, enteredAmt - vaultPortion)

                if (extraSedekah > 0.0) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("extra_sedekah_banner")
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.VolunteerActivism,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Penyaluran Melebihi Saldo Vault",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.secondary,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Sedekah Ekstra",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Kewajiban Vault Terlunasi:",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Rp ${formatRupiah(vaultPortion)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Sedekah Ekstra (Tabarru' Sukarela):",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "+Rp ${formatRupiah(extraSedekah)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Kelebihan Rp ${formatRupiah(extraSedekah)} otomatis dibukukan sebagai Sedekah Ekstra Sukarela pada buku besar & riwayat penyaluran.",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 2. Recipient Name Field
                OutlinedTextField(
                    value = recipientName,
                    onValueChange = {
                        recipientName = it
                        errorMessage = null
                    },
                    label = { Text("Nama Penerima / Mustahiq / Lembaga", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    placeholder = { Text("Contoh: Panti Yatim Nurul Huda / Pak Joko", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("disburse_recipient_input")
                )

                // 3. Asnaf Category Selector
                Text(
                    text = "Golongan Asnaf / Target Mustahiq",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(AsnafCategory.entries, key = { it.name }) { asnaf ->
                        val isSelected = selectedAsnaf == asnaf
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { selectedAsnaf = asnaf }
                        ) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = asnaf.displayName,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 4. Source Wallet Account
                Text(
                    text = "Keluarkan Uang Dari Dompet/Kas Riil",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (wallets.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        wallets.forEach { wallet ->
                            val isSelected = selectedSourceAccount == wallet.id || selectedSourceAccount == wallet.linkedAccountId
                            val bal = getWalletBalance?.invoke(wallet.id) ?: 0.0
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { selectedSourceAccount = wallet.id },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (wallet.type.name.contains("BANK")) Icons.Default.AccountBalance else Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = wallet.name,
                                                fontSize = 12.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = wallet.type.displayName,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Rp ${formatRupiah(bal)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val sources = listOf(
                            "acc_bank" to ("Bank Syariah" to Icons.Default.AccountBalance),
                            "acc_cash" to ("Kas Tunai" to Icons.Default.AccountBalanceWallet),
                            "acc_ewallet" to ("Dompet Digital" to Icons.Default.QrCode)
                        )
                        sources.forEach { (accId, pair) ->
                            val isSelected = selectedSourceAccount == accId
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { selectedSourceAccount = accId },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = pair.second,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = pair.first,
                                        fontSize = 11.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Program Name
                OutlinedTextField(
                    value = programName,
                    onValueChange = { programName = it },
                    label = { Text("Nama Program / Keterangan Penyaluran", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    placeholder = { Text("Contoh: Santunan Paket Sembako Bulanan", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("disburse_program_input")
                )

                // 6. Optional Notes Field
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Catatan Tambahan (Opsional)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    placeholder = { Text("Contoh: Penunaian infaq kewajiban bulan Jumadil Awwal", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("disburse_notes_input")
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    val roundedAmt = MonetaryPrecisionHelper.roundRupiah(amt)
                    val selectedWallet = wallets.firstOrNull {
                        it.id == selectedSourceAccount || it.linkedAccountId == selectedSourceAccount
                    }
                    val walletBal = if (selectedWallet != null && getWalletBalance != null) {
                        getWalletBalance(selectedWallet.id)
                    } else null
                    val sameWalletCredit = if (existingRecord != null &&
                        (selectedSourceAccount == existingRecord.sourceAccountId ||
                            selectedWallet?.linkedAccountId == existingRecord.sourceAccountId)
                    ) {
                        existingRecord.amount
                    } else {
                        0.0
                    }
                    val effectiveWalletBal = walletBal?.plus(sameWalletCredit)

                    if (roundedAmt <= 0.0) {
                        errorMessage = "Masukkan nominal penyaluran yang valid"
                    } else if (effectiveWalletBal != null && roundedAmt > effectiveWalletBal) {
                        errorMessage = "Saldo dompet '${selectedWallet?.name}' tidak mencukupi (Tersedia: Rp ${formatRupiah(effectiveWalletBal)})"
                    } else if (recipientName.isBlank()) {
                        errorMessage = "Masukkan nama penerima / mustahiq"
                    } else {
                        val finalNotes = HijriVaultMonthTracker.appendOrReplacePeriodTag(
                            notes = notesText.trim(),
                            target = selectedBucket?.let { it.hijriYear to it.hijriMonth }
                        )
                        onConfirmWithDetails(
                            roundedAmt,
                            recipientName.trim(),
                            selectedAsnaf,
                            selectedSourceAccount,
                            programName.ifBlank {
                                if (selectedBucket != null) "Penyaluran Infaq ${selectedBucket.shortLabel}"
                                else "Penyaluran Infaq Mandiri"
                            },
                            finalNotes,
                            selectedDate,
                            selectedHijriDate
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("confirm_disburse_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isEditMode) "Simpan Perubahan" else "Tunaikan Amanah", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            ) {
                Text("Batal")
            }
        }
    )

    if (showHijriPicker) {
        HijriDatePickerDialog(
            title = "Pilih Tanggal & Bulan Hijriyah",
            initialDate = selectedHijriDate,
            hijriOffsetDays = hijriOffsetDays,
            isTactical = isTactical,
            onDismiss = { showHijriPicker = false },
            onConfirm = { pickedHijri ->
                selectedHijriDate = pickedHijri
                selectedDate = HijriCalendarEngine.toGregorian(
                    hijriYear = pickedHijri.year,
                    hijriMonth = pickedHijri.month,
                    hijriDay = pickedHijri.day,
                    manualOffsetDays = hijriOffsetDays
                )
                errorMessage = null
                showHijriPicker = false
            }
        )
    }

    if (showGregorianPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = PdfDateRange.localMillisToUtcPickerMillis(selectedDate.time)
        )
        DatePickerDialog(
            onDismissRequest = { showGregorianPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedUtc = datePickerState.selectedDateMillis
                        if (pickedUtc != null) {
                            val localMidday = PdfDateRange.utcPickerMillisToLocalMidday(pickedUtc)
                            val newDate = Date(localMidday)
                            selectedDate = newDate
                            selectedHijriDate = HijriCalendarEngine.fromGregorian(
                                date = newDate,
                                maghribHour = 24,
                                manualOffsetDays = hijriOffsetDays
                            )
                            errorMessage = null
                        }
                        showGregorianPicker = false
                    }
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGregorianPicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

fun formatRupiah(amount: Double): String {
    return AmanahFormatters.formatInteger(amount.toLong())
}
