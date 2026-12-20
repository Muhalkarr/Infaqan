package com.example.core.changelog

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.core.version.ReleaseNotesRepository

@Immutable
data class ChangelogVersion(
    val version: String,
    val releaseDate: String,
    val title: String,
    val isLatest: Boolean = false,
    val highlights: List<String>,
    val tag: String // "Pembaruan Terkini", "Rilis Mayor", "Rilis Minor", "Fitur", "Stabil", "Inisiasi"
)

object ChangelogRegistry {

    /**
     * Memuat daftar changelog dari satu sumber kebenaran (`assets/release_notes.json`)
     * agar modal Pusat Masukan selalu sinkron dengan layar Riwayat Versi.
     * Jatuh kembali ke `versions` statis hanya jika aset tidak tersedia.
     */
    fun loadSyncedVersions(context: Context): List<ChangelogVersion> {
        val localNotes = ReleaseNotesRepository.loadFromAssets(context)
        if (localNotes.isEmpty()) return versions
        return localNotes.map { note ->
            val displayVersion = if (note.version.startsWith("v", ignoreCase = true)) {
                note.version
            } else {
                "v${note.version}"
            }
            val displayTitle = note.title
                .takeIf { it.isNotBlank() && it != "Pembaruan Sistem" }
                ?: note.commitSummary.ifBlank { "Pembaruan Sistem $displayVersion" }
            ChangelogVersion(
                version = displayVersion,
                releaseDate = note.releaseDate,
                title = displayTitle,
                isLatest = note.isLatest,
                highlights = note.highlights,
                tag = if (note.isLatest) "Pembaruan Terkini" else note.tag
            )
        }
    }

    val versions: List<ChangelogVersion> = listOf(
        ChangelogVersion(
            version = "v2.8.0",
            releaseDate = "Desember 2026",
            title = "Pembaruan Komprehensif Desember 2026: OCR Struk & CSV Bank, Multi-Mata Uang, Kas Keluarga, Hub Ibadah, Two-Pane Tablet, Simulator What-If & Kuis Fiqih",
            isLatest = true,
            tag = "Pembaruan Terkini",
            highlights = listOf(
                "Pencatatan Cerdas & OCR Struk On-Device: Pemindai struk otomatis via Photo Picker + ML Kit Text Recognition dan impor mutasi rekening CSV/SAF dengan pratinjau serta pemetaan kategori.",
                "Dompet Multi-Mata Uang: Dukungan kurs valas (USD, SAR, MYR, SGD, EUR, GBP, JPY, AUD) dengan konversi otomatis ekuivalen IDR pada total likuiditas dan audit.",
                "Kas Keluarga Bersama (Cloud Firestore): Buku kas bersama berbasis kode undangan, pindai/pilih gambar QR (FamilyInviteQrDecoder), target tabungan bersama, batas persetujuan pengeluaran, serta peran co-admin & hanya baca.",
                "Pusat Kewajiban Ibadah & Komoditas Zakat: Kalkulator interaktif Fidyah, Kafarat, Wakaf Tunai Produktif, Qurban 1/7 Sapi, serta kalkulator komoditas (Zakat Pertanian, Peternakan, Perak & Tambang).",
                "Pustaka Fiqh & Muamalah 9 Tab Terpadu: Tab khusus Al-Qur'an (38 ayat), Hadits Shahih (30 hadits), Qawa'id Fiqhiyyah (16 kaidah), Bookmark & Catatan Kajian Terpadu, serta Progres Kuis Fiqih dengan streak harian dan ulang soal salah.",
                "Tata Letak Adaptif Two-Pane Tablet & Foldable (≥840dp): Navigasi samping otomatis pada Zakat Hub dan Fiqh & Muamalah, serta audio belajar TTS Bahasa Indonesia (id-ID).",
                "Simulator What-If Arus Kas & Zakat, Voice Quick-Log Bahasa Indonesia, sinkronisasi harian WorkManager untuk harga emas & kurs valas, serta widget layar utama baru (Haul Countdown & Family Budget)."
            )
        ),
        ChangelogVersion(
            version = "v2.7.0",
            releaseDate = "November 2026",
            title = "Zakat Profesi & Rikaz 20%, Notifikasi, Cloud Backup, Room Double-Entry & SemVer",
            isLatest = false,
            tag = "Rilis Minor",
            highlights = listOf(
                "Skema Room Double-Entry Ternormalisasi (accounts, transactions, entries): Validasi keseimbangan Debit = Kredit atomik dengan mirror konsisten di Repository, Firestore Restore, dan Worker.",
                "Modul Zakat Profesi Tahunan (Pendapatan Bersih): Perhitungan zakat penghasilan 2.5% berdasarkan pendapatan bersih tahunan terhadap ambang nisab 85 gram emas.",
                "Modul Zakat Rikaz (20% Khumus): Kalkulator zakat barang temuan dan rezeki nomplok (windfall) bertarif tetap 20% tanpa syarat nisab maupun haul sesuai kaidah fiqih.",
                "Utilitas Strategi Versi Otomatis (Git & SemVer) & Layar Riwayat Versi: Sinkronisasi MAJOR.MINOR.PATCH, versionCode monotonik, dan Changelog terpadu bersumber dari assets/release_notes.json.",
                "Pusat Notifikasi Terkustomisasi & Backup Cloud/AES-256-GCM: Pengingat infaq harian, jatuh tempo Qardh, jadwal haul zakat, serta sinkronisasi Firebase Firestore (Google Sign-In) & cadangan lokal terenkripsi.",
                "Pembaruan Alur Onboarding Interaktif dan Sidebar Navigasi Terpadu."
            )
        ),
        ChangelogVersion(
            version = "v2.6.0",
            releaseDate = "Oktober 2026",
            title = "Perampingan UI/UX, Center Docked (+), Sidebar Adaptif & Rezeki Non-Tunai",
            isLatest = false,
            tag = "Fitur",
            highlights = listOf(
                "Center Docked Action Button (+): Tombol catat transaksi utama terintegrasi rapi di tengah bilah navigasi bawah dengan efek haptic.",
                "Sidebar Navigasi Adaptif (Mode Ringkas vs Lengkap): Penyaringan menu sesuai profil kebutuhan pengguna dengan animasi accordion yang rapi.",
                "Fitur Rezeki Non-Tunai & Infaq Syukur: Pencatatan traktiran, hadiah, atau parsel beserta konversi infaq syukur (ke Virtual Vault atau Kas Tunai) tanpa mendistorsi saldo kas utama.",
                "Kalender Ganda (Dual Calendar Hijriyah & Masehi): Konversi tarikh Islam akurat, agenda hari penting syariah, & pelacak puasa sunnah."
            )
        ),
        ChangelogVersion(
            version = "v2.5.0",
            releaseDate = "September 2026",
            title = "Kamera Struk OCR, Identitas Muhalkarr, Shake Feedback & Perbaikan Numpad",
            isLatest = false,
            tag = "Stabil",
            highlights = listOf(
                "Integrasi Kamera Struk Belanja & Pemindai OCR Teks Struk (ML Kit) dengan kompresi gambar hemat memori otomatis.",
                "Fitur Goyang Ponsel (Shake-to-Feedback) menuju Pusat Masukan lengkap dengan sistem Draf, Riwayat Terkirim, dan Revisi.",
                "Kredit Pengembang resmi (Muhalkarr) dan kanal pengiriman masukan langsung via WhatsApp maupun Email.",
                "Perbaikan evaluasi string tombol 000 pada numpad kalkulator agar penambahan kelipatan ribuan akurat."
            )
        ),
        ChangelogVersion(
            version = "v2.4.0",
            releaseDate = "Agustus 2026",
            title = "Multi-Widget Beranda, Peringatan Israf & Mode Privasi Saldo",
            isLatest = false,
            tag = "Stabil",
            highlights = listOf(
                "App Widget Beranda (Glance) untuk Sedekah Subuh kilat, saldo kas ringkas, dan progres Ibadah Goals.",
                "Sistem Deteksi & Peringatan Israf Real-Time untuk menjaga disiplin anggaran belanja tersier sesuai batas pos bulanan.",
                "Mode Sensor Privasi Saldo (Balance Masking) & Proteksi Tangkapan Layar (FLAG_SECURE) untuk menjaga kerahasiaan data finansial."
            )
        ),
        ChangelogVersion(
            version = "v2.3.0",
            releaseDate = "Juli 2026",
            title = "6 Tema Visual Adaptif, Ibadah Goals Tracker & Audit SLI Komprehensif",
            isLatest = false,
            tag = "Fitur",
            highlights = listOf(
                "Sistem 6 Tema Visual Adaptif: Dukungan Mode Terang, Dark Elegan, Tactical Cyber, Tactical Light, serta High Contrast Light & Dark untuk aksesibilitas maksimal.",
                "Pelacak Ibadah Goals (Qurban, Umrah, Haji, Wakaf): Pemantauan progres tabungan ibadah lengkap beserta kontribusi dana terpisah.",
                "Kalkulator Analisis & Audit SLI (Shariah Liquidity & Infaq Ratio): Audit rasio infaq terhadap konsumsi serta perbandingan pemenuhan aturan terhadap pemasukan."
            )
        ),
        ChangelogVersion(
            version = "v2.2.0",
            releaseDate = "Juli 2026",
            title = "Arsip Kuitansi Fisik, Transaksi Berulang & Ekspor PDF/CSV/JSON Resmi",
            isLatest = false,
            tag = "Fitur",
            highlights = listOf(
                "Manajemen Arsip Bukti Transaksi & Struk dengan pencarian nomor referensi dan filter kategori.",
                "Otomasi Transaksi Berulang (Recurring) mingguan maupun bulanan melalui WorkManager latar belakang.",
                "Ekspor Laporan Finansial PDF editorial, CSV, dan JSON resmi serta pencadangan database lokal terenkripsi."
            )
        ),
        ChangelogVersion(
            version = "v2.0.0",
            releaseDate = "Mei 2026",
            title = "Ekosistem Fiqh Syariah: Kalkulator Faraidh & Infaq Round-Up Vault",
            isLatest = false,
            tag = "Rilis Mayor",
            highlights = listOf(
                "Modul Faraidh (Waris Islam) berbasis Al-Qur'an Surat An-Nisa lengkap dengan penanganan kasus 'Awl dan Radd.",
                "Infaq Round-Up (Virtual Infaq Vault) untuk penyisihan otomatis selisih pembulatan belanja harian ke komitmen sedekah.",
                "Basis Pengetahuan Islamic Grounding, dalil Al-Qur'an/Hadits, serta referensi Fatwa DSN-MUI beserta dukungan aturan hukum kustom."
            )
        ),
        ChangelogVersion(
            version = "v1.5.0",
            releaseDate = "Maret 2026",
            title = "Qardh Al-Hasan, Sedekah Subuh Tracker & Keamanan Biometrik/PIN",
            isLatest = false,
            tag = "Fitur",
            highlights = listOf(
                "Modul Qardh Al-Hasan: Pencatatan piutang & pinjaman kebajikan tanpa bunga maupun denda riba beserta pelacak angsuran.",
                "Sedekah Subuh 40 Hari dengan target berantai, streak harian, dan penyaluran langsung atau via Virtual Vault.",
                "Autentikasi Biometrik Sidik Jari/Wajah, penguncian PIN 6-digit lokal, timer auto-lock, serta audit log keamanan."
            )
        ),
        ChangelogVersion(
            version = "v1.0.0",
            releaseDate = "Januari 2026",
            title = "Rilis Perdana: Ekosistem Zakat Hub, Multi-Dompet & Lembaga Amil",
            isLatest = false,
            tag = "Rilis Mayor",
            highlights = listOf(
                "Zakat Hub Terpadu untuk Zakat Maal (Nisab 85g emas & Haul 354 hari Hijriyah), Zakat Fitrah keluarga, dan Zakat Perniagaan.",
                "Multi-Dompet Terpisah untuk kas tunai, bank syariah, e-wallet, dan aset emas lengkap dengan mutasi antar-kantong.",
                "Direktori Lembaga Amil Zakat & Wakaf terverifikasi beserta pencatatan bukti penyaluran."
            )
        ),
        ChangelogVersion(
            version = "v0.1.0",
            releaseDate = "Desember 2025",
            title = "Fondasi Awal Buku Kas Akuntansi Ganda Syariah",
            isLatest = false,
            tag = "Inisiasi",
            highlights = listOf(
                "Buku Kas Masuk & Kas Keluar berbasis Akuntansi Ganda Syariah (Debit = Kredit seimbang otomatis).",
                "Pemisahan tegas antara transaksi pendapatan Kasab (Halal) dan Non-Kasab.",
                "Kalkulator nominal numpad transaksi perdana dan ringkasan saldo harian."
            )
        )
    )
}
