package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.backup.BackupDiffSummary
import com.example.core.util.AmanahFormatters

@Composable
fun BackupDiffPreviewDialog(
    diff: BackupDiffSummary,
    onConfirmRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val nf = AmanahFormatters.numberFormat()

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("backup_diff_preview_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Pratinjau Perbandingan Data", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        text = diff.sourceTitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DiffMetricRow("Transaksi Jurnal", "${diff.currentEntriesCount} → ${diff.incomingEntriesCount}")
                        DiffMetricRow(
                            "Tambah / Ubah / Ganti",
                            "+${diff.addedEntriesCount} / ~${diff.updatedEntriesCount} / -${diff.removedEntriesCount}"
                        )
                        DiffMetricRow("Kantong Rekening", "${diff.currentWalletsCount} → ${diff.incomingWalletsCount}")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        val incomeDeltaPrefix = if (diff.netIncomeDelta >= 0) "+" else ""
                        val expenseDeltaPrefix = if (diff.netExpenseDelta >= 0) "+" else ""
                        DiffMetricRow(
                            "Selisih Pemasukan",
                            "${incomeDeltaPrefix}Rp ${nf.format(diff.netIncomeDelta)}",
                            highlightColor = if (diff.netIncomeDelta >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        DiffMetricRow(
                            "Selisih Pengeluaran",
                            "${expenseDeltaPrefix}Rp ${nf.format(diff.netExpenseDelta)}",
                            highlightColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = "Ringkasan Perubahan (${diff.totalChangesCount} poin):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    diff.highlights.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (diff.removedEntriesCount > 0 || diff.removedWalletsCount > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Mode Ganti Total aktif: ${diff.removedEntriesCount} transaksi & ${diff.removedWalletsCount} kantong lokal yang tidak ada di cadangan akan diganti.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmRestore,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("backup_diff_confirm_button")
            ) {
                Text("Terapkan Pemulihan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("backup_diff_cancel_button")
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun DiffMetricRow(
    label: String,
    value: String,
    highlightColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = highlightColor)
    }
}
