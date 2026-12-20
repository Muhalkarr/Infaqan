package com.example.core.grounding

import androidx.compose.runtime.Immutable
import com.example.presentation.screens.FinancialLiterature
import com.example.presentation.screens.GroundedRuling

enum class GlossaryCategory(val label: String) {
    AKAD_SYARIAH("Akad Syariah"),
    LARANGAN_SYARIAH("Larangan Syariah"),
    RASIO_FINANSIAL("Rasio & Literasi"),
    ZISWAF_WARIS("ZISWAF & Waris")
}

@Immutable
data class FinancialGlossaryEntry(
    val id: String,
    val term: String,
    val secondaryLabel: String, // Arab / Latin / English
    val category: GlossaryCategory,
    val shortDefinition: String,
    val detailedExplanation: String,
    val formulaOrIndicator: String? = null,
    val referenceSource: String,
    val tags: List<String>
)

/**
 * Ekspansi terpadu sumber wawasan finansial Islam & literasi keuangan modern:
 * - Fatwa & ketentuan fiqih kontemporer (Melengkapi tab Ensiklopedia)
 * - Literatur klasik, regulasi global/nasional, & kerangka manajemen keuangan modern (Melengkapi tab Pustaka)
 * - Glosarium akad, larangan syariah, istilah ZISWAF & rasio kesehatan finansial keluarga
 */
object FinancialInsightsDatabase {

    val extraGroundedRulings: List<GroundedRuling> = listOf(
        GroundedRuling(
            id = "wakaf_tunai_produktif",
            title = "Wakaf Tunai & Wakaf Uang Produktif",
            category = "ZAKAT",
            authority = "Fatwa Komisi Fatwa MUI (2002) & UU No. 41/2004",
            referenceNumber = "Fatwa MUI Tanggal 11 Mei 2002 & UU No. 41/2004 Pasal 28",
            summary = "Wakaf uang adalah wakaf yang dilakukan dalam bentuk uang tunai secara produktif di mana nilai pokok uang wajib tetap lestari dan hanya imbal hasilnya yang disalurkan kepada mauquf 'alaih.",
            detailedRuling = "Ketentuan hukum wakaf uang menurut Fatwa MUI dan UU No. 41 Tahun 2004: 1) Wakaf uang (cash waqf) hukumnya jawaz (boleh). 2) Wakaf uang hanya boleh disalurkan melalui Lembaga Keuangan Syariah Penerima Wakaf Uang (LKS-PWU) dan nazhir terdaftar di BWI. 3) Nilai pokok wakaf uang wajib dijamin kelestariannya, tidak boleh dijual, dihibahkan, diwariskan, atau habis dikonsumsi. 4) Imbal hasil investasi syariah (seperti sukuk, deposito mudharabah, atau usaha sektor riil) digunakan untuk kepentingan umat seperti pendidikan, kesehatan, air bersih, dan modal usaha dhuafa.",
            calculationFormula = "Manfaat Tahunan = Pokok Wakaf Lestari x Estimasi Imbal Hasil Syariah (%/tahun)",
            tags = listOf("wakaf", "wakaf uang", "wakaf produktif", "bwi", "uu 41", "amal jariyah"),
            dalilSource = "HR. Muslim No. 1631 & HR. al-Bukhari No. 2737",
            dalilArabic = "إِذَا مَاتَ الْإِنْسَانُ انْقَطَعَ عَنْهُ عَمَلُهُ إِلَّا مِنْ ثَلَاثَةٍ: إِلَّا مِنْ صَدَقَةٍ جَارِيَةٍ، أَوْ عِلْمٍ يُنْتَفَعُ بِهِ، أَوْ وَلَدٍ صَالِحٍ يَدْعُو لَهُ",
            dalilTranslation = "Apabila anak Adam meninggal dunia, maka terputuslah amalnya kecuali tiga perkara: sedekah jariyah (wakaf), ilmu yang bermanfaat, atau anak shalih yang mendoakannya. (HR. Muslim No. 1631)."
        ),
        GroundedRuling(
            id = "fidyah_kafarat_hukum",
            title = "Fidyah Puasa & Kafarat Pelanggaran Ibadah",
            category = "ZAKAT",
            authority = "Al-Qur'an, Hadits Muttafaq 'Alaih & SK BAZNAS",
            referenceNumber = "QS. Al-Baqarah: 184, QS. Al-Ma'idah: 89 & SK BAZNAS",
            summary = "Kewajiban memberi makan fakir miskin sebagai pengganti puasa bagi yang uzur tetap (Fidyah: 1 mud/porsi per hari) atau penebus pelanggaran syar'i tertentu (Kafarat: 10 atau 60 orang miskin).",
            detailedRuling = "Rincian kewajiban finansial fidyah dan kafarat: 1) Fidyah wajib bagi lansia lemah, penderita sakit menahun tanpa harapan sembuh, serta ibu hamil/menyusui menurut perincian fuqaha, sebesar 1 mud bahan pangan pokok (~750 gram beras) atau 1 porsi makan layak per hari puasa yang ditinggalkan. 2) Kafarat Sumpah (Al-Yamin) & Batal Nadzar: memberi makan atau pakaian layak kepada 10 orang miskin (QS. Al-Ma'idah: 89). 3) Kafarat Jimak Siang Ramadan & Zihar: puasa 2 bulan berturut-turut, atau bila tidak mampu secara syar'i memberi makan 60 orang miskin. Seluruh dana disalurkan khusus kepada golongan fakir/miskin, terpisah dari zakat maal.",
            calculationFormula = "Fidyah = Jumlah Hari Uzur x Harga 1 Porsi Makan Layak | Kafarat = (10 atau 60) x Harga 1 Porsi Makan",
            tags = listOf("fidyah", "kafarat", "puasa", "sumpah", "zihar", "fakir miskin"),
            dalilSource = "QS. Al-Baqarah: 184 & QS. Al-Ma'idah: 89",
            dalilArabic = "وَعَلَى الَّذِينَ يُطِيقُونَهُ فِدْيَةٌ طَعَامُ مِسْكِينٍ ۖ فَمَنْ تَطَوَّعَ خَيْرًا فَهُوَ خَيْرٌ لَهُ",
            dalilTranslation = "Dan wajib bagi orang yang berat menjalankannya (jika mereka tidak berpuasa) membayar fidyah, yaitu memberi makan seorang miskin. Barangsiapa yang dengan kerelaan hati mengerjakan kebajikan, maka itu lebih baik baginya. (QS. Al-Baqarah: 184)."
        ),
        GroundedRuling(
            id = "fiqih_qurban_patungan",
            title = "Fiqih Ibadah Qurban & Ketentuan Patungan 1/7",
            category = "ZAKAT",
            authority = "Hadits Shahih Muslim & Fatwa MUI",
            referenceNumber = "HR. Muslim No. 1318 & Panduan Ibadah Qurban MUI",
            summary = "Syarat hewan qurban, batas maksimal patungan 7 orang pada sapi/unta, serta anjuran perencanaan tabungan qurban terpisah dari dana zakat wajib.",
            detailedRuling = "Ketentuan pokok qurban: 1) Seekor kambing/domba sah untuk 1 orang (dan pahalanya mencakup keluarganya dalam satu rumah tangga). 2) Seekor sapi, kerbau, atau unta boleh dipatungkan maksimal 7 orang dengan porsi masing-masing 1/7 bagian. 3) Hewan wajib memenuhi umur syar'i (musinnah) dan bebas dari 4 cacat besar: buta sebelah yang jelas, sakit parah, pincang berat, atau sangat kurus tak bersumsum. 4) Daging qurban sunnah dibagi 3 bagian: untuk keluarga, kerabat/tetangga, dan fakir miskin. Dana qurban bukan pengganti zakat maal.",
            calculationFormula = "Biaya Patungan Sapi/Unta = (Harga 1 Ekor / 7) x Jumlah Bagian",
            tags = listOf("qurban", "idul adha", "patungan sapi", "kambing", "mudhahi"),
            dalilSource = "QS. Al-Kautsar: 2 & HR. Muslim No. 1318",
            dalilArabic = "نَحَرْنَا مَعَ رَسُولِ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ عَامَ الْحُدَيْبِيَةِ الْبَدَنَةَ عَنْ سَبْعَةٍ، وَالْبَقَرَةَ عَنْ سَبْعَةٍ",
            dalilTranslation = "Kami menyembelih bersama Rasulullah SAW pada tahun Hudaibiyah: seekor unta untuk tujuh orang dan seekor sapi untuk tujuh orang. (HR. Muslim No. 1318)."
        ),
        GroundedRuling(
            id = "paylater_kartu_kredit_syariah",
            title = "PayLater, Pinjol Berbunga & Kartu Kredit Syariah",
            category = "RIBA_DAN_HUTANG",
            authority = "Fatwa DSN-MUI No. 54/2006 & Kaidah Anti-Riba",
            referenceNumber = "Fatwa DSN-MUI No. 54/DSN-MUI/X/2006",
            summary = "Fasilitas PayLater/pinjol yang mengenakan bunga cicilan atau denda keterlambatan berbasis persentase majemuk tergolong riba; alternatif syar'i menggunakan akad Kafalah, Qardh, dan Ijarah.",
            detailedRuling = "Ketentuan muamalah alat bayar tunda: 1) PayLater dan pinjaman online (pinjol) konvensional yang membebankan bunga harian/bulanan atas pokok pinjaman dan denda keterlambatan masuk ke pendapatan pemberi pinjaman merupakan riba nasi'ah. 2) Kartu Pembiayaan Syariah (Syariah Card) menurut Fatwa DSN-MUI No. 54/2006 diperbolehkan dengan syarat: memakai akad Kafalah (penjaminan), Qardh (pinjaman), dan Ijarah (biaya keanggotaan tetap tahunan); tidak menimbulkan riba; tidak untuk transaksi maksiat; serta tidak mendorong gaya hidup israf/konsumtif melampaui rasio aman. 3) Denda ta'zir (sanksi moral keterlambatan bagi nasabah mampu) wajib disalurkan ke dana sosial, bukan menjadi pendapatan lembaga.",
            calculationFormula = "Batas Aman Cicilan Konsumtif: Total Angsuran Bulanan <= 30% dari Penghasilan Bersih",
            tags = listOf("paylater", "pinjol", "kartu kredit", "syariah card", "denda riba", "dsn 54"),
            dalilSource = "QS. Al-Baqarah: 278-279 & Fatwa DSN-MUI No. 54/2006",
            dalilArabic = "وَإِنْ تُبْتُمْ فَلَكُمْ رُءُوسُ أَمْوَالِكُمْ لَا تَظْلِمُونَ وَلَا تُظْلَمُونَ",
            dalilTranslation = "Dan jika kamu bertaubat (dari pengambilan riba), maka bagimu pokok hartamu; kamu tidak menganiaya dan tidak (pula) dianiaya. (QS. Al-Baqarah: 279)."
        ),
        GroundedRuling(
            id = "asuransi_syariah_takaful",
            title = "Asuransi Syariah (Takaful) & Akad Tabarru'",
            category = "INVESTASI",
            authority = "Fatwa DSN-MUI No. 21/2001 & No. 53/2006",
            referenceNumber = "Fatwa DSN-MUI No. 21/DSN-MUI/X/2001",
            summary = "Berbeda dari asuransi konvensional (jual beli risiko/gharar dan bunga/riba), asuransi syariah menggunakan akad tolong-menolong (ta'awun) berbasis dana tabarru'.",
            detailedRuling = "Prinsip fundamental Takaful menurut Fatwa DSN-MUI: 1) Konsep dasar adalah sharing of risk (saling menanggung risiko antar peserta), bukan transfer of risk kepada perusahaan. 2) Peserta menyetor kontribusi ke kumpulan dana Tabarru' (hibah sosial) dan perusahaan hanya bertindak sebagai pengelola (Wakalah bil Ujrah). 3) Investasi dana tabarru' hanya boleh ditempatkan pada instrumen syariah (SBSN/sukuk, deposito syariah, saham DES). 4) Surplus underwriting dapat dibagikan kembali kepada peserta atau dibiarkan sebagai cadangan dana tabarru'.",
            calculationFormula = null,
            tags = listOf("asuransi syariah", "takaful", "tabarru", "taawun", "proteksi risiko", "dsn 21"),
            dalilSource = "QS. Al-Ma'idah: 2 & HR. Muslim No. 2699",
            dalilArabic = "وَتَعَاوَنُوا عَلَى الْبِرِّ وَالتَّقْوَىٰ ۖ وَلَا تَعَاوَنُوا عَلَى الْإِثْمِ وَالْعُدْوَانِ",
            dalilTranslation = "Dan tolong-menolonglah kamu dalam (mengerjakan) kebajikan dan takwa, dan jangan tolong-menolong dalam berbuat dosa dan pelanggaran. (QS. Al-Ma'idah: 2)."
        ),
        GroundedRuling(
            id = "salam_istishna_dropship",
            title = "Jual Beli Salam, Istishna', Pre-Order & Dropship",
            category = "TATA_KELOLA",
            authority = "Fatwa DSN-MUI No. 05/2000 & No. 06/2000",
            referenceNumber = "Fatwa DSN-MUI No. 05 & 06/2000",
            summary = "Jual beli barang yang belum tersedia fisik (pre-order/dropship) sah jika memakai akad Salam (lunas di muka dengan spesifikasi jelas), Istishna' (pesanan produksi), atau Wakalah (agen).",
            detailedRuling = "Menghindari larangan 'menjual barang yang belum dimiliki' (HR. Abu Dawud No. 3503): 1) Akad Salam: harga dibayar tunai di muka, spesifikasi barang (jenis, ukuran, mutu, kuantitas), waktu dan tempat serah terima wajib tegas sejak awal. 2) Akad Istishna': pesanan barang manufaktur/kustom yang pembayarannya dapat tunai, termin, atau tangguh sesuai kesepakatan. 3) Dropship halal bila penjual mengantongi izin/perjanjian pasokan dari supplier (akad Salam paralel atau Wakalah sebagai perantara/makelar dengan fee transparan), bukan sekadar mengambil foto toko orang lain lalu menaikkan harga tanpa kejelasan stok.",
            calculationFormula = null,
            tags = listOf("salam", "istishna", "pre-order", "dropship", "e-commerce", "gharar"),
            dalilSource = "HR. al-Bukhari No. 2240 & HR. Abu Dawud No. 3503",
            dalilArabic = "مَنْ أَسْلَفَ فِي شَيْءٍ فَفِي كَيْلٍ مَعْلُومٍ وَوَزْنٍ مَعْلُومٍ إِلَى أَجَلٍ مَعْلُومٍ",
            dalilTranslation = "Barangsiapa melakukan jual beli salam (pesanan bayar di muka), maka hendaknya dilakukan dalam takaran yang jelas, timbangan yang jelas, dan sampai batas waktu yang jelas. (HR. al-Bukhari No. 2240)."
        ),
        GroundedRuling(
            id = "aset_kripto_digital",
            title = "Aset Kripto & Instrumen Digital (Fatwa MUI 2021)",
            category = "INVESTASI",
            authority = "Ijtima' Ulama Komisi Fatwa MUI ke-7 (2021)",
            referenceNumber = "Keputusan Ijtima' Ulama MUI VII Tahun 2021",
            summary = "Kripto sebagai mata uang tidak sah menurut hukum positif Indonesia dan rawan gharar/dharar; sebagai komoditas digital hanya sah diperdagangkan bila memiliki aset dasar (underlying asset) dan manfaat jelas.",
            detailedRuling = "Poin utama keputusan Ijtima' Ulama MUI mengenai cryptocurrency: 1) Penggunaan cryptocurrency sebagai mata uang hukumnya haram karena mengandung gharar (ketidakpastian ekstrem), dharar (risiko kerugian sistemik), dan bertentangan dengan UU Mata Uang RI. 2) Cryptocurrency sebagai komoditas/aset digital tidak sah diperjualbelikan bila tidak memenuhi syarat sil'ah (wujud fisik/hak jelas, nilai intrinsik, kuantitas pasti, hak milik dapat diserahterimakan, dan bukan spekulasi murni/qimar). 3) Aset kripto/token yang benar-benar memenuhi syarat sil'ah, memiliki underlying asset riil, dan memiliki manfaat jelas halal dimiliki dan diperdagangkan tanpa leverage berbunga.",
            calculationFormula = null,
            tags = listOf("kripto", "cryptocurrency", "aset digital", "silah", "spekulasi", "gharar"),
            dalilSource = "QS. An-Nisa': 29 & HR. Muslim No. 1513",
            dalilArabic = "يَا أَيُّهَا الَّذِينَ آمَنُوا لَا تَأْكُلُوا أَمْوَالَكُمْ بَيْنَكُمْ بِالْبَاطِلِ إِلَّا أَنْ تَكُونَ تِجَارَةً عَنْ تَرَاضٍ مِنْكُمْ",
            dalilTranslation = "Wahai orang-orang yang beriman! Janganlah kamu saling memakan harta sesamamu dengan jalan yang batil, kecuali dengan jalan perniagaan yang berlaku atas dasar suka sama suka di antara kamu. (QS. An-Nisa': 29)."
        ),
        GroundedRuling(
            id = "valas_sharf_emas_cicil",
            title = "Transaksi Valuta Asing (Sharf) & Emas Tidak Tunai",
            category = "INVESTASI",
            authority = "Fatwa DSN-MUI No. 28/2002 & No. 77/2010",
            referenceNumber = "Fatwa DSN-MUI No. 28/2002 & No. 77/2010",
            summary = "Penukaran mata uang berbeda (Sharf) wajib dilakukan secara tunai/spot tanpa penundaan dan tanpa spekulasi; sedangkan jual beli emas tidak tunai diperbolehkan oleh Fatwa DSN-MUI No. 77/2010 selama harga tetap dan bukan emas sebagai mata uang.",
            detailedRuling = "Ketentuan teknis: 1) Akad Sharf (valas): tidak boleh spekulasi (untung-untungan selisih kurs fiktif), wajib ada kebutuhan riil atau untuk lindung nilai yang jelas, serta penyerahan mata uang berbeda wajib secara tunai/spot (maksimal penyelesaian administrasi antar bank T+2 untuk transaksi riil). 2) Jual beli emas secara tidak tunai (cicil/murabahah): menurut Fatwa DSN-MUI No. 77/2010 dibolehkan selama emas diperlakukan sebagai komoditas (sil'ah), harga jual disepakati tetap dari awal dan tidak boleh bertambah saat terlambat, serta tidak dijadikan objek spekulasi.",
            calculationFormula = "Nilai Ekuivalen IDR = Saldo Valas x Kurs Transaksi Riil (Hari Pencatatan)",
            tags = listOf("valas", "sharf", "multi mata uang", "kurs", "emas cicil", "dsn 28", "dsn 77"),
            dalilSource = "HR. Muslim No. 1587",
            dalilArabic = "فَإِذَا اخْتَلَفَتْ هَٰذِهِ الْأَصْنَافُ فَبِيعُوا كَيْفَ شِئْتُمْ إِذَا كَانَ يَدًا بِيَدٍ",
            dalilTranslation = "Apabila jenis (harta ribawi seperti emas, perak, atau mata uang berbeda) itu berlainan, maka juallah sesuka kalian asalkan dilakukan secara tunai (yadan bi yadin / serah terima langsung). (HR. Muslim No. 1587)."
        ),
        GroundedRuling(
            id = "zakat_perak_perhiasan_mustaghallat",
            title = "Zakat Perak Fisik & Properti Produktif (Mustaghallat)",
            category = "ZAKAT",
            authority = "HR. al-Bukhari No. 1459 & Fiqih Kontemporer",
            referenceNumber = "PMA No. 52/2014 & Fiqh az-Zakah Al-Qaradhawi",
            summary = "Perak fisik memiliki nisab mandiri 200 dirham (~595 gram) dengan tarif 2,5%; properti produktif yang disewakan (kos, ruko, mesin) dizakati dari hasil sewa bersihnya, bukan nilai bangunannya.",
            detailedRuling = "Ketentuan zakat aset komoditas fisik & produktif: 1) Zakat Perak (Fiddhah): nisab 200 dirham (~595 gram perak murni), tarif 2,5%, haul 1 tahun Hijriah. Nilai perak simpanan dapat digabung dengan kas/emas agar tidak terjadi hitung ganda bila sudah mencapai nisab. 2) Perhiasan emas/perak yang disimpan sebagai aset investasi wajib dizakati; adapun perhiasan wajar yang dipakai sehari-hari terdapat perbedaan mazhab (Hanafi mewajibkan, Syafi'i/Maliki/Hanbali tidak mewajibkan selama dalam batas kewajaran 'urf). 3) Properti Produktif (Mustaghallat): zakat tidak dikenakan pada nilai fisik bangunan/ruko sewaan, melainkan pada hasil sewa bersih (pendapatan sewa dikurangi biaya perawatan & operasional) sebesar 2,5% (pendapat jumhur kontemporer/BAZNAS) atau 5%/10% diqiyaskan dengan pertanian.",
            calculationFormula = "Mustaghallat (Metode Sewa Bersih) = (Pendapatan Sewa - Biaya Perawatan) x 2,5%",
            tags = listOf("perak", "fiddhah", "mustaghallat", "properti sewa", "kos", "perhiasan"),
            dalilSource = "HR. al-Bukhari No. 1459 & Abu Dawud No. 1573",
            dalilArabic = "لَيْسَ فِيمَا دُونَ خَمْسِ أَوَاقٍ صَدَقَةٌ",
            dalilTranslation = "Tidak ada kewajiban zakat pada perak yang kurang dari lima uqiyah (200 dirham ≈ 595 gram). (HR. al-Bukhari No. 1459)."
        ),
        GroundedRuling(
            id = "zakat_peternakan_tambang",
            title = "Zakat Peternakan (An'am) & Hasil Tambang (Ma'din)",
            category = "ZAKAT",
            authority = "HR. al-Bukhari No. 1454 & Fiqih 4 Mazhab",
            referenceNumber = "Shahih al-Bukhari Kitab az-Zakah & Kitab al-Amwal",
            summary = "Ternak gembalaan (kambing >= 40, sapi >= 30, unta >= 5) memiliki tabel nisab ekor spesifik; hasil tambang mineral (Ma'din) dikenakan 2,5% dari hasil bersih setelah mencapai nisab emas.",
            detailedRuling = "Ketentuan pokok: 1) Zakat An'am (Peternakan) berlaku untuk kambing/domba (mulai 40 ekor wajib 1 ekor kambing), sapi/kerbau (mulai 30 ekor wajib 1 ekor tabi' umur 1 tahun; 40 ekor wajib 1 ekor musinnah umur 2 tahun), dan unta (mulai 5 ekor wajib 1 kambing). Jika ternak dipelihara di kandang intensif untuk diperjualbelikan, dihitung sebagai Zakat Perniagaan (2,5% dari nilai pasar). 2) Zakat Ma'din (Tambang seperti emas, perak, batu bara, minyak mineral yang memerlukan modal/eksploitasi berat): berbeda dengan Rikaz (20%), kewajiban Ma'din menurut jumhur adalah 2,5% dari nilai bersih tambang setelah mencapai nisab setara 85 gram emas tanpa menunggu haul.",
            calculationFormula = "Ma'din = (Nilai Hasil Tambang - Biaya Eksploitasi) x 2,5% (jika >= nisab 85g emas)",
            tags = listOf("peternakan", "anam", "kambing", "sapi", "unta", "tambang", "madin"),
            dalilSource = "HR. al-Bukhari No. 1454 & QS. Al-Baqarah: 267",
            dalilArabic = "فِي أَرْبَعِينَ شَاةً شَاةٌ... وَفِي ثَلَاثِينَ مِنَ الْبَقَرِ تَبِيعٌ أَوْ تَبِيعَةٌ",
            dalilTranslation = "Pada setiap 40 ekor kambing (gembalaan) wajib zakat 1 ekor kambing... dan pada setiap 30 ekor sapi wajib 1 ekor tabi' (umur 1 tahun masuk 2 tahun). (HR. al-Bukhari No. 1454 & Abu Dawud No. 1576)."
        ),
        GroundedRuling(
            id = "waris_faraidh_wasiat",
            title = "Fiqih Waris (Faraidh), Batas Wasiat 1/3 & Hibah",
            category = "TATA_KELOLA",
            authority = "Al-Qur'an (QS. An-Nisa': 11-12) & Kompilasi Hukum Islam",
            referenceNumber = "QS. An-Nisa': 11–12 & Buku II KHI Pasal 171–214",
            summary = "Harta peninggalan wajib terlebih dahulu melunasi biaya jenazah, seluruh hutang pewaris, dan wasiat (maksimal 1/3 untuk non-ahli waris), barulah dibagi sesuai bagian qath'i Faraidh.",
            detailedRuling = "Urutan hak atas tirkah (harta warisan): 1) Biaya pemulasaraan jenazah yang wajar. 2) Pelunasan seluruh hutang kepada Allah (zakat, fidyah, kafarat) maupun kepada manusia (qardh, tagihan). 3) Pelaksanaan wasiat yang sah — dibatasi maksimal 1/3 (sepertiga) harta dan tidak boleh diberikan kepada ahli waris kecuali seluruh ahli waris lain ridha. 4) Pembagian sisa tirkah (al-furudh al-muqaddarah) kepada ahli waris sesuai QS. An-Nisa': 11–12 dan 176. Mempelajari dan mencatat aset/hutang secara tertib membantu keluarga mencegah sengketa pasca wafat.",
            calculationFormula = "Harta Waris Bersih (Tirkah) = Total Aset - Biaya Jenazah - Hutang - Wasiat (<= 1/3)",
            tags = listOf("faraidh", "waris", "wasiat", "sepertiga", "hibah", "tirkah"),
            dalilSource = "QS. An-Nisa': 11–12 & HR. al-Bukhari No. 2742",
            dalilArabic = "الثُّلُثُ، وَالثُّلُثُ كَثِيرٌ، إِنَّكَ أَنْ تَذَرَ وَرَثَتَكَ أَغْنِيَاءَ خَيْرٌ مِنْ أَنْ تَذَرَهُمْ عَالَةً يَتَكَفَّفُونَ النَّاسَ",
            dalilTranslation = "(Wasiat itu maksimal) sepertiga, dan sepertiga itu pun sudah banyak. Sesungguhnya engkau meninggalkan ahli warismu dalam keadaan berkecukupan lebih baik daripada meninggalkan mereka miskin meminta-minta kepada manusia. (HR. al-Bukhari No. 2742)."
        ),
        GroundedRuling(
            id = "mlm_syariah_anti_piramida",
            title = "Penjualan Berjenjang Syariah (PLBS) vs Skema Piramida",
            category = "SYUBHAT",
            authority = "Fatwa DSN-MUI No. 75/2009 & UU Perdagangan RI",
            referenceNumber = "Fatwa DSN-MUI No. 75/DSN-MUI/VII/2009",
            summary = "Bisnis jaringan/MLM dilarang bila berupa skema piramida atau money game (bonus utama dari merekrut anggota). MLM syariah wajib bersertifikat DPS dan berbasis penjualan produk halal nyata.",
            detailedRuling = "Kriteria tegas Fatwa DSN-MUI No. 75/2009 (PLBS): 1) Produk harus nyata, halal, berkualitas, dan harganya wajar (bukan kedok biaya pendaftaran). 2) Komisi/bonus wajib diberikan berdasarkan prestasi kerja nyata penjualan barang (ju'alah), bukan dari pendaftaran downline semata (ighra' / money game). 3) Dilarang menerapkan sistem pasif tanpa usaha atau memaksa anggota membeli stok berlebih (tashwif). 4) Wajib memiliki Dewan Pengawas Syariah (DPS).",
            calculationFormula = null,
            tags = listOf("mlm", "plbs", "money game", "piramida", "ponzi", "dsn 75"),
            dalilSource = "Fatwa DSN-MUI No. 75/2009 & QS. An-Nisa': 29",
            dalilArabic = "مَنْ غَشَّنَا فَلَيْسَ مِنَّا",
            dalilTranslation = "Barangsiapa menipu kami, maka dia bukan termasuk golongan kami. (HR. Muslim No. 101)."
        ),
        GroundedRuling(
            id = "inflasi_pelunasan_hutang",
            title = "Inflasi, Penurunan Nilai Mata Uang & Pelunasan Hutang",
            category = "RIBA_DAN_HUTANG",
            authority = "Resolusi Majma' al-Fiqh al-Islami (OIC Jeddah)",
            referenceNumber = "Resolusi OIC No. 42 (4/5) & No. 115 (9/12)",
            summary = "Hutang mata uang fiat wajib dilunasi sesuai jumlah nominal yang dipinjam (al-mitsl) selama mata uang masih berlaku; indeksasi inflasi secara sepihak pada qardh dilarang karena menyerupai riba.",
            detailedRuling = "Keputusan Akademi Fikih Islam Internasional (OIC): 1) Hukum asal pelunasan hutang mata uang kertas adalah sesuai nominal yang diterima saat akad (tidak ditambah bunga inflasi). 2) Bila terjadi hiperinflasi ekstrem hingga nilai tukar runtuh parah (lebih dari sepertiga atau mata uang dihapus negara), para ulama kontemporer membahas mekanisme perdamaian (shulh) yang adil atas dasar ridha kedua belah pihak. 3) Untuk melindungi tabungan jangka panjang dari inflasi secara halal, gunakan aset riil produktif seperti emas fisik, sukuk syariah, reksadana syariah, atau properti produktif.",
            calculationFormula = "Daya Beli Riil = Nilai Nominal / (1 + Tingkat Inflasi Tahunan)^t",
            tags = listOf("inflasi", "daya beli", "hutang fiat", "oic", "lindung nilai"),
            dalilSource = "Resolusi Majma' al-Fiqh al-Islami No. 42 & QS. Al-Baqarah: 279",
            dalilArabic = "لَا تَظْلِمُونَ وَلَا تُظْلَمُونَ",
            dalilTranslation = "Kamu tidak menganiaya (dengan menambah beban) dan tidak pula dianiaya (dengan pengurangan hak). (QS. Al-Baqarah: 279)."
        ),
        GroundedRuling(
            id = "dana_darurat_pensiun_syariah",
            title = "Dana Darurat, Dana Pensiun (DPLK) Syariah & Iddikhar",
            category = "TATA_KELOLA",
            authority = "Fatwa DSN-MUI No. 88/2013 & Sunnah Iddikhar",
            referenceNumber = "Fatwa DSN-MUI No. 88/2013 & HR. al-Bukhari No. 5357",
            summary = "Menyiapkan cadangan nafkah darurat (iddikhar) 3–12 bulan pengeluaran dan merencanakan dana pensiun halal melalui akad Mudharabah/Wakalah/Hibah merupakan wujud ikhtiar tawakkal yang syar'i.",
            detailedRuling = "Prinsip ketahanan finansial jangka panjang: 1) Menyimpan cadangan pangan/kas darurat untuk keluarga (iddikhar) dicontohkan langsung oleh Rasulullah SAW (HR. al-Bukhari No. 5357) dan kisah Nabi Yusuf AS mengelola cadangan 7 tahun masa subur (QS. Yusuf: 47–48). 2) Standar perencanaan modern merekomendasikan dana darurat minimal 3–6 bulan pengeluaran pokok (lajang) atau 6–12 bulan (keluarga/pekerja lepas). 3) Program pensiun syariah (DPLK Syariah) menggunakan akad Wakalah bil Ujrah, Mudharabah, dan Hibah muqayyadah bebas bunga ribawi.",
            calculationFormula = "Target Dana Darurat = Pengeluaran Pokok Bulanan x (3 s/d 12 Bulan)",
            tags = listOf("dana darurat", "pensiun", "dplk syariah", "iddikhar", "nisa yusuf", "dsn 88"),
            dalilSource = "QS. Yusuf: 47–48 & HR. al-Bukhari No. 5357",
            dalilArabic = "قَالَ تَزْرَعُونَ سَبْعَ سِنِينَ دَأَبًا فَمَا حَصَدْتُمْ فَذَرُوهُ فِي سُنْبُلِهِ إِلَّا قَلِيلًا مِمَّا تَأْكُلُونَ",
            dalilTranslation = "(Yusuf) berkata: 'Hendaklah kamu bercocok tanam tujuh tahun berturut-turut, kemudian apa yang kamu tuai biarkanlah di tangkainya kecuali sedikit untuk kamu makan.' (QS. Yusuf: 47)."
        )
    )

    val extraFinancialLiterature: List<FinancialLiterature> = listOf(
        FinancialLiterature(
            id = "kitab_al_kharaj_abu_yusuf",
            title = "Kitab Al-Kharaj (Fondasi Fiskal & Keadilan Pajak Publik Islam)",
            author = "Imam Qadhi al-Qudhat Abu Yusuf Ya'qub bin Ibrahim (113 – 182 H)",
            era = "Masa Salaf / Dinasti Abbasiyah (Abad ke-2 H)",
            category = "KITAB_KLASIK",
            primaryTopics = listOf("Kebijakan Fiskal", "Zakat Pertanian", "Anggaran Publik", "Keadilan Pungutan", "Infrastruktur Umat"),
            corePrinciple = "Pungutan dan pengelolaan kas harus proporsional, adil, bebas kesewenang-wenangan, serta dikembalikan untuk kemaslahatan nyata dan produktivitas masyarakat.",
            detailedSummary = "Ditulis atas permintaan Khalifah Harun ar-Rasyid, Kitab Al-Kharaj menjadi risalah ekonomi publik tertua yang tersistematis dalam sejarah Islam. Imam Abu Yusuf mengkritik sistem pungutan tetap yang membebani petani saat gagal panen, dan merekomendasikan skema bagi hasil proporsional (muqasamah) agar berkeadilan serta menjaga ketahanan pangan.",
            keyQuotesOrHadith = "'Keadilan bagi yang dizalimi dan menghindari kezaliman dalam pungutan harta akan melipatgandakan keberkahan dan pendapatan negara.'",
            arabicDalil = "إِنَّ اللَّهَ يَأْمُرُ بِالْعَدْلِ وَالْإِحْسَانِ وَإِيتَاءِ ذِي الْقُرْبَىٰ",
            dalilTranslation = "Sesungguhnya Allah menyuruh berlaku adil dan berbuat kebajikan, serta memberi bantuan kepada kerabat. (QS. An-Nahl: 90).",
            practicalImplementation = "Menginspirasi penyusunan anggaran proporsional yang adaptif terhadap fluktuasi penghasilan bulanan pengguna.",
            referenceCitation = "Kitab Al-Kharaj, Dar al-Ma'rifah, Beirut (Edisi Tahqiq Muhammad Ibrahim al-Banna)."
        ),
        FinancialLiterature(
            id = "muqaddimah_ibnu_khaldun",
            title = "Muqaddimah: Teori Nilai Kerja, Siklus Pasar & Keuangan",
            author = "Imam Abdurrahman Ibnu Khaldun (732 – 808 H)",
            era = "Khazanah Intelektual Islam (Abad ke-8 H)",
            category = "KITAB_KLASIK",
            primaryTopics = listOf("Nilai Tenaga Kerja", "Hukum Penawaran & Permintaan", "Pajak Optimal (Kurva Laffer)", "Stabilitas Mata Uang"),
            corePrinciple = "Kekayaan suatu bangsa dan keluarga bertumpu pada produktivitas kerja nyata, stabilitas daya beli mata uang emas/perak, serta beban pungutan yang moderat.",
            detailedSummary = "Jauh sebelum ekonom modern, Ibnu Khaldun merumuskan hubungan antara tarif pungutan dan penerimaan kas (yang kelak dikenal sebagai Kurva Laffer), peran spesialisasi tenaga kerja, bahaya monopoli, dan pentingnya peredaran uang dalam sektor riil untuk mendorong kemakmuran bersama.",
            keyQuotesOrHadith = "'Ketahuilah bahwa keuntungan yang diraih manusia merupakan nilai dari tenaga kerja dan usaha produktifnya.'",
            arabicDalil = "لَيْسَ لِلْإِنْسَانِ إِلَّا مَا سَعَىٰ",
            dalilTranslation = "Dan bahwasanya seorang manusia tiada memperoleh selain apa yang telah diusahakannya. (QS. An-Najm: 39).",
            practicalImplementation = "Menjadi dasar pemisahan pendapatan Kasab (hasil kerja aktif) dan Non-Kasab (pasif/hibah/temuan) dalam jurnal Amanah.",
            referenceCitation = "Muqaddimah Ibnu Khaldun, Bab V (Al-Ma'asy wa Wujuhuhu minal-Kasb wash-Shana'i)."
        ),
        FinancialLiterature(
            id = "al_hisbah_ibnu_taimiyah",
            title = "Al-Hisbah fil Islam: Etika Pasar & Anti-Monopoli",
            author = "Syaikhul Islam Ibnu Taimiyah (661 – 728 H)",
            era = "Khazanah Fiqih Siyasah & Pasar (Abad ke-7/8 H)",
            category = "KITAB_KLASIK",
            primaryTopics = listOf("Pengawasan Pasar", "Anti-Ihtikar (Penimbunan)", "Harga Adil (Tsamanul Mitsl)", "Perlindungan Konsumen"),
            corePrinciple = "Pasar harus berjalan jujur di bawah prinsip keadilan harga (tsamanul mitsl) tanpa penimbunan barang pokok, manipulasi timbangan, atau kartel yang merugikan rakyat.",
            detailedSummary = "Karya klasik ini membahas fungsi lembaga pengawas pasar (muhtasib) yang memastikan transaksi bebas penipuan (tadlis), menindak penimbunan pangan (ihtikar), serta menjelaskan kapan otoritas berhak melakukan intervensi harga adil (tas'ir) demi melindungi konsumen dari monopoli.",
            keyQuotesOrHadith = "'Mekanisme harga wajar lahir dari keseimbangan pasokan dan permintaan yang jujur tanpa kezaliman monopoli.'",
            arabicDalil = "لَا يَحْتَكِرُ إِلَّا خَاطِئٌ",
            dalilTranslation = "Tidak ada yang menimbun barang (ihtikar untuk memonopoli harga) kecuali orang yang berdosa. (HR. Muslim No. 1605).",
            practicalImplementation = "Mendorong pencatatan belanja kebutuhan pokok secara objektif dan kesadaran etis saat berbelanja maupun berniaga.",
            referenceCitation = "Al-Hisbah fil Islam (Majmu' al-Fatawa Juz 28), Dar al-Wafa."
        ),
        FinancialLiterature(
            id = "al_muwafaqat_syathibi",
            title = "Al-Muwafaqat: Maqashid Syariah & Hierarki Pengeluaran",
            author = "Imam Abu Ishaq Ibrahim Asy-Syathibi (w. 790 H)",
            era = "Ushul Fiqih Andalusia (Abad ke-8 H)",
            category = "KITAB_KLASIK",
            primaryTopics = listOf("Maqashid Syariah", "Hifzhul Mal (Menjaga Harta)", "Dharuriyyat", "Hajiyyat", "Tahsiniyyat"),
            corePrinciple = "Pengelolaan harta diarahkan untuk menjaga lima tujuan inti syariat (agama, jiwa, akal, keturunan, dan harta) dengan mendahulukan kebutuhan primer di atas tersier.",
            detailedSummary = "Imam Asy-Syathibi merumuskan metode prioritas pengeluaran paling komprehensif dalam literatur Islam: kebutuhan Dharuriyyat (primer yang wajib dipenuhi demi kelangsungan hidup & ibadah), Hajiyyat (sekunder penunjang kenyamanan wajar), dan Tahsiniyyat (tersier pelengkap estetika).",
            keyQuotesOrHadith = "'Menjaga kebutuhan pokok (dharuriyyat) wajib didahulukan sebelum memenuhi pelengkap (tahsiniyyat).'",
            arabicDalil = "كُلُوا وَاشْرَبُوا وَلَا تُسْرِفُوا ۚ إِنَّهُ لَا يُحِبُّ الْمُسْرِفِينَ",
            dalilTranslation = "Makan dan minumlah, tetapi jangan berlebih-lebihan. Sungguh Allah tidak menyukai orang yang berlebih-lebihan. (QS. Al-A'raf: 31).",
            practicalImplementation = "Menjadi landasan penyusunan kategori anggaran 50/30/20, peringatan dini Israf, dan evaluasi prioritas pengeluaran bulanan.",
            referenceCitation = "Al-Muwafaqat fi Ushul asy-Syari'ah, Dar Ibnu 'Affan, Jilid 2."
        ),
        FinancialLiterature(
            id = "al_mughni_ibnu_qudamah",
            title = "Al-Mughni: Ensiklopedia Akad Syirkah, Qardh & Zakat",
            author = "Imam Muwaffaquddin Ibnu Qudamah al-Maqdisi (541 – 620 H)",
            era = "Fiqih Muqaran Klasik (Abad ke-6 H)",
            category = "KITAB_KLASIK",
            primaryTopics = listOf("Syirkah & Kemitraan", "Qardh & Jaminan (Rahn)", "Zakat Maal & Ternak", "Wasiat & Faraidh"),
            corePrinciple = "Komparasi mendalam empat mazhab yang menegaskan rukun kejelasan modal, nisbah bagi hasil tanpa jaminan return tetap, dan akuntabilitas hutang-piutang.",
            detailedSummary = "Al-Mughni menjadi rujukan utama para peneliti keuangan syariah untuk menelusuri hukum klasik tentang kemitraan usaha (syirkah inan, mudharabah, wujuh, abdan), gadai syariah (rahn), pengalihan hutang (hawalah), hingga rincian nisab ternak dan hasil bumi.",
            keyQuotesOrHadith = "'Keuntungan pada syirkah dibagi sesuai kesepakatan bersama, sedangkan kerugian ditanggung sesuai proporsi modal.'",
            arabicDalil = "أَنَا ثَالِثُ الشَّرِيكَيْنِ مَا لَمْ يَخُنْ أَحَدُهُمَا صَاحِبَهُ",
            dalilTranslation = "Aku (Allah) adalah pihak ketiga dari dua orang yang berserikat selama salah satu tidak mengkhianati kawannya. (HR. Abu Dawud No. 3383).",
            practicalImplementation = "Memperkuat validasi akad Qardh Hasan, pencatatan cicilan hutang, dan hisab zakat peternakan di aplikasi.",
            referenceCitation = "Al-Mughni karya Ibnu Qudamah, Dar 'Alam al-Kutub, Riyadh, Jilid 4–7."
        ),
        FinancialLiterature(
            id = "uu_23_2011_zakat",
            title = "UU RI No. 23 Tahun 2011 (Pengelolaan Zakat Nasional)",
            author = "Pemerintah & DPR Republik Indonesia",
            era = "Regulasi Hukum Positif RI",
            category = "FATWA_REGULASI",
            primaryTopics = listOf("BAZNAS & LAZ Resmi", "Bukti Setor Zakat (BSZ)", "Pengurang Penghasilan Kena Pajak", "Akuntabilitas Audit"),
            corePrinciple = "Menjamin pengelolaan zakat yang terencana, terkoordinasi, transparan, dan teraudit di Indonesia melalui BAZNAS dan Lembaga Amil Zakat berizin.",
            detailedSummary = "UU No. 23/2011 menetapkan syarat amil resmi, pelaporan keuangan tahunan teraudit syariah & akuntan publik, sanksi hukum penyalahgunaan dana zakat, serta pengakuan zakat sebagai pengurang penghasilan kena pajak bagi muzakki yang memiliki Bukti Setor Zakat (BSZ).",
            keyQuotesOrHadith = "Pasal 22 UU No. 23/2011: 'Zakat yang dibayarkan oleh muzakki kepada BAZNAS atau LAZ dikurangkan dari penghasilan kena pajak.'",
            arabicDalil = "خُذْ مِنْ أَمْوَالِهِمْ صَدَقَةً تُطَهِّرُهُمْ وَتُزَكِّيهِمْ بِهَا",
            dalilTranslation = "Ambillah zakat dari sebagian harta mereka, dengan zakat itu kamu membersihkan dan menyucikan mereka. (QS. At-Taubah: 103).",
            practicalImplementation = "Mendukung direktori lembaga amil resmi serta ekspor PDF laporan ZISWAF tahunan sebagai arsip muzakki.",
            referenceCitation = "Lembaran Negara RI Tahun 2011 No. 115, Undang-Undang No. 23 Tahun 2011."
        ),
        FinancialLiterature(
            id = "uu_41_2004_wakaf",
            title = "UU RI No. 41 Tahun 2004 (Tata Kelola Wakaf & BWI)",
            author = "Pemerintah & DPR RI / Badan Wakaf Indonesia (BWI)",
            era = "Regulasi Wakaf Nasional RI",
            category = "FATWA_REGULASI",
            primaryTopics = listOf("Wakaf Uang (Cash Waqf)", "LKS-PWU", "Nazhir Terdaftar", "Aset Wakaf Abadi"),
            corePrinciple = "Melindungi harta wakaf benda bergerak maupun tidak bergerak agar dikelola secara produktif dan hasilnya dinikmati masyarakat luas.",
            detailedSummary = "UU ini memperluas cakupan wakaf bukan hanya tanah makam/masjid, melainkan juga wakaf uang, logam mulia, surat berharga syariah, kendaraan, dan hak kekayaan intelektual. Pengawasan dilakukan secara nasional oleh Badan Wakaf Indonesia (BWI).",
            keyQuotesOrHadith = "Pasal 28: 'Wakif dapat mewakafkan benda bergerak berupa uang melalui lembaga keuangan syariah yang ditunjuk oleh Menteri.'",
            arabicDalil = "لَنْ تَنَالُوا الْبِرَّ حَتَّىٰ تُنْفِقُوا مِمَّا تُحِبُّونَ",
            dalilTranslation = "Kamu tidak akan memperoleh kebajikan (yang sempurna), sebelum kamu menginfakkan sebagian harta yang kamu cintai. (QS. Ali 'Imran: 92).",
            practicalImplementation = "Selaras dengan kalkulator simulasi Wakaf Produktif di Hub Kewajiban Ibadah.",
            referenceCitation = "Lembaran Negara RI Tahun 2004 No. 159, UU No. 41 Tahun 2004."
        ),
        FinancialLiterature(
            id = "standar_ifsb_global",
            title = "Standar IFSB (Islamic Financial Services Board)",
            author = "IFSB (Kuala Lumpur, Malaysia)",
            era = "Standar Prudensial Internasional",
            category = "FATWA_REGULASI",
            primaryTopics = listOf("Manajemen Risiko Syariah", "Tata Kelola DPS", "Kecukupan Modal & Likuiditas", "Transparansi Pelaporan"),
            corePrinciple = "Menetapkan prinsip kehati-hatian (prudential standards) dan keterbukaan risiko bagi perbankan, takaful, dan pasar modal syariah di seluruh dunia.",
            detailedSummary = "Bersama AAOIFI, IFSB merilis lebih dari 30 standar internasional mengenai manajemen risiko likuiditas, stres testing arus kas, tata kelola Dewan Pengawas Syariah, dan perlindungan konsumen keuangan syariah.",
            keyQuotesOrHadith = "'Prudent liquidity management and transparent risk disclosure are pillars of sustainable Islamic finance.'",
            arabicDalil = "وَلَا تُلْقُوا بِأَيْدِيكُمْ إِلَى التَّهْلُكَةِ",
            dalilTranslation = "Dan janganlah kamu menjatuhkan dirimu sendiri ke dalam kebinasaan. (QS. Al-Baqarah: 195).",
            practicalImplementation = "Mendasari indikator ketahanan kas (liquidity runway), peringatan defisit, dan audit keseimbangan Neraca Saldo (Trial Balance).",
            referenceCitation = "IFSB Guiding Principles on Governance & Risk Management, Kuala Lumpur."
        ),
        FinancialLiterature(
            id = "resolusi_oic_fiqh_academy",
            title = "Resolusi Majma' al-Fiqh al-Islami ad-Duwali (OIC Jeddah)",
            author = "Akademi Fikih Islam Internasional (OKI)",
            era = "Konsensus Ulama Global Kontemporer",
            category = "FATWA_REGULASI",
            primaryTopics = listOf("Inflasi & Mata Uang", "E-Commerce & Akad Digital", "Sukuk & Reksadana", "Zakat Aset Modern"),
            corePrinciple = "Forum ijtihad kolektif (ijtihad jama'i) ulama dari lebih dari 50 negara Islam untuk menjawab persoalan ekonomi dan teknologi keuangan modern.",
            detailedSummary = "Resolusi-resolusi OIC menjadi rujukan bersama bagi fatwa nasional berbagai negara, mencakup hukum kartu kredit, bunga bank, cryptocurrency, jual beli salam modern, penyelesaian sengketa inflasi mata uang, serta perhitungan zakat perusahaan dan saham.",
            keyQuotesOrHadith = "'Ketetapan ijtihad kolektif lintas mazhab memberikan kepastian hukum dan kemaslahatan yang lebih kokoh bagi umat.'",
            arabicDalil = "وَأَمْرُهُمْ شُورَىٰ بَيْنَهُمْ",
            dalilTranslation = "Sedang urusan mereka (diputuskan) dengan musyawarah di antara mereka. (QS. Asy-Syura: 38).",
            practicalImplementation = "Memperkaya wawasan pengguna mengenai perbedaan pendapat terhormat dan titik temu ulama dunia atas transaksi modern.",
            referenceCitation = "Majallah Majma' al-Fiqh al-Islami ad-Duwali, Jeddah, Arab Saudi."
        ),
        FinancialLiterature(
            id = "khes_ma_ri",
            title = "Kompilasi Hukum Ekonomi Syariah (KHES — Mahkamah Agung RI)",
            author = "Mahkamah Agung Republik Indonesia",
            era = "Regulasi Peradilan Agama RI",
            category = "FATWA_REGULASI",
            primaryTopics = listOf("Akad Jual Beli & Sewa", "Zakat & Hibah", "Penyelesaian Sengketa", "Wanprestasi & Force Majeure"),
            corePrinciple = "Pedoman hukum resmi hakim Pengadilan Agama di Indonesia dalam memutus sengketa perbankan, pembiayaan, asuransi, dan transaksi muamalah syariah.",
            detailedSummary = "Diberlakukan melalui Perma No. 2 Tahun 2008, KHES memuat lebih dari 790 pasal yang mengkodifikasi subjek hukum, akad ba'i, syirkah, mudharabah, murabahah, qardh, hawalah, rahn, wadi'ah, kafalah, wakalah, zakat, dan hibah secara sistematis.",
            keyQuotesOrHadith = "Asas KHES Pasal 21: 'Akad dilakukan berdasarkan asas ikhtiyari (sukarela), amanah, kehati-hatian, lazim (tidak berubah), dan adil.'",
            arabicDalil = "يَا أَيُّهَا الَّذِينَ آمَنُوا أَوْفُوا بِالْعُقُودِ",
            dalilTranslation = "Wahai orang-orang yang beriman! Penuhilah akad-akad (perjanjian) itu. (QS. Al-Ma'idah: 1).",
            practicalImplementation = "Memandu pengguna agar selalu menuliskan persyaratan akad pinjaman, cicilan, dan jual beli secara rinci dan jelas.",
            referenceCitation = "Peraturan Mahkamah Agung (PERMA) RI No. 2 Tahun 2008 tentang KHES."
        ),
        FinancialLiterature(
            id = "snlki_ojk_literasi",
            title = "SNLKI OJK: Strategi Nasional Literasi & Inklusi Keuangan",
            author = "Otoritas Jasa Keuangan (OJK) RI",
            era = "Kerangka Literasi Keuangan Nasional",
            category = "MANAJEMEN_MODERN",
            primaryTopics = listOf("Literasi Keuangan Keluarga", "Inklusi Keuangan Syariah", "Waspada Investasi Ilegal", "Perlindungan Konsumen"),
            corePrinciple = "Mendorong masyarakat 'Well Literate' agar mampu memilih produk keuangan legal dan logis (prinsip 2L: Legal & Logis) serta mengelola anggaran rumah tangga secara mandiri.",
            detailedSummary = "OJK menekankan empat pilar pengelolaan uang sehat: mencatat arus kas rutin, membedakan kebutuhan vs keinginan, memiliki tabungan darurat dan proteksi, serta memeriksa legalitas/izin regulator sebelum berinvestasi guna menghindari pinjol ilegal dan skema Ponzi.",
            keyQuotesOrHadith = "Prinsip 2L OJK: 'Sebelum berinvestasi atau bertransaksi, pastikan selalu Legal (berizin resmi) dan Logis (imbal hasil masuk akal).'",
            arabicDalil = "وَلَا تَقْفُ مَا لَيْسَ لَكَ بِهِ عِلْمٌ",
            dalilTranslation = "Dan janganlah kamu mengikuti sesuatu yang tidak kamu ketahui. (QS. Al-Isra': 36).",
            practicalImplementation = "Meningkatkan kewaspadaan pengguna terhadap skema investasi bodong, biaya tersembunyi, dan utang konsumtif ilegal.",
            referenceCitation = "Strategi Nasional Literasi Keuangan Indonesia (SNLKI), OJK RI."
        ),
        FinancialLiterature(
            id = "kerangka_cfp_rasio_sehat",
            title = "Kerangka Perencanaan Keuangan Keluarga (Rasio Sehat CFP)",
            author = "Standar Global Perencana Keuangan (CFP Board / FPSB Indonesia)",
            era = "Manajemen Keuangan Personal Modern",
            category = "MANAJEMEN_MODERN",
            primaryTopics = listOf("Saving Ratio >= 20%", "Debt Service Ratio <= 30%", "Dana Darurat 3–12 Bln", "Likuiditas & Net Worth"),
            corePrinciple = "Mengukur kesehatan finansial rumah tangga dengan angka objektif: likuiditas cukup, rasio tabungan positif, beban cicilan terkendali, dan pertumbuhan kekayaan bersih (net worth).",
            detailedSummary = "Empat rasio emas keuangan personal: 1) Rasio Tabungan & Investasi (idealnya >= 20% dari penghasilan, termasuk porsi sosial/infaq terencana). 2) Rasio Cicilan Hutang (DSR <= 30%–35% agar arus kas tidak tercekik). 3) Rasio Likuiditas Dana Darurat (3–6 bulan untuk lajang, 6–12 bulan untuk keluarga). 4) Rasio Kekayaan Bersih = Total Aset Produktif & Likuid dikurangi Total Kewajiban/Hutang.",
            keyQuotesOrHadith = "'Apa yang diukur secara rutin akan lebih mudah dikendalikan dan diperbaiki sebelum terjadi krisis arus kas.'",
            arabicDalil = "وَلْتَنْظُرْ نَفْسٌ مَا قَدَّمَتْ لِغَدٍ",
            dalilTranslation = "Dan hendaklah setiap diri memperhatikan apa yang telah diperbuatnya untuk hari esok. (QS. Al-Hasyr: 18).",
            practicalImplementation = "Melengkapi kartu analitik SLI, Budget 50/30/20, dan perbandingan tren MoM Hijriyah pada layar Analisis.",
            referenceCitation = "Financial Planning Standards Board (FPSB Indonesia) — Personal Financial Ratios Guide."
        ),
        FinancialLiterature(
            id = "behavioral_finance_bias",
            title = "Psikologi Keuangan & Bias Perilaku Konsumsi (Behavioral Finance)",
            author = "Literatur Ekonomi Perilaku Modern (Kahneman, Tversky & Thaler)",
            era = "Ekonomi Perilaku Kontemporer",
            category = "MANAJEMEN_MODERN",
            primaryTopics = listOf("Mental Accounting", "Present Bias", "Lifestyle Creep", "Loss Aversion", "Otomasi Menabung"),
            corePrinciple = "Keputusan finansial sering kali dipengaruhi emosi dan kebiasaan sesaat ketimbang hitungan logis; otomatisasi dan pencatatan harian efektif mematahkan bias konsumtif.",
            detailedSummary = "Beberapa jebakan psikologis yang sering merusak anggaran keluarga: 1) Lifestyle Creep (gaya hidup ikut naik secepat kenaikan gaji). 2) Present Bias (lebih memilih kenikmatan instan hari ini daripada keamanan finansial besok). 3) Mental Accounting (menganggap uang bonus/THR bebas dibelanjakan sembarangan dibanding gaji). 4) FOMO/Herd Behavior (ikut investasi atau belanja promo hanya karena takut tertinggal). Solusi praktisnya: sisihkan zakat/infaq dan tabungan di awal saat uang masuk (pay yourself & charity first), jeda 24–48 jam sebelum belanja non-primer, serta audit catatan bulanan.",
            keyQuotesOrHadith = "'Disiplin kecil yang diotomatisasi setiap gajian jauh lebih kuat daripada niat menabung sisa di akhir bulan.'",
            arabicDalil = "وَمَنْ يُوقَ شُحَّ نَفْسِهِ فَأُولَٰئِكَ هُمُ الْمُفْلِحُونَ",
            dalilTranslation = "Dan siapa yang dipelihara dari kekikiran/dorongan buruk dirinya, mereka itulah orang-orang yang beruntung. (QS. Al-Hasyr: 9).",
            practicalImplementation = "Menerapkan auto-deduct infaq saat pemasukan masuk, pos terpisah di Virtual Vault, dan pengingat batas anggaran bulanan.",
            referenceCitation = "Thinking, Fast and Slow (D. Kahneman) & Misbehaving (R. Thaler)."
        ),
        FinancialLiterature(
            id = "diversifikasi_aset_halal",
            title = "Strategi Diversifikasi Aset & Lindung Nilai Inflasi Halal",
            author = "Literatur Manajemen Portofolio Syariah Kontemporer",
            era = "Investasi & Proteksi Kekayaan Modern",
            category = "MANAJEMEN_MODERN",
            primaryTopics = listOf("Alokasi Aset", "Emas & Perak Fisik", "Sukuk Ritel / SBSN", "Reksadana & Saham DES", "Manajemen Risiko"),
            corePrinciple = "Jangan menaruh seluruh kekayaan dalam satu jenis aset; kombinasikan aset likuid, instrumen pendapatan tetap halal, dan aset pertumbuhan riil sesuai jangka waktu tujuan.",
            detailedSummary = "Pemetaan instrumen halal berdasarkan horizon waktu: 1) Jangka Pendek (< 1 tahun / Dana Darurat): Kas tunai, rekening wadiah, deposito syariah jatuh tempo pendek, dan reksadana pasar uang syariah. 2) Jangka Menengah (1–5 tahun / Qurban, Pendidikan, Umrah): Sukuk Negara Ritel/ST syariah, emas fisik batangan, dan reksadana pendapatan tetap syariah. 3) Jangka Panjang (> 5 tahun / Pensiun & Produktif): Saham syariah fundamental kuat (DES), reksadana saham/campuran syariah, properti produktif, dan modal usaha riil. Lakukan rebalancing berkala sekaligus evaluasi kewajiban zakat maal 2,5%.",
            keyQuotesOrHadith = "'Diversifikasi yang disiplin melindungi nilai harta keluarga dari guncangan inflasi dan fluktuasi satu sektor usaha.'",
            arabicDalil = "تَفَرَّقُوا فِي الْأَبْوَابِ (أثر عمر بن الخطاب)",
            dalilTranslation = "Nasihat klasik tentang mengelola harta: jangan kumpulkan seluruh aset hanya pada satu pintu usaha/komoditas agar risiko tetap terkendali.",
            practicalImplementation = "Memadukan pemantauan Multi-Dompet Valas, Pelacak Harga Emas & Perak, serta Proyeksi Arus Kas dan Haul Zakat.",
            referenceCitation = "Islamic Wealth Management: Theory & Practice (H. Ahmed & M. Kabir Hassan)."
        )
    )

    val allGlossaryEntries: List<FinancialGlossaryEntry> = listOf(
        FinancialGlossaryEntry(
            id = "glos_murabahah",
            term = "Murabahah",
            secondaryLabel = "المرابحة • Jual Beli Margin Transparan",
            category = GlossaryCategory.AKAD_SYARIAH,
            shortDefinition = "Akad jual beli suatu barang dengan menegaskan harga perolehan (modal) dan margin keuntungan yang disepakati bersama.",
            detailedExplanation = "Penjual wajib transparan menyebut harga beli asli dan berapa keuntungan yang ditambahkan. Harga jual tidak boleh berubah setelah akad ditandatangani, termasuk jika pembeli terlambat melunasi cicilan.",
            formulaOrIndicator = "Harga Jual = Harga Pokok + Margin Tetap Disepakati",
            referenceSource = "Fatwa DSN-MUI No. 04/2000",
            tags = listOf("jual beli", "kpr syariah", "margin", "cicilan tetap")
        ),
        FinancialGlossaryEntry(
            id = "glos_mudharabah",
            term = "Mudharabah",
            secondaryLabel = "المضاربة • Bagi Hasil Modal & Keahlian",
            category = GlossaryCategory.AKAD_SYARIAH,
            shortDefinition = "Kemitraan usaha di mana satu pihak menyediakan 100% modal (shahibul maal) dan pihak lain mengelola usaha (mudharib).",
            detailedExplanation = "Keuntungan dibagi menurut nisbah (persentase) yang disepakati di awal, sedangkan kerugian finansial ditanggung pemilik modal selama pengelola tidak lalai atau curang.",
            formulaOrIndicator = "Nisbah Contoh: 60% Pengelola : 40% Pemilik Modal (dari laba riil)",
            referenceSource = "Fatwa DSN-MUI No. 07/2000",
            tags = listOf("bagi hasil", "investasi", "tabungan syariah", "nisbah")
        ),
        FinancialGlossaryEntry(
            id = "glos_musyarakah",
            term = "Musyarakah (Syirkah)",
            secondaryLabel = "المشاركة • Kemitraan Patungan Modal",
            category = GlossaryCategory.AKAD_SYARIAH,
            shortDefinition = "Kerja sama dua pihak atau lebih yang sama-sama menyertakan modal dan ikut menanggung untung-rugi usaha.",
            detailedExplanation = "Laba dibagi sesuai nisbah yang disepakati bersama, sedangkan kerugian modal ditanggung secara proporsional sesuai porsi setoran modal masing-masing mitra.",
            formulaOrIndicator = "Porsi Rugi = Proporsi Modal Disetor",
            referenceSource = "Fatwa DSN-MUI No. 08/2000",
            tags = listOf("patungan", "kemitraan", "equity", "bagi hasil")
        ),
        FinancialGlossaryEntry(
            id = "glos_ijarah",
            term = "Ijarah & IMBT",
            secondaryLabel = "الإجارة • Sewa Manfaat / Jasa",
            category = GlossaryCategory.AKAD_SYARIAH,
            shortDefinition = "Akad pemindahan hak guna (manfaat) atas suatu barang atau jasa dalam jangka waktu tertentu dengan pembayaran sewa (ujrah), tanpa memindahkan kepemilikan barang.",
            detailedExplanation = "Ijarah Muntahiyah bit Tamlik (IMBT) menambahkan janji (wa'd) pemindahan kepemilikan di akhir masa sewa. Digunakan pada sewa properti, jasa keahlian, hingga sukuk ijarah.",
            referenceSource = "Fatwa DSN-MUI No. 09/2000 & No. 27/2002",
            tags = listOf("sewa", "ujrah", "imbt", "jasa")
        ),
        FinancialGlossaryEntry(
            id = "glos_wadiah",
            term = "Wadi'ah (Yad Amanah & Dhamanah)",
            secondaryLabel = "الوديعة • Titipan Murni",
            category = GlossaryCategory.AKAD_SYARIAH,
            shortDefinition = "Akad penitipan uang atau barang. Pada Wadi'ah Yad Dhamanah, penerima titipan boleh memanfaatkan dana dengan jaminan dikembalikan utuh kapan pun diminta.",
            detailedExplanation = "Dalam tabungan/giro wadi'ah, bank tidak boleh menjanjikan bunga/imbalan di awal; namun dapat memberi bonus sukarela murni atas kebijakannya sendiri.",
            referenceSource = "Fatwa DSN-MUI No. 01/2000 & No. 02/2000",
            tags = listOf("titipan", "tabungan", "e-wallet", "bonus sukarela")
        ),
        FinancialGlossaryEntry(
            id = "glos_qardh",
            term = "Qardh & Qardhul Hasan",
            secondaryLabel = "القرض الحسن • Pinjaman Kebajikan Tanpa Bunga",
            category = GlossaryCategory.AKAD_SYARIAH,
            shortDefinition = "Pinjaman dana yang wajib dikembalikan sama persis sebesar pokok pinjamannya tanpa syarat tambahan/bunga sedikit pun.",
            detailedExplanation = "Kelebihan sukarela saat pelunasan tanpa perjanjian awal disebut Husnul Qadha dan dibolehkan. Sebaliknya, tambahan yang dipersyaratkan sejak akad adalah riba.",
            referenceSource = "Fatwa DSN-MUI No. 19/2001",
            tags = listOf("hutang", "pinjaman", "tanpa bunga", "husnul qadha")
        ),
        FinancialGlossaryEntry(
            id = "glos_wakalah",
            term = "Wakalah (bil Ujrah)",
            secondaryLabel = "الوكالة • Pelimpahan Kuasa / Perwakilan",
            category = GlossaryCategory.AKAD_SYARIAH,
            shortDefinition = "Akad pendelegasian wewenang dari satu pihak kepada pihak lain untuk melakukan urusan tertentu, baik sukarela maupun dengan imbalan jasa (ujrah).",
            detailedExplanation = "Banyak digunakan pada layanan transfer pembayaran, agen penjualan halal, pengelolaan dana pensiun syariah, serta pengelolaan dana tabarru' pada asuransi syariah.",
            referenceSource = "Fatwa DSN-MUI No. 10/2000",
            tags = listOf("perwakilan", "agen", "ujrah", "fee jasa")
        ),
        FinancialGlossaryEntry(
            id = "glos_salam_istishna",
            term = "Salam & Istishna'",
            secondaryLabel = "السلم والاستصناع • Jual Beli Pesanan",
            category = GlossaryCategory.AKAD_SYARIAH,
            shortDefinition = "Salam adalah pembelian barang dengan spesifikasi jelas yang dibayar lunas di muka; Istishna' adalah pesanan produksi/manufaktur yang pembayaran dan penyerahannya dapat bertahap.",
            detailedExplanation = "Menjadi solusi halal bagi bisnis pertanian, manufaktur, konstruksi, dan sistem pre-order agar terhindar dari ketidakjelasan objek (gharar).",
            referenceSource = "Fatwa DSN-MUI No. 05/2000 & No. 06/2000",
            tags = listOf("pesanan", "pre-order", "produksi", "manufaktur")
        ),
        FinancialGlossaryEntry(
            id = "glos_sharf",
            term = "Sharf",
            secondaryLabel = "الصرف • Pertukaran Mata Uang",
            category = GlossaryCategory.AKAD_SYARIAH,
            shortDefinition = "Akad pertukaran satu mata uang dengan mata uang lain yang wajib dilakukan secara tunai/spot dan bukan untuk spekulasi.",
            detailedExplanation = "Jika mata uangnya sama (IDR ke IDR), wajib sama nilai dan tunai. Jika berbeda (mis. IDR ke SAR/USD), boleh mengikuti kurs pasar asalkan serah terima tunai/spot.",
            referenceSource = "Fatwa DSN-MUI No. 28/2002",
            tags = listOf("valas", "forex", "kurs", "spot")
        ),
        FinancialGlossaryEntry(
            id = "glos_rahn_hawalah",
            term = "Rahn & Hawalah",
            secondaryLabel = "الرهن والحوالة • Gadai & Alih Hutang",
            category = GlossaryCategory.AKAD_SYARIAH,
            shortDefinition = "Rahn adalah menjadikan barang berharga (mis. emas) sebagai jaminan hutang; Hawalah adalah pengalihan kewajiban hutang dari satu pihak kepada pihak lain.",
            detailedExplanation = "Dalam gadai syariah (rahn), biaya pemeliharaan dan penyimpanan jaminan (ujrah) didasarkan pada biaya riil yang wajar, bukan persentase besarnya nominal pinjaman.",
            referenceSource = "Fatwa DSN-MUI No. 25/2002 & No. 12/2000",
            tags = listOf("gadai", "jaminan", "alih hutang", "rahn")
        ),
        FinancialGlossaryEntry(
            id = "glos_riba",
            term = "Riba (Nasi'ah & Fadhl)",
            secondaryLabel = "الربا • Tambahan Batil / Bunga",
            category = GlossaryCategory.LARANGAN_SYARIAH,
            shortDefinition = "Riba Nasi'ah ialah tambahan atas pokok pinjaman akibat penundaan waktu; Riba Fadhl ialah pertukaran barang sejenis ribawi dengan takaran berbeda atau tidak tunai.",
            detailedExplanation = "Seluruh bunga bank konvensional, rentenir, denda berbunga pinjol/paylater, dan barter emas berbeda berat termasuk riba yang diharamkan secara tegas.",
            referenceSource = "QS. Al-Baqarah: 275–279 & Fatwa MUI No. 1/2004",
            tags = listOf("bunga", "ribawi", "haram", "pinjaman")
        ),
        FinancialGlossaryEntry(
            id = "glos_gharar",
            term = "Gharar",
            secondaryLabel = "الغرر • Ketidakpastian Ekstrem",
            category = GlossaryCategory.LARANGAN_SYARIAH,
            shortDefinition = "Ketidakjelasan objek, harga, kuantitas, mutu, atau waktu penyerahan dalam akad yang memicu risiko penipuan dan perselisihan.",
            detailedExplanation = "Contoh gharar terlarang: menjual ikan yang masih bebas di laut, buah belum jadi, atau membeli kotak misteri (mystery box) yang isinya tak diketahui nilainya.",
            referenceSource = "HR. Muslim No. 1513",
            tags = listOf("ketidakjelasan", "mystery box", "kontrak", "spekulasi")
        ),
        FinancialGlossaryEntry(
            id = "glos_maysir",
            term = "Maysir (Qimar)",
            secondaryLabel = "الميسر • Perjudian & Spekulasi Nol-Jumlah",
            category = GlossaryCategory.LARANGAN_SYARIAH,
            shortDefinition = "Transaksi bersifat untung-untungan (zero-sum game) di mana keuntungan satu pihak sepenuhnya berasal dari kerugian pihak lain tanpa nilai tambah riil.",
            detailedExplanation = "Mencakup judi daring (judol), taruhan olahraga, lotre berbayar, serta instrumen perdagangan spekulatif murni yang menyerupai taruhan.",
            referenceSource = "QS. Al-Ma'idah: 90–91",
            tags = listOf("judi", "qimar", "taruhan", "zero sum")
        ),
        FinancialGlossaryEntry(
            id = "glos_tadlis_ihtikar",
            term = "Tadlis & Ihtikar",
            secondaryLabel = "التدليس والاحتكار • Penipuan & Penimbunan",
            category = GlossaryCategory.LARANGAN_SYARIAH,
            shortDefinition = "Tadlis adalah menyembunyikan cacat barang atau memalsukan informasi transaksi; Ihtikar adalah menimbun barang kebutuhan pokok agar harga melonjak.",
            detailedExplanation = "Keduanya merusak keadilan pasar dan membatalkan prinsip saling ridha dalam jual beli.",
            referenceSource = "HR. Muslim No. 101 & No. 1605",
            tags = listOf("penipuan", "timbangan", "monopoli", "penimbunan")
        ),
        FinancialGlossaryEntry(
            id = "glos_israf_tabdzir",
            term = "Israf & Tabdzir",
            secondaryLabel = "الإسراف والتبذير • Berlebih-lebihan & Sia-sia",
            category = GlossaryCategory.LARANGAN_SYARIAH,
            shortDefinition = "Israf adalah melampaui batas kewajaran dalam hal yang halal; Tabdzir adalah membelanjakan harta pada perkara maksiat atau sia-sia tanpa manfaat.",
            detailedExplanation = "Pengendalian israf dan tabdzir menjadi tujuan inti pos anggaran, peringatan rasio pengeluaran, dan penguatan sifat qana'ah.",
            referenceSource = "QS. Al-A'raf: 31 & QS. Al-Isra': 26–27",
            tags = listOf("boros", "gaya hidup", "anggaran", "qawama")
        ),
        FinancialGlossaryEntry(
            id = "glos_saving_ratio",
            term = "Rasio Tabungan (Saving Ratio)",
            secondaryLabel = "Personal Finance Ratio • Kesehatan Kas",
            category = GlossaryCategory.RASIO_FINANSIAL,
            shortDefinition = "Persentase penghasilan bersih bulanan yang berhasil disisihkan untuk tabungan, dana darurat, investasi halal, dan tujuan ibadah.",
            detailedExplanation = "Patokan ideal perencana keuangan adalah minimal 20% (termasuk porsi ZISWAF terencana bila digabung pada kategori akumulasi & sosial). Nilai < 10% menandakan arus kas rapuh.",
            formulaOrIndicator = "(Tabungan + Investasi + Tujuan Ibadah) / Penghasilan Bersih x 100%  (Ideal >= 20%)",
            referenceSource = "Standar Perencanaan Keuangan Keluarga (FPSB / CFP)",
            tags = listOf("rasio", "tabungan", "arus kas", "kesehatan finansial")
        ),
        FinancialGlossaryEntry(
            id = "glos_dsr_ratio",
            term = "Rasio Cicilan Hutang (DSR)",
            secondaryLabel = "Debt Service Ratio • Batas Aman Hutang",
            category = GlossaryCategory.RASIO_FINANSIAL,
            shortDefinition = "Persentase penghasilan bersih bulanan yang digunakan untuk membayar seluruh cicilan hutang/kewajiban tetap.",
            detailedExplanation = "Rasio di bawah 30% dinilai sehat, 30%–40% perlu waspada, dan di atas 40% berisiko tinggi menimbulkan defisit rumah tangga serta gagal bayar.",
            formulaOrIndicator = "Total Cicilan Hutang Bulanan / Penghasilan Bersih x 100%  (Sehat <= 30%)",
            referenceSource = "Standar FPSB Indonesia & Literasi OJK",
            tags = listOf("cicilan", "hutang", "dsr", "risiko defisit")
        ),
        FinancialGlossaryEntry(
            id = "glos_emergency_ratio",
            term = "Rasio Dana Darurat (Liquidity Ratio)",
            secondaryLabel = "Emergency Fund Runway • Ketahanan Krisis",
            category = GlossaryCategory.RASIO_FINANSIAL,
            shortDefinition = "Jumlah bulan pengeluaran pokok rumah tangga yang sanggup ditutupi oleh aset kas likuid jika penghasilan tiba-tiba berhenti.",
            detailedExplanation = "Idealnya 3–6 bulan untuk lajang berpenghasilan tetap, 6–9 bulan untuk keluarga dengan tanggungan, dan 9–12 bulan untuk pengusaha atau pekerja lepas.",
            formulaOrIndicator = "Total Aset Likuid / Pengeluaran Pokok Bulanan  (Ideal: 3–12 Bulan)",
            referenceSource = "Standar CFP & Konsep Iddikhar Syariah",
            tags = listOf("dana darurat", "likuiditas", "runway", "iddikhar")
        ),
        FinancialGlossaryEntry(
            id = "glos_net_worth",
            term = "Kekayaan Bersih (Net Worth)",
            secondaryLabel = "Total Assets - Total Liabilities",
            category = GlossaryCategory.RASIO_FINANSIAL,
            shortDefinition = "Nilai bersih kekayaan finansial setelah seluruh harta/aset (kas, valas, emas, tabungan, piutang lancar) dikurangi seluruh kewajiban/hutang.",
            detailedExplanation = "Digunakan sebagai tolok ukur pertumbuhan finansial tahunan sekaligus acuan awal pemeriksaan kelayakan nisab Zakat Maal (khusus aset lancar wajib zakat).",
            formulaOrIndicator = "Total Aset - Total Hutang & Kewajiban (Belum termasuk Vault Amanah org lain)",
            referenceSource = "Akuntansi Double-Entry & Standar AAOIFI",
            tags = listOf("kekayaan bersih", "aset", "hutang", "neraca")
        ),
        FinancialGlossaryEntry(
            id = "glos_nisab_haul",
            term = "Nisab & Haul",
            secondaryLabel = "النصاب والحول • Syarat Wajib Zakat",
            category = GlossaryCategory.ZISWAF_WARIS,
            shortDefinition = "Nisab adalah batas minimal jumlah harta wajib zakat (85g emas / 595g perak / 653kg gabah); Haul adalah masa kepemilikan genap 1 tahun Hijriah (~354 hari).",
            detailedExplanation = "Sebagian zakat tidak mensyaratkan haul, yakni zakat pertanian (saat panen), rikaz (20% saat ditemukan), dan ma'din (2,5% saat penambangan).",
            formulaOrIndicator = "Nisab Maal = 85 gram x Harga Emas Murni/gram",
            referenceSource = "HR. Abu Dawud No. 1573 & PMA No. 52/2014",
            tags = listOf("nisab", "haul", "85 gram", "354 hari", "zakat")
        ),
        FinancialGlossaryEntry(
            id = "glos_asnaf_tathhir",
            term = "8 Asnaf & Tathhir (Pemurnian Harta)",
            secondaryLabel = "الأصناف الثمانية والتطهير",
            category = GlossaryCategory.ZISWAF_WARIS,
            shortDefinition = "8 Asnaf adalah golongan sah penerima zakat (QS. At-Taubah: 60). Tathhir adalah pemisahan dana non-halal (bunga bank) ke fasilitas umum tanpa niat pahala sedekah.",
            detailedExplanation = "Dana zakat wajib diberikan kepada salah satu dari 8 asnaf: Fakir, Miskin, Amil, Muallaf, Riqab, Gharimin, Fisabilillah, Ibnu Sabil. Sedangkan dana non-halal disalurkan murni untuk pembersihan harta.",
            referenceSource = "QS. At-Taubah: 60 & Fatwa DSN-MUI No. 123/2018",
            tags = listOf("asnaf", "mustahiq", "tathhir", "dana syubhat", "zakat")
        ),
        FinancialGlossaryEntry(
            id = "glos_faraidh_tirkah",
            term = "Faraidh, Tirkah & Wasiat",
            secondaryLabel = "الفرائض والتركة • Hukum Waris Islam",
            category = GlossaryCategory.ZISWAF_WARIS,
            shortDefinition = "Ilmu pembagian harta warisan (tirkah) sesuai porsi pasti Al-Qur'an setelah dipotong biaya jenazah, hutang, dan wasiat (maksimal 1/3 harta).",
            detailedExplanation = "Ahli waris yang berhak mendapat bagian tetap disebut Ashabul Furudh, sedangkan sisa harta diberikan kepada 'Ashabah sesuai urutan kekerabatan.",
            formulaOrIndicator = "Tirkah Bersih = Aset - Biaya Jenazah - Hutang - Wasiat (<= 1/3)",
            referenceSource = "QS. An-Nisa': 11–12 & KHI Buku II",
            tags = listOf("waris", "faraidh", "tirkah", "wasiat")
        )
    )
}
