package com.example.core.state

import androidx.compose.runtime.Immutable
import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.budget.BudgetAllocation
import com.example.core.budget.BudgetOptimizerEngine
import com.example.core.budget.FinancialGoalMode
import com.example.core.budget.SpendingPatternAnalysis
import com.example.core.directory.AmilInstitution
import com.example.core.infaq.InfaqDistributionRecord
import com.example.core.infaq.InfaqRule
import com.example.core.infaq.InfaqSliAnalysisCalculator
import com.example.core.infaq.InfaqSliComprehensiveAnalysis
import com.example.core.infaq.InfaqVaultReminderConfig
import com.example.core.infaq.SedekahSubuhState
import com.example.core.ibadah.IbadahDepositRecord
import com.example.core.ibadah.IbadahGoal
import com.example.core.notification.AmanahNotificationConfig
import com.example.core.qardh.QardhRecord
import com.example.core.receipt.ReceiptType
import com.example.core.report.PdfEditorialConfig
import com.example.core.rezeki.RezekiNonTunaiRecord
import com.example.core.scheduler.RecurringTransaction
import com.example.core.security.SecurityConfig
import com.example.core.backup.BackupDiffSummary
import com.example.core.backup.RestoreResult
import com.example.core.shariah.ShariahRulesConfig
import com.example.core.shariah.ShariahRuling
import com.example.core.sync.CloudRestorePayload
import com.example.core.sync.CloudSnapshotSummary
import com.example.core.sync.FamilyLedgerUiState
import com.example.core.wallet.WalletAccount
import com.example.core.wallet.WalletCurrencyConfig
import com.example.core.wallet.WalletCurrencyRate
import com.example.core.wallet.WalletMutationRecord
import com.example.core.zakat.ZakatCommoditiesState
import com.example.core.zakat.ZakatFitrahFamilyCalculation
import com.example.core.zakat.ZakatMaalAccountEngine
import com.example.core.zakat.ZakatMaalAutoSummary
import com.example.core.zakat.ZakatMaalCalculation
import com.example.core.zakat.ZakatPerniagaanCalculation
import com.example.core.zakat.ZakatProfesiCalculation
import com.example.core.zakat.ZakatReserveAutoConfig
import com.example.core.zakat.ZakatRikazCalculation
import java.util.Calendar

/**
 * Menyimpan draf form transaksi yang sedang diisi pengguna
 * agar data (angka, teks, struk) tidak hilang saat berpindah aplikasi atau ter-lock.
 */
@Immutable
data class TransactionDraftState(
    val isDraftActive: Boolean = false,
    val isIncome: Boolean = false,
    val dateEpochMillis: Long = System.currentTimeMillis(),
    val amountText: String = "",
    val descriptionText: String = "",
    val selectedCategoryAccountId: String = "acc_living",
    val selectedAssetAccountId: String = "acc_cash",
    val infaqRate: Double = 0.05,
    val enableRoundUp: Boolean = true,
    val roundUpStep: Double = 5000.0,
    val attachReceipt: Boolean = false,
    val receiptMerchant: String = "",
    val receiptRefNumber: String = "",
    val receiptType: ReceiptType = ReceiptType.STORE_RECEIPT,
    val receiptNotes: String = "",
    val receiptImagePath: String? = null,
    val editEntryId: String? = null,
    val selectedWalletId: String = ""
)

@Immutable
data class LedgerAggregates(
    val totalIncomeKasab: Double = 0.0,
    val totalIncomeNonKasab: Double = 0.0,
    val totalConsumptionExpense: Double = 0.0,
    val totalPurifiedInfaq: Double = 0.0,
    val totalDisbursedInfaq: Double = 0.0,
    val totalInternalTransfer: Double = 0.0,
    val quarantineSyubhatBalance: Double = 0.0,
    val kasabTotalsByAccount: Map<String, Double> = emptyMap(),
    val nonKasabTotalsByAccount: Map<String, Double> = emptyMap(),
    val expenseTotalsByAccount: Map<String, Double> = emptyMap()
)

@Immutable
data class AmanahLedgerUiState(
    val accounts: List<Account> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val rules: List<InfaqRule> = emptyList(),
    val budgets: List<BudgetAllocation> = emptyList(),
    val recurringTransactions: List<RecurringTransaction> = emptyList(),
    val infaqDistributions: List<InfaqDistributionRecord> = emptyList(),
    val sedekahSubuhState: SedekahSubuhState = SedekahSubuhState(),
    val wallets: List<WalletAccount> = emptyList(),
    val walletMutations: List<WalletMutationRecord> = emptyList(),
    val ibadahGoals: List<IbadahGoal> = emptyList(),
    val ibadahDeposits: List<IbadahDepositRecord> = emptyList(),
    val qardhRecords: List<QardhRecord> = emptyList(),
    val rezekiNonTunaiList: List<RezekiNonTunaiRecord> = emptyList(),
    val zakatProfesi: ZakatProfesiCalculation = ZakatProfesiCalculation(),
    val zakatRikaz: ZakatRikazCalculation = ZakatRikazCalculation(),
    val zakatPerniagaan: ZakatPerniagaanCalculation = ZakatPerniagaanCalculation(),
    val zakatFitrah: ZakatFitrahFamilyCalculation = ZakatFitrahFamilyCalculation(),
    val zakatMaal: ZakatMaalCalculation = ZakatMaalCalculation(),
    val zakatCommodities: ZakatCommoditiesState = ZakatCommoditiesState(),
    val zakatReserveAutoConfig: ZakatReserveAutoConfig = ZakatReserveAutoConfig(),
    val selectedGoalMode: FinancialGoalMode = FinancialGoalMode.BALANCED_50_30_20,
    val themeMode: com.example.ui.theme.AppThemeMode = com.example.ui.theme.AppThemeMode.FOLLOW_SYSTEM,
    val isDarkMode: Boolean = true,
    val isHighContrast: Boolean = false,
    val goldPricePerGram: Double = 1350000.0, // Rp 1.350.000 per gram
    val goldPriceLastUpdatedMillis: Long = System.currentTimeMillis(),
    val goldPriceSource: String = "Antam / Standar BAZNAS",
    val transactionDisplayLimit: Int = 50,
    val selectedHijriOffset: Int = 0,
    val securityConfig: SecurityConfig = SecurityConfig(),
    val userNameKasMukmin: String = "Kas Keluarga Mukmin",
    val startDayOfMonth: Int = 1,
    val initialLedgerDate: String = "01/01/2024",
    val fiscalCycleType: com.example.core.accounting.FiscalCycleType = com.example.core.accounting.FiscalCycleType.MONTHLY_SALARY_DATE,
    val initialLedgerBalance: Double = 0.0,
    val fiscalYearStartMonth: Int = 1,
    val primaryCurrencySymbol: String = "Rp",
    val primaryCurrencyCode: String = "IDR",
    val haulStartDate: Long? = null,
    val defaultInfaqRate: Double = 0.05,
    val isAutoDeductInfaqEnabled: Boolean = true,
    val vaultMonthlyTarget: Double = 5000000.0,
    val sedekahSubuhTargetDays: Int = 40,
    val israfWarningThresholdPercent: Int = 80,
    val isStrictBudgetEnforced: Boolean = false,
    val isDeficitProtectionEnabled: Boolean = true,
    val autoExecuteRecurringEnabled: Boolean = true,
    val notifyOnRecurringDue: Boolean = true,
    val showDailyHadith: Boolean = true,
    val showQuickTutorial: Boolean = true,
    val amilInstitutions: List<AmilInstitution> = emptyList(),
    val shariahConfig: ShariahRulesConfig = ShariahRulesConfig(),
    val shariahRulings: List<ShariahRuling> = emptyList(),
    val uiScaleMode: com.example.ui.theme.UiScaleMode = com.example.ui.theme.UiScaleMode.DEFAULT,
    val uiScaleFactor: Float = 1.0f,
    val completedGuides: Set<String> = emptySet(),
    val hasCompletedOnboarding: Boolean = false,
    val isShakeFeedbackEnabled: Boolean = true,
    val lastBackupTimeMillis: Long = 0L,
    val isBackupNudgeDismissed: Boolean = false,
    val appDisplayMode: com.example.core.datastore.AppDisplayMode = com.example.core.datastore.AppDisplayMode.SIMPLE,
    val featureVisibilityConfig: com.example.core.feature.AppFeatureVisibilityConfig = com.example.core.feature.AppFeatureVisibilityConfig(),
    val infaqVaultReminderConfig: InfaqVaultReminderConfig = InfaqVaultReminderConfig(),
    val notificationConfig: AmanahNotificationConfig = AmanahNotificationConfig(),
    val autoCloudBackupEnabled: Boolean = false,
    val cloudSnapshotSummary: CloudSnapshotSummary? = null,
    val isLoadingCloudSummary: Boolean = false,
    val pdfEditorialConfig: PdfEditorialConfig = PdfEditorialConfig(),
    val walletCurrencyConfig: WalletCurrencyConfig = WalletCurrencyConfig(),
    val pendingRestoreDiff: BackupDiffSummary? = null,
    val pendingLocalRestoreResult: RestoreResult.Success? = null,
    val pendingCloudRestorePayload: CloudRestorePayload? = null,
    val pendingCloudReplaceLocal: Boolean = true,
    val isAnalyzingRestoreDiff: Boolean = false,
    val familyLedgerState: FamilyLedgerUiState = FamilyLedgerUiState(),
    val disabledExpenseAccountIds: Set<String> = emptySet(),
    val purifiedAuditEntryIds: Set<String> = emptySet(),
    val isPeriodScoped: Boolean = false,
    val scopedVaultCarryOverBalance: Double = 0.0,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false
) {
    val visibleExpenseAccounts: List<Account>
        get() {
            val expenseList = accounts.filter { it.category == AccountCategory.EXPENSE }
            val filtered = expenseList.filter { it.id !in disabledExpenseAccountIds }
            return if (filtered.isNotEmpty()) filtered else expenseList
        }

    val dueRecurringCount: Int
        get() = recurringTransactions.count { it.isDue() }
    val nisabThreshold: Double
        get() = shariahConfig.goldNisabGram * goldPricePerGram // Variabel bobot hisab dinamis dari Rules Engine (default 85g emas)

    val pagedJournalEntries: List<JournalEntry>
        get() = journalEntries.take(transactionDisplayLimit)

    val spendingPatternAnalysis: SpendingPatternAnalysis by lazy {
        // Optimasi skala dataset: batasi jendela analisis ke 12 bulan terakhir untuk komputasi instan
        val cutoff = System.currentTimeMillis() - (365L * 24 * 3600 * 1000)
        val recentEntries = journalEntries.filter { it.gregorianDate.time >= cutoff }
        BudgetOptimizerEngine.analyzeAndOptimize(
            accounts = accounts,
            budgets = budgets,
            journalEntries = if (recentEntries.isNotEmpty()) recentEntries else journalEntries,
            goalMode = selectedGoalMode
        )
    }

    private val accountById: Map<String, Account> by lazy {
        accounts.associateBy { it.id }
    }

    private val walletById: Map<String, WalletAccount> by lazy {
        wallets.associateBy { it.id }
    }

    fun getAccount(id: String): Account? = accountById[id]

    fun getWallet(id: String): WalletAccount? = walletById[id]

    // Fast O(1) single-pass pre-calculated balance lookup dengan presisi moneter bulat Rupiah
    val accountBalances: Map<String, Double> by lazy {
        val debitMap = mutableMapOf<String, Double>()
        val creditMap = mutableMapOf<String, Double>()
        for (entry in journalEntries) {
            for (line in entry.lines) {
                debitMap[line.accountId] = (debitMap[line.accountId] ?: 0.0) + line.debit
                creditMap[line.accountId] = (creditMap[line.accountId] ?: 0.0) + line.credit
            }
        }
        val result = mutableMapOf<String, Double>()
        for (acc in accounts) {
            val d = debitMap[acc.id] ?: 0.0
            val c = creditMap[acc.id] ?: 0.0
            val rawBal = if (acc.category == AccountCategory.ASSET || acc.category == AccountCategory.EXPENSE) {
                d - c
            } else {
                c - d
            }
            result[acc.id] = kotlin.math.round(rawBal)
        }
        result
    }

    fun getWalletBalance(walletId: String): Double {
        val wallet = getWallet(walletId) ?: return 0.0
        return getAccountBalance(wallet.linkedAccountId)
    }

    fun getWalletCurrencyRate(walletId: String): WalletCurrencyRate = walletCurrencyConfig.getForWallet(walletId)

    fun getWalletBalanceInIdr(walletId: String): Double {
        return walletCurrencyConfig.toIdrEquivalent(walletId, getWalletBalance(walletId))
    }

    val hasForeignCurrencyWallets: Boolean
        get() = wallets.any { walletCurrencyConfig.isForeignCurrency(it.id) }

    val totalWalletBalance: Double by lazy {
        wallets.map { it.linkedAccountId }.distinct().sumOf { getAccountBalance(it) }
    }

    val totalWalletBalanceInIdr: Double by lazy {
        wallets
            .groupBy { it.linkedAccountId }
            .values
            .sumOf { group ->
                val rep = group.first()
                walletCurrencyConfig.toIdrEquivalent(rep.id, getAccountBalance(rep.linkedAccountId))
            }
    }

    fun getAccountBalance(accountId: String): Double {
        return accountBalances[accountId] ?: 0.0
    }

    // Fast monthly spent map for current month/year to avoid repeated filtering
    val currentMonthExpenseMap: Map<String, Double> by lazy {
        val cal = Calendar.getInstance()
        val curMonth = cal.get(Calendar.MONTH)
        val curYear = cal.get(Calendar.YEAR)
        val map = mutableMapOf<String, Double>()
        for (entry in journalEntries) {
            if (entry.transactionType != "EXPENSE") continue
            cal.time = entry.gregorianDate
            if (cal.get(Calendar.MONTH) == curMonth && cal.get(Calendar.YEAR) == curYear) {
                for (line in entry.lines) {
                    val acc = getAccount(line.accountId)
                    if (line.accountId != "acc_disbursed" && line.accountId != "acc_vault" && (acc == null || acc.category == AccountCategory.EXPENSE) && line.debit > 0.0) {
                        map[line.accountId] = (map[line.accountId] ?: 0.0) + line.debit
                    }
                }
            }
        }
        map
    }

    /**
     * Hitung total pengeluaran untuk akun tertentu pada bulan dan tahun berjalan
     * Secara tegas mengecualikan transaksi bertipe TRANSFER dan hanya menyaring EXPENSE
     */
    fun getMonthlySpentForAccount(
        accountId: String,
        targetMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
        targetYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): Double {
        val nowCal = Calendar.getInstance()
        if (targetMonth == nowCal.get(Calendar.MONTH) && targetYear == nowCal.get(Calendar.YEAR)) {
            return currentMonthExpenseMap[accountId] ?: 0.0
        }
        val cal = Calendar.getInstance()
        var total = 0.0
        for (entry in journalEntries) {
            if (entry.transactionType != "EXPENSE") continue
            cal.time = entry.gregorianDate
            if (cal.get(Calendar.MONTH) == targetMonth && cal.get(Calendar.YEAR) == targetYear) {
                for (line in entry.lines) {
                    if (line.accountId == accountId && line.debit > 0.0) {
                        total += line.debit
                    }
                }
            }
        }
        return total
    }

    val totalMonthlyBudgetLimit: Double by lazy {
        budgets.sumOf { it.monthlyLimit }
    }

    val totalMonthlyBudgetSpent: Double
        get() = budgets.sumOf { getMonthlySpentForAccount(it.accountId) }

    val overBudgetCount: Int
        get() = budgets.count { it.isOverBudget(getMonthlySpentForAccount(it.accountId)) }

    val totalAssets: Double by lazy {
        accounts
            .filter { it.category == AccountCategory.ASSET && it.id != "acc_vault" }
            .sumOf { getAccountBalance(it.id) }
            .coerceAtLeast(0.0)
    }

    // Single-pass O(N) pre-computed ledger aggregates to avoid repeated flatMap/filter scans during recomposition
    private val aggregates: LedgerAggregates by lazy {
        var incomeKasab = 0.0
        var incomeNonKasab = 0.0
        var consumptionExpense = 0.0
        var purifiedInfaq = 0.0
        var disbursedInfaq = 0.0
        var internalTransfer = 0.0
        var syubhatNet = 0.0
        val kasabMap = mutableMapOf<String, Double>()
        val nonKasabMap = mutableMapOf<String, Double>()
        val expenseMap = mutableMapOf<String, Double>()

        for (entry in journalEntries) {
            val type = entry.transactionType
            if (type == "TRANSFER") {
                internalTransfer += entry.totalDebit
            }
            for (line in entry.lines) {
                val accId = line.accountId
                if (accId == "acc_syubhat") {
                    syubhatNet += (line.credit - line.debit)
                }
                if (accId == "acc_vault") {
                    purifiedInfaq += line.credit
                }
                if (type == "INFAQ_PAYOUT" &&
                    (accId == "acc_vault" || accId == "acc_disbursed" || accId == "acc_sedekah_extra")
                ) {
                    disbursedInfaq += line.debit
                }
                val acc = accountById[accId]
                if (type == "INFLOW" && acc != null) {
                    when (acc.category) {
                        AccountCategory.INCOME_KASAB -> {
                            incomeKasab += line.credit
                            kasabMap[accId] = (kasabMap[accId] ?: 0.0) + line.credit
                        }
                        AccountCategory.INCOME_NON_KASAB -> {
                            incomeNonKasab += line.credit
                            nonKasabMap[accId] = (nonKasabMap[accId] ?: 0.0) + line.credit
                        }
                        else -> Unit
                    }
                } else if (type == "EXPENSE" && acc != null &&
                    acc.category == AccountCategory.EXPENSE && acc.id != "acc_disbursed"
                ) {
                    consumptionExpense += line.debit
                    expenseMap[accId] = (expenseMap[accId] ?: 0.0) + line.debit
                }
            }
        }

        LedgerAggregates(
            totalIncomeKasab = incomeKasab,
            totalIncomeNonKasab = incomeNonKasab,
            totalConsumptionExpense = consumptionExpense,
            totalPurifiedInfaq = purifiedInfaq,
            totalDisbursedInfaq = disbursedInfaq,
            totalInternalTransfer = internalTransfer,
            quarantineSyubhatBalance = syubhatNet.coerceAtLeast(0.0),
            kasabTotalsByAccount = kasabMap,
            nonKasabTotalsByAccount = nonKasabMap,
            expenseTotalsByAccount = expenseMap
        )
    }

    val totalInternalTransfer: Double
        get() = aggregates.totalInternalTransfer

    val virtualInfaqVaultBalance: Double
        get() = if (isPeriodScoped) {
            (scopedVaultCarryOverBalance + getAccountBalance("acc_vault")).coerceAtLeast(0.0)
        } else {
            getAccountBalance("acc_vault")
        }

    val quarantineSyubhatBalance: Double
        get() = aggregates.quarantineSyubhatBalance

    val totalIncomeKasab: Double
        get() = aggregates.totalIncomeKasab

    val totalIncomeNonKasab: Double
        get() = aggregates.totalIncomeNonKasab

    val totalConsumptionExpense: Double
        get() = aggregates.totalConsumptionExpense

    val totalPurifiedInfaq: Double
        get() = aggregates.totalPurifiedInfaq

    val totalDisbursedInfaq: Double
        get() = aggregates.totalDisbursedInfaq

    val netSavingsAmount: Double
        get() = (totalIncomeKasab + totalIncomeNonKasab - totalConsumptionExpense - totalPurifiedInfaq)

    private val kasabBreakdownCache: List<Pair<Account, Double>> by lazy {
        aggregates.kasabTotalsByAccount.entries
            .mapNotNull { (accId, sum) ->
                val acc = accountById[accId]
                if (acc != null && sum > 0.0) Pair(acc, sum) else null
            }
            .sortedByDescending { it.second }
    }

    private val nonKasabBreakdownCache: List<Pair<Account, Double>> by lazy {
        aggregates.nonKasabTotalsByAccount.entries
            .mapNotNull { (accId, sum) ->
                val acc = accountById[accId]
                if (acc != null && sum > 0.0) Pair(acc, sum) else null
            }
            .sortedByDescending { it.second }
    }

    private val expenseBreakdownCache: List<Pair<Account, Double>> by lazy {
        aggregates.expenseTotalsByAccount.entries
            .mapNotNull { (accId, sum) ->
                val acc = accountById[accId]
                if (acc != null && sum > 0.0) Pair(acc, sum) else null
            }
            .sortedByDescending { it.second }
    }

    fun getKasabBreakdown(): List<Pair<Account, Double>> = kasabBreakdownCache

    fun getNonKasabBreakdown(): List<Pair<Account, Double>> = nonKasabBreakdownCache

    fun getExpenseBreakdown(): List<Pair<Account, Double>> = expenseBreakdownCache

    /**
     * Spiritual Liquidity Index (SLI)
     * Rasio kedermawanan vs pengeluaran konsumsi gaya hidup
     */
    val spiritualLiquidityIndex: Double
        get() {
            val consumption = totalConsumptionExpense
            if (consumption <= 0.0) return if (totalPurifiedInfaq > 0) 100.0 else 0.0
            return (totalPurifiedInfaq / consumption) * 100.0
        }

    val infaqSliAnalysis: InfaqSliComprehensiveAnalysis by lazy {
        InfaqSliAnalysisCalculator.analyze(
            accounts = accounts,
            journalEntries = journalEntries,
            rules = rules,
            totalIncomeKasab = totalIncomeKasab,
            totalIncomeNonKasab = totalIncomeNonKasab,
            totalConsumptionExpense = totalConsumptionExpense,
            totalPurifiedInfaq = totalPurifiedInfaq,
            virtualInfaqVaultBalance = virtualInfaqVaultBalance,
            rezekiNonTunaiList = rezekiNonTunaiList,
            isCustomPeriodScoped = isPeriodScoped,
            carryOverVaultBalance = scopedVaultCarryOverBalance
        )
    }

    val isNisabReached: Boolean
        get() = totalAssets >= nisabThreshold

    val zakatObligationLunar: Double
        get() = if (isNisabReached) totalAssets * 0.025 else 0.0 // 2.500% Lunar (354 Hari)

    val zakatObligationSolar: Double
        get() = if (isNisabReached) totalAssets * 0.02577 else 0.0 // 2.577% Solar (365 Hari)

    val totalZakatReportPayable: Double
        get() = zakatMaal.zakatAmount + zakatFitrah.totalFitrahRupiah

    val zakatMaalAutoSummary: ZakatMaalAutoSummary by lazy {
        ZakatMaalAccountEngine.evaluate(
            wallets = wallets,
            accountBalances = accountBalances,
            ibadahGoals = ibadahGoals,
            qardhRecords = qardhRecords,
            zakatMaal = zakatMaal,
            zakatProfesi = zakatProfesi,
            zakatPerniagaan = zakatPerniagaan,
            zakatFitrah = zakatFitrah,
            zakatRikaz = zakatRikaz,
            goldPricePerGram = goldPricePerGram,
            shariahConfig = shariahConfig,
            haulStartDateMillis = haulStartDate,
            config = zakatReserveAutoConfig,
            commodities = zakatCommodities
        )
    }

    val totalZakatDisbursedRecorded: Double by lazy {
        infaqDistributions
            .filter {
                it.programName.contains("zakat", ignoreCase = true) ||
                    it.notes.contains("zakat", ignoreCase = true)
            }
            .sumOf { it.amount }
    }
}
