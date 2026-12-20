package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.analytics.ScenarioInput
import com.example.core.analytics.ShariahFinancialProjection
import com.example.core.analytics.ShariahScenarioSimulatorEngine
import com.example.core.sync.FamilyInviteQrDecoder
import com.example.core.sync.FamilyInviteQrRenderer
import com.example.core.worker.MarketAndApprovalSyncWorker
import com.example.presentation.components.ShariahScenarioSimulatorCard
import com.example.presentation.screens.dashboard.DashboardJournalFilterRow
import com.example.presentation.screens.dashboard.JournalDateFilter
import com.example.presentation.screens.dashboard.JournalTypeFilter
import com.example.presentation.screens.dashboard.matchesJournalFilters
import com.example.ui.theme.AmanahLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class V216FeaturesAndUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleBaselineProjection(): ShariahFinancialProjection = ShariahFinancialProjection(
        recurringMonthlyIncome = 10_000_000.0,
        recurringMonthlyExpense = 6_000_000.0,
        recurringMonthlyInfaq = 500_000.0,
        activeRecurringCount = 2,
        historicalAvgMonthlyIncome = 10_000_000.0,
        historicalAvgMonthlyExpense = 6_000_000.0,
        activeHistoryMonths = 3,
        projectedMonthlyIncome = 10_000_000.0,
        projectedMonthlyExpense = 6_000_000.0,
        projectedMonthlyNetSavings = 4_000_000.0,
        currentAssets = 80_000_000.0,
        nisabThreshold = 119_000_000.0,
        haulDaysRemaining = 180,
        remainingLunarMonths = 6.0,
        projectedAssetsAtHaul = 104_000_000.0,
        willMeetNisabAtHaul = false,
        projectedZakatLunarAtHaul = 0.0,
        estimatedMonthsToReachNisab = 10,
        netUsableLiquidCash = 30_000_000.0,
        monthlyEssentialNeed = 6_000_000.0,
        currentCoverageMonths = 5.0,
        emergencyTarget3Months = 18_000_000.0,
        emergencyTarget6Months = 36_000_000.0,
        emergencyTarget12Months = 72_000_000.0,
        monthsToReach6MonthEmergency = 2,
        horizonPoints = emptyList()
    )

    @Test
    fun `family invite QR decoder round-trips raw QR bitmap and 900x1120 invite card`() {
        val qrBmp = FamilyInviteQrRenderer.renderQrBitmap("INFAQAN-FAMILY:AMANAH88", pixelSize = 420)
        val decodedRaw = FamilyInviteQrDecoder.decodeQrFromBitmap(qrBmp)
        assertEquals("INFAQAN-FAMILY:AMANAH88", decodedRaw)
        assertEquals("AMANAH88", FamilyInviteQrDecoder.extractInviteCode(decodedRaw!!))

        val cardBmp = FamilyInviteQrRenderer.renderInviteCardBitmap("Keluarga Amanah", "KLM902")
        val decodedFromCard = FamilyInviteQrDecoder.decodeQrFromBitmap(cardBmp)
        assertEquals("INFAQAN-FAMILY:KLM902", decodedFromCard)
        assertEquals("KLM902", FamilyInviteQrDecoder.extractInviteCode(decodedFromCard!!))
    }

    @Test
    fun `journal filters accurately classify inflow expense infaq and date windows`() {
        val now = 1_800_000_000_000L
        val dayMs = 86_400_000L
        val todayInflow = JournalEntry(
            id = "j1",
            gregorianDate = Date(now - 3_600_000L),
            hijriYear = 1448,
            hijriMonth = 6,
            hijriDay = 15,
            description = "Gaji Bulanan",
            transactionType = "INFLOW",
            lines = listOf(JournalLine("acc_cash", 5_000_000.0, 0.0), JournalLine("acc_sal", 0.0, 5_000_000.0))
        )
        val fiveDaysAgoExpense = JournalEntry(
            id = "j2",
            gregorianDate = Date(now - 5L * dayMs),
            hijriYear = 1448,
            hijriMonth = 6,
            hijriDay = 10,
            description = "Belanja Harian",
            transactionType = "EXPENSE",
            lines = listOf(JournalLine("acc_food", 200_000.0, 0.0), JournalLine("acc_cash", 0.0, 200_000.0))
        )
        val twentyDaysAgoInfaq = JournalEntry(
            id = "j3",
            gregorianDate = Date(now - 20L * dayMs),
            hijriYear = 1448,
            hijriMonth = 5,
            hijriDay = 25,
            description = "Penyaluran Infaq Yatim",
            transactionType = "INFAQ_PAYOUT",
            lines = listOf(JournalLine("acc_vault", 300_000.0, 0.0), JournalLine("acc_cash", 0.0, 300_000.0))
        )

        assertTrue(matchesJournalFilters(todayInflow, "", JournalTypeFilter.MASUK, JournalDateFilter.HARI_INI, now))
        assertFalse(matchesJournalFilters(fiveDaysAgoExpense, "", JournalTypeFilter.MASUK, JournalDateFilter.HARI_INI, now))

        assertTrue(matchesJournalFilters(fiveDaysAgoExpense, "", JournalTypeFilter.KELUAR, JournalDateFilter.TUJUH_HARI, now))
        assertFalse(matchesJournalFilters(twentyDaysAgoInfaq, "", JournalTypeFilter.INFAQ, JournalDateFilter.TUJUH_HARI, now))
        assertTrue(matchesJournalFilters(twentyDaysAgoInfaq, "Yatim", JournalTypeFilter.INFAQ, JournalDateFilter.TIGA_PULUH_HARI, now))
    }

    @Test
    fun `what-if scenario simulator projects extra savings expense reduction and gold delta`() {
        val baseline = sampleBaselineProjection()
        // Extra 3jt/mo + 25% expense cut (saves 1.5jt/mo) -> net +4.5jt/mo * 6mo = +27jt over 104jt = 131jt >= 119jt nisab
        val res = ShariahScenarioSimulatorEngine.simulate(
            baseline = baseline,
            currentGoldPricePerGram = 1_400_000.0,
            input = ScenarioInput(
                extraMonthlySavingIdr = 3_000_000.0,
                expenseReductionPercent = 25.0,
                goldPriceChangePercent = 0.0
            )
        )
        assertEquals(131_000_000.0, res.simulatedAssetsAtHaul, 0.01)
        assertEquals(27_000_000.0, res.haulAssetsDelta, 0.01)
        assertTrue(res.simulatedWillMeetNisab)
        assertEquals(3_275_000.0, res.simulatedZakatAtHaul, 0.01)
        assertEquals(4_500_000.0, res.simulatedMonthlyExpense, 0.01)

        // Gold price +20% shifts Nisab from 119M to 142.8M
        val goldUp = ShariahScenarioSimulatorEngine.simulate(
            baseline = baseline,
            currentGoldPricePerGram = 1_400_000.0,
            input = ScenarioInput(goldPriceChangePercent = 20.0)
        )
        assertEquals(142_800_000.0, goldUp.simulatedNisabThreshold, 0.01)
        assertFalse(goldUp.simulatedWillMeetNisab)
    }

    @Test
    fun `market and approval sync worker config persists gold fx and approval toggles`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val updated = MarketAndApprovalSyncWorker.updateConfig(
            context = context,
            autoSyncGoldDaily = true,
            notifyPendingApprovals = false,
            autoSyncFxDaily = true
        )
        assertTrue(updated.autoSyncGoldDaily)
        assertFalse(updated.notifyPendingApprovals)
        assertTrue(updated.autoSyncFxDaily)

        val reloaded = MarketAndApprovalSyncWorker.loadConfig(context)
        assertTrue(reloaded.autoSyncGoldDaily)
        assertFalse(reloaded.notifyPendingApprovals)
        assertTrue(reloaded.autoSyncFxDaily)
    }

    @Test
    fun `compose UI dashboard journal filter chips trigger type and date callbacks`() {
        var selectedType = JournalTypeFilter.SEMUA
        var selectedDate = JournalDateFilter.SEMUA

        composeTestRule.setContent {
            AmanahLedgerTheme {
                DashboardJournalFilterRow(
                    selectedType = selectedType,
                    selectedDate = selectedDate,
                    onSelectType = { selectedType = it },
                    onSelectDate = { selectedDate = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("journal_type_filter_infaq").assertIsDisplayed().performClick()
        assertEquals(JournalTypeFilter.INFAQ, selectedType)

        composeTestRule.onNodeWithTag("journal_date_filter_tujuh_hari").assertIsDisplayed().performClick()
        assertEquals(JournalDateFilter.TUJUH_HARI, selectedDate)
    }

    @Test
    fun `compose UI what-if scenario simulator card updates nisab and zakat on preset click`() {
        composeTestRule.setContent {
            AmanahLedgerTheme {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ShariahScenarioSimulatorCard(
                        projection = sampleBaselineProjection(),
                        currentGoldPricePerGram = 1_400_000.0
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("shariah_scenario_simulator_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Belum Wajib (Di Bawah Nisab)").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("simulator_reset_button").performScrollTo()
        composeTestRule.onNodeWithTag("simulator_preset_gold_up").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Rp 142.800.000").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("simulator_reset_button").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Rp 119.000.000").performScrollTo().assertIsDisplayed()
    }
}
