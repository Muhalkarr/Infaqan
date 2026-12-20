import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.File

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

data class ResolvedBuildVersion(
  val versionCode: Int,
  val versionName: String,
  val source: String,
  val commitCount: Int,
  val commitHash: String
)

fun runGitCommand(dir: File, vararg args: String): String? {
  return try {
    val execResult = providers.exec {
      workingDir(dir)
      commandLine(listOf("git") + args)
      isIgnoreExitValue = true
    }
    if (execResult.result.get().exitValue == 0) {
      execResult.standardOutput.asText.get().trim()
    } else {
      null
    }
  } catch (_: Exception) {
    null
  }
}

fun resolveAutomatedBuildVersion(rootProjectDir: File, releaseNotesFile: File): ResolvedBuildVersion {
  var baseMajor = 2
  var baseMinor = 7
  var basePatch = 0
  var fallbackVersionCode = 20700

  if (releaseNotesFile.exists()) {
    val content = releaseNotesFile.readText()
    Regex(""""baseVersion"\s*:\s*"(\d+)\.(\d+)\.(\d+)"""").find(content)?.let { m ->
      baseMajor = m.groupValues[1].toIntOrNull() ?: baseMajor
      baseMinor = m.groupValues[2].toIntOrNull() ?: baseMinor
      basePatch = m.groupValues[3].toIntOrNull() ?: basePatch
    }
    Regex(""""baseVersionCode"\s*:\s*(\d+)""").find(content)?.let { m ->
      fallbackVersionCode = m.groupValues[1].toIntOrNull() ?: fallbackVersionCode
    }
  }

  val hasGitMetadata = File(rootProjectDir, ".git").exists()
  val isGitRepo = hasGitMetadata && runGitCommand(rootProjectDir, "rev-parse", "--is-inside-work-tree") == "true"
  if (!isGitRepo) {
    return ResolvedBuildVersion(
      versionCode = fallbackVersionCode,
      versionName = "$baseMajor.$baseMinor.$basePatch",
      source = "MANIFEST_FALLBACK",
      commitCount = 0,
      commitHash = "local-snapshot"
    )
  }

  val totalCommits = runGitCommand(rootProjectDir, "rev-list", "--count", "HEAD")?.toIntOrNull() ?: 0
  val shortHash = runGitCommand(rootProjectDir, "rev-parse", "--short", "HEAD")?.takeIf { it.isNotBlank() } ?: "head"
  val latestTag = runGitCommand(rootProjectDir, "describe", "--tags", "--abbrev=0")

  var tagMajor = baseMajor
  var tagMinor = baseMinor
  var tagPatch = basePatch
  val commitsSinceTag: String? = if (!latestTag.isNullOrBlank()) {
    Regex("""v?(\d+)\.(\d+)(?:\.(\d+))?""").find(latestTag)?.let { m ->
      tagMajor = m.groupValues[1].toIntOrNull() ?: baseMajor
      tagMinor = m.groupValues[2].toIntOrNull() ?: baseMinor
      tagPatch = m.groupValues[3].toIntOrNull() ?: 0
    }
    runGitCommand(rootProjectDir, "log", "$latestTag..HEAD", "--format=%s%n%b")
  } else {
    runGitCommand(rootProjectDir, "log", "-n", "50", "--format=%s%n%b")
  }

  val lines = commitsSinceTag?.lines()?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
  val hasBreaking = lines.any {
    it.contains("BREAKING CHANGE:", ignoreCase = true) ||
      Regex("""^[a-zA-Z]+(?:\([^)]+\))?!:""").containsMatchIn(it)
  }
  val hasFeat = lines.any { Regex("""^feat(?:\([^)]+\))?:""", RegexOption.IGNORE_CASE).containsMatchIn(it) }

  val (nextMajor, nextMinor, nextPatch) = when {
    lines.isEmpty() -> Triple(tagMajor, tagMinor, tagPatch)
    hasBreaking -> Triple(tagMajor + 1, 0, 0)
    hasFeat -> Triple(tagMajor, tagMinor + 1, 0)
    else -> Triple(tagMajor, tagMinor, tagPatch + 1)
  }

  val computedCode = ((nextMajor * 10000) + (nextMinor * 100) + nextPatch + totalCommits)
    .coerceAtLeast(fallbackVersionCode)

  return ResolvedBuildVersion(
    versionCode = computedCode,
    versionName = "$nextMajor.$nextMinor.$nextPatch",
    source = "GIT_CONVENTIONAL_COMMITS",
    commitCount = totalCommits,
    commitHash = shortHash
  )
}

val resolvedAppVersion = resolveAutomatedBuildVersion(
  rootProjectDir = rootProject.projectDir,
  releaseNotesFile = file("src/main/assets/release_notes.json")
)

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.amanahledger.syar"
    minSdk = 24
    targetSdk = 36
    versionCode = resolvedAppVersion.versionCode
    versionName = resolvedAppVersion.versionName

    buildConfigField("String", "VERSION_SOURCE", "\"${resolvedAppVersion.source}\"")
    buildConfigField("int", "GIT_COMMIT_COUNT", "${resolvedAppVersion.commitCount}")
    buildConfigField("String", "GIT_COMMIT_HASH", "\"${resolvedAppVersion.commitHash}\"")
    buildConfigField("String", "SEMVER_RULE", "\"Conventional Commits (MAJOR.MINOR.PATCH)\"")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = true
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug { signingConfig = signingConfigs.getByName("debugConfig") }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.mlkit.text.recognition)
  implementation(libs.androidx.biometric)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.androidx.glance.appwidget)
  implementation(libs.androidx.glance.material3)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.retrofit)
  implementation(libs.converter.moshi)
  implementation(libs.okhttp)
  implementation(libs.moshi.kotlin)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
