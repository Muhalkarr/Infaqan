package com.example.presentation.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.example.core.zakat.HaulAndHijriAlertEngine
import com.example.presentation.components.DalilCrossLinkDialog
import com.example.presentation.components.HaulAndCashflowProjectionCard
import com.example.presentation.components.HaulAndHijriAlertBanner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.state.AmanahLedgerViewModel
import com.example.ui.theme.White12
import com.example.ui.theme.White38
import com.example.ui.theme.White60
import com.example.ui.theme.White70
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.isTactical
import com.example.ui.theme.TacticalSubScreenHeader
import com.example.core.util.AmanahFormatters
import com.example.ui.theme.CyberNeonGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaulNisabScreen(
    viewModel: AmanahLedgerViewModel,
    onNavigateBack: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    onNavigateToZakatReport: () -> Unit = {},
    onNavigateToZakatMaalAccount: () -> Unit = {},
    onNavigateToNotificationSettings: () -> Unit = {},
    onNavigateToIslamicGrounding: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val alertSummary = remember(
        state.zakatMaalAutoSummary,
        state.journalEntries,
        state.infaqDistributions,
        state.selectedHijriOffset
    ) {
        HaulAndHijriAlertEngine.evaluate(
            summary = state.zakatMaalAutoSummary,
            journalEntries = state.journalEntries,
            infaqDistributions = state.infaqDistributions,
            hijriOffsetDays = state.selectedHijriOffset
        )
    }

    var goldPriceInput by remember(state.goldPricePerGram) {
        mutableStateOf(state.goldPricePerGram.toLong().toString())
    }

    val progress = (state.totalAssets / state.nisabThreshold).toFloat().coerceIn(0.0f, 1.0f)
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "nisab_progress")

    var showDalilDialog by remember { mutableStateOf(false) }

    if (showDalilDialog) {
        DalilCrossLinkDialog(
            topicTitle = "Haul & Nisab Zakat",
            quranTagKeyword = "nisab",
            hadithTagKeyword = "haul",
            qawaidTagKeyword = "haul",
            onDismiss = { showDalilDialog = false },
            onOpenFullFiqhScreen = onNavigateToIslamicGrounding
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (state.themeMode.isTactical) {
                TacticalSubScreenHeader(
                    title = "Kalkulator Haul & Nisab",
                    subCode = "RADAR//NISAB-HAUL-06",
                    onBack = onNavigateBack,
                    trailingActions = {
                        IconButton(
                            onClick = { showDalilDialog = true },
                            modifier = Modifier.testTag("haul_dalil_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Landasan Dalil Haul & Nisab", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("haul_menu_sidebar_button")
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu Sidebar", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                )
            } else {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("haul_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    title = {
                        Text(
                            text = "Kalkulator Haul & Nisab Zakat",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { showDalilDialog = true },
                            modifier = Modifier.testTag("haul_dalil_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Landasan Dalil Haul & Nisab",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("haul_menu_sidebar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Buka Menu Sidebar",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Status Nisab Progress Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (state.isNisabReached) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Batas Nisab Emas (85 Gram)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Rp ${formatRupiah(state.nisabThreshold)}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (state.isNisabReached) MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (state.isNisabReached) "WAJIB ZAKAT (Jika Haul)" else "BELUM WAJIB",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.isNisabReached) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Total Harta Aset Terdata: Rp ${formatRupiah(state.totalAssets)} (${(progress * 100).toInt()}% Nisab)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (state.isNisabReached) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            // 1B. Peringatan Proaktif Hitung Mundur Haul & Pengingat Bulanan Hijriyah
            HaulAndHijriAlertBanner(
                alertSummary = alertSummary,
                onOpenZakatAccount = onNavigateToZakatMaalAccount,
                onOpenNotifications = onNavigateToNotificationSettings,
                isMasked = state.securityConfig.isMaskBalance
            )

            // 2. Haul Method Comparison (Lunar Hijri vs Solar Gregorian)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Metode Haul Zakat Maal",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Kewajiban zakat jika harta bertahan diatas nisab selama 1 tahun haul penuh.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Lunar (Hijriah)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "Tahun Hijriah (Qomariyah)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("354 Hari • Tarif 2,500%", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Rp ${formatRupiah(state.zakatObligationLunar)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Solar (Masehi)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "Tahun Masehi (Syamsiyah)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text("365 Hari • Tarif 2,577%", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Rp ${formatRupiah(state.zakatObligationSolar)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 2B. Proyeksi Saldo Saat Haul 354 Hari & Kebutuhan Dana Darurat
            HaulAndCashflowProjectionCard(
                state = state,
                isMasked = state.securityConfig.isMaskBalance
            )

            // 3. Konfigurasi Harga Emas Pasar
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Pengaturan Harga Emas Terkini",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sesuaikan harga emas per gram untuk memperbarui kalkulasi nisab secara otomatis.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = goldPriceInput,
                        onValueChange = {
                            goldPriceInput = it.filter { char -> char.isDigit() }
                            val newP = goldPriceInput.toDoubleOrNull()
                            if (newP != null && newP > 0) {
                                viewModel.updateGoldPrice(newP)
                            }
                        },
                        label = { Text("Harga Emas per Gram (Rp)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        prefix = { Text("Rp ", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gold_price_input")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val updateTimeStr = if (state.goldPriceLastUpdatedMillis > 0) {
                        AmanahFormatters.formatDateTimeShort(state.goldPriceLastUpdatedMillis)
                    } else {
                        "Standar Acuan BAZNAS"
                    }
                    Text(
                        text = "Terakhir Diperbarui: $updateTimeStr • ${state.goldPriceSource}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Rekomendasi Acuan Pasar Emas Terkini:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            1450000.0 to "Antam 1.45jt",
                            1485000.0 to "Pegadaian 1.485jt",
                            1500000.0 to "Pasar 1.5jt"
                        ).forEach { (presetPrice, label) ->
                            OutlinedButton(
                                onClick = {
                                    goldPriceInput = presetPrice.toLong().toString()
                                    viewModel.updateGoldPriceWithMetadata(presetPrice, label, System.currentTimeMillis())
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Text(label, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onNavigateToZakatMaalAccount,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("haul_nisab_open_zakat_account_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Savings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Kelola Rekening Zakat Wajib & Auto-Sisih",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = onNavigateToZakatReport,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("haul_nisab_open_zakat_report_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Buka Laporan Zakat Lengkap (Nisab, Haul & Fitrah)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}
