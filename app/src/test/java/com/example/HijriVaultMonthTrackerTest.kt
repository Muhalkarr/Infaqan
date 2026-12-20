package com.example

import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.infaq.AsnafCategory
import com.example.core.infaq.HijriVaultMonthTracker
import com.example.core.infaq.InfaqDistributionRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class HijriVaultMonthTrackerTest {

    private fun vaultInflow(id: String, year: Int, month: Int, amount: Double): JournalEntry {
        return JournalEntry(
            id = id,
            gregorianDate = Date(),
            hijriYear = year,
            hijriMonth = month,
            hijriDay = 10,
            description = "Pemasukan $id",
            transactionType = "INFLOW",
            lines = listOf(
                JournalLine(accountId = "acc_cash", debit = amount, credit = 0.0),
                JournalLine(accountId = "acc_vault", debit = 0.0, credit = amount)
            )
        )
    }

    private fun vaultPayout(
        id: String,
        year: Int,
        month: Int,
        amount: Double,
        description: String = "Penyaluran Infaq"
    ): JournalEntry {
        return JournalEntry(
            id = id,
            gregorianDate = Date(),
            hijriYear = year,
            hijriMonth = month,
            hijriDay = 15,
            description = description,
            transactionType = "INFAQ_PAYOUT",
            lines = listOf(
                JournalLine(accountId = "acc_vault", debit = amount, credit = 0.0),
                JournalLine(accountId = "acc_cash", debit = 0.0, credit = amount)
            )
        )
    }

    @Test
    fun computeBuckets_isolatesRabiulAkhirPaidInMidRajabWithoutTouchingRajab() {
        val entries = listOf(
            // Rabiul Akhir (4/1448): Rp 250.000 masuk
            vaultInflow("in_ra_1", 1448, 4, 150_000.0),
            vaultInflow("in_ra_2", 1448, 4, 100_000.0),
            // Rajab (7/1448): Rp 400.000 masuk
            vaultInflow("in_rj_1", 1448, 7, 400_000.0),
            // Dibayar pada pertengahan Rajab (7/1448) namun diatribusikan ke Rabiul Akhir (4/1448)
            vaultPayout("out_ra_in_rj", 1448, 7, 250_000.0, "Penyaluran Infaq: Yatim [Periode Vault: 4/1448]")
        )
        val dists = listOf(
            InfaqDistributionRecord(
                id = "dist_1",
                amount = 250_000.0,
                recipientName = "Panti Asuhan",
                asnafCategory = AsnafCategory.YATIM_DHUAFA,
                distributionDate = Date(),
                hijriDateString = "15 Rajab 1448 H",
                notes = "Untuk bulan Rabiul Akhir [Periode Vault: 4/1448]",
                linkedJournalEntryId = "out_ra_in_rj"
            )
        )

        val buckets = HijriVaultMonthTracker.computeBuckets(entries, dists)
        val rabiulAkhir = buckets.first { it.hijriYear == 1448 && it.hijriMonth == 4 }
        val rajab = buckets.first { it.hijriYear == 1448 && it.hijriMonth == 7 }

        assertEquals(250_000.0, rabiulAkhir.allocatedAmount, 0.01)
        assertEquals(250_000.0, rabiulAkhir.disbursedAmount, 0.01)
        assertEquals(0.0, rabiulAkhir.remainingAmount, 0.01)
        assertTrue(rabiulAkhir.isSettled)
        assertEquals(1, rabiulAkhir.attributedPayoutCount)

        // Rajab tidak boleh terpotong sedikit pun!
        assertEquals(400_000.0, rajab.allocatedAmount, 0.01)
        assertEquals(0.0, rajab.disbursedAmount, 0.01)
        assertEquals(400_000.0, rajab.remainingAmount, 0.01)
        assertFalse(rajab.isSettled)
    }

    @Test
    fun computeBuckets_editModeExcludesCurrentDistributionAndHandlesPartialPayment() {
        val entries = listOf(
            vaultInflow("in_ra", 1448, 4, 300_000.0),
            vaultPayout("out_ra_partial", 1448, 7, 100_000.0, "Penyaluran Infaq: Dhuafa [Periode Vault: 4/1448]")
        )
        val dists = listOf(
            InfaqDistributionRecord(
                id = "dist_partial",
                amount = 100_000.0,
                recipientName = "Dhuafa",
                asnafCategory = AsnafCategory.FAKIR_MISKIN,
                distributionDate = Date(),
                hijriDateString = "15 Rajab 1448 H",
                notes = "[Periode Vault: 4/1448]",
                linkedJournalEntryId = "out_ra_partial"
            )
        )

        val normal = HijriVaultMonthTracker.computeBuckets(entries, dists).first()
        assertEquals(200_000.0, normal.remainingAmount, 0.01)

        val whileEditing = HijriVaultMonthTracker.computeBuckets(
            journalEntries = entries,
            distributions = dists,
            excludeDistributionId = "dist_partial"
        ).first()
        assertEquals(300_000.0, whileEditing.remainingAmount, 0.01)
        assertEquals(0.0, whileEditing.disbursedAmount, 0.01)
    }

    @Test
    fun tagHelpers_parseReplaceAndStripCleanly() {
        val tagged = HijriVaultMonthTracker.appendOrReplacePeriodTag("Titipan masjid", 1448 to 4)
        assertEquals("Titipan masjid [Periode Vault: 4/1448]", tagged)
        assertEquals(1448 to 4, HijriVaultMonthTracker.parsePeriodTag(tagged))

        val replaced = HijriVaultMonthTracker.appendOrReplacePeriodTag(tagged, 1448 to 5)
        assertEquals("Titipan masjid [Periode Vault: 5/1448]", replaced)

        val stripped = HijriVaultMonthTracker.stripPeriodTag(replaced)
        assertEquals("Titipan masjid", stripped)
        assertNull(HijriVaultMonthTracker.parsePeriodTag(stripped))
        assertNull(HijriVaultMonthTracker.parsePeriodTag("[Periode Vault: 13/1448]"))
    }
}
