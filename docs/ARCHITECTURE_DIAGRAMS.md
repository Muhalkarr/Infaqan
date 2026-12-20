# Diagram Arsitektur — Infaqan Syariah / Amanah Ledger

Seluruh diagram di bawah ini disusun langsung dari struktur kode sumber aktual di `app/src/main/java/com/example/`, `gradle/libs.versions.toml`, dan `app/build.gradle.kts`.

---

## 1. Arsitektur Clean MVVM & Aliran Data Searah (UDF)

```mermaid
flowchart TB
    subgraph Presentation["Presentation Layer (Jetpack Compose + M3)"]
        MA["MainActivity.kt\n(Root Shell, ShakeDetector,\nIntent Shortcut, Biometric Host)"]
        NH["AmanahNavHost\n(32 Rute + Smooth Tab Transitions)"]
        SCR["Screens & Tactical Layouts\n(Dashboard, ZakatMaalAccount,\nAnalytics, Settings, dll)"]
        BAR["Bottom Bars\n(M3 NavigationBar &\nTacticalCommsBottomBar)"]
        DRW["AppNavigationDrawer\n(Mode Ringkas & Mode Lengkap)"]
    end

    subgraph State["State & Orchestration (core/state/)"]
        VM["AmanahLedgerViewModel"]
        OPS["Operation Delegates\n(LedgerJournal, InfaqZakatVault,\nWalletGoalQardh, BackupSyncAuth,\nThemeSecuritySettings)"]
        UIS["AmanahLedgerUiState\n(Immutable StateFlow)"]
    end

    subgraph Domain["Pure Domain Engines (core/*)"]
        DE["DoubleEntryEngine"]
        ZME["ZakatMaalAccountEngine"]
        SPE["ShariahProjectionEngine"]
        IRE["InfaqRuleEngine &\nSedekahSubuhStreakEngine"]
        FE["FaraidhEngine &\nHijriCalendarEngine"]
        AUD["ShariahComplianceAuditEngine"]
    end

    subgraph Data["Data & Security Layer"]
        REPO["AmanahRepository"]
        DB[("AmanahDatabase v10\nRoom 2.7.0 (15 Entities)")]
        DS[("DataStoreManager\nPreferences 1.1.7")]
        CR["AmanahCryptoEngine\n(AES-256-GCM Keystore)"]
        BK["BackupEngine\n(PBKDF2/GCM + SHA-256)"]
        FS["FirestoreSyncEngine\n(Firebase BOM 34.17.0)"]
    end

    MA --> NH
    MA --> BAR
    MA --> DRW
    NH --> SCR
    SCR -->|User Intent| VM
    BAR -->|navigateToMainTab| NH
    DRW -->|onSelectScreen| MA
    VM --> OPS
    OPS --> Domain
    OPS --> REPO
    OPS --> UIS
    UIS -->|collectAsStateWithLifecycle| SCR
    REPO --> DB
    REPO --> DS
    REPO --> CR
    BK --> CR
    FS --> DB
    OPS --> BK
    OPS --> FS
```

---

## 2. Alur Akuntansi Ganda (Double-Entry) & Virtual Infaq Vault

```mermaid
sequenceDiagram
    actor User as Pengguna
    participant UI as AddTransactionScreen
    participant VM as LedgerJournalOperations
    participant IRE as InfaqRuleEngine
    participant DE as DoubleEntryEngine
    participant Repo as AmanahRepository
    participant Room as Room v10 (accounts/transactions/entries)

    User->>UI: Input Pemasukan / Pengeluaran / Rezeki
    UI->>VM: recordIncomeImpl / recordExpenseImpl
    VM->>IRE: Evaluasi aturan infaq aktif (persentase / round-up)
    IRE-->>VM: Nominal alokasi Virtual Infaq Vault
    VM->>DE: Bentuk baris jurnal Debit & Kredit
    Note over DE: Validasi Atomik:\ntotalDebit == totalCredit
    alt Pemasukan dengan Auto-Provision Zakat Aktif
        VM->>DE: Tambah jurnal TRANSFER:\nDebit acc_zakat_reserve (107)\nKredit Akun Kas Tujuan
    end
    alt Ada Alokasi Infaq Vault
        VM->>DE: Tambah mutasi ke akun Vault\n& catat histori penyumbang
    end
    VM->>Repo: Simpan transaksi & mirror Double-Entry
    Repo->>Room: @Transaction Insert ke journal_entries,\ntransactions, entries
    Room-->>VM: Flow emission saldo terbaru
    VM-->>UI: StateFlow diperbarui (SLI Meter & Radar ikut bergerak)
```

---

## 3. Modul Nisab Otomatis & Rekening Khusus Zakat Wajib/Maal

```mermaid
flowchart TD
    START([Trigger: Buka Layar / Auto-Sync / Transaksi Baru]) --> LOAD["Kumpulkan Aset:\n• wallets & accountBalances\n• ibadahGoals\n• Emas fisik (gram × harga)\n• Piutang & Hutang Qardh"]

    LOAD --> CLASSIFY["Klasifikasi Peran Dompet\n(ZakatMaalAccountEngine.evaluate)"]
    CLASSIFY -->|WalletType.ZAKAT_MANDATORY\natau acc_zakat_reserve| RESERVE["ZAKAT_MANDATORY_RESERVE\n(Dikecualikan dari harta objek zakat\nagar bebas Zakat Ganda)"]
    CLASSIFY -->|id in excludedWalletIds| EXCL["EXCLUDED_EARMARKED\n(Dikecualikan dari objek zakat)"]
    CLASSIFY -->|Lainnya| ZAKATABLE["ZAKATABLE_WEALTH\n(Dihitung sebagai objek zakat;\ndeduplikasi linkedAccountId)"]

    ZAKATABLE --> NET["Hitung Harta Bersih Kena Zakat:\nDompet + Ibadah + Emas + Piutang − Hutang"]
    NET --> NISAB{"Standar Nisab\n(NisabReferenceStandard)"}
    NISAB -->|GOLD_85G| NG["85g × Harga Emas"]
    NISAB -->|SILVER_595G| NS["595g × Harga Perak"]
    NISAB -->|LOWER_OF_GOLD_SILVER| NL["min(Nisab Emas, Nisab Perak)"]

    NG --> CMP{"Harta Bersih >= Nisab\n& Haul Terpenuhi?"}
    NS --> CMP
    NL --> CMP

    CMP -->|Ya| OBLIG["Kewajiban Zakat Maal:\n2.5% (Qamariyah 354h) /\n2.577% (Syamsiyah 365h)\n+ Zakat opsional (Profesi/Niaga/Fitrah/Rikaz)"]
    CMP -->|Belum| PROJ["Proyeksi Kekurangan Nisab\n& Estimasi Tabung Bulanan"]

    OBLIG --> GAP["Bandingkan vs Saldo Rekening Zakat:\nCoverage Ratio, Shortfall, Surplus"]
    RESERVE --> GAP

    GAP --> ACTION{"Aksi Pengguna / Otomatis"}
    ACTION -->|Toggle Auto-Provision| AUTO["recordIncomeImpl:\nTRANSFER otomatis tarif 2.5%\n(Debit acc_zakat_reserve, Kredit Kas)"]
    ACTION -->|Konfirmasi 1-Ketuk| ONE["autoProvisionToZakatAccountImpl:\nPosting TRANSFER seimbang"]
    ACTION -->|Salurkan 8 Asnaf| DISB["disburseFromZakatAccountImpl:\nKredit acc_zakat_reserve,\nDebit Beban Zakat + Rekam Asnaf"]
```

---

## 4. Peta Navigasi & Mesin Animasi Transisi Tab Utama

```mermaid
stateDiagram-v2
    direction LR

    state "Main Bottom Navigation Tabs (MAIN_TAB_ROUTES)" as TABS {
        [*] --> DASHBOARD
        DASHBOARD: 0 · Beranda (dashboard)
        LEDGER: 1 · Buku Kas (ledger)
        MULTI_WALLET: 2 · Kantong (multi_wallet)
        CENTRAL_SETTINGS: 3 · Pengaturan (central_settings)

        DASHBOARD --> LEDGER: dir = +1 (Slide Kanan → Kiri)
        LEDGER --> MULTI_WALLET: dir = +1
        MULTI_WALLET --> CENTRAL_SETTINGS: dir = +1
        CENTRAL_SETTINGS --> DASHBOARD: dir = -1 (Slide Kiri → Kanan)
        LEDGER --> DASHBOARD: dir = -1
        MULTI_WALLET --> LEDGER: dir = -1
    }

    state "Sub-Screens (dir = 0 · Forward/Pop Slide 300ms)" as SUBS {
        ZAKAT_MAAL_ACCOUNT: zakat_maal_account
        ZAKAT_HUB: zakat_hub / infaq_vault
        ZAKAT_REPORT: zakat_report
        HAUL_NISAB: haul_nisab
        GOLD_NISAB_TRACKER: gold_nisab_tracker
        BUSINESS_ZAKAT: business_zakat
        ADD_TRANSACTION: add_transaction?editEntryId&type
        ANALYTICS: analytics
        EXPORT_REPORT: export_report
        BACKUP_RESTORE: backup_restore
        INTERACTIVE_GUIDE: interactive_guide (36 modul)
        OTHER: +16 rute fitur syariah & diagnostik
    }

    TABS --> ADD_TRANSACTION: Tombol Tengah (+) / [REC]
    DASHBOARD --> ZAKAT_HUB
    ZAKAT_HUB --> ZAKAT_MAAL_ACCOUNT
    HAUL_NISAB --> ZAKAT_MAAL_ACCOUNT
    CENTRAL_SETTINGS --> ZAKAT_MAAL_ACCOUNT
    ZAKAT_MAAL_ACCOUNT --> ZAKAT_REPORT
    ZAKAT_MAAL_ACCOUNT --> HAUL_NISAB
```

**Detail Animasi Transisi Tab**:
- **NavHost (`AmanahNavigation.kt`)**:
  - Kurva: `CubicBezierEasing(0.22f, 1f, 0.36f, 1f)`
  - Enter tab: `slideInHorizontally(18% * dir, 320ms) + fadeIn(280ms) + scaleIn(0.97f, 320ms)`
  - Exit tab: `slideOutHorizontally(-12% * dir, 280ms) + fadeOut(200ms) + scaleOut(0.985f, 280ms)`
- **Bilah Bawah M3 (`MainActivity.kt`)**: `animateFloatAsState` spring (`1.0f -> 1.12f`) pada skala ikon via `graphicsLayer`.
- **Bilah Bawah Taktis (`TacticalCommonComponents.kt`)**: `animateDpAsState` lebar LED (`4.dp -> 22.dp`), `animateColorAsState` warna aktif/nonaktif (`220ms`), dan `animateFloatAsState` spring pada ikon.

---

## 5. Diagram ER Database Room (`AmanahDatabase`, v10 — 15 Entitas)

```mermaid
erDiagram
    ACCOUNTS {
        TEXT id PK
        TEXT code
        TEXT name
        TEXT category
        TEXT normalBalance
        INTEGER isCustom
        INTEGER isActive
    }
    TRANSACTIONS {
        TEXT id PK
        INTEGER transactionDateMillis
        INTEGER hijriYear
        INTEGER hijriMonth
        INTEGER hijriDay
        TEXT transactionType
        TEXT referenceNumber
        REAL totalDebit
        REAL totalCredit
        INTEGER isBalanced
        INTEGER isPosted
    }
    ENTRIES {
        TEXT id PK
        TEXT transactionId FK
        TEXT accountId FK
        REAL debit
        REAL credit
        TEXT memo
    }
    JOURNAL_ENTRIES {
        TEXT id PK
        TEXT description
        TEXT category
        INTEGER timestamp
        TEXT linesJson
    }
    WALLETS {
        TEXT id PK
        TEXT name
        TEXT type
        TEXT linkedAccountId
        REAL balance
    }
    IBADAH_GOALS {
        TEXT id PK
        TEXT title
        TEXT type
        REAL targetAmount
        REAL currentAccumulated
    }
    QARDH_RECORDS {
        TEXT id PK
        TEXT counterpartyName
        TEXT type
        TEXT status
        REAL totalAmount
        REAL remainingAmount
    }
    BUDGET_ALLOCATIONS {
        TEXT id PK
        TEXT accountId
        REAL monthlyLimit
    }
    SEDEKAH_SUBUH_STATE {
        INTEGER id PK
        INTEGER currentStreak
        INTEGER bestStreak
        INTEGER lastCheckInMillis
    }
    APP_SETTINGS {
        TEXT key PK
        TEXT value
    }
    CUSTOM_RULINGS {
        TEXT id PK
        TEXT title
        TEXT referenceSource
    }
    RECURRING_TRANSACTIONS {
        TEXT id PK
        TEXT title
        TEXT frequency
        TEXT type
        REAL amount
    }
    INFAQ_RULES {
        TEXT id PK
        TEXT name
        TEXT calculationType
        REAL value
        INTEGER isActive
    }
    INFAQ_DISTRIBUTIONS {
        TEXT id PK
        TEXT asnafCategory
        REAL amount
        INTEGER distributedAtMillis
    }
    REZEKI_NON_TUNAI {
        TEXT id PK
        TEXT description
        TEXT category
        REAL estimatedValue
    }

    TRANSACTIONS ||--o{ ENTRIES : "memiliki baris"
    ACCOUNTS ||--o{ ENTRIES : "direferensikan"
    ACCOUNTS ||--o{ WALLETS : "linkedAccountId"
```

> *Catatan skema*: Seluruh nama tabel dan migrasi (`MIGRATION_8_9`, dst.) berada di `AmanahDatabase.kt`, `AmanahEntities.kt`, dan `DoubleEntryLedgerSchema.kt`.

---

## 6. Pipeline Keamanan, Backup Terenkripsi & Sinkronisasi Firestore

```mermaid
flowchart LR
    subgraph Local["Perangkat Lokal"]
        DATA["12 Koleksi Data +\nBackupPreferencesSnapshot\n(incl. zakatReserveAutoConfigJson &\npdfEditorialConfigJson)"]
        JSON["Serialisasi JSON\n& Checksum SHA-256"]
        CRYPTO["Enkripsi AES-256-GCM\n(AndroidKeyStore / PBEKeySpec\n+ IV acak 12-byte + AuthTag 128-bit)"]
        FILE["File Backup Lokal\n(AmanahCryptoEngine / BackupEngine)"]
    end

    subgraph Auth["Autentikasi & App Check"]
        CRED["Credential Manager 1.5.0\n+ GoogleID 1.1.1"]
        FAUTH["Firebase Auth\n(Firebase BOM 34.17.0)"]
        APPCHK["App Check\n(reCAPTCHA / Debug)"]
    end

    subgraph Cloud["Firebase Cloud"]
        FS[("Cloud Firestore\nSnapshot per UID")]
    end

    DATA --> JSON
    JSON --> CRYPTO
    CRYPTO --> FILE
    CRED --> FAUTH
    FAUTH --> APPCHK
    APPCHK --> FS
    JSON -->|"Sync via FirestoreSyncEngine"| FS
    FS -->|"RestorePayload + Room @Transaction"| DATA
```

---

## 7. Orkestrasi Background Worker, Glance Widget & Sensor Shake

```mermaid
flowchart TB
    WM["WorkManager 2.10.0"] --> ARW["AmanahReminderWorker\n(Cek Qardh, Haul/Nisab,\nTransaksi Rutin, Sedekah Subuh)"]
    WM --> IVW["InfaqVaultReminderWorker\n(Pengingat & Auto-Eksekusi\nVault Periodik)"]
    ARW --> NE["NotificationEvaluator\n& AmanahNotificationConfig"]
    ARW --> DB[("AmanahDatabase v10")]
    IVW --> DB
    NE --> NOTIF["System Notifications\n(Deep-Link NAVIGATE_TO)"]

    DB --> SNAP["AmanahWidgetSnapshot"]
    SNAP --> W1["CashSummaryWidgetProvider"]
    SNAP --> W2["SedekahSubuhWidgetProvider"]
    SNAP --> W3["IbadahGoalWidgetProvider"]
    SNAP --> W4["VaultZakatWidgetProvider"]
    W1 & W2 & W3 & W4 -->|"WidgetActionCallbacks"| MA["MainActivity (onNewIntent)"]

    ACC["Sensor Akselerometer"] --> SD["ShakeDetector"]
    SD -->|"isShakeFeedbackEnabled"| SHEET["FeedbackAndChangelogSheet"]
```

---

## 8. Pipeline Multi-Tema (7 Mode) & Antarmuka Adaptif

```mermaid
flowchart LR
    PREF["ThemeMode + HighContrast +\nUiScaleFactor + AppDisplayMode\n(DataStore & UiState)"] --> RES{"Resolusi Mode\n(MainActivity.kt)"}
    RES --> M1["FOLLOW_SYSTEM"]
    RES --> M2["TACTICAL_CYBER (Dark)"]
    RES --> M3["TACTICAL_LIGHT (Light)"]
    RES --> M4["ELEGANT_DARK"]
    RES --> M5["LIGHT_MODE"]
    RES --> M6["HIGH_CONTRAST_LIGHT"]
    RES --> M7["HIGH_CONTRAST_DARK"]

    M1 & M2 & M3 & M4 & M5 & M6 & M7 --> THEME["AmanahLedgerTheme\n(Color.kt, Type.kt, Shape.kt)"]
    THEME --> IS_TAC{"themeMode.isTactical?"}
    IS_TAC -->|true| TACUI["TacticalSubScreenHeader,\nTacticalCard (CutCorner),\nTacticalCommsBottomBar"]
    IS_TAC -->|false| M3UI["Material 3 TopAppBar,\nRounded Cards,\nNavigationBar"]
    THEME --> DISP{"appDisplayMode"}
    DISP -->|SIMPLE| RINGKAS["Mode Ringkas\n(Pintasan esensial + Rekening Zakat)"]
    DISP -->|COMPREHENSIVE| LENGKAP["Mode Lengkap\n(Seluruh 25 sub-fitur + Audit)"]
```

---

## 9. Otomatisasi Versi Build (Git Conventional Commits SemVer)

```mermaid
flowchart TD
    G["app/build.gradle.kts\nresolveAutomatedBuildVersion()"] --> MAN["Baca fallback baseVersion\n& baseVersionCode dari\nassets/release_notes.json (2.16.0 / 21600)"]
    MAN --> GIT{"Tersedia .git repo?"}
    GIT -->|Tidak| FB["Gunakan MANIFEST_FALLBACK\nversionName = 2.16.0\nversionCode = 21600"]
    GIT -->|Ya| LOG["Scan commit sejak tag terakhir\n(git describe / git log)"]
    LOG --> RULE{"Aturan Conventional Commits"}
    RULE -->|"BREAKING CHANGE / !:"| MAJ["MAJOR + 1 . 0 . 0"]
    RULE -->|"feat:"| MIN["MAJOR . MINOR + 1 . 0"]
    RULE -->|"fix/chore/refactor/docs:"| PAT["MAJOR . MINOR . PATCH + 1"]
    MAJ & MIN & PAT --> CODE["versionCode = MAJOR×10000 +\nMINOR×100 + PATCH + commitCount"]
    CODE --> BC["Inject ke BuildConfig:\nVERSION_SOURCE, GIT_COMMIT_COUNT,\nGIT_COMMIT_HASH, SEMVER_RULE"]
    FB --> BC
```

---

## 10. Arsitektur Fiqh & Muamalah (Al-Qur'an, Hadits, Bookmark & Kuis)

```mermaid
flowchart TB
    SCR["IslamicKnowledgeGroundingScreen\n(ScrollableTabRow — 7 Tab)"]
    SCR --> T0["Tab 0: Ensiklopedia Fatwa\n(DSN-MUI, BAZNAS & CustomRulingRepository)"]
    SCR --> T1["Tab 1: Al-Qur'an Keuangan\n(QuranFinanceVersesTab)"]
    SCR --> T2["Tab 2: Hadits Shahih Muamalah\n(HadithFinanceTab)"]
    SCR --> T3["Tab 3: Pustaka Tata Kelola\n(QawaidFiqhiyyahTab & Kitab Klasik)"]
    SCR --> T4["Tab 4: Verifikator Hisab Zakat\n(Auto-Fill Saldo Live)"]
    SCR --> T5["Tab 5: Fatwa AI (RAG)\n(GeminiFatwaRagService)"]
    SCR --> T6["Tab 6: Kuis Fiqih\n(FiqhQuizTab & FiqhQuizEngine)"]

    subgraph QuranData["QuranFinanceVersesDatabase (38 Rangkaian Ayat)"]
        QV1["QuranVersesZakatInfaq.kt (12)"]
        QV2["QuranVersesRibaAndDebt.kt (9)"]
        QV3["QuranVersesTradeAndBalance.kt (11)"]
        QV4["QuranVersesAmanahAndEthics.kt (6)"]
    end

    subgraph HadithData["HadithFinanceDatabase (30 Hadits Shahih)"]
        HV1["HadithZakatAndInfaq.kt (10)"]
        HV2["HadithRibaAndTrade.kt (10)"]
        HV3["HadithAmanahAndEthics.kt (10)"]
    end

    T1 --> QuranData
    T2 --> HadithData
    QuranData --> OUT1["Arab RTL + Transliterasi + Terjemah Penuh\n+ Asbabun Nuzul + Tafsir + Sumber Tambahan"]
    HadithData --> OUT2["Arab RTL + Sanad Chain + Terjemah Penuh\n+ Asbabul Wurud + Syarah Ulama + Takhrij"]
```

---

## 11. Ekstensi Zakat Komoditas Multi-Entri & Audit Nisab

```mermaid
flowchart TD
    UI["ZakatCommoditiesModule.kt\n(Tab 7 di ZakatHubScreen)"] --> C1["Perak Fisik (595g)\n(Gabung ke Harta Maal)"]
    UI --> C2["Pertanian / Zira'ah\n(653 kg gabah / 524 kg beras;\ntarif 5% / 7,5% / 10%)"]
    UI --> C3["Peternakan / An'am\n(Kambing, Sapi Tabi'/Musinnah,\nUnta Bintu Makhad–Jadza'ah)"]
    UI --> C4["Tambang / Ma'din\n(Tarif 2,5% Neto/Bruto)"]
    UI --> C5["Properti Produktif / Mustaghallat\n(3 Metode Fiqih)"]

    C1 & C2 & C3 & C4 & C5 --> SAVE["Simpan ke CommodityHistoryEntry\n• baseValueRupiah\n• nisabThresholdRupiah\n• nisabStatusLabel & rateLabel\n• auditNote & isPaid"]
    SAVE --> FILTER["Filter Audit UI:\nSemua / Belum Lunas / Lunas"]
    SAVE --> ZME["ZakatMaalAccountEngine\n(Rekening Khusus Zakat Wajib)"]
    SAVE --> PDF["PdfSectionWriters.kt\n(Zakat Report, BAZNAS PDF,\n& Master PDF All-in-One)"]
```

---

## 12. Alur Isolasi Bulan Hijriyah pada Penyaluran Infaq & Zakat

```mermaid
sequenceDiagram
    actor User as Pengguna (Pertengahan Rajab)
    participant Dlg as Dialog Penyaluran\n(DisburseInfaq / ZakatAccount / ZakatHub)
    participant Sel as HijriPeriodIsolationSelector
    participant Trk as HijriVaultMonthTracker
    participant Ops as InfaqZakatVaultOperations
    participant DB as JournalEntry & PDF Report

    User->>Dlg: Buka dialog penyaluran
    Dlg->>Sel: Muat journalEntries, infaqDistributions, selectedHijriOffset
    Sel->>Trk: computeBuckets(...)
    Trk-->>Sel: Daftar ember bulan Hijriyah\n(Alokasi, Disalurkan, Sisa, Progress)
    User->>Sel: Pilih bulan Rabiul Akhir 1448 H
    User->>Sel: Ketuk "Isi Sisa Rabiul Akhir"
    Sel-->>Dlg: Auto-fill nominal sisa bulan + target (1448, 4)
    User->>Dlg: Konfirmasi Penyaluran
    Dlg->>Ops: Sertakan tag "[Periode Vault: 4/1448]" di notes
    Ops->>DB: Simpan jurnal dengan tag periode pada description & notes
    DB-->>Trk: Penyaluran diatribusikan ke Rabiul Akhir\ntanpa memotong kuota bulan Rajab
```

---

## 13. Mesin Peringatan Hitung Mundur Haul & Pengingat Bulanan Hijriyah

```mermaid
flowchart LR
    STATE["AmanahLedgerUiState\n• zakatMaalAutoSummary\n• journalEntries & infaqDistributions\n• selectedHijriOffset"] --> ENG["HaulAndHijriAlertEngine.evaluate()"]
    ENG --> H["evaluateHaul()\n• DUE (Genap Haul)\n• URGENT (H-7)\n• WARNING (H-30 / >=80% Nisab)\n• INFO (Aktif / Di bawah nisab)"]
    ENG --> M["evaluateHijriMonthly()\n• Deteksi bulan Hijriyah lalu belum tuntas\n• Saldo bulan berjalan\n• Momentum: Awal Bulan, Ayyamul Bidh,\n  Ramadhan, 10 Hari Dzulhijjah"]
    H & M --> BAN["HaulAndHijriAlertBanner\n(48dp Action Buttons, Masking Aware)"]
    BAN --> S1["HaulNisabScreen"]
    BAN --> S2["ZakatHubScreen (Tab Maal)"]
    BAN --> S3["ZakatMaalAccountScreen"]
    BAN --> ACT["Deep-Link: Tunaikan /\nRekening Zakat / NotificationSettings"]
```

---

## 14. Qawa'id Fiqhiyyah, Bookmark, Catatan Kajian & Tautan Dalil Silang

```mermaid
flowchart LR
    T1["QuranFinanceVersesTab"] --> STORE["FiqhBookmarkStore\n(amanah_fiqh_bookmarks_notes)"]
    T2["HadithFinanceTab"] --> STORE
    T3["QawaidFiqhiyyahTab\n(QawaidAndIjmaDatabase: 16 Entri)"] --> STORE
    STORE --> FILT["Filter 'Tersimpan' & Dialog Catatan\n(FiqhStudyNoteDialog)"]

    SCR1["ZakatMaalAccountScreen"] --> BTN["Ikon Dalil TopAppBar"]
    SCR2["HaulNisabScreen"] --> BTN
    SCR3["QardhScreen"] --> BTN
    BTN --> DLG["DalilCrossLinkDialog\n(Ayat, Hadits, & Kaidah Terkait)"]
    DLG -->|"Buka Pustaka Fikih"| GROUND["IslamicKnowledgeGroundingScreen"]
```

---

## 15. Jadwal Transaksi Rutin Hijriyah & Notifikasi Latar Belakang Vault

```mermaid
flowchart TD
    REC["RecurringTransaction\n(useHijriMonthlySchedule, hijriDayOfMonth 1..29)"] --> ENC["Simpan tag [HIJRI_DAY:X] pada kolom note\n(Tanpa ubah versi skema Room)"]
    ENC --> OPS["InfaqZakatVaultOperations\n(executeRecurringTransaction)"]
    OPS --> NEXT["calculateNextHijriDueDate()\n(Periode kunci H-YYYY-MM)"]

    WM["WorkManager: AmanahReminderWorker"] --> EVAL["NotificationEvaluator.evaluateHijriVaultMonthly()"]
    EVAL -->|"Ada bulan Hijriyah lalu belum tuntas"| NOTIF["Notifikasi #3005\n(Deep-link ZAKAT_MAAL_ACCOUNT)"]
    STATE["DashboardScreen"] --> CARD["DashboardHaulAndFiqhStatusCard\n(Status Ringkas Haul, Vault & Fikih)"]
```

---

## 16. Rekonsiliasi Neraca Saldo Double-Entry & Kustomisasi Bagian PDF

```mermaid
flowchart LR
    MW["MultiWalletScreen\n(Ikon FactCheck TopAppBar)"] --> ENG["TrialBalanceReconciliationEngine.evaluate()"]
    ENG --> RES["Hasil Audit:\n• Total Debit vs Kredit\n• Total Likuiditas Dompet\n• Anomali Saldo Negatif"]
    RES --> DLG["TrialBalanceReconciliationDialog"]

    EXP["ExportReportScreen\n(4 Toggle Kustomisasi PDF)"] --> CFG["PdfEditorialConfig\n• includeQuranHadithQuotes\n• includeHijriVaultBreakdown\n• includeCommodityAuditHistory\n• includeReconciliationSummary"]
    CFG --> PDF["AllInOneMasterPdfGenerator &\nFinancialPdfGenerator\n(PdfSectionWriters.kt)"]
```

---

## 17. Pencatatan Cerdas: OCR Struk ML Kit, Impor CSV & Split Pos

```mermaid
flowchart LR
    ADD["AddTransactionScreen"] --> OCR["Photo Picker + ML Kit Text Recognition\n(ReceiptOcrParser.parseReceiptText)"]
    ADD --> CSV["SAF .csv Picker\n(BankCsvImportEngine.parseCsv)"]
    ADD --> SPLIT["Mode Split Pos Pengeluaran\n(Multi-Kategori dalam 1 Transaksi)"]
    CSV --> PREV["CsvImportPreviewDialog\n(Petakan Kategori & Impor Batch)"]
    OCR & PREV & SPLIT --> LJO["LedgerJournalOperations\n(Double-Entry & Infaq Vault)"]
```

---

## 18. Multi-Mata Uang, Pratinjau Diff Restore & Kas Keluarga Firestore

```mermaid
flowchart TD
    MW["MultiWalletScreen"] --> CUR["WalletCurrencyRegistry\n(Kurs IDR Editable per Dompet)"]
    BR["BackupRestoreScreen"] --> DIFF["BackupDiffAnalyzer\n(Analyze JSON / Cloud Snapshot)"]
    DIFF --> DLG["BackupDiffPreviewDialog\n(Konfirmasi Ditambah/Diubah/Dihapus)"]
    MUT["Mutasi Ledger / Dompet / Qardh"] -->|Debounce 4 Detik| AUTO["scheduleAutoCloudBackupIfEnabled()\n(FirestoreSyncEngine)"]
    BR -->|Tab 4: Kas Keluarga| FAM["FamilyLedgerManager\n• amanah_family_invites/{code}\n• amanah_families/{id}/shared_entries\n• Anggaran bulanan & peran Hanya Baca"]
```

---

## 19. Pusat Kewajiban Ibadah, Analitik MoM Hijriyah & Kuis Fiqih

```mermaid
flowchart LR
    HUB["IbadahObligationsScreen\n(Fidyah, Kafarat, Wakaf, Qurban)"] --> ENG1["IbadahObligationsEngine"]
    HUB -->|Catat Penunaian| DISB["disburseInfaqWithDetails()"]
    ANL["AnalyticsScreen"] --> MOM["HijriMonthComparisonCard\n(HijriMonthComparisonEngine 3/6 Bln)"]
    GR["IslamicKnowledgeGroundingScreen\n(Tab Kuis Fiqih)"] --> QZ["FiqhQuizTab & FiqhQuizEngine\n(Flashcards + Kuis 15+ Soal)"]
```

---

## 20. QR Scanner Kas Keluarga, Filter/Undo Jurnal, Tablet Two-Pane, TTS Dalil & Simulator What-If (v2.16.0)

```mermaid
flowchart TB
    FAM["FamilySharedLedgerSection\n(Kamera TakePicture + Photo Picker)"] --> DEC["FamilyInviteQrDecoder\n(ISO 18004 Pure Kotlin + ML Kit OCR)"]
    DEC -->|Auto-Join| FLM["FamilyLedgerManager"]

    DASH["DashboardScreen + SnackbarHost"] --> FLT["DashboardJournalFilterRow\n(Masuk/Keluar/Infaq & Hari Ini/7/30 Hari)"]
    DASH -->|Swipe Delete + Urungkan| UNDO["restoreDeletedJournalSnapshotImpl\n(LedgerJournalOperations)"]

    TAB["Tablet ≥840dp Two-Pane"] --> ZK["ZakatHubScreen (8 Tab Rail)"]
    TAB --> FQ["IslamicKnowledgeGroundingScreen (9 Tab Rail)\n+ FatwaEncyclopediaTab"]

    TTS["StudyTtsPlayer (id-ID)"] --> QR["QuranFinanceVersesTab"]
    TTS --> HD["HadithFinanceTab"]

    ANL["AnalyticsScreen"] --> SIM["ShariahScenarioSimulatorCard\n(ShariahScenarioSimulatorEngine)"]
    WM["MarketAndApprovalSyncWorker"] --> FX["autoSyncFxDaily + notifyPendingApprovals"]
```




