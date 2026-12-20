package com.example.ui.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.glance.appwidget.updateAll
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.database.AmanahDatabase
import com.example.core.database.AmanahDummyDataGenerator
import com.example.core.database.EntityMappers
import com.example.core.datastore.DataStoreManager
import com.example.core.ibadah.IbadahGoal
import com.example.core.infaq.SedekahSubuhState
import com.example.core.infaq.SedekahSubuhStreakEngine
import com.example.core.util.AmanahFormatters
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberNeonGreenContainer
import com.example.ui.theme.CyberTacticalBorder
import com.example.ui.theme.CyberTacticalGold
import com.example.ui.theme.CyberTerminalBackground
import com.example.ui.theme.CyberTerminalSurface
import com.example.ui.theme.CyberTerminalSurfaceVariant
import com.example.ui.theme.CyberTerminalTextPrimary
import com.example.ui.theme.CyberTerminalTextSecondary
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainerLight
import com.example.ui.theme.GoldRoyal
import com.example.ui.theme.HighContrastDarkBackground
import com.example.ui.theme.HighContrastDarkBorder
import com.example.ui.theme.HighContrastDarkPrimary
import com.example.ui.theme.HighContrastDarkSecondary
import com.example.ui.theme.HighContrastDarkSurface
import com.example.ui.theme.HighContrastDarkSurfaceVariant
import com.example.ui.theme.HighContrastDarkTextPrimary
import com.example.ui.theme.HighContrastDarkTextSecondary
import com.example.ui.theme.HighContrastLightBackground
import com.example.ui.theme.HighContrastLightBorder
import com.example.ui.theme.HighContrastLightPrimary
import com.example.ui.theme.HighContrastLightSecondary
import com.example.ui.theme.HighContrastLightSurface
import com.example.ui.theme.HighContrastLightSurfaceVariant
import com.example.ui.theme.HighContrastLightTextPrimary
import com.example.ui.theme.HighContrastLightTextSecondary
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceVariant
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.TacticalLightBackground
import com.example.ui.theme.TacticalLightBorder
import com.example.ui.theme.TacticalLightLimeAccent
import com.example.ui.theme.TacticalLightPrimary
import com.example.ui.theme.TacticalLightPrimaryContainer
import com.example.ui.theme.TacticalLightSecondary
import com.example.ui.theme.TacticalLightSurface
import com.example.ui.theme.TacticalLightSurfaceVariant
import com.example.ui.theme.TacticalLightTextPrimary
import com.example.ui.theme.TacticalLightTextSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Date

@Immutable
data class AmanahWidgetThemePalette(
    val themeMode: AppThemeMode,
    val isDark: Boolean,
    val isTactical: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val warningAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val cornerRadiusDp: Int
) {
    companion object {
        fun resolve(
            themeMode: AppThemeMode,
            systemNightMode: Boolean,
            highContrast: Boolean = false
        ): AmanahWidgetThemePalette {
            val effectiveMode = when (themeMode) {
                AppThemeMode.FOLLOW_SYSTEM -> when {
                    highContrast && systemNightMode -> AppThemeMode.HIGH_CONTRAST_DARK
                    highContrast && !systemNightMode -> AppThemeMode.HIGH_CONTRAST_LIGHT
                    systemNightMode -> AppThemeMode.ELEGANT_DARK
                    else -> AppThemeMode.LIGHT_MODE
                }
                else -> themeMode
            }
            return when (effectiveMode) {
                AppThemeMode.TACTICAL_CYBER -> AmanahWidgetThemePalette(
                    themeMode = effectiveMode,
                    isDark = true,
                    isTactical = true,
                    background = CyberTerminalBackground,
                    surface = CyberTerminalSurface,
                    surfaceVariant = CyberTerminalSurfaceVariant,
                    border = CyberNeonGreen.copy(alpha = 0.45f),
                    primary = CyberNeonGreen,
                    onPrimary = Color(0xFF002414),
                    primaryContainer = CyberNeonGreenContainer,
                    onPrimaryContainer = CyberNeonGreen,
                    secondary = CyberTacticalGold,
                    warningAccent = CyberTacticalGold,
                    textPrimary = CyberTerminalTextPrimary,
                    textSecondary = CyberTerminalTextSecondary,
                    cornerRadiusDp = 12
                )
                AppThemeMode.TACTICAL_LIGHT -> AmanahWidgetThemePalette(
                    themeMode = effectiveMode,
                    isDark = false,
                    isTactical = true,
                    background = TacticalLightBackground,
                    surface = TacticalLightSurface,
                    surfaceVariant = TacticalLightSurfaceVariant,
                    border = TacticalLightBorder,
                    primary = TacticalLightPrimary,
                    onPrimary = Color.White,
                    primaryContainer = TacticalLightPrimaryContainer,
                    onPrimaryContainer = Color(0xFF002917),
                    secondary = TacticalLightSecondary,
                    warningAccent = TacticalLightLimeAccent,
                    textPrimary = TacticalLightTextPrimary,
                    textSecondary = TacticalLightTextSecondary,
                    cornerRadiusDp = 12
                )
                AppThemeMode.HIGH_CONTRAST_DARK -> AmanahWidgetThemePalette(
                    themeMode = effectiveMode,
                    isDark = true,
                    isTactical = false,
                    background = HighContrastDarkBackground,
                    surface = HighContrastDarkSurface,
                    surfaceVariant = HighContrastDarkSurfaceVariant,
                    border = HighContrastDarkBorder,
                    primary = HighContrastDarkPrimary,
                    onPrimary = Color.Black,
                    primaryContainer = Color(0xFF004D40),
                    onPrimaryContainer = Color.White,
                    secondary = HighContrastDarkSecondary,
                    warningAccent = HighContrastDarkSecondary,
                    textPrimary = HighContrastDarkTextPrimary,
                    textSecondary = HighContrastDarkTextSecondary,
                    cornerRadiusDp = 18
                )
                AppThemeMode.HIGH_CONTRAST_LIGHT -> AmanahWidgetThemePalette(
                    themeMode = effectiveMode,
                    isDark = false,
                    isTactical = false,
                    background = HighContrastLightBackground,
                    surface = HighContrastLightSurface,
                    surfaceVariant = HighContrastLightSurfaceVariant,
                    border = HighContrastLightBorder,
                    primary = HighContrastLightPrimary,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFB2DFDB),
                    onPrimaryContainer = Color(0xFF00251A),
                    secondary = HighContrastLightSecondary,
                    warningAccent = HighContrastLightSecondary,
                    textPrimary = HighContrastLightTextPrimary,
                    textSecondary = HighContrastLightTextSecondary,
                    cornerRadiusDp = 18
                )
                AppThemeMode.ELEGANT_DARK -> AmanahWidgetThemePalette(
                    themeMode = effectiveMode,
                    isDark = true,
                    isTactical = false,
                    background = DarkBackground,
                    surface = DarkSurface,
                    surfaceVariant = DarkSurfaceVariant,
                    border = DarkBorder,
                    primary = EmeraldPrimary,
                    onPrimary = Color.White,
                    primaryContainer = EmeraldDark,
                    onPrimaryContainer = EmeraldLight,
                    secondary = GoldAccent,
                    warningAccent = ExpenseCoral,
                    textPrimary = TextPrimary,
                    textSecondary = TextSecondary,
                    cornerRadiusDp = 18
                )
                AppThemeMode.LIGHT_MODE,
                AppThemeMode.FOLLOW_SYSTEM -> AmanahWidgetThemePalette(
                    themeMode = effectiveMode,
                    isDark = false,
                    isTactical = false,
                    background = LightBackground,
                    surface = LightSurface,
                    surfaceVariant = LightSurfaceVariant,
                    border = LightBorder,
                    primary = EmeraldDeep,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFCCE8E2),
                    onPrimaryContainer = Color(0xFF002B24),
                    secondary = GoldRoyal,
                    warningAccent = GoldContainerLight,
                    textPrimary = LightTextPrimary,
                    textSecondary = LightTextSecondary,
                    cornerRadiusDp = 18
                )
            }
        }
    }
}

@Immutable
data class AmanahWidgetSnapshot(
    val themePalette: AmanahWidgetThemePalette,
    val currencySymbol: String = "Rp",
    val totalAssets: Double = 0.0,
    val liquidCashAndBank: Double = 0.0,
    val virtualInfaqVault: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val sedekahStreak: Int = 0,
    val sedekahLongestStreak: Int = 0,
    val sedekahTargetDays: Int = 40,
    val sedekahDoneToday: Boolean = false,
    val sedekahTodayAmount: Double = 0.0,
    val sedekahTotalContributions: Double = 0.0,
    val sedekahLast7DaysCompleted: List<Boolean> = List(7) { false },
    val goals: List<IbadahGoal> = emptyList(),
    val selectedGoalIndex: Int = 0,
    val nisabThreshold: Double = 85.0 * 1_350_000.0,
    val isNisabReached: Boolean = false,
    val zakatMaalEstimate: Double = 0.0,
    val hijriDateLabel: String = "",
    val haulStartDateMillis: Long = 0L,
    val haulTargetDays: Int = 354,
    val haulElapsedDays: Int = 0,
    val haulRemainingDays: Int = 354,
    val isHaulFulfilled: Boolean = false,
    val isMaskBalance: Boolean = false,
    val isPinEnabled: Boolean = false,
    val isSessionLocked: Boolean = false,
    val lastUpdatedTimeText: String = "00:00"
) {
    val shouldMaskAmounts: Boolean
        get() = isMaskBalance || (isPinEnabled && isSessionLocked)

    val selectedGoal: IbadahGoal?
        get() {
            if (goals.isEmpty()) return null
            val safeIdx = ((selectedGoalIndex % goals.size) + goals.size) % goals.size
            return goals[safeIdx]
        }

    val nisabProgressPercent: Int
        get() = if (nisabThreshold <= 0.0) 0 else ((totalAssets / nisabThreshold) * 100.0).toInt().coerceIn(0, 100)

    val haulProgressRatio: Float
        get() = if (haulTargetDays <= 0) 0f else (haulElapsedDays.toFloat() / haulTargetDays.toFloat()).coerceIn(0f, 1f)

    fun formatMoney(amount: Double): String {
        return if (shouldMaskAmounts) {
            "$currencySymbol ••••••"
        } else {
            "$currencySymbol ${AmanahFormatters.formatInteger(amount)}"
        }
    }

    fun formatSignedCompact(amount: Double): String {
        return if (shouldMaskAmounts) {
            "$currencySymbol ••••"
        } else {
            "$currencySymbol ${AmanahFormatters.formatInteger(amount)}"
        }
    }
}

object AmanahWidgetPrefs {
    private const val PREFS_NAME = "amanah_widget_prefs"
    private const val KEY_SESSION_LOCKED = "widget_session_locked"
    private const val KEY_SELECTED_GOAL_INDEX = "widget_selected_goal_index"

    fun setSessionLocked(context: Context, isLocked: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SESSION_LOCKED, isLocked)
            .apply()
    }

    fun isSessionLocked(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SESSION_LOCKED, false)

    fun getSelectedGoalIndex(context: Context): Int =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_SELECTED_GOAL_INDEX, 0)

    fun setSelectedGoalIndex(context: Context, index: Int) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_SELECTED_GOAL_INDEX, index)
            .apply()
    }

    fun isSystemNightMode(context: Context): Boolean {
        val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return uiMode == Configuration.UI_MODE_NIGHT_YES
    }
}

object AmanahWidgetSnapshotLoader {
    private val defaultAssetAccountIds = setOf(
        "acc_cash",
        "acc_bank",
        "acc_bank_konven",
        "acc_bank_special",
        "acc_ewallet",
        "acc_gold",
        "acc_other_asset",
        "acc_receivable"
    )
    private val liquidAssetAccountIds = setOf(
        "acc_cash",
        "acc_bank",
        "acc_bank_konven",
        "acc_bank_special",
        "acc_ewallet",
        "acc_other_asset"
    )

    fun computeSnapshotFromData(
        entries: List<JournalEntry>,
        goals: List<IbadahGoal>,
        sedekahState: SedekahSubuhState,
        customAssetAccountIds: Set<String> = emptySet(),
        themeMode: AppThemeMode = AppThemeMode.FOLLOW_SYSTEM,
        systemNightMode: Boolean = false,
        highContrast: Boolean = false,
        currencySymbol: String = "Rp",
        sedekahTargetDays: Int = 40,
        goldPricePerGram: Double = 1_350_000.0,
        goldNisabGram: Double = 85.0,
        zakatPercentage: Double = 2.5,
        isMaskBalance: Boolean = false,
        isPinEnabled: Boolean = false,
        isSessionLocked: Boolean = false,
        selectedGoalIndex: Int = 0,
        haulStartDateMillis: Long = 0L,
        haulTargetDays: Int = 354,
        hijriOffsetDays: Int = 0,
        nowDate: Date = Date()
    ): AmanahWidgetSnapshot {
        val allAssetIds = defaultAssetAccountIds + customAssetAccountIds
        val debitMap = mutableMapOf<String, Double>()
        val creditMap = mutableMapOf<String, Double>()

        val calNow = Calendar.getInstance().apply { time = nowDate }
        val curMonth = calNow.get(Calendar.MONTH)
        val curYear = calNow.get(Calendar.YEAR)
        val entryCal = Calendar.getInstance()

        var monthlyIncome = 0.0
        var monthlyExpense = 0.0

        for (entry in entries) {
            entryCal.time = entry.gregorianDate
            val isSameMonth = entryCal.get(Calendar.MONTH) == curMonth && entryCal.get(Calendar.YEAR) == curYear

            for (line in entry.lines) {
                debitMap[line.accountId] = (debitMap[line.accountId] ?: 0.0) + line.debit
                creditMap[line.accountId] = (creditMap[line.accountId] ?: 0.0) + line.credit

                if (isSameMonth) {
                    if (entry.transactionType == "INFLOW" && line.accountId.startsWith("acc_") && line.credit > 0.0 &&
                        line.accountId !in allAssetIds && line.accountId != "acc_vault" && line.accountId != "acc_equity"
                    ) {
                        monthlyIncome += line.credit
                    } else if (entry.transactionType == "EXPENSE" && line.debit > 0.0 &&
                        line.accountId != "acc_disbursed" && line.accountId != "acc_vault" && line.accountId !in allAssetIds
                    ) {
                        monthlyExpense += line.debit
                    }
                }
            }
        }

        val totalAssets = allAssetIds.sumOf { accId ->
            (debitMap[accId] ?: 0.0) - (creditMap[accId] ?: 0.0)
        }.coerceAtLeast(0.0)

        val liquidCashAndBank = (liquidAssetAccountIds + customAssetAccountIds).sumOf { accId ->
            (debitMap[accId] ?: 0.0) - (creditMap[accId] ?: 0.0)
        }.coerceAtLeast(0.0)

        val virtualInfaqVault = ((creditMap["acc_vault"] ?: 0.0) - (debitMap["acc_vault"] ?: 0.0))
            .coerceAtLeast(0.0)

        val nisabThreshold = (goldNisabGram.coerceAtLeast(1.0) * goldPricePerGram.coerceAtLeast(1.0))
        val isNisabReached = totalAssets >= nisabThreshold
        val zakatMaalEstimate = if (isNisabReached) totalAssets * (zakatPercentage / 100.0) else 0.0

        val todayKey = AmanahFormatters.formatIsoDateKey(nowDate)
        val todayAmount = sedekahState.historyMap[todayKey] ?: 0.0
        val strip = SedekahSubuhStreakEngine.getLast7DaysStrip(sedekahState)

        // Prioritize incomplete goals first while keeping stable ordering
        val prioritizedGoals = goals.sortedWith(
            compareBy<IbadahGoal> { it.isCompleted }.thenByDescending { it.progressRatio }
        )
        val clampedGoalIdx = if (prioritizedGoals.isEmpty()) 0 else {
            ((selectedGoalIndex % prioritizedGoals.size) + prioritizedGoals.size) % prioritizedGoals.size
        }

        val palette = AmanahWidgetThemePalette.resolve(
            themeMode = themeMode,
            systemNightMode = systemNightMode,
            highContrast = highContrast
        )

        val hijri = HijriCalendarEngine.fromGregorian(nowDate, manualOffsetDays = hijriOffsetDays)
        val safeHaulTarget = haulTargetDays.coerceAtLeast(354)
        val elapsedHaul = if (haulStartDateMillis > 0L && nowDate.time >= haulStartDateMillis) {
            ((nowDate.time - haulStartDateMillis) / 86_400_000L).toInt().coerceAtLeast(0)
        } else 0
        val remainingHaul = if (haulStartDateMillis > 0L) {
            (safeHaulTarget - elapsedHaul).coerceAtLeast(0)
        } else safeHaulTarget
        val haulFulfilled = haulStartDateMillis > 0L && elapsedHaul >= safeHaulTarget

        return AmanahWidgetSnapshot(
            themePalette = palette,
            currencySymbol = currencySymbol,
            totalAssets = kotlin.math.round(totalAssets),
            liquidCashAndBank = kotlin.math.round(liquidCashAndBank),
            virtualInfaqVault = kotlin.math.round(virtualInfaqVault),
            monthlyIncome = kotlin.math.round(monthlyIncome),
            monthlyExpense = kotlin.math.round(monthlyExpense),
            sedekahStreak = sedekahState.currentStreak,
            sedekahLongestStreak = sedekahState.longestStreak,
            sedekahTargetDays = sedekahTargetDays,
            sedekahDoneToday = todayAmount > 0.0,
            sedekahTodayAmount = kotlin.math.round(todayAmount),
            sedekahTotalContributions = kotlin.math.round(sedekahState.totalContributions),
            sedekahLast7DaysCompleted = strip.map { it.isCompleted },
            goals = prioritizedGoals,
            selectedGoalIndex = clampedGoalIdx,
            nisabThreshold = nisabThreshold,
            isNisabReached = isNisabReached,
            zakatMaalEstimate = kotlin.math.round(zakatMaalEstimate),
            hijriDateLabel = "${hijri.day} ${hijri.monthName} ${hijri.year} H",
            haulStartDateMillis = haulStartDateMillis,
            haulTargetDays = safeHaulTarget,
            haulElapsedDays = elapsedHaul,
            haulRemainingDays = remainingHaul,
            isHaulFulfilled = haulFulfilled,
            isMaskBalance = isMaskBalance,
            isPinEnabled = isPinEnabled,
            isSessionLocked = isSessionLocked,
            lastUpdatedTimeText = AmanahFormatters.formatTimeHm(nowDate)
        )
    }

    suspend fun load(context: Context): AmanahWidgetSnapshot {
        val appContext = context.applicationContext
        val db = AmanahDatabase.getDatabase(appContext)
        val prefs = DataStoreManager(appContext).userPreferencesFlow.first()

        val isCleared = db.settingsDao().getSettingByKey("user_has_cleared_dummy_data")?.value == "true"
        val rawEntries = db.journalDao().getAllEntries()
        val rawGoals = db.ibadahGoalDao().getAllGoals()

        val entries = if (rawEntries.isNotEmpty() || isCleared) {
            rawEntries.map { EntityMappers.toDomain(it) }
        } else {
            AmanahDummyDataGenerator.getSampleJournalEntries()
        }

        val goals = if (rawGoals.isNotEmpty() || isCleared) {
            rawGoals.map { EntityMappers.toDomain(it) }
        } else {
            AmanahDummyDataGenerator.getSampleIbadahGoals()
        }

        val sedekahEntity = db.sedekahSubuhDao().getSedekahState()
        val historyJson = db.settingsDao().getSettingByKey("sedekah_subuh_history_json")?.value
        val sedekahState = if (sedekahEntity != null) {
            val historyMap = parseHistoryMap(historyJson)
            if (historyMap.isNotEmpty()) {
                val calculated = SedekahSubuhStreakEngine.calculateStreak(historyMap)
                calculated.copy(
                    currentStreak = maxOf(calculated.currentStreak, sedekahEntity.currentStreak),
                    longestStreak = maxOf(calculated.longestStreak, sedekahEntity.longestStreak),
                    totalContributions = maxOf(calculated.totalContributions, sedekahEntity.totalContributions),
                    totalDaysGiven = maxOf(calculated.totalDaysGiven, sedekahEntity.totalDaysGiven)
                )
            } else {
                SedekahSubuhState(
                    currentStreak = sedekahEntity.currentStreak,
                    longestStreak = sedekahEntity.longestStreak,
                    totalContributions = sedekahEntity.totalContributions,
                    totalDaysGiven = sedekahEntity.totalDaysGiven
                )
            }
        } else if (isCleared) {
            SedekahSubuhStreakEngine.calculateStreak(emptyMap())
        } else {
            AmanahDummyDataGenerator.getSampleSedekahSubuhState()
        }

        val customAssetsJson = db.settingsDao().getSettingByKey("custom_asset_accounts")?.value
        val customAssetIds = parseCustomAssetIds(customAssetsJson)
        val goldNisabGram = db.settingsDao().getSettingByKey("shariah_gold_nisab")?.value?.toDoubleOrNull() ?: 85.0
        val zakatPercent = db.settingsDao().getSettingByKey("shariah_zakat_percentage")?.value?.toDoubleOrNull() ?: 2.5
        val haulMethodStr = db.settingsDao().getSettingByKey("shariah_haul_calculation_method")?.value
        val haulTargetDays = if (haulMethodStr == "MASEHI") 365 else 354

        val isSessionLocked = AmanahWidgetPrefs.isSessionLocked(appContext) && prefs.securityConfig.isPinEnabled

        return computeSnapshotFromData(
            entries = entries,
            goals = goals,
            sedekahState = sedekahState,
            customAssetAccountIds = customAssetIds,
            themeMode = prefs.themeMode,
            systemNightMode = AmanahWidgetPrefs.isSystemNightMode(appContext),
            highContrast = prefs.isHighContrast,
            currencySymbol = prefs.primaryCurrencySymbol,
            sedekahTargetDays = prefs.sedekahSubuhTargetDays,
            goldPricePerGram = prefs.goldPricePerGram,
            goldNisabGram = goldNisabGram,
            zakatPercentage = zakatPercent,
            isMaskBalance = prefs.securityConfig.isMaskBalance,
            isPinEnabled = prefs.securityConfig.isPinEnabled,
            isSessionLocked = isSessionLocked,
            selectedGoalIndex = AmanahWidgetPrefs.getSelectedGoalIndex(appContext),
            haulStartDateMillis = prefs.haulStartDateMillis,
            haulTargetDays = haulTargetDays,
            hijriOffsetDays = prefs.selectedHijriOffset
        )
    }

    private fun parseHistoryMap(json: String?): Map<String, Double> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            val map = mutableMapOf<String, Double>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optDouble(k, 0.0)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun parseCustomAssetIds(json: String?): Set<String> {
        if (json.isNullOrBlank()) return emptySet()
        return try {
            val arr = JSONArray(json)
            buildSet {
                for (i in 0 until arr.length()) {
                    val id = arr.getJSONObject(i).optString("id")
                    if (id.isNotBlank()) add(id)
                }
            }
        } catch (_: Exception) {
            emptySet()
        }
    }
}

object AmanahWidgetRefresher {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var debounceJob: Job? = null

    fun syncLockStateAndRefresh(context: Context, isPinEnabled: Boolean, isAppLocked: Boolean) {
        val appContext = context.applicationContext
        val effectiveLocked = isPinEnabled && isAppLocked
        val changed = AmanahWidgetPrefs.isSessionLocked(appContext) != effectiveLocked
        AmanahWidgetPrefs.setSessionLocked(appContext, effectiveLocked)
        if (changed) {
            scheduleRefresh(appContext)
        }
    }

    fun scheduleRefresh(context: Context, debounceMillis: Long = 180L) {
        val appContext = context.applicationContext
        debounceJob?.cancel()
        debounceJob = scope.launch {
            if (debounceMillis > 0L) delay(debounceMillis)
            refreshAllWidgetsNow(appContext)
        }
    }

    suspend fun refreshAllWidgetsNow(context: Context) {
        val appContext = context.applicationContext
        runCatching { CashSummaryGlanceWidget().updateAll(appContext) }
        runCatching { SedekahSubuhGlanceWidget().updateAll(appContext) }
        runCatching { IbadahGoalGlanceWidget().updateAll(appContext) }
        runCatching { VaultZakatGlanceWidget().updateAll(appContext) }
        runCatching { HaulCountdownGlanceWidget().updateAll(appContext) }
        runCatching { FamilyBudgetGlanceWidget().updateAll(appContext) }
    }
}
