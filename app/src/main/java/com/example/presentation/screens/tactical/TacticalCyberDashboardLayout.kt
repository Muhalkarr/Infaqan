package com.example.presentation.screens.tactical

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.accounting.JournalEntry
import com.example.core.rezeki.RezekiNonTunaiRecord
import com.example.core.state.AmanahLedgerUiState
import com.example.core.state.AmanahLedgerViewModel
import com.example.presentation.components.BudgetCategoryAllocationChart
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberNeonGreenContainer
import com.example.ui.theme.CyberTacticalBorder
import com.example.ui.theme.CyberTacticalGold
import com.example.ui.theme.CyberTerminalBackground
import com.example.ui.theme.CyberTerminalSurface
import com.example.ui.theme.CyberTerminalSurfaceVariant
import com.example.ui.theme.CyberTerminalTextPrimary
import com.example.ui.theme.CyberTerminalTextSecondary
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.core.util.AmanahFormatters
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Date
import kotlin.math.cos
import kotlin.math.sin

/**
 * TAMPILAN KHUSUS PROTOKOL TAKTIS (STRONGHOLD PROTOCOL HUD)
 * Menghadirkan transformasi total:
 * 1. Command Console Header dengan LED sequence lights.
 * 2. Sonar Radar Hologram Canvas dengan sweep scanning live.
 * 3. Asset Matrix Diagnostic Panel dengan multi-meter bar.
 * 4. Hexagonal Tactical Action Dock (Node OP//01 sampai OP//06).
 * 5. Telemetry Transaction Event Stream.
 */
@Composable
fun TacticalCyberDashboardView(
    state: AmanahLedgerUiState,
    viewModel: AmanahLedgerViewModel,
    listState: LazyListState,
    onOpenDrawer: () -> Unit,
    onOpenThemeDialog: () -> Unit,
    onNavigateToAddTransaction: () -> Unit,
    onNavigateToRezeki: () -> Unit,
    onNavigateToBudget: () -> Unit,
    onNavigateToRules: () -> Unit,
    onNavigateToHaulNisab: () -> Unit,
    onNavigateToVaultHistory: () -> Unit,
    onNavigateToFaraidh: () -> Unit,
    onNavigateToAnalytics: () -> Unit = {},
    onSelectEntryForDetail: (JournalEntry) -> Unit,
    onEditEntry: (String) -> Unit,
    onDeleteEntry: (JournalEntry) -> Unit,
    onEditRezeki: (RezekiNonTunaiRecord) -> Unit,
    onDeleteRezeki: (RezekiNonTunaiRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    var streamSearchQuery by remember { mutableStateOf("") }
    var streamDisplayLimit by remember { mutableIntStateOf(15) }
    val filteredStreamEntries = remember(state.journalEntries, streamSearchQuery) {
        if (streamSearchQuery.isBlank()) {
            state.journalEntries
        } else {
            val trimmed = streamSearchQuery.trim()
            state.journalEntries.filter {
                it.description.contains(streamSearchQuery, ignoreCase = true) ||
                    it.transactionType.contains(streamSearchQuery, ignoreCase = true) ||
                    it.primaryAmount.toLong().toString().contains(trimmed) ||
                    it.totalDebit.toLong().toString().contains(trimmed)
            }
        }
    }
    val visibleStreamEntries = remember(filteredStreamEntries, streamDisplayLimit) {
        filteredStreamEntries.take(streamDisplayLimit)
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 10.dp,
            bottom = 120.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "tactical_top_spacer") { Spacer(modifier = Modifier.height(6.dp)) }

        // 1. COMMAND CONSOLE HEADER (Bukan AppBar biasa)
        item(key = "tactical_command_header") {
            TacticalCommandHeader(
                isMasked = state.securityConfig.isMaskBalance,
                appDisplayMode = state.appDisplayMode,
                onOpenDrawer = onOpenDrawer,
                onOpenThemeDialog = onOpenThemeDialog,
                onTogglePrivacy = { viewModel.toggleBalancePrivacy() },
                onToggleDisplayMode = { viewModel.toggleAppDisplayMode() }
            )
        }

        // 2. SONAR RADAR HOLO-GRID & NISAB HAUL TARGET MONITOR (Detik 0:21 - 0:25)
        if (state.featureVisibilityConfig.isSyariahModuleEnabled && state.featureVisibilityConfig.showHaulNisab) {
            item(key = "tactical_sonar_radar") {
                TacticalSonarRadarCard(
                    state = state,
                    nf = nf,
                    onClick = onNavigateToHaulNisab,
                    onNavigateToAnalytics = onNavigateToAnalytics,
                    onNavigateToBudget = onNavigateToBudget
                )
            }
        }

        // 3. ASSET MATRIX DIAGNOSTIC TERMINAL (Kartu Saldo Taktis Bersegmen LED)
        item(key = "tactical_asset_matrix") {
            TacticalAssetMatrixCard(
                state = state,
                nf = nf,
                onNavigateToVaultHistory = onNavigateToVaultHistory,
                onNavigateToAnalytics = onNavigateToAnalytics
            )
        }

        // 4. HEXAGONAL ACTION DOCK (Modular Action Nodes OP//01 - OP//06)
        item(key = "tactical_action_dock") {
            TacticalActionDock(
                onAddTransaction = onNavigateToAddTransaction,
                onAddRezeki = onNavigateToRezeki,
                onManageBudget = onNavigateToBudget,
                onAuditSyariah = onNavigateToRules,
                onHaulNisab = onNavigateToHaulNisab,
                onFaraidh = onNavigateToFaraidh
            )
        }

        // 5. VISUALISASI ALOKASI ANGGARAN MAQASHID SYARIAH
        if (state.featureVisibilityConfig.isOperationalModuleEnabled && state.featureVisibilityConfig.showBudgetAllocation) {
            item(key = "tactical_budget_chart") {
                BudgetCategoryAllocationChart(
                    budgetCategories = state.budgets,
                    journalEntries = state.journalEntries,
                    currencySymbol = state.primaryCurrencySymbol,
                    onNavigateToBudget = onNavigateToBudget
                )
            }
        }

        // 6. REZEKI NON-TUNAI TACTICAL MANIFEST
        if (state.featureVisibilityConfig.isOperationalModuleEnabled && state.featureVisibilityConfig.showRezekiNonTunai && state.rezekiNonTunaiList.isNotEmpty()) {
            item(key = "tactical_rezeki_manifest") {
                TacticalRezekiManifestCard(
                    rezekiList = state.rezekiNonTunaiList,
                    nf = nf,
                    onAddRezeki = onNavigateToRezeki,
                    onEditRezeki = onEditRezeki,
                    onDeleteRezeki = onDeleteRezeki
                )
            }
        }

        // 7. TELEMETRY TRANSACTION EVENT STREAM (Lazy items dengan view recycling)
        tacticalTransactionStreamItems(
            hasAnyEntries = state.journalEntries.isNotEmpty(),
            searchQuery = streamSearchQuery,
            onSearchQueryChange = { streamSearchQuery = it },
            filteredCount = filteredStreamEntries.size,
            visibleEntries = visibleStreamEntries,
            displayLimit = streamDisplayLimit,
            onLoadMore = { streamDisplayLimit += 30 },
            onShowAll = { streamDisplayLimit = filteredStreamEntries.size },
            onCollapse = { streamDisplayLimit = 15 },
            nf = nf,
            onSelectEntry = onSelectEntryForDetail,
            onEditEntry = onEditEntry,
            onDeleteEntry = onDeleteEntry
        )

        item(key = "tactical_bottom_spacer") { Spacer(modifier = Modifier.height(100.dp)) }
    }
}

/**
 * 1. Tactical Command Header dengan Lampu LED Sequence
 */
@Composable
private fun TacticalCommandHeader(
    isMasked: Boolean,
    appDisplayMode: com.example.core.datastore.AppDisplayMode,
    onOpenDrawer: () -> Unit,
    onOpenThemeDialog: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onToggleDisplayMode: () -> Unit
) {

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = CutCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CutCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), CutCornerShape(4.dp))
                            .clickable { onOpenDrawer() }
                            .testTag("tactical_sidebar_menu_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Buka Menu Sidebar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "KONSOL KEUANGAN SYARIAH",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 0.3.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f), CutCornerShape(2.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text("v${com.example.BuildConfig.VERSION_NAME}", fontFamily = ShareTechMonoFontFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, maxLines = 1, softWrap = false)
                            }
                        }
                        Text(
                            text = "STRONGHOLD PROTOCOL: AMANAH ALLIANCE",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 8.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onTogglePrivacy,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("tactical_privacy_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isMasked) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Sembunyikan Saldo",
                            tint = if (isMasked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Surface(
                        onClick = onOpenThemeDialog,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = CutCornerShape(4.dp),
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("tactical_theme_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = "Pilih Tema", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Text(
                                text = "THEME",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))

            // Sequence Indicator LED (01, 02, 03, 04) & Military Clock (terisolasi di leaf composable)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TacticalLedSequenceRow()
                TacticalZuluClockText()
            }

            // Mode Tampilan Switcher (Ringkas vs Lengkap)
            val isSimpleMode = appDisplayMode == com.example.core.datastore.AppDisplayMode.SIMPLE
            Surface(
                onClick = onToggleDisplayMode,
                shape = CutCornerShape(4.dp),
                color = if (isSimpleMode)
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                else
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(
                    0.9.dp,
                    if (isSimpleMode)
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                    else
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("dashboard_mode_switch_chip")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isSimpleMode) Icons.Default.AutoAwesome else Icons.Default.Nightlight,
                            contentDescription = null,
                            tint = if (isSimpleMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isSimpleMode) "MODE TAMPILAN: RINGKAS" else "MODE TAMPILAN: LENGKAP SYARIAH",
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isSimpleMode) "KE LENGKAP" else "RINGKASKAN",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSimpleMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Ubah Mode Tampilan",
                            tint = if (isSimpleMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TacticalLedSequenceRow() {
    var activeLedIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500L)
            activeLedIndex = (activeLedIndex + 1) % 4
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0..3) {
            val active = activeLedIndex == i
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                            CutCornerShape(1.dp)
                        )
                )
                Text(
                    text = "0${i + 1}",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 8.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun TacticalZuluClockText() {
    var currentClock by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            currentClock = AmanahFormatters.formatTimeHms(Date())
            delay(1000L)
        }
    }
    Text(
        text = "ZULU: ${if (currentClock.isNotBlank()) currentClock else "12:00:00"} // SYC",
        fontFamily = ShareTechMonoFontFamily,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        letterSpacing = 0.5.sp
    )
}

/**
 * 2. Sonar Radar Hologram Card (Dinamis mengikuti progres Nisab, siklus Haul 354 hari, dan filter titik transaksi)
 */
@Composable
private fun TacticalSonarRadarCard(
    state: AmanahLedgerUiState,
    nf: NumberFormat,
    onClick: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToBudget: () -> Unit
) {
    var selectedCategory by rememberSaveable { mutableStateOf(TacticalRadarCategory.ALL) }
    var showRadarInspectSheet by rememberSaveable { mutableStateOf(false) }

    val radarSnapshot = remember(
        state.journalEntries,
        state.accounts,
        state.ibadahDeposits,
        state.haulStartDate,
        state.totalAssets,
        state.nisabThreshold,
        state.isNisabReached,
        selectedCategory
    ) {
        TacticalRadarEngine.buildSnapshot(
            state = state,
            selectedCategory = selectedCategory
        )
    }

    val isMasked = state.securityConfig.isMaskBalance
    val showHaulTarget = selectedCategory == TacticalRadarCategory.ALL || selectedCategory == TacticalRadarCategory.ZAKAT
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

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("tactical_sonar_radar_card"),
        shape = CutCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(6.dp).background(primaryColor, CutCornerShape(1.dp)))
                    Text(
                        text = if (selectedCategory == TacticalRadarCategory.ALL) {
                            "TARGET POINT // HAUL & NISAB RADAR"
                        } else {
                            "RADAR TRANSAKSI // ${selectedCategory.label.uppercase()}"
                        },
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = primaryColor,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (showHaulTarget) {
                        when {
                            radarSnapshot.isHaulComplete -> "[ZAKAT: LOCKED]"
                            radarSnapshot.isNisabReached -> "[NISAB: REACHED]"
                            else -> "[NISAB: ${radarSnapshot.nisabPercent}%]"
                        }
                    } else {
                        "[${radarSnapshot.matchingCount} TITIK]"
                    },
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (showHaulTarget && radarSnapshot.isNisabReached) secondaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Opsi Filter Kategori Titik Radar: Semua, Infaq, Zakat, Operasional, Tabungan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TacticalRadarCategory.entries.forEach { category ->
                    val isSelected = selectedCategory == category
                    val count = radarSnapshot.categoryCounts[category] ?: 0
                    val chipColor = categoryColor(category)
                    Surface(
                        shape = CutCornerShape(4.dp),
                        color = if (isSelected) chipColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 0.8.dp,
                            color = if (isSelected) chipColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(4.dp))
                            .clickable { selectedCategory = category }
                            .testTag("radar_filter_${category.tagSuffix}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(chipColor, CutCornerShape(1.dp))
                            )
                            Text(
                                text = "${category.label} ($count)",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) chipColor else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val radarOutlineColor = MaterialTheme.colorScheme.outline

                // Square Matrix Radar Canvas (Ketuk untuk Inspeksi Daftar Transaksi & Deviasi Israf)
                TacticalSonarRadarCanvas(
                    radarOutlineColor = radarOutlineColor,
                    radarSweepColor = primaryColor,
                    radarBlipColor = secondaryColor,
                    tertiaryBlipColor = tertiaryColor,
                    errorBlipColor = errorColor,
                    nisabProgress = radarSnapshot.nisabProgress,
                    haulProgress = radarSnapshot.haulProgress,
                    isNisabReached = radarSnapshot.isNisabReached,
                    isHaulComplete = radarSnapshot.isHaulComplete,
                    showHaulTarget = showHaulTarget,
                    blips = radarSnapshot.blips,
                    onInspectClick = { showRadarInspectSheet = true }
                )

                // Data telemetry samping radar (dinamis mengikuti kategori filter aktif)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (showHaulTarget) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ambang Nisab (85g Emas):",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!isMasked) {
                                Text(
                                    text = "${radarSnapshot.nisabPercent}%",
                                    fontFamily = ShareTechMonoFontFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (radarSnapshot.isNisabReached) primaryColor else secondaryColor
                                )
                            }
                        }
                        Text(
                            text = if (isMasked) "Rp ••••••" else "Rp ${nf.format(state.nisabThreshold.toLong())}",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = secondaryColor
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "Sisa Haul Hijriah (354 Hari):",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${radarSnapshot.haulDaysRemaining} HARI TERSISA",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = primaryColor
                            )
                            Box(
                                modifier = Modifier
                                    .background(primaryColor.copy(alpha = 0.14f), CutCornerShape(2.dp))
                                    .border(0.7.dp, primaryColor.copy(alpha = 0.55f), CutCornerShape(2.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text("LUNAR", fontFamily = ShareTechMonoFontFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                            }
                        }

                        Text(
                            text = if (selectedCategory == TacticalRadarCategory.ALL) {
                                "Titik Radar: ${radarSnapshot.matchingCount} entri (${radarSnapshot.blips.size} terplot)"
                            } else {
                                "Data Zakat: ${radarSnapshot.matchingCount} entri • ${if (isMasked) "Rp ••••••" else "Rp ${nf.format(radarSnapshot.totalFilteredAmount.toLong())}"}"
                            },
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 9.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        val activeColor = categoryColor(selectedCategory)
                        Text(
                            text = "Volume ${selectedCategory.label}:",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isMasked) "Rp ••••••" else "Rp ${nf.format(radarSnapshot.totalFilteredAmount.toLong())}",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = activeColor
                        )
                        Text(
                            text = "${radarSnapshot.matchingCount} transaksi terlacak di radar",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val latestBlip = radarSnapshot.blips.firstOrNull()
                        Text(
                            text = if (latestBlip != null) {
                                "Terbaru: ${latestBlip.label}"
                            } else {
                                "Belum ada titik transaksi pada kategori ini"
                            },
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 9.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ketuk radar untuk inspeksi →",
                                fontFamily = ShareTechMonoFontFamily,
                                fontSize = 9.sp,
                                color = primaryColor,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = CutCornerShape(4.dp),
                                color = primaryColor.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(4.dp))
                                    .clickable { showRadarInspectSheet = true }
                                    .testTag("tactical_radar_inspect_btn")
                            ) {
                                Text(
                                    text = "[INSPEKSI]",
                                    fontFamily = ShareTechMonoFontFamily,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (showHaulTarget) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ketuk kotak radar untuk inspeksi transaksi & audit israf",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CutCornerShape(4.dp),
                        color = primaryColor.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(4.dp))
                            .clickable { showRadarInspectSheet = true }
                            .testTag("tactical_radar_inspect_btn")
                    ) {
                        Text(
                            text = "[INSPEKSI]",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }

    if (showRadarInspectSheet) {
        TacticalRadarInspectSheet(
            state = state,
            selectedCategory = selectedCategory,
            categoryCounts = radarSnapshot.categoryCounts,
            onSelectCategory = { selectedCategory = it },
            nf = nf,
            onDismiss = { showRadarInspectSheet = false },
            onNavigateToAnalytics = onNavigateToAnalytics,
            onNavigateToBudget = onNavigateToBudget,
            onNavigateToHaulNisab = onClick
        )
    }
}

@Composable
private fun TacticalSonarRadarCanvas(
    radarOutlineColor: Color,
    radarSweepColor: Color,
    radarBlipColor: Color,
    tertiaryBlipColor: Color,
    errorBlipColor: Color,
    nisabProgress: Float,
    haulProgress: Float,
    isNisabReached: Boolean,
    isHaulComplete: Boolean,
    showHaulTarget: Boolean,
    blips: List<TacticalRadarBlip>,
    onInspectClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar_anim")
    val sweepAngleState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_sweep"
    )

    // Sudut target mengikuti progres siklus Haul 354 hari (-90° = jam 12, searah jarum jam)
    val haulBlipAngleDeg = remember(haulProgress) { -90f + (haulProgress.coerceIn(0f, 1f) * 360f) }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(94.dp)
            .clip(CutCornerShape(6.dp))
            .clickable { onInspectClick() }
            .testTag("tactical_radar_canvas_inspect_btn")
            .background(MaterialTheme.colorScheme.surfaceVariant, CutCornerShape(6.dp))
            .border(1.dp, radarOutlineColor.copy(alpha = 0.6f), CutCornerShape(6.dp))
            .padding(6.dp)
            .drawWithCache {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.width / 2f
                val outerStroke = Stroke(width = 1.2f)
                val innerStroke = Stroke(width = 1f)
                val midTopLeft = Offset(size.width * 0.18f, size.height * 0.18f)
                val midSize = Size(size.width * 0.64f, size.height * 0.64f)
                val innerTopLeft = Offset(size.width * 0.35f, size.height * 0.35f)
                val innerSize = Size(size.width * 0.30f, size.height * 0.30f)

                val normalizedDistance = if (isHaulComplete) {
                    0f
                } else {
                    (1f - nisabProgress.coerceIn(0f, 1f)) * 0.72f + 0.14f
                }
                val haulBlipRad = Math.toRadians(haulBlipAngleDeg.toDouble())
                val haulBlipCenter = Offset(
                    x = center.x + (radius * normalizedDistance) * cos(haulBlipRad).toFloat(),
                    y = center.y + (radius * normalizedDistance) * sin(haulBlipRad).toFloat()
                )
                val haulBlipSizePx = if (isNisabReached) 7f else 6f
                val haulBlipTopLeft = Offset(haulBlipCenter.x - haulBlipSizePx / 2f, haulBlipCenter.y - haulBlipSizePx / 2f)
                val haulBlipSize = Size(haulBlipSizePx, haulBlipSizePx)
                val activeHaulColor = if (isNisabReached) radarSweepColor else radarBlipColor

                val haulRingRadius = radius * 0.76f
                val haulArcTopLeft = Offset(center.x - haulRingRadius, center.y - haulRingRadius)
                val haulArcSize = Size(haulRingRadius * 2f, haulRingRadius * 2f)
                val haulArcSweep = (haulProgress.coerceIn(0f, 1f) * 360f).coerceAtLeast(6f)
                val haulArcStroke = Stroke(width = 2.2f, cap = StrokeCap.Round)
                val reticleStroke = Stroke(width = 1.2f)
                val reticleTopLeft = Offset(haulBlipCenter.x - 7f, haulBlipCenter.y - 7f)
                val reticleSize = Size(14f, 14f)

                val cachedBlips = blips.map { blip ->
                    val rad = Math.toRadians(blip.angleDeg.toDouble())
                    val pt = Offset(
                        x = center.x + (radius * blip.normalizedRadius) * cos(rad).toFloat(),
                        y = center.y + (radius * blip.normalizedRadius) * sin(rad).toFloat()
                    )
                    val color = when (blip.category) {
                        TacticalRadarCategory.INFAQ -> radarSweepColor
                        TacticalRadarCategory.ZAKAT -> radarBlipColor
                        TacticalRadarCategory.OPERASIONAL -> errorBlipColor
                        TacticalRadarCategory.TABUNGAN -> tertiaryBlipColor
                        TacticalRadarCategory.ALL -> radarSweepColor
                    }
                    Triple(blip, pt, color)
                }

                onDrawBehind {
                    drawRect(radarOutlineColor, style = outerStroke)
                    drawRect(radarOutlineColor.copy(alpha = 0.65f), topLeft = midTopLeft, size = midSize, style = innerStroke)
                    drawRect(radarOutlineColor.copy(alpha = 0.45f), topLeft = innerTopLeft, size = innerSize, style = innerStroke)
                    drawLine(radarOutlineColor.copy(alpha = 0.7f), Offset(center.x, 0f), Offset(center.x, size.height), 1f)
                    drawLine(radarOutlineColor.copy(alpha = 0.7f), Offset(0f, center.y), Offset(size.width, center.y), 1f)

                    if (showHaulTarget) {
                        drawArc(
                            color = radarBlipColor.copy(alpha = if (haulProgress > 0f) 0.75f else 0.35f),
                            startAngle = -90f,
                            sweepAngle = haulArcSweep,
                            useCenter = false,
                            topLeft = haulArcTopLeft,
                            size = haulArcSize,
                            style = haulArcStroke
                        )
                    }

                    // Titik-titik data transaksi hasil filter kategori
                    for ((_, pt, color) in cachedBlips) {
                        drawCircle(color = color.copy(alpha = 0.9f), radius = 3.2f, center = pt)
                    }

                    // Titik target Haul & Nisab utama
                    if (showHaulTarget) {
                        drawRect(color = activeHaulColor, topLeft = haulBlipTopLeft, size = haulBlipSize)
                        if (isNisabReached) {
                            drawRect(
                                color = radarBlipColor.copy(alpha = 0.85f),
                                topLeft = reticleTopLeft,
                                size = reticleSize,
                                style = reticleStroke
                            )
                        }
                    }
                }
            }
            .drawBehind {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.width / 2f
                val sweepDeg = sweepAngleState.value
                val rad = Math.toRadians(sweepDeg.toDouble())
                val endX = center.x + radius * cos(rad).toFloat()
                val endY = center.y + radius * sin(rad).toFloat()
                drawLine(
                    color = radarSweepColor,
                    start = center,
                    end = Offset(endX, endY),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Square
                )

                // Efek ping sonar pada titik-titik data saat sapuan radar lewat
                for (blip in blips) {
                    val angularDelta = kotlin.math.abs(((sweepDeg - blip.angleDeg + 540f) % 360f) - 180f)
                    if (angularDelta < 28f) {
                        val pingIntensity = 1f - angularDelta / 28f
                        val blipRad = Math.toRadians(blip.angleDeg.toDouble())
                        val pingCenter = Offset(
                            x = center.x + (radius * blip.normalizedRadius) * cos(blipRad).toFloat(),
                            y = center.y + (radius * blip.normalizedRadius) * sin(blipRad).toFloat()
                        )
                        val color = when (blip.category) {
                            TacticalRadarCategory.INFAQ -> radarSweepColor
                            TacticalRadarCategory.ZAKAT -> radarBlipColor
                            TacticalRadarCategory.OPERASIONAL -> errorBlipColor
                            TacticalRadarCategory.TABUNGAN -> tertiaryBlipColor
                            TacticalRadarCategory.ALL -> radarSweepColor
                        }
                        drawCircle(
                            color = color.copy(alpha = pingIntensity * 0.5f),
                            radius = 3.5f + (1f - pingIntensity) * 7f,
                            center = pingCenter
                        )
                    }
                }

                // Efek ping sonar untuk titik target Haul/Nisab utama
                if (showHaulTarget) {
                    val angularDelta = kotlin.math.abs(((sweepDeg - haulBlipAngleDeg + 540f) % 360f) - 180f)
                    if (angularDelta < 34f) {
                        val pingIntensity = (1f - angularDelta / 34f)
                        val normalizedDistance = if (isHaulComplete) 0f else (1f - nisabProgress.coerceIn(0f, 1f)) * 0.72f + 0.14f
                        val blipRad = Math.toRadians(haulBlipAngleDeg.toDouble())
                        val pingCenter = Offset(
                            x = center.x + (radius * normalizedDistance) * cos(blipRad).toFloat(),
                            y = center.y + (radius * normalizedDistance) * sin(blipRad).toFloat()
                        )
                        drawCircle(
                            color = (if (isNisabReached) radarSweepColor else radarBlipColor).copy(alpha = pingIntensity * 0.48f),
                            radius = 4f + (1f - pingIntensity) * 9f,
                            center = pingCenter
                        )
                    }
                }
            }
    )
}

/**
 * 3. Tactical Asset Matrix Card (Panel Multimeter Diagnostik Saldo)
 */
@Composable
private fun TacticalAssetMatrixCard(
    state: AmanahLedgerUiState,
    nf: NumberFormat,
    onNavigateToVaultHistory: () -> Unit,
    onNavigateToAnalytics: () -> Unit = {}
) {
    var selectedMeterMode by rememberSaveable { mutableStateOf(TacticalSignalMeterMode.SLI) }
    val meterState = remember(
        state.journalEntries,
        state.accounts,
        state.rules,
        state.budgets,
        state.wallets,
        state.rezekiNonTunaiList,
        state.nisabThreshold,
        state.defaultInfaqRate,
        state.isPeriodScoped,
        state.scopedVaultCarryOverBalance,
        selectedMeterMode
    ) {
        TacticalLiquidityMeterEngine.compute(state = state, mode = selectedMeterMode)
    }

    val meterAccentColor = when (meterState.health) {
        TacticalSignalHealth.OPTIMAL, TacticalSignalHealth.BALANCED -> MaterialTheme.colorScheme.primary
        TacticalSignalHealth.WARNING -> MaterialTheme.colorScheme.secondary
        TacticalSignalHealth.CRITICAL -> MaterialTheme.colorScheme.error
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("tactical_asset_matrix_card"),
        shape = CutCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "// ASSET MATRIX DIAGNOSTIC",
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "DOUBLE-ENTRY // BALANCED",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            // Big Balance Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, CutCornerShape(6.dp))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CutCornerShape(6.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "TOTAL SALDO KAS LIKUID TERSEDIA:",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.securityConfig.isMaskBalance) "[ Rp •••••••••• ]" else "Rp ${nf.format(state.totalWalletBalance)}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.5.sp
                    )
                }
            }

            // Dynamic Multimeter Bar Segments (terhubung ke rasio SLI atau kecukupan likuiditas kas)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(
                            text = "LIQUIDITY SIGNAL METER:",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "[${meterState.statusBadge}] • ${meterState.activeSegments}/${meterState.totalSegments} SEG",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = meterAccentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TacticalSignalMeterMode.entries.forEach { mode ->
                            val isSelected = selectedMeterMode == mode
                            Surface(
                                shape = CutCornerShape(3.dp),
                                color = if (isSelected) meterAccentColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.dp else 0.7.dp,
                                    color = if (isSelected) meterAccentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(3.dp))
                                    .clickable { selectedMeterMode = mode }
                                    .testTag("signal_meter_mode_${mode.tagSuffix}")
                            ) {
                                Text(
                                    text = mode.label,
                                    fontFamily = ShareTechMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) meterAccentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(4.dp))
                        .clickable { onNavigateToAnalytics() }
                        .padding(vertical = 2.dp)
                        .testTag("liquidity_signal_meter_action"),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("liquidity_signal_meter_bar"),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (i in 0 until meterState.totalSegments) {
                            val active = i < meterState.activeSegments
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(9.dp)
                                    .background(
                                        if (active) {
                                            meterAccentColor.copy(alpha = 0.9f)
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                        },
                                        CutCornerShape(1.dp)
                                    )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = meterState.primaryMetricLabel,
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                        )
                        Text(
                            text = "[AUDIT →]",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = meterState.subCaption,
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 8.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // Sub-Vault Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("INFAQ VAULT COMMITMENT:", fontFamily = ShareTechMonoFontFamily, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (state.securityConfig.isMaskBalance) "Rp •••••" else "Rp ${nf.format(state.virtualInfaqVaultBalance)}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                    shape = CutCornerShape(4.dp),
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CutCornerShape(4.dp))
                        .clickable { onNavigateToVaultHistory() }
                        .testTag("tactical_vault_logs_btn")
                ) {
                    Text(
                        text = "[VAULT LOGS]",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * 4. Hexagonal Action Dock (Node OP//01 sampai OP//06)
 */
@Composable
private fun TacticalActionDock(
    onAddTransaction: () -> Unit,
    onAddRezeki: () -> Unit,
    onManageBudget: () -> Unit,
    onAuditSyariah: () -> Unit,
    onHaulNisab: () -> Unit,
    onFaraidh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "// TACTICAL ACTION NODES",
                fontFamily = ChakraPetchFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp
            )
            Text(
                text = "HEX//GRID READY",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Row 1
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TacticalNodeButton(
                code = "OP//01",
                label = "CATAT MUTASI",
                icon = Icons.Default.Add,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                onClick = onAddTransaction
            )
            TacticalNodeButton(
                code = "OP//02",
                label = "REZEKI HADIAH",
                icon = Icons.Default.CardGiftcard,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
                onClick = onAddRezeki
            )
        }

        // Row 2
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TacticalNodeButton(
                code = "OP//03",
                label = "AUDIT SYARIAH",
                icon = Icons.Default.Shield,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                onClick = onAuditSyariah
            )
            TacticalNodeButton(
                code = "OP//04",
                label = "BUDGET MATRIX",
                icon = Icons.Default.Savings,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
                onClick = onManageBudget
            )
        }

        // Row 3
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TacticalNodeButton(
                code = "OP//05",
                label = "PELACAK NISAB",
                icon = Icons.Default.AutoAwesome,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                onClick = onHaulNisab
            )
            TacticalNodeButton(
                code = "OP//06",
                label = "HISAB FARAIDH",
                icon = Icons.Default.AccountBalance,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
                onClick = onFaraidh
            )
        }
    }
}

@Composable
private fun TacticalNodeButton(
    code: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val dynamicAccent = if (accentColor == CyberNeonGreen) MaterialTheme.colorScheme.primary else if (accentColor == CyberTacticalGold) MaterialTheme.colorScheme.secondary else accentColor

    Surface(
        modifier = modifier.clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        shape = CutCornerShape(6.dp),
        border = BorderStroke(1.dp, dynamicAccent.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(dynamicAccent.copy(alpha = 0.15f), CutCornerShape(4.dp))
                    .border(0.8.dp, dynamicAccent.copy(alpha = 0.5f), CutCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = dynamicAccent, modifier = Modifier.size(17.dp))
            }
            Column {
                Text(text = code, fontFamily = ShareTechMonoFontFamily, fontSize = 8.5.sp, color = dynamicAccent, fontWeight = FontWeight.Bold)
                Text(text = label, fontFamily = ChakraPetchFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/**
 * 5. Tactical Rezeki Manifest Card
 */
@Composable
private fun TacticalRezekiManifestCard(
    rezekiList: List<RezekiNonTunaiRecord>,
    nf: NumberFormat,
    onAddRezeki: () -> Unit,
    onEditRezeki: (RezekiNonTunaiRecord) -> Unit,
    onDeleteRezeki: (RezekiNonTunaiRecord) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = CutCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "// REZEKI NON-TUNAI MANIFEST",
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "${rezekiList.size} ITEMS",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rezekiList.take(3).forEach { record ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CutCornerShape(4.dp),
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().clickable { onEditRezeki(record) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = record.title,
                                    fontFamily = ChakraPetchFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "DARI: ${record.giverName.ifBlank { "Anonim" }} // SYUKUR",
                                    fontFamily = ShareTechMonoFontFamily,
                                    fontSize = 8.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Rp ${nf.format(record.estimatedValue.toLong())}",
                                    fontFamily = ShareTechMonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { onEditRezeki(record) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Rezeki",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteRezeki(record) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Hapus Rezeki",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 7. Telemetry Transaction Event Stream (Lazy items untuk scroll mulus)
 */
private fun LazyListScope.tacticalTransactionStreamItems(
    hasAnyEntries: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    filteredCount: Int,
    visibleEntries: List<JournalEntry>,
    displayLimit: Int,
    onLoadMore: () -> Unit,
    onShowAll: () -> Unit,
    onCollapse: () -> Unit,
    nf: NumberFormat,
    onSelectEntry: (JournalEntry) -> Unit,
    onEditEntry: (String) -> Unit,
    onDeleteEntry: (JournalEntry) -> Unit
) {
    item(key = "tactical_stream_header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "// TELEMETRY JOURNAL LOG STREAM",
                fontFamily = ChakraPetchFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp
            )
            Text(
                text = "${visibleEntries.size}/$filteredCount RECORDS",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    if (hasAnyEntries) {
        item(key = "tactical_stream_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        "Cari catatan lama / nominal...",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 11.sp
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Hapus Pencarian", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = CutCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tactical_journal_search_input")
            )
        }
    }

    if (filteredCount == 0) {
        item(key = "tactical_stream_empty") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, CutCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CutCornerShape(8.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isBlank()) "[NO TELEMETRY LOGS RECORDED]" else "[NO MATCHING LOGS FOR '$searchQuery']",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        items(items = visibleEntries, key = { it.id }) { entry ->
            TacticalTransactionLogItem(
                entry = entry,
                nf = nf,
                onSelectEntry = onSelectEntry,
                onEditEntry = onEditEntry,
                onDeleteEntry = onDeleteEntry
            )
        }

        if (filteredCount > 15) {
            item(key = "tactical_stream_pagination") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (displayLimit < filteredCount) {
                        OutlinedButton(
                            onClick = onLoadMore,
                            shape = CutCornerShape(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tactical_load_more_btn")
                        ) {
                            Text("MUAT +30", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onShowAll,
                            shape = CutCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tactical_show_all_btn")
                        ) {
                            Text("SEMUA ($filteredCount)", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (displayLimit > 15) {
                        OutlinedButton(
                            onClick = onCollapse,
                            shape = CutCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("RINGKAS KE 15 TERBARU", fontFamily = ShareTechMonoFontFamily, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TacticalTransactionLogItem(
    entry: JournalEntry,
    nf: NumberFormat,
    onSelectEntry: (JournalEntry) -> Unit,
    onEditEntry: (String) -> Unit,
    onDeleteEntry: (JournalEntry) -> Unit
) {
    val isIncome = entry.transactionType == "INFLOW" || entry.transactionType == "INCOME"
    val isPayout = entry.transactionType == "INFAQ_PAYOUT"
    val amountColor = when {
        isIncome -> MaterialTheme.colorScheme.primary
        isPayout -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.error
    }
    val typeCode = when (entry.transactionType) {
        "INFLOW", "INCOME" -> "IN//KASAB"
        "EXPENSE" -> "OUT//EXPENSE"
        "INFAQ_PAYOUT" -> "ZIS//DISBURSE"
        "TRANSFER" -> "MUT//TRANSFER"
        else -> entry.transactionType
    }
    val formattedTimestamp = remember(entry.id, entry.gregorianDate.time) {
        AmanahFormatters.formatCompactSlashTime(entry.gregorianDate)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectEntry(entry) },
        color = MaterialTheme.colorScheme.surface,
        shape = CutCornerShape(4.dp),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "[$formattedTimestamp]",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 8.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .background(amountColor.copy(alpha = 0.15f), CutCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = typeCode,
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 8.sp,
                            color = amountColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = entry.description,
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${if (isIncome) "+" else "-"}Rp ${nf.format(entry.primaryAmount.toLong())}",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = amountColor,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = { onEditEntry(entry.id) },
                    modifier = Modifier.testTag("tactical_edit_entry_button_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Transaksi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
                IconButton(
                    onClick = { onDeleteEntry(entry) },
                    modifier = Modifier.testTag("tactical_delete_entry_button_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Hapus Transaksi",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
