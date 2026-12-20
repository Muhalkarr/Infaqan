package com.example.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.accounting.JournalEntry
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.datastore.AppDisplayMode
import com.example.core.rezeki.RezekiNonTunaiRecord
import com.example.core.state.AmanahLedgerViewModel
import com.example.presentation.components.BudgetCategoryAllocationChart
import com.example.presentation.components.DashboardRezekiNonTunaiWidget
import com.example.presentation.components.DualCalendarCard
import com.example.presentation.components.EditRezekiDialog
import com.example.presentation.components.GlobalSearchDialog
import com.example.presentation.components.TunaikanInfaqSyukurDialog
import com.example.ui.theme.AmanahAdaptiveContentPane
import com.example.presentation.screens.dashboard.DashboardAlertBanner
import com.example.presentation.screens.dashboard.DashboardAnalyticsOverviewRow
import com.example.presentation.screens.dashboard.DashboardAppBar
import com.example.presentation.screens.dashboard.DashboardBackupNudgeBanner
import com.example.presentation.screens.dashboard.DashboardBudgetAllocationCard
import com.example.presentation.screens.dashboard.DashboardCategoryBudgetsSection
import com.example.presentation.screens.dashboard.DashboardDeleteEntryDialog
import com.example.presentation.screens.dashboard.DashboardDeleteRezekiDialog
import com.example.presentation.screens.dashboard.DashboardGuideBanner
import com.example.presentation.screens.dashboard.DashboardIslamicGroundingBanner
import com.example.presentation.screens.dashboard.DashboardJournalFilterRow
import com.example.presentation.screens.dashboard.DashboardJournalHeader
import com.example.presentation.screens.dashboard.DashboardJournalPaginationRow
import com.example.presentation.screens.dashboard.DashboardJournalSearchField
import com.example.presentation.screens.dashboard.DashboardModeSegmentedSelector
import com.example.presentation.screens.dashboard.DashboardOverBudgetAlertBanner
import com.example.presentation.screens.dashboard.DashboardQuickShortcutsGrid
import com.example.presentation.screens.dashboard.DashboardSedekahSubuhWidget
import com.example.presentation.screens.dashboard.IncomeBreakdownCard
import com.example.presentation.screens.dashboard.JournalDateFilter
import com.example.presentation.screens.dashboard.JournalEntryItemCard
import com.example.presentation.screens.dashboard.JournalTypeFilter
import com.example.presentation.screens.dashboard.SimpleModeHeroBalanceCard
import com.example.presentation.screens.dashboard.SimpleModeIbadahGlanceCard
import com.example.presentation.screens.dashboard.SimpleModeProFeaturesBanner
import com.example.presentation.screens.dashboard.SimpleModeQuickActionsRow
import com.example.presentation.screens.dashboard.ThemeSwitcherDialog
import com.example.presentation.screens.dashboard.TransactionDetailDialog
import com.example.presentation.screens.dashboard.matchesJournalFilters
import com.example.presentation.screens.dashboard.VirtualInfaqVaultCard as DashboardVirtualInfaqVaultCard
import com.example.presentation.components.VaultContributorsBottomSheet
import com.example.presentation.screens.tactical.TacticalCyberDashboardView
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.TacticalTelemetryRibbon
import com.example.ui.theme.isTactical
import kotlinx.coroutines.launch

@Composable
fun VirtualInfaqVaultCard(
    vaultBalance: Double,
    distributionCount: Int = 0,
    isMasked: Boolean = false,
    onToggleMask: () -> Unit = {},
    onDisburseClick: () -> Unit,
    onHistoryClick: () -> Unit = {}
) {
    DashboardVirtualInfaqVaultCard(
        vaultBalance = vaultBalance,
        distributionCount = distributionCount,
        isMasked = isMasked,
        onToggleMask = onToggleMask,
        onDisburseClick = onDisburseClick,
        onHistoryClick = onHistoryClick
    )
}

@Composable
fun DashboardScreen(
    viewModel: AmanahLedgerViewModel,
    onOpenDrawer: () -> Unit = {},
    onNavigateToAddTransaction: () -> Unit = {},
    onNavigateToAddExpense: () -> Unit = onNavigateToAddTransaction,
    onNavigateToAddIncome: () -> Unit = onNavigateToAddTransaction,
    onNavigateToRezeki: () -> Unit = onNavigateToAddTransaction,
    onEditTransaction: (String) -> Unit,
    onNavigateToBudget: () -> Unit,
    onNavigateToRules: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToHaulNisab: () -> Unit,
    onNavigateToRecurring: () -> Unit,
    onNavigateToMonthlyReport: () -> Unit,
    onNavigateToVaultHistory: () -> Unit,
    onNavigateToSedekahSubuh: () -> Unit,
    onNavigateToGuide: () -> Unit,
    onNavigateToSecurity: () -> Unit,
    onNavigateToCentralSettings: () -> Unit,
    onNavigateToMultiWallet: () -> Unit = {},
    onNavigateToIbadahGoals: () -> Unit = {},
    onNavigateToZakatHub: () -> Unit = {},
    onNavigateToBackupRestore: () -> Unit = {},
    onNavigateToQardh: () -> Unit = {},
    onNavigateToAmilDirectory: () -> Unit = {},
    onNavigateToFaraidh: () -> Unit = {},
    onNavigateToExportReport: () -> Unit = {},
    onNavigateToIslamicGrounding: () -> Unit = {},
    onNavigateToDualCalendar: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val isDataBackedUp = (syncState.lastSyncedTimeMillis > 0L) || (state.lastBackupTimeMillis > 0L)
    val latestAlert by viewModel.appStateNotifier.latestAlert.collectAsStateWithLifecycle()
    val hijriNow = remember(state.selectedHijriOffset) {
        HijriCalendarEngine.fromGregorian(manualOffsetDays = state.selectedHijriOffset)
    }
    val isFriday = remember { HijriCalendarEngine.isFriday() }
    var showDisburseDialog by remember { mutableStateOf(false) }
    var showVaultContributorsSheet by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var selectedEntryForDetail by remember { mutableStateOf<JournalEntry?>(null) }
    var entryToDelete by remember { mutableStateOf<JournalEntry?>(null) }
    var selectedRezekiForInfaq by remember { mutableStateOf<RezekiNonTunaiRecord?>(null) }
    var editingRezekiRecord by remember { mutableStateOf<RezekiNonTunaiRecord?>(null) }
    var rezekiToDelete by remember { mutableStateOf<RezekiNonTunaiRecord?>(null) }
    var dismissBackupNudge by remember { mutableStateOf(false) }
    var transactionDisplayLimit by remember { mutableIntStateOf(30) }
    var journalSearchQuery by remember { mutableStateOf("") }
    var journalTypeFilter by remember { mutableStateOf(JournalTypeFilter.SEMUA) }
    var journalDateFilter by remember { mutableStateOf(JournalDateFilter.SEMUA) }
    var dashboardTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val filteredDashboardEntries by remember(
        state.journalEntries,
        journalSearchQuery,
        journalTypeFilter,
        journalDateFilter
    ) {
        derivedStateOf {
            state.journalEntries.filter { entry ->
                matchesJournalFilters(
                    entry = entry,
                    query = journalSearchQuery,
                    typeFilter = journalTypeFilter,
                    dateFilter = journalDateFilter
                )
            }
        }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        viewModel.dashboardScrollToTopEvent.collect {
            listState.animateScrollToItem(0)
        }
    }

    if (state.themeMode.isTactical) {
        Box(modifier = Modifier.fillMaxSize()) {
            TacticalCyberDashboardView(
                state = state,
                viewModel = viewModel,
                listState = listState,
                onOpenDrawer = onOpenDrawer,
                onOpenThemeDialog = { showThemeDialog = true },
                onNavigateToAddTransaction = onNavigateToAddTransaction,
                onNavigateToRezeki = onNavigateToRezeki,
                onNavigateToBudget = onNavigateToBudget,
                onNavigateToRules = onNavigateToRules,
                onNavigateToHaulNisab = onNavigateToHaulNisab,
                onNavigateToVaultHistory = onNavigateToVaultHistory,
                onNavigateToFaraidh = onNavigateToFaraidh,
                onNavigateToAnalytics = onNavigateToAnalytics,
                onSelectEntryForDetail = { selectedEntryForDetail = it },
                onEditEntry = { onEditTransaction(it) },
                onDeleteEntry = { entryToDelete = it },
                onEditRezeki = { editingRezekiRecord = it },
                onDeleteRezeki = { rezekiToDelete = it }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .testTag("dashboard_undo_snackbar_host")
            )
        }
    } else {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.testTag("dashboard_undo_snackbar_host")
                )
            },
            topBar = {
                DashboardAppBar(
                    hijriNow = hijriNow,
                    isFriday = isFriday,
                    appDisplayMode = state.appDisplayMode,
                    isMaskBalance = state.securityConfig.isMaskBalance,
                    onOpenDrawer = onOpenDrawer,
                    onToggleDisplayMode = { viewModel.toggleAppDisplayMode() },
                    onTogglePrivacy = { viewModel.toggleBalancePrivacy() },
                    onOpenThemeDialog = { showThemeDialog = true },
                    onOpenGlobalSearch = { showGlobalSearch = true }
                )
            }
        ) { paddingValues ->
            AmanahAdaptiveContentPane(
                maxWidth = 860.dp,
                modifier = Modifier.padding(paddingValues)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }

                if (state.themeMode.isTactical) {
                    item {
                        TacticalTelemetryRibbon(isLight = state.themeMode == AppThemeMode.TACTICAL_LIGHT)
                    }
                }

                latestAlert?.let { alert ->
                    item {
                        DashboardAlertBanner(
                            alert = alert,
                            onDismiss = { viewModel.appStateNotifier.dismissLatestAlert() }
                        )
                    }
                }

                if (state.appDisplayMode == AppDisplayMode.SIMPLE) {
                    item {
                        SimpleModeHeroBalanceCard(
                            state = state,
                            onNavigateToVaultHistory = onNavigateToVaultHistory
                        )
                    }
                    item {
                        SimpleModeQuickActionsRow(
                            onNavigateToAddExpense = onNavigateToAddExpense,
                            onNavigateToAddIncome = onNavigateToAddIncome,
                            onNavigateToSedekahSubuh = onNavigateToSedekahSubuh
                        )
                    }
                    if (state.featureVisibilityConfig.isSyariahModuleEnabled && state.featureVisibilityConfig.showSedekahSubuh) {
                        item {
                            SimpleModeIbadahGlanceCard(
                                currentStreak = state.sedekahSubuhState.currentStreak,
                                onQuickGive = { viewModel.recordSedekahSubuh(amount = 2000.0) }
                            )
                        }
                    }
                } else if (state.featureVisibilityConfig.isSyariahModuleEnabled && state.featureVisibilityConfig.showInfaqVault) {
                    item {
                        DashboardVirtualInfaqVaultCard(
                            vaultBalance = state.virtualInfaqVaultBalance,
                            distributionCount = state.infaqDistributions.size,
                            contributorCount = state.infaqSliAnalysis.vaultContributors.size,
                            isMasked = state.securityConfig.isMaskBalance,
                            onToggleMask = { viewModel.toggleBalancePrivacy() },
                            onDisburseClick = { showDisburseDialog = true },
                            onHistoryClick = onNavigateToVaultHistory,
                            onContributorsClick = { showVaultContributorsSheet = true }
                        )
                    }
                }

                item {
                    DashboardModeSegmentedSelector(
                        dashboardTab = dashboardTab,
                        overBudgetCount = state.overBudgetCount,
                        onSelectTab = { dashboardTab = it }
                    )
                }

                if (dashboardTab == 0 || state.appDisplayMode == AppDisplayMode.SIMPLE) {
                    if (state.appDisplayMode == AppDisplayMode.COMPREHENSIVE) {
                        item {
                            DualCalendarCard(
                                selectedHijriOffset = state.selectedHijriOffset,
                                onOpenFullCalendar = onNavigateToDualCalendar
                            )
                        }
                        item {
                            DashboardSedekahSubuhWidget(
                                subuhState = state.sedekahSubuhState,
                                onClick = onNavigateToSedekahSubuh,
                                onQuickGive = { amount -> viewModel.recordSedekahSubuh(amount = amount) }
                            )
                        }
                        item {
                            com.example.presentation.screens.dashboard.DashboardHaulAndFiqhStatusCard(
                                state = state,
                                onOpenZakatHub = onNavigateToZakatHub,
                                onOpenFiqhLibrary = onNavigateToIslamicGrounding
                            )
                        }
                        item {
                            DashboardRezekiNonTunaiWidget(
                                rezekiList = state.rezekiNonTunaiList,
                                onAddRezekiClick = onNavigateToRezeki,
                                onTunaikanInfaqClick = { record -> selectedRezekiForInfaq = record },
                                onEditRezekiClick = { record -> editingRezekiRecord = record },
                                onDeleteRezekiClick = { record -> rezekiToDelete = record }
                            )
                        }

                        val showRecurringShortcut = state.featureVisibilityConfig.isOperationalModuleEnabled && state.featureVisibilityConfig.showRecurringTransactions
                        val showWalletShortcut = state.featureVisibilityConfig.isOperationalModuleEnabled && state.featureVisibilityConfig.showMultiWallet
                        val showReportShortcut = state.featureVisibilityConfig.isPlanningModuleEnabled && state.featureVisibilityConfig.showMonthlyReport
                        val showZakatShortcut = state.featureVisibilityConfig.isSyariahModuleEnabled && state.featureVisibilityConfig.showZakatHub

                        if (showRecurringShortcut || showWalletShortcut || showReportShortcut || showZakatShortcut) {
                            item {
                                DashboardQuickShortcutsGrid(
                                    state = state,
                                    showRecurringShortcut = showRecurringShortcut,
                                    showWalletShortcut = showWalletShortcut,
                                    showReportShortcut = showReportShortcut,
                                    showZakatShortcut = showZakatShortcut,
                                    onNavigateToRecurring = onNavigateToRecurring,
                                    onNavigateToMultiWallet = onNavigateToMultiWallet,
                                    onNavigateToMonthlyReport = onNavigateToMonthlyReport,
                                    onNavigateToZakatHub = onNavigateToZakatHub
                                )
                            }
                        }
                    }

                    item {
                        DashboardJournalHeader(
                            isSimpleMode = state.appDisplayMode == AppDisplayMode.SIMPLE
                        )
                    }

                    if (state.journalEntries.isNotEmpty()) {
                        item {
                            DashboardJournalSearchField(
                                query = journalSearchQuery,
                                onQueryChange = { journalSearchQuery = it }
                            )
                        }
                        item {
                            DashboardJournalFilterRow(
                                selectedType = journalTypeFilter,
                                selectedDate = journalDateFilter,
                                onSelectType = { journalTypeFilter = it },
                                onSelectDate = { journalDateFilter = it }
                            )
                        }
                    }

                    if (filteredDashboardEntries.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (state.journalEntries.isEmpty()) {
                                        "Belum ada transaksi tercatat"
                                    } else {
                                        "Tidak ada transaksi yang cocok dengan pencarian atau filter aktif"
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        val totalEntries = filteredDashboardEntries.size
                        val entriesToShow = filteredDashboardEntries.take(transactionDisplayLimit)

                        items(entriesToShow, key = { it.id }) { entry ->
                            JournalEntryItemCard(
                                entry = entry,
                                onClick = { selectedEntryForDetail = entry },
                                onEditClick = { onEditTransaction(entry.id) },
                                onDeleteClick = { entryToDelete = entry }
                            )
                        }

                        if (totalEntries > 30) {
                            item {
                                DashboardJournalPaginationRow(
                                    shownCount = entriesToShow.size,
                                    totalCount = totalEntries,
                                    displayLimit = transactionDisplayLimit,
                                    onLoadMore = { transactionDisplayLimit += 30 },
                                    onShowAll = { transactionDisplayLimit = totalEntries },
                                    onCollapse = { transactionDisplayLimit = 30 }
                                )
                            }
                        }
                    }

                    if (state.appDisplayMode == AppDisplayMode.COMPREHENSIVE) {
                        item { DashboardGuideBanner(onClick = onNavigateToGuide) }
                        item { DashboardIslamicGroundingBanner(onClick = onNavigateToIslamicGrounding) }
                    } else {
                        item {
                            SimpleModeProFeaturesBanner(
                                onSwitchToComprehensive = {
                                    viewModel.setAppDisplayMode(AppDisplayMode.COMPREHENSIVE)
                                }
                            )
                        }
                    }

                    if (!isDataBackedUp && !state.isBackupNudgeDismissed && !dismissBackupNudge) {
                        item {
                            DashboardBackupNudgeBanner(
                                onBackupNow = onNavigateToBackupRestore,
                                onDismissPermanently = {
                                    dismissBackupNudge = true
                                    viewModel.dismissBackupNudgePermanently()
                                }
                            )
                        }
                    }
                } else {
                    if (state.overBudgetCount > 0) {
                        item {
                            DashboardOverBudgetAlertBanner(
                                overBudgetCount = state.overBudgetCount,
                                onClick = onNavigateToBudget
                            )
                        }
                    }
                    item {
                        DashboardAnalyticsOverviewRow(
                            state = state,
                            onNavigateToAnalytics = onNavigateToAnalytics,
                            onNavigateToHaulNisab = onNavigateToHaulNisab
                        )
                    }
                    item {
                        DashboardBudgetAllocationCard(
                            state = state,
                            onClick = onNavigateToBudget
                        )
                    }
                    item {
                        BudgetCategoryAllocationChart(
                            budgetCategories = state.budgets,
                            journalEntries = state.journalEntries,
                            currencySymbol = state.primaryCurrencySymbol,
                            onNavigateToBudget = onNavigateToBudget
                        )
                    }
                    item {
                        DashboardCategoryBudgetsSection(
                            state = state,
                            onManageClick = onNavigateToBudget
                        )
                    }
                    item {
                        IncomeBreakdownCard(
                            incomeKasab = state.totalIncomeKasab,
                            incomeNonKasab = state.totalIncomeNonKasab
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }

    selectedEntryForDetail?.let { entry ->
        TransactionDetailDialog(
            entry = entry,
            onDismiss = { selectedEntryForDetail = null },
            onEdit = {
                selectedEntryForDetail = null
                onEditTransaction(entry.id)
            },
            onDelete = {
                selectedEntryForDetail = null
                entryToDelete = entry
            }
        )
    }

    entryToDelete?.let { target ->
        DashboardDeleteEntryDialog(
            target = target,
            onDismiss = { entryToDelete = null },
            onConfirmDelete = {
                val id = target.id
                val desc = target.description
                entryToDelete = null
                val snapshot = viewModel.deleteJournalEntryWithUndoSnapshot(id)
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = "Transaksi '$desc' dihapus",
                        actionLabel = "Urungkan",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed && snapshot != null) {
                        viewModel.restoreDeletedJournalSnapshot(snapshot)
                    }
                }
            }
        )
    }

    if (showDisburseDialog) {
        DisburseInfaqDialog(
            vaultBalance = state.virtualInfaqVaultBalance,
            wallets = state.wallets,
            getWalletBalance = { state.getWalletBalance(it) },
            journalEntries = state.journalEntries,
            infaqDistributions = state.infaqDistributions,
            hijriOffsetDays = state.selectedHijriOffset,
            isTactical = state.themeMode.isTactical,
            onDismiss = { showDisburseDialog = false },
            onConfirmWithDetails = { amount, recipient, asnaf, sourceAcc, program, notes, distDate, hijriDate ->
                viewModel.disburseInfaqWithDetails(
                    amount = amount,
                    fromAccountId = sourceAcc,
                    recipientName = recipient,
                    asnafCategory = asnaf,
                    programName = program,
                    notes = notes,
                    date = distDate,
                    explicitHijriDate = hijriDate
                )
                showDisburseDialog = false
            }
        )
    }

    if (showVaultContributorsSheet) {
        VaultContributorsBottomSheet(
            contributors = state.infaqSliAnalysis.vaultContributors,
            vaultBalance = state.virtualInfaqVaultBalance,
            totalAllocatedToVault = state.infaqSliAnalysis.totalAllocatedToVault,
            isMasked = state.securityConfig.isMaskBalance,
            onToggleMask = { viewModel.toggleBalancePrivacy() },
            onDismiss = { showVaultContributorsSheet = false }
        )
    }

    if (showThemeDialog) {
        ThemeSwitcherDialog(
            themeMode = state.themeMode,
            isDarkMode = state.isDarkMode,
            isHighContrast = state.isHighContrast,
            onDismiss = { showThemeDialog = false },
            onSelectTheme = { mode -> viewModel.setThemeMode(mode) },
            onToggleHighContrast = { viewModel.toggleHighContrast() }
        )
    }

    selectedRezekiForInfaq?.let { record ->
        TunaikanInfaqSyukurDialog(
            record = record,
            wallets = state.wallets,
            getWalletBalance = { state.getWalletBalance(it) },
            onDismiss = { selectedRezekiForInfaq = null },
            onConfirm = { walletId, amount, note, isAllocateToVault ->
                viewModel.tunaikanInfaqSyukur(
                    rezekiId = record.id,
                    walletId = walletId,
                    infaqAmount = amount,
                    note = note,
                    isAllocateToVault = isAllocateToVault
                )
                selectedRezekiForInfaq = null
            }
        )
    }

    editingRezekiRecord?.let { record ->
        EditRezekiDialog(
            record = record,
            onDismiss = { editingRezekiRecord = null },
            onSave = { updatedTitle, updatedGiver, updatedCategory, updatedEstimatedValue, updatedNotes ->
                viewModel.updateRezekiNonTunai(
                    id = record.id,
                    title = updatedTitle,
                    giverName = updatedGiver,
                    category = updatedCategory,
                    estimatedValue = updatedEstimatedValue,
                    notes = updatedNotes
                )
                editingRezekiRecord = null
            },
            onDelete = {
                editingRezekiRecord = null
                rezekiToDelete = record
            }
        )
    }

    rezekiToDelete?.let { record ->
        DashboardDeleteRezekiDialog(
            record = record,
            onDismiss = { rezekiToDelete = null },
            onConfirmDelete = {
                val id = record.id
                rezekiToDelete = null
                viewModel.deleteRezekiNonTunai(id)
            }
        )
    }

    if (showGlobalSearch) {
        GlobalSearchDialog(
            journalEntries = state.journalEntries,
            goals = state.ibadahGoals,
            qardhRecords = state.qardhRecords,
            onDismiss = { showGlobalSearch = false },
            onSelectTransaction = { entry -> selectedEntryForDetail = entry },
            onOpenGoals = onNavigateToIbadahGoals,
            onOpenQardh = onNavigateToQardh,
            onOpenDalilLibrary = onNavigateToIslamicGrounding
        )
    }
}
