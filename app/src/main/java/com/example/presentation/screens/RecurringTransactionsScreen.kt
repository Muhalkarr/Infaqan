package com.example.presentation.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.isTactical
import com.example.ui.theme.TacticalSubScreenHeader
import com.example.ui.theme.CyberNeonGreen
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.accounting.AccountCategory
import com.example.core.scheduler.RecurringFrequency
import com.example.core.scheduler.RecurringTransaction
import com.example.core.scheduler.RecurringType
import com.example.core.state.AmanahLedgerViewModel
import com.example.core.util.AmanahFormatters
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringTransactionsScreen(
    viewModel: AmanahLedgerViewModel,
    onNavigateBack: () -> Unit,
    onOpenDrawer: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingRecurring by remember { mutableStateOf<RecurringTransaction?>(null) }
    var selectedToExecute by remember { mutableStateOf<RecurringTransaction?>(null) }
    var executionSuccessMsg by remember { mutableStateOf<String?>(null) }

    fun formatRupiah(amount: Double): String = AmanahFormatters.formatInteger(amount)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (state.themeMode.isTactical) {
                TacticalSubScreenHeader(
                    title = "Jadwal Transaksi Rutin",
                    subCode = "AUTO//SCHED-04",
                    onBack = onNavigateBack,
                    trailingActions = {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("recurring_menu_sidebar_button")
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu Sidebar", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                )
            } else {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Jadwal Transaksi Rutin",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Otomasi Gaji, Tagihan & Infaq Bulanan",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("recurring_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("recurring_menu_sidebar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Buka Menu Sidebar",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("add_recurring_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Tambah Jadwal Rutin")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Jadwal Baru", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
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
            item { Spacer(modifier = Modifier.height(6.dp)) }

            // Notification / Success Banner
            if (executionSuccessMsg != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = executionSuccessMsg ?: "",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            IconButton(onClick = { executionSuccessMsg = null }, modifier = Modifier.size(24.dp)) {
                                Text("✕", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Summary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Otomasi Terjadwal Aktif",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${state.recurringTransactions.count { it.isActive }} Jadwal Rutin",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (state.dueRecurringCount > 0) {
                                Button(
                                    onClick = {
                                        viewModel.processAllDueRecurringTransactions()
                                        executionSuccessMsg = "Berhasil memproses ${state.dueRecurringCount} transaksi jatuh tempo!"
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("process_all_due_button")
                                ) {
                                    Text(
                                        text = "Eksekusi Semua (${state.dueRecurringCount})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "💡 Jadwal rutin akan mencatat transaksi seimbang (Double-Entry), menyucikan infaq kasab otomatis, dan memperbarui alokasi anggaran.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // Section Header
            item {
                Text(
                    text = "Daftar Transaksi Berulang",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Recurring list
            if (state.recurringTransactions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Belum ada transaksi rutin. Tambahkan jadwal gaji atau tagihan berkala.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = state.recurringTransactions,
                    key = { it.id },
                    contentType = { "recurring_item" }
                ) { item ->
                    val isDue = item.isDue()
                    val categoryAcc = state.getAccount(item.categoryAccountId)
                    val assetAcc = state.getAccount(item.assetAccountId)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recurring_item_${item.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isDue) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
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
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (item.type == RecurringType.INCOME) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                                else MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (item.type == RecurringType.INCOME) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                            contentDescription = null,
                                            tint = if (item.type == RecurringType.INCOME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = item.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${item.frequency.label} • Setiap Tgl ${item.dayOfMonthOrWeek}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Switch(
                                    checked = item.isActive,
                                    onCheckedChange = { viewModel.toggleRecurringTransaction(item.id) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier.testTag("recurring_toggle_${item.id}")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Nominal Rutin",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Rp ${formatRupiah(item.amount)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = if (item.type == RecurringType.INCOME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (item.useHijriMonthlySchedule && item.frequency == RecurringFrequency.MONTHLY) {
                                            "Jatuh Tempo (Tgl ${item.hijriDayOfMonth} H)"
                                        } else {
                                            "Jatuh Tempo Berikutnya"
                                        },
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = AmanahFormatters.formatDateShort(item.nextDueDate),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = if (isDue) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (item.type == RecurringType.INCOME) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.VolunteerActivism,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Auto-Infaq: ${(item.customInfaqRate * 100).toInt()}% (Rp ${formatRupiah(item.amount * item.customInfaqRate)} masuk Vault)",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${categoryAcc?.name ?: "Akun"} ➜ ${assetAcc?.name ?: "Dompet"}",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row {
                                    IconButton(
                                        onClick = { editingRecurring = item },
                                        modifier = Modifier.size(32.dp).testTag("edit_recurring_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Jadwal",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { viewModel.deleteRecurringTransaction(item.id) },
                                        modifier = Modifier.size(32.dp).testTag("delete_recurring_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Hapus",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            viewModel.executeRecurringTransaction(item.id)
                                            executionSuccessMsg = "Transaksi '${item.title}' berhasil dieksekusi!"
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (item.type == RecurringType.INCOME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .height(32.dp)
                                            .testTag("execute_recurring_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Eksekusi", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(70.dp)) }
        }
    }

    // Dialog Tambah / Edit Jadwal Rutin
    if (showAddDialog || editingRecurring != null) {
        RecurringTransactionFormDialog(
            initialItem = editingRecurring,
            viewModel = viewModel,
            onDismiss = {
                showAddDialog = false
                editingRecurring = null
            },
            onSaved = {
                val wasEdit = editingRecurring != null
                showAddDialog = false
                editingRecurring = null
                executionSuccessMsg = if (wasEdit) "Jadwal rutin berhasil diperbarui!" else "Jadwal rutin baru berhasil ditambahkan!"
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringTransactionFormDialog(
    initialItem: RecurringTransaction?,
    viewModel: AmanahLedgerViewModel,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var title by remember { mutableStateOf(initialItem?.title ?: "") }
    var isIncome by remember { mutableStateOf(initialItem?.type == RecurringType.INCOME) }
    var amountText by remember { mutableStateOf(initialItem?.amount?.toLong()?.toString() ?: "") }
    var frequency by remember { mutableStateOf(initialItem?.frequency ?: RecurringFrequency.MONTHLY) }
    var dayOfMonth by remember { mutableIntStateOf(initialItem?.dayOfMonthOrWeek ?: 1) }
    var useHijriMonthly by remember { mutableStateOf(initialItem?.useHijriMonthlySchedule ?: false) }
    var hijriDayOfMonth by remember { mutableIntStateOf(initialItem?.hijriDayOfMonth ?: 1) }
    var infaqRatePercent by remember { mutableDoubleStateOf((initialItem?.customInfaqRate ?: 0.05) * 100.0) }

    val expenseCategories = remember(state.accounts) {
        state.accounts.filter { it.category == AccountCategory.EXPENSE && it.id != "acc_disbursed" }
    }
    val incomeCategories = remember(state.accounts) {
        state.accounts.filter { it.category == AccountCategory.INCOME_KASAB || it.category == AccountCategory.INCOME_NON_KASAB }
    }
    val assetAccounts = remember(state.accounts) {
        state.accounts.filter { it.category == AccountCategory.ASSET }
    }

    var selectedCategoryId by remember(isIncome) {
        mutableStateOf(
            if (initialItem != null && (if (isIncome) initialItem.type == RecurringType.INCOME else initialItem.type == RecurringType.EXPENSE)) {
                initialItem.categoryAccountId
            } else if (isIncome) {
                incomeCategories.firstOrNull()?.id ?: "acc_salary"
            } else {
                expenseCategories.firstOrNull()?.id ?: "acc_living"
            }
        )
    }
    var selectedAssetId by remember {
        mutableStateOf(initialItem?.assetAccountId ?: assetAccounts.firstOrNull()?.id ?: "acc_bank")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = "Tambah Jadwal Rutin Baru",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Tipe Pemasukan vs Pengeluaran
                Row(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            isIncome = true
                            selectedCategoryId = incomeCategories.firstOrNull()?.id ?: "acc_salary"
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isIncome) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("select_recurring_income")
                    ) {
                        Text("Pemasukan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            isIncome = false
                            selectedCategoryId = expenseCategories.firstOrNull()?.id ?: "acc_living"
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isIncome) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (!isIncome) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("select_recurring_expense")
                    ) {
                        Text("Pengeluaran", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Judul
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nama Jadwal (cth: Gaji Pokok, Listrik)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("recurring_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )

                // Nominal
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.all { char -> char.isDigit() }) amountText = it },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("recurring_amount_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )

                // Siklus Kalender Masehi vs Hijriyah
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ikuti Bulan Hijriyah (Qamariyah)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Cocok untuk jadwal infaq/zakat rutin per bulan Islam",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = useHijriMonthly,
                        onCheckedChange = { useHijriMonthly = it },
                        modifier = Modifier.testTag("recurring_hijri_toggle")
                    )
                }

                // Tanggal Setiap Bulan (Masehi 1..31 atau Hijriyah 1..29)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (useHijriMonthly) "Tanggal Hijriyah:" else "Jatuh Tempo Tgl:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = {
                                if (useHijriMonthly) {
                                    if (hijriDayOfMonth > 1) hijriDayOfMonth--
                                } else {
                                    if (dayOfMonth > 1) dayOfMonth--
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) { Text("-") }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (useHijriMonthly) "$hijriDayOfMonth H" else "Tgl $dayOfMonth",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                if (useHijriMonthly) {
                                    if (hijriDayOfMonth < 29) hijriDayOfMonth++
                                } else {
                                    if (dayOfMonth < 31) dayOfMonth++
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) { Text("+") }
                    }
                }

                if (isIncome) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Persentase Infaq Rutin:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${String.format(java.util.Locale.US, "%.1f", infaqRatePercent).removeSuffix(".0")}% Kasab", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0.0 to "0%", 2.5 to "2.5%", 5.0 to "5%", 10.0 to "10%", 20.0 to "20%").forEach { (rate, label) ->
                                val isSel = Math.abs(infaqRatePercent - rate) < 0.001
                                androidx.compose.material3.Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { infaqRatePercent = rate }
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amountVal = amountText.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && amountVal > 0.0) {
                        val computedNextDue = RecurringTransaction.calculateInitialDueDate(
                            frequency = frequency,
                            dayValue = dayOfMonth,
                            useHijriMonthlySchedule = useHijriMonthly,
                            hijriDayOfMonth = hijriDayOfMonth,
                            hijriOffsetDays = state.selectedHijriOffset
                        )
                        val recurringItem = initialItem?.copy(
                            title = title,
                            type = if (isIncome) RecurringType.INCOME else RecurringType.EXPENSE,
                            amount = amountVal,
                            categoryAccountId = selectedCategoryId,
                            assetAccountId = selectedAssetId,
                            frequency = frequency,
                            dayOfMonthOrWeek = dayOfMonth,
                            customInfaqRate = infaqRatePercent / 100.0,
                            useHijriMonthlySchedule = useHijriMonthly,
                            hijriDayOfMonth = hijriDayOfMonth,
                            nextDueDate = computedNextDue
                        ) ?: RecurringTransaction(
                            title = title,
                            type = if (isIncome) RecurringType.INCOME else RecurringType.EXPENSE,
                            amount = amountVal,
                            categoryAccountId = selectedCategoryId,
                            assetAccountId = selectedAssetId,
                            frequency = frequency,
                            dayOfMonthOrWeek = dayOfMonth,
                            customInfaqRate = infaqRatePercent / 100.0,
                            isActive = true,
                            autoExecute = true,
                            useHijriMonthlySchedule = useHijriMonthly,
                            hijriDayOfMonth = hijriDayOfMonth,
                            nextDueDate = computedNextDue
                        )
                        if (initialItem != null) {
                            viewModel.updateRecurringTransaction(recurringItem)
                        } else {
                            viewModel.addRecurringTransaction(recurringItem)
                        }
                        onSaved()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("save_recurring_button")
            ) {
                Text(if (initialItem != null) "Perbarui Jadwal" else "Simpan Jadwal", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
