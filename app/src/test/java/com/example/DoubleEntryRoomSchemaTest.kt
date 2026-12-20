package com.example

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.calendar.HijriDate
import com.example.core.database.AmanahDatabase
import com.example.core.database.DoubleEntryLedgerDao
import com.example.core.database.DoubleEntryMappers
import com.example.core.database.LedgerEntryEntity
import com.example.core.database.LedgerTransactionEntity
import com.example.core.datastore.DataStoreManager
import com.example.core.infaq.AsnafCategory
import com.example.core.report.PdfCalendarMode
import com.example.core.repository.AmanahRepositoryImpl
import com.example.core.state.AmanahLedgerViewModel
import com.example.presentation.components.TrendChartAggregator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DoubleEntryRoomSchemaTest {

    private lateinit var context: Context
    private lateinit var db: AmanahDatabase
    private lateinit var dao: DoubleEntryLedgerDao
    private lateinit var repository: AmanahRepositoryImpl

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AmanahDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.doubleEntryLedgerDao()
        repository = AmanahRepositoryImpl(db, DataStoreManager(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `schema creates normalized accounts transactions and entries tables with foreign keys`() {
        val sqliteDb = db.openHelper.writableDatabase
        val tables = mutableSetOf<String>()
        sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) {
                tables.add(cursor.getString(0))
            }
        }

        assertTrue("Missing table `accounts`", "accounts" in tables)
        assertTrue("Missing table `transactions`", "transactions" in tables)
        assertTrue("Missing table `entries`", "entries" in tables)

        val fkTargets = mutableMapOf<String, Pair<String, String>>()
        sqliteDb.query("PRAGMA foreign_key_list(`entries`)").use { cursor ->
            val tableIdx = cursor.getColumnIndexOrThrow("table")
            val fromIdx = cursor.getColumnIndexOrThrow("from")
            val onDeleteIdx = cursor.getColumnIndexOrThrow("on_delete")
            while (cursor.moveToNext()) {
                fkTargets[cursor.getString(fromIdx)] =
                    cursor.getString(tableIdx) to cursor.getString(onDeleteIdx)
            }
        }

        assertEquals("transactions" to "CASCADE", fkTargets["transactionId"])
        assertEquals("accounts" to "RESTRICT", fkTargets["accountId"])
    }

    @Test
    fun `migration 8 to 9 creates tables cleanly on existing v8 database`() {
        val dbName = "migration_8_9_test.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `journal_entries` (`id` TEXT NOT NULL PRIMARY KEY, `dateMillis` INTEGER NOT NULL, `hijriYear` INTEGER NOT NULL, `hijriMonth` INTEGER NOT NULL, `hijriDay` INTEGER NOT NULL, `description` TEXT NOT NULL, `transactionType` TEXT NOT NULL, `linesJson` TEXT NOT NULL, `receiptAttachmentJson` TEXT, `updatedAtMillis` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val rawHelper = FrameworkSQLiteOpenHelperFactory().create(config)
        val rawDb = rawHelper.writableDatabase
        AmanahDatabase.MIGRATION_8_9.migrate(rawDb)

        val tables = mutableSetOf<String>()
        rawDb.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) {
                tables.add(cursor.getString(0))
            }
        }
        rawDb.close()
        rawHelper.close()
        context.deleteDatabase(dbName)

        assertTrue("accounts" in tables)
        assertTrue("transactions" in tables)
        assertTrue("entries" in tables)
    }

    @Test
    fun `posting balanced transactions updates account balances and trial balance atomically`() = runBlocking {
        val accounts = listOf(
            Account("acc_bank", "102", "Bank Syariah", AccountCategory.ASSET),
            Account("acc_salary", "401", "Gaji Kasab", AccountCategory.INCOME_KASAB),
            Account("acc_living", "501", "Biaya Hidup", AccountCategory.EXPENSE),
            Account("acc_vault", "201", "Infaq Vault", AccountCategory.LIABILITY),
            Account("acc_infaq_expense", "509", "Beban Infaq", AccountCategory.EXPENSE)
        )
        repository.saveAllLedgerAccounts(accounts)

        // 1. Income Rp 10,000,000 -> Bank +10jt (DR), Salary +10jt (CR)
        val incomeEntry = JournalEntry(
            id = "tx_income_1",
            gregorianDate = Date(),
            hijriYear = 1447,
            hijriMonth = 5,
            hijriDay = 10,
            description = "Gaji Bulanan",
            transactionType = "INFLOW",
            lines = listOf(
                JournalLine("acc_bank", debit = 10_000_000.0, credit = 0.0),
                JournalLine("acc_salary", debit = 0.0, credit = 10_000_000.0)
            )
        )
        repository.postDoubleEntryTransaction(incomeEntry, referenceNumber = "REF-001")

        // 2. Multi-split expense + infaq vault commitment
        // Biaya Hidup 1,000,000 (DR), Beban Infaq 25,000 (DR), Bank 1,000,000 (CR), Infaq Vault 25,000 (CR)
        val expenseEntry = JournalEntry(
            id = "tx_expense_1",
            gregorianDate = Date(),
            hijriYear = 1447,
            hijriMonth = 5,
            hijriDay = 11,
            description = "Belanja Pangan & Infaq Vault",
            transactionType = "EXPENSE",
            lines = listOf(
                JournalLine("acc_living", debit = 1_000_000.0, credit = 0.0),
                JournalLine("acc_infaq_expense", debit = 25_000.0, credit = 0.0),
                JournalLine("acc_bank", debit = 0.0, credit = 1_000_000.0),
                JournalLine("acc_vault", debit = 0.0, credit = 25_000.0)
            )
        )
        repository.postDoubleEntryTransaction(expenseEntry, referenceNumber = "REF-002")

        val allTx = repository.getNormalizedTransactionsWithEntriesFlow().first()
        assertEquals(2, allTx.size)
        assertEquals(4, allTx.first { it.transaction.id == "tx_expense_1" }.entries.size)

        val balances = repository.getAccountBalances().associateBy { it.accountId }
        assertEquals(9_000_000.0, balances.getValue("acc_bank").netBalance, 0.01)
        assertEquals(10_000_000.0, balances.getValue("acc_salary").netBalance, 0.01)
        assertEquals(1_000_000.0, balances.getValue("acc_living").netBalance, 0.01)
        assertEquals(25_000.0, balances.getValue("acc_vault").netBalance, 0.01)

        val trialBalance = repository.getTrialBalanceSummary()
        assertTrue(trialBalance.isBalanced)
        assertEquals(11_025_000.0, trialBalance.totalDebits, 0.01)
        assertEquals(11_025_000.0, trialBalance.totalCredits, 0.01)
        assertEquals(2, trialBalance.transactionCount)
        assertEquals(6, trialBalance.entryCount)
        assertEquals(0, trialBalance.unbalancedTransactionCount)
    }

    @Test
    fun `posting unbalanced or single-line double-entry transaction fails atomically`() = runBlocking {
        dao.upsertAccounts(DoubleEntryMappers.defaultChartOfAccounts().map { DoubleEntryMappers.toEntity(it) })

        val badHeader = LedgerTransactionEntity(
            id = "tx_unbalanced",
            transactionDateMillis = System.currentTimeMillis(),
            hijriYear = 1447,
            hijriMonth = 5,
            hijriDay = 12,
            description = "Unbalanced Entry",
            transactionType = "EXPENSE",
            totalDebit = 500_000.0,
            totalCredit = 400_000.0,
            isBalanced = false
        )
        val badLines = listOf(
            LedgerEntryEntity("l1", "tx_unbalanced", "acc_living", debit = 500_000.0, credit = 0.0),
            LedgerEntryEntity("l2", "tx_unbalanced", "acc_bank", debit = 0.0, credit = 400_000.0)
        )

        var failed = false
        try {
            dao.postDoubleEntryTransaction(badHeader, badLines)
            fail("Expected IllegalArgumentException for unbalanced double-entry lines")
        } catch (_: IllegalArgumentException) {
            failed = true
        }

        assertTrue(failed)
        assertNull(dao.getTransactionWithEntriesById("tx_unbalanced"))
        assertEquals(0, dao.getTransactionsCount())
    }

    @Test
    fun `foreign keys enforce cascade delete on transactions and restrict delete on referenced accounts`() = runBlocking {
        dao.upsertAccounts(
            listOf(
                DoubleEntryMappers.toEntity(Account("acc_cash", "101", "Kas", AccountCategory.ASSET)),
                DoubleEntryMappers.toEntity(Account("acc_salary", "401", "Gaji", AccountCategory.INCOME_KASAB))
            )
        )

        val mapped = DoubleEntryMappers.toTransactionWithEntries(
            JournalEntry(
                id = "tx_fk_test",
                gregorianDate = Date(),
                hijriYear = 1447,
                hijriMonth = 5,
                hijriDay = 15,
                description = "FK Integrity Test",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_cash", debit = 250_000.0, credit = 0.0),
                    JournalLine("acc_salary", debit = 0.0, credit = 250_000.0)
                )
            )
        )
        dao.postDoubleEntryTransaction(mapped.transaction, mapped.entries)

        // Attempting to delete referenced account `acc_cash` must fail due to ON DELETE RESTRICT
        var restricted = false
        try {
            dao.deleteAccountById("acc_cash")
            fail("Expected SQLiteConstraintException due to RESTRICT FK on entries.accountId")
        } catch (_: SQLiteConstraintException) {
            restricted = true
        }
        assertTrue(restricted)
        assertNotNull(dao.getAccountById("acc_cash"))

        // Deleting parent transaction must CASCADE delete its child entries
        dao.deleteTransactionById("tx_fk_test")
        assertTrue(dao.getEntriesForTransaction("tx_fk_test").isEmpty())

        // Now `acc_cash` has no entries referencing it, so delete succeeds cleanly
        dao.deleteAccountById("acc_cash")
        assertNull(dao.getAccountById("acc_cash"))
    }

    @Test
    fun `repository saveTransaction mirrors into normalized tables and round-trips to domain`() = runBlocking {
        val original = JournalEntry(
            id = "tx_repo_mirror",
            gregorianDate = Date(),
            hijriYear = 1447,
            hijriMonth = 5,
            hijriDay = 18,
            description = "Belanja Kebutuhan Keluarga",
            transactionType = "EXPENSE",
            lines = listOf(
                JournalLine("acc_living", debit = 150_000.0, credit = 0.0),
                JournalLine("acc_cash", debit = 0.0, credit = 150_000.0)
            )
        )

        repository.saveTransaction(original)

        val txWithEntries = dao.getTransactionWithEntriesById("tx_repo_mirror")
        assertNotNull(txWithEntries)
        assertEquals(2, txWithEntries!!.entries.size)
        assertTrue(txWithEntries.transaction.isBalanced)

        val roundTripped = DoubleEntryMappers.toDomainJournalEntry(txWithEntries)
        assertEquals(original.id, roundTripped.id)
        assertEquals(original.description, roundTripped.description)
        assertEquals(original.totalDebit, roundTripped.totalDebit, 0.01)
        assertEquals(original.totalCredit, roundTripped.totalCredit, 0.01)
        assertFalse(repository.getLedgerAccounts().isEmpty())

        repository.deleteTransaction("tx_repo_mirror")
        assertNull(dao.getTransactionWithEntriesById("tx_repo_mirror"))
    }

    @Test
    fun `migration 9 to 10 adds linkedJournalEntryId column on infaq_distributions`() {
        val dbName = "migration_9_10_test.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `infaq_distributions` (`id` TEXT NOT NULL PRIMARY KEY, `amount` REAL NOT NULL, `recipientName` TEXT NOT NULL, `asnafCategory` TEXT NOT NULL, `dateMillis` INTEGER NOT NULL, `hijriDateString` TEXT NOT NULL, `sourceAccountId` TEXT NOT NULL, `programName` TEXT NOT NULL, `receiptNumber` TEXT NOT NULL, `notes` TEXT NOT NULL, `isVerified` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        "INSERT INTO `infaq_distributions` VALUES ('dist_old', 150000.0, 'Yatim', 'YATIM_DHUAFA', 1700000000000, '2 Jumadil Akhir 1447 H', 'acc_bank', 'Program Lama', 'INV-1', 'Catatan', 1, 1700000000000)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val rawHelper = FrameworkSQLiteOpenHelperFactory().create(config)
        val rawDb = rawHelper.writableDatabase
        AmanahDatabase.MIGRATION_9_10.migrate(rawDb)

        val columns = mutableSetOf<String>()
        rawDb.query("PRAGMA table_info(`infaq_distributions`)").use { cursor ->
            val nameIdx = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) {
                columns.add(cursor.getString(nameIdx))
            }
        }
        assertTrue("linkedJournalEntryId" in columns)

        var preservedLinked = "uninitialized"
        rawDb.query("SELECT linkedJournalEntryId FROM `infaq_distributions` WHERE id='dist_old'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            preservedLinked = cursor.getString(0)
        }
        rawDb.close()
        rawHelper.close()
        context.deleteDatabase(dbName)

        assertEquals("", preservedLinked)
    }

    @Test
    fun `hijri 6-month trend aggregator buckets inflows and expenses across hijri months including year wrap`() {
        val anchorDate = HijriCalendarEngine.toGregorian(hijriYear = 1447, hijriMonth = 6, hijriDay = 2)
        val entries = listOf(
            // Year wrap: Dzulhijjah 1446 H (month 12)
            JournalEntry(
                id = "h_inflow_dzulh",
                gregorianDate = HijriCalendarEngine.toGregorian(1446, 12, 10),
                hijriYear = 1446,
                hijriMonth = 12,
                hijriDay = 10,
                description = "Bonus Dzulhijjah",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_bank", debit = 3_000_000.0, credit = 0.0),
                    JournalLine("acc_salary", debit = 0.0, credit = 3_000_000.0)
                )
            ),
            // Muharram 1447 H (month 1) -> Income 5jt
            JournalEntry(
                id = "h_inflow_muh",
                gregorianDate = HijriCalendarEngine.toGregorian(1447, 1, 5),
                hijriYear = 1447,
                hijriMonth = 1,
                hijriDay = 5,
                description = "Gaji Muharram",
                transactionType = "INFLOW",
                lines = listOf(
                    JournalLine("acc_bank", debit = 5_000_000.0, credit = 0.0),
                    JournalLine("acc_salary", debit = 0.0, credit = 5_000_000.0)
                )
            ),
            // Jumadil Awwal 1447 H (month 5) -> Expense 1.2jt
            JournalEntry(
                id = "h_exp_jum1",
                gregorianDate = HijriCalendarEngine.toGregorian(1447, 5, 28),
                hijriYear = 1447,
                hijriMonth = 5,
                hijriDay = 28,
                description = "Belanja Jumadil Awwal",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine("acc_living", debit = 1_200_000.0, credit = 0.0),
                    JournalLine("acc_bank", debit = 0.0, credit = 1_200_000.0)
                )
            ),
            // Jumadil Akhir 1447 H (month 6) -> Expense 400rb
            JournalEntry(
                id = "h_exp_jum2",
                gregorianDate = HijriCalendarEngine.toGregorian(1447, 6, 2),
                hijriYear = 1447,
                hijriMonth = 6,
                hijriDay = 2,
                description = "Belanja 2 Jumadil Akhir",
                transactionType = "EXPENSE",
                lines = listOf(
                    JournalLine("acc_living", debit = 400_000.0, credit = 0.0),
                    JournalLine("acc_bank", debit = 0.0, credit = 400_000.0)
                )
            )
        )

        // Note: past 6 Hijri months ending at month 6 (Jumadil Akhir 1447) are:
        // 1=Muh, 2=Saf, 3=Rab I, 4=Rab II, 5=Jum I, 6=Jum II (1447 H)
        val trend1447 = TrendChartAggregator.buildSixMonthTrend(
            journalEntries = entries,
            budgets = emptyList(),
            calendarMode = PdfCalendarMode.HIJRIYAH,
            hijriOffsetDays = 0,
            anchorDate = anchorDate
        )
        assertEquals(listOf("Muh", "Saf", "Rab I", "Rab II", "Jum I", "Jum II"), trend1447.map { it.monthLabel })
        assertEquals(5_000_000.0, trend1447[0].incomeAmount, 0.01)
        assertEquals(1_200_000.0, trend1447[4].expenseAmount, 0.01)
        assertEquals("Jumadil Awwal 1447 H", trend1447[4].fullPeriodLabel)
        assertEquals(400_000.0, trend1447[5].expenseAmount, 0.01)
        assertEquals("Jumadil Akhir 1447 H", trend1447[5].fullPeriodLabel)

        // Also test year wrap ending at Rabiul Awwal 1447 H (month 3):
        // Syawwal(10), Dzulq(11), Dzulh(12) 1446 H -> Muh(1), Saf(2), Rab I(3) 1447 H
        val anchorMonth3 = HijriCalendarEngine.toGregorian(hijriYear = 1447, hijriMonth = 3, hijriDay = 15)
        val trendWrap = TrendChartAggregator.buildSixMonthTrend(
            journalEntries = entries,
            budgets = emptyList(),
            calendarMode = PdfCalendarMode.HIJRIYAH,
            hijriOffsetDays = 0,
            anchorDate = anchorMonth3
        )
        assertEquals(listOf("Syw", "Dzulq", "Dzulh", "Muh", "Saf", "Rab I"), trendWrap.map { it.monthLabel })
        assertEquals(1446, trendWrap[2].year)
        assertEquals(3_000_000.0, trendWrap[2].incomeAmount, 0.01)
        assertEquals(1447, trendWrap[3].year)
        assertEquals(5_000_000.0, trendWrap[3].incomeAmount, 0.01)
    }

    @Test
    fun `vault distribution CRUD corrects hijri month from Jumadil Akhir to Jumadil Awwal and restores balances on delete`() = runBlocking {
        val vm = AmanahLedgerViewModel()
        val initialState = vm.uiState.value
        val initialVault = initialState.virtualInfaqVaultBalance
        val initialBank = initialState.accountBalances["acc_bank"] ?: 0.0

        val wrongHijri = HijriDate(year = 1447, month = 6, day = 2) // 2 Jumadil Akhir 1447 H
        val wrongDate = HijriCalendarEngine.toGregorian(1447, 6, 2)

        // 1. CREATE in wrong month (Jumadil Akhir)
        vm.disburseInfaqWithDetails(
            amount = 200_000.0,
            fromAccountId = "acc_bank",
            recipientName = "Panti Asuhan Al-Ikhlas",
            asnafCategory = AsnafCategory.YATIM_DHUAFA,
            programName = "Santunan Bulanan",
            notes = "Input awal",
            date = wrongDate,
            explicitHijriDate = wrongHijri
        )

        val afterCreate = vm.uiState.value
        val createdDist = afterCreate.infaqDistributions.first { it.recipientName == "Panti Asuhan Al-Ikhlas" }
        assertEquals("2 Jumadil Akhir 1447 H", createdDist.hijriDateString)
        assertTrue(createdDist.linkedJournalEntryId.isNotBlank())
        val createdJournal = afterCreate.journalEntries.first { it.id == createdDist.linkedJournalEntryId }
        assertEquals(6, createdJournal.hijriMonth)
        assertEquals(2, createdJournal.hijriDay)
        assertEquals(initialBank - 200_000.0, afterCreate.accountBalances["acc_bank"] ?: 0.0, 0.01)
        assertEquals((initialVault - 200_000.0).coerceAtLeast(0.0), afterCreate.virtualInfaqVaultBalance, 0.01)

        // 2. UPDATE to correct month (25 Jumadil Awwal 1447 H) and updated amount
        val correctedHijri = HijriDate(year = 1447, month = 5, day = 25)
        val correctedDate = HijriCalendarEngine.toGregorian(1447, 5, 25)
        vm.updateInfaqDistributionRecord(
            recordId = createdDist.id,
            amount = 250_000.0,
            fromAccountId = "acc_bank",
            recipientName = "Panti Asuhan Al-Ikhlas (Revisi)",
            asnafCategory = AsnafCategory.FAKIR_MISKIN,
            programName = "Santunan Jumadil Awwal",
            notes = "Dikoreksi ke Jumadil Awwal",
            distributionDate = correctedDate,
            explicitHijriDate = correctedHijri
        )

        val afterUpdate = vm.uiState.value
        val updatedDist = afterUpdate.infaqDistributions.first { it.id == createdDist.id }
        assertEquals("25 Jumadil Awwal 1447 H", updatedDist.hijriDateString)
        assertEquals(250_000.0, updatedDist.amount, 0.01)
        assertEquals("Panti Asuhan Al-Ikhlas (Revisi)", updatedDist.recipientName)
        assertEquals(AsnafCategory.FAKIR_MISKIN, updatedDist.asnafCategory)

        val updatedJournal = afterUpdate.journalEntries.first { it.id == updatedDist.linkedJournalEntryId }
        assertEquals(1447, updatedJournal.hijriYear)
        assertEquals(5, updatedJournal.hijriMonth)
        assertEquals(25, updatedJournal.hijriDay)
        assertEquals(updatedJournal.totalDebit, updatedJournal.totalCredit, 0.01)
        assertEquals(initialBank - 250_000.0, afterUpdate.accountBalances["acc_bank"] ?: 0.0, 0.01)

        // 3. DELETE removes both distribution record & linked journal entry and restores original balances
        vm.deleteInfaqDistributionRecord(createdDist.id)
        val afterDelete = vm.uiState.value
        assertFalse(afterDelete.infaqDistributions.any { it.id == createdDist.id })
        assertFalse(afterDelete.journalEntries.any { it.id == updatedDist.linkedJournalEntryId })
        assertEquals(initialBank, afterDelete.accountBalances["acc_bank"] ?: 0.0, 0.01)
        assertEquals(initialVault, afterDelete.virtualInfaqVaultBalance, 0.01)
    }
}
