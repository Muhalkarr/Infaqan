package com.example.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.core.state.AmanahLedgerViewModel
import com.example.presentation.screens.AddTransactionScreen
import com.example.presentation.screens.AmilDirectoryScreen
import com.example.presentation.screens.AnalyticsScreen
import com.example.presentation.screens.AppLockScreen
import com.example.presentation.screens.BackupRestoreScreen
import com.example.presentation.screens.BudgetAllocationScreen
import com.example.presentation.screens.CentralSettingsScreen
import com.example.presentation.screens.DashboardScreen
import com.example.presentation.screens.DebugTerminalScreen
import com.example.presentation.screens.DualCalendarScreen
import com.example.presentation.screens.ExportReportScreen
import com.example.presentation.screens.FaraidhScreen
import com.example.presentation.screens.HaulNisabScreen
import com.example.presentation.screens.IbadahGoalsScreen
import com.example.presentation.screens.IbadahObligationsScreen
import com.example.presentation.screens.InfaqRulesScreen
import com.example.presentation.screens.InteractiveGuideScreen
import com.example.presentation.screens.IslamicKnowledgeGroundingScreen
import com.example.presentation.screens.MonthlyReportScreen
import com.example.presentation.screens.MultiWalletScreen
import com.example.presentation.screens.NotificationSettingsScreen
import com.example.presentation.screens.QardhScreen
import com.example.presentation.screens.ReceiptArchiveScreen
import com.example.presentation.screens.RecurringTransactionsScreen
import com.example.presentation.screens.SecuritySettingsScreen
import com.example.presentation.screens.SedekahSubuhScreen
import com.example.presentation.screens.SettingsScreen
import com.example.presentation.screens.BusinessZakatCalculatorScreen
import com.example.presentation.screens.GoldNisabTrackerScreen
import com.example.presentation.screens.ShariahComplianceAuditScreen
import com.example.presentation.screens.ShariahRulesCustomizationScreen
import com.example.presentation.screens.VaultDistributionHistoryScreen
import com.example.presentation.screens.VersionHistoryScreen
import com.example.presentation.screens.ZakatHubScreen
import com.example.presentation.screens.ZakatMaalAccountScreen
import com.example.presentation.screens.ZakatReportScreen

object AmanahRoutes {
    const val DASHBOARD = "dashboard"
    const val LEDGER = "ledger"
    const val INFAQ_VAULT = "infaq_vault"
    const val VAULT_HISTORY = "vault_history"
    const val ADD_TRANSACTION = "add_transaction"
    const val MULTI_WALLET = "multi_wallet"
    const val IBADAH_GOALS = "ibadah_goals"
    const val ZAKAT_HUB = "zakat_hub"
    const val ZAKAT_REPORT = "zakat_report"
    const val BACKUP_RESTORE = "backup_restore"
    const val QARDH = "qardh"
    const val AMIL_DIRECTORY = "amil_directory"
    const val FARAIDH = "faraidh"
    const val EXPORT_REPORT = "export_report"
    const val MONTHLY_REPORT = "monthly_report"
    const val ANALYTICS = "analytics"
    const val CENTRAL_SETTINGS = "central_settings"
    const val HAUL_NISAB = "haul_nisab"
    const val INFAQ_RULES = "infaq_rules"
    const val SEDEKAH_SUBUH = "sedekah_subuh"
    const val SECURITY_SETTINGS = "security_settings"
    const val NOTIFICATION_SETTINGS = "notification_settings"
    const val VERSION_HISTORY = "version_history"
    const val RECURRING_TRANSACTIONS = "recurring_transactions"
    const val BUDGET_ALLOCATION = "budget_allocation"
    const val APP_LOCK = "app_lock"
    const val INTERACTIVE_GUIDE = "interactive_guide"
    const val ISLAMIC_GROUNDING = "islamic_grounding"
    const val SHARIAH_RULES_CUSTOMIZATION = "shariah_rules_customization"
    const val RECEIPT_ARCHIVE = "receipt_archive"
    const val DEBUG_TERMINAL = "debug_terminal"
    const val GOLD_NISAB_TRACKER = "gold_nisab_tracker"
    const val BUSINESS_ZAKAT = "business_zakat"
    const val SHARIAH_AUDIT = "shariah_audit"
    const val DUAL_CALENDAR = "dual_calendar"
    const val ZAKAT_MAAL_ACCOUNT = "zakat_maal_account"
    const val IBADAH_OBLIGATIONS = "ibadah_obligations"
}

val MAIN_TAB_ROUTES: List<String> = listOf(
    AmanahRoutes.DASHBOARD,
    AmanahRoutes.LEDGER,
    AmanahRoutes.MULTI_WALLET,
    AmanahRoutes.CENTRAL_SETTINGS
)

/**
 * Menentukan arah geser horizontal saat berpindah antar tab navigasi utama.
 * Mengembalikan +1 (ke kanan/maju), -1 (ke kiri/mundur), atau 0 (bukan transisi antar tab).
 */
fun tabTransitionDirection(initialRoute: String?, targetRoute: String?): Int {
    if (initialRoute == null || targetRoute == null || initialRoute == targetRoute) return 0
    val initialIndex = MAIN_TAB_ROUTES.indexOf(initialRoute)
    val targetIndex = MAIN_TAB_ROUTES.indexOf(targetRoute)
    if (initialIndex == -1 || targetIndex == -1) return 0
    return if (targetIndex > initialIndex) 1 else -1
}

private val SmoothTabEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun AmanahNavHost(
    navController: NavHostController,
    viewModel: AmanahLedgerViewModel,
    onOpenDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val handleSmartBack: () -> Unit = {
        if (viewModel.isGuideModeActive) {
            val popped = navController.popBackStack(AmanahRoutes.INTERACTIVE_GUIDE, inclusive = false)
            if (!popped) {
                navController.navigate(AmanahRoutes.INTERACTIVE_GUIDE) {
                    popUpTo(AmanahRoutes.DASHBOARD) { inclusive = false }
                    launchSingleTop = true
                }
            }
        } else {
            val popped = navController.popBackStack()
            if (!popped) {
                navController.navigate(AmanahRoutes.DASHBOARD) {
                    popUpTo(AmanahRoutes.DASHBOARD) { inclusive = false }
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AmanahRoutes.DASHBOARD,
        modifier = modifier.fillMaxSize(),
        enterTransition = {
            val tabDir = tabTransitionDirection(initialState.destination.route, targetState.destination.route)
            if (tabDir != 0) {
                slideInHorizontally(
                    animationSpec = tween(320, easing = SmoothTabEasing),
                    initialOffsetX = { fullWidth -> (fullWidth * 0.18f).toInt() * tabDir }
                ) + fadeIn(
                    animationSpec = tween(280, easing = SmoothTabEasing)
                ) + scaleIn(
                    initialScale = 0.97f,
                    animationSpec = tween(320, easing = SmoothTabEasing)
                )
            } else {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(300, easing = SmoothTabEasing)
                ) + fadeIn(animationSpec = tween(260, easing = SmoothTabEasing))
            }
        },
        exitTransition = {
            val tabDir = tabTransitionDirection(initialState.destination.route, targetState.destination.route)
            if (tabDir != 0) {
                slideOutHorizontally(
                    animationSpec = tween(280, easing = SmoothTabEasing),
                    targetOffsetX = { fullWidth -> -(fullWidth * 0.12f).toInt() * tabDir }
                ) + fadeOut(
                    animationSpec = tween(200, easing = SmoothTabEasing)
                ) + scaleOut(
                    targetScale = 0.985f,
                    animationSpec = tween(280, easing = SmoothTabEasing)
                )
            } else {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(280, easing = SmoothTabEasing)
                ) + fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
            }
        },
        popEnterTransition = {
            val tabDir = tabTransitionDirection(initialState.destination.route, targetState.destination.route)
            if (tabDir != 0) {
                slideInHorizontally(
                    animationSpec = tween(320, easing = SmoothTabEasing),
                    initialOffsetX = { fullWidth -> (fullWidth * 0.18f).toInt() * tabDir }
                ) + fadeIn(
                    animationSpec = tween(280, easing = SmoothTabEasing)
                ) + scaleIn(
                    initialScale = 0.97f,
                    animationSpec = tween(320, easing = SmoothTabEasing)
                )
            } else {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(300, easing = SmoothTabEasing)
                ) + fadeIn(animationSpec = tween(260, easing = SmoothTabEasing))
            }
        },
        popExitTransition = {
            val tabDir = tabTransitionDirection(initialState.destination.route, targetState.destination.route)
            if (tabDir != 0) {
                slideOutHorizontally(
                    animationSpec = tween(280, easing = SmoothTabEasing),
                    targetOffsetX = { fullWidth -> -(fullWidth * 0.12f).toInt() * tabDir }
                ) + fadeOut(
                    animationSpec = tween(200, easing = SmoothTabEasing)
                ) + scaleOut(
                    targetScale = 0.985f,
                    animationSpec = tween(280, easing = SmoothTabEasing)
                )
            } else {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(280, easing = SmoothTabEasing)
                ) + fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
            }
        }
    ) {
        // 1. Dashboard (Main Hub)
        composable(AmanahRoutes.DASHBOARD) {
            DashboardScreen(
                viewModel = viewModel,
                onOpenDrawer = onOpenDrawer,
                onNavigateToAddTransaction = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.ADD_TRANSACTION)
                },
                onNavigateToAddExpense = {
                    viewModel.deactivateGuideMode()
                    viewModel.clearTransactionDraft()
                    navController.navigate("${AmanahRoutes.ADD_TRANSACTION}?type=EXPENSE")
                },
                onNavigateToAddIncome = {
                    viewModel.deactivateGuideMode()
                    viewModel.clearTransactionDraft()
                    navController.navigate("${AmanahRoutes.ADD_TRANSACTION}?type=INFLOW")
                },
                onNavigateToRezeki = {
                    viewModel.deactivateGuideMode()
                    viewModel.clearTransactionDraft()
                    navController.navigate("${AmanahRoutes.ADD_TRANSACTION}?type=REZEKI")
                },
                onEditTransaction = { entryId ->
                    viewModel.deactivateGuideMode()
                    navController.navigate("${AmanahRoutes.ADD_TRANSACTION}?editEntryId=$entryId")
                },
                onNavigateToBudget = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.BUDGET_ALLOCATION)
                },
                onNavigateToRules = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.INFAQ_RULES)
                },
                onNavigateToAnalytics = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.ANALYTICS)
                },
                onNavigateToHaulNisab = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.HAUL_NISAB)
                },
                onNavigateToRecurring = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.RECURRING_TRANSACTIONS)
                },
                onNavigateToMonthlyReport = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.MONTHLY_REPORT)
                },
                onNavigateToVaultHistory = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.VAULT_HISTORY)
                },
                onNavigateToSedekahSubuh = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.SEDEKAH_SUBUH)
                },
                onNavigateToGuide = {
                    navController.navigate(AmanahRoutes.INTERACTIVE_GUIDE)
                },
                onNavigateToSecurity = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.SECURITY_SETTINGS)
                },
                onNavigateToCentralSettings = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.CENTRAL_SETTINGS)
                },
                onNavigateToMultiWallet = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.MULTI_WALLET)
                },
                onNavigateToIbadahGoals = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.IBADAH_GOALS)
                },
                onNavigateToZakatHub = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.ZAKAT_HUB)
                },
                onNavigateToBackupRestore = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.BACKUP_RESTORE)
                },
                onNavigateToQardh = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.QARDH)
                },
                onNavigateToAmilDirectory = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.AMIL_DIRECTORY)
                },
                onNavigateToFaraidh = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.FARAIDH)
                },
                onNavigateToExportReport = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.EXPORT_REPORT)
                },
                onNavigateToIslamicGrounding = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.ISLAMIC_GROUNDING)
                },
                onNavigateToDualCalendar = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.DUAL_CALENDAR)
                }
            )
        }

        // 2. Ledger / Jurnal Mutasi
        composable(AmanahRoutes.LEDGER) {
            MonthlyReportScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onNavigateToReceiptArchive = { navController.navigate(AmanahRoutes.RECEIPT_ARCHIVE) }
            )
        }

        // 3. Infaq Vault & Zakat Hub
        composable(AmanahRoutes.INFAQ_VAULT) {
            ZakatHubScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onNavigateToZakatReport = { navController.navigate(AmanahRoutes.ZAKAT_REPORT) },
                onNavigateToZakatMaalAccount = { navController.navigate(AmanahRoutes.ZAKAT_MAAL_ACCOUNT) },
                onNavigateToNotificationSettings = { navController.navigate(AmanahRoutes.NOTIFICATION_SETTINGS) }
            )
        }

        // 4. Add / Edit Transaction
        composable(
            route = "${AmanahRoutes.ADD_TRANSACTION}?editEntryId={editEntryId}&type={type}",
            arguments = listOf(
                navArgument("editEntryId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("type") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val editEntryId = backStackEntry.arguments?.getString("editEntryId")
            val defaultType = backStackEntry.arguments?.getString("type")
            AddTransactionScreen(
                viewModel = viewModel,
                editEntryId = editEntryId,
                defaultType = defaultType,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onNavigateToFatwa = {
                    navController.navigate(AmanahRoutes.ISLAMIC_GROUNDING)
                }
            )
        }

        // 5. Multi Wallet & Kantong Kas
        composable(AmanahRoutes.MULTI_WALLET) {
            MultiWalletScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 6. Ibadah Goals
        composable(AmanahRoutes.IBADAH_GOALS) {
            IbadahGoalsScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 7. Zakat Hub
        composable(AmanahRoutes.ZAKAT_HUB) {
            ZakatHubScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onNavigateToZakatReport = { navController.navigate(AmanahRoutes.ZAKAT_REPORT) },
                onNavigateToZakatMaalAccount = { navController.navigate(AmanahRoutes.ZAKAT_MAAL_ACCOUNT) },
                onNavigateToNotificationSettings = { navController.navigate(AmanahRoutes.NOTIFICATION_SETTINGS) }
            )
        }

        // 7B. Laporan Zakat Komprehensif (Maal & Fitrah)
        composable(AmanahRoutes.ZAKAT_REPORT) {
            ZakatReportScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 8. Backup & Restore (Room + Cloud Sync)
        composable(AmanahRoutes.BACKUP_RESTORE) {
            BackupRestoreScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 9. Qardh (Hutang Piutang)
        composable(AmanahRoutes.QARDH) {
            QardhScreen(
                viewModel = viewModel,
                onBackClick = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onNavigateToIslamicGrounding = { navController.navigate(AmanahRoutes.ISLAMIC_GROUNDING) }
            )
        }

        // 10. Amil Directory
        composable(AmanahRoutes.AMIL_DIRECTORY) {
            AmilDirectoryScreen(
                viewModel = viewModel,
                onBackClick = handleSmartBack,
                onNavigateToDisburse = { _ -> navController.navigate(AmanahRoutes.ZAKAT_HUB) },
                onOpenDrawer = onOpenDrawer
            )
        }

        // 11. Faraidh Calculator
        composable(AmanahRoutes.FARAIDH) {
            FaraidhScreen(
                viewModel = viewModel,
                onBackClick = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 12. Export Report (PDF/CSV)
        composable(AmanahRoutes.EXPORT_REPORT) {
            ExportReportScreen(
                viewModel = viewModel,
                onBackClick = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onNavigateToZakatReport = { navController.navigate(AmanahRoutes.ZAKAT_REPORT) }
            )
        }

        // 13. Haul & Nisab
        composable(AmanahRoutes.HAUL_NISAB) {
            HaulNisabScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onNavigateToZakatReport = { navController.navigate(AmanahRoutes.ZAKAT_REPORT) },
                onNavigateToZakatMaalAccount = { navController.navigate(AmanahRoutes.ZAKAT_MAAL_ACCOUNT) },
                onNavigateToNotificationSettings = { navController.navigate(AmanahRoutes.NOTIFICATION_SETTINGS) },
                onNavigateToIslamicGrounding = { navController.navigate(AmanahRoutes.ISLAMIC_GROUNDING) }
            )
        }

        // 14. Infaq Rules
        composable(AmanahRoutes.INFAQ_RULES) {
            InfaqRulesScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 15. Sedekah Subuh
        composable(AmanahRoutes.SEDEKAH_SUBUH) {
            SedekahSubuhScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 16. Recurring Transactions
        composable(AmanahRoutes.RECURRING_TRANSACTIONS) {
            RecurringTransactionsScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 17. Budget Allocation
        composable(AmanahRoutes.BUDGET_ALLOCATION) {
            BudgetAllocationScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 18. Security Settings
        composable(AmanahRoutes.SECURITY_SETTINGS) {
            SecuritySettingsScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 18B. Push Notification Customization Center
        composable(AmanahRoutes.NOTIFICATION_SETTINGS) {
            NotificationSettingsScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 18C. Riwayat Versi & Strategi SemVer
        composable(AmanahRoutes.VERSION_HISTORY) {
            VersionHistoryScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 19. Monthly Report
        composable(AmanahRoutes.MONTHLY_REPORT) {
            MonthlyReportScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onNavigateToReceiptArchive = { navController.navigate(AmanahRoutes.RECEIPT_ARCHIVE) }
            )
        }

        // 19a. Analytics Screen
        composable(AmanahRoutes.ANALYTICS) {
            AnalyticsScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onNavigateToVaultHistory = { navController.navigate(AmanahRoutes.VAULT_HISTORY) },
                onNavigateToInfaqRules = { navController.navigate(AmanahRoutes.INFAQ_RULES) }
            )
        }

        // 19b. Vault Distribution History
        composable(AmanahRoutes.VAULT_HISTORY) {
            VaultDistributionHistoryScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 20. Interactive Guide
        composable(AmanahRoutes.INTERACTIVE_GUIDE) {
            InteractiveGuideScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    viewModel.deactivateGuideMode()
                    navController.navigate(AmanahRoutes.DASHBOARD) {
                        popUpTo(AmanahRoutes.DASHBOARD) { inclusive = false }
                        launchSingleTop = true
                    }
                    onOpenDrawer()
                },
                onNavigateToAddTransaction = { navController.navigate(AmanahRoutes.ADD_TRANSACTION) },
                onNavigateToBudget = { navController.navigate(AmanahRoutes.BUDGET_ALLOCATION) },
                onNavigateToRules = { navController.navigate(AmanahRoutes.INFAQ_RULES) },
                onNavigateToHaulNisab = { navController.navigate(AmanahRoutes.HAUL_NISAB) },
                onNavigateToSedekahSubuh = { navController.navigate(AmanahRoutes.SEDEKAH_SUBUH) },
                onNavigateToVaultHistory = { navController.navigate(AmanahRoutes.VAULT_HISTORY) },
                onNavigateToAmilDirectory = { navController.navigate(AmanahRoutes.AMIL_DIRECTORY) },
                onNavigateToSettings = { navController.navigate(AmanahRoutes.CENTRAL_SETTINGS) },
                onNavigateToFaraidh = { navController.navigate(AmanahRoutes.FARAIDH) },
                onNavigateToQardh = { navController.navigate(AmanahRoutes.QARDH) },
                onNavigateToZakatHub = { navController.navigate(AmanahRoutes.ZAKAT_HUB) },
                onNavigateToMultiWallet = { navController.navigate(AmanahRoutes.MULTI_WALLET) },
                onNavigateToRecurring = { navController.navigate(AmanahRoutes.RECURRING_TRANSACTIONS) },
                onNavigateToIbadahGoals = { navController.navigate(AmanahRoutes.IBADAH_GOALS) },
                onNavigateToIslamicGrounding = { navController.navigate(AmanahRoutes.ISLAMIC_GROUNDING) },
                onNavigateToExportReport = { navController.navigate(AmanahRoutes.EXPORT_REPORT) },
                onNavigateToDualCalendar = { navController.navigate(AmanahRoutes.DUAL_CALENDAR) },
                onNavigateToAnalytics = { navController.navigate(AmanahRoutes.ANALYTICS) },
                onNavigateToZakatReport = { navController.navigate(AmanahRoutes.ZAKAT_REPORT) },
                onNavigateToBusinessZakat = { navController.navigate(AmanahRoutes.BUSINESS_ZAKAT) },
                onNavigateToGoldTracker = { navController.navigate(AmanahRoutes.GOLD_NISAB_TRACKER) },
                onNavigateToShariahAudit = { navController.navigate(AmanahRoutes.SHARIAH_AUDIT) },
                onNavigateToShariahRules = { navController.navigate(AmanahRoutes.SHARIAH_RULES_CUSTOMIZATION) },
                onNavigateToReceiptArchive = { navController.navigate(AmanahRoutes.RECEIPT_ARCHIVE) },
                onNavigateToBackupRestore = { navController.navigate(AmanahRoutes.BACKUP_RESTORE) },
                onNavigateToNotificationSettings = { navController.navigate(AmanahRoutes.NOTIFICATION_SETTINGS) },
                onNavigateToVersionHistory = { navController.navigate(AmanahRoutes.VERSION_HISTORY) },
                onNavigateToSecuritySettings = { navController.navigate(AmanahRoutes.SECURITY_SETTINGS) },
                onNavigateToIbadahObligations = { navController.navigate(AmanahRoutes.IBADAH_OBLIGATIONS) },
                onOpenDrawer = onOpenDrawer
            )
        }

        // 21. Central Settings
        composable(AmanahRoutes.CENTRAL_SETTINGS) {
            CentralSettingsScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onNavigateToSecuritySettings = { navController.navigate(AmanahRoutes.SECURITY_SETTINGS) },
                onNavigateToInteractiveGuide = { navController.navigate(AmanahRoutes.INTERACTIVE_GUIDE) },
                onNavigateToMultiWallet = { navController.navigate(AmanahRoutes.MULTI_WALLET) },
                onNavigateToIbadahGoals = { navController.navigate(AmanahRoutes.IBADAH_GOALS) },
                onNavigateToZakatHub = { navController.navigate(AmanahRoutes.ZAKAT_HUB) },
                onNavigateToBackupRestore = { navController.navigate(AmanahRoutes.BACKUP_RESTORE) },
                onNavigateToQardh = { navController.navigate(AmanahRoutes.QARDH) },
                onNavigateToAmilDirectory = { navController.navigate(AmanahRoutes.AMIL_DIRECTORY) },
                onNavigateToFaraidh = { navController.navigate(AmanahRoutes.FARAIDH) },
                onNavigateToExportReport = { navController.navigate(AmanahRoutes.EXPORT_REPORT) },
                onNavigateToDebugTerminal = { navController.navigate(AmanahRoutes.DEBUG_TERMINAL) },
                onNavigateToShariahRules = { navController.navigate(AmanahRoutes.SHARIAH_RULES_CUSTOMIZATION) },
                onNavigateToNotificationSettings = { navController.navigate(AmanahRoutes.NOTIFICATION_SETTINGS) },
                onNavigateToVersionHistory = { navController.navigate(AmanahRoutes.VERSION_HISTORY) },
                onNavigateToZakatMaalAccount = { navController.navigate(AmanahRoutes.ZAKAT_MAAL_ACCOUNT) },
                onOpenDrawer = onOpenDrawer
            )
        }

        // 22. Islamic Knowledge Grounding
        composable(AmanahRoutes.ISLAMIC_GROUNDING) {
            IslamicKnowledgeGroundingScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 23. App Lock Screen
        composable(AmanahRoutes.APP_LOCK) {
            AppLockScreen(
                viewModel = viewModel
            )
        }

        // 24. Debug Terminal & System Diagnostics
        composable(AmanahRoutes.DEBUG_TERMINAL) {
            DebugTerminalScreen(
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer
            )
        }

        // 25. Pusat Kustomisasi Logika & Parameter Syariah (Rules Engine Studio)
        composable(AmanahRoutes.SHARIAH_RULES_CUSTOMIZATION) {
            ShariahRulesCustomizationScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack
            )
        }

        // 26. Arsip Bukti Struk Transaksi
        composable(AmanahRoutes.RECEIPT_ARCHIVE) {
            ReceiptArchiveScreen(
                viewModel = viewModel,
                onBackClick = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onEditTransaction = { entryId ->
                    navController.navigate("${AmanahRoutes.ADD_TRANSACTION}?editEntryId=$entryId")
                }
            )
        }

        // 27. Pelacak Emas & Nisab BAZNAS
        composable(AmanahRoutes.GOLD_NISAB_TRACKER) {
            GoldNisabTrackerScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onNavigateToZakatCalculator = { navController.navigate(AmanahRoutes.ISLAMIC_GROUNDING) },
                onOpenDrawer = onOpenDrawer
            )
        }

        // 28. Kalkulator Zakat Bisnis & Saham Syariah
        composable(AmanahRoutes.BUSINESS_ZAKAT) {
            BusinessZakatCalculatorScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onNavigateToInfaqVault = { navController.navigate(AmanahRoutes.INFAQ_VAULT) },
                onOpenDrawer = onOpenDrawer
            )
        }

        // 29. Audit Kepatuhan Syariah Mutasi Kas
        composable(AmanahRoutes.SHARIAH_AUDIT) {
            ShariahComplianceAuditScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onNavigateToSedekahSubuh = { navController.navigate(AmanahRoutes.SEDEKAH_SUBUH) },
                onNavigateToInfaqVault = { navController.navigate(AmanahRoutes.INFAQ_VAULT) },
                onOpenDrawer = onOpenDrawer
            )
        }

        // 30. Kalender Ganda Hijriyah & Masehi
        composable(AmanahRoutes.DUAL_CALENDAR) {
            DualCalendarScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onNavigateToAddTransactionWithDate = { _ ->
                    navController.navigate(AmanahRoutes.ADD_TRANSACTION)
                }
            )
        }

        // 31. Modul Nisab Otomatis & Rekening Khusus Zakat Wajib / Maal
        composable(AmanahRoutes.ZAKAT_MAAL_ACCOUNT) {
            ZakatMaalAccountScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onNavigateToHaulNisab = { navController.navigate(AmanahRoutes.HAUL_NISAB) },
                onNavigateToZakatReport = { navController.navigate(AmanahRoutes.ZAKAT_REPORT) },
                onNavigateToNotificationSettings = { navController.navigate(AmanahRoutes.NOTIFICATION_SETTINGS) },
                onNavigateToIslamicGrounding = { navController.navigate(AmanahRoutes.ISLAMIC_GROUNDING) }
            )
        }

        // 32. Pusat Kewajiban Ibadah (Fidyah, Kafarat, Wakaf & Qurban)
        composable(AmanahRoutes.IBADAH_OBLIGATIONS) {
            IbadahObligationsScreen(
                viewModel = viewModel,
                onNavigateBack = handleSmartBack,
                onOpenDrawer = onOpenDrawer,
                onNavigateToVaultHistory = { navController.navigate(AmanahRoutes.VAULT_HISTORY) }
            )
        }
    }
}
