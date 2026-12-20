package com.example

import com.example.core.ibadah.IbadahGoal
import com.example.core.qardh.QardhRecord
import com.example.core.qardh.QardhStatus
import com.example.core.qardh.QardhType
import com.example.core.shariah.HaulCalculationMethod
import com.example.core.shariah.ShariahRulesConfig
import com.example.core.wallet.WalletAccount
import com.example.core.wallet.WalletType
import com.example.core.zakat.NisabReferenceStandard
import com.example.core.zakat.ZakatFitrahFamilyCalculation
import com.example.core.zakat.ZakatMaalAccountEngine
import com.example.core.zakat.ZakatMaalCalculation
import com.example.core.zakat.ZakatPerniagaanCalculation
import com.example.core.zakat.ZakatProfesiCalculation
import com.example.core.zakat.ZakatReserveAutoConfig
import com.example.core.zakat.ZakatRikazCalculation
import com.example.core.zakat.ZakatWalletRole
import com.example.navigation.AmanahRoutes
import com.example.navigation.tabTransitionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZakatMaalAccountAndNavTest {

    private val defaultShariah = ShariahRulesConfig(
        goldNisabGram = 85.0,
        silverNisabGram = 595.0,
        zakatPercentage = 2.5,
        haulCalculationMethod = HaulCalculationMethod.HIJRIAH,
        defaultGoldPricePerGram = 1_350_000.0,
        defaultSilverPricePerGram = 18_000.0
    )

    @Test
    fun evaluate_excludesReserveAndEarmarkedWallets_andDeduplicatesLinkedAccount() {
        val wallets = listOf(
            WalletAccount(id = "w_cash_1", name = "Kas Utama", type = WalletType.CASH, linkedAccountId = "acc_cash"),
            WalletAccount(id = "w_cash_dup", name = "Kas Alias", type = WalletType.CASH, linkedAccountId = "acc_cash"),
            WalletAccount(id = "w_bank", name = "Bank Syariah", type = WalletType.BANK_SYARIAH, linkedAccountId = "acc_bank_syariah"),
            WalletAccount(id = "w_excluded", name = "Dana Titipan", type = WalletType.SPECIAL_SAVINGS, linkedAccountId = "acc_titipan"),
            WalletAccount(id = "w_zakat", name = "Rekening Zakat Wajib", type = WalletType.ZAKAT_MANDATORY, linkedAccountId = "acc_zakat_reserve")
        )
        val balances = mapOf(
            "acc_cash" to 40_000_000.0,
            "acc_bank_syariah" to 80_000_000.0,
            "acc_titipan" to 30_000_000.0,
            "acc_zakat_reserve" to 1_500_000.0
        )
        val config = ZakatReserveAutoConfig(
            primaryZakatWalletId = "w_zakat",
            excludedWalletIds = setOf("w_excluded"),
            nisabStandard = NisabReferenceStandard.GOLD_85G,
            includeIbadahGoalsInMaal = false,
            includePhysicalGoldInMaal = false,
            includeQardhReceivables = false,
            deductQardhDebts = false
        )

        val summary = ZakatMaalAccountEngine.evaluate(
            wallets = wallets,
            accountBalances = balances,
            ibadahGoals = emptyList(),
            qardhRecords = emptyList(),
            zakatMaal = ZakatMaalCalculation(isHaulFulfilled = true),
            zakatProfesi = ZakatProfesiCalculation(),
            zakatPerniagaan = ZakatPerniagaanCalculation(),
            zakatFitrah = ZakatFitrahFamilyCalculation(),
            zakatRikaz = ZakatRikazCalculation(),
            goldPricePerGram = 1_350_000.0,
            shariahConfig = defaultShariah,
            haulStartDateMillis = null,
            config = config
        )

        // 40M (deduped) + 80M = 120M zakatable; 30M excluded; 1.5M reserve excluded from base
        assertEquals(120_000_000.0, summary.zakatableWalletsBalance, 0.01)
        assertEquals(30_000_000.0, summary.excludedWalletsBalance, 0.01)
        assertEquals(1_500_000.0, summary.zakatReserveAccountBalance, 0.01)
        assertEquals(120_000_000.0, summary.netZakatableWealth, 0.01)
        assertTrue(summary.isNisabReached)
        assertEquals(3_000_000.0, summary.calculatedZakatMaalAnnual, 0.01)
        assertEquals(1_500_000.0, summary.reserveShortfallAmount, 0.01)
        assertEquals(0.0, summary.reserveSurplusAmount, 0.01)
        assertEquals(0.5f, summary.reserveCoverageRatio, 0.001f)
        assertEquals(
            ZakatWalletRole.ZAKAT_MANDATORY_RESERVE,
            summary.walletClassifications.first { it.wallet.id == "w_zakat" }.role
        )
    }

    @Test
    fun evaluate_nisabStandards_goldSilverAndLower() {
        val wallets = listOf(WalletAccount(id = "w1", name = "Kas", linkedAccountId = "acc_cash"))
        val balances = mapOf("acc_cash" to 20_000_000.0)

        val silverSummary = ZakatMaalAccountEngine.evaluate(
            wallets = wallets,
            accountBalances = balances,
            ibadahGoals = emptyList(),
            qardhRecords = emptyList(),
            zakatMaal = ZakatMaalCalculation(isHaulFulfilled = true),
            zakatProfesi = ZakatProfesiCalculation(),
            zakatPerniagaan = ZakatPerniagaanCalculation(),
            zakatFitrah = ZakatFitrahFamilyCalculation(),
            zakatRikaz = ZakatRikazCalculation(),
            goldPricePerGram = 1_350_000.0,
            shariahConfig = defaultShariah,
            haulStartDateMillis = null,
            config = ZakatReserveAutoConfig(
                nisabStandard = NisabReferenceStandard.SILVER_595G,
                silverPricePerGram = 18_000.0
            )
        )
        assertEquals(10_710_000.0, silverSummary.activeNisabThreshold, 0.01)
        assertTrue(silverSummary.isNisabReached)

        val lowerSummary = ZakatMaalAccountEngine.evaluate(
            wallets = wallets,
            accountBalances = balances,
            ibadahGoals = emptyList(),
            qardhRecords = emptyList(),
            zakatMaal = ZakatMaalCalculation(isHaulFulfilled = true),
            zakatProfesi = ZakatProfesiCalculation(),
            zakatPerniagaan = ZakatPerniagaanCalculation(),
            zakatFitrah = ZakatFitrahFamilyCalculation(),
            zakatRikaz = ZakatRikazCalculation(),
            goldPricePerGram = 1_350_000.0,
            shariahConfig = defaultShariah,
            haulStartDateMillis = null,
            config = ZakatReserveAutoConfig(
                nisabStandard = NisabReferenceStandard.LOWER_OF_GOLD_SILVER,
                silverPricePerGram = 18_000.0
            )
        )
        assertEquals(10_710_000.0, lowerSummary.activeNisabThreshold, 0.01)
        assertTrue(lowerSummary.activeNisabLabel.contains("Perak"))

        val goldSummary = ZakatMaalAccountEngine.evaluate(
            wallets = wallets,
            accountBalances = balances,
            ibadahGoals = emptyList(),
            qardhRecords = emptyList(),
            zakatMaal = ZakatMaalCalculation(isHaulFulfilled = true),
            zakatProfesi = ZakatProfesiCalculation(),
            zakatPerniagaan = ZakatPerniagaanCalculation(),
            zakatFitrah = ZakatFitrahFamilyCalculation(),
            zakatRikaz = ZakatRikazCalculation(),
            goldPricePerGram = 1_350_000.0,
            shariahConfig = defaultShariah,
            haulStartDateMillis = null,
            config = ZakatReserveAutoConfig(nisabStandard = NisabReferenceStandard.GOLD_85G)
        )
        assertEquals(114_750_000.0, goldSummary.activeNisabThreshold, 0.01)
        assertFalse(goldSummary.isNisabReached)
    }

    @Test
    fun evaluate_respectsIbadahGoalsAndQardhDebtToggles() {
        val wallets = listOf(WalletAccount(id = "w1", name = "Kas", linkedAccountId = "acc_cash"))
        val balances = mapOf("acc_cash" to 100_000_000.0)
        val goals = listOf(
            IbadahGoal(id = "g1", title = "Tabungan Umrah", targetAmount = 32_000_000.0, currentAccumulated = 25_000_000.0)
        )
        val qardh = listOf(
            QardhRecord(id = "q_rec", type = QardhType.PIUTANG_SAYA, counterpartyName = "Fulan", totalAmount = 10_000_000.0, remainingAmount = 10_000_000.0, status = QardhStatus.AKTIF),
            QardhRecord(id = "q_debt", type = QardhType.HUTANG_SAYA, counterpartyName = "Budi", totalAmount = 15_000_000.0, remainingAmount = 15_000_000.0, status = QardhStatus.AKTIF)
        )

        val includedSummary = ZakatMaalAccountEngine.evaluate(
            wallets = wallets,
            accountBalances = balances,
            ibadahGoals = goals,
            qardhRecords = qardh,
            zakatMaal = ZakatMaalCalculation(goldWeightGrams = 10.0, isHaulFulfilled = true),
            zakatProfesi = ZakatProfesiCalculation(),
            zakatPerniagaan = ZakatPerniagaanCalculation(),
            zakatFitrah = ZakatFitrahFamilyCalculation(),
            zakatRikaz = ZakatRikazCalculation(),
            goldPricePerGram = 1_350_000.0,
            shariahConfig = defaultShariah,
            haulStartDateMillis = null,
            config = ZakatReserveAutoConfig(
                includeIbadahGoalsInMaal = true,
                includePhysicalGoldInMaal = true,
                includeQardhReceivables = true,
                deductQardhDebts = true
            )
        )
        // 100M + 25M + 13.5M (10g gold) + 10M (receivable) - 15M (debt) = 133.5M
        assertEquals(133_500_000.0, includedSummary.netZakatableWealth, 0.01)

        val excludedSummary = ZakatMaalAccountEngine.evaluate(
            wallets = wallets,
            accountBalances = balances,
            ibadahGoals = goals,
            qardhRecords = qardh,
            zakatMaal = ZakatMaalCalculation(goldWeightGrams = 10.0, isHaulFulfilled = true),
            zakatProfesi = ZakatProfesiCalculation(),
            zakatPerniagaan = ZakatPerniagaanCalculation(),
            zakatFitrah = ZakatFitrahFamilyCalculation(),
            zakatRikaz = ZakatRikazCalculation(),
            goldPricePerGram = 1_350_000.0,
            shariahConfig = defaultShariah,
            haulStartDateMillis = null,
            config = ZakatReserveAutoConfig(
                includeIbadahGoalsInMaal = false,
                includePhysicalGoldInMaal = false,
                includeQardhReceivables = false,
                deductQardhDebts = false
            )
        )
        assertEquals(100_000_000.0, excludedSummary.netZakatableWealth, 0.01)
    }

    @Test
    fun configJsonRoundTrip_andAutoIncomeReserveAmount() {
        val original = ZakatReserveAutoConfig(
            primaryZakatWalletId = "w_zakat_01",
            zakatReserveWalletIds = setOf("w_zakat_01", "w_zakat_02"),
            excludedWalletIds = setOf("w_excl"),
            nisabStandard = NisabReferenceStandard.LOWER_OF_GOLD_SILVER,
            silverPricePerGram = 19_500.0,
            autoProvisionOnIncome = true,
            autoProvisionRate = 0.025
        )
        val decoded = ZakatReserveAutoConfig.fromJson(original.toJson())
        assertEquals(original, decoded)

        assertEquals(250_000.0, ZakatMaalAccountEngine.calculateAutoIncomeReserveAmount(10_000_000.0, original), 0.01)
        assertEquals(0.0, ZakatMaalAccountEngine.calculateAutoIncomeReserveAmount(10_000_000.0, original.copy(autoProvisionOnIncome = false)), 0.01)

        // Clamping check for out-of-range values
        val clamped = ZakatReserveAutoConfig.fromJson("""{"silverPricePerGram": 100.0, "autoProvisionRate": 0.9}""")
        assertEquals(1000.0, clamped.silverPricePerGram, 0.01)
        assertEquals(0.25, clamped.autoProvisionRate, 0.0001)
    }

    @Test
    fun tabTransitionDirection_returnsExpectedSigns() {
        assertEquals(1, tabTransitionDirection(AmanahRoutes.DASHBOARD, AmanahRoutes.LEDGER))
        assertEquals(1, tabTransitionDirection(AmanahRoutes.LEDGER, AmanahRoutes.CENTRAL_SETTINGS))
        assertEquals(-1, tabTransitionDirection(AmanahRoutes.CENTRAL_SETTINGS, AmanahRoutes.DASHBOARD))
        assertEquals(-1, tabTransitionDirection(AmanahRoutes.MULTI_WALLET, AmanahRoutes.LEDGER))
        assertEquals(0, tabTransitionDirection(AmanahRoutes.DASHBOARD, AmanahRoutes.DASHBOARD))
        assertEquals(0, tabTransitionDirection(AmanahRoutes.DASHBOARD, AmanahRoutes.ZAKAT_MAAL_ACCOUNT))
        assertEquals(0, tabTransitionDirection(null, AmanahRoutes.LEDGER))
    }
}
