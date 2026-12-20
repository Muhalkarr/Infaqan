package com.example

import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.state.AmanahLedgerUiState
import com.example.core.wallet.WalletAccount
import com.example.core.wallet.WalletCurrencyConfig
import com.example.core.wallet.WalletCurrencyRegistry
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
class SplitTransactionAndCurrencyTest {

    @Test
    fun `wallet currency config converts rates, clamps invalid inputs, and round-trips json`() {
        val base = WalletCurrencyConfig()
            .withWalletRate("w_usd", "USD", 16_200.0)
            .withWalletRate("w_sar", "sar", 4_350.0)
            .withWalletRate("w_jpy", "JPY", 0.25) // Clamped to >= 1.0

        assertTrue(base.isForeignCurrency("w_usd"))
        assertFalse(base.isForeignCurrency("w_idr_default"))
        assertEquals(1_620_000.0, base.toIdrEquivalent("w_usd", 100.0), 0.01)
        assertEquals(435_000.0, base.toIdrEquivalent("w_sar", 100.0), 0.01)
        assertEquals(1.0, base.getForWallet("w_jpy").rateToIdr, 0.01)
        assertTrue(base.formatNativeAmount("w_usd", 25.0).startsWith("US$"))
        assertTrue(base.formatNativeAmount("w_idr_default", 50_000.0).startsWith("Rp"))

        val json = base.toJson()
        val restored = WalletCurrencyConfig.fromJson(json)
        assertEquals("USD", restored.getForWallet("w_usd").currencyCode)
        assertEquals(16_200.0, restored.getForWallet("w_usd").rateToIdr, 0.01)
        assertEquals("SAR", restored.getForWallet("w_sar").currencyCode)

        val revertedToIdr = restored.withWalletRate("w_usd", "IDR", 1.0)
        assertFalse(revertedToIdr.isForeignCurrency("w_usd"))

        val malformed = WalletCurrencyConfig.fromJson("{not-valid-json")
        assertTrue(malformed.ratesByWalletId.isEmpty())
        assertEquals("€", WalletCurrencyRegistry.symbolFor("EUR"))
    }

    @Test
    fun `split multi-category expense journal stays balanced and converts foreign wallet liquidity to IDR`() {
        val accounts = listOf(
            Account("acc_bank_usd", "110", "Bank Valas USD", AccountCategory.ASSET),
            Account("acc_cash", "101", "Dompet Tunai", AccountCategory.ASSET),
            Account("acc_living", "501", "Kebutuhan Harian", AccountCategory.EXPENSE),
            Account("acc_transport", "502", "Transportasi", AccountCategory.EXPENSE),
            Account("acc_education", "503", "Pendidikan", AccountCategory.EXPENSE),
            Account("acc_salary", "401", "Gaji", AccountCategory.INCOME_KASAB)
        )

        val wallets = listOf(
            WalletAccount(id = "w_usd", name = "Tabungan USD", type = WalletType.BANK_SYARIAH, linkedAccountId = "acc_bank_usd"),
            // Duplicate linkedAccountId verifies deduplication in totalWalletBalanceInIdr
            WalletAccount(id = "w_usd_alias", name = "Kartu USD", type = WalletType.BANK_SYARIAH, linkedAccountId = "acc_bank_usd"),
            WalletAccount(id = "w_cash", name = "Dompet Rupiah", type = WalletType.CASH, linkedAccountId = "acc_cash")
        )

        // Deposit 200 USD and Rp 500.000 cash, plus a balanced 3-way split expense from IDR cash
        val inflowUsd = JournalEntry(
            id = "j_in_usd",
            gregorianDate = Date(),
            hijriYear = 1447,
            hijriMonth = 11,
            hijriDay = 5,
            description = "Pemasukan Jasa USD",
            transactionType = "INFLOW",
            lines = listOf(
                JournalLine(accountId = "acc_bank_usd", debit = 200.0),
                JournalLine(accountId = "acc_salary", credit = 200.0)
            )
        )
        val inflowCash = JournalEntry(
            id = "j_in_cash",
            gregorianDate = Date(),
            hijriYear = 1447,
            hijriMonth = 11,
            hijriDay = 5,
            description = "Saldo Awal Tunai",
            transactionType = "INFLOW",
            lines = listOf(
                JournalLine(accountId = "acc_cash", debit = 500_000.0),
                JournalLine(accountId = "acc_salary", credit = 500_000.0)
            )
        )
        val splitExpense = JournalEntry(
            id = "j_split_1",
            gregorianDate = Date(),
            hijriYear = 1447,
            hijriMonth = 11,
            hijriDay = 6,
            description = "Belanja Harian [Split 3 pos]",
            transactionType = "EXPENSE",
            lines = listOf(
                JournalLine(accountId = "acc_living", debit = 120_000.0),
                JournalLine(accountId = "acc_transport", debit = 50_000.0),
                JournalLine(accountId = "acc_education", debit = 30_000.0),
                JournalLine(accountId = "acc_cash", credit = 200_000.0)
            )
        )

        assertTrue(splitExpense.isBalanced)
        assertEquals(200_000.0, splitExpense.totalDebit, 0.01)

        val state = AmanahLedgerUiState(
            accounts = accounts,
            wallets = wallets,
            journalEntries = listOf(inflowUsd, inflowCash, splitExpense),
            walletCurrencyConfig = WalletCurrencyConfig().withWalletRate("w_usd", "USD", 16_000.0)
        )

        // w_usd has 200 USD * 16,000 = 3,200,000 IDR; acc_cash has 500,000 - 200,000 = 300,000 IDR
        assertEquals(200.0, state.getWalletBalance("w_usd"), 0.01)
        assertEquals(3_200_000.0, state.getWalletBalanceInIdr("w_usd"), 0.01)
        assertEquals(300_000.0, state.getWalletBalanceInIdr("w_cash"), 0.01)
        // Total liquidity deduplicated across shared linkedAccountId = 3,200,000 + 300,000 = 3,500,000 IDR
        assertEquals(3_500_000.0, state.totalWalletBalanceInIdr, 0.01)
    }
}
