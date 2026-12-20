package com.example.presentation.screens.tactical

import androidx.compose.runtime.Immutable
import com.example.core.accounting.Account
import com.example.core.accounting.JournalEntry
import com.example.core.state.AmanahLedgerUiState
import java.util.Calendar
import java.util.Date
import kotlin.math.abs

enum class TacticalRadarCategory(val label: String, val tagSuffix: String) {
    ALL("Semua", "all"),
    INFAQ("Infaq", "infaq"),
    ZAKAT("Zakat", "zakat"),
    OPERASIONAL("Operasional", "operasional"),
    TABUNGAN("Tabungan", "tabungan")
}

@Immutable
data class TacticalRadarBlip(
    val id: String,
    val category: TacticalRadarCategory,
    val angleDeg: Float,
    val normalizedRadius: Float,
    val amount: Double,
    val label: String,
    val dateMillis: Long,
    val isPrimaryAccent: Boolean = false
)

@Immutable
data class TacticalRadarSnapshot(
    val selectedCategory: TacticalRadarCategory,
    val blips: List<TacticalRadarBlip>,
    val categoryCounts: Map<TacticalRadarCategory, Int>,
    val matchingCount: Int,
    val totalFilteredAmount: Double,
    val haulDaysRemaining: Int,
    val haulProgress: Float,
    val nisabProgress: Float,
    val nisabPercent: Int,
    val isNisabReached: Boolean,
    val isHaulComplete: Boolean
)

enum class RadarIsrafStatus {
    OVER_BUDGET,
    WARNING,
    SAFE
}

@Immutable
data class RadarBudgetDeviationItem(
    val accountId: String,
    val categoryName: String,
    val monthlyLimit: Double,
    val spentThisMonth: Double,
    val usagePercent: Int,
    val excessAmount: Double,
    val status: RadarIsrafStatus
)

@Immutable
data class RadarInspectTransactionItem(
    val id: String,
    val category: TacticalRadarCategory,
    val title: String,
    val transactionType: String,
    val amount: Double,
    val dateMillis: Long,
    val hijriLabel: String,
    val accountName: String,
    val isIsrafFlagged: Boolean = false,
    val budgetUsagePercent: Int? = null
)

@Immutable
data class TacticalRadarInspectionReport(
    val selectedCategory: TacticalRadarCategory,
    val filteredTransactions: List<RadarInspectTransactionItem>,
    val totalFilteredAmount: Double,
    val budgetDeviations: List<RadarBudgetDeviationItem>,
    val overBudgetCount: Int,
    val warningBudgetCount: Int,
    val totalExcessIsrafAmount: Double,
    val israfThresholdPercent: Int
)

object TacticalRadarEngine {

    private val ZAKAT_ACCOUNT_IDS = setOf("acc_zakat_payable", "acc_zakat", "acc_zakat_exp")
    private val DIRECT_INFAQ_ACCOUNT_IDS = setOf("acc_disbursed", "acc_infaq_exp", "acc_charity", "acc_sedekah_extra")
    private val TABUNGAN_ACCOUNT_IDS = setOf("acc_bank_special", "acc_gold", "acc_savings", "acc_ibadah")
    private val INFAQ_TX_TYPES = setOf("INFAQ_PAYOUT", "INFAQ_SEDEKAH", "SEDEKAH", "SEDEKAH_SUBUH", "DISBURSE")

    private const val MAX_DISPLAYED_BLIPS = 18

    private data class CandidatePoint(
        val id: String,
        val category: TacticalRadarCategory,
        val amount: Double,
        val label: String,
        val dateMillis: Long,
        val hijriDay: Int,
        val isPrimaryAccent: Boolean
    )

    fun buildSnapshot(
        state: AmanahLedgerUiState,
        selectedCategory: TacticalRadarCategory,
        nowMillis: Long = System.currentTimeMillis()
    ): TacticalRadarSnapshot {
        val haulDays = if (state.haulStartDate != null) {
            val daysElapsed = ((nowMillis - state.haulStartDate) / (1000L * 60 * 60 * 24)).toInt()
            maxOf(0, 354 - daysElapsed)
        } else {
            354
        }
        val nisabThreshold = state.nisabThreshold.coerceAtLeast(1.0)
        val nisabRatio = (state.totalAssets / nisabThreshold).toFloat().coerceIn(0f, 1f)
        val nisabPercent = ((state.totalAssets / nisabThreshold) * 100.0).toInt().coerceAtLeast(0)
        val haulProgress = ((354 - haulDays).toFloat() / 354f).coerceIn(0f, 1f)
        val isHaulComplete = state.isNisabReached && haulDays == 0

        val accountMap = state.accounts.associateBy { it.id }

        val infaqPoints = mutableListOf<CandidatePoint>()
        val zakatPoints = mutableListOf<CandidatePoint>()
        val operasionalPoints = mutableListOf<CandidatePoint>()
        val tabunganPoints = mutableListOf<CandidatePoint>()

        // Index timestamp+amount dari journalEntries tabungan agar deposit ibadah tidak terduplikasi
        val recordedSavingFingerprints = HashSet<String>()

        for (entry in state.journalEntries) {
            val primaryCategory = classifyPrimaryCategory(entry, accountMap)
            val entryAmount = abs(entry.primaryAmount)
            val desc = entry.description.ifBlank { entry.transactionType }
            val dateMs = entry.gregorianDate.time

            when (primaryCategory) {
                TacticalRadarCategory.ZAKAT -> {
                    zakatPoints.add(
                        CandidatePoint(
                            id = "zakat_${entry.id}",
                            category = TacticalRadarCategory.ZAKAT,
                            amount = entryAmount,
                            label = desc,
                            dateMillis = dateMs,
                            hijriDay = entry.hijriDay,
                            isPrimaryAccent = true
                        )
                    )
                }
                TacticalRadarCategory.INFAQ -> {
                    infaqPoints.add(
                        CandidatePoint(
                            id = "infaq_${entry.id}",
                            category = TacticalRadarCategory.INFAQ,
                            amount = entryAmount,
                            label = desc,
                            dateMillis = dateMs,
                            hijriDay = entry.hijriDay,
                            isPrimaryAccent = false
                        )
                    )
                }
                TacticalRadarCategory.TABUNGAN -> {
                    recordedSavingFingerprints.add("${dateMs / 60000L}_${entryAmount.toLong()}")
                    tabunganPoints.add(
                        CandidatePoint(
                            id = "tabungan_${entry.id}",
                            category = TacticalRadarCategory.TABUNGAN,
                            amount = entryAmount,
                            label = desc,
                            dateMillis = dateMs,
                            hijriDay = entry.hijriDay,
                            isPrimaryAccent = false
                        )
                    )
                }
                TacticalRadarCategory.OPERASIONAL -> {
                    operasionalPoints.add(
                        CandidatePoint(
                            id = "ops_${entry.id}",
                            category = TacticalRadarCategory.OPERASIONAL,
                            amount = entryAmount,
                            label = desc,
                            dateMillis = dateMs,
                            hijriDay = entry.hijriDay,
                            isPrimaryAccent = entry.transactionType == "EXPENSE"
                        )
                    )
                    // Jika pemasukan/pengeluaran juga menyumbang Infaq Vault, tampilkan porsi Vault pada filter Infaq
                    val vaultCredit = entry.lines.filter { it.accountId == "acc_vault" }.sumOf { it.credit }
                    if (vaultCredit > 0.0) {
                        infaqPoints.add(
                            CandidatePoint(
                                id = "infaq_vault_${entry.id}",
                                category = TacticalRadarCategory.INFAQ,
                                amount = vaultCredit,
                                label = "Alokasi Vault: $desc",
                                dateMillis = dateMs,
                                hijriDay = entry.hijriDay,
                                isPrimaryAccent = false
                            )
                        )
                    }
                }
                TacticalRadarCategory.ALL -> Unit
            }
        }

        // Sertakan setoran IbadahGoal yang belum tercatat sebagai entri terpisah pada jurnal tabungan
        for (deposit in state.ibadahDeposits) {
            val fp = "${deposit.dateMillis / 60000L}_${abs(deposit.amount).toLong()}"
            if (fp !in recordedSavingFingerprints && deposit.amount > 0.0) {
                tabunganPoints.add(
                    CandidatePoint(
                        id = "tabungan_dep_${deposit.id}",
                        category = TacticalRadarCategory.TABUNGAN,
                        amount = abs(deposit.amount),
                        label = deposit.note.ifBlank { "Setoran Target Ibadah" },
                        dateMillis = deposit.dateMillis,
                        hijriDay = 15,
                        isPrimaryAccent = false
                    )
                )
            }
        }

        val allUniqueCount = zakatPoints.size +
            infaqPoints.count { !it.id.startsWith("infaq_vault_") } +
            operasionalPoints.size +
            tabunganPoints.size

        val categoryCounts = mapOf(
            TacticalRadarCategory.ALL to allUniqueCount,
            TacticalRadarCategory.INFAQ to infaqPoints.size,
            TacticalRadarCategory.ZAKAT to zakatPoints.size,
            TacticalRadarCategory.OPERASIONAL to operasionalPoints.size,
            TacticalRadarCategory.TABUNGAN to tabunganPoints.size
        )

        val selectedPoints = when (selectedCategory) {
            TacticalRadarCategory.ALL -> {
                (zakatPoints +
                    infaqPoints.filter { !it.id.startsWith("infaq_vault_") } +
                    operasionalPoints +
                    tabunganPoints
                ).sortedByDescending { it.dateMillis }
            }
            TacticalRadarCategory.INFAQ -> infaqPoints.sortedByDescending { it.dateMillis }
            TacticalRadarCategory.ZAKAT -> zakatPoints.sortedByDescending { it.dateMillis }
            TacticalRadarCategory.OPERASIONAL -> operasionalPoints.sortedByDescending { it.dateMillis }
            TacticalRadarCategory.TABUNGAN -> tabunganPoints.sortedByDescending { it.dateMillis }
        }

        val totalFilteredAmount = selectedPoints.sumOf { it.amount }
        val matchingCount = selectedPoints.size
        val displayedPoints = selectedPoints.take(MAX_DISPLAYED_BLIPS)
        val blips = mapToPolarBlips(displayedPoints, selectedCategory)

        return TacticalRadarSnapshot(
            selectedCategory = selectedCategory,
            blips = blips,
            categoryCounts = categoryCounts,
            matchingCount = matchingCount,
            totalFilteredAmount = totalFilteredAmount,
            haulDaysRemaining = haulDays,
            haulProgress = haulProgress,
            nisabProgress = nisabRatio,
            nisabPercent = nisabPercent,
            isNisabReached = state.isNisabReached,
            isHaulComplete = isHaulComplete
        )
    }

    fun buildInspectionReport(
        state: AmanahLedgerUiState,
        selectedCategory: TacticalRadarCategory,
        nowMillis: Long = System.currentTimeMillis()
    ): TacticalRadarInspectionReport {
        val accountMap = state.accounts.associateBy { it.id }
        val budgetByAccountId = state.budgets.associateBy { it.accountId }
        val israfThreshold = state.israfWarningThresholdPercent.coerceIn(1, 100)

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val currentMonth = cal.get(Calendar.MONTH)
        val currentYear = cal.get(Calendar.YEAR)

        // Hitung penggunaan anggaran per akun pada bulan berjalan untuk deteksi israf
        val budgetDeviations = state.budgets.map { budget ->
            val spent = state.getMonthlySpentForAccount(budget.accountId, currentMonth, currentYear)
            val usagePct = if (budget.monthlyLimit > 0.0) {
                ((spent / budget.monthlyLimit) * 100.0).toInt().coerceAtLeast(0)
            } else {
                0
            }
            val status = when {
                budget.monthlyLimit > 0.0 && spent > budget.monthlyLimit -> RadarIsrafStatus.OVER_BUDGET
                budget.monthlyLimit > 0.0 && usagePct >= israfThreshold -> RadarIsrafStatus.WARNING
                else -> RadarIsrafStatus.SAFE
            }
            val excess = (spent - budget.monthlyLimit).coerceAtLeast(0.0)
            RadarBudgetDeviationItem(
                accountId = budget.accountId,
                categoryName = budget.categoryName,
                monthlyLimit = budget.monthlyLimit,
                spentThisMonth = spent,
                usagePercent = usagePct,
                excessAmount = excess,
                status = status
            )
        }.sortedWith(
            compareByDescending<RadarBudgetDeviationItem> { it.status == RadarIsrafStatus.OVER_BUDGET }
                .thenByDescending { it.status == RadarIsrafStatus.WARNING }
                .thenByDescending { it.usagePercent }
        )

        val deviationByAccountId = budgetDeviations.associateBy { it.accountId }
        val recordedSavingFingerprints = HashSet<String>()
        val items = mutableListOf<RadarInspectTransactionItem>()

        for (entry in state.journalEntries) {
            val primaryCategory = classifyPrimaryCategory(entry, accountMap)
            val dateMs = entry.gregorianDate.time
            val desc = entry.description.ifBlank { entry.transactionType }
            val hijriLabel = "${entry.hijriDay}/${entry.hijriMonth}/${entry.hijriYear} H"

            if (primaryCategory == TacticalRadarCategory.TABUNGAN) {
                recordedSavingFingerprints.add("${dateMs / 60000L}_${abs(entry.primaryAmount).toLong()}")
            }

            // Cek akun belanja untuk deteksi israf bila transaksi EXPENSE
            val matchedBudgetDev = if (entry.transactionType == "EXPENSE") {
                entry.lines
                    .asSequence()
                    .filter { it.debit > 0.0 }
                    .mapNotNull { deviationByAccountId[it.accountId] }
                    .maxByOrNull { it.usagePercent }
            } else {
                null
            }
            val isIsrafFlagged = matchedBudgetDev != null &&
                (matchedBudgetDev.status == RadarIsrafStatus.OVER_BUDGET || matchedBudgetDev.status == RadarIsrafStatus.WARNING)

            val primaryAccName = entry.lines
                .firstOrNull { budgetByAccountId.containsKey(it.accountId) || it.accountId != "acc_cash" }
                ?.let { accountMap[it.accountId]?.name }
                ?: matchedBudgetDev?.categoryName
                ?: entry.transactionType

            val matchesPrimary = selectedCategory == TacticalRadarCategory.ALL || primaryCategory == selectedCategory
            if (matchesPrimary) {
                items.add(
                    RadarInspectTransactionItem(
                        id = "${primaryCategory.tagSuffix}_${entry.id}",
                        category = primaryCategory,
                        title = desc,
                        transactionType = entry.transactionType,
                        amount = abs(entry.primaryAmount),
                        dateMillis = dateMs,
                        hijriLabel = hijriLabel,
                        accountName = primaryAccName,
                        isIsrafFlagged = isIsrafFlagged,
                        budgetUsagePercent = matchedBudgetDev?.usagePercent
                    )
                )
            } else if (selectedCategory == TacticalRadarCategory.INFAQ && primaryCategory == TacticalRadarCategory.OPERASIONAL) {
                val vaultCredit = entry.lines.filter { it.accountId == "acc_vault" }.sumOf { it.credit }
                if (vaultCredit > 0.0) {
                    items.add(
                        RadarInspectTransactionItem(
                            id = "infaq_vault_${entry.id}",
                            category = TacticalRadarCategory.INFAQ,
                            title = "Alokasi Vault: $desc",
                            transactionType = "VAULT_INFAQ",
                            amount = vaultCredit,
                            dateMillis = dateMs,
                            hijriLabel = hijriLabel,
                            accountName = "Virtual Infaq Vault",
                            isIsrafFlagged = false,
                            budgetUsagePercent = null
                        )
                    )
                }
            }
        }

        if (selectedCategory == TacticalRadarCategory.ALL || selectedCategory == TacticalRadarCategory.TABUNGAN) {
            for (deposit in state.ibadahDeposits) {
                val fp = "${deposit.dateMillis / 60000L}_${abs(deposit.amount).toLong()}"
                if (fp !in recordedSavingFingerprints && deposit.amount > 0.0) {
                    items.add(
                        RadarInspectTransactionItem(
                            id = "tabungan_dep_${deposit.id}",
                            category = TacticalRadarCategory.TABUNGAN,
                            title = deposit.note.ifBlank { "Setoran Target Ibadah" },
                            transactionType = "IBADAH_DEPOSIT",
                            amount = abs(deposit.amount),
                            dateMillis = deposit.dateMillis,
                            hijriLabel = AmanahFormattersSafeDate.formatDateShort(deposit.dateMillis),
                            accountName = "Tabungan Target Ibadah",
                            isIsrafFlagged = false,
                            budgetUsagePercent = null
                        )
                    )
                }
            }
        }

        val sortedItems = items.sortedByDescending { it.dateMillis }
        val overCount = budgetDeviations.count { it.status == RadarIsrafStatus.OVER_BUDGET }
        val warnCount = budgetDeviations.count { it.status == RadarIsrafStatus.WARNING }
        val totalExcess = budgetDeviations.sumOf { it.excessAmount }

        return TacticalRadarInspectionReport(
            selectedCategory = selectedCategory,
            filteredTransactions = sortedItems,
            totalFilteredAmount = sortedItems.sumOf { it.amount },
            budgetDeviations = budgetDeviations,
            overBudgetCount = overCount,
            warningBudgetCount = warnCount,
            totalExcessIsrafAmount = totalExcess,
            israfThresholdPercent = israfThreshold
        )
    }

    private object AmanahFormattersSafeDate {
        fun formatDateShort(millis: Long): String {
            val sdf = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.forLanguageTag("id-ID"))
            return sdf.format(Date(millis))
        }
    }

    fun classifyPrimaryCategory(
        entry: JournalEntry,
        accountMap: Map<String, Account>
    ): TacticalRadarCategory {
        val txType = entry.transactionType.uppercase()
        val descLower = entry.description.lowercase()

        val isZakat = txType == "ZAKAT" ||
            entry.lines.any { it.accountId in ZAKAT_ACCOUNT_IDS } ||
            descLower.contains("zakat")
        if (isZakat) return TacticalRadarCategory.ZAKAT

        val isDirectInfaq = txType in INFAQ_TX_TYPES ||
            entry.lines.any { it.accountId in DIRECT_INFAQ_ACCOUNT_IDS && (it.debit > 0.0 || it.credit > 0.0) } ||
            descLower.contains("infaq") ||
            descLower.contains("sedekah") ||
            descLower.contains("wakaf")
        if (isDirectInfaq) return TacticalRadarCategory.INFAQ

        val hasTabunganAccount = entry.lines.any { line ->
            val accId = line.accountId
            if (accId in TABUNGAN_ACCOUNT_IDS) return@any true
            val accName = accountMap[accId]?.name.orEmpty().lowercase()
            accName.contains("tabungan") || accName.contains("emas") || accName.contains("simpanan") || accName.contains("ibadah")
        }
        val isTabungan = txType == "TRANSFER" ||
            txType == "TABUNGAN" ||
            txType == "SAVING" ||
            hasTabunganAccount ||
            descLower.contains("tabungan") ||
            descLower.contains("nabung") ||
            descLower.contains("target ibadah") ||
            descLower.contains("dana darurat")
        if (isTabungan) return TacticalRadarCategory.TABUNGAN

        return TacticalRadarCategory.OPERASIONAL
    }

    private fun mapToPolarBlips(
        points: List<CandidatePoint>,
        selectedCategory: TacticalRadarCategory
    ): List<TacticalRadarBlip> {
        if (points.isEmpty()) return emptyList()
        val maxAmount = points.maxOf { it.amount }.coerceAtLeast(1.0)

        return if (selectedCategory == TacticalRadarCategory.ALL) {
            val groupedByCategory = points.groupBy { it.category }
            points.map { point ->
                val catList = groupedByCategory[point.category].orEmpty()
                val idxInCat = catList.indexOf(point).coerceAtLeast(0)
                val catCount = catList.size.coerceAtLeast(1)
                val sectorStart = when (point.category) {
                    TacticalRadarCategory.ZAKAT -> -82f
                    TacticalRadarCategory.INFAQ -> 8f
                    TacticalRadarCategory.OPERASIONAL -> 98f
                    TacticalRadarCategory.TABUNGAN -> 188f
                    TacticalRadarCategory.ALL -> -82f
                }
                val sectorSpan = 72f
                val stepAngle = if (catCount == 1) {
                    sectorSpan / 2f
                } else {
                    (idxInCat.toFloat() / (catCount - 1).coerceAtLeast(1)) * sectorSpan
                }
                val microOffset = ((point.hijriDay % 5) - 2) * 1.8f
                val angle = sectorStart + stepAngle + microOffset
                val magnitudeRatio = (point.amount / maxAmount).toFloat().coerceIn(0.05f, 1f)
                val radius = (1f - magnitudeRatio) * 0.66f + 0.18f

                TacticalRadarBlip(
                    id = point.id,
                    category = point.category,
                    angleDeg = angle,
                    normalizedRadius = radius.coerceIn(0.16f, 0.86f),
                    amount = point.amount,
                    label = point.label,
                    dateMillis = point.dateMillis,
                    isPrimaryAccent = point.isPrimaryAccent
                )
            }
        } else {
            val total = points.size.coerceAtLeast(1)
            points.mapIndexed { index, point ->
                val baseAngle = -90f + (index.toFloat() / total) * 360f
                val microOffset = ((point.hijriDay % 7) - 3) * 2.5f
                val magnitudeRatio = (point.amount / maxAmount).toFloat().coerceIn(0.05f, 1f)
                val radius = (1f - magnitudeRatio) * 0.66f + 0.18f

                TacticalRadarBlip(
                    id = point.id,
                    category = point.category,
                    angleDeg = baseAngle + microOffset,
                    normalizedRadius = radius.coerceIn(0.16f, 0.86f),
                    amount = point.amount,
                    label = point.label,
                    dateMillis = point.dateMillis,
                    isPrimaryAccent = point.isPrimaryAccent
                )
            }
        }
    }
}
