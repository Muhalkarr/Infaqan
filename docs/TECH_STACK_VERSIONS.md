# Daftar Teknologi & Versi Eksak

Seluruh versi di bawah ini diambil langsung dari **`gradle/libs.versions.toml`** dan **`app/build.gradle.kts`** tanpa pembulatan atau perkiraan.

---

## 1. Konfigurasi Build & Identitas Aplikasi (`app/build.gradle.kts`)

| Parameter | Nilai Eksak | Keterangan |
| :--- | :--- | :--- |
| `namespace` | `com.example` | Namespace paket kode Kotlin & `BuildConfig` |
| `applicationId` | `com.aistudio.amanahledger.syar` | ID paket APK/AAB |
| `compileSdk` | `release(36) { minorApiLevel = 1 }` | Android API 36 minor 1 |
| `targetSdk` | `36` | Android 16 |
| `minSdk` | `24` | Android 7.0 Nougat |
| `sourceCompatibility` / `targetCompatibility` | `JavaVersion.VERSION_11` | Target bytecode Java 11 |
| `buildFeatures.compose` | `true` | Mengaktifkan Jetpack Compose |
| `buildFeatures.buildConfig` | `true` | Mengaktifkan field `BuildConfig` (termasuk metadata SemVer) |
| `testOptions.unitTests.isIncludeAndroidResources` | `true` | Diperlukan untuk Robolectric & pengujian resource |
| `versionName` / `versionCode` (fallback) | `2.16.0` / `21600` | Diambil dari `app/src/main/assets/release_notes.json` (otomatis dihitung ulang dari Git Conventional Commits bila repo `.git` aktif) |

---

## 2. Gradle Plugins (`[plugins]`)

| Plugin ID | Alias | Versi | Fungsi Utama |
| :--- | :--- | :--- | :--- |
| `com.android.application` | `android-application` | `9.1.1` | Android Gradle Plugin (AGP) dengan dukungan Kotlin bawaan |
| `org.jetbrains.kotlin.plugin.compose` | `kotlin-compose` | `2.2.10` | Compiler plugin resmi Jetpack Compose selaras Kotlin |
| `com.google.devtools.ksp` | `google-devtools-ksp` | `2.2.10-2.0.2` | Kotlin Symbol Processing (digunakan oleh Room compiler) |
| `io.github.takahirom.roborazzi` | `roborazzi` | `1.59.0` | Visual regression / screenshot testing Compose di JVM |
| `com.google.android.libraries.mapsplatform.secrets-gradle-plugin` | `secrets` | `2.0.1` | Membaca `.env` / `.env.example` ke `BuildConfig` |
| `com.google.gms.google-services` | `google-services` | `4.5.0` | Integrasi `google-services.json` (strategy `WARN`) |

---

## 3. Dependensi Aktif (`app/build.gradle.kts`)

### 3.1 Inti Android, Kotlin & Asinkron
| Library (`group:artifact`) | Versi | Alasan Penggunaan |
| :--- | :--- | :--- |
| `androidx.core:core-ktx` | `1.18.0` | Ekstensi Kotlin AndroidX, WindowCompat, Notifikasi |
| `org.jetbrains.kotlin` (toolchain) | `2.2.10` | Bahasa pemrograman utama |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | `1.10.2` | Primitif Flow, StateFlow, async/await |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.10.2` | `Dispatchers.Main` & integrasi lifecycle Android |
| `androidx.lifecycle:lifecycle-runtime-ktx` | `2.8.7` | Scope coroutine terikat lifecycle |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | `2.8.7` | Manajemen `AmanahLedgerViewModel` |
| `androidx.lifecycle:lifecycle-runtime-compose` | `2.8.7` | `collectAsStateWithLifecycle()` hemat resource |

### 3.2 UI, Jetpack Compose, Navigasi & Desain
| Library (`group:artifact`) | Versi | Alasan Penggunaan |
| :--- | :--- | :--- |
| `androidx.compose:compose-bom` | `2024.09.00` | Bill of Materials untuk keselarasan versi artefak Compose |
| `androidx.compose.ui:ui` | via BOM | Pondasi layout, modifier, semantics, `testTag` |
| `androidx.compose.ui:ui-graphics` | via BOM | `Canvas`, `Brush`, `graphicsLayer` (Radar, SLI Meter, Chart) |
| `androidx.compose.ui:ui-tooling-preview` | via BOM | Preview desain Composable |
| `androidx.compose.material3:material3` | via BOM | Komponen & token warna Material Design 3 |
| `androidx.compose.material:material-icons-core` | via BOM | Ikon standar Material |
| `androidx.compose.material:material-icons-extended` | via BOM | Ikon tambahan (`VerifiedUser`, dll.) |
| `androidx.activity:activity-compose` | `1.10.1` | `enableEdgeToEdge()`, `setContent`, `BackHandler` |
| `androidx.navigation:navigation-compose` | `2.8.9` | `NavHost`, backstack, dan transisi tab animatif |
| `io.coil-kt:coil-compose` | `2.7.0` | Pemuatan gambar lampiran struk/kuitansi |

### 3.3 Persistensi Lokal, Background & Widget
| Library (`group:artifact`) | Versi | Alasan Penggunaan |
| :--- | :--- | :--- |
| `androidx.room:room-runtime` | `2.7.0` | Basis data SQLite lokal (`AmanahDatabase`, v10, 15 tabel) |
| `androidx.room:room-ktx` | `2.7.0` | Dukungan `suspend` & `Flow` + `@Transaction` |
| `androidx.room:room-compiler` (KSP) | `2.7.0` | Pembuatan kode DAO & skema Room saat kompilasi |
| `androidx.datastore:datastore-preferences` | `1.1.7` | Penyimpanan key-value pengaturan & preferensi |
| `androidx.work:work-runtime-ktx` | `2.10.0` | Penjadwalan hemat daya (`AmanahReminderWorker`, `InfaqVaultReminderWorker`) |
| `androidx.glance:glance-appwidget` | `1.1.1` | App Widget beranda berbasis deklaratif Glance |
| `androidx.glance:glance-material3` | `1.1.1` | Token tema Material 3 pada widget |

### 3.4 Keamanan, Autentikasi & Cloud (Firebase)
| Library (`group:artifact`) | Versi | Alasan Penggunaan |
| :--- | :--- | :--- |
| `androidx.biometric:biometric` | `1.2.0-alpha05` | Autentikasi sidik jari / wajah (`BiometricPrompt`) |
| `com.google.firebase:firebase-bom` | `34.17.0` | Penyelaras versi seluruh SDK Firebase |
| `com.google.firebase:firebase-firestore` | via BOM | Sinkronisasi & cadangan cloud terstruktur |
| `com.google.firebase:firebase-auth` | via BOM | Autentikasi akun untuk sinkronisasi & reset PIN |
| `com.google.firebase:firebase-appcheck-recaptcha` | via BOM | Proteksi App Check produksi |
| `com.google.firebase:firebase-appcheck-debug` | via BOM | Provider debug App Check lokal |
| `androidx.credentials:credentials` | `1.5.0` | Jetpack Credential Manager |
| `androidx.credentials:credentials-play-services-auth` | `1.5.0` | Integrasi Google Play Services untuk Credential Manager |
| `com.google.android.libraries.identity.googleid:googleid` | `1.1.1` | Token identitas Google Sign-In |

### 3.5 Jaringan & Serialisasi JSON
| Library (`group:artifact`) | Versi | Alasan Penggunaan |
| :--- | :--- | :--- |
| `com.squareup.retrofit2:retrofit` | `2.12.0` | Klien HTTP deklaratif |
| `com.squareup.retrofit2:converter-moshi` | `2.12.0` | Adapter Moshi untuk Retrofit |
| `com.squareup.okhttp3:okhttp` | `4.10.0` | Transport HTTP & manajemen koneksi |
| `com.squareup.moshi:moshi-kotlin` | `1.15.2` | Serialisasi JSON aman Kotlin (mis. `ZakatReserveAutoConfig`) |

### 3.6 ML On-Device (OCR Struk Belanja)
| Library (`group:artifact`) | Versi | Alasan Penggunaan |
| :--- | :--- | :--- |
| `com.google.mlkit:text-recognition` | `16.0.1` | Pemindaian teks struk belanja on-device (`ReceiptOcrParser`) melalui Android Photo Picker |

---

## 4. Dependensi Opsional / Dinonaktifkan (Dikomentari)

Tercatat di `gradle/libs.versions.toml` namun sengaja dikomentari di `app/build.gradle.kts` untuk efisiensi ukuran APK:

| Library | Versi | Catatan |
| :--- | :--- | :--- |
| `com.google.accompanist:accompanist-permissions` | `0.37.3` | Dikomentari (menggunakan `ActivityResultContracts`) |
| `androidx.camera:camera-{core,camera2,lifecycle,view}` | `1.5.0` | Dikomentari (lampiran nota memakai Photo Picker) |
| `com.google.firebase:firebase-ai` | via BOM `34.17.0` | Dikomentari |
| `com.squareup.moshi:moshi-kotlin-codegen` (KSP) | `1.15.2` | Dikomentari (saat ini memakai `KotlinJsonAdapterFactory`) |
| `com.squareup.okhttp3:logging-interceptor` | `4.10.0` | Ada di version catalog, tidak aktif di `app/build.gradle.kts` |
| `com.google.android.gms:play-services-location` | `21.3.0` | Ada di version catalog, tidak aktif di `app/build.gradle.kts` |

---

## 5. Dependensi Pengujian (`testImplementation`, `androidTestImplementation`, `debugImplementation`)

| Scope | Library | Versi | Fungsi |
| :--- | :--- | :--- | :--- |
| `testImplementation` | `junit:junit` | `4.13.2` | Framework unit test JVM |
| `testImplementation` | `org.jetbrains.kotlinx:kotlinx-coroutines-test` | `1.10.2` | Pengujian coroutine & `Flow` deterministik |
| `testImplementation` | `androidx.test:core` | `1.6.1` | Utilitas konteks uji Android |
| `testImplementation` | `androidx.test.ext:junit` | `1.3.0` | Runner/extension JUnit AndroidX |
| `testImplementation` | `androidx.compose.ui:ui-test-junit4` | via BOM | Pengujian semantik Composable |
| `testImplementation` | `org.robolectric:robolectric` | `4.16.1` | Simulasi runtime Android di JVM lokal |
| `testImplementation` | `io.github.takahirom.roborazzi:roborazzi` | `1.59.0` | Core screenshot comparison |
| `testImplementation` | `io.github.takahirom.roborazzi:roborazzi-compose` | `1.59.0` | Capture screenshot Composable |
| `testImplementation` | `io.github.takahirom.roborazzi:roborazzi-junit-rule` | `1.59.0` | Integrasi JUnit Rule Roborazzi |
| `androidTestImplementation` | `androidx.test.espresso:espresso-core` | `3.7.0` | Dependensi template UI test |
| `androidTestImplementation` | `androidx.test:runner` | `1.6.2` | Runner AndroidJUnitRunner |
| `debugImplementation` | `androidx.compose.ui:ui-tooling` | via BOM | Inspector UI Compose debug |
| `debugImplementation` | `androidx.compose.ui:ui-test-manifest` | via BOM | Activity host uji debug |
