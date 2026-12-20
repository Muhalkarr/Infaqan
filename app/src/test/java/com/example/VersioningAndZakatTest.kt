package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.changelog.ChangelogRegistry
import com.example.core.version.ReleaseNotesRepository
import com.example.core.version.SemVer
import com.example.core.version.SemVerBump
import com.example.core.version.VersioningStrategy
import com.example.core.zakat.ZakatProfesiCalculation
import com.example.core.zakat.ZakatProfesiPeriodMode
import com.example.core.zakat.ZakatRikazCalculation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VersioningAndZakatTest {

    @Test
    fun `semver parses valid strings with optional prefix and patch`() {
        assertEquals(SemVer(2, 7, 0), SemVer.parse("2.7.0"))
        assertEquals(SemVer(2, 6, 0), SemVer.parse("v2.6"))
        assertEquals(SemVer(3, 1, 4, "rc.1"), SemVer.parse("v3.1.4-rc.1"))
    }

    @Test
    fun `versioning strategy bumps major minor patch based on conventional commits`() {
        val base = SemVer(2, 7, 0)

        val patchRes = VersioningStrategy.resolveNextVersion(
            baseVersion = base,
            commitMessages = listOf("fix(zakat): round annual zakat output", "chore: update strings"),
            totalGitCommitCount = 12
        )
        assertEquals(SemVerBump.PATCH, patchRes.appliedBump)
        assertEquals("2.7.1", patchRes.nextVersion.toDisplayString())
        assertTrue(patchRes.nextVersionCode > base.toVersionCode(0))

        val minorRes = VersioningStrategy.resolveNextVersion(
            baseVersion = base,
            commitMessages = listOf("fix: minor typo", "feat(zakat): add rikaz 20% module"),
            totalGitCommitCount = 15
        )
        assertEquals(SemVerBump.MINOR, minorRes.appliedBump)
        assertEquals("2.8.0", minorRes.nextVersion.toDisplayString())

        val majorRes = VersioningStrategy.resolveNextVersion(
            baseVersion = base,
            commitMessages = listOf("feat(ledger)!: migrate schema", "feat: add charts"),
            totalGitCommitCount = 20
        )
        assertEquals(SemVerBump.MAJOR, majorRes.appliedBump)
        assertEquals("3.0.0", majorRes.nextVersion.toDisplayString())

        val breakingBodyRes = VersioningStrategy.resolveNextVersion(
            baseVersion = base,
            commitMessages = listOf("refactor: ledger engine\n\nBREAKING CHANGE: drops legacy schema"),
            totalGitCommitCount = 21
        )
        assertEquals(SemVerBump.MAJOR, breakingBodyRes.appliedBump)
        assertEquals("3.0.0", breakingBodyRes.nextVersion.toDisplayString())
    }

    @Test
    fun `build config exposes synchronized version name and monotonic version code`() {
        val summary = VersioningStrategy.currentAppVersionSummary()
        assertNotNull(SemVer.parse(summary.versionName))
        assertEquals("2.8.0", summary.versionName)
        assertTrue("Expected versionCode >= 20800 but was ${summary.versionCode}", summary.versionCode >= 20800)
    }

    @Test
    fun `local release notes asset parses structured release timeline`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val notes = ReleaseNotesRepository.loadFromAssets(context)
        assertTrue("Release notes from assets should not be empty", notes.isNotEmpty())
        assertEquals("2.8.0", notes.first().version)
        assertTrue(notes.first().isLatest)
        assertTrue(notes.first().highlights.isNotEmpty())

        val syncedChangelog = ChangelogRegistry.loadSyncedVersions(context)
        assertEquals(notes.size, syncedChangelog.size)
        assertEquals("v2.8.0", syncedChangelog.first().version)
        assertTrue(syncedChangelog.first().isLatest)
        assertFalse(syncedChangelog.first().title.contains("Pembaruan Sistem"))
    }

    @Test
    fun `zakat profesi annual net income calculates 2_5 percent only above 85g gold nisab`() {
        // Nisab = 85 * 1,350,000 = 114,750,000
        val belowNisab = ZakatProfesiCalculation(
            periodMode = ZakatProfesiPeriodMode.ANNUAL_NET,
            annualNetIncome = 100_000_000.0,
            annualGoldPricePerGram = 1_350_000.0
        )
        assertEquals(114_750_000.0, belowNisab.annualNisabThreshold, 0.01)
        assertFalse(belowNisab.isObligatory)
        assertEquals(0.0, belowNisab.zakatAmount, 0.01)

        val aboveNisab = ZakatProfesiCalculation(
            periodMode = ZakatProfesiPeriodMode.ANNUAL_NET,
            annualNetIncome = 200_000_000.0,
            annualGoldPricePerGram = 1_350_000.0
        )
        assertTrue(aboveNisab.isObligatory)
        assertEquals(5_000_000.0, aboveNisab.zakatAmount, 0.01)
        assertEquals(416_667.0, aboveNisab.monthlyInstallmentEquivalent, 0.01)
    }

    @Test
    fun `zakat profesi monthly mode regression stays intact`() {
        val monthly = ZakatProfesiCalculation(
            monthlyGrossSalary = 15_000_000.0,
            monthlyAllowanceAndOther = 2_000_000.0,
            monthlyEssentialExpenses = 5_000_000.0,
            monthlyDebtInstallment = 1_000_000.0,
            isNetMethod = true,
            ricePricePerKg = 15_000.0,
            periodMode = ZakatProfesiPeriodMode.MONTHLY
        )
        // Net = 11,000,000 >= 7,860,000 -> Zakat = 2.5% * 11,000,000 = 275,000
        assertTrue(monthly.isObligatory)
        assertEquals(275_000.0, monthly.zakatAmount, 0.01)
    }

    @Test
    fun `zakat rikaz applies fixed 20 percent obligation regardless of nisab or haul`() {
        val smallTreasure = ZakatRikazCalculation(
            discoveredAmount = 50_000.0,
            treasureSource = "Temuan Koin Antik"
        )
        assertTrue(smallTreasure.isNisabExempt)
        assertTrue(smallTreasure.isHaulExempt)
        assertTrue(smallTreasure.isObligatory)
        assertEquals(10_000.0, smallTreasure.zakatAmount, 0.01)
        assertEquals(40_000.0, smallTreasure.netRemainingAmount, 0.01)

        val windfall = ZakatRikazCalculation(
            discoveredAmount = 25_000_000.0,
            treasureSource = "Rezeki Nomplok"
        )
        assertEquals(5_000_000.0, windfall.zakatAmount, 0.01)
        assertEquals(20_000_000.0, windfall.netRemainingAmount, 0.01)

        val empty = ZakatRikazCalculation(discoveredAmount = 0.0)
        assertFalse(empty.isObligatory)
        assertEquals(0.0, empty.zakatAmount, 0.01)
    }
}
