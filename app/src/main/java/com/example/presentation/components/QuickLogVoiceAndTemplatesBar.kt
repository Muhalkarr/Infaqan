package com.example.presentation.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.core.transaction.ParsedVoiceTransaction
import com.example.core.transaction.TransactionTemplate
import com.example.core.transaction.TransactionTemplateStore
import com.example.core.transaction.VoiceQuickLogParser
import com.example.core.util.AmanahFormatters
import java.util.Locale

@Composable
fun QuickLogVoiceAndTemplatesBar(
    currentIsIncome: Boolean,
    currentAmount: Double,
    currentDescription: String,
    currentCategoryAccountId: String,
    currentAssetAccountId: String,
    onApplyVoice: (ParsedVoiceTransaction) -> Unit,
    onApplyTemplate: (TransactionTemplate) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var templates by remember { mutableStateOf(TransactionTemplateStore.loadTemplates(context)) }
    var showTextFallbackDialog by remember { mutableStateOf(false) }
    var manualSpeechText by remember { mutableStateOf("") }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var templateTitleInput by remember { mutableStateOf("") }
    var templateToDelete by remember { mutableStateOf<TransactionTemplate?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            val parsed = VoiceQuickLogParser.parse(spoken)
            if (parsed != null) {
                onApplyVoice(parsed)
                onFeedback("Suara dikenali: ${parsed.description} • Rp ${AmanahFormatters.formatNumber(parsed.amount)}")
            } else {
                manualSpeechText = spoken
                showTextFallbackDialog = true
                onFeedback("Nominal belum terdeteksi dari suara. Edit kalimat singkat di dialog.")
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quick_voice_templates_card"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Contoh: keluar makan siang 45 ribu")
                        }
                        runCatching {
                            speechLauncher.launch(intent)
                        }.onFailure {
                            manualSpeechText = ""
                            showTextFallbackDialog = true
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("voice_quick_log_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Catat via suara",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Catat Suara", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = {
                        if (currentAmount <= 0.0) {
                            onFeedback("Isi nominal terlebih dahulu sebelum menyimpan template.")
                        } else {
                            templateTitleInput = currentDescription.ifBlank {
                                if (currentIsIncome) "Pemasukan Rutin" else "Pengeluaran Rutin"
                            }.take(40)
                            showSaveTemplateDialog = true
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("save_tx_template_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Simpan template",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Template", maxLines = 1)
                }
            }

            if (templates.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    templates.forEach { tpl ->
                        AssistChip(
                            onClick = {
                                templates = TransactionTemplateStore.incrementUseCount(context, tpl.id)
                                onApplyTemplate(tpl)
                                onFeedback("Template '${tpl.title}' diterapkan.")
                            },
                            label = {
                                Text(
                                    "${tpl.title} · ${formatCompactIdr(tpl.amount)}",
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Stars,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (tpl.isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { templateToDelete = tpl },
                                    modifier = Modifier.testTag("delete_template_${tpl.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Hapus template ${tpl.title}",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tx_template_chip_${tpl.id}")
                        )
                    }
                }
            }
        }
    }

    if (showTextFallbackDialog) {
        AlertDialog(
            onDismissRequest = { showTextFallbackDialog = false },
            title = { Text("Input Kalimat Cepat", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Ketik kalimat natural seperti saat berbicara. Contoh: \"keluar makan siang 45 ribu\" atau \"masuk gaji 5 juta\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = manualSpeechText,
                        onValueChange = { manualSpeechText = it },
                        label = { Text("Kalimat transaksi") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_fallback_text_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = VoiceQuickLogParser.parse(manualSpeechText)
                        if (parsed != null) {
                            onApplyVoice(parsed)
                            onFeedback("Kalimat dikenali: ${parsed.description} • Rp ${AmanahFormatters.formatNumber(parsed.amount)}")
                            showTextFallbackDialog = false
                        } else {
                            onFeedback("Format belum dikenali. Sertakan nominal, misal 'makan 35 ribu'.")
                        }
                    },
                    modifier = Modifier.testTag("voice_fallback_apply_button")
                ) {
                    Text("Isi Otomatis")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTextFallbackDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showSaveTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = { Text("Simpan Template Favorit", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        String.format(
                            Locale.forLanguageTag("id-ID"),
                            "%s • Rp %s",
                            if (currentIsIncome) "Pemasukan" else "Pengeluaran",
                            AmanahFormatters.formatNumber(currentAmount)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = templateTitleInput,
                        onValueChange = { templateTitleInput = it },
                        label = { Text("Nama template") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_template_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        templates = TransactionTemplateStore.saveTemplate(
                            context = context,
                            title = templateTitleInput,
                            isIncome = currentIsIncome,
                            amount = currentAmount,
                            categoryAccountId = currentCategoryAccountId,
                            assetAccountId = currentAssetAccountId,
                            note = currentDescription
                        )
                        showSaveTemplateDialog = false
                        onFeedback("Template '${templateTitleInput.trim()}' disimpan.")
                    },
                    modifier = Modifier.testTag("confirm_save_template_button")
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) { Text("Batal") }
            }
        )
    }

    templateToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { templateToDelete = null },
            title = { Text("Hapus Template?") },
            text = { Text("Template '${target.title}' akan dihapus dari daftar favorit.") },
            confirmButton = {
                Button(
                    onClick = {
                        templates = TransactionTemplateStore.deleteTemplate(context, target.id)
                        templateToDelete = null
                        onFeedback("Template dihapus.")
                    }
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { templateToDelete = null }) { Text("Batal") }
            }
        )
    }
}

private fun formatCompactIdr(amount: Double): String {
    return when {
        amount >= 1_000_000.0 -> {
            val jt = amount / 1_000_000.0
            if (jt % 1.0 == 0.0) "${jt.toLong()}jt"
            else String.format(Locale.forLanguageTag("id-ID"), "%.1fjt", jt)
        }
        amount >= 1_000.0 -> {
            val rb = amount / 1_000.0
            if (rb % 1.0 == 0.0) "${rb.toLong()}rb"
            else String.format(Locale.forLanguageTag("id-ID"), "%.1frb", rb)
        }
        else -> "Rp ${amount.toLong()}"
    }
}

