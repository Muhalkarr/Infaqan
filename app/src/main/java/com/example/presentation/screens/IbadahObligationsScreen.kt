package com.example.presentation.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ibadah.IbadahObligationTab
import com.example.core.ibadah.IbadahObligationsEngine
import com.example.core.ibadah.KafaratType
import com.example.core.ibadah.QurbanAnimalOption
import com.example.core.ibadah.WakafBeneficiarySector
import com.example.core.state.AmanahLedgerViewModel
import com.example.core.util.AmanahFormatters
import com.example.ui.theme.TacticalSubScreenHeader
import com.example.ui.theme.isTactical
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IbadahObligationsScreen(
    viewModel: AmanahLedgerViewModel,
    onNavigateBack: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    onNavigateToVaultHistory: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isTactical = state.themeMode.isTactical
    val isMasked = state.securityConfig.isMaskBalance
    val cardShape = if (isTactical) CutCornerShape(8.dp) else RoundedCornerShape(14.dp)

    var activeTab by remember { mutableStateOf(IbadahObligationTab.FIDYAH) }
    var selectedWalletId by remember(state.wallets) {
        mutableStateOf(state.wallets.firstOrNull()?.id ?: "acc_bank")
    }

    // Fidyah state
    var fidyahDaysText by remember { mutableStateOf("7") }
    var fidyahMealPriceText by remember { mutableStateOf("35000") }
    var fidyahRicePerDayText by remember { mutableStateOf("0.75") }

    // Kafarat state
    var kafaratType by remember { mutableStateOf(KafaratType.SUMPAH_YAMIN) }
    var kafaratMealPriceText by remember { mutableStateOf("35000") }

    // Wakaf state
    var wakafSector by remember { mutableStateOf(WakafBeneficiarySector.MASJID_PENDIDIKAN) }
    var wakafPrincipalText by remember { mutableStateOf("5000000") }
    var wakafYieldText by remember { mutableStateOf("7.5") }
    var wakafYearsText by remember { mutableStateOf("10") }

    // Qurban state
    var qurbanOption by remember { mutableStateOf(QurbanAnimalOption.SAPI_PATUNGAN) }
    var qurbanPriceText by remember { mutableStateOf("24500000") }
    var qurbanSharesText by remember { mutableStateOf("1") }
    var qurbanMonthsText by remember { mutableStateOf("6") }

    val fidyahCalc = remember(fidyahDaysText, fidyahMealPriceText, fidyahRicePerDayText) {
        IbadahObligationsEngine.calculateFidyah(
            missedDays = fidyahDaysText.toIntOrNull() ?: 0,
            mealCostPerDayIdr = fidyahMealPriceText.toDoubleOrNull() ?: 0.0,
            riceKgPerDay = fidyahRicePerDayText.replace(',', '.').toDoubleOrNull() ?: 0.75
        )
    }

    val kafaratCalc = remember(kafaratType, kafaratMealPriceText) {
        IbadahObligationsEngine.calculateKafarat(
            type = kafaratType,
            costPerRecipientIdr = kafaratMealPriceText.toDoubleOrNull() ?: 0.0
        )
    }

    val wakafCalc = remember(wakafSector, wakafPrincipalText, wakafYieldText, wakafYearsText) {
        IbadahObligationsEngine.calculateWakafProduktif(
            sector = wakafSector,
            principalIdr = wakafPrincipalText.toDoubleOrNull() ?: 0.0,
            annualYieldPercent = wakafYieldText.replace(',', '.').toDoubleOrNull() ?: 0.0,
            durationYears = wakafYearsText.toIntOrNull() ?: 1
        )
    }

    val qurbanCalc = remember(qurbanOption, qurbanPriceText, qurbanSharesText, qurbanMonthsText) {
        IbadahObligationsEngine.calculateQurbanShare(
            option = qurbanOption,
            animalPriceIdr = qurbanPriceText.toDoubleOrNull() ?: 0.0,
            mySharesCount = qurbanSharesText.toIntOrNull() ?: 1,
            monthsUntilIdulAdha = qurbanMonthsText.toIntOrNull() ?: 1
        )
    }

    val recentObligationRecords = remember(state.infaqDistributions) {
        state.infaqDistributions.filter {
            it.programName.startsWith("Fidyah") ||
                it.programName.startsWith("Kafarat") ||
                it.programName.startsWith("Wakaf") ||
                it.programName.startsWith("Qurban")
        }.take(6)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (isTactical) {
                TacticalSubScreenHeader(
                    title = "KEWAJIBAN IBADAH",
                    subCode = "FIDYAH • KAFARAT • WAKAF • QURBAN",
                    onBack = onNavigateBack
                )
            } else {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("ibadah_obligations_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = "Pusat Kewajiban Ibadah",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Fidyah, Kafarat, Wakaf Produktif & Qurban",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onNavigateToVaultHistory,
                            modifier = Modifier.testTag("ibadah_obligations_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Riwayat Penyaluran"
                            )
                        }
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("ibadah_obligations_sidebar_burger_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Buka Menu Sidebar"
                            )
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Selector Modul Ibadah
            item(key = "ibadah_tab_selector") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IbadahObligationTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { activeTab = tab },
                            label = {
                                Text(
                                    text = tab.shortTitle,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ibadah_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            // 2. Pemilih Sumber Dompet Penunaian
            item(key = "ibadah_wallet_selector") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = cardShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Dompet Sumber Penunaian",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.wallets.forEach { wallet ->
                                val isSel = selectedWalletId == wallet.id
                                val bal = state.getWalletBalance(wallet.id)
                                FilterChip(
                                    selected = isSel,
                                    onClick = { selectedWalletId = wallet.id },
                                    label = {
                                        val balLabel = if (isMasked) "•••" else AmanahFormatters.formatRupiah(bal)
                                        Text("${wallet.name} ($balLabel)", fontSize = 11.sp)
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Kalkulator Aktif
            item(key = "ibadah_active_calculator") {
                when (activeTab) {
                    IbadahObligationTab.FIDYAH -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fidyah_calculator_card"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = cardShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Kalkulator Fidyah Puasa Ramadan",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = fidyahCalc.guidance,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = fidyahDaysText,
                                    onValueChange = { fidyahDaysText = it.filter(Char::isDigit).take(4) },
                                    label = { Text("Jumlah Hari Puasa Ditinggalkan") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("fidyah_days_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = fidyahMealPriceText,
                                        onValueChange = { fidyahMealPriceText = it.filter(Char::isDigit).take(9) },
                                        label = { Text("Biaya Makan / Hari (Rp)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = fidyahRicePerDayText,
                                        onValueChange = { fidyahRicePerDayText = it.take(5) },
                                        label = { Text("Takaran Beras (kg/hr)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(7, 15, 30).forEach { preset ->
                                        OutlinedButton(
                                            onClick = { fidyahDaysText = preset.toString() },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text("$preset Hari", fontSize = 11.sp)
                                        }
                                    }
                                }
                                ObligationResultBox(
                                    title = "Total Kewajiban Fidyah (${fidyahCalc.missedDays} Hari)",
                                    primaryValue = if (isMasked) "Rp ••••••" else AmanahFormatters.formatRupiah(fidyahCalc.totalIdr),
                                    secondaryDetail = "Atau setara ${String.format(Locale.US, "%.2f", fidyahCalc.totalRiceKg)} kg beras disalurkan ke fakir miskin",
                                    dalil = fidyahCalc.dalilReference
                                )
                                Button(
                                    onClick = {
                                        if (fidyahCalc.totalIdr <= 0.0) {
                                            Toast.makeText(context, "Masukkan jumlah hari dan tarif makan > 0", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        viewModel.disburseInfaqWithDetails(
                                            amount = fidyahCalc.totalIdr,
                                            fromAccountId = selectedWalletId,
                                            recipientName = "Penerima Fidyah (${fidyahCalc.missedDays} Hari)",
                                            asnafCategory = IbadahObligationTab.FIDYAH.asnafDefault,
                                            programName = "Fidyah Puasa Ramadan",
                                            notes = "Fidyah ${fidyahCalc.missedDays} hari (~${fidyahCalc.totalRiceKg} kg beras)"
                                        )
                                        Toast.makeText(context, "Pembayaran Fidyah dicatat ke buku kas!", Toast.LENGTH_SHORT).show()
                                    },
                                    enabled = fidyahCalc.totalIdr > 0.0,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("ibadah_submit_payment_button")
                                ) {
                                    Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Catat & Tunaikan Fidyah")
                                }
                            }
                        }
                    }

                    IbadahObligationTab.KAFARAT -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kafarat_calculator_card"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = cardShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Kalkulator Kafarat Pelanggaran Syar'i",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    KafaratType.entries.forEach { kt ->
                                        FilterChip(
                                            selected = kafaratType == kt,
                                            onClick = { kafaratType = kt },
                                            label = { Text(kt.displayName, fontSize = 11.sp) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = kafaratType.description,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = kafaratMealPriceText,
                                    onValueChange = { kafaratMealPriceText = it.filter(Char::isDigit).take(9) },
                                    label = { Text("Standar Nilai Makan per Orang Miskin (Rp)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("kafarat_meal_input")
                                )
                                ObligationResultBox(
                                    title = "Kewajiban It'am (${kafaratCalc.recipientCount} Orang Miskin)",
                                    primaryValue = if (isMasked) "Rp ••••••" else AmanahFormatters.formatRupiah(kafaratCalc.totalCostIdr),
                                    secondaryDetail = "${kafaratCalc.recipientCount} penerima × ${AmanahFormatters.formatRupiah(kafaratCalc.costPerRecipientIdr)}",
                                    dalil = kafaratType.dalilReference
                                )
                                Button(
                                    onClick = {
                                        if (kafaratCalc.totalCostIdr <= 0.0) return@Button
                                        viewModel.disburseInfaqWithDetails(
                                            amount = kafaratCalc.totalCostIdr,
                                            fromAccountId = selectedWalletId,
                                            recipientName = "${kafaratCalc.recipientCount} Fakir Miskin",
                                            asnafCategory = IbadahObligationTab.KAFARAT.asnafDefault,
                                            programName = "Kafarat: ${kafaratType.displayName}",
                                            notes = "Pelunasan ${kafaratType.displayName} (${kafaratType.dalilReference})"
                                        )
                                        Toast.makeText(context, "Kafarat berhasil dicatat & disalurkan!", Toast.LENGTH_SHORT).show()
                                    },
                                    enabled = kafaratCalc.totalCostIdr > 0.0,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("ibadah_submit_payment_button")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Catat & Tunaikan Kafarat")
                                }
                            }
                        }
                    }

                    IbadahObligationTab.WAKAF -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wakaf_calculator_card"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = cardShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Simulasi & Setor Wakaf Tunai Produktif",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    WakafBeneficiarySector.entries.forEach { sec ->
                                        FilterChip(
                                            selected = wakafSector == sec,
                                            onClick = { wakafSector = sec },
                                            label = { Text(sec.displayName, fontSize = 11.sp) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = wakafSector.description,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = wakafPrincipalText,
                                    onValueChange = { wakafPrincipalText = it.filter(Char::isDigit).take(12) },
                                    label = { Text("Pokok Wakaf Tunai Abadi (Rp)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wakaf_principal_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = wakafYieldText,
                                        onValueChange = { wakafYieldText = it.take(5) },
                                        label = { Text("Estimasi Imbal Hasil/Thn (%)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = wakafYearsText,
                                        onValueChange = { wakafYearsText = it.filter(Char::isDigit).take(2) },
                                        label = { Text("Proyeksi (Tahun)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                ObligationResultBox(
                                    title = "Estimasi Manfaat Jariyah (${wakafCalc.durationYears} Tahun)",
                                    primaryValue = if (isMasked) "Rp ••••••" else AmanahFormatters.formatRupiah(wakafCalc.cumulativeBenefitIdr),
                                    secondaryDetail = "Manfaat mengalir ~${AmanahFormatters.formatRupiah(wakafCalc.monthlyBenefitIdr)}/bln (${AmanahFormatters.formatRupiah(wakafCalc.annualBenefitIdr)}/thn) tanpa menyusutkan pokok",
                                    dalil = "HR. Muslim No. 1631 (Sedekah Jariyah) & UU Wakaf No. 41/2004"
                                )
                                Button(
                                    onClick = {
                                        if (wakafCalc.principalIdr <= 0.0) return@Button
                                        viewModel.disburseInfaqWithDetails(
                                            amount = wakafCalc.principalIdr,
                                            fromAccountId = selectedWalletId,
                                            recipientName = "Nazhir ${wakafSector.displayName}",
                                            asnafCategory = IbadahObligationTab.WAKAF.asnafDefault,
                                            programName = "Wakaf Produktif: ${wakafSector.displayName}",
                                            notes = "Pokok wakaf abadi, proyeksi manfaat ${wakafCalc.annualYieldPercent}%/thn"
                                        )
                                        Toast.makeText(context, "Setoran Wakaf Produktif tercatat sebagai amal jariyah!", Toast.LENGTH_SHORT).show()
                                    },
                                    enabled = wakafCalc.principalIdr > 0.0,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("ibadah_submit_payment_button")
                                ) {
                                    Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Tunaikan Wakaf Tunai")
                                }
                            }
                        }
                    }

                    IbadahObligationTab.QURBAN -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qurban_calculator_card"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = cardShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Planner Qurban & Patungan 1/7 Sapi",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QurbanAnimalOption.entries.forEach { opt ->
                                        FilterChip(
                                            selected = qurbanOption == opt,
                                            onClick = {
                                                qurbanOption = opt
                                                qurbanPriceText = opt.defaultTotalPriceIdr.toLong().toString()
                                                if (opt.maxShares == 1) qurbanSharesText = "1"
                                            },
                                            label = { Text(opt.displayName, fontSize = 11.sp) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = qurbanPriceText,
                                    onValueChange = { qurbanPriceText = it.filter(Char::isDigit).take(11) },
                                    label = { Text("Harga Hewan Utuh (Rp)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("qurban_price_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = qurbanSharesText,
                                        onValueChange = { qurbanSharesText = it.filter(Char::isDigit).take(1) },
                                        label = { Text("Jumlah Bagian (Maks ${qurbanOption.maxShares})") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = qurbanMonthsText,
                                        onValueChange = { qurbanMonthsText = it.filter(Char::isDigit).take(2) },
                                        label = { Text("Sisa Bulan s.d. Idul Adha") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                ObligationResultBox(
                                    title = "Porsi Anda (${qurbanCalc.mySharesCount}/${qurbanOption.maxShares} Bagian)",
                                    primaryValue = if (isMasked) "Rp ••••••" else AmanahFormatters.formatRupiah(qurbanCalc.totalPayableIdr),
                                    secondaryDetail = "Rekomendasi tabungan: ${AmanahFormatters.formatRupiah(qurbanCalc.monthlySavingNeededIdr)}/bulan selama ${qurbanCalc.monthsUntilIdulAdha} bulan",
                                    dalil = "QS. Al-Kautsar: 2 & HR. Muslim No. 1318 (1/7 Sapi/Unta)"
                                )
                                Button(
                                    onClick = {
                                        if (qurbanCalc.totalPayableIdr <= 0.0) return@Button
                                        viewModel.disburseInfaqWithDetails(
                                            amount = qurbanCalc.totalPayableIdr,
                                            fromAccountId = selectedWalletId,
                                            recipientName = "Panitia Qurban (${qurbanOption.displayName})",
                                            asnafCategory = IbadahObligationTab.QURBAN.asnafDefault,
                                            programName = "Qurban: ${qurbanOption.displayName}",
                                            notes = "${qurbanCalc.mySharesCount}/${qurbanOption.maxShares} porsi hewan qurban"
                                        )
                                        Toast.makeText(context, "Pelunasan Qurban dicatat ke buku besar!", Toast.LENGTH_SHORT).show()
                                    },
                                    enabled = qurbanCalc.totalPayableIdr > 0.0,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("ibadah_submit_payment_button")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Catat Pelunasan Qurban")
                                }
                            }
                        }
                    }
                }
            }

            // 4. Riwayat Penunaian Kewajiban Ibadah Terbaru
            if (recentObligationRecords.isNotEmpty()) {
                item(key = "ibadah_recent_header") {
                    Text(
                        text = "Riwayat Penunaian Ibadah Tercatat",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                items(recentObligationRecords, key = { it.id }) { rec ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = cardShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.programName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${rec.recipientName} • ${rec.hijriDateString}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (isMasked) "Rp •••" else AmanahFormatters.formatRupiah(rec.amount),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ObligationResultBox(
    title: String,
    primaryValue: String,
    secondaryDetail: String,
    dalil: String
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = primaryValue,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = secondaryDetail,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Text(
                text = "Landasan Syariah: $dalil",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
