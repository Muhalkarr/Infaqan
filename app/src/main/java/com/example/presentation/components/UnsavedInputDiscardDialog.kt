package com.example.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.isTactical

/**
 * Dialog konfirmasi universal untuk mencegah kehilangan input pengguna saat tidak sengaja
 * menggeser ke bawah (swipe down), menekan tombol kembali, atau mengetuk area luar formulir.
 */
@Composable
fun UnsavedInputDiscardDialog(
    title: String = "Masukan Belum Disimpan",
    message: String = "Anda masih memiliki teks atau perubahan yang belum disimpan. Yakin ingin menutup tanpa menyimpannya?",
    continueLabel: String = "Lanjut Menulis",
    saveDraftLabel: String? = null,
    discardLabel: String = "Buang & Tutup",
    onContinue: () -> Unit,
    onSaveDraftAndClose: (() -> Unit)? = null,
    onDiscard: () -> Unit
) {
    val isTactical = LocalAppThemeMode.current.isTactical
    val shape = if (isTactical) CutCornerShape(10.dp) else RoundedCornerShape(18.dp)

    AlertDialog(
        onDismissRequest = onContinue,
        shape = shape,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Default.EditNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = message,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (saveDraftLabel != null && onSaveDraftAndClose != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onContinue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unsaved_dialog_continue_button"),
                        shape = if (isTactical) CutCornerShape(6.dp) else RoundedCornerShape(10.dp)
                    ) {
                        Text(continueLabel, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSaveDraftAndClose,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unsaved_dialog_save_draft_button"),
                        shape = if (isTactical) CutCornerShape(6.dp) else RoundedCornerShape(10.dp)
                    ) {
                        Text(saveDraftLabel, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = onDiscard,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                            .testTag("unsaved_dialog_discard_button")
                    ) {
                        Text(discardLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            if (saveDraftLabel == null || onSaveDraftAndClose == null) {
                Button(
                    onClick = onContinue,
                    shape = if (isTactical) CutCornerShape(6.dp) else RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("unsaved_dialog_continue_button")
                ) {
                    Text(continueLabel, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (saveDraftLabel == null || onSaveDraftAndClose == null) {
                TextButton(
                    onClick = onDiscard,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("unsaved_dialog_discard_button")
                ) {
                    Text(discardLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        modifier = Modifier.testTag("unsaved_input_discard_dialog")
    )
}
