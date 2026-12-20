package com.example.core.grounding

val hadithZakatAndInfaqEntries: List<HadithFinanceEntry> = listOf(
    HadithFinanceEntry(
        id = "hr_bukhari_1395_muadz_zakat",
        title = "Kewajiban Zakat Diambil dari Orang Kaya untuk Fakir Miskin",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab az-Zakah, No. 1395",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.ZAKAT_DAN_NISAB,
        companionNarrator = "Abdullah bin Abbas RA",
        sanadChain = "Imam al-Bukhari <- Abu 'Ashim ad-Dahhak bin Makhlad <- Zakariyya bin Ishaq <- Yahya bin Abdullah bin Shaifi <- Abu Ma'bad (maula Ibnu Abbas) <- Abdullah bin Abbas RA <- Rasulullah SAW.",
        arabicText = "فَأَعْلِمْهُمْ أَنَّ اللَّهَ افْتَرَضَ عَلَيْهِمْ صَدَقَةً فِي أَمْوَالِهِمْ تُؤْخَذُ مِنْ أَغْنِيَائِهِمْ وَتُرَدُّ عَلَى فُقَرَائِهِمْ",
        transliteration = "Fa a'limhum annallaaha iftaradha 'alaihim shadaqatan fii amwaalihim tu'khadzu min aghniyaa'ihim wa turaddu 'alaa fuqaraa'ihim.",
        translationId = "Maka beritahukanlah kepada mereka bahwa Allah mewajibkan atas mereka sedekah (zakat) pada harta-harta mereka, yang diambil dari orang-orang kaya di antara mereka dan dikembalikan kepada orang-orang fakir di antara mereka.",
        asbabulWurud = "Hadits ini disampaikan Rasulullah SAW ketika mengutus Mu'adz bin Jabal RA sebagai dai, qadhi, dan amil zakat ke Yaman pada tahun ke-9 atau ke-10 Hijriah. Karena penduduk Yaman saat itu mayoritas adalah Ahli Kitab (Yahudi dan Nasrani), Nabi SAW memberikan kurikulum dakwah bertahap: tauhid terlebih dahulu, lalu shalat lima waktu, baru kemudian kewajiban zakat agar harta yang dipungut dipahami sebagai ibadah dan mekanisme keadilan sosial, bukan pajak penguasa.",
        detailedExplanation = "Ibnu Hajar al-'Asqalani dalam Fath al-Bari menjelaskan kata 'shadaqatan' di sini bermakna zakat wajib, sementara ungkapan 'turaddu 'ala fuqaraa'ihim' (dikembalikan kepada fakir miskin mereka) menunjukkan prinsip distribusi lokal dan solidaritas komunitas sebelum dialihkan ke luar daerah kecuali jika ada kebutuhan mendesak atau surplus. Hadits ini juga menjadi dalil bahwa zakat bukan sekadar belas kasihan sukarela, melainkan hak fiskal terstruktur yang memutar likuiditas dari surplus kekayaan ke kelompok rentan sehingga mencegah penumpukan modal ekstrem.",
        additionalSources = listOf(
            "Shahih Muslim, Kitab al-Iman, No. 19 (sanad serupa melalui Ibnu Abbas RA)",
            "Fath al-Bari karya Al-Hafizh Ibnu Hajar al-'Asqalani, syarah hadits No. 1395",
            "Fiqh az-Zakah karya Dr. Yusuf al-Qaradawi, pembahasan prinsip pemungutan dan distribusi zakat lokal"
        ),
        financialApplication = "Menjadi landasan pemisahan otomatis Rekening Khusus Zakat Wajib di Amanah Ledger dan pencatatan penyaluran khusus kepada 8 Asnaf.",
        tags = listOf("zakat wajib", "muadz bin jabal", "distribusi lokal", "fakir miskin", "keadilan sosial")
    ),
    HadithFinanceEntry(
        id = "hr_abudawud_1573_nisab_emas_perak",
        title = "Nisab 20 Dinar Emas dan 200 Dirham Perak beserta Haul 1 Tahun",
        collection = "Sunan Abi Dawud",
        bookAndNumber = "Kitab az-Zakah, No. 1573",
        grade = HadithAuthenticityGrade.SHAHIH,
        category = HadithFinanceCategory.ZAKAT_DAN_NISAB,
        companionNarrator = "Ali bin Abi Thalib RA",
        sanadChain = "Imam Abu Dawud <- Sulaiman bin Dawud al-Mahri <- Ibnu Wahb <- Jarir bin Hazim dan lainnya <- Abu Ishaq as-Sabi'i <- 'Ashim bin Dhamrah dan al-Harits al-A'war <- Ali bin Abi Thalib RA <- Rasulullah SAW.",
        arabicText = "فَإِذَا كَانَتْ لَكَ مِائَتَا دِرْهَمٍ وَحَالَ عَلَيْهَا الْحَوْلُ فَفِيهَا خَمْسَةُ دَرَاهِمَ، وَلَيْسَ عَلَيْكَ شَيْءٌ يَعْنِي فِي الذَّهَبِ حَتَّى يَكُونَ لَكَ عِشْرُونَ دِينَارًا، فَإِذَا كَانَتْ لَكَ عِشْرُونَ دِينَارًا وَحَالَ عَلَيْهَا الْحَوْلُ فَفِيهَا نِصْفُ دِينَارٍ، فَمَا زَادَ فَبِحِسَابِ ذَلِكَ",
        transliteration = "Fa idzaa kaanat laka mi'ataa dirhamin wa haala 'alaihaa al-haulu fa fiihaa khamsatu daraahim, wa laisa 'alaika syai'un ya'nii fidz-dzahabi hattaa yakuuna laka 'isyruuna diinaaran, fa idzaa kaanat laka 'isyruuna diinaaran wa haala 'alaihaa al-haulu fa fiihaa nishfu diinaarin, fa maa zaada fa bihisaabi dzaalik.",
        translationId = "Apabila engkau memiliki dua ratus dirham dan telah berlalu padanya satu haul (tahun Hijriah), maka zakatnya lima dirham. Tidak ada kewajiban atasmu pada emas hingga engkau memiliki dua puluh dinar. Apabila engkau memiliki dua puluh dinar dan telah berlalu satu haul, maka zakatnya setengah dinar. Kelebihannya dihitung secara proporsional sesuai perhitungan tersebut.",
        asbabulWurud = "Diriwayatkan ketika para sahabat mulai memiliki akumulasi emas (dinar Romawi) dan perak (dirham Persia) dari aktivitas perdagangan lintas wilayah serta pembagian ghanimah. Ali bin Abi Thalib RA menjelaskan ketetapan operasional Rasulullah SAW untuk menghilangkan keraguan mengenai batas minimum kekayaan kena zakat (nisab), syarat lamanya kepemilikan (haul), dan tarif proporsional untuk sisa harta di atas nisab.",
        detailedExplanation = "Hadits ini menjadi tulang punggung perhitungan zakat maal kontemporer. 20 dinar (dengan 1 dinar = 4,25 gram emas) setara 85 gram emas murni, sedangkan 200 dirham (dengan 1 dirham = 2,975 gram perak) setara 595 gram perak murni. Tarif 5/200 atau 0,5/20 sama persis dengan 2,5% (rub'ul 'usyr). Kalimat 'fa maa zaada fa bihisaabi dzaalik' menegaskan bahwa kelebihan di atas nisab tidak dibulatkan kasar melainkan dihitung proporsional penuh, sehingga aplikasi keuangan modern wajib memakai kalkulasi presisi desimal.",
        additionalSources = listOf(
            "Irwa' al-Ghalil karya Syaikh al-Albani, No. 813 (menilai hadits ini shahih dengan berbagai syawahid)",
            "Al-Mughni karya Ibnu Qudamah, Kitab az-Zakah (konversi dinar dan dirham ke timbangan gram)",
            "Fatwa MUI No. 3 Tahun 2003 dan Peraturan BAZNAS No. 1 Tahun 2024 mengenai nisab 85 gram emas"
        ),
        financialApplication = "Dasar mesin Nisab otomatis ZakatMaalAccountEngine (standar emas 85g, perak 595g, dan ambang terendah ihtiyath) beserta hitung mundur Haul 354 hari.",
        tags = listOf("nisab 85 gram", "nisab perak 595g", "20 dinar", "200 dirham", "haul", "tarif 2.5%")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_1483_nisab_pertanian",
        title = "Tarif Zakat Pertanian (Zira'ah) 10% dan 5% serta Nisab 5 Wasaq",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab az-Zakah, No. 1483 & No. 1459",
        grade = HadithAuthenticityGrade.SHAHIH_BUKHARI,
        category = HadithFinanceCategory.ZAKAT_DAN_NISAB,
        companionNarrator = "Abdullah bin Umar RA & Abu Sa'id al-Khudri RA",
        sanadChain = "Imam al-Bukhari <- Sa'id bin Abi Maryam <- Abdullah bin Wahb <- Yunus bin Yazid <- Az-Zuhri <- Salim bin Abdullah <- Abdullah bin Umar RA <- Rasulullah SAW (untuk tarif); serta Muslim No. 979 dari Abu Sa'id al-Khudri RA (untuk nisab 5 wasaq).",
        arabicText = "فِيمَا سَقَتِ السَّمَاءُ وَالْعُيُونُ أَوْ كَانَ عَثَرِيًّا الْعُشْرُ، وَمَا سُقِيَ بِالنَّضْحِ نِصْفُ الْعُشْرِ",
        transliteration = "Fiimaa saqatis-samaa'u wal-'uyuunu au kaana 'atsariyyan al-'usyru, wa maa suqiya bin-nadhhi nishful-'usyri.",
        translationId = "Pada tanaman yang diairi oleh hujan, mata air, atau menyerap air dengan akarnya sendiri zakatnya sepersepuluh (10%). Adapun tanaman yang diairi dengan sarana pengairan buatan (pompa/tenaga kerja) zakatnya setengah sepersepuluh (5%).",
        asbabulWurud = "Di Madinah terdapat kebun kurma tadah hujan (ba'l/'atsariy) dan kebun yang memerlukan unta pengangkat air dari sumur (nadhih). Rasulullah SAW menetapkan tarif yang berbeda untuk mencerminkan prinsip keadilan biaya produksi: semakin rendah biaya irigasi yang dikeluarkan petani, semakin tinggi persentase zakat yang ditunaikan saat panen.",
        detailedExplanation = "Para ulama menggabungkan hadits ini dengan hadits Abu Sa'id al-Khudri RA: 'Laisa fiimaa duuna khamsati ausuqin shadaqah' (tidak ada zakat pada hasil tanaman di bawah 5 wasaq). Lima wasaq setara kurang lebih 653 kg gabah kering atau sekitar 524 kg beras bersih. Madzhab Hanbali menambahkan tarif pertengahan 7,5% bila pengairan memadukan air hujan dan irigasi berbiaya secara seimbang. Zakat pertanian wajib ditunaikan tepat saat panen (haqqahu yauma hashadih) tanpa menunggu haul satu tahun.",
        additionalSources = listOf(
            "Shahih al-Bukhari, No. 1459 dan Shahih Muslim, No. 979 (dalil nisab 5 wasaq)",
            "Bidayatul Mujtahid karya Ibnu Rusyd, Kitab az-Zakah (pembahasan irigasi campuran 7,5%)",
            "SK BAZNAS terkait konversi 5 wasaq gabah kering giling (653 kg)"
        ),
        financialApplication = "Digunakan langsung oleh modul Zakat Pertanian (Zira'ah) pada Tab Komoditas ZakatHub lengkap dengan pilihan irigasi 10%, 7,5%, dan 5%.",
        tags = listOf("zakat pertanian", "zira'ah", "5 wasaq", "653 kg", "irigasi", "tarif 10% 5%")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_1454_nisab_ternak",
        title = "Ketentuan Nisab & Zakat Hewan Ternak (An'am)",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab az-Zakah, No. 1454",
        grade = HadithAuthenticityGrade.SHAHIH_BUKHARI,
        category = HadithFinanceCategory.ZAKAT_DAN_NISAB,
        companionNarrator = "Anas bin Malik RA",
        sanadChain = "Imam al-Bukhari <- Muhammad bin Abdullah bin al-Mutsanna al-Anshari <- Ayahnya (Abdullah bin al-Mutsanna) <- Tsumamah bin Abdullah bin Anas <- Anas bin Malik RA (menyalin surat resmi Abu Bakar ash-Shiddiq RA yang memuat ketetapan Rasulullah SAW).",
        arabicText = "هَذِهِ فَرِيضَةُ الصَّدَقَةِ الَّتِي فَرَضَ رَسُولُ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ عَلَى الْمُسْلِمِينَ وَالَّتِي أَمَرَ اللَّهُ بِهَا رَسُولَهُ، فِي أَرْبَعٍ وَعِشْرِينَ مِنَ الْإِبِلِ فَمَا دُونَهَا مِنَ الْغَنَمِ، مِنْ كُلِّ خَمْسٍ شَاةٌ",
        transliteration = "Haadzihi fariidhatush-shadaqatil-latii faradha Rasuulullaahi shallallaahu 'alaihi wa sallama 'alal-muslimiina wal-latii amarallaahu bihaa rasuulahu, fii arba'in wa 'isyriina minal-ibili fa maa duunahaa minal-ghanami, min kulli khamsin syaah.",
        translationId = "Inilah kewajiban zakat yang ditetapkan Rasulullah SAW atas kaum muslimin dan yang diperintahkan Allah kepada Rasul-Nya: pada dua puluh empat ekor unta ke bawah, zakatnya berupa kambing, yaitu setiap kelipatan lima ekor unta zakatnya satu ekor kambing.",
        asbabulWurud = "Ketika Khalifah Abu Bakar ash-Shiddiq RA mengutus Anas bin Malik RA ke wilayah Bahrain untuk menghimpun zakat, beliau menuliskan piagam resmi yang menyalin langsung tabel ketetapan Rasulullah SAW mengenai jumlah minimal dan tingkatan umur hewan ternak (unta, sapi, dan kambing) agar tidak terjadi kesewenang-wenangan oleh para petugas pemungut zakat.",
        detailedExplanation = "Hadits panjang No. 1454 dalam Shahih al-Bukhari ini merupakan dokumen fiskal tertulis paling rinci dalam sejarah Islam. Untuk kambing/domba: nisab 40–120 ekor = 1 kambing, 121–200 = 2 kambing, 201–399 = 3 kambing, lalu tiap tambahan 100 ekor tambah 1 kambing. Untuk unta: mulai 5 ekor wajib 1 kambing hingga 24 ekor, lalu 25–35 = bintu makhad, 36–45 = bintu labun, 46–60 = hiqqah, dan 61–75 = jadza'ah. Untuk sapi (melalui riwayat Mu'adz di Sunan Abi Dawud No. 1576): nisab 30 ekor wajib 1 tabi' (umur 1 tahun) dan 40 ekor wajib 1 musinnah (umur 2 tahun).",
        additionalSources = listOf(
            "Sunan Abi Dawud, No. 1576 dan Sunan at-Tirmidzi, No. 623 (tabel nisab sapi 30 tabi' / 40 musinnah)",
            "Al-Amwal karya Abu Ubaid al-Qasim bin Sallam (analisis dokumen pajak dan zakat masa Nabi SAW)",
            "Undang-Undang RI No. 23 Tahun 2011 & Panduan BAZNAS tentang Zakat Peternakan"
        ),
        financialApplication = "Menjadi tabel kalkulasi presisi untuk modul Zakat Peternakan (An'am) di Tab Komoditas ZakatHub dan ekspor laporan PDF resmi.",
        tags = listOf("peternakan", "an'am", "kambing", "sapi", "unta", "bintu makhad", "tabi musinnah")
    ),
    HadithFinanceEntry(
        id = "hr_muslim_2588_sedekah_tidak_mengurangi",
        title = "Sedekah Tidak Akan Mengurangi Harta dan Pemaafan Menambah Kemuliaan",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab al-Birr wash-Shilah, No. 2588",
        grade = HadithAuthenticityGrade.SHAHIH_MUSLIM,
        category = HadithFinanceCategory.SEDEKAH_DAN_INFAQ,
        companionNarrator = "Abu Hurairah RA",
        sanadChain = "Imam Muslim <- Yahya bin Ayyub, Qutaibah bin Sa'id, dan Ibnu Hujr <- Isma'il bin Ja'far <- Al-'Ala' bin Abdurrahman <- Ayahnya (Abdurrahman bin Ya'qub) <- Abu Hurairah RA <- Rasulullah SAW.",
        arabicText = "مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ، وَمَا زَادَ اللَّهُ عَبْدًا بِعَفْوٍ إِلَّا عِزًّا، وَمَا تَوَاضَعَ أَحَدٌ لِلَّهِ إِلَّا رَفَعَهُ اللَّهُ",
        transliteration = "Maa naqashat shadaqatun min maal, wa maa zaadallaahu 'abdan bi-'afwin illaa 'izzaa, wa maa tawaadha'a ahadun lillaahi illaa rafa'ahullaah.",
        translationId = "Sedekah tidak akan pernah mengurangi harta. Tidaklah Allah menambahkan pada seorang hamba karena sifat pemaaf melainkan kemuliaan. Dan tidaklah seseorang merendahkan diri karena Allah melainkan Allah akan mengangkat derajatnya.",
        asbabulWurud = "Sabda ini membongkar cara pandang materialistis yang melihat pemberian harta semata-mata sebagai angka minus pada neraca kas. Nabi SAW menyandingkan tiga paradoks spiritual dalam dunia sosial-ekonomi: memberi justru menjaga harta, memaafkan justru memperkuat wibawa, dan tawadhu justru menaikkan kedudukan.",
        detailedExplanation = "Imam an-Nawawi dalam Syarh Shahih Muslim menjelaskan dua makna frasa 'tidak mengurangi harta': pertama, keberkahan yang melindungi sisa harta dari kerusakan, musibah, dan kerugian tak terduga sehingga daya gunanya tetap atau berlipat; kedua, meski secara kasat mata saldo berkurang sementara, balasan pahala di akhirat dan pembukaan pintu rezeki di dunia menutupnya dengan kelipatan yang jauh lebih besar.",
        additionalSources = listOf(
            "Syarh Shahih Muslim karya Imam an-Nawawi, Juz 16, syarah hadits No. 2588",
            "Jami' at-Tirmidzi, No. 2029 (riwayat serupa dengan lafaz penguatan keberkahan)",
            "QS. Saba': 39 tentang janji Allah mengganti setiap harta yang diinfaqkan"
        ),
        financialApplication = "Diterapkan melalui pencatatan Virtual Infaq Vault yang menjaga visibilitas arus sedekah tanpa mengacaukan pelaporan ekuitas bersih pengguna.",
        tags = listOf("sedekah", "berkah harta", "infaq", "psikologi keuangan", "an-nawawi")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_1442_doa_malaikat_subuh",
        title = "Doa Dua Malaikat Setiap Pagi bagi Orang yang Berinfaq dan yang Menahan",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab az-Zakah, No. 1442",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.SEDEKAH_DAN_INFAQ,
        companionNarrator = "Abu Hurairah RA",
        sanadChain = "Imam al-Bukhari <- Isma'il bin Abi Uwais <- Malik bin Anas (atau saudaranya) <- Ibnu Syihab az-Zuhri (jalur lainnya: Mu'awiyah bin Salam <- Abu Salam <- Abu Hurairah RA) <- Rasulullah SAW.",
        arabicText = "مَا مِنْ يَوْمٍ يُصْبِحُ الْعِبَادُ فِيهِ إِلَّا مَلَكَانِ يَنْزِلَانِ، فَيَقُولُ أَحَدُهُمَا: اللَّهُمَّ أَعْطِ مُنْفِقًا خَلَفًا، وَيَقُولُ الْآخَرُ: اللَّهُمَّ أَعْطِ مُمْسِكًا تَلَفًا",
        transliteration = "Maa min yaumin yushbihul-'ibaadu fiihi illaa malakaani yanzilaani, fayaquulu ahaduhumaa: Allaahumma a'thi munfiqan khalafan, wa yaquulul-aakharu: Allaahumma a'thi mumsikan talafan.",
        translationId = "Tidak ada satu hari pun yang dimasuki para hamba di waktu pagi melainkan dua malaikat turun. Salah satunya berdoa: 'Ya Allah, berikanlah ganti kepada orang yang berinfaq.' Yang lainnya berdoa: 'Ya Allah, berikanlah kebinasaan (kerusakan) kepada orang yang menahan hartanya.'",
        asbabulWurud = "Hadits ini mendorong konsistensi kebiasaan berbagi di awal hari (waktu subuh hingga pagi), bukan hanya sedekah musiman dalam jumlah besar. Di masyarakat Madinah saat itu, menumpuk harta tanpa memperhatikan nafkah keluarga dan kebutuhan sosial dipandang sebagai sikap kikir (imsak) yang memutus sirkulasi keberkahan.",
        detailedExplanation = "Para pensyarah menjelaskan 'munfiq' mencakup pengeluaran wajib (nafkah keluarga dan zakat) maupun sunnah (sedekah pagi dan infaq). Doa 'khalaf' berarti pengganti berupa rezeki halal baru, ketenangan batin, atau hilangnya musibah yang menguras harta. Sedangkan 'talaf' bisa berarti musnahnya harta secara fisik, berkurangnya nilai guna, atau habisnya harta untuk hal-hal yang tidak membawa manfaat.",
        additionalSources = listOf(
            "Shahih Muslim, Kitab az-Zakah, No. 1010 (lafaz identik melalui jalur Abu Hurairah RA)",
            "Fath al-Bari, syarah hadits No. 1442 tentang keutamaan konsistensi sedekah harian",
            "Panduan Amalan Sedekah Subuh dalam Fiqih Ibadah Kontemporer"
        ),
        financialApplication = "Inspirasi langsung fitur Pelacak Streak Sedekah Subuh dan jadwal pengingat harian pukul 05:15 di NotificationEvaluator.",
        tags = listOf("sedekah subuh", "doa malaikat", "kebiasaan harian", "streak", "anti kikir")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_1419_sedekah_terbaik",
        title = "Sedekah Terbaik Adalah Saat Sehat, Bercita-cita Kaya, dan Takut Miskin",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab az-Zakah, No. 1419",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.SEDEKAH_DAN_INFAQ,
        companionNarrator = "Abu Hurairah RA",
        sanadChain = "Imam al-Bukhari <- Musa bin Isma'il <- Abdul Wahid bin Ziyad <- 'Umarah bin al-Qa'qa' <- Abu Zur'ah bin 'Amr bin Jarir <- Abu Hurairah RA <- Rasulullah SAW.",
        arabicText = "أَنْ تَصَدَّقَ وَأَنْتَ صَحِيحٌ شَحِيحٌ، تَخْشَى الْفَقْرَ وَتَأْمُلُ الْغِنَى، وَلَا تُمْهِلْ حَتَّى إِذَا بَلَغَتِ الْحُلْقُومَ قُلْتَ: لِفُلَانٍ كَذَا وَلِفُلَانٍ كَذَا، وَقَدْ كَانَ لِفُلَانٍ",
        transliteration = "An tashaddaqa wa anta shahiihun syahiihun, takhsyal-faqra wa ta'mulul-ghinaa, wa laa tumhil hattaa idzaa balaghatil-hulquuma qulta: li-fulaanin kadzaa wa li-fulaanin kadzaa, wa qad kaana li-fulaan.",
        translationId = "Engkau bersedekah ketika dalam keadaan sehat lagi sangat mencintai harta (kikir), takut jatuh miskin, dan bercita-cita menjadi kaya. Janganlah engkau menunda-nunda hingga apabila nyawa telah sampai di kerongkongan, engkau baru berkata: 'Untuk si fulan sekian dan untuk si fulan sekian', padahal harta itu sudah akan menjadi milik si fulan (ahli waris).",
        asbabulWurud = "Seorang laki-laki datang bertanya kepada Rasulullah SAW: 'Wahai Rasulullah, sedekah manakah yang paling besar pahalanya?' Nabi SAW menjawab dengan menyentuh realitas psikologis manusia: memberi saat sedang sehat dan penuh rencana duniawi jauh lebih berat daripada berwasiat menjelang wafat ketika harta sudah tak lagi bisa dinikmati sendiri.",
        detailedExplanation = "Hadits ini memberi kaidah manajemen risiko spiritual dan perencanaan estate (wasiat/waris). Secara psikologi perilaku, menunda sedekah hingga masa pensiun atau saat sakit parah membuat kualitas keikhlasan menurun karena kehilangan kesempatan memilih. Pada saat bersamaan, bagian akhir hadits mengonfirmasi bahwa saat kematian tiba, kepemilikan harta secara hukum berpindah otomatis kepada ahli waris sesuai ketentuan Faraidh.",
        additionalSources = listOf(
            "Shahih Muslim, Kitab az-Zakah, No. 1032",
            "Syarh Riyadhus Shalihin karya Syaikh Ibnu 'Utsaimin, Bab al-Juhd wal-Karim"
        ),
        financialApplication = "Mendorong otomatisasi alokasi persentase Infaq dan Round-Up saat pemasukan/belanja harian selagi aktif produktif.",
        tags = listOf("sedekah terbaik", "sehat", "anti menunda", "psikologi harta", "waris")
    ),
    HadithFinanceEntry(
        id = "hr_muslim_1631_amal_jariyah",
        title = "Tiga Amal yang Terus Mengalir Setelah Wafat Termasuk Sedekah Jariyah",
        collection = "Shahih Muslim",
        bookAndNumber = "Kitab al-Washiyyah, No. 1631",
        grade = HadithAuthenticityGrade.SHAHIH_MUSLIM,
        category = HadithFinanceCategory.SEDEKAH_DAN_INFAQ,
        companionNarrator = "Abu Hurairah RA",
        sanadChain = "Imam Muslim <- Yahya bin Ayyub, Qutaibah bin Sa'id, dan Ali bin Hujr <- Isma'il bin Ja'far <- Al-'Ala' bin Abdurrahman <- Ayahnya <- Abu Hurairah RA <- Rasulullah SAW.",
        arabicText = "إِذَا مَاتَ الْإِنْسَانُ انْقَطَعَ عَنْهُ عَمَلُهُ إِلَّا مِنْ ثَلَاثَةٍ: إِلَّا مِنْ صَدَقَةٍ جَارِيَةٍ، أَوْ عِلْمٍ يُنْتَفَعُ بِهِ، أَوْ وَلَدٍ صَالِحٍ يَدْعُو لَهُ",
        transliteration = "Idzaa maatal-insaanu inqatha'a 'anhu 'amaluhu illaa min tsalaatsatin: illaa min shadaqatin jaariyatin, au 'ilmin yuntafa'u bih, au waladin shaalihin yad'uu lah.",
        translationId = "Apabila seorang manusia meninggal dunia, maka terputuslah amalnya kecuali tiga perkara: sedekah jariyah (wakaf), ilmu yang bermanfaat, atau anak shalih yang mendoakannya.",
        asbabulWurud = "Sabda ini membimbing para sahabat dalam merancang warisan jangka panjang yang melampaui umur biologis mereka. Alih-alih hanya membangun aset konsumtif, umat Islam didorong menanamkan modal produktif untuk kepentingan umum seperti sumur wakaf (seperti Sumur Raumah yang dibeli Utsman bin Affan RA), kebun, masjid, dan lembaga pendidikan.",
        detailedExplanation = "Imam an-Nawawi menjelaskan bahwa para ulama menafsirkan 'shadaqah jariyah' secara khusus sebagai wakaf (aset pokok ditahan, manfaat/hasilnya terus mengalir kepada penerima). Dalam perencanaan keuangan syariah modern, hadits ini mendasari pentingnya menyiapkan pos khusus wakaf produktif atau wakaf uang sebagai bagian dari portofolio aset akhirat di samping tabungan pensiun duniawi.",
        additionalSources = listOf(
            "Sunan Abi Dawud, No. 2880; Sunan at-Tirmidzi, No. 1376; Sunan an-Nasa'i, No. 3651",
            "Syarh Shahih Muslim karya Imam an-Nawawi, Kitab al-Washiyyah (hukum wakaf produktif)"
        ),
        financialApplication = "Mendukung pencatatan target Wakaf & Ibadah Jangka Panjang pada modul Target Ibadah serta riwayat penyaluran 8 Asnaf.",
        tags = listOf("sedekah jariyah", "wakaf", "aset produktif", "warisan amal", "investasi akhirat")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_1423_sedekah_sembunyi",
        title = "Sedekah Tangan Kanan yang Tidak Diketahui Tangan Kiri",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab al-Adzan, No. 660 & Kitab az-Zakah, No. 1423",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.SEDEKAH_DAN_INFAQ,
        companionNarrator = "Abu Hurairah RA",
        sanadChain = "Imam al-Bukhari <- Muhammad bin Basyar <- Yahya bin Sa'id al-Qaththan <- 'Ubaidullah bin 'Umar <- Khubaib bin Abdurrahman <- Hafsh bin 'Ashim <- Abu Hurairah RA <- Rasulullah SAW.",
        arabicText = "وَرَجُلٌ تَصَدَّقَ بِصَدَقَةٍ فَأَخْفَاهَا حَتَّى لَا تَعْلَمَ شِمَالُهُ مَا تُنْفِقُ يَمِينُهُ",
        transliteration = "Wa rajulun tashaddaqa bi-shadaqatin fa akhfaahaa hattaa laa ta'lama syimaaluhu maa tunfiqu yamiinuh.",
        translationId = "Dan seseorang yang bersedekah dengan suatu sedekah lalu ia menyembunyikannya sehingga tangan kirinya tidak mengetahui apa yang dinafkahkan oleh tangan kanannya.",
        asbabulWurud = "Merupakan bagian dari hadits tujuh golongan yang mendapatkan naungan Allah SWT pada hari kiamat ketika tidak ada naungan selain naungan-Nya. Di tengah budaya pamer kedermawanan masyarakat Arab jahiliyah, Nabi SAW mengangkat derajat kerahasiaan sebagai standar tertinggi keikhlasan sedekah sunnah.",
        detailedExplanation = "Ibnu Hajar menjelaskan bahwa kalimat hiperbolis 'tangan kiri tidak mengetahui apa yang diberi tangan kanan' mengajarkan perlindungan maksimal terhadap martabat penerima agar tidak malu serta perlindungan terhadap hati pemberi agar terhindar dari riya' dan ujub. Namun untuk zakat wajib atau penggalangan dana sosial yang butuh keteladanan publik, menampakkannya diperbolehkan sebagaimana ditegaskan dalam QS. Al-Baqarah: 271.",
        additionalSources = listOf(
            "Shahih Muslim, Kitab az-Zakah, No. 1031",
            "QS. Al-Baqarah: 271 tentang keseimbangan sedekah terang-terangan dan tersembunyi"
        ),
        financialApplication = "Menginspirasi fitur Masking Saldo (Privasi), penyimpanan arsip lokal terenkripsi, dan opsi catatan anonim saat menyalurkan sedekah.",
        tags = listOf("ikhlas", "sedekah sembunyi", "tujuh golongan", "anti riya", "privasi")
    ),
    HadithFinanceEntry(
        id = "hr_bukhari_1503_zakat_fitrah",
        title = "Kewajiban Zakat Fitrah Satu Sha' Makanan Pokok",
        collection = "Shahih al-Bukhari",
        bookAndNumber = "Kitab az-Zakah, No. 1503",
        grade = HadithAuthenticityGrade.MUTTAFAQ_ALAIH,
        category = HadithFinanceCategory.ZAKAT_DAN_NISAB,
        companionNarrator = "Abdullah bin Umar RA",
        sanadChain = "Imam al-Bukhari <- Yahya bin Muhammad bin Sakan <- Muhammad bin Jahdham <- Isma'il bin Ja'far <- 'Umar bin Nafi' <- Ayahnya (Nafi') <- Abdullah bin Umar RA.",
        arabicText = "فَرَضَ رَسُولُ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ زَكَاةَ الْفِطْرِ صَاعًا مِنْ تَمْرٍ، أَوْ صَاعًا مِنْ شَعِيرٍ، عَلَى الْعَبْدِ وَالْحُرِّ، وَالذَّكَرِ وَالْأُنْثَى، وَالصَّغِيرِ وَالْكَبِيرِ مِنَ الْمُسْلِمِينَ، وَأَمَرَ بِهَا أَنْ تُؤَدَّى قَبْلَ خُرُوجِ النَّاسِ إِلَى الصَّلَاةِ",
        transliteration = "Faradha Rasuulullaahi shallallaahu 'alaihi wa sallama zakaatal-fithri shaa'an min tamrin, au shaa'an min sya'iirin, 'alal-'abdi wal-hurri, wadz-dzakari wal-untsaa, wash-shaghiiri wal-kabiiri minal-muslimiina, wa amara bihaa an tu'addaa qabla khuruujin-naasi ilash-shalaah.",
        translationId = "Rasulullah SAW mewajibkan zakat fitrah sebesar satu sha' kurma atau satu sha' gandum atas setiap budak maupun orang merdeka, laki-laki maupun perempuan, anak kecil maupun dewasa dari kaum muslimin. Dan beliau memerintahkan agar zakat fitrah ditunaikan sebelum orang-orang keluar menuju shalat (Idul Fitri).",
        asbabulWurud = "Ditetapkan pada bulan Sya'ban tahun ke-2 Hijriah bertepatan dengan diwajibkannya puasa Ramadhan. Tujuannya dijelaskan dalam riwayat Ibnu Abbas RA (Sunan Abi Dawud No. 1609): sebagai penyuci jiwa orang yang berpuasa dari ucapan sia-sia (laghw) sekaligus jaminan makanan bagi kaum fakir miskin agar ikut bergembira di hari raya.",
        detailedExplanation = "Satu sha' nabawi setara 4 mud (±2,5 kg hingga 2,7 kg beras, dan oleh BAZNAS RI kerap dibulatkan menjadi 2,5 kg beras atau setara uang tunai mengikuti madzhab Hanafi bila lebih maslahat bagi penerima). Berbeda dari zakat maal, zakat fitrah tidak mensyaratkan nisab 85 gram emas maupun haul, cukup memiliki kelebihan makanan pokok untuk diri dan tanggungan pada malam dan hari Idul Fitri.",
        additionalSources = listOf(
            "Shahih Muslim, Kitab az-Zakah, No. 984",
            "Sunan Abi Dawud, No. 1609 (hikmah penyuci puasa dan pemberi makan fakir miskin)",
            "SK Ketua BAZNAS RI tentang standar besaran Zakat Fitrah 2,5 kg / 3,5 liter beras"
        ),
        financialApplication = "Menjadi dasar perhitungan modul Zakat Fitrah Keluarga (beras/uang per jiwa) di ZakatHub dan pengingat otomatis menjelang akhir Ramadhan.",
        tags = listOf("zakat fitrah", "satu sha", "2.5 kg beras", "idul fitri", "ramadhan")
    )
)
