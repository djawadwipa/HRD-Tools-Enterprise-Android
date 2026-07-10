package id.djawa.hrdtools.domain

object QuestionBank {
    val mbti = listOf(
        ScaleQuestion(1,"Saya bersemangat ketika banyak berinteraksi dengan orang lain.","EI",true),
        ScaleQuestion(2,"Saya membutuhkan waktu sendiri untuk memulihkan energi.","EI",false),
        ScaleQuestion(3,"Saya mudah memulai percakapan dengan orang yang baru dikenal.","EI",true),
        ScaleQuestion(4,"Saya lebih nyaman mengamati sebelum ikut berbicara.","EI",false),
        ScaleQuestion(5,"Saya memikirkan ide dengan berbicara bersama orang lain.","EI",true),
        ScaleQuestion(6,"Saya menyusun pikiran dengan tenang sebelum menyampaikannya.","EI",false),
        ScaleQuestion(7,"Lingkungan yang ramai biasanya meningkatkan energi saya.","EI",true),
        ScaleQuestion(8,"Pertemuan sosial yang panjang biasanya menguras energi saya.","EI",false),
        ScaleQuestion(9,"Saya lebih percaya pada informasi yang konkret dan dapat diamati.","SN",true),
        ScaleQuestion(10,"Saya cepat melihat kemungkinan yang belum terlihat orang lain.","SN",false),
        ScaleQuestion(11,"Saya menyukai petunjuk kerja yang rinci dan praktis.","SN",true),
        ScaleQuestion(12,"Saya tertarik membahas pola, makna, dan gambaran besar.","SN",false),
        ScaleQuestion(13,"Saya cenderung mengingat fakta spesifik dari suatu kejadian.","SN",true),
        ScaleQuestion(14,"Saya lebih mudah mengingat kesan dan hubungan antaride.","SN",false),
        ScaleQuestion(15,"Saya memilih cara yang sudah terbukti sebelum bereksperimen.","SN",true),
        ScaleQuestion(16,"Saya menikmati mencoba pendekatan baru walaupun belum teruji.","SN",false),
        ScaleQuestion(17,"Saya mengambil keputusan terutama berdasarkan logika yang konsisten.","TF",true),
        ScaleQuestion(18,"Saya mempertimbangkan dampak keputusan terhadap perasaan orang.","TF",false),
        ScaleQuestion(19,"Saya nyaman menyampaikan kritik objektif ketika diperlukan.","TF",true),
        ScaleQuestion(20,"Saya berusaha menjaga keharmonisan saat menyelesaikan masalah.","TF",false),
        ScaleQuestion(21,"Keadilan bagi saya berarti aturan diterapkan secara konsisten.","TF",true),
        ScaleQuestion(22,"Keadilan bagi saya juga mempertimbangkan situasi setiap orang.","TF",false),
        ScaleQuestion(23,"Saya memisahkan hubungan pribadi dari evaluasi pekerjaan.","TF",true),
        ScaleQuestion(24,"Saya peka terhadap perubahan suasana dalam kelompok.","TF",false),
        ScaleQuestion(25,"Saya merasa tenang ketika rencana sudah diputuskan.","JP",true),
        ScaleQuestion(26,"Saya suka menjaga pilihan tetap terbuka sampai mendekati batas waktu.","JP",false),
        ScaleQuestion(27,"Saya biasanya menyelesaikan tugas jauh sebelum tenggat.","JP",true),
        ScaleQuestion(28,"Saya sering mendapat energi dari tekanan tenggat.","JP",false),
        ScaleQuestion(29,"Daftar tugas dan jadwal membantu saya bekerja efektif.","JP",true),
        ScaleQuestion(30,"Saya mudah menyesuaikan rencana ketika muncul peluang baru.","JP",false),
        ScaleQuestion(31,"Saya lebih suka keputusan yang jelas daripada ketidakpastian berkepanjangan.","JP",true),
        ScaleQuestion(32,"Perubahan mendadak tidak terlalu mengganggu saya.","JP",false)
    )

    val disc = listOf(
        ScaleQuestion(1,"Saya berani mengambil keputusan sulit dengan cepat.","D"),
        ScaleQuestion(2,"Saya terdorong untuk memenangkan target yang menantang.","D"),
        ScaleQuestion(3,"Saya nyaman memimpin ketika arah belum jelas.","D"),
        ScaleQuestion(4,"Saya menyampaikan pendapat secara langsung.","D"),
        ScaleQuestion(5,"Saya cepat bertindak ketika melihat hambatan.","D"),
        ScaleQuestion(6,"Saya menikmati tanggung jawab dengan dampak besar.","D"),
        ScaleQuestion(7,"Saya mudah membangun antusiasme dalam kelompok.","I"),
        ScaleQuestion(8,"Saya sering meyakinkan orang melalui percakapan.","I"),
        ScaleQuestion(9,"Saya nyaman menjadi pusat perhatian dalam situasi kerja.","I"),
        ScaleQuestion(10,"Saya cepat mengenal orang baru.","I"),
        ScaleQuestion(11,"Saya menyampaikan ide dengan ekspresif.","I"),
        ScaleQuestion(12,"Saya menikmati pekerjaan yang banyak melibatkan relasi.","I"),
        ScaleQuestion(13,"Saya sabar mendampingi orang hingga tugas selesai.","S"),
        ScaleQuestion(14,"Saya menjaga ritme kerja yang stabil.","S"),
        ScaleQuestion(15,"Saya lebih suka perubahan dilakukan secara bertahap.","S"),
        ScaleQuestion(16,"Saya dapat diandalkan untuk menjaga konsistensi tim.","S"),
        ScaleQuestion(17,"Saya mendengarkan sebelum memberi respons.","S"),
        ScaleQuestion(18,"Saya berusaha meredakan ketegangan dalam kelompok.","S"),
        ScaleQuestion(19,"Saya memeriksa detail sebelum menyelesaikan pekerjaan.","C"),
        ScaleQuestion(20,"Saya membutuhkan standar yang jelas untuk menilai kualitas.","C"),
        ScaleQuestion(21,"Saya cenderung meneliti risiko sebelum bertindak.","C"),
        ScaleQuestion(22,"Saya menyukai data yang akurat dan terdokumentasi.","C"),
        ScaleQuestion(23,"Saya menemukan kesalahan kecil yang sering terlewat.","C"),
        ScaleQuestion(24,"Saya lebih nyaman bekerja dengan prosedur yang terstruktur.","C")
    )

    val iq = listOf(
        IqQuestion(1,"2, 5, 10, 17, 26, …",listOf("33","35","37","39"),2,"Numerik"),
        IqQuestion(2,"Semua auditor teliti. Sebagian staf adalah auditor. Kesimpulan yang pasti adalah…",listOf("Semua staf teliti","Sebagian staf teliti","Tidak ada staf teliti","Semua auditor staf"),1,"Logika"),
        IqQuestion(3,"Buku : Membaca = Musik : …",listOf("Melihat","Mendengar","Menulis","Menggambar"),1,"Verbal"),
        IqQuestion(4,"Jika 4 mesin membuat 40 unit dalam 2 jam, 2 mesin dengan laju sama membuat berapa unit dalam 3 jam?",listOf("20","30","40","60"),1,"Numerik"),
        IqQuestion(5,"Pilih kata yang paling berbeda.",listOf("Jujur","Tulus","Ikhlas","Licik"),3,"Verbal"),
        IqQuestion(6,"A lebih tinggi dari B. B lebih tinggi dari C. Maka…",listOf("C lebih tinggi dari A","A lebih tinggi dari C","A sama dengan C","Tidak dapat diketahui"),1,"Logika"),
        IqQuestion(7,"3, 6, 12, 24, …",listOf("30","36","42","48"),3,"Numerik"),
        IqQuestion(8,"Dokter berhubungan dengan pasien sebagaimana guru berhubungan dengan…",listOf("Buku","Sekolah","Murid","Kelas"),2,"Verbal"),
        IqQuestion(9,"Jika hari ini Rabu, 45 hari lagi adalah…",listOf("Kamis","Jumat","Sabtu","Minggu"),2,"Numerik"),
        IqQuestion(10,"Tidak ada kendaraan listrik yang memakai bensin. Mobil X memakai bensin. Maka…",listOf("X pasti listrik","X bukan kendaraan","X bukan mobil listrik","Tidak dapat diketahui"),2,"Logika"),
        IqQuestion(11,"1, 1, 2, 3, 5, 8, …",listOf("11","12","13","14"),2,"Numerik"),
        IqQuestion(12,"Sinonim paling dekat dari 'cermat' adalah…",listOf("Cepat","Teliti","Keras","Berani"),1,"Verbal"),
        IqQuestion(13,"Sebuah diskon 20% membuat harga menjadi Rp80.000. Harga awal adalah…",listOf("Rp90.000","Rp96.000","Rp100.000","Rp120.000"),2,"Numerik"),
        IqQuestion(14,"Semua proyek prioritas mendapat pengawasan. Proyek A tidak mendapat pengawasan. Maka…",listOf("A prioritas","A bukan prioritas","A sudah selesai","Tidak dapat disimpulkan"),1,"Logika"),
        IqQuestion(15,"Kunci : Pintu = Kata sandi : …",listOf("Komputer","Akun","Layar","Data"),1,"Verbal"),
        IqQuestion(16,"5 pekerja menyelesaikan tugas dalam 12 hari. Dengan produktivitas sama, 10 pekerja membutuhkan…",listOf("4 hari","6 hari","8 hari","24 hari"),1,"Numerik"),
        IqQuestion(17,"Urutan huruf: A, C, F, J, O, …",listOf("T","U","V","W"),1,"Pola"),
        IqQuestion(18,"Jika semua X adalah Y dan tidak ada Y yang Z, maka…",listOf("Sebagian X adalah Z","Tidak ada X yang Z","Semua Z adalah X","Tidak dapat diketahui"),1,"Logika"),
        IqQuestion(19,"Antonim paling dekat dari 'ekspansif' adalah…",listOf("Luas","Terbuka","Menyusut","Cepat"),2,"Verbal"),
        IqQuestion(20,"Sebuah angka dikali 3 lalu dikurangi 4 menghasilkan 20. Angka tersebut adalah…",listOf("6","8","10","12"),1,"Numerik")
    )

    val typingTexts = listOf(
        "Kemampuan bekerja dengan teliti, cepat, dan konsisten sangat penting dalam lingkungan administrasi modern. Data yang akurat membantu perusahaan mengambil keputusan yang lebih baik dan mengurangi kesalahan operasional.",
        "Tim sumber daya manusia perlu memahami potensi setiap kandidat secara menyeluruh. Hasil asesmen sebaiknya digunakan bersama wawancara, pengalaman kerja, referensi, dan bukti kompetensi yang relevan.",
        "Pelayanan pelanggan yang baik dimulai dari komunikasi yang jelas, sikap tenang, dan kemampuan memahami kebutuhan. Setiap informasi harus dicatat secara lengkap agar tindak lanjut dapat dilakukan dengan tepat."
    )
}
