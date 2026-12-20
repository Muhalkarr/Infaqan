package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.isTactical
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.infaq.AsnafCategory
import com.example.core.infaq.HijriVaultMonthTracker
import com.example.core.infaq.InfaqDistributionRecord
import com.example.core.state.AmanahLedgerViewModel
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.example.presentation.components.InfaqVaultReminderCard
import com.example.ui.theme.TacticalSubScreenHeader
import com.example.core.util.AmanahFormatters

private fun extractHijriMonthYear(hijriDateString: String): String {
    val trimmed = hijriDateString.trim()
    val firstSpace = trimmed.indexOf(' ')
    if (firstSpace <= 0) return trimmed
    val firstToken = trimmed.substring(0, firstSpace)
    return if (firstToken.all { it.isDigit() }) {
        trimmed.substring(firstSpace + 1).trim()
    } else {
        trimmed
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultDistributionHistoryScreen(
    viewModel: AmanahLedgerViewModel,
    onNavigateBack: () -> Unit,
    onOpenDrawer: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isTactical = state.themeMode.isTactical
    var selectedAsnafFilter by remember { mutableStateOf<AsnafCategory?>(null) }
    var selectedHijriMonthFilter by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showDisburseDialog by remember { mutableStateOf(false) }
    var preselectedBucketKey by remember { mutableStateOf<Int?>(null) }
    var editingRecord by remember { mutableStateOf<InfaqDistributionRecord?>(null) }
    var deletingRecord by remember { mutableStateOf<InfaqDistributionRecord?>(null) }

    val hijriMonthlyBuckets = remember(state.journalEntries, state.infaqDistributions) {
        HijriVaultMonthTracker.computeBuckets(
            journalEntries = state.journalEntries,
            distributions = state.infaqDistributions
        )
    }

    val hijriMonthOptions = remember(state.infaqDistributions) {
        state.infaqDistributions
            .map { extractHijriMonthYear(it.hijriDateString) }
            .filter { it.isNotBlank() }
            .distinct()
    }

    val filteredDistributions = state.infaqDistributions.filter { item ->
        val matchesAsnaf = selectedAsnafFilter == null || item.asnafCategory == selectedAsnafFilter
        val matchesHijriMonth = selectedHijriMonthFilter == null ||
            extractHijriMonthYear(item.hijriDateString).equals(selectedHijriMonthFilter, ignoreCase = true)
        val matchesQuery = searchQuery.isBlank() ||
            item.recipientName.contains(searchQuery, ignoreCase = true) ||
            item.programName.contains(searchQuery, ignoreCase = true) ||
            item.receiptNumber.contains(searchQuery, ignoreCase = true) ||
            item.hijriDateString.contains(searchQuery, ignoreCase = true)
        matchesAsnaf && matchesHijriMonth && matchesQuery
    }

    val totalDisbursed = state.infaqDistributions.sumOf { it.amount }
    val totalMustahiqCount = state.infaqDistributions.size

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (isTactical) {
                TacticalSubScreenHeader(
                    title = "Riwayat Penyaluran Vault",
                    subCode = "ZIS//VAULT-HIST",
                    onBack = onNavigateBack,
                    trailingActions = {
                        IconButton(
                            onClick = { showDisburseDialog = true },
                            modifier = Modifier.testTag("disburse_action_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolunteerActivism,
                                contentDescription = "Salurkan Infaq",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("vault_history_menu_sidebar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Buka Menu Sidebar",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            } else {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("vault_history_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = "Riwayat Penyaluran Vault",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Transparansi & Akuntabilitas Tabarru'",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showDisburseDialog = true },
                            modifier = Modifier.testTag("disburse_action_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolunteerActivism,
                                contentDescription = "Salurkan Infaq",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("vault_history_menu_sidebar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Buka Menu Sidebar",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // 1. Hero Vault Summary Card
            item {
                VaultDistributionSummaryCard(
                    vaultBalance = state.virtualInfaqVaultBalance,
                    totalDisbursed = totalDisbursed,
                    mustahiqCount = totalMustahiqCount,
                    onDisburseClick = { showDisburseDialog = true }
                )
            }

            // 1B. Scheduled Push Notification Reminder for Virtual Infaq Vault
            item {
                InfaqVaultReminderCard(
                    config = state.infaqVaultReminderConfig,
                    vaultBalance = state.virtualInfaqVaultBalance,
                    rules = state.rules,
                    onUpdateConfig = { viewModel.updateInfaqVaultReminderConfig(it) },
                    onSendTestNotification = {
                        viewModel.sendTestInfaqVaultNotification(context) { sent ->
                            Toast.makeText(
                                context,
                                if (sent) "Notifikasi pengingat Infaq Vault dikirim!"
                                else "Gagal mengirim notifikasi. Periksa izin notifikasi aplikasi.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }

            // 2. Search & Filter Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari mustahiq, lembaga, atau no. resi...", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            Text(
                                text = "Reset",
                                color = MaterialTheme.colorScheme.secondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("vault_history_search_input")
                )
            }

            // 3. Asnaf Category Filter Chips
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Filter Kategori Asnaf",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (selectedAsnafFilter != null) {
                            Text(
                                text = "Hapus Filter",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.clickable { selectedAsnafFilter = null }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            val isAll = selectedAsnafFilter == null
                            Surface(
                                shape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(20.dp),
                                color = if (isAll) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (isAll) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clickable { selectedAsnafFilter = null }
                            ) {
                                Text(
                                    text = "Semua (${state.infaqDistributions.size})",
                                    fontSize = 11.sp,
                                    fontWeight = if (isAll) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isAll) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        items(AsnafCategory.entries, key = { it.name }) { asnaf ->
                            val isSelected = selectedAsnafFilter == asnaf
                            val count = state.infaqDistributions.count { it.asnafCategory == asnaf }
                            Surface(
                                shape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(20.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clickable { selectedAsnafFilter = asnaf }
                            ) {
                                Text(
                                    text = "${asnaf.displayName} ($count)",
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (hijriMonthOptions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Filter Bulan Hijriyah",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (selectedHijriMonthFilter != null) {
                                Text(
                                    text = "Semua Bulan",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.clickable { selectedHijriMonthFilter = null }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                val isAll = selectedHijriMonthFilter == null
                                Surface(
                                    shape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(20.dp),
                                    color = if (isAll) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (isAll) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .clickable { selectedHijriMonthFilter = null }
                                        .testTag("hijri_month_filter_all")
                                ) {
                                    Text(
                                        text = "Semua Bulan",
                                        fontSize = 11.sp,
                                        fontWeight = if (isAll) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isAll) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            items(hijriMonthOptions, key = { it }) { monthLabel ->
                                val isSelected = selectedHijriMonthFilter.equals(monthLabel, ignoreCase = true)
                                val count = state.infaqDistributions.count {
                                    extractHijriMonthYear(it.hijriDateString).equals(monthLabel, ignoreCase = true)
                                }
                                Surface(
                                    shape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(20.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .clickable { selectedHijriMonthFilter = monthLabel }
                                        .testTag("hijri_month_filter_${monthLabel.lowercase().replace(" ", "_")}")
                                ) {
                                    Text(
                                        text = "$monthLabel ($count)",
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (hijriMonthlyBuckets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pelacakan Sisa Vault Per Bulan Hijriyah",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val unsettledCount = hijriMonthlyBuckets.count { it.remainingAmount > 0.5 }
                            Text(
                                text = if (unsettledCount > 0) "$unsettledCount belum lunas" else "Semua lunas",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (unsettledCount > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("vault_monthly_buckets_row")
                        ) {
                            items(hijriMonthlyBuckets, key = { it.periodKey }) { bucket ->
                                val accentColor = if (bucket.isSettled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                Surface(
                                    shape = if (isTactical) CutCornerShape(6.dp) else RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        accentColor.copy(alpha = if (bucket.isSettled) 0.45f else 0.7f)
                                    ),
                                    modifier = Modifier
                                        .width(172.dp)
                                        .clickable {
                                            selectedHijriMonthFilter = null
                                            preselectedBucketKey = bucket.periodKey
                                            showDisburseDialog = true
                                        }
                                        .testTag("vault_month_bucket_${bucket.hijriYear}_${bucket.hijriMonth}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = bucket.shortLabel,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                color = accentColor.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = if (bucket.isSettled) "LUNAS" else "SISA",
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentColor,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (bucket.isSettled) {
                                                "Tuntas • Rp ${formatRupiah(bucket.disbursedAmount)}"
                                            } else {
                                                "Sisa: Rp ${formatRupiah(bucket.remainingAmount)}"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor
                                        )
                                        Text(
                                            text = "Masuk Rp ${formatRupiah(bucket.allocatedAmount)} • Keluar Rp ${formatRupiah(bucket.disbursedAmount)}",
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        LinearProgressIndicator(
                                            progress = { bucket.progressFraction },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp),
                                            color = accentColor,
                                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Section Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daftar Penyaluran (${filteredDistributions.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Terverifikasi Sesuai Syariat",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 5. Distribution Items List
            if (filteredDistributions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.VolunteerActivism,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Belum ada riwayat penyaluran infaq",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Salurkan dana yang telah terkumpul di Virtual Infaq Vault kepada mustahiq yang berhak.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredDistributions,
                    key = { it.id },
                    contentType = { "infaq_distribution" }
                ) { record ->
                    InfaqDistributionCard(
                        record = record,
                        onEditClick = { editingRecord = record },
                        onDeleteClick = { deletingRecord = record }
                    )
                }
            }

            // 6. Hadith / Sharia Transparency Wisdom Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Amanah Penyaluran Hak Mustahiq",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "\"Sesungguhnya zakat itu hanyalah untuk orang-orang fakir, orang miskin, amil zakat, yang dilunakkan hatinya (mualaf), untuk (memerdekakan) hamba sahaya, untuk (membebaskan) orang yang berutang, untuk jalan Allah dan untuk orang yang sedang dalam perjalanan.\" (QS. At-Taubah: 60)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showDisburseDialog) {
        DisburseInfaqDialog(
            vaultBalance = state.virtualInfaqVaultBalance,
            wallets = state.wallets,
            getWalletBalance = { state.getWalletBalance(it) },
            journalEntries = state.journalEntries,
            infaqDistributions = state.infaqDistributions,
            initialSelectedBucketKey = preselectedBucketKey,
            hijriOffsetDays = state.selectedHijriOffset,
            isTactical = isTactical,
            onDismiss = {
                showDisburseDialog = false
                preselectedBucketKey = null
            },
            onConfirmWithDetails = { amount, recipient, asnaf, sourceAcc, program, notes, distDate, hijriDate ->
                viewModel.disburseInfaqWithDetails(
                    amount = amount,
                    fromAccountId = sourceAcc,
                    recipientName = recipient,
                    asnafCategory = asnaf,
                    programName = program,
                    notes = notes,
                    date = distDate,
                    explicitHijriDate = hijriDate
                )
                showDisburseDialog = false
                preselectedBucketKey = null
            }
        )
    }

    editingRecord?.let { targetRecord ->
        DisburseInfaqDialog(
            vaultBalance = state.virtualInfaqVaultBalance,
            wallets = state.wallets,
            getWalletBalance = { state.getWalletBalance(it) },
            existingRecord = targetRecord,
            journalEntries = state.journalEntries,
            infaqDistributions = state.infaqDistributions,
            hijriOffsetDays = state.selectedHijriOffset,
            isTactical = isTactical,
            onDismiss = { editingRecord = null },
            onConfirmWithDetails = { amount, recipient, asnaf, sourceAcc, program, notes, distDate, hijriDate ->
                viewModel.updateInfaqDistributionRecord(
                    recordId = targetRecord.id,
                    amount = amount,
                    fromAccountId = sourceAcc,
                    recipientName = recipient,
                    asnafCategory = asnaf,
                    programName = program,
                    notes = notes,
                    distributionDate = distDate,
                    explicitHijriDate = hijriDate
                )
                editingRecord = null
            }
        )
    }

    deletingRecord?.let { targetRecord ->
        AlertDialog(
            onDismissRequest = { deletingRecord = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Konfirmasi Hapus Penyaluran",
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "Hapus Catatan Penyaluran?",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Penyaluran kepada '${targetRecord.recipientName}' (${targetRecord.hijriDateString}) sebesar Rp ${formatRupiah(targetRecord.amount)} akan dihapus. Saldo dompet dan Virtual Infaq Vault akan dipulihkan otomatis.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteInfaqDistributionRecord(targetRecord.id)
                        deletingRecord = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("confirm_delete_distribution_button")
                ) {
                    Text("Ya, Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingRecord = null },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cancel_delete_distribution_button")
                ) {
                    Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            modifier = Modifier.testTag("confirm_delete_distribution_dialog")
        )
    }
}

@Composable
fun VaultDistributionSummaryCard(
    vaultBalance: Double,
    totalDisbursed: Double,
    mustahiqCount: Int,
    onDisburseClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceVariant)
                )
            )
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VolunteerActivism,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "VIRTUAL INFAQ VAULT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        letterSpacing = 0.8.sp
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "$mustahiqCount Mustahiq Terbantu",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Saldo Vault Tersedia",
                        fontSize = 11.sp,
                        
                    )
                    Text(
                        text = "Rp ${formatRupiah(vaultBalance)}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Total Telah Disalurkan",
                        fontSize = 11.sp,
                        
                    )
                    Text(
                        text = "Rp ${formatRupiah(totalDisbursed)}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onDisburseClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("vault_summary_disburse_button")
            ) {
                Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tunaikan Amanah Penyaluran", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun InfaqDistributionCard(
    record: InfaqDistributionRecord,
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {}
) {
    val formattedDate = AmanahFormatters.formatDateLong(record.distributionDate)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("distribution_card_${record.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top Row: Recipient and Amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(record.asnafCategory.badgeColorHex).copy(alpha = 0.15f))
                            .border(1.dp, Color(record.asnafCategory.badgeColorHex).copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color(record.asnafCategory.badgeColorHex),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = record.recipientName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = record.programName,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Rp ${formatRupiah(record.amount)}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Surface(
                        color = Color(record.asnafCategory.badgeColorHex).copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = record.asnafCategory.displayName,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(record.asnafCategory.badgeColorHex),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (record.notes.contains("Sedekah Ekstra") || record.programName.contains("Sedekah Ekstra")) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Sedekah Ekstra",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Details row: Date, Hijri Date, Receipt Number
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = formattedDate,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = record.hijriDateString,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = record.receiptNumber.ifBlank { "VERIFIED" },
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (record.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Catatan: ${record.notes}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("edit_distribution_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Penyaluran ${record.recipientName}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Edit / Ubah Tanggal",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("delete_distribution_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Hapus Penyaluran ${record.recipientName}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Hapus",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
