package com.example.presentation.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.auth.AmanahAuthState
import com.example.core.auth.AuthStatus
import com.example.core.state.AmanahLedgerViewModel
import com.example.core.sync.FamilyInviteQrDecoder
import com.example.core.sync.FamilyLedgerManager
import com.example.core.sync.FamilyLedgerUiState
import com.example.core.sync.FamilySharedGoal
import com.example.core.util.AmanahFormatters
import java.io.File
import kotlinx.coroutines.launch

@Composable
internal fun SharedFamilyLedgerTab(
    viewModel: AmanahLedgerViewModel,
    authState: AmanahAuthState,
    familyState: FamilyLedgerUiState,
    onOpenGoogleLogin: () -> Unit
) {
    val context = LocalContext.current
    val nf = AmanahFormatters.numberFormat()
    val scope = rememberCoroutineScope()
    var newFamilyName by remember { mutableStateOf("") }
    var newFamilyNote by remember { mutableStateOf("") }
    var joinInviteCode by remember { mutableStateOf("") }
    var isDecodingQr by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showAddEntryDialog by remember { mutableStateOf(false) }
    var showQrInviteDialog by remember { mutableStateOf(false) }

    fun handleQrImageUri(uri: Uri) {
        scope.launch {
            isDecodingQr = true
            val decoded = FamilyInviteQrDecoder.decodeFromUri(context, uri)
            isDecodingQr = false
            val extracted = decoded?.let { FamilyInviteQrDecoder.extractInviteCode(it) ?: it }
            if (!extracted.isNullOrBlank() && extracted.length >= 4) {
                joinInviteCode = extracted.uppercase()
                viewModel.joinFamilyByCode(extracted.uppercase())
                viewModel.appStateNotifier.notify(
                    "QR Undangan Terbaca",
                    "Memproses undangan dengan kode ${extracted.uppercase()}..."
                )
            } else {
                viewModel.appStateNotifier.notify(
                    "QR Tidak Dikenali",
                    "Pastikan gambar atau foto kartu undangan QR Kas Keluarga terlihat jelas dan terang."
                )
            }
        }
    }

    val pickQrImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) handleQrImageUri(uri)
    }

    val takeQrPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            handleQrImageUri(uri)
        }
    }

    fun launchCameraQrCapture() {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val tmpFile = File(dir, "qr_scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tmpFile)
        pendingCameraUri = uri
        takeQrPhotoLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraQrCapture()
        } else {
            viewModel.appStateNotifier.notify(
                "Izin Kamera Ditolak",
                "Aktifkan izin kamera atau gunakan tombol 'Pilih Gambar QR' dari galeri."
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (authState.status != AuthStatus.AUTHENTICATED) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buku Kas Keluarga Bersama", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Text(
                        text = "Masuk dengan akun Google untuk membuat kelompok kas keluarga dengan kode undangan aman, target tabungan bersama, persetujuan pengeluaran besar, dan izin peran anggota.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onOpenGoogleLogin,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("family_open_login_button")
                    ) {
                        Text("Buka Tab Login Google")
                    }
                }
            }
            return@Column
        }

        val activeFamily = familyState.activeFamily
        if (activeFamily == null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.GroupAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buat Kelompok Kas Keluarga", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    OutlinedTextField(
                        value = newFamilyName,
                        onValueChange = { newFamilyName = it },
                        label = { Text("Nama Keluarga / Rumah Tangga") },
                        placeholder = { Text("Contoh: Keluarga Barokah") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_family_name_input")
                    )
                    OutlinedTextField(
                        value = newFamilyNote,
                        onValueChange = { newFamilyNote = it },
                        label = { Text("Catatan Amanah (Opsional)") },
                        placeholder = { Text("Pos belanja dapur, tagihan rumah, dan infaq bulanan") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { viewModel.createFamilyGroup(newFamilyName, newFamilyNote) },
                        enabled = newFamilyName.isNotBlank() && !familyState.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("create_family_group_button")
                    ) {
                        Text("Buat & Dapatkan Kode Undangan", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Gabung dengan Kode Undangan", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = joinInviteCode,
                        onValueChange = { joinInviteCode = it.uppercase() },
                        label = { Text("Kode Undangan 6 Karakter") },
                        placeholder = { Text("Contoh: AMN7K2") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_family_code_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    launchCameraQrCapture()
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            enabled = !isDecodingQr && !familyState.isLoading,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("family_scan_qr_camera_button")
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Scan QR Kamera", fontSize = 11.5.sp, maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                pickQrImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isDecodingQr && !familyState.isLoading,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("family_pick_qr_image_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pilih Gambar QR", fontSize = 11.5.sp, maxLines = 1)
                        }
                    }
                    if (isDecodingQr) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedButton(
                        onClick = { viewModel.joinFamilyByCode(joinInviteCode) },
                        enabled = joinInviteCode.trim().length >= 4 && !familyState.isLoading && !isDecodingQr,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("join_family_group_button")
                    ) {
                        Text("Gabung Kas Keluarga", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            val isOwner = activeFamily.ownerUid == authState.user.uid
            val isCurrentUserReadOnly = activeFamily.isMemberReadOnly(authState.user.uid)
            var showBudgetDialog by remember { mutableStateOf(false) }
            var showThresholdDialog by remember { mutableStateOf(false) }
            var showAddGoalDialog by remember { mutableStateOf(false) }
            var goalToContribute by remember { mutableStateOf<FamilySharedGoal?>(null) }
            var memberToRemoveUid by remember { mutableStateOf<String?>(null) }

            val budgetSummary = remember(familyState.sharedEntries, activeFamily.monthlyBudgetIdr) {
                FamilyLedgerManager.computeMonthlyBudgetSummary(
                    entries = familyState.sharedEntries.filter { !it.isRejected },
                    monthlyBudgetIdr = activeFamily.monthlyBudgetIdr
                )
            }

            if (showBudgetDialog) {
                var budgetInput by remember(activeFamily.monthlyBudgetIdr) {
                    mutableStateOf(if (activeFamily.monthlyBudgetIdr > 0.0) activeFamily.monthlyBudgetIdr.toLong().toString() else "")
                }
                AlertDialog(
                    onDismissRequest = { showBudgetDialog = false },
                    title = { Text("Atur Anggaran Bulanan Keluarga", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                    text = {
                        OutlinedTextField(
                            value = budgetInput,
                            onValueChange = { ch -> budgetInput = ch.filter { it.isDigit() } },
                            label = { Text("Batas Pengeluaran / Bulan (Rp)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("family_budget_dialog_input")
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.updateFamilyMonthlyBudget(budgetInput.toDoubleOrNull() ?: 0.0)
                                showBudgetDialog = false
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("family_budget_dialog_save")
                        ) { Text("Simpan") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showBudgetDialog = false }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Batal") }
                    }
                )
            }

            if (showThresholdDialog) {
                var thresholdInput by remember(activeFamily.approvalThresholdIdr) {
                    mutableStateOf(if (activeFamily.approvalThresholdIdr > 0.0) activeFamily.approvalThresholdIdr.toLong().toString() else "")
                }
                AlertDialog(
                    onDismissRequest = { showThresholdDialog = false },
                    title = { Text("Batas Persetujuan Pengeluaran", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Pengeluaran anggota di atas nominal ini akan masuk antrian persetujuan pengurus. Isi 0 untuk menonaktifkan.",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = thresholdInput,
                                onValueChange = { ch -> thresholdInput = ch.filter { it.isDigit() } },
                                label = { Text("Ambang Nominal (Rp)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().testTag("family_threshold_input")
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.updateFamilyApprovalThreshold(thresholdInput.toDoubleOrNull() ?: 0.0)
                                showThresholdDialog = false
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("family_threshold_save")
                        ) { Text("Simpan") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showThresholdDialog = false }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Batal") }
                    }
                )
            }

            if (showAddGoalDialog) {
                var goalTitle by remember { mutableStateOf("") }
                var goalTarget by remember { mutableStateOf("") }
                var goalHijri by remember { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = { showAddGoalDialog = false },
                    title = { Text("Target Tabungan Bersama", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = goalTitle,
                                onValueChange = { goalTitle = it },
                                label = { Text("Nama Target (misal: Qurban Keluarga)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("family_goal_title_input")
                            )
                            OutlinedTextField(
                                value = goalTarget,
                                onValueChange = { ch -> goalTarget = ch.filter { it.isDigit() } },
                                label = { Text("Target Nominal (Rp)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().testTag("family_goal_target_input")
                            )
                            OutlinedTextField(
                                value = goalHijri,
                                onValueChange = { goalHijri = it },
                                label = { Text("Target Hijriyah (Opsional)") },
                                placeholder = { Text("Dzulhijjah 1448") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val targetAmt = goalTarget.toDoubleOrNull() ?: 0.0
                                if (goalTitle.isNotBlank() && targetAmt > 0.0) {
                                    viewModel.createFamilySharedGoal(goalTitle, targetAmt, goalHijri)
                                    showAddGoalDialog = false
                                }
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("family_goal_save_button")
                        ) { Text("Buat Target") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddGoalDialog = false }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Batal") }
                    }
                )
            }

            goalToContribute?.let { targetGoal ->
                var contribText by remember(targetGoal.id) { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = { goalToContribute = null },
                    title = { Text("Setor ke ${targetGoal.title}", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                    text = {
                        OutlinedTextField(
                            value = contribText,
                            onValueChange = { ch -> contribText = ch.filter { it.isDigit() } },
                            label = { Text("Nominal Kontribusi (Rp)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("family_goal_contrib_input")
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val delta = contribText.toDoubleOrNull() ?: 0.0
                                if (delta > 0.0) {
                                    viewModel.contributeFamilySharedGoal(targetGoal.id, delta)
                                    goalToContribute = null
                                }
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("family_goal_contrib_save")
                        ) { Text("Setor") }
                    },
                    dismissButton = {
                        TextButton(onClick = { goalToContribute = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Batal") }
                    }
                )
            }

            memberToRemoveUid?.let { targetUid ->
                val targetName = familyState.sharedEntries.firstOrNull { it.authorUid == targetUid }?.authorName
                    ?: "Anggota (${targetUid.take(6)})"
                AlertDialog(
                    onDismissRequest = { memberToRemoveUid = null },
                    title = { Text("Keluarkan Anggota?") },
                    text = { Text("$targetName akan langsung kehilangan akses baca dan tulis ke buku kas keluarga ini.") },
                    confirmButton = {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            onClick = {
                                viewModel.removeFamilyMember(targetUid)
                                memberToRemoveUid = null
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("confirm_remove_family_member")
                        ) { Text("Keluarkan") }
                    },
                    dismissButton = {
                        TextButton(onClick = { memberToRemoveUid = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Batal") }
                    }
                )
            }

            if (showQrInviteDialog) {
                val qrBitmap = remember(activeFamily.inviteCode) {
                    com.example.core.sync.FamilyInviteQrRenderer.renderQrBitmap("INFAQAN-FAMILY:${activeFamily.inviteCode}", 460)
                }
                AlertDialog(
                    onDismissRequest = { showQrInviteDialog = false },
                    title = { Text("Kartu QR Undangan", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
                    text = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Kode QR undangan ${activeFamily.inviteCode}",
                                modifier = Modifier.size(210.dp)
                            )
                            Text(
                                text = activeFamily.inviteCode,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Bagikan kartu gambar ini ke anggota keluarga agar mereka dapat langsung bergabung ke ${activeFamily.name}.",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val ok = com.example.core.sync.FamilyInviteQrRenderer.shareInviteCard(
                                    context, activeFamily.name, activeFamily.inviteCode
                                )
                                if (!ok) {
                                    viewModel.appStateNotifier.notify("Gagal Berbagi", "Tidak dapat membuat kartu QR.")
                                }
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("share_family_qr_card_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bagikan Kartu")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showQrInviteDialog = false }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                            Text("Tutup")
                        }
                    }
                )
            }

            // Header Active Family Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("active_family_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeFamily.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                text = "Pengurus: ${activeFamily.ownerName} • ${activeFamily.memberUids.size} anggota terhubung",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = when {
                                    isOwner -> "Peran Anda: Pengurus (Kontrol Penuh)"
                                    isCurrentUserReadOnly -> "Peran Anda: Anggota (Hanya Baca)"
                                    else -> "Peran Anda: Anggota (Baca & Catat)"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCurrentUserReadOnly) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                        Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = activeFamily.inviteCode,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Kode Undangan Keluarga", activeFamily.inviteCode))
                                viewModel.appStateNotifier.notify("Kode Disalin", "Kode undangan ${activeFamily.inviteCode} siap dibagikan.")
                            },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Salin Kode", fontSize = 12.sp)
                        }
                        if (!isCurrentUserReadOnly) {
                            Button(
                                onClick = { showAddEntryDialog = true },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("add_family_entry_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Bagikan Catatan", fontSize = 12.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showQrInviteDialog = true },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("open_family_qr_button")
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kartu QR", fontSize = 11.sp, maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                val ok = com.example.core.sync.FamilyLedgerExporter.exportAndSharePdf(
                                    context, activeFamily, familyState.sharedEntries, familyState.sharedGoals
                                )
                                if (!ok) viewModel.appStateNotifier.notify("Gagal Ekspor", "Tidak dapat membuat PDF Kas Keluarga.")
                            },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("export_family_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF", fontSize = 11.sp, maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                val ok = com.example.core.sync.FamilyLedgerExporter.exportAndShareCsv(
                                    context, activeFamily, familyState.sharedEntries, familyState.sharedGoals
                                )
                                if (!ok) viewModel.appStateNotifier.notify("Gagal Ekspor", "Tidak dapat membuat CSV Kas Keluarga.")
                            },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("export_family_csv_button")
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("CSV", fontSize = 11.sp, maxLines = 1)
                        }
                    }

                    if (isCurrentUserReadOnly) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Akses Anda dibatasi ke mode Hanya Baca oleh pengurus keluarga.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    var workerCfg by remember {
                        mutableStateOf(com.example.core.worker.MarketAndApprovalSyncWorker.loadConfig(context))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Peringatan Persetujuan Tertunda", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Ingatkan harian di latar belakang jika ada pengeluaran menunggu persetujuan",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = workerCfg.notifyPendingApprovals,
                            onCheckedChange = { enabled ->
                                workerCfg = com.example.core.worker.MarketAndApprovalSyncWorker.updateConfig(
                                    context = context,
                                    notifyPendingApprovals = enabled
                                )
                            },
                            modifier = Modifier.testTag("toggle_family_pending_approval_alerts")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Pemasukan", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Rp ${nf.format(familyState.totalSharedIncome)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Column {
                            Text("Pengeluaran", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Rp ${nf.format(familyState.totalSharedExpense)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Infaq Keluarga", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Rp ${nf.format(familyState.totalSharedInfaq)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            // Pending Approval Queue Card
            val pendingEntries = familyState.sharedEntries.filter { it.isPendingApproval }
            if (pendingEntries.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("family_pending_approvals_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Text("Menunggu Persetujuan Pengurus (${pendingEntries.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        pendingEntries.forEach { pe ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pe.title, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                            Text("${pe.authorName} • ${pe.categoryLabel}", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("${pe.currencyCode} ${nf.format(pe.amount)}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    }
                                    if (isOwner) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { viewModel.reviewFamilyEntryApproval(pe.id, true) },
                                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("approve_entry_${pe.id}")
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Setujui", fontSize = 11.5.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.reviewFamilyEntryApproval(pe.id, false) },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("reject_entry_${pe.id}")
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Tolak", fontSize = 11.5.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Shared Monthly Budget Card + Approval Threshold Setting
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("family_shared_budget_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anggaran Bulanan Bersama", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                text = if (budgetSummary.monthlyBudgetIdr > 0.0) {
                                    "Target: Rp ${nf.format(budgetSummary.monthlyBudgetIdr)} • Terpakai: Rp ${nf.format(budgetSummary.spentThisMonthIdr)}"
                                } else "Belum ditetapkan oleh pengurus keluarga",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isOwner) {
                            IconButton(onClick = { showBudgetDialog = true }, modifier = Modifier.testTag("family_edit_budget_button")) {
                                Icon(Icons.Default.Edit, contentDescription = "Ubah Anggaran Bulanan", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (budgetSummary.monthlyBudgetIdr > 0.0) {
                        LinearProgressIndicator(
                            progress = { budgetSummary.progressRatio },
                            color = if (budgetSummary.isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth().height(7.dp)
                        )
                        Text(
                            text = if (budgetSummary.isOverBudget) {
                                "Melebihi anggaran sebesar Rp ${nf.format(-budgetSummary.remainingIdr)}"
                            } else "Sisa anggaran bulan ini: Rp ${nf.format(budgetSummary.remainingIdr)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (budgetSummary.isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (activeFamily.approvalThresholdIdr > 0.0) {
                                "Persetujuan wajib > Rp ${nf.format(activeFamily.approvalThresholdIdr)}"
                            } else "Persetujuan pengeluaran besar: Nonaktif",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (isOwner) {
                            TextButton(
                                onClick = { showThresholdDialog = true },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("family_edit_threshold_button")
                            ) { Text("Atur Batas", fontSize = 11.5.sp) }
                        }
                    }
                    if (budgetSummary.memberContributions.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text("Kontribusi Bulan Ini per Anggota:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        budgetSummary.memberContributions.forEach { m ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${m.displayName} (${m.entryCount}x)", fontSize = 11.sp)
                                Text(
                                    "Keluar Rp ${nf.format(m.expenseTotal)} • Infaq Rp ${nf.format(m.infaqTotal)}",
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Shared Family Goals Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("family_shared_goals_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text("Target Bersama Keluarga (${familyState.sharedGoals.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        if (!isCurrentUserReadOnly) {
                            TextButton(
                                onClick = { showAddGoalDialog = true },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("family_add_goal_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("Tambah", fontSize = 11.5.sp)
                            }
                        }
                    }
                    if (familyState.sharedGoals.isEmpty()) {
                        Text(
                            "Belum ada target bersama. Buat target seperti Qurban Keluarga, Dana Darurat, atau Tabungan Umrah.",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        familyState.sharedGoals.forEach { goal ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(goal.title, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                            Text(
                                                "Rp ${nf.format(goal.currentAmount)} / Rp ${nf.format(goal.targetAmount)}" +
                                                    if (goal.targetHijri.isNotBlank()) " • ${goal.targetHijri}" else "",
                                                fontSize = 10.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!isCurrentUserReadOnly) {
                                            FilledTonalButton(
                                                onClick = { goalToContribute = goal },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("contribute_goal_${goal.id}")
                                            ) { Text("+Setor", fontSize = 11.sp) }
                                        }
                                        if (isOwner || (!isCurrentUserReadOnly && goal.createdByUid == authState.user.uid)) {
                                            IconButton(onClick = { viewModel.deleteFamilySharedGoal(goal.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Hapus Target", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { goal.progressRatio },
                                        color = if (goal.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.fillMaxWidth().height(6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Owner Member Role & Removal Management
            val nonOwnerMembers = activeFamily.memberUids.filter { it != activeFamily.ownerUid }
            if (isOwner && nonOwnerMembers.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("family_member_roles_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Izin & Anggota (Khusus Pengurus)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        nonOwnerMembers.forEach { memberUid ->
                            val isRo = memberUid in activeFamily.readOnlyMemberUids
                            val displayMemberName = familyState.sharedEntries
                                .firstOrNull { it.authorUid == memberUid }
                                ?.authorName
                                ?: "Anggota (${memberUid.take(6)})"
                            Row(
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(displayMemberName, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (isRo) "Hanya Baca" else "Baca & Catat",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = isRo,
                                    onCheckedChange = { checked -> viewModel.setFamilyMemberReadOnly(memberUid, checked) },
                                    modifier = Modifier.testTag("family_role_readonly_switch_${memberUid.take(8)}")
                                )
                                IconButton(
                                    onClick = { memberToRemoveUid = memberUid },
                                    modifier = Modifier.testTag("family_remove_member_${memberUid.take(8)}")
                                ) {
                                    Icon(Icons.Default.PersonRemove, contentDescription = "Keluarkan $displayMemberName", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Shared Entries List
            if (familyState.sharedEntries.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isCurrentUserReadOnly) "Belum ada catatan transaksi keluarga." else "Belum ada catatan transaksi keluarga. Tekan 'Bagikan Catatan' untuk mulai.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                familyState.sharedEntries.forEach { entry ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    text = "${entry.authorName} • ${entry.categoryLabel} • ${entry.hijriDateString}" +
                                        when (entry.approvalStatus) {
                                            "PENDING" -> " • Menunggu Izin"
                                            "REJECTED" -> " • Ditolak"
                                            else -> ""
                                        },
                                    fontSize = 11.sp,
                                    color = when (entry.approvalStatus) {
                                        "PENDING" -> MaterialTheme.colorScheme.tertiary
                                        "REJECTED" -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Text(
                                text = "${entry.currencyCode} ${nf.format(entry.amount)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = when {
                                    entry.isRejected -> MaterialTheme.colorScheme.outline
                                    entry.entryType == "INCOME" -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (isOwner || (!isCurrentUserReadOnly && entry.authorUid == authState.user.uid)) {
                                IconButton(onClick = { viewModel.deleteFamilySharedEntry(entry.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hapus Catatan Keluarga", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { viewModel.leaveOrDisbandFamily() },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
                Text(if (isOwner) "Bubarkan Kelompok Kas Keluarga" else "Keluar dari Kas Keluarga", fontSize = 12.sp)
            }
        }
    }

    if (showAddEntryDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Belanja Dapur") }
        var amountStr by remember { mutableStateOf("") }
        var entryType by remember { mutableStateOf("EXPENSE") }

        AlertDialog(
            onDismissRequest = { showAddEntryDialog = false },
            title = { Text("Bagikan Catatan Keluarga", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("EXPENSE" to "Belanja", "INCOME" to "Masuk", "INFAQ" to "Infaq").forEach { (key, label) ->
                            val selected = entryType == key
                            OutlinedButton(
                                onClick = { entryType = key },
                                colors = if (selected) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) { Text(label, fontSize = 11.sp) }
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul / Keterangan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategori") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && amt > 0.0) {
                            viewModel.publishFamilySharedEntry(title = title, categoryLabel = category, entryType = entryType, amount = amt)
                            showAddEntryDialog = false
                        }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Bagikan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddEntryDialog = false }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Batal") }
            }
        )
    }
}
