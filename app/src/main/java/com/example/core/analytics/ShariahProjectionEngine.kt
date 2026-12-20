package com.example.core.analytics

import androidx.compose.runtime.Immutable
import com.example.core.accounting.AccountCategory
import com.example.core.scheduler.RecurringFrequency
import com.example.core.scheduler.RecurringType
import com.example.core.state.AmanahLedgerUiState
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.ceil

@Immutable
data class CashflowHorizonPoint(
    val monthsAhead: Int,
    val label: String,
    val projectedLiquidCash: Double,
    val emergencyReserveTarget: Double,
    val surplusOrShortfall: Double
) {
    val isEmergencyCovered: Boolean
        get() = surplusOrShortfall >= 0.0
}

@Immutable
data class ShariahFinancialProjection(
    // Basis Arus Kas Bulanan (Transaksi Rutin + Rata-rata Historis)
    val recurringMonthlyIncome: Double,
    val recurringMonthlyExpense: Double,
    val recurringMonthlyInfaq: Double,
    val activeRecurringCount: Int,
    val historicalAvgMonthlyIncome: Double,
    val historicalAvgMonthlyExpense: Double,
    val activeHistoryMonths: Int,
    val projectedMonthlyIncome: Double,
    val projectedMonthlyExpense: Double,
    val projectedMonthlyNetSavings: Double,

    // Proyeksi Haul 354 Hari & Nisab
    val currentAssets: Double,
    val nisabThreshold: Double,
    val haulDaysRemaining: Int,
    val remainingLunarMonths: Double,
    val projectedAssetsAtHaul: Double,
    val willMeetNisabAtHaul: Boolean,
    val projectedZakatLunarAtHaul: Double,
    val estimatedMonthsToReachNisab: Int?,

    // Proyeksi Kebutuhan Dana Darurat
    val netUsableLiquidCash: Double,
    val monthlyEssentialNeed: Double,
    val currentCoverageMonths: Double,
    val emergencyTarget3Months: Double,
    val emergencyTarget6Months: Double,
    val emergencyTarget12Months: Double,
    val monthsToReach6MonthEmergency: Int?,
    val horizonPoints: List<CashflowHorizonPoint>
)

object ShariahProjectionEngine {

    private const val LUNAR_DAYS_PER_YEAR = 354
    private const val LUNAR_DAYS_PER_MONTH = 29.53
    private const val WEEKS_PER_MONTH = 52.0 / 12.0
    private const val DAYS_PER_MONTH = 30.0

    fun compute(
        state: AmanahLedgerUiState,
        nowMillis: Long = System.currentTimeMillis()
    ): ShariahFinancialProjection {
        val activeRecurring = state.recurringTransactions.filter { it.isActive }
        var recurringIncome = 0.0
        var recurringExpense = 0.0
        var recurringInfaq = 0.0

        for (item in activeRecurring) {
            val monthlyFactor = when (item.frequency) {
                RecurringFrequency.DAILY -> DAYS_PER_MONTH
                RecurringFrequency.WEEKLY -> WEEKS_PER_MONTH
                RecurringFrequency.MONTHLY -> 1.0
            }
            val monthlyGross = abs(item.amount) * monthlyFactor
            when (item.type) {
                RecurringType.INCOME -> {
                    val infaqRate = item.customInfaqRate.coerceIn(0.0, 0.5)
                    val infaqPortion = monthlyGross * infaqRate
                    recurringInfaq += infaqPortion
                    recurringIncome += (monthlyGross - infaqPortion)
                }
                RecurringType.EXPENSE -> {
                    recurringExpense += monthlyGross
                }
            }
        }

        // Hitung rata-rata pemasukan & belanja konsumsi historis per bulan aktif
        val accountCategoryById = state.accounts.associate { it.id to it.category }
        val distinctMonths = HashSet<String>()
        var totalHistInflow = 0.0
        var totalHistConsumption = 0.0
        val cal = Calendar.getInstance()

        for (entry in state.journalEntries) {
            val txType = entry.transactionType
            if (txType != "INFLOW" && txType != "INCOME" && txType != "EXPENSE") continue

            cal.time = entry.gregorianDate
            val monthKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}"
            distinctMonths.add(monthKey)

            if (txType == "INFLOW" || txType == "INCOME") {
                for (line in entry.lines) {
                    val cat = accountCategoryById[line.accountId]
                    if (cat == AccountCategory.INCOME_KASAB || cat == AccountCategory.INCOME_NON_KASAB) {
                        totalHistInflow += line.credit
                    }
                }
            } else if (txType == "EXPENSE") {
                for (line in entry.lines) {
                    val cat = accountCategoryById[line.accountId]
                    if (line.accountId != "acc_disbursed" &&
                        line.accountId != "acc_vault" &&
                        (cat == null || cat == AccountCategory.EXPENSE) &&
                        line.debit > 0.0
                    ) {
                        totalHistConsumption += line.debit
                    }
                }
            }
        }

        val activeHistoryMonths = distinctMonths.size.coerceAtLeast(1)
        val historicalAvgIncome = totalHistInflow / activeHistoryMonths
        val historicalAvgExpense = totalHistConsumption / activeHistoryMonths

        // Baseline proyeksi bulanan menggabungkan komitmen rutin & rata-rata historis tanpa double-counting
        val projectedMonthlyIncome = maxOf(historicalAvgIncome, recurringIncome)
        val projectedMonthlyExpense = maxOf(
            historicalAvgExpense,
            recurringExpense,
            if (historicalAvgExpense <= 0.0 && recurringExpense <= 0.0) state.totalMonthlyBudgetLimit else 0.0
        )
        val projectedMonthlyNetSavings = projectedMonthlyIncome - projectedMonthlyExpense

        // Proyeksi Haul 354 Hari
        val haulDaysRemaining = if (state.haulStartDate != null) {
            val daysElapsed = ((nowMillis - state.haulStartDate) / (1000L * 60 * 60 * 24)).toInt().coerceAtLeast(0)
            maxOf(0, LUNAR_DAYS_PER_YEAR - daysElapsed)
        } else {
            LUNAR_DAYS_PER_YEAR
        }
        val remainingLunarMonths = haulDaysRemaining / LUNAR_DAYS_PER_MONTH
        val currentAssets = state.totalAssets.coerceAtLeast(0.0)
        val nisabThreshold = state.nisabThreshold.coerceAtLeast(1.0)
        val projectedAssetsAtHaul = (currentAssets + (projectedMonthlyNetSavings * remainingLunarMonths)).coerceAtLeast(0.0)
        val willMeetNisabAtHaul = projectedAssetsAtHaul >= nisabThreshold
        val projectedZakatLunarAtHaul = if (willMeetNisabAtHaul) projectedAssetsAtHaul * 0.025 else 0.0

        val estimatedMonthsToReachNisab = when {
            currentAssets >= nisabThreshold -> 0
            projectedMonthlyNetSavings > 0.0 -> ceil((nisabThreshold - currentAssets) / projectedMonthlyNetSavings).toInt()
            else -> null
        }

        // Proyeksi Kebutuhan Dana Darurat Beberapa Bulan ke Depan
        val liquidCash = state.totalWalletBalance.coerceAtLeast(0.0)
        val vaultCommitment = state.virtualInfaqVaultBalance.coerceAtLeast(0.0)
        val netUsableLiquidCash = (liquidCash - vaultCommitment).coerceAtLeast(0.0)
        val monthlyEssentialNeed = maxOf(projectedMonthlyExpense, state.totalMonthlyBudgetLimit)
        val currentCoverageMonths = if (monthlyEssentialNeed > 0.0) {
            netUsableLiquidCash / monthlyEssentialNeed
        } else {
            0.0
        }

        val emergencyTarget3 = monthlyEssentialNeed * 3.0
        val emergencyTarget6 = monthlyEssentialNeed * 6.0
        val emergencyTarget12 = monthlyEssentialNeed * 12.0

        val shortfall6 = (emergencyTarget6 - netUsableLiquidCash).coerceAtLeast(0.0)
        val monthsToReach6 = when {
            monthlyEssentialNeed <= 0.0 -> null
            shortfall6 <= 0.0 -> 0
            projectedMonthlyNetSavings > 0.0 -> ceil(shortfall6 / projectedMonthlyNetSavings).toInt()
            else -> null
        }

        val horizonMonths = listOf(1, 3, 6, 12)
        val horizonPoints = horizonMonths.map { months ->
            val projectedCash = (netUsableLiquidCash + (projectedMonthlyNetSavings * months)).coerceAtLeast(0.0)
            val targetNeed = monthlyEssentialNeed * months
            CashflowHorizonPoint(
                monthsAhead = months,
                label = "+$months Bln",
                projectedLiquidCash = projectedCash,
                emergencyReserveTarget = targetNeed,
                surplusOrShortfall = projectedCash - targetNeed
            )
        }

        return ShariahFinancialProjection(
            recurringMonthlyIncome = recurringIncome,
            recurringMonthlyExpense = recurringExpense,
            recurringMonthlyInfaq = recurringInfaq,
            activeRecurringCount = activeRecurring.size,
            historicalAvgMonthlyIncome = historicalAvgIncome,
            historicalAvgMonthlyExpense = historicalAvgExpense,
            activeHistoryMonths = activeHistoryMonths,
            projectedMonthlyIncome = projectedMonthlyIncome,
            projectedMonthlyExpense = projectedMonthlyExpense,
            projectedMonthlyNetSavings = projectedMonthlyNetSavings,
            currentAssets = currentAssets,
            nisabThreshold = nisabThreshold,
            haulDaysRemaining = haulDaysRemaining,
            remainingLunarMonths = remainingLunarMonths,
            projectedAssetsAtHaul = projectedAssetsAtHaul,
            willMeetNisabAtHaul = willMeetNisabAtHaul,
            projectedZakatLunarAtHaul = projectedZakatLunarAtHaul,
            estimatedMonthsToReachNisab = estimatedMonthsToReachNisab,
            netUsableLiquidCash = netUsableLiquidCash,
            monthlyEssentialNeed = monthlyEssentialNeed,
            currentCoverageMonths = currentCoverageMonths,
            emergencyTarget3Months = emergencyTarget3,
            emergencyTarget6Months = emergencyTarget6,
            emergencyTarget12Months = emergencyTarget12,
            monthsToReach6MonthEmergency = monthsToReach6,
            horizonPoints = horizonPoints
        )
    }
}
