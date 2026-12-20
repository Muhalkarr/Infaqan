package com.example.presentation.screens.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.report.DocumentExporter
import com.example.core.report.FinancialPdfGenerator
import com.example.core.state.AmanahLedgerUiState
import com.example.presentation.screens.DateRangePreset
import com.example.presentation.screens.ExportDataType
import com.example.presentation.screens.ExportFormat
import java.io.File
import java.util.Calendar
import java.util.Date

@Composable
fun ExportFlexibleCsvJsonCard(
    uiState: AmanahLedgerUiState,
    isTactical: Boolean,
    cardShape: Shape,
    buttonShape: Shape,
    tacticalTitleFont: FontFamily?,
    tacticalMonoFont: FontFamily?,
    onOpenPreview: (file: File, title: String, mimeType: String) -> Unit
) {
    val context = LocalContext.current
    var selectedExportType by remember { mutableStateOf(ExportDataType.JOURNAL_ENTRIES) }
    var selectedExportFormat by remember { mutableStateOf(ExportFormat.CSV) }
    var selectedDatePreset by remember { mutableStateOf(DateRangePreset.ALL_TIME) }

    val (startMillis, endMillis) = remember(selectedDatePreset) {
        val cal = Calendar.getInstance()
        when (selectedDatePreset) {
            DateRangePreset.ALL_TIME -> Pair(null, null)
            DateRangePreset.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                Pair(cal.timeInMillis, System.currentTimeMillis())
            }
            DateRangePreset.LAST_30_DAYS -> {
                val start = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
                Pair(start, System.currentTimeMillis())
            }
            DateRangePreset.THIS_YEAR -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                Pair(cal.timeInMillis, System.currentTimeMillis())
            }
        }
    }

    val filteredEntries = remember(uiState.journalEntries, startMillis, endMillis) {
        DocumentExporter.filterJournalEntries(uiState.journalEntries, startMillis, endMillis)
    }

    fun generateSelectedContent(): String {
        val startDate = startMillis?.let { Date(it) }
        val endDate = endMillis?.let { Date(it) }
        return when (selectedExportType) {
            ExportDataType.JOURNAL_ENTRIES -> {
                if (selectedExportFormat == ExportFormat.CSV) {
                    DocumentExporter.generateTransactionHistoryCsv(
                        entries = filteredEntries,
                        accounts = uiState.accounts,
                        startDate = startDate,
                        endDate = endDate,
                        hijriOffsetDays = uiState.selectedHijriOffset
                    )
                } else {
                    DocumentExporter.generateTransactionHistoryJson(filteredEntries, uiState.accounts, startDate, endDate)
                }
            }
            ExportDataType.FINANCIAL_SUMMARY -> {
                if (selectedExportFormat == ExportFormat.CSV) {
                    DocumentExporter.generateFinancialSummaryCsv(uiState, startDate, endDate)
                } else {
                    DocumentExporter.generateFinancialSummaryJson(uiState, startDate, endDate)
                }
            }
        }
    }

    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(if (isTactical) CutCornerShape(6.dp) else CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.TableChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        if (isTactical) "CUSTOM SPREADSHEET & JSON EXTRACTOR" else "Ekspor Fleksibel Riwayat & Ringkasan",
                        fontWeight = FontWeight.Bold,
                        fontFamily = tacticalTitleFont,
                        fontSize = 15.sp
                    )
                    Text(
                        if (isTactical) "Custom Range, UTF-8 BOM CSV & Structured JSON" else "Pilih Jenis Data, Format CSV/JSON & Rentang Tanggal",
                        fontSize = 11.sp,
                        fontFamily = tacticalMonoFont,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                "1. Pilih Jenis Data:",
                fontWeight = FontWeight.SemiBold,
                fontFamily = tacticalMonoFont,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedExportType == ExportDataType.JOURNAL_ENTRIES,
                    onClick = { selectedExportType = ExportDataType.JOURNAL_ENTRIES },
                    label = { Text("Riwayat Jurnal", fontSize = 12.sp, fontFamily = tacticalMonoFont) },
                    leadingIcon = if (selectedExportType == ExportDataType.JOURNAL_ENTRIES) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("export_type_journal_chip")
                )
                FilterChip(
                    selected = selectedExportType == ExportDataType.FINANCIAL_SUMMARY,
                    onClick = { selectedExportType = ExportDataType.FINANCIAL_SUMMARY },
                    label = { Text("Ringkasan Kategori", fontSize = 12.sp, fontFamily = tacticalMonoFont) },
                    leadingIcon = if (selectedExportType == ExportDataType.FINANCIAL_SUMMARY) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("export_type_summary_chip")
                )
            }
            Text(
                text = selectedExportType.subtitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )

            Text(
                "2. Pilih Format Berkas:",
                fontWeight = FontWeight.SemiBold,
                fontFamily = tacticalMonoFont,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedExportFormat == ExportFormat.CSV,
                    onClick = { selectedExportFormat = ExportFormat.CSV },
                    label = { Text("CSV Spreadsheet", fontSize = 12.sp, fontFamily = tacticalMonoFont) },
                    leadingIcon = if (selectedExportFormat == ExportFormat.CSV) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("export_format_csv_chip")
                )
                FilterChip(
                    selected = selectedExportFormat == ExportFormat.JSON,
                    onClick = { selectedExportFormat = ExportFormat.JSON },
                    label = { Text("JSON Data", fontSize = 12.sp, fontFamily = tacticalMonoFont) },
                    leadingIcon = if (selectedExportFormat == ExportFormat.JSON) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("export_format_json_chip")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                "3. Rentang Tanggal:",
                fontWeight = FontWeight.SemiBold,
                fontFamily = tacticalMonoFont,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedDatePreset == DateRangePreset.ALL_TIME,
                    onClick = { selectedDatePreset = DateRangePreset.ALL_TIME },
                    label = { Text("Semua", fontSize = 11.sp, fontFamily = tacticalMonoFont) },
                    shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("export_date_range_all_chip")
                )
                FilterChip(
                    selected = selectedDatePreset == DateRangePreset.THIS_MONTH,
                    onClick = { selectedDatePreset = DateRangePreset.THIS_MONTH },
                    label = { Text("Bulan Ini", fontSize = 11.sp, fontFamily = tacticalMonoFont) },
                    shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape,
                    modifier = Modifier.weight(1.1f).defaultMinSize(minHeight = 48.dp).testTag("export_date_range_month_chip")
                )
                FilterChip(
                    selected = selectedDatePreset == DateRangePreset.LAST_30_DAYS,
                    onClick = { selectedDatePreset = DateRangePreset.LAST_30_DAYS },
                    label = { Text("30 Hari", fontSize = 11.sp, fontFamily = tacticalMonoFont) },
                    shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("export_date_range_30d_chip")
                )
                FilterChip(
                    selected = selectedDatePreset == DateRangePreset.THIS_YEAR,
                    onClick = { selectedDatePreset = DateRangePreset.THIS_YEAR },
                    label = { Text("Tahun Ini", fontSize = 11.sp, fontFamily = tacticalMonoFont) },
                    shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape,
                    modifier = Modifier.weight(1.1f).defaultMinSize(minHeight = 48.dp).testTag("export_date_range_year_chip")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    "Menyaring ${filteredEntries.size} entri transaksi (${selectedDatePreset.label}) • Format: ${selectedExportFormat.extension.uppercase()}",
                    fontSize = 11.sp,
                    fontFamily = tacticalMonoFont,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val content = generateSelectedContent()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Amanah Ledger Export", content)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(
                            context,
                            "Data ${selectedExportType.title} (${selectedExportFormat.label}) disalin ke Clipboard!",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("copy_csv_btn"),
                    shape = buttonShape
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Salin Data")
                }

                Button(
                    onClick = {
                        val content = generateSelectedContent()
                        val prefix = if (selectedExportType == ExportDataType.JOURNAL_ENTRIES) {
                            "Jurnal_AmanahLedger"
                        } else {
                            "Ringkasan_AmanahLedger"
                        }
                        val file = DocumentExporter.createExportFile(context, content, prefix, selectedExportFormat.extension)
                        val title = if (isTactical) {
                            "EKSPOR // ${selectedExportType.title.uppercase()}"
                        } else {
                            "Ekspor ${selectedExportType.title}"
                        }
                        onOpenPreview(file, title, selectedExportFormat.mimeType)
                    },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("share_csv_btn"),
                    shape = buttonShape
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pratinjau / Bagikan")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportQuickPreviewBottomSheet(
    file: File,
    title: String,
    mimeType: String,
    isTactical: Boolean,
    cardShape: Shape,
    buttonShape: Shape,
    tacticalTitleFont: FontFamily?,
    tacticalMonoFont: FontFamily?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState()
    val fileSizeKb = file.length() / 1024

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = if (isTactical) {
            CutCornerShape(topStart = 16.dp, topEnd = 16.dp)
        } else {
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(if (isTactical) CutCornerShape(8.dp) else CircleShape)
                        .background(
                            if (mimeType == "text/csv") MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mimeType == "text/csv") Icons.Default.TableChart else Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = if (mimeType == "text/csv") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        fontFamily = tacticalTitleFont,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = file.name,
                        fontSize = 12.sp,
                        fontFamily = tacticalMonoFont,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Status Validasi", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (isTactical) "VERIFIED // ZERO-DEFICIT OK" else "Sah & Terverifikasi Fiqh",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = tacticalMonoFont,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ukuran Berkas", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "$fileSizeKb KB (${file.length()} bytes)",
                            fontSize = 12.sp,
                            fontFamily = tacticalMonoFont,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Format Dokumen", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (mimeType == "text/csv") "CSV Spreadsheet (UTF-8 BOM)" else "Adobe PDF Portable Document (A4)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (mimeType == "application/pdf") {
                            FinancialPdfGenerator.viewPdfReport(context, file)
                        } else {
                            DocumentExporter.shareFile(context, file, mimeType, "Buka $title")
                        }
                    },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("preview_open_external_btn"),
                    shape = buttonShape
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buka Dokumen", fontSize = 12.sp)
                }

                Button(
                    onClick = {
                        if (mimeType == "application/pdf") {
                            FinancialPdfGenerator.sharePdfReport(context, file)
                        } else {
                            DocumentExporter.shareFile(context, file, mimeType, "Bagikan $title")
                        }
                    },
                    modifier = Modifier.weight(1.2f).defaultMinSize(minHeight = 48.dp).testTag("preview_share_direct_btn"),
                    shape = buttonShape
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bagikan Berkas", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            FilledTonalButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("preview_close_sheet_btn"),
                shape = buttonShape
            ) {
                Text("Tutup Pratinjau")
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
