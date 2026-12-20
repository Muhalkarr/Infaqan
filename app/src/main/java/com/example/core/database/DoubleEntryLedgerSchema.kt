package com.example.core.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.receipt.ReceiptAttachment
import com.example.core.receipt.ReceiptType
import org.json.JSONObject
import java.util.Date
import kotlin.math.abs

enum class NormalBalance {
    DEBIT,
    CREDIT;

    companion object {
        fun forCategory(category: AccountCategory): NormalBalance = when (category) {
            AccountCategory.ASSET,
            AccountCategory.EXPENSE -> DEBIT
            AccountCategory.LIABILITY,
            AccountCategory.EQUITY,
            AccountCategory.INCOME_KASAB,
            AccountCategory.INCOME_NON_KASAB -> CREDIT
        }

        fun forCategoryName(categoryName: String): NormalBalance {
            val category = try {
                AccountCategory.valueOf(categoryName)
            } catch (_: Exception) {
                AccountCategory.ASSET
            }
            return forCategory(category)
        }
    }
}

/**
 * Normalized Chart of Accounts table (`accounts`) for the double-entry ledger.
 */
@Entity(
    tableName = "accounts",
    indices = [
        Index(value = ["code"]),
        Index(value = ["category"]),
        Index(value = ["isActive"])
    ]
)
data class LedgerAccountEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val category: String,
    val normalBalance: String, // "DEBIT" or "CREDIT"
    val description: String = "",
    val isCustom: Boolean = false,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Normalized Double-Entry Transaction Header table (`transactions`).
 * Every transaction groups 2 or more balanced debit/credit rows in `entries`.
 */
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["transactionDateMillis"]),
        Index(value = ["transactionType"]),
        Index(value = ["transactionDateMillis", "transactionType"]),
        Index(value = ["isBalanced"]),
        Index(value = ["isPosted"])
    ]
)
data class LedgerTransactionEntity(
    @PrimaryKey val id: String,
    val transactionDateMillis: Long,
    val hijriYear: Int,
    val hijriMonth: Int,
    val hijriDay: Int,
    val description: String,
    val transactionType: String, // INFLOW, EXPENSE, INFAQ_PAYOUT, TRANSFER, INITIAL_BALANCE
    val referenceNumber: String = "",
    val totalDebit: Double,
    val totalCredit: Double,
    val isBalanced: Boolean = abs(totalDebit - totalCredit) < 0.01,
    val isPosted: Boolean = true,
    val receiptAttachmentJson: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Normalized Double-Entry Ledger Lines table (`entries`).
 * Each row represents a single debit or credit posting against an account inside a transaction.
 */
@Entity(
    tableName = "entries",
    foreignKeys = [
        ForeignKey(
            entity = LedgerTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = LedgerAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["transactionId"]),
        Index(value = ["accountId"]),
        Index(value = ["accountId", "transactionId"])
    ]
)
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val accountId: String,
    val debit: Double = 0.0,
    val credit: Double = 0.0,
    val lineOrder: Int = 0,
    val memo: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * One-to-many Room relation: a Transaction header with all of its Ledger Entries.
 */
data class TransactionWithEntries(
    @Embedded val transaction: LedgerTransactionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "transactionId"
    )
    val entries: List<LedgerEntryEntity>
)

/**
 * One-to-many Room relation: an Account with all of its Ledger Entries.
 */
data class AccountWithEntries(
    @Embedded val account: LedgerAccountEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "accountId"
    )
    val entries: List<LedgerEntryEntity>
)

/**
 * Entry joined with its referenced Account metadata.
 */
data class EntryWithAccount(
    @Embedded val entry: LedgerEntryEntity,
    @Relation(
        parentColumn = "accountId",
        entityColumn = "id"
    )
    val account: LedgerAccountEntity
)

/**
 * SQL-aggregated per-account debit, credit, and net balance projection.
 */
data class AccountBalanceProjection(
    val accountId: String,
    val accountCode: String,
    val accountName: String,
    val category: String,
    val normalBalance: String,
    val totalDebit: Double,
    val totalCredit: Double
) {
    val netBalance: Double
        get() = if (normalBalance == NormalBalance.DEBIT.name) {
            totalDebit - totalCredit
        } else {
            totalCredit - totalDebit
        }
}

/**
 * SQL-aggregated Trial Balance audit summary across all posted transactions.
 */
data class TrialBalanceSummary(
    val totalDebits: Double,
    val totalCredits: Double,
    val transactionCount: Int,
    val entryCount: Int,
    val unbalancedTransactionCount: Int
) {
    val difference: Double
        get() = totalDebits - totalCredits

    val isBalanced: Boolean
        get() = abs(difference) < 0.01 && unbalancedTransactionCount == 0
}

object DoubleEntryMappers {

    fun toEntity(account: Account, isActive: Boolean = true): LedgerAccountEntity {
        val normal = NormalBalance.forCategory(account.category).name
        return LedgerAccountEntity(
            id = account.id,
            code = account.code,
            name = account.name,
            category = account.category.name,
            normalBalance = normal,
            description = account.description,
            isCustom = account.isCustom || account.id.startsWith("acc_custom"),
            isActive = isActive,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun toDomain(entity: LedgerAccountEntity): Account {
        val cat = try {
            AccountCategory.valueOf(entity.category)
        } catch (_: Exception) {
            AccountCategory.ASSET
        }
        return Account(
            id = entity.id,
            code = entity.code,
            name = entity.name,
            category = cat,
            description = entity.description,
            isCustom = entity.isCustom
        )
    }

    fun toTransactionWithEntries(
        entry: JournalEntry,
        referenceNumber: String = "",
        isPosted: Boolean = true
    ): TransactionWithEntries {
        val now = System.currentTimeMillis()
        val totalDebit = entry.lines.sumOf { it.debit }
        val totalCredit = entry.lines.sumOf { it.credit }
        val receiptJson = entry.receiptAttachment?.let { r ->
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("title", r.title)
            obj.put("receiptType", r.receiptType.name)
            obj.put("merchantName", r.merchantName)
            obj.put("referenceNumber", r.referenceNumber)
            obj.put("digitalVerificationHash", r.digitalVerificationHash)
            obj.put("notes", r.notes)
            obj.put("amount", r.amount)
            obj.put("createdAtMillis", r.createdAtMillis)
            if (!r.imagePath.isNullOrBlank()) {
                obj.put("imagePath", r.imagePath)
            }
            obj.toString()
        }

        val txEntity = LedgerTransactionEntity(
            id = entry.id,
            transactionDateMillis = entry.gregorianDate.time,
            hijriYear = entry.hijriYear,
            hijriMonth = entry.hijriMonth,
            hijriDay = entry.hijriDay,
            description = entry.description,
            transactionType = entry.transactionType,
            referenceNumber = referenceNumber,
            totalDebit = totalDebit,
            totalCredit = totalCredit,
            isBalanced = abs(totalDebit - totalCredit) < 0.01,
            isPosted = isPosted,
            receiptAttachmentJson = receiptJson,
            createdAtMillis = entry.gregorianDate.time,
            updatedAtMillis = now
        )

        val entryEntities = entry.lines.mapIndexed { index, line ->
            LedgerEntryEntity(
                id = "${entry.id}_line_${index}_${line.accountId}",
                transactionId = entry.id,
                accountId = line.accountId,
                debit = line.debit,
                credit = line.credit,
                lineOrder = index,
                memo = entry.description,
                createdAtMillis = entry.gregorianDate.time
            )
        }

        return TransactionWithEntries(
            transaction = txEntity,
            entries = entryEntities
        )
    }

    fun toDomainJournalEntry(txWithEntries: TransactionWithEntries): JournalEntry {
        val tx = txWithEntries.transaction
        val lines = txWithEntries.entries
            .sortedBy { it.lineOrder }
            .map { e ->
                JournalLine(
                    accountId = e.accountId,
                    debit = e.debit,
                    credit = e.credit
                )
            }

        var receipt: ReceiptAttachment? = null
        if (!tx.receiptAttachmentJson.isNullOrBlank()) {
            try {
                val obj = JSONObject(tx.receiptAttachmentJson)
                receipt = ReceiptAttachment(
                    id = obj.optString("id"),
                    title = obj.optString("title", "Bukti"),
                    receiptType = try {
                        ReceiptType.valueOf(obj.optString("receiptType", "STORE_RECEIPT"))
                    } catch (_: Exception) {
                        ReceiptType.STORE_RECEIPT
                    },
                    merchantName = obj.optString("merchantName", ""),
                    referenceNumber = obj.optString("referenceNumber", ""),
                    digitalVerificationHash = obj.optString("digitalVerificationHash", ""),
                    notes = obj.optString("notes", ""),
                    amount = obj.optDouble("amount", 0.0),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                    imagePath = if (obj.has("imagePath") && obj.getString("imagePath").isNotBlank()) {
                        obj.getString("imagePath")
                    } else null
                )
            } catch (_: Exception) {}
        }

        return JournalEntry(
            id = tx.id,
            gregorianDate = Date(tx.transactionDateMillis),
            hijriYear = tx.hijriYear,
            hijriMonth = tx.hijriMonth,
            hijriDay = tx.hijriDay,
            description = tx.description,
            transactionType = tx.transactionType,
            lines = lines,
            receiptAttachment = receipt
        )
    }

    fun defaultChartOfAccounts(): List<Account> = listOf(
        Account("acc_cash", "101", "Kas Fisik / Dompet Tunai", AccountCategory.ASSET, "Uang kas fisik di dompet"),
        Account("acc_bank", "102", "Rekening Bank Syariah", AccountCategory.ASSET, "Tabungan mudharabah/wadiah"),
        Account("acc_bank_konven", "102.1", "Rekening Bank Konvensional", AccountCategory.ASSET, "Rekening perbankan umum / konvensional"),
        Account("acc_bank_special", "102.2", "Tabungan Khusus (Haji/Pendidikan)", AccountCategory.ASSET, "Tabungan khusus amanah & ibadah haji"),
        Account("acc_ewallet", "105", "Saldo Dompet Digital", AccountCategory.ASSET, "Saldo uang elektronik / dompet digital"),
        Account("acc_gold", "103", "Tabungan Emas Fisik", AccountCategory.ASSET, "Logam mulia batangan"),
        Account("acc_other_asset", "106", "Aset & Kantong Khusus Lainnya", AccountCategory.ASSET, "Saldo simpanan kantong khusus / lainnya"),
        Account("acc_zakat_reserve", "107", "Rekening Khusus Zakat Wajib & Maal", AccountCategory.ASSET, "Dana cadangan khusus pemenuhan kewajiban Zakat Maal & Zakat Wajib"),
        Account("acc_receivable", "104", "Piutang Qardh Hasan Diberikan", AccountCategory.ASSET, "Dana pinjaman kebajikan tanpa riba yang belum kembali"),
        Account("acc_vault", "201", "Virtual Infaq Vault (Titipan Amanah)", AccountCategory.LIABILITY, "Hak Mustahiq yang wajib disalurkan"),
        Account("acc_debt", "202", "Hutang Qardh / Cicilan", AccountCategory.LIABILITY, "Kewajiban pihak ketiga"),
        Account("acc_equity", "301", "Modal Awal / Harta Bersih", AccountCategory.EQUITY, "Saldo awal harta"),
        Account("acc_salary", "401", "Kasab: Ujrah / Gaji Pokok", AccountCategory.INCOME_KASAB, "Penghasilan kerja aktif"),
        Account("acc_trade", "402", "Kasab: Margin Usaha Dagang", AccountCategory.INCOME_KASAB, "Laba tijarah halal"),
        Account("acc_gift", "451", "Non-Kasab: Hibah & Hadiah", AccountCategory.INCOME_NON_KASAB, "Pemberian sukarela keluarga/rekan"),
        Account("acc_rikaz", "452", "Non-Kasab: Rikaz / Temuan", AccountCategory.INCOME_NON_KASAB, "Harta karun purbakala kuno (wajib zakat 20% seketika - HR. Bukhari No. 1499 & PMA No. 52/2014)"),
        Account("acc_syubhat", "453", "Non-Kasab: Karantina Syubhat", AccountCategory.INCOME_NON_KASAB, "Dana bunga bank / tidak jelas halal"),
        Account("acc_living", "501", "Biaya Hidup & Pangan", AccountCategory.EXPENSE, "Belanja pangan, konsumsi & dapur"),
        Account("acc_transport", "502", "Transportasi & Bensin", AccountCategory.EXPENSE, "Bahan bakar, ojek, tol & servis"),
        Account("acc_utility", "503", "Tagihan Listrik, Air & Pulsa", AccountCategory.EXPENSE, "PLN, PDAM, pulsa & paket internet"),
        Account("acc_education", "504", "Pendidikan & Majelis Dakwah", AccountCategory.EXPENSE, "SPP sekolah, buku kajian & majelis ilmu"),
        Account("acc_health", "505", "Kesehatan & Pengobatan", AccountCategory.EXPENSE, "Obat, vitamin & medis keluarga"),
        Account("acc_entertainment", "507", "Hiburan & Rekreasi Halal", AccountCategory.EXPENSE, "Kebutuhan rekreasi dan hiburan keluarga"),
        Account("acc_other_exp", "506", "Pengeluaran Rutin Lainnya", AccountCategory.EXPENSE, "Kebutuhan operasional rumah tangga"),
        Account("acc_infaq_expense", "509", "Beban Infaq & Zakat", AccountCategory.EXPENSE, "Alokasi beban infaq syukur dan kewajiban zakat"),
        Account("acc_sedekah_extra", "598", "Sedekah Ekstra & Sukarela", AccountCategory.EXPENSE, "Sedekah sukarela melebihi kewajiban atau hasil round-up"),
        Account("acc_disbursed", "599", "Penyaluran Infaq Terbayar", AccountCategory.EXPENSE, "Realisasi distribusi ke mustahiq")
    )

    fun inferFallbackAccount(accountId: String): LedgerAccountEntity {
        val defaultMatch = defaultChartOfAccounts().firstOrNull { it.id == accountId }
        if (defaultMatch != null) return toEntity(defaultMatch)

        val category = when {
            accountId.contains("zakat") -> AccountCategory.ASSET
            accountId.contains("exp") || accountId.contains("disbursed") || accountId.contains("sedekah") -> AccountCategory.EXPENSE
            accountId.contains("vault") || accountId.contains("debt") -> AccountCategory.LIABILITY
            accountId.contains("equity") -> AccountCategory.EQUITY
            accountId.contains("salary") || accountId.contains("trade") -> AccountCategory.INCOME_KASAB
            accountId.contains("gift") || accountId.contains("rikaz") || accountId.contains("syubhat") -> AccountCategory.INCOME_NON_KASAB
            else -> AccountCategory.ASSET
        }
        return LedgerAccountEntity(
            id = accountId,
            code = "${category.codePrefix}.99",
            name = accountId.removePrefix("acc_").replace('_', ' ').replaceFirstChar { it.uppercase() },
            category = category.name,
            normalBalance = NormalBalance.forCategory(category).name,
            description = "Akun buku besar terpulihkan otomatis",
            isCustom = accountId.startsWith("acc_custom"),
            isActive = true
        )
    }
}
