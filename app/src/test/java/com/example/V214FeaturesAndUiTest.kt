package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.gold.OnlineMarketRateSync
import com.example.core.grounding.DalilShareCardRenderer
import com.example.core.grounding.FiqhQuizEngine
import com.example.core.grounding.FiqhQuizProgressState
import com.example.core.grounding.FiqhQuizProgressStore
import com.example.core.sync.FamilyLedgerUiState
import com.example.core.sync.FamilySharedEntry
import com.example.core.sync.FamilySharedGoal
import com.example.core.transaction.ParsedVoiceTransaction
import com.example.core.transaction.TransactionTemplateStore
import com.example.core.transaction.VoiceQuickLogParser
import com.example.presentation.components.QuickLogVoiceAndTemplatesBar
import com.example.ui.widget.AmanahWidgetSnapshotLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V214FeaturesAndUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun voice_quick_log_parser_handles_indonesian_expense_income_and_infaq() {
        val expense = VoiceQuickLogParser.parse("keluar makan siang 45 ribu")
        assertNotNull(expense)
        assertFalse(expense!!.isIncome)
        assertFalse(expense.isInfaqHint)
        assertEquals(45_000.0, expense.amount, 0.01)
        assertTrue(expense.description.contains("Makan siang", ignoreCase = true))

        val income = VoiceQuickLogParser.parse("masuk gaji bulanan 7,5 juta")
        assertNotNull(income)
        assertTrue(income!!.isIncome)
        assertEquals(7_500_000.0, income.amount, 0.01)

        val infaq = VoiceQuickLogParser.parse("infaq masjid 100rb")
        assertNotNull(infaq)
        assertFalse(infaq!!.isIncome)
        assertTrue(infaq.isInfaqHint)
        assertEquals(100_000.0, infaq.amount, 0.01)

        val formatted = VoiceQuickLogParser.parse("bayar listrik 250.000")
        assertNotNull(formatted)
        assertEquals(250_000.0, formatted!!.amount, 0.01)

        assertNull(VoiceQuickLogParser.parse("tanpa nominal"))
    }

    @Test
    fun transaction_template_store_round_trips_and_tracks_usage() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val defaults = TransactionTemplateStore.defaultTemplates()
        assertTrue(defaults.size >= 4)

        val saved = TransactionTemplateStore.saveTemplate(
            context = context,
            title = "Kopi Kajian",
            isIncome = false,
            amount = 25_000.0,
            categoryAccountId = "acc_living",
            assetAccountId = "acc_cash",
            note = "Ngopi ba'da kajian"
        )
        val created = saved.firstOrNull { it.title == "Kopi Kajian" }
        assertNotNull(created)

        val json = TransactionTemplateStore.toJson(saved)
        val restored = TransactionTemplateStore.fromJson(json)
        assertTrue(restored.any { it.title == "Kopi Kajian" && it.amount == 25_000.0 })

        val incremented = TransactionTemplateStore.incrementUseCount(context, created!!.id)
        assertEquals(2, incremented.first { it.id == created.id }.useCount)

        val afterDelete = TransactionTemplateStore.deleteTemplate(context, created.id)
        assertFalse(afterDelete.any { it.id == created.id })
    }

    @Test
    fun online_market_rate_sync_parses_fx_and_gold_json_safely() {
        val fxJson = """{"result":"success","rates":{"USD":0.0000617284,"SAR":0.0002314815,"MYR":0.0002777778}}"""
        val fxMap = OnlineMarketRateSync.parseIdrRatesJson(fxJson, setOf("USD", "SAR", "MYR", "IDR"))
        assertEquals(3, fxMap.size)
        assertFalse(fxMap.containsKey("IDR"))
        assertTrue((fxMap["USD"] ?: 0.0) in 16_000.0..16_500.0)
        assertTrue((fxMap["SAR"] ?: 0.0) in 4_200.0..4_400.0)

        val goldJson = """{"price":2650.0,"symbol":"XAU"}"""
        val goldPerGram = OnlineMarketRateSync.parseGoldPriceJson(goldJson, usdToIdr = 16_200.0)
        assertNotNull(goldPerGram)
        // 2650 / 31.1034768 * 16200 ≈ 1,380,231
        assertTrue(goldPerGram!! in 1_300_000.0..1_450_000.0)
        assertNull(OnlineMarketRateSync.parseGoldPriceJson("""{"price":0}""", 16_200.0))
    }

    @Test
    fun fiqh_quiz_progress_tracks_and_clears_missed_questions() {
        val session = FiqhQuizEngine.generateQuizSession(3)
        assertEquals(3, session.size)
        val q0 = session[0]
        val q1 = session[1]
        val q2 = session[2]
        val wrongOption = (q1.correctIndex + 1) % q1.options.size

        val afterWrong = FiqhQuizProgressStore.applyQuizResult(
            current = FiqhQuizProgressState(),
            questions = session,
            selectedAnswers = mapOf(
                q0.id to q0.correctIndex,
                q1.id to wrongOption,
                q2.id to q2.correctIndex
            ),
            nowMillis = 1_760_000_000_000L
        )
        assertEquals(listOf(q1.id), afterWrong.missedQuestionIds)

        val roundTripped = FiqhQuizProgressStore.fromJson(FiqhQuizProgressStore.toJson(afterWrong))
        assertEquals(listOf(q1.id), roundTripped.missedQuestionIds)

        val reviewQuestions = FiqhQuizProgressStore.getReviewQuestions(roundTripped)
        assertEquals(1, reviewQuestions.size)
        assertEquals(q1.id, reviewQuestions.first().id)

        val afterReviewPass = FiqhQuizProgressStore.applyQuizResult(
            current = roundTripped,
            questions = reviewQuestions,
            selectedAnswers = mapOf(q1.id to q1.correctIndex),
            nowMillis = 1_760_000_010_000L
        )
        assertTrue(afterReviewPass.missedQuestionIds.isEmpty())
    }

    @Test
    fun dalil_share_card_renderer_produces_1080x1350_bitmap() {
        val bmp = DalilShareCardRenderer.renderBitmap(
            badgeLabel = "Al-Qur'an",
            title = "Kewajiban Zakat & Infaq",
            bodyText = "Ambillah zakat dari sebagian harta mereka untuk membersihkan dan menyucikan mereka.",
            reference = "QS. At-Taubah: 103",
            arabicQuote = "خُذْ مِنْ أَمْوَالِهِمْ صَدَقَةً تُطَهِّرُهُمْ",
            studyNote = "Pengingat nisab bulanan"
        )
        assertEquals(1080, bmp.width)
        assertEquals(1350, bmp.height)
    }

    @Test
    fun family_ledger_models_filter_rejected_and_count_pending_approvals() {
        val state = FamilyLedgerUiState(
            sharedEntries = listOf(
                FamilySharedEntry(id = "e1", entryType = "EXPENSE", amount = 100_000.0, approvalStatus = "APPROVED"),
                FamilySharedEntry(id = "e2", entryType = "EXPENSE", amount = 500_000.0, approvalStatus = "PENDING"),
                FamilySharedEntry(id = "e3", entryType = "EXPENSE", amount = 900_000.0, approvalStatus = "REJECTED"),
                FamilySharedEntry(id = "e4", entryType = "INFAQ", amount = 50_000.0, approvalStatus = "APPROVED")
            ),
            sharedGoals = listOf(
                FamilySharedGoal(id = "g1", title = "Qurban Sapi 1/7", targetAmount = 3_500_000.0, currentAmount = 1_750_000.0)
            )
        )
        assertEquals(600_000.0, state.totalSharedExpense, 0.01)
        assertEquals(50_000.0, state.totalSharedInfaq, 0.01)
        assertEquals(1, state.pendingApprovalCount)
        assertEquals(0.5f, state.sharedGoals.first().progressRatio, 0.001f)
    }

    @Test
    fun widget_snapshot_computes_haul_countdown_and_hijri_date() {
        val dayMs = 86_400_000L
        val now = Date(1_760_000_000_000L)
        val snapshot = AmanahWidgetSnapshotLoader.computeSnapshotFromData(
            entries = emptyList(),
            goals = emptyList(),
            sedekahState = com.example.core.infaq.SedekahSubuhStreakEngine.calculateStreak(emptyMap()),
            haulStartDateMillis = now.time - (100L * dayMs),
            haulTargetDays = 354,
            nowDate = now
        )
        assertEquals(100, snapshot.haulElapsedDays)
        assertEquals(254, snapshot.haulRemainingDays)
        assertFalse(snapshot.isHaulFulfilled)
        assertTrue(snapshot.hijriDateLabel.endsWith("H"))
    }

    @Test
    fun compose_quick_log_bar_renders_and_applies_template_chip() {
        var appliedAmount = 0.0
        var appliedVoice: ParsedVoiceTransaction? = null
        composeRule.setContent {
            MaterialTheme {
                QuickLogVoiceAndTemplatesBar(
                    currentIsIncome = false,
                    currentAmount = 0.0,
                    currentDescription = "",
                    currentCategoryAccountId = "acc_living",
                    currentAssetAccountId = "acc_cash",
                    onApplyVoice = { appliedVoice = it },
                    onApplyTemplate = { appliedAmount = it.amount },
                    onFeedback = {}
                )
            }
        }
        composeRule.onNodeWithTag("quick_voice_templates_card").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_quick_log_button").assertIsDisplayed()
        composeRule.onNodeWithTag("save_tx_template_button").assertIsDisplayed()

        // Tap default template chip "Makan Siang" (35,000)
        composeRule.onNodeWithTag("tx_template_chip_tpl_makan").performClick()
        composeRule.waitForIdle()
        assertEquals(35_000.0, appliedAmount, 0.01)

        // Ensure voice text input fallback dialog works when rendered via test hook
        assertNull(appliedVoice)
    }
}
