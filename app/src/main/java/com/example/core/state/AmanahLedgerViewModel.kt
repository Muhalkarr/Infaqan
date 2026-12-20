package com.example.core.state

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.ExpenseCategoryPreset
import com.example.core.accounting.FiscalCycleType
import com.example.core.accounting.JournalEntry
import com.example.core.auth.AmanahAuthManager
import com.example.core.auth.AmanahAuthState
import com.example.core.backup.RestoreResult
import com.example.core.budget.BudgetAllocation
import com.example.core.budget.BudgetCapSuggestion
import com.example.core.budget.FinancialGoalMode
import com.example.core.calendar.HijriDate
import com.example.core.database.AmanahDatabase
import com.example.core.database.EntityMappers
import com.example.core.database.SettingsEntity
import com.example.core.datastore.AppDisplayMode
import com.example.core.debug.AppDebugLogger
import com.example.core.directory.AmilInstitution
import com.example.core.feature.AppFeatureVisibilityConfig
import com.example.core.feature.FeaturePresetMode
import com.example.core.ibadah.IbadahDepositRecord
import com.example.core.ibadah.IbadahGoal
import com.example.core.infaq.AsnafCategory
import com.example.core.infaq.InfaqCalculationType
import com.example.core.infaq.InfaqRule
import com.example.core.infaq.InfaqVaultReminderConfig
import com.example.core.notification.AmanahNotificationConfig
import com.example.core.notification.NotificationCategoryType
import com.example.core.qardh.QardhRecord
import com.example.core.receipt.ReceiptAttachment
import com.example.core.report.PdfEditorialConfig
import com.example.core.report.PdfEditorialStyle
import com.example.core.repository.AmanahRepository
import com.example.core.rezeki.RezekiCategory
import com.example.core.rezeki.RezekiInfaqAction
import com.example.core.rezeki.RezekiNonTunaiRecord
import com.example.core.scheduler.RecurringTransaction
import com.example.core.security.AutoLockInterval
import com.example.core.shariah.ShariahRulesConfig
import com.example.core.shariah.ShariahRuling
import com.example.core.sync.FamilyLedgerManager
import com.example.core.sync.FirestoreSyncEngine
import com.example.core.sync.SyncState
import com.example.core.wallet.WalletAccount
import com.example.core.wallet.WalletMutationRecord
import com.example.core.zakat.ZakatFitrahFamilyCalculation
import com.example.core.zakat.ZakatMaalCalculation
import com.example.core.zakat.ZakatPerniagaanCalculation
import com.example.core.zakat.ZakatProfesiCalculation
import com.example.core.zakat.ZakatRikazCalculation
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.UiScaleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date

class AmanahLedgerViewModel : ViewModel() {
    internal val _uiState = MutableStateFlow(AmanahLedgerUiState())
    val uiState: StateFlow<AmanahLedgerUiState> = _uiState.asStateFlow()
    val appStateNotifier: AppStateNotifier = AppStateNotifier()

    private val _openFeedbackEvent = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val openFeedbackEvent: SharedFlow<Int> = _openFeedbackEvent.asSharedFlow()

    fun openFeedbackSheet(tab: Int = 0) {
        _openFeedbackEvent.tryEmit(tab)
    }

    private val _dashboardScrollToTopEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val dashboardScrollToTopEvent: SharedFlow<Unit> = _dashboardScrollToTopEvent.asSharedFlow()

    fun triggerDashboardScrollToTop() {
        _dashboardScrollToTopEvent.tryEmit(Unit)
    }

    // Interactive Guide State Tracking
    var activeGuideTopicIndex by mutableIntStateOf(0)
        private set
    var isGuideModeActive by mutableStateOf(false)
        private set
    var activeGuideTopicTitle by mutableStateOf("")
        private set

    fun setGuideTopic(index: Int, title: String = "") {
        activeGuideTopicIndex = index
        if (title.isNotEmpty()) activeGuideTopicTitle = title
    }

    fun deactivateGuideMode() {
        isGuideModeActive = false
    }

    fun completeOnboarding() {
        viewModelScope.launch { repository?.setOnboardingCompleted() }
    }

    fun markGuideTopicCompleted(title: String) {
        viewModelScope.launch { repository?.markGuideCompleted(title) }
    }

    fun activateGuideMode(topicIndex: Int, topicTitle: String) {
        activeGuideTopicIndex = topicIndex
        activeGuideTopicTitle = topicTitle
        isGuideModeActive = true
    }

    // Shared internal dependencies & state for modular *Operations.kt extensions
    internal var preHighContrastThemeMode: AppThemeMode? = null
    internal var lastBackgroundTimestamp: Long = 0L
    internal var isSessionAuthenticated: Boolean = false
    internal var hasAppliedInitialMaskDefault: Boolean = false
    internal var hasProcessedStartupRecurring: Boolean = false
    internal var hasFinishedStartupLoad: Boolean = false
    internal val APP_LOCK_GRACE_PERIOD_MILLIS = 8_000L

    internal val _transactionDraft = MutableStateFlow(TransactionDraftState())
    val transactionDraft: StateFlow<TransactionDraftState> = _transactionDraft.asStateFlow()

    internal var appContext: Context? = null
    internal var roomDatabase: AmanahDatabase? = null
    internal var syncEngine: FirestoreSyncEngine? = null
    internal var familyLedgerManager: FamilyLedgerManager? = null
    internal var authManager: AmanahAuthManager? = null
    internal var repository: AmanahRepository? = null
    internal var autoCloudBackupJob: Job? = null
    internal var lastScheduledInfaqConfig: InfaqVaultReminderConfig? = null
    internal var lastScheduledNotificationConfig: AmanahNotificationConfig? = null

    internal val _syncState = MutableStateFlow(SyncState())
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    internal val _authState = MutableStateFlow(AmanahAuthState())
    val authState: StateFlow<AmanahAuthState> = _authState.asStateFlow()

    init {
        initDefaultDataInternal()
    }

    fun initContextDependencies(context: Context) = initContextDependenciesInternal(context)

    internal suspend fun seedDummyDataToRoom(db: AmanahDatabase) = seedDummyDataToRoomInternal(db)

    // ==========================================
    // JURNAL & AKUN (LedgerJournalOperations.kt)
    // ==========================================

    fun recordIncome(
        grossAmount: Double,
        incomeAccountId: String,
        depositAccountId: String,
        customInfaqRate: Double,
        description: String,
        date: Date,
        receiptAttachment: ReceiptAttachment? = null
    ) = recordIncomeImpl(grossAmount, incomeAccountId, depositAccountId, customInfaqRate, description, date, receiptAttachment)

    fun updateIncome(
        entryId: String,
        grossAmount: Double,
        incomeAccountId: String,
        depositAccountId: String,
        customInfaqRate: Double,
        description: String,
        date: Date,
        receiptAttachment: ReceiptAttachment? = null
    ) = updateIncomeImpl(entryId, grossAmount, incomeAccountId, depositAccountId, customInfaqRate, description, date, receiptAttachment)

    fun recordExpense(
        amount: Double,
        expenseAccountId: String,
        fromAccountId: String,
        enableRoundUp: Boolean,
        roundUpStep: Double,
        description: String,
        date: Date,
        receiptAttachment: ReceiptAttachment? = null
    ) = recordExpenseImpl(amount, expenseAccountId, fromAccountId, enableRoundUp, roundUpStep, description, date, receiptAttachment)

    fun updateExpense(
        entryId: String,
        amount: Double,
        expenseAccountId: String,
        fromAccountId: String,
        enableRoundUp: Boolean,
        roundUpStep: Double,
        description: String,
        date: Date,
        receiptAttachment: ReceiptAttachment? = null
    ) = updateExpenseImpl(entryId, amount, expenseAccountId, fromAccountId, enableRoundUp, roundUpStep, description, date, receiptAttachment)

    fun updateSpecialJournalEntry(
        entryId: String,
        newAmount: Double,
        newDescription: String,
        newDate: Date,
        receiptAttachment: ReceiptAttachment? = null
    ) = updateSpecialJournalEntryImpl(entryId, newAmount, newDescription, newDate, receiptAttachment)

    fun recordSplitExpense(
        allocations: List<SplitCategoryAllocation>,
        fromAccountId: String,
        enableRoundUp: Boolean,
        roundUpStep: Double,
        description: String,
        date: Date,
        receiptAttachment: ReceiptAttachment? = null
    ) = recordSplitExpenseImpl(allocations, fromAccountId, enableRoundUp, roundUpStep, description, date, receiptAttachment)

    fun importBatchJournalEntries(entries: List<JournalEntry>): Int = importBatchJournalEntriesImpl(entries)

    fun deleteJournalEntry(entryId: String) = deleteJournalEntryImpl(entryId)
    fun deleteJournalEntryWithUndoSnapshot(entryId: String): DeletedJournalSnapshot? =
        deleteJournalEntryWithUndoSnapshotImpl(entryId)
    fun restoreDeletedJournalSnapshot(snapshot: DeletedJournalSnapshot) =
        restoreDeletedJournalSnapshotImpl(snapshot)
    fun getJournalEntry(entryId: String): JournalEntry? = getJournalEntryImpl(entryId)
    fun getPagedJournalEntries(limit: Int, offset: Int): Flow<List<JournalEntry>> = getPagedJournalEntriesImpl(limit, offset)
    suspend fun fetchPagedEntries(limit: Int, offset: Int): List<JournalEntry> = fetchPagedEntriesImpl(limit, offset)
    suspend fun getTotalEntriesCount(): Int = getTotalEntriesCountImpl()
    fun loadMoreTransactions(step: Int = 50) = loadMoreTransactionsImpl(step)
    fun updateTransactionDraft(draft: TransactionDraftState) = updateTransactionDraftImpl(draft)
    fun clearTransactionDraft() = clearTransactionDraftImpl()
    fun addNewAssetAccount(name: String, code: String = "", description: String = ""): String = addNewAssetAccountImpl(name, code, description)
    fun toggleExpenseCategoryVisibility(accountId: String) = toggleExpenseCategoryVisibilityImpl(accountId)
    fun setExpenseCategoryVisibility(accountId: String, isVisible: Boolean) = setExpenseCategoryVisibilityImpl(accountId, isVisible)
    fun applyExpenseCategoryPreset(preset: ExpenseCategoryPreset) = applyExpenseCategoryPresetImpl(preset)
    fun addNewExpenseAccount(name: String, description: String = ""): String = addNewExpenseAccountImpl(name, description)
    fun deleteCustomExpenseCategory(accountId: String) = deleteCustomExpenseCategoryImpl(accountId)
    fun resetExpenseCategoriesToDefault() = resetExpenseCategoriesToDefaultImpl()

    // ==========================================
    // INFAQ, ZAKAT, AUDIT & BUDGET (InfaqZakatVaultOperations.kt)
    // ==========================================

    fun disburseInfaq(
        amount: Double,
        fromAccountId: String,
        mustahiqDescription: String,
        date: Date = Date(),
        asnafCategory: AsnafCategory = AsnafCategory.UMUM,
        programName: String = "Penyaluran Infaq",
        notes: String = ""
    ) = disburseInfaqImpl(amount, fromAccountId, mustahiqDescription, date, asnafCategory, programName, notes)

    fun disburseInfaqWithDetails(
        amount: Double,
        fromAccountId: String,
        recipientName: String,
        asnafCategory: AsnafCategory = AsnafCategory.UMUM,
        programName: String = "Penyaluran Infaq Mandiri",
        notes: String = "",
        date: Date = Date(),
        explicitHijriDate: HijriDate? = null
    ) = disburseInfaqWithDetailsImpl(amount, fromAccountId, recipientName, asnafCategory, programName, notes, date, explicitHijriDate)

    fun updateInfaqDistributionRecord(
        recordId: String,
        amount: Double,
        fromAccountId: String,
        recipientName: String,
        asnafCategory: AsnafCategory,
        programName: String,
        notes: String,
        distributionDate: Date,
        explicitHijriDate: HijriDate? = null
    ) = updateInfaqDistributionRecordImpl(recordId, amount, fromAccountId, recipientName, asnafCategory, programName, notes, distributionDate, explicitHijriDate)

    fun deleteInfaqDistributionRecord(recordId: String) = deleteInfaqDistributionRecordImpl(recordId)

    fun disburseTathhirFund(
        amount: Double,
        publicPurpose: String,
        fromWalletId: String,
        notes: String = ""
    ) = disburseTathhirFundImpl(amount, publicPurpose, fromWalletId, notes)

    fun purifyFlaggedTransaction(
        entryId: String,
        amount: Double,
        publicPurpose: String,
        fromWalletId: String,
        notes: String = ""
    ) = purifyFlaggedTransactionImpl(entryId, amount, publicPurpose, fromWalletId, notes)

    fun markAuditEntryAsCleared(entryId: String, isPurification: Boolean = false) = markAuditEntryAsClearedImpl(entryId, isPurification)

    fun recordSedekahSubuh(
        amount: Double,
        note: String = "Sedekah Subuh Berkah Fajar",
        fromAccountId: String = "acc_cash",
        date: Date = Date()
    ) = recordSedekahSubuhImpl(amount, note, fromAccountId, date)

    fun recordRezekiNonTunai(
        title: String,
        giverName: String = "",
        category: RezekiCategory = RezekiCategory.FOOD_BEVERAGE,
        estimatedValue: Double,
        suggestedInfaqRate: Double = 0.05,
        notes: String = "",
        dateMillis: Long = System.currentTimeMillis(),
        infaqAction: RezekiInfaqAction = RezekiInfaqAction.ALLOCATE_TO_VAULT,
        targetWalletId: String? = null,
        customInfaqAmount: Double? = null,
        onSuccess: ((RezekiNonTunaiRecord) -> Unit)? = null
    ) = recordRezekiNonTunaiImpl(title, giverName, category, estimatedValue, suggestedInfaqRate, notes, dateMillis, infaqAction, targetWalletId, customInfaqAmount, onSuccess)

    fun deleteRezekiNonTunai(id: String) = deleteRezekiNonTunaiImpl(id)

    fun updateRezekiNonTunai(
        id: String,
        title: String,
        giverName: String,
        category: RezekiCategory,
        estimatedValue: Double,
        suggestedInfaqRate: Double = 0.05,
        notes: String = "",
        dateMillis: Long = System.currentTimeMillis(),
        onSuccess: (() -> Unit)? = null
    ) = updateRezekiNonTunaiImpl(id, title, giverName, category, estimatedValue, suggestedInfaqRate, notes, dateMillis, onSuccess)

    fun tunaikanInfaqSyukur(
        rezekiId: String,
        walletId: String,
        infaqAmount: Double,
        note: String = "",
        isAllocateToVault: Boolean = false
    ) = tunaikanInfaqSyukurImpl(rezekiId, walletId, infaqAmount, note, isAllocateToVault)

    fun setFinancialGoalMode(mode: FinancialGoalMode) = setFinancialGoalModeImpl(mode)
    fun applyBudgetCapSuggestions(suggestions: List<BudgetCapSuggestion>) = applyBudgetCapSuggestionsImpl(suggestions)
    fun applySingleBudgetCapSuggestion(suggestion: BudgetCapSuggestion) = applySingleBudgetCapSuggestionImpl(suggestion)
    fun setBudget(
        accountId: String,
        categoryName: String,
        monthlyLimit: Double,
        alertThresholdPercent: Double = 0.8,
        iconKey: String = "shopping"
    ) = setBudgetImpl(accountId, categoryName, monthlyLimit, alertThresholdPercent, iconKey)

    fun deleteBudget(budgetId: String) = deleteBudgetImpl(budgetId)
    fun addRule(rule: InfaqRule) = addRuleImpl(rule)
    fun deleteRule(id: String) = deleteRuleImpl(id)
    fun updateRule(rule: InfaqRule) = updateRuleImpl(rule)
    fun addRecurringTransaction(recurring: RecurringTransaction) = addRecurringTransactionImpl(recurring)
    fun updateRecurringTransaction(recurring: RecurringTransaction) = updateRecurringTransactionImpl(recurring)
    fun deleteRecurringTransaction(id: String) = deleteRecurringTransactionImpl(id)
    fun toggleRecurringTransaction(id: String) = toggleRecurringTransactionImpl(id)
    fun executeRecurringTransaction(id: String, date: Date = Date()): Pair<Boolean, Double> = executeRecurringTransactionImpl(id, date)
    fun processAllDueRecurringTransactions(): Int = processAllDueRecurringTransactionsImpl()
    fun updateGoldPrice(newPrice: Double) = updateGoldPriceImpl(newPrice)
    fun updateGoldPriceWithMetadata(
        newPrice: Double,
        source: String = "Antam / Standar BAZNAS",
        timestampMillis: Long = System.currentTimeMillis()
    ) = updateGoldPriceWithMetadataImpl(newPrice, source, timestampMillis)

    fun updateZakatProfesi(calc: ZakatProfesiCalculation) = updateZakatProfesiImpl(calc)
    fun updateZakatRikaz(calc: ZakatRikazCalculation) = updateZakatRikazImpl(calc)
    fun updateZakatPerniagaan(calc: ZakatPerniagaanCalculation) = updateZakatPerniagaanImpl(calc)
    fun updateZakatFitrah(calc: ZakatFitrahFamilyCalculation) = updateZakatFitrahImpl(calc)
    fun addZakatFitrahDependent(name: String, relation: String = "Anggota Keluarga") = addZakatFitrahDependentImpl(name, relation)
    fun toggleZakatFitrahDependent(dependentId: String) = toggleZakatFitrahDependentImpl(dependentId)
    fun removeZakatFitrahDependent(dependentId: String) = removeZakatFitrahDependentImpl(dependentId)
    fun updateZakatMaal(calc: ZakatMaalCalculation) = updateZakatMaalImpl(calc)
    fun updateHaulStartDate(timestampMillis: Long, syncFulfilledFromDuration: Boolean = true) = updateHaulStartDateImpl(timestampMillis, syncFulfilledFromDuration)
    fun updateInfaqVaultReminderConfig(config: InfaqVaultReminderConfig) = updateInfaqVaultReminderConfigImpl(config)
    fun sendTestInfaqVaultNotification(context: Context, onComplete: (Boolean) -> Unit = {}) = sendTestInfaqVaultNotificationImpl(context, onComplete)
    fun updateNotificationConfig(config: AmanahNotificationConfig) = updateNotificationConfigImpl(config)
    fun sendTestNotification(context: Context, category: NotificationCategoryType, onComplete: (Boolean) -> Unit = {}) = sendTestNotificationImpl(context, category, onComplete)
    fun syncZakatMaalFromDatabase() = syncZakatMaalFromDatabaseImpl()
    fun disburseZakat(
        title: String,
        amount: Double,
        asnafCategory: AsnafCategory,
        sourceAccountId: String,
        recipientName: String,
        notes: String,
        receipt: ReceiptAttachment? = null
    ) = disburseZakatImpl(title, amount, asnafCategory, sourceAccountId, recipientName, notes, receipt)

    fun updateZakatReserveAutoConfig(
        config: com.example.core.zakat.ZakatReserveAutoConfig,
        showNotification: Boolean = false
    ) = updateZakatReserveAutoConfigImpl(config, showNotification)

    fun updateZakatCommodities(
        commodities: com.example.core.zakat.ZakatCommoditiesState,
        showNotification: Boolean = false
    ) = updateZakatCommoditiesImpl(commodities, showNotification)

    fun setWalletZakatRole(
        walletId: String,
        role: com.example.core.zakat.ZakatWalletRole
    ) = setWalletZakatRoleImpl(walletId, role)

    fun createOrDesignateZakatAccount(
        accountName: String = "Rekening Khusus Zakat Wajib & Maal",
        institutionName: String = "Bank Syariah / Escrow Zakat",
        accountNumber: String = "ZKT-MAAL-01",
        initialDepositFromWalletId: String? = null,
        initialAmount: Double = 0.0
    ): WalletAccount = createOrDesignateZakatAccountImpl(
        accountName,
        institutionName,
        accountNumber,
        initialDepositFromWalletId,
        initialAmount
    )

    fun autoProvisionToZakatAccount(
        sourceWalletId: String,
        amount: Double,
        note: String = "Penyisihan Otomatis Cadangan Zakat Maal & Wajib"
    ): Boolean = autoProvisionToZakatAccountImpl(sourceWalletId, amount, note)

    fun disburseFromZakatAccount(
        title: String,
        amount: Double,
        asnafCategory: AsnafCategory,
        recipientName: String,
        notes: String,
        sourceAccountIdOverride: String? = null,
        receipt: ReceiptAttachment? = null
    ) = disburseFromZakatAccountImpl(
        title,
        amount,
        asnafCategory,
        recipientName,
        notes,
        sourceAccountIdOverride,
        receipt
    )

    // ==========================================
    // KANTONG, IBADAH, QARDH, AMIL & FATWA (WalletGoalQardhOperations.kt)
    // ==========================================

    fun addWallet(wallet: WalletAccount) = addWalletImpl(wallet)
    fun updateWallet(wallet: WalletAccount) = updateWalletImpl(wallet)
    fun saveWalletWithBalance(wallet: WalletAccount, targetBalance: Double, isEdit: Boolean) = saveWalletWithBalanceImpl(wallet, targetBalance, isEdit)
    fun setWalletCurrencyRate(walletId: String, currencyCode: String, rateToIdr: Double) = setWalletCurrencyRateImpl(walletId, currencyCode, rateToIdr)
    fun deleteWallet(walletId: String) = deleteWalletImpl(walletId)
    fun transferBetweenWallets(
        fromWalletId: String,
        toWalletId: String,
        amount: Double,
        adminFee: Double = 0.0,
        note: String = "",
        date: Date = Date(),
        receiptAttachment: ReceiptAttachment? = null
    ) = transferBetweenWalletsImpl(fromWalletId, toWalletId, amount, adminFee, note, date, receiptAttachment)

    fun addIbadahGoal(goal: IbadahGoal) = addIbadahGoalImpl(goal)
    fun updateIbadahGoal(goal: IbadahGoal) = updateIbadahGoalImpl(goal)
    fun deleteIbadahGoal(goalId: String) = deleteIbadahGoalImpl(goalId)
    fun depositToIbadahGoal(
        goalId: String,
        amount: Double,
        sourceWalletId: String,
        notes: String = "",
        receipt: ReceiptAttachment? = null
    ) = depositToIbadahGoalImpl(goalId, amount, sourceWalletId, notes, receipt)

    fun addQardhRecord(record: QardhRecord) = addQardhRecordImpl(record)
    fun updateQardhRecord(record: QardhRecord) = updateQardhRecordImpl(record)
    fun recordQardhInstallment(
        qardhId: String,
        amount: Double,
        walletId: String,
        note: String,
        receipt: ReceiptAttachment?
    ) = recordQardhInstallmentImpl(qardhId, amount, walletId, note, receipt)

    fun forgiveQardhAsSedekah(qardhId: String) = forgiveQardhAsSedekahImpl(qardhId)
    fun deleteQardhRecord(qardhId: String) = deleteQardhRecordImpl(qardhId)
    fun addAmilInstitution(institution: AmilInstitution) = addAmilInstitutionImpl(institution)
    fun updateAmilInstitution(institution: AmilInstitution) = updateAmilInstitutionImpl(institution)
    fun deleteAmilInstitution(institutionId: String) = deleteAmilInstitutionImpl(institutionId)
    fun resetAmilInstitutionsToDefault() = resetAmilInstitutionsToDefaultImpl()
    fun updateShariahConfig(config: ShariahRulesConfig) = updateShariahConfigImpl(config)
    fun saveShariahRuling(ruling: ShariahRuling) = saveShariahRulingImpl(ruling)
    fun deleteShariahRuling(rulingId: String) = deleteShariahRulingImpl(rulingId)
    fun toggleRulingEnabled(rulingId: String) = toggleRulingEnabledImpl(rulingId)
    fun resetShariahRulingsToDefault() = resetShariahRulingsToDefaultImpl()

    // ==========================================
    // TEMA, KEAMANAN & PENGATURAN (ThemeSecuritySettingsOperations.kt)
    // ==========================================

    fun toggleDarkMode() = toggleDarkModeImpl()
    fun setDarkMode(isDark: Boolean) = setDarkModeImpl(isDark)
    fun toggleHighContrast() = toggleHighContrastImpl()
    fun setHighContrast(isHigh: Boolean) = setHighContrastImpl(isHigh)
    fun setThemeMode(mode: AppThemeMode) = setThemeModeImpl(mode)
    fun setFollowSystemTheme(enabled: Boolean) = setFollowSystemThemeImpl(enabled)
    fun setUiScaleMode(mode: UiScaleMode) = setUiScaleModeImpl(mode)
    fun setUiScaleFactor(factor: Float) = setUiScaleFactorImpl(factor)
    fun setAppDisplayMode(mode: AppDisplayMode) = setAppDisplayModeImpl(mode)
    fun toggleAppDisplayMode() = toggleAppDisplayModeImpl()
    fun updateFeatureVisibilityConfig(config: AppFeatureVisibilityConfig) = updateFeatureVisibilityConfigImpl(config)
    fun applyFeaturePreset(preset: FeaturePresetMode) = applyFeaturePresetImpl(preset)
    fun updatePdfEditorialConfig(config: PdfEditorialConfig, showNotification: Boolean = true) = updatePdfEditorialConfigImpl(config, showNotification)
    fun applyPdfEditorialPreset(style: PdfEditorialStyle) = applyPdfEditorialPresetImpl(style)
    fun onAppBackgrounded() = onAppBackgroundedImpl()
    fun onAppForegrounded() = onAppForegroundedImpl()
    fun enablePin(pin: String, question: String, answer: String): Boolean = enablePinImpl(pin, question, answer)
    fun disablePin(enteredPin: String): Boolean = disablePinImpl(enteredPin)
    fun changePin(oldPin: String, newPin: String): Boolean = changePinImpl(oldPin, newPin)
    fun unlockWithPin(enteredPin: String): Boolean = unlockWithPinImpl(enteredPin)
    fun unlockWithBiometric(): Boolean = unlockWithBiometricImpl()
    fun lockApp() = lockAppImpl()
    fun lockAppNow() = lockApp()
    fun resetPinWithRecovery(answer: String, newPin: String): Boolean = resetPinWithRecoveryImpl(answer, newPin)
    fun resetPinWithFirebaseEmail(verifiedEmail: String, newPin: String): Boolean = resetPinWithFirebaseEmailImpl(verifiedEmail, newPin)
    fun getLinkedFirebaseEmail(): String? = authManager?.getLinkedFirebaseEmail()
    suspend fun verifyEmailPasswordForRecovery(email: String, password: String) =
        authManager?.verifyEmailPasswordForRecovery(email, password)
            ?: Result.failure(IllegalStateException("Layanan Firebase Auth belum siap."))
    suspend fun sendRecoveryVerificationEmail() =
        authManager?.sendRecoveryVerificationEmail()
            ?: Result.failure(IllegalStateException("Layanan Firebase Auth belum siap."))
    suspend fun reloadRecoveryVerificationStatus() =
        authManager?.reloadRecoveryVerificationStatus()
            ?: Result.failure(IllegalStateException("Layanan Firebase Auth belum siap."))
    suspend fun sendFirebasePasswordResetEmail(email: String) =
        authManager?.sendFirebasePasswordResetEmail(email)
            ?: Result.failure(IllegalStateException("Layanan Firebase Auth belum siap."))
    suspend fun verifyGoogleAccountForRecovery(activityContext: android.content.Context) =
        authManager?.verifyGoogleAccountForRecovery(activityContext)
            ?: Result.failure(IllegalStateException("Layanan Firebase Auth belum siap."))
    fun updateSecurityRecovery(currentPin: String, newQuestion: String, newAnswer: String): Boolean = updateSecurityRecoveryImpl(currentPin, newQuestion, newAnswer)
    fun setAutoLockInterval(interval: AutoLockInterval) = setAutoLockIntervalImpl(interval)
    fun setBiometricEnabled(enabled: Boolean) = setBiometricEnabledImpl(enabled)
    fun toggleBalancePrivacy() = toggleBalancePrivacyImpl()
    fun setShakeFeedbackEnabled(enabled: Boolean) = setShakeFeedbackEnabledImpl(enabled)
    fun setMaskBalanceByDefault(enabled: Boolean) = setMaskBalanceByDefaultImpl(enabled)
    fun setScreenshotProtection(enabled: Boolean) = setScreenshotProtectionImpl(enabled)
    fun clearSecurityLogs() = clearSecurityLogsImpl()
    fun setupPinLock(pin: String) = setupPinLockImpl(pin)
    fun disablePinLock() = disablePinLockImpl()
    fun toggleBiometric(enabled: Boolean) = toggleBiometricImpl(enabled)
    fun setUserNameKasMukmin(name: String) = updateUserName(name)
    fun setPrimaryCurrencySymbol(symbol: String) = updateCurrencySymbol(symbol)
    fun setDefaultInfaqRate(rate: Double) = updateDefaultInfaqRate(rate)
    fun setAutoDeductInfaqEnabled(enabled: Boolean) = updateAutoDeductInfaq(enabled)
    fun setVaultMonthlyTarget(target: Double) = updateVaultMonthlyTarget(target)
    fun setSedekahSubuhTargetDays(days: Int) = updateSedekahSubuhTargetDays(days)
    fun setGoldPrice(price: Double, source: String = "Antam / Logam Mulia", timestampMillis: Long = System.currentTimeMillis()) = setGoldPriceImpl(price, source, timestampMillis)
    fun setHijriOffset(offset: Int) = updateHijriOffset(offset)
    fun setIsrafWarningThresholdPercent(percent: Int) = updateIsrafWarningThreshold(percent)
    fun setStrictBudgetEnforced(enforced: Boolean) = updateStrictBudgetEnforced(enforced)
    fun setAutoExecuteRecurringEnabled(enabled: Boolean) = setAutoExecuteRecurringEnabledImpl(enabled)
    fun setNotifyOnRecurringDue(notify: Boolean) = setNotifyOnRecurringDueImpl(notify)
    fun setShowDailyHadith(show: Boolean) = setShowDailyHadithImpl(show)
    fun setShowQuickTutorial(show: Boolean) = setShowQuickTutorialImpl(show)
    fun updateUserName(name: String) = updateUserNameImpl(name)
    fun updateCurrencySymbol(symbol: String) = updateCurrencySymbolImpl(symbol)
    fun updateStartDayOfMonth(day: Int) = updateStartDayOfMonthImpl(day)
    fun setStartDayOfMonth(day: Int) = updateStartDayOfMonth(day)
    fun updateInitialLedgerDate(date: String) = updateInitialLedgerDateImpl(date)
    fun setInitialLedgerDate(date: String) = updateInitialLedgerDate(date)
    fun updateFiscalCycleType(cycleType: FiscalCycleType) = updateFiscalCycleTypeImpl(cycleType)
    fun setFiscalCycleType(cycleType: FiscalCycleType) = updateFiscalCycleType(cycleType)
    fun updateInitialLedgerBalance(balance: Double) = updateInitialLedgerBalanceImpl(balance)
    fun setInitialLedgerBalance(balance: Double) = updateInitialLedgerBalance(balance)
    fun updateFiscalYearStartMonth(month: Int) = updateFiscalYearStartMonthImpl(month)
    fun setFiscalYearStartMonth(month: Int) = updateFiscalYearStartMonth(month)
    fun updateHijriOffset(offset: Int) = updateHijriOffsetImpl(offset)
    fun updateDefaultInfaqRate(rate: Double) = updateDefaultInfaqRateImpl(rate)
    fun updateAutoDeductInfaq(enabled: Boolean) = updateAutoDeductInfaqImpl(enabled)
    fun updateVaultMonthlyTarget(target: Double) = updateVaultMonthlyTargetImpl(target)
    fun updateSedekahSubuhTargetDays(days: Int) = updateSedekahSubuhTargetDaysImpl(days)
    fun updateIsrafWarningThreshold(percent: Int) = updateIsrafWarningThresholdImpl(percent)
    fun updateStrictBudgetEnforced(enforced: Boolean) = updateStrictBudgetEnforcedImpl(enforced)
    fun setDeficitProtectionEnabled(enabled: Boolean) = setDeficitProtectionEnabledImpl(enabled)
    fun updateDeficitProtectionEnabled(enabled: Boolean) = setDeficitProtectionEnabled(enabled)
    fun updateAutoExecuteRecurring(enabled: Boolean) = updateAutoExecuteRecurringImpl(enabled)
    fun updateNotifyOnRecurringDue(notify: Boolean) = updateNotifyOnRecurringDueImpl(notify)
    fun updateShowDailyHadith(show: Boolean) = updateShowDailyHadithImpl(show)
    fun updateShowQuickTutorial(show: Boolean) = updateShowQuickTutorialImpl(show)
    fun resetAllSettingsToDefault() = resetAllSettingsToDefaultImpl()

    // ==========================================
    // BACKUP, EKSPOR, CLOUD SYNC & AUTH (BackupSyncAuthOperations.kt)
    // ==========================================

    fun setAutoCloudBackupEnabled(enabled: Boolean) = setAutoCloudBackupEnabledImpl(enabled)
    fun refreshCloudSnapshotSummary() = refreshCloudSnapshotSummaryImpl()
    fun recordBackupCompleted(timestamp: Long = System.currentTimeMillis()) = recordBackupCompletedImpl(timestamp)
    fun dismissBackupNudgePermanently() = dismissBackupNudgePermanentlyImpl()
    fun generateBackupPackage(password: String = ""): String = generateBackupPackageImpl(password)
    fun createBackupPackage(password: String = ""): String = generateBackupPackage(password)
    fun restoreBackupPackage(backupPackage: String, password: String = ""): RestoreResult = restoreBackupPackageImpl(backupPackage, password)
    fun clearAllDummyData() = clearAllDummyDataImpl()
    fun loadDummyData() = loadDummyDataImpl()
    fun resetAllDataToDefault() = resetAllDataToDefaultImpl()
    fun generateCsvReport(): String = generateCsvReportImpl()
    fun generatePdfReport(context: Context): File = generatePdfReportImpl(context)
    fun exportLedgerSummaryText(): String = exportLedgerSummaryTextImpl()
    fun triggerCloudSync() = triggerCloudSyncImpl()
    fun restoreDataFromCloud(replaceLocal: Boolean = true) = restoreDataFromCloudImpl(replaceLocal)
    fun previewLocalRestore(backupPackage: String, password: String = ""): RestoreResult =
        previewLocalRestoreImpl(backupPackage, password)
    fun previewCloudRestore(replaceLocal: Boolean = true) = previewCloudRestoreImpl(replaceLocal)
    fun confirmPendingRestore(onComplete: ((Boolean, String) -> Unit)? = null) =
        confirmPendingRestoreImpl(onComplete)
    fun dismissPendingRestore() = dismissPendingRestoreImpl()
    fun loadUserFamily() = loadUserFamilyImpl()
    fun createFamilyGroup(familyName: String, sharedNote: String = "") = createFamilyGroupImpl(familyName, sharedNote)
    fun joinFamilyByCode(inviteCode: String) = joinFamilyByCodeImpl(inviteCode)
    fun publishFamilySharedEntry(
        title: String,
        categoryLabel: String,
        entryType: String,
        amount: Double,
        currencyCode: String = "IDR",
        walletName: String = ""
    ) = publishFamilySharedEntryImpl(title, categoryLabel, entryType, amount, currencyCode, walletName)
    fun deleteFamilySharedEntry(entryId: String) = deleteFamilySharedEntryImpl(entryId)
    fun updateFamilyMonthlyBudget(budgetIdr: Double) = updateFamilyMonthlyBudgetImpl(budgetIdr)
    fun setFamilyMemberReadOnly(targetMemberUid: String, readOnly: Boolean) =
        setFamilyMemberReadOnlyImpl(targetMemberUid, readOnly)
    fun updateFamilyApprovalThreshold(thresholdIdr: Double) =
        updateFamilyApprovalThresholdImpl(thresholdIdr)
    fun reviewFamilyEntryApproval(entryId: String, approve: Boolean) =
        reviewFamilyEntryApprovalImpl(entryId, approve)
    fun removeFamilyMember(targetMemberUid: String) =
        removeFamilyMemberImpl(targetMemberUid)
    fun createFamilySharedGoal(title: String, targetAmount: Double, targetHijri: String = "") =
        createFamilySharedGoalImpl(title, targetAmount, targetHijri)
    fun contributeFamilySharedGoal(goalId: String, deltaAmount: Double) =
        contributeFamilySharedGoalImpl(goalId, deltaAmount)
    fun deleteFamilySharedGoal(goalId: String) =
        deleteFamilySharedGoalImpl(goalId)
    fun leaveOrDisbandFamily() = leaveOrDisbandFamilyImpl()
    fun trySilentGoogleSignIn(activityContext: Context) = trySilentGoogleSignInImpl(activityContext)
    fun signInWithGoogle(activityContext: Context, clientId: String = "") = signInWithGoogleImpl(activityContext, clientId)
    fun continueAsGuest() = continueAsGuestImpl()
    fun signOutAuth() = signOutAuthImpl()

    // ==========================================
    // ROOM PERSISTENCE HELPERS (INTERNAL)
    // ==========================================

    internal fun persistWalletMutationsAsync(mutations: List<WalletMutationRecord>) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val arr = JSONArray()
                for (m in mutations.take(200)) {
                    val obj = JSONObject()
                    obj.put("id", m.id)
                    obj.put("fromWalletId", m.fromWalletId)
                    obj.put("toWalletId", m.toWalletId)
                    obj.put("amount", m.amount)
                    obj.put("adminFee", m.adminFee)
                    obj.put("note", m.note)
                    obj.put("timestampMillis", m.timestampMillis)
                    obj.put("transactionId", m.transactionId)
                    obj.put("linkedJournalEntryId", m.linkedJournalEntryId)
                    arr.put(obj)
                }
                db.settingsDao().insertOrUpdate(SettingsEntity("wallet_mutations_json", arr.toString()))
            } catch (e: Exception) {
                AppDebugLogger.w("AmanahWallet", "Gagal menyimpan riwayat mutasi kantong: ${e.message}")
            }
        }
    }

    internal fun persistIbadahDepositsAsync(deposits: List<IbadahDepositRecord>) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val arr = JSONArray()
                for (dep in deposits.take(500)) {
                    val obj = JSONObject()
                    obj.put("id", dep.id)
                    obj.put("goalId", dep.goalId)
                    obj.put("amount", dep.amount)
                    obj.put("sourceWalletId", dep.sourceWalletId)
                    obj.put("fromWalletId", dep.fromWalletId)
                    obj.put("depositDateMillis", dep.depositDate.time)
                    obj.put("notes", dep.notes)
                    arr.put(obj)
                }
                db.settingsDao().insertOrUpdate(SettingsEntity("ibadah_deposits_json", arr.toString()))
            } catch (e: Exception) {
                AppDebugLogger.w("AmanahIbadah", "Gagal menyimpan riwayat setoran ibadah: ${e.message}")
            }
        }
    }

    internal fun persistEntryAsync(entry: JournalEntry) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.journalDao().insertOrUpdate(EntityMappers.toEntity(entry))
                db.doubleEntryLedgerDao().mirrorJournalEntries(listOf(entry))
                appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
                scheduleAutoCloudBackupIfEnabled()
            } catch (e: Exception) {
                Log.e("AmanahLedgerVM", "Error persisting journal entry", e)
                AppDebugLogger.logHandledError("RoomDatabase", "Gagal menyimpan transaksi jurnal ID: ${entry.id}", e)
            }
        }
    }

    internal fun deleteEntryAsync(entryId: String) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.journalDao().deleteById(entryId)
                db.doubleEntryLedgerDao().deleteTransactionById(entryId)
                appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
                scheduleAutoCloudBackupIfEnabled()
            } catch (e: Exception) {
                Log.e("AmanahLedgerVM", "Error deleting journal entry", e)
                AppDebugLogger.logHandledError("RoomDatabase", "Gagal menghapus transaksi jurnal ID: $entryId", e)
            }
        }
    }

    internal fun persistWalletAsync(wallet: WalletAccount) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.walletDao().insertOrUpdate(EntityMappers.toEntity(wallet))
                appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
                scheduleAutoCloudBackupIfEnabled()
            } catch (e: Exception) {
                Log.e("AmanahLedgerVM", "Error persisting wallet", e)
                AppDebugLogger.logHandledError("RoomDatabase", "Gagal menyimpan kantong: ${wallet.name}", e)
            }
        }
    }

    internal fun deleteWalletAsync(walletId: String) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.walletDao().deleteById(walletId)
                appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
                scheduleAutoCloudBackupIfEnabled()
            } catch (e: Exception) {
                Log.e("AmanahLedgerVM", "Error deleting wallet", e)
                AppDebugLogger.logHandledError("RoomDatabase", "Gagal menghapus kantong ID: $walletId", e)
            }
        }
    }

    internal fun persistBudgetAsync(budget: BudgetAllocation) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.budgetDao().insertOrUpdate(EntityMappers.toEntity(budget))
                scheduleAutoCloudBackupIfEnabled()
            } catch (e: Exception) {
                Log.e("AmanahLedgerVM", "Error persisting budget", e)
                AppDebugLogger.logHandledError("RoomDatabase", "Gagal menyimpan anggaran pos: ${budget.categoryName}", e)
            }
        }
    }

    internal fun deleteBudgetAsync(budgetId: String) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.budgetDao().deleteById(budgetId)
                scheduleAutoCloudBackupIfEnabled()
            } catch (e: Exception) {
                Log.e("AmanahLedgerVM", "Error deleting budget", e)
                AppDebugLogger.logHandledError("RoomDatabase", "Gagal menghapus anggaran ID: $budgetId", e)
            }
        }
    }

    internal fun persistGoalAsync(goal: IbadahGoal) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.ibadahGoalDao().insertOrUpdate(EntityMappers.toEntity(goal))
                appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
                scheduleAutoCloudBackupIfEnabled()
            } catch (e: Exception) {
                Log.e("AmanahLedgerVM", "Error persisting ibadah goal", e)
                AppDebugLogger.logHandledError("RoomDatabase", "Gagal menyimpan target ibadah: ${goal.title}", e)
            }
        }
    }

    internal fun deleteGoalAsync(goalId: String) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.ibadahGoalDao().deleteById(goalId)
                appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
                scheduleAutoCloudBackupIfEnabled()
            } catch (e: Exception) {
                Log.e("AmanahLedgerVM", "Error deleting goal", e)
                AppDebugLogger.logHandledError("RoomDatabase", "Gagal menghapus target ibadah ID: $goalId", e)
            }
        }
    }

    internal fun persistQardhAsync(qardh: QardhRecord) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.qardhDao().insertOrUpdate(EntityMappers.toEntity(qardh))
                scheduleAutoCloudBackupIfEnabled()
            } catch (e: Exception) {
                Log.e("AmanahLedgerVM", "Error persisting qardh", e)
                AppDebugLogger.logHandledError("RoomDatabase", "Gagal menyimpan qardh: ${qardh.counterpartyName}", e)
            }
        }
    }

    internal fun deleteQardhAsync(qardhId: String) {
        val db = roomDatabase ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.qardhDao().deleteById(qardhId)
                scheduleAutoCloudBackupIfEnabled()
            } catch (e: Exception) {
                Log.e("AmanahLedgerVM", "Error deleting qardh", e)
                AppDebugLogger.logHandledError("RoomDatabase", "Gagal menghapus qardh ID: $qardhId", e)
            }
        }
    }

    companion object {
        val DEFAULT_INFAQ_RULES = listOf(
            InfaqRule(
                id = "r_kasab_std",
                title = "Infaq Kasab Gaji Bulanan (5%)",
                targetCategory = AccountCategory.INCOME_KASAB,
                calculationType = InfaqCalculationType.PERCENTAGE,
                rate = 0.05
            ),
            InfaqRule(
                id = "r_non_kasab_std",
                title = "Infaq Non-Kasab Hadiah (10%)",
                targetCategory = AccountCategory.INCOME_NON_KASAB,
                calculationType = InfaqCalculationType.PERCENTAGE,
                rate = 0.10
            ),
            InfaqRule(
                id = "r_roundup_living",
                title = "Round-Up Belanja Konsumsi (Rp 5.000)",
                targetCategory = AccountCategory.EXPENSE,
                calculationType = InfaqCalculationType.ROUND_UP,
                roundUpStep = 5000.0
            ),
            InfaqRule(
                id = "r_rikaz_auto",
                title = "Rikaz Temuan (20% Wajib)",
                targetCategory = AccountCategory.INCOME_NON_KASAB,
                calculationType = InfaqCalculationType.RIKAZ,
                rate = 0.20
            ),
            InfaqRule(
                id = "r_syubhat_purge",
                title = "Pembersihan Syubhat / Bunga (100%)",
                targetCategory = AccountCategory.INCOME_NON_KASAB,
                calculationType = InfaqCalculationType.SYUBHAT,
                rate = 1.00
            )
        )
    }
}
