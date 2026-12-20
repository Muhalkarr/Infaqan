package com.example.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.state.AmanahLedgerUiState
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberTacticalBorder
import com.example.ui.theme.CyberTacticalGold
import com.example.ui.theme.CyberTerminalBackground
import com.example.ui.theme.CyberTerminalSurface
import com.example.ui.theme.CyberTerminalSurfaceVariant
import com.example.ui.theme.CyberTerminalTextPrimary
import com.example.ui.theme.CyberTerminalTextSecondary
import com.example.ui.theme.TacticalLightBackground
import com.example.ui.theme.TacticalLightBorder
import com.example.ui.theme.TacticalLightLimeAccent
import com.example.ui.theme.TacticalLightPrimary
import com.example.ui.theme.TacticalLightSecondary
import com.example.ui.theme.TacticalLightSurface
import com.example.ui.theme.TacticalLightSurfaceVariant
import com.example.ui.theme.TacticalLightTextPrimary
import com.example.ui.theme.TacticalLightTextSecondary
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

enum class TacticalBootPhase {
    CONSOLE_LOG,
    LAB_OS_LOADING,
    CREDENTIAL_READY,
    AUTHENTICATION_VERIFIED
}

@Immutable
data class TacticalBootLogLine(
    val tag: String,
    val moduleName: String,
    val pseudoCode: String,
    val statusResult: String,
    val isWarning: Boolean = false
)

@Immutable
data class TacticalTypedLogRowState(
    val line: TacticalBootLogLine,
    val typedCommand: String,
    val isTypingActive: Boolean,
    val isCheckComplete: Boolean
)

@Immutable
data class TacticalShariahQuote(
    val category: String,
    val code: String,
    val arabicSnippet: String,
    val text: String,
    val source: String
)

object TacticalBootContentProvider {
    val curatedQuotes: List<TacticalShariahQuote> = listOf(
        TacticalShariahQuote(
            category = "AMANAH",
            code = "DALIL//AN-NISA:58",
            arabicSnippet = "إِنَّ اللَّهَ يَأْمُرُكُمْ أَن تُؤَدُّوا الْأَمَانَاتِ إِلَىٰ أَهْلِهَا",
            text = "Sesungguhnya Allah menyuruh kamu menyampaikan amanah harta kepada yang berhak menerimanya.",
            source = "QS. An-Nisa: 58"
        ),
        TacticalShariahQuote(
            category = "KEJUJURAN",
            code = "HADITS//BUKHARI-MUSLIM",
            arabicSnippet = "فَإِنْ صَدَقَا وَبَيَّنَا بُورِكَ لَهُمَا فِي بَيْعِهِمَا",
            text = "Bila kedua pihak jujur dan transparan dalam bermuamalah, niscaya transaksi keduanya diberkahi.",
            source = "HR. Bukhari & Muslim"
        ),
        TacticalShariahQuote(
            category = "KEADILAN",
            code = "DALIL//AL-BAQARAH:282",
            arabicSnippet = "وَلَا تَسْأَمُوا أَن تَكْتُبُوهُ صَغِيرًا أَوْ كَبِيرًا",
            text = "Catatlah setiap transaksi kecil maupun besar; pencatatan amanah menegakkan keadilan dan menghilangkan keraguan.",
            source = "QS. Al-Baqarah: 282"
        ),
        TacticalShariahQuote(
            category = "KEJUJURAN",
            code = "DALIL//AL-MUTAFFIFIN:1-3",
            arabicSnippet = "وَيْلٌ لِّلْمُطَفِّفِينَ",
            text = "Peringatan tegas bagi yang mengurangi hak atau takaran; integritas hitungan adalah fondasi harta berkah.",
            source = "QS. Al-Mutaffifin: 1–3"
        ),
        TacticalShariahQuote(
            category = "ZAKAT",
            code = "DALIL//AT-TAUBAH:103",
            arabicSnippet = "خُذْ مِنْ أَمْوَالِهِمْ صَدَقَةً تُطَهِّرُهُمْ وَتُزَكِّيهِم",
            text = "Tunaikan zakat dan infaq dari sebagian harta untuk membersihkan jiwa serta menyucikan kepemilikan rezeki.",
            source = "QS. At-Taubah: 103"
        ),
        TacticalShariahQuote(
            category = "ZAKAT",
            code = "DALIL//ADZ-DZARIYAT:19",
            arabicSnippet = "وَفِي أَمْوَالِهِمْ حَقٌّ لِّلسَّائِلِ وَالْمَحْرُومِ",
            text = "Pada setiap harta yang kita kelola terdapat hak kaum dhuafa dan mustahiq yang wajib dijaga.",
            source = "QS. Adz-Dzariyat: 19"
        ),
        TacticalShariahQuote(
            category = "INFAQ",
            code = "HADITS//SHAHIH-MUSLIM",
            arabicSnippet = "مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ",
            text = "Sedekah tidak pernah mengurangi harta; setiap rupiah di Virtual Infaq Vault mengundang keberkahan yang lebih luas.",
            source = "HR. Muslim No. 2588"
        ),
        TacticalShariahQuote(
            category = "AMANAH",
            code = "HADITS//ABU-DAWUD",
            arabicSnippet = "أَدِّ الْأَمَانَةَ إِلَى مَنِ ائْتَمَنَكَ وَلَا تَخُنْ",
            text = "Tunaikanlah amanah kepada pihak yang mempercayaimu dan jangan pernah berkhianat terhadap kepercayaan.",
            source = "HR. Abu Dawud No. 3534"
        ),
        TacticalShariahQuote(
            category = "HALAL",
            code = "HADITS//THABRANI",
            arabicSnippet = "طَلَبُ الْحَلَالِ فَرِيضَةٌ بَعْدَ الْفَرِيضَةِ",
            text = "Menjaga kehalalan sumber Kasab dan Non-Kasab adalah kewajiban setelah kewajiban pokok ibadah.",
            source = "HR. Ath-Thabrani"
        ),
        TacticalShariahQuote(
            category = "ANTI-ISRAF",
            code = "DALIL//AL-ISRA:26-27",
            arabicSnippet = "وَلَا تُبَذِّرْ تَبْذِيرًا",
            text = "Kendalikan batas anggaran konsumsi dan jauhi perilaku boros (Israf) agar cadangan amanah tetap terjaga.",
            source = "QS. Al-Isra: 26–27"
        )
    )

    fun pickQuote(seed: Int): TacticalShariahQuote {
        val idx = ((seed % curatedQuotes.size) + curatedQuotes.size) % curatedQuotes.size
        return curatedQuotes[idx]
    }

    fun shouldPlayBootSequence(
        themeMode: AppThemeMode,
        isPinEnabled: Boolean,
        isBiometricEnabled: Boolean
    ): Boolean = (themeMode == AppThemeMode.TACTICAL_CYBER || themeMode == AppThemeMode.TACTICAL_LIGHT) &&
        (isPinEnabled || isBiometricEnabled)

    fun buildBootLogs(state: AmanahLedgerUiState): List<TacticalBootLogLine> {
        val isLight = state.themeMode == AppThemeMode.TACTICAL_LIGHT
        val modeLabel = if (isLight) "CLEAN-LAB // LIGHT" else "CYBER-TERMINAL // DARK"
        val pinGuard = if (state.securityConfig.isPinEnabled) "PIN6_SHA256" else "UNLOCKED"
        val bioFlag = if (state.securityConfig.isBiometricEnabled) "SENSOR_READY" else "PIN_FALLBACK"

        return listOf(
            TacticalBootLogLine(
                tag = "INIT",
                moduleName = "Kernel Mount",
                pseudoCode = "boot.mount(AMANAH_OS, v=\"${BuildConfig.VERSION_NAME}\")",
                statusResult = "OK"
            ),
            TacticalBootLogLine(
                tag = "CHK",
                moduleName = "Database Encryption",
                pseudoCode = "verifyCipher(db=\"ledger.db\", hash=\"$pinGuard\", entries=${state.journalEntries.size})",
                statusResult = "PASS"
            ),
            TacticalBootLogLine(
                tag = "CHK",
                moduleName = "Biometric Module",
                pseudoCode = "probeBiometric(cryptoPrompt=true, mode=\"$bioFlag\")",
                statusResult = if (state.securityConfig.isBiometricEnabled) "PASS" else "PIN",
                isWarning = !state.securityConfig.isBiometricEnabled
            ),
            TacticalBootLogLine(
                tag = "CHK",
                moduleName = "Sharia Logic Engine",
                pseudoCode = "auditEngine(haul=\"${state.shariahConfig.haulCalculationMethod.name}\", hijri=${state.selectedHijriOffset}d, rules=${state.rules.size})",
                statusResult = "PASS"
            ),
            TacticalBootLogLine(
                tag = "SYS",
                moduleName = "Vault & UI Pipeline",
                pseudoCode = "render.bind(theme=\"$modeLabel\", payouts=${state.infaqDistributions.size})",
                statusResult = "OK"
            )
        )
    }

    fun computeTypingSnapshot(
        logs: List<TacticalBootLogLine>,
        totalProgress: Float
    ): List<TacticalTypedLogRowState> {
        if (logs.isEmpty()) return emptyList()
        val clamped = totalProgress.coerceIn(0f, 1f)
        val totalChars = logs.sumOf { it.pseudoCode.length.coerceAtLeast(1) }
        var remainingChars = if (clamped >= 1f) {
            totalChars
        } else {
            floor((clamped * totalChars).toDouble()).toInt().coerceIn(0, totalChars)
        }

        val result = ArrayList<TacticalTypedLogRowState>(logs.size)
        for (index in logs.indices) {
            val line = logs[index]
            val lineLength = line.pseudoCode.length.coerceAtLeast(1)
            if (remainingChars >= lineLength && (clamped >= 1f || remainingChars > 0)) {
                result.add(
                    TacticalTypedLogRowState(
                        line = line,
                        typedCommand = line.pseudoCode,
                        isTypingActive = false,
                        isCheckComplete = true
                    )
                )
                remainingChars -= lineLength
            } else {
                result.add(
                    TacticalTypedLogRowState(
                        line = line,
                        typedCommand = line.pseudoCode.take(remainingChars),
                        isTypingActive = true,
                        isCheckComplete = false
                    )
                )
                break
            }
        }
        return result
    }
}

@Composable
fun TacticalBootLockScreen(
    state: AmanahLedgerUiState,
    bootPhase: TacticalBootPhase,
    enteredPin: String,
    errorMessage: String?,
    lockoutSeconds: Int,
    biometricSuccessAnimation: Boolean,
    verifiedMethodLabel: String = "PIN-6 SHA-256",
    initialQuoteSeed: Int,
    onSkipBoot: () -> Unit,
    onForgotPinFromBoot: () -> Unit = {},
    onDigitClick: (String) -> Unit,
    onBackspaceClick: () -> Unit,
    onBiometricClick: () -> Unit,
    onForgotPinClick: () -> Unit
) {
    val isLightLab = state.themeMode == AppThemeMode.TACTICAL_LIGHT
    val isBooting = bootPhase == TacticalBootPhase.CONSOLE_LOG ||
        bootPhase == TacticalBootPhase.LAB_OS_LOADING
    val isConsoleStyle = bootPhase == TacticalBootPhase.CONSOLE_LOG ||
        bootPhase == TacticalBootPhase.AUTHENTICATION_VERIFIED
    val showLightVisuals = isLightLab && !isConsoleStyle

    val bootLogs = remember(
        state.accounts.size,
        state.journalEntries.size,
        state.selectedHijriOffset,
        state.themeMode,
        state.securityConfig.isPinEnabled,
        state.securityConfig.isBiometricEnabled,
        state.rules.size,
        state.infaqDistributions.size
    ) {
        TacticalBootContentProvider.buildBootLogs(state)
    }

    val consoleTypingProgress = remember { Animatable(0f) }
    var loadingStageStep by remember { mutableIntStateOf(0) }
    var quoteRotationOffset by remember(initialQuoteSeed) { mutableIntStateOf(0) }
    val emblemDrawProgress = remember { Animatable(0f) }

    val activeQuote = remember(initialQuoteSeed, quoteRotationOffset) {
        TacticalBootContentProvider.pickQuote(initialQuoteSeed + quoteRotationOffset)
    }

    LaunchedEffect(bootPhase) {
        if (bootPhase == TacticalBootPhase.CONSOLE_LOG) {
            quoteRotationOffset = 0
            emblemDrawProgress.snapTo(0f)
            consoleTypingProgress.snapTo(0f)
            consoleTypingProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1850, easing = LinearEasing)
            )
        } else if (bootPhase == TacticalBootPhase.LAB_OS_LOADING) {
            consoleTypingProgress.snapTo(1f)
            loadingStageStep = 0
            quoteRotationOffset = 0
            emblemDrawProgress.snapTo(0f)
            emblemDrawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing)
            )
            loadingStageStep = 1
            delay(650L)
            quoteRotationOffset = 1
            delay(700L)
            loadingStageStep = 2
        } else {
            consoleTypingProgress.snapTo(1f)
            emblemDrawProgress.snapTo(1f)
        }
    }

    val backgroundColor by animateColorAsState(
        targetValue = if (showLightVisuals) TacticalLightBackground else CyberTerminalBackground,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "tactical_boot_bg"
    )
    val surfaceColor by animateColorAsState(
        targetValue = if (showLightVisuals) TacticalLightSurface else CyberTerminalSurface,
        animationSpec = tween(durationMillis = 650),
        label = "tactical_boot_surface"
    )
    val surfaceVariantColor by animateColorAsState(
        targetValue = if (showLightVisuals) TacticalLightSurfaceVariant else CyberTerminalSurfaceVariant,
        animationSpec = tween(durationMillis = 650),
        label = "tactical_boot_surface_var"
    )
    val primaryAccent by animateColorAsState(
        targetValue = if (showLightVisuals) TacticalLightPrimary else CyberNeonGreen,
        animationSpec = tween(durationMillis = 650),
        label = "tactical_boot_primary"
    )
    val secondaryAccent by animateColorAsState(
        targetValue = if (showLightVisuals) TacticalLightSecondary else CyberTacticalGold,
        animationSpec = tween(durationMillis = 650),
        label = "tactical_boot_secondary"
    )
    val borderColor by animateColorAsState(
        targetValue = if (showLightVisuals) TacticalLightBorder else CyberTacticalBorder,
        animationSpec = tween(durationMillis = 650),
        label = "tactical_boot_border"
    )
    val textPrimary by animateColorAsState(
        targetValue = if (showLightVisuals) TacticalLightTextPrimary else CyberTerminalTextPrimary,
        animationSpec = tween(durationMillis = 650),
        label = "tactical_boot_text_primary"
    )
    val textSecondary by animateColorAsState(
        targetValue = if (showLightVisuals) TacticalLightTextSecondary else CyberTerminalTextSecondary,
        animationSpec = tween(durationMillis = 650),
        label = "tactical_boot_text_secondary"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "tactical_boot_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_pulse"
    )
    val dbStackDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "db_stack_drift"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .then(
                if (isBooting) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSkipBoot
                    )
                } else {
                    Modifier
                }
            )
    ) {
        // Background geometric hex / grid canvas for Lab OS & Credential stages
        if (!isConsoleStyle) {
            TacticalLabBackgroundCanvas(
                isLightLab = showLightVisuals,
                accentColor = primaryAccent,
                secondaryColor = secondaryAccent,
                borderColor = borderColor,
                driftProgress = dbStackDrift,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Subtle watermark emblem behind console log / verification stages
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 80.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                MizanInfinityEmblemCanvas(
                    progress = 1f,
                    strokeColor = CyberTerminalTextSecondary.copy(alpha = 0.08f),
                    plusColor = CyberNeonGreen.copy(alpha = 0.10f),
                    minusColor = CyberTacticalGold.copy(alpha = 0.10f),
                    modifier = Modifier.size(220.dp, 110.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Lab OS / Console Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = if (isConsoleStyle) "AMANAH CONSOLE" else "AMANAH LEDGER",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        letterSpacing = 1.2.sp,
                        color = textPrimary
                    )
                    Text(
                        text = if (isConsoleStyle) {
                            "SECURITY MANAGEMENT SYSTEM"
                        } else {
                            "CENTRAL MASTER CONTROL"
                        },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        fontSize = 9.sp,
                        letterSpacing = 1.0.sp,
                        color = textSecondary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when (bootPhase) {
                                TacticalBootPhase.CONSOLE_LOG -> "BOOT//LOG "
                                TacticalBootPhase.AUTHENTICATION_VERIFIED -> "AUTH//OK "
                                else -> "SHARIAH  "
                            },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = textSecondary
                        )
                        Text(
                            text = "OS",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = primaryAccent
                        )
                    }
                }

                Surface(
                    color = surfaceVariantColor,
                    shape = CutCornerShape(4.dp),
                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(
                                    when {
                                        bootPhase == TacticalBootPhase.AUTHENTICATION_VERIFIED || biometricSuccessAnimation ->
                                            if (showLightVisuals) TacticalLightLimeAccent else CyberNeonGreen
                                        isBooting -> CyberTacticalGold
                                        else -> primaryAccent
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                bootPhase == TacticalBootPhase.AUTHENTICATION_VERIFIED || biometricSuccessAnimation -> "VERIFIED"
                                isBooting -> "BOOTING"
                                else -> "LOCKED"
                            },
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = primaryAccent
                        )
                    }
                }
            }

            // Main Phase Stage Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = bootPhase,
                    transitionSpec = {
                        (fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 16 })
                            .togetherWith(fadeOut(tween(220)))
                    },
                    label = "tactical_boot_phase_content"
                ) { phase ->
                    when (phase) {
                        TacticalBootPhase.CONSOLE_LOG -> {
                            TacticalConsoleLogPhaseContent(
                                logs = bootLogs,
                                typingProgress = consoleTypingProgress.value,
                                cursorAlpha = pulseAlpha
                            )
                        }
                        TacticalBootPhase.LAB_OS_LOADING -> {
                            TacticalLabLoadingPhaseContent(
                                isLightLab = showLightVisuals,
                                surfaceColor = surfaceColor,
                                surfaceVariantColor = surfaceVariantColor,
                                primaryAccent = primaryAccent,
                                secondaryAccent = secondaryAccent,
                                borderColor = borderColor,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                emblemProgress = emblemDrawProgress.value,
                                loadingStageStep = loadingStageStep,
                                dbStackDrift = dbStackDrift,
                                pulseAlpha = pulseAlpha,
                                quote = activeQuote,
                                quoteStepIndex = quoteRotationOffset
                            )
                        }
                        TacticalBootPhase.CREDENTIAL_READY -> {
                            TacticalCredentialStageContent(
                                state = state,
                                isLightLab = showLightVisuals,
                                surfaceColor = surfaceColor,
                                surfaceVariantColor = surfaceVariantColor,
                                primaryAccent = primaryAccent,
                                secondaryAccent = secondaryAccent,
                                borderColor = borderColor,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                enteredPin = enteredPin,
                                errorMessage = errorMessage,
                                lockoutSeconds = lockoutSeconds,
                                biometricSuccessAnimation = biometricSuccessAnimation,
                                quote = activeQuote,
                                onDigitClick = onDigitClick,
                                onBackspaceClick = onBackspaceClick,
                                onBiometricClick = onBiometricClick,
                                onForgotPinClick = onForgotPinClick
                            )
                        }
                        TacticalBootPhase.AUTHENTICATION_VERIFIED -> {
                            TacticalAuthVerifiedStageContent(
                                verifiedMethodLabel = verifiedMethodLabel,
                                cursorAlpha = pulseAlpha
                            )
                        }
                    }
                }
            }

            // Bottom Lab OS Signature Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (bootPhase) {
                        TacticalBootPhase.AUTHENTICATION_VERIFIED -> "SESSION VERIFIED // UNLOCKING"
                        TacticalBootPhase.CONSOLE_LOG,
                        TacticalBootPhase.LAB_OS_LOADING -> "PRE-BOOT SEQUENCE ACTIVE"
                        TacticalBootPhase.CREDENTIAL_READY -> "SHA-256 // AMANAH GUARD"
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 0.7.sp,
                    color = textSecondary.copy(alpha = 0.8f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "POWERED BY ",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = textSecondary
                    )
                    Text(
                        text = "AMANAH ENGINE",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(3.dp)
                            .background(primaryAccent)
                    )
                }
            }
        }

        // Dedicated Floating 'Tap to Skip' & 'Forgot PIN' Overlay Bar during Boot Log & 4-Second Animation
        AnimatedVisibility(
            visible = isBooting,
            enter = fadeIn(tween(250)) + slideInVertically(tween(250)) { it / 2 },
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 44.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onForgotPinFromBoot,
                    color = surfaceColor.copy(alpha = 0.94f),
                    shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
                    border = BorderStroke(1.dp, secondaryAccent.copy(alpha = 0.7f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("boot_forgot_pin_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Lupa PIN",
                            tint = secondaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "FORGOT PIN",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            color = secondaryAccent
                        )
                    }
                }

                Surface(
                    onClick = onSkipBoot,
                    color = surfaceVariantColor.copy(alpha = 0.94f),
                    shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
                    border = BorderStroke(1.2.dp, primaryAccent.copy(alpha = 0.75f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("tactical_boot_skip_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = "Tap to skip animasi boot",
                            tint = primaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TAP TO SKIP",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 1.0.sp,
                            color = textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TacticalConsoleLogPhaseContent(
    logs: List<TacticalBootLogLine>,
    typingProgress: Float,
    cursorAlpha: Float
) {
    val typedRows = remember(logs, typingProgress) {
        TacticalBootContentProvider.computeTypingSnapshot(logs, typingProgress)
    }
    val completedCount = typedRows.count { it.isCheckComplete }
    val allChecksComplete = typedRows.size == logs.size && completedCount == logs.size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .testTag("tactical_system_integrity_console"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = CyberTerminalSurfaceVariant.copy(alpha = 0.9f),
            shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
            border = BorderStroke(1.dp, CyberTacticalGold.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(cursorAlpha)
                        .background(if (allChecksComplete) CyberNeonGreen else CyberTacticalGold)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "SYSTEM INTEGRITY CHECK // PRE-BOOT DIAGNOSTIC",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = CyberTacticalGold
                )
            }
        }

        Text(
            text = "amanah@lab-os:~$ ./integrity-suite --verify=db,bio,sharia",
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            color = CyberTerminalTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        typedRows.forEach { rowState ->
            val line = rowState.line
            val completeAccent = if (line.isWarning) CyberTacticalGold else CyberNeonGreen
            val rowAccent = if (rowState.isCheckComplete) completeAccent else CyberTacticalGold
            val borderAlpha = if (rowState.isTypingActive) 0.72f else 0.35f
            val statusBadgeText = if (rowState.isCheckComplete) "[${line.statusResult}]" else "[SCAN]"

            Surface(
                color = CyberTerminalSurface.copy(alpha = if (rowState.isTypingActive) 0.95f else 0.84f),
                shape = CutCornerShape(4.dp),
                border = BorderStroke(if (rowState.isTypingActive) 1.dp else 0.75.dp, rowAccent.copy(alpha = borderAlpha)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tactical_integrity_row_${line.moduleName.lowercase().replace(' ', '_')}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "[${line.tag}]",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = rowAccent
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = line.moduleName,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = CyberTerminalTextPrimary
                            )
                        }
                        Text(
                            text = statusBadgeText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            color = rowAccent,
                            modifier = if (rowState.isCheckComplete) Modifier else Modifier.alpha(cursorAlpha)
                        )
                    }

                    val commandAnnotated = buildAnnotatedString {
                        withStyle(SpanStyle(color = rowAccent, fontWeight = FontWeight.Bold)) {
                            append("> ")
                        }
                        withStyle(
                            SpanStyle(
                                color = if (rowState.isTypingActive) CyberTerminalTextPrimary else CyberTerminalTextSecondary
                            )
                        ) {
                            append(rowState.typedCommand)
                        }
                        if (rowState.isTypingActive) {
                            withStyle(
                                SpanStyle(
                                    color = CyberNeonGreen.copy(alpha = cursorAlpha),
                                    fontWeight = FontWeight.Black
                                )
                            ) {
                                append("█")
                            }
                        }
                    }

                    Text(
                        text = commandAnnotated,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (allChecksComplete) {
                    "> INTEGRITY VERIFIED. STARTING 4s LAB OS ANIMATION "
                } else {
                    "> SYSTEM INTEGRITY CHECK ($completedCount/${logs.size}) "
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = CyberNeonGreen
            )
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .height(13.dp)
                    .alpha(cursorAlpha)
                    .background(CyberNeonGreen)
            )
        }
    }
}

@Composable
private fun TacticalAuthVerifiedStageContent(
    verifiedMethodLabel: String,
    cursorAlpha: Float
) {
    val fillProgress = remember { Animatable(0f) }
    LaunchedEffect(verifiedMethodLabel) {
        fillProgress.snapTo(0f)
        fillProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .testTag("tactical_auth_verified_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = CyberTerminalSurfaceVariant.copy(alpha = 0.92f),
            shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
            border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.8f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Authentication Verified",
                    tint = CyberNeonGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "[OK] ACCESS GRANTED // SESSION UNLOCKED",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = CyberNeonGreen
                )
            }
        }

        Text(
            text = "AUTHENTICATION VERIFIED",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 20.sp,
            letterSpacing = 1.4.sp,
            color = CyberTerminalTextPrimary
        )

        Surface(
            color = CyberTerminalSurface.copy(alpha = 0.92f),
            shape = CutCornerShape(6.dp),
            border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "[PASS] CREDENTIAL PROTOCOL",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = CyberNeonGreen
                    )
                    Text(
                        text = verifiedMethodLabel,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = CyberTacticalGold
                    )
                }
                Text(
                    text = "[OK] verifySessionToken(guard=\"AMANAH-OS\") == TRUE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = CyberTerminalTextPrimary
                )
                Text(
                    text = "[OK] Mounting Ledger Dashboard & Shariah Vault...",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = CyberTerminalTextSecondary
                )

                Spacer(modifier = Modifier.height(2.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(CyberTacticalBorder.copy(alpha = 0.4f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillProgress.value)
                            .height(4.dp)
                            .background(CyberNeonGreen)
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "> TRANSITIONING TO MAIN INTERFACE ",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = CyberNeonGreen
            )
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .height(13.dp)
                    .alpha(cursorAlpha)
                    .background(CyberNeonGreen)
            )
        }
    }
}

@Composable
private fun TacticalLabLoadingPhaseContent(
    isLightLab: Boolean,
    surfaceColor: Color,
    surfaceVariantColor: Color,
    primaryAccent: Color,
    secondaryAccent: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    emblemProgress: Float,
    loadingStageStep: Int,
    dbStackDrift: Float,
    pulseAlpha: Float,
    quote: TacticalShariahQuote,
    quoteStepIndex: Int
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Cascading stacked .DB file cards (Rhine Lab Archive inspiration)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
            contentAlignment = Alignment.Center
        ) {
            for (idx in 2 downTo 0) {
                val offsetShift = (idx - 1) * 14f + (dbStackDrift * 4f * (idx + 1))
                Surface(
                    color = if (idx == 0) surfaceColor else surfaceVariantColor.copy(alpha = 0.85f - idx * 0.18f),
                    shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f - idx * 0.18f)),
                    modifier = Modifier
                        .fillMaxWidth(0.86f - idx * 0.05f)
                        .height(54.dp)
                        .offset(x = offsetShift.dp, y = (idx * -7).dp)
                        .rotate(-2f + idx * 1.2f)
                ) {
                    if (idx == 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "AMANAH LEDGER .DB",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = textPrimary
                                )
                                Text(
                                    text = "<SHARIAH ARCHIVE // MIZAN>",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    color = textSecondary
                                )
                            }
                            Surface(
                                color = if (isLightLab) textPrimary else primaryAccent.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(2.dp)
                            ) {
                                Text(
                                    text = "-R--R--",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = if (isLightLab) surfaceColor else primaryAccent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Center Geometric Mizan Infinity Emblem + Status Line
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            MizanInfinityEmblemCanvas(
                progress = emblemProgress,
                strokeColor = textPrimary,
                plusColor = primaryAccent,
                minusColor = secondaryAccent,
                modifier = Modifier.size(116.dp, 58.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(pulseAlpha)
                            .background(if (isLightLab) TacticalLightLimeAccent else primaryAccent)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (loadingStageStep) {
                            0 -> "SYNCING SHARIAH RULES..."
                            1 -> "LOADING USER AUTHENTICATION SYSTEM"
                            else -> "PLEASE WAIT // PREPARING GUARD"
                        },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                        color = textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(160.dp)
                        .height(3.dp)
                        .background(borderColor.copy(alpha = 0.35f))
                ) {
                    val barFrac by animateFloatAsState(
                        targetValue = when (loadingStageStep) {
                            0 -> 0.42f
                            1 -> 0.78f
                            else -> 1.0f
                        },
                        animationSpec = tween(550, easing = FastOutSlowInEasing),
                        label = "boot_progress_bar"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barFrac)
                            .height(3.dp)
                            .background(primaryAccent)
                    )
                }
            }
        }

        // Rotating Financial Integrity Quranic Verse / Hadith Card
        AnimatedVisibility(
            visible = loadingStageStep >= 0,
            enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 8 }
        ) {
            AnimatedContent(
                targetState = quote,
                transitionSpec = {
                    (fadeIn(tween(360)) + slideInVertically(tween(360)) { it / 12 })
                        .togetherWith(fadeOut(tween(240)))
                },
                label = "rotating_shariah_quote"
            ) { rotatingQuote ->
                TacticalDalilQuoteCard(
                    quote = rotatingQuote,
                    surfaceColor = surfaceColor,
                    primaryAccent = primaryAccent,
                    secondaryAccent = secondaryAccent,
                    borderColor = borderColor,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    compact = false,
                    rotationBadge = "${quoteStepIndex + 1}/2"
                )
            }
        }
    }
}

@Composable
private fun TacticalCredentialStageContent(
    state: AmanahLedgerUiState,
    isLightLab: Boolean,
    surfaceColor: Color,
    surfaceVariantColor: Color,
    primaryAccent: Color,
    secondaryAccent: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    enteredPin: String,
    errorMessage: String?,
    lockoutSeconds: Int,
    biometricSuccessAnimation: Boolean,
    quote: TacticalShariahQuote,
    onDigitClick: (String) -> Unit,
    onBackspaceClick: () -> Unit,
    onBiometricClick: () -> Unit,
    onForgotPinClick: () -> Unit
) {
    val securityConfig = state.securityConfig
    val isLockedOut = lockoutSeconds > 0
    val keyShape = CutCornerShape(8.dp)

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Compact Dalil Reminder Card at top of credential screen
        TacticalDalilQuoteCard(
            quote = quote,
            surfaceColor = surfaceColor,
            primaryAccent = primaryAccent,
            secondaryAccent = secondaryAccent,
            borderColor = borderColor,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            compact = true
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Emblem + Guard Title + Status
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CutCornerShape(10.dp))
                        .background(surfaceVariantColor)
                        .border(1.dp, secondaryAccent.copy(alpha = 0.7f), CutCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (biometricSuccessAnimation) Icons.Default.CheckCircle else Icons.Default.Lock,
                        contentDescription = "Amanah Security Guard",
                        tint = if (biometricSuccessAnimation) primaryAccent else secondaryAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "USER AUTHENTICATION",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 0.8.sp,
                        color = textPrimary
                    )
                    Text(
                        text = "ACCESS LEVEL // ${state.userNameKasMukmin.uppercase()}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (lockoutSeconds > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    shape = CutCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LOCKOUT: TUNGGU $lockoutSeconds DETIK",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(
                    text = "MASUKKAN 6-DIGIT PIN KREDENSIAL",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = primaryAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Technical 6-digit PIN Indicator Squares
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(6) { index ->
                val isFilled = index < enteredPin.length
                val scale by animateFloatAsState(
                    targetValue = if (isFilled) 1.12f else 1.0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tactical_dot_scale"
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .scale(scale)
                        .clip(CutCornerShape(4.dp))
                        .background(
                            if (isFilled) primaryAccent else surfaceVariantColor.copy(alpha = 0.6f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isFilled) primaryAccent else borderColor,
                            shape = CutCornerShape(4.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isFilled) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(if (isLightLab) MaterialTheme.colorScheme.onPrimary else CyberTerminalBackground)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Tactical Numeric Keypad
        val keypadRows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("BIOMETRIC", "0", "BACKSPACE")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            for (row in keypadRows) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (key in row) {
                        when (key) {
                            "BIOMETRIC" -> {
                                if (securityConfig.isBiometricEnabled) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(keyShape)
                                            .background(primaryAccent.copy(alpha = 0.14f))
                                            .border(1.dp, primaryAccent.copy(alpha = 0.7f), keyShape)
                                            .clickable(enabled = !isLockedOut, onClick = onBiometricClick)
                                            .testTag("biometric_unlock_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Fingerprint,
                                            contentDescription = "Buka dengan Sidik Jari",
                                            tint = primaryAccent,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                } else {
                                    Box(modifier = Modifier.size(64.dp))
                                }
                            }
                            "BACKSPACE" -> {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(keyShape)
                                        .background(surfaceVariantColor.copy(alpha = 0.55f))
                                        .border(1.dp, borderColor.copy(alpha = 0.6f), keyShape)
                                        .clickable(
                                            enabled = !isLockedOut && enteredPin.isNotEmpty(),
                                            onClick = onBackspaceClick
                                        )
                                        .testTag("pin_backspace_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Hapus Angka",
                                        tint = if (enteredPin.isNotEmpty()) secondaryAccent else textSecondary.copy(alpha = 0.4f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(keyShape)
                                        .background(surfaceColor.copy(alpha = 0.92f))
                                        .border(1.dp, borderColor, keyShape)
                                        .clickable(enabled = !isLockedOut && enteredPin.length < 6) {
                                            onDigitClick(key)
                                        }
                                        .testTag("pin_key_$key"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = key,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        TextButton(
            onClick = onForgotPinClick,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("forgot_pin_button")
        ) {
            Icon(
                Icons.AutoMirrored.Filled.HelpOutline,
                contentDescription = null,
                tint = secondaryAccent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "LUPA PIN? PULIHKAN KREDENSIAL",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = secondaryAccent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TacticalDalilQuoteCard(
    quote: TacticalShariahQuote,
    surfaceColor: Color,
    primaryAccent: Color,
    secondaryAccent: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    compact: Boolean,
    rotationBadge: String? = null
) {
    Surface(
        color = surfaceColor.copy(alpha = 0.94f),
        shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 14.dp,
                vertical = if (compact) 10.dp else 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = primaryAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${quote.category} // ${quote.code}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                        color = primaryAccent
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (rotationBadge != null) {
                        Surface(
                            color = primaryAccent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(3.dp)
                        ) {
                            Text(
                                text = rotationBadge,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                color = primaryAccent,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = quote.source,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryAccent
                    )
                }
            }

            if (!compact) {
                Text(
                    text = quote.arabicSnippet,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = secondaryAccent,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = quote.text,
                fontSize = if (compact) 11.sp else 12.sp,
                lineHeight = if (compact) 15.sp else 17.sp,
                color = textPrimary,
                maxLines = if (compact) 2 else 4,
                overflow = TextOverflow.Ellipsis
            )
            if (compact) {
                Text(
                    text = quote.arabicSnippet,
                    fontSize = 11.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun MizanInfinityEmblemCanvas(
    progress: Float,
    strokeColor: Color,
    plusColor: Color,
    minusColor: Color,
    modifier: Modifier = Modifier
) {
    val partialPath = remember { Path() }
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val r = h * 0.34f
            val leftCenter = Offset(w * 0.27f, h * 0.5f)
            val rightCenter = Offset(w * 0.73f, h * 0.5f)
            val strokeWidth = (h * 0.11f).coerceIn(3.dp.toPx(), 7.dp.toPx())

            val fullPath = Path().apply {
                moveTo(leftCenter.x + r * 0.72f, leftCenter.y - r * 0.65f)
                cubicTo(
                    leftCenter.x - r * 0.1f, leftCenter.y - r * 1.45f,
                    leftCenter.x - r * 1.35f, leftCenter.y - r * 0.45f,
                    leftCenter.x - r * 0.95f, leftCenter.y + r * 0.55f
                )
                cubicTo(
                    leftCenter.x - r * 0.5f, leftCenter.y + r * 1.4f,
                    leftCenter.x + r * 0.65f, leftCenter.y + r * 0.95f,
                    w * 0.5f, h * 0.5f
                )
                cubicTo(
                    rightCenter.x - r * 0.65f, rightCenter.y - r * 0.95f,
                    rightCenter.x + r * 0.6f, rightCenter.y - r * 1.35f,
                    rightCenter.x + r * 1.0f, rightCenter.y - r * 0.4f
                )
                cubicTo(
                    rightCenter.x + r * 1.25f, rightCenter.y + r * 0.65f,
                    rightCenter.x + r * 0.15f, rightCenter.y + r * 1.35f,
                    rightCenter.x - r * 0.72f, rightCenter.y + r * 0.62f
                )
                lineTo(w * 0.5f, h * 0.5f)
            }
            val measure = PathMeasure().apply { setPath(fullPath, false) }
            val strokeStyle = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val arm = r * 0.44f
            val symbolStrokeW = strokeWidth * 0.8f

            onDrawBehind {
                val clamped = progress.coerceIn(0f, 1f)
                partialPath.reset()
                measure.getSegment(0f, measure.length * clamped, partialPath, true)
                drawPath(path = partialPath, color = strokeColor, style = strokeStyle)

                if (clamped > 0.35f) {
                    val symbolAlpha = ((clamped - 0.35f) / 0.65f).coerceIn(0f, 1f)
                    drawLine(
                        color = plusColor.copy(alpha = plusColor.alpha * symbolAlpha),
                        start = Offset(leftCenter.x - arm, leftCenter.y),
                        end = Offset(leftCenter.x + arm, leftCenter.y),
                        strokeWidth = symbolStrokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = plusColor.copy(alpha = plusColor.alpha * symbolAlpha),
                        start = Offset(leftCenter.x, leftCenter.y - arm),
                        end = Offset(leftCenter.x, leftCenter.y + arm),
                        strokeWidth = symbolStrokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = minusColor.copy(alpha = minusColor.alpha * symbolAlpha),
                        start = Offset(rightCenter.x - arm, rightCenter.y),
                        end = Offset(rightCenter.x + arm, rightCenter.y),
                        strokeWidth = symbolStrokeW,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    )
}

@Composable
private fun TacticalLabBackgroundCanvas(
    isLightLab: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    borderColor: Color,
    driftProgress: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .drawWithCache {
                val w = size.width
                val h = size.height
                val step = 48.dp.toPx()
                val lineAlpha = if (isLightLab) 0.055f else 0.07f
                val gridPath = Path().apply {
                    var x = step
                    while (x < w) {
                        moveTo(x, 0f)
                        lineTo(x, h)
                        x += step
                    }
                    var y = step
                    while (y < h) {
                        moveTo(0f, y)
                        lineTo(w, y)
                        y += step
                    }
                }

                // Batch honeycomb hexagons into 3 alpha-bucketed Paths instead of allocating 80+ Paths per frame
                val hexRadius = 15.dp.toPx()
                val center = Offset(w * 0.5f, h * 0.42f)
                val ringDistMin = minOf(w, h) * 0.34f
                val ringDistMax = maxOf(w, h) * 0.62f
                val cols = (w / (hexRadius * 1.75f)).toInt() + 2
                val rows = (h / (hexRadius * 1.55f)).toInt() + 2
                val hexBaseColor = if (isLightLab) secondaryColor else accentColor
                val maxHexAlpha = if (isLightLab) 0.11f else 0.09f

                val lowPath = Path()
                val midPath = Path()
                val highPath = Path()
                val hexStroke = Stroke(width = 1.dp.toPx())

                for (rIdx in 0..rows) {
                    for (cIdx in 0..cols) {
                        val cx = cIdx * hexRadius * 1.78f + (if (rIdx % 2 == 1) hexRadius * 0.89f else 0f)
                        val cy = rIdx * hexRadius * 1.55f
                        val dx = cx - center.x
                        val dy = cy - center.y
                        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                        if (dist in ringDistMin..ringDistMax) {
                            val norm = ((dist - ringDistMin) / (ringDistMax - ringDistMin)).coerceIn(0f, 1f)
                            val alpha = (1f - kotlin.math.abs(norm - 0.5f) * 2f) * maxHexAlpha
                            if (alpha > 0.01f) {
                                val targetPath = when {
                                    alpha < maxHexAlpha * 0.35f -> lowPath
                                    alpha < maxHexAlpha * 0.70f -> midPath
                                    else -> highPath
                                }
                                for (i in 0 until 6) {
                                    val angle = Math.toRadians((60 * i + 30).toDouble())
                                    val px = cx + (hexRadius * 0.88f) * cos(angle).toFloat()
                                    val py = cy + (hexRadius * 0.88f) * sin(angle).toFloat()
                                    if (i == 0) targetPath.moveTo(px, py) else targetPath.lineTo(px, py)
                                }
                                targetPath.close()
                            }
                        }
                    }
                }

                onDrawBehind {
                    drawPath(gridPath, color = borderColor.copy(alpha = lineAlpha), style = Stroke(width = 1f))
                    drawPath(lowPath, color = hexBaseColor.copy(alpha = maxHexAlpha * 0.28f), style = hexStroke)
                    drawPath(midPath, color = hexBaseColor.copy(alpha = maxHexAlpha * 0.56f), style = hexStroke)
                    drawPath(highPath, color = hexBaseColor.copy(alpha = maxHexAlpha * 0.90f), style = hexStroke)
                }
            }
            .drawBehind {
                val w = size.width
                val h = size.height
                val barW = 24.dp.toPx()
                val barH = 4.dp.toPx()
                val driftOffset = driftProgress * 8.dp.toPx()
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.22f),
                    topLeft = Offset(w - 46.dp.toPx() - driftOffset, h * 0.18f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                drawRoundRect(
                    color = secondaryColor.copy(alpha = 0.25f),
                    topLeft = Offset(w - 34.dp.toPx(), h * 0.18f + 10.dp.toPx()),
                    size = Size(barW * 0.65f, barH),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }
    )
}
