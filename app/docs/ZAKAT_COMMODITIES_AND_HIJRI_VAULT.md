# Dokumentasi Modul Zakat Komoditas, Isolasi Vault Hijriyah & Laporan PDF (v2.9.0)

Dokumen ini merangkum arsitektur, alur data, dan integrasi pelaporan PDF untuk fitur yang diperbarui pada rilis **v2.9.0**.

## 1. Arsitektur Alur Zakat Komoditas & Riwayat Multi-Entri

```mermaid
flowchart TD
    UI[ZakatCommoditiesModule.kt\nTab 7: Komoditas & Aset] -->|updateZakatCommodities| VM[AmanahLedgerViewModel]
    UI -->|Simpan entri| HIST[savedEntries:\nList<CommodityHistoryEntry>]
    HIST --> MODELS[ZakatCommoditiesState\nMoshi JSON]
    VM --> ROOM[(Room app_settings\nzakat_commodities_config)]
    VM --> BKP[BackupEngine\nzakatCommoditiesJson]
    MODELS -->|physicalSilverValue| ENGINE[ZakatMaalAccountEngine.evaluate]
    MODELS -->|Pertanian / Ternak / Tambang / Mustaghallat| ENGINE
    ENGINE -->|totalMandatoryZakatObligation| RESERVE[Rekening Khusus Zakat Wajib]
    MODELS --> REPORT[ZakatReportScreen & ZakatReportSections]
    MODELS --> PDF[PdfSectionWriters.drawZakatCommoditiesSection]
```

### Aturan Pencegahan Hitung Ganda
- **Perak Fisik** langsung masuk ke `grossZakatableWealth` saat `includePhysicalSilverInMaal = true` (tarif 2,5% / 2,577% bersama kas & emas).
- **Pertanian (*Zira'ah*), Peternakan (*An'am*), Tambang (*Ma'din* 2,5%), dan Sewa Produktif (*Mustaghallat*)** adalah kewajiban terpisah yang hanya ditambahkan ke `commoditiesMandatoryZakat` jika sakelar integrasinya aktif.
- **Riwayat Multi-Entri (`savedEntries`)** bersifat pencatatan historis (bisa beberapa panen/kelompok ternak/properti) dengan status `isPaid` dan tidak otomatis menambah kewajiban ganda ke kalkulator aktif.

## 2. Alur Isolasi Bulan Hijriyah Virtual Infaq Vault

```mermaid
sequenceDiagram
    participant U as Pengguna (Bulan Rajab)
    participant D as DisburseInfaqDialog
    participant T as HijriVaultMonthTracker
    participant DB as JournalEntry & Distribution
    participant P as PdfSectionWriters

    U->>D: Pilih bulan target (mis. Rabiul Akhir 1448 H)
    D->>T: computeBuckets(journalEntries, distributions)
    T-->>D: Sisa khusus Rabiul Akhir (tanpa kuota Rajab)
    U->>D: Tekan Isi Otomatis & Simpan
    D->>DB: Simpan catatan + tag [Periode Vault: 4/1448]
    P->>T: computeBuckets() saat ekspor PDF
    T-->>P: Tabel Alokasi, Disalurkan, Sisa & Status per Bulan Hijriyah
```

## 3. Daftar File Terkait

| File | Peran |
|------|-------|
| `src/main/java/com/example/core/zakat/ZakatCommodityModels.kt` | Model murni JVM (Perak, Pertanian, Peternakan, Tambang, Mustaghallat, `CommodityHistoryEntry`), Moshi JSON. |
| `src/main/java/com/example/core/zakat/ZakatMaalAccountEngine.kt` | Evaluasi terpadu Nisab, Haul, Perak Fisik, Komoditas tersambung, dan target Rekening Khusus Zakat Wajib. |
| `src/main/java/com/example/core/infaq/HijriVaultMonthTracker.kt` | Pemetaan ember (*bucket*) Virtual Infaq Vault per bulan Hijriyah & parser tag `[Periode Vault: B/T]`. |
| `src/main/java/com/example/presentation/screens/ZakatCommoditiesModule.kt` | UI Tab 7 `Komoditas & Aset`, tombol Simpan riwayat multi-entri, filter kategori, dan daftar riwayat Lunas/Belum Lunas. |
| `src/main/java/com/example/presentation/screens/ZakatReportScreen.kt` | Layar Laporan Zakat komprehensif + ekspor PDF & salin ringkasan teks termasuk Komoditas dan Vault Hijriyah. |
| `src/main/java/com/example/core/report/PdfSectionWriters.kt` | Penulis bagian PDF bersama (`drawZakatCommoditiesSection` & `drawHijriVaultMonthlyBreakdownSection`). |
| `src/main/java/com/example/core/report/FinancialPdfGenerator.kt` | Generator Laporan PDF Zakat & Infaq. |
| `src/main/java/com/example/core/report/AllInOneMasterPdfGenerator.kt` | Generator Laporan PDF Utama All-in-One. |
| `src/main/java/com/example/core/report/AnnualBaznasZakatPdfGenerator.kt` | Generator Lembar Penetapan Zakat BAZNAS Tahunan. |
| `src/main/java/com/example/core/changelog/ChangelogData.kt` | Registry changelog v2.9.0. |
| `src/main/assets/release_notes.json` | Sumber tunggal catatan rilis JSON yang disinkronkan dengan layar Riwayat Versi. |
