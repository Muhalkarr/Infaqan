package com.example.core.state

import com.example.core.zakat.ZakatFitrahDefaults
import com.example.core.zakat.ZakatFitrahDependent
import com.example.core.zakat.ZakatFitrahFamilyCalculation
import com.example.core.zakat.ZakatMaalCalculation
import com.example.core.zakat.ZakatPerniagaanCalculation
import com.example.core.zakat.ZakatProfesiCalculation
import com.example.core.zakat.ZakatProfesiPeriodMode
import com.example.core.zakat.ZakatRikazCalculation
import org.json.JSONArray
import org.json.JSONObject

/**
 * Serializer/deserializer JSON untuk konfigurasi kalkulator Zakat Hub yang disimpan di pengaturan lokal.
 */
internal object ZakatStateSerializer {

    fun serializeZakatProfesi(c: ZakatProfesiCalculation): String {
        val o = JSONObject()
        o.put("gross", c.monthlyGrossSalary)
        o.put("allowance", c.monthlyAllowanceAndOther)
        o.put("expenses", c.monthlyEssentialExpenses)
        o.put("debt", c.monthlyDebtInstallment)
        o.put("isNet", c.isNetMethod)
        o.put("ricePrice", c.ricePricePerKg)
        o.put("periodMode", c.periodMode.name)
        o.put("annualNetIncome", c.annualNetIncome)
        o.put("annualGoldPrice", c.annualGoldPricePerGram)
        return o.toString()
    }

    fun deserializeZakatProfesi(s: String): ZakatProfesiCalculation {
        return try {
            val o = JSONObject(s)
            val modeName = o.optString("periodMode", ZakatProfesiPeriodMode.ANNUAL_NET.name)
            val mode = try {
                ZakatProfesiPeriodMode.valueOf(modeName)
            } catch (_: Exception) {
                ZakatProfesiPeriodMode.ANNUAL_NET
            }
            ZakatProfesiCalculation(
                monthlyGrossSalary = o.optDouble("gross", 10000000.0),
                monthlyAllowanceAndOther = o.optDouble("allowance", 2500000.0),
                monthlyEssentialExpenses = o.optDouble("expenses", 4000000.0),
                monthlyDebtInstallment = o.optDouble("debt", 1000000.0),
                isNetMethod = o.optBoolean("isNet", true),
                ricePricePerKg = o.optDouble("ricePrice", 15000.0),
                periodMode = mode,
                annualNetIncome = o.optDouble("annualNetIncome", 150000000.0),
                annualGoldPricePerGram = o.optDouble("annualGoldPrice", 1350000.0)
            )
        } catch (_: Exception) {
            ZakatProfesiCalculation()
        }
    }

    fun serializeZakatRikaz(c: ZakatRikazCalculation): String {
        val o = JSONObject()
        o.put("discoveredAmount", c.discoveredAmount)
        o.put("treasureSource", c.treasureSource)
        o.put("notes", c.notes)
        return o.toString()
    }

    fun deserializeZakatRikaz(s: String): ZakatRikazCalculation {
        return try {
            val o = JSONObject(s)
            ZakatRikazCalculation(
                discoveredAmount = o.optDouble("discoveredAmount", 0.0),
                treasureSource = o.optString("treasureSource", "Barang Temuan / Rezeki Nomplok (Windfall)"),
                notes = o.optString("notes", "")
            )
        } catch (_: Exception) {
            ZakatRikazCalculation()
        }
    }

    fun serializeZakatPerniagaan(c: ZakatPerniagaanCalculation): String {
        val o = JSONObject()
        o.put("cash", c.currentCashInBusiness)
        o.put("inventory", c.inventoryValue)
        o.put("receivable", c.receivableCollectible)
        o.put("payable", c.shortTermPayable)
        o.put("goldPrice", c.goldPricePerGram)
        o.put("isLunar", c.isLunarCalendar)
        return o.toString()
    }

    fun deserializeZakatPerniagaan(s: String): ZakatPerniagaanCalculation {
        return try {
            val o = JSONObject(s)
            ZakatPerniagaanCalculation(
                currentCashInBusiness = o.optDouble("cash", 25000000.0),
                inventoryValue = o.optDouble("inventory", 90000000.0),
                receivableCollectible = o.optDouble("receivable", 15000000.0),
                shortTermPayable = o.optDouble("payable", 10000000.0),
                goldPricePerGram = o.optDouble("goldPrice", 1350000.0),
                isLunarCalendar = o.optBoolean("isLunar", true)
            )
        } catch (_: Exception) {
            ZakatPerniagaanCalculation()
        }
    }

    fun serializeZakatFitrah(c: ZakatFitrahFamilyCalculation): String {
        val o = JSONObject()
        o.put("members", c.familyMembersCount)
        o.put("riceKg", c.riceAmountPerPersonKg)
        o.put("ricePrice", c.ricePricePerKg)
        o.put("cashRate", c.cashRatePerPerson)
        o.put("isCash", c.isPaymentInCash)
        o.put("stapleFoodName", c.stapleFoodName)
        o.put("regionName", c.regionName)
        o.put("measurementUnit", c.measurementUnit)
        o.put("useLocalStaplePrice", c.useLocalStaplePrice)
        val depsArray = JSONArray()
        c.dependents.forEach { dep ->
            val dObj = JSONObject()
            dObj.put("id", dep.id)
            dObj.put("name", dep.name)
            dObj.put("relation", dep.relation)
            dObj.put("isIncluded", dep.isIncluded)
            depsArray.put(dObj)
        }
        o.put("dependents", depsArray)
        return o.toString()
    }

    fun deserializeZakatFitrah(s: String): ZakatFitrahFamilyCalculation {
        return try {
            val o = JSONObject(s)
            val membersCount = o.optInt("members", 4)
            val depsList = mutableListOf<ZakatFitrahDependent>()
            val depsArr = o.optJSONArray("dependents")
            if (depsArr != null) {
                for (i in 0 until depsArr.length()) {
                    val dObj = depsArr.getJSONObject(i)
                    depsList.add(
                        ZakatFitrahDependent(
                            id = dObj.optString("id", "dep_$i"),
                            name = dObj.optString("name", "Anggota #${i + 1}"),
                            relation = dObj.optString("relation", "Anggota Keluarga"),
                            isIncluded = dObj.optBoolean("isIncluded", true)
                        )
                    )
                }
            }
            val finalDeps = if (depsList.isNotEmpty() || o.has("dependents")) {
                depsList
            } else {
                ZakatFitrahDefaults.defaultDependents(membersCount)
            }
            ZakatFitrahFamilyCalculation(
                familyMembersCount = membersCount,
                riceAmountPerPersonKg = o.optDouble("riceKg", 2.5),
                ricePricePerKg = o.optDouble("ricePrice", 15000.0),
                cashRatePerPerson = o.optDouble("cashRate", 45000.0),
                isPaymentInCash = o.optBoolean("isCash", true),
                stapleFoodName = o.optString("stapleFoodName", "Beras Medium (Lokal)"),
                regionName = o.optString("regionName", "Jawa & Nasional"),
                measurementUnit = o.optString("measurementUnit", "kg"),
                useLocalStaplePrice = o.optBoolean("useLocalStaplePrice", true),
                dependents = finalDeps
            )
        } catch (_: Exception) {
            ZakatFitrahFamilyCalculation()
        }
    }

    fun serializeZakatMaal(c: ZakatMaalCalculation): String {
        val o = JSONObject()
        o.put("goldWeight", c.goldWeightGrams)
        o.put("goldPrice", c.goldPricePerGram)
        o.put("isLunar", c.isLunarCalendar)
        o.put("isHaul", c.isHaulFulfilled)
        o.put("haulStartDateMillis", c.haulStartDateMillis)
        return o.toString()
    }

    fun deserializeZakatMaal(s: String, base: ZakatMaalCalculation): ZakatMaalCalculation {
        return try {
            val o = JSONObject(s)
            base.copy(
                goldWeightGrams = o.optDouble("goldWeight", base.goldWeightGrams),
                goldPricePerGram = o.optDouble("goldPrice", base.goldPricePerGram),
                isLunarCalendar = o.optBoolean("isLunar", base.isLunarCalendar),
                isHaulFulfilled = o.optBoolean("isHaul", base.isHaulFulfilled),
                haulStartDateMillis = o.optLong("haulStartDateMillis", base.haulStartDateMillis)
            )
        } catch (_: Exception) {
            base
        }
    }
}
