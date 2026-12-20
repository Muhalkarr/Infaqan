package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.grounding.FinancialInsightsDatabase
import com.example.core.grounding.FiqhBookmarkStore
import com.example.core.grounding.HadithFinanceDatabase
import com.example.core.grounding.QawaidAndIjmaDatabase
import com.example.core.grounding.QuranFinanceVersesDatabase
import com.example.presentation.screens.FiqhStudyNoteDialog

enum class BookmarkSourceFilter(val label: String) {
    ALL("Semua"),
    QURAN("Al-Qur'an"),
    HADITH("Hadits"),
    QAWAID("Qawa'id"),
    GLOSSARY("Glosarium")
}

@Immutable
data class UnifiedBookmarkItem(
    val id: String,
    val source: BookmarkSourceFilter,
    val title: String,
    val reference: String,
    val excerpt: String,
    val isBookmarked: Boolean,
    val note: String
)

private fun buildUnifiedBookmarkItems(
    bookmarks: Set<String>,
    notes: Map<String, String>
): List<UnifiedBookmarkItem> {
    val activeIds = bookmarks + notes.keys
    if (activeIds.isEmpty()) return emptyList()

    val result = mutableListOf<UnifiedBookmarkItem>()
    QuranFinanceVersesDatabase.allVerses.forEach { v ->
        if (v.id in activeIds) {
            result.add(
                UnifiedBookmarkItem(
                    id = v.id,
                    source = BookmarkSourceFilter.QURAN,
                    title = v.title,
                    reference = v.citation,
                    excerpt = v.translationId,
                    isBookmarked = v.id in bookmarks,
                    note = notes[v.id].orEmpty()
                )
            )
        }
    }
    HadithFinanceDatabase.allHadiths.forEach { h ->
        if (h.id in activeIds) {
            result.add(
                UnifiedBookmarkItem(
                    id = h.id,
                    source = BookmarkSourceFilter.HADITH,
                    title = h.title,
                    reference = h.citation,
                    excerpt = h.translationId,
                    isBookmarked = h.id in bookmarks,
                    note = notes[h.id].orEmpty()
                )
            )
        }
    }
    QawaidAndIjmaDatabase.allEntries.forEach { q ->
        if (q.id in activeIds) {
            result.add(
                UnifiedBookmarkItem(
                    id = q.id,
                    source = BookmarkSourceFilter.QAWAID,
                    title = q.title,
                    reference = q.sourceType.label,
                    excerpt = q.translationId,
                    isBookmarked = q.id in bookmarks,
                    note = notes[q.id].orEmpty()
                )
            )
        }
    }
    FinancialInsightsDatabase.allGlossaryEntries.forEach { g ->
        if (g.id in activeIds) {
            result.add(
                UnifiedBookmarkItem(
                    id = g.id,
                    source = BookmarkSourceFilter.GLOSSARY,
                    title = g.term,
                    reference = "${g.category.label} • ${g.referenceSource}",
                    excerpt = g.shortDefinition,
                    isBookmarked = g.id in bookmarks,
                    note = notes[g.id].orEmpty()
                )
            )
        }
    }
    return result.sortedWith(compareByDescending<UnifiedBookmarkItem> { it.note.isNotBlank() }.thenBy { it.title })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedFiqhBookmarksSheet(
    onDismiss: () -> Unit,
    onJumpToTab: (Int) -> Unit = {},
    onChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var bookmarks by remember { mutableStateOf(FiqhBookmarkStore.loadBookmarks(context)) }
    var notes by remember { mutableStateOf(FiqhBookmarkStore.loadNotes(context)) }
    var filter by remember { mutableStateOf(BookmarkSourceFilter.ALL) }
    var query by remember { mutableStateOf("") }
    var noteTarget by remember { mutableStateOf<UnifiedBookmarkItem?>(null) }

    val allItems = remember(bookmarks, notes) { buildUnifiedBookmarkItems(bookmarks, notes) }
    val filteredItems = remember(allItems, filter, query) {
        val q = query.trim().lowercase()
        allItems.filter { item ->
            val matchSource = filter == BookmarkSourceFilter.ALL || item.source == filter
            val matchQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.reference.lowercase().contains(q) ||
                item.excerpt.lowercase().contains(q) ||
                item.note.lowercase().contains(q)
            matchSource && matchQuery
        }
    }

    noteTarget?.let { target ->
        FiqhStudyNoteDialog(
            title = "${target.title} (${target.reference})",
            initialNote = target.note,
            onDismiss = { noteTarget = null },
            onSave = { updated ->
                notes = FiqhBookmarkStore.saveNote(context, target.id, updated)
                noteTarget = null
                onChanged()
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("unified_fiqh_bookmarks_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Penanda & Catatan Belajar (${allItems.size})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Terpadu lintas Al-Qur'an, Hadits, Qawa'id & Glosarium",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("unified_bookmarks_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari bookmark, dalil, atau catatan...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unified_bookmarks_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BookmarkSourceFilter.entries.forEach { src ->
                    val count = if (src == BookmarkSourceFilter.ALL) allItems.size else allItems.count { it.source == src }
                    FilterChip(
                        selected = filter == src,
                        onClick = { filter = src },
                        label = { Text("${src.label} ($count)", fontSize = 11.sp) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("unified_bookmarks_filter_${src.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider()

            if (filteredItems.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (allItems.isEmpty()) {
                            "Belum ada ayat, hadits, kaidah, atau istilah glosarium yang ditandai. Tekan ikon Bookmark atau Catatan pada kartu mana pun untuk menyimpannya di sini."
                        } else {
                            "Tidak ada penanda yang cocok dengan filter atau pencarian."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        val targetTab = when (item.source) {
                            BookmarkSourceFilter.QURAN -> 1
                            BookmarkSourceFilter.HADITH -> 2
                            BookmarkSourceFilter.QAWAID -> 3
                            BookmarkSourceFilter.GLOSSARY -> 5
                            BookmarkSourceFilter.ALL -> 0
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            onClick = {
                                onJumpToTab(targetTab)
                                onDismiss()
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = item.source.label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ShareDalilCardButton(
                                            badgeLabel = item.source.label,
                                            title = item.title,
                                            bodyText = item.excerpt,
                                            reference = item.reference,
                                            studyNote = item.note,
                                            testTag = "unified_bookmark_share_${item.id}"
                                        )
                                        IconButton(
                                            onClick = { noteTarget = item },
                                            modifier = Modifier.testTag("unified_bookmark_note_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.EditNote,
                                                contentDescription = "Edit Catatan",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        if (item.isBookmarked) {
                                            IconButton(
                                                onClick = {
                                                    bookmarks = FiqhBookmarkStore.toggleBookmark(context, item.id)
                                                    onChanged()
                                                },
                                                modifier = Modifier.testTag("unified_bookmark_remove_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.BookmarkRemove,
                                                    contentDescription = "Hapus Bookmark",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = item.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.reference,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = item.excerpt,
                                    fontSize = 11.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.note.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Catatan: ${item.note}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Ketuk kartu untuk membuka tab ${item.source.label}",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
