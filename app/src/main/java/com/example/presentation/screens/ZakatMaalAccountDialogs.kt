package com.example.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.accounting.JournalEntry
import com.example.core.infaq.AsnafCategory
import com.example.core.infaq.HijriVaultMonthTracker
import com.example.core.infaq.InfaqDistributionRecord
import com.example.core.util.AmanahFormatters
import com.example.core.wallet.WalletAccount
import com.example.presentation.components.HijriPeriodIsolationSelector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreateZakatReserveAccountDialog(
    sourceWallets: List<WalletAccount>,
    getBalance: (String) -> Double,
    recommendedDeposit: Double,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        institution: String,
        accountNumber: String,
        sourceWalletId: String?,
        initialDeposit: Double
    ) -> Unit
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    var name by remember { mutableStateOf("Rekening Khusus Zakat Wajib & Maal") }
    var institution by remember { mutableStateOf("Bank Syariah / Escrow Zakat") }
    var accountNumber by remember { mutableStateOf("ZKT-MAAL-01") }
    var selectedSourceId by remember { mutableStateOf(sourceWallets.firstOrNull()?.id.orEmpty()) }
    var depositText by remember {
        mutableStateOf(if (recommendedDeposit > 0.0) recommendedDeposit.toLong().toString() else "0")
    }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val selectedWallet = sourceWallets.firstOrNull { it.id == selectedSourceId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Buat Rekening Zakat Wajib",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Rekening Zakat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("zakat_account_name_input")
                )
                OutlinedTextField(
                    value = institution,
                    onValueChange = { institution = it },
                    label = { Text("Bank / Lembaga Escrow") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it },
                    label = { Text("Nomor Rekening / Kode") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (sourceWallets.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedWallet?.let { "${it.name} (Rp ${nf.format(getBalance(it.id))})" } ?: "Tanpa Setoran Awal",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sumber Setoran Awal (Opsional)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            sourceWallets.forEach { w ->
                                DropdownMenuItem(
                                    text = { Text("${w.name} • Rp ${nf.format(getBalance(w.id))}") },
                                    onClick = {
                                        selectedSourceId = w.id
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = depositText,
                        onValueChange = { depositText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Nominal Setoran Awal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = depositText.toDoubleOrNull() ?: 0.0
                    onConfirm(
                        name,
                        institution,
                        accountNumber,
                        selectedSourceId.takeIf { it.isNotBlank() && amount > 0.0 },
                        amount
                    )
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("confirm_create_zakat_account_btn")
            ) {
                Text("Aktifkan Rekening", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AutoProvisionToZakatDialog(
    sourceWallets: List<WalletAccount>,
    getBalance: (String) -> Double,
    defaultAmount: Double,
    targetAccountName: String,
    onDismiss: () -> Unit,
    onConfirm: (sourceWalletId: String, amount: Double, note: String) -> Unit
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    var selectedSourceId by remember { mutableStateOf(sourceWallets.firstOrNull()?.id.orEmpty()) }
    var amountText by remember { mutableStateOf(defaultAmount.toLong().coerceAtLeast(0L).toString()) }
    var note by remember { mutableStateOf("Penyisihan Otomatis Cadangan Zakat Maal & Wajib") }
    var expanded by remember { mutableStateOf(false) }

    val selectedWallet = sourceWallets.firstOrNull { it.id == selectedSourceId }
    val numericAmount = amountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Sisihkan ke $targetAccountName",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (sourceWallets.isEmpty()) {
                    Text(
                        text = "Tidak ada kantong sumber yang tersedia untuk ditransfer.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedWallet?.let { "${it.name} (Rp ${nf.format(getBalance(it.id))})" } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sumber Dana Kantong") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            sourceWallets.forEach { w ->
                                DropdownMenuItem(
                                    text = { Text("${w.name} • Rp ${nf.format(getBalance(w.id))}") },
                                    onClick = {
                                        selectedSourceId = w.id
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Nominal Penyisihan (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("zakat_provision_amount_input")
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan Jurnal Mutasi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedSourceId.isNotBlank() && numericAmount > 0.0,
                onClick = { onConfirm(selectedSourceId, numericAmount, note) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("confirm_provision_zakat_btn")
            ) {
                Text("Transfer Sekarang", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DisburseFromZakatAccountDialog(
    zakatWalletName: String,
    availableBalance: Double,
    defaultAmount: Double,
    journalEntries: List<JournalEntry> = emptyList(),
    infaqDistributions: List<InfaqDistributionRecord> = emptyList(),
    hijriOffsetDays: Int = 0,
    onDismiss: () -> Unit,
    onConfirm: (title: String, amount: Double, asnaf: AsnafCategory, recipient: String, notes: String) -> Unit
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    var title by remember { mutableStateOf("Penyaluran Zakat Wajib & Maal") }
    var amountText by remember { mutableStateOf(defaultAmount.toLong().coerceAtLeast(0L).toString()) }
    var recipient by remember { mutableStateOf("") }
    var selectedAsnaf by remember { mutableStateOf(AsnafCategory.FAKIR_MISKIN) }
    var notes by remember { mutableStateOf("") }
    var asnafExpanded by remember { mutableStateOf(false) }
    var selectedPeriodKey by remember { mutableStateOf<Int?>(null) }

    val numericAmount = amountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Salurkan Zakat dari $zakatWalletName", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Saldo siap salur: Rp ${nf.format(availableBalance)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                HijriPeriodIsolationSelector(
                    journalEntries = journalEntries,
                    infaqDistributions = infaqDistributions,
                    selectedPeriodKey = selectedPeriodKey,
                    onSelectPeriodKey = { selectedPeriodKey = it },
                    onAutoFillAmount = { amt -> amountText = amt.toLong().toString() },
                    hijriOffsetDays = hijriOffsetDays,
                    testTagPrefix = "zakat_acc_isolate"
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Penyaluran") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal Disalurkan (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("zakat_disburse_amount_input")
                )

                ExposedDropdownMenuBox(
                    expanded = asnafExpanded,
                    onExpandedChange = { asnafExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedAsnaf.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Golongan Mustahiq (8 Asnaf)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = asnafExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = asnafExpanded,
                        onDismissRequest = { asnafExpanded = false }
                    ) {
                        AsnafCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.displayName) },
                                onClick = {
                                    selectedAsnaf = cat
                                    asnafExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Nama Mustahiq / Lembaga Amil") },
                    placeholder = { Text("cth: BAZNAS / Keluarga Fakir Miskin") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Akad Zakat (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = numericAmount > 0.0 && numericAmount <= availableBalance,
                onClick = {
                    val taggedNotes = selectedPeriodKey?.let { key ->
                        val yr = key / 100
                        val mo = key % 100
                        val tag = HijriVaultMonthTracker.formatPeriodTag(yr, mo)
                        val cleanBase = HijriVaultMonthTracker.stripPeriodTag(notes).trim()
                        if (cleanBase.isBlank()) tag else "$cleanBase $tag"
                    } ?: notes.trim()
                    onConfirm(
                        title.ifBlank { "Penyaluran Zakat Maal" },
                        numericAmount,
                        selectedAsnaf,
                        recipient.ifBlank { "Mustahiq ${selectedAsnaf.displayName}" },
                        taggedNotes
                    )
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("confirm_disburse_zakat_acc_btn")
            ) {
                Text("Catat & Salurkan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Batal")
            }
        }
    )
}

@Composable
internal fun EditSilverPriceDialog(
    currentPrice: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var priceText by remember { mutableStateOf(currentPrice.toLong().toString()) }
    val parsed = priceText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah Harga Acuan Perak / Gram", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Digunakan untuk menghitung ambang Nisab Perak (595 gram).",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Harga Perak per Gram (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("silver_price_input")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = parsed >= 1000.0,
                onClick = { onSave(parsed) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Batal")
            }
        }
    )
}
