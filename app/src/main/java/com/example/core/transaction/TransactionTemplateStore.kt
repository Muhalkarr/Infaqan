package com.example.core.transaction

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Immutable
data class TransactionTemplate(
    val id: String,
    val title: String,
    val isIncome: Boolean,
    val amount: Double,
    val categoryAccountId: String,
    val assetAccountId: String,
    val note: String = "",
    val useCount: Int = 0
)

/**
 * Penyimpanan lokal template transaksi favorit untuk pencatatan satu ketuk.
 */
object TransactionTemplateStore {
    private const val PREFS_NAME = "amanah_tx_templates_prefs"
    private const val KEY_TEMPLATES = "templates_json"
    private const val MAX_TEMPLATES = 20

    fun defaultTemplates(): List<TransactionTemplate> = listOf(
        TransactionTemplate(
            id = "tpl_makan",
            title = "Makan Siang",
            isIncome = false,
            amount = 35_000.0,
            categoryAccountId = "acc_living",
            assetAccountId = "acc_cash",
            note = "Makan siang harian",
            useCount = 0
        ),
        TransactionTemplate(
            id = "tpl_sedekah",
            title = "Sedekah Subuh",
            isIncome = false,
            amount = 20_000.0,
            categoryAccountId = "acc_disbursed",
            assetAccountId = "acc_cash",
            note = "Sedekah rutin pagi",
            useCount = 0
        ),
        TransactionTemplate(
            id = "tpl_transport",
            title = "BBM / Transport",
            isIncome = false,
            amount = 50_000.0,
            categoryAccountId = "acc_living",
            assetAccountId = "acc_ewallet",
            note = "Perjalanan kerja",
            useCount = 0
        ),
        TransactionTemplate(
            id = "tpl_gaji",
            title = "Gaji Bulanan",
            isIncome = true,
            amount = 5_000_000.0,
            categoryAccountId = "acc_salary",
            assetAccountId = "acc_bank",
            note = "Pendapatan kasab",
            useCount = 0
        )
    )

    fun toJson(templates: List<TransactionTemplate>): String {
        val arr = JSONArray()
        templates.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("isIncome", t.isIncome)
                    put("amount", t.amount)
                    put("categoryAccountId", t.categoryAccountId)
                    put("assetAccountId", t.assetAccountId)
                    put("note", t.note)
                    put("useCount", t.useCount)
                }
            )
        }
        return arr.toString()
    }

    fun fromJson(raw: String?): List<TransactionTemplate> {
        if (raw.isNullOrBlank()) return defaultTemplates()
        return try {
            val arr = JSONArray(raw)
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title", "").trim()
                    if (title.isBlank()) continue
                    add(
                        TransactionTemplate(
                            id = obj.optString("id", "tpl_$i"),
                            title = title,
                            isIncome = obj.optBoolean("isIncome", false),
                            amount = obj.optDouble("amount", 0.0).coerceAtLeast(0.0),
                            categoryAccountId = obj.optString("categoryAccountId", ""),
                            assetAccountId = obj.optString("assetAccountId", ""),
                            note = obj.optString("note", ""),
                            useCount = obj.optInt("useCount", 0)
                        )
                    )
                }
            }
            if (items.isEmpty()) defaultTemplates() else items
        } catch (_: Exception) {
            defaultTemplates()
        }
    }

    fun loadTemplates(context: Context): List<TransactionTemplate> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TEMPLATES, null)
        return fromJson(raw).sortedByDescending { it.useCount }
    }

    fun saveTemplate(
        context: Context,
        title: String,
        isIncome: Boolean,
        amount: Double,
        categoryAccountId: String,
        assetAccountId: String,
        note: String
    ): List<TransactionTemplate> {
        val cleanTitle = title.trim().take(40)
        if (cleanTitle.isBlank() || amount <= 0.0) return loadTemplates(context)
        val current = loadTemplates(context).toMutableList()
        val newItem = TransactionTemplate(
            id = "tpl_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            title = cleanTitle,
            isIncome = isIncome,
            amount = amount,
            categoryAccountId = categoryAccountId,
            assetAccountId = assetAccountId,
            note = note.trim().take(120),
            useCount = 1
        )
        val next = (listOf(newItem) + current.filterNot { it.title.equals(cleanTitle, ignoreCase = true) })
            .take(MAX_TEMPLATES)
        persist(context, next)
        return next
    }

    fun deleteTemplate(context: Context, templateId: String): List<TransactionTemplate> {
        val next = loadTemplates(context).filterNot { it.id == templateId }
        persist(context, next)
        return next
    }

    fun incrementUseCount(context: Context, templateId: String): List<TransactionTemplate> {
        val next = loadTemplates(context).map {
            if (it.id == templateId) it.copy(useCount = it.useCount + 1) else it
        }.sortedByDescending { it.useCount }
        persist(context, next)
        return next
    }

    private fun persist(context: Context, templates: List<TransactionTemplate>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TEMPLATES, toJson(templates))
            .apply()
    }
}
