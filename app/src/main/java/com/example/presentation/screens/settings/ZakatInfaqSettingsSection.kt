package com.example.presentation.screens.settings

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
import com.example.ui.theme.isTactical
import com.example.ui.theme.CyberNeonGreen
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.presentation.components.ExperimentalBadge
import androidx.compose.ui.unit.sp
import com.example.core.state.AmanahLedgerUiState
import com.example.core.util.AmanahFormatters
import java.text.NumberFormat

import com.example.core.infaq.InfaqVaultReminderConfig
import com.example.presentation.components.InfaqVaultReminderCard

@Composable
fun InfaqSettingsSection(
    state: AmanahLedgerUiState,
    nf: NumberFormat,
    onSetDefaultInfaqRate: (Double) -> Unit,
    onSetAutoDeductInfaqEnabled: (Boolean) -> Unit,
    onSetVaultMonthlyTarget: (Double) -> Unit,
    onSetSedekahSubuhTargetDays: (Int) -> Unit,
    onUpdateInfaqVaultReminder: (InfaqVaultReminderConfig) -> Unit = {},
    onNavigateToNotificationSettings: () -> Unit = {},
    onSendTestInfaqNotification: () -> Unit = {}
) {
    val isTactical = state.themeMode.isTactical
    val chipShape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(8.dp)
    SettingsSectionCard(
        title = "Infaq, Shadaqah & Sedekah Subuh",
        subtitle = "Pengaturan persentase infaq otomatis dan target filantropi",
        icon = Icons.Default.Savings
    ) {
        // Slider: Default Infaq Rate
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Persentase Infaq Masuk Bawaan",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${(state.defaultInfaqRate * 100).toInt()}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = (state.defaultInfaqRate * 100).toFloat(),
                onValueChange = { onSetDefaultInfaqRate(it.toDouble() / 100.0) },
                valueRange = 1f..20f,
                steps = 18,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("settings_infaq_rate_slider")
            )
            Text(
                text = "💡 Saat mencatat rezeki/gaji, persentase ${(state.defaultInfaqRate * 100).toInt()}% langsung diusulkan untuk disucikan.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

        // Switch: Potong Infaq Otomatis
        SettingsSwitchRow(
            title = "Alokasi Otomatis ke Virtual Infaq Vault",
            subtitle = "Langsung debet ke akun titipan hak mustahiq saat catat pemasukan",
            checked = state.isAutoDeductInfaqEnabled,
            testTag = "settings_auto_infaq_switch",
            onCheckedChange = onSetAutoDeductInfaqEnabled
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

        // Target Bulanan Virtual Infaq Vault
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Target Saldo Infaq Bulanan",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Rp ${nf.format(state.vaultMonthlyTarget.toLong())}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(1000000.0 to "1 Jt", 2500000.0 to "2.5 Jt", 5000000.0 to "5 Jt", 10000000.0 to "10 Jt", 20000000.0 to "20 Jt").forEach { (target, label) ->
                    val isSelected = Math.abs(state.vaultMonthlyTarget - target) < 1.0
                    Surface(
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = chipShape,
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(chipShape)
                            .clickable { onSetVaultMonthlyTarget(target) }
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            var customVaultInput by remember(state.vaultMonthlyTarget) {
                mutableStateOf(state.vaultMonthlyTarget.toLong().toString())
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = customVaultInput,
                onValueChange = { newVal ->
                    val digits = newVal.filter { it.isDigit() }
                    customVaultInput = digits
                    digits.toDoubleOrNull()?.let { target ->
                        if (target > 0) onSetVaultMonthlyTarget(target)
                    }
                },
                label = { Text("Tentukan Target Sendiri (Rp)") },
                placeholder = { Text("cth: 3500000") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("custom_vault_target_input")
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

        // Target Hari Sedekah Subuh
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Target Tantangan Sedekah Subuh",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${state.sedekahSubuhTargetDays} Hari Istiqomah",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isTactical) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(7, 21, 30, 40, 100, 365).forEach { days ->
                    val isSelected = state.sedekahSubuhTargetDays == days
                    val chipAccent = if (isTactical) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    Surface(
                        color = if (isSelected) {
                            chipAccent.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = chipShape,
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.2.dp, chipAccent) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(chipShape)
                            .clickable { onSetSedekahSubuhTargetDays(days) }
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = "$days H",
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) chipAccent else MaterialTheme.colorScheme.onSurface,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            var customDaysInput by remember(state.sedekahSubuhTargetDays) {
                mutableStateOf(state.sedekahSubuhTargetDays.toString())
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = customDaysInput,
                onValueChange = { newVal ->
                    val digits = newVal.filter { it.isDigit() }
                    customDaysInput = digits
                    digits.toIntOrNull()?.let { days ->
                        if (days in 1..365) onSetSedekahSubuhTargetDays(days)
                    }
                },
                label = { Text("Tentukan Target Hari Bebas (1 - 365 Hari)") },
                placeholder = { Text("cth: 60") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("custom_sedekah_days_input")
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

        Surface(
            onClick = onNavigateToNotificationSettings,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            shape = chipShape,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = if (isTactical) 0.6f else 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("btn_open_notification_settings")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(if (isTactical) CutCornerShape(4.dp) else CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pusat Kustomisasi Notifikasi Push",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = state.notificationConfig.summarySubtitle(),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        InfaqVaultReminderCard(
            config = state.infaqVaultReminderConfig,
            vaultBalance = state.virtualInfaqVaultBalance,
            rules = state.rules,
            onUpdateConfig = onUpdateInfaqVaultReminder,
            onSendTestNotification = onSendTestInfaqNotification
        )
    }
}

@Composable
fun ZakatNisabSettingsSection(
    state: AmanahLedgerUiState,
    nf: NumberFormat,
    onEditGoldPriceClick: () -> Unit,
    onNavigateToShariahRules: () -> Unit,
    onSetHijriOffset: (Int) -> Unit,
    onNavigateToZakatMaalAccount: () -> Unit = {}
) {
    SettingsSectionCard(
        title = "Zakat Mal, Haul & Standar Nisab",
        subtitle = "Parameter harga emas acuan dan sinkronisasi penanggalan Hijriyah",
        icon = Icons.Default.VolunteerActivism
    ) {
        // Harga Acuan Emas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onEditGoldPriceClick() }
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Harga Acuan Emas Fisik",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Rp ${nf.format(state.goldPricePerGram)} / gram",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                val updateDateStr = if (state.goldPriceLastUpdatedMillis > 0) {
                    AmanahFormatters.formatDateTimeShort(state.goldPriceLastUpdatedMillis)
                } else {
                    "Standar Acuan BAZNAS"
                }
                Text(
                    text = "Terakhir diperbarui: $updateDateStr • ${state.goldPriceSource}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Ubah Harga Emas",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
        }

        val isTactical = state.themeMode.isTactical
        val cardInnerShape = if (isTactical) CutCornerShape(6.dp) else RoundedCornerShape(10.dp)

        // Nisab Info Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isTactical) 0.7f else 0.45f),
            shape = cardInnerShape,
            border = if (isTactical) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)) else null,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Nisab Zakat Mal Acuan (${state.shariahConfig.goldNisabGram}g Emas • ${state.shariahConfig.selectedMazhab.displayName}):",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Rp ${nf.format(state.nisabThreshold)}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Tombol Akses Pusat Kustomisasi Logika & Parameter Syariah
        Surface(
            onClick = onNavigateToShariahRules,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            shape = cardInnerShape,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = if (isTactical) 0.6f else 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("btn_open_shariah_rules_engine")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(if (isTactical) CutCornerShape(4.dp) else CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Pusat Kustomisasi Logika Syariah",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        ExperimentalBadge(text = "🧪 Eksperimen")
                    }
                    Text(
                        text = "Sesuaikan bobot nisab, tarif zakat, mazhab fikih & nomor SK fatwa",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Tombol Akses Rekening Khusus Zakat Wajib & Nisab Otomatis
        Surface(
            onClick = onNavigateToZakatMaalAccount,
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
            shape = cardInnerShape,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.secondary.copy(alpha = if (isTactical) 0.6f else 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(vertical = 4.dp)
                .testTag("btn_open_zakat_maal_account")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(if (isTactical) CutCornerShape(4.dp) else CircleShape)
                        .background(MaterialTheme.colorScheme.secondary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.VolunteerActivism,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nisab Otomatis & Rekening Zakat Wajib",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Kelola rekening khusus bebas zakat ganda, auto-sisih & penyaluran",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

        // Koreksi Kalender Hijriyah
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Koreksi Kalender Hijriyah (Offset)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (state.selectedHijriOffset >= 0) "+${state.selectedHijriOffset} Hari" else "${state.selectedHijriOffset} Hari",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            val offsetShape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(8.dp)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(-2, -1, 0, 1, 2).forEach { offset ->
                    val isSelected = state.selectedHijriOffset == offset
                    Surface(
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = offsetShape,
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(offsetShape)
                            .clickable { onSetHijriOffset(offset) }
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = if (offset > 0) "+$offset" else "$offset",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
