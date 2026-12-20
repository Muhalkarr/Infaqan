package com.example.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.AmanahFormatters
import com.example.core.zakat.HaulAlertSeverity
import com.example.core.zakat.HaulAndHijriAlertSummary

/**
 * Kartu peringatan proaktif terpadu untuk Hitung Mundur Haul Zakat Maal
 * dan Pengingat Bulanan Hijriyah (termasuk bulan Vault yang belum lunas).
 */
@Composable
fun HaulAndHijriAlertBanner(
    alertSummary: HaulAndHijriAlertSummary,
    modifier: Modifier = Modifier,
    onOpenZakatAccount: (() -> Unit)? = null,
    onOpenNotifications: (() -> Unit)? = null,
    onDisburseNow: (() -> Unit)? = null,
    isMasked: Boolean = false
) {
    val haul = alertSummary.haulAlert
    val hijri = alertSummary.hijriReminder
    var expanded by remember {
        mutableStateOf(
            haul.severity == HaulAlertSeverity.DUE ||
                haul.severity == HaulAlertSeverity.URGENT ||
                hijri.hasUnpaidPreviousMonths
        )
    }

    val accentColor = when (haul.severity) {
        HaulAlertSeverity.DUE -> MaterialTheme.colorScheme.error
        HaulAlertSeverity.URGENT -> MaterialTheme.colorScheme.error
        HaulAlertSeverity.WARNING -> MaterialTheme.colorScheme.secondary
        HaulAlertSeverity.INFO -> MaterialTheme.colorScheme.primary
    }

    val formatRp: (Double) -> String = { amount ->
        if (isMasked) "Rp ••••••" else AmanahFormatters.formatRupiah(amount)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("haul_hijri_alert_banner"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = accentColor.copy(alpha = 0.08f)
        ),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Hitung Mundur Haul
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (haul.severity == HaulAlertSeverity.DUE || haul.severity == HaulAlertSeverity.URGENT) {
                            Icons.Default.Warning
                        } else {
                            Icons.Default.Schedule
                        },
                        contentDescription = "Peringatan Haul dan Hijriyah",
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = haul.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Hari ini: ${hijri.currentHijriLabel}",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = accentColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = when {
                            haul.isNisabReached && haul.isHaulFulfilled -> "JATUH TEMPO"
                            haul.isNisabReached -> "H-${haul.daysRemaining}"
                            else -> "${(haul.progressFraction * 100).toInt()}%"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Tutup detail pengingat" else "Buka detail pengingat",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            LinearProgressIndicator(
                progress = { haul.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            // Lencana ringkas bila ada tunggakan bulan Hijriyah sebelumnya
            if (hijri.hasUnpaidPreviousMonths) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${hijri.unpaidPreviousMonths.size} bulan Hijriyah lalu belum tuntas (sisa ${formatRp(hijri.unpaidPreviousMonths.sumOf { it.remainingAmount })})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = haul.message,
                        fontSize = 11.5.sp,
                        lineHeight = 16.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (haul.isNisabReached && haul.estimatedZakatObligation > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Estimasi Zakat Wajib", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatRp(haul.estimatedZakatObligation), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    if (haul.reserveShortfallAmount > 1.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Kekurangan Rekening Zakat", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                            Text(formatRp(haul.reserveShortfallAmount), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    if (hijri.hasUnpaidPreviousMonths || hijri.upcomingMilestoneTitle != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }

                    hijri.unpaidPreviousMonths.take(3).forEach { bucket ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "• Vault ${bucket.shortLabel}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Sisa ${formatRp(bucket.remainingAmount)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    if (hijri.upcomingMilestoneTitle != null && hijri.upcomingMilestoneHint != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = hijri.upcomingMilestoneTitle,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = hijri.upcomingMilestoneHint,
                                    fontSize = 10.5.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Baris Tombol Aksi (minimal 48dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onDisburseNow != null && (haul.isHaulFulfilled || hijri.hasUnpaidPreviousMonths)) {
                            Button(
                                onClick = onDisburseNow,
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("alert_banner_disburse_btn")
                            ) {
                                Text("Tunaikan", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        } else if (onOpenZakatAccount != null) {
                            OutlinedButton(
                                onClick = onOpenZakatAccount,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("alert_banner_open_account_btn")
                            ) {
                                Text("Rekening Zakat", fontSize = 11.sp, maxLines = 1)
                            }
                        }

                        if (onOpenNotifications != null) {
                            OutlinedButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("alert_banner_notif_settings_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = "Atur notifikasi Haul",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Atur", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
