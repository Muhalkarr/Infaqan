package com.example.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Klasifikasi ukuran jendela adaptif berbasis lebar kontainer aktual (aman untuk
 * split-screen, foldable, tablet, dan ChromeOS tanpa membaca konfigurasi statis).
 */
enum class AmanahWindowSizeClass {
    COMPACT,  // < 600.dp (ponsel potret)
    MEDIUM,   // 600..839.dp (foldable terbuka / tablet kecil)
    EXPANDED; // >= 840.dp (tablet / lanskap lebar / desktop)

    val isTabletOrWide: Boolean get() = this != COMPACT
    val shouldUseNavigationRail: Boolean get() = this == EXPANDED

    companion object {
        fun fromWidthDp(widthDp: Float): AmanahWindowSizeClass = when {
            widthDp >= 840f -> EXPANDED
            widthDp >= 600f -> MEDIUM
            else -> COMPACT
        }
    }
}

/**
 * Membungkus konten layar agar otomatis terpusat dengan batas lebar baca yang nyaman
 * di tablet maupun perangkat layar lipat.
 */
@Composable
fun AmanahAdaptiveContentPane(
    maxWidth: Dp = 840.dp,
    modifier: Modifier = Modifier,
    content: @Composable (AmanahWindowSizeClass) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val windowClass = AmanahWindowSizeClass.fromWidthDp(this.maxWidth.value)
        val boundedModifier = if (windowClass.isTabletOrWide) {
            Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth)
        } else {
            Modifier.fillMaxWidth()
        }
        Box(modifier = boundedModifier) {
            content(windowClass)
        }
    }
}
