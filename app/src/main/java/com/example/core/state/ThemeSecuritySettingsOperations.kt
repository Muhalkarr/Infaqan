package com.example.core.state

import androidx.lifecycle.viewModelScope
import com.example.core.accounting.CurrencyPrecisionUtils
import com.example.core.accounting.FiscalCycleType
import com.example.core.accounting.JournalEntry
import com.example.core.accounting.JournalLine
import com.example.core.budget.FinancialGoalMode
import com.example.core.calendar.HijriCalendarEngine
import com.example.core.datastore.AppDisplayMode
import com.example.core.debug.AppDebugLogger
import com.example.core.feature.AppFeatureVisibilityConfig
import com.example.core.feature.FeaturePresetMode
import com.example.core.notification.AmanahNotificationConfig
import com.example.core.report.PdfEditorialConfig
import com.example.core.report.PdfEditorialStyle
import com.example.core.security.AutoLockInterval
import com.example.core.security.SecurityConfig
import com.example.core.security.SecurityEventType
import com.example.core.security.SecurityLogEntry
import com.example.core.util.AmanahFormatters
import com.example.core.worker.AmanahReminderWorker
import com.example.core.worker.InfaqVaultReminderWorker
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.UiScaleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Locale

/**
 * Operasi Tema & Skala UI, Keamanan/PIN/Biometrik, dan Pengaturan Terpusat.
 */

internal fun AmanahLedgerViewModel.toggleDarkModeImpl() {
    val newMode = !_uiState.value.isDarkMode
    val newThemeMode = if (newMode) AppThemeMode.ELEGANT_DARK else AppThemeMode.LIGHT_MODE
    preHighContrastThemeMode = newThemeMode
    _uiState.update { state ->
        state.copy(isDarkMode = newMode, themeMode = newThemeMode)
    }
    viewModelScope.launch {
        repository?.saveThemeMode(newThemeMode)
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
}

internal fun AmanahLedgerViewModel.setDarkModeImpl(isDark: Boolean) {
    val newThemeMode = if (isDark) AppThemeMode.ELEGANT_DARK else AppThemeMode.LIGHT_MODE
    preHighContrastThemeMode = newThemeMode
    _uiState.update { state ->
        state.copy(isDarkMode = isDark, themeMode = newThemeMode)
    }
    viewModelScope.launch {
        repository?.saveThemeMode(newThemeMode)
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
}

internal fun AmanahLedgerViewModel.toggleHighContrastImpl() {
    val newContrast = !_uiState.value.isHighContrast
    val currentMode = _uiState.value.themeMode
    if (newContrast && currentMode != AppThemeMode.HIGH_CONTRAST_DARK && currentMode != AppThemeMode.HIGH_CONTRAST_LIGHT) {
        preHighContrastThemeMode = currentMode
    }
    val newThemeMode = when {
        newContrast && _uiState.value.isDarkMode -> AppThemeMode.HIGH_CONTRAST_DARK
        newContrast && !_uiState.value.isDarkMode -> AppThemeMode.HIGH_CONTRAST_LIGHT
        !newContrast && preHighContrastThemeMode != null -> preHighContrastThemeMode!!
        !newContrast && _uiState.value.isDarkMode -> AppThemeMode.ELEGANT_DARK
        else -> AppThemeMode.LIGHT_MODE
    }
    val effectiveDark = when (newThemeMode) {
        AppThemeMode.TACTICAL_CYBER,
        AppThemeMode.ELEGANT_DARK,
        AppThemeMode.HIGH_CONTRAST_DARK -> true
        AppThemeMode.TACTICAL_LIGHT,
        AppThemeMode.LIGHT_MODE,
        AppThemeMode.HIGH_CONTRAST_LIGHT -> false
        AppThemeMode.FOLLOW_SYSTEM -> _uiState.value.isDarkMode
    }
    _uiState.update { state ->
        state.copy(isHighContrast = newContrast, isDarkMode = effectiveDark, themeMode = newThemeMode)
    }
    viewModelScope.launch {
        repository?.saveThemeMode(newThemeMode)
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
}

internal fun AmanahLedgerViewModel.setHighContrastImpl(isHigh: Boolean) {
    val currentMode = _uiState.value.themeMode
    if (isHigh && currentMode != AppThemeMode.HIGH_CONTRAST_DARK && currentMode != AppThemeMode.HIGH_CONTRAST_LIGHT) {
        preHighContrastThemeMode = currentMode
    }
    val newThemeMode = when {
        isHigh && _uiState.value.isDarkMode -> AppThemeMode.HIGH_CONTRAST_DARK
        isHigh && !_uiState.value.isDarkMode -> AppThemeMode.HIGH_CONTRAST_LIGHT
        !isHigh && preHighContrastThemeMode != null -> preHighContrastThemeMode!!
        !isHigh && _uiState.value.isDarkMode -> AppThemeMode.ELEGANT_DARK
        else -> AppThemeMode.LIGHT_MODE
    }
    _uiState.update { state ->
        state.copy(isHighContrast = isHigh, themeMode = newThemeMode)
    }
    viewModelScope.launch {
        repository?.saveThemeMode(newThemeMode)
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
}

internal fun AmanahLedgerViewModel.setThemeModeImpl(mode: AppThemeMode) {
    if (mode != AppThemeMode.HIGH_CONTRAST_LIGHT && mode != AppThemeMode.HIGH_CONTRAST_DARK) {
        preHighContrastThemeMode = mode
    }
    val (isDark, isHigh) = when (mode) {
        AppThemeMode.FOLLOW_SYSTEM -> _uiState.value.isDarkMode to false
        AppThemeMode.TACTICAL_CYBER -> true to false
        AppThemeMode.TACTICAL_LIGHT -> false to false
        AppThemeMode.ELEGANT_DARK -> true to false
        AppThemeMode.LIGHT_MODE -> false to false
        AppThemeMode.HIGH_CONTRAST_LIGHT -> false to true
        AppThemeMode.HIGH_CONTRAST_DARK -> true to true
    }
    _uiState.update { state ->
        state.copy(themeMode = mode, isDarkMode = isDark, isHighContrast = isHigh)
    }
    viewModelScope.launch {
        repository?.saveThemeMode(mode)
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
}

internal fun AmanahLedgerViewModel.setFollowSystemThemeImpl(enabled: Boolean) {
    if (enabled) {
        setThemeMode(AppThemeMode.FOLLOW_SYSTEM)
    } else {
        setThemeMode(if (_uiState.value.isDarkMode) AppThemeMode.ELEGANT_DARK else AppThemeMode.LIGHT_MODE)
    }
}

internal fun AmanahLedgerViewModel.setUiScaleModeImpl(mode: UiScaleMode) {
    _uiState.update { state ->
        state.copy(
            uiScaleMode = mode,
            uiScaleFactor = mode.scaleFactor
        )
    }
    viewModelScope.launch { repository?.saveUiScale(mode, mode.scaleFactor) }
    appStateNotifier.notify(
        title = "Skala Tampilan Diubah",
        message = "Ukuran antarmuka disesuaikan menjadi ${mode.displayName}.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.setUiScaleFactorImpl(factor: Float) {
    val clamped = factor.coerceIn(0.75f, 1.50f)
    val matchingMode = UiScaleMode.values().minByOrNull { kotlin.math.abs(it.scaleFactor - clamped) }
        ?: UiScaleMode.DEFAULT
    _uiState.update { state ->
        state.copy(
            uiScaleFactor = clamped,
            uiScaleMode = matchingMode
        )
    }
    viewModelScope.launch { repository?.saveUiScale(matchingMode, clamped) }
}

internal fun AmanahLedgerViewModel.setAppDisplayModeImpl(mode: AppDisplayMode) {
    _uiState.update { it.copy(appDisplayMode = mode) }
    viewModelScope.launch {
        repository?.saveAppDisplayMode(mode)
    }
    val modeLabel = if (mode == AppDisplayMode.SIMPLE) "Mode Sederhana (Ramah Pemula)" else "Mode Lengkap Syariah"
    appStateNotifier.notify(
        title = "Mode Tampilan Diperbarui",
        message = "Beralih ke $modeLabel",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.toggleAppDisplayModeImpl() {
    val current = _uiState.value.appDisplayMode
    val nextMode = if (current == AppDisplayMode.SIMPLE) {
        AppDisplayMode.COMPREHENSIVE
    } else {
        AppDisplayMode.SIMPLE
    }
    setAppDisplayMode(nextMode)
}

internal fun AmanahLedgerViewModel.updateFeatureVisibilityConfigImpl(config: AppFeatureVisibilityConfig) {
    _uiState.update { it.copy(featureVisibilityConfig = config) }
    viewModelScope.launch {
        repository?.saveFeatureVisibilityConfig(config)
    }
}

internal fun AmanahLedgerViewModel.applyFeaturePresetImpl(preset: FeaturePresetMode) {
    val config = AppFeatureVisibilityConfig.createPreset(preset)
    val targetDisplayMode = when (preset) {
        FeaturePresetMode.RINGKAS -> AppDisplayMode.SIMPLE
        FeaturePresetMode.BISNIS,
        FeaturePresetMode.LENGKAP -> AppDisplayMode.COMPREHENSIVE
    }
    _uiState.update {
        it.copy(
            featureVisibilityConfig = config,
            appDisplayMode = targetDisplayMode
        )
    }
    viewModelScope.launch {
        repository?.saveFeatureVisibilityConfig(config)
        repository?.saveAppDisplayMode(targetDisplayMode)
    }
    val modeLabel = if (targetDisplayMode == AppDisplayMode.SIMPLE) "Mode Ringkas" else "Mode Lengkap Syariah"
    appStateNotifier.notify(
        title = "Preset Fitur Diterapkan",
        message = "Profil ${preset.title} ($modeLabel, ${config.totalActiveFeatures} fitur aktif)",
        severity = NotificationSeverity.SUCCESS
    )
}

internal fun AmanahLedgerViewModel.updatePdfEditorialConfigImpl(config: PdfEditorialConfig, showNotification: Boolean = true) {
    _uiState.update { it.copy(pdfEditorialConfig = config) }
    viewModelScope.launch {
        repository?.savePdfEditorialConfig(config)
    }
    if (showNotification) {
        appStateNotifier.notify(
            title = "Default PDF Disimpan",
            message = "${config.stylePreset.badge}: ${config.buildDefaultSummaryText()}",
            severity = NotificationSeverity.SUCCESS
        )
    }
}

internal fun AmanahLedgerViewModel.applyPdfEditorialPresetImpl(style: PdfEditorialStyle) {
    val current = _uiState.value.pdfEditorialConfig
    val next = PdfEditorialConfig.forPreset(style, keepOwnerAndClosingNoteFrom = current)
    updatePdfEditorialConfig(next)
}

internal fun AmanahLedgerViewModel.onAppBackgroundedImpl() {
    val current = _uiState.value.securityConfig
    if (!current.isPinEnabled) return
    lastBackgroundTimestamp = System.currentTimeMillis()
    if (current.autoLockInterval == AutoLockInterval.IMMEDIATE) {
        isSessionAuthenticated = false
        lockApp()
    }
    AppDebugLogger.i("AmanahSecurity", "Aplikasi beralih ke latar belakang pada $lastBackgroundTimestamp.")
}

internal fun AmanahLedgerViewModel.onAppForegroundedImpl() {
    val current = _uiState.value.securityConfig
    if (!current.isPinEnabled) return
    if (current.isAppLocked) return

    if (lastBackgroundTimestamp > 0L) {
        val elapsedMillis = System.currentTimeMillis() - lastBackgroundTimestamp
        val elapsedSeconds = elapsedMillis / 1000
        AppDebugLogger.i("AmanahSecurity", "Aplikasi kembali ke latar depan. Durasi di latar belakang: ${elapsedMillis}ms.")

        if (current.autoLockInterval == AutoLockInterval.IMMEDIATE) {
            if (elapsedMillis >= APP_LOCK_GRACE_PERIOD_MILLIS) {
                isSessionAuthenticated = false
                lockApp()
                AppDebugLogger.w("AmanahSecurity", "Kunci aplikasi aktif setelah grace period terlampaui.")
            } else {
                AppDebugLogger.i("AmanahSecurity", "Aplikasi dibuka kembali dalam grace period (${elapsedMillis}ms). Form transaksi tetap aman.")
            }
        } else if (current.autoLockInterval != AutoLockInterval.NEVER && elapsedSeconds >= current.autoLockInterval.seconds) {
            isSessionAuthenticated = false
            lockApp()
            AppDebugLogger.w("AmanahSecurity", "Kunci aplikasi aktif sesuai interval ${current.autoLockInterval.label}.")
        }
    }
}

internal fun AmanahLedgerViewModel.enablePinImpl(pin: String, question: String, answer: String): Boolean {
    if (pin.length < 4) return false
    val hashedPin = SecurityConfig.hashString(pin)
    val hashedAnswer = SecurityConfig.hashString(answer.trim().lowercase(Locale.ROOT))
    val newConfig = _uiState.value.securityConfig.copy(
        isPinEnabled = true,
        pinHash = hashedPin,
        securityQuestion = question,
        securityAnswerHash = hashedAnswer,
        failedAttempts = 0,
        lockoutUntilTimestamp = 0L,
        autoLockInterval = AutoLockInterval.IMMEDIATE,
        isAppLocked = false
    )
    isSessionAuthenticated = true
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.PIN_ENABLED,
            description = "Kunci Keamanan PIN berhasil diaktifkan"
        )
        state.copy(
            securityConfig = newConfig.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch { repository?.saveSecurityConfig(newConfig) }
    appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.syncLockStateAndRefresh(it, isPinEnabled = true, isAppLocked = false) }
    return true
}

internal fun AmanahLedgerViewModel.disablePinImpl(enteredPin: String): Boolean {
    val current = _uiState.value.securityConfig
    if (current.isPinEnabled && !current.verifyPin(enteredPin)) {
        recordSecurityEvent(
            SecurityEventType.PIN_FAILED,
            "Gagal menonaktifkan PIN: PIN otentikasi salah",
            isWarning = true
        )
        return false
    }

    val newConfig = _uiState.value.securityConfig.copy(
        isPinEnabled = false,
        pinHash = "",
        failedAttempts = 0,
        lockoutUntilTimestamp = 0L,
        isAppLocked = false
    )
    isSessionAuthenticated = false
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.PIN_DISABLED,
            description = "Kunci Keamanan PIN dinonaktifkan oleh pengguna"
        )
        state.copy(
            securityConfig = newConfig.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch { repository?.saveSecurityConfig(newConfig) }
    appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.syncLockStateAndRefresh(it, isPinEnabled = false, isAppLocked = false) }
    return true
}

internal fun AmanahLedgerViewModel.changePinImpl(oldPin: String, newPin: String): Boolean {
    val current = _uiState.value.securityConfig
    if (current.isPinEnabled && !current.verifyPin(oldPin)) {
        recordSecurityEvent(
            SecurityEventType.PIN_FAILED,
            "Gagal mengganti PIN: PIN lama tidak sesuai",
            isWarning = true
        )
        return false
    }
    if (newPin.length < 4) return false

    val hashedNewPin = SecurityConfig.hashString(newPin)
    val newConfig = _uiState.value.securityConfig.copy(
        pinHash = hashedNewPin,
        failedAttempts = 0,
        lockoutUntilTimestamp = 0L
    )
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.PIN_CHANGED,
            description = "PIN Kunci Aplikasi berhasil diperbarui"
        )
        state.copy(
            securityConfig = newConfig.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch { repository?.saveSecurityConfig(newConfig) }
    return true
}

internal fun AmanahLedgerViewModel.unlockWithPinImpl(enteredPin: String): Boolean {
    val current = _uiState.value.securityConfig
    if (current.isCurrentlyLockedOut()) {
        return false
    }

    val isValid = current.verifyPin(enteredPin)
    if (isValid) {
        isSessionAuthenticated = true
        _uiState.update { state ->
            val newLog = SecurityLogEntry(
                eventType = SecurityEventType.PIN_SUCCESS,
                description = "Otentikasi PIN berhasil"
            )
            state.copy(
                securityConfig = state.securityConfig.copy(
                    isAppLocked = false,
                    failedAttempts = 0,
                    lockoutUntilTimestamp = 0L,
                    logs = listOf(newLog) + state.securityConfig.logs
                )
            )
        }
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.syncLockStateAndRefresh(it, isPinEnabled = true, isAppLocked = false) }
        return true
    } else {
        val newFailCount = current.failedAttempts + 1
        val lockout = if (newFailCount >= 5) {
            System.currentTimeMillis() + 30_000
        } else 0L

        _uiState.update { state ->
            val newLog = SecurityLogEntry(
                eventType = SecurityEventType.PIN_FAILED,
                description = "Percobaan PIN gagal ($newFailCount kali berturut-turut)",
                isWarning = true
            )
            state.copy(
                securityConfig = state.securityConfig.copy(
                    failedAttempts = newFailCount,
                    lockoutUntilTimestamp = lockout,
                    logs = listOf(newLog) + state.securityConfig.logs
                )
            )
        }
        return false
    }
}

internal fun AmanahLedgerViewModel.unlockWithBiometricImpl(): Boolean {
    val current = _uiState.value.securityConfig
    if (!current.isBiometricEnabled || current.isCurrentlyLockedOut()) return false

    isSessionAuthenticated = true
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.BIOMETRIC_SUCCESS,
            description = "Otentikasi Sidik Jari / Biometrik berhasil"
        )
        state.copy(
            securityConfig = state.securityConfig.copy(
                isAppLocked = false,
                failedAttempts = 0,
                lockoutUntilTimestamp = 0L,
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.syncLockStateAndRefresh(it, isPinEnabled = true, isAppLocked = false) }
    return true
}

internal fun AmanahLedgerViewModel.lockAppImpl() {
    val current = _uiState.value.securityConfig
    if (!current.isPinEnabled) return
    isSessionAuthenticated = false
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.APP_LOCKED,
            description = "Aplikasi terkunci (Kunci Layar Aktif)"
        )
        state.copy(
            securityConfig = state.securityConfig.copy(
                isAppLocked = true,
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.syncLockStateAndRefresh(it, isPinEnabled = true, isAppLocked = true) }
}

internal fun AmanahLedgerViewModel.resetPinWithRecoveryImpl(answer: String, newPin: String): Boolean {
    val current = _uiState.value.securityConfig
    if (!current.verifyRecoveryAnswer(answer)) {
        recordSecurityEvent(
            SecurityEventType.PIN_FAILED,
            "Gagal pemulihan PIN: Jawaban keamanan salah",
            isWarning = true
        )
        return false
    }
    if (newPin.length < 4) return false

    val hashedNewPin = SecurityConfig.hashString(newPin)
    val newCfg = current.copy(
        pinHash = hashedNewPin,
        failedAttempts = 0,
        lockoutUntilTimestamp = 0L,
        isAppLocked = false
    )
    isSessionAuthenticated = true
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.SECURITY_QUESTION_RESET,
            description = "PIN diatur ulang menggunakan Verifikasi Pertanyaan Pemulihan"
        )
        state.copy(
            securityConfig = newCfg.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch { repository?.saveSecurityConfig(newCfg) }
    appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.syncLockStateAndRefresh(it, isPinEnabled = newCfg.isPinEnabled, isAppLocked = false) }
    return true
}

internal fun AmanahLedgerViewModel.resetPinWithFirebaseEmailImpl(
    verifiedEmail: String,
    newPin: String
): Boolean {
    val auth = authManager
    if (auth == null || !auth.isEmailFreshlyVerifiedForRecovery(verifiedEmail)) {
        recordSecurityEvent(
            SecurityEventType.PIN_FAILED,
            "Gagal reset PIN via Firebase Auth: Email belum terverifikasi secara aktif",
            isWarning = true
        )
        return false
    }
    if (newPin.length != 6 || !newPin.all { it.isDigit() }) return false

    val current = _uiState.value.securityConfig
    val hashedNewPin = SecurityConfig.hashString(newPin)
    val newCfg = current.copy(
        pinHash = hashedNewPin,
        failedAttempts = 0,
        lockoutUntilTimestamp = 0L,
        isAppLocked = false
    )
    auth.clearRecoveryVerification()
    isSessionAuthenticated = true
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.SECURITY_QUESTION_RESET,
            description = "PIN diatur ulang melalui Verifikasi Email Firebase Auth ($verifiedEmail)"
        )
        state.copy(
            securityConfig = newCfg.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch { repository?.saveSecurityConfig(newCfg) }
    appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.syncLockStateAndRefresh(it, isPinEnabled = newCfg.isPinEnabled, isAppLocked = false) }
    return true
}

internal fun AmanahLedgerViewModel.updateSecurityRecoveryImpl(currentPin: String, newQuestion: String, newAnswer: String): Boolean {
    val current = _uiState.value.securityConfig
    if (current.isPinEnabled && !current.verifyPin(currentPin)) {
        recordSecurityEvent(
            SecurityEventType.PIN_FAILED,
            "Gagal mengubah pertanyaan pemulihan: PIN salah",
            isWarning = true
        )
        return false
    }
    if (newQuestion.isBlank() || newAnswer.isBlank()) return false

    val hashedAnswer = SecurityConfig.hashString(newAnswer.trim().lowercase(Locale.ROOT))
    val newCfg = current.copy(
        securityQuestion = newQuestion.trim(),
        securityAnswerHash = hashedAnswer
    )
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.SECURITY_QUESTION_RESET,
            description = "Pertanyaan dan jawaban pemulihan PIN berhasil diperbarui"
        )
        state.copy(
            securityConfig = newCfg.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch { repository?.saveSecurityConfig(newCfg) }
    appStateNotifier.notify(
        title = "Pemulihan PIN Diperbarui",
        message = "Pertanyaan dan kunci jawaban pemulihan darurat berhasil disimpan.",
        severity = NotificationSeverity.SUCCESS
    )
    return true
}

internal fun AmanahLedgerViewModel.setAutoLockIntervalImpl(interval: AutoLockInterval) {
    val newCfg = _uiState.value.securityConfig.copy(autoLockInterval = interval)
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.SECURITY_ALERT,
            description = "Interval kunci otomatis diubah ke: ${interval.label}"
        )
        state.copy(
            securityConfig = newCfg.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch { repository?.saveSecurityConfig(newCfg) }
}

internal fun AmanahLedgerViewModel.setBiometricEnabledImpl(enabled: Boolean) {
    val newCfg = _uiState.value.securityConfig.copy(isBiometricEnabled = enabled)
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.SECURITY_ALERT,
            description = if (enabled) "Otentikasi Biometrik diaktifkan" else "Otentikasi Biometrik dinonaktifkan"
        )
        state.copy(
            securityConfig = newCfg.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch { repository?.saveSecurityConfig(newCfg) }
}

internal fun AmanahLedgerViewModel.toggleBalancePrivacyImpl() {
    val newMaskState = !_uiState.value.securityConfig.isMaskBalance
    val newCfg = _uiState.value.securityConfig.copy(isMaskBalance = newMaskState)
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.BALANCE_PRIVACY_TOGGLED,
            description = if (newMaskState) "Mode Privasi Saldo diaktifkan (Disamarkan)" else "Mode Privasi Saldo dinonaktifkan"
        )
        state.copy(
            securityConfig = newCfg.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch {
        repository?.saveSecurityConfig(newCfg)
        repository?.saveMaskBalance(newMaskState)
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
}

internal fun AmanahLedgerViewModel.setShakeFeedbackEnabledImpl(enabled: Boolean) {
    _uiState.update { it.copy(isShakeFeedbackEnabled = enabled) }
    viewModelScope.launch {
        repository?.saveShakeFeedbackEnabled(enabled)
    }
}

internal fun AmanahLedgerViewModel.setMaskBalanceByDefaultImpl(enabled: Boolean) {
    val newCfg = _uiState.value.securityConfig.copy(
        maskBalanceByDefault = enabled,
        isMaskBalance = if (enabled) true else _uiState.value.securityConfig.isMaskBalance
    )
    _uiState.update { state ->
        state.copy(
            securityConfig = newCfg.copy(logs = state.securityConfig.logs)
        )
    }
    viewModelScope.launch {
        repository?.saveSecurityConfig(newCfg)
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
}

internal fun AmanahLedgerViewModel.setScreenshotProtectionImpl(enabled: Boolean) {
    val newCfg = _uiState.value.securityConfig.copy(isScreenshotProtected = enabled)
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.SECURITY_ALERT,
            description = if (enabled) "Perlindungan Layar & Anti-Screenshot diaktifkan" else "Perlindungan Layar dinonaktifkan"
        )
        state.copy(
            securityConfig = newCfg.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch { repository?.saveSecurityConfig(newCfg) }
}

internal fun AmanahLedgerViewModel.clearSecurityLogsImpl() {
    _uiState.update { state ->
        state.copy(
            securityConfig = state.securityConfig.copy(
                logs = listOf(
                    SecurityLogEntry(
                        eventType = SecurityEventType.SECURITY_ALERT,
                        description = "Riwayat log keamanan dibersihkan oleh pengguna"
                    )
                )
            )
        )
    }
}

private fun AmanahLedgerViewModel.recordSecurityEvent(
    type: SecurityEventType,
    desc: String,
    isWarning: Boolean = false
) {
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = type,
            description = desc,
            isWarning = isWarning
        )
        state.copy(
            securityConfig = state.securityConfig.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
}

internal fun AmanahLedgerViewModel.setupPinLockImpl(pin: String) {
    if (pin.length < 4) return
    val hashed = SecurityConfig.hashString(pin)
    val current = _uiState.value.securityConfig
    val newCfg = current.copy(
        isPinEnabled = true,
        pinHash = hashed,
        securityQuestion = current.securityQuestion,
        securityAnswerHash = current.securityAnswerHash,
        failedAttempts = 0,
        lockoutUntilTimestamp = 0L,
        isAppLocked = false
    )
    isSessionAuthenticated = true
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.PIN_ENABLED,
            description = "Kunci PIN 6-digit berhasil diaktifkan"
        )
        state.copy(
            securityConfig = newCfg.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch { repository?.saveSecurityConfig(newCfg) }
    appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.syncLockStateAndRefresh(it, isPinEnabled = true, isAppLocked = false) }
    AppDebugLogger.i("AmanahSecurity", "Kunci PIN 6-digit berhasil diaktifkan.")
}

internal fun AmanahLedgerViewModel.disablePinLockImpl() {
    val newCfg = _uiState.value.securityConfig.copy(
        isPinEnabled = false,
        pinHash = "",
        failedAttempts = 0,
        lockoutUntilTimestamp = 0L,
        isAppLocked = false
    )
    isSessionAuthenticated = true
    _uiState.update { state ->
        val newLog = SecurityLogEntry(
            eventType = SecurityEventType.PIN_DISABLED,
            description = "Kunci PIN aplikasi dinonaktifkan"
        )
        state.copy(
            securityConfig = newCfg.copy(
                logs = listOf(newLog) + state.securityConfig.logs
            )
        )
    }
    viewModelScope.launch { repository?.saveSecurityConfig(newCfg) }
    appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.syncLockStateAndRefresh(it, isPinEnabled = false, isAppLocked = false) }
    AppDebugLogger.w("AmanahSecurity", "Kunci PIN aplikasi dinonaktifkan oleh pengguna.")
}

internal fun AmanahLedgerViewModel.toggleBiometricImpl(enabled: Boolean) {
    setBiometricEnabled(enabled)
    AppDebugLogger.i("AmanahSecurity", "Biometrik otentikasi disetel: $enabled")
}

// ==========================================
// PENGATURAN TERPUSAT (CENTRALIZED SETTINGS)
// ==========================================

internal fun AmanahLedgerViewModel.setGoldPriceImpl(
    price: Double,
    source: String = "Antam / Logam Mulia",
    timestampMillis: Long = System.currentTimeMillis()
) {
    val sanitized = CurrencyPrecisionUtils.roundRupiah(price.coerceAtLeast(100000.0))
    _uiState.update {
        it.copy(
            goldPricePerGram = sanitized,
            goldPriceLastUpdatedMillis = timestampMillis,
            goldPriceSource = source,
            zakatPerniagaan = it.zakatPerniagaan.copy(goldPricePerGram = sanitized),
            zakatProfesi = it.zakatProfesi.copy(annualGoldPricePerGram = sanitized)
        )
    }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveGoldPriceWithMetadata(sanitized, source, timestampMillis)
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
}

internal fun AmanahLedgerViewModel.setAutoExecuteRecurringEnabledImpl(enabled: Boolean) {
    _uiState.update { it.copy(autoExecuteRecurringEnabled = enabled) }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveAutoExecuteRecurring(enabled)
    }
}

internal fun AmanahLedgerViewModel.setNotifyOnRecurringDueImpl(notify: Boolean) {
    _uiState.update { it.copy(notifyOnRecurringDue = notify) }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveNotifyOnRecurringDue(notify)
    }
}

internal fun AmanahLedgerViewModel.setShowDailyHadithImpl(show: Boolean) {
    _uiState.update { it.copy(showDailyHadith = show) }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveShowDailyHadith(show)
    }
}

internal fun AmanahLedgerViewModel.setShowQuickTutorialImpl(show: Boolean) {
    _uiState.update { it.copy(showQuickTutorial = show) }
    viewModelScope.launch(Dispatchers.IO) {
        repository?.saveShowQuickTutorial(show)
    }
}

internal fun AmanahLedgerViewModel.updateUserNameImpl(name: String) {
    _uiState.update { it.copy(userNameKasMukmin = name) }
    viewModelScope.launch { repository?.saveUserName(name) }
}

internal fun AmanahLedgerViewModel.updateCurrencySymbolImpl(symbol: String) {
    _uiState.update { it.copy(primaryCurrencySymbol = symbol) }
    viewModelScope.launch {
        repository?.saveCurrencySymbol(symbol)
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
}

internal fun AmanahLedgerViewModel.updateStartDayOfMonthImpl(day: Int) {
    _uiState.update { it.copy(startDayOfMonth = day.coerceIn(1, 28)) }
    viewModelScope.launch { repository?.saveStartDayOfMonth(day.coerceIn(1, 28)) }
}

internal fun AmanahLedgerViewModel.updateInitialLedgerDateImpl(date: String) {
    _uiState.update { it.copy(initialLedgerDate = date) }
    viewModelScope.launch { repository?.saveInitialLedgerDate(date) }
    appStateNotifier.notify(
        title = "Tanggal Awal Buku Kas Diperbarui",
        message = "Pencatatan buku kas disinkronkan mulai $date.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.updateFiscalCycleTypeImpl(cycleType: FiscalCycleType) {
    _uiState.update { it.copy(fiscalCycleType = cycleType) }
    viewModelScope.launch { repository?.saveFiscalCycleType(cycleType) }
    appStateNotifier.notify(
        title = "Siklus Pembukuan Diperbarui",
        message = "Siklus buku kas diatur ke ${cycleType.title}.",
        severity = NotificationSeverity.INFO
    )
}

internal fun AmanahLedgerViewModel.updateInitialLedgerBalanceImpl(balance: Double) {
    val cleanBalance = kotlin.math.round(balance.coerceAtLeast(0.0))
    val targetAccountId = _uiState.value.wallets.firstOrNull { it.isDefault }?.linkedAccountId
        ?: _uiState.value.wallets.firstOrNull()?.linkedAccountId
        ?: "acc_cash"
    val entryId = "j_opening_ledger_balance"

    if (cleanBalance > 0.0) {
        val parsedDate = try {
            AmanahFormatters.parseDateSlash(_uiState.value.initialLedgerDate)
        } catch (_: Exception) { null } ?: Date()
        val hijri = HijriCalendarEngine.fromGregorian(parsedDate)
        val openingEntry = JournalEntry(
            id = entryId,
            gregorianDate = parsedDate,
            hijriYear = hijri.year,
            hijriMonth = hijri.month,
            hijriDay = hijri.day,
            description = "Saldo Awal Buku Kas Utama",
            transactionType = "INFLOW",
            lines = listOf(
                JournalLine(accountId = targetAccountId, debit = cleanBalance, credit = 0.0),
                JournalLine(accountId = "acc_equity", debit = 0.0, credit = cleanBalance)
            )
        )
        _uiState.update { state ->
            val withoutOld = state.journalEntries.filterNot { it.id == entryId }
            state.copy(
                initialLedgerBalance = cleanBalance,
                journalEntries = listOf(openingEntry) + withoutOld
            )
        }
        persistEntryAsync(openingEntry)
    } else {
        _uiState.update { state ->
            state.copy(
                initialLedgerBalance = 0.0,
                journalEntries = state.journalEntries.filterNot { it.id == entryId }
            )
        }
        deleteEntryAsync(entryId)
    }
    viewModelScope.launch { repository?.saveInitialLedgerBalance(cleanBalance) }
}

internal fun AmanahLedgerViewModel.updateFiscalYearStartMonthImpl(month: Int) {
    _uiState.update { it.copy(fiscalYearStartMonth = month.coerceIn(1, 12)) }
    viewModelScope.launch { repository?.saveFiscalYearStartMonth(month.coerceIn(1, 12)) }
}

internal fun AmanahLedgerViewModel.updateHijriOffsetImpl(offset: Int) {
    _uiState.update { it.copy(selectedHijriOffset = offset.coerceIn(-3, 3)) }
    viewModelScope.launch { repository?.saveHijriOffset(offset.coerceIn(-3, 3)) }
}

internal fun AmanahLedgerViewModel.updateDefaultInfaqRateImpl(rate: Double) {
    _uiState.update { it.copy(defaultInfaqRate = rate.coerceIn(0.01, 0.50)) }
    viewModelScope.launch { repository?.saveDefaultInfaqRate(rate.coerceIn(0.01, 0.50)) }
}

internal fun AmanahLedgerViewModel.updateAutoDeductInfaqImpl(enabled: Boolean) {
    _uiState.update { it.copy(isAutoDeductInfaqEnabled = enabled) }
    viewModelScope.launch { repository?.saveAutoDeductInfaq(enabled) }
}

internal fun AmanahLedgerViewModel.updateVaultMonthlyTargetImpl(target: Double) {
    _uiState.update { it.copy(vaultMonthlyTarget = target.coerceAtLeast(0.0)) }
    viewModelScope.launch { repository?.saveVaultMonthlyTarget(target.coerceAtLeast(0.0)) }
}

internal fun AmanahLedgerViewModel.updateSedekahSubuhTargetDaysImpl(days: Int) {
    _uiState.update { it.copy(sedekahSubuhTargetDays = days.coerceIn(7, 365)) }
    viewModelScope.launch {
        repository?.saveSedekahSubuhTargetDays(days.coerceIn(7, 365))
        appContext?.let { com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(it) }
    }
}

internal fun AmanahLedgerViewModel.updateIsrafWarningThresholdImpl(percent: Int) {
    _uiState.update { it.copy(israfWarningThresholdPercent = percent.coerceIn(0, 100)) }
    viewModelScope.launch { repository?.saveIsrafWarningThreshold(percent.coerceIn(0, 100)) }
}

internal fun AmanahLedgerViewModel.updateStrictBudgetEnforcedImpl(enforced: Boolean) {
    _uiState.update { it.copy(isStrictBudgetEnforced = enforced) }
    viewModelScope.launch { repository?.saveStrictBudgetEnforced(enforced) }
}

internal fun AmanahLedgerViewModel.setDeficitProtectionEnabledImpl(enabled: Boolean) {
    _uiState.update { it.copy(isDeficitProtectionEnabled = enabled) }
    viewModelScope.launch { repository?.saveDeficitProtectionEnabled(enabled) }
}

internal fun AmanahLedgerViewModel.updateAutoExecuteRecurringImpl(enabled: Boolean) {
    _uiState.update { it.copy(autoExecuteRecurringEnabled = enabled) }
    viewModelScope.launch { repository?.saveAutoExecuteRecurring(enabled) }
}

internal fun AmanahLedgerViewModel.updateNotifyOnRecurringDueImpl(notify: Boolean) {
    _uiState.update { it.copy(notifyOnRecurringDue = notify) }
    viewModelScope.launch { repository?.saveNotifyOnRecurringDue(notify) }
}

internal fun AmanahLedgerViewModel.updateShowDailyHadithImpl(show: Boolean) {
    _uiState.update { it.copy(showDailyHadith = show) }
    viewModelScope.launch { repository?.saveShowDailyHadith(show) }
}

internal fun AmanahLedgerViewModel.updateShowQuickTutorialImpl(show: Boolean) {
    _uiState.update { it.copy(showQuickTutorial = show) }
    viewModelScope.launch { repository?.saveShowQuickTutorial(show) }
}

internal fun AmanahLedgerViewModel.resetAllSettingsToDefaultImpl() {
    appContext?.let { ctx ->
        InfaqVaultReminderWorker.cancel(ctx)
        AmanahReminderWorker.scheduleFromConfig(ctx, AmanahNotificationConfig())
    }
    viewModelScope.launch {
        repository?.clearAllPreferences()
        AppDebugLogger.w("AmanahSettings", "Mereset semua pengaturan aplikasi ke konfigurasi bawaan.")
        _uiState.update {
            it.copy(
                themeMode = AppThemeMode.FOLLOW_SYSTEM,
                isDarkMode = true,
                isHighContrast = false,
                goldPricePerGram = 1350000.0,
                selectedHijriOffset = 0,
                userNameKasMukmin = "Kas Keluarga Mukmin",
                startDayOfMonth = 1,
                initialLedgerDate = "01/01/2024",
                fiscalCycleType = FiscalCycleType.MONTHLY_SALARY_DATE,
                initialLedgerBalance = 0.0,
                fiscalYearStartMonth = 1,
                primaryCurrencySymbol = "Rp",
                defaultInfaqRate = 0.05,
                isAutoDeductInfaqEnabled = true,
                vaultMonthlyTarget = 5000000.0,
                sedekahSubuhTargetDays = 40,
                israfWarningThresholdPercent = 80,
                isStrictBudgetEnforced = false,
                isDeficitProtectionEnabled = true,
                autoExecuteRecurringEnabled = true,
                notifyOnRecurringDue = true,
                showDailyHadith = true,
                showQuickTutorial = true,
                selectedGoalMode = FinancialGoalMode.BALANCED_50_30_20,
                uiScaleMode = UiScaleMode.DEFAULT,
                uiScaleFactor = 1.0f,
                isShakeFeedbackEnabled = true,
                appDisplayMode = AppDisplayMode.SIMPLE,
                featureVisibilityConfig = AppFeatureVisibilityConfig(),
                infaqVaultReminderConfig = com.example.core.infaq.InfaqVaultReminderConfig(),
                notificationConfig = AmanahNotificationConfig(),
                autoCloudBackupEnabled = false,
                pdfEditorialConfig = PdfEditorialConfig(),
                purifiedAuditEntryIds = emptySet(),
                securityConfig = SecurityConfig()
            )
        }
        appContext?.let { ctx ->
            com.example.ui.widget.AmanahWidgetRefresher.syncLockStateAndRefresh(ctx, isPinEnabled = false, isAppLocked = false)
            com.example.ui.widget.AmanahWidgetRefresher.scheduleRefresh(ctx)
        }
    }
}
