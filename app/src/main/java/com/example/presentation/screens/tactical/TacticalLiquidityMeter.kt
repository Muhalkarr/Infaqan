package com.example.presentation.screens.tactical

import androidx.compose.runtime.Immutable
import com.example.core.state.AmanahLedgerUiState
import java.util.Locale
import kotlin.math.roundToInt

enum class TacticalSignalMeterMode(val label: String, val tagSuffix: String) {
    SLI("SLI", "sli"),
    LIQUIDITY("LIKUIDITAS", "liquidity")
}

enum class TacticalSignalHealth {
    OPTIMAL,
    BALANCED,
    WARNING,
    CRITICAL
}

@Immutable
data class TacticalLiquidityMeterState(
    val mode: TacticalSignalMeterMode,
    val activeSegments: Int,
    val totalSegments: Int = 16,
    val fillRatio: Float,
    val health: TacticalSignalHealth,
    val statusBadge: String,
    val primaryMetricLabel: String,
    val subCaption: String
)

object TacticalLiquidityMeterEngine {

    private const val TOTAL_SEGMENTS = 16
    private val ID_LOCALE = Locale.forLanguageTag("id-ID")

    fun compute(
        state: AmanahLedgerUiState,
        mode: TacticalSignalMeterMode
    ): TacticalLiquidityMeterState {
        return when (mode) {
            TacticalSignalMeterMode.SLI -> computeSliMeter(state)
            TacticalSignalMeterMode.LIQUIDITY -> computeCashLiquidityMeter(state)
        }
    }

    private fun computeSliMeter(state: AmanahLedgerUiState): TacticalLiquidityMeterState {
        val analysis = state.infaqSliAnalysis
        val sliPercent = state.spiritualLiquidityIndex.coerceAtLeast(0.0)
        val incomeRatio = analysis.infaqToTotalIncomePercent.coerceAtLeast(0.0)
        val targetRate = (
            if (analysis.expectedBlendedIncomeRatePercent > 0.0) {
                analysis.expectedBlendedIncomeRatePercent
            } else {
                state.defaultInfaqRate * 100.0
            }
            ).coerceAtLeast(2.5)

        // Skala penuh 16 segmen = 2x target tarif aktif (minimal 10%) sehingga mencapai target = 8 segmen (50%)
        val fullScalePercent = (targetRate * 2.0).coerceAtLeast(10.0)
        val fillRatio = (sliPercent / fullScalePercent).toFloat().coerceIn(0f, 1f)
        val activeSegments = if (sliPercent <= 0.0) {
            0
        } else {
            (fillRatio * TOTAL_SEGMENTS).roundToInt().coerceIn(1, TOTAL_SEGMENTS)
        }

        val (health, badge) = when {
            sliPercent <= 0.0 -> TacticalSignalHealth.CRITICAL to "0% // KOSONG"
            analysis.isMeetingIncomeRuleTarget && activeSegments >= 12 -> TacticalSignalHealth.OPTIMAL to "SLI OPTIMAL"
            analysis.isMeetingIncomeRuleTarget || sliPercent >= targetRate -> TacticalSignalHealth.BALANCED to "TARGET MET"
            else -> TacticalSignalHealth.WARNING to "BELOW TARGET"
        }

        val metricLabel = "SLI ${fmtPct(sliPercent)}% • ${fmtPct(incomeRatio)}% dr Pendapatan"
        val caption = "Basis konsumsi vs target ${fmtPct(targetRate)}% • Ketuk untuk Audit SLI"

        return TacticalLiquidityMeterState(
            mode = TacticalSignalMeterMode.SLI,
            activeSegments = activeSegments,
            totalSegments = TOTAL_SEGMENTS,
            fillRatio = fillRatio,
            health = health,
            statusBadge = badge,
            primaryMetricLabel = metricLabel,
            subCaption = caption
        )
    }

    private fun computeCashLiquidityMeter(state: AmanahLedgerUiState): TacticalLiquidityMeterState {
        val liquidCash = state.totalWalletBalance.coerceAtLeast(0.0)
        val vaultObligation = state.virtualInfaqVaultBalance.coerceAtLeast(0.0)
        val netUsableCash = liquidCash - vaultObligation
        val monthlyNeed = maxOf(state.totalMonthlyBudgetLimit, state.totalConsumptionExpense)

        if (liquidCash <= 0.0) {
            return TacticalLiquidityMeterState(
                mode = TacticalSignalMeterMode.LIQUIDITY,
                activeSegments = 0,
                totalSegments = TOTAL_SEGMENTS,
                fillRatio = 0f,
                health = TacticalSignalHealth.CRITICAL,
                statusBadge = "NO LIQUIDITY",
                primaryMetricLabel = "0,0 Bln Buffer",
                subCaption = "Belum ada saldo kas likuid pada dompet aktif"
            )
        }

        if (netUsableCash < 0.0) {
            val coverRatio = (liquidCash / vaultObligation.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
            val segments = (coverRatio * 4f).roundToInt().coerceIn(1, 4)
            return TacticalLiquidityMeterState(
                mode = TacticalSignalMeterMode.LIQUIDITY,
                activeSegments = segments,
                totalSegments = TOTAL_SEGMENTS,
                fillRatio = coverRatio * 0.25f,
                health = TacticalSignalHealth.CRITICAL,
                statusBadge = "VAULT DEFICIT",
                primaryMetricLabel = "Kas < Hak Vault (${(coverRatio * 100).toInt()}%)",
                subCaption = "Saldo kas saat ini lebih kecil dari titipan Virtual Infaq Vault"
            )
        }

        if (monthlyNeed > 0.0) {
            val coverageMonths = netUsableCash / monthlyNeed
            // Benchmark 16 segmen = dana darurat likuid 3 bulan (setelah dikurangi komitmen Vault)
            val fillRatio = (coverageMonths / 3.0).toFloat().coerceIn(0f, 1f)
            val activeSegments = if (fillRatio <= 0f) {
                0
            } else {
                (fillRatio * TOTAL_SEGMENTS).roundToInt().coerceIn(1, TOTAL_SEGMENTS)
            }
            val (health, badge) = when {
                coverageMonths >= 3.0 -> TacticalSignalHealth.OPTIMAL to "SURPLUS 3+ BLN"
                coverageMonths >= 1.0 -> TacticalSignalHealth.BALANCED to "LIKUIDITAS AMAN"
                coverageMonths >= 0.5 -> TacticalSignalHealth.WARNING to "LIKUIDITAS KETAT"
                else -> TacticalSignalHealth.CRITICAL to "BUFFER TIPIS"
            }
            val formattedMonths = if (coverageMonths >= 10.0) {
                "10.0+"
            } else {
                fmtPct(coverageMonths)
            }
            return TacticalLiquidityMeterState(
                mode = TacticalSignalMeterMode.LIQUIDITY,
                activeSegments = activeSegments,
                totalSegments = TOTAL_SEGMENTS,
                fillRatio = fillRatio,
                health = health,
                statusBadge = badge,
                primaryMetricLabel = "Ketahanan $formattedMonths Bln",
                subCaption = "Kas bersih (setelah Vault) vs kebutuhan bulanan (target 3 bln)"
            )
        }

        val nisabThreshold = state.nisabThreshold.coerceAtLeast(1.0)
        val nisabRatio = (netUsableCash / nisabThreshold).toFloat().coerceIn(0f, 1f)
        val activeSegments = if (nisabRatio <= 0f) 0 else (nisabRatio * TOTAL_SEGMENTS).roundToInt().coerceIn(1, TOTAL_SEGMENTS)
        val (health, badge) = when {
            nisabRatio >= 1f -> TacticalSignalHealth.OPTIMAL to "NISAB COVERED"
            nisabRatio >= 0.5f -> TacticalSignalHealth.BALANCED to "LIKUIDITAS CUKUP"
            else -> TacticalSignalHealth.WARNING to "BANGUN CADANGAN"
        }
        return TacticalLiquidityMeterState(
            mode = TacticalSignalMeterMode.LIQUIDITY,
            activeSegments = activeSegments,
            totalSegments = TOTAL_SEGMENTS,
            fillRatio = nisabRatio,
            health = health,
            statusBadge = badge,
            primaryMetricLabel = "${(nisabRatio * 100f).toInt()}% Ambang Nisab",
            subCaption = "Rasio kas bersih terhadap benchmark Nisab 85g emas"
        )
    }

    private fun fmtPct(value: Double): String = String.format(ID_LOCALE, "%.1f", value)
}
