package com.example.presentation.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.grounding.FiqhBookmarkStore
import com.example.core.grounding.QuranFinanceCategory
import com.example.core.grounding.QuranFinanceVerse
import com.example.core.grounding.QuranFinanceVersesDatabase
import com.example.core.grounding.QuranRevelationType
import com.example.core.grounding.rememberStudyTtsController

/**
 * Tab khusus yang memisahkan seluruh sumber primer Al-Qur'an tentang keuangan & muamalah
 * dari Ensiklopedia Fatwa, lengkap dengan teks Arab, transliterasi, terjemahan penuh,
 * Asbabun Nuzul, tafsir terperinci, serta sumber tambahan.
 */
@Composable
fun QuranFinanceVersesTab() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val ttsController = rememberStudyTtsController()
    val allVerses = remember { QuranFinanceVersesDatabase.allVerses }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<QuranFinanceCategory?>(null) }
    var selectedRevelation by remember { mutableStateOf<QuranRevelationType?>(null) }
    var expandAll by remember { mutableStateOf(false) }
    var onlyBookmarked by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf(FiqhBookmarkStore.loadBookmarks(context)) }
    var notes by remember { mutableStateOf(FiqhBookmarkStore.loadNotes(context)) }
    var noteDialogVerse by remember { mutableStateOf<QuranFinanceVerse?>(null) }

    val filteredVerses = remember(allVerses, searchQuery, selectedCategory, selectedRevelation, onlyBookmarked, bookmarks, notes) {
        val q = searchQuery.trim().lowercase()
        allVerses.filter { v ->
            val matchBookmark = !onlyBookmarked || bookmarks.contains(v.id)
            val matchCat = selectedCategory == null || v.category == selectedCategory
            val matchRev = selectedRevelation == null || v.revelationType == selectedRevelation
            val noteText = notes[v.id].orEmpty().lowercase()
            val matchQuery = q.isEmpty() ||
                v.title.lowercase().contains(q) ||
                v.citation.lowercase().contains(q) ||
                v.surahName.lowercase().contains(q) ||
                v.translationId.lowercase().contains(q) ||
                v.asbabunNuzul.lowercase().contains(q) ||
                v.detailedExplanation.lowercase().contains(q) ||
                v.tags.any { it.lowercase().contains(q) } ||
                v.additionalSources.any { it.lowercase().contains(q) } ||
                noteText.contains(q)
            matchBookmark && matchCat && matchRev && matchQuery
        }
    }

    noteDialogVerse?.let { target ->
        FiqhStudyNoteDialog(
            title = "Catatan Ayat: ${target.citation}",
            initialNote = notes[target.id].orEmpty(),
            onDismiss = { noteDialogVerse = null },
            onSave = { updated ->
                notes = FiqhBookmarkStore.saveNote(context, target.id, updated)
                noteDialogVerse = null
                Toast.makeText(
                    context,
                    if (updated.isBlank()) "Catatan dihapus" else "Catatan kajian tersimpan",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("quran_verses_list"),
        contentPadding = PaddingValues(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Mushaf Primer
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Ayat Al-Qur'an Keuangan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Al-Qur'an Keuangan & Muamalah",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Sumber primer terpisah dari Ensiklopedia Fatwa • Lengkap Arab, Terjemahan, Asbabun Nuzul & Tafsir",
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuranStatBadge(
                            label = "Rangkaian Ayat",
                            value = "${allVerses.size}",
                            modifier = Modifier.weight(1f)
                        )
                        QuranStatBadge(
                            label = "Surat",
                            value = "${QuranFinanceVersesDatabase.totalSurahCount}",
                            modifier = Modifier.weight(1f)
                        )
                        QuranStatBadge(
                            label = "Makkiyah",
                            value = "${QuranFinanceVersesDatabase.makkiyahCount}",
                            modifier = Modifier.weight(1f)
                        )
                        QuranStatBadge(
                            label = "Madaniyah",
                            value = "${QuranFinanceVersesDatabase.madaniyahCount}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Kolom Pencarian
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Cari ayat, surat, asbabun nuzul, atau topik (contoh: riba, 282, asnaf)...",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Cari Ayat Al-Qur'an",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Hapus Pencarian",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quran_search_field")
            )
        }

        // Filter Kategori Ayat
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    val isAll = selectedCategory == null && !onlyBookmarked
                    FilterChip(
                        selected = isAll,
                        onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            selectedCategory = null
                            onlyBookmarked = false
                        },
                        label = {
                            Text(
                                text = "Semua (${allVerses.size})",
                                fontSize = 11.sp,
                                fontWeight = if (isAll) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quran_cat_all")
                    )
                }
                item {
                    FilterChip(
                        selected = onlyBookmarked,
                        onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            onlyBookmarked = !onlyBookmarked
                        },
                        label = {
                            Text(
                                text = "Tersimpan (${bookmarks.size})",
                                fontSize = 11.sp,
                                fontWeight = if (onlyBookmarked) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quran_filter_saved")
                    )
                }
                items(QuranFinanceCategory.entries, key = { it.name }) { cat ->
                    val selected = selectedCategory == cat
                    val count = allVerses.count { it.category == cat }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            selectedCategory = if (selected) null else cat
                        },
                        label = {
                            Text(
                                text = "${cat.shortName} ($count)",
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quran_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }

        // Filter Makkiyah / Madaniyah + Toggle Buka Semua
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedRevelation == null,
                    onClick = { selectedRevelation = null },
                    label = { Text("Semua Turun", fontSize = 10.sp) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
                QuranRevelationType.entries.forEach { rev ->
                    val sel = selectedRevelation == rev
                    FilterChip(
                        selected = sel,
                        onClick = { selectedRevelation = if (sel) null else rev },
                        label = { Text(rev.label, fontSize = 10.sp) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quran_rev_${rev.name.lowercase()}")
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = { expandAll = !expandAll },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("quran_expand_all_btn")
                ) {
                    Text(
                        text = if (expandAll) "Ringkas" else "Buka Semua",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Hasil Filter Info
        item {
            Text(
                text = "Menampilkan ${filteredVerses.size} dari ${allVerses.size} rangkaian ayat Al-Qur'an keuangan",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        if (filteredVerses.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Tidak ada ayat yang cocok dengan pencarian Anda.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        } else {
            items(filteredVerses, key = { it.id }) { verse ->
                QuranFinanceVerseCard(
                    verse = verse,
                    forceExpanded = expandAll,
                    isBookmarked = bookmarks.contains(verse.id),
                    isSpeaking = ttsController.activeItemId == verse.id,
                    studyNote = notes[verse.id].orEmpty(),
                    onToggleSpeak = {
                        ttsController.toggleSpeak(
                            itemId = verse.id,
                            text = "${verse.title}, ${verse.citation}. Terjemahan: ${verse.translationId}. Penjelasan: ${verse.detailedExplanation}"
                        )
                    },
                    onToggleBookmark = {
                        bookmarks = FiqhBookmarkStore.toggleBookmark(context, verse.id)
                    },
                    onEditNote = { noteDialogVerse = verse },
                    onCopy = {
                        copyVerseToClipboard(context, verse)
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun QuranStatBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuranFinanceVerseCard(
    verse: QuranFinanceVerse,
    forceExpanded: Boolean,
    isBookmarked: Boolean,
    isSpeaking: Boolean,
    studyNote: String,
    onToggleSpeak: () -> Unit,
    onToggleBookmark: () -> Unit,
    onEditNote: () -> Unit,
    onCopy: () -> Unit
) {
    var isExpanded by remember(forceExpanded) { mutableStateOf(forceExpanded) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded }
            .testTag("quran_verse_card_${verse.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (isExpanded) 0.55f else 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Meta Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = verse.citation,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = if (verse.revelationType == QuranRevelationType.MADANIYAH) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = verse.revelationType.label,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (verse.revelationType == QuranRevelationType.MADANIYAH) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleSpeak,
                        modifier = Modifier.testTag("quran_verse_tts_${verse.id}")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isSpeaking) "Hentikan audio kajian ${verse.citation}" else "Dengarkan kajian ${verse.citation}",
                            tint = if (isSpeaking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onEditNote,
                        modifier = Modifier.testTag("note_verse_${verse.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Catatan Kajian ${verse.citation}",
                            tint = if (studyNote.isNotBlank()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("bookmark_verse_${verse.id}")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Hapus Marka ${verse.citation}" else "Simpan Marka ${verse.citation}",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("copy_verse_${verse.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Salin ${verse.citation}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (studyNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Catatan Pribadi: $studyNote",
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            // Judul & Kategori
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = verse.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = verse.category.displayName,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // Teks Arab Lengkap (RTL)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = verse.arabicText,
                        fontSize = 18.sp,
                        lineHeight = 32.sp,
                        textAlign = TextAlign.Right,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }

            // Terjemahan Lengkap Indonesia
            Text(
                text = "\"${verse.translationId}\"",
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Detail Mendalam (Transliterasi, Asbabun Nuzul, Tafsir, Sumber Tambahan, Implementasi)
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Transliterasi Latin
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Transliterasi Latin",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = verse.transliteration,
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Asbabun Nuzul
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.30f))
                            .border(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(11.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HistoryEdu,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Asbabun Nuzul (Sebab Turunnya Ayat)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text(
                                text = verse.asbabunNuzul,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Penjelasan & Tafsir Fiqih Muamalah
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(11.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Tafsir & Penjelasan Fiqih Muamalah Terperinci",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = verse.detailedExplanation,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Sumber Tambahan & Takhrij
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Sumber Tambahan & Takhrij Pelengkap",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            verse.additionalSources.forEach { src ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(12.dp)
                                    )
                                    Text(
                                        text = src,
                                        fontSize = 10.5.sp,
                                        lineHeight = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Penerapan pada Aplikasi Amanah
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Penerapan: ${verse.financialApplication}",
                                fontSize = 10.5.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isExpanded) "Tutup kajian ayat" else "Lihat Asbabun Nuzul, Tafsir & Sumber Tambahan",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Tutup rincian ayat" else "Buka rincian ayat",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun copyVerseToClipboard(context: Context, verse: QuranFinanceVerse) {
    val text = buildString {
        appendLine("${verse.citation} — ${verse.title} (${verse.revelationType.label})")
        appendLine()
        appendLine(verse.arabicText)
        appendLine()
        appendLine("Transliterasi: ${verse.transliteration}")
        appendLine()
        appendLine("Terjemahan: \"${verse.translationId}\"")
        appendLine()
        appendLine("Asbabun Nuzul:")
        appendLine(verse.asbabunNuzul)
        appendLine()
        appendLine("Penjelasan & Tafsir:")
        appendLine(verse.detailedExplanation)
        appendLine()
        appendLine("Sumber Tambahan:")
        verse.additionalSources.forEach { appendLine("- $it") }
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(verse.citation, text))
    Toast.makeText(context, "${verse.citation} disalin lengkap", Toast.LENGTH_SHORT).show()
}
