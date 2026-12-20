package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.accounting.JournalEntry
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.calendar.HijriDate
import com.example.core.infaq.HijriVaultMonthBucket
import com.example.core.infaq.HijriVaultMonthTracker
import com.example.core.infaq.InfaqDistributionRecord
import com.example.core.util.AmanahFormatters
import java.util.Date

/**
 * Komponen reusable isolasi bulan Hijriyah untuk dialog penyaluran Zakat & Infaq.
 * Mendukung pelacakan sisa per bulan, pemilihan bulan spesifik (mis. Rabiul Akhir vs Rajab),
 * serta tombol isi otomatis sisa bulan terpilih.
 */
@Composable
fun HijriPeriodIsolationSelector(
    journalEntries: List<JournalEntry>,
    infaqDistributions: List<InfaqDistributionRecord>,
    selectedPeriodKey: Int?,
    onSelectPeriodKey: (Int?) -> Unit,
    onAutoFillAmount: (Double) -> Unit,
    hijriOffsetDays: Int = 0,
    testTagPrefix: String = "zakat_isolate"
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    val currentHijri = remember(hijriOffsetDays) {
        HijriCalendarEngine.fromGregorian(Date(), manualOffsetDays = hijriOffsetDays)
    }

    val buckets = remember(journalEntries, infaqDistributions) {
        val all = HijriVaultMonthTracker.computeBuckets(
            journalEntries = journalEntries,
            distributions = infaqDistributions
        )
        val unsettled = all.filter { it.remainingAmount > 0.5 }.sortedBy { it.periodKey }
        val settled = all.filter { it.remainingAmount <= 0.5 }.sortedByDescending { it.periodKey }
        unsettled + settled
    }

    // Jika belum ada bucket vault, sediakan 12 bulan Hijriyah tahun berjalan agar pengguna tetap bisa mengisolasi niat bulan.
    val fallbackMonths = remember(currentHijri) {
        (1..12).map { m ->
            val key = (currentHijri.year * 100) + m
            val label = "${HijriDate.monthNames[m - 1]} ${currentHijri.year} H"
            Triple(key, label, m to currentHijri.year)
        }
    }

    val selectedBucket: HijriVaultMonthBucket? = remember(buckets, selectedPeriodKey) {
        selectedPeriodKey?.let { key -> buckets.firstOrNull { it.periodKey == key } }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (selectedPeriodKey != null) MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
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
                val badgeText = when {
                    selectedBucket != null -> selectedBucket.shortLabel
                    selectedPeriodKey != null -> {
                        val yr = selectedPeriodKey / 100
                        val mo = (selectedPeriodKey % 100).coerceIn(1, 12)
                        "${HijriDate.monthNames[mo - 1]} $yr H"
                    }
                    else -> "GLOBAL"
                }
                Surface(
                    color = if (selectedPeriodKey != null) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedPeriodKey != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = "Pilih bulan Hijriyah spesifik (mis. Rabiul Akhir vs Rajab) agar catatan penyaluran terisolasi per bulan.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    val isGlobal = selectedPeriodKey == null
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isGlobal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isGlobal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onSelectPeriodKey(null) }
                            .testTag("${testTagPrefix}_chip_all")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Global",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isGlobal) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tanpa Tag",
                                fontSize = 9.sp,
                                color = if (isGlobal) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (buckets.isNotEmpty()) {
                    items(buckets, key = { it.periodKey }) { bucket ->
                        val isSelected = selectedPeriodKey == bucket.periodKey
                        val statusLabel = when {
                            bucket.isSettled -> "Lunas"
                            bucket.remainingAmount > 0.5 -> "Sisa ${HijriVaultMonthTracker.formatCompactGap(bucket.remainingAmount)}"
                            else -> "Rp 0"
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
                                .clickable { onSelectPeriodKey(bucket.periodKey) }
                                .testTag("${testTagPrefix}_chip_${bucket.hijriYear}_${bucket.hijriMonth}")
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
                                    color = if (isSelected) MaterialTheme.colorScheme.onSecondary else if (bucket.isSettled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                } else {
                    items(fallbackMonths, key = { it.first }) { (key, label, moYr) ->
                        val isSelected = selectedPeriodKey == key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onSelectPeriodKey(key) }
                                .testTag("${testTagPrefix}_chip_${moYr.second}_${moYr.first}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (moYr.first == currentHijri.month) "Bulan Ini" else "Isolasi",
                                    fontSize = 9.sp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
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
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Alokasi (${bucket.contributorEntryCount} trx)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Rp ${nf.format(bucket.allocatedAmount)}", fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Disalurkan", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Rp ${nf.format(bucket.disbursedAmount)}", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Sisa ${bucket.monthName}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (bucket.isSettled) "LUNAS" else "Rp ${nf.format(bucket.remainingAmount)}",
                                fontSize = 11.sp,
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
                                onClick = { onAutoFillAmount(bucket.remainingAmount) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("${testTagPrefix}_autofill_btn"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                            ) {
                                Text(
                                    text = "Isi Sisa ${bucket.monthName} (Rp ${nf.format(bucket.remainingAmount)})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
