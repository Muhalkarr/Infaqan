package com.example.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.AmanahHapticEngine
import com.example.core.util.AmanahFormatters
import com.example.core.zakat.AgricultureCropType
import com.example.core.zakat.CommodityCategory
import com.example.core.zakat.CommodityHistoryEntry
import com.example.core.zakat.IrrigationType
import com.example.core.zakat.MustaghallatMethod
import com.example.core.zakat.ZakatCommoditiesState
import com.example.core.zakat.ZakatReserveAutoConfig
import java.util.UUID

private enum class CommodityFilter(val label: String, val tag: String) {
    ALL("Semua", "filter_commodity_all"),
    SILVER("Perak", "filter_commodity_silver"),
    AGRICULTURE("Pertanian", "filter_commodity_agriculture"),
    LIVESTOCK("Peternakan", "filter_commodity_livestock"),
    MINING("Tambang", "filter_commodity_mining"),
    MUSTAGHALLAT("Mustaghallat", "filter_commodity_mustaghallat")
}

@Composable
fun ZakatCommoditiesTab(
    commodities: ZakatCommoditiesState,
    reserveConfig: ZakatReserveAutoConfig,
    goldPricePerGram: Double,
    silverPricePerGram: Double,
    onUpdateCommodities: (ZakatCommoditiesState) -> Unit,
    onUpdateReserveConfig: (ZakatReserveAutoConfig) -> Unit,
    onNavigateToZakatMaalAccount: () -> Unit,
    onTunaikan: (Double, String) -> Unit
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    var selectedFilter by remember { mutableStateOf(CommodityFilter.ALL) }

    val silverValue = commodities.physicalSilverValue(silverPricePerGram)
    val standaloneTotal = commodities.totalStandaloneCommodityZakat(goldPricePerGram)
    val nisab85g = goldPricePerGram.coerceAtLeast(1_000.0) * 85.0
    val nisabSilver595g = silverPricePerGram.coerceAtLeast(1_000.0) * 595.0

    val connectedStandaloneTotal = buildList {
        if (reserveConfig.includeAgricultureInTarget) add(commodities.agriculture.zakatRupiah)
        if (reserveConfig.includeLivestockInTarget) add(commodities.livestock.totalEstimatedZakatRupiah)
        if (reserveConfig.includeMiningInTarget) add(commodities.mining.zakatAmount(goldPricePerGram))
        if (reserveConfig.includeMustaghallatInTarget) add(commodities.mustaghallat.zakatAmount(goldPricePerGram))
    }.sum()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("zakat_commodities_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Kartu Ringkasan Integrasi Komoditas & Rekening Zakat Wajib
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("commodities_summary_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Ekstensi Zakat Komoditas & Aset",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Perak fisik otomatis masuk ke harta kena zakat maal (tanpa hitung ganda). Zira'ah, An'am, Ma'din, dan Mustaghallat dapat disambungkan ke target Rekening Khusus Zakat Wajib.",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total Zakat Komoditas",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Rp ${nf.format(standaloneTotal)}",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Tersambung: Rp ${nf.format(connectedStandaloneTotal)}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Nilai Perak Fisik",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Rp ${nf.format(silverValue)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (reserveConfig.includePhysicalSilverInMaal) "Masuk Harta Maal" else "Dikecualikan",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            AmanahHapticEngine.performKeyClick(haptic, context)
                            onNavigateToZakatMaalAccount()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("commodities_open_zakat_account_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Kelola Rekening Khusus Zakat Wajib",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 2. Filter Komoditas
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CommodityFilter.entries.forEach { filter ->
                    val isSelected = selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            AmanahHapticEngine.performKeyClick(haptic, context)
                            selectedFilter = filter
                        },
                        label = {
                            Text(
                                text = filter.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag(filter.tag)
                    )
                }
            }
        }

        // 3. Perak Fisik
        if (selectedFilter == CommodityFilter.ALL || selectedFilter == CommodityFilter.SILVER) {
            item {
                PhysicalSilverCard(
                    commodities = commodities,
                    silverPricePerGram = silverPricePerGram,
                    nisabSilver595g = nisabSilver595g,
                    includedInMaal = reserveConfig.includePhysicalSilverInMaal,
                    onUpdateWeight = { weight ->
                        onUpdateCommodities(commodities.copy(physicalSilverWeightGrams = weight))
                    },
                    onToggleInclude = { checked ->
                        onUpdateReserveConfig(reserveConfig.copy(includePhysicalSilverInMaal = checked))
                    },
                    onSaveHistory = {
                        val valRp = commodities.physicalSilverValue(silverPricePerGram)
                        if (valRp > 0.0) {
                            val entry = CommodityHistoryEntry(
                                id = UUID.randomUUID().toString(),
                                category = CommodityCategory.SILVER,
                                title = "Perak Fisik (${formatInputNumber(commodities.physicalSilverWeightGrams)}g)",
                                detailSummary = "Taksiran @ Rp ${nf.format(silverPricePerGram)}/g • Masuk Harta Maal",
                                amountRupiah = valRp,
                                baseValueRupiah = valRp,
                                nisabThresholdRupiah = nisabSilver595g,
                                nisabStatusLabel = if (commodities.physicalSilverWeightGrams >= 595.0) "Mencapai Nisab 595g" else "Di bawah Nisab 595g",
                                rateLabel = "Gabung Maal 2,5%",
                                auditNote = "Harga acuan perak Rp ${nf.format(silverPricePerGram)}/g; bebas hitung ganda."
                            )
                            onUpdateCommodities(commodities.copy(savedEntries = listOf(entry) + commodities.savedEntries))
                        }
                    }
                )
            }
        }

        // 4. Pertanian (Zira'ah)
        if (selectedFilter == CommodityFilter.ALL || selectedFilter == CommodityFilter.AGRICULTURE) {
            item {
                AgricultureZakatCard(
                    commodities = commodities,
                    includedInTarget = reserveConfig.includeAgricultureInTarget,
                    onUpdate = { updated ->
                        onUpdateCommodities(commodities.copy(agriculture = updated))
                    },
                    onToggleInclude = { checked ->
                        onUpdateReserveConfig(reserveConfig.copy(includeAgricultureInTarget = checked))
                    },
                    onTunaikan = { amount ->
                        onTunaikan(amount, "Zakat Pertanian (${commodities.agriculture.cropType.displayName})")
                    },
                    onSaveHistory = {
                        val agri = commodities.agriculture
                        if (agri.harvestWeightKg > 0.0) {
                            val entry = CommodityHistoryEntry(
                                id = UUID.randomUUID().toString(),
                                category = CommodityCategory.AGRICULTURE,
                                title = "Panen ${agri.cropType.displayName}",
                                detailSummary = "${formatInputNumber(agri.harvestWeightKg)} kg • ${agri.irrigationType.displayName} • Zakat ${agri.zakatWeightKg} kg",
                                amountRupiah = agri.zakatRupiah,
                                baseValueRupiah = agri.grossHarvestValueRupiah,
                                nisabThresholdRupiah = kotlin.math.round(agri.nisabKg * agri.pricePerKg),
                                nisabStatusLabel = if (agri.isObligatory) "Mencapai Nisab (${agri.nisabKg.toInt()} kg)" else "Di bawah Nisab (${agri.nisabKg.toInt()} kg)",
                                rateLabel = "${(agri.irrigationType.rate * 100.0)}%",
                                auditNote = "Harga pasar panen Rp ${nf.format(agri.pricePerKg)}/kg • Wajib tiap panen tanpa haul."
                            )
                            onUpdateCommodities(commodities.copy(savedEntries = listOf(entry) + commodities.savedEntries))
                        }
                    }
                )
            }
        }

        // 5. Peternakan (An'am)
        if (selectedFilter == CommodityFilter.ALL || selectedFilter == CommodityFilter.LIVESTOCK) {
            item {
                LivestockZakatCard(
                    commodities = commodities,
                    includedInTarget = reserveConfig.includeLivestockInTarget,
                    onUpdate = { updated ->
                        onUpdateCommodities(commodities.copy(livestock = updated))
                    },
                    onToggleInclude = { checked ->
                        onUpdateReserveConfig(reserveConfig.copy(includeLivestockInTarget = checked))
                    },
                    onTunaikan = { amount ->
                        onTunaikan(amount, "Zakat Peternakan (An'am)")
                    },
                    onSaveHistory = {
                        val ls = commodities.livestock
                        if (ls.goatCount > 0 || ls.cattleCount > 0 || ls.camelCount > 0) {
                            val detail = buildList {
                                if (ls.goatCount > 0) add("Kambing ${ls.goatCount}: ${ls.evaluateGoats().summaryText}")
                                if (ls.cattleCount > 0) add("Sapi ${ls.cattleCount}: ${ls.evaluateCattle().summaryText}")
                                if (ls.camelCount > 0) add("Unta ${ls.camelCount}: ${ls.evaluateCamels().summaryText}")
                            }.joinToString(" | ")
                            val entry = CommodityHistoryEntry(
                                id = UUID.randomUUID().toString(),
                                category = CommodityCategory.LIVESTOCK,
                                title = "Catatan Ternak (${ls.goatCount}K/${ls.cattleCount}S/${ls.camelCount}U)",
                                detailSummary = detail,
                                amountRupiah = ls.totalEstimatedZakatRupiah,
                                baseValueRupiah = (ls.goatCount * ls.estimatedGoatPrice) + (ls.cattleCount * ls.estimatedCattlePrice) + (ls.camelCount * ls.estimatedCamelPrice),
                                nisabThresholdRupiah = null,
                                nisabStatusLabel = when {
                                    !ls.isHaulFulfilled -> "Haul belum genap 1 thn"
                                    ls.isAnyObligatory -> "Wajib Zakat An'am"
                                    else -> "Di bawah Nisab (40K/30S/5U)"
                                },
                                rateLabel = "Ekor / Qimah",
                                auditNote = "Acuan qimah: Kambing Rp ${nf.format(ls.estimatedGoatPrice)}, Sapi Rp ${nf.format(ls.estimatedCattlePrice)}, Unta Rp ${nf.format(ls.estimatedCamelPrice)}."
                            )
                            onUpdateCommodities(commodities.copy(savedEntries = listOf(entry) + commodities.savedEntries))
                        }
                    }
                )
            }
        }

        // 6. Tambang (Ma'din)
        if (selectedFilter == CommodityFilter.ALL || selectedFilter == CommodityFilter.MINING) {
            item {
                MiningZakatCard(
                    commodities = commodities,
                    goldPricePerGram = goldPricePerGram,
                    nisab85g = nisab85g,
                    includedInTarget = reserveConfig.includeMiningInTarget,
                    onUpdate = { updated ->
                        onUpdateCommodities(commodities.copy(mining = updated))
                    },
                    onToggleInclude = { checked ->
                        onUpdateReserveConfig(reserveConfig.copy(includeMiningInTarget = checked))
                    },
                    onTunaikan = { amount ->
                        onTunaikan(amount, "Zakat Tambang Ma'din 2,5% (${commodities.mining.mineralSourceName})")
                    },
                    onSaveHistory = {
                        val m = commodities.mining
                        val zakatAmt = m.zakatAmount(goldPricePerGram)
                        if (m.extractedValueRupiah > 0.0) {
                            val entry = CommodityHistoryEntry(
                                id = UUID.randomUUID().toString(),
                                category = CommodityCategory.MINING,
                                title = m.mineralSourceName.ifBlank { "Hasil Tambang" },
                                detailSummary = "Dasar Rp ${nf.format(m.taxableBase)} • ${if (m.isNetOfExtractionCost) "Neto" else "Bruto"} 2,5%",
                                amountRupiah = zakatAmt,
                                baseValueRupiah = m.taxableBase,
                                nisabThresholdRupiah = if (m.requireNisab85g) nisab85g else null,
                                nisabStatusLabel = when {
                                    !m.requireNisab85g -> "Tanpa syarat nisab"
                                    m.isObligatory(goldPricePerGram) -> "Mencapai Nisab 85g Emas"
                                    else -> "Di bawah Nisab 85g Emas"
                                },
                                rateLabel = "2,5% (Ma'din)",
                                auditNote = "Nilai bruto Rp ${nf.format(m.extractedValueRupiah)}, potongan ekstraksi Rp ${nf.format(m.extractionCostDeduction)}."
                            )
                            onUpdateCommodities(commodities.copy(savedEntries = listOf(entry) + commodities.savedEntries))
                        }
                    }
                )
            }
        }

        // 7. Sewa / Properti Produktif (Mustaghallat)
        if (selectedFilter == CommodityFilter.ALL || selectedFilter == CommodityFilter.MUSTAGHALLAT) {
            item {
                MustaghallatZakatCard(
                    commodities = commodities,
                    goldPricePerGram = goldPricePerGram,
                    nisab85g = nisab85g,
                    includedInTarget = reserveConfig.includeMustaghallatInTarget,
                    onUpdate = { updated ->
                        onUpdateCommodities(commodities.copy(mustaghallat = updated))
                    },
                    onToggleInclude = { checked ->
                        onUpdateReserveConfig(reserveConfig.copy(includeMustaghallatInTarget = checked))
                    },
                    onTunaikan = { amount ->
                        onTunaikan(amount, "Zakat Mustaghallat (${commodities.mustaghallat.assetName})")
                    },
                    onSaveHistory = {
                        val ms = commodities.mustaghallat
                        val zakatAmt = ms.zakatAmount(goldPricePerGram)
                        if (ms.annualGrossRentalIncome > 0.0) {
                            val entry = CommodityHistoryEntry(
                                id = UUID.randomUUID().toString(),
                                category = CommodityCategory.MUSTAGHALLAT,
                                title = ms.assetName.ifBlank { "Properti Sewa" },
                                detailSummary = "${ms.method.displayName} • Dasar Rp ${nf.format(ms.taxableBase)}",
                                amountRupiah = zakatAmt,
                                baseValueRupiah = ms.taxableBase,
                                nisabThresholdRupiah = nisab85g,
                                nisabStatusLabel = if (ms.isObligatory(goldPricePerGram)) "Mencapai Nisab 85g Emas" else "Di bawah Nisab 85g Emas",
                                rateLabel = "${(ms.method.rate * 100.0)}%",
                                auditNote = "Sewa kotor Rp ${nf.format(ms.annualGrossRentalIncome)}, biaya rawat Rp ${nf.format(ms.annualMaintenanceAndExpenses)}."
                            )
                            onUpdateCommodities(commodities.copy(savedEntries = listOf(entry) + commodities.savedEntries))
                        }
                    }
                )
            }
        }

        // 8. Riwayat Multi-Entri Komoditas Tersimpan
        item {
            val activeCategory = when (selectedFilter) {
                CommodityFilter.ALL -> null
                CommodityFilter.SILVER -> CommodityCategory.SILVER
                CommodityFilter.AGRICULTURE -> CommodityCategory.AGRICULTURE
                CommodityFilter.LIVESTOCK -> CommodityCategory.LIVESTOCK
                CommodityFilter.MINING -> CommodityCategory.MINING
                CommodityFilter.MUSTAGHALLAT -> CommodityCategory.MUSTAGHALLAT
            }
            CommodityHistorySection(
                entries = commodities.savedEntries.filter { activeCategory == null || it.category == activeCategory },
                unpaidTotal = commodities.savedHistoryUnpaidTotal(activeCategory),
                paidTotal = commodities.savedHistoryPaidTotal(activeCategory),
                onTogglePaid = { id ->
                    val updatedList = commodities.savedEntries.map {
                        if (it.id == id) it.copy(isPaid = !it.isPaid) else it
                    }
                    onUpdateCommodities(commodities.copy(savedEntries = updatedList))
                },
                onDelete = { id ->
                    val updatedList = commodities.savedEntries.filterNot { it.id == id }
                    onUpdateCommodities(commodities.copy(savedEntries = updatedList))
                },
                onTunaikanEntry = { entry ->
                    onTunaikan(entry.amountRupiah, "Zakat ${entry.category.displayName} (${entry.title})")
                }
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun CommoditySectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String,
    isActive: Boolean,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isActive) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    color = if (isActive) MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun ReserveLinkSwitchRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun CommodityResultBanner(
    label: String,
    amountText: String,
    detailText: String,
    isObligatory: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = if (isObligatory) {
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            1.dp,
            if (isObligatory) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = amountText,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isObligatory) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detailText,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PhysicalSilverCard(
    commodities: ZakatCommoditiesState,
    silverPricePerGram: Double,
    nisabSilver595g: Double,
    includedInMaal: Boolean,
    onUpdateWeight: (Double) -> Unit,
    onToggleInclude: (Boolean) -> Unit,
    onSaveHistory: () -> Unit
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    var weightText by remember { mutableStateOf(formatInputNumber(commodities.physicalSilverWeightGrams)) }
    LaunchedEffect(commodities.physicalSilverWeightGrams) {
        if ((weightText.toDoubleOrNull() ?: 0.0) != commodities.physicalSilverWeightGrams) {
            weightText = formatInputNumber(commodities.physicalSilverWeightGrams)
        }
    }

    val value = commodities.physicalSilverValue(silverPricePerGram)
    val reachedSilverNisab = commodities.physicalSilverWeightGrams >= 595.0

    CommoditySectionCard(
        icon = Icons.Default.Toll,
        title = "Perak Fisik",
        subtitle = "Digabung ke harta kena zakat maal bersama kas & emas",
        badgeText = if (reachedSilverNisab) "≥ 595g" else "PERAK",
        isActive = value > 0.0 && includedInMaal
    ) {
        OutlinedTextField(
            value = weightText,
            onValueChange = { raw ->
                weightText = raw
                val parsed = raw.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                onUpdateWeight(parsed)
            },
            label = { Text("Berat Perak Fisik Dimiliki (gram)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("commodity_silver_weight_input")
        )

        CommodityResultBanner(
            label = "Nilai Taksiran Perak (${formatInputNumber(commodities.physicalSilverWeightGrams).ifBlank { "0" }} g × Rp ${nf.format(silverPricePerGram)})",
            amountText = "Rp ${nf.format(value)}",
            detailText = "Acuan nisab perak 595 g = Rp ${nf.format(nisabSilver595g)}. Tidak dihitung ganda karena langsung digabung ke total harta maal (2,5%).",
            isObligatory = value > 0.0 && includedInMaal
        )

        ReserveLinkSwitchRow(
            label = "Sertakan perak fisik ke harta kena Zakat Maal",
            checked = includedInMaal,
            testTag = "toggle_include_silver_maal",
            onCheckedChange = onToggleInclude
        )

        OutlinedButton(
            onClick = onSaveHistory,
            enabled = value > 0.0,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("save_silver_history_btn"),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Simpan ke Riwayat Perak", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun AgricultureZakatCard(
    commodities: ZakatCommoditiesState,
    includedInTarget: Boolean,
    onUpdate: (com.example.core.zakat.ZakatAgricultureCalculation) -> Unit,
    onToggleInclude: (Boolean) -> Unit,
    onTunaikan: (Double) -> Unit,
    onSaveHistory: () -> Unit
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    val calc = commodities.agriculture

    var weightText by remember { mutableStateOf(formatInputNumber(calc.harvestWeightKg)) }
    var priceText by remember { mutableStateOf(formatInputNumber(calc.pricePerKg)) }
    LaunchedEffect(calc.harvestWeightKg) {
        if ((weightText.toDoubleOrNull() ?: 0.0) != calc.harvestWeightKg) {
            weightText = formatInputNumber(calc.harvestWeightKg)
        }
    }
    LaunchedEffect(calc.pricePerKg) {
        if ((priceText.toDoubleOrNull() ?: 0.0) != calc.pricePerKg) {
            priceText = formatInputNumber(calc.pricePerKg)
        }
    }

    CommoditySectionCard(
        icon = Icons.Default.Agriculture,
        title = "Pertanian (Zira'ah)",
        subtitle = "Wajib setiap panen tanpa syarat haul (5 wasaq)",
        badgeText = if (calc.isObligatory) "WAJIB" else "NISAB ${calc.nisabKg.toInt()}kg",
        isActive = calc.isObligatory
    ) {
        Text(
            text = "Jenis Komoditas Panen",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AgricultureCropType.entries.forEach { crop ->
                val selected = calc.cropType == crop
                FilterChip(
                    selected = selected,
                    onClick = {
                        onUpdate(calc.copy(cropType = crop, pricePerKg = crop.defaultPricePerKg))
                    },
                    label = { Text(crop.displayName.substringBefore(" ("), fontSize = 11.sp) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("crop_${crop.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = weightText,
                onValueChange = { raw ->
                    weightText = raw
                    val v = raw.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onUpdate(calc.copy(harvestWeightKg = v))
                },
                label = { Text("Hasil Panen (kg)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .weight(1f)
                    .testTag("agri_weight_input")
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { raw ->
                    priceText = raw
                    val v = raw.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onUpdate(calc.copy(pricePerKg = v))
                },
                label = { Text("Harga/kg (Rp)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("agri_price_input")
            )
        }

        Text(
            text = "Sistem Pengairan (Tarif)",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IrrigationType.entries.forEach { irr ->
                val selected = calc.irrigationType == irr
                FilterChip(
                    selected = selected,
                    onClick = { onUpdate(calc.copy(irrigationType = irr)) },
                    label = {
                        Text(
                            text = when (irr) {
                                IrrigationType.RAIN_FED -> "Hujan 10%"
                                IrrigationType.MIXED -> "Campuran 7,5%"
                                IrrigationType.IRRIGATED -> "Irigasi 5%"
                            },
                            fontSize = 11.sp
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("irrigation_${irr.name.lowercase()}")
                )
            }
        }

        CommodityResultBanner(
            label = if (calc.isObligatory) "Zakat Panen Terhitung (${calc.zakatWeightKg} kg)" else "Belum Mencapai Nisab (${calc.cropType.unitNote})",
            amountText = "Rp ${nf.format(calc.zakatRupiah)}",
            detailText = if (calc.isObligatory) {
                "Nilai panen bruto: Rp ${nf.format(calc.grossHarvestValueRupiah)} • ${calc.irrigationType.description}"
            } else {
                "Kurang ${String.format(java.util.Locale.US, "%.1f", calc.shortageKg)} kg lagi untuk mencapai nisab panen."
            },
            isObligatory = calc.isObligatory
        )

        ReserveLinkSwitchRow(
            label = "Sambungkan ke target Rekening Zakat Wajib",
            checked = includedInTarget,
            testTag = "toggle_include_agriculture_target",
            onCheckedChange = onToggleInclude
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSaveHistory,
                enabled = calc.harvestWeightKg > 0.0,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("save_agriculture_history_btn"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan", fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Button(
                onClick = { onTunaikan(calc.zakatRupiah) },
                enabled = calc.zakatRupiah > 0.0,
                modifier = Modifier
                    .weight(1.3f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("tunaikan_agriculture_btn"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tunaikan", fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LivestockZakatCard(
    commodities: ZakatCommoditiesState,
    includedInTarget: Boolean,
    onUpdate: (com.example.core.zakat.ZakatLivestockCalculation) -> Unit,
    onToggleInclude: (Boolean) -> Unit,
    onTunaikan: (Double) -> Unit,
    onSaveHistory: () -> Unit
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    val calc = commodities.livestock
    var showPriceConfig by remember { mutableStateOf(false) }

    val goatsRes = calc.evaluateGoats()
    val cattleRes = calc.evaluateCattle()
    val camelsRes = calc.evaluateCamels()

    CommoditySectionCard(
        icon = Icons.Default.Pets,
        title = "Peternakan (An'am)",
        subtitle = "Kambing (≥40), Sapi (≥30), Unta (≥5) • syarat haul 1 tahun",
        badgeText = if (calc.isAnyObligatory) "WAJIB" else "HAUL 1 THN",
        isActive = calc.isAnyObligatory
    ) {
        LivestockStepperRow(
            label = "Kambing / Domba (min. 40)",
            count = calc.goatCount,
            resultText = goatsRes.summaryText,
            isObligatory = goatsRes.isObligatory,
            testTagPrefix = "goat",
            onChange = { onUpdate(calc.copy(goatCount = it)) }
        )
        LivestockStepperRow(
            label = "Sapi / Kerbau (min. 30)",
            count = calc.cattleCount,
            resultText = cattleRes.summaryText,
            isObligatory = cattleRes.isObligatory,
            testTagPrefix = "cattle",
            onChange = { onUpdate(calc.copy(cattleCount = it)) }
        )
        LivestockStepperRow(
            label = "Unta (min. 5)",
            count = calc.camelCount,
            resultText = camelsRes.summaryText,
            isObligatory = camelsRes.isObligatory,
            testTagPrefix = "camel",
            onChange = { onUpdate(calc.copy(camelCount = it)) }
        )

        ReserveLinkSwitchRow(
            label = "Syarat haul 1 tahun kepemilikan sudah terpenuhi",
            checked = calc.isHaulFulfilled,
            testTag = "toggle_livestock_haul",
            onCheckedChange = { onUpdate(calc.copy(isHaulFulfilled = it)) }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable { showPriceConfig = !showPriceConfig },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Ubah Estimasi Harga Ekoran (untuk Target Rupiah)",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = if (showPriceConfig) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (showPriceConfig) "Tutup harga" else "Buka harga",
                tint = MaterialTheme.colorScheme.primary
            )
        }

        AnimatedVisibility(visible = showPriceConfig) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PriceFieldRow("Harga 1 Kambing (Rp)", calc.estimatedGoatPrice, "goat_price_input") {
                    onUpdate(calc.copy(estimatedGoatPrice = it))
                }
                PriceFieldRow("Harga 1 Sapi Dewasa (Rp)", calc.estimatedCattlePrice, "cattle_price_input") {
                    onUpdate(calc.copy(estimatedCattlePrice = it))
                }
                PriceFieldRow("Harga 1 Unta (Rp)", calc.estimatedCamelPrice, "camel_price_input") {
                    onUpdate(calc.copy(estimatedCamelPrice = it))
                }
            }
        }

        CommodityResultBanner(
            label = "Total Estimasi Nilai Zakat Ternak",
            amountText = "Rp ${nf.format(calc.totalEstimatedZakatRupiah)}",
            detailText = if (!calc.isHaulFulfilled) {
                "Haul belum terpenuhi sehingga kewajiban rupiah ditahan menjadi Rp 0."
            } else {
                "Estimasi digunakan untuk cadangan Rekening Zakat Wajib; pada praktiknya zakat ternak ditunaikan dalam bentuk fisik ekor atau qimah (nilai)."
            },
            isObligatory = calc.isAnyObligatory
        )

        ReserveLinkSwitchRow(
            label = "Sambungkan ke target Rekening Zakat Wajib",
            checked = includedInTarget,
            testTag = "toggle_include_livestock_target",
            onCheckedChange = onToggleInclude
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSaveHistory,
                enabled = calc.goatCount > 0 || calc.cattleCount > 0 || calc.camelCount > 0,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("save_livestock_history_btn"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan", fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Button(
                onClick = { onTunaikan(calc.totalEstimatedZakatRupiah) },
                enabled = calc.totalEstimatedZakatRupiah > 0.0,
                modifier = Modifier
                    .weight(1.3f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("tunaikan_livestock_btn"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tunaikan", fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LivestockStepperRow(
    label: String,
    count: Int,
    resultText: String,
    isObligatory: Boolean,
    testTagPrefix: String,
    onChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = resultText,
                    fontSize = 11.sp,
                    color = if (isObligatory) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onChange((count - 1).coerceAtLeast(0)) },
                    modifier = Modifier.testTag("${testTagPrefix}_minus_btn")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Kurangi $label")
                }
                Text(
                    text = "$count",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                IconButton(
                    onClick = { onChange((count + 1).coerceAtMost(9999)) },
                    modifier = Modifier.testTag("${testTagPrefix}_plus_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah $label")
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
    }
}

@Composable
private fun PriceFieldRow(
    label: String,
    value: Double,
    testTag: String,
    onValueChange: (Double) -> Unit
) {
    var text by remember { mutableStateOf(formatInputNumber(value)) }
    LaunchedEffect(value) {
        if ((text.toDoubleOrNull() ?: 0.0) != value) {
            text = formatInputNumber(value)
        }
    }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            text = raw
            val v = raw.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            onValueChange(v)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun MiningZakatCard(
    commodities: ZakatCommoditiesState,
    goldPricePerGram: Double,
    nisab85g: Double,
    includedInTarget: Boolean,
    onUpdate: (com.example.core.zakat.ZakatMiningCalculation) -> Unit,
    onToggleInclude: (Boolean) -> Unit,
    onTunaikan: (Double) -> Unit,
    onSaveHistory: () -> Unit
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    val calc = commodities.mining
    val isObligatory = calc.isObligatory(goldPricePerGram)
    val zakatAmt = calc.zakatAmount(goldPricePerGram)

    var valueText by remember { mutableStateOf(formatInputNumber(calc.extractedValueRupiah)) }
    var costText by remember { mutableStateOf(formatInputNumber(calc.extractionCostDeduction)) }
    LaunchedEffect(calc.extractedValueRupiah) {
        if ((valueText.toDoubleOrNull() ?: 0.0) != calc.extractedValueRupiah) {
            valueText = formatInputNumber(calc.extractedValueRupiah)
        }
    }
    LaunchedEffect(calc.extractionCostDeduction) {
        if ((costText.toDoubleOrNull() ?: 0.0) != calc.extractionCostDeduction) {
            costText = formatInputNumber(calc.extractionCostDeduction)
        }
    }

    CommoditySectionCard(
        icon = Icons.Default.Terrain,
        title = "Tambang (Ma'din)",
        subtitle = "Tarif 2,5% saat diperoleh tanpa haul (berbeda dari Rikaz 20%)",
        badgeText = if (isObligatory) "2,5% WAJIB" else "MA'DIN",
        isActive = isObligatory
    ) {
        OutlinedTextField(
            value = calc.mineralSourceName,
            onValueChange = { onUpdate(calc.copy(mineralSourceName = it)) },
            label = { Text("Sumber / Jenis Tambang") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mining_source_input")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = valueText,
                onValueChange = { raw ->
                    valueText = raw
                    val v = raw.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onUpdate(calc.copy(extractedValueRupiah = v))
                },
                label = { Text("Nilai Hasil (Rp)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("mining_value_input")
            )
            OutlinedTextField(
                value = costText,
                onValueChange = { raw ->
                    costText = raw
                    val v = raw.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onUpdate(calc.copy(extractionCostDeduction = v))
                },
                label = { Text("Biaya Ekstraksi") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("mining_cost_input")
            )
        }

        ReserveLinkSwitchRow(
            label = "Dipotong biaya ekstraksi / pengolahan (neto)",
            checked = calc.isNetOfExtractionCost,
            testTag = "toggle_mining_net",
            onCheckedChange = { onUpdate(calc.copy(isNetOfExtractionCost = it)) }
        )
        ReserveLinkSwitchRow(
            label = "Syaratkan nisab 85g emas (Rp ${nf.format(nisab85g)})",
            checked = calc.requireNisab85g,
            testTag = "toggle_mining_nisab",
            onCheckedChange = { onUpdate(calc.copy(requireNisab85g = it)) }
        )

        CommodityResultBanner(
            label = "Zakat Tambang Terhitung (2,5%)",
            amountText = "Rp ${nf.format(zakatAmt)}",
            detailText = "Dasar pengenaan: Rp ${nf.format(calc.taxableBase)}" +
                if (calc.requireNisab85g && !isObligatory) " (belum mencapai nisab 85g emas)." else ".",
            isObligatory = isObligatory
        )

        ReserveLinkSwitchRow(
            label = "Sambungkan ke target Rekening Zakat Wajib",
            checked = includedInTarget,
            testTag = "toggle_include_mining_target",
            onCheckedChange = onToggleInclude
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSaveHistory,
                enabled = calc.extractedValueRupiah > 0.0,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("save_mining_history_btn"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan", fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Button(
                onClick = { onTunaikan(zakatAmt) },
                enabled = zakatAmt > 0.0,
                modifier = Modifier
                    .weight(1.3f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("tunaikan_mining_btn"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tunaikan", fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MustaghallatZakatCard(
    commodities: ZakatCommoditiesState,
    goldPricePerGram: Double,
    nisab85g: Double,
    includedInTarget: Boolean,
    onUpdate: (com.example.core.zakat.ZakatMustaghallatCalculation) -> Unit,
    onToggleInclude: (Boolean) -> Unit,
    onTunaikan: (Double) -> Unit,
    onSaveHistory: () -> Unit
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    val calc = commodities.mustaghallat
    val isObligatory = calc.isObligatory(goldPricePerGram)
    val zakatAmt = calc.zakatAmount(goldPricePerGram)

    var grossText by remember { mutableStateOf(formatInputNumber(calc.annualGrossRentalIncome)) }
    var expenseText by remember { mutableStateOf(formatInputNumber(calc.annualMaintenanceAndExpenses)) }
    LaunchedEffect(calc.annualGrossRentalIncome) {
        if ((grossText.toDoubleOrNull() ?: 0.0) != calc.annualGrossRentalIncome) {
            grossText = formatInputNumber(calc.annualGrossRentalIncome)
        }
    }
    LaunchedEffect(calc.annualMaintenanceAndExpenses) {
        if ((expenseText.toDoubleOrNull() ?: 0.0) != calc.annualMaintenanceAndExpenses) {
            expenseText = formatInputNumber(calc.annualMaintenanceAndExpenses)
        }
    }

    CommoditySectionCard(
        icon = Icons.Default.Apartment,
        title = "Sewa & Properti Produktif (Mustaghallat)",
        subtitle = "Hasil sewa ruko, kost, kendaraan, mesin vs nisab 85g emas",
        badgeText = if (isObligatory) "WAJIB" else "SEWA",
        isActive = isObligatory
    ) {
        OutlinedTextField(
            value = calc.assetName,
            onValueChange = { onUpdate(calc.copy(assetName = it)) },
            label = { Text("Nama Aset / Properti Produktif") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mustaghallat_name_input")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = grossText,
                onValueChange = { raw ->
                    grossText = raw
                    val v = raw.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onUpdate(calc.copy(annualGrossRentalIncome = v))
                },
                label = { Text("Sewa Kotor/Thn") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("mustaghallat_gross_input")
            )
            OutlinedTextField(
                value = expenseText,
                onValueChange = { raw ->
                    expenseText = raw
                    val v = raw.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onUpdate(calc.copy(annualMaintenanceAndExpenses = v))
                },
                label = { Text("Biaya Perawatan") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("mustaghallat_expense_input")
            )
        }

        Text(
            text = "Metode Fiqh Perhitungan",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MustaghallatMethod.entries.forEach { method ->
                val selected = calc.method == method
                FilterChip(
                    selected = selected,
                    onClick = { onUpdate(calc.copy(method = method)) },
                    label = {
                        Text(
                            text = when (method) {
                                MustaghallatMethod.PROFIT_2_5_PERCENT -> "Bersih 2,5%"
                                MustaghallatMethod.CROP_ANALOGY_5_PERCENT -> "Bersih 5%"
                                MustaghallatMethod.CROP_ANALOGY_10_PERCENT -> "Kotor 10%"
                            },
                            fontSize = 11.sp
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("mustaghallat_${method.name.lowercase()}")
                )
            }
        }
        Text(
            text = calc.method.description,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CommodityResultBanner(
            label = "Zakat Mustaghallat Terhitung",
            amountText = "Rp ${nf.format(zakatAmt)}",
            detailText = "Dasar pengenaan: Rp ${nf.format(calc.taxableBase)} vs Nisab 85g (Rp ${nf.format(nisab85g)}).",
            isObligatory = isObligatory
        )

        ReserveLinkSwitchRow(
            label = "Sambungkan ke target Rekening Zakat Wajib",
            checked = includedInTarget,
            testTag = "toggle_include_mustaghallat_target",
            onCheckedChange = onToggleInclude
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSaveHistory,
                enabled = calc.annualGrossRentalIncome > 0.0,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("save_mustaghallat_history_btn"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan", fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Button(
                onClick = { onTunaikan(zakatAmt) },
                enabled = zakatAmt > 0.0,
                modifier = Modifier
                    .weight(1.3f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("tunaikan_mustaghallat_btn"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tunaikan", fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun CommodityHistorySection(
    entries: List<CommodityHistoryEntry>,
    unpaidTotal: Double,
    paidTotal: Double,
    onTogglePaid: (String) -> Unit,
    onDelete: (String) -> Unit,
    onTunaikanEntry: (CommodityHistoryEntry) -> Unit
) {
    val nf = remember { AmanahFormatters.numberFormat() }
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, UNPAID, PAID
    val filteredEntries = remember(entries, statusFilter) {
        when (statusFilter) {
            "UNPAID" -> entries.filter { !it.isPaid }
            "PAID" -> entries.filter { it.isPaid }
            else -> entries
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("commodity_history_section"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "Riwayat Komoditas",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Riwayat & Audit Nisab (${entries.size})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Belum: Rp ${nf.format(unpaidTotal)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (unpaidTotal > 0.0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (paidTotal > 0.0) {
                Text(
                    text = "Total entri ditandai lunas: Rp ${nf.format(paidTotal)}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (entries.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "Semua (${entries.size})",
                        "UNPAID" to "Belum Lunas (${entries.count { !it.isPaid }})",
                        "PAID" to "Lunas (${entries.count { it.isPaid }})"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("history_status_filter_${key.lowercase()}")
                        )
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                Text(
                    text = if (entries.isEmpty()) {
                        "Belum ada entri tersimpan. Tekan tombol Simpan pada salah satu kartu komoditas di atas untuk mencatat beberapa panen, ternak, tambang, atau properti sewa beserta snapshot Nisab-nya."
                    } else {
                        "Tidak ada entri pada filter status ini."
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                filteredEntries.forEachIndexed { idx, entry ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("commodity_history_item_$idx"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (entry.isPaid) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (entry.isPaid) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${entry.category.displayName} • ${AmanahFormatters.formatDateShort(entry.recordedAtMillis)}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = entry.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = entry.detailSummary,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Rp ${nf.format(entry.amountRupiah)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (entry.isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                            }

                            if (entry.nisabStatusLabel.isNotBlank() || entry.nisabThresholdRupiah != null || entry.baseValueRupiah != null || entry.auditNote.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        val statusRate = listOf(entry.nisabStatusLabel, entry.rateLabel)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                        if (statusRate.isNotBlank()) {
                                            Text(
                                                text = "Audit Nisab: $statusRate",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        val valuationLine = buildList {
                                            entry.baseValueRupiah?.let { add("Dasar/Aset: Rp ${nf.format(it)}") }
                                            entry.nisabThresholdRupiah?.let { add("Ambang Nisab: Rp ${nf.format(it)}") }
                                        }.joinToString(" | ")
                                        if (valuationLine.isNotBlank()) {
                                            Text(
                                                text = valuationLine,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (entry.auditNote.isNotBlank()) {
                                            Text(
                                                text = entry.auditNote,
                                                fontSize = 9.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = entry.isPaid,
                                    onClick = { onTogglePaid(entry.id) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (entry.isPaid) "Lunas" else "Tandai Lunas",
                                            fontSize = 11.sp
                                        )
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("toggle_paid_history_$idx")
                                )
                                if (!entry.isPaid && entry.amountRupiah > 0.0) {
                                    OutlinedButton(
                                        onClick = { onTunaikanEntry(entry) },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("pay_history_$idx"),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Text("Tunaikan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { onDelete(entry.id) },
                                    modifier = Modifier.testTag("delete_history_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Hapus entri ${entry.title}",
                                        tint = MaterialTheme.colorScheme.error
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

private fun formatInputNumber(value: Double): String {
    if (value == 0.0) return ""
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}
