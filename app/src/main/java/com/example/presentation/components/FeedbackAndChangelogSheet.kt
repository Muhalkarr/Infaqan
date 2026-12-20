package com.example.presentation.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.changelog.ChangelogRegistry
import com.example.core.feedback.FeedbackComposerDraft
import com.example.core.feedback.FeedbackRepository
import com.example.core.feedback.FeedbackStatus
import com.example.core.feedback.FeedbackType
import com.example.core.feedback.UserFeedback
import com.example.core.version.ReleaseNotesRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackAndChangelogSheet(
    onDismissRequest: () -> Unit,
    initialTab: Int = 0
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(initialTab) }

    // Lifted form state so switching tabs or accidental swipe-down never wipes user input
    var selectedType by remember { mutableStateOf(FeedbackType.FEATURE_SUGGESTION) }
    var rating by remember { mutableIntStateOf(5) }
    var messageText by remember { mutableStateOf("") }
    var contactText by remember { mutableStateOf("") }
    var editingFeedback by remember { mutableStateOf<UserFeedback?>(null) }
    var isDraftInitialized by remember { mutableStateOf(false) }

    var showUnsavedCloseDialog by remember { mutableStateOf(false) }
    val hasUnsavedInput = messageText.isNotBlank() || contactText.isNotBlank()

    LaunchedEffect(Unit) {
        val loadedHistory = FeedbackRepository.loadAll(context)
        val savedDraft = FeedbackRepository.loadComposerDraft(context)
        if (savedDraft != null) {
            selectedType = savedDraft.type
            rating = savedDraft.rating
            messageText = savedDraft.message
            contactText = savedDraft.contact
            editingFeedback = savedDraft.editingFeedbackId?.let { id ->
                loadedHistory.firstOrNull { it.id == id }
            }
        }
        isDraftInitialized = true
    }

    // Automatically persist draft changes so reopening restores unfinished input
    LaunchedEffect(isDraftInitialized, selectedType, rating, messageText, contactText, editingFeedback) {
        if (!isDraftInitialized) return@LaunchedEffect
        val draft = FeedbackComposerDraft(
            type = selectedType,
            rating = rating,
            message = messageText,
            contact = contactText,
            editingFeedbackId = editingFeedback?.id
        )
        if (draft.hasContent) {
            FeedbackRepository.saveComposerDraft(context, draft)
        } else {
            FeedbackRepository.clearComposerDraft(context)
        }
    }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { targetValue ->
            if (targetValue == SheetValue.Hidden && hasUnsavedInput) {
                showUnsavedCloseDialog = true
                false
            } else {
                true
            }
        }
    )

    val attemptDismiss = {
        if (hasUnsavedInput) {
            showUnsavedCloseDialog = true
        } else {
            onDismissRequest()
        }
    }

    BackHandler(enabled = hasUnsavedInput && !showUnsavedCloseDialog) {
        showUnsavedCloseDialog = true
    }

    if (showUnsavedCloseDialog) {
        UnsavedInputDiscardDialog(
            title = "Masukan Belum Terkirim",
            message = "Teks masukan Anda sudah diamankan sebagai draf sementara agar tidak terhapus saat tidak sengaja tergeser. Pilih tindakan Anda:",
            continueLabel = "Lanjut Menulis",
            saveDraftLabel = "Tutup (Simpan Draf)",
            discardLabel = "Buang Teks & Tutup",
            onContinue = { showUnsavedCloseDialog = false },
            onSaveDraftAndClose = {
                FeedbackRepository.saveComposerDraft(
                    context,
                    FeedbackComposerDraft(
                        type = selectedType,
                        rating = rating,
                        message = messageText,
                        contact = contactText,
                        editingFeedbackId = editingFeedback?.id
                    )
                )
                Toast.makeText(
                    context,
                    "Draf tersimpan otomatis dan siap dilanjutkan saat dibuka kembali.",
                    Toast.LENGTH_SHORT
                ).show()
                showUnsavedCloseDialog = false
                onDismissRequest()
            },
            onDiscard = {
                FeedbackRepository.clearComposerDraft(context)
                messageText = ""
                contactText = ""
                rating = 5
                selectedType = FeedbackType.FEATURE_SUGGESTION
                editingFeedback = null
                showUnsavedCloseDialog = false
                onDismissRequest()
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = attemptDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !hasUnsavedInput),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("feedback_and_changelog_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pusat Masukan & Catatan Rilis",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Pengembang: Muhalkarr • Amanah Ledger v${com.example.BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = attemptDismiss,
                    modifier = Modifier.testTag("close_feedback_sheet_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Navigation Tabs
            val tabs = listOf(
                "Kirim Masukan",
                "Riwayat Anda",
                "Changelog (v0-v${com.example.BuildConfig.VERSION_NAME})"
            )

            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tab Content
            when (selectedTab) {
                0 -> SendFeedbackTabContent(
                    modifier = Modifier.weight(1f, fill = false),
                    selectedType = selectedType,
                    onTypeChange = { selectedType = it },
                    rating = rating,
                    onRatingChange = { rating = it },
                    messageText = messageText,
                    onMessageChange = { messageText = it },
                    contactText = contactText,
                    onContactChange = { contactText = it },
                    editingFeedback = editingFeedback,
                    onClearForm = {
                        editingFeedback = null
                        messageText = ""
                        contactText = ""
                        rating = 5
                        selectedType = FeedbackType.FEATURE_SUGGESTION
                        FeedbackRepository.clearComposerDraft(context)
                    },
                    onFeedbackSubmitted = {
                        editingFeedback = null
                        messageText = ""
                        contactText = ""
                        rating = 5
                        selectedType = FeedbackType.FEATURE_SUGGESTION
                        FeedbackRepository.clearComposerDraft(context)
                        selectedTab = 1 // Switch to history tab
                    }
                )
                1 -> FeedbackHistoryTabContent(
                    onEditFeedback = { feedback ->
                        editingFeedback = feedback
                        selectedType = feedback.type
                        rating = feedback.rating
                        messageText = feedback.message
                        contactText = feedback.contact ?: ""
                        selectedTab = 0 // Switch to Send / Edit tab
                    }
                )
                2 -> ChangelogTabContent()
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun SendFeedbackTabContent(
    modifier: Modifier = Modifier,
    selectedType: FeedbackType,
    onTypeChange: (FeedbackType) -> Unit,
    rating: Int,
    onRatingChange: (Int) -> Unit,
    messageText: String,
    onMessageChange: (String) -> Unit,
    contactText: String,
    onContactChange: (String) -> Unit,
    editingFeedback: UserFeedback? = null,
    onClearForm: () -> Unit = {},
    onFeedbackSubmitted: () -> Unit
) {
    val context = LocalContext.current
    val hasDraftText = messageText.isNotBlank() || contactText.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp)
    ) {
        // Banner if in editing / revising mode
        AnimatedVisibility(visible = editingFeedback != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (editingFeedback?.status == FeedbackStatus.DRAFT)
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                    else
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editingFeedback?.status == FeedbackStatus.DRAFT)
                                "Mode Edit Draf Masukan"
                            else
                                "Mode Ubah & Kirim Ulang Masukan",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (editingFeedback?.status == FeedbackStatus.DRAFT)
                                "Draf disimpan: ${editingFeedback?.formattedUpdatedDate()}"
                            else
                                "Terkirim sebelumnya via ${editingFeedback?.channelSent} (Revisi #${(editingFeedback?.revisionCount ?: 0) + 1})",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onClearForm,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text("Batal", fontSize = 11.sp)
                    }
                }
            }
        }

        // Auto-saved protection indicator when text exists
        AnimatedVisibility(visible = hasDraftText) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Draf otomatis diamankan dari swipe tidak sengaja",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    TextButton(
                        onClick = onClearForm,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_feedback_draft_button")
                    ) {
                        Text("Bersihkan", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        Text(
            text = "Kategori Masukan:",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeedbackType.values().forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { onTypeChange(type) },
                    label = { Text(type.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Rating Stars
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Tingkat Kepuasan:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row {
                for (star in 1..5) {
                    IconButton(
                        onClick = { onRatingChange(star) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (star <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Bintang $star",
                            tint = if (star <= rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Message Input
        OutlinedTextField(
            value = messageText,
            onValueChange = onMessageChange,
            label = { Text(if (editingFeedback != null) "Perbaiki isi masukan Anda..." else "Tuliskan masukan, ide, atau saran Anda...") },
            placeholder = { Text("Contoh: Mohon tambahkan ekspor Excel atau fitur pengingat...") },
            minLines = 4,
            maxLines = 6,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("feedback_message_input"),
            shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Optional Contact
        OutlinedTextField(
            value = contactText,
            onValueChange = onContactChange,
            label = { Text("Nama atau Nomor Kontak (Opsional)") },
            placeholder = { Text("Nama Anda atau email/nomor WA") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("feedback_contact_input"),
            shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Action Buttons: Send via WhatsApp & Email
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (messageText.isBlank()) {
                        Toast.makeText(context, "Mohon tuliskan isi masukan Anda", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val feedback = if (editingFeedback != null) {
                        editingFeedback.copy(
                            type = selectedType,
                            rating = rating,
                            message = messageText.trim(),
                            contact = contactText.trim().ifBlank { null },
                            channelSent = "WhatsApp",
                            status = FeedbackStatus.SENT,
                            updatedAt = System.currentTimeMillis(),
                            revisionCount = if (editingFeedback.status == FeedbackStatus.SENT) editingFeedback.revisionCount + 1 else editingFeedback.revisionCount
                        )
                    } else {
                        UserFeedback(
                            type = selectedType,
                            rating = rating,
                            message = messageText.trim(),
                            contact = contactText.trim().ifBlank { null }
                        )
                    }
                    val ok = FeedbackRepository.sendViaWhatsApp(context, feedback)
                    if (ok) {
                        Toast.makeText(
                            context,
                            if (editingFeedback != null && editingFeedback.status == FeedbackStatus.SENT)
                                "Perubahan masukan berhasil dikirim ulang via WhatsApp"
                            else
                                "Masukan disimpan dan diteruskan ke WhatsApp",
                            Toast.LENGTH_SHORT
                        ).show()
                        onFeedbackSubmitted()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("send_feedback_whatsapp_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (editingFeedback != null && editingFeedback.status == FeedbackStatus.SENT) "Kirim Ulang WA" else "Kirim WA",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = {
                    if (messageText.isBlank()) {
                        Toast.makeText(context, "Mohon tuliskan isi masukan Anda", Toast.LENGTH_SHORT).show()
                        return@OutlinedButton
                    }
                    val feedback = if (editingFeedback != null) {
                        editingFeedback.copy(
                            type = selectedType,
                            rating = rating,
                            message = messageText.trim(),
                            contact = contactText.trim().ifBlank { null },
                            channelSent = "Email",
                            status = FeedbackStatus.SENT,
                            updatedAt = System.currentTimeMillis(),
                            revisionCount = if (editingFeedback.status == FeedbackStatus.SENT) editingFeedback.revisionCount + 1 else editingFeedback.revisionCount
                        )
                    } else {
                        UserFeedback(
                            type = selectedType,
                            rating = rating,
                            message = messageText.trim(),
                            contact = contactText.trim().ifBlank { null }
                        )
                    }
                    val ok = FeedbackRepository.sendViaEmail(context, feedback)
                    if (ok) {
                        Toast.makeText(
                            context,
                            if (editingFeedback != null && editingFeedback.status == FeedbackStatus.SENT)
                                "Perubahan masukan berhasil dikirim ulang via Email"
                            else
                                "Masukan disimpan dan diteruskan ke Email",
                            Toast.LENGTH_SHORT
                        ).show()
                        onFeedbackSubmitted()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("send_feedback_email_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (editingFeedback != null && editingFeedback.status == FeedbackStatus.SENT) "Kirim Ulang Email" else "Kirim Email",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Save Draft Button
        OutlinedButton(
            onClick = {
                if (messageText.isBlank()) {
                    Toast.makeText(context, "Mohon tuliskan isi masukan terlebih dahulu", Toast.LENGTH_SHORT).show()
                    return@OutlinedButton
                }
                val feedback = if (editingFeedback != null && editingFeedback.status == FeedbackStatus.DRAFT) {
                    editingFeedback.copy(
                        type = selectedType,
                        rating = rating,
                        message = messageText.trim(),
                        contact = contactText.trim().ifBlank { null },
                        status = FeedbackStatus.DRAFT,
                        channelSent = "Draf",
                        updatedAt = System.currentTimeMillis()
                    )
                } else {
                    UserFeedback(
                        type = selectedType,
                        rating = rating,
                        message = messageText.trim(),
                        contact = contactText.trim().ifBlank { null },
                        channelSent = "Draf",
                        status = FeedbackStatus.DRAFT,
                        updatedAt = System.currentTimeMillis()
                    )
                }
                FeedbackRepository.save(context, feedback)
                Toast.makeText(context, "Draf masukan berhasil disimpan di riwayat! Anda dapat merevisinya kapan saja.", Toast.LENGTH_SHORT).show()
                onFeedbackSubmitted()
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_feedback_draft_button"),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.Feedback, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (editingFeedback != null && editingFeedback.status == FeedbackStatus.DRAFT)
                    "Simpan Perubahan Draf"
                else
                    "Simpan ke Riwayat Draf",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun FeedbackHistoryTabContent(
    onEditFeedback: (UserFeedback) -> Unit = {}
) {
    val context = LocalContext.current
    val feedbacks by FeedbackRepository.feedbacksState.collectAsStateWithLifecycle()
    var selectedFilter by remember { mutableStateOf("SEMUA") } // "SEMUA", "DRAFT", "SENT"

    val draftCount = remember(feedbacks) { feedbacks.count { it.status == FeedbackStatus.DRAFT } }
    val sentCount = remember(feedbacks) { feedbacks.count { it.status == FeedbackStatus.SENT } }

    val filteredFeedbacks = remember(feedbacks, selectedFilter) {
        when (selectedFilter) {
            "DRAFT" -> feedbacks.filter { it.status == FeedbackStatus.DRAFT }
            "SENT" -> feedbacks.filter { it.status == FeedbackStatus.SENT }
            else -> feedbacks
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Filter Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedFilter == "SEMUA",
                onClick = { selectedFilter = "SEMUA" },
                label = { Text("Semua (${feedbacks.size})", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                shape = RoundedCornerShape(8.dp)
            )
            FilterChip(
                selected = selectedFilter == "DRAFT",
                onClick = { selectedFilter = "DRAFT" },
                label = { Text("Draf (${draftCount})", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                shape = RoundedCornerShape(8.dp)
            )
            FilterChip(
                selected = selectedFilter == "SENT",
                onClick = { selectedFilter = "SENT" },
                label = { Text("Terkirim (${sentCount})", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                shape = RoundedCornerShape(8.dp)
            )
        }

        if (filteredFeedbacks.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (selectedFilter == "DRAFT") "Belum Ada Draf Masukan"
                        else if (selectedFilter == "SENT") "Belum Ada Masukan Terkirim"
                        else "Belum Ada Masukan Tersimpan",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (selectedFilter == "DRAFT")
                            "Gunakan tombol 'Simpan ke Riwayat Draf' pada form untuk menyimpan ide Anda."
                        else
                            "Masukan yang Anda kirimkan atau simpan akan tercatat rapi di sini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredFeedbacks, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.status == FeedbackStatus.DRAFT)
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)
                            else
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ),
                        border = if (item.status == FeedbackStatus.DRAFT)
                            BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
                        else null
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = item.type.label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (item.status == FeedbackStatus.DRAFT)
                                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                                                else
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (item.status == FeedbackStatus.DRAFT) "DRAF" else "TERKIRIM",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (item.status == FeedbackStatus.DRAFT)
                                                MaterialTheme.colorScheme.tertiary
                                            else
                                                MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (item.revisionCount > 0) {
                                        Text(
                                            text = "Revisi #${item.revisionCount}",
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { FeedbackRepository.delete(context, item.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Hapus Masukan",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "★".repeat(item.rating) + "☆".repeat(5 - item.rating),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "\"${item.message}\"",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (item.status == FeedbackStatus.DRAFT)
                                        "Tersimpan: ${item.formattedUpdatedDate()}"
                                    else
                                        "Kanal: ${item.channelSent} • ${item.formattedDate()}",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )

                                OutlinedButton(
                                    onClick = { onEditFeedback(item) },
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = if (item.status == FeedbackStatus.DRAFT) "Edit Draf" else "Kirim Ulang / Ubah",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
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
fun ChangelogTabContent() {
    val context = LocalContext.current
    val versions = remember(context) { ChangelogRegistry.loadSyncedVersions(context) }
    val rawNotes = remember(context) { ReleaseNotesRepository.loadFromAssets(context) }
    val commitSummaryByVersion = remember(rawNotes) {
        rawNotes.associate { note ->
            val key = if (note.version.startsWith("v", ignoreCase = true)) note.version else "v${note.version}"
            key to note.commitSummary
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Garis Waktu Rilis (${versions.size} Versi)",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            versions.firstOrNull()?.let { latest ->
                Text(
                    text = "Terbaru: ${latest.version}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 480.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(versions, key = { it.version }) { item ->
                val commitSummary = commitSummaryByVersion[item.version].orEmpty()
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = if (item.isLatest) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                    colors = CardDefaults.cardColors(
                        containerColor = if (item.isLatest)
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        else
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (item.isLatest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                        )
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = item.version,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.tag,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (item.isLatest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text(
                                text = item.releaseDate,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (commitSummary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = commitSummary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            item.highlights.forEach { hl ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (item.isLatest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = hl,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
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
