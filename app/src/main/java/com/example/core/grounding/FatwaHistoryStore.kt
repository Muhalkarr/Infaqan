package com.example.core.grounding

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Immutable
data class SavedFatwaEntry(
    val id: String,
    val question: String,
    val answer: String,
    val references: List<String> = emptyList(),
    val savedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Penyimpanan riwayat konsultasi Fatwa Syariah AI lokal agar jawaban penting
 * tetap dapat dibuka kembali secara offline tanpa perlu memanggil ulang AI.
 */
object FatwaHistoryStore {
    private const val PREFS_NAME = "amanah_fatwa_history_prefs"
    private const val KEY_ENTRIES = "saved_fatwa_entries_json"
    private const val MAX_ITEMS = 40

    fun toJson(items: List<SavedFatwaEntry>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val refsArr = JSONArray().apply { item.references.forEach { put(it) } }
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("question", item.question)
                    put("answer", item.answer)
                    put("references", refsArr)
                    put("savedAtMillis", item.savedAtMillis)
                }
            )
        }
        return arr.toString()
    }

    fun fromJson(raw: String?): List<SavedFatwaEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val q = obj.optString("question", "").trim()
                    val a = obj.optString("answer", "").trim()
                    if (q.isBlank() || a.isBlank()) continue
                    val refsArr = obj.optJSONArray("references") ?: JSONArray()
                    val refs = buildList {
                        for (j in 0 until refsArr.length()) {
                            val r = refsArr.optString(j, "")
                            if (r.isNotBlank()) add(r)
                        }
                    }
                    add(
                        SavedFatwaEntry(
                            id = obj.optString("id", "fatwa_$i"),
                            question = q,
                            answer = a,
                            references = refs,
                            savedAtMillis = obj.optLong("savedAtMillis", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun load(context: Context): List<SavedFatwaEntry> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ENTRIES, null)
        return fromJson(raw).sortedByDescending { it.savedAtMillis }
    }

    fun saveEntry(
        context: Context,
        question: String,
        answer: String,
        references: List<String> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): List<SavedFatwaEntry> {
        val cleanQ = question.trim().take(240)
        val cleanA = answer.trim().take(4000)
        if (cleanQ.isBlank() || cleanA.isBlank()) return load(context)
        val current = load(context)
        val entry = SavedFatwaEntry(
            id = "fatwa_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            question = cleanQ,
            answer = cleanA,
            references = references.take(6),
            savedAtMillis = nowMillis
        )
        val next = (listOf(entry) + current.filterNot { it.question.equals(cleanQ, ignoreCase = true) && it.answer == cleanA })
            .take(MAX_ITEMS)
        persist(context, next)
        return next
    }

    fun deleteEntry(context: Context, entryId: String): List<SavedFatwaEntry> {
        val next = load(context).filterNot { it.id == entryId }
        persist(context, next)
        return next
    }

    private fun persist(context: Context, items: List<SavedFatwaEntry>) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ENTRIES, toJson(items))
            .apply()
    }
}
