package com.example.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.report.PdfContentPreset
import com.example.core.report.PdfDefaultDatePreset
import com.example.core.security.AutoLockInterval
import com.example.core.state.AmanahLedgerViewModel
import com.example.core.sync.SyncStateStatus
import com.example.core.util.AmanahFormatters
import com.example.presentation.components.ShimmerListSkeleton

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: AmanahLedgerViewModel,
    onNavigateBack: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showEditGoldPriceDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showClearDummyConfirmDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showPdfDefaultEditorDialog by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    var tempUserName by remember(state.userNameKasMukmin) { mutableStateOf(state.userNameKasMukmin) }
    var tempStartDay by remember(state.startDayOfMonth) { mutableIntStateOf(state.startDayOfMonth) }
    var tempCurrency by remember(state.primaryCurrencySymbol) { mutableStateOf(state.primaryCurrencySymbol) }
    var tempGoldPrice by remember(state.goldPricePerGram) { mutableStateOf(state.goldPricePerGram.toLong().toString()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Pengaturan Aplikasi",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tersimpan Permanen di Perangkat (DataStore)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("settings_menu_sidebar_button")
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
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // Storage persistence banner & Room Database Sync / Backup Status Indicator
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("room_database_status_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storage,
                                    contentDescription = "Room Database Status",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Database Room Lokal",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "Tersimpan Permanen",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Seluruh jurnal & preferensi tersimpan di penyimpanan internal ponsel.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        // Status rows
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Integritas Data SQLite",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${state.journalEntries.size} Jurnal • ${state.wallets.size} Kantong",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = when (syncState.status) {
                                        SyncStateStatus.SYNCING -> Icons.Default.CloudSync
                                        SyncStateStatus.SUCCESS -> Icons.Default.CloudDone
                                        SyncStateStatus.ERROR -> Icons.Default.CloudOff
                                        else -> Icons.Default.SdCard
                                    },
                                    contentDescription = null,
                                    tint = when (syncState.status) {
                                        SyncStateStatus.SYNCING -> MaterialTheme.colorScheme.secondary
                                        SyncStateStatus.SUCCESS -> MaterialTheme.colorScheme.primary
                                        SyncStateStatus.ERROR -> Color(0xFFEF4444)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Status Cadangan / Cloud",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = when (syncState.status) {
                                    SyncStateStatus.SYNCING -> "Sedang Menyinkronkan..."
                                    SyncStateStatus.SUCCESS -> "Tersinkron (${syncState.lastSyncedTimeString})"
                                    SyncStateStatus.ERROR -> "Offline / Lokal Aman"
                                    else -> "Tersimpan Lokal (Siap Cadang)"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when (syncState.status) {
                                    SyncStateStatus.SYNCING -> MaterialTheme.colorScheme.secondary
                                    SyncStateStatus.SUCCESS -> MaterialTheme.colorScheme.primary
                                    SyncStateStatus.ERROR -> Color(0xFFEF4444)
                                    else -> MaterialTheme.colorScheme.secondary
                                }
                            )
                        }
                    }
                }
            }

            // 0. Kustomisasi Modul & Fitur
            item {
                com.example.presentation.screens.settings.FeatureCustomizationSettingsSection(
                    state = state,
                    onApplyPreset = { viewModel.applyFeaturePreset(it) },
                    onUpdateConfig = { viewModel.updateFeatureVisibilityConfig(it) },
                    onSetDisplayMode = { viewModel.setAppDisplayMode(it) }
                )
            }

            // 0B. Default Isi & Periode Laporan PDF
            item {
                val pdfCfg = state.pdfEditorialConfig
                val matchedContentPreset = pdfCfg.detectContentPreset()
                SettingsSectionCard(
                    title = "Default Isi Laporan PDF",
                    icon = Icons.Default.PictureAsPdf
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Gaya ${pdfCfg.stylePreset.badge} • ${pdfCfg.buildDefaultSummaryText()}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Pilih preset cepat atau atur 13 bagian konten & batas entri agar tidak perlu mengatur ulang saat ekspor.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Preset Kelengkapan Isi:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PdfContentPreset.entries.forEach { preset ->
                                val selected = matchedContentPreset == preset
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        viewModel.updatePdfEditorialConfig(pdfCfg.withContentPreset(preset))
                                    },
                                    label = { Text(preset.shortLabel, fontSize = 11.sp) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("settings_pdf_content_preset_${preset.name}")
                                )
                            }
                        }
                        Text(
                            text = "Periode Default Ekspor:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PdfDefaultDatePreset.entries.forEach { datePreset ->
                                val selected = pdfCfg.defaultDateRangePreset == datePreset
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        viewModel.updatePdfEditorialConfig(
                                            pdfCfg.copy(defaultDateRangePreset = datePreset)
                                        )
                                    },
                                    label = { Text(datePreset.shortLabel, fontSize = 11.sp) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("settings_pdf_date_preset_${datePreset.name}")
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { showPdfDefaultEditorDialog = true }
                            .padding(14.dp)
                            .testTag("settings_open_pdf_default_editor_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Atur Bagian, Judul, Batas Jurnal & Pratinjau PDF",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Aktifkan/sembunyikan sub-bab, rincian D/K, dompet Rp 0 & catatan penutup",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Buka Editor Default PDF",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 1. Profil & Kas Mukmin
            item {
                SettingsSectionCard(
                    title = "Profil & Entitas Kas",
                    icon = Icons.Default.Person
                ) {
                    SettingsRowItem(
                        title = "Nama Profil Kas",
                        subtitle = state.userNameKasMukmin,
                        trailingContent = {
                            IconButton(onClick = {
                                tempUserName = state.userNameKasMukmin
                                tempStartDay = state.startDayOfMonth
                                tempCurrency = state.primaryCurrencySymbol
                                showEditProfileDialog = true
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Profil",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsRowItem(
                        title = "Mata Uang Utama",
                        subtitle = "Simbol: ${state.primaryCurrencySymbol} (Indonesian Rupiah)"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsRowItem(
                        title = "Tanggal Awal Buku Kas",
                        subtitle = "Tanggal ${state.startDayOfMonth} setiap bulan kalender"
                    )
                }
            }

            // 2. Standar Nisab & Harga Emas
            item {
                SettingsSectionCard(
                    title = "Standar Nisab & Haul Zakat",
                    icon = Icons.Default.MonetizationOn
                ) {
                    SettingsRowItem(
                        title = "Harga Acuan Emas Murni",
                        subtitle = "Rp ${formatNumberRp(state.goldPricePerGram)} / gram",
                        trailingContent = {
                            IconButton(onClick = {
                                tempGoldPrice = state.goldPricePerGram.toLong().toString()
                                showEditGoldPriceDialog = true
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Ubah Harga Emas",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsRowItem(
                        title = "Batas Nisab Harta (85 Gram Emas)",
                        subtitle = "Rp ${formatNumberRp(state.nisabThreshold)} (Dihitung otomatis)"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsRowItem(
                        title = "Koreksi Kalender Hijriah",
                        subtitle = if (state.selectedHijriOffset == 0) "Sesuai Standar Kemenag RI (0 hari)"
                        else "${if (state.selectedHijriOffset > 0) "+" else ""}${state.selectedHijriOffset} hari penyesuaian",
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { viewModel.updateHijriOffset(state.selectedHijriOffset - 1) },
                                    enabled = state.selectedHijriOffset > -2
                                ) {
                                    Text("-1", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                TextButton(
                                    onClick = { viewModel.updateHijriOffset(state.selectedHijriOffset + 1) },
                                    enabled = state.selectedHijriOffset < 2
                                ) {
                                    Text("+1", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    )
                }
            }

            // 3. Aturan Infaq & Virtual Vault
            item {
                SettingsSectionCard(
                    title = "Aturan Infaq & Virtual Vault",
                    icon = Icons.Default.VolunteerActivism
                ) {
                    SettingsRowToggle(
                        title = "Otomatis Potong Infaq Kasab",
                        subtitle = "Setiap pemasukan gaji/usaha otomatis disisihkan ke Virtual Vault",
                        isChecked = state.isAutoDeductInfaqEnabled,
                        onCheckedChange = { viewModel.updateAutoDeductInfaq(it) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tarif Default Infaq Kasab",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(state.defaultInfaqRate * 100).toInt()}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Slider(
                            value = (state.defaultInfaqRate * 100).toFloat(),
                            onValueChange = { viewModel.updateDefaultInfaqRate(it.toDouble() / 100.0) },
                            valueRange = 1f..25f,
                            steps = 23,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.secondary,
                                activeTrackColor = MaterialTheme.colorScheme.secondary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsRowToggle(
                        title = "Peringatan Israf (Boros)",
                        subtitle = "Notifikasi jika belanja konsumsi mendekati ${state.israfWarningThresholdPercent}% batas anggaran",
                        isChecked = state.israfWarningThresholdPercent > 0,
                        onCheckedChange = { enabled ->
                            viewModel.updateIsrafWarningThreshold(if (enabled) 80 else 0)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsRowToggle(
                        title = "Penegakan Anggaran Ketat",
                        subtitle = "Tampilkan peringatan tegas saat mencatat transaksi di atas pagu kategori",
                        isChecked = state.isStrictBudgetEnforced,
                        onCheckedChange = { viewModel.updateStrictBudgetEnforced(it) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsRowToggle(
                        title = "Proteksi Saldo Defisit (Cegah Saldo Minus)",
                        subtitle = if (state.isDeficitProtectionEnabled)
                            "Mode Disiplin: Tolak transaksi jika saldo kas/bank tidak mencukupi"
                        else
                            "Mode Fleksibel: Izinkan saldo menjadi minus dengan konfirmasi",
                        isChecked = state.isDeficitProtectionEnabled,
                        onCheckedChange = { viewModel.updateDeficitProtectionEnabled(it) }
                    )
                }
            }

            // 4. Ibadah & Sedekah Subuh
            item {
                SettingsSectionCard(
                    title = "Ibadah & Motivasi Harian",
                    icon = Icons.Default.VolunteerActivism
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Target Sedekah Subuh Streak",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${state.sedekahSubuhTargetDays} Hari",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = state.sedekahSubuhTargetDays.toFloat().coerceIn(1f, 365f),
                            onValueChange = { viewModel.updateSedekahSubuhTargetDays(it.toInt().coerceIn(1, 365)) },
                            valueRange = 1f..365f,
                            steps = 363,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(7, 21, 30, 40, 100, 365).forEach { d ->
                                val isSel = state.sedekahSubuhTargetDays == d
                                androidx.compose.material3.Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { viewModel.updateSedekahSubuhTargetDays(d) }
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$d H",
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsRowToggle(
                        title = "Hadits Hikmah Harian",
                        subtitle = "Tampilkan petikan hadits & motivasi syariah di beranda",
                        isChecked = state.showDailyHadith,
                        onCheckedChange = { viewModel.updateShowDailyHadith(it) }
                    )
                }
            }

            // 5. Tampilan & Aksesibilitas
            item {
                SettingsSectionCard(
                    title = "Tampilan & Aksesibilitas",
                    icon = Icons.Default.Brightness4
                ) {
                    SettingsRowToggle(
                        title = "Ikuti Sistem Ponsel (Otomatis)",
                        subtitle = if (state.themeMode == com.example.ui.theme.AppThemeMode.FOLLOW_SYSTEM)
                            "Otomatis berganti mode terang/gelap mengikuti pengaturan HP"
                        else
                            "Tema saat ini dikunci manual oleh pengguna",
                        isChecked = state.themeMode == com.example.ui.theme.AppThemeMode.FOLLOW_SYSTEM,
                        onCheckedChange = { isAuto ->
                            viewModel.setFollowSystemTheme(isAuto)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    val systemIsDark = androidx.compose.foundation.isSystemInDarkTheme()
                    val effectiveIsDark = when (state.themeMode) {
                        com.example.ui.theme.AppThemeMode.FOLLOW_SYSTEM -> systemIsDark
                        com.example.ui.theme.AppThemeMode.TACTICAL_CYBER,
                        com.example.ui.theme.AppThemeMode.ELEGANT_DARK,
                        com.example.ui.theme.AppThemeMode.HIGH_CONTRAST_DARK -> true
                        else -> false
                    }
                    SettingsRowToggle(
                        title = "Mode Gelap (Dark Mode)",
                        subtitle = when (state.themeMode) {
                            com.example.ui.theme.AppThemeMode.TACTICAL_CYBER -> "Tema Protokol Taktis (Gelap // Cyber Terminal) aktif"
                            com.example.ui.theme.AppThemeMode.TACTICAL_LIGHT -> "Tema Protokol Taktis (Terang // Clean Lab) aktif"
                            com.example.ui.theme.AppThemeMode.ELEGANT_DARK -> "Tema gelap Islami aktif (Emerald-Dark)"
                            com.example.ui.theme.AppThemeMode.LIGHT_MODE -> "Tema terang aktif"
                            com.example.ui.theme.AppThemeMode.HIGH_CONTRAST_LIGHT, com.example.ui.theme.AppThemeMode.HIGH_CONTRAST_DARK -> "Tema kontras tinggi aktif"
                            com.example.ui.theme.AppThemeMode.FOLLOW_SYSTEM -> if (effectiveIsDark) "Mengikuti sistem: Gelap" else "Mengikuti sistem: Terang"
                        },
                        isChecked = effectiveIsDark,
                        onCheckedChange = { viewModel.toggleDarkMode() }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsRowToggle(
                        title = "Kontras Tinggi (High Contrast)",
                        subtitle = "Meningkatkan ketajaman teks dan garis batas untuk kemudahan membaca",
                        isChecked = state.isHighContrast,
                        onCheckedChange = { viewModel.toggleHighContrast() }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsRowToggle(
                        title = "Privasi Saldo (Mask Balance)",
                        subtitle = "Samarkan nilai saldo dengan asteris (Rp ••••••)",
                        isChecked = state.securityConfig.isMaskBalance,
                        onCheckedChange = { viewModel.toggleBalancePrivacy() }
                    )
                }
            }

            // 6. Keamanan & Kunci Aplikasi
            item {
                SettingsSectionCard(
                    title = "Keamanan & Kunci Aplikasi",
                    icon = Icons.Default.Shield
                ) {
                    SettingsRowToggle(
                        title = "Kunci PIN Aplikasi",
                        subtitle = if (state.securityConfig.isPinEnabled) "PIN keamanan 6-digit aktif" else "Kunci PIN belum diaktifkan",
                        isChecked = state.securityConfig.isPinEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                newPinInput = ""
                                pinError = null
                                showPinSetupDialog = true
                            } else {
                                viewModel.disablePinLock()
                            }
                        }
                    )
                    if (state.securityConfig.isPinEnabled) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        SettingsRowToggle(
                            title = "Autentikasi Biometrik (Sidik Jari)",
                            subtitle = "Gunakan sidik jari atau Face Unlock untuk membuka aplikasi",
                            isChecked = state.securityConfig.isBiometricEnabled,
                            onCheckedChange = { viewModel.toggleBiometric(it) }
                        )
                    }
                }
            }

            // 7. Reset Pengaturan
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showClearDummyConfirmDialog = true },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hapus Semua Data Dummy (Buku Kas Bersih)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Hapus data contoh transaksi, anggaran, kantong, & hutang piutang",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            viewModel.loadDummyData()
                        },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Muat Ulang Data Contoh / Dummy",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Tampilkan kembali simulasi lengkap seluruh fitur syariah",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showResetConfirmDialog = true },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kembalikan Preferensi Bawaan",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Mengatur ulang semua preferensi lokal ke setelan standar",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    // Dialog Edit Profil
    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = {
                Text("Ubah Profil Kas Mukmin", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = tempUserName,
                        onValueChange = { tempUserName = it },
                        label = { Text("Nama Kas / Keluarga") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tempCurrency,
                        onValueChange = { tempCurrency = it },
                        label = { Text("Simbol Mata Uang") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempUserName.isNotBlank()) {
                            viewModel.updateUserName(tempUserName.trim())
                        }
                        if (tempCurrency.isNotBlank()) {
                            viewModel.updateCurrencySymbol(tempCurrency.trim())
                        }
                        showEditProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog Edit Harga Emas
    if (showEditGoldPriceDialog) {
        AlertDialog(
            onDismissRequest = { showEditGoldPriceDialog = false },
            title = {
                Text("Ubah Acuan Harga Emas", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Harga per gram emas murni (24 Karat) digunakan untuk menghitung nisab zakat maal & haul otomatis.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = tempGoldPrice,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) {
                                tempGoldPrice = input
                            }
                        },
                        label = { Text("Harga per gram (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            cursorColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = tempGoldPrice.toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            viewModel.updateGoldPrice(parsed)
                        }
                        showEditGoldPriceDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditGoldPriceDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog Setup PIN Baru
    if (showPinSetupDialog) {
        var recoveryQuestionInput by remember { mutableStateOf("Nama kota kelahiran Anda?") }
        var recoveryAnswerInput by remember { mutableStateOf("") }
        var confirmPinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = {
                Text("Setel PIN Keamanan Baru", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Masukkan 6 digit angka rahasia dan jawaban pemulihan untuk keamanan akun.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { if (it.length <= 6 && it.all { char -> char.isDigit() }) { newPinInput = it; pinError = null } },
                        label = { Text("PIN 6 Digit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { if (it.length <= 6 && it.all { char -> char.isDigit() }) { confirmPinInput = it; pinError = null } },
                        label = { Text("Konfirmasi PIN 6 Digit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = recoveryQuestionInput,
                        onValueChange = { recoveryQuestionInput = it; pinError = null },
                        label = { Text("Pertanyaan Pemulihan") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = recoveryAnswerInput,
                        onValueChange = { recoveryAnswerInput = it; pinError = null },
                        label = { Text("Jawaban Pemulihan") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError != null) {
                        Text(
                            text = pinError ?: "",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            newPinInput.length != 6 -> pinError = "PIN harus tepat 6 digit angka."
                            newPinInput != confirmPinInput -> pinError = "Konfirmasi PIN tidak cocok."
                            recoveryQuestionInput.trim().isEmpty() -> pinError = "Pertanyaan pemulihan wajib diisi."
                            recoveryAnswerInput.trim().isEmpty() -> pinError = "Jawaban pemulihan wajib diisi."
                            else -> {
                                viewModel.enablePin(newPinInput, recoveryQuestionInput.trim(), recoveryAnswerInput.trim())
                                showPinSetupDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Aktifkan PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog Clear Dummy Confirm
    if (showClearDummyConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearDummyConfirmDialog = false },
            title = {
                Text("Hapus Semua Data Dummy?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("Semua data contoh (transaksi kas, anggaran belanja, kantong kas, target ibadah, hutang/piutang qardh, dan sedekah subuh) akan dihapus sehingga buku kas Anda bersih untuk mulai mencatat keuangan pribadi.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllDummyData()
                        showClearDummyConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Ya, Hapus Data Dummy")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDummyConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog Reset Confirm
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = {
                Text("Kembalikan Setelan Pabrik?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("Semua preferensi tampilan dan konfigurasi lokal akan dikembalikan ke nilai awal.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetAllSettingsToDefault()
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showPdfDefaultEditorDialog) {
        PdfEditorialPreviewDialog(
            target = PdfReportTarget.ALL_IN_ONE,
            uiState = state,
            initialTab = 1,
            dateRange = state.pdfEditorialConfig.defaultDateRangePreset.toPdfDateRange(state.selectedHijriOffset),
            onDismiss = { showPdfDefaultEditorDialog = false },
            onSaveAsDefault = { newConfig ->
                viewModel.updatePdfEditorialConfig(newConfig)
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            content()
        }
    }
}

@Composable
private fun SettingsRowItem(
    title: String,
    subtitle: String,
    trailingContent: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        }
    }
}

@Composable
private fun SettingsRowToggle(
    title: String,
    subtitle: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!isChecked) }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = Color.Gray,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

private fun formatNumberRp(value: Double): String {
    return try {
        AmanahFormatters.formatNumber(value)
    } catch (_: Exception) {
        value.toLong().toString()
    }
}
