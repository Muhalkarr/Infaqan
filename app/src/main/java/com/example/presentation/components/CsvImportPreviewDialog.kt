package com.example.presentation.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.accounting.Account
import com.example.core.accounting.AccountCategory
import com.example.core.accounting.BankCsvImportEngine
import com.example.core.accounting.CsvParseResult
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.ParsedCsvTransactionRow
import com.example.core.util.AmanahFormatters
import com.example.core.wallet.WalletAccount
import java.io.BufferedReader
import java.io.InputStreamReader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CsvImportPreviewDialog(
    wallets: List<WalletAccount>,
    accounts: List<Account>,
    hijriOffsetDays: Int,
    defaultInfaqRate: Double,
    onDismiss: () -> Unit,
    onConfirmImport: (List<JournalEntry>) -> Unit
) {
    val context = LocalContext.current
    var fileName by remember { mutableStateOf("") }
    var parseResult by remember { mutableStateOf<CsvParseResult?>(null) }
    var editableRows by remember { mutableStateOf<List<ParsedCsvTransactionRow>>(emptyList()) }
    var selectedWalletId by remember(wallets) {
        mutableStateOf(wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id.orEmpty())
    }
    var walletMenuExpanded by remember { mutableStateOf(false) }
    var readError by remember { mutableStateOf<String?>(null) }

    val selectedWallet = wallets.firstOrNull { it.id == selectedWalletId } ?: wallets.firstOrNull()
    val targetAccountId = selectedWallet?.linkedAccountId ?: "acc_bank"

    val csvPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream)).readText()
                }.orEmpty()
                if (content.isBlank()) {
                    readError = "File CSV kosong atau tidak dapat dibaca."
                } else {
                    val result = BankCsvImportEngine.parseCsvContent(content)
                    parseResult = result
                    editableRows = result.parsedRows
                    fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "mutasi_rekening.csv"
                    readError = if (result.parsedRows.isEmpty()) {
                        "Tidak ditemukan baris mutasi yang valid (${result.skippedRowCount} baris dilewati)."
                    } else null
                }
            } catch (e: Exception) {
                readError = "Gagal membaca CSV: ${e.message ?: "format tidak dikenal"}"
            }
        }
    }

    val incomeAccounts = remember(accounts) {
        accounts.filter { it.category == AccountCategory.INCOME_KASAB || it.category == AccountCategory.INCOME_NON_KASAB }
    }
    val expenseAccounts = remember(accounts) {
        accounts.filter { it.category == AccountCategory.EXPENSE }
    }
    val selectedRowsCount = editableRows.count { it.selected }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
                .testTag("csv_import_preview_dialog"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TableChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Impor Mutasi Bank / E-Wallet (CSV)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (fileName.isBlank()) "Deteksi otomatis kolom tanggal, uraian & debit/kredit" else "File: $fileName",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_csv_import_dialog")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup dialog impor CSV")
                    }
                }

                // Wallet selector & file picker
                if (wallets.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = walletMenuExpanded,
                        onExpandedChange = { walletMenuExpanded = !walletMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedWallet?.let { "${it.name} (${it.type.displayName})" } ?: "Pilih Dompet",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Rekening / Dompet Tujuan Mutasi") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = walletMenuExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("csv_wallet_selector")
                        )
                        ExposedDropdownMenu(
                            expanded = walletMenuExpanded,
                            onDismissRequest = { walletMenuExpanded = false }
                        ) {
                            wallets.forEach { w ->
                                DropdownMenuItem(
                                    text = { Text("${w.name} (${w.type.displayName})") },
                                    onClick = {
                                        selectedWalletId = w.id
                                        walletMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        csvPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("pick_csv_file_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (parseResult == null) "Pilih File CSV Mutasi (.csv / .txt)" else "Ganti File CSV Lain")
                }

                readError?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                parseResult?.let { result ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pemisah '${result.delimiter}' • ${editableRows.size} baris siap (${result.skippedRowCount} dilewati)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Ketuk arah (Masuk/Keluar) atau kategori tiap baris untuk menyesuaikan.",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    val allSelected = editableRows.all { it.selected }
                                    editableRows = editableRows.map { it.copy(selected = !allSelected) }
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(if (editableRows.all { it.selected }) "Lepas Semua" else "Pilih Semua", fontSize = 11.sp)
                            }
                        }
                    }
                }

                if (editableRows.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(editableRows, key = { idx, r -> "${r.rowIndex}_$idx" }) { index, row ->
                            var catExpanded by remember { mutableStateOf(false) }
                            val activePool = if (row.isIncome) incomeAccounts else expenseAccounts
                            val currentAcc = accounts.firstOrNull { it.id == row.categoryAccountId } ?: activePool.firstOrNull()

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (row.selected) 0.45f else 0.18f),
                                border = BorderStroke(
                                    1.dp,
                                    if (row.selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = row.selected,
                                            onCheckedChange = { checked ->
                                                editableRows = editableRows.mapIndexed { i, item ->
                                                    if (i == index) item.copy(selected = checked) else item
                                                }
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = row.description,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = AmanahFormatters.formatDateShort(row.date),
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${if (row.isIncome) "+" else "-"}Rp ${AmanahFormatters.formatNumber(row.amount)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (row.isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (row.isIncome) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clickable {
                                                    val nextIncome = !row.isIncome
                                                    val nextCat = BankCsvImportEngine.guessCategoryAccount(row.description, nextIncome)
                                                    editableRows = editableRows.mapIndexed { i, item ->
                                                        if (i == index) item.copy(isIncome = nextIncome, categoryAccountId = nextCat) else item
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Text(
                                                    text = if (row.isIncome) "Masuk" else "Keluar",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        ExposedDropdownMenuBox(
                                            expanded = catExpanded,
                                            onExpandedChange = { catExpanded = !catExpanded },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = currentAcc?.name ?: row.categoryAccountId,
                                                        fontSize = 11.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded)
                                                }
                                            }
                                            ExposedDropdownMenu(
                                                expanded = catExpanded,
                                                onDismissRequest = { catExpanded = false }
                                            ) {
                                                activePool.forEach { acc ->
                                                    DropdownMenuItem(
                                                        text = { Text(acc.name, fontSize = 12.sp) },
                                                        onClick = {
                                                            editableRows = editableRows.mapIndexed { i, item ->
                                                                if (i == index) item.copy(categoryAccountId = acc.id) else item
                                                            }
                                                            catExpanded = false
                                                        }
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

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Batal")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val entries = BankCsvImportEngine.buildJournalEntries(
                                rows = editableRows,
                                walletAccountId = targetAccountId,
                                hijriOffsetDays = hijriOffsetDays,
                                defaultIncomeInfaqRate = defaultInfaqRate
                            )
                            onConfirmImport(entries)
                        },
                        enabled = selectedRowsCount > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("confirm_csv_import_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Impor $selectedRowsCount Transaksi")
                    }
                }
            }
        }
    }
}
