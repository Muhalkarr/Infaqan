package com.example.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.state.AmanahLedgerViewModel
import com.example.core.util.AmanahFormatters
import com.example.core.zakat.HaulAndHijriAlertEngine
import com.example.core.zakat.NisabReferenceStandard
import com.example.core.zakat.ZakatWalletClassification
import com.example.core.zakat.ZakatWalletRole
import com.example.presentation.components.DalilCrossLinkDialog
import com.example.presentation.components.HaulAndHijriAlertBanner
import com.example.ui.theme.TacticalSubScreenHeader
import com.example.ui.theme.isTactical
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZakatMaalAccountScreen(
    viewModel: AmanahLedgerViewModel,
    onNavigateBack: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    onNavigateToHaulNisab: () -> Unit = {},
    onNavigateToZakatReport: () -> Unit = {},
    onNavigateToNotificationSettings: () -> Unit = {},
    onNavigateToIslamicGrounding: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.zakatMaalAutoSummary
    val alertSummary = remember(
        summary,
        state.journalEntries,
        state.infaqDistributions,
        state.selectedHijriOffset
    ) {
        HaulAndHijriAlertEngine.evaluate(
            summary = summary,
            journalEntries = state.journalEntries,
            infaqDistributions = state.infaqDistributions,
            hijriOffsetDays = state.selectedHijriOffset
        )
    }
    val config = state.zakatReserveAutoConfig
    val isTactical = state.themeMode.isTactical
    val isMasked = state.securityConfig.isMaskBalance
    val nf = remember { AmanahFormatters.numberFormat() }

    val cardShape = if (isTactical) CutCornerShape(10.dp) else RoundedCornerShape(16.dp)
    val badgeShape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(8.dp)

    var showCompositionBreakdown by remember { mutableStateOf(false) }
    var showCreateAccountDialog by remember { mutableStateOf(false) }
    var showProvisionDialog by remember { mutableStateOf(false) }
    var showDisburseDialog by remember { mutableStateOf(false) }
    var showSilverPriceDialog by remember { mutableStateOf(false) }
    var showDalilDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.syncZakatMaalFromDatabase()
    }

    if (showDalilDialog) {
        DalilCrossLinkDialog(
            topicTitle = "Zakat Maal & Rekening Wajib",
            quranTagKeyword = "zakat",
            hadithTagKeyword = "zakat",
            qawaidTagKeyword = "zakat",
            onDismiss = { showDalilDialog = false },
            onOpenFullFiqhScreen = onNavigateToIslamicGrounding
        )
    }

    val animatedNisabProgress by animateFloatAsState(
        targetValue = summary.nisabProgressFraction,
        animationSpec = tween(durationMillis = 450),
        label = "zakat_maal_nisab_progress"
    )
    val animatedCoverageProgress by animateFloatAsState(
        targetValue = summary.reserveCoverageRatio,
        animationSpec = tween(durationMillis = 450),
        label = "zakat_reserve_coverage_progress"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (isTactical) {
                TacticalSubScreenHeader(
                    title = "Nisab & Rekening Zakat",
                    subCode = "ZKT//AUTO-MAAL-14",
                    onBack = onNavigateBack,
                    trailingActions = {
                        IconButton(
                            onClick = { showDalilDialog = true },
                            modifier = Modifier.testTag("zakat_maal_dalil_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Landasan Dalil Zakat Maal",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.syncZakatMaalFromDatabase() },
                            modifier = Modifier.testTag("zakat_maal_sync_button")
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Sinkronkan Hisab Nisab",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("zakat_maal_menu_sidebar_button")
                        ) {
                            Icon(
                                Icons.Default.Menu,
                                contentDescription = "Menu Sidebar",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            } else {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Column {
                            Text(
                                text = "Nisab & Rekening Zakat",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Hisab Maal Otomatis & Manajemen Rekening Wajib",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("zakat_maal_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showDalilDialog = true },
                            modifier = Modifier.testTag("zakat_maal_dalil_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Landasan Dalil Zakat Maal"
                            )
                        }
                        IconButton(
                            onClick = { viewModel.syncZakatMaalFromDatabase() },
                            modifier = Modifier.testTag("zakat_maal_sync_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sinkronkan Hisab Nisab"
                            )
                        }
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("zakat_maal_menu_sidebar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Buka Menu Sidebar"
                            )
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 0. PERINGATAN HITUNG MUNDUR HAUL & BULAN HIJRIYAH
            item {
                HaulAndHijriAlertBanner(
                    alertSummary = alertSummary,
                    onDisburseNow = { showDisburseDialog = true },
                    onOpenNotifications = onNavigateToNotificationSettings,
                    isMasked = isMasked
                )
            }

            // 1. KARTU HISAB NISAB & HAUL OTOMATIS
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zakat_maal_auto_nisab_card"),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (summary.isNisabReached) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hisab Nisab Maal Otomatis",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = summary.activeNisabLabel,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Surface(
                                color = if (summary.isNisabReached) {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = badgeShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (summary.isNisabReached) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            ) {
                                Text(
                                    text = when {
                                        summary.isNisabReached && summary.isHaulFulfilled -> "WAJIB ZAKAT"
                                        summary.isNisabReached -> "NISAB TERCAPAI"
                                        else -> "DI BAWAH NISAB"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (summary.isNisabReached) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Pemilih Standar Nisab
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NisabReferenceStandard.entries.forEach { std ->
                                val selected = config.nisabStandard == std
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        viewModel.updateZakatReserveAutoConfig(
                                            config.copy(nisabStandard = std)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = when (std) {
                                                NisabReferenceStandard.GOLD_85G -> "Emas 85g"
                                                NisabReferenceStandard.SILVER_595G -> "Perak 595g"
                                                NisabReferenceStandard.LOWER_OF_GOLD_SILVER -> "Terendah"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("nisab_std_${std.name.lowercase()}")
                                )
                            }
                        }

                        // Nilai Harta vs Ambang Nisab
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Harta Bersih Kena Zakat",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isMasked) "Rp ••••••••" else "Rp ${nf.format(summary.netZakatableWealth)}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Ambang Nisab Aktif",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Rp ${nf.format(summary.activeNisabThreshold)}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { animatedNisabProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            strokeCap = StrokeCap.Round,
                            color = if (summary.isNisabReached) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f%% dari Nisab", summary.nisabProgressFraction * 100f),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (summary.isHaulFulfilled) {
                                    "Haul terpenuhi (${summary.haulTargetDays} hari) • Tarif ${summary.applicableRatePercent}%"
                                } else {
                                    "Haul: ${summary.haulElapsedDays}/${summary.haulTargetDays} hr (sisa ${summary.haulRemainingDays} hr)"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (summary.isHaulFulfilled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Harga Acuan Perak + Link Haul
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showSilverPriceDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("edit_silver_price_btn"),
                                shape = badgeShape
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Perak: Rp ${nf.format(config.silverPricePerGram)}/g",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onNavigateToHaulNisab,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("open_haul_nisab_from_zakat_acc_btn"),
                                shape = badgeShape
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Atur Haul & Emas", fontSize = 11.sp, maxLines = 1)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        // Toggle Rincian Komponen Harta Kena Zakat
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { showCompositionBreakdown = !showCompositionBreakdown }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Rincian & Parameter Komponen Harta Kena Zakat",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (showCompositionBreakdown) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showCompositionBreakdown) "Tutup rincian" else "Buka rincian",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        AnimatedVisibility(visible = showCompositionBreakdown) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CompositionToggleRow(
                                    label = "Saldo Kantong Harta Kena Zakat",
                                    amountText = if (isMasked) "Rp •••" else "Rp ${nf.format(summary.zakatableWalletsBalance)}",
                                    checked = true,
                                    enabled = false,
                                    onCheckedChange = {}
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Tabungan Ibadah (Qurban/Umroh)",
                                    amountText = if (isMasked) "Rp •••" else "+Rp ${nf.format(summary.ibadahGoalsIncludedBalance)}",
                                    checked = config.includeIbadahGoalsInMaal,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includeIbadahGoalsInMaal = it))
                                    }
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Nilai Emas Fisik (${state.zakatMaal.goldWeightGrams}g)",
                                    amountText = if (isMasked) "Rp •••" else "+Rp ${nf.format(summary.physicalGoldValue)}",
                                    checked = config.includePhysicalGoldInMaal,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includePhysicalGoldInMaal = it))
                                    }
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Nilai Perak Fisik (${state.zakatCommodities.physicalSilverWeightGrams}g)",
                                    amountText = if (isMasked) "Rp •••" else "+Rp ${nf.format(summary.physicalSilverValue)}",
                                    checked = config.includePhysicalSilverInMaal,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includePhysicalSilverInMaal = it))
                                    }
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Piutang Qardh Lancar",
                                    amountText = if (isMasked) "Rp •••" else "+Rp ${nf.format(summary.qardhReceivablesBalance)}",
                                    checked = config.includeQardhReceivables,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includeQardhReceivables = it))
                                    }
                                )
                                CompositionToggleRow(
                                    label = "Kurangi Hutang Jatuh Tempo (Qardh)",
                                    amountText = if (isMasked) "Rp •••" else "-Rp ${nf.format(summary.shortTermDebtDeduction)}",
                                    checked = config.deductQardhDebts,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(deductQardhDebts = it))
                                    }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                Text(
                                    text = "Tambahkan Kewajiban Zakat Lain ke Target Rekening:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Zakat Profesi",
                                    amountText = "Rp ${nf.format(state.zakatProfesi.zakatAmount)}",
                                    checked = config.includeAccruedProfesiInTarget,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includeAccruedProfesiInTarget = it))
                                    }
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Zakat Perniagaan",
                                    amountText = "Rp ${nf.format(state.zakatPerniagaan.zakatAmount)}",
                                    checked = config.includeAccruedPerniagaanInTarget,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includeAccruedPerniagaanInTarget = it))
                                    }
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Zakat Fitrah Keluarga",
                                    amountText = "Rp ${nf.format(state.zakatFitrah.totalFitrahRupiah)}",
                                    checked = config.includeFitrahInTarget,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includeFitrahInTarget = it))
                                    }
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Zakat Rikaz (20%)",
                                    amountText = "Rp ${nf.format(state.zakatRikaz.zakatAmount)}",
                                    checked = config.includeRikazInTarget,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includeRikazInTarget = it))
                                    }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                Text(
                                    text = "Komoditas & Aset (Total masuk: Rp ${nf.format(summary.commoditiesMandatoryZakat)}):",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Pertanian (Zira'ah)",
                                    amountText = "Rp ${nf.format(state.zakatCommodities.agriculture.zakatRupiah)}",
                                    checked = config.includeAgricultureInTarget,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includeAgricultureInTarget = it))
                                    }
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Peternakan (An'am)",
                                    amountText = "Rp ${nf.format(state.zakatCommodities.livestock.totalEstimatedZakatRupiah)}",
                                    checked = config.includeLivestockInTarget,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includeLivestockInTarget = it))
                                    }
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Tambang (Ma'din 2,5%)",
                                    amountText = "Rp ${nf.format(state.zakatCommodities.mining.zakatAmount(state.goldPricePerGram))}",
                                    checked = config.includeMiningInTarget,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includeMiningInTarget = it))
                                    }
                                )
                                CompositionToggleRow(
                                    label = "Sertakan Mustaghallat (Sewa)",
                                    amountText = "Rp ${nf.format(state.zakatCommodities.mustaghallat.zakatAmount(state.goldPricePerGram))}",
                                    checked = config.includeMustaghallatInTarget,
                                    onCheckedChange = {
                                        viewModel.updateZakatReserveAutoConfig(config.copy(includeMustaghallatInTarget = it))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 2. KARTU REKENING KHUSUS ZAKAT WAJIB & MAAL (AUTO-PROVISION)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zakat_mandatory_reserve_card"),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(badgeShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = summary.primaryZakatWallet?.name ?: "Rekening Khusus Zakat Wajib",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Dana zakat di sini otomatis dikecualikan dari nisab (bebas zakat ganda)",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                shape = badgeShape
                            ) {
                                Text(
                                    text = if (summary.primaryZakatWallet != null) "AKTIF" else "BELUM ADA",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (summary.primaryZakatWallet == null) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                shape = badgeShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Belum ada kantong Rekening Zakat Wajib terpisah. Buat rekening escrow khusus agar dana zakat aman dan tidak bercampur dengan saldo belanja.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Button(
                                        onClick = { showCreateAccountDialog = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("create_zakat_reserve_account_btn"),
                                        shape = badgeShape
                                    ) {
                                        Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Buat Rekening Khusus Zakat Wajib", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Saldo Rekening Zakat",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isMasked) "Rp ••••••••" else "Rp ${nf.format(summary.zakatReserveAccountBalance)}",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Total Zakat Wajib Terhitung",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isMasked) "Rp ••••••••" else "Rp ${nf.format(summary.totalMandatoryZakatObligation)}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { animatedCoverageProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                strokeCap = StrokeCap.Round,
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (summary.reserveShortfallAmount > 0.0) {
                                        "Kurang setor: Rp ${nf.format(summary.reserveShortfallAmount)}"
                                    } else {
                                        "Cadangan mencukupi${if (summary.reserveSurplusAmount > 0.0) " (+Rp ${nf.format(summary.reserveSurplusAmount)})" else ""}"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (summary.reserveShortfallAmount > 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                                if (summary.recommendedMonthlyAutoSave > 0.0) {
                                    Text(
                                        text = "Saran/bln: Rp ${nf.format(summary.recommendedMonthlyAutoSave)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showProvisionDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("zakat_auto_provision_btn"),
                                    shape = badgeShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(Icons.Default.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sisihkan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = { showDisburseDialog = true },
                                    enabled = summary.zakatReserveAccountBalance > 0.0,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("zakat_account_disburse_btn"),
                                    shape = badgeShape
                                ) {
                                    Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Salurkan 8 Asnaf", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        // Otomatisasi Penyisihan Saat Catat Pemasukan
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Auto-Sisih Tiap Pemasukan",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "Otomatis memindahkan persentase pemasukan baru ke Rekening Zakat Wajib via jurnal transfer berimbang.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.autoProvisionOnIncome,
                                onCheckedChange = { enabled ->
                                    viewModel.updateZakatReserveAutoConfig(
                                        config.copy(autoProvisionOnIncome = enabled),
                                        showNotification = true
                                    )
                                },
                                modifier = Modifier.testTag("switch_auto_provision_zakat_income")
                            )
                        }

                        AnimatedVisibility(visible = config.autoProvisionOnIncome) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0.01 to "1%", 0.025 to "2,5%", 0.05 to "5%", 0.10 to "10%").forEach { (rate, label) ->
                                    val isRateSelected = kotlin.math.abs(config.autoProvisionRate - rate) < 0.0005
                                    FilterChip(
                                        selected = isRateSelected,
                                        onClick = {
                                            viewModel.updateZakatReserveAutoConfig(
                                                config.copy(autoProvisionRate = rate)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = "Tarif $label",
                                                fontSize = 11.sp,
                                                fontWeight = if (isRateSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. KLASIFIKASI PERAN KANTONG DALAM HISAB ZAKAT MAAL
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Klasifikasi Peran Kantong (${summary.walletClassifications.size})",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tentukan kantong mana yang dihitung dalam nisab, dijadikan rekening zakat, atau dikecualikan.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            items(summary.walletClassifications, key = { it.wallet.id }) { classification ->
                WalletZakatRoleCard(
                    classification = classification,
                    isMasked = isMasked,
                    nf = nf,
                    cardShape = cardShape,
                    badgeShape = badgeShape,
                    onSelectRole = { role ->
                        viewModel.setWalletZakatRole(classification.wallet.id, role)
                    }
                )
            }

            item {
                OutlinedButton(
                    onClick = onNavigateToZakatReport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("zakat_maal_open_full_report_btn"),
                    shape = badgeShape
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Lihat Laporan Zakat Lengkap & Riwayat Penyaluran", fontWeight = FontWeight.Bold)
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showCreateAccountDialog) {
        CreateZakatReserveAccountDialog(
            sourceWallets = state.wallets.filter { it.id != config.primaryZakatWalletId },
            getBalance = { walletId -> state.getWalletBalance(walletId) },
            recommendedDeposit = summary.reserveShortfallAmount.takeIf { it > 0.0 } ?: summary.recommendedMonthlyAutoSave,
            onDismiss = { showCreateAccountDialog = false },
            onConfirm = { name, institution, accountNumber, sourceWalletId, initialDeposit ->
                viewModel.createOrDesignateZakatAccount(
                    accountName = name,
                    institutionName = institution,
                    accountNumber = accountNumber,
                    initialDepositFromWalletId = sourceWalletId,
                    initialAmount = initialDeposit
                )
                showCreateAccountDialog = false
            }
        )
    }

    if (showProvisionDialog) {
        AutoProvisionToZakatDialog(
            sourceWallets = state.wallets.filter { w ->
                summary.walletClassifications.firstOrNull { it.wallet.id == w.id }?.role != ZakatWalletRole.ZAKAT_MANDATORY_RESERVE
            },
            getBalance = { walletId -> state.getWalletBalance(walletId) },
            defaultAmount = summary.reserveShortfallAmount
                .takeIf { it > 0.0 }
                ?: summary.recommendedMonthlyAutoSave.takeIf { it > 0.0 }
                ?: 100_000.0,
            targetAccountName = summary.primaryZakatWallet?.name ?: "Rekening Khusus Zakat Wajib",
            onDismiss = { showProvisionDialog = false },
            onConfirm = { sourceWalletId, amount, note ->
                viewModel.autoProvisionToZakatAccount(
                    sourceWalletId = sourceWalletId,
                    amount = amount,
                    note = note
                )
                showProvisionDialog = false
            }
        )
    }

    if (showDisburseDialog) {
        DisburseFromZakatAccountDialog(
            zakatWalletName = summary.primaryZakatWallet?.name ?: "Rekening Khusus Zakat Wajib",
            availableBalance = summary.zakatReserveAccountBalance,
            defaultAmount = summary.totalMandatoryZakatObligation.takeIf { it > 0.0 && it <= summary.zakatReserveAccountBalance }
                ?: summary.zakatReserveAccountBalance,
            journalEntries = state.journalEntries,
            infaqDistributions = state.infaqDistributions,
            hijriOffsetDays = state.selectedHijriOffset,
            onDismiss = { showDisburseDialog = false },
            onConfirm = { title, amount, asnaf, recipient, notes ->
                viewModel.disburseFromZakatAccount(
                    title = title,
                    amount = amount,
                    asnafCategory = asnaf,
                    recipientName = recipient,
                    notes = notes
                )
                showDisburseDialog = false
            }
        )
    }

    if (showSilverPriceDialog) {
        EditSilverPriceDialog(
            currentPrice = config.silverPricePerGram,
            onDismiss = { showSilverPriceDialog = false },
            onSave = { newPrice ->
                viewModel.updateZakatReserveAutoConfig(
                    config.copy(silverPricePerGram = newPrice),
                    showNotification = true
                )
                showSilverPriceDialog = false
            }
        )
    }
}

@Composable
private fun CompositionToggleRow(
    label: String,
    amountText: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = amountText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun WalletZakatRoleCard(
    classification: ZakatWalletClassification,
    isMasked: Boolean,
    nf: java.text.NumberFormat,
    cardShape: androidx.compose.ui.graphics.Shape,
    badgeShape: androidx.compose.ui.graphics.Shape,
    onSelectRole: (ZakatWalletRole) -> Unit
) {
    val wallet = classification.wallet
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_zakat_role_${wallet.id}"),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (classification.role == ZakatWalletRole.ZAKAT_MANDATORY_RESERVE) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (classification.role == ZakatWalletRole.ZAKAT_MANDATORY_RESERVE) {
                            Icons.Default.VerifiedUser
                        } else {
                            Icons.Default.AccountBalance
                        },
                        contentDescription = null,
                        tint = if (classification.role == ZakatWalletRole.ZAKAT_MANDATORY_RESERVE) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = wallet.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${wallet.institutionName} • ${wallet.type.displayName}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = if (isMasked) "Rp ••••••" else "Rp ${nf.format(classification.balance)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ZakatWalletRole.entries.forEach { role ->
                    val selected = classification.role == role
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectRole(role) },
                        shape = badgeShape,
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        label = {
                            Text(
                                text = when (role) {
                                    ZakatWalletRole.ZAKATABLE_WEALTH -> "Kena Zakat"
                                    ZakatWalletRole.ZAKAT_MANDATORY_RESERVE -> "Rekening Zakat"
                                    ZakatWalletRole.EXCLUDED_EARMARKED -> "Kecualikan"
                                },
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
        }
    }
}
