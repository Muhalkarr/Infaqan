package com.example

import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.backup.BackupDiffAnalyzer
import com.example.core.backup.BackupManifest
import com.example.core.backup.BackupPreferencesSnapshot
import com.example.core.backup.LocalLedgerSnapshotForDiff
import com.example.core.backup.RestoreResult
import com.example.core.ibadah.IbadahObligationsEngine
import com.example.core.ibadah.KafaratType
import com.example.core.ibadah.QurbanAnimalOption
import com.example.core.ibadah.WakafBeneficiarySector
import com.example.core.infaq.SedekahSubuhState
import com.example.core.sync.CloudRestorePayload
import com.example.core.wallet.WalletAccount
import com.example.core.wallet.WalletCurrencyConfig
import com.example.core.wallet.WalletType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupDiffAndIbadahEngineTest {

    private fun sampleEntry(
        id: String,
        type: String,
        amount: Double,
        desc: String = "Transaksi $id"
    ): JournalEntry {
        return JournalEntry(
            id = id,
            gregorianDate = Date(1_778_000_000_000L),
            hijriYear = 1447,
            hijriMonth = 11,
            hijriDay = 10,
            description = desc,
            transactionType = type,
            lines = listOf(
                JournalLine(accountId = "acc_cash", debit = amount),
                JournalLine(accountId = "acc_salary", credit = amount)
            )
        )
    }

    @Test
    fun `backup diff analyzer reports added, updated, removed and currency diffs accurately`() {
        val e1 = sampleEntry("j1", "INCOME", 1_000_000.0, "Gaji")
        val e2 = sampleEntry("j2", "EXPENSE", 250_000.0, "Belanja")
        val e1Modified = sampleEntry("j1", "INCOME", 1_500_000.0, "Gaji + Bonus")
        val e3New = sampleEntry("j3", "EXPENSE", 100_000.0, "Transport")

        val w1 = WalletAccount(id = "w1", name = "Tunai", type = WalletType.CASH, linkedAccountId = "acc_cash")
        val w2 = WalletAccount(id = "w2", name = "BSI", type = WalletType.BANK_SYARIAH, linkedAccountId = "acc_bank_bsi")

        val current = LocalLedgerSnapshotForDiff(
            entries = listOf(e1, e2),
            wallets = listOf(w1),
            goals = emptyList(),
            qardhRecords = emptyList(),
            budgets = emptyList(),
            distributions = emptyList(),
            walletCurrencyConfig = WalletCurrencyConfig()
        )

        val incomingCurrency = WalletCurrencyConfig().withWalletRate("w2", "SAR", 4_320.0).toJson()
        val prefs = BackupPreferencesSnapshot(walletCurrencyRatesJson = incomingCurrency)

        val restoreSuccess = RestoreResult.Success(
            manifest = BackupManifest(
                exportedAt = "2026-05-15T10:00:00Z",
                journalEntriesCount = 2,
                walletsCount = 2,
                goalsCount = 0,
                checksum = "sha256_ok",
                isPasswordProtected = false
            ),
            restoredEntries = listOf(e1Modified, e3New),
            restoredWallets = listOf(w1, w2),
            restoredGoals = emptyList(),
            restoredBudgets = emptyList(),
            restoredRules = emptyList(),
            restoredRecurring = emptyList(),
            restoredSedekahState = SedekahSubuhState(),
            restoredPreferences = prefs
        )

        val localDiff = BackupDiffAnalyzer.analyzeLocalRestore(current, restoreSuccess)
        assertTrue(localDiff.replaceMode)
        assertEquals(1, localDiff.addedEntriesCount)
        assertEquals(1, localDiff.updatedEntriesCount)
        assertEquals(1, localDiff.removedEntriesCount)
        assertEquals(1, localDiff.addedWalletsCount)
        assertEquals(1, localDiff.currencyConfigsChangedCount)
        assertEquals(500_000.0, localDiff.netIncomeDelta, 0.01)
        assertEquals(-150_000.0, localDiff.netExpenseDelta, 0.01)

        val cloudPayload = CloudRestorePayload(
            entries = listOf(e1Modified, e3New),
            wallets = listOf(w1, w2),
            goals = emptyList(),
            qardh = emptyList(),
            budgets = emptyList(),
            sedekahState = SedekahSubuhState(),
            rules = emptyList(),
            recurring = emptyList(),
            distributions = emptyList(),
            rezekiNonTunai = emptyList(),
            walletMutations = emptyList(),
            ibadahDeposits = emptyList(),
            preferences = prefs
        )

        val mergeDiff = BackupDiffAnalyzer.analyzeCloudRestore(current, cloudPayload, replaceMode = false)
        assertFalse(mergeDiff.replaceMode)
        assertEquals(0, mergeDiff.removedEntriesCount)
        assertEquals(1, mergeDiff.addedEntriesCount)
        assertEquals(1, mergeDiff.updatedEntriesCount)
        assertEquals(3, mergeDiff.incomingEntriesCount)
    }

    @Test
    fun `ibadah obligations engine calculates fidyah, kafarat, wakaf, and qurban share accurately`() {
        val fidyah = IbadahObligationsEngine.calculateFidyah(
            missedDays = 30,
            mealCostPerDayIdr = 40_000.0,
            riceKgPerDay = 0.75
        )
        assertEquals(1_200_000.0, fidyah.totalIdr, 0.01)
        assertEquals(22.5, fidyah.totalRiceKg, 0.01)

        val kafaratSumpah = IbadahObligationsEngine.calculateKafarat(
            type = KafaratType.SUMPAH_YAMIN,
            costPerRecipientIdr = 35_000.0
        )
        assertEquals(10, kafaratSumpah.recipientCount)
        assertEquals(350_000.0, kafaratSumpah.totalCostIdr, 0.01)

        val kafaratJimak = IbadahObligationsEngine.calculateKafarat(
            type = KafaratType.JIMAK_RAMADAN,
            costPerRecipientIdr = 35_000.0
        )
        assertEquals(60, kafaratJimak.recipientCount)
        assertEquals(2_100_000.0, kafaratJimak.totalCostIdr, 0.01)

        val wakaf = IbadahObligationsEngine.calculateWakafProduktif(
            sector = WakafBeneficiarySector.AIR_BERSIH,
            principalIdr = 24_000_000.0,
            annualYieldPercent = 6.0,
            durationYears = 5
        )
        assertEquals(1_440_000.0, wakaf.annualBenefitIdr, 0.01)
        assertEquals(120_000.0, wakaf.monthlyBenefitIdr, 0.01)
        assertEquals(7_200_000.0, wakaf.cumulativeBenefitIdr, 0.01)

        val qurbanSapi = IbadahObligationsEngine.calculateQurbanShare(
            option = QurbanAnimalOption.SAPI_PATUNGAN,
            animalPriceIdr = 24_500_000.0,
            mySharesCount = 2,
            monthsUntilIdulAdha = 7
        )
        assertEquals(3_500_000.0, qurbanSapi.pricePerShareIdr, 0.01)
        assertEquals(7_000_000.0, qurbanSapi.totalPayableIdr, 0.01)
        assertEquals(1_000_000.0, qurbanSapi.monthlySavingNeededIdr, 0.01)

        // Kambing maxShares is 1 even if caller passes 5
        val qurbanKambing = IbadahObligationsEngine.calculateQurbanShare(
            option = QurbanAnimalOption.KAMBING_DOMBA,
            animalPriceIdr = 3_250_000.0,
            mySharesCount = 5,
            monthsUntilIdulAdha = 5
        )
        assertEquals(1, qurbanKambing.mySharesCount)
        assertEquals(650_000.0, qurbanKambing.monthlySavingNeededIdr, 0.01)
    }
}
