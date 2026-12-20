package com.example.core.analytics

import androidx.compose.runtime.Immutable
import kotlin.math.ceil

@Immutable
data class ScenarioInput(
    val extraMonthlySavingIdr: Double = 0.0,
    val goldPriceChangePercent: Double = 0.0,
    val expenseReductionPercent: Double = 0.0
)

@Immutable
data class ScenarioSimulationResult(
    val baselineAssetsAtHaul: Double,
    val simulatedAssetsAtHaul: Double,
    val haulAssetsDelta: Double,
    val baselineNisabThreshold: Double,
    val simulatedNisabThreshold: Double,
    val simulatedGoldPricePerGram: Double,
    val baselineWillMeetNisab: Boolean,
    val simulatedWillMeetNisab: Boolean,
    val baselineZakatAtHaul: Double,
    val simulatedZakatAtHaul: Double,
    val zakatDelta: Double,
    val simulatedMonthlyExpense: Double,
    val simulatedMonthlyNetSavings: Double,
    val baselineCoverageMonths: Double,
    val simulatedCoverageMonths: Double,
    val simulatedMonthsTo6MoEmergency: Int?
)

/**
 * Mesin simulasi "What-If" untuk memproyeksikan dampak perubahan tabungan bulanan,
 * efisiensi belanja, serta fluktuasi harga emas terhadap Nisab, kewajiban Zakat Maal saat Haul,
 * dan ketahanan dana darurat rumah tangga syariah.
 */
object ShariahScenarioSimulatorEngine {

    fun simulate(
        baseline: ShariahFinancialProjection,
        currentGoldPricePerGram: Double,
        input: ScenarioInput
    ): ScenarioSimulationResult {
        val extraSaving = input.extraMonthlySavingIdr.coerceAtLeast(0.0)
        val goldPct = input.goldPriceChangePercent.coerceIn(-50.0, 100.0)
        val expenseReductionPct = input.expenseReductionPercent.coerceIn(0.0, 75.0)

        val goldMultiplier = 1.0 + (goldPct / 100.0)
        val simulatedGoldPrice = (currentGoldPricePerGram * goldMultiplier).coerceAtLeast(100_000.0)
        val simulatedNisab = (baseline.nisabThreshold * goldMultiplier).coerceAtLeast(1.0)

        val simulatedMonthlyExpense =
            (baseline.monthlyEssentialNeed * (1.0 - expenseReductionPct / 100.0)).coerceAtLeast(0.0)
        val expenseSavingDelta = (baseline.monthlyEssentialNeed - simulatedMonthlyExpense).coerceAtLeast(0.0)
        val simulatedNetSavings = baseline.projectedMonthlyNetSavings + extraSaving + expenseSavingDelta

        val simulatedAssetsAtHaul =
            (baseline.currentAssets + (simulatedNetSavings * baseline.remainingLunarMonths)).coerceAtLeast(0.0)
        val simulatedWillMeetNisab = simulatedAssetsAtHaul >= simulatedNisab
        val simulatedZakatAtHaul = if (simulatedWillMeetNisab) simulatedAssetsAtHaul * 0.025 else 0.0

        val simulatedCoverageMonths = if (simulatedMonthlyExpense > 0.0) {
            baseline.netUsableLiquidCash / simulatedMonthlyExpense
        } else {
            baseline.currentCoverageMonths
        }

        val target6 = simulatedMonthlyExpense * 6.0
        val shortfall6 = (target6 - baseline.netUsableLiquidCash).coerceAtLeast(0.0)
        val simulatedMonthsTo6MoEmergency = when {
            simulatedMonthlyExpense <= 0.0 -> 0
            shortfall6 <= 0.0 -> 0
            simulatedNetSavings > 0.0 -> ceil(shortfall6 / simulatedNetSavings).toInt()
            else -> null
        }

        return ScenarioSimulationResult(
            baselineAssetsAtHaul = baseline.projectedAssetsAtHaul,
            simulatedAssetsAtHaul = simulatedAssetsAtHaul,
            haulAssetsDelta = simulatedAssetsAtHaul - baseline.projectedAssetsAtHaul,
            baselineNisabThreshold = baseline.nisabThreshold,
            simulatedNisabThreshold = simulatedNisab,
            simulatedGoldPricePerGram = simulatedGoldPrice,
            baselineWillMeetNisab = baseline.willMeetNisabAtHaul,
            simulatedWillMeetNisab = simulatedWillMeetNisab,
            baselineZakatAtHaul = baseline.projectedZakatLunarAtHaul,
            simulatedZakatAtHaul = simulatedZakatAtHaul,
            zakatDelta = simulatedZakatAtHaul - baseline.projectedZakatLunarAtHaul,
            simulatedMonthlyExpense = simulatedMonthlyExpense,
            simulatedMonthlyNetSavings = simulatedNetSavings,
            baselineCoverageMonths = baseline.currentCoverageMonths,
            simulatedCoverageMonths = simulatedCoverageMonths,
            simulatedMonthsTo6MoEmergency = simulatedMonthsTo6MoEmergency
        )
    }
}
