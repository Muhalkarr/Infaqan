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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import com.example.BuildConfig
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// -------------------------------------------------------------------------------------------------
// TOPIC 25: ANALISIS & AUDIT KOMPREHENSIF SLI & PERINGATAN ISRAF
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicSliAnalyticsGuideContent(onTryAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Al-Isra': 26-27 & QS. Al-Furqan: 67",
            arabicText = "﴿وَالَّذِينَ إِذَا أَنْفَقُوا لَمْ يُسْرِفُوا وَلَمْ يَقْتُرُوا وَكَانَ بَيْنَ ذَٰلِكَ قَوَامًا﴾",
            translation = "Dan orang-orang yang apabila membelanjakan (harta), mereka tidak berlebihan, dan tidak (pula) kikir, dan adalah (pembelanjaan itu) di tengah-tengah antara yang demikian.",
            fiqhNote = "Evaluasi arus pengeluaran dan perbandingan sedekah terhadap gaya hidup adalah ikhtiar menjaga keseimbangan (qawama) serta menjauhi sifat israf (berlebih-lebihan)."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Audit Komprehensif SLI & Pelacakan Angka", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("• Spiritual Liquidity Index (SLI): Infaq Vault ÷ Belanja Konsumsi — mengukur porsi sedekah dibanding gaya hidup Anda.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Rasio dari Total Pendapatan: Infaq Vault ÷ Total Pendapatan (Kasab + Non-Kasab) — memudahkan verifikasi manual dari total pemasukan.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        Text("• Rincian Pembentuk Nominal Infaq: Melacak asal angka infaq (alokasi pemasukan, round-up belanja, infaq syukur, dan sedekah langsung).", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Proyeksi Haul 354 Hari & Dana Darurat: Memprediksi saldo akhir Haul & kebutuhan likuiditas 3–12 bulan berdasarkan transaksi rutin dan histori belanja.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Kalkulator Simulasi Uji Hitung Manual: Uji coba dan cocokkan langsung angka pendapatan, konsumsi, serta target tarif infaq Anda.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        IslamicStepByStepCard(
            title = "Cara Menelusuri Audit SLI & Peringatan Israf:",
            steps = listOf(
                "Buka menu 'Analisis & Israf' dari sidebar atau tombol di bawah.",
                "Bandingkan kartu 'SLI (vs Konsumsi)' dan 'Rasio dr Pendapatan' untuk memahami dua sudut pandang rasio infaq.",
                "Buka bagian 'Rincian Pembentuk Nominal Infaq' untuk melihat sumber transaksi pembentuk saldo Vault.",
                "Gunakan 'Simulasi & Uji Hitung Audit Manual' jika ingin mencocokkan perhitungan pribadi dengan rekan atau penasihat keuangan.",
                "Tinjau kartu Proyeksi Haul & Dana Darurat serta rasio konsumsi untuk mencegah pemborosan (israf)."
            )
        )

        IslamicQACard(
            question = "Mengapa persentase SLI bisa berbeda dengan hasil bagi Infaq ÷ Total Pendapatan?",
            answer = "Karena SLI membagi total alokasi Infaq terhadap total Belanja Konsumsi (gaya hidup) agar terlihat proporsi amal terhadap konsumsi, sedangkan hitungan manual umumnya membagi Infaq terhadap Total Pendapatan. Keduanya ditampilkan berdampingan di layar Analisis.",
            reference = "Metodologi Audit Amanah Ledger & Prinsip Hisab Al-Qawama"
        )

        Button(
            onClick = onTryAction,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Buka Analisis & Audit SLI", fontWeight = FontWeight.Bold)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 26: MODUL LAPORAN ZAKAT LENGKAP (ZAKAT MAAL & ZAKAT FITRAH)
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicZakatReportGuideContent(onTryAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "HR. Bukhari No. 1503 & Muslim No. 984",
            arabicText = "«فَرَضَ رَسُولُ اللَّهِ ﷺ زَكَاةَ الْفِطْرِ صَاعًا مِنْ تَمْرٍ أَوْ صَاعًا مِنْ شَعِيرٍ عَلَى الْعَبْدِ وَالْحُرِّ وَالذَّكَرِ وَالْأُنْثَى وَالصَّغِيرِ وَالْكَبِيرِ مِنَ الْمُسْلِمِينَ»",
            translation = "Rasulullah SAW mewajibkan zakat fitrah satu sha' kurma atau satu sha' gandum atas hamba sahaya maupun orang merdeka, laki-laki maupun perempuan, kecil maupun besar dari kaum muslimin.",
            fiqhNote = "Zakat Fitrah wajib ditunaikan atas diri sendiri dan seluruh anggota keluarga yang menjadi tanggungan nafkah sebelum shalat Idul Fitri, sebagai penyuci jiwa dan santunan fakir miskin."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Rekapitulasi Zakat Maal & Zakat Fitrah Keluarga", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("• Zakat Maal Otomatis: Menggabungkan status nisab 85 gram emas dan masa kepemilikan haul (354 hari Hijriyah).", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Kalkulator Zakat Fitrah Dinamis: Hitung total kewajiban berdasarkan jumlah tanggungan jiwa (termasuk diri sendiri) × harga makanan pokok/beras lokal (2,5 kg atau 3,5 liter/jiwa).", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        Text("• Total Gabungan Kewajiban Zakat: Menyajikan estimasi total zakat siap salur agar seluruh kewajiban keluarga tidak terlewat.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        IslamicStepByStepCard(
            title = "Langkah Menggunakan Modul Laporan Zakat:",
            steps = listOf(
                "Buka menu 'Laporan Zakat (Maal & Fitrah)' di sidebar atau dari Zakat Hub.",
                "Periksa ringkasan status Zakat Maal (kekayaan bersih dibanding nilai nisab & progres haul).",
                "Masukkan jumlah anggota keluarga/tanggungan jiwa yang wajib dibayarkan Zakat Fitrahnya.",
                "Masukkan harga beras atau bahan pokok lokal per kg/liter sesuai domisili Anda.",
                "Simpan konfigurasi dan gunakan hasil laporan sebagai acuan penyaluran zakat keluarga."
            )
        )

        IslamicQACard(
            question = "Bolehkah Zakat Fitrah ditunaikan dalam bentuk uang senilai harga beras lokal?",
            answer = "Menurut madzhab Hanafi dan ketetapan BAZNAS/MUI di Indonesia, menunaikan Zakat Fitrah dengan uang yang senilai harga makanan pokok setempat diperbolehkan demi kemaslahatan mustahiq, dengan takaran standar 2,5 kg (atau 3,5 liter) beras per jiwa.",
            reference = "SK Ketua BAZNAS & Panduan Zakat Fitrah Kemenag RI"
        )

        Button(
            onClick = onTryAction,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Default.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Buka Laporan Zakat (Maal & Fitrah)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 27: PUSAT NOTIFIKASI & PENGINGAT SYARIAH TERKUSTOMISASI
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicInfaqNotificationGuideContent(onTryAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Al-Baqarah: 148 & HR. Bukhari No. 2400",
            arabicText = "﴿فَاسْتَبِقُوا الْخَيْرَاتِ﴾",
            translation = "Maka berlomba-lombalah kamu dalam berbuat kebaikan (dan menunaikan amanah tepat waktu).",
            fiqhNote = "Menyegerakan infaq/sedekah harian, melunasi janji hutang Qardh sesuai jatuh tempo, dan menunaikan zakat tepat saat masuk Haul adalah ikhtiar menjaga amanah harta."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("3 Pilar Pengingat Otomatis & Kustom Penuh", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("• Pengingat Infaq Harian & Virtual Vault: Pilih jadwal harian atau mingguan (misal Jumat pagi), tentukan jam/menit presisi, serta atur target infaq.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Pengingat Jatuh Tempo Hutang Qardh: Aktifkan alarm H-1 s/d H-14 sebelum tenggat pelunasan agar tidak lalai membayar kewajiban.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        Text("• Pengingat Jadwal Haul Zakat: Dapatkan notifikasi berkala menjelang genap 1 tahun haul (Hijriyah/Masehi) berdasarkan data saldo nisab Anda.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Kontrol Izin & Uji Coba Instan: Dilengkapi dialog permintaan izin notifikasi Android 13+ dan tombol kirim tes notifikasi per kategori.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        IslamicStepByStepCard(
            title = "Langkah Mengatur Pusat Notifikasi Terkustomisasi:",
            steps = listOf(
                "Buka menu 'Notifikasi & Pengingat' dari Sidebar atau 'Pengaturan Terpusat'.",
                "Izinkan akses notifikasi perangkat (POST_NOTIFICATIONS) saat diminta sistem Android.",
                "Atur sakelar serta jadwal masing-masing pengingat: Infaq Harian / Vault, Jatuh Tempo Qardh (atur hari H-N), dan Jadwal Haul Zakat.",
                "Sesuaikan jam, menit, pesan pengingat, serta preferensi getar atau mode sunyi malam hari.",
                "Ketuk tombol uji notifikasi untuk memverifikasi alarm WorkManager berjalan akurat di latar belakang."
            )
        )

        IslamicQACard(
            question = "Apakah pengingat Qardh dan Haul Zakat menyesuaikan data keuangan saya secara real-time?",
            answer = "Ya. Worker latar belakang memeriksa posisi hutang/piutang Qardh aktif yang belum lunas serta progres masa haul harta nisab dari database Room Anda sebelum menampilkan pengingat yang relevan.",
            reference = "Adab Pelunasan Hutang & Manajemen Pengingat Amanah Ledger"
        )

        Button(
            onClick = onTryAction,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Buka Pusat Notifikasi & Pengingat", fontWeight = FontWeight.Bold)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 28: ZAKAT PERNIAGAAN & PORTOFOLIO SAHAM SYARIAH
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicBusinessZakatGuideContent(onTryAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "HR. Abu Dawud No. 1562 (Hadits Samurah bin Jundab RA)",
            arabicText = "«أَمَّا بَعْدُ، فَإِنَّ رَسُولَ اللَّهِ ﷺ كَانَ يَأْمُرُنَا أَنْ نُخْرِجَ الصَّدَقَةَ مِنَ الَّذِي نُعِدُّ لِلْبَيْعِ»",
            translation = "Sesungguhnya Rasulullah SAW memerintahkan kami untuk mengeluarkan zakat dari barang-barang yang kami persiapkan untuk diperjualbelikan.",
            fiqhNote = "Zakat Tijarah (perniagaan) dihitung dari aset lancar usaha yang berputar (kas dagang + persediaan barang + piutang lancar − hutang jangka pendek jatuh tempo) dengan kadar 2,5% bila mencapai nisab 85 gram emas dan haul 1 tahun."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.BusinessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Instrumen Zakat Usaha & Efek Syariah (DES)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("• Rumus Aset Bersih Dagang: (Modal Kerja Tunai + Nilai Stok Barang + Piutang Lancar) − Hutang Jatuh Tempo.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Aset Tetap Tidak Dizakati: Ruko, mesin produksi, dan kendaraan operasional tidak masuk hitungan objek zakat perniagaan.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Saham & Investasi Syariah: Evaluasi portofolio Daftar Efek Syariah (DES) agar bersih dari pendapatan non-halal melalui cleansing.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        IslamicStepByStepCard(
            title = "Cara Menghisab Zakat Perniagaan & Saham:",
            steps = listOf(
                "Buka menu 'Zakat Perniagaan & Saham' di sidebar Mode Lengkap.",
                "Masukkan saldo kas usaha, nilai pasar stok barang siap jual, dan piutang dagang tertagih.",
                "Kurangi dengan kewajiban hutang operasional jangka pendek yang jatuh tempo saat haul.",
                "Bandingkan total aset bersih usaha terhadap nisab 85 gram emas untuk melihat kewajiban zakat 2,5%."
            )
        )

        IslamicQACard(
            question = "Apakah nilai stok barang dihitung berdasarkan harga beli atau harga jual?",
            answer = "Mayoritas ulama dan standar akuntansi zakat (AAOIFI & BAZNAS) menilai persediaan barang dagang berdasarkan harga jual pasar wajar pada tanggal jatuh tempo haul.",
            reference = "Standar Akuntansi Zakat AAOIFI No. 9 & Panduan BAZNAS"
        )

        Button(
            onClick = onTryAction,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Default.BusinessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Buka Zakat Perniagaan & Saham", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 29: PELACAK EMAS BAZNAS & AUDIT KEPATUHAN SYARIAH
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicGoldAndShariahAuditGuideContent(
    onOpenGoldTracker: () -> Unit,
    onOpenShariahAudit: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Al-Baqarah: 275 & HR. Muslim No. 1015",
            arabicText = "﴿وَأَحَلَّ اللَّهُ الْبَيْعَ وَحَرَّمَ الرِّبَا﴾",
            translation = "Padahal Allah telah menghalalkan jual beli dan mengharamkan riba.",
            fiqhNote = "Menjaga kemurnian harta meliputi dua aspek: memastikan akurasi batas nisab (acuan harga emas) dan mengaudit seluruh catatan agar bebas dari unsur riba, gharar, dan maysir."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Dua Modul Pengawasan: Pelacak Emas & Audit Syariah", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("• Pelacak Emas & Nisab BAZNAS: Pantau dan perbarui harga emas murni per gram sesuai ketetapan BAZNAS terbaru agar ambang batas 85g selalu akurat.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Audit Kepatuhan Syariah (Health Check): Memindai transaksi buku kas untuk memeriksa kecukupan alokasi infaq, keseimbangan neraca, pemenuhan akad, dan deteksi kategori bermasalah (syubhat/riba).", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        IslamicStepByStepCard(
            title = "Langkah Menjalankan Audit & Pembaruan Nisab:",
            steps = listOf(
                "Buka 'Pelacak Emas & Nisab BAZNAS' secara berkala untuk menyesuaikan harga emas acuan terkini.",
                "Buka 'Audit Kepatuhan Syariah' untuk menjalankan pemeriksaan kesehatan finansial syariah secara menyeluruh.",
                "Tinjau skor kepatuhan dan rekomendasi perbaikan bila ada transaksi non-kasab atau dana Vault yang belum disalurkan."
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenGoldTracker,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Pelacak Emas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
            }
            Button(
                onClick = onOpenShariahAudit,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Audit Syariah", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 30: KUSTOMISASI MODUL, KATEGORI & LOGIKA SYARIAH
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicRulesAndCustomizationGuideContent(
    onOpenShariahRules: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "Kaidah Fiqhiyyah Al-Taisir",
            arabicText = "«المَشَقَّةُ تَجْلِبُ التَّيْسِيرَ»",
            translation = "Kesulitan itu mendatangkan kemudahan.",
            fiqhNote = "Setiap rumah tangga dan usaha memiliki kebutuhan pembukuan yang unik. Aplikasi membolehkan Anda menyesuaikan parameter hisab, menyembunyikan modul yang tidak dipakai, serta menambah pos pengeluaran pribadi."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("3 Lapisan Personalisasi Amanah Ledger", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("1. Pusat Kustomisasi Logika Syariah (Rules Studio): Sesuaikan parameter kadar zakat, pendekatan bruto/netto, batas nisab, dan ambang batas israf.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("2. Kustomisasi Modul & Fitur (24 Sakelar): Pilih preset Simpel/Perniagaan/Komprehensif atau aktifkan fitur tertentu saja sesuai kebutuhan.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("3. Kategori Pengeluaran Kustom: Tambah atau sembunyikan akun pos pengeluaran agar buku kas lebih ringkas dan akurat.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenShariahRules,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Rules Studio", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Pengaturan Modul", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 31: ARSIP BUKTI STRUK & KUITANSI DIGITAL
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicReceiptArchiveGuideContent(onTryAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Al-Baqarah: 282",
            arabicText = "﴿ذَٰلِكُمْ أَقْسَطُ عِنْدَ اللَّهِ وَأَقْوَمُ لِلشَّهَادَةِ وَأَدْنَىٰ أَلَّا تَرْتَابُوا﴾",
            translation = "Yang demikian itu lebih adil di sisi Allah dan lebih menguatkan persaksian serta lebih dekat kepada tidak (menimbulkan) keraguanmu.",
            fiqhNote = "Menyimpan bukti transaksi berupa nota, faktur, atau kuitansi digital memperkuat akuntabilitas pembukuan pribadi, keluarga, maupun usaha."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Galeri Bukti Struk & Kuitansi Terintegrasi", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Text(
                    text = "Saat mencatat transaksi baru atau menyunting jurnal, Anda dapat melampirkan foto struk langsung dari kamera atau galeri tanpa izin penyimpanan berlebih. Semua lampiran terhimpun rapi di menu Arsip Bukti Struk.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }
        }

        IslamicStepByStepCard(
            title = "Langkah Mengarsipkan Struk Belanja:",
            steps = listOf(
                "Buka form 'Catat Transaksi Baru' lalu pilih lampirkan foto struk/nota.",
                "Ambil gambar dengan kamera atau pilih foto nota melalui Photo Picker aman.",
                "Simpan transaksi; gambar akan tertaut otomatis ke entri jurnal terkait.",
                "Kunjungi menu 'Arsip Bukti Struk Transaksi' kapan saja untuk meninjau kembali dokumen belanja Anda."
            )
        )

        Button(
            onClick = onTryAction,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Buka Arsip Bukti Struk", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 32: WIDGET LAYAR UTAMA & TEMA TAMPILAN
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicWidgetsAndThemeGuideContent(onTryAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "HR. Muslim No. 91",
            arabicText = "«إِنَّ اللَّهَ جَمِيلٌ يُحِبُّ الْجَمَالَ»",
            translation = "Sesungguhnya Allah itu Maha Indah dan mencintai keindahan.",
            fiqhNote = "Tampilan yang nyaman dipandang, rapi, dan akses cepat dari layar utama ponsel membantu menjaga semangat konsistensi dalam beramal serta mencatat keuangan."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("4 Widget Layar Utama Interaktif & Tema Visual", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("• Widget Ringkasan Kas: Saldo likuid & total aset, arus masuk/keluar bulanan, tombol privasi pintar, dan pintasan Catat (+) instan.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Widget Sedekah Subuh: Pantau streak, indikator 7 hari terakhir, dan catat kilat +Rp 10rb sekali ketuk langsung dari beranda.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Widget Target Ibadah: Pantau progres tabungan Qurban/Umroh lengkap dengan tombol < > untuk mengganti target langsung di widget.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Widget Brankas Infaq & Zakat: Pantau saldo Virtual Infaq Vault, progres Nisab Emas 85g, serta estimasi Zakat Maal 2.5% real-time.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Sinkronisasi Tema & Privasi Pintar: Seluruh widget otomatis mengikuti 7 tema (termasuk Protokol Taktis Gelap/Terang) dan menyamarkan nominal saat Mode Privasi atau Kunci PIN aktif.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        IslamicStepByStepCard(
            title = "Cara Memasang Widget & Mengubah Tema:",
            steps = listOf(
                "Tekan lama area kosong di layar utama (Home Screen) Android Anda, lalu pilih 'Widget'.",
                "Cari 'AmanahLedger' dan seret widget Ringkasan Kas, Sedekah Subuh, Target Ibadah, atau Brankas Infaq & Zakat ke layar.",
                "Untuk mengganti tema, skala teks, atau sensor privasi widget, buka 'Pengaturan Terpusat' → 'Tema & Privasi'."
            )
        )

        Button(
            onClick = onTryAction,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Buka Pengaturan Tema & Tampilan", fontWeight = FontWeight.Bold)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 33: RIWAYAT VERSI, CATATAN RILIS LOKAL & STRATEGI SEMVER
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicVersionHistoryGuideContent(onTryAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "Prinsip Itqan & Dokumentasi Amanah (QS. Al-Baqarah: 282)",
            arabicText = "﴿يَا أَيُّهَا الَّذِينَ آمَنُوا إِذَا تَدَايَنتُم بِدَيْنٍ إِلَىٰ أَجَلٍ مُّسَمًّى فَاكْتُبُوهُ﴾",
            translation = "Wahai orang-orang yang beriman, apabila kamu bermuamalah secara tertib hingga waktu tertentu, hendaklah kamu menuliskannya dengan benar...",
            fiqhNote = "Mendokumentasikan setiap pembaruan sistem, aturan hisab zakat, serta histori perubahan versi secara rapi adalah bentuk transparansi (tabayyun) dan profesionalisme (itqan)."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Versi Aktif: v${BuildConfig.VERSION_NAME} (Kode ${BuildConfig.VERSION_CODE})", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("• Semantic Versioning (MAJOR.MINOR.PATCH): Kenaikan versi ditentukan otomatis berdasarkan pesan Git Conventional Commits (`feat!:` / `BREAKING CHANGE` → MAJOR, `feat:` → MINOR, `fix:` → PATCH).", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("• Kode Versi Monotonik (versionCode): Dijamin selalu naik agar pembaruan paket Android (APK/AAB) tetap aman dan kompatibel.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        Text("• Satu Sumber Kebenaran (Single Source of Truth): Catatan rilis lokal pada berkas assets/release_notes.json menyuplai layar Riwayat Versi sekaligus tab Changelog di Pusat Masukan.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        IslamicStepByStepCard(
            title = "Cara Meninjau Versi & Simulasi SemVer:",
            steps = listOf(
                "Buka menu 'Riwayat Versi & SemVer' dari Sidebar atau 'Pengaturan Terpusat'.",
                "Lihat versi aktif BuildConfig (v${BuildConfig.VERSION_NAME}), sumber versi (${BuildConfig.VERSION_SOURCE}), dan rincian versionCode.",
                "Uji simulasi aturan SemVer secara langsung dengan memasukkan contoh pesan commit (`feat:`, `fix:`, atau `feat!:`).",
                "Telusuri garis waktu catatan rilis dari v0.1.0 hingga v${BuildConfig.VERSION_NAME} yang bersumber langsung dari assets/release_notes.json."
            )
        )

        IslamicQACard(
            question = "Bagaimana jika perangkat build tidak memiliki folder .git?",
            answer = "Sistem gradle secara otomatis menggunakan fallback aman dari manifest `assets/release_notes.json` (baseVersion & baseVersionCode) sehingga BuildConfig.VERSION_NAME dan Changelog selalu konsisten.",
            reference = "Konvensi Semantic Versioning 2.0.0 & Conventional Commits 1.0.0"
        )

        Button(
            onClick = onTryAction,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Buka Layar Riwayat Versi & SemVer", fontWeight = FontWeight.Bold)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 39: PUSTAKA AL-QUR'AN, HADITS SHAHIH, QAWA'ID FIQHIYYAH & MARKA KAJIAN
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicFiqhLibraryAndBookmarksGuideContent(onTryAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Al-Isra': 9 & Kaidah Al-Umuru bi Maqashidiha",
            arabicText = "﴿إِنَّ هَٰذَا الْقُرْآنَ يَهْدِي لِلَّتِي هِيَ أَقْوَمُ﴾",
            translation = "Sesungguhnya Al-Qur'an ini memberikan petunjuk kepada (jalan) yang lebih lurus.",
            fiqhNote = "Seluruh transaksi, hisab zakat, dan manajemen qardh di Amanah Ledger merujuk langsung kepada dalil Al-Qur'an, Hadits Shahih, dan Qawa'id Fiqhiyyah serta Ijma' Ulama."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Apa yang Tersedia di Pusat Fiqh & Muamalah?", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("• Tab Al-Qur'an Terpisah: Ayat lengkap dengan teks Arab RTL, transliterasi, terjemahan penuh, Asbabun Nuzul, tafsir muamalah & sumber takhrij.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Tab Hadits Shahih: 30+ hadits muamalah lengkap sanad, rawi, asbabul wurud, dan syarah aplikasi nyata.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Tab Qawa'id & Ijma': 16 kaidah fiqih muamalah dan ijma' ulama sebagai dasar pertimbangan hukum kontemporer.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("• Marka (Bookmark), Catatan Kajian Pribadi & Rujukan Silang: Tandai dalil favorit, tulis catatan tafsir pribadi, dan buka rujukan silang langsung dari layar Zakat Maal, Haul, serta Qardh.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        IslamicStepByStepCard(
            title = "Cara Menyimpan Marka & Membuka Rujukan Silang:",
            steps = listOf(
                "Buka 'Fiqh & Muamalah' lalu pilih tab Al-Qur'an, Hadits, atau Qawa'id.",
                "Ketuk ikon Marka (Bookmark) untuk menyimpan dalil atau ikon Catatan untuk menulis ringkasan kajian pribadi.",
                "Gunakan chip 'Tersimpan' untuk memfilter dalil yang sudah Anda tandai.",
                "Dari layar Zakat Maal, Haul & Nisab, atau Qardh, ketuk ikon buku di bilah atas untuk memunculkan dalil terkait seketika."
            )
        )

        Button(
            onClick = onTryAction,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Buka Pusat Fiqh & Al-Qur'an", fontWeight = FontWeight.Bold)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 40: NOTIFIKASI HAUL ZAKAT & TUNGGAKAN VAULT HIJRIYAH LATAR BELAKANG
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicHaulAndHijriBackgroundAlertsGuideContent(onTryAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "HR. Ibnu Majah No. 1792 & Prinsip Bersegera Menunaikan Hak",
            arabicText = "﴿وَسَارِعُوا إِلَىٰ مَغْفِرَةٍ مِنْ رَبِّكُمْ﴾",
            translation = "Dan bersegeralah kamu kepada ampunan dari Tuhanmu...",
            fiqhNote = "Penundaan kewajiban zakat setelah genap Haul tanpa uzur syar'i dilarang. Peringatan hitung mundur Haul dan tunggakan bulan Hijriyah menjaga agar amanah tertunaikan tepat waktu."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sistem Peringatan Proaktif Latar Belakang", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("• Banner Hitung Mundur Haul: Menampilkan sisa hari menuju jatuh tempo haul, proyeksi nominal wajib zakat, dan kekurangan cadangan rekening.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Deteksi Tunggakan Bulan Hijriyah: Menemukan alokasi Infaq Vault dari bulan Hijriyah terdahulu (misal Rabiul Akhir saat masuk Rajab) yang belum lunas.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("• Worker Latar Belakang & Kartu Dashboard: WorkManager otomatis mengirim notifikasi momentum Ayyamul Bidh/Ramadan/Dzulhijjah serta tunggakan Hijriyah tanpa membuka aplikasi.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Button(
            onClick = onTryAction,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Atur Jadwal Notifikasi Haul & Hijriyah", fontWeight = FontWeight.Bold)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 41: AUDIT TRIAL BALANCE, JADWAL HIJRIYAH RUTIN & PDF KUSTOM
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicReconciliationAndHijriRecurringGuideContent(
    onOpenMultiWallet: () -> Unit,
    onOpenRecurring: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Al-Baqarah: 282 & Prinsip Akuntansi Berpasangan (Hisab)",
            arabicText = "﴿ذَٰلِكُمْ أَقْسَطُ عِندَ اللَّهِ وَأَقْوَمُ لِلشَّهَادَةِ﴾",
            translation = "Yang demikian itu lebih adil di sisi Allah dan lebih menguatkan persaksian...",
            fiqhNote = "Audit kesetimbangan Debit = Kredit memastikan tidak ada selisih tak tercatat, sedangkan jadwal rutin berbasis bulan Hijriyah membantu konsistensi infaq bulanan."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Keandalan Pembukuan & Otomasi Hijriyah", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("• Audit Trial Balance & Rekonsiliasi Dompet: Ketuk ikon ceklis faktual di layar Multi-Kantong untuk memeriksa total Debit vs Kredit dan anomali saldo negatif.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Jadwal Rutin Berbasis Bulan Hijriyah: Aktifkan sakelar 'Ikuti Bulan Hijriyah' saat membuat jadwal rutin agar eksekusi jatuh pada tanggal 1–29 Hijriyah.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("• Sakelar Kustom PDF & Pengingat Cadangan: Pilih bagian PDF (kutipan Qur'an/Hadits, rekap Hijriyah, komoditas, trial balance) dan pantau usia cadangan JSON lokal.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenMultiWallet,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Audit Dompet", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onOpenRecurring,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Jadwal Hijriyah", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 42: OCR STRUK OTOMATIS, IMPOR CSV BANK & SPLIT POS PENGELUARAN
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicOcrCsvSplitGuideContent(onTryAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Al-Baqarah: 282 & Kaidah Ketelitian Pencatatan",
            arabicText = "﴿وَلَا تَسْأَمُوا أَن تَكْتُبُوهُ صَغِيرًا أَوْ كَبِيرًا إِلَىٰ أَجَلِهِ﴾",
            translation = "Dan janganlah kamu bosan menuliskannya, baik kecil maupun besar sampai batas waktu pembayarannya.",
            fiqhNote = "Memanfaatkan pemindai OCR struk, impor mutasi bank CSV, dan pemecahan pos (Split Expense) memastikan setiap rupiah terekam rapi tanpa beban ketik manual."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("3 Percepatan Pencatatan Transaksi Harian", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("• Scan Struk via Photo Picker + ML Kit: Pilih foto struk belanja; teks nominal, tanggal, dan nama toko langsung diekstrak on-device ke formulir transaksi.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Impor Mutasi Rekening CSV: Unggah berkas mutasi bank (.csv) via SAF, tinjau pratinjau baris, sesuaikan kategori, lalu impor sekaligus menjadi jurnal berimbang.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("• Split Pos Pengeluaran: Pecah satu bukti pembayaran menjadi beberapa pos pengeluaran (misal Belanja Pangan + Kebutuhan Rumah) secara akurat.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Button(
            onClick = onTryAction,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Coba Catat / Scan Struk / Impor CSV", fontWeight = FontWeight.Bold)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 43: MULTI-MATA UANG, DIFF RESTORE, AUTO BACKUP & KAS KELUARGA
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicMultiCurrencyAndFamilySyncGuideContent(
    onOpenMultiWallet: () -> Unit,
    onOpenBackupRestore: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Al-Ma'idah: 2 & Prinsip Amanah Kebersamaan",
            arabicText = "﴿وَتَعَاوَنُوا عَلَى الْبِرِّ وَالتَّقْوَىٰ﴾",
            translation = "Dan tolong-menolonglah kamu dalam (mengerjakan) kebajikan dan takwa...",
            fiqhNote = "Transparansi kas keluarga, konversi valas terukur ke Rupiah, serta pratinjau perubahan sebelum restore menjaga keselamatan data finansial lintas perangkat."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Valas Terukur, Pratinjau Diff & Kolaborasi Keluarga", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("• Multi-Mata Uang per Dompet: Tetapkan mata uang USD, SAR, MYR, SGD, EUR, GBP, JPY, atau AUD beserta kurs konversi IDR manual yang selalu terlihat pada total likuiditas.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Visual Diff Sebelum Restore & Auto Cloud Backup: Lihat ringkasan entri baru, diperbarui, atau dihapus sebelum menimpa ledger lokal, serta aktifkan auto backup cloud terdebounce 4 detik.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("• Kas Keluarga Bersama: Buat grup keluarga atau gabung dengan kode undangan aman di tab Kas Keluarga untuk berbagi catatan pemasukan/pengeluaran rumah tangga.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenMultiWallet,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Dompet Valas", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onOpenBackupRestore,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Sync & Keluarga", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// TOPIC 44: PUSAT KEWAJIBAN IBADAH, ANALITIK MOM HIJRIYAH & KUIS FIQIH
// -------------------------------------------------------------------------------------------------
@Composable
fun TopicIbadahMomAnalyticsQuizGuideContent(
    onOpenIbadahObligations: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenIslamicGrounding: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IslamicDalilCard(
            source = "QS. Al-Baqarah: 184 & QS. Al-Ma'idah: 89",
            arabicText = "﴿وَعَلَى الَّذِينَ يُطِيقُونَهُ فِدْيَةٌ طَعَامُ مِسْكِينٍ﴾",
            translation = "Dan wajib bagi orang-orang yang berat menjalankannya (jika mereka tidak berpuasa) membayar fidyah, (yaitu): memberi makan seorang miskin.",
            fiqhNote = "Selain zakat, tanggungan ibadah seperti Fidyah, Kafarat, Wakaf Produktif, dan Qurban memerlukan hisab tertib sekaligus penguasaan dalil fiqih muamalah."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ibadah Terhitung, Tren Hijriyah & Kuis Penguasaan", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("• Pusat Kewajiban Ibadah: Hitung Fidyah harian, Kafarat (10/60 miskin), proyeksi manfaat Wakaf Produktif, serta patungan Qurban 1/7 Sapi lalu catat langsung ke jurnal.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Perbandingan Bulan Hijriyah (MoM): Pantau pertumbuhan persentase pemasukan, belanja, dan infaq antarbulan Qamariyah di layar Analisis & Israf.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("• Kartu Hafalan & Kuis Fiqih: Pelajari ulang intisari Al-Qur'an, Hadits, dan Qawa'id lewat Flashcards atau uji pemahaman Anda pada Kuis 15+ soal.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onOpenIbadahObligations,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Hub Ibadah", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onOpenAnalytics,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("MoM Hijriyah", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onOpenIslamicGrounding,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Kuis Fiqih", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TopicV213ReportsBookmarksFamilyGuideContent(
    onOpenExportReport: () -> Unit,
    onOpenIslamicGrounding: () -> Unit,
    onOpenBackupRestore: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Rilis v2.13.0 menyatukan pelaporan PDF/CSV terbaru, pustaka kajian 9 tab dengan Penanda Terpadu & progres kuis, serta kendali anggaran dan peran anggota pada Kas Keluarga.",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sorotan Alur Kerja v2.13.0", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("• PDF & CSV Valas, Ibadah & Hijriyah: Aktifkan sakelar Kewajiban Ibadah (Fidyah, Kafarat, Wakaf, Qurban) dan Dompet Valas pada Ekspor Laporan PDF. Seluruh ekspor CSV kini otomatis menyertakan Tanggal Hijriah, kurs valas editable, dan ekuivalen IDR.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• 9 Tab Fiqh, Bookmark Terpadu & Progres Kuis: Gunakan ikon Bookmark ber-badge di kanan atas layar Fiqh & Muamalah untuk mengelola penanda & catatan belajar lintas Al-Qur'an, Hadits, Qawa'id, dan Glosarium. Di Tab Kuis Fiqih, pantau streak harian, skor terbaik, dan penguasaan kategori dalil.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("• Kas Keluarga: Anggaran & Peran Anggota: Pengurus utama keluarga kini dapat menetapkan batas pengeluaran bulanan bersama, melihat kontribusi per anggota, dan membatasi anggota tertentu ke mode Hanya Baca yang diamankan langsung oleh aturan Cloud Firestore.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onOpenExportReport,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Ekspor", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onOpenIslamicGrounding,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Fiqh 9 Tab", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onOpenBackupRestore,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Keluarga", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TopicV214VoiceMarketFamilyWidgetsGuideContent(
    onOpenAddTransaction: () -> Unit,
    onOpenIslamicGrounding: () -> Unit,
    onOpenBackupRestore: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Rilis v2.14.0 menghadirkan pencatatan suara & template cepat, sinkronisasi emas/valas opsional, target & persetujuan Kas Keluarga, review soal salah & kartu dalil, serta dua widget layar utama baru.",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sorotan Alur Kerja v2.14.0", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("• Voice Quick-Log & Template Favorit: Di layar Tambah Transaksi, tekan tombol Suara/Teks untuk mengucapkan atau mengetik kalimat alami (mis. \"Beli makan siang 35 ribu\"). Simpan transaksi rutin sebagai chip template favorit.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Sinkron Online Emas & Valas: Perbarui harga emas dan kurs mata uang asing langsung dari tombol Sinkron Online. Seluruh nilai tetap bisa diedit manual saat offline.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Kas Keluarga: Target & Persetujuan: Pengurus utama dapat menetapkan ambang nominal persetujuan pengeluaran, meninjau antrean Setuju/Tolak, mengelola Target Tabungan Bersama, serta mencabut akses anggota.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("• Ulang Soal Salah, Kartu Dalil & 2 Widget Baru: Latih ulang soal kuis yang pernah salah, bagikan kartu dalil emerald/emas dari Flashcard atau Bookmark, dan pasang widget Hitung Mundur Haul serta Anggaran Kas Keluarga di beranda ponsel.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onOpenAddTransaction,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Catat Cepat", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onOpenIslamicGrounding,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Kuis & Dalil", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onOpenBackupRestore,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Keluarga", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TopicV215SearchAdaptiveFamilyWorkerFatwaGuideContent(
    onOpenDashboard: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenIslamicGrounding: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Rilis v2.15.0 menambahkan Pencarian Global & aksi geser jurnal, tata letak adaptif tablet/foldable, ekspor PDF/CSV & kartu QR Kas Keluarga, sinkronisasi harian latar belakang, riwayat Fatwa AI offline, serta pembaca suara TTS Bahasa Indonesia.",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sorotan Alur Kerja v2.15.0", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("• Pencarian Global & Swipe Jurnal: Ketuk ikon kaca pembesar di Beranda untuk mencari transaksi, target, qardh, dan dalil. Geser baris jurnal ke kanan untuk Edit atau ke kiri untuk Hapus.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Tata Letak Adaptif Tablet & Foldable: Saat jendela melebar (≥840dp), navigasi bawah otomatis berubah menjadi NavigationRail di sisi kiri dengan lebar konten terpusat.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Ekspor PDF/CSV & Kartu QR Kas Keluarga: Unduh laporan keluarga lengkap (anggaran, target bersama, kontribusi, persetujuan) dan bagikan kartu undangan QR PNG 900×1120.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("• Sinkron Harian, Riwayat Fatwa AI & TTS: Aktifkan sinkron emas harian otomatis di layar Harga Emas & Nisab, simpan jawaban Fatwa AI untuk dibaca offline, dan dengarkan Flashcard atau Fatwa dengan tombol suara Bahasa Indonesia.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onOpenDashboard,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Beranda", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onOpenBackupRestore,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Keluarga", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onOpenIslamicGrounding,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Fatwa & TTS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TopicV216QrTwoPaneTtsSimulatorSyncGuideContent(
    onOpenAnalytics: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenIslamicGrounding: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Rilis v2.16.0 mempermudah bergabung ke Kas Keluarga lewat pemindaian QR, menambah filter & Undo jurnal Beranda, menghadirkan tata letak tablet two-pane pada Zakat/Fiqh, suara TTS Al-Qur'an & Hadits, simulator skenario What-If, serta sakelar sinkron valas harian.",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sorotan Fitur v2.16.0", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("• Scan Kamera & Pilih Gambar QR Keluarga: Di tab Kas Keluarga (Cadangan & Sync), gunakan tombol Kamera atau Galeri untuk membaca kartu QR undangan tanpa mengetik manual.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Filter Jurnal & Snackbar Undo: Saring log Beranda berdasarkan jenis (Masuk/Keluar/Infaq) dan waktu (Hari Ini/7/30 Hari). Jika terhapus, ketuk 'Urungkan' di Snackbar untuk memulihkan seketika.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• Tablet Two-Pane & TTS Al-Qur'an/Hadits: Layar lebar ≥840dp menampilkan panel tab vertikal di Zakat Hub & Fiqh, serta ikon speaker di tiap kartu ayat & hadits.", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("• Simulator What-If & Sinkron Valas Harian: Uji efek tabungan ekstra, hemat belanja, dan harga emas di Analitik, lalu atur sinkron valas & alert persetujuan harian di Pengaturan Notifikasi / Multi-Dompet.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onOpenAnalytics,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Simulator", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onOpenBackupRestore,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Scan QR", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onOpenIslamicGrounding,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("TTS Dalil", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}


