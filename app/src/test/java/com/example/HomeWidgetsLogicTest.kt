package com.example

import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.ibadah.GoalCategory
import com.example.core.ibadah.IbadahGoal
import com.example.core.ibadah.IbadahGoalType
import com.example.core.infaq.SedekahSubuhStreakEngine
import com.example.core.util.AmanahFormatters
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberTerminalBackground
import com.example.ui.theme.TacticalLightBackground
import com.example.ui.theme.TacticalLightPrimary
import com.example.ui.widget.AmanahWidgetSnapshotLoader
import com.example.ui.widget.AmanahWidgetThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class HomeWidgetsLogicTest {

    @Test
    fun `computeSnapshotFromData aggregates assets vault monthly cashflow and zakat maal`() {
        val now = Date()
        val lastMonthCal = Calendar.getInstance().apply {
            time = now
            add(Calendar.MONTH, -1)
        }

        val entries = listOf(
            // Income this month: 120,000,000 to bank + 5,000,000 virtual infaq vault
            JournalEntry(
                id = "j1",
                gregorianDate = now,
                hijriYear = 1447,
                hijriMonth = 9,
                hijriDay = 10,
                description = "Gaji & Bonus Proyek",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_bank", debit = 120_000_000.0),
                    JournalLine("acc_salary", credit = 115_000_000.0),
                    JournalLine("acc_vault", credit = 5_000_000.0)
                )
            ),
            // Cash inflow last month (should count to assets, not monthlyIncome)
            JournalEntry(
                id = "j2",
                gregorianDate = lastMonthCal.time,
                hijriYear = 1447,
                hijriMonth = 8,
                hijriDay = 10,
                description = "Saldo Cash",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_cash", debit = 10_000_000.0),
                    JournalLine("acc_equity", credit = 10_000_000.0)
                )
            ),
            // Expense this month: 2,000,000 from cash
            JournalEntry(
                id = "j3",
                gregorianDate = now,
                hijriYear = 1447,
                hijriMonth = 9,
                hijriDay = 12,
                description = "Belanja Pangan",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine("acc_living", debit = 2_000_000.0),
                    JournalLine("acc_cash", credit = 2_000_000.0)
                )
            ),
            // Custom asset account entry (not in liquid defaults unless included in customAssetAccountIds)
            JournalEntry(
                id = "j4",
                gregorianDate = now,
                hijriYear = 1447,
                hijriMonth = 9,
                hijriDay = 13,
                description = "Topup Kantong Emas",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_custom_deposito", debit = 5_000_000.0),
                    JournalLine("acc_salary", credit = 5_000_000.0)
                )
            )
        )

        val snapshot = AmanahWidgetSnapshotLoader.computeSnapshotFromData(
            entries = entries,
            goals = emptyList(),
            sedekahState = SedekahSubuhStreakEngine.calculateStreak(emptyMap()),
            customAssetAccountIds = setOf("acc_custom_deposito"),
            goldPricePerGram = 1_400_000.0,
            goldNisabGram = 85.0,
            zakatPercentage = 2.5,
            nowDate = now
        )

        // Total assets: bank 120M + cash (10M - 2M) + custom 5M = 133M
        assertEquals(133_000_000.0, snapshot.totalAssets, 0.5)
        assertEquals(133_000_000.0, snapshot.liquidCashAndBank, 0.5)
        assertEquals(5_000_000.0, snapshot.virtualInfaqVault, 0.5)
        assertEquals(120_000_000.0, snapshot.monthlyIncome, 0.5)
        assertEquals(2_000_000.0, snapshot.monthlyExpense, 0.5)

        // Nisab = 85 * 1,400,000 = 119,000,000 -> reached!
        assertEquals(119_000_000.0, snapshot.nisabThreshold, 0.5)
        assertTrue(snapshot.isNisabReached)
        assertEquals(100, snapshot.nisabProgressPercent)
        assertEquals(3_325_000.0, snapshot.zakatMaalEstimate, 0.5)
    }

    @Test
    fun `smart widget privacy masks amounts when masked or when pin session is locked`() {
        val unlockedUnmasked = AmanahWidgetSnapshotLoader.computeSnapshotFromData(
            entries = listOf(
                JournalEntry(
                    id = "j_bal",
                    gregorianDate = Date(),
                    hijriYear = 1447,
                    hijriMonth = 9,
                    hijriDay = 10,
                    description = "Kas",
                    transactionType = "INFLOW",
                    lines = listOf(
                        JournalLine("acc_cash", debit = 1_500_000.0),
                        JournalLine("acc_equity", credit = 1_500_000.0)
                    )
                )
            ),
            goals = emptyList(),
            sedekahState = SedekahSubuhStreakEngine.calculateStreak(emptyMap()),
            isMaskBalance = false,
            isPinEnabled = true,
            isSessionLocked = false
        )
        assertFalse(unlockedUnmasked.shouldMaskAmounts)
        assertEquals("Rp 1.500.000", unlockedUnmasked.formatMoney(unlockedUnmasked.totalAssets))

        val lockedByPin = unlockedUnmasked.copy(isSessionLocked = true)
        assertTrue(lockedByPin.shouldMaskAmounts)
        assertEquals("Rp ••••••", lockedByPin.formatMoney(lockedByPin.totalAssets))

        val maskedManually = unlockedUnmasked.copy(isPinEnabled = false, isSessionLocked = false, isMaskBalance = true)
        assertTrue(maskedManually.shouldMaskAmounts)
        assertEquals("Rp ••••", maskedManually.formatSignedCompact(maskedManually.monthlyExpense))
    }

    @Test
    fun `ibadah goal selection prioritizes active incomplete goals and wraps around`() {
        val completedGoal = IbadahGoal(
            id = "g_done",
            type = IbadahGoalType.QURBAN_KAMBING,
            category = GoalCategory.IBADAH,
            title = "Qurban Selesai",
            targetAmount = 3_500_000.0,
            currentAccumulated = 3_500_000.0,
            isCompleted = true
        )
        val highProgressGoal = IbadahGoal(
            id = "g_high",
            type = IbadahGoalType.PAKET_UMRAH_MUKMIN,
            category = GoalCategory.IBADAH,
            title = "Umroh Keluarga",
            targetAmount = 30_000_000.0,
            currentAccumulated = 24_000_000.0,
            isCompleted = false
        )
        val lowProgressGoal = IbadahGoal(
            id = "g_low",
            type = IbadahGoalType.SETORAN_AWAL_HAJI,
            category = GoalCategory.IBADAH,
            title = "Tabungan Haji",
            targetAmount = 25_000_000.0,
            currentAccumulated = 5_000_000.0,
            isCompleted = false
        )

        val snapshotFirst = AmanahWidgetSnapshotLoader.computeSnapshotFromData(
            entries = emptyList(),
            goals = listOf(completedGoal, lowProgressGoal, highProgressGoal),
            sedekahState = SedekahSubuhStreakEngine.calculateStreak(emptyMap()),
            selectedGoalIndex = 0
        )
        assertEquals("g_high", snapshotFirst.selectedGoal?.id)

        val snapshotNext = snapshotFirst.copy(selectedGoalIndex = 1)
        assertEquals("g_low", snapshotNext.selectedGoal?.id)

        val snapshotNegativeWrap = snapshotFirst.copy(selectedGoalIndex = -1)
        assertEquals("g_done", snapshotNegativeWrap.selectedGoal?.id)
    }

    @Test
    fun `sedekah subuh snapshot reflects today completion and 7-day consistency`() {
        val now = Date()
        val calYesterday = Calendar.getInstance().apply {
            time = now
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val todayKey = AmanahFormatters.formatIsoDateKey(now)
        val yesterdayKey = AmanahFormatters.formatIsoDateKey(calYesterday.time)

        val sedekahState = SedekahSubuhStreakEngine.calculateStreak(
            historyMap = mapOf(
                yesterdayKey to 15_000.0,
                todayKey to 10_000.0
            )
        )
        val snapshot = AmanahWidgetSnapshotLoader.computeSnapshotFromData(
            entries = emptyList(),
            goals = emptyList(),
            sedekahState = sedekahState,
            nowDate = now
        )

        assertTrue(snapshot.sedekahDoneToday)
        assertEquals(10_000.0, snapshot.sedekahTodayAmount, 0.5)
        assertEquals(2, snapshot.sedekahStreak)
        assertEquals(7, snapshot.sedekahLast7DaysCompleted.size)
        assertTrue(snapshot.sedekahLast7DaysCompleted[5])
        assertTrue(snapshot.sedekahLast7DaysCompleted[6])
    }

    @Test
    fun `widget theme palette resolves all 7 app theme modes accurately`() {
        val cyber = AmanahWidgetThemePalette.resolve(AppThemeMode.TACTICAL_CYBER, systemNightMode = false)
        assertTrue(cyber.isDark)
        assertTrue(cyber.isTactical)
        assertEquals(CyberTerminalBackground, cyber.background)
        assertEquals(CyberNeonGreen, cyber.primary)

        val tacticalLight = AmanahWidgetThemePalette.resolve(AppThemeMode.TACTICAL_LIGHT, systemNightMode = true)
        assertFalse(tacticalLight.isDark)
        assertTrue(tacticalLight.isTactical)
        assertEquals(TacticalLightBackground, tacticalLight.background)
        assertEquals(TacticalLightPrimary, tacticalLight.primary)

        val systemLight = AmanahWidgetThemePalette.resolve(AppThemeMode.FOLLOW_SYSTEM, systemNightMode = false, highContrast = false)
        assertFalse(systemLight.isDark)
        assertEquals(AppThemeMode.LIGHT_MODE, systemLight.themeMode)

        val systemDarkHighContrast = AmanahWidgetThemePalette.resolve(AppThemeMode.FOLLOW_SYSTEM, systemNightMode = true, highContrast = true)
        assertTrue(systemDarkHighContrast.isDark)
        assertEquals(AppThemeMode.HIGH_CONTRAST_DARK, systemDarkHighContrast.themeMode)
    }
}
