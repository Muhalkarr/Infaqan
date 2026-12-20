package com.example.presentation.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.accounting.JournalEntry
import com.example.core.rezeki.RezekiNonTunaiRecord
import com.example.core.util.AmanahFormatters
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.isTactical
import java.io.File
import java.util.Calendar

enum class JournalTypeFilter(val label: String) {
    SEMUA("Semua"),
    MASUK("Masuk"),
    KELUAR("Keluar"),
    INFAQ("Infaq")
}

enum class JournalDateFilter(val label: String) {
    SEMUA("Semua Waktu"),
    HARI_INI("Hari Ini"),
    TUJUH_HARI("7 Hari"),
    TIGA_PULUH_HARI("30 Hari")
}

fun matchesJournalFilters(
    entry: JournalEntry,
    query: String,
    typeFilter: JournalTypeFilter,
    dateFilter: JournalDateFilter,
    nowMillis: Long = System.currentTimeMillis()
): Boolean {
    val typeOk = when (typeFilter) {
        JournalTypeFilter.SEMUA -> true
        JournalTypeFilter.MASUK -> entry.transactionType == "INFLOW" || entry.transactionType == "INCOME"
        JournalTypeFilter.KELUAR -> entry.transactionType == "EXPENSE" || entry.transactionType == "TRANSFER"
        JournalTypeFilter.INFAQ -> entry.transactionType == "INFAQ_PAYOUT"
    }
    if (!typeOk) return false

    val entryTime = entry.gregorianDate.time
    val dateOk = when (dateFilter) {
        JournalDateFilter.SEMUA -> true
        JournalDateFilter.HARI_INI -> {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            entryTime >= cal.timeInMillis
        }
        JournalDateFilter.TUJUH_HARI -> entryTime >= (nowMillis - 7L * 86_400_000L)
        JournalDateFilter.TIGA_PULUH_HARI -> entryTime >= (nowMillis - 30L * 86_400_000L)
    }
    if (!dateOk) return false

    if (query.isBlank()) return true
    val trimmed = query.trim()
    return entry.description.contains(trimmed, ignoreCase = true) ||
        entry.transactionType.contains(trimmed, ignoreCase = true) ||
        entry.primaryAmount.toLong().toString().contains(trimmed) ||
        entry.totalDebit.toLong().toString().contains(trimmed)
}

@Composable
fun DashboardJournalHeader(isSimpleMode: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isSimpleMode)
                "Riwayat Transaksi Terbaru"
            else
                "Buku Besar Terkini (Double-Entry Log)",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Balanced",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (isSimpleMode)
                    "Arus Kas Rapi"
                else
                    "∑Debit = ∑Kredit",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun DashboardJournalSearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = "Cari catatan transaksi lama / nominal...",
                fontSize = 12.sp
            )
        },
        leadingIcon = {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Hapus Pencarian", modifier = Modifier.size(18.dp))
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_journal_search_input")
    )
}

@Composable
fun DashboardJournalFilterRow(
    selectedType: JournalTypeFilter,
    selectedDate: JournalDateFilter,
    onSelectType: (JournalTypeFilter) -> Unit,
    onSelectDate: (JournalDateFilter) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            JournalTypeFilter.entries.forEach { typeFilter ->
                FilterChip(
                    selected = selectedType == typeFilter,
                    onClick = { onSelectType(typeFilter) },
                    label = { Text(typeFilter.label, fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("journal_type_filter_${typeFilter.name.lowercase()}")
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            JournalDateFilter.entries.forEach { dateFilter ->
                FilterChip(
                    selected = selectedDate == dateFilter,
                    onClick = { onSelectDate(dateFilter) },
                    label = { Text(dateFilter.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("journal_date_filter_${dateFilter.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
fun DashboardJournalPaginationRow(
    shownCount: Int,
    totalCount: Int,
    displayLimit: Int,
    onLoadMore: () -> Unit,
    onShowAll: () -> Unit,
    onCollapse: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (displayLimit < totalCount) {
            Button(
                onClick = onLoadMore,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("load_more_transactions_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "Muat +30 ($shownCount/$totalCount)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Button(
                onClick = onShowAll,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("show_all_transactions_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "Tampilkan Semua ($totalCount)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (displayLimit > 30) {
            OutlinedButton(
                onClick = onCollapse,
                modifier = Modifier
                    .weight(if (displayLimit < totalCount) 0.7f else 1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("collapse_transactions_button"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "Ringkas (30)",
                    fontSize = 12.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalEntryItemCard(
    entry: JournalEntry,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isIncome = entry.transactionType == "INFLOW" || entry.transactionType == "INCOME"
    val isPayout = entry.transactionType == "INFAQ_PAYOUT"

    val iconColor = when {
        isIncome -> MaterialTheme.colorScheme.primary
        isPayout -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.error
    }

    val icon = when {
        isIncome -> Icons.Default.ArrowDownward
        isPayout -> Icons.Default.VolunteerActivism
        else -> Icons.Default.ShoppingBag
    }

    val primaryAmount = entry.primaryAmount

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onEditClick()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onDeleteClick()
                    false
                }
                SwipeToDismissBoxValue.Settled -> true
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val isEditSwipe = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd
            val isDeleteSwipe = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val bgColor = when {
                isEditSwipe -> MaterialTheme.colorScheme.primaryContainer
                isDeleteSwipe -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Geser kanan untuk ubah",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isEditSwipe) "Ubah" else "",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isDeleteSwipe) "Hapus" else "",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Geser kiri untuk hapus",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("journal_entry_swipe_${entry.id}")
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .testTag("journal_entry_card_${entry.id}"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                val masehiDateFormatted = remember(entry.gregorianDate) {
                    AmanahFormatters.formatDateShort(entry.gregorianDate)
                }
                Text(
                    text = entry.description,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$masehiDateFormatted • ${entry.hijriDay}/${entry.hijriMonth}/${entry.hijriYear} H",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${if (isIncome) "+" else "-"}Rp ${AmanahFormatters.formatInteger(primaryAmount)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isIncome) MaterialTheme.colorScheme.primary else if (isPayout) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_entry_button_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Transaksi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_entry_button_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Hapus Transaksi",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
    }
}

@Composable
fun TransactionDetailDialog(
    entry: JournalEntry,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isIncome = entry.transactionType == "INFLOW" || entry.transactionType == "INCOME"
    val isPayout = entry.transactionType == "INFAQ_PAYOUT"

    val typeLabel = when {
        isIncome -> "Pemasukan (Inflow Arus Kas)"
        isPayout -> "Penyaluran Infaq (Vault Disbursement)"
        else -> "Pengeluaran (Expense / Belanja)"
    }

    val isTactical = LocalAppThemeMode.current.isTactical

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = if (isTactical) CutCornerShape(12.dp) else RoundedCornerShape(18.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Rincian Transaksi Jurnal",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = if (isTactical) CutCornerShape(6.dp) else RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = entry.description,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = typeLabel,
                            fontSize = 11.sp,
                            color = if (isIncome) MaterialTheme.colorScheme.primary else if (isPayout) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Penanggalan: ${entry.hijriDay}/${entry.hijriMonth}/${entry.hijriYear} H (${AmanahFormatters.formatDateShort(entry.gregorianDate)})",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Struktur Jurnal Berpasangan (Double-Entry):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = if (isTactical) CutCornerShape(6.dp) else RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        entry.lines.forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = getAccountDisplayName(line.accountId),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (line.debit > 0) {
                                    Text(
                                        text = "Dr: Rp ${AmanahFormatters.formatInteger(line.debit)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Text(
                                        text = "Cr: Rp ${AmanahFormatters.formatInteger(line.credit)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }

                entry.receiptAttachment?.let { receipt ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = if (isTactical) CutCornerShape(6.dp) else RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🧾 ${receipt.title}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = receipt.receiptType.displayName,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (receipt.merchantName.isNotBlank()) {
                                Text(
                                    text = "Toko/Merchant: ${receipt.merchantName}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (receipt.referenceNumber.isNotBlank()) {
                                Text(
                                    text = "No. Ref: ${receipt.referenceNumber}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!receipt.imagePath.isNullOrBlank()) {
                                val photoFile = File(receipt.imagePath)
                                if (photoFile.exists()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Foto Fisik Dokumen:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    AsyncImage(
                                        model = photoFile,
                                        contentDescription = "Foto Fisik Struk Transaksi",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp)
                                            .clip(if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("detail_dialog_delete_button"),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                        shape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hapus", color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("detail_dialog_edit_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ubah Data", color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("detail_dialog_close_button")
            ) {
                Text("Tutup", color = MaterialTheme.colorScheme.primary)
            }
        },
        modifier = Modifier.testTag("transaction_detail_dialog")
    )
}

@Composable
fun DashboardDeleteEntryDialog(
    target: JournalEntry,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Hapus Transaksi Jurnal?",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Apakah Anda yakin ingin menghapus transaksi '${target.description}'? Buku besar akan memulihkan saldo akun kas/bank dan membatalkan alokasi infaq terkait.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
                Text(
                    text = "⚠️ Saldo dan laporan keuangan akan diperbarui secara otomatis.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("dashboard_confirm_delete_button")
            ) {
                Text("Ya, Hapus Transaksi", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("dashboard_cancel_delete_button")
            ) {
                Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        modifier = Modifier.testTag("dashboard_delete_dialog")
    )
}

@Composable
fun DashboardDeleteRezekiDialog(
    record: RezekiNonTunaiRecord,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Hapus Catatan Rezeki?",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Apakah Anda yakin ingin menghapus catatan rezeki non-tunai '${record.title}' senilai Rp ${AmanahFormatters.formatInteger(record.estimatedValue)}?",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
                if (record.isPaidInfaq && record.paidJournalEntryId != null) {
                    Text(
                        text = if (record.isVaultAllocated) {
                            "⚠️ Rezeki ini memiliki alokasi Infaq Vault. Entri jurnal komitmen vault terkait juga akan dihapus dan dinormalkan kembali."
                        } else {
                            "⚠️ Rezeki ini memiliki pencatatan pengeluaran infaq tunai terkait yang akan dihapus dari buku besar."
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("dashboard_confirm_delete_rezeki_button")
            ) {
                Text("Ya, Hapus Rezeki", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("dashboard_cancel_delete_rezeki_button")
            ) {
                Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        modifier = Modifier.testTag("dashboard_delete_rezeki_dialog")
    )
}

fun getAccountDisplayName(accountId: String): String {
    return when (accountId) {
        "acc_cash" -> "Kas Fisik / Tunai"
        "acc_bank" -> "Rekening Bank Syariah"
        "acc_ewallet" -> "Dompet Digital (E-Wallet)"
        "acc_gold" -> "Tabungan Emas"
        "acc_infaq_vault" -> "Vault Amanah Infaq"
        "acc_living" -> "Pengeluaran Kebutuhan Pokok"
        "acc_entertainment" -> "Pengeluaran Hiburan / Belanja"
        "acc_transport" -> "Pengeluaran Transportasi"
        "acc_education" -> "Pengeluaran Pendidikan"
        "acc_health" -> "Pengeluaran Kesehatan"
        "acc_bills" -> "Pengeluaran Tagihan / Listrik"
        "acc_income_kasab" -> "Pendapatan Kasab (Gaji/Bisnis)"
        "acc_income_nonkasab" -> "Pendapatan Non-Kasab (Hadiah/Bonus)"
        "acc_infaq_expense" -> "Penyaluran Infaq (Mustahik)"
        "acc_disbursed" -> "Penyaluran Infaq Terbayar"
        "acc_sedekah_extra" -> "Sedekah Ekstra & Sukarela"
        else -> accountId
    }
}
