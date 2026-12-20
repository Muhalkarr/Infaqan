# Referensi File & Modul — Infaqan Syariah / Amanah Ledger

Panduan ini memetakan seluruh berkas kode sumber, konfigurasi, aset, dan pengujian berdasarkan struktur aktual di repositori.

---

## 1. Root, Gradle & Konfigurasi Firebase

| File | Peran |
| :--- | :--- |
| `build.gradle.kts` / `settings.gradle.kts` | Konfigurasi root Gradle & repositori |
| `gradle/libs.versions.toml` | Version catalog terpusat seluruh library & plugin |
| `app/build.gradle.kts` | Build config modul `:app`, SDK, signing, dan resolved SemVer otomatis |
| `app/src/main/assets/release_notes.json` | Sumber tunggal (`baseVersion: 2.16.0`) untuk riwayat rilis & changelog |
| `metadata.json` | Metadata platform (nama & deskripsi proyek) |
| `firebase.json` / `firebase-blueprint.json` / `firestore.rules` / `firestore.test.js` | Konfigurasi & aturan keamanan Cloud Firestore (termasuk koleksi Kas Keluarga, anggaran bulanan & peran hanya baca) |

---

## 2. Entry Point & Navigasi (`com.example`)

| File | Peran |
| :--- | :--- |
| `MainActivity.kt` | Host `FragmentActivity`, `enableEdgeToEdge()`, `ShakeDetector`, inisialisasi Firebase, `FLAG_SECURE`, intent shortcut (`NAVIGATE_TO`), `navigateToMainTab(...)`, dan `NavigationBar` M3 animatif |
| `Screen.kt` | Enum seluruh layar aplikasi (termasuk `ZAKAT_MAAL_ACCOUNT` & `IBADAH_OBLIGATIONS`) & pemetaan dua arah rute |
| `navigation/AmanahNavigation.kt` | `AmanahRoutes`, `MAIN_TAB_ROUTES`, `tabTransitionDirection(...)`, `AmanahNavHost` dengan transisi slide+fade+scale directional tab (32 rute) |

---

## 3. Core Layer (`app/src/main/java/com/example/core/`)

### Akuntansi, Wallet & Analitik
- `accounting/CurrencyPrecisionUtils.kt` — Utilitas presisi pembulatan nominal mata uang.
- `accounting/DoubleEntryEngine.kt` — Pembentukan dan validasi keseimbangan jurnal (`Debit == Kredit`).
- `accounting/BankCsvImportEngine.kt` — Parsing mutasi bank CSV/SAF & konversi massal ke jurnal double-entry.
- `accounting/ExpenseCategoryPreset.kt` — Preset kategori beban dan akun operasional.
- `wallet/WalletModels.kt` — Model `WalletAccount` & `WalletType` (termasuk `ZAKAT_MANDATORY`).
- `wallet/WalletCurrencyRegistry.kt` — Konfigurasi mata uang & kurs konversi IDR per dompet (`USD`, `SAR`, `MYR`, `SGD`, dll.).
- `analytics/FinancialTraceabilityEngine.kt` — Penelusuran kondisi keuangan & asal saldo.
- `analytics/HijriMonthComparisonEngine.kt` — Analisis komparatif bulan-ke-bulan (MoM) kalender Hijriyah.
- `analytics/ShariahProjectionEngine.kt` — Proyeksi saldo Haul 354 hari, Zakat Maal, & ketahanan dana darurat 3/6/12 bulan.
- **`analytics/ShariahScenarioSimulatorEngine.kt`** — Simulator "What-If" arus kas bulanan, efisiensi belanja, & sensitivitas harga emas terhadap Nisab & Zakat.
- `audit/ShariahComplianceAuditEngine.kt` — Audit kepatuhan syariah mutasi kas & deteksi *tathhir*.
- `audit/TrialBalanceReconciliationEngine.kt` — Mesin rekonsiliasi neraca saldo *double-entry* (Debit vs Kredit) & deteksi anomali saldo likuid multi-dompet.

### Zakat, Infaq, Ibadah & Fikih
- `zakat/ZakatModels.kt` — Model Zakat Maal, Fitrah, Profesi, Perniagaan, dan Rikaz.
- `zakat/ZakatCommodityModels.kt` — Model Zakat Komoditas (Perak, Pertanian/Zira'ah, Peternakan/An'am, Tambang/Ma'din, Mustaghallat) & `CommodityHistoryEntry` dengan audit Nisab.
- `zakat/ZakatMaalAccountEngine.kt` — Mesin otomatis Nisab (`GOLD_85G`/`SILVER_595G`/`LOWER_OF_GOLD_SILVER`), klasifikasi peran dompet bebas zakat ganda, `ZakatReserveAutoConfig` (Moshi), kalkulasi auto-provision, shortfall/surplus, dan saran tabung bulanan.
- `zakat/HaulAndHijriAlertEngine.kt` — Evaluator proaktif hitung mundur Haul Zakat Maal, kekurangan rekening khusus, bulan Hijriyah lalu yang belum lunas, serta momentum kalender Hijriyah.
- `infaq/HijriVaultMonthTracker.kt` — Isolasi ember (bucket) bulan Hijriyah Virtual Infaq Vault dengan tag `[Periode Vault: B/T]`.
- `infaq/InfaqRuleEngine.kt` — Evaluasi aturan infaq otomatis (persentase & round-up belanja).
- `infaq/InfaqSliAnalysis.kt` — Perhitungan rasio SLI & komponen pembentuk infaq.
- `infaq/InfaqDistributionRecord.kt` — Rekam penyaluran infaq ke 8 Asnaf.
- `infaq/InfaqNotificationConfig.kt` — Konfigurasi pengingat Infaq Vault.
- `infaq/SedekahSubuhStreakEngine.kt` — Kalkulasi streak harian & pencapaian Sedekah Subuh.
- `faraidh/FaraidhEngine.kt` — Kalkulator waris Islam (Ashabul Furudh, Ashabah, Hijab, Awal, Radd).
- `gold/GoldPriceManager.kt` — Pemantauan dan pembaruan harga emas referensi.
- `calendar/HijriCalendarEngine.kt` — Konversi & offset kalender Hijriyah-Masehi.
- `ibadah/IbadahModels.kt` — Model target tabungan ibadah (Qurban, Umrah, Haji, Wakaf).
- **`ibadah/IbadahObligationsEngine.kt`** — Kalkulator Fidyah, Kafarat, Wakaf Tunai Produktif, & Planner Qurban 1/7 Sapi.
- `qardh/QardhModels.kt` — Model hutang/piutang Qardh beserta termin pelunasan.
- `rezeki/RezekiNonTunai.kt` — Entitas, DAO, dan model pencatatan rezeki non-tunai.
- `directory/AmilDirectoryModels.kt` — Data direktori lembaga amil zakat.
- `shariah/ShariahDefaultRulings.kt` / `ShariahRulesModels.kt` — Kaidah & parameter syariah yang dapat dikustomisasi.
- `grounding/CustomRulingRepository.kt` / `GeminiFatwaRagService.kt` — Repositori dalil/kaidah kustom & layanan grounding fikih.
- `grounding/QuranFinanceModels.kt` / `QuranVersesZakatInfaq.kt` / `QuranVersesRibaAndDebt.kt` / `QuranVersesTradeAndBalance.kt` / `QuranVersesAmanahAndEthics.kt` — Dataset primer 38 rangkaian ayat Al-Qur'an keuangan lengkap (tanpa singkatan), *Asbabun Nuzul*, tafsir, & sumber pelengkap.
- `grounding/HadithFinanceModels.kt` / `HadithZakatAndInfaq.kt` / `HadithRibaAndTrade.kt` / `HadithAmanahAndEthics.kt` — Dataset primer 30 Hadits Shahih muamalah lengkap dengan matan Arab, rantai sanad, *Asbabul Wurud*, syarah ulama, & takhrij.
- `grounding/QawaidAndIjmaDatabase.kt` — Dataset 16 kaidah *Qawa'id Fiqhiyyah* & *Ijma'* ulama muamalah beserta contoh aplikasi modern.
- **`grounding/FinancialInsightsDatabase.kt`** — Ekspansi 14 fatwa/aturan kontemporer, 14 pustaka literasi/regulasi, & 22 istilah glosarium finansial syariah.
- `grounding/FiqhBookmarkStore.kt` — Persistensi penanda (*bookmark*) dan catatan kajian pribadi lintas Al-Qur'an, Hadits, Qawa'id, & Glosarium.
- **`grounding/FiqhQuizEngine.kt`** — Pembangkit Kartu Hafalan (*Flashcards*) & Kuis Penguasaan Fiqih Muamalah 20 soal.
- **`grounding/FiqhQuizProgressStore.kt`** — Penyimpanan riwayat sesi kuis, skor terbaik, *streak* harian, & penguasaan per kategori dalil.
- **`grounding/FatwaHistoryStore.kt`** — Persistensi lokal riwayat konsultasi Fatwa AI untuk dibaca ulang secara offline.
- **`grounding/StudyTtsPlayer.kt`** — Utilitas `TextToSpeech` Bahasa Indonesia (`id-ID`) untuk mode belajar Flashcard Kuis & Fatwa AI.

### Database, Repositori, State & Preferensi
- `database/AmanahDatabase.kt` — Database Room v10 (15 entitas) dan migrasi skema.
- `database/AmanahEntities.kt` — 12 entitas domain utama.
- `database/DoubleEntryLedgerSchema.kt` — 3 entitas double-entry (`accounts`, `transactions`, `entries`), `defaultChartOfAccounts()` (termasuk `acc_zakat_reserve` kode `107`), mapper, dan proyeksi trial balance.
- `database/AmanahDaos.kt` / `DoubleEntryLedgerDao.kt` — Antarmuka kueri SQL/Room & `Flow`.
- `database/AmanahDummyDataGenerator.kt` — Generator data simulasi awal opsional.
- `repository/AmanahRepository.kt` — Lapisan perantara tunggal antara DAO, DataStore, dan ViewModel.
- `datastore/DataStoreManager.kt` — Persistensi preferensi ringan berbasis DataStore Preferences.
- `state/AmanahLedgerViewModel.kt` — ViewModel pusat & delegasi aksi UI.
- `state/AmanahLedgerUiState.kt` — State immutable (termasuk `zakatReserveAutoConfig` & lazy `zakatMaalAutoSummary`).
- `state/LedgerDataInitializer.kt` — Inisialisasi akun default (termasuk `acc_zakat_reserve`) & pembacaan konfigurasi awal.
- `state/LedgerJournalOperations.kt` — Mutasi pemasukan/pengeluaran/transfer (termasuk auto-provision jurnal `TRANSFER` ke rekening zakat wajib).
- `state/InfaqZakatVaultOperations.kt` — Operasi Infaq Vault, Zakat, & manajemen rekening Zakat Wajib/Maal.
- `state/WalletGoalQardhOperations.kt` — Operasi dompet, target ibadah, & Qardh.
- `state/BackupSyncAuthOperations.kt` — Operasi backup/restore, Google Sign-In, & snapshot preferensi (termasuk `zakatReserveAutoConfigJson`).
- `state/ThemeSecuritySettingsOperations.kt` — Operasi tema, skala UI, mode tampilan, & keamanan PIN/biometrik.
- `state/ZakatStateSerializer.kt` — Serialisasi state zakat.
- `state/AppStateNotifier.kt` — Pengiriman event toast/snackbar/sheet satu kali.

### Keamanan, Backup, Sync, Report & Infrastruktur
- `security/AmanahCryptoEngine.kt` — Enkripsi perangkat keras AES-256-GCM via `AndroidKeyStore`.
- `security/BiometricAuthHelper.kt` — Integrasi `BiometricPrompt`.
- `security/SecurityModels.kt` — Konfigurasi keamanan PIN, lockout, & masking saldo.
- `auth/AmanahAuthManager.kt` / `FirebaseSafeInitializer.kt` — Credential Manager Google Sign-In & inisialisasi aman Firebase.
- `backup/BackupEngine.kt` — Ekspor/impor backup JSON terenkripsi + SHA-256 checksum (`BackupPreferencesSnapshot`).
- **`backup/BackupDiffAnalyzer.kt`** — Penganalisis perbandingan visual (ditambah, diperbarui, dihapus, selisih kurs) sebelum eksekusi restore.
- `sync/FirestoreSyncEngine.kt` — Sinkronisasi unggah/unduh cloud per UID pengguna & pemulihan bertahap.
- **`sync/FamilyLedgerManager.kt`** — Pengelola Kas Keluarga bersama lintas anggota via kode undangan Cloud Firestore, anggaran bulanan bersama, kontribusi anggota, & peran hanya baca.
- **`sync/FamilyLedgerExporter.kt`** — Generator ekspor laporan A4 PDF & CSV lengkap khusus Buku Kas Keluarga.
- **`sync/FamilyInviteQrRenderer.kt`** — Encoder QR Code murni Kotlin ISO/IEC 18004 (Version 1–4, ECC L) & kartu undangan PNG 900×1120.
- **`sync/FamilyInviteQrDecoder.kt`** — Dekoder QR Code ISO/IEC 18004 murni Kotlin (kamera/Photo Picker) dengan fallback OCR ML Kit untuk bergabung otomatis ke Kas Keluarga.
- `report/FinancialPdfGenerator.kt` / `AllInOneMasterPdfGenerator.kt` / `AnnualBaznasZakatPdfGenerator.kt` / `PdfSectionWriters.kt` / `PdfDateRange.kt` / `PdfEditorialConfig.kt` / `DocumentExporter.kt` — Pipeline cetak laporan PDF/CSV terintegrasi Valas, Kewajiban Ibadah, & tanggal Hijriyah.
- `receipt/ReceiptModels.kt` / `ReceiptImageStorage.kt` / `ReceiptStorageCleaner.kt` / **`ReceiptOcrParser.kt`** — Penyimpanan nota/struk internal & ekstraksi teks struk otomatis via ML Kit.
- `budget/BudgetAllocation.kt` / `BudgetOptimizerEngine.kt` — Alokasi & optimasi batas anggaran anti-*israf*.
- `scheduler/RecurringTransaction.kt` — Penjadwalan transaksi rutin otomatis.
- `worker/AmanahReminderWorker.kt` / `InfaqVaultReminderWorker.kt` / **`MarketAndApprovalSyncWorker.kt`** — Background worker hemat baterai (`WorkManager`) termasuk sinkron harian emas XAU/IDR, kurs valas (`autoSyncFxDaily`), & alert persetujuan Kas Keluarga.
- `notification/AmanahNotificationConfig.kt` / `NotificationEvaluator.kt` — Evaluator kondisi & kanal notifikasi.
- `sensor/ShakeDetector.kt` — Detektor goyangan akselerometer untuk membuka Pusat Masukan.
- `feature/AppFeatureVisibilityConfig.kt` — Pengaturan visibilitas 25 fitur (14 Syariah termasuk `showZakatMaalAccount`, Planning, Operasional).
- `changelog/ChangelogData.kt` / `version/VersioningStrategy.kt` — Pembaca `release_notes.json` & strategi SemVer.
- `feedback/UserFeedback.kt` — Model masukan pengguna.
- `debug/AppDebugLogger.kt` / `GlobalCrashHandler.kt` — Log diagnostik navigasi/aksi & penangkap crash global.
- `ui/AmanahHapticEngine.kt` — Umpan balik getaran taktil.
- `util/AmanahFormatters.kt` / `MonetaryPrecision.kt` / `MonetaryPrecisionHelper.kt` — Formatter Rupiah & presisi angka.

---

## 4. Presentation Layer (`app/src/main/java/com/example/presentation/`)

### Komponen Reusable (`components/`)
`AmanahNumpad.kt`, `AppNavigationDrawer.kt` (menampilkan `ZAKAT_MAAL_ACCOUNT`, `IBADAH_OBLIGATIONS`, `HAUL_NISAB`, & `ISLAMIC_GROUNDING` di Mode Ringkas & Lengkap), **`BackupDiffPreviewDialog.kt`**, `BudgetAllocationHealthChart.kt`, `BudgetCategoryAllocationChart.kt`, `CashflowBreakdownDetailCard.kt`, `ComprehensiveSliAnalysisCard.kt`, **`CsvImportPreviewDialog.kt`**, `DalilCrossLinkDialog.kt`, `DashboardRezekiNonTunaiWidget.kt`, `DualCalendarCard.kt`, `EditRezekiDialog.kt`, `ExperimentalNoticeBanner.kt`, `FeedbackAndChangelogSheet.kt`, `FinancialConditionTraceCard.kt`, **`GlobalSearchDialog.kt`**, `HaulAndCashflowProjectionCard.kt`, **`HaulAndHijriAlertBanner.kt`**, **`HijriMonthComparisonCard.kt`**, **`HijriPeriodIsolationSelector.kt`**, `HijriRadialHeatmap.kt`, `InfaqVaultReminderCard.kt`, `PdfDateRangeSelector.kt`, **`QuickLogVoiceAndTemplatesBar.kt`**, `RezekiNonTunaiFormSection.kt`, `SankeyFlowDiagram.kt`, **`ShareDalilCardButton.kt`**, **`ShariahScenarioSimulatorCard.kt`**, `ShimmerEffects.kt`, `SpendingTrendLineChart.kt`, `TacticalBootLockSequence.kt`, `TrialBalanceReconciliationDialog.kt`, `TunaikanInfaqSyukurDialog.kt`, **`UnifiedFiqhBookmarksSheet.kt`**, `UnsavedInputDiscardDialog.kt`, `VaultContributorsBreakdown.kt`.

### Layar Utama & Sub-Fitur (`screens/`)
- **Utama & Taktis**: `DashboardScreen.kt`, `dashboard/DashboardHeaderAndModes.kt`, `dashboard/DashboardJournalSection.kt`, `dashboard/DashboardWidgets.kt`, `dashboard/ThemeSwitcherDialog.kt`, `tactical/TacticalCyberDashboardLayout.kt`, `tactical/TacticalLiquidityMeter.kt`, `tactical/TacticalRadarInspectSheet.kt`, `tactical/TacticalRadarModels.kt`.
- **Zakat, Infaq & Syariah**: `ZakatHubScreen.kt`, `ZakatMaalAccountScreen.kt`, `ZakatMaalAccountDialogs.kt`, `ZakatCommoditiesModule.kt`, `ZakatProfesiRikazModule.kt`, `ZakatReportScreen.kt`, `ZakatReportSections.kt`, `HaulNisabScreen.kt`, `GoldNisabTrackerScreen.kt`, `BusinessZakatCalculatorScreen.kt`, `DisburseInfaqDialog.kt`, `InfaqRulesScreen.kt`, `SedekahSubuhScreen.kt`, `VaultDistributionHistoryScreen.kt`, `ShariahComplianceAuditScreen.kt`, `ShariahRulesCustomizationScreen.kt`, `IslamicKnowledgeGroundingScreen.kt` (9 tab + two-pane tablet), **`grounding/FatwaEncyclopediaTab.kt`**, `IslamicGroundingComponents.kt`, **`QuranFinanceVersesTab.kt`**, **`HadithFinanceTab.kt`**, **`QawaidFiqhiyyahTab.kt`**, **`FinancialInsightsGlossaryTab.kt`**, **`FiqhQuizTab.kt`**, **`IbadahObligationsScreen.kt`**, `FaraidhScreen.kt`, `AmilDirectoryScreen.kt`.
- **Transaksi, Dompet & Perencanaan**: `AddTransactionScreen.kt`, **`addtransaction/AddTransactionDialogs.kt`**, `MultiWalletScreen.kt`, `MonthlyReportScreen.kt`, `AnalyticsScreen.kt`, `BudgetAllocationScreen.kt`, `RecurringTransactionsScreen.kt`, `IbadahGoalsScreen.kt`, `QardhScreen.kt`, `ReceiptArchiveScreen.kt`, `DualCalendarScreen.kt`, `ExportReportScreen.kt`, **`export/ExportReportFlexAndPreviewSection.kt`**, `PdfEditorialPreviewDialog.kt`.
- **Pengaturan & Sistem**: `CentralSettingsScreen.kt`, `SettingsScreen.kt`, `settings/BudgetSecuritySettingsSection.kt`, `settings/ExpenseCategorySettingsSection.kt`, `settings/FeatureCustomizationSettingsSection.kt`, `settings/LedgerIdentitySettingsSection.kt`, `settings/MaintenanceSettingsSection.kt`, `settings/ThemeContrastSettingsSection.kt`, `settings/ZakatInfaqSettingsSection.kt`, `SecuritySettingsScreen.kt`, `NotificationSettingsScreen.kt`, `BackupRestoreScreen.kt`, **`FamilySharedLedgerSection.kt`**, `AppLockScreen.kt`, `OnboardingScreen.kt`, `VersionHistoryScreen.kt`, `DebugTerminalScreen.kt`.
- **Panduan Interaktif**: `InteractiveGuideScreen.kt` (48 topik), `GuideAdditionalTopics.kt`, `GuideAdvancedTopics.kt`, `GuideExtendedTopics.kt`, `GuideIndexSheet.kt`.

---

## 5. Theme & App Widgets (`app/src/main/java/com/example/ui/`)

- **`theme/AdaptiveLayoutSupport.kt`**, `theme/Color.kt`, `theme/Shape.kt`, `theme/Type.kt`, `theme/Theme.kt` (7 `AppThemeMode`), `theme/TacticalCommonComponents.kt` (`TacticalSubScreenHeader`, `TacticalCard`, `TacticalButton`, `TacticalBadge`, `TacticalCommsBottomBar` animatif, `TacticalDiagnosticOrb`), `theme/TacticalTerminalOverlay.kt`.
- `widget/AmanahWidgetDesignTokens.kt`, `widget/AmanahWidgetSnapshot.kt`, `widget/CashSummaryWidgetProvider.kt`, **`widget/FamilyBudgetWidgetProvider.kt`**, **`widget/HaulCountdownWidgetProvider.kt`**, `widget/IbadahGoalWidgetProvider.kt`, `widget/SedekahSubuhWidgetProvider.kt`, `widget/VaultZakatWidgetProvider.kt`, `widget/WidgetActionCallbacks.kt`.

---

## 6. Pengujian (`app/src/test/java/com/example/`)

**`BackupDiffAndIbadahEngineTest.kt`**, `DoubleEntryRoomSchemaTest.kt`, `ExampleRobolectricTest.kt`, `ExampleUnitTest.kt`, **`FinancialInsightsExpansionTest.kt`**, `GreetingScreenshotTest.kt`, **`HadithFinanceDatabaseTest.kt`**, **`HaulAndHijriAlertEngineTest.kt`**, **`HijriMoMAndFiqhQuizTest.kt`**, **`HijriRecurringAndBookmarkTest.kt`**, **`HijriVaultMonthTrackerTest.kt`**, `HomeWidgetsLogicTest.kt`, **`LedgerCsvAndQuizProgressTest.kt`**, `NotificationAndBackupTest.kt`, `PdfDefaultContentConfigTest.kt`, **`QawaidAndReconciliationTest.kt`**, **`QuranFinanceVersesDatabaseTest.kt`**, **`ReceiptOcrAndCsvImportTest.kt`**, `ShariahProjectionEngineTest.kt`, **`SplitTransactionAndCurrencyTest.kt`**, `TacticalBootLockTest.kt`, `TacticalLiquidityMeterTest.kt`, `TacticalRadarFilterTest.kt`, **`V215FeaturesAndUiTest.kt`**, **`V216FeaturesAndUiTest.kt`**, `VaultCarryOverAndMultiplierTest.kt`, `VersioningAndZakatTest.kt`, **`ZakatCommoditiesTest.kt`**, **`ZakatMaalAccountAndNavTest.kt`**.
