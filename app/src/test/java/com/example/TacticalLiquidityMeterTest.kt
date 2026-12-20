package com.example

import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.budget.BudgetAllocation
import com.example.core.infaq.InfaqCalculationType
import com.example.core.infaq.InfaqRule
import com.example.core.state.AmanahLedgerUiState
import com.example.core.wallet.WalletAccount
import com.example.core.wallet.WalletType
import com.example.presentation.screens.tactical.TacticalLiquidityMeterEngine
import com.example.presentation.screens.tactical.TacticalSignalHealth
import com.example.presentation.screens.tactical.TacticalSignalMeterMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class TacticalLiquidityMeterTest {

    private fun baseAccounts() = listOf(
        Account("acc_bank", "102", "Bank Syariah", AccountCategory.ASSET),
        Account("acc_vault", "201", "Virtual Infaq Vault", AccountCategory.LIABILITY),
        Account("acc_living", "501", "Biaya Hidup", AccountCategory.EXPENSE),
        Account("acc_salary", "401", "Gaji Kasab", AccountCategory.INCOME_KASAB)
    )

    private fun baseWallets() = listOf(
        WalletAccount(
            id = "w_bank",
            name = "Bank Syariah",
            type = WalletType.BANK_SYARIAH,
            linkedAccountId = "acc_bank"
        )
    )

    @Test
    fun `empty state shows zero segments in both modes`() {
        val emptyState = AmanahLedgerUiState(accounts = baseAccounts(), wallets = baseWallets())

        val sli = TacticalLiquidityMeterEngine.compute(emptyState, TacticalSignalMeterMode.SLI)
        val liq = TacticalLiquidityMeterEngine.compute(emptyState, TacticalSignalMeterMode.LIQUIDITY)

        assertEquals(0, sli.activeSegments)
        assertEquals(TacticalSignalHealth.CRITICAL, sli.health)
        assertEquals(0, liq.activeSegments)
        assertEquals(TacticalSignalHealth.CRITICAL, liq.health)
    }

    @Test
    fun `sli mode scales 16 segments dynamically with consumption ratio`() {
        val now = Date(1_770_000_000_000L)
        val rules = listOf(
            InfaqRule(
                id = "r1",
                title = "Aturan Kasab 5%",
                targetCategory = AccountCategory.INCOME_KASAB,
                calculationType = InfaqCalculationType.PERCENTAGE,
                rate = 0.05
            )
        )
        // Pemasukan 10jt (500rb Vault = 5%), konsumsi 10jt -> SLI 5.0% (8/16 segmen, TARGET MET)
        val midEntries = listOf(
            JournalEntry(
                id = "j1",
                gregorianDate = now,
                hijriYear = 1448,
                hijriMonth = 6,
                hijriDay = 10,
                description = "Gaji",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_bank", debit = 10_000_000.0),
                    JournalLine("acc_salary", credit = 9_500_000.0),
                    JournalLine("acc_vault", credit = 500_000.0)
                )
            ),
            JournalEntry(
                id = "j2",
                gregorianDate = now,
                hijriYear = 1448,
                hijriMonth = 6,
                hijriDay = 11,
                description = "Konsumsi",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine("acc_living", debit = 10_000_000.0),
                    JournalLine("acc_bank", credit = 10_000_000.0)
                )
            )
        )

        val midState = AmanahLedgerUiState(
            accounts = baseAccounts(),
            wallets = baseWallets(),
            rules = rules,
            journalEntries = midEntries
        )
        val midMeter = TacticalLiquidityMeterEngine.compute(midState, TacticalSignalMeterMode.SLI)
        assertEquals(8, midMeter.activeSegments)
        assertEquals(TacticalSignalHealth.BALANCED, midMeter.health)

        // Konsumsi cuma 5jt (infaq tetap 500rb) -> SLI 10.0% -> 16/16 segmen OPTIMAL
        val highEntries = listOf(
            midEntries[0],
            midEntries[1].copy(
                lines = listOf(
                    JournalLine("acc_living", debit = 5_000_000.0),
                    JournalLine("acc_bank", credit = 5_000_000.0)
                )
            )
        )
        val highState = midState.copy(journalEntries = highEntries)
        val highMeter = TacticalLiquidityMeterEngine.compute(highState, TacticalSignalMeterMode.SLI)
        assertEquals(16, highMeter.activeSegments)
        assertEquals(TacticalSignalHealth.OPTIMAL, highMeter.health)
    }

    @Test
    fun `liquidity mode reflects cash coverage against monthly budget and vault`() {
        val now = Date(1_770_000_000_000L)
        val budgets = listOf(
            BudgetAllocation(
                id = "b1",
                accountId = "acc_living",
                categoryName = "Kebutuhan Pokok",
                monthlyLimit = 10_000_000.0
            )
        )
        // Kas 15jt, Vault 0 -> 1.5 bulan kebutuhan -> 8/16 segmen (BALANCED)
        val moderateState = AmanahLedgerUiState(
            accounts = baseAccounts(),
            wallets = baseWallets(),
            budgets = budgets,
            journalEntries = listOf(
                JournalEntry(
                    id = "j_in",
                    gregorianDate = now,
                    hijriYear = 1448,
                    hijriMonth = 6,
                    hijriDay = 10,
                    description = "Kas",
                    transactionType = "INFLOW",
                    lines = listOf(
                        JournalLine("acc_bank", debit = 15_000_000.0),
                        JournalLine("acc_salary", credit = 15_000_000.0)
                    )
                )
            )
        )
        val moderateMeter = TacticalLiquidityMeterEngine.compute(moderateState, TacticalSignalMeterMode.LIQUIDITY)
        assertEquals(8, moderateMeter.activeSegments)
        assertEquals(TacticalSignalHealth.BALANCED, moderateMeter.health)

        // Kas 5jt tapi kewajiban Vault 8jt -> VAULT DEFICIT (CRITICAL)
        val deficitState = AmanahLedgerUiState(
            accounts = baseAccounts(),
            wallets = baseWallets(),
            budgets = budgets,
            journalEntries = listOf(
                JournalEntry(
                    id = "j_def",
                    gregorianDate = now,
                    hijriYear = 1448,
                    hijriMonth = 6,
                    hijriDay = 10,
                    description = "Deficit",
                    transactionType = "INFLOW",
                    lines = listOf(
                        JournalLine("acc_bank", debit = 5_000_000.0),
                        JournalLine("acc_salary", credit = 5_000_000.0)
                    )
                ),
                JournalEntry(
                    id = "j_vault",
                    gregorianDate = now,
                    hijriYear = 1448,
                    hijriMonth = 6,
                    hijriDay = 10,
                    description = "Vault Titipan",
                    transactionType = "INFLOW",
                    lines = listOf(
                        JournalLine("acc_living", debit = 8_000_000.0),
                        JournalLine("acc_vault", credit = 8_000_000.0)
                    )
                )
            )
        )
        val deficitMeter = TacticalLiquidityMeterEngine.compute(deficitState, TacticalSignalMeterMode.LIQUIDITY)
        assertEquals(TacticalSignalHealth.CRITICAL, deficitMeter.health)
        assertTrue(deficitMeter.activeSegments in 1..4)
    }
}
