package com.example.presentation.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.qardh.QardhInstallment
import com.example.core.qardh.QardhRecord
import com.example.core.qardh.QardhStatus
import com.example.core.qardh.QardhType
import com.example.core.state.AmanahLedgerViewModel
import com.example.core.util.AmanahFormatters
import com.example.presentation.components.DalilCrossLinkDialog
import java.text.NumberFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QardhScreen(
    viewModel: AmanahLedgerViewModel,
    onBackClick: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    onNavigateToIslamicGrounding: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rupiahFormat = AmanahFormatters.currencyFormat()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingQardh by remember { mutableStateOf<QardhRecord?>(null) }
    var selectedQardhForInstallment by remember { mutableStateOf<QardhRecord?>(null) }
    var filterType by remember { mutableStateOf<QardhType?>(null) }
    var showDalilDialog by remember { mutableStateOf(false) }

    if (showDalilDialog) {
        DalilCrossLinkDialog(
            topicTitle = "Hutang Piutang (Qardhul Hasan)",
            quranTagKeyword = "hutang",
            hadithTagKeyword = "hutang",
            qawaidTagKeyword = "mudayanah",
            onDismiss = { showDalilDialog = false },
            onOpenFullFiqhScreen = onNavigateToIslamicGrounding
        )
    }

    val totalPiutang = uiState.qardhRecords.filter { it.type == QardhType.PIUTANG_SAYA }.sumOf { it.remainingAmount }
    val totalHutang = uiState.qardhRecords.filter { it.type == QardhType.HUTANG_SAYA }.sumOf { it.remainingAmount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Hutang Piutang Syariah", fontWeight = FontWeight.Bold)
                        Text(
                            "Akad Qardhul Hasan (QS. Al-Baqarah: 282)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("qardh_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showDalilDialog = true },
                        modifier = Modifier.testTag("qardh_dalil_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Landasan Dalil Hutang Piutang",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("qardh_menu_sidebar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Buka Menu Sidebar",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_qardh_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Catat Akad Baru")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp)
        ) {
            // Dalil Card
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Ayat Mudayanah (Pencatatan Hutang)",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "\"Wahai orang-orang yang beriman, apabila kamu bermuamalah tidak secara tunai untuk waktu yang ditentukan, hendaklah kamu menuliskannya... dan persaksikanlah dengan dua orang saksi...\" (QS. Al-Baqarah: 282)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Summary Header Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Piutang (Aset Tagihan)
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.CallMade,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Piutang Saya", style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                rupiahFormat.format(totalPiutang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("Tagihan Hak Anda", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Hutang (Kewajiban)
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.CallReceived,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hutang Saya", style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                rupiahFormat.format(totalHutang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text("Amanah Pelunasan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Filter Tabs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterType == null,
                        onClick = { filterType = null },
                        label = { Text("Semua (${uiState.qardhRecords.size})") }
                    )
                    FilterChip(
                        selected = filterType == QardhType.PIUTANG_SAYA,
                        onClick = { filterType = QardhType.PIUTANG_SAYA },
                        label = { Text("Piutang Tagihan") }
                    )
                    FilterChip(
                        selected = filterType == QardhType.HUTANG_SAYA,
                        onClick = { filterType = QardhType.HUTANG_SAYA },
                        label = { Text("Hutang Kewajiban") }
                    )
                }
            }

            // Records List
            val displayedRecords = uiState.qardhRecords.filter { filterType == null || it.type == filterType }
            if (displayedRecords.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Tidak ada catatan hutang/piutang aktif.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Klik tombol (+) di bawah untuk mencatat akad qardh baru.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(displayedRecords, key = { it.id }) { record ->
                    QardhCardItem(
                        record = record,
                        rupiahFormat = rupiahFormat,
                        onPayInstallment = { selectedQardhForInstallment = record },
                        onForgiveSedekah = { viewModel.forgiveQardhAsSedekah(record.id) },
                        onEdit = { editingQardh = record },
                        onDelete = { viewModel.deleteQardhRecord(record.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog || editingQardh != null) {
        QardhFormDialog(
            initialRecord = editingQardh,
            wallets = uiState.wallets,
            onDismiss = {
                showAddDialog = false
                editingQardh = null
            },
            onSave = { recordToSave ->
                if (editingQardh != null) {
                    viewModel.updateQardhRecord(recordToSave)
                } else {
                    viewModel.addQardhRecord(recordToSave)
                }
                showAddDialog = false
                editingQardh = null
            }
        )
    }

    selectedQardhForInstallment?.let { record ->
        RecordInstallmentDialog(
            qardh = record,
            wallets = uiState.wallets,
            rupiahFormat = rupiahFormat,
            onDismiss = { selectedQardhForInstallment = null },
            onConfirm = { amount, walletId, note ->
                viewModel.recordQardhInstallment(
                    qardhId = record.id,
                    amount = amount,
                    walletId = walletId,
                    note = note,
                    receipt = null
                )
                selectedQardhForInstallment = null
            }
        )
    }
}

@Composable
fun QardhCardItem(
    record: QardhRecord,
    rupiahFormat: NumberFormat,
    onPayInstallment: () -> Unit,
    onForgiveSedekah: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val isPiutang = record.type == QardhType.PIUTANG_SAYA
    val statusColor = when (record.status) {
        QardhStatus.LUNAS -> MaterialTheme.colorScheme.primary
        QardhStatus.DIIKHLASKAN_SEDEKAH -> Color(0xFF6366F1)
        QardhStatus.SEBAGIAN_LUNAS -> Color(0xFFF59E0B)
        QardhStatus.AKTIF -> if (isPiutang) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isPiutang) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = record.type.badge,
                        color = if (isPiutang) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = record.status.displayName,
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        record.counterpartyName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (record.contactInfo.isNotBlank()) {
                        Text(
                            "Kontak: ${record.contactInfo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        rupiahFormat.format(record.remainingAmount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                    Text(
                        "dari ${rupiahFormat.format(record.totalAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

if (record.dueDateMillis != null) {
                Spacer(modifier = Modifier.height(6.dp))
                val now = System.currentTimeMillis()
                val daysLeft = ((record.dueDateMillis - now) / 86400000L).toInt()
                val isWarning = daysLeft <= 3 && record.status != QardhStatus.LUNAS && record.status != QardhStatus.DIIKHLASKAN_SEDEKAH
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (isWarning) Icons.Default.Warning else Icons.Default.Event,
                        contentDescription = null,
                        tint = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (daysLeft < 0) "Jatuh Tempo: Terlewat ${-daysLeft} hari!" else if (daysLeft == 0) "Jatuh Tempo: HARI INI!" else "Jatuh Tempo: ${AmanahFormatters.formatDateShort(Date(record.dueDateMillis))} ($daysLeft hari lagi)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isWarning) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    if (record.witnessName.isNotBlank()) {
                        Text(
                            "Saksi Akad (QS. 2:282): ${record.witnessName}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (record.agreementTerms.isNotBlank()) {
                        Text(
                            "Kesepakatan Akad: ${record.agreementTerms}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (record.notes.isNotBlank()) {
                        Text(
                            "Catatan: ${record.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Installment History
                    if (record.installments.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Riwayat Cicilan (${record.installments.size} kali):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        record.installments.forEach { inst ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${AmanahFormatters.formatDateShort(Date(inst.dateMillis))} • ${inst.note.ifBlank { "Cicilan" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    rupiahFormat.format(inst.amount),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (record.remainingAmount > 0) {
                            Button(
                                onClick = onPayInstallment,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Bayar Cicilan")
                            }

                            if (isPiutang) {
                                OutlinedButton(
                                    onClick = onForgiveSedekah,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF6366F1))
                                ) {
                                    Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Ikhlaskan Sedekah")
                                }
                            }
                        }

                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("edit_qardh_${record.id}")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Catatan", tint = MaterialTheme.colorScheme.primary)
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_qardh_${record.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QardhFormDialog(
    initialRecord: QardhRecord?,
    wallets: List<com.example.core.wallet.WalletAccount>,
    onDismiss: () -> Unit,
    onSave: (QardhRecord) -> Unit
) {
    var type by remember { mutableStateOf(initialRecord?.type ?: QardhType.PIUTANG_SAYA) }
    var counterpartyName by remember { mutableStateOf(initialRecord?.counterpartyName ?: "") }
    var contactInfo by remember { mutableStateOf(initialRecord?.contactInfo ?: "") }
    var amountText by remember { mutableStateOf(initialRecord?.totalAmount?.toLong()?.toString() ?: "") }
    var remainingAmountText by remember { mutableStateOf(initialRecord?.remainingAmount?.toLong()?.toString() ?: "") }
    var witnessName by remember { mutableStateOf(initialRecord?.witnessName ?: "") }
    var agreementTerms by remember { mutableStateOf(initialRecord?.agreementTerms ?: "") }
    var notes by remember { mutableStateOf(initialRecord?.notes ?: "") }
    var dueDaysText by remember { mutableStateOf("30") }
    var status by remember { mutableStateOf(initialRecord?.status ?: QardhStatus.AKTIF) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialRecord != null) "Edit Catatan Akad Qardh" else "Pencatatan Akad Qardh Baru",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Type selector
                Row(modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = type == QardhType.PIUTANG_SAYA,
                        onClick = { type = QardhType.PIUTANG_SAYA },
                        label = { Text("Piutang (Saya Memberi)") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    FilterChip(
                        selected = type == QardhType.HUTANG_SAYA,
                        onClick = { type = QardhType.HUTANG_SAYA },
                        label = { Text("Hutang (Saya Meminjam)") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = counterpartyName,
                    onValueChange = { counterpartyName = it },
                    label = { Text("Nama Pihak Terkait (Teman / Kerabat)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = contactInfo,
                    onValueChange = { contactInfo = it },
                    label = { Text("No. HP / Kontak (Opsional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { 
                        amountText = it.filter { ch -> ch.isDigit() } 
                        if (initialRecord == null) remainingAmountText = amountText
                    },
                    label = { Text("Nominal Pokok Akad (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                if (initialRecord != null) {
                    OutlinedTextField(
                        value = remainingAmountText,
                        onValueChange = { remainingAmountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Sisa Kewajiban Pokok Belum Lunas (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Status selector
                    Text("Status Akad Saat Ini:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QardhStatus.entries.forEach { st ->
                            val isSel = status == st
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { status = st }
                            ) {
                                Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = when(st) {
                                            QardhStatus.AKTIF -> "Aktif"
                                            QardhStatus.SEBAGIAN_LUNAS -> "Sebagian"
                                            QardhStatus.LUNAS -> "Lunas"
                                            QardhStatus.DIIKHLASKAN_SEDEKAH -> "Ikhlas"
                                        },
                                        fontSize = 9.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = dueDaysText,
                    onValueChange = { dueDaysText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Target Jatuh Tempo (Hari dari sekarang)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = witnessName,
                    onValueChange = { witnessName = it },
                    label = { Text("Nama Saksi Akad (QS. 2:282)") },
                    placeholder = { Text("cth: Ustadz Ahmad / Kerabat") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = agreementTerms,
                    onValueChange = { agreementTerms = it },
                    label = { Text("Catatan Akad / Kesepakatan") },
                    placeholder = { Text("cth: Pengembalian cicilan tanpa bunga/riba") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Tambahan") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    val remaining = remainingAmountText.toDoubleOrNull() ?: amount
                    val dueDays = dueDaysText.toIntOrNull() ?: 30
                    if (counterpartyName.isNotBlank() && amount > 0) {
                        val dueMillis = if (initialRecord?.dueDateMillis != null && dueDaysText == "30") {
                            initialRecord.dueDateMillis
                        } else {
                            System.currentTimeMillis() + (dueDays * 86400000L)
                        }

                        val resolvedStatus = if (remaining <= 0.0 && status == QardhStatus.AKTIF) {
                            QardhStatus.LUNAS
                        } else status

                        val result = initialRecord?.copy(
                            type = type,
                            counterpartyName = counterpartyName,
                            contactInfo = contactInfo,
                            totalAmount = amount,
                            remainingAmount = remaining.coerceAtMost(amount),
                            dueDateMillis = dueMillis,
                            witnessName = witnessName,
                            agreementTerms = agreementTerms,
                            notes = notes,
                            status = resolvedStatus
                        ) ?: QardhRecord(
                            type = type,
                            counterpartyName = counterpartyName,
                            contactInfo = contactInfo,
                            totalAmount = amount,
                            remainingAmount = amount,
                            dueDateMillis = dueMillis,
                            witnessName = witnessName,
                            agreementTerms = agreementTerms,
                            notes = notes,
                            status = QardhStatus.AKTIF
                        )
                        onSave(result)
                    }
                },
                enabled = counterpartyName.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0
            ) {
                Text(if (initialRecord != null) "Perbarui Akad" else "Simpan Akad")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordInstallmentDialog(
    qardh: QardhRecord,
    wallets: List<com.example.core.wallet.WalletAccount>,
    rupiahFormat: NumberFormat,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, walletId: String, note: String) -> Unit
) {
    var amountText by remember { mutableStateOf(qardh.remainingAmount.toLong().toString()) }
    var selectedWalletId by remember { mutableStateOf(wallets.firstOrNull()?.id ?: "acc_cash") }
    var note by remember { mutableStateOf("Cicilan pelunasan hutang/piutang") }

    val enteredAmount = amountText.toDoubleOrNull() ?: 0.0
    val isAmountExceeded = enteredAmount > qardh.remainingAmount
    val isValidAmount = enteredAmount > 0 && !isAmountExceeded

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Pembayaran Cicilan", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Pihak: ${qardh.counterpartyName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Sisa Belum Lunas: ${rupiahFormat.format(qardh.remainingAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal Bayar (Rp)") },
                    isError = isAmountExceeded,
                    supportingText = {
                        if (isAmountExceeded) {
                            Text(
                                "Nominal melebihi sisa ${rupiahFormat.format(qardh.remainingAmount)}",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                // Dompet Riil Sumber/Tujuan Dana
                if (wallets.isNotEmpty()) {
                    Text(
                        "Dompet Kas / Bank Terkait:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        wallets.forEach { w ->
                            val isSelected = selectedWalletId == w.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedWalletId = w.id },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (w.type.name.contains("BANK")) Icons.Default.AccountBalance else Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = w.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Keterangan Pembayaran") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isValidAmount) {
                        onConfirm(enteredAmount, selectedWalletId, note)
                    }
                },
                enabled = isValidAmount
            ) {
                Text("Konfirmasi Pembayaran")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
