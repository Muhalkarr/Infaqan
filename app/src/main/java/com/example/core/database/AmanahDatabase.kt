package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.budget.BudgetAllocation
import com.example.core.ibadah.IbadahGoal
import com.example.core.ibadah.IbadahGoalType
import com.example.core.infaq.SedekahSubuhState
import com.example.core.qardh.QardhInstallment
import com.example.core.qardh.QardhRecord
import com.example.core.qardh.QardhStatus
import com.example.core.qardh.QardhType
import com.example.core.receipt.ReceiptAttachment
import com.example.core.receipt.ReceiptType
import com.example.core.wallet.WalletAccount
import com.example.core.wallet.WalletType
import com.example.core.accounting.AccountCategory
import com.example.core.infaq.AsnafCategory
import com.example.core.infaq.InfaqCalculationType
import com.example.core.infaq.InfaqDistributionRecord
import com.example.core.infaq.InfaqRule
import com.example.core.scheduler.RecurringFrequency
import com.example.core.scheduler.RecurringTransaction
import com.example.core.scheduler.RecurringType
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import com.example.core.rezeki.RezekiCategory
import com.example.core.rezeki.RezekiNonTunaiDao
import com.example.core.rezeki.RezekiNonTunaiEntity
import com.example.core.rezeki.RezekiNonTunaiRecord

@Database(
    entities = [
        JournalEntryEntity::class,
        LedgerAccountEntity::class,
        LedgerTransactionEntity::class,
        LedgerEntryEntity::class,
        WalletAccountEntity::class,
        IbadahGoalEntity::class,
        QardhRecordEntity::class,
        BudgetAllocationEntity::class,
        SedekahSubuhEntity::class,
        SettingsEntity::class,
        CustomRulingEntity::class,
        RecurringTransactionEntity::class,
        InfaqRuleEntity::class,
        InfaqDistributionEntity::class,
        RezekiNonTunaiEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class AmanahDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalEntryDao
    fun transactionDao(): TransactionDao = journalDao()
    abstract fun doubleEntryLedgerDao(): DoubleEntryLedgerDao
    abstract fun walletDao(): WalletDao
    abstract fun ibadahGoalDao(): IbadahGoalDao
    abstract fun qardhDao(): QardhDao
    abstract fun budgetDao(): BudgetDao
    abstract fun sedekahSubuhDao(): SedekahSubuhDao
    abstract fun settingsDao(): SettingsDao
    abstract fun rulingDao(): RulingDao
    abstract fun recurringTransactionDao(): RecurringTransactionDao
    abstract fun infaqRuleDao(): InfaqRuleDao
    abstract fun infaqDistributionDao(): InfaqDistributionDao
    abstract fun rezekiNonTunaiDao(): RezekiNonTunaiDao


    companion object {
        @Volatile
        private var INSTANCE: AmanahDatabase? = null

        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `accounts` (
                        `id` TEXT NOT NULL,
                        `code` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `normalBalance` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `isCustom` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_code` ON `accounts` (`code`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_category` ON `accounts` (`category`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_isActive` ON `accounts` (`isActive`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transactions` (
                        `id` TEXT NOT NULL,
                        `transactionDateMillis` INTEGER NOT NULL,
                        `hijriYear` INTEGER NOT NULL,
                        `hijriMonth` INTEGER NOT NULL,
                        `hijriDay` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        `transactionType` TEXT NOT NULL,
                        `referenceNumber` TEXT NOT NULL,
                        `totalDebit` REAL NOT NULL,
                        `totalCredit` REAL NOT NULL,
                        `isBalanced` INTEGER NOT NULL,
                        `isPosted` INTEGER NOT NULL,
                        `receiptAttachmentJson` TEXT,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_transactionDateMillis` ON `transactions` (`transactionDateMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_transactionType` ON `transactions` (`transactionType`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_transactionDateMillis_transactionType` ON `transactions` (`transactionDateMillis`, `transactionType`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_isBalanced` ON `transactions` (`isBalanced`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_isPosted` ON `transactions` (`isPosted`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `entries` (
                        `id` TEXT NOT NULL,
                        `transactionId` TEXT NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `debit` REAL NOT NULL,
                        `credit` REAL NOT NULL,
                        `lineOrder` INTEGER NOT NULL,
                        `memo` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`transactionId`) REFERENCES `transactions`(`id`) ON UPDATE CASCADE ON DELETE CASCADE,
                        FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE CASCADE ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_entries_transactionId` ON `entries` (`transactionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_entries_accountId` ON `entries` (`accountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_entries_accountId_transactionId` ON `entries` (`accountId`, `transactionId`)")
            }
        }

        val MIGRATION_9_10: Migration = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `infaq_distributions` ADD COLUMN `linkedJournalEntryId` TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun getDatabase(context: Context): AmanahDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AmanahDatabase::class.java,
                    "amanah_ledger_syariah.db"
                ).addMigrations(MIGRATION_8_9, MIGRATION_9_10)
                    .fallbackToDestructiveMigration(false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

object EntityMappers {

    fun toEntity(entry: JournalEntry): JournalEntryEntity {
        val linesArray = JSONArray()
        for (l in entry.lines) {
            val obj = JSONObject()
            obj.put("accountId", l.accountId)
            obj.put("debit", l.debit)
            obj.put("credit", l.credit)
            linesArray.put(obj)
        }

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

        return JournalEntryEntity(
            id = entry.id,
            dateMillis = entry.gregorianDate.time,
            hijriYear = entry.hijriYear,
            hijriMonth = entry.hijriMonth,
            hijriDay = entry.hijriDay,
            description = entry.description,
            transactionType = entry.transactionType,
            linesJson = linesArray.toString(),
            receiptAttachmentJson = receiptJson,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun toDomain(entity: JournalEntryEntity): JournalEntry {
        val lines = mutableListOf<JournalLine>()
        try {
            val arr = JSONArray(entity.linesJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                lines.add(
                    JournalLine(
                        accountId = obj.getString("accountId"),
                        debit = obj.optDouble("debit", 0.0),
                        credit = obj.optDouble("credit", 0.0)
                    )
                )
            }
        } catch (_: Exception) {}

        var receipt: ReceiptAttachment? = null
        if (!entity.receiptAttachmentJson.isNullOrBlank()) {
            try {
                val obj = JSONObject(entity.receiptAttachmentJson)
                receipt = ReceiptAttachment(
                    id = obj.optString("id"),
                    title = obj.optString("title", "Bukti"),
                    receiptType = try {
                        ReceiptType.valueOf(obj.optString("receiptType", "STORE_RECEIPT"))
                    } catch (_: Exception) { ReceiptType.STORE_RECEIPT },
                    merchantName = obj.optString("merchantName", ""),
                    referenceNumber = obj.optString("referenceNumber", ""),
                    digitalVerificationHash = obj.optString("digitalVerificationHash", ""),
                    notes = obj.optString("notes", ""),
                    amount = obj.optDouble("amount", 0.0),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                    imagePath = if (obj.has("imagePath") && obj.getString("imagePath").isNotBlank()) obj.getString("imagePath") else null
                )
            } catch (_: Exception) {}
        }

        return JournalEntry(
            id = entity.id,
            gregorianDate = Date(entity.dateMillis),
            hijriYear = entity.hijriYear,
            hijriMonth = entity.hijriMonth,
            hijriDay = entity.hijriDay,
            description = entity.description,
            transactionType = entity.transactionType,
            lines = lines,
            receiptAttachment = receipt
        )
    }

    fun toEntity(w: WalletAccount): WalletAccountEntity {
        return WalletAccountEntity(
            id = w.id,
            name = w.name,
            type = w.type.name,
            institutionName = w.institutionName,
            accountNumber = w.accountNumber,
            linkedAccountId = w.linkedAccountId,
            colorHex = w.colorHex,
            isDefault = w.isDefault,
            notes = w.notes
        )
    }

    fun toDomain(e: WalletAccountEntity): WalletAccount {
        return WalletAccount(
            id = e.id,
            name = e.name,
            type = try { WalletType.valueOf(e.type) } catch (_: Exception) { WalletType.CASH },
            institutionName = e.institutionName,
            accountNumber = e.accountNumber,
            linkedAccountId = e.linkedAccountId,
            colorHex = e.colorHex,
            isDefault = e.isDefault,
            notes = e.notes
        )
    }

    fun toEntity(g: IbadahGoal): IbadahGoalEntity {
        return IbadahGoalEntity(
            id = g.id,
            type = g.type.name,
            title = g.title,
            targetAmount = g.targetAmount,
            currentAccumulated = g.currentAccumulated,
            targetHijriYearMonth = g.targetHijriYearMonth,
            targetMonthsRemaining = g.targetMonthsRemaining,
            linkedWalletId = g.linkedWalletId,
            notes = g.notes,
            isCompleted = g.isCompleted
        )
    }

    fun toDomain(e: IbadahGoalEntity): IbadahGoal {
        return IbadahGoal(
            id = e.id,
            type = try { IbadahGoalType.valueOf(e.type) } catch (_: Exception) { IbadahGoalType.QURBAN_KAMBING },
            title = e.title,
            targetAmount = e.targetAmount,
            currentAccumulated = e.currentAccumulated,
            targetHijriYearMonth = e.targetHijriYearMonth,
            targetMonthsRemaining = e.targetMonthsRemaining,
            linkedWalletId = e.linkedWalletId,
            notes = e.notes,
            isCompleted = e.isCompleted
        )
    }

    fun toEntity(q: QardhRecord): QardhRecordEntity {
        val instArr = JSONArray()
        for (i in q.installments) {
            val obj = JSONObject()
            obj.put("id", i.id)
            obj.put("qardhId", i.qardhId)
            obj.put("dateMillis", i.dateMillis)
            obj.put("amount", i.amount)
            obj.put("note", i.note)
            obj.put("fromWalletId", i.fromWalletId)
            instArr.put(obj)
        }
        return QardhRecordEntity(
            id = q.id,
            type = q.type.name,
            counterpartyName = q.counterpartyName,
            totalAmount = q.totalAmount,
            remainingAmount = q.remainingAmount,
            agreementDateMillis = q.startDateMillis,
            dueDateMillis = q.dueDateMillis,
            witnessName = q.witnessName,
            notes = q.notes,
            status = q.status.name,
            installmentsJson = instArr.toString()
        )
    }

    fun toDomain(e: QardhRecordEntity): QardhRecord {
        val installments = mutableListOf<QardhInstallment>()
        try {
            val arr = JSONArray(e.installmentsJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                installments.add(
                    QardhInstallment(
                        id = obj.getString("id"),
                        qardhId = obj.optString("qardhId", e.id),
                        amount = obj.getDouble("amount"),
                        dateMillis = obj.getLong("dateMillis"),
                        fromWalletId = obj.optString("fromWalletId", "acc_cash"),
                        note = obj.optString("note", "")
                    )
                )
            }
        } catch (_: Exception) {}

        return QardhRecord(
            id = e.id,
            type = try { QardhType.valueOf(e.type) } catch (_: Exception) { QardhType.PIUTANG_SAYA },
            counterpartyName = e.counterpartyName,
            totalAmount = e.totalAmount,
            remainingAmount = e.remainingAmount,
            startDateMillis = e.agreementDateMillis,
            dueDateMillis = e.dueDateMillis,
            witnessName = e.witnessName,
            notes = e.notes,
            status = try { QardhStatus.valueOf(e.status) } catch (_: Exception) { QardhStatus.AKTIF },
            installments = installments
        )
    }

    fun toEntity(b: BudgetAllocation): BudgetAllocationEntity {
        return BudgetAllocationEntity(
            id = b.id,
            accountId = b.accountId,
            categoryName = b.categoryName,
            monthlyLimit = b.monthlyLimit,
            iconKey = b.iconKey,
            alertThresholdPercent = b.alertThresholdPercent
        )
    }

    fun toDomain(e: BudgetAllocationEntity): BudgetAllocation {
        return BudgetAllocation(
            id = e.id,
            accountId = e.accountId,
            categoryName = e.categoryName,
            monthlyLimit = e.monthlyLimit,
            iconKey = e.iconKey,
            alertThresholdPercent = e.alertThresholdPercent
        )
    }

    fun toEntity(r: com.example.core.shariah.ShariahRuling): CustomRulingEntity {
        return CustomRulingEntity(
            id = r.id,
            title = r.title,
            category = r.category,
            authority = r.authority,
            referenceNumber = r.referenceNumber,
            summary = r.summary,
            detailedRuling = r.detailedRuling,
            calculationFormula = r.calculationFormula,
            dalilSource = r.dalilSource,
            dalilArabic = r.dalilArabic,
            dalilTranslation = r.dalilTranslation,
            isCustom = r.isCustom,
            isEnabled = r.isEnabled,
            updatedAtMillis = r.updatedAtMillis
        )
    }

    fun toDomain(e: CustomRulingEntity): com.example.core.shariah.ShariahRuling {
        return com.example.core.shariah.ShariahRuling(
            id = e.id,
            title = e.title,
            category = e.category,
            authority = e.authority,
            referenceNumber = e.referenceNumber,
            summary = e.summary,
            detailedRuling = e.detailedRuling,
            calculationFormula = e.calculationFormula,
            dalilSource = e.dalilSource,
            dalilArabic = e.dalilArabic,
            dalilTranslation = e.dalilTranslation,
            isCustom = e.isCustom,
            isEnabled = e.isEnabled,
            updatedAtMillis = e.updatedAtMillis
        )
    }

    fun toEntity(r: RecurringTransaction): RecurringTransactionEntity {
        val persistedNote = RecurringTransaction.encodeHijriScheduleTag(
            note = r.note,
            useHijri = r.useHijriMonthlySchedule,
            hijriDay = r.hijriDayOfMonth
        )
        return RecurringTransactionEntity(
            id = r.id,
            title = r.title,
            type = r.type.name,
            amount = r.amount,
            categoryAccountId = r.categoryAccountId,
            assetAccountId = r.assetAccountId,
            frequency = r.frequency.name,
            dayOfMonthOrWeek = r.dayOfMonthOrWeek,
            customInfaqRate = r.customInfaqRate,
            enableRoundUp = r.enableRoundUp,
            roundUpStep = r.roundUpStep,
            isActive = r.isActive,
            autoExecute = r.autoExecute,
            lastExecutedDateMillis = r.lastExecutedDate?.time,
            lastExecutedPeriodKey = r.lastExecutedPeriodKey,
            lastExecutionTimestamp = r.lastExecutionTimestamp,
            nextDueDateMillis = r.nextDueDate.time,
            note = persistedNote,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun toDomain(e: RecurringTransactionEntity): RecurringTransaction {
        val parsedHijriDay = RecurringTransaction.parseHijriScheduleTag(e.note)
        return RecurringTransaction(
            id = e.id,
            title = e.title,
            type = try { RecurringType.valueOf(e.type) } catch (_: Exception) { RecurringType.EXPENSE },
            amount = e.amount,
            categoryAccountId = e.categoryAccountId,
            assetAccountId = e.assetAccountId,
            frequency = try { RecurringFrequency.valueOf(e.frequency) } catch (_: Exception) { RecurringFrequency.MONTHLY },
            dayOfMonthOrWeek = e.dayOfMonthOrWeek,
            customInfaqRate = e.customInfaqRate,
            enableRoundUp = e.enableRoundUp,
            roundUpStep = e.roundUpStep,
            isActive = e.isActive,
            autoExecute = e.autoExecute,
            lastExecutedDate = e.lastExecutedDateMillis?.let { Date(it) },
            lastExecutedPeriodKey = e.lastExecutedPeriodKey,
            lastExecutionTimestamp = e.lastExecutionTimestamp,
            nextDueDate = Date(e.nextDueDateMillis),
            note = RecurringTransaction.stripHijriScheduleTag(e.note),
            useHijriMonthlySchedule = parsedHijriDay != null,
            hijriDayOfMonth = parsedHijriDay ?: 1
        )
    }

    fun toEntity(r: InfaqRule): InfaqRuleEntity {
        return InfaqRuleEntity(
            id = r.id,
            title = r.title,
            targetCategory = r.targetCategory.name,
            calculationType = r.calculationType.name,
            rate = r.rate,
            fixedAmount = r.fixedAmount,
            roundUpStep = r.roundUpStep,
            enableFridayMultiplier = r.enableFridayMultiplier,
            enableRamadanMultiplier = r.enableRamadanMultiplier,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun toDomain(e: InfaqRuleEntity): InfaqRule {
        return InfaqRule(
            id = e.id,
            title = e.title,
            targetCategory = try { AccountCategory.valueOf(e.targetCategory) } catch (_: Exception) { AccountCategory.EXPENSE },
            calculationType = try { InfaqCalculationType.valueOf(e.calculationType) } catch (_: Exception) { InfaqCalculationType.PERCENTAGE },
            rate = e.rate,
            fixedAmount = e.fixedAmount,
            roundUpStep = e.roundUpStep,
            enableFridayMultiplier = e.enableFridayMultiplier,
            enableRamadanMultiplier = e.enableRamadanMultiplier
        )
    }

    fun toEntity(d: InfaqDistributionRecord): InfaqDistributionEntity {
        return InfaqDistributionEntity(
            id = d.id,
            amount = d.amount,
            recipientName = d.recipientName,
            asnafCategory = d.asnafCategory.name,
            distributionDateMillis = d.distributionDate.time,
            hijriDateString = d.hijriDateString,
            sourceAccountId = d.sourceAccountId,
            programName = d.programName,
            receiptNumber = d.receiptNumber,
            notes = d.notes,
            isVerified = d.isVerified,
            linkedJournalEntryId = d.linkedJournalEntryId,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun toDomain(e: InfaqDistributionEntity): InfaqDistributionRecord {
        return InfaqDistributionRecord(
            id = e.id,
            amount = e.amount,
            recipientName = e.recipientName,
            asnafCategory = try { AsnafCategory.valueOf(e.asnafCategory) } catch (_: Exception) { AsnafCategory.UMUM },
            distributionDate = Date(e.distributionDateMillis),
            hijriDateString = e.hijriDateString,
            sourceAccountId = e.sourceAccountId,
            programName = e.programName,
            receiptNumber = e.receiptNumber,
            notes = e.notes,
            isVerified = e.isVerified,
            linkedJournalEntryId = e.linkedJournalEntryId
        )
    }

    fun toEntity(r: RezekiNonTunaiRecord): RezekiNonTunaiEntity {
        return RezekiNonTunaiEntity(
            id = r.id,
            title = r.title,
            giverName = r.giverName,
            category = r.category.name,
            estimatedValue = r.estimatedValue,
            suggestedInfaqRate = r.suggestedInfaqRate,
            suggestedInfaqAmount = r.suggestedInfaqAmount,
            isPaidInfaq = r.isPaidInfaq,
            paidJournalEntryId = r.paidJournalEntryId,
            dateMillis = r.dateMillis,
            hijriDateString = r.hijriDateString,
            notes = r.notes,
            createdAtMillis = r.createdAtMillis,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun toDomain(e: RezekiNonTunaiEntity): RezekiNonTunaiRecord {
        return RezekiNonTunaiRecord(
            id = e.id,
            title = e.title,
            giverName = e.giverName,
            category = try { RezekiCategory.valueOf(e.category) } catch (_: Exception) { RezekiCategory.FOOD_BEVERAGE },
            estimatedValue = e.estimatedValue,
            suggestedInfaqRate = e.suggestedInfaqRate,
            suggestedInfaqAmount = e.suggestedInfaqAmount,
            isPaidInfaq = e.isPaidInfaq,
            paidJournalEntryId = e.paidJournalEntryId,
            dateMillis = e.dateMillis,
            hijriDateString = e.hijriDateString,
            notes = e.notes,
            createdAtMillis = e.createdAtMillis
        )
    }
}

