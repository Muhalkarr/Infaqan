package com.example.core.wallet

import androidx.compose.runtime.Immutable
import com.example.core.util.AmanahFormatters
import org.json.JSONObject
import java.util.Locale

data class SupportedCurrencyPreset(
    val code: String,
    val symbol: String,
    val displayName: String,
    val defaultRateToIdr: Double
)

@Immutable
data class WalletCurrencyRate(
    val currencyCode: String = "IDR",
    val rateToIdr: Double = 1.0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Immutable
data class WalletCurrencyConfig(
    val ratesByWalletId: Map<String, WalletCurrencyRate> = emptyMap()
) {
    fun getForWallet(walletId: String): WalletCurrencyRate {
        return ratesByWalletId[walletId] ?: WalletCurrencyRate("IDR", 1.0)
    }

    fun toIdrEquivalent(walletId: String, nativeBalance: Double): Double {
        val cfg = getForWallet(walletId)
        val effectiveRate = if (cfg.currencyCode == "IDR") 1.0 else cfg.rateToIdr.coerceAtLeast(0.01)
        return kotlin.math.round(nativeBalance * effectiveRate)
    }

    fun isForeignCurrency(walletId: String): Boolean {
        return getForWallet(walletId).currencyCode != "IDR"
    }

    fun formatNativeAmount(walletId: String, amount: Double): String {
        val cfg = getForWallet(walletId)
        val sym = WalletCurrencyRegistry.symbolFor(cfg.currencyCode)
        return if (cfg.currencyCode == "IDR") {
            "Rp ${AmanahFormatters.formatNumber(amount)}"
        } else {
            val formatted = if (amount % 1.0 == 0.0) {
                AmanahFormatters.formatNumber(amount)
            } else {
                String.format(Locale.forLanguageTag("id-ID"), "%,.2f", amount)
            }
            "$sym $formatted"
        }
    }

    fun withWalletRate(
        walletId: String,
        currencyCode: String,
        rateToIdr: Double
    ): WalletCurrencyConfig {
        val cleanCode = currencyCode.trim().uppercase(Locale.US).ifBlank { "IDR" }
        val cleanRate = if (cleanCode == "IDR") 1.0 else rateToIdr.coerceAtLeast(1.0)
        val next = ratesByWalletId.toMutableMap()
        if (cleanCode == "IDR") {
            next.remove(walletId)
        } else {
            next[walletId] = WalletCurrencyRate(
                currencyCode = cleanCode,
                rateToIdr = cleanRate,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        return copy(ratesByWalletId = next)
    }

    fun removeWallet(walletId: String): WalletCurrencyConfig {
        if (!ratesByWalletId.containsKey(walletId)) return this
        return copy(ratesByWalletId = ratesByWalletId - walletId)
    }

    fun toJson(): String {
        val root = JSONObject()
        for ((walletId, cfg) in ratesByWalletId) {
            val item = JSONObject().apply {
                put("currencyCode", cfg.currencyCode)
                put("rateToIdr", cfg.rateToIdr)
                put("updatedAtMillis", cfg.updatedAtMillis)
            }
            root.put(walletId, item)
        }
        return root.toString()
    }

    companion object {
        fun fromJson(jsonStr: String?): WalletCurrencyConfig {
            if (jsonStr.isNullOrBlank()) return WalletCurrencyConfig()
            return try {
                val root = JSONObject(jsonStr)
                val map = mutableMapOf<String, WalletCurrencyRate>()
                val keys = root.keys()
                while (keys.hasNext()) {
                    val walletId = keys.next()
                    val obj = root.optJSONObject(walletId) ?: continue
                    val code = obj.optString("currencyCode", "IDR").uppercase(Locale.US)
                    val rate = obj.optDouble("rateToIdr", WalletCurrencyRegistry.defaultRateFor(code))
                    val ts = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    if (code != "IDR" && rate > 0.0) {
                        map[walletId] = WalletCurrencyRate(
                            currencyCode = code,
                            rateToIdr = rate,
                            updatedAtMillis = ts
                        )
                    }
                }
                WalletCurrencyConfig(map)
            } catch (_: Exception) {
                WalletCurrencyConfig()
            }
        }
    }
}

object WalletCurrencyRegistry {
    val supportedCurrencies: List<SupportedCurrencyPreset> = listOf(
        SupportedCurrencyPreset("IDR", "Rp", "Rupiah Indonesia (IDR)", 1.0),
        SupportedCurrencyPreset("USD", "US$", "Dolar Amerika (USD)", 16200.0),
        SupportedCurrencyPreset("SAR", "SAR", "Riyal Saudi (SAR)", 4320.0),
        SupportedCurrencyPreset("MYR", "RM", "Ringgit Malaysia (MYR)", 3650.0),
        SupportedCurrencyPreset("SGD", "S$", "Dolar Singapura (SGD)", 12050.0),
        SupportedCurrencyPreset("EUR", "€", "Euro (EUR)", 17500.0),
        SupportedCurrencyPreset("GBP", "£", "Poundsterling (GBP)", 20500.0),
        SupportedCurrencyPreset("JPY", "¥", "Yen Jepang (JPY)", 108.0),
        SupportedCurrencyPreset("AUD", "A$", "Dolar Australia (AUD)", 10600.0)
    )

    fun presetFor(code: String): SupportedCurrencyPreset {
        return supportedCurrencies.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: supportedCurrencies.first()
    }

    fun symbolFor(code: String): String = presetFor(code).symbol

    fun defaultRateFor(code: String): Double = presetFor(code).defaultRateToIdr
}
