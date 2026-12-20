package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.infaq.VaultContributorItem
import com.example.core.infaq.VaultContributorSource
import com.example.core.util.AmanahFormatters
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.isTactical
import java.util.Locale
import kotlin.math.abs

@Composable
fun VaultContributorsBreakdownList(
    contributors: List<VaultContributorItem>,
    isMasked: Boolean,
    modifier: Modifier = Modifier,
    initialLimit: Int = 5,
    onItemClick: ((VaultContributorItem) -> Unit)? = null
) {
    val isTactical = LocalAppThemeMode.current.isTactical
    val subShape = if (isTactical) CutCornerShape(6.dp) else RoundedCornerShape(10.dp)
    val pillShape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(8.dp)
    val monoFont = if (isTactical) ShareTechMonoFontFamily else null
    val nf = remember { AmanahFormatters.numberFormat() }

    var selectedSource by remember { mutableStateOf<VaultContributorSource?>(null) }
    var showAllItems by remember { mutableStateOf(false) }

    val filteredItems = remember(contributors, selectedSource) {
        if (selectedSource == null) contributors
        else contributors.filter { it.sourceType == selectedSource }
    }

    val totalFilteredInfaq = remember(filteredItems) {
        filteredItems.sumOf { it.infaqAmount }
    }

    val displayedItems = remember(filteredItems, showAllItems, initialLimit) {
        if (showAllItems || initialLimit <= 0 || filteredItems.size <= initialLimit) {
            filteredItems
        } else {
            filteredItems.take(initialLimit)
        }
    }

    fun maskRp(amount: Double): String {
        if (isMasked) return "Rp ••••••"
        return "Rp ${nf.format(abs(amount).toLong())}"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Filter chips per sumber
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedSource == null,
                onClick = { selectedSource = null },
                label = { Text("Semua (${contributors.size})", fontSize = 11.sp, fontFamily = monoFont) },
                shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape,
                modifier = Modifier.testTag("vault_contrib_filter_all")
            )
            VaultContributorSource.entries.forEach { src ->
                val count = contributors.count { it.sourceType == src }
                FilterChip(
                    selected = selectedSource == src,
                    onClick = { selectedSource = if (selectedSource == src) null else src },
                    label = { Text("${src.label} ($count)", fontSize = 11.sp, fontFamily = monoFont) },
                    shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape,
                    modifier = Modifier.testTag("vault_contrib_filter_${src.name.lowercase()}")
                )
            }
        }

        // Ringkasan jumlah filter
        Surface(
            shape = pillShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredItems.size} transaksi penyumbang",
                    fontSize = 11.sp,
                    fontFamily = monoFont,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Total: ${maskRp(totalFilteredInfaq)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = monoFont,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (filteredItems.isEmpty()) {
            Surface(
                shape = subShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountTree,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Belum ada transaksi penyumbang Vault pada filter ini.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            displayedItems.forEach { item ->
                VaultContributorRowCard(
                    item = item,
                    isMasked = isMasked,
                    maskRp = ::maskRp,
                    subShape = subShape,
                    pillShape = pillShape,
                    monoFont = monoFont,
                    onClick = if (onItemClick != null) ({ onItemClick(item) }) else null
                )
            }

            if (initialLimit > 0 && filteredItems.size > initialLimit) {
                OutlinedButton(
                    onClick = { showAllItems = !showAllItems },
                    shape = pillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("vault_contrib_toggle_all_btn"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (showAllItems) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showAllItems) "Ringkas Daftar" else "Lihat Semua (${filteredItems.size} transaksi)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Catatan sifat pooled Vault
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(13.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Saldo Virtual Vault menggabungkan seluruh kontribusi di atas ke satu kolam amanah (acc_vault) sebelum disalurkan ke mustahiq.",
                fontSize = 10.sp,
                lineHeight = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun VaultContributorRowCard(
    item: VaultContributorItem,
    isMasked: Boolean,
    maskRp: (Double) -> String,
    subShape: androidx.compose.ui.graphics.Shape,
    pillShape: androidx.compose.ui.graphics.Shape,
    monoFont: androidx.compose.ui.text.font.FontFamily?,
    onClick: (() -> Unit)? = null
) {
    val accentColor = when (item.sourceType) {
        VaultContributorSource.INCOME_ALLOCATION -> MaterialTheme.colorScheme.primary
        VaultContributorSource.EXPENSE_ROUND_UP -> MaterialTheme.colorScheme.secondary
        VaultContributorSource.NON_CASH_REZEKI -> MaterialTheme.colorScheme.tertiary
    }
    val sourceIcon = when (item.sourceType) {
        VaultContributorSource.INCOME_ALLOCATION -> Icons.Default.Savings
        VaultContributorSource.EXPENSE_ROUND_UP -> Icons.Default.ShoppingBag
        VaultContributorSource.NON_CASH_REZEKI -> Icons.Default.CardGiftcard
    }
    val rateLabel = if (item.effectiveRatePercent > 0.0) {
        val rounded = String.format(Locale.forLanguageTag("id-ID"), "%.1f", item.effectiveRatePercent).removeSuffix(",0")
        "$rounded%"
    } else {
        "Manual"
    }

    Surface(
        shape = subShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
        onClick = { onClick?.invoke() },
        enabled = onClick != null
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = sourceIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Surface(
                        shape = pillShape,
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = item.sourceType.label,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = monoFont,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = pillShape,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = "Tarif $rateLabel",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = monoFont,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isMasked) "+Rp ••••••" else "+${maskRp(item.infaqAmount)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = monoFont,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = item.description,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${AmanahFormatters.formatDateShort(item.date)} • ${item.hijriLabel}",
                    fontSize = 10.sp,
                    fontFamily = monoFont,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.baseAmount > 0.0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Basis: ${maskRp(item.baseAmount)}",
                        fontSize = 10.sp,
                        fontFamily = monoFont,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Pos Akun: ${item.accountName}",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultContributorsBottomSheet(
    contributors: List<VaultContributorItem>,
    vaultBalance: Double,
    totalAllocatedToVault: Double,
    isMasked: Boolean,
    onToggleMask: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isTactical = LocalAppThemeMode.current.isTactical
    val titleFont = if (isTactical) ChakraPetchFontFamily else null
    val monoFont = if (isTactical) ShareTechMonoFontFamily else null
    val pillShape = if (isTactical) CutCornerShape(4.dp) else RoundedCornerShape(8.dp)
    val nf = remember { AmanahFormatters.numberFormat() }

    fun maskRp(amount: Double): String {
        if (isMasked) return "Rp ••••••"
        return "Rp ${nf.format(abs(amount).toLong())}"
    }

    var selectedSource by remember { mutableStateOf<VaultContributorSource?>(null) }
    val filteredItems = remember(contributors, selectedSource) {
        if (selectedSource == null) contributors
        else contributors.filter { it.sourceType == selectedSource }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isTactical) "// SUMBER PEMBENTUK INFAQ VAULT" else "Rincian Pemasukan Penyumbang Vault",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = titleFont,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Masuk Akumulatif: ${maskRp(totalAllocatedToVault)} • Sisa Vault Saat Ini: ${maskRp(vaultBalance)}",
                        fontSize = 11.sp,
                        fontFamily = monoFont,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onToggleMask,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("vault_sheet_mask_btn")
                ) {
                    Icon(
                        imageVector = if (isMasked) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (isMasked) "Tampilkan Nominal" else "Sembunyikan Nominal",
                        tint = if (isMasked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("vault_sheet_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedSource == null,
                    onClick = { selectedSource = null },
                    label = { Text("Semua (${contributors.size})", fontSize = 11.sp, fontFamily = monoFont) },
                    shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape
                )
                VaultContributorSource.entries.forEach { src ->
                    val count = contributors.count { it.sourceType == src }
                    FilterChip(
                        selected = selectedSource == src,
                        onClick = { selectedSource = if (selectedSource == src) null else src },
                        label = { Text("${src.label} ($count)", fontSize = 11.sp, fontFamily = monoFont) },
                        shape = if (isTactical) CutCornerShape(4.dp) else FilterChipDefaults.shape
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (filteredItems.isEmpty()) {
                Text(
                    text = "Belum ada transaksi penyumbang Vault untuk kategori ini.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredItems, key = { it.entryId }) { item ->
                        VaultContributorRowCard(
                            item = item,
                            isMasked = isMasked,
                            maskRp = ::maskRp,
                            subShape = if (isTactical) CutCornerShape(6.dp) else RoundedCornerShape(10.dp),
                            pillShape = pillShape,
                            monoFont = monoFont
                        )
                    }
                }
            }
        }
    }
}
