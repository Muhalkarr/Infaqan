package com.example.core.state

import android.content.Context
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.example.core.auth.AuthStatus
import com.example.core.backup.BackupDiffAnalyzer
import com.example.core.backup.BackupEngine
import com.example.core.backup.BackupPreferencesSnapshot
import com.example.core.backup.LocalLedgerSnapshotForDiff
import com.example.core.backup.RestoreResult
import com.example.core.budget.FinancialGoalMode
import com.example.core.accounting.FiscalCycleType
import com.example.core.database.AmanahDummyDataGenerator
import com.example.core.database.EntityMappers
import com.example.core.database.SettingsEntity
import com.example.core.datastore.AppDisplayMode
import com.example.core.debug.AppDebugLogger
import com.example.core.feature.AppFeatureVisibilityConfig
import com.example.core.infaq.SedekahSubuhStreakEngine
import com.example.core.notification.AmanahNotificationConfig
import com.example.core.report.DocumentExporter
import com.example.core.report.PdfEditorialConfig
import com.example.core.util.AmanahFormatters
import com.example.core.zakat.ZakatCommoditiesState
import com.example.core.zakat.ZakatReserveAutoConfig
import com.example.core.worker.AmanahReminderWorker
import com.example.core.worker.InfaqVaultReminderWorker
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.UiScaleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.util.Date
import java.util.Locale

internal fun AmanahLedgerViewModel.setAutoCloudBackupEnabledImpl(enabled: Boolean) {
    _uiState.update { it.copy(autoCloudBackupEnabled = enabled) }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveAutoCloudBackupEnabled(enabled)
        if (enabled) {
            scheduleAutoCloudBackupIfEnabled()
        } else {
            autoCloudBackupJob?.cancel()
            autoCloudBackupJob = null
        }
    }
}

internal fun AmanahLedgerViewModel.scheduleAutoCloudBackupIfEnabled() {
    if (!hasFinishedStartupLoad) return
    val se = syncEngine ?: return
    val state = _uiState.value
    if (!state.autoCloudBackupEnabled) return
    val currentAuth = _authState.value
    val userId = currentAuth.user.uid
    if (currentAuth.status != AuthStatus.AUTHENTICATED || userId.isBlank() || userId.startsWith("guest_")) {
        return
    }
    autoCloudBackupJob?.cancel()
    autoCloudBackupJob = viewModelScope.launch(Dispatchers.IO) {
        delay(4_000L)
        val latest = _uiState.value
        if (!latest.autoCloudBackupEnabled) return@launch
        val prefsSnapshot = buildPreferencesSnapshot()
        val res = se.syncAll(
            userId = userId,
            localEntries = latest.journalEntries,
            localWallets = latest.wallets,
            localGoals = latest.ibadahGoals,
            localQardh = latest.qardhRecords,
            localBudgets = latest.budgets,
            sedekahState = latest.sedekahSubuhState,
            localRules = latest.rules,
            localRecurring = latest.recurringTransactions,
            localDistributions = latest.infaqDistributions,
            localRezeki = latest.rezekiNonTunaiList,
            localWalletMutations = latest.walletMutations,
            localIbadahDeposits = latest.ibadahDeposits,
            preferences = prefsSnapshot
        )
        if (res.isSuccess) {
            refreshCloudSnapshotSummary()
            AppDebugLogger.i("AmanahSync", "Auto Cloud Backup tersinkronkan (${res.getOrDefault(0)} entitas).")
        } else {
            AppDebugLogger.w("AmanahSync", "Auto Cloud Backup ditunda/gagal: ${res.exceptionOrNull()?.message}")
        }
    }
}

internal fun AmanahLedgerViewModel.refreshCloudSnapshotSummaryImpl() {
    val se = syncEngine ?: return
    val currentAuth = _authState.value
    val userId = currentAuth.user.uid
    if (currentAuth.status != AuthStatus.AUTHENTICATED || userId.isBlank() || userId.startsWith("guest_")) {
        _uiState.update { it.copy(cloudSnapshotSummary = null, isLoadingCloudSummary = false) }
        return
    }
    viewModelScope.launch {
        _uiState.update { it.copy(isLoadingCloudSummary = true) }
        val res = se.fetchCloudSnapshotSummary(userId)
        _uiState.update { st ->
            st.copy(
                cloudSnapshotSummary = res.getOrNull() ?: st.cloudSnapshotSummary,
                isLoadingCloudSummary = false
            )
        }
    }
}

// ==========================================
// BACKUP & RESTORE TERENKRIPSI (LOCAL EXPORT/IMPORT)
// ==========================================

internal fun AmanahLedgerViewModel.recordBackupCompletedImpl(timestamp: Long = System.currentTimeMillis()) {
    _uiState.update { it.copy(lastBackupTimeMillis = timestamp) }
    viewModelScope.launch {
        repository?.saveLastBackupTime(timestamp)
    }
}

internal fun AmanahLedgerViewModel.dismissBackupNudgePermanentlyImpl() {
    _uiState.update { it.copy(isBackupNudgeDismissed = true) }
    viewModelScope.launch {
        repository?.saveBackupNudgeDismissed(true)
    }
}

internal fun AmanahLedgerViewModel.buildPreferencesSnapshot(): BackupPreferencesSnapshot {
    val state = _uiState.value
    return BackupPreferencesSnapshot(
        userNameKasMukmin = state.userNameKasMukmin,
        primaryCurrencySymbol = state.primaryCurrencySymbol,
        goldPricePerGram = state.goldPricePerGram,
        selectedHijriOffset = state.selectedHijriOffset,
        startDayOfMonth = state.startDayOfMonth,
        initialLedgerDate = state.initialLedgerDate,
        fiscalCycleType = state.fiscalCycleType.name,
        initialLedgerBalance = state.initialLedgerBalance,
        fiscalYearStartMonth = state.fiscalYearStartMonth,
        defaultInfaqRate = state.defaultInfaqRate,
        isAutoDeductInfaqEnabled = state.isAutoDeductInfaqEnabled,
        vaultMonthlyTarget = state.vaultMonthlyTarget,
        sedekahSubuhTargetDays = state.sedekahSubuhTargetDays,
        israfWarningThresholdPercent = state.israfWarningThresholdPercent,
        isStrictBudgetEnforced = state.isStrictBudgetEnforced,
        isDeficitProtectionEnabled = state.isDeficitProtectionEnabled,
        autoExecuteRecurringEnabled = state.autoExecuteRecurringEnabled,
        notifyOnRecurringDue = state.notifyOnRecurringDue,
        showDailyHadith = state.showDailyHadith,
        showQuickTutorial = state.showQuickTutorial,
        selectedGoalMode = state.selectedGoalMode.name,
        themeMode = state.themeMode.name,
        uiScaleMode = state.uiScaleMode.name,
        uiScaleFactor = state.uiScaleFactor,
        appDisplayMode = state.appDisplayMode.name,
        haulStartDateMillis = state.haulStartDate ?: state.zakatMaal.haulStartDateMillis,
        isShakeFeedbackEnabled = state.isShakeFeedbackEnabled,
        autoCloudBackupEnabled = state.autoCloudBackupEnabled,
        notificationConfigJson = state.notificationConfig.toJson(),
        infaqVaultReminderConfigJson = BackupPreferencesSnapshot.serializeInfaqVaultReminder(state.infaqVaultReminderConfig),
        shariahConfigJson = BackupPreferencesSnapshot.serializeShariahConfig(state.shariahConfig),
        featureVisibilityConfigJson = state.featureVisibilityConfig.toJson(),
        pdfEditorialConfigJson = state.pdfEditorialConfig.toJson(),
        zakatReserveAutoConfigJson = state.zakatReserveAutoConfig.toJson(),
        zakatCommoditiesJson = state.zakatCommodities.toJson(),
        walletCurrencyRatesJson = state.walletCurrencyConfig.toJson(),
        disabledExpenseAccountIds = state.disabledExpenseAccountIds,
        purifiedAuditEntryIds = state.purifiedAuditEntryIds
    )
}

internal fun AmanahLedgerViewModel.applyPreferencesSnapshot(snapshot: BackupPreferencesSnapshot) {
    val restoredThemeMode = try {
        AppThemeMode.valueOf(snapshot.themeMode)
    } catch (_: Exception) {
        _uiState.value.themeMode
    }
    val (isDark, isHighContrast) = when (restoredThemeMode) {
        AppThemeMode.FOLLOW_SYSTEM -> _uiState.value.isDarkMode to false
        AppThemeMode.TACTICAL_CYBER -> true to false
        AppThemeMode.TACTICAL_LIGHT -> false to false
        AppThemeMode.ELEGANT_DARK -> true to false
        AppThemeMode.LIGHT_MODE -> false to false
        AppThemeMode.HIGH_CONTRAST_LIGHT -> false to true
        AppThemeMode.HIGH_CONTRAST_DARK -> true to true
    }
    val restoredScaleMode = try {
        UiScaleMode.valueOf(snapshot.uiScaleMode)
    } catch (_: Exception) {
        _uiState.value.uiScaleMode
    }
    val restoredScaleFactor = snapshot.uiScaleFactor.coerceIn(0.75f, 1.50f)
    val restoredDisplayMode = try {
        AppDisplayMode.valueOf(snapshot.appDisplayMode)
    } catch (_: Exception) {
        _uiState.value.appDisplayMode
    }
    val restoredFiscalCycle = try {
        FiscalCycleType.valueOf(snapshot.fiscalCycleType)
    } catch (_: Exception) {
        _uiState.value.fiscalCycleType
    }
    val restoredGoalMode = try {
        FinancialGoalMode.valueOf(snapshot.selectedGoalMode)
    } catch (_: Exception) {
        _uiState.value.selectedGoalMode
    }
    val restoredNotificationConfig = AmanahNotificationConfig.fromJson(snapshot.notificationConfigJson)
    val restoredInfaqVaultConfig = BackupPreferencesSnapshot.deserializeInfaqVaultReminder(snapshot.infaqVaultReminderConfigJson)
    val restoredShariahConfig = BackupPreferencesSnapshot.deserializeShariahConfig(snapshot.shariahConfigJson)
    val restoredFeatureVisibility = AppFeatureVisibilityConfig.fromJson(snapshot.featureVisibilityConfigJson)
    val restoredPdfConfig = PdfEditorialConfig.fromJson(snapshot.pdfEditorialConfigJson)
    val restoredZakatReserveConfig = ZakatReserveAutoConfig.fromJson(snapshot.zakatReserveAutoConfigJson)
    val restoredZakatCommodities = ZakatCommoditiesState.fromJson(snapshot.zakatCommoditiesJson)
    val restoredWalletCurrencyConfig = com.example.core.wallet.WalletCurrencyConfig.fromJson(snapshot.walletCurrencyRatesJson)

    lastScheduledNotificationConfig = restoredNotificationConfig
    lastScheduledInfaqConfig = restoredInfaqVaultConfig

    _uiState.update { st ->
        st.copy(
            userNameKasMukmin = snapshot.userNameKasMukmin,
            primaryCurrencySymbol = snapshot.primaryCurrencySymbol,
            goldPricePerGram = snapshot.goldPricePerGram,
            selectedHijriOffset = snapshot.selectedHijriOffset.coerceIn(-3, 3),
            startDayOfMonth = snapshot.startDayOfMonth.coerceIn(1, 28),
            initialLedgerDate = snapshot.initialLedgerDate,
            fiscalCycleType = restoredFiscalCycle,
            initialLedgerBalance = snapshot.initialLedgerBalance,
            fiscalYearStartMonth = snapshot.fiscalYearStartMonth.coerceIn(1, 12),
            defaultInfaqRate = snapshot.defaultInfaqRate.coerceIn(0.01, 0.50),
            isAutoDeductInfaqEnabled = snapshot.isAutoDeductInfaqEnabled,
            vaultMonthlyTarget = snapshot.vaultMonthlyTarget.coerceAtLeast(0.0),
            sedekahSubuhTargetDays = snapshot.sedekahSubuhTargetDays.coerceIn(7, 365),
            israfWarningThresholdPercent = snapshot.israfWarningThresholdPercent.coerceIn(0, 100),
            isStrictBudgetEnforced = snapshot.isStrictBudgetEnforced,
            isDeficitProtectionEnabled = snapshot.isDeficitProtectionEnabled,
            autoExecuteRecurringEnabled = snapshot.autoExecuteRecurringEnabled,
            notifyOnRecurringDue = snapshot.notifyOnRecurringDue,
            showDailyHadith = snapshot.showDailyHadith,
            showQuickTutorial = snapshot.showQuickTutorial,
            selectedGoalMode = restoredGoalMode,
            themeMode = restoredThemeMode,
            isDarkMode = isDark,
            isHighContrast = isHighContrast,
            uiScaleMode = restoredScaleMode,
            uiScaleFactor = restoredScaleFactor,
            appDisplayMode = restoredDisplayMode,
            haulStartDate = snapshot.haulStartDateMillis.takeIf { it > 0L },
            zakatMaal = if (snapshot.haulStartDateMillis > 0L) {
                st.zakatMaal.copy(haulStartDateMillis = snapshot.haulStartDateMillis)
            } else {
                st.zakatMaal
            },
            isShakeFeedbackEnabled = snapshot.isShakeFeedbackEnabled,
            autoCloudBackupEnabled = snapshot.autoCloudBackupEnabled,
            notificationConfig = restoredNotificationConfig,
            infaqVaultReminderConfig = restoredInfaqVaultConfig,
            shariahConfig = restoredShariahConfig,
            featureVisibilityConfig = restoredFeatureVisibility,
            pdfEditorialConfig = restoredPdfConfig,
            zakatReserveAutoConfig = restoredZakatReserveConfig,
            zakatCommodities = restoredZakatCommodities,
            walletCurrencyConfig = restoredWalletCurrencyConfig,
            disabledExpenseAccountIds = snapshot.disabledExpenseAccountIds,
            purifiedAuditEntryIds = snapshot.purifiedAuditEntryIds
        )
    }

    appContext?.let { ctx ->
        AmanahReminderWorker.scheduleFromConfig(ctx, restoredNotificationConfig)
        InfaqVaultReminderWorker.scheduleOrUpdate(ctx, restoredInfaqVaultConfig)
        if (snapshot.haulStartDateMillis > 0L) {
            ctx.getSharedPreferences("amanah_zakat_reminders", Context.MODE_PRIVATE)
                .edit()
                .putLong("haul_start_date_ts", snapshot.haulStartDateMillis)
                .apply()
        }
    }

    viewModelScope.launch(Dispatchers.IO) {
        val repo = repository ?: return@launch
        repo.saveUserName(snapshot.userNameKasMukmin)
        repo.saveCurrencySymbol(snapshot.primaryCurrencySymbol)
        repo.saveGoldPrice(snapshot.goldPricePerGram)
        repo.saveHijriOffset(snapshot.selectedHijriOffset.coerceIn(-3, 3))
        repo.saveStartDayOfMonth(snapshot.startDayOfMonth.coerceIn(1, 28))
        repo.saveInitialLedgerDate(snapshot.initialLedgerDate)
        repo.saveFiscalCycleType(restoredFiscalCycle)
        repo.saveInitialLedgerBalance(snapshot.initialLedgerBalance)
        repo.saveFiscalYearStartMonth(snapshot.fiscalYearStartMonth.coerceIn(1, 12))
        repo.saveDefaultInfaqRate(snapshot.defaultInfaqRate.coerceIn(0.01, 0.50))
        repo.saveAutoDeductInfaq(snapshot.isAutoDeductInfaqEnabled)
        repo.saveVaultMonthlyTarget(snapshot.vaultMonthlyTarget.coerceAtLeast(0.0))
        repo.saveSedekahSubuhTargetDays(snapshot.sedekahSubuhTargetDays.coerceIn(7, 365))
        repo.saveIsrafWarningThreshold(snapshot.israfWarningThresholdPercent.coerceIn(0, 100))
        repo.saveStrictBudgetEnforced(snapshot.isStrictBudgetEnforced)
        repo.saveDeficitProtectionEnabled(snapshot.isDeficitProtectionEnabled)
        repo.saveAutoExecuteRecurring(snapshot.autoExecuteRecurringEnabled)
        repo.saveNotifyOnRecurringDue(snapshot.notifyOnRecurringDue)
        repo.saveShowDailyHadith(snapshot.showDailyHadith)
        repo.saveShowQuickTutorial(snapshot.showQuickTutorial)
        repo.saveSelectedGoalMode(restoredGoalMode)
        repo.saveThemeMode(restoredThemeMode)
        repo.saveUiScale(restoredScaleMode, restoredScaleFactor)
        repo.saveAppDisplayMode(restoredDisplayMode)
        if (snapshot.haulStartDateMillis > 0L) {
            repo.saveHaulStartDateMillis(snapshot.haulStartDateMillis)
        }
        repo.saveShakeFeedbackEnabled(snapshot.isShakeFeedbackEnabled)
        repo.saveAutoCloudBackupEnabled(snapshot.autoCloudBackupEnabled)
        repo.saveNotificationConfig(restoredNotificationConfig)
        repo.saveInfaqVaultReminderConfig(restoredInfaqVaultConfig)
        repo.saveShariahConfig(restoredShariahConfig)
        repo.saveFeatureVisibilityConfig(restoredFeatureVisibility)
        repo.savePdfEditorialConfig(restoredPdfConfig)
        repo.saveCustomSetting("zakat_reserve_auto_config", restoredZakatReserveConfig.toJson())
        repo.saveCustomSetting("zakat_commodities_config", restoredZakatCommodities.toJson())
        repo.saveCustomSetting("wallet_currency_rates_json", restoredWalletCurrencyConfig.toJson())
        repo.saveCustomSetting(
            "disabled_expense_account_ids",
            JSONArray(snapshot.disabledExpenseAccountIds.toList()).toString()
        )
        snapshot.purifiedAuditEntryIds.forEach { entryId ->
            repo.markAuditEntryPurified(entryId)
        }
    }
}

internal fun AmanahLedgerViewModel.generateBackupPackageImpl(password: String = ""): String {
    recordBackupCompleted()
    val state = _uiState.value
    AppDebugLogger.i("AmanahBackup", "Membuat paket pencadangan terenkripsi (${state.journalEntries.size} transaksi jurnal, ${state.wallets.size} kantong)")
    return BackupEngine.createBackupPackage(
        journalEntries = state.journalEntries,
        wallets = state.wallets,
        goals = state.ibadahGoals,
        budgets = state.budgets,
        rules = state.rules,
        recurring = state.recurringTransactions,
        sedekahSubuhState = state.sedekahSubuhState,
        distributions = state.infaqDistributions,
        qardhRecords = state.qardhRecords,
        ibadahDeposits = state.ibadahDeposits,
        rezekiNonTunai = state.rezekiNonTunaiList,
        walletMutations = state.walletMutations,
        preferences = buildPreferencesSnapshot(),
        password = password
    )
}

internal fun AmanahLedgerViewModel.restoreBackupPackageImpl(backupPackage: String, password: String = ""): RestoreResult {
    val result = BackupEngine.parseAndRestore(backupPackage, password)
    if (result is RestoreResult.Success) {
        recordBackupCompleted()
        _uiState.update { state ->
            state.copy(
                journalEntries = result.restoredEntries,
                wallets = if (result.restoredWallets.isNotEmpty()) result.restoredWallets else state.wallets,
                ibadahGoals = if (result.restoredGoals.isNotEmpty()) result.restoredGoals else state.ibadahGoals,
                budgets = if (result.restoredBudgets.isNotEmpty()) result.restoredBudgets else state.budgets,
                rules = if (result.restoredRules.isNotEmpty()) result.restoredRules else state.rules,
                recurringTransactions = if (result.restoredRecurring.isNotEmpty()) result.restoredRecurring else state.recurringTransactions,
                infaqDistributions = if (result.restoredDistributions.isNotEmpty()) result.restoredDistributions else state.infaqDistributions,
                qardhRecords = if (result.restoredQardh.isNotEmpty()) result.restoredQardh else state.qardhRecords,
                ibadahDeposits = if (result.restoredIbadahDeposits.isNotEmpty()) result.restoredIbadahDeposits else state.ibadahDeposits,
                rezekiNonTunaiList = if (result.restoredRezekiNonTunai.isNotEmpty()) result.restoredRezekiNonTunai else state.rezekiNonTunaiList,
                walletMutations = if (result.restoredWalletMutations.isNotEmpty()) result.restoredWalletMutations else state.walletMutations,
                sedekahSubuhState = result.restoredSedekahState
            )
        }
        result.restoredPreferences?.let { applyPreferencesSnapshot(it) }
        syncZakatMaalFromDatabase()
        viewModelScope.launch(Dispatchers.IO) {
            if (result.restoredEntries.isNotEmpty()) repository?.saveAllTransactions(result.restoredEntries)
            if (result.restoredWallets.isNotEmpty()) repository?.saveAllWallets(result.restoredWallets)
            if (result.restoredGoals.isNotEmpty()) repository?.saveAllGoals(result.restoredGoals)
            if (result.restoredBudgets.isNotEmpty()) repository?.saveAllBudgets(result.restoredBudgets)
            if (result.restoredRules.isNotEmpty()) repository?.saveAllInfaqRules(result.restoredRules)
            if (result.restoredRecurring.isNotEmpty()) repository?.saveAllRecurringTransactions(result.restoredRecurring)
            if (result.restoredDistributions.isNotEmpty()) repository?.saveAllInfaqDistributions(result.restoredDistributions)
            if (result.restoredQardh.isNotEmpty()) repository?.saveAllQardh(result.restoredQardh)
            if (result.restoredIbadahDeposits.isNotEmpty()) persistIbadahDepositsAsync(result.restoredIbadahDeposits)
            if (result.restoredWalletMutations.isNotEmpty()) persistWalletMutationsAsync(result.restoredWalletMutations)
            if (result.restoredRezekiNonTunai.isNotEmpty()) {
                roomDatabase?.rezekiNonTunaiDao()?.insertAll(
                    result.restoredRezekiNonTunai.map { EntityMappers.toEntity(it) }
                )
            }
            repository?.saveSedekahSubuh(result.restoredSedekahState)
            repository?.saveCustomSetting("dummy_data_version", "v4_multi_wallet_isolated")
            appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
        }
        AppDebugLogger.i("AmanahBackup", "Pemulihan data sukses: ${result.restoredEntries.size} jurnal, ${result.restoredWallets.size} kantong")
        appStateNotifier.notify(
            title = "Pemulihan Data Sukses",
            message = "Berhasil memulihkan ${result.restoredEntries.size} transaksi buku kas & ${result.restoredWallets.size} kantong rekening.",
            severity = NotificationSeverity.SUCCESS
        )
    } else if (result is RestoreResult.Failure) {
        AppDebugLogger.logHandledError("AmanahBackup", "Gagal memulihkan cadangan: ${result.errorMessage}")
        appStateNotifier.notify(
            title = "Gagal Memulihkan Data",
            message = result.errorMessage,
            severity = NotificationSeverity.WARNING
        )
    }
    return result
}

/**
 * Menghapus seluruh data dummy / contoh dari memori dan Room Database
 * sehingga pengguna mendapatkan buku kas bersih untuk pencatatan pribadi.
 */
internal fun AmanahLedgerViewModel.clearAllDummyDataImpl() {
    viewModelScope.launch {
        try {
            val db = roomDatabase
            if (db != null) {
                db.settingsDao().insertOrUpdate(SettingsEntity("user_has_cleared_dummy_data", "true"))
                db.journalDao().clearAll()
                db.doubleEntryLedgerDao().clearTransactionsAndEntries()
                db.budgetDao().clearAll()
                db.walletDao().clearAll()
                db.ibadahGoalDao().clearAll()
                db.qardhDao().clearAll()
                db.sedekahSubuhDao().clearAll()
                db.recurringTransactionDao().clearAll()
                db.infaqDistributionDao().clearAll()
                db.settingsDao().deleteByKey("wallet_mutations_json")
                db.settingsDao().deleteByKey("ibadah_deposits_json")
                db.settingsDao().deleteByKey("sedekah_subuh_history_json")
            }
            repository?.clearAllTransactions()
            repository?.clearAllBudgets()
            repository?.clearAllWallets()
            repository?.clearAllGoals()
            repository?.clearAllQardh()
            repository?.clearSedekahSubuh()
            repository?.clearAllRecurringTransactions()
            repository?.clearAllInfaqDistributions()
            repository?.saveCustomSetting("user_has_cleared_dummy_data", "true")
            AppDebugLogger.w("AmanahDatabase", "Pengguna mengosongkan seluruh data dummy dari Room DB & memori.")
        } catch (e: Exception) {
            Log.e("AmanahVM", "Error clearing dummy data: ${e.message}")
            AppDebugLogger.logHandledError("AmanahDatabase", "Gagal menghapus data dummy dari Room DB: ${e.message}", e)
        }

        _uiState.update { current ->
            current.copy(
                journalEntries = emptyList(),
                wallets = emptyList(),
                walletMutations = emptyList(),
                budgets = emptyList(),
                ibadahGoals = emptyList(),
                ibadahDeposits = emptyList(),
                qardhRecords = emptyList(),
                recurringTransactions = emptyList(),
                infaqDistributions = emptyList(),
                sedekahSubuhState = SedekahSubuhStreakEngine.calculateStreak(emptyMap())
            )
        }
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }

        appStateNotifier.notify(
            title = "Data Dummy Dihapus",
            message = "Seluruh data contoh telah dihapus. Buku kas Anda kini bersih dan siap untuk pencatatan riil.",
            severity = NotificationSeverity.SUCCESS
        )
    }
}

/**
 * Memuat ulang data dummy ke dalam memori dan Room Database
 * untuk memberikan gambaran lengkap seluruh fitur syariah bagi pengguna baru.
 */
internal fun AmanahLedgerViewModel.loadDummyDataImpl() {
    val dummyEntries = AmanahDummyDataGenerator.getSampleJournalEntries()
    val dummyWallets = AmanahDummyDataGenerator.getSampleWallets()
    val dummyBudgets = AmanahDummyDataGenerator.getSampleBudgets()
    val dummyGoals = AmanahDummyDataGenerator.getSampleIbadahGoals()
    val dummyQardh = AmanahDummyDataGenerator.getSampleQardhRecords()
    val dummyRecurring = AmanahDummyDataGenerator.getSampleRecurringTransactions()
    val dummySedekah = AmanahDummyDataGenerator.getSampleSedekahSubuhState()
    val dummyDistributions = AmanahDummyDataGenerator.getSampleInfaqDistributions()
    val dummyZakatProfesi = AmanahDummyDataGenerator.getSampleZakatProfesi()
    val dummyZakatPerniagaan = AmanahDummyDataGenerator.getSampleZakatPerniagaan()
    val dummyZakatFitrah = AmanahDummyDataGenerator.getSampleZakatFitrah()
    val dummyZakatMaal = AmanahDummyDataGenerator.getSampleZakatMaal()

    _uiState.update { current ->
        current.copy(
            journalEntries = dummyEntries,
            wallets = dummyWallets,
            budgets = dummyBudgets,
            ibadahGoals = dummyGoals,
            qardhRecords = dummyQardh,
            recurringTransactions = dummyRecurring,
            sedekahSubuhState = dummySedekah,
            infaqDistributions = dummyDistributions,
            zakatProfesi = dummyZakatProfesi,
            zakatPerniagaan = dummyZakatPerniagaan,
            zakatFitrah = dummyZakatFitrah,
            zakatMaal = dummyZakatMaal
        )
    }

    viewModelScope.launch {
        try {
            val db = roomDatabase
            if (db != null) {
                db.settingsDao().insertOrUpdate(SettingsEntity("user_has_cleared_dummy_data", "false"))
                seedDummyDataToRoom(db)
            }
            repository?.saveCustomSetting("user_has_cleared_dummy_data", "false")
            appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
            AppDebugLogger.i("AmanahDatabase", "Pengguna memuat ulang dataset simulasi / contoh ke Room DB.")
        } catch (e: Exception) {
            Log.e("AmanahVM", "Error saving dummy data to Room: ${e.message}")
            AppDebugLogger.logHandledError("AmanahDatabase", "Gagal memuat dataset simulasi ke Room DB: ${e.message}", e)
        }

        appStateNotifier.notify(
            title = "Data Contoh Dimuat",
            message = "Data simulasi transaksi, anggaran, target ibadah, dan qardh berhasil dimuat.",
            severity = NotificationSeverity.SUCCESS
        )
    }
}

internal fun AmanahLedgerViewModel.resetAllDataToDefaultImpl() {
    clearAllDummyData()
}

internal fun AmanahLedgerViewModel.generateCsvReportImpl(): String {
    val state = _uiState.value
    return DocumentExporter.generateCsvReport(
        entries = state.journalEntries,
        wallets = state.wallets,
        accounts = state.accounts,
        qardhRecords = state.qardhRecords,
        ibadahGoals = state.ibadahGoals,
        getWalletBalance = { state.getWalletBalance(it) },
        hijriOffsetDays = state.selectedHijriOffset,
        walletCurrencyConfig = state.walletCurrencyConfig,
        infaqDistributions = state.infaqDistributions
    )
}

internal fun AmanahLedgerViewModel.generatePdfReportImpl(context: Context): File {
    val state = _uiState.value
    return DocumentExporter.generatePdfReportFile(
        context = context,
        entries = state.journalEntries,
        wallets = state.wallets,
        getWalletBalance = { state.getWalletBalance(it) },
        totalInfaqDisbursed = state.totalDisbursedInfaq,
        totalIncome = state.totalIncomeKasab,
        totalExpense = state.totalConsumptionExpense
    )
}

internal fun AmanahLedgerViewModel.exportLedgerSummaryTextImpl(): String {
    val state = _uiState.value
    val nowStr = AmanahFormatters.formatDateTimeFull(Date())
    val nf = AmanahFormatters.numberFormat()
    return buildString {
        appendLine("══════════════════════════════════════════════")
        appendLine("       RINGKASAN BUKU BESAR AMANAH LEDGER      ")
        appendLine("══════════════════════════════════════════════")
        appendLine("Nama Akun Kas : ${state.userNameKasMukmin}")
        appendLine("Waktu Ekspor  : $nowStr")
        appendLine("Standar Mata Uang: ${state.primaryCurrencySymbol} (IDR)")
        appendLine("──────────────────────────────────────────────")
        appendLine("Total Saldo Multi-Kantong : Rp ${nf.format(state.totalWalletBalance)}")
        appendLine("Total Aset Kas & Emas     : Rp ${nf.format(state.totalAssets)}")
        appendLine("Saldo Brankas Infaq       : Rp ${nf.format(state.virtualInfaqVaultBalance)}")
        appendLine("Pemasukan Kasab Halal     : Rp ${nf.format(state.totalIncomeKasab)}")
        appendLine("Pengeluaran Konsumsi      : Rp ${nf.format(state.totalConsumptionExpense)}")
        appendLine("Infaq & Zakat Disalurkan  : Rp ${nf.format(state.totalDisbursedInfaq)}")
        appendLine("Spiritual Liquidity       : ${String.format(Locale.US, "%.1f", state.spiritualLiquidityIndex)}%")
        appendLine("Nisab Emas Acuan          : Rp ${nf.format(state.nisabThreshold)} (85g Emas)")
        appendLine("Status Wajib Zakat        : ${if (state.isNisabReached) "Mencapai Nisab" else "Belum Mencapai Nisab"}")
        appendLine("Target Tabungan Ibadah    : ${state.ibadahGoals.size} program aktif")
        appendLine("Total Transaksi Jurnal    : ${state.journalEntries.size} catatan")
        appendLine("══════════════════════════════════════════════")
        appendLine("Amanah Ledger • Sistem Akuntansi Syariah Modern")
    }
}

internal fun AmanahLedgerViewModel.triggerCloudSyncImpl() {
    val se = syncEngine ?: return
    val currentAuth = _authState.value
    val userId = currentAuth.user.uid
    if (currentAuth.status != AuthStatus.AUTHENTICATED || userId.isBlank() || userId.startsWith("guest_")) {
        appStateNotifier.notify(
            title = "Login Google Diperlukan",
            message = "Masuk dengan akun Google terlebih dahulu untuk mencadangkan data ke Cloud Firestore.",
            severity = NotificationSeverity.WARNING
        )
        return
    }
    AppDebugLogger.i("AmanahSync", "Memulai sinkronisasi Cloud Firestore penuh (Pengguna: $userId)...")

    viewModelScope.launch {
        val state = _uiState.value
        val prefsSnapshot = buildPreferencesSnapshot()
        val res = se.syncAll(
            userId = userId,
            localEntries = state.journalEntries,
            localWallets = state.wallets,
            localGoals = state.ibadahGoals,
            localQardh = state.qardhRecords,
            localBudgets = state.budgets,
            sedekahState = state.sedekahSubuhState,
            localRules = state.rules,
            localRecurring = state.recurringTransactions,
            localDistributions = state.infaqDistributions,
            localRezeki = state.rezekiNonTunaiList,
            localWalletMutations = state.walletMutations,
            localIbadahDeposits = state.ibadahDeposits,
            preferences = prefsSnapshot
        )
        if (res.isSuccess) {
            refreshCloudSnapshotSummary()
            val total = res.getOrDefault(0)
            AppDebugLogger.i("AmanahSync", "Sinkronisasi Cloud sukses ($total entitas). Data & preferensi tersinkronkan.")
            appStateNotifier.notify(
                title = "Cadangan Cloud Berhasil",
                message = "$total entitas keuangan & seluruh konfigurasi telah dicadangkan aman ke Cloud Firestore.",
                severity = NotificationSeverity.SUCCESS
            )
        } else {
            val errorMsg = res.exceptionOrNull()?.localizedMessage ?: "Koneksi internet atau layanan Cloud tidak tersedia."
            AppDebugLogger.logHandledError("AmanahSync", "Sinkronisasi Cloud gagal: $errorMsg", res.exceptionOrNull())
            appStateNotifier.notify(
                title = "Sinkronisasi Cloud Gagal",
                message = errorMsg,
                severity = NotificationSeverity.WARNING
            )
        }
    }
}

internal fun AmanahLedgerViewModel.restoreDataFromCloudImpl(replaceLocal: Boolean = true) {
    val se = syncEngine ?: return
    val currentAuth = _authState.value
    val userId = currentAuth.user.uid
    if (currentAuth.status != AuthStatus.AUTHENTICATED || userId.isBlank() || userId.startsWith("guest_")) {
        appStateNotifier.notify(
            title = "Login Google Diperlukan",
            message = "Masuk dengan akun Google terlebih dahulu untuk memulihkan data dari Cloud.",
            severity = NotificationSeverity.WARNING
        )
        return
    }
    AppDebugLogger.i("AmanahSync", "Meminta pemulihan data cadangan dari Firestore untuk ID: $userId (replaceLocal=$replaceLocal)")

    viewModelScope.launch {
        val res = se.restoreFromCloud(
            userId = userId,
            replaceLocal = replaceLocal
        )
        val payload = res.getOrNull()
        if (res.isSuccess && payload != null) {
            _uiState.update { cur ->
                cur.copy(
                    journalEntries = payload.entries,
                    wallets = payload.wallets,
                    ibadahGoals = payload.goals,
                    qardhRecords = payload.qardh,
                    budgets = payload.budgets,
                    sedekahSubuhState = payload.sedekahState,
                    rules = if (payload.rules.isNotEmpty()) payload.rules else cur.rules,
                    recurringTransactions = payload.recurring,
                    infaqDistributions = payload.distributions,
                    rezekiNonTunaiList = payload.rezekiNonTunai,
                    walletMutations = payload.walletMutations,
                    ibadahDeposits = payload.ibadahDeposits
                )
            }
            payload.preferences?.let { applyPreferencesSnapshot(it) }
            syncZakatMaalFromDatabase()
            refreshCloudSnapshotSummary()
            recordBackupCompleted()
            appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
            AppDebugLogger.i("AmanahSync", "Pemulihan Cloud sukses: ${payload.entries.size} jurnal, ${payload.wallets.size} kantong.")
            appStateNotifier.notify(
                title = "Pemulihan Cloud Berhasil",
                message = "Berhasil memulihkan ${payload.entries.size} jurnal, ${payload.wallets.size} kantong, dan preferensi akun.",
                severity = NotificationSeverity.SUCCESS
            )
        } else {
            val err = res.exceptionOrNull()?.localizedMessage ?: "Belum ada data cadangan di akun ini."
            AppDebugLogger.logHandledError("AmanahSync", "Gagal memulihkan data dari Cloud: $err", res.exceptionOrNull())
            appStateNotifier.notify(
                title = "Gagal Memulihkan Cloud",
                message = err,
                severity = NotificationSeverity.WARNING
            )
        }
    }
}

internal fun AmanahLedgerViewModel.trySilentGoogleSignInImpl(activityContext: Context) {
    val am = authManager ?: return
    viewModelScope.launch {
        val res = am.trySilentGoogleSignIn(activityContext)
        if (res.isSuccess) {
            refreshCloudSnapshotSummary()
        }
    }
}

internal fun AmanahLedgerViewModel.signInWithGoogleImpl(activityContext: Context, clientId: String = "") {
    val am = authManager ?: return
    viewModelScope.launch {
        val res = am.signInWithGoogleCredential(activityContext, clientId)
        val profile = res.getOrNull()
        if (res.isSuccess && profile != null) {
            refreshCloudSnapshotSummary()
            val summary = syncEngine?.fetchCloudSnapshotSummary(profile.uid)?.getOrNull()
            if (summary?.exists == true) {
                appStateNotifier.notify(
                    title = "Google Sign-In Berhasil",
                    message = "Terhubung sebagai ${profile.email}. Ditemukan cadangan Cloud (${summary.totalBackedUpItems} item) siap dipulihkan.",
                    severity = NotificationSeverity.SUCCESS
                )
            } else {
                triggerCloudSync()
                appStateNotifier.notify(
                    title = "Google Sign-In Berhasil",
                    message = "Terhubung dengan akun Google: ${profile.email}",
                    severity = NotificationSeverity.SUCCESS
                )
            }
        } else {
            val err = res.exceptionOrNull()?.localizedMessage
            if (!err.isNullOrBlank()) {
                appStateNotifier.notify(
                    title = "Google Sign-In Dibatalkan / Gagal",
                    message = err,
                    severity = NotificationSeverity.WARNING
                )
            }
        }
    }
}

internal fun AmanahLedgerViewModel.continueAsGuestImpl() {
    val am = authManager ?: return
    viewModelScope.launch {
        am.continueAsGuest()
        appStateNotifier.notify(
            title = "Mode Tamu Aktif",
            message = "Anda menggunakan pencatatan lokal di perangkat ini.",
            severity = NotificationSeverity.INFO
        )
    }
}

internal fun AmanahLedgerViewModel.signOutAuthImpl() {
    val am = authManager ?: return
    viewModelScope.launch {
        familyLedgerManager?.stopListening()
        am.signOut()
        appStateNotifier.notify(
            title = "Berhasil Keluar",
            message = "Sesi akun telah diakhiri dengan aman.",
            severity = NotificationSeverity.INFO
        )
    }
}

private fun AmanahLedgerViewModel.currentDiffSnapshot(): LocalLedgerSnapshotForDiff {
    val st = _uiState.value
    return LocalLedgerSnapshotForDiff(
        entries = st.journalEntries,
        wallets = st.wallets,
        goals = st.ibadahGoals,
        qardhRecords = st.qardhRecords,
        budgets = st.budgets,
        distributions = st.infaqDistributions,
        walletCurrencyConfig = st.walletCurrencyConfig
    )
}

internal fun AmanahLedgerViewModel.previewLocalRestoreImpl(
    backupPackage: String,
    password: String = ""
): RestoreResult {
    val parsed = BackupEngine.parseAndRestore(backupPackage, password)
    if (parsed is RestoreResult.Success) {
        val diff = BackupDiffAnalyzer.analyzeLocalRestore(currentDiffSnapshot(), parsed)
        _uiState.update {
            it.copy(
                pendingRestoreDiff = diff,
                pendingLocalRestoreResult = parsed,
                pendingCloudRestorePayload = null,
                isAnalyzingRestoreDiff = false
            )
        }
    } else if (parsed is RestoreResult.Failure) {
        appStateNotifier.notify(
            title = "Gagal Memeriksa Cadangan",
            message = parsed.errorMessage,
            severity = NotificationSeverity.WARNING
        )
    }
    return parsed
}

internal fun AmanahLedgerViewModel.previewCloudRestoreImpl(replaceLocal: Boolean = true) {
    val se = syncEngine ?: return
    val currentAuth = _authState.value
    val userId = currentAuth.user.uid
    if (currentAuth.status != AuthStatus.AUTHENTICATED || userId.isBlank() || userId.startsWith("guest_")) {
        appStateNotifier.notify(
            title = "Login Google Diperlukan",
            message = "Masuk dengan akun Google terlebih dahulu untuk memulihkan data dari Cloud.",
            severity = NotificationSeverity.WARNING
        )
        return
    }
    viewModelScope.launch {
        _uiState.update { it.copy(isAnalyzingRestoreDiff = true) }
        val res = se.fetchCloudRestorePayload(userId)
        val payload = res.getOrNull()
        if (res.isSuccess && payload != null) {
            val diff = BackupDiffAnalyzer.analyzeCloudRestore(
                current = currentDiffSnapshot(),
                cloudPayload = payload,
                replaceMode = replaceLocal
            )
            _uiState.update {
                it.copy(
                    pendingRestoreDiff = diff,
                    pendingCloudRestorePayload = payload,
                    pendingCloudReplaceLocal = replaceLocal,
                    pendingLocalRestoreResult = null,
                    isAnalyzingRestoreDiff = false
                )
            }
        } else {
            _uiState.update { it.copy(isAnalyzingRestoreDiff = false) }
            val err = res.exceptionOrNull()?.localizedMessage ?: "Belum ada data cadangan di akun ini."
            appStateNotifier.notify(
                title = "Gagal Memuat Pratinjau Cloud",
                message = err,
                severity = NotificationSeverity.WARNING
            )
        }
    }
}

internal fun AmanahLedgerViewModel.dismissPendingRestoreImpl() {
    _uiState.update {
        it.copy(
            pendingRestoreDiff = null,
            pendingLocalRestoreResult = null,
            pendingCloudRestorePayload = null,
            isAnalyzingRestoreDiff = false
        )
    }
}

internal fun AmanahLedgerViewModel.confirmPendingRestoreImpl(
    onComplete: ((Boolean, String) -> Unit)? = null
) {
    val state = _uiState.value
    val localRes = state.pendingLocalRestoreResult
    val cloudPayload = state.pendingCloudRestorePayload
    val replaceLocal = state.pendingCloudReplaceLocal

    if (localRes != null) {
        applyLocalRestoreSuccess(localRes)
        dismissPendingRestoreImpl()
        val migText = if (localRes.manifest.migrationApplied) {
            " (Skema v${localRes.manifest.schemaVersion} dimigrasikan otomatis)"
        } else {
            " (Skema v${localRes.manifest.schemaVersion})"
        }
        val msg = "Sukses memulihkan ${localRes.restoredEntries.size} transaksi & ${localRes.restoredWallets.size} kantong.$migText"
        onComplete?.invoke(true, msg)
        return
    }

    if (cloudPayload != null) {
        val se = syncEngine
        if (se == null) {
            dismissPendingRestoreImpl()
            onComplete?.invoke(false, "SyncEngine tidak tersedia.")
            return
        }
        viewModelScope.launch {
            val res = se.applyCloudRestorePayload(cloudPayload, replaceLocal)
            if (res.isSuccess) {
                _uiState.update { cur ->
                    cur.copy(
                        journalEntries = cloudPayload.entries,
                        wallets = cloudPayload.wallets,
                        ibadahGoals = cloudPayload.goals,
                        qardhRecords = cloudPayload.qardh,
                        budgets = cloudPayload.budgets,
                        sedekahSubuhState = cloudPayload.sedekahState,
                        rules = if (cloudPayload.rules.isNotEmpty()) cloudPayload.rules else cur.rules,
                        recurringTransactions = cloudPayload.recurring,
                        infaqDistributions = cloudPayload.distributions,
                        rezekiNonTunaiList = cloudPayload.rezekiNonTunai,
                        walletMutations = cloudPayload.walletMutations,
                        ibadahDeposits = cloudPayload.ibadahDeposits
                    )
                }
                cloudPayload.preferences?.let { applyPreferencesSnapshot(it) }
                syncZakatMaalFromDatabase()
                refreshCloudSnapshotSummary()
                recordBackupCompleted()
                dismissPendingRestoreImpl()
                appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
                val msg = "Pemulihan Cloud berhasil (${cloudPayload.entries.size} jurnal, ${cloudPayload.wallets.size} kantong)."
                appStateNotifier.notify(
                    title = "Pemulihan Cloud Berhasil",
                    message = msg,
                    severity = NotificationSeverity.SUCCESS
                )
                onComplete?.invoke(true, msg)
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "Gagal menerapkan pemulihan Cloud."
                dismissPendingRestoreImpl()
                appStateNotifier.notify(
                    title = "Gagal Memulihkan Cloud",
                    message = err,
                    severity = NotificationSeverity.WARNING
                )
                onComplete?.invoke(false, err)
            }
        }
    }
}

private fun AmanahLedgerViewModel.applyLocalRestoreSuccess(result: RestoreResult.Success) {
    recordBackupCompleted()
    _uiState.update { state ->
        state.copy(
            journalEntries = result.restoredEntries,
            wallets = if (result.restoredWallets.isNotEmpty()) result.restoredWallets else state.wallets,
            ibadahGoals = if (result.restoredGoals.isNotEmpty()) result.restoredGoals else state.ibadahGoals,
            budgets = if (result.restoredBudgets.isNotEmpty()) result.restoredBudgets else state.budgets,
            rules = if (result.restoredRules.isNotEmpty()) result.restoredRules else state.rules,
            recurringTransactions = if (result.restoredRecurring.isNotEmpty()) result.restoredRecurring else state.recurringTransactions,
            infaqDistributions = if (result.restoredDistributions.isNotEmpty()) result.restoredDistributions else state.infaqDistributions,
            qardhRecords = if (result.restoredQardh.isNotEmpty()) result.restoredQardh else state.qardhRecords,
            ibadahDeposits = if (result.restoredIbadahDeposits.isNotEmpty()) result.restoredIbadahDeposits else state.ibadahDeposits,
            rezekiNonTunaiList = if (result.restoredRezekiNonTunai.isNotEmpty()) result.restoredRezekiNonTunai else state.rezekiNonTunaiList,
            walletMutations = if (result.restoredWalletMutations.isNotEmpty()) result.restoredWalletMutations else state.walletMutations,
            sedekahSubuhState = result.restoredSedekahState
        )
    }
    result.restoredPreferences?.let { applyPreferencesSnapshot(it) }
    syncZakatMaalFromDatabase()
    viewModelScope.launch(Dispatchers.IO) {
        if (result.restoredEntries.isNotEmpty()) repository?.saveAllTransactions(result.restoredEntries)
        if (result.restoredWallets.isNotEmpty()) repository?.saveAllWallets(result.restoredWallets)
        if (result.restoredGoals.isNotEmpty()) repository?.saveAllGoals(result.restoredGoals)
        if (result.restoredBudgets.isNotEmpty()) repository?.saveAllBudgets(result.restoredBudgets)
        if (result.restoredRules.isNotEmpty()) repository?.saveAllInfaqRules(result.restoredRules)
        if (result.restoredRecurring.isNotEmpty()) repository?.saveAllRecurringTransactions(result.restoredRecurring)
        if (result.restoredDistributions.isNotEmpty()) repository?.saveAllInfaqDistributions(result.restoredDistributions)
        if (result.restoredQardh.isNotEmpty()) repository?.saveAllQardh(result.restoredQardh)
        if (result.restoredIbadahDeposits.isNotEmpty()) persistIbadahDepositsAsync(result.restoredIbadahDeposits)
        if (result.restoredWalletMutations.isNotEmpty()) persistWalletMutationsAsync(result.restoredWalletMutations)
        if (result.restoredRezekiNonTunai.isNotEmpty()) {
            roomDatabase?.rezekiNonTunaiDao()?.insertAll(
                result.restoredRezekiNonTunai.map { EntityMappers.toEntity(it) }
            )
        }
        repository?.saveSedekahSubuh(result.restoredSedekahState)
        repository?.saveCustomSetting("dummy_data_version", "v4_multi_wallet_isolated")
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
    appStateNotifier.notify(
        title = "Pemulihan Data Sukses",
        message = "Berhasil memulihkan ${result.restoredEntries.size} transaksi buku kas & ${result.restoredWallets.size} kantong rekening.",
        severity = NotificationSeverity.SUCCESS
    )
}

// ==========================================
// SHARED FAMILY LEDGER (INVITE CODE)
// ==========================================

internal fun AmanahLedgerViewModel.loadUserFamilyImpl() {
    val fm = familyLedgerManager ?: return
    val auth = _authState.value
    val uid = auth.user.uid
    if (auth.status != AuthStatus.AUTHENTICATED || uid.isBlank() || uid.startsWith("guest_")) return
    viewModelScope.launch {
        fm.loadUserActiveFamily(uid)
    }
}

internal fun AmanahLedgerViewModel.createFamilyGroupImpl(familyName: String, sharedNote: String = "") {
    val fm = familyLedgerManager ?: return
    val auth = _authState.value
    val uid = auth.user.uid
    if (auth.status != AuthStatus.AUTHENTICATED || uid.isBlank() || uid.startsWith("guest_")) {
        appStateNotifier.notify("Login Google Diperlukan", "Masuk dengan akun Google untuk membuat Buku Kas Keluarga.", NotificationSeverity.WARNING)
        return
    }
    val ownerName = auth.user.displayName.ifBlank { _uiState.value.userNameKasMukmin }
    viewModelScope.launch {
        val res = fm.createFamilyGroup(uid, ownerName, familyName, sharedNote)
        val group = res.getOrNull()
        if (res.isSuccess && group != null) {
            appStateNotifier.notify(
                title = "Kas Keluarga Dibuat",
                message = "Kelompok '${group.name}' aktif dengan kode undangan: ${group.inviteCode}",
                severity = NotificationSeverity.SUCCESS
            )
        } else {
            appStateNotifier.notify(
                title = "Gagal Membuat Kas Keluarga",
                message = res.exceptionOrNull()?.localizedMessage ?: "Terjadi kesalahan.",
                severity = NotificationSeverity.WARNING
            )
        }
    }
}

internal fun AmanahLedgerViewModel.joinFamilyByCodeImpl(inviteCode: String) {
    val fm = familyLedgerManager ?: return
    val auth = _authState.value
    val uid = auth.user.uid
    if (auth.status != AuthStatus.AUTHENTICATED || uid.isBlank() || uid.startsWith("guest_")) {
        appStateNotifier.notify("Login Google Diperlukan", "Masuk dengan akun Google untuk bergabung via kode undangan.", NotificationSeverity.WARNING)
        return
    }
    viewModelScope.launch {
        val res = fm.joinFamilyByInviteCode(uid, inviteCode)
        val group = res.getOrNull()
        if (res.isSuccess && group != null) {
            appStateNotifier.notify(
                title = "Bergabung Kas Keluarga",
                message = "Berhasil bergabung ke '${group.name}'.",
                severity = NotificationSeverity.SUCCESS
            )
        } else {
            appStateNotifier.notify(
                title = "Gagal Bergabung",
                message = res.exceptionOrNull()?.localizedMessage ?: "Kode undangan tidak valid.",
                severity = NotificationSeverity.WARNING
            )
        }
    }
}

internal fun AmanahLedgerViewModel.publishFamilySharedEntryImpl(
    title: String,
    categoryLabel: String,
    entryType: String,
    amount: Double,
    currencyCode: String = "IDR",
    walletName: String = ""
) {
    val fm = familyLedgerManager ?: return
    val auth = _authState.value
    val uid = auth.user.uid
    if (auth.status != AuthStatus.AUTHENTICATED || uid.isBlank() || uid.startsWith("guest_")) return
    val authorName = auth.user.displayName.ifBlank { _uiState.value.userNameKasMukmin }
    viewModelScope.launch {
        val res = fm.publishSharedEntry(
            userId = uid,
            authorName = authorName,
            title = title,
            categoryLabel = categoryLabel,
            entryType = entryType,
            amount = amount,
            currencyCode = currencyCode,
            walletName = walletName,
            hijriOffset = _uiState.value.selectedHijriOffset
        )
        if (res.isSuccess) {
            appStateNotifier.notify(
                title = "Catatan Keluarga Tersimpan",
                message = "'$title' dibagikan secara real-time ke anggota keluarga.",
                severity = NotificationSeverity.SUCCESS
            )
        } else {
            appStateNotifier.notify(
                title = "Gagal Membagikan Catatan",
                message = res.exceptionOrNull()?.localizedMessage ?: "Periksa koneksi internet.",
                severity = NotificationSeverity.WARNING
            )
        }
    }
}

internal fun AmanahLedgerViewModel.deleteFamilySharedEntryImpl(entryId: String) {
    val fm = familyLedgerManager ?: return
    val uid = _authState.value.user.uid
    if (uid.isBlank() || uid.startsWith("guest_")) return
    viewModelScope.launch {
        val res = fm.deleteSharedEntry(uid, entryId)
        if (res.isFailure) {
            appStateNotifier.notify(
                title = "Gagal Menghapus Catatan",
                message = res.exceptionOrNull()?.localizedMessage ?: "Tidak memiliki izin.",
                severity = NotificationSeverity.WARNING
            )
        }
    }
}

internal fun AmanahLedgerViewModel.leaveOrDisbandFamilyImpl() {
    val fm = familyLedgerManager ?: return
    val uid = _authState.value.user.uid
    if (uid.isBlank() || uid.startsWith("guest_")) return
    viewModelScope.launch {
        val res = fm.leaveOrDisbandFamily(uid)
        if (res.isSuccess) {
            appStateNotifier.notify(
                title = "Keluar dari Kas Keluarga",
                message = "Anda tidak lagi terhubung ke kelompok kas bersama tersebut.",
                severity = NotificationSeverity.INFO
            )
        } else {
            appStateNotifier.notify(
                title = "Gagal Keluar",
                message = res.exceptionOrNull()?.localizedMessage ?: "Terjadi kesalahan.",
                severity = NotificationSeverity.WARNING
            )
        }
    }
}

internal fun AmanahLedgerViewModel.updateFamilyMonthlyBudgetImpl(budgetIdr: Double) {
    val fm = familyLedgerManager ?: return
    val uid = _authState.value.user.uid
    if (uid.isBlank() || uid.startsWith("guest_")) return
    viewModelScope.launch {
        val res = fm.updateMonthlyBudget(uid, budgetIdr)
        if (res.isSuccess) {
            appStateNotifier.notify(
                title = "Anggaran Keluarga Diperbarui",
                message = "Batas anggaran bulanan bersama berhasil disimpan.",
                severity = NotificationSeverity.SUCCESS
            )
        } else {
            appStateNotifier.notify(
                title = "Gagal Mengubah Anggaran",
                message = res.exceptionOrNull()?.localizedMessage ?: "Hanya pengurus yang dapat mengubah.",
                severity = NotificationSeverity.WARNING
            )
        }
    }
}

internal fun AmanahLedgerViewModel.setFamilyMemberReadOnlyImpl(
    targetMemberUid: String,
    readOnly: Boolean
) {
    val fm = familyLedgerManager ?: return
    val uid = _authState.value.user.uid
    if (uid.isBlank() || uid.startsWith("guest_")) return
    viewModelScope.launch {
        val res = fm.setMemberReadOnly(uid, targetMemberUid, readOnly)
        if (res.isSuccess) {
            appStateNotifier.notify(
                title = "Peran Anggota Diperbarui",
                message = if (readOnly) "Anggota disetel menjadi Hanya Baca." else "Anggota kembali dapat mencatat transaksi.",
                severity = NotificationSeverity.SUCCESS
            )
        } else {
            appStateNotifier.notify(
                title = "Gagal Mengubah Peran",
                message = res.exceptionOrNull()?.localizedMessage ?: "Terjadi kesalahan izin.",
                severity = NotificationSeverity.WARNING
            )
        }
    }
}

internal fun AmanahLedgerViewModel.updateFamilyApprovalThresholdImpl(thresholdIdr: Double) {
    val fm = familyLedgerManager ?: return
    val uid = _authState.value.user.uid
    if (uid.isBlank() || uid.startsWith("guest_")) return
    viewModelScope.launch {
        val res = fm.updateApprovalThreshold(uid, thresholdIdr)
        appStateNotifier.notify(
            title = if (res.isSuccess) "Batas Persetujuan Diperbarui" else "Gagal Mengubah Batas",
            message = if (res.isSuccess) {
                if (thresholdIdr > 0.0) "Pengeluaran besar di atas batas akan memerlukan persetujuan pengurus." else "Persetujuan pengeluaran besar dinonaktifkan."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Hanya pengurus utama yang dapat mengatur."
            },
            severity = if (res.isSuccess) NotificationSeverity.SUCCESS else NotificationSeverity.WARNING
        )
    }
}

internal fun AmanahLedgerViewModel.reviewFamilyEntryApprovalImpl(entryId: String, approve: Boolean) {
    val fm = familyLedgerManager ?: return
    val user = _authState.value.user
    if (user.uid.isBlank() || user.uid.startsWith("guest_")) return
    val reviewerName = user.displayName.ifBlank { user.email.substringBefore("@").ifBlank { "Pengurus" } }
    viewModelScope.launch {
        val res = fm.reviewSharedEntryApproval(user.uid, reviewerName, entryId, approve)
        appStateNotifier.notify(
            title = if (res.isSuccess) (if (approve) "Pengeluaran Disetujui" else "Pengeluaran Ditolak") else "Gagal Memproses",
            message = if (res.isSuccess) {
                if (approve) "Catatan masuk ke perhitungan anggaran bulanan." else "Catatan ditandai ditolak dan dikecualikan dari anggaran."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Terjadi kesalahan izin."
            },
            severity = if (res.isSuccess) NotificationSeverity.SUCCESS else NotificationSeverity.WARNING
        )
    }
}

internal fun AmanahLedgerViewModel.removeFamilyMemberImpl(targetMemberUid: String) {
    val fm = familyLedgerManager ?: return
    val uid = _authState.value.user.uid
    if (uid.isBlank() || uid.startsWith("guest_")) return
    viewModelScope.launch {
        val res = fm.removeFamilyMember(uid, targetMemberUid)
        appStateNotifier.notify(
            title = if (res.isSuccess) "Anggota Dikeluarkan" else "Gagal Mengeluarkan Anggota",
            message = if (res.isSuccess) "Akses anggota ke buku kas keluarga telah dicabut." else (res.exceptionOrNull()?.localizedMessage ?: "Terjadi kesalahan izin."),
            severity = if (res.isSuccess) NotificationSeverity.INFO else NotificationSeverity.WARNING
        )
    }
}

internal fun AmanahLedgerViewModel.createFamilySharedGoalImpl(
    title: String,
    targetAmount: Double,
    targetHijri: String = ""
) {
    val fm = familyLedgerManager ?: return
    val user = _authState.value.user
    if (user.uid.isBlank() || user.uid.startsWith("guest_")) return
    val creatorName = user.displayName.ifBlank { user.email.substringBefore("@").ifBlank { "Anggota" } }
    viewModelScope.launch {
        val res = fm.createSharedGoal(user.uid, creatorName, title, targetAmount, targetHijri)
        appStateNotifier.notify(
            title = if (res.isSuccess) "Target Bersama Dibuat" else "Gagal Membuat Target",
            message = if (res.isSuccess) "'$title' ditambahkan ke Kas Keluarga." else (res.exceptionOrNull()?.localizedMessage ?: "Periksa input target."),
            severity = if (res.isSuccess) NotificationSeverity.SUCCESS else NotificationSeverity.WARNING
        )
    }
}

internal fun AmanahLedgerViewModel.contributeFamilySharedGoalImpl(goalId: String, deltaAmount: Double) {
    val fm = familyLedgerManager ?: return
    val uid = _authState.value.user.uid
    if (uid.isBlank() || uid.startsWith("guest_")) return
    viewModelScope.launch {
        val res = fm.contributeToSharedGoal(uid, goalId, deltaAmount)
        appStateNotifier.notify(
            title = if (res.isSuccess) "Kontribusi Dicatat" else "Gagal Menambah Kontribusi",
            message = if (res.isSuccess) "Saldo target bersama keluarga diperbarui." else (res.exceptionOrNull()?.localizedMessage ?: "Terjadi kesalahan."),
            severity = if (res.isSuccess) NotificationSeverity.SUCCESS else NotificationSeverity.WARNING
        )
    }
}

internal fun AmanahLedgerViewModel.deleteFamilySharedGoalImpl(goalId: String) {
    val fm = familyLedgerManager ?: return
    val uid = _authState.value.user.uid
    if (uid.isBlank() || uid.startsWith("guest_")) return
    viewModelScope.launch {
        val res = fm.deleteSharedGoal(uid, goalId)
        appStateNotifier.notify(
            title = if (res.isSuccess) "Target Dihapus" else "Gagal Menghapus Target",
            message = if (res.isSuccess) "Target bersama dihapus dari daftar." else (res.exceptionOrNull()?.localizedMessage ?: "Tidak memiliki izin."),
            severity = if (res.isSuccess) NotificationSeverity.INFO else NotificationSeverity.WARNING
        )
    }
}

