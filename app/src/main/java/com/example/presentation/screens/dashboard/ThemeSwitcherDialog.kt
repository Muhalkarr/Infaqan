package com.example.presentation.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.isTactical

@Composable
fun ThemeSwitcherDialog(
    themeMode: AppThemeMode,
    isDarkMode: Boolean,
    isHighContrast: Boolean,
    onDismiss: () -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onToggleHighContrast: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Tema & Aksesibilitas",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Pilih preferensi visual tampilan yang nyaman untuk mata Anda:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ThemeOptionCard(
                    title = "📱 Ikuti Sistem Ponsel (Otomatis)",
                    description = "Menyesuaikan otomatis dengan mode cerah atau gelap pada pengaturan ponsel Anda",
                    isSelected = themeMode == AppThemeMode.FOLLOW_SYSTEM,
                    onClick = { onSelectTheme(AppThemeMode.FOLLOW_SYSTEM) }
                )

                ThemeOptionCard(
                    title = "⚡ Protokol Taktis (Gelap // Cyber Terminal)",
                    description = "Retro-futuristik sci-fi HUD dengan aksen phosphor cyber green & dark obsidian",
                    isSelected = themeMode == AppThemeMode.TACTICAL_CYBER,
                    onClick = { onSelectTheme(AppThemeMode.TACTICAL_CYBER) }
                )

                ThemeOptionCard(
                    title = "🔬 Protokol Taktis (Terang // Clean Lab)",
                    description = "Cleanroom Lab cerah beraksen tactical emerald, wireframe borders & amber HUD",
                    isSelected = themeMode == AppThemeMode.TACTICAL_LIGHT,
                    onClick = { onSelectTheme(AppThemeMode.TACTICAL_LIGHT) }
                )

                ThemeOptionCard(
                    title = "🌙 Elegant Dark",
                    description = "Nuansa obsidian & emerald glow beraksen emas",
                    isSelected = themeMode == AppThemeMode.ELEGANT_DARK,
                    onClick = { onSelectTheme(AppThemeMode.ELEGANT_DARK) }
                )

                ThemeOptionCard(
                    title = "☀️ Light Mode",
                    description = "Latar terang bersih, ramah saat siang hari",
                    isSelected = themeMode == AppThemeMode.LIGHT_MODE,
                    onClick = { onSelectTheme(AppThemeMode.LIGHT_MODE) }
                )

                ThemeOptionCard(
                    title = "👁️ High-Contrast Light (Aksesibilitas)",
                    description = "Teks hitam pekat & garis tegas untuk visibilitas optimal",
                    isSelected = themeMode == AppThemeMode.HIGH_CONTRAST_LIGHT,
                    onClick = { onSelectTheme(AppThemeMode.HIGH_CONTRAST_LIGHT) }
                )

                ThemeOptionCard(
                    title = "🖤 High-Contrast Dark",
                    description = "Hitam OLED murni dengan kontras teks maksimal",
                    isSelected = themeMode == AppThemeMode.HIGH_CONTRAST_DARK,
                    onClick = { onSelectTheme(AppThemeMode.HIGH_CONTRAST_DARK) }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = if (themeMode.isTactical) CutCornerShape(4.dp) else ButtonDefaults.shape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Tutup", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = if (themeMode.isTactical) CutCornerShape(12.dp) else RoundedCornerShape(18.dp)
    )
}

@Composable
fun ThemeOptionCard(
    title: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val currentTheme = LocalAppThemeMode.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = if (currentTheme.isTactical) CutCornerShape(6.dp) else RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = if (currentTheme.isTactical) Icons.Default.Check else Icons.Default.CheckCircle,
                    contentDescription = "Terpilih",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
