package com.example.presentation.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AccountTree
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.example.core.grounding.HadithAuthenticityGrade
import com.example.core.grounding.HadithFinanceCategory
import com.example.core.grounding.HadithFinanceDatabase
import com.example.core.grounding.HadithFinanceEntry
import com.example.core.grounding.rememberStudyTtsController

/**
 * Tab khusus Hadits Nabawi terkait keuangan & muamalah yang terpisah dari
 * Ensiklopedia Fatwa maupun Tab Al-Qur'an, lengkap dengan rantai sanad,
 * matan Arab, transliterasi, terjemahan penuh, Asbabul Wurud, serta syarah fiqih.
 */
@Composable
fun HadithFinanceTab() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val ttsController = rememberStudyTtsController()
    val allHadiths = remember { HadithFinanceDatabase.allHadiths }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<HadithFinanceCategory?>(null) }
    var selectedGradeFilter by remember { mutableStateOf<String>("SEMUA") }
    var savedOnly by remember { mutableStateOf(false) }
    var expandAll by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf(FiqhBookmarkStore.loadBookmarks(context)) }
    var notes by remember { mutableStateOf(FiqhBookmarkStore.loadNotes(context)) }
    var editingNoteEntry by remember { mutableStateOf<HadithFinanceEntry?>(null) }

    if (editingNoteEntry != null) {
        val target = editingNoteEntry!!
        FiqhStudyNoteDialog(
            title = "${target.title} (${target.citation})",
            initialNote = notes[target.id].orEmpty(),
            onDismiss = { editingNoteEntry = null },
            onSave = { updatedNote ->
                notes = FiqhBookmarkStore.saveNote(context, target.id, updatedNote)
                editingNoteEntry = null
                Toast.makeText(context, "Catatan hadits disimpan", Toast.LENGTH_SHORT).show()
            }
        )
    }

    val filteredHadiths = remember(allHadiths, searchQuery, selectedCategory, selectedGradeFilter, savedOnly, bookmarks, notes) {
        val q = searchQuery.trim().lowercase()
        allHadiths.filter { h ->
            val matchCat = selectedCategory == null || h.category == selectedCategory
            val matchSaved = !savedOnly || h.id in bookmarks || notes.containsKey(h.id)
            val matchGrade = when (selectedGradeFilter) {
                "MUTTAFAQ" -> h.grade == HadithAuthenticityGrade.MUTTAFAQ_ALAIH
                "BUKHARI" -> h.collection.contains("Bukhari", ignoreCase = true)
                "MUSLIM" -> h.collection.contains("Muslim", ignoreCase = true)
                "SUNAN" -> !h.collection.contains("Bukhari", ignoreCase = true) &&
                    !h.collection.contains("Muslim", ignoreCase = true)
                else -> true
            }
            val matchQuery = q.isEmpty() ||
                h.title.lowercase().contains(q) ||
                h.citation.lowercase().contains(q) ||
                h.companionNarrator.lowercase().contains(q) ||
                h.sanadChain.lowercase().contains(q) ||
                h.translationId.lowercase().contains(q) ||
                h.asbabulWurud.lowercase().contains(q) ||
                h.detailedExplanation.lowercase().contains(q) ||
                h.tags.any { it.lowercase().contains(q) } ||
                h.additionalSources.any { it.lowercase().contains(q) } ||
                (notes[h.id]?.lowercase()?.contains(q) == true)
            matchCat && matchSaved && matchGrade && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("hadith_finance_list"),
        contentPadding = PaddingValues(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Ringkasan Koleksi Hadits
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Koleksi Hadits Keuangan",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sunnah & Hadits Shahih Muamalah",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Rujukan terpisah lengkap dengan sanad, matan Arab, Asbabul Wurud & syarah",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HadithStatChip(
                            label = "Hadits",
                            value = "${allHadiths.size}",
                            modifier = Modifier.weight(1f)
                        )
                        HadithStatChip(
                            label = "Kitab",
                            value = "${HadithFinanceDatabase.totalCollectionsCount}",
                            modifier = Modifier.weight(1f)
                        )
                        HadithStatChip(
                            label = "Muttafaq",
                            value = "${HadithFinanceDatabase.muttafaqAlaihCount}",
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
                        "Cari hadits, sahabat, sanad, asbabul wurud, riba, zakat...",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Cari Hadits", tint = MaterialTheme.colorScheme.secondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("hadith_clear_search_button")
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.secondary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hadith_search_input")
            )
        }

        // Filter Kategori Muamalah
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null && !savedOnly,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedCategory = null
                            savedOnly = false
                        },
                        label = { Text("Semua (${allHadiths.size})", fontSize = 11.sp) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("hadith_cat_all")
                    )
                }
                item {
                    FilterChip(
                        selected = savedOnly,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            savedOnly = !savedOnly
                        },
                        leadingIcon = {
                            Icon(
                                if (savedOnly) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Tersimpan", fontSize = 11.sp) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("hadith_filter_saved")
                    )
                }
                items(HadithFinanceCategory.entries) { cat ->
                    val count = allHadiths.count { it.category == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedCategory = if (selectedCategory == cat) null else cat
                        },
                        label = { Text("${cat.shortName} ($count)", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("hadith_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }

        // Filter Kitab / Derajat + Tombol Buka Semua
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val gradeOptions = listOf(
                        "SEMUA" to "Semua Kitab",
                        "MUTTAFAQ" to "Muttafaq 'Alaih",
                        "BUKHARI" to "Bukhari",
                        "MUSLIM" to "Muslim",
                        "SUNAN" to "Sunan"
                    )
                    items(gradeOptions) { (key, label) ->
                        FilterChip(
                            selected = selectedGradeFilter == key,
                            onClick = { selectedGradeFilter = key },
                            label = { Text(label, fontSize = 10.5.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("hadith_grade_${key.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = { expandAll = !expandAll },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("hadith_toggle_expand_all")
                ) {
                    Text(if (expandAll) "Ringkas" else "Uraikan", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            Text(
                text = "Menampilkan ${filteredHadiths.size} dari ${allHadiths.size} hadits terverifikasi",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (filteredHadiths.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Tidak ada hadits yang sesuai filter.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Ubah kata kunci pencarian atau reset filter kategori dan kitab.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredHadiths, key = { it.id }) { entry ->
                HadithFinanceCard(
                    entry = entry,
                    forceExpanded = expandAll,
                    isBookmarked = entry.id in bookmarks,
                    isSpeaking = ttsController.activeItemId == entry.id,
                    noteText = notes[entry.id].orEmpty(),
                    onToggleSpeak = {
                        ttsController.toggleSpeak(
                            itemId = entry.id,
                            text = "${entry.title}, ${entry.citation}. Terjemahan: ${entry.translationId}. Syarah: ${entry.detailedExplanation}"
                        )
                    },
                    onToggleBookmark = {
                        bookmarks = FiqhBookmarkStore.toggleBookmark(context, entry.id)
                    },
                    onEditNote = { editingNoteEntry = entry },
                    onCopy = {
                        copyHadithToClipboard(context, entry)
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun HadithStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HadithFinanceCard(
    entry: HadithFinanceEntry,
    forceExpanded: Boolean,
    isBookmarked: Boolean,
    isSpeaking: Boolean,
    noteText: String,
    onToggleSpeak: () -> Unit,
    onToggleBookmark: () -> Unit,
    onEditNote: () -> Unit,
    onCopy: () -> Unit
) {
    var localExpanded by remember(entry.id) { mutableStateOf(false) }
    val isExpanded = forceExpanded || localExpanded

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hadith_card_${entry.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { localExpanded = !localExpanded }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Baris Lencana Derajat & Kitab
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = entry.grade.badgeShort,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Text(
                    text = entry.category.shortName,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Judul & Rujukan
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 19.sp
                )
                Text(
                    text = "${entry.citation} • Sahabat: ${entry.companionNarrator}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Matan Arab (RTL)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = entry.arabicText,
                        fontSize = 18.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Transliterasi & Terjemahan Lengkap
            Text(
                text = entry.transliteration,
                fontSize = 11.sp,
                fontStyle = FontStyle.Italic,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "\"${entry.translationId}\"",
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (noteText.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Catatan Saya: $noteText",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(9.dp)
                    )
                }
            }

            // Baris Aksi (Catatan + Bookmark + Salin + Buka Penjelasan)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isExpanded) "Tutup Sanad & Syarah" else "Sanad & Syarah",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleSpeak,
                        modifier = Modifier.testTag("hadith_tts_${entry.id}")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isSpeaking) "Hentikan audio kajian hadits" else "Dengarkan kajian hadits",
                            tint = if (isSpeaking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onEditNote,
                        modifier = Modifier.testTag("hadith_note_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Catatan belajar hadits",
                            tint = if (noteText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("hadith_bookmark_${entry.id}")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Simpan hadits",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("hadith_copy_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Salin hadits ${entry.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Rantai Sanad
                    HadithDetailBox(
                        icon = Icons.Default.AccountTree,
                        title = "Rantai Sanad & Jalur Periwayatan",
                        body = entry.sanadChain,
                        accentPrimary = true
                    )

                    // Asbabul Wurud
                    HadithDetailBox(
                        icon = Icons.Default.HistoryEdu,
                        title = "Asbabul Wurud (Latar Belakang Sabda)",
                        body = entry.asbabulWurud,
                        accentPrimary = false
                    )

                    // Syarah & Penjelasan Fiqh Terperinci
                    HadithDetailBox(
                        icon = Icons.Default.Lightbulb,
                        title = "Syarah & Penjelasan Fiqih Terperinci",
                        body = entry.detailedExplanation,
                        accentPrimary = true
                    )

                    // Penerapan di Amanah Ledger
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Penerapan Praktis di Amanah Ledger",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = entry.financialApplication,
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
                            entry.additionalSources.forEach { src ->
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
                }
            }
        }
    }
}

@Composable
private fun HadithDetailBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    accentPrimary: Boolean
) {
    val containerColor = if (accentPrimary) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
    }
    val tint = if (accentPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
            }
            Text(
                text = body,
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun copyHadithToClipboard(context: Context, entry: HadithFinanceEntry) {
    val text = buildString {
        appendLine("${entry.title} — ${entry.citation} [${entry.grade.label}]")
        appendLine("Sahabat: ${entry.companionNarrator}")
        appendLine()
        appendLine(entry.arabicText)
        appendLine()
        appendLine(entry.transliteration)
        appendLine()
        appendLine("\"${entry.translationId}\"")
        appendLine()
        appendLine("Rantai Sanad: ${entry.sanadChain}")
        appendLine("Asbabul Wurud: ${entry.asbabulWurud}")
        appendLine("Syarah: ${entry.detailedExplanation}")
        appendLine("Sumber Tambahan:")
        entry.additionalSources.forEach { appendLine("- $it") }
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("hadith_${entry.id}", text))
    Toast.makeText(context, "Hadits ${entry.citation} disalin lengkap", Toast.LENGTH_SHORT).show()
}
