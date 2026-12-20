package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.grounding.FatwaHistoryStore
import com.example.core.grounding.SavedFatwaEntry
import com.example.core.ibadah.IbadahGoal
import com.example.core.ibadah.IbadahGoalType
import com.example.core.qardh.QardhRecord
import com.example.core.qardh.QardhType
import com.example.core.sync.FamilyInviteQrRenderer
import com.example.core.sync.FamilyLedgerExporter
import com.example.core.sync.FamilyLedgerGroup
import com.example.core.sync.FamilySharedEntry
import com.example.core.sync.FamilySharedGoal
import com.example.core.worker.MarketAndApprovalSyncWorker
import com.example.presentation.components.GlobalSearchDialog
import com.example.presentation.components.GlobalSearchEngine
import com.example.presentation.components.GlobalSearchScope
import com.example.ui.theme.AmanahWindowSizeClass
import com.example.ui.theme.AmanahLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V215FeaturesAndUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleTransactions(): List<JournalEntry> = listOf(
        JournalEntry(
            id = "tx_gaji",
            gregorianDate = Date(),
            hijriYear = 1448,
            hijriMonth = 6,
            hijriDay = 10,
            description = "Gaji Bulanan Syariah",
            transactionType = "INFLOW",
            lines = listOf(
                JournalLine("acc_cash", 8_000_000.0, 0.0),
                JournalLine("acc_income_salary", 0.0, 8_000_000.0)
            )
        ),
        JournalEntry(
            id = "tx_beras",
            gregorianDate = Date(),
            hijriYear = 1448,
            hijriMonth = 6,
            hijriDay = 11,
            description = "Belanja Beras Keluarga",
            transactionType = "EXPENSE",
            lines = listOf(
                JournalLine("acc_food", 250_000.0, 0.0),
                JournalLine("acc_cash", 0.0, 250_000.0)
            )
        )
    )

    private fun sampleGoals(): List<IbadahGoal> = listOf(
        IbadahGoal(
            id = "goal_qurban",
            type = IbadahGoalType.QURBAN_KAMBING,
            title = "Qurban 1448 H",
            targetAmount = 3_500_000.0,
            currentAccumulated = 1_750_000.0
        )
    )

    private fun sampleQardh(): List<QardhRecord> = listOf(
        QardhRecord(
            id = "qardh_1",
            type = QardhType.PIUTANG_SAYA,
            counterpartyName = "Fauzan",
            totalAmount = 1_000_000.0,
            remainingAmount = 400_000.0,
            notes = "Pinjaman tanpa riba modal toko"
        )
    )

    @Test
    fun `global search engine filters transactions goals qardh and dalil`() {
        val tx = sampleTransactions()
        val goals = sampleGoals()
        val qardh = sampleQardh()

        val txHits = GlobalSearchEngine.search("Beras", GlobalSearchScope.TRANSACTION, tx, goals, qardh)
        assertEquals(1, txHits.size)
        assertEquals("Belanja Beras Keluarga", txHits.first().title)

        val goalHits = GlobalSearchEngine.search("Qurban", GlobalSearchScope.GOAL, tx, goals, qardh)
        assertEquals(1, goalHits.size)
        assertEquals("50%", goalHits.first().trailingBadge)

        val qardhHits = GlobalSearchEngine.search("Fauzan", GlobalSearchScope.QARDH, tx, goals, qardh)
        assertEquals(1, qardhHits.size)
        assertEquals("Fauzan", qardhHits.first().title)

        val dalilHits = GlobalSearchEngine.search("riba", GlobalSearchScope.DALIL, tx, goals, qardh)
        assertTrue("Expected dalil matches for 'riba'", dalilHits.isNotEmpty())
        assertTrue(dalilHits.all { it.scope == GlobalSearchScope.DALIL })
    }

    @Test
    fun `adaptive window size class classifies compact medium and expanded widths`() {
        assertEquals(AmanahWindowSizeClass.COMPACT, AmanahWindowSizeClass.fromWidthDp(360f))
        assertFalse(AmanahWindowSizeClass.COMPACT.shouldUseNavigationRail)
        assertFalse(AmanahWindowSizeClass.COMPACT.isTabletOrWide)

        assertEquals(AmanahWindowSizeClass.MEDIUM, AmanahWindowSizeClass.fromWidthDp(680f))
        assertTrue(AmanahWindowSizeClass.MEDIUM.isTabletOrWide)
        assertFalse(AmanahWindowSizeClass.MEDIUM.shouldUseNavigationRail)

        assertEquals(AmanahWindowSizeClass.EXPANDED, AmanahWindowSizeClass.fromWidthDp(1024f))
        assertTrue(AmanahWindowSizeClass.EXPANDED.isTabletOrWide)
        assertTrue(AmanahWindowSizeClass.EXPANDED.shouldUseNavigationRail)
    }

    @Test
    fun `family invite QR matrix is deterministic valid and renders 900x1120 card`() {
        val code = "INFAQAN-FAMILY:AMANAH88"
        val m1 = FamilyInviteQrRenderer.encodeQrMatrix(code)
        val m2 = FamilyInviteQrRenderer.encodeQrMatrix(code)

        assertTrue("QR matrix size should be >= 21", m1.size >= 21)
        assertEquals(m1.size, m1[0].size)
        // Finder pattern top-left, top-right, bottom-left corners must be dark
        assertTrue(m1[0][0])
        assertTrue(m1[0][m1.size - 1])
        assertTrue(m1[m1.size - 1][0])
        assertTrue(m1.indices.all { r -> m1[r].contentEquals(m2[r]) })

        val card = FamilyInviteQrRenderer.renderInviteCardBitmap(
            familyName = "Keluarga Barokah",
            inviteCode = "AMANAH88"
        )
        assertEquals(900, card.width)
        assertEquals(1120, card.height)
    }

    @Test
    fun `family ledger CSV export includes header budget goals member summary and approval status`() {
        val group = FamilyLedgerGroup(
            id = "fam_1",
            name = "Keluarga Barokah",
            inviteCode = "AMANAH88",
            ownerUid = "u1",
            ownerName = "Ahmad",
            memberUids = listOf("u1", "u2"),
            monthlyBudgetIdr = 5_000_000.0,
            approvalThresholdIdr = 500_000.0
        )
        val now = System.currentTimeMillis()
        val entries = listOf(
            FamilySharedEntry(
                id = "e1",
                authorUid = "u1",
                authorName = "Ahmad",
                title = "Belanja Dapur",
                categoryLabel = "Pangan",
                entryType = "EXPENSE",
                amount = 450_000.0,
                walletName = "BSI",
                hijriDateString = "10 Jumadil Akhir 1448 H",
                dateMillis = now,
                approvalStatus = "APPROVED"
            ),
            FamilySharedEntry(
                id = "e2",
                authorUid = "u2",
                authorName = "Siti",
                title = "Beli Kulkas Baru",
                categoryLabel = "Rumah Tangga",
                entryType = "EXPENSE",
                amount = 2_500_000.0,
                walletName = "BSI",
                hijriDateString = "11 Jumadil Akhir 1448 H",
                dateMillis = now,
                approvalStatus = "PENDING"
            )
        )
        val goals = listOf(
            FamilySharedGoal(
                id = "g1",
                title = "Tabungan Umrah Keluarga",
                targetAmount = 40_000_000.0,
                currentAmount = 10_000_000.0,
                targetHijri = "Rajab 1450 H"
            )
        )

        val csv = FamilyLedgerExporter.generateCsv(group, entries, goals, generatedAtMillis = now)
        assertTrue(csv.contains("LAPORAN KAS KELUARGA BERSAMA"))
        assertTrue(csv.contains("Keluarga Barokah"))
        assertTrue(csv.contains("AMANAH88"))
        assertTrue(csv.contains("Tabungan Umrah Keluarga"))
        assertTrue(csv.contains("Ahmad"))
        assertTrue(csv.contains("APPROVED"))
        assertTrue(csv.contains("PENDING"))
    }

    @Test
    fun `fatwa history store persists round trips JSON and deletes entries`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val roundTrip = FatwaHistoryStore.fromJson(
            FatwaHistoryStore.toJson(
                listOf(
                    SavedFatwaEntry(
                        id = "f1",
                        question = "Apa hukum bunga bank?",
                        answer = "Riba diharamkan sesuai QS. Al-Baqarah: 275.",
                        references = listOf("QS. Al-Baqarah: 275"),
                        savedAtMillis = 123456L
                    )
                )
            )
        )
        assertEquals(1, roundTrip.size)
        assertEquals("Apa hukum bunga bank?", roundTrip.first().question)

        FatwaHistoryStore.load(context).forEach { FatwaHistoryStore.deleteEntry(context, it.id) }
        val afterSave = FatwaHistoryStore.saveEntry(
            context = context,
            question = "Kapan wajib zakat rikaz?",
            answer = "Seketika saat ditemukan sebesar 20%.",
            references = listOf("HR. Bukhari 1499")
        )
        assertEquals(1, afterSave.size)
        val afterReload = FatwaHistoryStore.load(context)
        assertEquals(1, afterReload.size)
        assertEquals("Kapan wajib zakat rikaz?", afterReload.first().question)

        val afterDelete = FatwaHistoryStore.deleteEntry(context, afterReload.first().id)
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun `market and approval sync worker config persists toggles`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val initial = MarketAndApprovalSyncWorker.loadConfig(context)
        assertFalse(initial.autoSyncGoldDaily)
        assertTrue(initial.notifyPendingApprovals)

        MarketAndApprovalSyncWorker.updateConfig(
            context = context,
            autoSyncGoldDaily = true,
            notifyPendingApprovals = false
        )
        val updated = MarketAndApprovalSyncWorker.loadConfig(context)
        assertTrue(updated.autoSyncGoldDaily)
        assertFalse(updated.notifyPendingApprovals)
    }

    @Test
    fun `global search dialog filters results interactively via compose UI`() {
        val tx = sampleTransactions()
        val goals = sampleGoals()
        val qardh = sampleQardh()

        composeTestRule.setContent {
            AmanahLedgerTheme {
                GlobalSearchDialog(
                    journalEntries = tx,
                    goals = goals,
                    qardhRecords = qardh,
                    onDismiss = {},
                    onSelectTransaction = {},
                    onOpenGoals = {},
                    onOpenQardh = {},
                    onOpenDalilLibrary = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("global_search_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_search_input").performTextInput("Qurban")
        composeTestRule.onNodeWithTag("global_search_scope_goal").performClick()
        composeTestRule.onNodeWithText("Qurban 1448 H").assertIsDisplayed()
    }
}
