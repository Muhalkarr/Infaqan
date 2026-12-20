package com.example.core.grounding

val hadithAmanahAndEthicsEntries: List<HadithFinanceEntry> = listOf(
    HadithFinanceEntry(
        id = "hr_muslim_995_prioritas_nafkah",
        title = "Prioritas Pengeluaran Dinar Terbaik: Nafkah Keluarga di Atas Semuanya",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab az-Zakah, No. 995",
        grade = HadithAuthenticityGrade.SHAHIH_MUSLIM,
        category = HadithFinanceCategory.NAFKAH_DAN_ISRAF,
        companionNarrator = "Tsauban RA",
        sanadChain = "Imam Muslim <- Abu Bakr bin Abi Syaibah <- Isma'il bin 'Ulayyah <- Khalid al-Hadzdza' <- Abu Qilabah <- Abu Asma' ar-Rahabi <- Tsauban RA <- Rasulullah SAW.",
        arabicText = "أَفْضَلُ دِينَارٍ يُنْفِقُهُ الرَّجُلُ دِينَارٌ يُنْفِقُهُ عَلَى عِيَالِهِ، وَدِينَارٌ يُنْفِقُهُ الرَّجُلُ عَلَى دَابَّتِهِ فِي سَبِيلِ اللَّهِ، وَدِينَارٌ يُنْفِقُهُ عَلَى أَصْحَابِهِ فِي سَبِيلِ اللَّهِ",
        transliteration = "Afdhalu diinaarin yunfiquhur-rajulu diinaarun yunfiquhu 'alaa 'iyaalihi, wa diinaarun yunfiquhu 'alaa daabbatihi fii sabiilillaahi, wa diinaarun yunfiquhu 'alaa ashhaabihi fii sabiilillaah.",
        translationId = "Dinar paling utama yang dinafkahkan seseorang adalah dinar yang ia nafkahkan kepada keluarganya, kemudian dinar yang ia nafkahkan untuk tunggangannya di jalan Allah, dan dinar yang ia nafkahkan untuk sahabat-sahabatnya di jalan Allah.",
        asbabulWurud = "Tsauban RA menyampaikan arahan Nabi SAW ini untuk meluruskan anggapan bahwa mengeluarkan harta di medan sosial atau perjalanan dakwah selalu lebih utama dibanding mencukupi kebutuhan dasar anak dan istri. Hadits ini menegaskan hierarki tanggung jawab keuangan keluarga.",
        detailedExplanation = "Hadits ini menjadi dasar urutan prioritas anggaran (budgeting hierarchy): 1) Kebutuhan primer & nafkah wajib keluarga (dharuriyyat), 2) Kewajiban zakat dan pelunasan utang jatuh tempo, 3) Sarana produktivitas & perlindungan di jalan kebaikan, 4) Sedekah dan bantuan sosial kepada komunitas. Mengabaikan nafkah keluarga demi pencitraan sedekah di luar rumah bertentangan dengan susunan prioritas syariah.",
        additionalSources = listOf(
            "Shahih al-Bukhari, Kitab al-Iman, No. 55 (pahala sedekah atas nafkah keluarga dengan mengharap ridha Allah)",
            "Sunan at-Tirmidzi, No. 1966 (penegasan urutan prioritas nafkah)"
        ),
        financialApplication = "Mendasari struktur Alokasi Anggaran (Kebutuhan Pokok vs Ibadah/Sosial vs Dana Darurat) serta rasio ketahanan keluarga.",
        tags = listOf("nafkah keluarga", "prioritas anggaran", "budgeting", "tanggung jawab", "dharuriyyat")
    ),
    HadithFinanceEntry(
        id = "hr_muslim_1715_larangan_idhaatul_mal",
        title = "Tiga Perkara yang Dibenci Termasuk Menyia-nyiakan Harta (Idha'atul Mal)",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab al-Aqdhiyah, No. 1715",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.NAFKAH_DAN_ISRAF,
        companionNarrator = "Al-Mughirah bin Syu'bah RA & Abu Hurairah RA",
        sanadChain = "Imam Muslim <- Zuhair bin Harb <- Jarir <- Suhail bin Abi Shalih <- Ayahnya <- Abu Hurairah RA <- Rasulullah SAW (juga di al-Bukhari No. 1477 dari al-Mughirah bin Syu'bah RA).",
        arabicText = "وَكَرِهَ لَكُمْ قِيلَ وَقَالَ، وَكَثْرَةَ السُّؤَالِ، وَإِضَاعَةَ الْمَالِ",
        transliteration = "Wa kariha lakum qiila wa qaala, wa katsratas-su'aali, wa idhaa'atal-maal.",
        translationId = "Dan Allah membenci bagi kalian tiga perkara: sibuk menyebarkan kabar angin (katanya-katanya), banyak bertanya hal yang tidak berguna (atau meminta-minta), serta menyia-nyiakan harta.",
        asbabulWurud = "Sabda ini disampaikan dalam konteks pendidikan moral masyarakat muslim agar menjaga tiga sumber daya utama: lisan (informasi), akal/kehormatan (sikap bertanya dan kemandirian), dan harta benda (pengelolaan aset). Rasulullah SAW menutup nasihat ketegasan tauhid dengan peringatan pengelolaan harta.",
        detailedExplanation = "Ibnu Hajar al-'Asqalani menjelaskan makna 'idha'atul mal' (menyia-nyiakan harta) mencakup: membelanjakan harta untuk kemaksiatan, bersikap mubadzir (boros) tanpa maslahat dunia maupun akhirat, membiarkan aset rusak karena kelalaian perawatan, serta menyerahkan pengelolaan harta kepada pihak yang tidak cakap. Dalam literasi keuangan modern, belanja impulsif tanpa perencanaan dan langganan tak terpakai termasuk bentuk ringan penyia-nyiaan harta.",
        additionalSources = listOf(
            "Shahih al-Bukhari, Kitab az-Zakah, No. 1477 (jalur al-Mughirah bin Syu'bah RA)",
            "QS. Al-Isra': 26–27 tentang larangan tabdzir"
        ),
        financialApplication = "Dasar deteksi anomali anggaran & audit pemborosan (Israf) pada Radar Taktis dan Laporan Bulanan.",
        tags = listOf("idha'atul mal", "anti israf", "anti boros", "disiplin anggaran", "literasi keuangan")
    ),
    HadithFinanceEntry(
        id = "hr_muslim_1051_kaya_hati",
        title = "Kekayaan Sejati Bukanlah Banyaknya Harta, Melainkan Kaya Hati (Qana'ah)",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab az-Zakah, No. 1051",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.NAFKAH_DAN_ISRAF,
        companionNarrator = "Abu Hurairah RA",
        sanadChain = "Imam Muslim <- Zuhair bin Harb dan Ibnu Abi 'Umar <- Sufyan bin 'Uyainah <- Abu az-Zinad <- Al-A'raj <- Abu Hurairah RA <- Rasulullah SAW.",
        arabicText = "لَيْسَ الْغِنَى عَنْ كَثْرَةِ الْعَرَضِ، وَلَكِنَّ الْغِنَى غِنَى النَّفْسِ",
        transliteration = "Laisal-ghinaa 'an katsratil-'aradhi, wa laakinnal-ghinaa ghinan-nafs.",
        translationId = "Bukanlah kekayaan itu karena banyaknya harta benda duniawi, akan tetapi kekayaan yang sejati adalah kekayaan jiwa (hati yang merasa cukup).",
        asbabulWurud = "Sabda ini disampaikan kepada para sahabat untuk membentuk ketahanan mental menghadapi kesenjangan ekonomi dan godaan gaya hidup berlebihan (lifestyle inflation). Rasulullah SAW memisahkan definisi kesejahteraan sejati dari sekadar nominal saldo.",
        detailedExplanation = "Ibnu Hajar menjelaskan bahwa seseorang yang memiliki harta melimpah namun selalu merasa kurang sesungguhnya berjiwa miskin karena diperbudak rasa takut kehilangan dan ambisi tak berujung. Sebaliknya, jiwa yang qana'ah mampu menikmati rezeki halal seberapapun adanya sembari tetap bekerja maksimal, menabung, dan ringan tangan bersedekah.",
        additionalSources = listOf(
            "Shahih al-Bukhari, Kitab ar-Riqaq, No. 6446",
            "Fath al-Bari, syarah hadits No. 6446 tentang keseimbangan ikhtiar dan qana'ah"
        ),
        financialApplication = "Pengingat filosofis pada dasbor analitik agar keputusan finansial tidak terjebak konsumerisme dan perlombaan gaya hidup.",
        tags = listOf("qana'ah", "kaya hati", "lifestyle inflation", "kesehatan finansial", "cukup")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_1467_tangan_di_atas",
        title = "Tangan di Atas Lebih Baik daripada Tangan di Bawah",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab az-Zakah, No. 1429",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.NAFKAH_DAN_ISRAF,
        companionNarrator = "Abdullah bin Umar RA & Hakim bin Hizam RA",
        sanadChain = "Imam al-Bukhari <- Abdullah bin Yusuf <- Malik bin Anas <- Nafi' <- Abdullah bin Umar RA <- Rasulullah SAW (juga No. 1427 melalui Hakim bin Hizam RA).",
        arabicText = "الْيَدُ الْعُلْيَا خَيْرٌ مِنَ الْيَدِ السُّفْلَى، فَالْيَدُ الْعُلْيَا هِيَ الْمُنْفِقَةُ، وَالسُّفْلَى هِيَ السَّائِلَةُ",
        transliteration = "Al-yadul-'ulyaa khairun minal-yadis-suflaa, fal-yadul-'ulyaa hiyal-munfiqatu, was-suflaa hiyas-saa'ilah.",
        translationId = "Tangan yang di atas lebih baik daripada tangan yang di bawah. Tangan yang di atas adalah tangan yang memberi (berinfaq), sedangkan tangan yang di bawah adalah tangan yang meminta-minta.",
        asbabulWurud = "Setelah Hakim bin Hizam RA beberapa kali meminta bagian harta kepada Nabi SAW, beliau memberinya sambil memberikan nasihat lembut bahwa harta akan membawa berkah bila diambil tanpa kerakusan hati, serta memotivasi setiap muslim agar berusaha naik kelas menjadi pemberi manfaat.",
        detailedExplanation = "Hadits ini menjadi visi keuangan keluarga muslim: tujuan mengumpulkan surplus dan membangun dana darurat bukan untuk menimbun kemewahan, melainkan agar suatu saat mampu berdiri mandiri (bebas utang konsumtif) dan bertransformasi menjadi muzakki/munfiq yang mengulurkan tangan membantu sesama.",
        additionalSources = listOf(
            "Shahih Muslim, Kitab az-Zakah, No. 1033",
            "Shahih al-Bukhari, No. 1427 (nasihat kehormatan diri kepada Hakim bin Hizam RA)"
        ),
        financialApplication = "Mendasari sasaran transformasi pengguna Amanah Ledger dari kondisi defisit menuju kemandirian & rutin menjadi muzakki.",
        tags = listOf("muzakki", "kemandirian", "tangan di atas", "harga diri", "pemberi")
    ),
    HadithFinanceEntry(
        id = "hr_ibnumajah_2443_upah_pekerja",
        title = "Kewajiban Membayar Upah Pekerja Sebelum Keringatnya Kering",
        collection = "Sunan Ibni Majah",
        bookAndNumber = "Kitab ar-Ruhun, No. 2443",
        grade = HadithAuthenticityGrade.SHAHIH,
        category = HadithFinanceCategory.AMANAH_DAN_WARIS,
        companionNarrator = "Abdullah bin Umar RA",
        sanadChain = "Imam Ibnu Majah <- Al-'Abbas bin al-Walid ad-Dimasyqi <- Wahb bin Sa'id bin 'Athiyyah <- Abdurrahman bin Zaid bin Aslam <- Ayahnya <- Abdullah bin Umar RA (dikuatkan oleh syawahid dari Abu Hurairah RA dan Jabir RA).",
        arabicText = "أَعْطُوا الْأَجِيرَ أَجْرَهُ قَبْلَ أَنْ يَجِفَّ عَرَقُهُ",
        transliteration = "A'thul-ajiira ajrahu qabla an yajiffa 'araquh.",
        translationId = "Berikanlah kepada pekerja upahnya sebelum keringatnya mengering.",
        asbabulWurud = "Rasulullah SAW menegaskan etika hubungan kerja (akad ijarah) agar pemilik modal maupun majikan tidak menahan hak buruh atau pekerja lepas setelah pekerjaan diselesaikan, mengingat banyak pekerja harian bergantung pada upah tersebut untuk makan keluarganya di hari yang sama.",
        detailedExplanation = "Meskipun hadits ini memiliki pembicaraan pada salah satu perawi tunggalnya (Abdurrahman bin Zaid), para ulama tahqiq menilainya naik derajat menjadi shahih li ghairih berkat dukungan riwayat lain (termasuk ancaman keras Allah dalam Shahih al-Bukhari No. 2227 yang menjadi musuh langsung bagi majikan yang memakan upah pekerja). Secara praktis, upah dan tagihan jasa freelancer wajib segera dibayarkan sesuai kesepakatan akad tanpa penundaan sepihak.",
        additionalSources = listOf(
            "Shahih al-Bukhari, Kitab al-Buyu', No. 2227 (hadits qudsi tentang tiga musuh Allah termasuk yang tidak membayar upah pekerja)",
            "Irwa' al-Ghalil karya Syaikh al-Albani, No. 1498"
        ),
        financialApplication = "Mendorong pencatatan jadwal pembayaran kewajiban jasa/gaji secara disiplin pada modul Transaksi Rutin & Arsip Nota.",
        tags = listOf("upah pekerja", "ijarah", "hak buruh", "freelancer", "disiplin bayar")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_2742_wasiat_sepertiga",
        title = "Batas Maksimal Wasiat Harta Adalah Sepertiga (1/3)",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab al-Washaya, No. 2742",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.AMANAH_DAN_WARIS,
        companionNarrator = "Sa'ad bin Abi Waqqash RA",
        sanadChain = "Imam al-Bukhari <- Abu Nu'aim <- Sufyan ats-Tsauri <- Sa'ad bin Ibrahim <- 'Amir bin Sa'ad <- Sa'ad bin Abi Waqqash RA.",
        arabicText = "الثُّلُثُ، وَالثُّلُثُ كَثِيرٌ، إِنَّكَ أَنْ تَذَرَ وَرَثَتَكَ أَغْنِيَاءَ خَيْرٌ مِنْ أَنْ تَذَرَهُمْ عَالَةً يَتَكَفَّفُونَ النَّاسَ",
        transliteration = "Ats-tsulutsu, wats-tsulutsu katsiir, innaka an tadzara waratsataka aghniyaa'a khairun min an tadzarahum 'aalatan yatakaffafuunan-naas.",
        translationId = "Sepertiga saja, dan sepertiga itu pun sudah banyak. Sesungguhnya engkau meninggalkan ahli warismu dalam keadaan berkecukupan itu lebih baik daripada engkau meninggalkan mereka dalam keadaan miskin yang meminta-minta kepada orang lain.",
        asbabulWurud = "Pada tahun Haji Wada', Sa'ad bin Abi Waqqash RA jatuh sakit keras di Makkah dan meminta izin Nabi SAW untuk mewasiatkan seluruh hartanya di jalan sedekah karena saat itu ia hanya memiliki satu putri. Nabi SAW menolak wasiat seluruh harta maupun setengahnya, lalu menetapkan batas maksimal sepertiga (1/3) demi melindungi ketahanan ekonomi ahli waris.",
        detailedExplanation = "Hadits ini menjadi pondasi hukum estate planning Islam (Faraidh & Wasiat): 1) Wasiat untuk non-ahli waris atau lembaga sosial maksimal 1/3 dari harta bersih setelah dikurangi biaya jenazah dan pelunasan utang; 2) Minimal 2/3 harta wajib dijaga untuk pembagian ahli waris sesuai porsi Al-Qur'an; 3) Meninggalkan bekal halal yang melindungi anak-keturunan dari kemiskinan dinilai sebagai amal shalih yang sangat mulia.",
        additionalSources = listOf(
            "Shahih Muslim, Kitab al-Washiyyah, No. 1628",
            "Kompilasi Hukum Islam (KHI) Pasal 195 ayat (2) tentang batas wasiat sepertiga harta"
        ),
        financialApplication = "Digunakan langsung oleh Kalkulator Waris (Faraidh) Amanah Ledger untuk memotong maksimal 1/3 wasiat sebelum pembagian porsi ahli waris.",
        tags = listOf("wasiat", "sepertiga", "faraidh", "ahli waris", "estate planning")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_6732_pembagian_waris",
        title = "Berikan Bagian Ashabul Furudh Terlebih Dahulu Lalu Sisanya untuk Ashabah",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab al-Faraidh, No. 6732",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.AMANAH_DAN_WARIS,
        companionNarrator = "Abdullah bin Abbas RA",
        sanadChain = "Imam al-Bukhari <- Musa bin Isma'il <- Wuhaib <- Ibnu Thawus <- Ayahnya (Thawus bin Kaisan) <- Abdullah bin Abbas RA <- Rasulullah SAW.",
        arabicText = "أَلْحِقُوا الْفَرَائِضَ بِأَهْلِهَا، فَمَا بَقِيَ فَهُوَ لِأَوْلَى رَجُلٍ ذَكَرٍ",
        transliteration = "Alhiquul-faraa'idha bi-ahlihaa, fa maa baqiya fahuwa li-aulaa rajulin dzakar.",
        translationId = "Berikanlah bagian-bagian waris yang telah ditentukan (ashabul furudh) kepada pemiliknya. Maka apabila ada sisa, serahkanlah kepada kerabat laki-laki terdekat (ashabah).",
        asbabulWurud = "Sabda ini menjadi aturan operasional utama yang menghubungkan rincian pecahan ayat waris dalam Surah An-Nisa' (11, 12, dan 176) dengan pembagian sisa harta yang tidak disebutkan pecahannya secara spesifik. Melalui sabda ini, sengketa antar keluarga akibat pembagian sisa harta bisa diselesaikan secara objektif.",
        detailedExplanation = "Para ulama Faraidh menjadikan hadits ini algoritma dua tahap pembagian waris: Tahap 1 membagikan seluruh porsi tetap (1/2, 1/4, 1/8, 2/3, 1/3, 1/6) kepada ahli waris Ashabul Furudh yang tidak terhalang (mahjub). Tahap 2 menyalurkan sisa harta (ashabah bin-nafsi) kepada kerabat laki-laki terdekat. Jika jumlah pecahan melebihi 1 terjadi 'Awal (pengurangan proporsional), dan jika kurang dari 1 tanpa ashabah terjadi Radd (pengembalian proporsional).",
        additionalSources = listOf(
            "Shahih Muslim, Kitab al-Faraidh, No. 1615",
            "QS. An-Nisa': 11, 12, dan 176 tentang rincian pecahan waris"
        ),
        financialApplication = "Algoritma inti yang dieksekusi oleh FaraidhEngine untuk menghitung Ashabul Furudh, Ashabah, Hijab, 'Awal, dan Radd secara otomatis.",
        tags = listOf("faraidh", "ashabul furudh", "ashabah", "hijab", "awal radd")
    ),
    HadithFinanceEntry(
        id = "hr_tirmidzi_1209_pedagang_jujur",
        title = "Pedagang yang Jujur dan Amanah Bersama Para Nabi di Surga",
        collection = "Sunan at-Tirmidzi",
        bookAndNumber = "Kitab al-Buyu', No. 1209",
        grade = HadithAuthenticityGrade.HASAN_SHAHIH,
        category = HadithFinanceCategory.AMANAH_DAN_WARIS,
        companionNarrator = "Abu Sa'id al-Khudri RA",
        sanadChain = "Imam at-Tirmidzi <- Hannad <- Qabishah <- Sufyan ats-Tsauri <- Abu Hamzah (Muhammad bin Maimun) <- Al-Hasan al-Bashri <- Abu Sa'id al-Khudri RA <- Rasulullah SAW.",
        arabicText = "التَّاجِرُ الصَّدُوقُ الْأَمِينُ مَعَ النَّبِيِّينَ وَالصِّدِّيقِينَ وَالشُّهَدَاءِ",
        transliteration = "At-taajirush-shaduuqul-amiinu ma'an-nabiyyiina wash-shiddiiqiina wasy-syuhadaa'.",
        translationId = "Pedagang yang jujur lagi amanah akan dikumpulkan bersama para nabi, orang-orang yang jujur (shiddiqin), dan para syuhada.",
        asbabulWurud = "Dunia perdagangan dipenuhi godaan manipulasi timbangan, klaim berlebihan, dan penyembunyian informasi demi margin besar. Rasulullah SAW memberikan motivasi tertinggi bagi pengusaha muslim yang tetap menjaga kejujuran dan amanah di tengah kerasnya persaingan pasar.",
        detailedExplanation = "Al-Mubarakfuri dalam Tuhfatul Ahwadzi menerangkan bahwa kedudukan ini diraih karena menjaga kejujuran saat memegang uang dan menghadapi tekanan laba membutuhkan perjuangan jiwa (mujahadah) yang besar, sejajar dengan perjuangan para shiddiqin dan syuhada. Kata 'amin' juga berarti menjaga titipan dana, rahasia bisnis, dan janji waktu pengiriman maupun pembayaran.",
        additionalSources = listOf(
            "Tuhfatul Ahwadzi karya Al-Mubarakfuri, syarah Sunan at-Tirmidzi No. 1209",
            "Sunan ad-Darimi, No. 2539"
        ),
        financialApplication = "Inspirasi etos transparansi bagi pelaku usaha mikro maupun profesional yang memakai kalkulator Zakat Perniagaan.",
        tags = listOf("pedagang jujur", "amanah", "etika bisnis", "pengusaha muslim", "integritas")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_2380_rahn_jaminan",
        title = "Keabsahan Akad Rahn (Gadai/Jaminan) pada Transaksi Tidak Tunai",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab al-Buyu', No. 2068 & Kitab ar-Rahn, No. 2380",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.RIBA_DAN_HUTANG,
        companionNarrator = "'Aisyah Ummul Mukminin RA",
        sanadChain = "Imam al-Bukhari <- Qutaibah bin Sa'id <- Jarir <- Al-A'masy <- Ibrahim an-Nakha'i <- Al-Aswad <- 'Aisyah RA.",
        arabicText = "اشْتَرَى رَسُولُ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ مِنْ يَهُودِيٍّ طَعَامًا إِلَى أَجَلٍ، وَرَهَنَهُ دِرْعَهُ مِنْ حَدِيدٍ",
        transliteration = "Isytaraa Rasuulullaahi shallallaahu 'alaihi wa sallama min yahuudiyyin tha'aaman ilaa ajalin, wa rahanahu dir'ahu min hadiidin.",
        translationId = "Rasulullah SAW pernah membeli makanan dari seorang Yahudi secara tidak tunai (jatuh tempo), dan beliau menggadaikan (menyerahkan jaminan) baju besinya kepada orang tersebut.",
        asbabulWurud = "Peristiwa ini terjadi menjelang akhir hayat Nabi SAW di Madinah ketika di rumah beliau tidak tersedia cukup gandum untuk kebutuhan keluarga. Transaksi ini menunjukkan kesahihan bermuamalah secara profesional dengan non-muslim dalam urusan komersial yang halal serta penggunaan barang jaminan fisik untuk menenangkan pihak penjual.",
        detailedExplanation = "Hadits ini menghasilkan tiga kaidah hukum penting: 1) Boleh bertransaksi jual beli maupun utang non-ribawi dengan siapa saja tanpa memandang agama selama barang dan akadnya halal; 2) Boleh menyerahkan agunan (rahn) sebagai penguat kepercayaan; 3) Pemberi pinjaman tidak boleh memanfaatkan barang jaminan secara sepihak untuk mengambil keuntungan terselubung karena hal itu berubah menjadi riba.",
        additionalSources = listOf(
            "Shahih Muslim, Kitab al-Musaqah, No. 1603",
            "Fatwa DSN-MUI No. 25/DSN-MUI/III/2002 tentang Rahn"
        ),
        financialApplication = "Relevan untuk catatan agunan/jaminan amanah pada pinjaman Qardh serta keterbukaan transaksi komersial lintas pihak.",
        tags = listOf("rahn", "gadai syariah", "agunan", "muamalah lintas iman", "qardh")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_1471_kehormatan_mandiri",
        title = "Lebih Baik Mencari Kayu Bakar daripada Meminta-minta kepada Orang Lain",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab az-Zakah, No. 1471",
        grade = HadithAuthenticityGrade.SHAHIH_BUKHARI,
        category = HadithFinanceCategory.NAFKAH_DAN_ISRAF,
        companionNarrator = "Az-Zubair bin al-'Awwam RA",
        sanadChain = "Imam al-Bukhari <- Yahya bin Bukair <- Al-Laits bin Sa'ad <- 'Uqail <- Ibnu Syihab az-Zuhri <- Abu 'Ubaid (maula Ibnu Azhar) <- Abu Hurairah RA (juga melalui Urwah <- az-Zubair RA).",
        arabicText = "لَأَنْ يَأْخُذَ أَحَدُكُمْ حَبْلَهُ، فَيَأْتِيَ بِحُزْمَةِ الْحَطَبِ عَلَى ظَهْرِهِ، فَيَبِيعَهَا، فَيَكُفَّ اللَّهُ بِهَا وَجْهَهُ، خَيْرٌ لَهُ مِنْ أَنْ يَسْأَلَ النَّاسَ، أَعْطَوْهُ أَوْ مَنَعُوهُ",
        transliteration = "La'an ya'khudza ahadukum hablahu, fa ya'tiya bi-huzmatil-hathabi 'alaa zhahrihi, fa yabii'ahaa, fa yakuffallaahu bihaa wajhahu, khairun lahu min an yas'alan-naasa, a'thauhu au mana'uuh.",
        translationId = "Sungguh jika salah seorang di antara kalian mengambil talinya, lalu datang membawa seikat kayu bakar di atas punggungnya kemudian menjualnya sehingga Allah memelihara kehormatan wajahnya dengannya, itu jauh lebih baik baginya daripada meminta-minta kepada orang lain, baik mereka memberinya atau menolaknya.",
        asbabulWurud = "Sabda ini membangkitkan etos kewirausahaan dan harga diri masyarakat agar tidak mengandalkan bantuan sosial apabila masih memiliki kesehatan fisik dan kemampuan bekerja. Setiap pekerjaan halal yang sederhana sekalipun memiliki kemuliaan jauh lebih tinggi daripada mengemis.",
        detailedExplanation = "Ibnu Hajar menjelaskan bahwa syariat Islam menyeimbangkan dua sisi jaring pengaman sosial: di satu sisi mewajibkan orang mampu membayar zakat dan bersedekah (QS. At-Taubah: 60), namun di sisi lain mendidik penerima manfaat agar bekerja keras, menjaga kehormatan diri (ta'affuf), dan menargetkan kelulusan dari status mustahiq menjadi muzakki.",
        additionalSources = listOf(
            "Fath al-Bari, syarah hadits No. 1471",
            "QS. Al-Baqarah: 273 tentang kemuliaan kaum fakir yang menjaga kehormatan diri"
        ),
        financialApplication = "Selaras dengan prinsip pemanfaatan dana Zakat & Infaq secara produktif guna mendorong kemandirian ekonomi penerima.",
        tags = listOf("kemandirian", "ta'affuf", "zakat produktif", "harga diri", "wirausaha")
    )
)
