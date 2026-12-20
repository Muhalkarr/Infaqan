package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// -------------------------------------------------------------------------------------------------
// TOPIC 34: PROTOKOL TAKTIS — RADAR DINAMIS (TAP-TO-INSPECT) & SIGNAL METER
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicTacticalRadarAndMeterGuideContent(
    onOpenDashboard: () -> Unit,
    onOpenAnalytics: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Al-Hasyr: 18",
            arabicText = "﴿يَا أَيُّهَا الَّذِينَ آمَنُوا اتَّقُوا اللَّهَ وَلْتَنْظُرْ نَفْسٌ مَا قَدَّمَتْ لِغَدٍ﴾",
            translation = "Wahai orang-orang yang beriman! Bertakwalah kepada Allah dan hendaklah setiap diri memperhatikan apa yang telah diperbuatnya untuk hari esok.",
            fiqhNote = "Muhasabah finansial harian lewat visualisasi radar transaksi dan meter likuiditas membantu mendeteksi pemborosan (israf) lebih dini sebelum merusak amanah harta."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Radar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Radar Transaksi Dinamis & Tap-to-Inspect",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "• Filter 5 Kategori Radar: Saring titik sonar berdasarkan Semua, Infaq, Zakat, Operasional, atau Tabungan secara real-time.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Tap-to-Inspect & Audit Israf: Ketuk kotak radar atau tombol [INSPEKSI] untuk membuka daftar transaksi terfilter beserta rincian penyimpangan pagu anggaran (israf).",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "• Liquidity Signal Meter (16 Segmen): Panel aset bergerak dinamis mengikuti rasio SLI [SLI] atau rasio ketahanan kas dana darurat [LIKUIDITAS].",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        IslamicStepByStepCard(
            title = "Cara Menggunakan Radar & Signal Meter Protokol Taktis:",
            steps = listOf(
                "Aktifkan tema 'Protokol Taktis' (Hijau/Emas/Terang) di Pengaturan Tema agar konsol HUD tampil.",
                "Pilih filter kategori di atas kotak radar (misal Operasional atau Infaq) untuk menyaring titik sonar.",
                "Ketuk langsung kotak animasi radar atau tombol [INSPEKSI] untuk meninjau transaksi & pos yang melebihi batas israf.",
                "Ketuk pil [SLI] / [LIKUIDITAS] pada kartu Asset Matrix untuk mengganti mode bar 16 segmen sesuai metrik yang ingin dipantau."
            )
        )

        IslamicQACard(
            question = "Apa arti warna dan posisi titik pada kotak radar dinamis?",
            answer = "Semakin dekat titik ke pusat radar, semakin besar nominal transaksinya. Titik hijau menandakan Infaq, emas menandakan Zakat & target Haul/Nisab, biru untuk Tabungan/Ibadah, dan merah untuk pos Operasional atau belanja berisiko israf.",
            reference = "Sistem Telemetri & Muhasabah Harta Amanah Ledger"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenDashboard,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Buka Radar Beranda", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onOpenAnalytics,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Audit SLI & Israf", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 35: PROYEKSI HAUL 354 HARI & ARUS KAS DANA DARURAT
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicHaulCashflowProjectionGuideContent(
    onOpenHaulProjection: () -> Unit,
    onOpenRecurring: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Yusuf: 47-48 & HR. Bukhari No. 5355",
            arabicText = "﴿قَالَ تَزْرَعُونَ سَبْعَ سِنِينَ دَأَبًا فَمَا حَصَدْتُمْ فَذَرُوهُ فِي سُنْبُلِهِ إِلَّا قَلِيلًا مِمَّا تَأْكُلُونَ﴾",
            translation = "Dia (Yusuf) berkata: 'Agar kamu bertanam tujuh tahun (lamanya) sebagaimana biasa; maka apa yang kamu tuai hendaklah kamu biarkan di tangkainya kecuali sedikit untuk kamu makan.'",
            fiqhNote = "Perencanaan cadangan harta (dana darurat) dan memproyeksikan kecukupan aset hingga masa panen/haul adalah sunnah perencanaan strategis Nabi Yusuf AS demi ketahanan keluarga."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoGraph,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Mesin Proyeksi Haul & Ketahanan Likuiditas",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "• Proyeksi Saldo Saat Haul 354 Hari: Menggabungkan jadwal pemasukan/belanja rutin aktif dan rata-rata historis buku besar untuk memprediksi saldo akhir haul serta estimasi Zakat Maal 2.5%.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Proyeksi Dana Darurat 3 / 6 / 12 Bulan: Menghitung berapa bulan ketahanan kas likuid bersih saat ini terhadap kebutuhan belanja wajib bulanan dan progres menuju target 6 bulan.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "• Estimasi Tembus Nisab: Bila aset belum mencapai 85g emas, mesin memperkirakan jumlah bulan yang dibutuhkan hingga mencapai Nisab berdasarkan laju tabungan bersih Anda.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        IslamicStepByStepCard(
            title = "Langkah Memaksimalkan Akurasi Proyeksi:",
            steps = listOf(
                "Daftarkan gaji bulanan, tagihan tetap, atau nafkah rutin di menu 'Transaksi Rutin'.",
                "Catat belanja harian secara konsisten agar rata-rata historis pengeluaran terbentuk akurat.",
                "Buka layar 'Haul & Nisab' atau 'Analisis & Israf' untuk meninjau kartu Proyeksi Haul 354 Hari & Arus Kas.",
                "Pilih horizon 3, 6, atau 12 bulan untuk mengevaluasi target dana darurat serta estimasi Zakat Maal saat Haul tiba."
            )
        )

        IslamicQACard(
            question = "Apakah saldo Virtual Infaq Vault ikut dihitung sebagai Dana Darurat pribadi?",
            answer = "Tidak. Mesin proyeksi secara otomatis mengeluarkan saldo Virtual Infaq Vault dari kas likuid bersih yang dapat dipakai untuk dana darurat, karena dana Vault adalah amanah hak mustahiq.",
            reference = "Prinsip Pemisahan Hak Milik (Al-Milkut Taam) & Standar Perencanaan Keuangan Syariah"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenHaulProjection,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.AutoGraph, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Buka Proyeksi Haul", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
            }
            Button(
                onClick = onOpenRecurring,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.AutoMode, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Transaksi Rutin", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 36: KUNCI APLIKASI, BIOMETRIK & RESET PIN (FIREBASE AUTH)
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicSecurityAndForgotPinGuideContent(
    onOpenSecuritySettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "HR. Tirmidzi No. 2517 (Kaidah Ikhtiar & Tawakkal)",
            arabicText = "«اعْقِلْهَا وَتَوَكَّلْ»",
            translation = "Ikatlah (kendaraan/hartamu dengan pengaman) terlebih dahulu, lalu bertawakallah kepada Allah.",
            fiqhNote = "Mengamankan akses catatan keuangan keluarga dengan PIN, biometrik, dan autentikasi pemulihan yang terverifikasi merupakan ikhtiar nyata dalam menjaga amanah dan privasi."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Perlindungan PIN, Sidik Jari & Pemulihan Aman",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "• Kunci Aplikasi PIN 4–6 Digit: Melindungi buku besar dari akses tanpa izin setiap kali aplikasi dibuka atau kembali dari latar belakang.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Biometrik Sidik Jari / Wajah: Buka kunci instan dengan BiometricPrompt perangkat jika sensor terdaftar tersedia.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Lupa PIN? Reset Via Google Sign-In: Autentikasi ulang akun Google Anda (Firebase Auth) di layar kunci untuk mengatur PIN baru tanpa menghapus database lokal.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "• Sensor Privasi Widget & Layar: Saat Mode Privasi atau Kunci PIN aktif, nominal pada Widget Beranda ikut disamarkan.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        IslamicStepByStepCard(
            title = "Langkah Mengaktifkan & Memulihkan Kunci Keamanan:",
            steps = listOf(
                "Buka 'Pengaturan Keamanan & PIN' melalui menu Pengaturan Terpusat.",
                "Aktifkan Kunci PIN dan daftarkan kode keamanan 4 hingga 6 digit yang mudah diingat namun sulit ditebak.",
                "Opsional: Aktifkan 'Buka dengan Biometrik' serta 'Sembunyikan Nominal Saldo' untuk privasi ekstra di tempat umum.",
                "Jika suatu saat lupa PIN, ketuk 'Lupa PIN?' pada layar kunci lalu verifikasi identitas lewat Google Sign-In untuk mereset PIN secara aman."
            )
        )

        IslamicQACard(
            question = "Apakah proses Reset PIN menghapus catatan transaksi atau saldo Virtual Vault saya?",
            answer = "Tidak. Verifikasi akun Google hanya membuka otorisasi pembuatan PIN baru; seluruh entri jurnal double-entry, aset, dan saldo Virtual Vault Anda di Room SQLite tetap utuh 100%.",
            reference = "Arsitektur Keamanan Data Lokal & Autentikasi Firebase Amanah Ledger"
        )

        Button(
            onClick = onOpenSecuritySettings,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Buka Pengaturan Keamanan & PIN", fontWeight = FontWeight.Bold)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 37: EKSTENSI ZAKAT KOMODITAS, PERAK FISIK & RIWAYAT MULTI-ENTRI
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicZakatCommoditiesGuideContent(
    onOpenZakatHub: () -> Unit,
    onOpenZakatMaalAccount: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Al-Baqarah: 267 & QS. Al-An'am: 141",
            arabicText = "﴿وَآتُوا حَقَّهُ يَوْمَ حَصَادِهِ﴾",
            translation = "Dan tunaikanlah haknya (zakatnya) pada hari memetik hasilnya.",
            fiqhNote = "Selain emas dan kas likuid, zakat maal juga mencakup perak fisik, pertanian (Zira'ah), peternakan (An'am), hasil tambang (Ma'din 2,5%), dan properti sewa produktif (Mustaghallat)."
        )

        IslamicStepByStepCard(
            title = "Cara Mengelola Komoditas & Riwayat Multi-Entri:",
            steps = listOf(
                "Buka Kalkulator Zakat lalu pilih tab 'Komoditas & Aset'.",
                "Pilih filter (Perak, Pertanian, Peternakan, Tambang, atau Mustaghallat) dan masukkan nilai terbaru.",
                "Aktifkan sakelar 'Sambungkan ke Rekening Zakat Wajib' agar kewajiban otomatis masuk ke target cadangan zakat.",
                "Tekan 'Simpan' untuk merekam beberapa panen, ternak, tambang, atau properti ke Riwayat Multi-Entri lengkap dengan status Lunas/Belum Lunas.",
                "Cetak hasilnya kapan saja lewat Laporan Zakat atau Ekspor PDF Resmi."
            )
        )

        IslamicQACard(
            question = "Apakah perak fisik akan dihitung ganda dengan Zakat Maal?",
            answer = "Tidak. Nilai perak fisik otomatis digabungkan ke dalam harta bersih kena Zakat Maal bersama kas dan emas fisik (tarif 2,5%), sehingga tidak pernah dihitung ganda.",
            reference = "Mesin ZakatMaalAccountEngine & ZakatCommoditiesState"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenZakatHub,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Buka Komoditas", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onOpenZakatMaalAccount,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Rekening Zakat", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 38: ISOLASI BULAN HIJRIYAH VIRTUAL INFAQ VAULT & LAPORAN PDF
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicHijriVaultIsolationGuideContent(
    onOpenVaultHistory: () -> Unit,
    onOpenZakatReport: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. At-Taubah: 103",
            arabicText = "﴿خُذْ مِنْ أَمْوَالِهِمْ صَدَقَةً تُطَهِّرُهُمْ وَتُزَكِّيهِمْ بِهَا﴾",
            translation = "Ambillah zakat/sedekah dari harta mereka guna membersihkan dan menyucikan mereka.",
            fiqhNote = "Isolasi Virtual Infaq Vault per bulan Hijriyah memudahkan pengguna melunasi kewajiban bulan lalu (misalnya Rabiul Akhir) di pertengahan bulan berikutnya (misalnya Rajab) tanpa mencampur sisa kuota."
        )

        IslamicStepByStepCard(
            title = "Langkah Isolasi & Audit Bulan Hijriyah:",
            steps = listOf(
                "Buka dialog Penyaluran Infaq Vault dari Beranda atau Riwayat Vault.",
                "Pilih bulan Hijriyah target yang ingin dilunasi (mis. Rabiul Akhir 1448 H).",
                "Tekan tombol isi otomatis sisa bulan agar nominal tepat sesuai kewajiban bulan tersebut.",
                "Sistem menyematkan tag [Periode Vault: B/T] sehingga saldo bulan lain tidak ikut terpotong.",
                "Tinjau tabel 'Rekapitulasi Isolasi Vault Infaq per Bulan Hijriyah' di Laporan PDF Resmi."
            )
        )

        IslamicQACard(
            question = "Apakah tanggal bayar transaksi tetap boleh memakai hari ini?",
            answer = "Ya. Tanggal transaksi tetap tercatat pada hari pembayaran aktual (mis. pertengahan Rajab), sementara atribusi kuota Vault otomatis dialihkan ke bulan Hijriyah yang dipilih lewat tag periode.",
            reference = "Mesin HijriVaultMonthTracker"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenVaultHistory,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Riwayat Vault", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onOpenZakatReport,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Laporan & PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
            }
        }
    }
}

