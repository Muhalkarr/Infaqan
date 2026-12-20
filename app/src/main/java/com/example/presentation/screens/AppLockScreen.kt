package com.example.presentation.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.compose.ui.platform.LocalContext
import com.example.core.security.BiometricAuthHelper
import com.example.core.state.AmanahLedgerViewModel
import com.example.presentation.components.TacticalBootContentProvider
import com.example.presentation.components.TacticalBootLockScreen
import com.example.presentation.components.TacticalBootPhase
import com.example.ui.theme.EmeraldDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun AppLockScreen(
    viewModel: AmanahLedgerViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val securityConfig = state.securityConfig
    val context = LocalContext.current

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by rememberSaveable { mutableStateOf(false) }
    var biometricSuccessAnimation by remember { mutableStateOf(false) }
    var verifiedMethodLabel by rememberSaveable { mutableStateOf("PIN-6 SHA-256") }
    var pendingPinToUnlock by remember { mutableStateOf<String?>(null) }
    var pendingBiometricUnlock by remember { mutableStateOf(false) }
    var hasAttemptedAutoBiometric by rememberSaveable { mutableStateOf(false) }

    val shouldPlayTacticalBoot = TacticalBootContentProvider.shouldPlayBootSequence(
        themeMode = state.themeMode,
        isPinEnabled = securityConfig.isPinEnabled,
        isBiometricEnabled = securityConfig.isBiometricEnabled
    )
    var bootPhase by rememberSaveable(shouldPlayTacticalBoot) {
        mutableStateOf(
            if (shouldPlayTacticalBoot) TacticalBootPhase.CONSOLE_LOG
            else TacticalBootPhase.CREDENTIAL_READY
        )
    }

    BackHandler(enabled = true) {
        (context as? Activity)?.moveTaskToBack(true)
    }

    // Function to trigger native biometric prompt with seamless PIN fallback on hardware unavailable/failure
    val triggerBiometricPrompt: () -> Unit = {
        val availability = BiometricAuthHelper.checkBiometricAvailability(context)
        if (availability != BiometricAuthHelper.BiometricAvailability.AVAILABLE) {
            errorMessage = BiometricAuthHelper.availabilityFallbackMessage(availability)
            if (bootPhase != TacticalBootPhase.CREDENTIAL_READY &&
                bootPhase != TacticalBootPhase.AUTHENTICATION_VERIFIED
            ) {
                bootPhase = TacticalBootPhase.CREDENTIAL_READY
            }
        } else {
            val activity = context as? FragmentActivity
            if (activity != null) {
                BiometricAuthHelper.promptBiometricUnlock(
                    activity = activity,
                    title = "Buka Amanah Ledger",
                    subtitle = "Verifikasi sidik jari untuk mengakses data keuangan syariah",
                    negativeButtonText = "Gunakan PIN",
                    onSuccess = {
                        biometricSuccessAnimation = true
                        if (shouldPlayTacticalBoot) {
                            verifiedMethodLabel = "BIOMETRIC CRYPTO"
                            pendingBiometricUnlock = true
                            errorMessage = null
                            bootPhase = TacticalBootPhase.AUTHENTICATION_VERIFIED
                        } else {
                            viewModel.unlockWithBiometric()
                        }
                    },
                    onError = { err ->
                        // Keep current CREDENTIAL_READY phase; prompt user for PIN without restarting boot animation
                        errorMessage = err
                    },
                    onCancel = {
                        // User canceled biometric prompt, stay on PIN screen cleanly
                        errorMessage = "Masukkan 6-digit PIN Anda."
                    }
                )
            } else {
                errorMessage = "Perangkat tidak mendukung dialog biometrik. Masukkan 6-digit PIN Anda."
            }
        }
    }

    val initialQuoteSeed = rememberSaveable(shouldPlayTacticalBoot) {
        Random.nextInt(TacticalBootContentProvider.curatedQuotes.size)
    }
    val isInBootAnimation = bootPhase == TacticalBootPhase.CONSOLE_LOG ||
        bootPhase == TacticalBootPhase.LAB_OS_LOADING

    // Play diagnostic System Integrity Check (~2.2s typing + hold) before 4-second Lab OS boot animation
    LaunchedEffect(shouldPlayTacticalBoot, isInBootAnimation) {
        if (shouldPlayTacticalBoot && isInBootAnimation) {
            if (bootPhase == TacticalBootPhase.CONSOLE_LOG) {
                delay(2200L)
            }
            if (bootPhase == TacticalBootPhase.CONSOLE_LOG) {
                bootPhase = TacticalBootPhase.LAB_OS_LOADING
            }
            if (bootPhase == TacticalBootPhase.LAB_OS_LOADING) {
                delay(4000L)
                if (bootPhase == TacticalBootPhase.LAB_OS_LOADING) {
                    bootPhase = TacticalBootPhase.CREDENTIAL_READY
                }
            }
        }
    }

    // Auto-prompt biometrics once per lock session when credentials stage becomes active
    LaunchedEffect(bootPhase) {
        if (bootPhase == TacticalBootPhase.CREDENTIAL_READY &&
            !hasAttemptedAutoBiometric &&
            securityConfig.isBiometricEnabled &&
            !securityConfig.isCurrentlyLockedOut() &&
            !showRecoveryDialog
        ) {
            hasAttemptedAutoBiometric = true
            delay(if (shouldPlayTacticalBoot) 200L else 300L)
            triggerBiometricPrompt()
        } else if (bootPhase == TacticalBootPhase.AUTHENTICATION_VERIFIED) {
            delay(850L)
            if (pendingBiometricUnlock) {
                pendingBiometricUnlock = false
                viewModel.unlockWithBiometric()
            } else {
                val pin = pendingPinToUnlock
                pendingPinToUnlock = null
                if (pin != null) {
                    viewModel.unlockWithPin(pin)
                }
            }
        }
    }

    // Lockout countdown timer
    var lockoutSeconds by remember { mutableIntStateOf(securityConfig.remainingLockoutSeconds()) }

    LaunchedEffect(securityConfig.lockoutUntilTimestamp) {
        while (securityConfig.isCurrentlyLockedOut()) {
            lockoutSeconds = securityConfig.remainingLockoutSeconds()
            delay(1000L)
        }
        lockoutSeconds = 0
    }

    // Auto-verify when 6 digits entered (or when length matches)
    LaunchedEffect(enteredPin) {
        if (enteredPin.length == 6 && bootPhase != TacticalBootPhase.AUTHENTICATION_VERIFIED) {
            if (shouldPlayTacticalBoot &&
                !securityConfig.isCurrentlyLockedOut() &&
                securityConfig.verifyPin(enteredPin)
            ) {
                verifiedMethodLabel = "PIN-6 SHA-256"
                pendingPinToUnlock = enteredPin
                errorMessage = null
                bootPhase = TacticalBootPhase.AUTHENTICATION_VERIFIED
            } else {
                val success = viewModel.unlockWithPin(enteredPin)
                if (!success) {
                    errorMessage = "PIN salah. Silakan coba lagi."
                    enteredPin = ""
                } else {
                    errorMessage = null
                }
            }
        }
    }

    if (shouldPlayTacticalBoot) {
        TacticalBootLockScreen(
            state = state,
            bootPhase = bootPhase,
            enteredPin = enteredPin,
            errorMessage = errorMessage,
            lockoutSeconds = lockoutSeconds,
            biometricSuccessAnimation = biometricSuccessAnimation,
            verifiedMethodLabel = verifiedMethodLabel,
            initialQuoteSeed = initialQuoteSeed,
            onSkipBoot = {
                bootPhase = TacticalBootPhase.CREDENTIAL_READY
            },
            onForgotPinFromBoot = {
                hasAttemptedAutoBiometric = true
                bootPhase = TacticalBootPhase.CREDENTIAL_READY
                showRecoveryDialog = true
            },
            onDigitClick = { digit ->
                if (enteredPin.length < 6 && bootPhase == TacticalBootPhase.CREDENTIAL_READY) {
                    enteredPin += digit
                    errorMessage = null
                }
            },
            onBackspaceClick = {
                if (enteredPin.isNotEmpty() && bootPhase == TacticalBootPhase.CREDENTIAL_READY) {
                    enteredPin = enteredPin.dropLast(1)
                    errorMessage = null
                }
            },
            onBiometricClick = {
                if (bootPhase == TacticalBootPhase.CREDENTIAL_READY) {
                    triggerBiometricPrompt()
                }
            },
            onForgotPinClick = { showRecoveryDialog = true }
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header: Islamic Shield Icon & Title
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                            )
                        )
                        .border(2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (biometricSuccessAnimation) Icons.Default.CheckCircle else Icons.Default.Shield,
                        contentDescription = "Amanah Security Shield",
                        tint = if (biometricSuccessAnimation) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Amanah Ledger Guard",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = 0.5.sp
                )

                Text(
                    text = "Buku Besar Keuangan Syariah Terproteksi",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )

                if (lockoutSeconds > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Terlalu banyak percobaan. Tunggu $lockoutSeconds detik.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                } else {
                    Text(
                        text = "Masukkan 6-Digit PIN Anda",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // PIN Indicator Dots (6 Dots)
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(6) { index ->
                    val isFilled = index < enteredPin.length
                    val scale by animateFloatAsState(
                        targetValue = if (isFilled) 1.2f else 1.0f,
                        animationSpec = tween(150),
                        label = "dot_scale"
                    )

                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .scale(scale)
                            .clip(CircleShape)
                            .background(
                                if (isFilled) MaterialTheme.colorScheme.secondary else Color.Transparent
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isFilled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Numeric Keypad
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                val isLockedOut = lockoutSeconds > 0

                val keypadRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("BIOMETRIC", "0", "BACKSPACE")
                )

                for (row in keypadRows) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (key in row) {
                            when (key) {
                                "BIOMETRIC" -> {
                                    if (securityConfig.isBiometricEnabled) {
                                        Box(
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(CircleShape)
                                                .background(EmeraldDark.copy(alpha = 0.5f))
                                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), CircleShape)
                                                .clickable(enabled = !isLockedOut) {
                                                    triggerBiometricPrompt()
                                                }
                                                .testTag("biometric_unlock_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Fingerprint,
                                                contentDescription = "Buka dengan Sidik Jari",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    } else {
                                        Box(modifier = Modifier.size(68.dp))
                                    }
                                }
                                "BACKSPACE" -> {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = !isLockedOut && enteredPin.isNotEmpty()) {
                                                if (enteredPin.isNotEmpty()) {
                                                    enteredPin = enteredPin.dropLast(1)
                                                    errorMessage = null
                                                }
                                            }
                                            .testTag("pin_backspace_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Hapus Angka",
                                            tint = if (enteredPin.isNotEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f).copy(alpha = 0.3f),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            .clickable(enabled = !isLockedOut && enteredPin.length < 6) {
                                                if (enteredPin.length < 6) {
                                                    enteredPin += key
                                                    errorMessage = null
                                                }
                                            }
                                            .testTag("pin_key_$key"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = key,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Forgot PIN / Recovery Option
            TextButton(
                onClick = { showRecoveryDialog = true },
                modifier = Modifier.testTag("forgot_pin_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Lupa PIN? Pulihkan dengan Jawaban Keamanan",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
    }

    // Emergency Recovery Dialog (Firebase Email Verification + Security Question Fallback)
    if (showRecoveryDialog) {
        RecoveryPinDialog(
            viewModel = viewModel,
            question = securityConfig.securityQuestion,
            onDismiss = { showRecoveryDialog = false },
            onResetWithQuestion = { answer, newPin ->
                val resetOk = viewModel.resetPinWithRecovery(answer, newPin)
                if (resetOk) {
                    showRecoveryDialog = false
                    enteredPin = ""
                    errorMessage = null
                }
                resetOk
            },
            onResetWithFirebaseEmail = { verifiedEmail, newPin ->
                val resetOk = viewModel.resetPinWithFirebaseEmail(verifiedEmail, newPin)
                if (resetOk) {
                    showRecoveryDialog = false
                    enteredPin = ""
                    errorMessage = null
                }
                resetOk
            }
        )
    }
}

private enum class RecoveryMethodTab {
    FIREBASE_EMAIL,
    SECURITY_QUESTION
}

@Composable
fun RecoveryPinDialog(
    viewModel: AmanahLedgerViewModel,
    question: String,
    onDismiss: () -> Unit,
    onResetWithQuestion: (String, String) -> Boolean,
    onResetWithFirebaseEmail: (String, String) -> Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val linkedEmail = remember { viewModel.getLinkedFirebaseEmail() ?: "" }

    var selectedTab by remember { mutableStateOf(RecoveryMethodTab.FIREBASE_EMAIL) }

    // Firebase email verification states
    var emailInput by remember { mutableStateOf(linkedEmail) }
    var passwordInput by remember { mutableStateOf("") }
    var verifiedEmail by remember { mutableStateOf<String?>(null) }
    var needsLinkVerification by remember { mutableStateOf(false) }
    var isFirebaseBusy by remember { mutableStateOf(false) }
    var firebaseStatusInfo by remember { mutableStateOf<String?>(null) }

    // Security question states
    var answerInput by remember { mutableStateOf("") }

    // New PIN fields
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var recoveryError by remember { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Pemulihan PIN Keamanan",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == RecoveryMethodTab.FIREBASE_EMAIL,
                        onClick = {
                            selectedTab = RecoveryMethodTab.FIREBASE_EMAIL
                            recoveryError = null
                        },
                        label = { Text("Email Firebase", fontSize = 11.sp) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Email,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recovery_tab_firebase_email")
                    )
                    FilterChip(
                        selected = selectedTab == RecoveryMethodTab.SECURITY_QUESTION,
                        onClick = {
                            selectedTab = RecoveryMethodTab.SECURITY_QUESTION
                            recoveryError = null
                        },
                        label = { Text("Pertanyaan", fontSize = 11.sp) },
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recovery_tab_security_question")
                    )
                }

                if (selectedTab == RecoveryMethodTab.FIREBASE_EMAIL) {
                    Text(
                        text = if (linkedEmail.isNotBlank()) {
                            "Verifikasi kepemilikan email terdaftar ($linkedEmail) melalui Firebase Authentication untuk mereset PIN."
                        } else {
                            "Masuk dan verifikasi email akun Firebase Anda untuk mengatur ulang PIN dengan aman."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (verifiedEmail != null) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.VerifiedUser,
                                    contentDescription = "Email Terverifikasi",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "Email Firebase Terverifikasi",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        verifiedEmail ?: "",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = {
                                emailInput = it
                                recoveryError = null
                                firebaseStatusInfo = null
                            },
                            label = { Text("Email Akun Firebase") },
                            enabled = linkedEmail.isBlank() && !isFirebaseBusy,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recovery_email_field")
                        )

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                passwordInput = it
                                recoveryError = null
                            },
                            label = { Text("Kata Sandi Akun Email") },
                            enabled = !isFirebaseBusy,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recovery_email_password_field")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    isFirebaseBusy = true
                                    recoveryError = null
                                    firebaseStatusInfo = null
                                    scope.launch {
                                        val res = viewModel.verifyEmailPasswordForRecovery(emailInput, passwordInput)
                                        isFirebaseBusy = false
                                        res.fold(
                                            onSuccess = { status ->
                                                if (status.isFreshlyVerifiedInSession) {
                                                    verifiedEmail = status.email
                                                    needsLinkVerification = false
                                                    firebaseStatusInfo = "Email ${status.email} terverifikasi. Silakan buat PIN baru."
                                                } else {
                                                    needsLinkVerification = true
                                                    firebaseStatusInfo = "Email belum terverifikasi. Kirim link verifikasi ke ${status.email}."
                                                }
                                            },
                                            onFailure = { err ->
                                                recoveryError = err.message ?: "Verifikasi Firebase gagal."
                                            }
                                        )
                                    }
                                },
                                enabled = !isFirebaseBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("verify_firebase_email_button")
                            ) {
                                if (isFirebaseBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text("Verifikasi Email", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    isFirebaseBusy = true
                                    recoveryError = null
                                    firebaseStatusInfo = null
                                    scope.launch {
                                        val res = viewModel.sendFirebasePasswordResetEmail(emailInput)
                                        isFirebaseBusy = false
                                        res.fold(
                                            onSuccess = { target ->
                                                firebaseStatusInfo = "Link reset kata sandi telah dikirim ke $target."
                                            },
                                            onFailure = { err ->
                                                recoveryError = err.message ?: "Gagal mengirim reset sandi."
                                            }
                                        )
                                    }
                                },
                                enabled = !isFirebaseBusy && emailInput.isNotBlank(),
                                modifier = Modifier.testTag("send_password_reset_button")
                            ) {
                                Text("Lupa Sandi", fontSize = 11.sp)
                            }
                        }

                        if (needsLinkVerification) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Email akun Anda belum terverifikasi di server Firebase. Kirim link verifikasi lalu klik cek status.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                isFirebaseBusy = true
                                                recoveryError = null
                                                scope.launch {
                                                    val res = viewModel.sendRecoveryVerificationEmail()
                                                    isFirebaseBusy = false
                                                    res.fold(
                                                        onSuccess = { sentTo ->
                                                            firebaseStatusInfo = "Link verifikasi email dikirim ke $sentTo."
                                                        },
                                                        onFailure = { err ->
                                                            recoveryError = err.message
                                                        }
                                                    )
                                                }
                                            },
                                            enabled = !isFirebaseBusy,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.MarkEmailRead, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Kirim Link", fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = {
                                                isFirebaseBusy = true
                                                recoveryError = null
                                                scope.launch {
                                                    val res = viewModel.reloadRecoveryVerificationStatus()
                                                    isFirebaseBusy = false
                                                    res.fold(
                                                        onSuccess = { status ->
                                                            if (status.isFreshlyVerifiedInSession) {
                                                                verifiedEmail = status.email
                                                                needsLinkVerification = false
                                                                firebaseStatusInfo = "Email ${status.email} terverifikasi."
                                                            } else {
                                                                recoveryError = "Email masih belum terverifikasi. Silakan cek kotak masuk Anda."
                                                            }
                                                        },
                                                        onFailure = { err ->
                                                            recoveryError = err.message
                                                        }
                                                    )
                                                }
                                            },
                                            enabled = !isFirebaseBusy,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Cek Status", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val activity = context as? FragmentActivity
                                if (activity == null) {
                                    recoveryError = "Aktivitas tidak mendukung dialog akun Google."
                                    return@OutlinedButton
                                }
                                isFirebaseBusy = true
                                recoveryError = null
                                firebaseStatusInfo = null
                                scope.launch {
                                    val res = viewModel.verifyGoogleAccountForRecovery(activity)
                                    isFirebaseBusy = false
                                    res.fold(
                                        onSuccess = { status ->
                                            if (status.isFreshlyVerifiedInSession) {
                                                verifiedEmail = status.email
                                                needsLinkVerification = false
                                                firebaseStatusInfo = "Akun Google (${status.email}) terverifikasi via Firebase."
                                            } else {
                                                needsLinkVerification = true
                                                firebaseStatusInfo = "Silakan selesaikan verifikasi email untuk ${status.email}."
                                            }
                                        },
                                        onFailure = { err ->
                                            recoveryError = err.message ?: "Verifikasi Google Firebase dibatalkan atau gagal."
                                        }
                                    )
                                }
                            },
                            enabled = !isFirebaseBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verify_google_firebase_button")
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verifikasi via Akun Google (Firebase)", fontSize = 11.sp)
                        }
                    }

                    if (firebaseStatusInfo != null) {
                        Text(
                            text = firebaseStatusInfo ?: "",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Text(
                        text = "Jawab pertanyaan verifikasi keamanan di bawah ini untuk mengatur ulang PIN Anda.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Pertanyaan Keamanan:", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                            Text(question, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = {
                            answerInput = it
                            recoveryError = null
                        },
                        label = { Text("Jawaban Keamanan", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        colors = textFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("recovery_answer_field")
                    )
                }

                // Show new PIN fields once Firebase email is verified OR when using Security Question tab
                if (selectedTab == RecoveryMethodTab.SECURITY_QUESTION || verifiedEmail != null) {
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = {
                            if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                                newPinInput = it
                                recoveryError = null
                            }
                        },
                        label = { Text("PIN Baru (6 Digit Angka)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("recovery_new_pin_field")
                    )

                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = {
                            if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                                confirmPinInput = it
                                recoveryError = null
                            }
                        },
                        label = { Text("Konfirmasi PIN Baru", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("recovery_confirm_pin_field")
                    )
                }

                if (recoveryError != null) {
                    Text(
                        text = recoveryError ?: "",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedTab == RecoveryMethodTab.FIREBASE_EMAIL) {
                        val activeVerified = verifiedEmail
                        if (activeVerified == null) {
                            recoveryError = "Selesaikan verifikasi email Firebase terlebih dahulu."
                            return@Button
                        }
                        if (newPinInput.length != 6) {
                            recoveryError = "PIN baru harus 6 digit angka"
                            return@Button
                        }
                        if (newPinInput != confirmPinInput) {
                            recoveryError = "Konfirmasi PIN tidak cocok"
                            return@Button
                        }
                        val ok = onResetWithFirebaseEmail(activeVerified, newPinInput)
                        if (!ok) {
                            recoveryError = "Verifikasi Firebase kedaluwarsa atau gagal mereset PIN."
                        }
                    } else {
                        if (answerInput.trim().isEmpty()) {
                            recoveryError = "Jawaban keamanan wajib diisi"
                            return@Button
                        }
                        if (newPinInput.length != 6) {
                            recoveryError = "PIN baru harus 6 digit angka"
                            return@Button
                        }
                        if (newPinInput != confirmPinInput) {
                            recoveryError = "Konfirmasi PIN tidak cocok"
                            return@Button
                        }
                        val ok = onResetWithQuestion(answerInput, newPinInput)
                        if (!ok) {
                            recoveryError = "Jawaban keamanan salah. Gagal mereset PIN."
                        }
                    }
                },
                enabled = selectedTab == RecoveryMethodTab.SECURITY_QUESTION || verifiedEmail != null,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("submit_recovery_button")
            ) {
                Text("Simpan PIN Baru", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_recovery_button")
            ) {
                Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        modifier = Modifier.testTag("recovery_pin_dialog")
    )
}
