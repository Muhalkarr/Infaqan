package com.example.core.grounding

val hadithRibaAndTradeEntries: List<HadithFinanceEntry> = listOf(
    HadithFinanceEntry(
        id = "hr_muslim_1598_laknat_riba",
        title = "Laknat bagi Pemakan, Pemberi, Pencatat, dan Saksi Riba",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab al-Musaqah, No. 1598",
        grade = HadithAuthenticityGrade.SHAHIH_MUSLIM,
        category = HadithFinanceCategory.RIBA_DAN_HUTANG,
        companionNarrator = "Jabir bin Abdullah RA",
        sanadChain = "Imam Muslim <- Muhammad bin ash-Shabbah dan Zuhair bin Harb serta Utsman bin Abi Syaibah <- Husyaim <- Abu az-Zubair <- Jabir bin Abdullah RA.",
        arabicText = "لَعَنَ رَسُولُ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ آكِلَ الرِّبَا، وَمُوكِلَهُ، وَكَاتِبَهُ، وَشَاهِدَيْهِ، وَقَالَ: هُمْ سَوَاءٌ",
        transliteration = "La'ana Rasuulullaahi shallallaahu 'alaihi wa sallama aakilar-ribaa, wa muukilahu, wa kaatibahu, wa syaahidaihi, wa qaala: hum sawaa'.",
        translationId = "Rasulullah SAW melaknat pemakan riba, pemberi (yang meminjam/membayar) riba, pencatatnya, dan dua saksinya. Beliau bersabda: 'Mereka semua sama (dalam dosanya).'",
        asbabulWurud = "Setelah turunnya rangkaian ayat pengharaman riba di akhir kehidupan Rasulullah SAW (QS. Al-Baqarah: 275–281), sebagian masyarakat masih berusaha memisahkan tanggung jawab moral dengan berdalih hanya menjadi perantara atau juru tulis akad. Hadits ini memutus rantai kolaborasi tersebut secara tegas.",
        detailedExplanation = "Imam an-Nawawi menjelaskan hadits ini menetapkan kaidah 'ta'awun 'alal itsmi' (tolong-menolong dalam dosa) yang haram dalam transaksi finansial. Meski tingkat dosanya bisa berbeda menurut peran, seluruh pihak yang terlibat sadar dan rela dalam akad ribawi ikut menanggung tanggung jawab hukum syariah. Karenanya, audit kepatuhan syariah modern (shariah screening) memeriksa bukan hanya sumber pendapatan bunga, tetapi juga struktur akad, pencatatan, dan keterlibatan dalam instrumen berbunga.",
        additionalSources = listOf(
            "Syarh Shahih Muslim karya Imam an-Nawawi, Juz 11, syarah hadits No. 1598",
            "QS. Al-Baqarah: 275–279 tentang peperangan terhadap praktik riba",
            "Fatwa MUI No. 1 Tahun 2004 tentang Bunga (Interest/Fa'idah)"
        ),
        financialApplication = "Dasar fitur Audit Kepatuhan Syariah & Tathhir (pemurnian bunga bank konvensional) agar catatan kas bebas dari unsur riba.",
        tags = listOf("riba", "laknat riba", "pencatat riba", "tathhir", "audit syariah")
    ),
    HadithFinanceEntry(
        id = "hr_muslim_1587_enam_komoditas_ribawi",
        title = "Enam Komoditas Ribawi & Kaidah Kesamaan Takaran serta Tunai",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab al-Musaqah, No. 1587",
        grade = HadithAuthenticityGrade.SHAHIH_MUSLIM,
        category = HadithFinanceCategory.RIBA_DAN_HUTANG,
        companionNarrator = "'Ubadah bin ash-Shamit RA",
        sanadChain = "Imam Muslim <- Abu Bakr bin Abi Syaibah <- Waki' <- Sufyan ats-Tsauri <- Khalid al-Hadzdza' <- Abu Qilabah <- Abu al-Asy'ats ash-Shan'ani <- 'Ubadah bin ash-Shamit RA <- Rasulullah SAW.",
        arabicText = "الذَّهَبُ بِالذَّهَبِ، وَالْفِضَّةُ بِالْفِضَّةِ، وَالْبُرُّ بِالْبُرِّ، وَالشَّعِيرُ بِالشَّعِيرِ، وَالتَّمْرُ بِالتَّمْرِ، وَالْمِلْحُ بِالْمِلْحِ، مِثْلًا بِمِثْلٍ، سَوَاءً بِسَوَاءٍ، يَدًا بِيَدٍ، فَإِذَا اخْتَلَفَتْ هَذِهِ الْأَصْنَافُ فَبِيعُوا كَيْفَ شِئْتُمْ إِذَا كَانَ يَدًا بِيَدٍ",
        transliteration = "Adz-dzahabu bidz-dzahabi, wal-fidhdhatu bil-fidhdhati, wal-burru bil-burri, wasy-sya'iiru bisy-sya'iiri, wat-tamru bit-tamri, wal-milhu bil-milhi, mitslan bi-mitslin, sawaa'an bi-sawaa'in, yadan bi-yadin, fa idzakhtalafat haadzihil-ashnaafu fabii'uu kaifa syi'tum idzaa kaana yadan bi-yad.",
        translationId = "Emas ditukar dengan emas, perak dengan perak, gandum dengan gandum, jelai dengan jelai, kurma dengan kurma, dan garam dengan garam harus sama takarannya, sama jenisnya, dan tunai (serah terima di tempat). Apabila berbeda jenisnya, maka juallah sesuka kalian asalkan secara tunai (serah terima di tempat).",
        asbabulWurud = "Dalam perdagangan barter dan pertukaran mata uang (sharf) di pasar Madinah, para pedagang sering menukar emas kualitas bagus dengan emas kualitas rendah secara timpang atau menunda penyerahan mata uang. Rasulullah SAW menetapkan aturan ketat agar emas, perak (alat tukar), dan bahan pangan pokok tidak dijadikan sarana spekulasi maupun riba fadhl dan riba nasi'ah.",
        detailedExplanation = "Inilah hadits induk tentang Riba Fadhl (kelebihan pada pertukaran komoditas sejenis) dan Riba Nasi'ah (penundaan serah terima pada komoditas satu 'illah). Para ulama mengqiyaskan emas dan perak ke seluruh mata uang fiat modern (Rupiah, Dolar, Riyal): tukar Rupiah ke Rupiah harus sama nominal dan tunai, sementara tukar Rupiah ke Dolar (berbeda jenis namun satu 'illah alat tukar) boleh berbeda sesuai kurs pasar asalkan serah terima dilakukan seketika (spot/yadan bi-yad), bukan spekulasi tunda.",
        additionalSources = listOf(
            "Fatwa DSN-MUI No. 28/DSN-MUI/III/2002 tentang Jual Beli Mata Uang (Al-Sharf)",
            "Fatwa DSN-MUI No. 77/DSN-MUI/V/2010 tentang Jual Beli Emas secara Tidak Tunai (perdebatan ulama)",
            "Bidayatul Mujtahid karya Ibnu Rusyd, Kitab ash-Sharf"
        ),
        financialApplication = "Menjadi rujukan verifikasi akad penukaran mata uang, pembelian emas fisik di modul Nisab Emas/Perak, dan pencatatan transfer antar-dompet.",
        tags = listOf("riba fadhl", "riba nasiah", "al-sharf", "emas perak", "yadan bi yad")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_2079_kejujuran_jual_beli",
        title = "Keberkahan Jual Beli yang Jujur dan Transparan",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab al-Buyu', No. 2079",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.JUAL_BELI_DAN_AKAD,
        companionNarrator = "Hakim bin Hizam RA",
        sanadChain = "Imam al-Bukhari <- Sulaiman bin Harb <- Syu'bah <- Qatadah <- Shalih Abu al-Khalil <- Abdullah bin al-Harits <- Hakim bin Hizam RA <- Rasulullah SAW.",
        arabicText = "الْبَيِّعَانِ بِالْخِيَارِ مَا لَمْ يَتَفَرَّقَا، فَإِنْ صَدَقَا وَبَيَّنَا بُورِكَ لَهُمَا فِي بَيْعِهِمَا، وَإِنْ كَتَمَا وَكَذَبَا مُحِقَتْ بَرَكَةُ بَيْعِهِمَا",
        transliteration = "Al-bayyi'aani bil-khiyaari maa lam yatafarraqaa, fa in shadaqaa wa bayyanaa buurika lahumaa fii bai'ihimaa, wa in katamaa wa kadzabaa muhiqat barakatu bai'ihimaa.",
        translationId = "Dua orang yang berjual beli memiliki hak khiyar (melanjutkan atau membatalkan) selama keduanya belum berpisah. Jika keduanya jujur dan menjelaskan (keadaan barang/cacat), maka keduanya diberkahi dalam jual belinya. Namun jika keduanya menyembunyikan (cacat) dan berdusta, maka dihapuskan keberkahan dari jual beli keduanya.",
        asbabulWurud = "Pasar Madinah adalah pusat perdagangan terbuka yang menuntut kepercayaan tinggi tanpa regulasi kontrak tertulis yang rumit. Hakim bin Hizam RA—seorang pedagang Quraisy senior yang masuk Islam saat Fathu Makkah—meriwayatkan prinsip dasar etika pasar Nabi SAW mengenai hak pembatalan (khiyar majlis) dan kewajiban keterbukaan informasi.",
        detailedExplanation = "Ibnu Hajar al-'Asqalani menekankan bahwa 'muhiqat barakatu bai'ihimaa' berarti keuntungan materi mungkin saja tampak besar di awal, namun tergerus oleh sengketa, kehilangan kepercayaan pelanggan, kerusakan aset, atau hilangnya ketenteraman. Hadits ini menjadi dalil perlindungan konsumen Islam (transparency & full disclosure): penjual wajib mengungkap cacat barang (aib) dan pembeli jujur dalam pembayaran.",
        additionalSources = listOf(
            "Shahih Muslim, Kitab al-Buyu', No. 1532",
            "Fath al-Bari, syarah hadits No. 2079 tentang Khiyar Majlis dan Khiyar 'Aib"
        ),
        financialApplication = "Relevan bagi pengguna modul Zakat Perniagaan & arsip nota agar laporan usaha selalu transparan, jujur, dan mudah diaudit.",
        tags = listOf("jual beli", "khiyar", "kejujuran", "transparansi", "anti penipuan")
    ),
    HadithFinanceEntry(
        id = "hr_muslim_1513_larangan_gharar",
        title = "Larangan Jual Beli Mengandung Gharar (Ketidakjelasan Berlebihan)",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab al-Buyu', No. 1513",
        grade = HadithAuthenticityGrade.SHAHIH_MUSLIM,
        category = HadithFinanceCategory.JUAL_BELI_DAN_AKAD,
        companionNarrator = "Abu Hurairah RA",
        sanadChain = "Imam Muslim <- Abu Bakr bin Abi Syaibah <- Abdullah bin Idris dan Yahya bin Sa'id serta Abu Usamah <- 'Ubaidullah <- Abu az-Zinad <- Al-A'raj <- Abu Hurairah RA.",
        arabicText = "نَهَى رَسُولُ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ عَنْ بَيْعِ الْحَصَاةِ، وَعَنْ بَيْعِ الْغَرَرِ",
        transliteration = "Nahaa Rasuulullaahi shallallaahu 'alaihi wa sallama 'an bai'il-hashaati, wa 'an bai'il-gharar.",
        translationId = "Rasulullah SAW melarang jual beli dengan lemparan kerikil (hashah) dan melarang jual beli yang mengandung gharar (ketidakjelasan/spekulasi).",
        asbabulWurud = "Pada era jahiliyah, dikenal praktik 'bai'ul hashaah' yaitu pembeli melempar kerikil ke hamparan barang atau kain dan barang yang terkena lemparan wajib dibeli dengan harga tetap tanpa mengetahui spesifikasi maupun kualitasnya. Nabi SAW melarang seluruh bentuk transaksi serupa yang mengadu nasib layaknya judi.",
        detailedExplanation = "Imam an-Nawawi menyatakan hadits ini adalah salah satu pilar utama fiqh muamalah karena memayungi ribuan kasus kontemporer: menjual barang yang belum ada/tidak jelas spesifikasinya, harga ganda yang ambigu, asuransi konvensional berbasis spekulasi murni, hingga derivatif berisiko ekstrem. Namun para ulama mengecualikan gharar ringan (gharar yasir) yang sulit dihindari dalam transaksi lazim seperti membeli fondasi rumah atau buah di dalam kulitnya.",
        additionalSources = listOf(
            "Syarh Shahih Muslim karya Imam an-Nawawi, Juz 10, pembahasan klasifikasi gharar fahisy dan gharar yasir",
            "Standar Syariah AAOIFI No. 31 mengenai Controls on Gharar in Financial Transactions"
        ),
        financialApplication = "Mendasari pencatatan akad yang jelas (nilai nominal pasti, sumber dompet, kategori, dan jatuh tempo) pada setiap transaksi.",
        tags = listOf("gharar", "spekulasi", "bai al hashaah", "kepastian akad", "muamalah")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_2072_usaha_tangan_sendiri",
        title = "Sebaik-baik Makanan Adalah dari Hasil Usaha Tangan Sendiri",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab al-Buyu', No. 2072",
        grade = HadithAuthenticityGrade.SHAHIH_BUKHARI,
        category = HadithFinanceCategory.JUAL_BELI_DAN_AKAD,
        companionNarrator = "Al-Miqdam bin Ma'dikarib RA",
        sanadChain = "Imam al-Bukhari <- Ibrahim bin Musa <- 'Isa bin Yunus <- Tsaur bin Yazid <- Khalid bin Ma'dan <- Al-Miqdam bin Ma'dikarib RA <- Rasulullah SAW.",
        arabicText = "مَا أَكَلَ أَحَدٌ طَعَامًا قَطُّ خَيْرًا مِنْ أَنْ يَأْكُلَ مِنْ عَمَلِ يَدِهِ، وَإِنَّ نَبِيَّ اللَّهِ دَاوُدَ عَلَيْهِ السَّلَامُ كَانَ يَأْكُلُ مِنْ عَمَلِ يَدِهِ",
        transliteration = "Maa akala ahadun tha'aaman qaththu khairan min an ya'kula min 'amali yadihi, wa inna nabiyyallaahi Daawuuda 'alaihis-salaamu kaana ya'kulu min 'amali yadih.",
        translationId = "Tidaklah seseorang memakan makanan yang lebih baik daripada memakan hasil kerja tangannya sendiri. Dan sesungguhnya Nabi Allah Dawud AS makan dari hasil usaha tangannya sendiri.",
        asbabulWurud = "Sabda ini mengangkat martabat kerja produktif dan kemandirian ekonomi di atas sikap berpangku tangan atau meminta-minta. Bahkan seorang nabi sekaligus raja sebesar Dawud AS tetap menekuni kerajinan baju besi agar kebutuhan pribadinya dipenuhi dari keringat halal.",
        detailedExplanation = "Hadits ini menjadi etos kerja islami: kekayaan yang dibangun dari produksi nilai nyata (pertanian, industri, jasa, perdagangan jujur) jauh lebih mulia daripada rente pasif berbunga atau ketergantungan pada bantuan pihak lain. Dalam ekonomi modern, hal ini mendorong peningkatan rasio pendapatan aktif/produktif sebelum mengalokasikan dana ke investasi halal yang terverifikasi.",
        additionalSources = listOf(
            "Fath al-Bari, syarah hadits No. 2072 (perbandingan keutamaan bertani, berniaga, dan industri)",
            "Shahih al-Bukhari, No. 1471 (keutamaan mencari kayu bakar daripada meminta-minta)"
        ),
        financialApplication = "Mendorong pelacakan sumber pemasukan produktif dan penghitungan Zakat Profesi serta Zakat Perniagaan secara akurat.",
        tags = listOf("etos kerja", "halal", "mandiri", "nabi dawud", "pendapatan aktif")
    ),
    HadithFinanceEntry(
        id = "hr_muslim_1605_larangan_ihtikar",
        title = "Larangan Menimbun Barang Kebutuhan Pokok (Ihtikar)",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab al-Musaqah, No. 1605",
        grade = HadithAuthenticityGrade.SHAHIH_MUSLIM,
        category = HadithFinanceCategory.JUAL_BELI_DAN_AKAD,
        companionNarrator = "Ma'mar bin Abdullah RA",
        sanadChain = "Imam Muslim <- Abdullah bin Maslamah bin Qa'nab <- Sulaiman bin Bilal <- Yahya bin Sa'id <- Sa'id bin al-Musayyab <- Ma'mar bin Abdullah RA <- Rasulullah SAW.",
        arabicText = "لَا يَحْتَكِرُ إِلَّا خَاطِئٌ",
        transliteration = "Laa yahtakiru illaa khaathi'.",
        translationId = "Tidaklah melakukan penimbunan (ihtikar) melainkan orang yang berdosa besar.",
        asbabulWurud = "Sa'id bin al-Musayyab pernah diingatkan oleh sebagian pedagang bahwa dirinya ikut menyimpan sebagian minyak. Beliau menjelaskan konteks larangan Ma'mar bin Abdullah RA: yang diharamkan bukan sekadar menyimpan stok wajar untuk persediaan dagang normal, melainkan sengaja membeli kebutuhan pokok saat langka lalu menahannya demi melambungkan harga pasar.",
        detailedExplanation = "Kata 'khaathi'' dalam bahasa Arab klasik menunjukkan pelaku dosa yang sengaja menyimpang, bukan kekeliruan ringan. Imam an-Nawawi dan mayoritas ulama menjelaskan ihtikar dilarang keras karena merugikan hajat hidup orang banyak serta merusak mekanisme harga pasar yang adil. Apabila terjadi kelangkaan akibat ihtikar, pemerintah berhak memaksa penimbun menjual barang dengan harga wajar.",
        additionalSources = listOf(
            "Syarh Shahih Muslim karya Imam an-Nawawi, Juz 11, Bab Tahrim al-Ihtikar",
            "Sunan Abi Dawud, No. 3447 (batasan ihtikar pada komoditas pangan pokok)"
        ),
        financialApplication = "Menegaskan standar etika investasi & dagang agar saldo usaha atau komoditas bebas dari praktik manipulasi pasokan.",
        tags = listOf("ihtikar", "penimbunan", "etika pasar", "keadilan harga", "monopoli")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_2287_penundaan_utang_zalim",
        title = "Menunda Pembayaran Utang bagi Orang yang Mampu Adalah Kezaliman",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab al-Hawalat, No. 2287",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.RIBA_DAN_HUTANG,
        companionNarrator = "Abu Hurairah RA",
        sanadChain = "Imam al-Bukhari <- Abdullah bin Yusuf <- Malik bin Anas <- Abu az-Zinad <- Al-A'raj <- Abu Hurairah RA <- Rasulullah SAW.",
        arabicText = "مَطْلُ الْغَنِيِّ ظُلْمٌ، وَإِذَا أُتْبِعَ أَحَدُكُمْ عَلَى مَلِيءٍ فَلْيَتْبَعْ",
        transliteration = "Mathlul-ghaniyyi zhulmun, wa idzaa utbi'a ahadukum 'alaa malii'in falyatba'.",
        translationId = "Penundaan (pembayaran utang) oleh orang yang mampu adalah suatu kezaliman. Dan apabila salah seorang di antara kalian dialihkan piutangnya (hawalah) kepada pihak yang mampu membayar, maka hendaklah ia menerimanya.",
        asbabulWurud = "Di kalangan pedagang Madinah, transaksi jual beli tangguh dan pinjaman Qardh adalah penggerak utama likuiditas. Ketika debitur yang sebenarnya memiliki dana tunai menunda-nunda pelunasan saat jatuh tempo, arus kas kreditur ikut lumpuh. Rasulullah SAW mengecam penundaan tersebut sebagai bentuk kezaliman.",
        detailedExplanation = "Ibnu Hajar al-'Asqalani menjelaskan bahwa syarat seseorang disebut berdosa karena menunda utang adalah ia benar-benar mampu (ghaniyyun/wajidun) saat jatuh tempo tiba dan kreditur telah menagih. Apabila debitur tidak mampu membayar akibat kesulitan riil, maka ia tidak zalim dan wajib diberi kelonggaran (QS. Al-Baqarah: 280). Sementara kalimat kedua menjadi landasan akad Hawalah (pengalihan utang) dalam keuangan syariah.",
        additionalSources = listOf(
            "Shahih Muslim, Kitab al-Musaqah, No. 1564",
            "Fatwa DSN-MUI No. 12/DSN-MUI/IV/2000 tentang Hawalah"
        ),
        financialApplication = "Mendasari sistem peringatan jatuh tempo Qardh (H-7, H-3, H-1, Hari-H & lewat tempo) pada modul Hutang/Piutang Amanah Ledger.",
        tags = listOf("utang", "qardh", "jatuh tempo", "zalim", "hawalah")
    ),
    HadithFinanceEntry(
        id = "hr_muslim_1563_menangguhkan_orang_sulit",
        title = "Keutamaan Memberi Kelonggaran atau Membebaskan Utang Orang Kesulitan",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab al-Musaqah, No. 1563",
        grade = HadithAuthenticityGrade.SHAHIH_MUSLIM,
        category = HadithFinanceCategory.RIBA_DAN_HUTANG,
        companionNarrator = "Abu al-Yasar RA",
        sanadChain = "Imam Muslim <- Abu Bakr bin Abi Syaibah dan Ishaq bin Ibrahim <- Abdah bin Sulaiman <- Abdul Malik bin Abi Sulaiman <- Rib'i bin Hirasy <- Abu al-Yasar Ka'b bin 'Amr RA <- Rasulullah SAW.",
        arabicText = "مَنْ أَنْظَرَ مُعْسِرًا أَوْ وَضَعَ عَنْهُ، أَظَلَّهُ اللَّهُ فِي ظِلِّهِ",
        transliteration = "Man anzhara mu'siran au wadha'a 'anhu, azhallahullaahu fii zhillih.",
        translationId = "Barangsiapa memberi penangguhan (kelonggaran waktu) kepada orang yang sedang kesulitan membayar utang atau membebaskannya, maka Allah akan menaunginya di bawah naungan-Nya (pada hari kiamat).",
        asbabulWurud = "Abu al-Yasar RA pernah menagih piutang kepada seorang lelaki dari Bani Salamah yang sedang tidak punya uang sehingga bersembunyi di dalam rumahnya. Ketika istri lelaki itu memberi tahu bahwa suaminya sedang kesulitan, Abu al-Yasar RA mengeluarkan catatan piutangnya lalu menghapusnya sambil menyampaikan hadits yang pernah ia dengar langsung dari Rasulullah SAW.",
        detailedExplanation = "Hadits ini menunjukkan dua pilihan mulia bagi kreditur ketika debitur benar-benar pailit: memperpanjang jatuh tempo tanpa denda bunga (restrukturisasi Qardh Hasan), atau memutihkan sebagian/seluruh piutang sebagai sedekah. Sikap ini menjadi penyeimbang tegas terhadap hadits larangan menunda utang bagi yang mampu.",
        additionalSources = listOf(
            "Shahih Muslim, Kitab az-Zuhd war-Raqa'iq, No. 3006 (kisah lengkap Abu al-Yasar RA)",
            "QS. Al-Baqarah: 280 tentang perintah memberi tangguh kepada debitur kesulitan"
        ),
        financialApplication = "Diwujudkan dalam fitur status Qardh 'Diikhlaskan / Sedekah' pada modul Hutang & Piutang tanpa mengenakan bunga keterlambatan.",
        tags = listOf("piutang", "qardh hasan", "restrukturisasi", "kelonggaran", "sedekah piutang")
    ),
    HadithFinanceEntry(
        id = "hr_muslim_1601_melunasi_dengan_baik",
        title = "Sebaik-baik Manusia Adalah yang Paling Baik dalam Membayar Utang",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab al-Musaqah, No. 1601",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.RIBA_DAN_HUTANG,
        companionNarrator = "Abu Hurairah RA",
        sanadChain = "Imam Muslim <- Abu Bakr bin Abi Syaibah dan Zuhair bin Harb <- Sufyan bin 'Uyainah <- Abu az-Zinad <- Al-A'raj <- Abu Hurairah RA.",
        arabicText = "فَإِنَّ خَيْرَكُمْ أَحْسَنُكُمْ قَضَاءً",
        transliteration = "Fa inna khairakum ahsanukum qadhaa'aa.",
        translationId = "Maka sesungguhnya sebaik-baik kalian adalah yang paling baik dalam melunasi utangnya.",
        asbabulWurud = "Seorang laki-laki yang meminjamkan seekor unta muda kepada Nabi SAW datang menagih dengan nada kasar. Para sahabat hendak menegurnya, namun Nabi SAW menenangkan mereka dan memerintahkan agar membalasnya dengan unta yang lebih bagus umurnya karena tidak ditemukan yang persis sama, lalu mengucapkan sabda ini.",
        detailedExplanation = "Hadits ini menjadi pembeda halus antara tambahan yang disyaratkan di awal (riba yang haram) dengan kebaikan sukarela debitur saat melunasi tanpa perjanjian sebelumnya (ihsan yang dianjurkan). Dalam keuangan modern, membayar tepat waktu, ramah saat berkomunikasi dengan kreditur, dan menunaikan kewajiban tanpa menyulitkan adalah wujud 'ahsanukum qadhaa'aa'.",
        additionalSources = listOf(
            "Shahih al-Bukhari, Kitab al-Istiqradh, No. 2305",
            "Al-Majmu' karya Imam an-Nawawi (syarat kehalalan hadiah sukarela saat pelunasan Qardh)"
        ),
        financialApplication = "Panduan etika pengelolaan kewajiban & cicilan agar pengguna menjaga reputasi amanah dan skor disiplin pembayaran.",
        tags = listOf("pelunasan", "ihsan", "qardh", "bukan riba", "reputasi amanah")
    ),
    HadithFinanceEntry(
        id = "hr_muslim_1015_harta_halal_doa",
        title = "Allah Itu Baik dan Hanya Menerima yang Baik (Harta Halal & Doa)",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab az-Zakah, No. 1015",
        grade = HadithAuthenticityGrade.SHAHIH_MUSLIM,
        category = HadithFinanceCategory.JUAL_BELI_DAN_AKAD,
        companionNarrator = "Abu Hurairah RA",
        sanadChain = "Imam Muslim <- Abu Kuraib Muhammad bin al-'Ala' <- Abu Usamah <- Fudhail bin Marzuq <- 'Adi bin Tsabit <- Abu Hazim <- Abu Hurairah RA <- Rasulullah SAW.",
        arabicText = "أَيُّهَا النَّاسُ، إِنَّ اللَّهَ طَيِّبٌ لَا يَقْبَلُ إِلَّا طَيِّبًا، وَإِنَّ اللَّهَ أَمَرَ الْمُؤْمِنِينَ بِمَا أَمَرَ بِهِ الْمُرْسَلِينَ، فَقَالَ: يَا أَيُّهَا الرُّسُلُ كُلُوا مِنَ الطَّيِّبَاتِ وَاعْمَلُوا صَالِحًا، إِنِّي بِمَا تَعْمَلُونَ عَلِيمٌ، وَقَالَ: يَا أَيُّهَا الَّذِينَ آمَنُوا كُلُوا مِنْ طَيِّبَاتِ مَا رَزَقْنَاكُمْ، ثُمَّ ذَكَرَ الرَّجُلَ يُطِيلُ السَّفَرَ أَشْعَثَ أَغْبَرَ، يَمُدُّ يَدَيْهِ إِلَى السَّمَاءِ: يَا رَبِّ يَا رَبِّ، وَمَطْعَمُهُ حَرَامٌ، وَمَشْرَبُهُ حَرَامٌ، وَمَلْبَسُهُ حَرَامٌ، وَغُذِيَ بِالْحَرَامِ، فَأَنَّى يُسْتَجَابُ لِذَلِكَ",
        transliteration = "Ayyuhan-naasu, innallaaha thayyibun laa yaqbalu illaa thayyibaa, wa innallaaha amaral-mu'miniina bimaa amara bihil-mursaliina, fa qaala: yaa ayyuhar-rusulu kuluu minath-thayyibaati wa'maluu shaalihan, innii bimaa ta'maluuna 'aliim, wa qaala: yaa ayyuhalladziina aamanuu kuluu min thayyibaati maa razaqnaakum. Tsumma dzakarar-rajula yuthiilus-safara asy'atsa aghbara, yamuddu yadaihi ilas-samaa'i: yaa Rabbi yaa Rabbi, wa math'amuhu haraamun, wa masyrabuhu haraamun, wa malbasuhu haraamun, wa ghudziya bil-haraami, fa annaa yustajaabu li-dzaalik.",
        translationId = "Wahai manusia, sesungguhnya Allah itu Mahabaik dan tidak menerima kecuali yang baik. Dan sesungguhnya Allah memerintahkan orang-orang beriman dengan apa yang Dia perintahkan kepada para rasul, maka Dia berfirman: 'Wahai para rasul, makanlah dari makanan yang baik-baik dan kerjakanlah amal shalih; sesungguhnya Aku Maha Mengetahui apa yang kamu kerjakan.' Dan Dia berfirman: 'Wahai orang-orang yang beriman, makanlah di antara rezeki yang baik-baik yang Kami berikan kepadamu.' Kemudian beliau menyebutkan seorang laki-laki yang melakukan perjalanan panjang, rambutnya kusut dan berdebu, ia menengadahkan kedua tangannya ke langit seraya berdoa: 'Wahai Rabbku, wahai Rabbku', padahal makanannya haram, minumannya haram, pakaiannya haram, dan ia tumbuh dari yang haram; maka bagaimana mungkin doanya akan dikabulkan?",
        asbabulWurud = "Sabda ini disampaikan kepada khalayak umum untuk meluruskan pemahaman bahwa ibadah dan doa tidak berdiri terpisah dari asal-usul rezeki. Bahkan seorang musafir yang secara zhahir memiliki sebab kuat dikabulkannya doa akan terhalang akibat mengonsumsi harta yang tidak halal.",
        detailedExplanation = "Ibnu Rajab al-Hanbali dalam Jami' al-'Ulum wal-Hikam menekankan bahwa kata 'thayyib' mencakup halal secara substansi (zatnya) dan halal secara perolehan (akadnya). Oleh sebab itu, bersedekah dengan harta curian atau bunga riba tidak berpahala sebagai sedekah; ia harus dibersihkan melalui tathhir dan dikembalikan kepada pemilik hakiki atau disalurkan untuk fasilitas umum tanpa niat sedekah dari harta pribadi.",
        additionalSources = listOf(
            "Jami' al-'Ulum wal-Hikam karya Ibnu Rajab al-Hanbali, syarah hadits Arba'in ke-10",
            "QS. Al-Mu'minun: 51 tentang perintah memakan rezeki yang baik lalu beramal shalih"
        ),
        financialApplication = "Menjadi landasan utama pemisahan dana non-halal (bunga konvensional / syubhat) dalam modul Audit Syariah & Tathhir.",
        tags = listOf("halal thayyib", "tertolaknya doa", "tathhir", "integritas rezeki", "ibnu rajab")
    )
)
