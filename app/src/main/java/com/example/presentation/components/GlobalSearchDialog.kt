package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.accounting.JournalEntry
import com.example.core.grounding.FinancialInsightsDatabase
import com.example.core.grounding.HadithFinanceDatabase
import com.example.core.grounding.QawaidAndIjmaDatabase
import com.example.core.grounding.QuranFinanceVersesDatabase
import com.example.core.ibadah.IbadahGoal
import com.example.core.qardh.QardhRecord
import com.example.core.util.AmanahFormatters

enum class GlobalSearchScope(val label: String) {
    ALL("Semua"),
    TRANSACTION("Transaksi"),
    DALIL("Dalil & Fiqh"),
    GOAL("Target"),
    QARDH("Qardh")
}

@Immutable
data class GlobalSearchResult(
    val id: String,
    val scope: GlobalSearchScope,
    val title: String,
    val subtitle: String,
    val trailingBadge: String,
    val entryRef: JournalEntry? = null
)

object GlobalSearchEngine {
    fun search(
        query: String,
        scope: GlobalSearchScope = GlobalSearchScope.ALL,
        journalEntries: List<JournalEntry>,
        goals: List<IbadahGoal>,
        qardhRecords: List<QardhRecord>,
        limit: Int = 40
    ): List<GlobalSearchResult> {
        val q = query.trim().lowercase()
        val results = mutableListOf<GlobalSearchResult>()

        if (scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.TRANSACTION) {
            journalEntries.asSequence()
                .filter { e ->
                    q.isEmpty() ||
                        e.description.lowercase().contains(q) ||
                        e.transactionType.lowercase().contains(q) ||
                        e.primaryAmount.toLong().toString().contains(q)
                }
                .take(if (scope == GlobalSearchScope.ALL) 12 else limit)
                .forEach { e ->
                    val prefix = if (e.transactionType == "INFLOW" || e.transactionType == "INCOME") "+" else "-"
                    results.add(
                        GlobalSearchResult(
                            id = "tx_${e.id}",
                            scope = GlobalSearchScope.TRANSACTION,
                            title = e.description,
                            subtitle = "${AmanahFormatters.formatDateShort(e.gregorianDate)} • ${e.hijriDay}/${e.hijriMonth}/${e.hijriYear} H",
                            trailingBadge = "${prefix}Rp ${AmanahFormatters.formatInteger(e.primaryAmount)}",
                            entryRef = e
                        )
                    )
                }
        }

        if (scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.GOAL) {
            goals.asSequence()
                .filter { g ->
                    q.isEmpty() || g.title.lowercase().contains(q) || g.category.displayName.lowercase().contains(q)
                }
                .take(if (scope == GlobalSearchScope.ALL) 6 else limit)
                .forEach { g ->
                    val pct = (g.progressRatio * 100f).toInt().coerceIn(0, 100)
                    results.add(
                        GlobalSearchResult(
                            id = "goal_${g.id}",
                            scope = GlobalSearchScope.GOAL,
                            title = g.title,
                            subtitle = "Rp ${AmanahFormatters.formatInteger(g.currentAccumulated)} / Rp ${AmanahFormatters.formatInteger(g.targetAmount)}",
                            trailingBadge = "$pct%"
                        )
                    )
                }
        }

        if (scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.QARDH) {
            qardhRecords.asSequence()
                .filter { r ->
                    q.isEmpty() ||
                        r.counterpartyName.lowercase().contains(q) ||
                        r.notes.lowercase().contains(q)
                }
                .take(if (scope == GlobalSearchScope.ALL) 6 else limit)
                .forEach { r ->
                    results.add(
                        GlobalSearchResult(
                            id = "qardh_${r.id}",
                            scope = GlobalSearchScope.QARDH,
                            title = r.counterpartyName,
                            subtitle = if (r.notes.isNotBlank()) r.notes else r.type.title,
                            trailingBadge = "Rp ${AmanahFormatters.formatInteger(r.remainingAmount)}"
                        )
                    )
                }
        }

        if (q.isNotEmpty() && (scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.DALIL)) {
            QuranFinanceVersesDatabase.allVerses.asSequence()
                .filter { v ->
                    v.title.lowercase().contains(q) ||
                        v.citation.lowercase().contains(q) ||
                        v.translationId.lowercase().contains(q)
                }
                .take(6)
                .forEach { v ->
                    results.add(
                        GlobalSearchResult(
                            id = "quran_${v.id}",
                            scope = GlobalSearchScope.DALIL,
                            title = v.title,
                            subtitle = v.translationId,
                            trailingBadge = v.citation
                        )
                    )
                }
            HadithFinanceDatabase.allHadiths.asSequence()
                .filter { h ->
                    h.title.lowercase().contains(q) ||
                        h.citation.lowercase().contains(q) ||
                        h.translationId.lowercase().contains(q)
                }
                .take(6)
                .forEach { h ->
                    results.add(
                        GlobalSearchResult(
                            id = "hadith_${h.id}",
                            scope = GlobalSearchScope.DALIL,
                            title = h.title,
                            subtitle = h.translationId,
                            trailingBadge = h.citation
                        )
                    )
                }
            QawaidAndIjmaDatabase.allEntries.asSequence()
                .filter { entry ->
                    entry.title.lowercase().contains(q) || entry.translationId.lowercase().contains(q)
                }
                .take(5)
                .forEach { entry ->
                    results.add(
                        GlobalSearchResult(
                            id = "qawaid_${entry.id}",
                            scope = GlobalSearchScope.DALIL,
                            title = entry.title,
                            subtitle = entry.translationId,
                            trailingBadge = entry.sourceType.label
                        )
                    )
                }
            FinancialInsightsDatabase.allGlossaryEntries.asSequence()
                .filter { g ->
                    g.term.lowercase().contains(q) || g.shortDefinition.lowercase().contains(q)
                }
                .take(5)
                .forEach { g ->
                    results.add(
                        GlobalSearchResult(
                            id = "glossary_${g.id}",
                            scope = GlobalSearchScope.DALIL,
                            title = g.term,
                            subtitle = g.shortDefinition,
                            trailingBadge = "Glosarium"
                        )
                    )
                }
        }

        return results.take(limit)
    }
}

@Composable
fun GlobalSearchDialog(
    journalEntries: List<JournalEntry>,
    goals: List<IbadahGoal>,
    qardhRecords: List<QardhRecord>,
    onDismiss: () -> Unit,
    onSelectTransaction: (JournalEntry) -> Unit,
    onOpenGoals: () -> Unit,
    onOpenQardh: () -> Unit,
    onOpenDalilLibrary: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(GlobalSearchScope.ALL) }

    val results = remember(query, scope, journalEntries, goals, qardhRecords) {
        GlobalSearchEngine.search(
            query = query,
            scope = scope,
            journalEntries = journalEntries,
            goals = goals,
            qardhRecords = qardhRecords
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
                .testTag("global_search_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pencarian Global",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Transaksi, target ibadah, qardh & dalil muamalah",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("global_search_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup pencarian")
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Ketik nama transaksi, zakat, riba, qurban...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Hapus teks")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlobalSearchScope.entries.forEach { s ->
                        FilterChip(
                            selected = scope == s,
                            onClick = { scope = s },
                            label = { Text(s.label, fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("global_search_scope_${s.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider()

                if (results.isEmpty()) {
                    Text(
                        text = if (query.isBlank() && scope == GlobalSearchScope.DALIL) {
                            "Ketik kata kunci untuk mencari ayat Al-Qur'an, hadits, qawa'id, atau istilah glosarium."
                        } else {
                            "Tidak ditemukan hasil yang cocok dengan pencarian."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results, key = { it.id }) { item ->
                            val icon = when (item.scope) {
                                GlobalSearchScope.TRANSACTION -> Icons.AutoMirrored.Filled.ReceiptLong
                                GlobalSearchScope.DALIL -> Icons.AutoMirrored.Filled.MenuBook
                                GlobalSearchScope.GOAL -> Icons.Default.Savings
                                GlobalSearchScope.QARDH -> Icons.Default.AccountBalanceWallet
                                GlobalSearchScope.ALL -> Icons.Default.Search
                            }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        when (item.scope) {
                                            GlobalSearchScope.TRANSACTION -> item.entryRef?.let(onSelectTransaction)
                                            GlobalSearchScope.GOAL -> onOpenGoals()
                                            GlobalSearchScope.QARDH -> onOpenQardh()
                                            GlobalSearchScope.DALIL -> onOpenDalilLibrary()
                                            GlobalSearchScope.ALL -> Unit
                                        }
                                    }
                                    .testTag("global_search_result_${item.id}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = item.subtitle,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = item.trailingBadge,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
