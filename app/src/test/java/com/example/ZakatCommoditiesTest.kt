package com.example

import com.example.core.shariah.HaulCalculationMethod
import com.example.core.shariah.ShariahRulesConfig
import com.example.core.zakat.AgricultureCropType
import com.example.core.zakat.IrrigationType
import com.example.core.zakat.MustaghallatMethod
import com.example.core.zakat.ZakatAgricultureCalculation
import com.example.core.zakat.ZakatCommoditiesState
import com.example.core.zakat.ZakatFitrahFamilyCalculation
import com.example.core.zakat.ZakatLivestockCalculation
import com.example.core.zakat.ZakatMaalAccountEngine
import com.example.core.zakat.ZakatMaalCalculation
import com.example.core.zakat.ZakatMiningCalculation
import com.example.core.zakat.ZakatMustaghallatCalculation
import com.example.core.zakat.ZakatPerniagaanCalculation
import com.example.core.zakat.ZakatProfesiCalculation
import com.example.core.zakat.ZakatReserveAutoConfig
import com.example.core.zakat.ZakatRikazCalculation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZakatCommoditiesTest {

    @Test
    fun agriculture_handlesNisabAndIrrigationRates() {
        val belowNisab = ZakatAgricultureCalculation(
            cropType = AgricultureCropType.GABAH_BERAS,
            harvestWeightKg = 650.0,
            pricePerKg = 7_000.0,
            irrigationType = IrrigationType.RAIN_FED
        )
        assertFalse(belowNisab.isObligatory)
        assertEquals(0.0, belowNisab.zakatWeightKg, 0.01)
        assertEquals(0.0, belowNisab.zakatRupiah, 0.01)
        assertEquals(3.0, belowNisab.shortageKg, 0.01)

        val gabahIrrigated = ZakatAgricultureCalculation(
            cropType = AgricultureCropType.GABAH_BERAS,
            harvestWeightKg = 1000.0,
            pricePerKg = 7_000.0,
            irrigationType = IrrigationType.IRRIGATED
        )
        assertTrue(gabahIrrigated.isObligatory)
        assertEquals(50.0, gabahIrrigated.zakatWeightKg, 0.01)
        assertEquals(350_000.0, gabahIrrigated.zakatRupiah, 0.01)

        val berasRainFed = ZakatAgricultureCalculation(
            cropType = AgricultureCropType.BERAS_BERSIH,
            harvestWeightKg = 524.0,
            pricePerKg = 15_000.0,
            irrigationType = IrrigationType.RAIN_FED
        )
        assertTrue(berasRainFed.isObligatory)
        assertEquals(52.4, berasRainFed.zakatWeightKg, 0.01)
        assertEquals(786_000.0, berasRainFed.zakatRupiah, 0.01)

        val mixed = ZakatAgricultureCalculation(
            cropType = AgricultureCropType.GANDUM_JAGUNG,
            harvestWeightKg = 800.0,
            pricePerKg = 10_000.0,
            irrigationType = IrrigationType.MIXED
        )
        assertEquals(60.0, mixed.zakatWeightKg, 0.01)
        assertEquals(600_000.0, mixed.zakatRupiah, 0.01)
    }

    @Test
    fun livestock_evaluatesGoatsCattleAndCamelsAccurately() {
        val g39 = ZakatLivestockCalculation(goatCount = 39).evaluateGoats()
        assertFalse(g39.isObligatory)
        assertEquals(1, g39.shortageHeads)

        val g40 = ZakatLivestockCalculation(goatCount = 40).evaluateGoats()
        assertTrue(g40.isObligatory)
        assertTrue(g40.summaryText.contains("1 ekor"))

        val g121 = ZakatLivestockCalculation(goatCount = 121).evaluateGoats()
        assertTrue(g121.summaryText.contains("2 ekor"))

        val g305 = ZakatLivestockCalculation(goatCount = 305).evaluateGoats()
        assertTrue(g305.summaryText.contains("3 ekor"))

        val c29 = ZakatLivestockCalculation(cattleCount = 29).evaluateCattle()
        assertFalse(c29.isObligatory)
        assertEquals(1, c29.shortageHeads)

        val c30 = ZakatLivestockCalculation(cattleCount = 30).evaluateCattle()
        assertEquals("1 tabi' (1 thn)", c30.summaryText)

        val c40 = ZakatLivestockCalculation(cattleCount = 40).evaluateCattle()
        assertEquals("1 musinnah (2 thn)", c40.summaryText)

        val c70 = ZakatLivestockCalculation(cattleCount = 70).evaluateCattle()
        assertEquals("1 tabi' (1 thn) + 1 musinnah (2 thn)", c70.summaryText)

        val c120 = ZakatLivestockCalculation(cattleCount = 120).evaluateCattle()
        assertEquals("3 musinnah (2 thn)", c120.summaryText)

        val cam4 = ZakatLivestockCalculation(camelCount = 4).evaluateCamels()
        assertFalse(cam4.isObligatory)

        val cam5 = ZakatLivestockCalculation(camelCount = 5).evaluateCamels()
        assertEquals("1 ekor kambing", cam5.summaryText)

        val cam25 = ZakatLivestockCalculation(camelCount = 25).evaluateCamels()
        assertEquals("1 bintu makhad (1 thn)", cam25.summaryText)

        val cam46 = ZakatLivestockCalculation(camelCount = 46).evaluateCamels()
        assertEquals("1 hiqqah (3 thn)", cam46.summaryText)

        val cam130 = ZakatLivestockCalculation(camelCount = 130).evaluateCamels()
        assertEquals("2 bintu labun (2 thn) + 1 hiqqah (3 thn)", cam130.summaryText)

        val noHaul = ZakatLivestockCalculation(goatCount = 50, isHaulFulfilled = false)
        assertFalse(noHaul.isAnyObligatory)
        assertEquals(0.0, noHaul.totalEstimatedZakatRupiah, 0.01)
    }

    @Test
    fun mining_respectsNetVsGrossAndNisabToggle() {
        val goldPrice = 1_500_000.0 // Nisab 85g = 127_500_000
        val belowNisab = ZakatMiningCalculation(
            extractedValueRupiah = 120_000_000.0,
            extractionCostDeduction = 20_000_000.0,
            isNetOfExtractionCost = true,
            requireNisab85g = true
        )
        assertFalse(belowNisab.isObligatory(goldPrice))
        assertEquals(0.0, belowNisab.zakatAmount(goldPrice), 0.01)

        val withoutNisab = belowNisab.copy(requireNisab85g = false)
        assertTrue(withoutNisab.isObligatory(goldPrice))
        assertEquals(2_500_000.0, withoutNisab.zakatAmount(goldPrice), 0.01) // 2.5% of 100M

        val gross = ZakatMiningCalculation(
            extractedValueRupiah = 200_000_000.0,
            extractionCostDeduction = 50_000_000.0,
            isNetOfExtractionCost = false,
            requireNisab85g = true
        )
        assertTrue(gross.isObligatory(goldPrice))
        assertEquals(5_000_000.0, gross.zakatAmount(goldPrice), 0.01) // 2.5% of 200M
    }

    @Test
    fun mustaghallat_supportsAllThreeMethods() {
        val goldPrice = 1_500_000.0 // Nisab 85g = 127_500_000
        val m25 = ZakatMustaghallatCalculation(
            annualGrossRentalIncome = 200_000_000.0,
            annualMaintenanceAndExpenses = 40_000_000.0,
            method = MustaghallatMethod.PROFIT_2_5_PERCENT
        )
        assertTrue(m25.isObligatory(goldPrice))
        assertEquals(4_000_000.0, m25.zakatAmount(goldPrice), 0.01) // 2.5% of 160M

        val m5 = m25.copy(method = MustaghallatMethod.CROP_ANALOGY_5_PERCENT)
        assertEquals(8_000_000.0, m5.zakatAmount(goldPrice), 0.01) // 5% of 160M

        val m10 = m25.copy(method = MustaghallatMethod.CROP_ANALOGY_10_PERCENT)
        assertEquals(20_000_000.0, m10.zakatAmount(goldPrice), 0.01) // 10% of 200M gross
    }

    @Test
    fun moshiSerialization_roundTripsCleanly() {
        val original = ZakatCommoditiesState(
            physicalSilverWeightGrams = 250.5,
            agriculture = ZakatAgricultureCalculation(
                cropType = AgricultureCropType.KURMA_KISMIS,
                harvestWeightKg = 600.0,
                pricePerKg = 45_000.0,
                irrigationType = IrrigationType.MIXED
            ),
            livestock = ZakatLivestockCalculation(
                goatCount = 45,
                cattleCount = 30,
                camelCount = 5,
                isHaulFulfilled = true
            ),
            mining = ZakatMiningCalculation(
                mineralSourceName = "Tambang Kuarsa",
                extractedValueRupiah = 300_000_000.0,
                extractionCostDeduction = 50_000_000.0,
                isNetOfExtractionCost = true,
                requireNisab85g = true
            ),
            mustaghallat = ZakatMustaghallatCalculation(
                assetName = "Ruko Niaga",
                annualGrossRentalIncome = 240_000_000.0,
                annualMaintenanceAndExpenses = 40_000_000.0,
                method = MustaghallatMethod.CROP_ANALOGY_5_PERCENT
            )
        )

        val restored = ZakatCommoditiesState.fromJson(original.toJson())
        assertEquals(original, restored)
    }

    @Test
    fun engine_integratesPhysicalSilverAndToggledCommodities() {
        val goldPrice = 1_500_000.0
        val silverPrice = 20_000.0
        val commodities = ZakatCommoditiesState(
            physicalSilverWeightGrams = 1000.0, // 20_000_000
            agriculture = ZakatAgricultureCalculation(
                cropType = AgricultureCropType.GABAH_BERAS,
                harvestWeightKg = 1000.0,
                pricePerKg = 10_000.0,
                irrigationType = IrrigationType.IRRIGATED // 5% = 500_000
            ),
            livestock = ZakatLivestockCalculation(
                goatCount = 40,
                estimatedGoatPrice = 3_000_000.0,
                isHaulFulfilled = true // 3_000_000
            ),
            mining = ZakatMiningCalculation(
                extractedValueRupiah = 200_000_000.0,
                extractionCostDeduction = 0.0,
                isNetOfExtractionCost = true,
                requireNisab85g = true // 2.5% = 5_000_000
            ),
            mustaghallat = ZakatMustaghallatCalculation(
                annualGrossRentalIncome = 200_000_000.0,
                annualMaintenanceAndExpenses = 0.0,
                method = MustaghallatMethod.PROFIT_2_5_PERCENT // 2.5% = 5_000_000
            )
        )

        val configExcluded = ZakatReserveAutoConfig(
            silverPricePerGram = silverPrice,
            includePhysicalSilverInMaal = false,
            includeAgricultureInTarget = false,
            includeLivestockInTarget = false,
            includeMiningInTarget = false,
            includeMustaghallatInTarget = false
        )
        val summaryExcluded = ZakatMaalAccountEngine.evaluate(
            wallets = emptyList(),
            accountBalances = emptyMap(),
            ibadahGoals = emptyList(),
            qardhRecords = emptyList(),
            zakatMaal = ZakatMaalCalculation(),
            zakatProfesi = ZakatProfesiCalculation(),
            zakatPerniagaan = ZakatPerniagaanCalculation(),
            zakatFitrah = ZakatFitrahFamilyCalculation(),
            zakatRikaz = ZakatRikazCalculation(),
            goldPricePerGram = goldPrice,
            shariahConfig = ShariahRulesConfig(haulCalculationMethod = HaulCalculationMethod.HIJRIAH),
            haulStartDateMillis = null,
            config = configExcluded,
            commodities = commodities
        )
        assertEquals(0.0, summaryExcluded.physicalSilverValue, 0.01)
        assertEquals(0.0, summaryExcluded.commoditiesMandatoryZakat, 0.01)
        assertEquals(0.0, summaryExcluded.totalMandatoryZakatObligation, 0.01)

        val configIncluded = configExcluded.copy(
            includePhysicalSilverInMaal = true,
            includeAgricultureInTarget = true,
            includeLivestockInTarget = true,
            includeMiningInTarget = true,
            includeMustaghallatInTarget = true
        )
        val summaryIncluded = ZakatMaalAccountEngine.evaluate(
            wallets = emptyList(),
            accountBalances = emptyMap(),
            ibadahGoals = emptyList(),
            qardhRecords = emptyList(),
            zakatMaal = ZakatMaalCalculation(),
            zakatProfesi = ZakatProfesiCalculation(),
            zakatPerniagaan = ZakatPerniagaanCalculation(),
            zakatFitrah = ZakatFitrahFamilyCalculation(),
            zakatRikaz = ZakatRikazCalculation(),
            goldPricePerGram = goldPrice,
            shariahConfig = ShariahRulesConfig(haulCalculationMethod = HaulCalculationMethod.HIJRIAH),
            haulStartDateMillis = null,
            config = configIncluded,
            commodities = commodities
        )
        assertEquals(20_000_000.0, summaryIncluded.physicalSilverValue, 0.01)
        assertEquals(20_000_000.0, summaryIncluded.netZakatableWealth, 0.01)
        assertEquals(13_500_000.0, summaryIncluded.commoditiesMandatoryZakat, 0.01)
        assertEquals(13_500_000.0, summaryIncluded.totalMandatoryZakatObligation, 0.01)
    }

    @Test
    fun savedHistory_tracksPaidUnpaidAndIsBackwardsCompatible() {
        val e1 = com.example.core.zakat.CommodityHistoryEntry(
            id = "h1",
            category = com.example.core.zakat.CommodityCategory.AGRICULTURE,
            title = "Panen Padi Musim 1",
            detailSummary = "1000 kg irigasi",
            amountRupiah = 350_000.0,
            isPaid = false
        )
        val e2 = com.example.core.zakat.CommodityHistoryEntry(
            id = "h2",
            category = com.example.core.zakat.CommodityCategory.AGRICULTURE,
            title = "Panen Padi Musim 2",
            detailSummary = "1500 kg irigasi",
            amountRupiah = 525_000.0,
            isPaid = true
        )
        val e3 = com.example.core.zakat.CommodityHistoryEntry(
            id = "h3",
            category = com.example.core.zakat.CommodityCategory.MUSTAGHALLAT,
            title = "Ruko Utama",
            detailSummary = "2.5% bersih",
            amountRupiah = 4_000_000.0,
            isPaid = false
        )
        val state = ZakatCommoditiesState(savedEntries = listOf(e1, e2, e3))
        assertEquals(4_350_000.0, state.savedHistoryUnpaidTotal(), 0.01)
        assertEquals(525_000.0, state.savedHistoryPaidTotal(), 0.01)
        assertEquals(350_000.0, state.savedHistoryUnpaidTotal(com.example.core.zakat.CommodityCategory.AGRICULTURE), 0.01)

        val roundTripped = ZakatCommoditiesState.fromJson(state.toJson())
        assertEquals(3, roundTripped.savedEntries.size)
        assertEquals(state.savedEntries, roundTripped.savedEntries)

        // Legacy JSON without savedEntries field
        val legacyJson = """{"physicalSilverWeightGrams":100.0}"""
        val restoredLegacy = ZakatCommoditiesState.fromJson(legacyJson)
        assertEquals(100.0, restoredLegacy.physicalSilverWeightGrams, 0.01)
        assertTrue(restoredLegacy.savedEntries.isEmpty())
    }
}
