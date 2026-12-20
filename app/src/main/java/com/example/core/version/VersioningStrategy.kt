package com.example.core.version

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import org.json.JSONObject

/**
 * Representasi versi Semantic Versioning (MAJOR.MINOR.PATCH) standar.
 */
data class SemVer(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: String? = null
) : Comparable<SemVer> {

    fun bump(bumpType: SemVerBump): SemVer = when (bumpType) {
        SemVerBump.MAJOR -> SemVer(major + 1, 0, 0)
        SemVerBump.MINOR -> SemVer(major, minor + 1, 0)
        SemVerBump.PATCH -> SemVer(major, minor, patch + 1)
        SemVerBump.NONE -> this
    }

    /**
     * Menghasilkan versionCode integer yang monotonik naik untuk Google Play:
     * rumus dasar MAJOR * 10000 + MINOR * 100 + PATCH + commitCountOffset.
     */
    fun toVersionCode(commitCountOffset: Int = 0): Int {
        val base = (major * 10_000) + (minor * 100) + patch
        return (base + commitCountOffset.coerceAtLeast(0)).coerceAtLeast(1)
    }

    fun toDisplayString(): String = buildString {
        append("$major.$minor.$patch")
        if (!preRelease.isNullOrBlank()) {
            append("-$preRelease")
        }
    }

    override fun compareTo(other: SemVer): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        return patch.compareTo(other.patch)
    }

    companion object {
        private val SEMVER_REGEX = Regex("""v?(\d+)\.(\d+)(?:\.(\d+))?(?:-([0-9A-Za-z.-]+))?""")

        fun parse(raw: String?): SemVer? {
            if (raw.isNullOrBlank()) return null
            val match = SEMVER_REGEX.find(raw.trim()) ?: return null
            val major = match.groupValues[1].toIntOrNull() ?: return null
            val minor = match.groupValues[2].toIntOrNull() ?: 0
            val patch = match.groupValues[3].toIntOrNull() ?: 0
            val preRelease = match.groupValues[4].takeIf { it.isNotBlank() }
            return SemVer(major, minor, patch, preRelease)
        }
    }
}

enum class SemVerBump(val displayLabel: String) {
    NONE("Tidak Ada Kenaikan"),
    PATCH("PATCH (+0.0.1)"),
    MINOR("MINOR (+0.1.0)"),
    MAJOR("MAJOR (+1.0.0)")
}

enum class ConventionalCommitType(val prefix: String, val defaultBump: SemVerBump) {
    BREAKING("breaking", SemVerBump.MAJOR),
    FEAT("feat", SemVerBump.MINOR),
    FIX("fix", SemVerBump.PATCH),
    PERF("perf", SemVerBump.PATCH),
    REFACTOR("refactor", SemVerBump.PATCH),
    DOCS("docs", SemVerBump.PATCH),
    CHORE("chore", SemVerBump.PATCH),
    OTHER("other", SemVerBump.PATCH)
}

data class ParsedCommit(
    val rawMessage: String,
    val type: ConventionalCommitType,
    val scope: String?,
    val isBreaking: Boolean,
    val description: String,
    val bump: SemVerBump
)

data class VersioningResolution(
    val baseVersion: SemVer,
    val nextVersion: SemVer,
    val nextVersionCode: Int,
    val commitCount: Int,
    val appliedBump: SemVerBump,
    val parsedCommits: List<ParsedCommit>,
    val source: String
)

@Immutable
data class AppBuildVersionInfo(
    val versionName: String,
    val versionCode: Int,
    val versionSource: String,
    val gitCommitCount: Int,
    val gitCommitHash: String,
    val semVerRule: String
)

@Immutable
data class LocalReleaseNote(
    val version: String,
    val versionCode: Int,
    val releaseDate: String,
    val title: String,
    val tag: String,
    val commitSummary: String,
    val isLatest: Boolean,
    val highlights: List<String>
)

/**
 * Utilitas strategi manajemen versi otomatis berbasis Conventional Commits (Git) & Semantic Versioning.
 * Digunakan bersama logika Gradle build script untuk konsistensi antara build APK dan diagnostik in-app.
 */
object VersioningStrategy {

    private val CONVENTIONAL_HEADER_REGEX =
        Regex("""^([a-zA-Z]+)(?:\(([^)]+)\))?(!)?:\s*(.+)$""")

    fun parseCommit(commitMessage: String): ParsedCommit {
        val trimmed = commitMessage.trim()
        val firstLine = trimmed.lineSequence().firstOrNull().orEmpty().trim()
        val hasBreakingBody = trimmed.contains("BREAKING CHANGE:", ignoreCase = true) ||
            trimmed.contains("BREAKING-CHANGE:", ignoreCase = true)

        val match = CONVENTIONAL_HEADER_REGEX.find(firstLine)
        return if (match != null) {
            val rawType = match.groupValues[1].lowercase()
            val scope = match.groupValues[2].takeIf { it.isNotBlank() }
            val bangBreaking = match.groupValues[3] == "!"
            val description = match.groupValues[4].trim()
            val isBreaking = bangBreaking || hasBreakingBody

            val commitType = when {
                isBreaking -> ConventionalCommitType.BREAKING
                rawType == "feat" -> ConventionalCommitType.FEAT
                rawType == "fix" -> ConventionalCommitType.FIX
                rawType == "perf" -> ConventionalCommitType.PERF
                rawType == "refactor" -> ConventionalCommitType.REFACTOR
                rawType == "docs" -> ConventionalCommitType.DOCS
                rawType == "chore" || rawType == "build" || rawType == "ci" -> ConventionalCommitType.CHORE
                else -> ConventionalCommitType.OTHER
            }

            val bump = if (isBreaking) SemVerBump.MAJOR else commitType.defaultBump
            ParsedCommit(
                rawMessage = trimmed,
                type = commitType,
                scope = scope,
                isBreaking = isBreaking,
                description = description,
                bump = bump
            )
        } else {
            val bump = if (hasBreakingBody) SemVerBump.MAJOR else SemVerBump.PATCH
            ParsedCommit(
                rawMessage = trimmed,
                type = if (hasBreakingBody) ConventionalCommitType.BREAKING else ConventionalCommitType.OTHER,
                scope = null,
                isBreaking = hasBreakingBody,
                description = firstLine.ifBlank { "(commit tanpa deskripsi)" },
                bump = bump
            )
        }
    }

    /**
     * Menghitung versi berikutnya secara deterministik berdasarkan daftar pesan commit Git
     * sejak tag/rilis dasar terakhir.
     *
     * Aturan:
     * - Commit breaking (`feat!:`, `fix!:`, `BREAKING CHANGE:`) -> bump MAJOR (reset minor & patch ke 0)
     * - Minimal satu `feat:` -> bump MINOR (reset patch ke 0)
     * - Commit lain (`fix:`, `perf:`, `chore:`, dll.) -> bump PATCH
     * - Kosong -> tidak ada perubahan versi
     */
    fun resolveNextVersion(
        baseVersion: SemVer,
        commitMessages: List<String>,
        totalGitCommitCount: Int = commitMessages.size,
        source: String = "GIT_CONVENTIONAL_COMMITS"
    ): VersioningResolution {
        val cleaned = commitMessages.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) {
            return VersioningResolution(
                baseVersion = baseVersion,
                nextVersion = baseVersion,
                nextVersionCode = baseVersion.toVersionCode(totalGitCommitCount),
                commitCount = totalGitCommitCount,
                appliedBump = SemVerBump.NONE,
                parsedCommits = emptyList(),
                source = source
            )
        }

        val parsed = cleaned.map { parseCommit(it) }
        val highestBump = when {
            parsed.any { it.bump == SemVerBump.MAJOR } -> SemVerBump.MAJOR
            parsed.any { it.bump == SemVerBump.MINOR } -> SemVerBump.MINOR
            else -> SemVerBump.PATCH
        }

        val nextVer = baseVersion.bump(highestBump)
        val nextCode = nextVer.toVersionCode(commitCountOffset = totalGitCommitCount)

        return VersioningResolution(
            baseVersion = baseVersion,
            nextVersion = nextVer,
            nextVersionCode = nextCode,
            commitCount = totalGitCommitCount,
            appliedBump = highestBump,
            parsedCommits = parsed,
            source = source
        )
    }

    fun currentAppVersionSummary(): AppBuildVersionInfo = AppBuildVersionInfo(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        versionSource = BuildConfig.VERSION_SOURCE,
        gitCommitCount = BuildConfig.GIT_COMMIT_COUNT,
        gitCommitHash = BuildConfig.GIT_COMMIT_HASH,
        semVerRule = BuildConfig.SEMVER_RULE
    )
}

/**
 * Pembaca riwayat rilis resmi aplikasi dari berkas lokal (`assets/release_notes.json`).
 */
object ReleaseNotesRepository {
    const val ASSET_FILE_NAME = "release_notes.json"

    fun loadFromAssets(context: Context): List<LocalReleaseNote> {
        return try {
            val rawJson = context.assets.open(ASSET_FILE_NAME).bufferedReader().use { it.readText() }
            parseReleaseNotesJson(rawJson)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseReleaseNotesJson(rawJson: String): List<LocalReleaseNote> {
        return try {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("releases") ?: return emptyList()
            val list = ArrayList<LocalReleaseNote>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val highlightsArr = obj.optJSONArray("highlights")
                val highlights = buildList {
                    if (highlightsArr != null) {
                        for (j in 0 until highlightsArr.length()) {
                            val item = highlightsArr.optString(j)
                            if (item.isNotBlank()) add(item)
                        }
                    }
                }
                list.add(
                    LocalReleaseNote(
                        version = obj.optString("version", "0.0.0"),
                        versionCode = obj.optInt("versionCode", 1),
                        releaseDate = obj.optString("releaseDate", "-"),
                        title = obj.optString("title", "Pembaruan Sistem"),
                        tag = obj.optString("tag", "Rilis"),
                        commitSummary = obj.optString("commitSummary", ""),
                        isLatest = obj.optBoolean("isLatest", i == 0),
                        highlights = highlights
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
