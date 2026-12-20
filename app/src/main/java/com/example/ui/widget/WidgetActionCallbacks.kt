package com.example.ui.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.database.AmanahDatabase
import com.example.core.database.EntityMappers
import com.example.core.database.SettingsEntity
import com.example.core.datastore.DataStoreManager
import com.example.core.infaq.SedekahSubuhState
import com.example.core.infaq.SedekahSubuhStreakEngine
import com.example.core.util.AmanahFormatters
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.util.Date
import java.util.UUID

class RefreshWidgetsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        AmanahWidgetRefresher.refreshAllWidgetsNow(context)
    }
}

class ToggleWidgetPrivacyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appContext = context.applicationContext
        val dataStore = DataStoreManager(appContext)
        val prefs = dataStore.userPreferencesFlow.first()
        val isPinProtectedAndLocked = prefs.securityConfig.isPinEnabled && AmanahWidgetPrefs.isSessionLocked(appContext)

        if (isPinProtectedAndLocked) {
            // Do not unmask sensitive financial figures while app lock is active; prompt authentication
            appContext.startActivity(buildWidgetLaunchIntent(appContext, "DASHBOARD"))
            return
        }

        val nextMaskState = !prefs.securityConfig.isMaskBalance
        dataStore.saveMaskBalance(nextMaskState)
        AmanahDatabase.getDatabase(appContext)
            .settingsDao()
            .insertOrUpdate(SettingsEntity("security_is_mask_balance", nextMaskState.toString()))
        AmanahWidgetRefresher.refreshAllWidgetsNow(appContext)
    }
}

class CycleIbadahGoalAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appContext = context.applicationContext
        val direction = parameters[KEY_DIRECTION] ?: 1
        val currentIdx = AmanahWidgetPrefs.getSelectedGoalIndex(appContext)
        val db = AmanahDatabase.getDatabase(appContext)
        val isCleared = db.settingsDao().getSettingByKey("user_has_cleared_dummy_data")?.value == "true"
        val dbGoals = db.ibadahGoalDao().getAllGoals()
        val effectiveCount = when {
            dbGoals.isNotEmpty() || isCleared -> dbGoals.size
            else -> com.example.core.database.AmanahDummyDataGenerator.getSampleIbadahGoals().size
        }.coerceAtLeast(1)
        val nextIdx = (((currentIdx + direction) % effectiveCount) + effectiveCount) % effectiveCount
        AmanahWidgetPrefs.setSelectedGoalIndex(appContext, nextIdx)
        IbadahGoalGlanceWidget().updateAll(appContext)
    }

    companion object {
        val KEY_DIRECTION = ActionParameters.Key<Int>("goal_cycle_direction")
    }
}

class QuickSedekahSubuhAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appContext = context.applicationContext
        val prefs = DataStoreManager(appContext).userPreferencesFlow.first()
        val isLocked = prefs.securityConfig.isPinEnabled && AmanahWidgetPrefs.isSessionLocked(appContext)
        if (isLocked) {
            // Respect App Lock security: redirect to Sedekah Subuh through AppLockScreen
            appContext.startActivity(buildWidgetLaunchIntent(appContext, "SEDEKAH_SUBUH"))
            return
        }

        val amount = (parameters[KEY_AMOUNT] ?: 10_000.0).coerceAtLeast(1_000.0)
        val db = AmanahDatabase.getDatabase(appContext)
        val now = Date()
        val hijri = HijriCalendarEngine.fromGregorian(now, prefs.selectedHijriOffset)

        val journalEntry = JournalEntry(
            id = "j_widget_subuh_${UUID.randomUUID().toString().take(8)}",
            gregorianDate = now,
            hijriYear = hijri.year,
            hijriMonth = hijri.month,
            hijriDay = hijri.day,
            description = "Sedekah Subuh Kilat (Widget)",
            transactionType = "EXPENSE",
            lines = listOf(
                JournalLine(accountId = "acc_disbursed", debit = amount, credit = 0.0),
                JournalLine(accountId = "acc_cash", debit = 0.0, credit = amount)
            )
        )

        db.journalDao().insertOrUpdate(EntityMappers.toEntity(journalEntry))
        db.doubleEntryLedgerDao().mirrorJournalEntries(listOf(journalEntry))

        val existingHistoryJson = db.settingsDao().getSettingByKey("sedekah_subuh_history_json")?.value
        val historyMap = mutableMapOf<String, Double>()
        if (!existingHistoryJson.isNullOrBlank()) {
            runCatching {
                val obj = JSONObject(existingHistoryJson)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    historyMap[k] = obj.optDouble(k, 0.0)
                }
            }
        }
        val todayKey = AmanahFormatters.formatIsoDateKey(now)
        historyMap[todayKey] = (historyMap[todayKey] ?: 0.0) + amount

        val updatedState = SedekahSubuhStreakEngine.calculateStreak(
            historyMap = historyMap,
            baseBadges = SedekahSubuhState.getDefaultBadges()
        )
        val serializedHistory = JSONObject().apply {
            historyMap.forEach { (k, v) -> put(k, v) }
        }.toString()
        // Save history JSON before updating Room entity so getSedekahSubuhFlow() hydrates latest map
        db.settingsDao().insertOrUpdate(SettingsEntity("sedekah_subuh_history_json", serializedHistory))
        db.sedekahSubuhDao().insertOrUpdate(
            com.example.core.database.SedekahSubuhEntity(
                id = 1,
                currentStreak = updatedState.currentStreak,
                longestStreak = updatedState.longestStreak,
                totalContributions = updatedState.totalContributions,
                totalDaysGiven = updatedState.totalDaysGiven,
                lastContributionDateMillis = now.time,
                updatedAtMillis = System.currentTimeMillis()
            )
        )

        AmanahWidgetRefresher.refreshAllWidgetsNow(appContext)
    }

    companion object {
        val KEY_AMOUNT = ActionParameters.Key<Double>("quick_sedekah_amount")
    }
}
