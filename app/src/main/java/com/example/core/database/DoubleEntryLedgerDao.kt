package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.core.accounting.JournalEntry
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs

@Dao
interface DoubleEntryLedgerDao {

    // ==========================
    // ACCOUNTS QUERIES & MUTATIONS
    // ==========================

    @Query("SELECT * FROM accounts ORDER BY code ASC, name ASC")
    fun getAllAccountsFlow(): Flow<List<LedgerAccountEntity>>

    @Query("SELECT * FROM accounts WHERE isActive = 1 ORDER BY code ASC, name ASC")
    fun getActiveAccountsFlow(): Flow<List<LedgerAccountEntity>>

    @Query("SELECT * FROM accounts WHERE category = :category AND isActive = 1 ORDER BY code ASC")
    fun getAccountsByCategoryFlow(category: String): Flow<List<LedgerAccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY code ASC, name ASC")
    suspend fun getAllAccounts(): List<LedgerAccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: String): LedgerAccountEntity?

    @Query("SELECT id FROM accounts")
    suspend fun getAllAccountIds(): List<String>

    @Upsert
    suspend fun upsertAccount(account: LedgerAccountEntity)

    @Upsert
    suspend fun upsertAccounts(accounts: List<LedgerAccountEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAccountsIfMissing(accounts: List<LedgerAccountEntity>)

    @Query("UPDATE accounts SET isActive = :isActive, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun setAccountActive(id: String, isActive: Boolean, updatedAtMillis: Long = System.currentTimeMillis())

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteAccountById(id: String)

    // ==========================
    // TRANSACTIONS & ENTRIES QUERIES
    // ==========================

    @Transaction
    @Query("SELECT * FROM transactions ORDER BY transactionDateMillis DESC")
    fun getAllTransactionsWithEntriesFlow(): Flow<List<TransactionWithEntries>>

    @Transaction
    @Query("SELECT * FROM transactions WHERE isPosted = 1 ORDER BY transactionDateMillis DESC")
    fun getPostedTransactionsWithEntriesFlow(): Flow<List<TransactionWithEntries>>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :transactionId LIMIT 1")
    fun getTransactionWithEntriesByIdFlow(transactionId: String): Flow<TransactionWithEntries?>

    @Transaction
    @Query("SELECT * FROM transactions ORDER BY transactionDateMillis DESC")
    suspend fun getAllTransactionsWithEntries(): List<TransactionWithEntries>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :transactionId LIMIT 1")
    suspend fun getTransactionWithEntriesById(transactionId: String): TransactionWithEntries?

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun getTransactionsCount(): Int

    @Transaction
    @Query("SELECT * FROM accounts WHERE id = :accountId LIMIT 1")
    fun getAccountWithEntriesFlow(accountId: String): Flow<AccountWithEntries?>

    @Query("SELECT * FROM entries WHERE accountId = :accountId ORDER BY createdAtMillis DESC, lineOrder ASC")
    fun getEntriesForAccountFlow(accountId: String): Flow<List<LedgerEntryEntity>>

    @Transaction
    @Query("SELECT * FROM entries WHERE accountId = :accountId ORDER BY createdAtMillis DESC, lineOrder ASC")
    fun getEntriesWithAccountFlow(accountId: String): Flow<List<EntryWithAccount>>

    @Query("SELECT * FROM entries WHERE transactionId = :transactionId ORDER BY lineOrder ASC")
    suspend fun getEntriesForTransaction(transactionId: String): List<LedgerEntryEntity>

    // ==========================
    // BALANCE & TRIAL BALANCE PROJECTIONS
    // ==========================

    @Query(
        """
        SELECT
            a.id AS accountId,
            a.code AS accountCode,
            a.name AS accountName,
            a.category AS category,
            a.normalBalance AS normalBalance,
            COALESCE(SUM(CASE WHEN t.isPosted = 1 THEN e.debit ELSE 0.0 END), 0.0) AS totalDebit,
            COALESCE(SUM(CASE WHEN t.isPosted = 1 THEN e.credit ELSE 0.0 END), 0.0) AS totalCredit
        FROM accounts a
        LEFT JOIN entries e ON a.id = e.accountId
        LEFT JOIN transactions t ON e.transactionId = t.id
        WHERE a.isActive = 1
        GROUP BY a.id
        ORDER BY a.code ASC, a.name ASC
        """
    )
    fun getAccountBalancesFlow(): Flow<List<AccountBalanceProjection>>

    @Query(
        """
        SELECT
            a.id AS accountId,
            a.code AS accountCode,
            a.name AS accountName,
            a.category AS category,
            a.normalBalance AS normalBalance,
            COALESCE(SUM(CASE WHEN t.isPosted = 1 THEN e.debit ELSE 0.0 END), 0.0) AS totalDebit,
            COALESCE(SUM(CASE WHEN t.isPosted = 1 THEN e.credit ELSE 0.0 END), 0.0) AS totalCredit
        FROM accounts a
        LEFT JOIN entries e ON a.id = e.accountId
        LEFT JOIN transactions t ON e.transactionId = t.id
        WHERE a.isActive = 1
        GROUP BY a.id
        ORDER BY a.code ASC, a.name ASC
        """
    )
    suspend fun getAccountBalances(): List<AccountBalanceProjection>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN t.isPosted = 1 THEN e.debit ELSE 0.0 END), 0.0) AS totalDebits,
            COALESCE(SUM(CASE WHEN t.isPosted = 1 THEN e.credit ELSE 0.0 END), 0.0) AS totalCredits,
            COUNT(DISTINCT CASE WHEN t.isPosted = 1 THEN t.id END) AS transactionCount,
            COUNT(CASE WHEN t.isPosted = 1 THEN e.id END) AS entryCount,
            COUNT(DISTINCT CASE WHEN t.isBalanced = 0 THEN t.id END) AS unbalancedTransactionCount
        FROM transactions t
        LEFT JOIN entries e ON t.id = e.transactionId
        """
    )
    fun getTrialBalanceSummaryFlow(): Flow<TrialBalanceSummary>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN t.isPosted = 1 THEN e.debit ELSE 0.0 END), 0.0) AS totalDebits,
            COALESCE(SUM(CASE WHEN t.isPosted = 1 THEN e.credit ELSE 0.0 END), 0.0) AS totalCredits,
            COUNT(DISTINCT CASE WHEN t.isPosted = 1 THEN t.id END) AS transactionCount,
            COUNT(CASE WHEN t.isPosted = 1 THEN e.id END) AS entryCount,
            COUNT(DISTINCT CASE WHEN t.isBalanced = 0 THEN t.id END) AS unbalancedTransactionCount
        FROM transactions t
        LEFT JOIN entries e ON t.id = e.transactionId
        """
    )
    suspend fun getTrialBalanceSummary(): TrialBalanceSummary

    // ==========================
    // INTERNAL & ATOMIC DOUBLE-ENTRY WRITES
    // ==========================

    @Upsert
    suspend fun upsertTransactionHeader(transaction: LedgerTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<LedgerEntryEntity>)

    @Query("DELETE FROM entries WHERE transactionId = :transactionId")
    suspend fun deleteEntriesForTransaction(transactionId: String)

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun deleteTransactionById(transactionId: String)

    @Query("DELETE FROM entries")
    suspend fun clearAllEntries()

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    @Query("DELETE FROM accounts")
    suspend fun clearAllAccounts()

    /**
     * Atomically posts a balanced double-entry transaction and its entry lines.
     * Validates double-entry invariants strictly and enforces foreign key integrity.
     */
    @Transaction
    suspend fun postDoubleEntryTransaction(
        transaction: LedgerTransactionEntity,
        entries: List<LedgerEntryEntity>
    ) {
        require(entries.size >= 2) {
            "Transaksi double-entry wajib memiliki minimal 2 baris (debit & kredit), ditemukan ${entries.size}"
        }
        require(entries.all { it.transactionId == transaction.id }) {
            "Semua baris entry harus merujuk transactionId yang sama (${transaction.id})"
        }
        require(entries.all { it.debit >= 0.0 && it.credit >= 0.0 && !(it.debit == 0.0 && it.credit == 0.0) }) {
            "Setiap baris entry harus bernilai non-negatif dan memiliki nominal debit atau kredit > 0"
        }

        val sumDebit = entries.sumOf { it.debit }
        val sumCredit = entries.sumOf { it.credit }
        require(abs(sumDebit - sumCredit) < 0.01) {
            "Entri double-entry tidak seimbang: Total Debit ($sumDebit) != Total Kredit ($sumCredit)"
        }
        require(
            abs(transaction.totalDebit - sumDebit) < 0.01 &&
                abs(transaction.totalCredit - sumCredit) < 0.01 &&
                transaction.isBalanced
        ) {
            "Ringkasan transaksi tidak cocok atau tidak seimbang (header: ${transaction.totalDebit}/${transaction.totalCredit}, lines: $sumDebit/$sumCredit)"
        }

        upsertTransactionHeader(transaction)
        deleteEntriesForTransaction(transaction.id)
        insertEntries(entries)
    }

    /**
     * Mirror helper that ensures referenced accounts exist before atomically posting
     * a batch of domain JournalEntry records into `transactions` and `entries`.
     */
    @Transaction
    suspend fun mirrorJournalEntries(journalEntries: List<JournalEntry>) {
        if (journalEntries.isEmpty()) return
        val existingIds = getAllAccountIds().toHashSet()
        val missingAccountIds = journalEntries
            .flatMap { it.lines }
            .map { it.accountId }
            .distinct()
            .filterNot { it in existingIds }

        if (missingAccountIds.isNotEmpty()) {
            insertAccountsIfMissing(missingAccountIds.map { DoubleEntryMappers.inferFallbackAccount(it) })
        }

        for (entry in journalEntries) {
            val mapped = DoubleEntryMappers.toTransactionWithEntries(entry)
            postDoubleEntryTransaction(mapped.transaction, mapped.entries)
        }
    }

    @Transaction
    suspend fun clearTransactionsAndEntries() {
        clearAllEntries()
        clearAllTransactions()
    }
}
