# 🕌 Infaqan Syariah — Amanah Ledger

![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF.svg?logo=kotlin)
![AGP](https://img.shields.io/badge/AGP-9.1.1-3DDC84.svg?logo=android)
![Compose BOM](https://img.shields.io/badge/Compose%20BOM-2024.09.00-4285F4.svg?logo=jetpackcompose)
![Room](https://img.shields.io/badge/Room-2.7.0%20(v10)-4CAF50.svg?logo=sqlite)
![Firebase BOM](https://img.shields.io/badge/Firebase%20BOM-34.17.0-FFCA28.svg?logo=firebase)
![SDK](https://img.shields.io/badge/SDK-min%2024%20%7C%20target%2036-00C853.svg?logo=android)

Aplikasi Android **offline-first** berbasis **Kotlin + Jetpack Compose + Material Design 3** untuk pengelolaan keuangan pribadi syariah dengan pembukuan **Double-Entry (Debit = Kredit)**, pemisahan **Virtual Infaq Vault**, **Modul Nisab & Rekening Khusus Zakat Wajib/Maal Otomatis**, kalkulator **Faraidh**, audit **Tathhir (Fatwa DSN-MUI No. 123/2018)**, serta dukungan **7 mode tema** (termasuk *Protokol Taktis Cyber & Clean Lab*) dan **Mode Ringkas / Mode Lengkap**.

> Versi rilis manifes saat ini: **`2.8.0` (`versionCode 20800`)** dari `app/src/main/assets/release_notes.json` (ditingkatkan otomatis via **Git Conventional Commits** di `app/build.gradle.kts`).

---

## 📚 Indeks Dokumentasi Lengkap

| Dokumen | Isi Utama |
| :--- | :--- |
| [`docs/ARCHITECTURE_DIAGRAMS.md`](docs/ARCHITECTURE_DIAGRAMS.md) | 9 diagram **Mermaid** rinci: Clean Architecture/MVVM, Jurnal Double-Entry & Infaq Vault, Rekening Zakat Wajib Otomatis, Navigasi & Animasi Tab, ER Room v10 (15 tabel), Enkripsi AES-256-GCM & Sync Firestore, WorkManager/Glance/ShakeDetector, Pipeline 7 Tema, dan SemVer Otomatis. |
| [`docs/TECH_STACK_VERSIONS.md`](docs/TECH_STACK_VERSIONS.md) | Rincian eksak seluruh plugin, SDK, konfigurasi build, library aktif, library opsional (dikomentari), dan dependensi pengujian langsung dari `gradle/libs.versions.toml` & `app/build.gradle.kts`. |
| [`docs/FILES_REFERENCE.md`](docs/FILES_REFERENCE.md) | Panduan berkas demi berkas (*file-by-file*) untuk seluruh modul `core/`, `navigation/`, `presentation/`, `ui/`, `assets/`, Gradle, dan `test/`. |

---

## ✨ Kapabilitas Utama

### 1. Akuntansi Syariah Double-Entry & Multi-Dompet
- Skema Room SQLite **versi 10** dengan **15 entitas**, mencakup tabel jurnal ternormalisasi (`accounts`, `transactions`, `entries`) serta model domain (`journal_entries`, `wallets`, `ibadah_goals`, `qardh_records`, `budget_allocations`, `sedekah_subuh_state`, `app_settings`, `custom_rulings`, `recurring_transactions`, `infaq_rules`, `infaq_distributions`, `rezeki_non_tunai`).
- Setiap mutasi dijaga seimbang (`totalDebit == totalCredit`), termasuk rekening khusus Zakat Wajib (`acc_zakat_reserve`, kode `107`) dan dana syubhat (`acc_syubhat`).
- **Virtual Infaq Vault**, **Round-Up Belanja**, **Rezeki Non-Tunai**, **Transaksi Rutin**, dan **Arsip Bukti Struk** berbasis Android Photo Picker (tanpa izin penyimpanan luas).

### 2. Modul Nisab Otomatis & Rekening Khusus Zakat Wajib/Maal
- Rute khusus: **`AmanahRoutes.ZAKAT_MAAL_ACCOUNT`** (`zakat_maal_account`), dapat diakses dari **Mode Ringkas maupun Mode Lengkap** (Drawer, Pusat Zakat, Haul & Nisab, dan Pengaturan).
- Mesin murni JVM `ZakatMaalAccountEngine`:
  - Mendukung 3 standar Nisab otomatis: **Emas 85g**, **Perak 595g**, dan **Ambang Terendah (Emas/Perak — *Ihtiyath*)**.
  - Menghitung kekayaan kena zakat bersih (*net zakatable wealth*) dari saldo dompet, tabungan ibadah, emas fisik, dan piutang Qardh dikurangi hutang jangka pendek.
  - **Anti-Zakat Ganda**: Saldo di dompet bertipe `WalletType.ZAKAT_MANDATORY` / `acc_zakat_reserve` serta dompet bertanda `EXCLUDED_EARMARKED` otomatis dikecualikan dari objek zakat.
  - **Auto-Provision Toggle + Konfirmasi Satu Ketuk**: Saat fitur *auto-provision* aktif, setiap pemasukan memicu pencadangan jurnal `TRANSFER` seimbang ke rekening zakat wajib sesuai tarif (default `2.5%`). Penyaluran 8 Asnaf mengurangi cadangan secara atomik.
  - Terintegrasi penuh ke `BackupEngine` & `FirestoreSyncEngine` via `zakatReserveAutoConfigJson` (serialisasi **Moshi**).

### 3. Radar Taktis Dinamis, Proyeksi Haul & Audit SLI
- **Radar Dinamis**: Filter kategori transaksi (*Semua, Infaq, Zakat, Operasional, Tabungan*) dengan fitur *Tap-to-Inspect* dan audit penyimpangan anggaran (*Israf*).
- **Liquidity Signal Meter (16 Segmen)**: Bergerak real-time mengikuti rasio SLI dan ketahanan kas likuid.
- **ShariahProjectionEngine**: Memproyeksikan saldo saat Haul 354 hari terpenuhi serta kebutuhan dana darurat 3, 6, dan 12 bulan.
- **Analisis & Laporan PDF/CSV**: Kustomisasi default isi laporan PDF melalui `PdfEditorialConfig`, termasuk Laporan Zakat Maal/Fitrah & Ekspor BAZNAS Tahunan.

### 4. Animasi Transisi Tab & Aksesibilitas UI
- `AmanahNavHost` menggunakan transisi directional horizontal slide + `fadeIn`/`fadeOut` + subtle `scaleIn`/`scaleOut` dengan kurva `CubicBezierEasing(0.22f, 1f, 0.36f, 1f)` saat berpindah antar tab utama (`DASHBOARD`, `LEDGER`, `MULTI_WALLET`, `CENTRAL_SETTINGS`).
- Kedua bilah navigasi bawah memiliki animasi sinkron:
  - **Material 3 `NavigationBar`**: Skala ikon membal halus (`animateFloatAsState` dengan spring) via `graphicsLayer`.
  - **`TacticalCommsBottomBar`**: Lebar indikator LED (`4.dp -> 22.dp` via `animateDpAsState`), warna (`animateColorAsState`), dan skala ikon (`animateFloatAsState`).
- **7 Mode Tema**: `FOLLOW_SYSTEM`, `TACTICAL_CYBER`, `TACTICAL_LIGHT`, `ELEGANT_DARK`, `LIGHT_MODE`, `HIGH_CONTRAST_LIGHT`, dan `HIGH_CONTRAST_DARK`.
- **Target Sentuh >= 48dp**, sensor privasi saldo, *boot lock* & kunci PIN/Biometrik, *FLAG_SECURE* opsional, dan proteksi draf input anti-hilang (*anti-swipe-down loss*).

---

## 🏗️ Ringkasan Arsitektur (Mermaid)

```mermaid
flowchart LR
    UI["Jetpack Compose UI\n(31 Rute + 4 Glance Widget)"] -->|Actions / Events| VM["AmanahLedgerViewModel\n& State Operations"]
    VM -->|StateFlow + Lifecycle| UI
    VM --> REPO["AmanahRepository"]
    VM --> ENGINES["Pure Domain Engines\n(ZakatMaalAccount, Faraidh,\nShariahProjection, DoubleEntry,\nInfaqRule, HijriCalendar)"]
    REPO --> ROOM[("Room SQLite v10\n15 Entities")]
    REPO --> DS[("DataStore Preferences 1.1.7")]
    REPO --> CRYPTO["AmanahCryptoEngine\n(AES-256-GCM Keystore)"]
    REPO --> SYNC["FirestoreSyncEngine\n& BackupEngine (SHA-256)"]
    WORK["WorkManager 2.10.0\n(Amanah & InfaqVault Workers)"] --> ROOM
    WORK --> WIDGET["Glance AppWidgets 1.1.1"]
```

Diagram alur lengkap tersedia di [`docs/ARCHITECTURE_DIAGRAMS.md`](docs/ARCHITECTURE_DIAGRAMS.md).

---

## 🧰 Ringkasan Teknologi & Versi Eksak

| Kategori | Teknologi | Versi |
| :--- | :--- | :--- |
| Build & Bahasa | AGP / Kotlin / Compose Compiler / KSP | `9.1.1` / `2.2.10` / `2.2.10` / `2.2.10-2.0.2` |
| Target SDK | `minSdk` / `targetSdk` / `compileSdk` / Java | `24` / `36` / `36 (minor 1)` / `Java 11` |
| UI & Navigasi | Compose BOM / Navigation Compose / Activity Compose | `2024.09.00` / `2.8.9` / `1.10.1` |
| Persistensi | Room (`runtime`, `ktx`, `compiler`) / DataStore Preferences | `2.7.0` / `1.1.7` |
| Asinkron & Sistem | Coroutines / WorkManager / Glance / Biometric | `1.10.2` / `2.10.0` / `1.1.1` / `1.2.0-alpha05` |
| Cloud & Auth | Firebase BOM / Credential Manager / GoogleID | `34.17.0` / `1.5.0` / `1.1.1` |
| Jaringan & JSON | Retrofit / Converter Moshi / OkHttp / Moshi Kotlin / Coil | `2.12.0` / `2.12.0` / `4.10.0` / `1.15.2` / `2.7.0` |
| Pengujian | JUnit / Coroutines Test / Robolectric / Roborazzi | `4.13.2` / `1.10.2` / `4.16.1` / `1.59.0` |

Lihat tabel lengkap beserta status aktif/opsional di [`docs/TECH_STACK_VERSIONS.md`](docs/TECH_STACK_VERSIONS.md).

---

## 🚀 Perintah Build & Pengujian

```bash
# Kompilasi debug APK
./gradlew :app:assembleDebug

# Jalankan unit test murni JVM (cepat & offline-friendly)
./gradlew :app:testDebugUnitTest \
  --tests "com.example.ZakatMaalAccountAndNavTest" \
  --tests "com.example.PdfDefaultContentConfigTest" \
  --tests "com.example.ShariahProjectionEngineTest" \
  --tests "com.example.TacticalLiquidityMeterTest" \
  --tests "com.example.TacticalRadarFilterTest" \
  --tests "com.example.HomeWidgetsLogicTest" \
  --tests "com.example.VaultCarryOverAndMultiplierTest"
```

---

## 📜 Landasan Syariah

- **AAOIFI**: Standar pembukuan ganda (*Double-Entry Bookkeeping*) untuk aset, liabilitas, kasab halal, dan beban.
- **Fatwa DSN-MUI No. 123/DSN-MUI/XI/2018**: Isolasi dan pembersihan dana non-halal (*tathhir*) via `acc_syubhat`.
- **Fatwa MUI No. 3 Tahun 2003 & QS. At-Taubah: 34, 60, 103**: Nisab 85g emas / 595g perak, tarif 2.5% qamariyah (2.577% syamsiyah), serta penyaluran 8 Asnaf.
- **QS. An-Nisa: 11, 12, 176 & KHI Buku II**: Kalkulator Faraidh (Ashabul Furudh, Ashabah, Hijab, Awal, Radd).