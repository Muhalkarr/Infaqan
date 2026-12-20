package com.example

import com.example.core.auth.AmanahAuthManager
import com.example.core.security.BiometricAuthHelper
import com.example.core.security.SecurityConfig
import com.example.core.state.AmanahLedgerUiState
import com.example.presentation.components.TacticalBootContentProvider
import com.example.presentation.components.TacticalBootPhase
import com.example.ui.theme.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticalBootLockTest {

    @Test
    fun `boot phase progression includes diagnostic loading credential and auth verified stages`() {
        assertEquals(
            listOf(
                TacticalBootPhase.CONSOLE_LOG,
                TacticalBootPhase.LAB_OS_LOADING,
                TacticalBootPhase.CREDENTIAL_READY,
                TacticalBootPhase.AUTHENTICATION_VERIFIED
            ),
            TacticalBootPhase.entries
        )
    }

    @Test
    fun `easter egg plays only for tactical themes when pin or biometric is active`() {
        assertTrue(
            TacticalBootContentProvider.shouldPlayBootSequence(
                themeMode = AppThemeMode.TACTICAL_CYBER,
                isPinEnabled = true,
                isBiometricEnabled = false
            )
        )
        assertTrue(
            TacticalBootContentProvider.shouldPlayBootSequence(
                themeMode = AppThemeMode.TACTICAL_LIGHT,
                isPinEnabled = false,
                isBiometricEnabled = true
            )
        )
        assertFalse(
            TacticalBootContentProvider.shouldPlayBootSequence(
                themeMode = AppThemeMode.TACTICAL_CYBER,
                isPinEnabled = false,
                isBiometricEnabled = false
            )
        )
        assertFalse(
            TacticalBootContentProvider.shouldPlayBootSequence(
                themeMode = AppThemeMode.ELEGANT_DARK,
                isPinEnabled = true,
                isBiometricEnabled = true
            )
        )
        assertFalse(
            TacticalBootContentProvider.shouldPlayBootSequence(
                themeMode = AppThemeMode.LIGHT_MODE,
                isPinEnabled = true,
                isBiometricEnabled = false
            )
        )
    }

    @Test
    fun `diagnostic system integrity check logs include database encryption biometric module and sharia logic engine`() {
        val cyberWithBiometric = AmanahLedgerUiState(
            themeMode = AppThemeMode.TACTICAL_CYBER,
            securityConfig = SecurityConfig(isPinEnabled = true, isBiometricEnabled = true)
        )
        val cyberLogs = TacticalBootContentProvider.buildBootLogs(cyberWithBiometric)
        assertEquals(5, cyberLogs.size)

        val dbCheck = cyberLogs.first { it.moduleName == "Database Encryption" }
        assertTrue(dbCheck.pseudoCode.contains("verifyCipher("))
        assertTrue(dbCheck.pseudoCode.contains("PIN6_SHA256"))
        assertEquals("PASS", dbCheck.statusResult)

        val bioCheck = cyberLogs.first { it.moduleName == "Biometric Module" }
        assertTrue(bioCheck.pseudoCode.contains("probeBiometric("))
        assertTrue(bioCheck.pseudoCode.contains("SENSOR_READY"))
        assertEquals("PASS", bioCheck.statusResult)

        val shariaCheck = cyberLogs.first { it.moduleName == "Sharia Logic Engine" }
        assertTrue(shariaCheck.pseudoCode.contains("auditEngine("))
        assertEquals("PASS", shariaCheck.statusResult)

        assertTrue(cyberLogs.any { it.pseudoCode.contains("CYBER-TERMINAL // DARK") })

        val cleanLabPinOnly = AmanahLedgerUiState(
            themeMode = AppThemeMode.TACTICAL_LIGHT,
            securityConfig = SecurityConfig(isPinEnabled = true, isBiometricEnabled = false)
        )
        val labLogs = TacticalBootContentProvider.buildBootLogs(cleanLabPinOnly)
        val labBioCheck = labLogs.first { it.moduleName == "Biometric Module" }
        assertTrue(labBioCheck.pseudoCode.contains("PIN_FALLBACK"))
        assertEquals("PIN", labBioCheck.statusResult)
        assertTrue(labLogs.any { it.pseudoCode.contains("CLEAN-LAB // LIGHT") })
    }

    @Test
    fun `financial integrity quote library covers honesty zakat trust and rotates cleanly`() {
        val library = TacticalBootContentProvider.curatedQuotes
        assertTrue(library.size >= 10)
        val categories = library.map { it.category }.toSet()
        assertTrue(categories.contains("AMANAH"))
        assertTrue(categories.contains("KEJUJURAN"))
        assertTrue(categories.contains("ZAKAT"))

        val first = TacticalBootContentProvider.pickQuote(0)
        val second = TacticalBootContentProvider.pickQuote(1)
        assertNotEquals(first, second)
        assertEquals(first, TacticalBootContentProvider.pickQuote(library.size))
        assertEquals(library.last(), TacticalBootContentProvider.pickQuote(-1))
    }

    @Test
    fun `firebase recovery email validation enforces syntax and linked owner match`() {
        assertTrue(AmanahAuthManager.isValidRecoveryEmailFormat("user@amanah.id"))
        assertFalse(AmanahAuthManager.isValidRecoveryEmailFormat("invalid-email"))
        assertFalse(AmanahAuthManager.isValidRecoveryEmailFormat("user@domain"))
        assertFalse(AmanahAuthManager.isValidRecoveryEmailFormat("   "))

        assertTrue(AmanahAuthManager.matchesLinkedOwnerEmail("User@Amanah.id", "user@amanah.id"))
        assertTrue(AmanahAuthManager.matchesLinkedOwnerEmail("any@amanah.id", null))
        assertFalse(AmanahAuthManager.matchesLinkedOwnerEmail("other@amanah.id", "owner@amanah.id"))
    }

    @Test
    fun `biometric fallback guidance always directs user to 6-digit PIN when hardware unavailable`() {
        val noHw = BiometricAuthHelper.availabilityFallbackMessage(BiometricAuthHelper.BiometricAvailability.NO_HARDWARE)
        val notEnrolled = BiometricAuthHelper.availabilityFallbackMessage(BiometricAuthHelper.BiometricAvailability.NOT_ENROLLED)
        val unavailable = BiometricAuthHelper.availabilityFallbackMessage(BiometricAuthHelper.BiometricAvailability.UNAVAILABLE)

        assertTrue(noHw.contains("PIN"))
        assertTrue(notEnrolled.contains("PIN"))
        assertTrue(unavailable.contains("PIN"))
    }

    @Test
    fun `terminal integrity check typing snapshot types sequentially and resolves checks in order`() {
        val state = AmanahLedgerUiState(
            themeMode = AppThemeMode.TACTICAL_CYBER,
            securityConfig = SecurityConfig(isPinEnabled = true, isBiometricEnabled = true)
        )
        val logs = TacticalBootContentProvider.buildBootLogs(state)

        // Start of typing (0f): first line active with empty command and cursor
        val startSnapshot = TacticalBootContentProvider.computeTypingSnapshot(logs, 0f)
        assertEquals(1, startSnapshot.size)
        assertEquals("Kernel Mount", startSnapshot[0].line.moduleName)
        assertEquals("", startSnapshot[0].typedCommand)
        assertTrue(startSnapshot[0].isTypingActive)
        assertFalse(startSnapshot[0].isCheckComplete)

        // Mid typing (0.5f): earlier lines completed, exactly one active line partially or starting typed
        val midSnapshot = TacticalBootContentProvider.computeTypingSnapshot(logs, 0.5f)
        assertTrue(midSnapshot.size in 2..logs.size)
        assertEquals(1, midSnapshot.count { it.isTypingActive })
        val activeRow = midSnapshot.last()
        assertTrue(activeRow.isTypingActive)
        assertFalse(activeRow.isCheckComplete)
        assertTrue(activeRow.line.pseudoCode.startsWith(activeRow.typedCommand))
        assertTrue(midSnapshot.dropLast(1).all { it.isCheckComplete && it.typedCommand == it.line.pseudoCode })

        // Completion (1f): all checks including Database Encryption, Biometric Module, Sharia Logic Engine complete
        val completeSnapshot = TacticalBootContentProvider.computeTypingSnapshot(logs, 1f)
        assertEquals(logs.size, completeSnapshot.size)
        assertTrue(completeSnapshot.all { it.isCheckComplete && !it.isTypingActive })
        assertTrue(completeSnapshot.all { it.typedCommand == it.line.pseudoCode })
        assertTrue(completeSnapshot.any { it.line.moduleName == "Database Encryption" })
        assertTrue(completeSnapshot.any { it.line.moduleName == "Biometric Module" })
        assertTrue(completeSnapshot.any { it.line.moduleName == "Sharia Logic Engine" })
    }
}
