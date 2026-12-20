package com.example.core.state

import android.content.Context
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.auth.AmanahAuthManager
import com.example.core.auth.AuthStatus
import com.example.core.database.AmanahDatabase
import com.example.core.database.AmanahDummyDataGenerator
import com.example.core.database.DoubleEntryMappers
import com.example.core.database.EntityMappers
import com.example.core.database.SettingsEntity
import com.example.core.datastore.DataStoreManager
import com.example.core.debug.AppDebugLogger
import com.example.core.directory.AmilDirectoryRepository
import com.example.core.ibadah.IbadahDepositRecord
import com.example.core.infaq.SedekahSubuhStreakEngine
import com.example.core.receipt.ReceiptImageStorage
import com.example.core.repository.AmanahRepositoryImpl
import com.example.core.shariah.ShariahDefaultRulings
import com.example.core.shariah.ShariahRulesConfig
import com.example.core.sync.FamilyLedgerManager
import com.example.core.sync.FirestoreSyncEngine
import com.example.core.sync.SyncStateStatus
import com.example.core.wallet.WalletMutationRecord
import com.example.core.wallet.WalletType
import com.example.core.worker.AmanahReminderWorker
import com.example.core.worker.InfaqVaultReminderWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Date

/**
 * Inisialisasi data bawaan, dependensi Room/DataStore/Firestore, dan sinkronisasi aliran awal
 * untuk [AmanahLedgerViewModel].
 */
internal fun AmanahLedgerViewModel.initDefaultDataInternal() {
    val defaultAccounts = listOf(
        Account("acc_cash", "101", "Kas Fisik / Dompet Tunai", AccountCategory.ASSET, "Uang kas fisik di dompet"),
        Account("acc_bank", "102", "Rekening Bank Syariah", AccountCategory.ASSET, "Tabungan mudharabah/wadiah"),
        Account("acc_bank_konven", "102.1", "Rekening Bank Konvensional", AccountCategory.ASSET, "Rekening perbankan umum / konvensional"),
        Account("acc_bank_special", "102.2", "Tabungan Khusus (Haji/Pendidikan)", AccountCategory.ASSET, "Tabungan khusus amanah & ibadah haji"),
        Account("acc_ewallet", "105", "Saldo Dompet Digital", AccountCategory.ASSET, "Saldo uang elektronik / dompet digital"),
        Account("acc_gold", "103", "Tabungan Emas Fisik", AccountCategory.ASSET, "Logam mulia batangan"),
        Account("acc_other_asset", "106", "Aset & Kantong Khusus Lainnya", AccountCategory.ASSET, "Saldo simpanan kantong khusus / lainnya"),
        Account("acc_zakat_reserve", "107", "Rekening Khusus Zakat Wajib & Maal", AccountCategory.ASSET, "Dana cadangan khusus pemenuhan kewajiban Zakat Maal & Zakat Wajib"),
        Account("acc_receivable", "104", "Piutang Qardh Hasan Diberikan", AccountCategory.ASSET, "Dana pinjaman kebajikan tanpa riba yang belum kembali"),
        Account("acc_vault", "201", "Virtual Infaq Vault (Titipan Amanah)", AccountCategory.LIABILITY, "Hak Mustahiq yang wajib disalurkan"),
        Account("acc_debt", "202", "Hutang Qardh / Cicilan", AccountCategory.LIABILITY, "Kewajiban pihak ketiga"),
        Account("acc_equity", "301", "Modal Awal / Harta Bersih", AccountCategory.EQUITY, "Saldo awal harta"),
        Account("acc_salary", "401", "Kasab: Ujrah / Gaji Pokok", AccountCategory.INCOME_KASAB, "Penghasilan kerja aktif"),
        Account("acc_trade", "402", "Kasab: Margin Usaha Dagang", AccountCategory.INCOME_KASAB, "Laba tijarah halal"),
        Account("acc_gift", "451", "Non-Kasab: Hibah & Hadiah", AccountCategory.INCOME_NON_KASAB, "Pemberian sukarela keluarga/rekan"),
        Account("acc_rikaz", "452", "Non-Kasab: Rikaz / Temuan", AccountCategory.INCOME_NON_KASAB, "Harta karun purbakala kuno (wajib zakat 20% seketika - HR. Bukhari No. 1499 & PMA No. 52/2014)"),
        Account("acc_syubhat", "453", "Non-Kasab: Karantina Syubhat", AccountCategory.INCOME_NON_KASAB, "Dana bunga bank / tidak jelas halal"),
        Account("acc_living", "501", "Biaya Hidup & Pangan", AccountCategory.EXPENSE, "Belanja pangan, konsumsi & dapur"),
        Account("acc_transport", "502", "Transportasi & Bensin", AccountCategory.EXPENSE, "Bahan bakar, ojek, tol & servis"),
        Account("acc_utility", "503", "Tagihan Listrik, Air & Pulsa", AccountCategory.EXPENSE, "PLN, PDAM, pulsa & paket internet"),
        Account("acc_education", "504", "Pendidikan & Majelis Dakwah", AccountCategory.EXPENSE, "SPP sekolah, buku kajian & majelis ilmu"),
        Account("acc_health", "505", "Kesehatan & Pengobatan", AccountCategory.EXPENSE, "Obat, vitamin & medis keluarga"),
        Account("acc_entertainment", "507", "Hiburan & Rekreasi Halal", AccountCategory.EXPENSE, "Kebutuhan rekreasi dan hiburan keluarga"),
        Account("acc_other_exp", "506", "Pengeluaran Rutin Lainnya", AccountCategory.EXPENSE, "Kebutuhan operasional rumah tangga"),
        Account("acc_infaq_expense", "509", "Beban Infaq & Zakat", AccountCategory.EXPENSE, "Alokasi beban infaq syukur dan kewajiban zakat"),
        Account("acc_disbursed", "599", "Penyaluran Infaq Terbayar", AccountCategory.EXPENSE, "Realisasi distribusi ke mustahiq"),
        Account("acc_sedekah_extra", "598", "Sedekah Ekstra & Sukarela", AccountCategory.EXPENSE, "Sedekah sukarela melebihi kewajiban atau hasil round-up")
    )

    _uiState.update {
        it.copy(
            accounts = defaultAccounts,
            rules = AmanahLedgerViewModel.DEFAULT_INFAQ_RULES,
            budgets = AmanahDummyDataGenerator.getSampleBudgets(),
            recurringTransactions = AmanahDummyDataGenerator.getSampleRecurringTransactions(),
            wallets = AmanahDummyDataGenerator.getSampleWallets(),
            ibadahGoals = AmanahDummyDataGenerator.getSampleIbadahGoals(),
            qardhRecords = AmanahDummyDataGenerator.getSampleQardhRecords(),
            journalEntries = AmanahDummyDataGenerator.getSampleJournalEntries(),
            sedekahSubuhState = AmanahDummyDataGenerator.getSampleSedekahSubuhState(),
            infaqDistributions = AmanahDummyDataGenerator.getSampleInfaqDistributions(),
            zakatProfesi = AmanahDummyDataGenerator.getSampleZakatProfesi(),
            zakatPerniagaan = AmanahDummyDataGenerator.getSampleZakatPerniagaan(),
            zakatFitrah = AmanahDummyDataGenerator.getSampleZakatFitrah(),
            zakatMaal = AmanahDummyDataGenerator.getSampleZakatMaal(),
            amilInstitutions = AmilDirectoryRepository.verifiedInstitutions
        )
    }
}

internal fun AmanahLedgerViewModel.initContextDependenciesInternal(context: Context) {
    appContext = context.applicationContext
    if (roomDatabase == null) {
        val db = AmanahDatabase.getDatabase(context)
        roomDatabase = db
        val se = FirestoreSyncEngine(context, db)
        syncEngine = se
        val fm = FamilyLedgerManager(context)
        familyLedgerManager = fm
        val am = AmanahAuthManager(context)
        authManager = am
        val repo = AmanahRepositoryImpl(db, DataStoreManager(context))
        repository = repo

        val legacyHaulTs = context.getSharedPreferences("amanah_zakat_reminders", Context.MODE_PRIVATE)
            .getLong("haul_start_date_ts", 0L)

        viewModelScope.launch {
            fm.state.collect { famState ->
                _uiState.update { it.copy(familyLedgerState = famState) }
            }
        }
        viewModelScope.launch {
            se.syncState.collect { s ->
                _syncState.value = s
                if (s.status == SyncStateStatus.SUCCESS && s.lastSyncedTimeMillis > 0L) {
                    recordBackupCompleted(s.lastSyncedTimeMillis)
                }
            }
        }
        viewModelScope.launch {
            am.authState.collect { a ->
                _authState.value = a
                if (a.status == AuthStatus.AUTHENTICATED && a.user.uid.isNotBlank() && !a.user.uid.startsWith("guest_")) {
                    refreshCloudSnapshotSummary()
                    loadUserFamily()
                } else {
                    fm.stopListening()
                    _uiState.update { it.copy(cloudSnapshotSummary = null, isLoadingCloudSummary = false) }
                }
            }
        }
        viewModelScope.launch {
            repo.userPreferencesFlow.collect { prefs ->
                val effectiveHaulTs = prefs.haulStartDateMillis.takeIf { it > 0L }
                    ?: legacyHaulTs.takeIf { it > 0L }
                    ?: 0L
                val applyDefaultMask = !hasAppliedInitialMaskDefault && prefs.securityConfig.maskBalanceByDefault
                hasAppliedInitialMaskDefault = true
                _uiState.update { current ->
                    val shouldLock = prefs.securityConfig.isPinEnabled && !isSessionAuthenticated
                    val resolvedMask = if (applyDefaultMask) true else prefs.securityConfig.isMaskBalance
                    current.copy(
                        themeMode = prefs.themeMode,
                        isDarkMode = prefs.isDarkMode,
                        completedGuides = prefs.completedGuides,
                        hasCompletedOnboarding = prefs.hasCompletedOnboarding,
                        isHighContrast = prefs.isHighContrast,
                        goldPricePerGram = prefs.goldPricePerGram,
                        goldPriceLastUpdatedMillis = prefs.goldPriceLastUpdated,
                        selectedHijriOffset = prefs.selectedHijriOffset,
                        userNameKasMukmin = prefs.userNameKasMukmin,
                        startDayOfMonth = prefs.startDayOfMonth,
                        initialLedgerDate = prefs.initialLedgerDate,
                        fiscalCycleType = prefs.fiscalCycleType,
                        initialLedgerBalance = prefs.initialLedgerBalance,
                        fiscalYearStartMonth = prefs.fiscalYearStartMonth,
                        primaryCurrencySymbol = prefs.primaryCurrencySymbol,
                        defaultInfaqRate = prefs.defaultInfaqRate,
                        isAutoDeductInfaqEnabled = prefs.isAutoDeductInfaqEnabled,
                        vaultMonthlyTarget = prefs.vaultMonthlyTarget,
                        sedekahSubuhTargetDays = prefs.sedekahSubuhTargetDays,
                        israfWarningThresholdPercent = prefs.israfWarningThresholdPercent,
                        isStrictBudgetEnforced = prefs.isStrictBudgetEnforced,
                        isDeficitProtectionEnabled = prefs.isDeficitProtectionEnabled,
                        autoExecuteRecurringEnabled = prefs.autoExecuteRecurringEnabled,
                        notifyOnRecurringDue = prefs.notifyOnRecurringDue,
                        showDailyHadith = prefs.showDailyHadith,
                        showQuickTutorial = prefs.showQuickTutorial,
                        selectedGoalMode = prefs.selectedGoalMode,
                        uiScaleMode = prefs.uiScaleMode,
                        uiScaleFactor = prefs.uiScaleFactor,
                        lastBackupTimeMillis = prefs.lastBackupTimeMillis,
                        isBackupNudgeDismissed = prefs.isBackupNudgeDismissed,
                        appDisplayMode = prefs.appDisplayMode,
                        isShakeFeedbackEnabled = prefs.isShakeFeedbackEnabled,
                        featureVisibilityConfig = prefs.featureVisibilityConfig,
                        infaqVaultReminderConfig = prefs.infaqVaultReminderConfig,
                        notificationConfig = prefs.notificationConfig,
                        autoCloudBackupEnabled = prefs.autoCloudBackupEnabled,
                        pdfEditorialConfig = prefs.pdfEditorialConfig,
                        purifiedAuditEntryIds = prefs.purifiedAuditEntryIds,
                        haulStartDate = effectiveHaulTs.takeIf { it > 0L } ?: current.haulStartDate,
                        zakatMaal = if (effectiveHaulTs > 0L && current.zakatMaal.haulStartDateMillis <= 0L) {
                            current.zakatMaal.copy(haulStartDateMillis = effectiveHaulTs)
                        } else {
                            current.zakatMaal
                        },
                        securityConfig = current.securityConfig.copy(
                            isPinEnabled = prefs.securityConfig.isPinEnabled,
                            pinHash = prefs.securityConfig.pinHash,
                            isBiometricEnabled = prefs.securityConfig.isBiometricEnabled,
                            isMaskBalance = resolvedMask,
                            maskBalanceByDefault = prefs.securityConfig.maskBalanceByDefault,
                            isScreenshotProtected = prefs.securityConfig.isScreenshotProtected,
                            securityQuestion = prefs.securityConfig.securityQuestion,
                            securityAnswerHash = prefs.securityConfig.securityAnswerHash,
                            autoLockInterval = prefs.securityConfig.autoLockInterval,
                            isAppLocked = shouldLock
                        )
                    )
                }
                val isPinLocked = prefs.securityConfig.isPinEnabled && !isSessionAuthenticated
                com.example.ui.widget.AmanahWidgetRefresher.syncLockStateAndRefresh(
                    context = context.applicationContext,
                    isPinEnabled = prefs.securityConfig.isPinEnabled,
                    isAppLocked = isPinLocked
                )
                if (prefs.infaqVaultReminderConfig != lastScheduledInfaqConfig) {
                    lastScheduledInfaqConfig = prefs.infaqVaultReminderConfig
                    InfaqVaultReminderWorker.scheduleOrUpdate(
                        context.applicationContext,
                        prefs.infaqVaultReminderConfig
                    )
                }
                if (prefs.notificationConfig != lastScheduledNotificationConfig) {
                    lastScheduledNotificationConfig = prefs.notificationConfig
                    AmanahReminderWorker.scheduleFromConfig(
                        context.applicationContext,
                        prefs.notificationConfig
                    )
                }
            }
        }

        viewModelScope.launch {
            db.rezekiNonTunaiDao().getAllRezekiFlow()
                .map { entities -> entities.map { EntityMappers.toDomain(it) } }
                .flowOn(Dispatchers.Default)
                .collect { domainList ->
                    _uiState.update { current ->
                        if (current.rezekiNonTunaiList != domainList) {
                            current.copy(rezekiNonTunaiList = domainList)
                        } else {
                            current
                        }
                    }
                }
        }

        // Load initial data from Room in parallel on Dispatchers.IO and apply a single batched state update
        viewModelScope.launch {
            try {
                data class StartupRoomBundle(
                    val isCleared: Boolean,
                    val useDummyFallback: Boolean,
                    val entries: List<com.example.core.accounting.JournalEntry>?,
                    val wallets: List<com.example.core.wallet.WalletAccount>?,
                    val walletsToPersist: List<com.example.core.wallet.WalletAccount>,
                    val goals: List<com.example.core.ibadah.IbadahGoal>?,
                    val qardh: List<com.example.core.qardh.QardhRecord>?,
                    val budgets: List<com.example.core.budget.BudgetAllocation>?,
                    val sedekah: com.example.core.infaq.SedekahSubuhState?,
                    val recurring: List<com.example.core.scheduler.RecurringTransaction>?,
                    val distributions: List<com.example.core.infaq.InfaqDistributionRecord>?,
                    val rules: List<com.example.core.infaq.InfaqRule>,
                    val shariahConfig: ShariahRulesConfig,
                    val shariahRulings: List<com.example.core.shariah.ShariahRuling>,
                    val zakatProfesi: com.example.core.zakat.ZakatProfesiCalculation?,
                    val zakatRikaz: com.example.core.zakat.ZakatRikazCalculation?,
                    val zakatPerniagaan: com.example.core.zakat.ZakatPerniagaanCalculation?,
                    val zakatFitrah: com.example.core.zakat.ZakatFitrahFamilyCalculation?,
                    val zakatMaalJson: String?,
                    val zakatReserveAutoConfig: com.example.core.zakat.ZakatReserveAutoConfig,
                    val zakatCommodities: com.example.core.zakat.ZakatCommoditiesState,
                    val customExtraAccounts: List<Account>,
                    val disabledExpenseIds: Set<String>?,
                    val walletMutations: List<WalletMutationRecord>?,
                    val ibadahDeposits: List<IbadahDepositRecord>?,
                    val walletCurrencyConfig: com.example.core.wallet.WalletCurrencyConfig
                )

                val bundle = withContext(Dispatchers.IO) {
                    coroutineScope {
                        val isClearedDef = async {
                            db.settingsDao().getSettingByKey("user_has_cleared_dummy_data")?.value == "true"
                        }
                        val dummyVersionDef = async {
                            db.settingsDao().getSettingByKey("dummy_data_version")?.value
                        }
                        val existingEntriesDef = async {
                            db.journalDao().getAllEntries()
                        }
                        val chartInsertDef = async {
                            val chartAccounts = DoubleEntryMappers.defaultChartOfAccounts()
                            db.doubleEntryLedgerDao().insertAccountsIfMissing(
                                chartAccounts.map { DoubleEntryMappers.toEntity(it) }
                            )
                        }

                        val isCleared = isClearedDef.await()
                        val dummyVersion = dummyVersionDef.await()
                        val existingEntries = existingEntriesDef.await()
                        chartInsertDef.await()

                        val hasUserEntries = existingEntries.any { !it.id.startsWith("j_sample_") }
                        val shouldResetDummy = !isCleared &&
                            dummyVersion != "v4_multi_wallet_isolated" &&
                            !hasUserEntries &&
                            existingEntries.isNotEmpty()

                        if (shouldResetDummy) {
                            db.budgetDao().clearAll()
                            db.journalDao().clearAll()
                            db.doubleEntryLedgerDao().clearTransactionsAndEntries()
                            db.walletDao().clearAll()
                            val freshEntries = AmanahDummyDataGenerator.getSampleJournalEntries()
                            val freshBudgets = AmanahDummyDataGenerator.getSampleBudgets()
                            val freshWallets = AmanahDummyDataGenerator.getSampleWallets()
                            db.journalDao().insertAll(freshEntries.map { EntityMappers.toEntity(it) })
                            db.doubleEntryLedgerDao().mirrorJournalEntries(freshEntries)
                            db.budgetDao().insertAll(freshBudgets.map { EntityMappers.toEntity(it) })
                            db.walletDao().insertAll(freshWallets.map { EntityMappers.toEntity(it) })
                            db.settingsDao().insertOrUpdate(SettingsEntity("dummy_data_version", "v4_multi_wallet_isolated"))

                            val goalsDef = async { db.ibadahGoalDao().getAllGoals().map { EntityMappers.toDomain(it) } }
                            val qardhDef = async { db.qardhDao().getAllRecords().map { EntityMappers.toDomain(it) } }
                            val sedekahDef = async { repository?.getSedekahSubuh() }
                            val recurringDef = async { db.recurringTransactionDao().getAll().map { EntityMappers.toDomain(it) } }
                            val distDef = async { db.infaqDistributionDao().getAll().map { EntityMappers.toDomain(it) } }
                            val rulesDef = async {
                                var r = db.infaqRuleDao().getAll().map { EntityMappers.toDomain(it) }
                                if (r.isEmpty()) {
                                    db.infaqRuleDao().insertAll(AmanahLedgerViewModel.DEFAULT_INFAQ_RULES.map { EntityMappers.toEntity(it) })
                                    r = AmanahLedgerViewModel.DEFAULT_INFAQ_RULES
                                }
                                r
                            }
                            val shariahCfgDef = async { repository?.getShariahConfig() ?: ShariahRulesConfig() }
                            val rulingsDef = async {
                                var r = repository?.getAllShariahRulings() ?: emptyList()
                                if (r.isEmpty()) {
                                    val defaults = ShariahDefaultRulings.defaults
                                    for (item in defaults) repository?.saveShariahRuling(item)
                                    r = defaults
                                }
                                r
                            }
                            val profesiDef = async { repository?.getCustomSetting("zakat_hub_profesi") }
                            val rikazDef = async { repository?.getCustomSetting("zakat_hub_rikaz") }
                            val perniagaanDef = async { repository?.getCustomSetting("zakat_hub_perniagaan") }
                            val fitrahDef = async { repository?.getCustomSetting("zakat_hub_fitrah") }
                            val maalDef = async { repository?.getCustomSetting("zakat_hub_maal") }
                            val zakatReserveCfgDef = async { repository?.getCustomSetting("zakat_reserve_auto_config") }
                            val zakatCommoditiesDef = async { repository?.getCustomSetting("zakat_commodities_config") }
                            val customAssetDef = async { db.settingsDao().getSettingByKey("custom_asset_accounts")?.value }
                            val customExpDef = async { db.settingsDao().getSettingByKey("custom_expense_accounts")?.value }
                            val disabledExpDef = async { db.settingsDao().getSettingByKey("disabled_expense_account_ids")?.value }
                            val mutationsDef = async { db.settingsDao().getSettingByKey("wallet_mutations_json")?.value }
                            val depositsDef = async { db.settingsDao().getSettingByKey("ibadah_deposits_json")?.value }
                            val currencyDef = async { db.settingsDao().getSettingByKey("wallet_currency_rates_json")?.value }

                            val extraAccounts = parseCustomAccounts(customAssetDef.await(), AccountCategory.ASSET, false, "AmanahWallet") +
                                parseCustomAccounts(customExpDef.await(), AccountCategory.EXPENSE, true, "AmanahExpense")

                            StartupRoomBundle(
                                isCleared = false,
                                useDummyFallback = false,
                                entries = freshEntries,
                                wallets = freshWallets,
                                walletsToPersist = emptyList(),
                                goals = goalsDef.await(),
                                qardh = qardhDef.await(),
                                budgets = freshBudgets,
                                sedekah = sedekahDef.await(),
                                recurring = recurringDef.await(),
                                distributions = distDef.await(),
                                rules = rulesDef.await(),
                                shariahConfig = shariahCfgDef.await(),
                                shariahRulings = rulingsDef.await(),
                                zakatProfesi = profesiDef.await()?.takeIf { it.isNotBlank() }?.let { ZakatStateSerializer.deserializeZakatProfesi(it) },
                                zakatRikaz = rikazDef.await()?.takeIf { it.isNotBlank() }?.let { ZakatStateSerializer.deserializeZakatRikaz(it) },
                                zakatPerniagaan = perniagaanDef.await()?.takeIf { it.isNotBlank() }?.let { ZakatStateSerializer.deserializeZakatPerniagaan(it) },
                                zakatFitrah = fitrahDef.await()?.takeIf { it.isNotBlank() }?.let { ZakatStateSerializer.deserializeZakatFitrah(it) },
                                zakatMaalJson = maalDef.await(),
                                zakatReserveAutoConfig = com.example.core.zakat.ZakatReserveAutoConfig.fromJson(zakatReserveCfgDef.await()),
                                zakatCommodities = com.example.core.zakat.ZakatCommoditiesState.fromJson(zakatCommoditiesDef.await()),
                                customExtraAccounts = extraAccounts,
                                disabledExpenseIds = parseDisabledExpenseIds(disabledExpDef.await()),
                                walletMutations = parseWalletMutations(mutationsDef.await()),
                                ibadahDeposits = parseIbadahDeposits(depositsDef.await()),
                                walletCurrencyConfig = com.example.core.wallet.WalletCurrencyConfig.fromJson(currencyDef.await())
                            )
                        } else {
                            if (hasUserEntries && dummyVersion != "v4_multi_wallet_isolated") {
                                db.settingsDao().insertOrUpdate(SettingsEntity("dummy_data_version", "v4_multi_wallet_isolated"))
                            }

                            val entriesDef = async {
                                val list = existingEntries.map { EntityMappers.toDomain(it) }
                                if (list.isNotEmpty() && db.doubleEntryLedgerDao().getTransactionsCount() == 0) {
                                    db.doubleEntryLedgerDao().mirrorJournalEntries(list)
                                }
                                list
                            }
                            val walletsDef = async { db.walletDao().getAllWallets().map { EntityMappers.toDomain(it) } }
                            val goalsDef = async { db.ibadahGoalDao().getAllGoals().map { EntityMappers.toDomain(it) } }
                            val qardhDef = async { db.qardhDao().getAllRecords().map { EntityMappers.toDomain(it) } }
                            val budgetsDef = async { db.budgetDao().getAllBudgets().map { EntityMappers.toDomain(it) } }
                            val sedekahDef = async { repository?.getSedekahSubuh() }
                            val recurringDef = async { db.recurringTransactionDao().getAll().map { EntityMappers.toDomain(it) } }
                            val distDef = async { db.infaqDistributionDao().getAll().map { EntityMappers.toDomain(it) } }
                            val rulesDef = async {
                                var r = db.infaqRuleDao().getAll().map { EntityMappers.toDomain(it) }
                                if (r.isEmpty() && !isCleared) {
                                    db.infaqRuleDao().insertAll(AmanahLedgerViewModel.DEFAULT_INFAQ_RULES.map { EntityMappers.toEntity(it) })
                                    r = AmanahLedgerViewModel.DEFAULT_INFAQ_RULES
                                }
                                r
                            }
                            val shariahCfgDef = async { repository?.getShariahConfig() ?: ShariahRulesConfig() }
                            val rulingsDef = async {
                                var r = repository?.getAllShariahRulings() ?: emptyList()
                                if (r.isEmpty()) {
                                    val defaults = ShariahDefaultRulings.defaults
                                    for (item in defaults) repository?.saveShariahRuling(item)
                                    r = defaults
                                }
                                r
                            }
                            val profesiDef = async { repository?.getCustomSetting("zakat_hub_profesi") }
                            val rikazDef = async { repository?.getCustomSetting("zakat_hub_rikaz") }
                            val perniagaanDef = async { repository?.getCustomSetting("zakat_hub_perniagaan") }
                            val fitrahDef = async { repository?.getCustomSetting("zakat_hub_fitrah") }
                            val maalDef = async { repository?.getCustomSetting("zakat_hub_maal") }
                            val zakatReserveCfgDef = async { repository?.getCustomSetting("zakat_reserve_auto_config") }
                            val zakatCommoditiesDef = async { repository?.getCustomSetting("zakat_commodities_config") }
                            val customAssetDef = async { db.settingsDao().getSettingByKey("custom_asset_accounts")?.value }
                            val customExpDef = async { db.settingsDao().getSettingByKey("custom_expense_accounts")?.value }
                            val disabledExpDef = async { db.settingsDao().getSettingByKey("disabled_expense_account_ids")?.value }
                            val mutationsDef = async { db.settingsDao().getSettingByKey("wallet_mutations_json")?.value }
                            val depositsDef = async { db.settingsDao().getSettingByKey("ibadah_deposits_json")?.value }
                            val currencyDef = async { db.settingsDao().getSettingByKey("wallet_currency_rates_json")?.value }

                            val localEntries = entriesDef.await()
                            val rawLocalWallets = walletsDef.await()
                            val walletsToFix = mutableListOf<com.example.core.wallet.WalletAccount>()
                            val localWallets = rawLocalWallets.map { w ->
                                if (w.type == WalletType.E_WALLET && (w.linkedAccountId == "acc_cash" || w.linkedAccountId == "acc_bank")) {
                                    val fixed = w.copy(linkedAccountId = "acc_ewallet")
                                    walletsToFix.add(fixed)
                                    fixed
                                } else if (w.type == WalletType.OTHER && w.linkedAccountId == "acc_cash") {
                                    val fixed = w.copy(linkedAccountId = "acc_other_asset")
                                    walletsToFix.add(fixed)
                                    fixed
                                } else {
                                    w
                                }
                            }
                            val localGoals = goalsDef.await()
                            val localQardh = qardhDef.await()
                            val localBudgets = budgetsDef.await()
                            val localSedekah = sedekahDef.await()
                            val localRecurring = recurringDef.await()
                            val localDistributions = distDef.await()
                            val localRules = rulesDef.await()

                            val hasAnyRoomData = localEntries.isNotEmpty() ||
                                localWallets.isNotEmpty() ||
                                localRecurring.isNotEmpty() ||
                                localDistributions.isNotEmpty()

                            if (!isCleared && !hasAnyRoomData) {
                                seedDummyDataToRoom(db)
                                db.settingsDao().insertOrUpdate(SettingsEntity("dummy_data_version", "v4_multi_wallet_isolated"))
                            }

                            val extraAccounts = parseCustomAccounts(customAssetDef.await(), AccountCategory.ASSET, false, "AmanahWallet") +
                                parseCustomAccounts(customExpDef.await(), AccountCategory.EXPENSE, true, "AmanahExpense")

                            StartupRoomBundle(
                                isCleared = isCleared,
                                useDummyFallback = !isCleared && !hasAnyRoomData,
                                entries = if (isCleared || hasAnyRoomData) localEntries else null,
                                wallets = if (isCleared || hasAnyRoomData) localWallets else null,
                                walletsToPersist = walletsToFix,
                                goals = if (isCleared || hasAnyRoomData) localGoals else null,
                                qardh = if (isCleared || hasAnyRoomData) localQardh else null,
                                budgets = if (isCleared || hasAnyRoomData) localBudgets else null,
                                sedekah = localSedekah,
                                recurring = if (isCleared || hasAnyRoomData) localRecurring else null,
                                distributions = if (isCleared || hasAnyRoomData) localDistributions else null,
                                rules = localRules,
                                shariahConfig = shariahCfgDef.await(),
                                shariahRulings = rulingsDef.await(),
                                zakatProfesi = profesiDef.await()?.takeIf { it.isNotBlank() }?.let { ZakatStateSerializer.deserializeZakatProfesi(it) },
                                zakatRikaz = rikazDef.await()?.takeIf { it.isNotBlank() }?.let { ZakatStateSerializer.deserializeZakatRikaz(it) },
                                zakatPerniagaan = perniagaanDef.await()?.takeIf { it.isNotBlank() }?.let { ZakatStateSerializer.deserializeZakatPerniagaan(it) },
                                zakatFitrah = fitrahDef.await()?.takeIf { it.isNotBlank() }?.let { ZakatStateSerializer.deserializeZakatFitrah(it) },
                                zakatMaalJson = maalDef.await(),
                                zakatReserveAutoConfig = com.example.core.zakat.ZakatReserveAutoConfig.fromJson(zakatReserveCfgDef.await()),
                                zakatCommodities = com.example.core.zakat.ZakatCommoditiesState.fromJson(zakatCommoditiesDef.await()),
                                customExtraAccounts = extraAccounts,
                                disabledExpenseIds = parseDisabledExpenseIds(disabledExpDef.await()),
                                walletMutations = parseWalletMutations(mutationsDef.await()),
                                ibadahDeposits = parseIbadahDeposits(depositsDef.await()),
                                walletCurrencyConfig = com.example.core.wallet.WalletCurrencyConfig.fromJson(currencyDef.await())
                            )
                        }
                    }
                }

                bundle.walletsToPersist.forEach { persistWalletAsync(it) }

                // Single batched state update to avoid cascading startup recompositions
                _uiState.update { current ->
                    val mergedAccounts = if (bundle.customExtraAccounts.isNotEmpty()) {
                        val existingIds = current.accounts.map { it.id }.toSet()
                        current.accounts + bundle.customExtraAccounts.filterNot { it.id in existingIds }
                    } else {
                        current.accounts
                    }

                    val nextSedekah = when {
                        bundle.isCleared -> bundle.sedekah ?: SedekahSubuhStreakEngine.calculateStreak(emptyMap())
                        else -> bundle.sedekah ?: current.sedekahSubuhState
                    }

                    val nextZakatMaal = if (!bundle.zakatMaalJson.isNullOrBlank()) {
                        ZakatStateSerializer.deserializeZakatMaal(bundle.zakatMaalJson, current.zakatMaal)
                    } else {
                        current.zakatMaal
                    }

                    current.copy(
                        accounts = mergedAccounts,
                        journalEntries = bundle.entries ?: current.journalEntries,
                        wallets = if (bundle.isCleared) (bundle.wallets ?: emptyList()) else (bundle.wallets?.takeIf { it.isNotEmpty() } ?: current.wallets),
                        ibadahGoals = if (bundle.isCleared) (bundle.goals ?: emptyList()) else (bundle.goals?.takeIf { it.isNotEmpty() } ?: current.ibadahGoals),
                        qardhRecords = if (bundle.isCleared) (bundle.qardh ?: emptyList()) else (bundle.qardh?.takeIf { it.isNotEmpty() } ?: current.qardhRecords),
                        budgets = if (bundle.isCleared) (bundle.budgets ?: emptyList()) else (bundle.budgets?.takeIf { it.isNotEmpty() } ?: current.budgets),
                        recurringTransactions = if (bundle.isCleared) (bundle.recurring ?: emptyList()) else (bundle.recurring?.takeIf { it.isNotEmpty() } ?: current.recurringTransactions),
                        infaqDistributions = if (bundle.isCleared) (bundle.distributions ?: emptyList()) else (bundle.distributions?.takeIf { it.isNotEmpty() } ?: current.infaqDistributions),
                        rules = if (bundle.rules.isNotEmpty()) bundle.rules else current.rules,
                        sedekahSubuhState = nextSedekah,
                        shariahConfig = bundle.shariahConfig,
                        shariahRulings = bundle.shariahRulings,
                        zakatProfesi = bundle.zakatProfesi ?: current.zakatProfesi,
                        zakatRikaz = bundle.zakatRikaz ?: current.zakatRikaz,
                        zakatPerniagaan = bundle.zakatPerniagaan ?: current.zakatPerniagaan,
                        zakatFitrah = bundle.zakatFitrah ?: current.zakatFitrah,
                        zakatMaal = nextZakatMaal,
                        zakatReserveAutoConfig = bundle.zakatReserveAutoConfig,
                        zakatCommodities = bundle.zakatCommodities,
                        disabledExpenseAccountIds = bundle.disabledExpenseIds ?: current.disabledExpenseAccountIds,
                        walletMutations = bundle.walletMutations ?: current.walletMutations,
                        ibadahDeposits = bundle.ibadahDeposits ?: current.ibadahDeposits,
                        walletCurrencyConfig = bundle.walletCurrencyConfig
                    )
                }
                hasFinishedStartupLoad = true

                if (!hasProcessedStartupRecurring) {
                    hasProcessedStartupRecurring = true
                    if (_uiState.value.autoExecuteRecurringEnabled) {
                        processAllDueRecurringTransactions()
                    }
                }

                viewModelScope.launch {
                    db.journalDao().getAllEntriesFlow()
                        .map { entities -> entities.map { EntityMappers.toDomain(it) } }
                        .flowOn(Dispatchers.Default)
                        .collect { domainList ->
                            _uiState.update { current ->
                                if (current.journalEntries != domainList) {
                                    current.copy(journalEntries = domainList)
                                } else {
                                    current
                                }
                            }
                        }
                }
                viewModelScope.launch {
                    db.infaqDistributionDao().getAllFlow()
                        .map { entities -> entities.map { EntityMappers.toDomain(it) } }
                        .flowOn(Dispatchers.Default)
                        .collect { domainList ->
                            _uiState.update { current ->
                                if (current.infaqDistributions != domainList) {
                                    current.copy(infaqDistributions = domainList)
                                } else {
                                    current
                                }
                            }
                        }
                }
                viewModelScope.launch {
                    repo.getSedekahSubuhFlow()
                        .collect { latestSedekah ->
                            if (latestSedekah != null) {
                                _uiState.update { current ->
                                    if (current.sedekahSubuhState != latestSedekah) {
                                        current.copy(sedekahSubuhState = latestSedekah)
                                    } else {
                                        current
                                    }
                                }
                            }
                        }
                }

                com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(context.applicationContext)
                AppDebugLogger.i("RoomDatabase", "Inisialisasi data Room selesai. Mode audit syariah siap.")

                withContext(Dispatchers.IO) {
                    try {
                        val activePaths = _uiState.value.journalEntries
                            .mapNotNull { it.receiptAttachment?.imagePath }
                            .toSet()
                        ReceiptImageStorage.cleanupTemporaryCameraCache(context.applicationContext)
                        ReceiptImageStorage.cleanupOrphanReceiptImages(context.applicationContext, activePaths)
                    } catch (e: Exception) {
                        AppDebugLogger.w("AmanahVM", "Gagal pembersihan cache struk: ${e.message}")
                    }
                }
            } catch (e: Exception) {
                Log.e("AmanahVM", "Room init load: ${e.message}")
                AppDebugLogger.logHandledError("RoomDatabase", "Gagal memuat data awal Room DB: ${e.message}", e)
            }
        }
    }
}

private fun parseCustomAccounts(
    json: String?,
    category: AccountCategory,
    isCustom: Boolean,
    logTag: String
): List<Account> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        val jsonArr = JSONArray(json)
        buildList(jsonArr.length()) {
            for (i in 0 until jsonArr.length()) {
                val obj = jsonArr.getJSONObject(i)
                add(
                    Account(
                        id = obj.getString("id"),
                        code = obj.getString("code"),
                        name = obj.getString("name"),
                        category = category,
                        description = obj.optString("description", ""),
                        isCustom = isCustom
                    )
                )
            }
        }
    } catch (e: Exception) {
        AppDebugLogger.w(logTag, "Gagal membaca akun kustom: ${e.message}")
        emptyList()
    }
}

private fun parseDisabledExpenseIds(json: String?): Set<String>? {
    if (json.isNullOrBlank()) return null
    return try {
        val jsonArr = JSONArray(json)
        buildSet(jsonArr.length()) {
            for (i in 0 until jsonArr.length()) {
                add(jsonArr.getString(i))
            }
        }
    } catch (e: Exception) {
        AppDebugLogger.w("AmanahExpense", "Gagal membaca kategori pengeluaran nonaktif: ${e.message}")
        null
    }
}

private fun parseWalletMutations(json: String?): List<WalletMutationRecord>? {
    if (json.isNullOrBlank()) return null
    return try {
        val jsonArr = JSONArray(json)
        buildList(jsonArr.length()) {
            for (i in 0 until jsonArr.length()) {
                val obj = jsonArr.getJSONObject(i)
                val ts = obj.optLong("timestampMillis", System.currentTimeMillis())
                add(
                    WalletMutationRecord(
                        id = obj.getString("id"),
                        fromWalletId = obj.getString("fromWalletId"),
                        toWalletId = obj.getString("toWalletId"),
                        amount = obj.getDouble("amount"),
                        adminFee = obj.optDouble("adminFee", 0.0),
                        note = obj.optString("note", ""),
                        timestampMillis = ts,
                        date = Date(ts),
                        transactionId = obj.optString("transactionId", ""),
                        linkedJournalEntryId = obj.optString("linkedJournalEntryId", "")
                    )
                )
            }
        }
    } catch (e: Exception) {
        AppDebugLogger.w("AmanahWallet", "Gagal membaca riwayat mutasi kantong: ${e.message}")
        null
    }
}

private fun parseIbadahDeposits(json: String?): List<IbadahDepositRecord>? {
    if (json.isNullOrBlank()) return null
    return try {
        val jsonArr = JSONArray(json)
        buildList(jsonArr.length()) {
            for (i in 0 until jsonArr.length()) {
                val obj = jsonArr.getJSONObject(i)
                val ts = obj.optLong("depositDateMillis", System.currentTimeMillis())
                val srcWallet = obj.optString("sourceWalletId", obj.optString("fromWalletId", "acc_bank"))
                val depNotes = obj.optString("notes", "")
                add(
                    IbadahDepositRecord(
                        id = obj.getString("id"),
                        goalId = obj.getString("goalId"),
                        amount = obj.getDouble("amount"),
                        sourceWalletId = srcWallet,
                        fromWalletId = obj.optString("fromWalletId", srcWallet),
                        depositDate = Date(ts),
                        dateMillis = ts,
                        notes = depNotes,
                        note = depNotes
                    )
                )
            }
        }
    } catch (e: Exception) {
        AppDebugLogger.w("AmanahIbadah", "Gagal membaca riwayat setoran ibadah: ${e.message}")
        null
    }
}

internal suspend fun AmanahLedgerViewModel.seedDummyDataToRoomInternal(db: AmanahDatabase) {
    withContext(Dispatchers.IO) {
        try {
            val dummyEntries = AmanahDummyDataGenerator.getSampleJournalEntries()
            val dummyWallets = AmanahDummyDataGenerator.getSampleWallets()
            val dummyBudgets = AmanahDummyDataGenerator.getSampleBudgets()
            val dummyGoals = AmanahDummyDataGenerator.getSampleIbadahGoals()
            val dummyQardh = AmanahDummyDataGenerator.getSampleQardhRecords()
            val dummySedekah = AmanahDummyDataGenerator.getSampleSedekahSubuhState()
            val dummyRecurring = AmanahDummyDataGenerator.getSampleRecurringTransactions()
            val dummyDistributions = AmanahDummyDataGenerator.getSampleInfaqDistributions()

            db.doubleEntryLedgerDao().insertAccountsIfMissing(
                DoubleEntryMappers.defaultChartOfAccounts()
                    .map { DoubleEntryMappers.toEntity(it) }
            )
            db.journalDao().insertAll(dummyEntries.map { EntityMappers.toEntity(it) })
            db.doubleEntryLedgerDao().mirrorJournalEntries(dummyEntries)
            db.walletDao().insertAll(dummyWallets.map { EntityMappers.toEntity(it) })
            db.budgetDao().insertAll(dummyBudgets.map { EntityMappers.toEntity(it) })
            db.ibadahGoalDao().insertAll(dummyGoals.map { EntityMappers.toEntity(it) })
            db.qardhDao().insertAll(dummyQardh.map { EntityMappers.toEntity(it) })
            db.recurringTransactionDao().insertAll(dummyRecurring.map { EntityMappers.toEntity(it) })
            db.infaqDistributionDao().insertAll(dummyDistributions.map { EntityMappers.toEntity(it) })
            if (db.infaqRuleDao().getAll().isEmpty()) {
                db.infaqRuleDao().insertAll(AmanahLedgerViewModel.DEFAULT_INFAQ_RULES.map { EntityMappers.toEntity(it) })
            }
            repository?.saveSedekahSubuh(dummySedekah)
            db.settingsDao().insertOrUpdate(SettingsEntity("dummy_data_version", "v4_multi_wallet_isolated"))
        } catch (e: Exception) {
            Log.e("AmanahVM", "Error seeding dummy data to Room: ${e.message}")
        }
    }
}
