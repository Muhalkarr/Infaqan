package com.example.presentation.screens.addtransaction

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.presentation.components.AmanahNumpad
import com.example.presentation.screens.formatRupiah

@Composable
fun DeficitBlockedDialog(
    sourceName: String,
    availableBalance: Double,
    expenseAmount: Double,
    deficitAmount: Double,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.Block,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Saldo Kas/Bank Tidak Mencukupi!",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pengeluaran ini tidak dapat disimpan karena 'Proteksi Saldo Defisit' aktif dan nominal melebihi sisa saldo fisik pada akun kas/bank yang dipilih.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Sumber Dana:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                sourceName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Saldo Tersedia:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Rp ${formatRupiah(availableBalance)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Nominal Pengeluaran:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Rp ${formatRupiah(expenseAmount)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Kekurangan Dana (Defisit):",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                "-Rp ${formatRupiah(deficitAmount)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Text(
                    text = "💡 Prinsip Syariah: Kas riil tidak dapat dibelanjakan melebihi saldo fisik yang ada tanpa adanya akad pinjaman/talangan (Qardh). Proteksi Saldo Defisit menjaga akuntabilitas keuangan Anda.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.secondary
                )

                Text(
                    text = "ℹ️ Jika Anda ingin mengizinkan pencatatan hingga saldo bernilai minus, Anda dapat menonaktifkan proteksi ini di menu Pengaturan Kas Mukmin.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("deficit_blocked_dismiss_button")
            ) {
                Text("Mengerti & Sesuaikan", fontWeight = FontWeight.Bold)
            }
        },
        modifier = Modifier.testTag("deficit_blocked_dialog")
    )
}

@Composable
fun DeficitWarningConfirmDialog(
    sourceName: String,
    currentBalance: Double,
    expenseAmount: Double,
    deficitAmount: Double,
    onDismiss: () -> Unit,
    onConfirmProceed: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Konfirmasi: Saldo Akan Bernilai Minus",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pengeluaran ini melebihi saldo kas/bank fisik yang ada. Karena Proteksi Saldo Defisit dinonaktifkan, transaksi ini akan mengakibatkan saldo akun menjadi minus.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Sumber Dana:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                sourceName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Saldo Saat Ini:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Rp ${formatRupiah(currentBalance)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Nominal Pengeluaran:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Rp ${formatRupiah(expenseAmount)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Saldo Setelah Transaksi:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                "-Rp ${formatRupiah(deficitAmount)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Text(
                    text = "Apakah Anda yakin ingin tetap menyimpan transaksi ini dan membiarkan akun kas bersaldo negatif?",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmProceed,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("deficit_confirm_proceed_button")
            ) {
                Text("Tetap Lanjutkan (Izinkan Minus)", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("deficit_confirm_cancel_button")
            ) {
                Text("Batal & Sesuaikan", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        modifier = Modifier.testTag("deficit_warning_confirm_dialog")
    )
}

@Composable
fun RikazDalilDialog(
    onDismiss: () -> Unit,
    onNavigateToFatwa: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.Verified,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Dasar Hukum: Kewajiban 20% Harta Rikaz",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Hadits Shahih Bukhari & Muslim",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "«... وَفِي الرِّكَازِ الْخُمُسُ»",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "\"Dan pada rikaz (harta temuan/karun purbakala), kewajiban zakatnya adalah seperlima (20%).\"\n— HR. Bukhari No. 1499 & HR. Muslim No. 1710",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Kaidah Fiqih & Regulasi Resmi:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "1. Sesuai Peraturan Menteri Agama (PMA) No. 52/2014 Pasal 24 & Kesepakatan 4 Mazhab, zakat rikaz adalah 20% (Al-Khumus).\n2. Wajib ditunaikan seketika saat harta ditemukan tanpa mensyaratkan berlalunya waktu satu tahun (Haul).\n3. Sisa 80% adalah hak halal penemu setelah 20% disalurkan kepada mustahiq/fakir miskin.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 16.sp
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Catatan Penting: Rikaz vs Luqathah",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Ketentuan 20% ini khusus untuk harta karun kuno tak bertuan (Rikaz). Adapun barang hilang/tercecer milik orang lain di masa sekarang disebut Luqathah dan wajib diumumkan selama 1 tahun, bukan dipotong 20%.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Saya Paham")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onNavigateToFatwa()
                }
            ) {
                Text("Buka Ensiklopedia Fiqih")
            }
        }
    )
}

internal fun evaluateNumpadMath(expr: String): String {
    return try {
        val cleanExpr = expr.replace(" ", "").replace("Rp", "")
        if (cleanExpr.isEmpty()) return "0"

        val tokens = mutableListOf<String>()
        var currentNum = ""
        for (char in cleanExpr) {
            if (char == '+' || char == '-' || char == '×' || char == '÷') {
                if (currentNum.isNotEmpty()) tokens.add(currentNum)
                tokens.add(char.toString())
                currentNum = ""
            } else {
                currentNum += char
            }
        }
        if (currentNum.isNotEmpty()) tokens.add(currentNum)
        if (tokens.isEmpty()) return "0"

        var result = tokens[0].toDoubleOrNull() ?: 0.0
        var i = 1
        while (i < tokens.size - 1) {
            val op = tokens[i]
            val nextNum = tokens[i + 1].toDoubleOrNull() ?: 0.0
            when (op) {
                "+" -> result += nextNum
                "-" -> result -= nextNum
                "×" -> result *= nextNum
                "÷" -> if (nextNum != 0.0) result /= nextNum
            }
            i += 2
        }
        val longRes = result.toLong()
        if (longRes < 0) "0" else longRes.toString()
    } catch (_: Exception) {
        "0"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionNumpadBottomSheet(
    initialAmountText: String,
    onDismiss: () -> Unit,
    onConfirmAmount: (String) -> Unit
) {
    var expression by remember(initialAmountText) { mutableStateOf(initialAmountText.ifEmpty { "0" }) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = expression,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            AmanahNumpad(
                onNumberClick = { num ->
                    if (expression == "0") {
                        expression = num.toString()
                    } else if (expression.length < 25) {
                        expression += num.toString()
                    }
                },
                onZeroZeroZeroClick = {
                    if (expression == "0" || expression.isEmpty()) {
                        expression = "0"
                    } else {
                        val lastChar = expression.lastOrNull()
                        if (lastChar != null && lastChar.isDigit() && expression.length < 22) {
                            expression += "000"
                        }
                    }
                },
                onClearClick = { expression = "0" },
                onBackspaceClick = {
                    if (expression.isNotEmpty()) {
                        expression = expression.dropLast(1)
                        if (expression.isEmpty()) expression = "0"
                    }
                },
                onOperatorClick = { op ->
                    val lastChar = expression.lastOrNull()
                    if (lastChar != null && lastChar.isDigit()) {
                        expression += op
                    } else if (lastChar != null && lastChar in listOf('+', '-', '×', '÷')) {
                        expression = expression.dropLast(1) + op
                    }
                },
                onDoneClick = {
                    onConfirmAmount(evaluateNumpadMath(expression))
                }
            )
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
