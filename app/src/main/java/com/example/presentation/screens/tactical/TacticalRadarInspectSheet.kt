package com.example.presentation.screens.tactical

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.state.AmanahLedgerUiState
import com.example.core.util.AmanahFormatters
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.ShareTechMonoFontFamily
import java.text.NumberFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TacticalRadarInspectSheet(
    state: AmanahLedgerUiState,
    selectedCategory: TacticalRadarCategory,
    categoryCounts: Map<TacticalRadarCategory, Int>,
    onSelectCategory: (TacticalRadarCategory) -> Unit,
    nf: NumberFormat,
    onDismiss: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToBudget: () -> Unit,
    onNavigateToHaulNisab: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isMasked = state.securityConfig.isMaskBalance

    val report = remember(
        state.journalEntries,
        state.accounts,
        state.budgets,
        state.ibadahDeposits,
        state.israfWarningThresholdPercent,
        selectedCategory
    ) {
        TacticalRadarEngine.buildInspectionReport(
            state = state,
            selectedCategory = selectedCategory
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error

    fun categoryColor(category: TacticalRadarCategory): Color = when (category) {
        TacticalRadarCategory.ALL -> primaryColor
        TacticalRadarCategory.INFAQ -> primaryColor
        TacticalRadarCategory.ZAKAT -> secondaryColor
        TacticalRadarCategory.OPERASIONAL -> errorColor
        TacticalRadarCategory.TABUNGAN -> tertiaryColor
    }

    fun maskRp(amount: Double): String {
        return if (isMasked) "Rp ••••••" else "Rp ${nf.format(amount.toLong())}"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = CutCornerShape(topStart = 14.dp, topEnd = 14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .testTag("tactical_radar_inspect_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(primaryColor.copy(alpha = 0.14f), CutCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = "Inspeksi Radar",
                            tint = primaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "INSPEKSI RADAR // ${selectedCategory.label.uppercase()}",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = primaryColor
                        )
                        Text(
                            text = "${report.filteredTransactions.size} transaksi terfilter • Total ${maskRp(report.totalFilteredAmount)}",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("radar_inspect_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup Inspeksi Radar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Sinkronisasi Filter Kategori di dalam Sheet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TacticalRadarCategory.entries.forEach { category ->
                    val isSelected = selectedCategory == category
                    val count = categoryCounts[category] ?: 0
                    val chipColor = categoryColor(category)
                    Surface(
                        shape = CutCornerShape(4.dp),
                        color = if (isSelected) chipColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 0.8.dp,
                            color = if (isSelected) chipColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(4.dp))
                            .clickable { onSelectCategory(category) }
                            .testTag("radar_inspect_filter_${category.tagSuffix}")
                    ) {
                        Text(
                            text = "${category.label} ($count)",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) chipColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Panel Ringkasan Penyimpangan Anggaran (Israf)
            val hasIsrafAlert = report.overBudgetCount > 0 || report.warningBudgetCount > 0
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("radar_inspect_israf_summary"),
                color = if (hasIsrafAlert) {
                    errorColor.copy(alpha = 0.1f)
                } else {
                    primaryColor.copy(alpha = 0.08f)
                },
                shape = CutCornerShape(8.dp),
                border = BorderStroke(
                    1.dp,
                    if (hasIsrafAlert) errorColor.copy(alpha = 0.55f) else primaryColor.copy(alpha = 0.45f)
                )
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (hasIsrafAlert) Icons.Default.Warning else Icons.Default.CheckCircle,
                                contentDescription = "Status Israf",
                                tint = if (hasIsrafAlert) errorColor else primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "AUDIT PENYIMPANGAN ANGGARAN (ISRAF)",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = if (hasIsrafAlert) errorColor else primaryColor
                            )
                        }
                        Text(
                            text = if (report.overBudgetCount > 0) {
                                "${report.overBudgetCount} OVER"
                            } else if (report.warningBudgetCount > 0) {
                                "${report.warningBudgetCount} WASPADA"
                            } else {
                                "AMAN"
                            },
                            fontFamily = ShareTechMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (hasIsrafAlert) errorColor else primaryColor
                        )
                    }

                    if (report.budgetDeviations.isEmpty()) {
                        Text(
                            text = "Belum ada pagu anggaran aktif untuk diaudit terhadap indikasi israf.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        if (report.totalExcessIsrafAmount > 0.0) {
                            Text(
                                text = "Total deviasi berlebih (israf) bulan ini: ${maskRp(report.totalExcessIsrafAmount)}",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = errorColor
                            )
                        } else {
                            Text(
                                text = "Ambang waspada israf aktif: ${report.israfThresholdPercent}% dari pagu bulanan tiap pos.",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Tampilkan maksimal 3 pos anggaran teratas berdasarkan rasio pemakaian
                        report.budgetDeviations.take(3).forEach { dev ->
                            val devColor = when (dev.status) {
                                RadarIsrafStatus.OVER_BUDGET -> errorColor
                                RadarIsrafStatus.WARNING -> secondaryColor
                                RadarIsrafStatus.SAFE -> primaryColor
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dev.categoryName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (dev.excessAmount > 0.0) {
                                            "${dev.usagePercent}% (+${maskRp(dev.excessAmount)})"
                                        } else {
                                            "${dev.usagePercent}% (${maskRp(dev.spentThisMonth)} / ${maskRp(dev.monthlyLimit)})"
                                        },
                                        fontFamily = ShareTechMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = devColor
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (dev.usagePercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp),
                                    color = devColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Square
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            Text(
                text = "DAFTAR TRANSAKSI TERFILTER (${report.filteredTransactions.size})",
                fontFamily = ShareTechMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Daftar Transaksi Terfilter
            if (report.filteredTransactions.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = CutCornerShape(8.dp)
                ) {
                    Text(
                        text = "Belum ada transaksi tercatat untuk kategori ${selectedCategory.label}.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .testTag("radar_inspect_transaction_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(
                        items = report.filteredTransactions,
                        key = { it.id }
                    ) { tx ->
                        val catColor = categoryColor(tx.category)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = CutCornerShape(6.dp),
                            border = BorderStroke(
                                width = 0.8.dp,
                                color = if (tx.isIsrafFlagged) errorColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(catColor.copy(alpha = 0.16f), CutCornerShape(3.dp))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = tx.category.label.uppercase(),
                                                fontFamily = ShareTechMonoFontFamily,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = catColor
                                            )
                                        }
                                        if (tx.isIsrafFlagged) {
                                            Box(
                                                modifier = Modifier
                                                    .background(errorColor.copy(alpha = 0.18f), CutCornerShape(3.dp))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = "ISRAF ${tx.budgetUsagePercent ?: 100}%",
                                                    fontFamily = ShareTechMonoFontFamily,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = errorColor
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = tx.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${tx.accountName} • ${AmanahFormatters.formatDateShort(Date(tx.dateMillis))}",
                                        fontFamily = ShareTechMonoFontFamily,
                                        fontSize = 9.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = maskRp(tx.amount),
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (tx.isIsrafFlagged) errorColor else catColor
                                )
                            }
                        }
                    }
                }
            }

            // Tombol Aksi Lanjutan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onNavigateToBudget()
                    },
                    shape = CutCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("radar_inspect_budget_btn")
                ) {
                    Text(
                        text = "Atur Pagu",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = {
                        onDismiss()
                        onNavigateToAnalytics()
                    },
                    shape = CutCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                    modifier = Modifier
                        .weight(1.3f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("radar_inspect_audit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Audit SLI & Proyeksi",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onNavigateToHaulNisab()
                },
                shape = CutCornerShape(6.dp),
                border = BorderStroke(1.dp, secondaryColor.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("radar_inspect_haul_btn")
            ) {
                Text(
                    text = "Buka Pelacak Haul 354 Hari & Proyeksi Zakat →",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = secondaryColor
                )
            }
        }
    }
}
