package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Overlay Taktis Terminal Arknights / Stronghold Protocol
 * Menghadirkan:
 * 1. Garis CRT scanline retro-futuristik / Clean Lab grid yang di-cache via drawWithCache.
 * 2. Garis siku neon taktis di 4 sudut layar (Tactical HUD Corner Brackets) dengan GPU graphicsLayer alpha.
 * 3. Indikator telemetry baris status protokol syariah.
 */
@Composable
fun TacticalTerminalOverlay(
    modifier: Modifier = Modifier,
    isLight: Boolean = false,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "crt_scanline_anim")
    val pulseGlowState = infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hud_pulse_glow"
    )

    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()

    Box(modifier = modifier.fillMaxSize()) {
        // Konten utama aplikasi
        content()

        // Layer 1: Static Tactical Grid / Scanlines / Hex / Left Rail (cached per size & mode, zero per-frame work)
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val canvasWidth = size.width
                    val canvasHeight = size.height
                    val safeTopInset = statusBarTopPx + 8.dp.toPx()
                    val safeBottomInset = navBarBottomPx + 8.dp.toPx()

                    if (isLight) {
                        val gridStep = 56.dp.toPx()
                        val gridLineColor = Color(0xFF0A1412).copy(alpha = 0.032f)
                        val crosshairColor = Color(0xFF006D44).copy(alpha = 0.12f)
                        val hexStrokeColor = Color(0xFF334944).copy(alpha = 0.045f)
                        val obsidianCapColor = Color(0xFF0A1412).copy(alpha = 0.75f)
                        val leftRailColor = Color(0xFF0A1412).copy(alpha = 0.24f)

                        val gridPath = Path().apply {
                            var x = gridStep
                            while (x < canvasWidth) {
                                moveTo(x, 0f)
                                lineTo(x, canvasHeight)
                                x += gridStep
                            }
                            var y = gridStep
                            while (y < canvasHeight) {
                                moveTo(0f, y)
                                lineTo(canvasWidth, y)
                                y += gridStep
                            }
                        }

                        val hexRadius = 18.dp.toPx()
                        val hexCenters = listOf(
                            Offset(canvasWidth - 36.dp.toPx(), 130.dp.toPx()),
                            Offset(canvasWidth - 64.dp.toPx(), 146.dp.toPx()),
                            Offset(canvasWidth - 36.dp.toPx(), 162.dp.toPx()),
                            Offset(canvasWidth - 28.dp.toPx(), canvasHeight - 170.dp.toPx()),
                            Offset(canvasWidth - 56.dp.toPx(), canvasHeight - 154.dp.toPx())
                        )
                        val hexPath = Path().apply {
                            hexCenters.forEach { c ->
                                for (vertex in 0..5) {
                                    val angle = Math.toRadians((60 * vertex - 30).toDouble())
                                    val vx = c.x + hexRadius * kotlin.math.cos(angle).toFloat()
                                    val vy = c.y + hexRadius * kotlin.math.sin(angle).toFloat()
                                    if (vertex == 0) moveTo(vx, vy) else lineTo(vx, vy)
                                }
                                close()
                            }
                        }

                        val crossSize = 3.5.dp.toPx()
                        val crosshairPath = Path().apply {
                            var crossX = gridStep * 2
                            while (crossX < canvasWidth) {
                                var crossY = gridStep * 3
                                while (crossY < canvasHeight) {
                                    moveTo(crossX - crossSize, crossY)
                                    lineTo(crossX + crossSize, crossY)
                                    moveTo(crossX, crossY - crossSize)
                                    lineTo(crossX, crossY + crossSize)
                                    crossY += gridStep * 4
                                }
                                crossX += gridStep * 3
                            }
                        }

                        val leftAxisX = 5.dp.toPx()
                        val topSafe = safeTopInset + 6.dp.toPx()
                        val bottomSafe = (canvasHeight - safeBottomInset - 6.dp.toPx()).coerceAtLeast(topSafe + 40.dp.toPx())
                        val leftRailPath = Path().apply {
                            moveTo(leftAxisX, topSafe)
                            lineTo(leftAxisX, bottomSafe)
                            var tickY = topSafe + 40.dp.toPx()
                            val tickEnd = leftAxisX + 3.dp.toPx()
                            while (tickY < bottomSafe - 24.dp.toPx()) {
                                moveTo(leftAxisX, tickY)
                                lineTo(tickEnd, tickY)
                                tickY += 72.dp.toPx()
                            }
                        }

                        val limeTopLeft = Offset(leftAxisX - 2.dp.toPx(), topSafe + 24.dp.toPx())
                        val limeSize = Size(5.dp.toPx(), 10.dp.toPx())
                        val anchorTopLeft = Offset(leftAxisX - 1.5.dp.toPx(), bottomSafe - 10.dp.toPx())
                        val anchorSize = Size(4.dp.toPx(), 10.dp.toPx())

                        val bracketLen = 20.dp.toPx()
                        val strokeW = 2.dp.toPx()
                        val insetX = 8.dp.toPx()
                        val topInsetY = safeTopInset
                        val bottomInsetY = safeBottomInset

                        onDrawBehind {
                            drawPath(gridPath, color = gridLineColor, style = Stroke(width = 1f))
                            drawPath(hexPath, color = hexStrokeColor, style = Stroke(width = 1.2f))
                            drawPath(crosshairPath, color = crosshairColor, style = Stroke(width = 1.3f))
                            drawPath(leftRailPath, color = leftRailColor, style = Stroke(width = 1.5f))
                            drawRect(color = Color(0xFF84CC16), topLeft = limeTopLeft, size = limeSize)
                            drawRect(color = Color(0xFF0A1412).copy(alpha = 0.7f), topLeft = anchorTopLeft, size = anchorSize)

                            // Static vertical corner caps (obsidian)
                            drawLine(obsidianCapColor, Offset(insetX, topInsetY), Offset(insetX, topInsetY + bracketLen), strokeW, StrokeCap.Square)
                            drawLine(obsidianCapColor, Offset(canvasWidth - insetX, topInsetY), Offset(canvasWidth - insetX, topInsetY + bracketLen), strokeW, StrokeCap.Square)
                            drawLine(obsidianCapColor, Offset(insetX, canvasHeight - bottomInsetY - bracketLen), Offset(insetX, canvasHeight - bottomInsetY), strokeW, StrokeCap.Square)
                            drawLine(obsidianCapColor, Offset(canvasWidth - insetX, canvasHeight - bottomInsetY - bracketLen), Offset(canvasWidth - insetX, canvasHeight - bottomInsetY), strokeW, StrokeCap.Square)
                        }
                    } else {
                        val step = 4.dp.toPx()
                        val scanlineColor = Color(0xFF00FF9D).copy(alpha = 0.025f)
                        val scanlinePath = Path().apply {
                            var currentY = 0f
                            while (currentY < canvasHeight) {
                                moveTo(0f, currentY)
                                lineTo(canvasWidth, currentY)
                                currentY += step
                            }
                        }

                        onDrawBehind {
                            drawPath(scanlinePath, color = scanlineColor, style = Stroke(width = 1f))
                        }
                    }
                }
        )

        // Layer 2: Animated Tactical Corner HUD Brackets (GPU-only alpha update, zero draw invalidation)
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val pulse = pulseGlowState.value
                    alpha = if (isLight) (0.6f + pulse * 0.35f).coerceAtMost(1f) else pulse * 0.75f
                }
                .drawWithCache {
                    val canvasWidth = size.width
                    val canvasHeight = size.height
                    val safeTopInset = statusBarTopPx + 8.dp.toPx()
                    val safeBottomInset = navBarBottomPx + 8.dp.toPx()
                    val strokeW = 2.dp.toPx()
                    val insetX = 8.dp.toPx()

                    if (isLight) {
                        val bracketLen = 20.dp.toPx()
                        val bracketColor = Color(0xFF006D44)
                        val topInsetY = safeTopInset
                        val bottomInsetY = safeBottomInset

                        onDrawBehind {
                            drawLine(bracketColor, Offset(insetX, topInsetY), Offset(insetX + bracketLen, topInsetY), strokeW, StrokeCap.Square)
                            drawLine(bracketColor, Offset(canvasWidth - insetX - bracketLen, topInsetY), Offset(canvasWidth - insetX, topInsetY), strokeW, StrokeCap.Square)
                            drawLine(bracketColor, Offset(insetX, canvasHeight - bottomInsetY), Offset(insetX + bracketLen, canvasHeight - bottomInsetY), strokeW, StrokeCap.Square)
                            drawLine(bracketColor, Offset(canvasWidth - insetX - bracketLen, canvasHeight - bottomInsetY), Offset(canvasWidth - insetX, canvasHeight - bottomInsetY), strokeW, StrokeCap.Square)
                        }
                    } else {
                        val bracketLen = 22.dp.toPx()
                        val bracketColor = Color(0xFF00FF9D)
                        val topY = safeTopInset
                        val bottomY = (canvasHeight - safeBottomInset).coerceAtLeast(topY + bracketLen + 4.dp.toPx())

                        onDrawBehind {
                            // Top-Left ┌
                            drawLine(bracketColor, Offset(insetX, topY), Offset(insetX + bracketLen, topY), strokeW, StrokeCap.Square)
                            drawLine(bracketColor, Offset(insetX, topY), Offset(insetX, topY + bracketLen), strokeW, StrokeCap.Square)
                            // Top-Right ┐
                            drawLine(bracketColor, Offset(canvasWidth - insetX - bracketLen, topY), Offset(canvasWidth - insetX, topY), strokeW, StrokeCap.Square)
                            drawLine(bracketColor, Offset(canvasWidth - insetX, topY), Offset(canvasWidth - insetX, topY + bracketLen), strokeW, StrokeCap.Square)
                            // Bottom-Left └
                            drawLine(bracketColor, Offset(insetX, bottomY), Offset(insetX + bracketLen, bottomY), strokeW, StrokeCap.Square)
                            drawLine(bracketColor, Offset(insetX, bottomY - bracketLen), Offset(insetX, bottomY), strokeW, StrokeCap.Square)
                            // Bottom-Right ┘
                            drawLine(bracketColor, Offset(canvasWidth - insetX - bracketLen, bottomY), Offset(canvasWidth - insetX, bottomY), strokeW, StrokeCap.Square)
                            drawLine(bracketColor, Offset(canvasWidth - insetX, bottomY - bracketLen), Offset(canvasWidth - insetX, bottomY), strokeW, StrokeCap.Square)
                        }
                    }
                }
        )
    }
}

/**
 * Banner Telemetri Taktis ala Cyber Terminal Console
 */
@Composable
fun TacticalTelemetryRibbon(
    modifier: Modifier = Modifier,
    isLight: Boolean = false
) {
    val bgColors = if (isLight) {
        listOf(
            Color(0xFFE4ECE9),
            Color(0xFFD0F0E2),
            Color(0xFFE4ECE9)
        )
    } else {
        listOf(
            Color(0xFF071210),
            Color(0xFF0A1E18),
            Color(0xFF071210)
        )
    }
    val borderColor = if (isLight) Color(0xFF76938C) else Color(0xFF00FF9D).copy(alpha = 0.4f)
    val accentColor = if (isLight) Color(0xFF006D44) else Color(0xFF00FF9D)
    val statusColor = if (isLight) Color(0xFFB86600) else Color(0xFFFFD54F)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                brush = Brush.horizontalGradient(colors = bgColors)
            )
            .border(
                width = 0.8.dp,
                color = borderColor,
                shape = CutCornerShape(topStart = 0.dp, topEnd = 6.dp, bottomStart = 6.dp, bottomEnd = 0.dp)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(accentColor, CutCornerShape(2.dp))
                )
                Text(
                    text = "SYS//ONLINE • STRONGHOLD PROTOCOL",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    letterSpacing = 0.8.sp
                )
            }
            Text(
                text = "STATUS: [AMANAH_VERIFIED]",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 8.5.sp,
                color = statusColor,
                letterSpacing = 0.5.sp
            )
        }
    }
}
