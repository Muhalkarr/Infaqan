package com.example

import com.example.core.accounting.BankCsvImportEngine
import com.example.core.receipt.ReceiptOcrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptOcrAndCsvImportTest {

    @Test
    fun `receipt ocr extracts merchant, grand total over change, ref number, date and category`() {
        val rawReceipt = """
            Jl. Sudirman No. 45 Jakarta
            INDOMARET SUDIRMAN
            Tanggal: 14/05/2026
            No. Ref: INV-88421A
            Beras Premium 5kg      Rp 75.000
            Diskon Member          Rp 5.000
            Grand Total            Rp 128.500
            Tunai                  Rp 150.000
            Kembali                Rp 21.500
        """.trimIndent()

        val parsed = ReceiptOcrParser.parseReceiptText(rawReceipt)
        assertEquals("INDOMARET SUDIRMAN", parsed.merchantName)
        assertEquals(128_500.0, parsed.detectedAmount ?: 0.0, 0.01)
        assertEquals("INV-88421A", parsed.referenceNumber)
        assertNotNull(parsed.detectedDateMillis)
        assertEquals("acc_living", parsed.suggestedCategoryAccountId)
        assertTrue(parsed.confidenceNotes.contains("INDOMARET SUDIRMAN"))
    }

    @Test
    fun `receipt ocr maps transport utilities and infaq keywords accurately`() {
        val spbu = ReceiptOcrParser.parseReceiptText("PERTAMINA SPBU 34-12902\nPertamax 10L\nTotal Bayar Rp 135.000")
        assertEquals("acc_transport", spbu.suggestedCategoryAccountId)
        assertEquals(135_000.0, spbu.detectedAmount ?: 0.0, 0.01)

        val pln = ReceiptOcrParser.parseReceiptText("TOKEN LISTRIK PLN PRABAYAR\nTotal Tagihan Rp 202.500")
        assertEquals("acc_utilities", pln.suggestedCategoryAccountId)
        assertEquals(202_500.0, pln.detectedAmount ?: 0.0, 0.01)

        val baznas = ReceiptOcrParser.parseReceiptText("BAZNAS RI\nSetoran Infaq Kemanusiaan\nNominal Rp 500.000")
        assertEquals("acc_disbursed", baznas.suggestedCategoryAccountId)

        val empty = ReceiptOcrParser.parseReceiptText("   \n  ")
        assertNull(empty.detectedAmount)
        assertEquals("", empty.merchantName)
    }

    @Test
    fun `csv import detects semicolon Indonesian bank statements and builds balanced double entry journals`() {
        val csv = """
            Tanggal;Keterangan;Debit;Kredit
            12/05/2026;Gaji Bulanan PT Amanah;0;10.000.000
            13/05/2026;Token Listrik PLN Prabayar;250.000;0
            14/05/2026;SPBU Pertamina Pertamax;150.000;0
            baris-rusak-tanpa-tanggal;abc;0;0
        """.trimIndent()

        val result = BankCsvImportEngine.parseCsvContent(csv)
        assertEquals(';', result.delimiter)
        assertEquals(3, result.parsedRows.size)
        assertEquals(1, result.skippedRowCount)

        val salaryRow = result.parsedRows[0]
        assertTrue(salaryRow.isIncome)
        assertEquals(10_000_000.0, salaryRow.amount, 0.01)
        assertEquals("acc_salary", salaryRow.categoryAccountId)

        val plnRow = result.parsedRows[1]
        assertFalse(plnRow.isIncome)
        assertEquals(250_000.0, plnRow.amount, 0.01)
        assertEquals("acc_utilities", plnRow.categoryAccountId)

        val spbuRow = result.parsedRows[2]
        assertFalse(spbuRow.isIncome)
        assertEquals("acc_transport", spbuRow.categoryAccountId)

        val journals = BankCsvImportEngine.buildJournalEntries(
            rows = result.parsedRows,
            walletAccountId = "acc_bank_bsi",
            defaultIncomeInfaqRate = 0.05
        )
        assertEquals(3, journals.size)
        assertTrue(journals.all { it.isBalanced })

        // Inflow 10jt includes 5% infaq reserve (500.000) to acc_vault
        val inflowJournal = journals.first()
        assertEquals("INFLOW", inflowJournal.transactionType)
        val vaultCredit = inflowJournal.lines.firstOrNull { it.accountId == "acc_vault" }?.credit ?: 0.0
        assertEquals(500_000.0, vaultCredit, 0.01)
    }

    @Test
    fun `csv import handles comma delimited amount and type column correctly`() {
        val csv = """
            Date,Description,Amount,Type
            2026-05-01,"Transfer Masuk Bonus Kinerja",+2500000,CR
            2026-05-02,"Belanja Apotek Kimia Farma",-175000,DB
        """.trimIndent()

        val result = BankCsvImportEngine.parseCsvContent(csv)
        assertEquals(',', result.delimiter)
        assertEquals(2, result.parsedRows.size)
        assertTrue(result.parsedRows[0].isIncome)
        assertEquals("acc_gift", result.parsedRows[0].categoryAccountId)
        assertFalse(result.parsedRows[1].isIncome)
        assertEquals("acc_health", result.parsedRows[1].categoryAccountId)
        assertEquals(175_000.0, result.parsedRows[1].amount, 0.01)
    }
}
