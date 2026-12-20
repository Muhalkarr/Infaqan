package com.example.core.gold

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

@Immutable
data class OnlineSyncMetadata(
    val lastSyncedAtMillis: Long = 0L,
    val lastSource: String = "Manual Offline"
)

/**
 * Sinkronisasi opsional harga emas XAU/IDR dan kurs valas ke IDR
 * menggunakan endpoint publik tanpa API key, dengan fallback manual offline yang aman.
 */
object OnlineMarketRateSync {
    private const val PREFS_NAME = "amanah_market_sync_prefs"
    private const val KEY_GOLD_LAST_SYNC = "gold_last_sync_ms"
    private const val KEY_FX_LAST_SYNC = "fx_last_sync_ms"
    private const val KEY_GOLD_SOURCE = "gold_last_source"
    private const val KEY_FX_SOURCE = "fx_last_source"

    private const val TROY_OUNCE_GRAMS = 31.1034768
    private const val FX_ENDPOINT = "https://open.er-api.com/v6/latest/IDR"
    private const val GOLD_ENDPOINT = "https://api.gold-api.com/price/XAU"
    private const val TIMEOUT_MS = 6_000

    fun getGoldSyncMeta(context: Context): OnlineSyncMetadata {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return OnlineSyncMetadata(
            lastSyncedAtMillis = sp.getLong(KEY_GOLD_LAST_SYNC, 0L),
            lastSource = sp.getString(KEY_GOLD_SOURCE, "Manual Offline") ?: "Manual Offline"
        )
    }

    fun getFxSyncMeta(context: Context): OnlineSyncMetadata {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return OnlineSyncMetadata(
            lastSyncedAtMillis = sp.getLong(KEY_FX_LAST_SYNC, 0L),
            lastSource = sp.getString(KEY_FX_SOURCE, "Manual Offline") ?: "Manual Offline"
        )
    }

    /**
     * Parses JSON from open.er-api.com/v6/latest/IDR -> map of currencyCode to IDR value per 1 unit.
     */
    fun parseIdrRatesJson(rawJson: String, targetCodes: Set<String>): Map<String, Double> {
        val root = JSONObject(rawJson)
        val ratesObj = root.optJSONObject("rates") ?: return emptyMap()
        return buildMap {
            targetCodes.forEach { rawCode ->
                val code = rawCode.trim().uppercase(Locale.US)
                if (code == "IDR") return@forEach
                val idrToForeign = ratesObj.optDouble(code, 0.0)
                if (idrToForeign > 0.0) {
                    val foreignToIdr = kotlin.math.round(1.0 / idrToForeign)
                    if (foreignToIdr >= 1.0) {
                        put(code, foreignToIdr)
                    }
                }
            }
        }
    }

    /**
     * Parses JSON from api.gold-api.com/price/XAU (USD per troy oz) -> IDR per gram.
     */
    fun parseGoldPriceJson(rawJson: String, usdToIdr: Double): Double? {
        if (usdToIdr <= 0.0) return null
        val root = JSONObject(rawJson)
        val priceUsdPerOz = root.optDouble("price", 0.0)
        if (priceUsdPerOz <= 0.0) return null
        val pricePerGramIdr = (priceUsdPerOz / TROY_OUNCE_GRAMS) * usdToIdr
        return if (pricePerGramIdr > 100_000.0) kotlin.math.round(pricePerGramIdr) else null
    }

    suspend fun fetchLatestFxRatesToIdr(
        context: Context,
        targetCodes: Set<String>
    ): Result<Map<String, Double>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTargets = targetCodes.map { it.trim().uppercase(Locale.US) }
                .filter { it.isNotBlank() && it != "IDR" }
                .toSet()
            if (cleanTargets.isEmpty()) return@runCatching emptyMap()
            val body = httpGet(FX_ENDPOINT)
            val parsed = parseIdrRatesJson(body, cleanTargets)
            if (parsed.isEmpty()) error("Data kurs online kosong atau format berubah.")
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putLong(KEY_FX_LAST_SYNC, System.currentTimeMillis())
                .putString(KEY_FX_SOURCE, "open.er-api.com")
                .apply()
            parsed
        }
    }

    suspend fun fetchLatestGoldPricePerGramIdr(
        context: Context,
        fallbackUsdToIdr: Double = 16_200.0
    ): Result<Double> = withContext(Dispatchers.IO) {
        runCatching {
            val usdToIdr = runCatching {
                val fxBody = httpGet(FX_ENDPOINT)
                parseIdrRatesJson(fxBody, setOf("USD"))["USD"]
            }.getOrNull() ?: fallbackUsdToIdr

            val goldBody = httpGet(GOLD_ENDPOINT)
            val pricePerGram = parseGoldPriceJson(goldBody, usdToIdr)
                ?: error("Harga emas XAU tidak valid dari server.")
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putLong(KEY_GOLD_LAST_SYNC, System.currentTimeMillis())
                .putString(KEY_GOLD_SOURCE, "gold-api.com (XAU/IDR)")
                .apply()
            pricePerGram
        }
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code saat menghubungi layanan kurs online.")
            }
            return BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
