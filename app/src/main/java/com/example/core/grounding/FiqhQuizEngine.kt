package com.example.core.grounding

import androidx.compose.runtime.Immutable
import kotlin.random.Random

enum class FiqhStudySourceFilter(val label: String) {
    ALL("Semua"),
    QURAN("Al-Qur'an"),
    HADITH("Hadits"),
    QAWAID("Qawa'id & Fiqih"),
    GLOSSARY("Glosarium & Rasio")
}

@Immutable
data class FiqhFlashcard(
    val id: String,
    val sourceFilter: FiqhStudySourceFilter,
    val categoryLabel: String,
    val frontQuestion: String,
    val backAnswer: String,
    val dalilReference: String,
    val arabicQuote: String? = null,
    val financialApplication: String = ""
)

@Immutable
data class FiqhQuizQuestion(
    val id: String,
    val categoryLabel: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val dalilReference: String,
    val explanation: String
)

object FiqhQuizEngine {

    fun buildFlashcards(filter: FiqhStudySourceFilter = FiqhStudySourceFilter.ALL): List<FiqhFlashcard> {
        val allCards = buildList {
            QuranFinanceVersesDatabase.allVerses.forEach { v ->
                add(
                    FiqhFlashcard(
                        id = "fc_q_${v.id}",
                        sourceFilter = FiqhStudySourceFilter.QURAN,
                        categoryLabel = "Al-Qur'an • ${v.category.shortName}",
                        frontQuestion = "Apa pesan utama keuangan pada ${v.citation} (${v.title})?",
                        backAnswer = v.translationId,
                        dalilReference = "${v.citation} (${v.revelationType.label})",
                        arabicQuote = v.arabicText,
                        financialApplication = v.financialApplication
                    )
                )
            }
            HadithFinanceDatabase.allHadiths.forEach { h ->
                add(
                    FiqhFlashcard(
                        id = "fc_h_${h.id}",
                        sourceFilter = FiqhStudySourceFilter.HADITH,
                        categoryLabel = "Hadits • ${h.category.shortName}",
                        frontQuestion = "Apa tuntunan muamalah dari hadits '${h.title}' (${h.citation})?",
                        backAnswer = h.translationId,
                        dalilReference = "${h.citation} • ${h.grade.badgeShort}",
                        arabicQuote = h.arabicText,
                        financialApplication = h.financialApplication
                    )
                )
            }
            QawaidAndIjmaDatabase.allEntries.forEach { q ->
                add(
                    FiqhFlashcard(
                        id = "fc_qw_${q.id}",
                        sourceFilter = FiqhStudySourceFilter.QAWAID,
                        categoryLabel = q.sourceType.label,
                        frontQuestion = "Apa makna kaidah '${q.title}' (${q.transliteration})?",
                        backAnswer = q.translationId,
                        dalilReference = q.originBasis,
                        arabicQuote = q.arabicMaxim,
                        financialApplication = q.financialApplication
                    )
                )
            }
            FinancialInsightsDatabase.allGlossaryEntries.forEach { g ->
                add(
                    FiqhFlashcard(
                        id = "fc_gl_${g.id}",
                        sourceFilter = FiqhStudySourceFilter.GLOSSARY,
                        categoryLabel = "Glosarium • ${g.category.label}",
                        frontQuestion = "Apa definisi & penerapan '${g.term}' (${g.secondaryLabel})?",
                        backAnswer = g.shortDefinition + "\n\n" + g.detailedExplanation,
                        dalilReference = g.referenceSource,
                        arabicQuote = null,
                        financialApplication = g.formulaOrIndicator.orEmpty()
                    )
                )
            }
        }
        return if (filter == FiqhStudySourceFilter.ALL) allCards else allCards.filter { it.sourceFilter == filter }
    }

    val masterQuizBank: List<FiqhQuizQuestion> = listOf(
        FiqhQuizQuestion(
            id = "quiz_nisab_emas",
            categoryLabel = "Zakat Maal",
            question = "Berapakah batas minimal (nisab) emas murni untuk kewajiban Zakat Maal menurut Peraturan BAZNAS & Jumhur Ulama?",
            options = listOf("40 gram emas", "85 gram emas", "100 gram emas", "200 gram emas"),
            correctIndex = 1,
            dalilReference = "HR. Abu Dawud No. 1573 & Peraturan BAZNAS No. 1/2024",
            explanation = "Nisab zakat maal setara 20 dinar atau 85 gram emas murni (24 karat) dengan kadar zakat 2,5% setelah mencapai masa kepemilikan 1 tahun Hijriah (haul)."
        ),
        FiqhQuizQuestion(
            id = "quiz_zakat_rikaz",
            categoryLabel = "Zakat Komoditas",
            question = "Berapakah kadar zakat wajib untuk harta temuan purbakala tak bertuan (Rikaz), dan kapan wajib ditunaikan?",
            options = listOf(
                "2,5% setelah menunggu 1 tahun haul",
                "5% apabila menggunakan alat gali",
                "20% (seperlima) seketika saat ditemukan tanpa haul",
                "10% apabila nilainya melebihi 85 gram emas"
            ),
            correctIndex = 2,
            dalilReference = "HR. al-Bukhari No. 1499 & Muslim No. 1710",
            explanation = "Dalam hadits muttafaq 'alaih ditegaskan 'Wa fir-rikazi al-khumus' (Pada harta temuan rikaz kewajibannya adalah seperlima / 20%) yang dikeluarkan langsung saat ditemukan tanpa syarat haul."
        ),
        FiqhQuizQuestion(
            id = "quiz_zakat_pertanian",
            categoryLabel = "Zakat Pertanian",
            question = "Jika sawah diairi dengan pompa air mekanik berbayar (irigasi berbiaya), berapakah kadar zakat hasil panennya saat mencapai nisab 653 kg beras?",
            options = listOf("2,5%", "5%", "10%", "20%"),
            correctIndex = 1,
            dalilReference = "QS. Al-An'am: 141 & HR. al-Bukhari No. 1483",
            explanation = "Tanaman tadah hujan wajib zakat 10% ('usyr), sedangkan tanaman yang diairi menggunakan biaya/alat penyiraman berbayar wajib zakat 5% (nisfu 'usyr)."
        ),
        FiqhQuizQuestion(
            id = "quiz_baqarah_282",
            categoryLabel = "Tata Kelola Keuangan",
            question = "Ayat terpanjang dalam Al-Qur'an (QS. Al-Baqarah: 282) dikenal sebagai Ayat Mudayanah. Apa perintah utamanya dalam muamalah?",
            options = listOf(
                "Mencatat transaksi hutang-piutang secara tertulis dan adil disertai saksi",
                "Membagikan harta waris hanya kepada ahli waris laki-laki",
                "Melarang seluruh transaksi jual beli secara kredit",
                "Mewajibkan zakat fitrah sebelum shalat Idul Fitri"
            ),
            correctIndex = 0,
            dalilReference = "QS. Al-Baqarah: 282",
            explanation = "QS. Al-Baqarah: 282 meletakkan fondasi tata kelola keuangan syariah: menuliskan transaksi bertempo dengan adil, jujur, tidak bosan mencatat hal kecil maupun besar, serta menghadirkan saksi."
        ),
        FiqhQuizQuestion(
            id = "quiz_riba_nasiah",
            categoryLabel = "Larangan Riba",
            question = "Tambahan nominal atas pokok pinjaman yang dipersyaratkan akibat penangguhan waktu pelunasan (seperti bunga pinjaman berbunga) termasuk jenis...",
            options = listOf("Akad Murabahah", "Riba Nasi'ah", "Qardh Hasan", "Akad Wakalah"),
            correctIndex = 1,
            dalilReference = "QS. Al-Baqarah: 275 & Fatwa MUI No. 1/2004",
            explanation = "Setiap pinjaman (qardh) yang mensyaratkan tambahan manfaat/bunga karena faktor penundaan waktu pembayaran termasuk Riba Nasi'ah yang diharamkan."
        ),
        FiqhQuizQuestion(
            id = "quiz_qardh_hasan",
            categoryLabel = "Qardhul Hasan",
            question = "Dalam akad Qardhul Hasan, tindakan manakah yang hukumnya DILARANG menurut Fatwa DSN-MUI No. 19/2001?",
            options = listOf(
                "Memberi kelonggaran waktu bagi peminjam yang sedang kesulitan ekonomi",
                "Menuliskan perjanjian hutang dan tanggal jatuh tempo secara jelas",
                "Mensyaratkan tambahan pengembalian/bunga di awal akad pinjaman",
                "Peminjam memberi ucapan terima kasih atau hadiah sukarela saat melunasi tanpa perjanjian sebelumnya"
            ),
            correctIndex = 2,
            dalilReference = "QS. Al-Baqarah: 280 & Fatwa DSN-MUI No. 19/2001",
            explanation = "Pemberi pinjaman Qardh dilarang mensyaratkan imbalan/kelebihan atas pokok pinjaman. Apabila peminjam memberi kelebihan secara sukarela saat melunasi tanpa akad awal, itu diperbolehkan (Husnul Qadha)."
        ),
        FiqhQuizQuestion(
            id = "quiz_asnaf_taubah_60",
            categoryLabel = "Penyaluran Zakat",
            question = "Surat apakah yang merinci 8 golongan (Asnaf) penerima zakat secara sah?",
            options = listOf(
                "QS. Al-Baqarah: 261",
                "QS. At-Taubah: 60",
                "QS. Al-Isra: 26–27",
                "QS. Al-Furqan: 67"
            ),
            correctIndex = 1,
            dalilReference = "QS. At-Taubah: 60",
            explanation = "QS. At-Taubah ayat 60 menetapkan 8 asnaf zakat: Fakir, Miskin, Amil, Muallaf, Riqab, Gharimin, Fisabilillah, dan Ibnu Sabil."
        ),
        FiqhQuizQuestion(
            id = "quiz_israf_tabdzir",
            categoryLabel = "Etika Konsumsi",
            question = "Apa perbedaan mendasar antara Israf dan Tabdzir dalam fiqih konsumsi Islam?",
            options = listOf(
                "Israf adalah hemat, sedangkan Tabdzir adalah sedekah",
                "Israf membelanjakan harta pada hal halal secara berlebihan, sedangkan Tabdzir membelanjakannya pada hal sia-sia atau haram",
                "Israf berlaku bagi bisnis, Tabdzir hanya berlaku pada zakat",
                "Keduanya adalah istilah lain dari pinjaman tanpa bunga"
            ),
            correctIndex = 1,
            dalilReference = "QS. Al-A'raf: 31 & QS. Al-Isra: 26–27",
            explanation = "Israf berarti melampaui batas kewajaran meski pada barang/makanan halal, sedangkan Tabdzir adalah menghamburkan harta untuk kemaksiatan atau kesia-siaan tanpa manfaat syar'i."
        ),
        FiqhQuizQuestion(
            id = "quiz_qaidah_ibahah",
            categoryLabel = "Qawa'id Fiqhiyyah",
            question = "Apa arti dari kaidah fiqih muamalah populer: 'Al-ashlu fil-mu'aamalaati al-ibaahah'?",
            options = listOf(
                "Semua akad muamalah baru dilarang sampai ada ayat khusus yang memerintahkan",
                "Hukum asal seluruh transaksi muamalah adalah boleh selama tidak ada dalil yang mengharamkannya",
                "Pinjaman boleh berbunga asalkan nilainya di bawah inflasi",
                "Hanya transaksi emas fisik yang sah menurut syariat"
            ),
            correctIndex = 1,
            dalilReference = "QS. Al-Baqarah: 275 & QS. An-Nisa: 29",
            explanation = "Dalam muamalah, inovasi keuangan modern (seperti e-wallet syariah atau pembukuan digital) hukum asalnya mubah selama terhindar dari riba, gharar, maisir, dan kezaliman."
        ),
        FiqhQuizQuestion(
            id = "quiz_qaidah_ghunmu_ghurmi",
            categoryLabel = "Qawa'id Fiqhiyyah",
            question = "Kaidah 'Al-ghunmu bil-ghurmi' menjadi pembeda utama investasi syariah dan bunga ribawi. Apa maksud kaidah ini?",
            options = listOf(
                "Keuntungan investasi berhak diambil tanpa menanggung risiko usaha",
                "Hak memperoleh keuntungan sejalan dengan kesediaan menanggung risiko nyata",
                "Kerugian usaha sepenuhnya dibebankan kepada pengelola saja",
                "Setiap utang wajib dilipatgandakan saat terlambat"
            ),
            correctIndex = 1,
            dalilReference = "HR. Abu Dawud No. 3508 & Standar AAOIFI",
            explanation = "Dalam syirkah (Mudharabah/Musyarakah), hak atas profit muncul karena kesediaan menanggung risiko usaha secara adil, berbeda dari riba yang menjamin return tetap bebas risiko."
        ),
        FiqhQuizQuestion(
            id = "quiz_dana_syubhat",
            categoryLabel = "Tathhir Harta",
            question = "Menurut Fatwa DSN-MUI No. 123/2018, bagaimana cara menyalurkan bunga bank konvensional yang tidak sengaja diterima?",
            options = listOf(
                "Dihitung sebagai zakat maal pribadi untuk mengurangi pajak",
                "Digunakan untuk membayar belanja kebutuhan pokok keluarga",
                "Dipisahkan (tathhir) dan disalurkan murni untuk fasilitas/kemaslahatan umum umat tanpa niat pahala sedekah",
                "Dibiarkan menumpuk di rekening agar tidak terpakai"
            ),
            correctIndex = 2,
            dalilReference = "Fatwa DSN-MUI No. 123/2018 & HR. Muslim No. 1015",
            explanation = "Dana non-halal wajib dipisahkan dan disalurkan untuk sarana kemaslahatan umum (jalan, sanitasi, bantuan bencana) dengan niat pembersihan harta (takhallush), bukan niat sedekah pribadi."
        ),
        FiqhQuizQuestion(
            id = "quiz_fidyah_puasa",
            categoryLabel = "Kewajiban Ibadah",
            question = "Siapakah yang wajib menunaikan Fidyah (memberi makan orang miskin 1 mud per hari) sebagai pengganti puasa Ramadan?",
            options = listOf(
                "Musafir sehat yang mampu mengqadha puasa di luar Ramadan",
                "Lansia renta atau penderita sakit menahun yang tidak ada harapan sembuh untuk berpuasa",
                "Orang yang sengaja membatalkan puasa dengan makan karena malas",
                "Anak kecil yang belum baligh"
            ),
            correctIndex = 1,
            dalilReference = "QS. Al-Baqarah: 184",
            explanation = "QS. Al-Baqarah: 184 menetapkan fidyah bagi orang yang benar-benar tidak sanggup berpuasa secara permanen (seperti lansia lemah atau sakit kronis), serta ibu hamil/menyusui sesuai perincian fuqaha."
        ),
        FiqhQuizQuestion(
            id = "quiz_kafarat_sumpah",
            categoryLabel = "Kewajiban Ibadah",
            question = "Berapa jumlah orang miskin yang wajib diberi makan/pakaian pada Kafarat pembatalan Sumpah (Al-Yamin)?",
            options = listOf("3 orang miskin", "10 orang miskin", "40 orang miskin", "60 orang miskin"),
            correctIndex = 1,
            dalilReference = "QS. Al-Ma'idah: 89",
            explanation = "QS. Al-Ma'idah: 89 merinci kafarat sumpah: memberi makan 10 orang miskin dari makanan yang biasa diberikan kepada keluarga, atau memberi pakaian kepada mereka, atau memerdekakan budak; jika tidak mampu barulah puasa 3 hari."
        ),
        FiqhQuizQuestion(
            id = "quiz_qurban_sapi",
            categoryLabel = "Qurban & Ibadah",
            question = "Maksimal berapa orangkah yang boleh berserikat (patungan) dalam penyembelihan 1 ekor sapi atau unta untuk ibadah Qurban?",
            options = listOf("3 orang", "5 orang", "7 orang", "10 orang"),
            correctIndex = 2,
            dalilReference = "HR. Muslim No. 1318 (Dari Jabir bin Abdillah RA)",
            explanation = "Jabir RA meriwayatkan bahwa para sahabat berqurban bersama Nabi SAW pada tahun Hudaibiyah: seekor unta untuk 7 orang dan seekor sapi untuk 7 orang."
        ),
        FiqhQuizQuestion(
            id = "quiz_haul_hijriyah",
            categoryLabel = "Hisab Zakat",
            question = "Mengapa perhitungan Haul (1 tahun masa kepemilikan harta zakat) berpatokan pada 354 hari (tahun Qamariyah/Hijriah) dan bukan 365 hari Masehi?",
            options = listOf(
                "Karena seluruh kewajiban ibadah waktu dalam syariat Islam diukur dengan kalender Qamariyah (Hijriah)",
                "Karena harga emas hanya berlaku 354 hari",
                "Karena kalender Masehi tidak memiliki bulan Ramadan",
                "Agar zakat cukup dibayar 2 tahun sekali"
            ),
            correctIndex = 0,
            dalilReference = "QS. At-Taubah: 36 & Peraturan BAZNAS No. 1/2024",
            explanation = "Tahun syar'i (Qamariyah) berjumlah ~354–355 hari. Jika zakat dihitung berdasarkan tahun Masehi (365 hari), terdapat penyesuaian proporsional (~2,577%) agar hak mustahiq tidak berkurang."
        ),
        FiqhQuizQuestion(
            id = "quiz_wakaf_produktif",
            categoryLabel = "Wakaf Uang",
            question = "Apa prinsip utama yang wajib dijaga dalam pengelolaan Wakaf Uang (Cash Waqf) produktif menurut UU No. 41/2004?",
            options = listOf(
                "Pokok uang wakaf boleh habis dibagikan dalam sekali acara",
                "Nilai pokok uang wajib tetap lestari dan hanya imbal hasilnya yang disalurkan",
                "Wakaf uang hanya boleh ditarik kembali oleh wakif setelah 1 tahun",
                "Dana wakaf disimpan di bunga bank konvensional"
            ),
            correctIndex = 1,
            dalilReference = "Fatwa MUI (2002) & UU No. 41/2004 Pasal 28",
            explanation = "Harta wakaf uang bersifat abadi/lestari: nilai pokoknya dikelola secara syariah dan imbal hasil produktifnya disalurkan untuk kemaslahatan umat."
        ),
        FiqhQuizQuestion(
            id = "quiz_asuransi_takaful",
            categoryLabel = "Takaful & Proteksi",
            question = "Apa perbedaan mendasar Asuransi Syariah (Takaful) dibandingkan asuransi konvensional?",
            options = listOf(
                "Takaful memakai jual beli risiko (transfer of risk) berbunga",
                "Takaful memakai akad tolong-menolong (ta'awun) dengan dana Tabarru' (sharing of risk)",
                "Takaful tidak memperbolehkan klaim kesehatan",
                "Takaful melarang pengelolaan dana oleh perusahaan"
            ),
            correctIndex = 1,
            dalilReference = "Fatwa DSN-MUI No. 21/2001 & QS. Al-Ma'idah: 2",
            explanation = "Pada Takaful, peserta saling menanggung risiko melalui dana hibah sosial (Tabarru') sementara perusahaan bertindak sebagai pengelola (Wakalah bil Ujrah)."
        ),
        FiqhQuizQuestion(
            id = "quiz_akad_sharf",
            categoryLabel = "Akad Valas (Sharf)",
            question = "Syarat utama sahnya pertukaran dua mata uang yang berbeda (Akad Sharf, mis. IDR ke SAR) adalah...",
            options = listOf(
                "Boleh ditunda pembayarannya selama 30 hari untuk spekulasi kurs",
                "Dilakukan secara tunai/spot (yadan bi yadin) dan bebas spekulasi fiktif",
                "Harus selalu menggunakan kurs 1:1",
                "Wajib disertai bunga penyesuaian inflasi"
            ),
            correctIndex = 1,
            dalilReference = "HR. Muslim No. 1587 & Fatwa DSN-MUI No. 28/2002",
            explanation = "Dalam hadits riwayat Muslim ditegaskan bahwa pertukaran jenis ribawi berbeda (seperti mata uang berbeda) wajib dilakukan tunai/spot tanpa penundaan spekulatif."
        ),
        FiqhQuizQuestion(
            id = "quiz_dsr_sehat",
            categoryLabel = "Rasio Finansial",
            question = "Menurut standar perencanaan keuangan keluarga (FPSB/CFP), berapakah batas maksimal aman Rasio Cicilan Hutang (DSR) dari penghasilan bersih bulanan?",
            options = listOf("Maksimal 30%–35%", "Maksimal 60%", "Maksimal 75%", "Bebas asalkan ada sisa Rp 100.000"),
            correctIndex = 0,
            dalilReference = "Standar Rasio Sehat FPSB Indonesia & Literasi OJK",
            explanation = "Menjaga total cicilan di kisaran <= 30% dari penghasilan bersih memastikan arus kas keluarga tetap memiliki ruang aman untuk kebutuhan pokok, tabungan darurat, dan ZISWAF."
        ),
        FiqhQuizQuestion(
            id = "quiz_faraidh_wasiat",
            categoryLabel = "Waris & Wasiat",
            question = "Berapakah batas maksimal harta peninggalan (tirkah) yang boleh diwasiatkan kepada pihak di luar ahli waris?",
            options = listOf("Seluruh harta (100%)", "Setengah harta (1/2)", "Sepertiga harta (1/3)", "Sepersepuluh harta (1/10)"),
            correctIndex = 2,
            dalilReference = "HR. al-Bukhari No. 2742 & KHI Pasal 195",
            explanation = "Wasiat dibatasi maksimal 1/3 dari harta bersih setelah dikurangi biaya jenazah dan seluruh hutang, agar ahli waris tetap terlindungi haknya."
        )
    )

    fun generateQuizSession(count: Int = 8, seed: Long? = null): List<FiqhQuizQuestion> {
        val safeCount = count.coerceIn(1, masterQuizBank.size)
        val rng = if (seed != null) Random(seed) else Random.Default
        return masterQuizBank.shuffled(rng).take(safeCount)
    }

    fun getQuestionsByIds(ids: List<String>): List<FiqhQuizQuestion> {
        if (ids.isEmpty()) return emptyList()
        val idSet = ids.toSet()
        return masterQuizBank.filter { it.id in idSet }
    }

    fun evaluateScore(answers: Map<String, Int>, questions: List<FiqhQuizQuestion>): Pair<Int, Int> {
        var correct = 0
        for (q in questions) {
            if (answers[q.id] == q.correctIndex) correct++
        }
        return correct to questions.size
    }
}
