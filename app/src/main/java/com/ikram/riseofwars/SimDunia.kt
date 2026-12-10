package com.ikram.riseofwars

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * SIM DUNIA (RISE-WARS-V2) — seluruh simulasi Rise Of Wars
 * dalam Kotlin MURNI (tanpa libGDX/Android), supaya bisa
 * diuji di rig JVM dan digambar oleh RowGame (libGDX).
 *
 * Isi dunia: 10 KUBU. Tiap kubu punya satu KERAJAAN (statis:
 * HP bangunan, senjata, dan GARNISUN — pasukan di dalamnya)
 * dan paling banyak satu PASUKAN LAPANGAN yang bergerak.
 *
 * Aturan kerajaan (permintaan pengguna, meniru RoK):
 * - Pasukan bisa MASUK kerajaan sendiri (jadi garnisun)
 *   dan KELUAR lagi lewat perintah/tombol.
 * - Kerajaan MENYERANG musuh dalam jangkauannya; kekuatan
 *   tembaknya = garnisun + senjata bawaan
 *   ([MesinPerang.poolPertahanan]) — makin ramai isinya,
 *   makin kuat kerajaannya.
 * - Penyerang menggerus garnisun DAN mencicil HP bangunan;
 *   kerajaan tanpa garnisun kehilangan HP 3× lebih cepat.
 * - Kerajaan merekrut perlahan (+garnisun per tik damage).
 * - Kerajaan HANCUR = kubu tersingkir. Pasukan lapangannya
 *   yang masih hidup jadi pasukan LIAR (tetap bertarung,
 *   tak bisa masuk kerajaan mana pun).
 * - Pemain KALAH saat kerajaannya hancur; MENANG saat
 *   semua kerajaan musuh hancur. Pasukan lapangan musnah
 *   BUKAN kekalahan selama kerajaan + garnisun masih ada.
 *
 * Pertempuran lapangan tetap seperti v1: kolam angka,
 * serangan terbagi ke semua lawan (dikeroyok mahal),
 * momentum tabrakan, rout ke tepi peta untuk AI.
 *
 * EKONOMI (RISE-WARS-V3, perintah pengguna): tiap kubu
 * punya EMAS. Sumbernya: pendapatan pasif kerajaan dan
 * JARAHAN — menyerang kerajaan lain mengalirkan
 * sebagian harta korban ke penyerang (10% dari
 * kerusakan), dan kerajaan yang hancur menyerahkan
 * separuh hartanya kepada para penyerang di sekitarnya.
 * Emas dibelanjakan untuk MELATIH pasukan: 1 emas per
 * prajurit, selesai 1 unit (100 prajurit) per 2 detik,
 * mengalir masuk garnisun. Bot melakukan hal yang sama.
 *
 * ALIANSI & KONVOI (RISE-WARS-V4, perintah pengguna):
 * HP kerajaan pulih perlahan selama tidak diserang.
 * Kubu bisa beraliansi (pemain lewat menu ketuk
 * kerajaan; bot ke bot dan bot ke pemain juga bisa) —
 * sekutu tidak bisa saling serang, ditandai 🤝, dan
 * saling membantu: pemberitahuan saat sekutu diserang,
 * pasukan bisa masuk kerajaan sekutu, dan kiriman
 * emas/pasukan berjalan sebagai KONVOI ber-HP yang
 * bisa diserang musuh di tengah jalan.
 *
 * KONTINGEN TAMU (RISE-WARS-V4.1, koreksi pengguna):
 * pasukan
 * yang masuk kerajaan sekutu TIDAK melebur — ia
 * menetap sebagai pasukan bantuan milik pengirimnya,
 * ikut bertarung & berkurang secara proporsional saat
 * kerajaan itu diserang, dan bisa ditarik pulang
 * (yang kembali hanya sisa selamatnya), persis
 * bantuan di Rise of Kingdoms. Tombol MASUK/KELUAR
 * di layar kini kontekstual: hanya muncul saat
 * relevan (dekat kerajaan / ada yang bisa ditarik).
 *
 * UI & MASUK (RISE-WARS-V4.2, koreksi pengguna):
 * tombol layar kini IKON melayang kecil; peta tampil
 * lebih kecil (zoom awal 1.45). Bug MASUK mati
 * ditemukan: layout lama memberi enabled=false yang
 * lengket — tombol tampil tapi kliknya tidak
 * merespons; kini isEnabled dipaksa true. MASUK juga
 * diperkuat: radius langsung 260, dan dari jauh
 * pasukan BARIS MASUK sendiri (mauMasuk) dengan
 * kecepatan penuh walau diserang. Menu kerajaan
 * bukan lagi dialog Android: panel melayang ala
 * dalam-game, termasuk untuk kerajaan SENDIRI
 * (Masuk/Keluar/Latih).
 *
 * RALLY & KONVOI HP (RISE-WARS-V4.3, perintah
 * pengguna): konvoi kini menampilkan HP-nya (label
 * jumlah + bilah HP di peta; kolam konvoi memang
 * HP-nya dan ia bisa diserang di jalan). RALLY:
 * serangan gabungan aliansi — dibentuk ke kastil
 * atau pasukan musuh, sekutu bebas gabung dengan
 * sumbangan bebas (berjalan ke kastil pembentuk
 * sebagai konvoi), pembentukan 3 menit, lalu
 * pasukan gabungan 🚩 berangkat; sisa selamatnya
 * pulang proporsional. Tombol Rally ada di panel
 * kastil musuh (di samping Aliansi) dan di panel
 * pasukan musuh yang diketuk di peta.
 *
 * Koreksi visual (RISE-WARS-V4.3.1): unit rally
 * BUKAN bola besar — ia digambar sebagai formasi
 * prajurit seperti pasukan biasa, hanya jumlah
 * sosoknya berkali lipat (sampai 112, sebanding
 * kolam gabungan) + satu bendera lambang.
 *
 * ANIMASI & LABEL (RISE-WARS-V4.4): animasi serang
 * untuk SEMUA prajurit (menusuk bergantian + percik
 * benturan), goyangan langkah saat berbaris, debu
 * langkah, kastil bergetar saat diserang, gerobak
 * konvoi bergoyang, barisan rally menipis sesuai
 * sisa kolam & ikut menusuk saat bertarung. Bug
 * label konvoi/rally yang kadang hilang diperbaiki:
 * slot label kini 12 konvoi + 2 rally, berprioritas
 * (milik pemain & rally dulu), dari satu helper
 * bersama penggambar & UI.
 *
 * Formasi menyusut (RISE-WARS-V4.4.1, laporan
 * pengguna): blok prajurit yang tersisa kini
 * DIPUSATKAN di titik pasukan (dulu menggumpal di
 * baris belakang, depan kosong), dan jarak berhenti
 * tempur mengikuti ukuran formasi kedua pihak —
 * pasukan kecil bertarung rapat (terukur 105 → ±40),
 * bukan melintasi ruang kosong.
 *
 * Gabung rally sekutu + bagi emas (RISE-WARS-V4.5,
 * permintaan pengguna): panel kerajaan SEKUTU yang
 * sedang membentuk rally kini punya tombol
 * "🚩 Gabung Rally" sendiri (btnMenuD), dan SEMUA
 * emas hasil rally ke kerajaan musuh — jarahan per
 * tik maupun bagian rampasan runtuhan — DIBAGI ke
 * para penyumbang menurut besar sumbangan pasukan
 * (penyumbang terbanyak menerima terbesar; terukur
 * rasio 0,42 vs teori 0,40 untuk sumbangan 60:90).
 *
 * Latih instan (RISE-WARS-V4.6, permintaan pengguna):
 * menu ⚡ Latih Instan (tombol btnMenuD di panel
 * kerajaan sendiri + tombol netral di dialog latih
 * biasa) — prajurit LANGSUNG JADI masuk garnisun,
 * biaya 3× (BIAYA_LATIH_INSTAN_PER_PRAJURIT = 3).
 * Bot memakainya sebagai pembelian darurat saat
 * kerajaannya diserang (10 rb prajurit, jeda 600
 * tik). Dialog latih biasa kini menulis rincian
 * antrean: jumlah prajurit belum jadi + perkiraan
 * waktu selesainya.
 *
 * Panel latih dalam-game (RISE-WARS-V4.7, permintaan
 * pengguna): menu latih TIDAK lagi memakai dialog
 * Android (dialognya bermasalah — daftar paketnya
 * hilang) — kini panel melayang ala panel kerajaan
 * (panelLatih): mode Biasa/Instan bertombol, paket
 * 1/5/25 rb + Semua Emas, isi hidup (emas & rincian
 * antrean diperbarui tiap 50 ms), paket tak
 * terjangkau padam, dan panel tetap terbuka setelah
 * membeli supaya bisa beli beruntun.
 *
 * v8.19 (RISE-WARS-V8.19, perintah
 * pengguna): KOMPETISI KLAN — tiap
 * 30 menit, 3 klan terkuat menurut
 * power total menerima pot emas
 * (150 rb / 90 rb / 45 rb) yang
 * DIBAGI RATA ke seluruh anggota
 * klan pemenang; diumumkan di log
 * peristiwa; panel klan menampilkan
 * peringkat klanmu & hitung mundur
 * putaran berikut; jadwal tersimpan
 * (baris KOMPETISI).
 * v8.18 (RISE-WARS-V8.18, perintah
 * pengguna): EVENT PENJARAHAN —
 * lawan event damai, muncul acak
 * (3%/menit sesudah jeda ±20 menit,
 * tak bertabrakan dengan damai),
 * 10 menit: setiap kemenangan
 * diganjar emas — pasukan musuh
 * musnah +10% kekuatan awalnya
 * (maks 50 rb, ke penghancur yang
 * menghadapinya), barbar hadiah
 * x2, benteng runtuh +15 rb per
 * penyerang hadir. HUD menampilkan
 * hitung mundur 💰; keadaan event
 * tersimpan (baris JARAH).
 * v8.17 (RISE-WARS-V8.17, perintah
 * pengguna): LEVEL KERAJAAN 1-10
 * untuk SEMUA kerajaan (bot &
 * pemain): tiap level +25% HP maks
 * (500 rb -> 1.625 jt di Lv 10) &
 * +25% senjata benteng (15 rb ->
 * 48.750). Biaya 40 rb x level saat
 * ini; HP baru tiba terisi. Bot
 * menaikkan levelnya sendiri
 * (prioritas: dicek sebelum belanja
 * surplus, kas >= biaya + 30 rb).
 * Pemain: Menu Kerajaan -> tombol
 * Upgrade Kerajaan -> panel baru
 * berisi rincian & tombol
 * Tingkatkan. Level tersimpan di
 * KERAJAAN f15.
 * v8.16 (RISE-WARS-V8.16, perbaikan
 * laporan pengguna): PANEL KLAN —
 * tombolnya dulu dibangun ulang tiap
 * penyegaran UI (50 ms) sehingga
 * ketukan tak pernah terdaftar
 * (daftar kick dipencet diam saja) &
 * teks info cabang berklan hilang
 * untuk non-pemimpin. Kini tombol
 * dibangun ulang hanya saat isi
 * struktural berubah (tanda tangan),
 * teks selalu terpasang, dan menu
 * pemimpin berbentuk dua pintu:
 * ✉️ Surat (permintaan gabung) &
 * 👢 Keluarkan Anggota (daftar kick)
 * + ⬅️ Kembali.
 * v8.15 (RISE-WARS-V8.15, perintah
 * pengguna): (1) PERISAI membubarkan
 * pengepung seketika — rally pembidik
 * bubar, pasukan pengepung diperintah
 * pulang. (2) TAMBANG 120 (kisi 11x11)
 * + tingkat 💎 Berlian 0,40. (3)
 * BARBAR 20 gerombolan + hadiah
 * bertingkat acak x1/x2/x4. (4) MISI
 * 7 jenis (baru: SEMBUH & KAYA) &
 * hadiah emas ±2x. (5) KLAN: pemimpin
 * bisa MENENDANG anggota (jadi tanpa
 * klan & rawan); kerajaan tanpa klan
 * kini MINTA IJIN gabung — pemimpin
 * bot memutuskan (penuh & pemohon
 * lebih kuat -> terlemah ditendang),
 * pemimpin pemain memutuskan lewat
 * panel klan ✉️ + tombol Kick.
 * v8.14 (RISE-WARS-V8.14, perintah
 * pengguna): SKILL PERISAI & TELEPORT
 * untuk SEMUA kerajaan (bot & pemain),
 * masing-masing cooldown 1 jam.
 * Perisai: 10 menit benteng kebal
 * (memakai perisaiSampai v7.0; runtuh
 * bila pasukan pemiliknya menyerang).
 * Bot mengaktifkannya saat diserang &
 * (dibidik rally atau HP < 70%), dan
 * TELEPORT kabur ke titik teraman
 * bila HP < 30% & perisai tak
 * tersedia. Pemain: tombol skill
 * perisai di layar; teleport dengan
 * MENAHAN titik tujuan di peta lalu
 * menekan tombol Teleport yang
 * muncul. Cooldown tersimpan (SKILL).
 * v8.13 (RISE-WARS-V8.13, perintah
 * pengguna): POSTUR STRATEGI BOT —
 * diagnosis terukur lebih dulu: tanpa
 * strategi, bot reaktif asal perang
 * sampai powernya mentok lalu turun
 * (pengukuran rig menyertai versi ini).
 * Kini tiap bot MEMEGANG postur ±4–6
 * menit: EKONOMI (kas < 40 rb: 3
 * rombongan tambang, menabung), TUMBUH
 * (di bawah rata-rata / mode
 * berkembang: latih, beli, sembuh di
 * rumah), PERANG (kuat >= rata-rata &
 * kas >= 80 rb: deploy, buru, rally,
 * kepung — berpikir dua kali tetap).
 * Postur non-PERANG: tak ada deploy,
 * pasukan lapangan dipulangkan,
 * rally & hadiah emas ditahan.
 * Ambang mundur pasukan 25% -> 40%
 * (selamatkan pasukan seperti pemain).
 * Postur tak disimpan di save (dinilai
 * ulang). Angka2 pilihan asisten.
 * v8.12 (RISE-WARS-V8.12, perintah
 * pengguna): EVENT PERDAMAIAN ACAK —
 * sesekali (peluang 3%/menit sesudah
 * jeda ±20 menit; tak bisa dipastikan)
 * masa damai 10 menit dimulai &
 * diumumkan (peringatan ±1 menit
 * sebelum berakhir + kabar penutup;
 * hitung mundur tampil di HUD).
 * Selama damai: bot tidak deploy, tidak
 * berburu/mengepung/LK/rally — perintah
 * kepung yang berjalan dibatalkan &
 * pasukan pulang; fokus menambang,
 * melatih, menyembuhkan, menabung.
 * Membela diri, menolong sekutu yang
 * diserang & berburu barbar tetap
 * jalan — yang mulai duluan tetap
 * dilawan. Pemain bebas (tak dipaksa).
 * Keadaan event tersimpan (baris DAMAI).
 * v8.11 (RISE-WARS-V8.11, perintah
 * pengguna): KONVOI RALLY MENGEJAR —
 * (1) rombongan sumbangan rally melaju
 * menurut jarak: pengali kecepatan
 * 1x..6x dari KECEPATAN_KONVOI (makin
 * jauh makin cepat; konvoi bantuan/emas
 * biasa tetap 2,2/tik) supaya tidak
 * selalu terlambat di peta besar.
 * (2) Rally sudah berangkat pun
 * rombongan yang belum tiba MENGEJAR
 * posisi rally yang sedang jalan &
 * melebur masuk begitu menyusul
 * (JARAK_GABUNG_RALLY), terus sampai
 * rally bubar; gabungRally kini menerima
 * gabungan susulan & bot boleh
 * menyumbang ke rally berjalan.
 * (3) bubarRally mencabut catatan
 * sumbangan yang masih di jalan sebelum
 * membagi sisa kolam (anti bagian
 * ganda, prinsip v8.5). Pengali 6x,
 * skala /1800 & lantai kejar 1,8x
 * kecepatan rally pilihan asisten.
 * v8.10 (RISE-WARS-V8.10, perintah
 * pengguna): BOT FOKUS POWER & RALLY —
 * (1) belanja prajurit instan diperbesar
 * (75% surplus, maks 90 rb inf/60 rb
 * kuda per beli) & dipercepat; bot mode
 * berkembang: cadangan kas maks 20 rb,
 * jeda separuh, 85% surplus jadi
 * prajurit. (2) Rumah sakit: upgrade
 * jauh lebih dini (pasien 55% kapasitas;
 * mode berkembang 35%) agar pasukan
 * pulih jadi power lagi. (3) Kepung
 * SOLO berpikir dua kali: hanya bila
 * TELAK (faktor kepung x0,55 lagi ->
 * pertahanan < ±41% kekuatan pasukan)
 * + 55% kesempatan batal — korban
 * kepung separuh mati permanen. (4)
 * Menyerang kastil diarahkan ke RALLY:
 * bot kuat membentuk rally lebih sering
 * (15%, jeda 3.600) dengan sasaran
 * kastil yang terlalu keras untuk solo
 * (>=45% kekuatan totalnya). Angka2
 * pilihan asisten, bisa ditinjau.
 * v8.9 (RISE-WARS-V8.9, perintah pengguna):
 * (1) BUG TOMBOL PULANG: perintahMasuk
 * Pemain kini SELALU pulang ke kerajaan
 * SENDIRI — dekat rumah langsung masuk;
 * sangat dekat sekutu langsung menetap
 * (masuk sekutu hanya bila sudah di
 * gerbangnya); dari jauh baris masuk ke
 * rumah sendiri, tidak pernah lagi ke
 * sekutu terdekat (dulu tombol ini
 * memanggil perintahMasukSekutuPemain &
 * menargetkan kerajaan kawan terdekat,
 * jadi pasukan malah masuk/menuju
 * kerajaan sekutu). Ikon tombol kembali
 * selalu 🏰. perintahMasukSatuPasukan
 * diselaraskan. (2) BOT BACA SITUASI —
 * MODE BERKEMBANG: kerajaan dengan
 * kekuatan total < 55% rata-rata peta
 * (modeBerkembang) tidak deploy, tidak
 * berburu/mengepung/LK/rally, tidak
 * mengirim emas — pasukannya pulang &
 * bertahan sementara kerajaannya
 * menambang, melatih & menabung sampai
 * kuat; membela diri, menolong sekutu
 * (bantuan pasukan & kontingen) dan
 * berburu barbar lemah tetap berjalan.
 * Perang hanya bila percaya diri.
 * v8.8 (RISE-WARS-V8.8, perintah pengguna):
 * SISTEM SHIELD LOST KINGDOM — Lost
 * Kingdom kini ber-shield & kebal total
 * sepanjang waktu, KECUALI selama
 * jendela serangan 5 menit di akhir
 * setiap siklus 1 jam (TIK_LK_SIKLUS
 * 109.080, TIK_LK_JENDELA 9.090;
 * holyTerbuka() kini berbasis fase
 * siklus). Tak ada yang merebut selama
 * jendela -> tak ada raja baru (raja
 * lama, bila ada, bertahan); tunggu
 * siklus berikutnya. HP takhta TIDAK
 * dipulihkan antar-jendela (pilihan
 * asisten, bisa ditinjau): cicilan
 * kerusakan lintas jam tetap berarti.
 * Memerintah menyerang bisa kapan pun
 * (pasukan menunggu di takhta; bot
 * berangkat bila jendela terbuka atau
 * hampir tiba menurut jaraknya); saat
 * jendela TUTUP perintah bot dibatalkan,
 * perintah pemain dipertahankan.
 * Pengumuman: ±1 menit sebelum shield
 * turun, saat turun, dan saat shield
 * aktif lagi. Panel/label/HUD kini
 * menampilkan hitung mundur shield &
 * jendela.
 * v8.7 (RISE-WARS-V8.7, perintah pengguna):
 * waktu tunggu pembentukan rally naik
 * 1 menit -> 3 menit (RALLY_TIK_BENTUK
 * 1818 -> 5454) agar pasukan penyumbang
 * sempat berkumpul — bersinergi dengan
 * fix v8.5: konvoi sumbangan kini punya
 * jangkauan ±12.000 satuan untuk tiba
 * sebelum rally berangkat, bukan lagi
 * hampir selalu terlambat. DITAMBAH
 * (permintaan pengguna yang sama):
 * GABUNG RALLY BERJALAN — pasukan
 * lapangan (pemain & bot) yang dekat
 * (≤300) dengan rally SEKUTU yang sudah
 * berangkat bisa MELEBUR masuk di tengah
 * jalan (seluruh pasukan masuk kolam,
 * tercatat sebagai sumbangan). Di layar
 * pemain muncul bar melayang "🚩 Gabung"
 * saat pasukannya dekat; rally sekutu
 * kini BERTANDA khusus: cincin hijau
 * ganda di peta & label "🚩 RALLY
 * SEKUTU" (rally musuh tetap cincin
 * emas & label biasa).
 * v8.6 (RISE-WARS-V8.6, perintah pengguna:
 * bot lebih pintar — strategi keuangan &
 * baca situasi): (1) BELANJA SURPLUS:
 * menggantikan belanja instan v5 (10 rb
 * per ±40–100 dtk, Bertahan tak pernah):
 * tiap gaya kini punya cadangan kas
 * (Barbar 20 rb, Seimbang 35 rb, Licik
 * 50 rb, Bertahan 80 rb); 60% emas di atas
 * cadangan dibelikan pasukan instan
 * (maks 60 rb infantri + 40 rb kavaleri
 * per belanja; sepertiga anggaran ke
 * kavaleri bila tertinggal) — uang tak
 * lagi nganggur menumpuk. (2) Bot miskin
 * (emas < 30 rb) lebih giat menambang:
 * ambang garnisun 35 rb & jeda separuh.
 * (3) Kavaleri kini ikut diperiksa kabur
 * (dulu hanya infantri — kavaleri
 * bertarung sampai musnah). (4) Kepungan
 * yang jadi mustahil (pertahanan target
 * melebihi kekuatan kita / target
 * berperisai) DIBATALKAN — pasukan
 * pulang, tak dibuang. (5) Pasukan bebas
 * berangkat membela kastil sekutu yang
 * diserang (≤3.000, ≥20 rb). (6) Berburu
 * sadar dukungan: kekuatan mangsa
 * dihitung + pasukan musuh di dekatnya +
 * separuh pertahanan kastilnya bila ia
 * di rumah — tak ada lagi serbuan bunuh
 * diri ke pasukan "lemah" bergarnisun
 * raksasa.
 * v8.5 (RISE-WARS-V8.5, laporan pengguna:
 * pasukan lenyap sesudah GABUNG RALLY &
 * muat ulang). Akar masalah (terbukti baca
 * kode + uji rig): simpan/muat SEHAT — yang
 * bocor adalah rombongan sumbangan rally:
 * konvoi sumbangan bergerak 2,2/tik
 * sementara pembentukan rally hanya 1.818
 * tik, jadi sumbangan dari kastil jauh
 * HAMPIR SELALU tiba sesudah rally
 * berangkat — dan kode lama MENYERAHKAN
 * pasukan itu ke garnisun pembentuk
 * (lenyap dari total penyumbang). Rally
 * yang hancur di pertempuran juga dibuang
 * tanpa memulangkan rombongan di jalan.
 * Perbaikan: (1) rombongan sumbangan yang
 * terlambat/rally-nya bubar kini PULANG ke
 * kastil pengirim & catatan sumbangannya
 * dicabut; (2) rally hancur memulangkan
 * rombongan di jalan; (3) pemainGabungRally
 * disinkronkan ke kunci sim (dulu dipanggil
 * benang UI tanpa kunci); (4) seekbar
 * gabung rally tidak lagi di-reset paksa
 * tiap penyegaran panel (BattleActivity).
 * v8.4 (RISE-WARS-V8.4, koreksi pengguna
 * dari tangkapan layar): (1) panel melayang
 * kiri bawah (kerajaan/pasukan/latih/
 * tambang) dinaikkan — margin bawah 64dp —
 * agar tidak menutupi ikon 🏠. (2) Tombol
 * rally tidak lagi HILANG diam-diam saat
 * pemain sedang terlibat rally lain (dulu
 * tombol lenyap total selama rally berjalan
 * — bisa 10+ menit saat mengepung kastil
 * jauh): kini tampil "🚩 Rally Berjalan"
 * yang menunjukkan target, fase & kekuatan
 * rally yang sedang berjalan.
 * v8.3 (RISE-WARS-V8.3, perintah pengguna):
 * (1) KONVOI ANTI-SPAM — bot berjedah
 * ±3 menit antar konvoi (JEDA_KONVOI_BOT)
 * dan berbatas minimum (emas >= 20 rb,
 * bantuan >= 20 rb); perilaku bot menaikkan
 * kirimannya (emas 25 rb dari kas >= 120 rb
 * ke sekutu yang tertinggal >= 30 rb;
 * bantuan 30 rb dari garnisun >= 80 rb).
 * Pemain tidak dibatasi. (2) TOMBOL BERANDA
 * 🏠 di kiri bawah: kamera langsung kembali
 * ke kerajaan pemain (RowGame.mintaFokus
 * Pemain, diterapkan di utas GL).
 * v8.2 (RISE-WARS-V8.2, perintah pengguna:
 * "buat batasan agar tidak terjadi begini"):
 * BATAS KERAMAIAN tambang — maks 3 rombongan
 * terikat per tambang, ditegakkan di
 * kirimTambang untuk semua pihak. Bot kini
 * hanya menambang tambang yang benar-benar
 * kosong (0 rombongan) dan hanya menantang
 * penguasa lemah bila tambang itu belum
 * diperebutkan & belum dituju penantang lain
 * (celah spiral penantang ditutup).
 * v8.1 (RISE-WARS-V8.1, koreksi pengguna
 * dari tangkapan layar v8.0): (1) figur
 * BARBAR tak lagi menumpuk — kisi 8x8
 * berjarak 13 (lebih rapat dari diameter
 * figur 15) diganti spiral filotaksis
 * berjarak tetangga ±20, menyebar bundar;
 * bilah HP barbar naik ke atas mob.
 * (2) LABEL tak lagi bertumpuk: sesudah
 * penempatan, label yang perseginya
 * bertabrakan digeser menurut prioritas
 * (pemain > kastil > lainnya) di
 * BattleActivity.rapikanLabelBertumpuk.
 * v8.0 (RISE-WARS-V8.0, rombakan pengguna):
 * FIX NPE label konvoi (balapan utas UI vs
 * GL — segarkanUi kini di bawah kunci sim;
 * helper label memakai salinan daftar).
 * SKALA: peta 12.000 -> 17.000, kerajaan
 * 50 -> 100 (kisi 10x11, 50 nama bot baru),
 * tambang 48 -> 80, barbar 6 -> 10; modal
 * awal bot dipersempit 120–257 rb agar
 * pemain sungguh bisa menembus 10 besar.
 * KLAN: pemain top-10 PASTI pendiri;
 * kepemimpinan kini eksplisit (peta
 * pemimpin) — pemimpin bisa keluar &
 * menyerahkan tongkat ke anggota terkuat;
 * pemain & bot BEBAS keluar masuk klan
 * (gabung tanpa undangan ke klan belum
 * penuh; bot kadang pindah klan). Pasca-era
 * klan penyerangan DITENANGKAN: ambang
 * kepung x0,75 + jeda kepung ±2 menit.
 * HOLY menjadi LOST KINGDOM: penguasanya
 * RAJA KD 1945 (judul di leaderboard &
 * HUD); label "KD 1945" tampil di HUD.
 * Rencana KvK antar-KD dicatat, belum
 * dibangun.
 * v7.2 (RISE-WARS-V7.2, perbaikan + fitur
 * pengguna): FIX ConcurrentModification-
 * Exception di prosesTambang (laporan crash
 * pengguna: utas UI menambah rombongan saat
 * utas GL mengiterasi) — semua prosesor
 * per-tik kini mengiterasi SALINAN daftar
 * (tambang, konvoi, bubarRally, damage
 * konvoi). MISI/QUEST: tiap kubu (pemain &
 * bot) selalu punya 1 misi aktif acak —
 * buru pasukan, kepung benteng, tambang,
 * latih, kalahkan barbar — selesai memberi
 * emas atau buff serang +15% ±3 menit, lalu
 * berganti misi baru; panelnya ikon baru
 * (di BattleActivity). GEROMBOLAN BARBAR:
 * 6 gerombolan liar berkeliaran di peta,
 * menyerang pasukan terdekat siapa pun,
 * hadiah emas separuh kekuatan awal bagi
 * penyumbang damage terbesar; bot aktif
 * memburunya; diketuk = perintah buru.
 * v7.1 (RISE-WARS-V7.1, perbaikan pengguna):
 * perebutan tambang terlalu parah & spam
 * pengiriman bot — tambang diperbanyak
 * 25 -> 48 (kisi 7x7, sel tengah kosong
 * untuk Holy); maks rombongan per kerajaan
 * 5 -> 3; AI tambang bot diperketat: jeda
 * ±80 detik, maks 2 rombongan bot di luar,
 * target hanya tambang benar-benar bebas
 * (tak ada penguasa & tak ada yang menuju),
 * rebut tambang berkuasa hanya bila
 * penguasanya jauh lebih lemah + peluang
 * 20% + jeda ±2,6 menit; rombongan musnah
 * memberi jeda trauma bagi pemiliknya.
 * v7.0 (RISE-WARS-V7.0, rombakan pengguna):
 * event pengkhianatan DIHAPUS — Masa Perang
 * Berbahaya & Zaman Kacau hilang, klan tidak
 * pernah dibubarkan paksa. AWAL permainan kini
 * FASE PEMBANGUNAN (bot fokus membangun &
 * menambang, tak menyerang lebih dulu). KETUA
 * klan berkelebihan: pendapatan pasif x2 +
 * upeti 5% hasil tambang anggota. Di tengah
 * peta berdiri HOLY: tersegel 1 jam, lalu
 * diperebutkan semua klan — pemiliknya
 * diberkati permanen selama menguasainya
 * (serang +20%, HP +20%, kecepatan +15%,
 * +25 emas/tik, 50 rb saat merebut). TIDAK
 * ADA kerajaan musnah: benteng HP 0 TELEPORT
 * ke tempat jauh, HP pulih, PERISAI 10 menit
 * (tak bisa diserang; runtuh bila pasukannya
 * menyerang; pasukannya di luar tetap bisa
 * diserang) — permainan berjalan terus tanpa
 * eliminasi. Tambang: maks 5 rombongan per
 * kerajaan (dulu 1).
 * v6.0 (RISE-WARS-V6.0, rombakan pengguna):
 * SISTEM KLAN menggantikan aliansi berpasangan
 * (maks 3) — POWER = total attack pasukan
 * (infantri x10, kavaleri x5) tampil di
 * LEADERBOARD baru; di menit ke-10 (tik
 * 18.200) 10 kerajaan ber-POWER tertinggi
 * mendirikan KLAN (nama "Klan <kata terakhir
 * nama pendiri>") dan mengundang kerajaan di
 * bawahnya (maks 10 anggota per klan); di
 * luar 10 besar hanya bisa bergabung bila
 * DIUNDANG (pemain menjawab lewat bar
 * undangan / menu Klan; bot menimbang menurut
 * gaya & power klan). Sesama klan = sekutu
 * untuk semua sistem lama (konvoi, tamu,
 * rally, tambang). Masa Perang Berbahaya
 * membubarkan semua klan. Gabung rally kini
 * memakai SEEKBAR jumlah bebas, dan rally
 * yang dibentuk sekutu memunculkan bar kabar
 * dengan tombol ikut.
 *
 * v5.8 (RISE-WARS-V5.8, perintah pengguna):
 * PETA RAKSASA — dunia 5.200 -> 12.000 dan
 * kerajaan 16 -> 50 (pemain + 49 bot), benteng
 * ditempatkan di kisi 7x8 berbenih dengan
 * jarak antar tetangga >= ±1.060 (tidak
 * berdekatan lagi); tambang 9 -> 25 (kisi 5x5
 * berbenih, nama wilayah). TAMBANG EKSKLUSIF:
 * satu tambang hanya boleh dikuasai SATU
 * rombongan — rombongan musuh yang datang
 * menyerangnya DI DALAM tambang, selama
 * bertarung tak ada hasil, yang menang
 * menguasai tambang & merampas saku yang
 * kalah; bot memilih tambang bebas dulu.
 *
 * v5.7 (RISE-WARS-V5.7, fitur pengguna): EVENT
 * MASA PERANG BERBAHAYA — pertempuran yang
 * mencapai tik 30.000 (±16,5 menit) mengakhiri
 * masa damai (peringatan di tik 27.000):
 * PEMBERONTAKAN membubarkan SEMUA aliansi &
 * mengusir kontingen tamu; sesudahnya bot
 * bertarung jauh lebih agresif (keberanian
 * berburu/mengepung x1,6, jangkauan berburu
 * meluas, ambang mundur 25%->10%, ambang
 * deploy x0,6, diplomasi mati) dan di Zaman
 * Kacau naik lagi (x2,2 / 5% / x0,45). Bendera
 * event tersimpan di baris PERANG.
 *
 * v5.6.1 (RISE-WARS-V5.6.1, laporan pemain):
 * sosok KAVALERI diperkecil ~0,72x (semua
 * lingkaran & jarak gambar di RowGame) — dulu
 * bentang totalnya ±35px vs infantri ±20px,
 * jadi saat peta di-zoom kavaleri terlihat
 * jauh lebih besar dan tak sejajar; kini
 * bentangnya ±25px, badan lebih ramping dari
 * prajurit infantri, dan slot formasinya
 * dirapatkan (x1,15/x1,3).
 *
 * v5.6 (RISE-WARS-V5.6, laporan pemain): BOT
 * KINI BENAR-BENAR MENGELUARKAN KAVALERI —
 * di v5.5 sasaran latih kuda bot hanya 1/3
 * GARNISUN infantri (runtuh ke nol begitu
 * infantri keluar bertarung) dan ambang
 * keluarnya 25–60 rb, jadi tak pernah tercapai;
 * kini sasaran dari kekuatan infantri total &
 * ambang 8/12/20 rb menurut gaya. ANIMASI
 * KAVALERI dihidupkan: formasi kuda lebih
 * lebar (slot ×1,3/×1,5), derap bergoyang
 * dengan kepala mengangguk & ekor berkibar,
 * saat bertarung kaki menghentak gelisah dan
 * penunggang menusuk dengan tombak (tombak
 * kavaleri kini digambar juga), bangkai kuda
 * memanjang.
 *
 * v5.5.1 (RISE-WARS-V5.5.1, perbaikan): SEMUA
 * label info (benteng/pasukan/rally/dll) kosong
 * di HP — buatLabel() di BattleActivity masih
 * membuat 2 label per kubu sementara
 * posisiLabel() kini mengeluarkan 3 (infantri,
 * berkuda, kerajaan); penjaga ukuran di
 * segarkanLabel menolak menggambar bila jumlah
 * tak sama. Kini 3 per kubu di kedua sisi.
 *
 * v5.5 (RISE-WARS-V5.5, fitur pengguna +
 * perbaikan crash): PASUKAN BERKUDA — tiap
 * kerajaan kini bisa mengeluarkan DUA pasukan
 * sekaligus (infantri + kavaleri); kavaleri
 * berlatih terpisah (2 emas/prajurit, instan 6),
 * garnisun & antrean sendiri, kecepatan 1,6×,
 * sosok kuda + penunggang tergambar dengan
 * animasi derap/tusuk; korban kavaleri masuk
 * kolam RS kuda (kapasitas RS dibagi dua jenis,
 * menu RS kini DUA SeekBar + satu tombol sembuh
 * untuk keduanya); menu latih didahului menu
 * pilih jenis; ikon 🐎 melayang di samping ⚔️;
 * bot melatih & mengeluarkan kavaleri juga.
 * PERBAIKAN CRASH: ConcurrentModification-
 * Exception di RowGame.gambarDuniaIsi — gambar
 * frame, langkah & simpan/muat kini di bawah
 * kunci yang sama dan daftar konvoi/rally/
 * tambang digambar dari salinan sesaat.
 *
 * v5.4 (RISE-WARS-V5.4, fitur pengguna): RUMAH
 * SAKIT untuk player & bot — korban pertempuran
 * lapangan masuk RS semua, korban pengepungan
 * kastil separuh (separuh mati); RS Lv 1 tampung
 * 100 rb (penuh = korban berikutnya mati);
 * sembuh INSTAN 1 emas per 2 prajurit ke
 * garnisun; kapasitas ×2 per level (maks Lv 5,
 * biaya upgrade = kapasitas berikut / 2); menu
 * RS terpisah dibuka dari tombol 🏥 DI DALAM
 * Menu Kerajaan (di bawah tombol latih), dengan
 * SeekBar jumlah sembuh + info pasien/biaya;
 * bot menyembuhkan & meng-upgrade RS sendiri;
 * RS ikut tersimpan; kastil roboh = pasien gugur.
 *
 * v5.3 (RISE-WARS-V5.3, klarifikasi pengguna):
 * ikon latih BUKAN melayang di luar — tombol
 * 🎖️ Latih Pasukan ada DI DALAM Menu Kerajaan;
 * menekannya menutup menu kerajaan dan membuka
 * menu latihnya sendiri yang terpisah (tombolnya
 * juga menampilkan sisa antrean ⏳).
 *
 * v5.2 (RISE-WARS-V5.2, perbaikan pengguna):
 * (1) BUG pasukan tak terender DIPERBAIKI: pasukan
 * hasil MUAT ULANG yang dibuat ulang oleh muatDari
 * daftar prajurit visualnya kosong (konstruktor
 * PasukanLapangan tidak mengisinya; hanya deploy
 * yang mengisi) sehingga ia hidup & bertarung tapi
 * tak tergambar — hanya labelnya yang tampil. Kini
 * isiPrajuritVisual() dipakai deploy & muatDari,
 * plus jaring pengaman di sinkronkanVisual.
 * (2) Latih DIPISAH dari Menu Kerajaan: Menu
 * Kerajaan (🏰) khusus brankas; ikon 🎖️ melayang
 * kembali membuka menu latihnya sendiri.
 * (3) MENU UTAMA ala dalam-game: MainActivity kini
 * AndroidApplication dengan latar pertempuran demo
 * bot-vs-bot (MenuGame, bahasa visual RowGame) di
 * belakang panel menu; daftar 🪙 koin & 👥 pasukan
 * selalu tampil (profil kosong = paket pemula).
 *
 * v5.1 (RISE-WARS-V5.1, perbaikan pengguna):
 * upgrade brankas & latih pasukan PINDAH dari
 * profil kerajaan ke MENU KERAJAAN melayang baru
 * (tombol 🏰; panel latih menjadi Menu Kerajaan
 * berisi brankas + latih); ikon 🎖️ melayang
 * dihapus; profil kerajaan pemain hanya info +
 * Masuk/Keluar. SIMPAN & MUAT ULANG: keadaan
 * pertempuran utuh diserialisasi (serialisasi()/
 * muatDari()) — keluar di tengah permainan lalu
 * kembali = kerajaan persis seperti terakhir;
 * menu utama menampilkan tombol MUAT ULANG selama
 * ada permainan belum selesai (belum bisa mulai
 * baru), kini LANDSCAPE, dan menampilkan daftar
 * 🪙 koin & 👥 pasukan PROFIL pemain yang ikut
 * terus antarpermainan (menang/kalah sama) dan
 * menjadi modal awal permainan berikutnya
 * (lantai pemula 25 rb/210 rb bila profil kosong).
 *
 * v5 (RISE-WARS-V5, perintah pengguna): (1) bot
 * membeli latih instan juga untuk EKSPANSI/
 * penyerangan (ambang & jeda per gaya; Bertahan
 * khusus darurat); (2) BRANKAS di semua kerajaan —
 * level 1 melindungi 20 rb emas dari jarahan, tiap
 * level ×5 (maks Lv 5), upgrade berbayar (ke Lv 2:
 * 50 rb); jarahan pengepungan & rally hanya
 * menyentuh emas di atas brankas (rampasan kastil
 * roboh tidak dilindungi); bot ikut meng-upgrade;
 * tombol 🏰 baru membuka panel kerajaan pemain,
 * tombol D panelnya kini Upgrade Brankas (latih
 * instan tetap ada di panel latih); (3) panel klik
 * kerajaan menampilkan 💀 total gugur & ⚔️ total
 * membunuh (bunuhan dibatasi korban yang benar-
 * benar ada) + 🎭 gaya main bot; (4) PETA 5200,
 * 15 bot (16 kerajaan), gaya main Barbar/Bertahan/
 * Licik/Seimbang yang mengubah ambang keluar,
 * keberanian berburu & mengepung, penerimaan
 * aliansi, belanja instan & upgrade brankas;
 * render sudah memilah yang tampil di layar saja
 * (terlihat()) sehingga penambahan ini ringan.
 *
 * Sistem TAMBANG (RISE-WARS-V4.8, sistem baru dari
 * pengguna): 8 tambang tersebar di peta (kelas hasil
 * 0,20/0,10/0,05 koin per detik per prajurit —
 * kecepatan menambang ditentukan tambangnya).
 * Player/AI mengirim rombongan dari garnisun (maks
 * 1 per kubu; paket panel 10/25/50 rb) — rombongan
 * berjalan ke tambang, menambang sampai sakunya
 * penuh (10 koin × prajurit hidup) lalu pulang
 * sendiri, atau dipanggil pulang lebih awal lewat
 * panel tambang; koin masuk kas saat TIBA di
 * kerajaan sebesar isi saku saat itu. Label di atas
 * rombongan menampilkan isi sakunya (🪙 terkumpul /
 * kapasitas). Musuh bisa menyerang rombongan di
 * jalan maupun di tambang: koin prajurit yang gugur
 * ikut lenyap (saku terpotong ke kapasitas baru),
 * dan bila rombongan hancur isi saku akhirnya
 * dirampas penyerang terkuat. Bot mengirim 20 rb
 * penambang ke tambang terdekat bila garnisun
 * ≥ 45 rb dan memanggilnya pulang saat diserang.
 * Ketuk tambang di peta membuka panelTambang.
 */
class SimDunia {

    companion object {
        const val DUNIA = 17000f

        /** Nomor KD (Kingdom) peta ini (v8.0,
         *  perintah pengguna): tampil di HUD.
         *  RENCANA MASA DEPAN pengguna: sistem
         *  KvK — beberapa KD (mis. 1945 vs 1965)
         *  digabung ke satu peta raksasa; kerajaan
         *  se-KD tak bisa saling serang walau
         *  beda klan. BELUM dibangun. */
        const val NOMOR_KD = 1945

        /** Gaya main bot (v5): kepribadian strategi. */
        /** Postur strategi bot (v8.13):
         *  EKONOMI = kumpulkan sumber daya,
         *  TUMBUH = bangun kekuatan di
         *  rumah, PERANG = serang. */
        const val POSTUR_EKONOMI = 1
        const val POSTUR_TUMBUH = 2
        const val POSTUR_PERANG = 3

        const val GAYA_SEIMBANG = 0
        const val GAYA_BARBAR = 1
        const val GAYA_BERTAHAN = 2
        const val GAYA_LICIK = 3

        /** Brankas (v5): level 1 melindungi 20 rb emas
         *  dari jarahan; tiap level ×5 kapasitas,
         *  maksimum level 5. */
        const val BRANKAS_AWAL = 20_000L
        const val BRANKAS_MAKS_LEVEL = 5

        /** Kapasitas rumah sakit level 1 (v5.4,
         *  perintah pengguna) & level maksimumnya. */
        const val RS_AWAL = 100_000L
        const val RS_MAKS_LEVEL = 5
        const val JARAK_TEMPUR = 128f
        const val JANGKAUAN_KERAJAAN = 300f
        const val JARAK_MASUK = 260f
        const val HP_KERAJAAN = 500_000L

        /** Level kerajaan maksimum (v8.17). */
        const val LEVEL_KERAJAAN_MAKS = 10
        // Rekrutmen bebas diperlambat di v3: jalur utama
        // pertumbuhan pasukan sekarang LATIHAN beremas.
        const val REKRUT_PER_TICK = 3L

        // ===== v4: pemulihan, aliansi, konvoi =====

        /** HP kerajaan pulih per tik damage bila aman. */
        const val REGEN_HP_TICK = 60L

        /** ERA KLAN (v6.0): klan dibentuk di
         *  menit ke-10 permainan (±18.200 tik).
         *  Sebelum tik ini permainan berada di
         *  FASE PEMBANGUNAN (v7.0): bot sibuk
         *  membangun & mengumpulkan sumber daya,
         *  tidak menyerang lebih dulu. */
        const val TIK_ERA_KLAN = 18_200L

        /** HOLY (v7.0): bangunan suci di tengah
         *  peta terbuka sesudah 1 jam permainan
         *  (±109.000 tik). */
        /** Siklus SHIELD Lost Kingdom (v8.8,
         *  perintah pengguna): Lost Kingdom
         *  ber-shield & TIDAK BISA DISERANG
         *  sepanjang waktu, kecuali selama
         *  JENDELA SERANGAN 5 menit di akhir
         *  setiap siklus 1 jam. Bila jendela
         *  berakhir tanpa ada yang merebut,
         *  takhta tetap kosong (atau raja
         *  lama bertahan) — tunggu siklus
         *  berikutnya. */
        const val TIK_LK_SIKLUS = 109_080L
        const val TIK_LK_JENDELA = 9_090L

        /** EVENT PERDAMAIAN (v8.12, perintah
         *  pengguna): masa damai ACAK selama
         *  10 menit — seluruh kerajaan fokus
         *  mengumpulkan sumber daya & pasukan,
         *  tidak saling menyerang (kecuali
         *  membela diri / menolong sekutu
         *  yang diserang). Terjadi acak:
         *  tiap menit permainan ada peluang
         *  kecil event dimulai, sesudah jeda
         *  minimal ±20 menit sejak event
         *  terakhir — tidak bisa dipastikan
         *  kapan (atau apakah) ia datang.
         *  Angka2 pilihan asisten. */
        const val TIK_DAMAI_LAMA = 18_180L

        /** Cooldown SKILL perisai & teleport
         *  (v8.14): 1 jam permainan. */
        const val TIK_CD_SKILL = 109_080L
        const val TIK_DAMAI_JEDA = 36_360L
        const val PELUANG_DAMAI_PER_MENIT = 0.03f

        /** Lama event PENJARAHAN (v8.18):
         *  sama seperti damai, 10 menit. */
        const val TIK_JARAH_LAMA = 18_180L

        /** Jeda minimum antar event
         *  penjarahan (±20 menit). */
        const val TIK_JARAH_JEDA = 36_360L

        /** Peluang event penjarahan
         *  dimulai per menit permainan
         *  sesudah jedanya lewat. */
        const val PELUANG_JARAH_PER_MENIT = 0.03f

        /** Bonus emas per perampas saat
         *  benteng runtuh di event
         *  penjarahan (v8.18). */
        const val BONUS_JARAH_RUNTUH = 15_000L

        /** Jarak antar putaran KOMPETISI
         *  KLAN (v8.19): 30 menit. */
        const val TIK_KOMPETISI_INTERVAL =
            54_540L

        /** Pot hadiah KOMPETISI KLAN
         *  (v8.19) untuk juara 1/2/3 —
         *  dibagi RATA ke semua anggota
         *  klan pemenang. */
        const val HADIAH_KLAN_1 = 150_000L
        const val HADIAH_KLAN_2 = 90_000L
        const val HADIAH_KLAN_3 = 45_000L

        /** HP bangunan Holy. */
        const val HOLY_HP_MAKS = 1_000_000L

        /** Kolam pertahanan dasar Holy. */
        const val HOLY_POOL_DASAR = 50_000L

        /** Emas per tik kerusakan untuk pemilik
         *  Holy (dari persembahan di dalamnya). */
        const val HOLY_EMAS_PER_TICK = 25L

        /** Hadiah emas seketika saat merebut Holy. */
        const val HOLY_EMAS_REBUT = 50_000L

        /** Buff pemilik Holy (v7.0): serang x1,20,
         *  kerusakan diterima x0,83 (±HP +20%),
         *  kecepatan gerak x1,15. */
        const val BUFF_HOLY_SERANG = 1.2f
        const val BUFF_HOLY_TERIMA = 0.83f
        const val BUFF_HOLY_CEPAT = 1.15f

        /** Lama perisai sesudah teleport (10 mnt). */
        const val TIK_PERISAI = 18_200L

        /** Jumlah gerombolan barbar di peta
         *  (v8.0: 10 di peta yang lebih luas). */
        const val JUMLAH_BARBAR = 20

        /** Kecepatan gerak gerombolan barbar
         *  (sedikit di bawah pasukan biasa —
         *  masih bisa dikejar & ditinggalkan). */
        const val KECEPATAN_BARBAR = 2.2f

        /** Jenis-jenis MISI (v7.2). */
        const val MISI_BURU = 0
        const val MISI_KEPUNG = 1
        const val MISI_TAMBANG = 2
        const val MISI_BARBAR = 3
        const val MISI_LATIH = 4
        const val MISI_SEMBUH = 5
        const val MISI_KAYA = 6

        /** Lama buff hadiah misi (±3 menit). */
        const val TIK_BUFF_MISI = 5_400L

        /** Maks rombongan tambang per kerajaan
         *  (v7.0: 1 -> 5; v7.1: turun menjadi 3
         *  atas perintah pengguna — perebutan
         *  tambang terlalu parah). */
        const val MAKS_ROMBONGAN_TAMBANG = 3

        /** BATAS KERAMAIAN per tambang (v8.2,
         *  perintah pengguna — menumpuknya ±30
         *  rombongan di satu tambang): paling
         *  banyak 3 rombongan (penguasa + maks 2
         *  penantang) boleh terikat pada satu
         *  tambang; berlaku untuk SEMUA —
         *  ditegakkan di kirimTambang, jadi
         *  penumpukan mustahil dari jalur mana
         *  pun. */
        const val MAKS_ROMBONGAN_PER_TAMBANG = 3

        /** Anti-spam KONVOI (v8.3, perintah
         *  pengguna: konvoi bantuan terasa spam
         *  — banyak tapi kecil-kecil). Bot kini
         *  berjedah ±3 menit antar pengiriman
         *  konvoi apa pun, dan ada BATAS MINIMUM
         *  kiriman: emas >= 20 rb, pasukan
         *  bantuan >= 20 rb. Lebih jarang,
         *  sekali kirim besar. Pemain TIDAK
         *  dibatasi (kiriman tangannya sengaja). */
        const val JEDA_KONVOI_BOT = 5_400L
        const val MIN_KIRIM_EMAS_BOT = 20_000L
        const val MIN_KIRIM_BANTUAN_BOT = 20_000L

        /** Kerajaan pendiri klan: 10 teratas power. */
        const val JUMLAH_PENDIRI_KLAN = 10

        /** Maksimum kerajaan per klan (v6.0). */
        const val MAKS_ANGGOTA_KLAN = 10

        /** Kecepatan unit konvoi (unit dunia per tik). */
        const val KECEPATAN_KONVOI = 2.2f

        /** Koin yang bisa disimpan 1 prajurit penambang
         *  di sakunya (v4.8, aturan pengguna). */
        const val KOIN_PER_PRAJURIT_TAMBANG = 10L

        /** Kecepatan rombongan tambang berjalan. */
        const val KECEPATAN_TAMBANG = 2.6f

        /** Status rombongan tambang. */
        const val TAMBANG_JALAN = 0
        const val TAMBANG_KERJA = 1
        const val TAMBANG_PULANG = 2

        /** Jarak konvoi dianggap sampai di kerajaan tujuan. */
        const val JARAK_SAMPAI_KONVOI = 130f

        /** Pasukan pengawal konvoi emas (dari garnisun). */
        const val PENGAWAL_KONVOI = 3_000L

        /** Tahap pembentukan rally: 3 menit
         *  ≈ 5454 tik (v8.7, perintah pengguna:
         *  1 menit terlalu singkat — rombongan
         *  sumbangan dari kastil jauh tak sempat
         *  berkumpul; dengan 3 menit konvoi
         *  berkecepatan 2,2/tik bisa menempuh
         *  ±12.000 satuan sebelum berangkat).
         *  (33 ms per tik). */
        const val RALLY_TIK_BENTUK = 5454

        /** Jarak maksimal pasukan lapangan ke
         *  rally yang SEDANG BERJALAN agar
         *  bisa melebur masuk (v8.7). */
        const val JARAK_GABUNG_RALLY = 300f

        /** Kecepatan pasukan gabungan rally di peta. */
        const val KECEPATAN_RALLY = 2.6f

        /** Sumbangan rally minimum. */
        const val RALLY_MIN = 1_000L

        /** Garnisun minimum untuk bisa mengirim konvoi emas. */
        const val MIN_GARNISUN_KONVOI = 500L
        const val GARNISUN_MAKS_REKRUT = 150_000L

        // CATATAN v7.0: event ZAMAN KACAU dan MASA
        // PERANG BERBAHAYA (pemberontakan) DIHAPUS
        // atas perintah pengguna — tak ada lagi
        // pengkhianatan/pembubaran klan paksa dan
        // tak ada peluruhan HP penutup permainan.
        const val TICK_DAMAGE = 6
        const val HIDUP = 0
        const val JATUH = 1
        const val HILANG = 2
    }

    class PrajuritKecil(
        var slot: Int,
        var ox: Float, var oy: Float,
        var tx: Float, var ty: Float,
        val fase: Float,
        var keadaan: Int = HIDUP,
        var jatuhProg: Float = 0f,
        var matiSisa: Int = 0,
        var kilat: Int = 0
    )

    class PasukanLapangan(
        val kubu: Kubu,
        var x: Float, var y: Float,
        var kolam: Long,
        val kolamDeploy: Long,
        /** Pasukan BERKUDA (v5.5): jenis kedua yang
         *  bisa dikeluarkan tiap kerajaan bersamaan
         *  dengan infantri — lebih cepat 1,6×. */
        val berkuda: Boolean = false
    ) {
        var targetX: Float = x
        var targetY: Float = y
        var punyaTarget: Boolean = false
        var sasaranPasukan: PasukanLapangan? = null
        var sasaranKerajaan: Kerajaan? = null

        /** Sedang diperintah menyerang HOLY (v7.0). */
        var sasaranHoly: Boolean = false

        /** Gerombolan barbar yang sedang diburu
         *  pasukan ini (v7.2). */
        var sasaranBarbar: GerombolanBarbar? = null

        /** Perintah BARIS MASUK (v4.2): kerajaan kawan yang
         *  sedang dituju untuk dimasuki — pasukan berjalan
         *  sendiri ke sana dan masuk begitu tiba, walau
         *  sedang diserang. */
        var mauMasuk: Kerajaan? = null
        var arah: Float = 0f
        var momentum: Float = 0f
        var bonusSisa: Int = 0
        var bonusAwal: Float = 0f
        var kabur: Boolean = false
        var kaburSisa: Int = 0
        var musnah: Boolean = false
        var bertarung: Boolean = false

        /** Bergerak tik ini (animasi baris & debu). */
        var bergerak: Boolean = false
        val prajurit = mutableListOf<PrajuritKecil>()
    }

    class Kerajaan(
        val kubu: Kubu,
        var x: Float, var y: Float
    ) {
        /** Perisai aktif sampai tik ini (v7.0):
         *  sesudah benteng teleport, kerajaan tak
         *  bisa diserang selama 10 menit — tapi
         *  perisainya runtuh bila pasukannya
         *  menyerang pihak lain. */
        var perisaiSampai: Long = 0L
        var hp: Long = HP_KERAJAAN
        var garnisun: Long = 0L

        /** Garnisun BERKUDA (v5.5): kolam terpisah
         *  dari garnisun infantri; ikut mempertahankan
         *  kerajaan dan keluar sebagai pasukan kuda. */
        var garnisunKuda: Long = 0L

        /** Level brankas kerajaan ini (v5). */
        var levelBrankas: Int = 1

        /** Level rumah sakit kerajaan ini (v5.4). */
        var levelRumahSakit: Int = 1

        /** Level KERAJAAN (v8.17): tiap
         *  level di atas 1 memberi +25% HP
         *  maks & +25% senjata benteng. */
        var levelKerajaan: Int = 1
        var hancur: Boolean = false
        var diserang: Boolean = false

        /** Sisa prajurit dalam antrean latihan berbayar. */
        var antreanLatih: Long = 0L

        /** Akumulator pecahan kemajuan latihan. */
        var akumLatih: Float = 0f

        /** Antrean latihan BERKUDA + akumulatornya. */
        var antreanLatihKuda: Long = 0L
        var akumLatihKuda: Float = 0f

        /** Kabar "sekutu diserang" sudah dikirim episode ini. */
        var waspadaTerkirim: Boolean = false

        /**
         * Pasukan bantuan TAMU yang menetap di kerajaan
         * ini (v4.1): tetap milik pengirimnya, ikut
         * bertarung & berkurang saat kerajaan diserang,
         * dan bisa ditarik pulang dengan sisa selamatnya.
         */
        val tamu = mutableListOf<KontingenTamu>()

        fun tamuTotal(): Long = tamu.sumOf { it.kolam }
    }

    /** Kontingen bantuan yang menetap di kerajaan sekutu. */
    class KontingenTamu(
        val pemilik: Kubu,
        val tuanRumah: Kerajaan,
        var kolam: Long,
        /** Kontingen ini pasukan berkuda (v5.5). */
        val berkuda: Boolean = false
    )

    /**
     * Unit konvoi (v4): rombongan berjalan dari kerajaan
     * pengirim ke kerajaan sekutu — membawa emas (dengan
     * pengawal dari garnisun) atau pasukan bantuan.
     * Kolamnya adalah HP-nya: musuh di jalan bisa
     * menyerangnya, dan emas yang dibawanya dirampas
     * pembunuhnya bila ia hancur.
     */
    class UnitKonvoi(
        val dari: Kubu,
        var tujuan: Kerajaan,
        val muatanEmas: Long,
        var kolam: Long,
        var x: Float,
        var y: Float,
        val untukPasukan: Boolean
    ) {
        var musnah: Boolean = false

        /** Kolam awal (untuk bilah HP di peta, v4.3). */
        val kolamAwal: Long = kolam

        /** Bila ini rombongan pengumpul RALLY (v4.3):
         *  rally yang dituju; tibanya menambah kolam
         *  rally, bukan garnisun kastil pembentuk. */
        var untukRally: Rally? = null
    }

    /**
     * TAMBANG (v4.8, sistem baru dari pengguna):
     * titik tambang tersebar di peta. Kecepatan
     * hasil tambang (koin per detik per prajurit)
     * ditentukan tambangnya sendiri.
     */
    class Tambang(
        val x: Float, val y: Float,
        val laju: Float,
        val nama: String
    )

    /**
     * Rombongan penambang: pasukan dari garnisun
     * pemilik yang berjalan ke tambang, menambang
     * sampai sakunya penuh (10 koin per prajurit)
     * atau dipanggil pulang, lalu berjalan kembali
     * ke kerajaan — koin baru masuk kas saat TIBA
     * di rumah, sebesar isi saku saat itu. Musuh
     * bisa menyerangnya di jalan maupun di tambang;
     * bila hancur, isi sakunya dirampas penyerang
     * terkuat.
     */
    /** Gerombolan BARBAR (v7.2): pasukan liar
     *  yang berkeliaran di peta, menyerang pasukan
     *  terdekat dari kerajaan MANA pun. Siapa pun
     *  yang mengalahkannya (penyumbang damage
     *  terbesar) menerima hadiah emas. */
    class GerombolanBarbar(
        var x: Float,
        var y: Float,
        var kolam: Long,
        val kolamAwal: Long
    ) {
        var targetX: Float = x
        var targetY: Float = y
        var musnah: Boolean = false
        var bertarung: Boolean = false
        var arah: Float = 0f

        /** Damage yang diterima dari tiap kubu
         *  (indeks -> total) untuk menentukan
         *  pemenang hadiah. */
        val damageDari = mutableMapOf<Int, Long>()

        /** Figur visual (dihitung dari kolam). */
        val prajurit = mutableListOf<PrajuritKecil>()

        init {
            // Formasi MOB liar (v8.1, koreksi
            // pengguna: figur JANGAN menumpuk):
            // dulu kisi 8x8 berjarak 13 — lebih
            // rapat dari diameter figur 15, jadi
            // semua figur bertumpuk jadi satu
            // gumpalan. Kini kemasan heksagonal
            // berjarak 19 (dijamin tak bersentuhan;
            // jitter ±1,5 pun jarak terdekat
            // masih >= 16), dipilih 64 titik
            // terdekat ke pusat agar mob bundar.
            val kandidat = mutableListOf<Pair<Float, Float>>()
            val jarakH = 19f
            val jarakV = 19f * 0.866f
            for (baris in -6..6) {
                for (kolom in -6..6) {
                    val geser =
                        if (baris % 2 == 0) 0f else jarakH / 2f
                    kandidat.add(
                        (kolom * jarakH + geser) to
                            (baris * jarakV)
                    )
                }
            }
            kandidat.sortBy { hypot(it.first, it.second) }
            for (i in 0 until 64) {
                val (gx, gy) = kandidat[i]
                val fase = Random.nextFloat() * 6.28f
                val sx = gx + cos(fase) * 1.5f
                val sy = gy + sin(fase) * 1.5f
                prajurit.add(
                    PrajuritKecil(i, sx, sy, sx, sy, fase)
                )
            }
        }
    }

    /** Satu MISI/QUEST aktif (v7.2): jenis,
     *  target progres, nilai dasar penghitung
     *  saat misi diberikan, dan hadiahnya
     *  (emas ATAU buff serang sementara). */
    class MisiAktif(
        val jenis: Int,
        val target: Long,
        val dasar: Long,
        val hadiahEmas: Long,
        val hadiahBuff: Boolean
    )

    class PasukanTambang(
        val pemilik: Kubu,
        val tambang: Tambang,
        var kolam: Long,
        var x: Float, var y: Float
    ) {
        var status: Int = TAMBANG_JALAN

        /** Koin terkumpul di saku rombongan. */
        var saku: Float = 0f
        var musnah: Boolean = false
        val kolamAwal: Long = kolam

        /** Kapasitas saku: 10 koin × prajurit hidup. */
        fun kapasitas(): Long =
            kolam * KOIN_PER_PRAJURIT_TAMBANG

        fun sakuBulat(): Long = saku.toLong()
    }

    /**
     * RALLY (v4.3, perintah pengguna): serangan gabungan
     * satu aliansi. Seorang anggota membentuknya ke satu
     * target (kastil musuh ATAU pasukan musuh), sekutu
     * lain BOLEH gabung dengan jumlah sumbangan bebas
     * (pasukan berjalan ke kastil pembentuk sebagai
     * konvoi), tahap pembentukan 3 menit, lalu pasukan
     * gabungan berangkat menyerang bertanda 🚩. Sisa
     * selamatnya pulang ke para penyumbang proporsional.
     */
    class Rally(
        val pembentuk: Kubu,
        val targetKerajaan: Kerajaan?,
        val targetKubuPasukan: Kubu?,
        var tikSisa: Int,
        var x: Float,
        var y: Float
    ) {
        val kontribusi = mutableMapOf<Kubu, Long>()
        var kolam: Long = 0L
        var meluncur: Boolean = false

        /** Arah hadap barisan (untuk gambar formasi). */
        var arah: Float = 0f

        /** Sedang bergerak tik ini (animasi barisan). */
        var bergerak: Boolean = false

        /** Sisa tik status bertarung (animasi serang
         *  barisan rally di penggambar). */
        var bertarungSisa: Int = 0

        /** ID urut rally (v6.0, untuk bar kabar
         *  rally sekutu di layar pemain). */
        var id: Int = 0

        /** Jumlah sosok formasi tampil (12 per baris,
         *  jarak 22 — diselaraskan penggambar). */
        fun jumlahSosok(): Int =
            (kolam / 2000L).toInt().coerceIn(6, 112)

        fun jumlahBaris(): Int = (jumlahSosok() + 11) / 12

        /** Jangkauan baris terdepan dari titik tengah. */
        fun jangkauanDepan(): Float =
            (jumlahBaris() - 1) * 11f
        fun namaTarget(): String =
            targetKerajaan?.kubu?.nama
                ?: (targetKubuPasukan?.nama ?: "?")
    }

    class Kubu(
        val indeks: Int,
        val nama: String,
        val warnaHex: String,
        val pemain: Boolean
    ) {
        lateinit var kerajaan: Kerajaan
        var pasukan: PasukanLapangan? = null

        /** Pasukan BERKUDA di lapangan (v5.5): tiap
         *  kerajaan boleh punya DUA pasukan di peta
         *  sekaligus — infantri ini dan satu berkuda. */
        var pasukanKuda: PasukanLapangan? = null

        /** Semua pasukan lapangan kubu ini yang ada
         *  (0, 1, atau 2: infantri dan/atau berkuda). */
        fun semuaPasukan(): List<PasukanLapangan> =
            listOfNotNull(pasukan, pasukanKuda)

        /** Harta emas kubu (sumber daya v3). */
        var emas: Long = MesinPerang.EMAS_AWAL

        /** Tik terakhir kubu ini mengirim bantuan sekutu. */
        var tikBantuanTerakhir: Long = -100_000L

        /** Tik pengiriman konvoi terakhir (jeda
         *  anti-spam bot, v8.3). */
        var tikKonvoiTerakhir: Long = -100_000L

        /** Kontingennku yang sedang menetap di kerajaan
         *  sekutu (null = tidak ada). */
        var kontingen: KontingenTamu? = null

        /** Prajurit terluka yang dirawat di RUMAH
         *  SAKIT kubu ini (v5.4): korban pertempuran
         *  lapangan masuk sini (pengepungan kastil:
         *  separuh), menunggu disembuhkan ke garnisun
         *  dengan emas — lebih murah dari melatih
         *  baru dan instan. Rumah sakit PENUH =
         *  korban berikutnya benar-benar mati. */
        var pasukanSakit: Long = 0L

        /** Pasien rumah sakit dari pasukan BERKUDA
         *  (v5.5): kolam terpisah dari pasien infantri,
         *  tapi berbagi kapasitas rumah sakit yang
         *  sama. Sembuhnya kembali ke garnisun kuda. */
        var pasukanSakitKuda: Long = 0L

        /** Tik terakhir kubu ini membentuk rally. */
        var tikRallyTerakhir: Long = -100_000L

        /** Postur strategi saat ini (v8.13;
         *  0 = belum dinilai) & tik penilaian
         *  ulangnya. Sengaja TIDAK disimpan
         *  di save: postur adalah penilaian
         *  situasi, dinilai ulang tak lama
         *  sesudah permainan dimuat. */
        var postur: Int = 0
        var tikPosturSampai: Long = 0L

        /** Tik kesiapan SKILL (v8.14):
         *  perisai & teleport, masing-masing
         *  cooldown 1 jam. Disimpan di save. */
        var tikPerisaiSkillSiap: Long = 0L
        var tikTeleportSiap: Long = 0L

        /** Penghitung seumur pertempuran untuk
         *  MISI (v7.2): damage HP kerajaan musuh,
         *  hasil tambang, pasukan dilatih, dan
         *  gerombolan barbar yang dikalahkan. */
        var totalDamageKerajaan: Long = 0L
        var totalHasilTambang: Long = 0L
        var totalLatih: Long = 0L
        var totalBarbarDikalahkan: Long = 0L

        /** Misi aktif kubu ini (v7.2). */
        var misi: MisiAktif? = null

        /** Buff serang hadiah misi aktif sampai
         *  tik ini (v7.2). */
        var buffMisiSampai: Long = 0L

        /** Tik perintah kepung terakhir (jeda
         *  kepung pasca-era klan, v8.0). */
        var tikKepungTerakhir: Long = -100_000L

        /** Tik terakhir bot ini diperintah ke
         *  Holy (jeda AI Holy, v7.0). */
        var tikHolyTerakhir: Long = -100_000L

        /** ID klan (v6.0): 0 = tidak berklan;
         *  selain itu = indeks pendiri + 1. */
        var klanId: Int = 0

        /** Tik terakhir pemimpin klan ini mengirim
         *  undangan (jeda undangan bot). */
        var tikUndangKlanTerakhir: Long = -100_000L

        /** Tik terakhir kubu ini membeli latih instan
         *  darurat (v4.6). */
        var tikLatihInstanTerakhir: Long = -100_000L

        /** Tik terakhir kubu ini mengirim rombongan
         *  tambang (v4.8). */
        var tikTambangTerakhir: Long = -100_000L

        /** Gaya main (v5): untuk bot; pemain seimbang. */
        var gayaMain: Int = GAYA_SEIMBANG

        /** Statistik perang (v5): total pasukan kubu
         *  ini yang gugur & total musuh yang dibunuh. */
        var totalMati: Long = 0L
        var totalMembunuh: Long = 0L

        /** Total prajurit disembuhkan di
         *  rumah sakit (penghitung MISI
         *  SEMBUH, v8.15). */
        var totalDisembuhkan: Long = 0L

        /** Nama gaya main untuk tampilan panel. */
        fun namaGaya(): String = when (gayaMain) {
            GAYA_BARBAR -> "Barbar"
            GAYA_BERTAHAN -> "Bertahan"
            GAYA_LICIK -> "Licik"
            else -> "Seimbang"
        }
    }

    /** Semua konvoi yang sedang berjalan di peta (v4). */
    val konvois = mutableListOf<UnitKonvoi>()

    /** Semua rally yang sedang aktif (v4.3). */
    val rallies = mutableListOf<Rally>()

    /** 25 tambang (v5.8) dibuat prosedural dari
     *  RNG BERBENIH di kisi 5x5 — posisinya harus
     *  identik di setiap instance karena simpanan
     *  merujuk tambang lewat indeks. Laju = koin
     *  per detik per prajurit penambang. */
    val tambangs: List<Tambang> = buatTambang()

    private fun buatTambang(): List<Tambang> {
        // v7.1: 25 -> 48 tambang; v8.0: 80
        // tambang (kisi 9x9; sel paling tengah
        // SENGAJA kosong — di sanalah Takhta
        // Raja / Lost Kingdom berdiri).
        // v8.15 (perintah pengguna): 120
        // tambang (kisi 11x11) + TINGKAT
        // BARU 💎 Berlian 0,40 — dua kali
        // Tambang Emas — supaya gold
        // mengalir lebih cepat: 8 Berlian,
        // 24 Emas, 40 Perak, 48 Perunggu.
        val rng = Random(555777L)
        val lebar = DUNIA / 11f
        val lajuList = listOf(
            0.40f, 0.40f, 0.40f, 0.40f,
            0.40f, 0.40f, 0.40f, 0.40f,
            0.20f, 0.20f, 0.20f, 0.20f,
            0.20f, 0.20f, 0.20f, 0.20f,
            0.20f, 0.20f, 0.20f, 0.20f,
            0.20f, 0.20f, 0.20f, 0.20f,
            0.20f, 0.20f, 0.20f, 0.20f,
            0.20f, 0.20f, 0.20f, 0.20f,
            0.10f, 0.10f, 0.10f, 0.10f,
            0.10f, 0.10f, 0.10f, 0.10f,
            0.10f, 0.10f, 0.10f, 0.10f,
            0.10f, 0.10f, 0.10f, 0.10f,
            0.10f, 0.10f, 0.10f, 0.10f,
            0.10f, 0.10f, 0.10f, 0.10f,
            0.10f, 0.10f, 0.10f, 0.10f,
            0.10f, 0.10f, 0.10f, 0.10f,
            0.10f, 0.10f, 0.10f, 0.10f,
            0.10f, 0.10f, 0.10f, 0.10f,
            0.05f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.05f, 0.05f,
            0.05f, 0.05f, 0.05f, 0.05f
        ).shuffled(rng)
        val hasil = mutableListOf<Tambang>()
        val namaTerpakai = mutableMapOf<String, Int>()
        var idx = 0
        for (r in 0 until 11) {
            for (c in 0 until 11) {
                // Sel tengah = lokasi Takhta.
                if (r == 5 && c == 5) continue
                val x = ((c + 0.5f) * lebar +
                    (rng.nextFloat() - 0.5f) * 600f)
                    .coerceIn(300f, DUNIA - 300f)
                val y = ((r + 0.5f) * lebar +
                    (rng.nextFloat() - 0.5f) * 600f)
                    .coerceIn(300f, DUNIA - 300f)
                var nama = run {
                    val ns = when {
                        y < DUNIA / 3f -> "Utara"
                        y > DUNIA * 2f / 3f -> "Selatan"
                        else -> ""
                    }
                    val ew = when {
                        x < DUNIA / 3f -> "Barat"
                        x > DUNIA * 2f / 3f -> "Timur"
                        else -> ""
                    }
                    val wilayah = listOf(ns, ew)
                        .filter { it.isNotEmpty() }
                        .joinToString(" ")
                    "Tambang " +
                        wilayah.ifEmpty { "Tengah" }
                }
                val ke = (namaTerpakai[nama] ?: 0) + 1
                namaTerpakai[nama] = ke
                if (ke > 1) nama = "$nama $ke"
                val laju = lajuList[idx]
                hasil.add(Tambang(x, y, laju, nama))
                idx++
            }
        }
        return hasil
    }

    /** Rombongan penambang yang sedang aktif. */
    val pasukanTambangs = mutableListOf<PasukanTambang>()

    /** Gerombolan BARBAR yang hidup di peta
     *  (v7.2). Jumlahnya dijaga tetap; yang kalah
     *  digantikan gerombolan baru di tempat lain. */
    val barbarans = mutableListOf<GerombolanBarbar>()

    /** Tik terakhir gerombolan barbar baru muncul. */
    private var tikBarbarTerakhir: Long = 0L

    private val daftarPeristiwa = mutableListOf<String>()

    /** Riwayat peristiwa terakhir (untuk umpan notifikasi). */
    val riwayatPeristiwa: List<String>
        get() = daftarPeristiwa.toList()

    class Partikel(
        var x: Float, var y: Float,
        var vx: Float, var vy: Float,
        var sisa: Int, val ukuran: Float
    )

    class Proyektil(
        val x1: Float, val y1: Float,
        val x2: Float, val y2: Float,
        var umur: Int,
        val dariKerajaan: Boolean
    )

    /** Slot formasi lokal pasukan lapangan (lx, ly). */
    private val slotLokal: List<Pair<Float, Float>> = buildList {
        val barisan = listOf(6, 6, 6, 6, 4)
        barisan.forEachIndexed { r, c ->
            val ly = (r - 2) * 26f
            for (k in 0 until c) {
                add((k - (c - 1) / 2f) * 26f to ly)
            }
        }
    }

    val kubus = mutableListOf<Kubu>()

    /**
     * Kunci sinkronisasi dunia (v5.5): langkah sim,
     * gambar frame, dan simpan/muat berjalan
     * bergantian — mencegah
     * ConcurrentModificationException saat daftar
     * unit berubah di tengah iterasi gambar.
     */
    val kunci = Any()
    val pasukanGugur = mutableListOf<PasukanLapangan>()
    val partikels = mutableListOf<Partikel>()
    val proyektils = mutableListOf<Proyektil>()

    var tick: Long = 0L
        private set

    /** Masa Perang Berbahaya sudah pecah? (v5.7) */
    var masaPerangBerbahaya = false
        private set

    /** Peringatan pemberontakan sudah disiarkan? */
    private var peringatanPerang = false
    private var totalAwalSemua: Long = 1L
    private var timerAkhir: Int = -1
    private var hasilMenang: Boolean = false
    private var hasilPeringkat: Int = 10
    var selesai: Boolean = false
        private set

    /** Teks peristiwa terbaru untuk bilah info layar. */
    var peristiwa: String = ""
        private set
    var nomorPeristiwa: Int = 0
        private set

    /** Kait uji rig: true = pasukan pemain pun digerakkan AI. */
    var aiUntukPemain: Boolean = false

    /** Kait uji rig: true = semua keputusan AI mati total. */
    var aiMati: Boolean = false

    var onSelesai: ((Boolean, Int) -> Unit)? = null

    init {
        // Penempatan kerajaan (v5.8, perintah
        // pengguna: 50 kerajaan & tidak berdekatan):
        // kisi 7x8 sel di peta 12.000 dengan jitter
        // dari RNG BERBENIH — tata letaknya IDENTIK
        // di setiap instance SimDunia, wajib begitu
        // karena posisi kerajaan tidak ikut
        // tersimpan (yang tersimpan hanya indeks).
        // Jarak antar benteng tetangga >= ±1.060.
        val rngPosisi = Random(20261208L)
        val lebarSel = DUNIA / 10f
        val tinggiSel = DUNIA / 11f
        val semuaSel = mutableListOf<Pair<Float, Float>>()
        for (r in 0 until 11) {
            for (c in 0 until 10) {
                semuaSel.add(
                    ((c + 0.5f) * lebarSel +
                        (rngPosisi.nextFloat() - 0.5f) *
                        440f) to
                        ((r + 0.5f) * tinggiSel +
                            (rngPosisi.nextFloat() - 0.5f) *
                            440f)
                )
            }
        }
        val selPemain = semuaSel.minByOrNull {
            hypot(
                it.first - DUNIA / 2f,
                it.second - DUNIA * 0.68f
            )
        }!!
        semuaSel.remove(selPemain)
        val selBot = semuaSel.shuffled(rngPosisi).take(99)
        // Modal awal bot (v8.0, 100 kerajaan):
        // sebaran DIPERSEMPIT (120–257 rb) agar
        // pemain (210 rb) sungguh bisa menembus
        // 10 besar pendiri klan — dulu sebaran
        // 90–383 rb membuat pemain praktis tak
        // pernah jadi pendiri (keluhan pengguna).
        val totalAI = List(99) { i ->
            120_000L + i * 1_400L
        }.shuffled()
        // Kubu pemain: kerajaan di selatan. Modal
        // awal mengikuti PROFIL persisten (v5.1):
        // koin & pasukan sisa permainan sebelumnya
        // menjadi modal permainan ini; profil kosong/
        // terlalu kecil kembali ke paket pemula.
        val kubuPemain = Kubu(0, "Pasukanmu", DataWars.WARNA_PEMAIN, true)
        kubuPemain.kerajaan = Kerajaan(
            kubuPemain, selPemain.first, selPemain.second
        )
        if (DataWars.profilAda &&
            DataWars.koinProfil >= 1_000L
        ) {
            kubuPemain.emas = DataWars.koinProfil
        }
        val totalPasukanAwal = if (DataWars.profilAda &&
            DataWars.pasukanProfil >= 10_000L
        ) {
            DataWars.pasukanProfil
        } else {
            210_000L
        }
        kubuPemain.kerajaan.garnisun =
            totalPasukanAwal * 50_000L / 210_000L
        kubus.add(kubuPemain)
        deploy(
            kubuPemain,
            totalPasukanAwal - kubuPemain.kerajaan.garnisun
        )
        (DataWars.pasukanAI +
            DataWars.pasukanAITambahan)
            .forEachIndexed { i, (nama, hex) ->
            val (kx, ky) = selBot[i]
            val kubu = Kubu(i + 1, nama, hex, false)
            // Gaya main bot (v5) bergiliran: Barbar,
            // Bertahan, Licik, Seimbang, dst.
            kubu.gayaMain = when (i % 4) {
                0 -> GAYA_BARBAR
                1 -> GAYA_BERTAHAN
                2 -> GAYA_LICIK
                else -> GAYA_SEIMBANG
            }
            kubu.kerajaan = Kerajaan(
                kubu,
                kx.coerceIn(200f, DUNIA - 200f),
                ky.coerceIn(200f, DUNIA - 200f)
            )
            val total = totalAI[i]
            kubu.kerajaan.garnisun = total * 45 / 100
            kubus.add(kubu)
            deploy(kubu, total * 55 / 100)
        }
        totalAwalSemua = kubus.sumOf {
            (it.pasukan?.kolam ?: 0L) + it.kerajaan.garnisun
        }
    }

    fun pemainKubu(): Kubu = kubus[0]

    fun detikBerlalu(): Int = (tick * 33L / 1000L).toInt()

    fun kolamPemainTotal(): Long {
        val p = pemainKubu()
        return (p.pasukan?.kolam ?: 0L) +
            (p.pasukanKuda?.kolam ?: 0L) +
            p.kerajaan.garnisun + p.kerajaan.garnisunKuda
    }

    fun kerajaanHidup(): Int = kubus.count { !it.kerajaan.hancur }

    /** Buat pasukan lapangan untuk kubu dari garnisunnya. */
    private fun deploy(
        kubu: Kubu, jumlah: Long, berkuda: Boolean = false
    ) {
        deployDi(kubu, jumlah, kubu.kerajaan, berkuda)
    }

    /** Seperti deploy, tapi lahir di sisi kerajaan jangkar
     *  tertentu (mis. kontingen yang ditarik pulang lahir
     *  di kerajaan tempat ia menetap). */
    private fun deployDi(
        kubu: Kubu, jumlah: Long, jangkar: Kerajaan,
        berkuda: Boolean = false
    ) {
        val k = jangkar
        // Lahir di sisi kerajaan yang menghadap pusat peta.
        val sudut = atan2(DUNIA / 2f - k.y, DUNIA / 2f - k.x)
        val x = (k.x + cos(sudut) * 230f).coerceIn(100f, DUNIA - 100f)
        val y = (k.y + sin(sudut) * 230f).coerceIn(100f, DUNIA - 100f)
        val p = PasukanLapangan(
            kubu, x, y, jumlah, jumlah, berkuda
        )
        p.arah = sudut
        isiPrajuritVisual(p)
        if (berkuda) {
            kubu.pasukanKuda = p
        } else {
            kubu.pasukan = p
        }
    }

    /** Isi daftar prajurit visual satu pasukan dari
     *  slot formasi (dipakai deploy & muat ulang —
     *  pasukan yang daftarnya kosong TIDAK akan
     *  tergambar di peta walau hidup & bertarung). */
    /** Slot formasi satu prajurit visual: BERKUDA
     *  memakai jarak sedikit lebih lebar (v5.6;
     *  dirapatkan lagi v5.6.1 setelah sosok kudanya
     *  diperkecil) — sosok kudanya ±25px panjang;
     *  di jarak infantri (26px) mereka bertumpuk
     *  jadi satu gumpalan yang terlihat diam. */
    private fun slotUntuk(
        berkuda: Boolean, i: Int
    ): Pair<Float, Float> {
        val (lx, ly) = slotLokal[i]
        return if (berkuda) {
            (lx * 1.15f) to (ly * 1.3f)
        } else {
            lx to ly
        }
    }

    private fun isiPrajuritVisual(p: PasukanLapangan) {
        slotLokal.forEachIndexed { i, _ ->
            val (sx, sy) = slotUntuk(p.berkuda, i)
            p.prajurit.add(
                PrajuritKecil(
                    i,
                    sx + (Random.nextFloat() - 0.5f) * 5f,
                    sy + (Random.nextFloat() - 0.5f) * 5f,
                    sx, sy,
                    Random.nextFloat() * 6.28f
                )
            )
        }
    }

    // ===== Perintah pemain =====

    fun perintahGerakPemain(x: Float, y: Float) {
        val p = pemainKubu().pasukan ?: return
        perintahGerakPasukan(p, x, y)
    }

    /** Perintah seret untuk SATU pasukan tertentu —
     *  infantri atau berkuda (v5.5). */
    fun perintahGerakPasukan(
        p: PasukanLapangan, x: Float, y: Float
    ) {
        val kubu = p.kubu
        if (p.musnah || kubu.kerajaan.hancur) return
        // Seret ke kerajaan KAWAN (sendiri/sekutu) =
        // perintah BARIS MASUK ke sana (v4.2).
        val kerajaanKawan = kubus
            .filter {
                !it.kerajaan.hancur &&
                    (it === kubu || beraliansi(kubu, it))
            }
            .map { it.kerajaan }
            .minByOrNull { hypot(it.x - x, it.y - y) }
        if (kerajaanKawan != null &&
            hypot(kerajaanKawan.x - x, kerajaanKawan.y - y) < 150f
        ) {
            p.mauMasuk = kerajaanKawan
            p.sasaranKerajaan = null
            p.sasaranPasukan = null
            p.targetX = kerajaanKawan.x
            p.targetY = kerajaanKawan.y
            p.punyaTarget = true
            return
        }
        // Seret ke kerajaan musuh = perintah mengepungnya
        // (kerajaan sekutu tak pernah jadi sasaran, v4).
        val kerajaanMusuh = kubus
            .filter {
                it !== kubu && !it.kerajaan.hancur &&
                    !beraliansi(kubu, it) &&
                    !perisaiAktif(it)
            }
            .map { it.kerajaan }
            .minByOrNull { hypot(it.x - x, it.y - y) }
        if (kerajaanMusuh != null &&
            hypot(kerajaanMusuh.x - x, kerajaanMusuh.y - y) < 150f
        ) {
            p.mauMasuk = null
            p.sasaranKerajaan = kerajaanMusuh
            p.sasaranPasukan = null
            p.targetX = kerajaanMusuh.x
            p.targetY = kerajaanMusuh.y
            p.punyaTarget = true
        } else {
            p.mauMasuk = null
            p.sasaranKerajaan = null
            p.sasaranPasukan = null
            p.targetX = x.coerceIn(90f, DUNIA - 90f)
            p.targetY = y.coerceIn(90f, DUNIA - 90f)
            p.punyaTarget = true
        }
    }

    /** Pemain dekat kerajaan sendiri & punya pasukan lapangan. */
    fun pemainBisaMasuk(): Boolean {
        val kubu = pemainKubu()
        if (kubu.kerajaan.hancur) return false
        return kubu.semuaPasukan().any {
            hypot(
                it.x - kubu.kerajaan.x,
                it.y - kubu.kerajaan.y
            ) < JARAK_MASUK
        }
    }

    /** Kerajaan kawan (sendiri/sekutu) terdekat yang
     *  bisa dimasuki pasukan ini; null bila tak ada. */
    fun kerajaanMasukTerdekat(
        p: PasukanLapangan
    ): Kerajaan? =
        kubus
            .filter {
                !it.kerajaan.hancur &&
                    (it === p.kubu || beraliansi(p.kubu, it))
            }
            .map { it.kerajaan }
            .minByOrNull { hypot(it.x - p.x, it.y - p.y) }

    fun kerajaanMasukTerdekatPemain(): Kerajaan? {
        val kubu = pemainKubu()
        var terbaik: Kerajaan? = null
        var jarakTerbaik = Float.MAX_VALUE
        for (p in kubu.semuaPasukan()) {
            val target = kerajaanMasukTerdekat(p)
                ?: continue
            val d = hypot(target.x - p.x, target.y - p.y)
            if (d < jarakTerbaik) {
                jarakTerbaik = d
                terbaik = target
            }
        }
        return terbaik
    }

    /** Tombol MASUK (PULANG) layak tampil:
     *  kerajaannya sendiri masih berdiri &
     *  ada pasukan lapangan di luar (v8.9:
     *  tombol ini selalu berarti pulang ke
     *  kerajaan sendiri). */
    fun pemainBisaPerintahMasuk(): Boolean {
        val kubu = pemainKubu()
        return !kubu.kerajaan.hancur &&
            kubu.semuaPasukan().any {
                !it.musnah && it.kolam > 0L
            }
    }

    /**
     * Perintah MASUK pemain (v4.2): sudah dekat →
     * LANGSUNG masuk. Masih jauh → pasukan BARIS MASUK
     * sendiri ke kerajaan kawan terdekat dan masuk
     * begitu tiba — walau sedang diserang musuh, ia
     * tidak berhenti bertarung di tengah jalan.
     */
    fun perintahMasukPemain(): Boolean {
        val kubu = pemainKubu()
        if (kubu.kerajaan.hancur) return false
        val k = kubu.kerajaan
        // 1) (v8.9) Sudah dekat kerajaannya
        // SENDIRI -> langsung masuk. Inilah
        // arti tombol ini: PULANG.
        for (p in kubu.semuaPasukan()) {
            if (hypot(p.x - k.x, p.y - k.y) <
                JARAK_MASUK
            ) {
                masukKerajaanPasukan(p)
                return true
            }
        }
        // 2) (v8.9, permintaan pengguna)
        // Sudah SANGAT dekat kerajaan sekutu
        // -> langsung menetap di sana saja;
        // masuk sekutu hanya bila memang
        // sudah di gerbangnya, bukan dituju
        // dari jauh oleh tombol pulang.
        for (p in kubu.semuaPasukan()) {
            val tuan = sekutuTerdekatUntuk(kubu, p)
            if (tuan != null) {
                masukKerajaanSekutuPasukan(p, tuan)
                return true
            }
        }
        // 3) Selain itu BARIS MASUK ke
        // kerajaannya SENDIRI — tidak pernah
        // lagi ke sekutu (perbaikan bug
        // laporan pengguna v8.9: dulu tombol
        // ini malah mengantar pasukan ke
        // kerajaan sekutu terdekat).
        val p = kubu.semuaPasukan()
            .filter { !it.musnah && it.kolam > 0L }
            .minByOrNull {
                hypot(it.x - k.x, it.y - k.y)
            }
            ?: return false
        p.mauMasuk = k
        p.sasaranPasukan = null
        p.sasaranKerajaan = null
        p.targetX = k.x
        p.targetY = k.y
        p.punyaTarget = true
        catatPeristiwa(
            "🏰 ${kubu.nama} bergerak pulang " +
                "ke kerajaannya sendiri"
        )
        return true
    }

    /**
     * Perintah MASUK untuk SATU pasukan pemain
     * tertentu (v5.5, dari panel pasukan yang
     * diketuk): dekat kastil sendiri → masuk;
     * dekat sekutu → menetap; jauh → baris masuk
     * ke kerajaan kawan terdekat dari pasukan itu.
     */
    fun perintahMasukSatuPasukan(
        p: PasukanLapangan
    ): Boolean {
        val kubu = p.kubu
        if (!kubu.pemain || p.musnah) return false
        val k = kubu.kerajaan
        if (!k.hancur &&
            hypot(p.x - k.x, p.y - k.y) < JARAK_MASUK
        ) {
            masukKerajaanPasukan(p)
            return true
        }
        val tuan = sekutuTerdekatUntuk(kubu, p)
        if (tuan != null) {
            masukKerajaanSekutuPasukan(p, tuan)
            return true
        }
        // (v8.9) Baris masuk dari jauh selalu
        // ke kerajaannya SENDIRI — masuk
        // sekutu hanya bila sudah dekat
        // (cabang di atas).
        if (k.hancur) return false
        p.mauMasuk = k
        p.sasaranPasukan = null
        p.sasaranKerajaan = null
        p.targetX = k.x
        p.targetY = k.y
        p.punyaTarget = true
        return true
    }

    fun pemainBisaKeluar(): Boolean {
        val kubu = pemainKubu()
        return kubu.pasukan == null && !kubu.kerajaan.hancur &&
            kubu.kerajaan.garnisun > 0L
    }

    fun perintahKeluarPemain(): Boolean {
        if (!pemainBisaKeluar()) return false
        keluarKerajaan(pemainKubu())
        return true
    }

    /** Garnisun kuda pemain bisa dikeluarkan? */
    fun pemainBisaKeluarKuda(): Boolean {
        val kubu = pemainKubu()
        return kubu.pasukanKuda == null &&
            !kubu.kerajaan.hancur &&
            kubu.kerajaan.garnisunKuda > 0L
    }

    /** Keluarkan seluruh garnisun kuda pemain
     *  sebagai pasukan berkuda (ikon 🐎, v5.5). */
    fun perintahKeluarKudaPemain(): Boolean {
        if (!pemainBisaKeluarKuda()) return false
        keluarKerajaanKuda(pemainKubu())
        return true
    }

    /** Pasukan lapangan melebur jadi garnisun kerajaannya. */
    private fun masukKerajaan(kubu: Kubu) {
        kubu.pasukan?.let { masukKerajaanPasukan(it) }
    }

    /** Satu pasukan masuk ke kerajaannya sendiri:
     *  kolamnya melebur ke garnisun JENISNYA
     *  (infantri → garnisun, berkuda → garnisun
     *  kuda, v5.5). */
    private fun masukKerajaanPasukan(p: PasukanLapangan) {
        val kubu = p.kubu
        if (p.berkuda) {
            kubu.kerajaan.garnisunKuda += p.kolam
            if (kubu.pasukanKuda === p) {
                kubu.pasukanKuda = null
            }
        } else {
            kubu.kerajaan.garnisun += p.kolam
            if (kubu.pasukan === p) {
                kubu.pasukan = null
            }
        }
        catatPeristiwa("🏰 ${kubu.nama} masuk ke kerajaannya")
    }

    /** Seluruh garnisun keluar sebagai pasukan lapangan. */
    private fun keluarKerajaan(kubu: Kubu) {
        val k = kubu.kerajaan
        if (kubu.pasukan != null || k.garnisun <= 0L) return
        val jumlah = k.garnisun
        k.garnisun = 0L
        deploy(kubu, jumlah)
        catatPeristiwa("⚔️ ${kubu.nama} keluar dari kerajaan")
    }

    /** Seluruh garnisun KUDA keluar sebagai pasukan
     *  berkuda (v5.5). */
    private fun keluarKerajaanKuda(kubu: Kubu) {
        val k = kubu.kerajaan
        if (kubu.pasukanKuda != null ||
            k.garnisunKuda <= 0L
        ) {
            return
        }
        val jumlah = k.garnisunKuda
        k.garnisunKuda = 0L
        deploy(kubu, jumlah, berkuda = true)
        catatPeristiwa("🐎 ${kubu.nama} mengeluarkan kavaleri")
    }

    private fun catatPeristiwa(teks: String) {
        peristiwa = teks
        nomorPeristiwa++
        daftarPeristiwa.add(teks)
        while (daftarPeristiwa.size > 6) {
            daftarPeristiwa.removeAt(0)
        }
    }

    // ===== Langkah simulasi =====

    fun langkah() {
        synchronized(kunci) { langkahInti() }
    }

    private fun langkahInti() {
        if (selesai) return
        tick++
        val terlibat = hitungKeterlibatan()
        kabariSekutuDiserang()
        perbaruiStatusTempur(terlibat)
        gerakkanSemua(terlibat)
        prosesPerintahMasuk()
        gerakkanKonvoi()
        prosesRally()
        prosesLatih()
        prosesTambang()
        prosesBarbar()
        if (tick % TICK_DAMAGE == 0L) {
            terapkanDamage(terlibat)
            rekrutmen()
            periksaEraKlan()
            periksaHoly()
            periksaPerdamaian()
            periksaPenjarahan()
            periksaKompetisiKlan()
            periksaMisi()
        }
        keputusanAI()
        for (kubu in kubus) {
            for (p in kubu.semuaPasukan()) {
                perbaruiPrajuritPasukan(p)
            }
        }
        val itG = pasukanGugur.iterator()
        while (itG.hasNext()) {
            val p = itG.next()
            perbaruiPrajuritPasukan(p)
            if (p.prajurit.all { it.keadaan == HILANG }) itG.remove()
        }
        perbaruiProyektilPartikel()
        cekAkhir()
    }

    // ===== Ekonomi: latihan pasukan (v3) =====

    /**
     * Pesan latihan [jumlah] prajurit untuk [kubu]:
     * emas dipotong di muka, lalu prajurit mengalir
     * masuk garnisun dengan laju 1 unit (100 prajurit)
     * per 2 detik. Pesanan baru menumpuk di antrean
     * yang sama. False bila kerajaan hancur / emas
     * kurang / jumlah tidak sah.
     */
    fun pesanLatih(
        kubu: Kubu, jumlah: Long, berkuda: Boolean = false
    ): Boolean {
        val k = kubu.kerajaan
        if (k.hancur || jumlah <= 0L) return false
        val biaya = jumlah * if (berkuda) {
            MesinPerang.BIAYA_LATIH_KUDA_PER_PRAJURIT
        } else {
            MesinPerang.BIAYA_LATIH_PER_PRAJURIT
        }
        if (kubu.emas < biaya) return false
        kubu.emas -= biaya
        if (berkuda) {
            k.antreanLatihKuda += jumlah
        } else {
            k.antreanLatih += jumlah
        }
        return true
    }

    /** Latih pasukan pemain; false bila emas kurang. */
    fun latihPemain(
        jumlah: Long, berkuda: Boolean = false
    ): Boolean =
        pesanLatih(pemainKubu(), jumlah, berkuda)

    /**
     * LATIH INSTAN (v4.6, permintaan pengguna):
     * prajurit langsung masuk garnisun detik ini juga,
     * tanpa antre — biayanya 3× latihan biasa. Berlaku
     * untuk pemain maupun bot. False bila kerajaan
     * hancur / emas kurang / jumlah tidak sah.
     */
    fun latihInstan(
        kubu: Kubu, jumlah: Long, berkuda: Boolean = false
    ): Boolean {
        val k = kubu.kerajaan
        if (k.hancur || jumlah <= 0L) return false
        val biaya = jumlah * if (berkuda) {
            MesinPerang.BIAYA_LATIH_INSTAN_KUDA_PER_PRAJURIT
        } else {
            MesinPerang.BIAYA_LATIH_INSTAN_PER_PRAJURIT
        }
        if (kubu.emas < biaya) return false
        kubu.emas -= biaya
        if (berkuda) {
            k.garnisunKuda += jumlah
        } else {
            k.garnisun += jumlah
        }
        kubu.totalLatih += jumlah
        return true
    }

    /** Latih instan pemain; false bila emas kurang. */
    fun latihInstanPemain(
        jumlah: Long, berkuda: Boolean = false
    ): Boolean =
        latihInstan(pemainKubu(), jumlah, berkuda)

    // ===== Level Kerajaan (v8.17) =====

    /** HP maksimum benteng [kubu] menurut
     *  level kerajaannya: dasar 500 rb,
     *  +25% per level di atas 1 (Lv 10 =
     *  1.625.000). */
    fun hpMaksKerajaan(kubu: Kubu): Long =
        HP_KERAJAAN *
            (100L + 25L *
                (kubu.kerajaan.levelKerajaan - 1)) /
            100L

    /** Kekuatan senjata benteng [kubu]
     *  (bagian tetap kolam pertahanan):
     *  dasar 15 rb setara prajurit, +25%
     *  per level di atas 1. Inilah attack
     *  kerajaan yang naik bersama level. */
    fun senjataKerajaan(kubu: Kubu): Long =
        MesinPerang.SENJATA_KERAJAAN_SETARA *
            (100L + 25L *
                (kubu.kerajaan.levelKerajaan - 1)) /
            100L

    /** Biaya naik SATU level kerajaan
     *  dari level saat ini: 40 rb x level
     *  (Lv 1->2 = 40 rb, Lv 9->10 =
     *  360 rb). Null = sudah maksimum. */
    fun biayaUpgradeKerajaan(kubu: Kubu): Long? {
        val lv = kubu.kerajaan.levelKerajaan
        if (lv >= LEVEL_KERAJAAN_MAKS) return null
        return 40_000L * lv
    }

    /** Naikkan level kerajaan [kubu]
     *  satu tingkat; kapasitas HP baru
     *  tiba TERISI (HP ikut naik sebesar
     *  selisih maks). False bila maks
     *  atau emas kurang. */
    fun upgradeKerajaan(kubu: Kubu): Boolean {
        val biaya = biayaUpgradeKerajaan(kubu)
            ?: return false
        if (kubu.kerajaan.hancur ||
            kubu.emas < biaya
        ) {
            return false
        }
        val maksLama = hpMaksKerajaan(kubu)
        kubu.emas -= biaya
        kubu.kerajaan.levelKerajaan++
        val maksBaru = hpMaksKerajaan(kubu)
        kubu.kerajaan.hp += maksBaru - maksLama
        if (kubu.pemain) {
            catatPeristiwa(
                "UPGRADE: Kerajaanmu naik ke " +
                    "LEVEL " +
                    "${kubu.kerajaan.levelKerajaan}! " +
                    "HP maks " +
                    MesinPerang.formatAngka(maksBaru) +
                    ", senjata benteng " +
                    MesinPerang.formatAngka(
                        senjataKerajaan(kubu)
                    )
            )
        }
        return true
    }

    /** Upgrade kerajaan pemain; teks
     *  gagal atau null. */
    fun pemainUpgradeKerajaan(): String? {
        val pemain = pemainKubu()
        val biaya = biayaUpgradeKerajaan(pemain)
            ?: return "Kerajaanmu sudah level " +
                "maksimum (" +
                LEVEL_KERAJAAN_MAKS + ")"
        if (pemain.emas < biaya) {
            return "Emasmu kurang (butuh " +
                MesinPerang.formatAngka(biaya) + ")"
        }
        upgradeKerajaan(pemain)
        return null
    }

    // ===== Brankas (v5) =====

    /** Emas yang dilindungi brankas [kubu]: jarahan
     *  tak bisa menyentuh emas sampai batas ini. */
    fun kapasitasBrankas(kubu: Kubu): Long {
        var k = BRANKAS_AWAL
        repeat(kubu.kerajaan.levelBrankas - 1) { k *= 5L }
        return k
    }

    /** Emas [kubu] yang bisa dijarah (di atas brankas). */
    fun emasTerjarah(kubu: Kubu): Long =
        (kubu.emas - kapasitasBrankas(kubu))
            .coerceAtLeast(0L)

    /** Biaya naik ke level berikutnya; null = maks. */
    fun biayaUpgradeBrankas(kubu: Kubu): Long? {
        val lv = kubu.kerajaan.levelBrankas
        if (lv >= BRANKAS_MAKS_LEVEL) return null
        var k = BRANKAS_AWAL
        repeat(lv) { k *= 5L }
        return k / 2L
    }

    /** Naikkan level brankas [kubu]; false bila maks
     *  atau emas kurang. */
    fun upgradeBrankas(kubu: Kubu): Boolean {
        val biaya = biayaUpgradeBrankas(kubu)
            ?: return false
        if (kubu.kerajaan.hancur || kubu.emas < biaya) {
            return false
        }
        kubu.emas -= biaya
        kubu.kerajaan.levelBrankas++
        if (kubu.pemain) {
            catatPeristiwa(
                "🛡️ Brankasmu naik ke level " +
                    "${kubu.kerajaan.levelBrankas} " +
                    "(melindungi 🪙 " +
                    MesinPerang.formatAngka(
                        kapasitasBrankas(kubu)
                    ) + ")"
            )
        }
        return true
    }

    /** Upgrade brankas pemain; teks gagal atau null. */
    fun pemainUpgradeBrankas(): String? {
        val pemain = pemainKubu()
        val biaya = biayaUpgradeBrankas(pemain)
            ?: return "Brankasmu sudah level maksimum"
        if (pemain.emas < biaya) {
            return "Emasmu kurang (butuh 🪙 " +
                MesinPerang.formatAngka(biaya) + ")"
        }
        return if (upgradeBrankas(pemain)) {
            null
        } else {
            "Upgrade brankas gagal"
        }
    }

    // ===== Rumah Sakit (v5.4, fitur pengguna) =====
    // Korban pertempuran LAPANGAN (di luar kerajaan)
    // tidak langsung mati: mereka masuk rumah sakit
    // dan bisa disembuhkan ke garnisun dengan emas —
    // lebih murah dari melatih prajurit baru dan
    // INSTAN. Korban saat MENYERANG kerajaan:
    // separuhnya pasti mati, separuhnya ke rumah
    // sakit. Kapasitas Lv 1 = 100 rb; rumah sakit
    // penuh = korban berikutnya mati semua. Level
    // bisa di-upgrade (kapasitas ×2 per level).

    fun kapasitasRumahSakit(kubu: Kubu): Long {
        var k = RS_AWAL
        repeat(kubu.kerajaan.levelRumahSakit - 1) {
            k *= 2L
        }
        return k
    }

    /** Biaya upgrade rumah sakit; null = maks. */
    fun biayaUpgradeRumahSakit(kubu: Kubu): Long? {
        val lvl = kubu.kerajaan.levelRumahSakit
        if (lvl >= RS_MAKS_LEVEL) return null
        var next = RS_AWAL
        repeat(lvl) { next *= 2L }
        return next / 2L
    }

    fun upgradeRumahSakit(kubu: Kubu): Boolean {
        val biaya = biayaUpgradeRumahSakit(kubu)
            ?: return false
        if (kubu.emas < biaya) return false
        kubu.emas -= biaya
        kubu.kerajaan.levelRumahSakit++
        return true
    }

    /** Upgrade rumah sakit pemain; gagal atau null. */
    fun pemainUpgradeRumahSakit(): String? {
        val pemain = pemainKubu()
        val biaya = biayaUpgradeRumahSakit(pemain)
            ?: return "Rumah sakitmu sudah level maksimum"
        if (pemain.emas < biaya) {
            return "Emasmu kurang (butuh 🪙 " +
                MesinPerang.formatAngka(biaya) + ")"
        }
        return if (upgradeRumahSakit(pemain)) {
            null
        } else {
            "Upgrade rumah sakit gagal"
        }
    }

    /** Biaya menyembuhkan [jumlah] prajurit:
     *  1 emas per 2 prajurit (lebih murah dari
     *  latih biasa 1/prajurit, dan instan). */
    fun biayaSembuh(jumlah: Long): Long =
        (jumlah + 1L) / 2L

    /**
     * Sembuhkan prajurit kubu dari rumah sakitnya ke
     * garnisun JENISNYA — instan, berbayar emas
     * (v5.5: dua kolam, infantri & berkuda, diatur
     * dua SeekBar di menu rumah sakit; infantri
     * didahulukan bila emas tak cukup untuk dua-
     * duanya). Mengembalikan total yang sembuh.
     */
    fun sembuhkan(
        kubu: Kubu, jumlahInf: Long, jumlahKuda: Long
    ): Long {
        if (kubu.kerajaan.hancur) return 0L
        var total = 0L
        var mauInf = min(jumlahInf, kubu.pasukanSakit)
        if (kubu.emas < biayaSembuh(mauInf)) {
            mauInf = min(mauInf, kubu.emas * 2L)
        }
        if (mauInf > 0L) {
            kubu.emas -= biayaSembuh(mauInf)
            kubu.pasukanSakit -= mauInf
            kubu.kerajaan.garnisun += mauInf
            total += mauInf
        }
        var mauKuda = min(jumlahKuda, kubu.pasukanSakitKuda)
        if (kubu.emas < biayaSembuh(mauKuda)) {
            mauKuda = min(mauKuda, kubu.emas * 2L)
        }
        if (mauKuda > 0L) {
            kubu.emas -= biayaSembuh(mauKuda)
            kubu.pasukanSakitKuda -= mauKuda
            kubu.kerajaan.garnisunKuda += mauKuda
            total += mauKuda
        }
        if (total > 0L) {
            kubu.totalDisembuhkan += total
        }
        return total
    }

    /** Sembuhkan untuk pemain; teks gagal atau null. */
    fun pemainSembuhkan(
        jumlahInf: Long, jumlahKuda: Long
    ): String? {
        val pemain = pemainKubu()
        if (totalPasien(pemain) <= 0L) {
            return "Tidak ada prajurit di rumah sakitmu"
        }
        val sembuh = sembuhkan(pemain, jumlahInf, jumlahKuda)
        if (sembuh <= 0L) {
            return "Emasmu tidak cukup untuk menyembuhkan"
        }
        return null
    }

    /**
     * Catat kerugian tempur [jumlah] milik [kubu]:
     * bagian yang masuk rumah sakit (lapangan:
     * semua; pengepungan kastil: separuh) ditampung
     * sampai kapasitasnya — sisanya mati. Pool asal
     * tetap dikurangi penuh oleh pemanggil; rumah
     * sakit adalah cadangan yang bisa disembuhkan.
     */
    private fun catatKerugian(
        kubu: Kubu, jumlah: Long, pengepungan: Boolean,
        berkuda: Boolean = false
    ) {
        if (jumlah <= 0L || kubu.kerajaan.hancur) return
        val keRs = if (pengepungan) jumlah / 2L else jumlah
        if (keRs <= 0L) return
        // Kapasitas rumah sakit DIBAGI kedua jenis
        // pasien (v5.5): infantri + berkuda.
        val ruang = kapasitasRumahSakit(kubu) -
            totalPasien(kubu)
        if (ruang <= 0L) return
        val masuk = min(keRs, ruang)
        if (berkuda) {
            kubu.pasukanSakitKuda += masuk
        } else {
            kubu.pasukanSakit += masuk
        }
    }

    /** Total pasien rumah sakit kubu (kedua jenis). */
    fun totalPasien(kubu: Kubu): Long =
        kubu.pasukanSakit + kubu.pasukanSakitKuda

    /** Apakah pasukan ini sedang bertempur dalam
     *  konteks pengepungan kastil musuh? */
    private fun konteksPengepungan(
        p: PasukanLapangan
    ): Boolean {
        if (p.sasaranKerajaan != null) return true
        return kubus.any { lain ->
            lain !== p.kubu && !lain.kerajaan.hancur &&
                !beraliansi(lain, p.kubu) &&
                hypot(
                    lain.kerajaan.x - p.x,
                    lain.kerajaan.y - p.y
                ) <= JANGKAUAN_KERAJAAN + 60f
        }
    }

    // ===== Simpan & Muat Ulang (v5.1) =====
    // Seluruh keadaan pertempuran ditulis sebagai
    // teks baris per baris (rujukan antarobjek menjadi
    // indeks kubu) supaya permainan yang belum
    // selesai bisa dilanjutkan persis dari titik
    // terakhir pemain keluar.

    fun serialisasi(): String =
        synchronized(kunci) { serialisasiInti() }

    private fun serialisasiInti(): String {
        val sb = StringBuilder()
        sb.append("ROW1\n")
        sb.append("TIK|").append(tick).append('\n')
        sb.append("TOTALAWAL|").append(totalAwalSemua)
            .append('\n')
        sb.append("PERANG|")
            .append(if (masaPerangBerbahaya) 1 else 0)
            .append('\n')
        sb.append("KLANERA|")
            .append(if (eraKlanDimulai) 1 else 0)
            .append('\n')
        sb.append("DAMAI|")
            .append(tikPerdamaianSampai)
            .append('|')
            .append(tikPerdamaianTerakhir)
            .append('\n')
        sb.append("JARAH|")
            .append(tikPenjarahanSampai)
            .append('|')
            .append(tikPenjarahanTerakhir)
            .append('\n')
        sb.append("KOMPETISI|")
            .append(tikKompetisiBerikut)
            .append('\n')
        for (kubu in kubus) {
            if (kubu.tikPerisaiSkillSiap > 0L ||
                kubu.tikTeleportSiap > 0L
            ) {
                sb.append("SKILL|")
                    .append(kubu.indeks)
                    .append('|')
                    .append(kubu.tikPerisaiSkillSiap)
                    .append('|')
                    .append(kubu.tikTeleportSiap)
                    .append('\n')
            }
        }
        for ((idKlan, nama) in namaKlan) {
            sb.append("KLAN|").append(idKlan)
                .append('|')
                .append(nama.replace("|", "/"))
                .append('|')
                .append(pemimpinKlanMap[idKlan] ?: -1)
                .append('\n')
        }
        for (kubu in kubus) {
            val m = kubu.misi ?: continue
            sb.append("MISI|").append(kubu.indeks)
                .append('|').append(m.jenis)
                .append('|').append(m.target)
                .append('|').append(m.dasar)
                .append('|').append(m.hadiahEmas)
                .append('|')
                .append(if (m.hadiahBuff) 1 else 0)
                .append('\n')
        }
        for (b in barbarans) {
            if (b.musnah) continue
            sb.append("BARBAR|").append(b.x)
                .append('|').append(b.y)
                .append('|').append(b.kolam)
                .append('|').append(b.kolamAwal)
                .append('\n')
        }
        sb.append("HOLY|").append(holyHp)
            .append('|').append(holyPemilikIndeks)
            .append('\n')
        sb.append("PERISTIWA|").append(nomorPeristiwa)
            .append('|')
            .append(
                peristiwa.replace("|", "/")
                    .replace("\n", " ")
            )
            .append('\n')
        for (kubu in kubus) {
            sb.append("KUBU|").append(kubu.indeks)
                .append('|').append(kubu.emas)
                .append('|').append(kubu.gayaMain)
                .append('|').append(kubu.totalMati)
                .append('|').append(kubu.totalMembunuh)
                .append('|')
                .append(kubu.tikLatihInstanTerakhir)
                .append('|')
                .append(kubu.tikTambangTerakhir)
                .append('|').append(kubu.pasukanSakit)
                .append('|').append(kubu.pasukanSakitKuda)
                .append('|').append(kubu.klanId)
                .append('|')
                .append(kubu.totalDamageKerajaan)
                .append('|').append(kubu.totalHasilTambang)
                .append('|').append(kubu.totalLatih)
                .append('|')
                .append(kubu.totalBarbarDikalahkan)
                .append('|').append(kubu.buffMisiSampai)
                .append('|')
                .append(kubu.totalDisembuhkan)
                .append('\n')
            val k = kubu.kerajaan
            sb.append("KERAJAAN|").append(kubu.indeks)
                .append('|').append(k.hp)
                .append('|').append(k.garnisun)
                .append('|')
                .append(if (k.hancur) 1 else 0)
                .append('|').append(k.antreanLatih)
                .append('|').append(k.akumLatih)
                .append('|').append(k.levelBrankas)
                .append('|').append(k.levelRumahSakit)
                .append('|').append(k.garnisunKuda)
                .append('|').append(k.antreanLatihKuda)
                .append('|').append(k.akumLatihKuda)
                .append('|').append(k.x)
                .append('|').append(k.y)
                .append('|').append(k.perisaiSampai)
                .append('|').append(k.levelKerajaan)
                .append('\n')
            for (g in k.tamu) {
                sb.append("TAMU|").append(kubu.indeks)
                    .append('|').append(g.pemilik.indeks)
                    .append('|').append(g.kolam)
                    .append('|')
                    .append(if (g.berkuda) 1 else 0)
                    .append('\n')
            }
            for (p in kubu.semuaPasukan()) {
                if (p.musnah) continue
                sb.append("PASUKAN|").append(kubu.indeks)
                    .append('|').append(p.kolam)
                    .append('|').append(p.x)
                    .append('|').append(p.y)
                    .append('|').append(p.targetX)
                    .append('|').append(p.targetY)
                    .append('|')
                    .append(if (p.punyaTarget) 1 else 0)
                    .append('|')
                    .append(
                        p.sasaranKerajaan?.kubu?.indeks
                            ?: -1
                    )
                    .append('|')
                    .append(
                        p.sasaranPasukan?.kubu?.indeks
                            ?: -1
                    )
                    .append('|')
                    .append(p.mauMasuk?.kubu?.indeks ?: -1)
                    .append('|')
                    .append(if (p.kabur) 1 else 0)
                    .append('|').append(p.kolamDeploy)
                    .append('|')
                    .append(if (p.berkuda) 1 else 0)
                    .append('|')
                    .append(
                        if (p.sasaranPasukan?.berkuda ==
                            true
                        ) {
                            1
                        } else {
                            0
                        }
                    )
                    .append('\n')
            }
        }
        for ((i, r) in rallies.withIndex()) {
            sb.append("RALLY|").append(i)
                .append('|').append(r.pembentuk.indeks)
                .append('|')
                .append(r.targetKerajaan?.kubu?.indeks ?: -1)
                .append('|')
                .append(r.targetKubuPasukan?.indeks ?: -1)
                .append('|').append(r.kolam)
                .append('|').append(r.x)
                .append('|').append(r.y)
                .append('|')
                .append(if (r.meluncur) 1 else 0)
                .append('|').append(r.tikSisa)
                .append('|')
                .append(
                    r.kontribusi.entries.joinToString(",") {
                        "${it.key.indeks}:${it.value}"
                    }
                )
                .append('\n')
        }
        for (kv in konvois) {
            sb.append("KONVOI|").append(kv.dari.indeks)
                .append('|')
                .append(kv.tujuan.kubu.indeks)
                .append('|').append(kv.muatanEmas)
                .append('|').append(kv.kolam)
                .append('|').append(kv.x)
                .append('|').append(kv.y)
                .append('|')
                .append(if (kv.untukPasukan) 1 else 0)
                .append('|')
                .append(
                    kv.untukRally?.let {
                        rallies.indexOf(it)
                    } ?: -1
                )
                .append('\n')
        }
        for (pt in pasukanTambangs) {
            sb.append("TAMBANGUNIT|")
                .append(pt.pemilik.indeks)
                .append('|')
                .append(tambangs.indexOf(pt.tambang))
                .append('|').append(pt.kolam)
                .append('|').append(pt.x)
                .append('|').append(pt.y)
                .append('|').append(pt.status)
                .append('|').append(pt.saku)
                .append('\n')
        }
        return sb.toString()
    }

    /** Muat kembali keadaan dari [serialisasi];
     *  false bila teksnya rusak/tak dikenal. */
    fun muatDari(teks: String): Boolean =
        synchronized(kunci) { muatDariInti(teks) }

    private fun muatDariInti(teks: String): Boolean {
        val baris = teks.split("\n")
        if (baris.isEmpty() || baris[0] != "ROW1") {
            return false
        }
        // Kumpulkan dulu, terapkan belakangan (rujukan
        // pasukan & rally butuh dua tahap).
        var tikBaru = 0L
        var damaiSampaiBaru = 0L
        val skillPerisaiBaru =
            mutableMapOf<Int, Long>()
        val skillTeleportBaru =
            mutableMapOf<Int, Long>()
        var damaiTerakhirBaru = -1_000_000L
        var jarahSampaiBaru = 0L
        var jarahTerakhirBaru = -1_000_000L
        var kompetisiBaru = 0L
        var perangBaru = false
        var eraKlanBaru = false
        val namaKlanBaru = mutableMapOf<Int, String>()
        val pemimpinBaru = mutableMapOf<Int, Int>()
        val dataMisi = mutableListOf<List<String>>()
        val dataBarbar = mutableListOf<List<String>>()
        var holyHpBaru = HOLY_HP_MAKS
        var holyPemilikBaru = -1
        var totalAwalBaru = totalAwalSemua
        val dataPasukan =
            mutableListOf<List<String>>()
        val dataRally = mutableListOf<List<String>>()
        val dataKonvoi = mutableListOf<List<String>>()
        val dataTambang = mutableListOf<List<String>>()
        val dataTamu = mutableListOf<List<String>>()
        try {
            for (b in baris.drop(1)) {
                if (b.isBlank()) continue
                val f = b.split("|")
                when (f[0]) {
                    "TIK" -> tikBaru = f[1].toLong()
                    "SKILL" -> {
                        val idxSkill =
                            f.getOrNull(1)?.toInt()
                                ?: -1
                        if (idxSkill >= 0) {
                            skillPerisaiBaru[idxSkill] =
                                f.getOrNull(2)
                                    ?.toLong() ?: 0L
                            skillTeleportBaru[idxSkill] =
                                f.getOrNull(3)
                                    ?.toLong() ?: 0L
                        }
                    }
                    "DAMAI" -> {
                        damaiSampaiBaru =
                            f.getOrNull(1)?.toLong()
                                ?: 0L
                        damaiTerakhirBaru =
                            f.getOrNull(2)?.toLong()
                                ?: -1_000_000L
                    }
                    "JARAH" -> {
                        jarahSampaiBaru =
                            f.getOrNull(1)?.toLong()
                                ?: 0L
                        jarahTerakhirBaru =
                            f.getOrNull(2)?.toLong()
                                ?: -1_000_000L
                    }
                    "KOMPETISI" ->
                        kompetisiBaru =
                            f.getOrNull(1)?.toLong()
                                ?: 0L
                    "PERANG" -> perangBaru = f[1] == "1"
                    "KLANERA" -> eraKlanBaru = f[1] == "1"
                    "MISI" -> dataMisi.add(f)
                    "BARBAR" -> dataBarbar.add(f)
                    "KLAN" -> {
                        namaKlanBaru[f[1].toInt()] =
                            f.getOrNull(2) ?: ""
                        val pIdx = f.getOrNull(3)?.toInt()
                        if (pIdx != null && pIdx >= 0) {
                            pemimpinBaru[f[1].toInt()] = pIdx
                        }
                    }
                    "HOLY" -> {
                        holyHpBaru =
                            f.getOrNull(1)?.toLong()
                                ?: HOLY_HP_MAKS
                        holyPemilikBaru =
                            f.getOrNull(2)?.toInt() ?: -1
                    }
                    "TOTALAWAL" ->
                        totalAwalBaru = f[1].toLong()
                    "PERISTIWA" -> {
                        nomorPeristiwa = f[1].toInt()
                        peristiwa = f.getOrNull(2) ?: ""
                    }
                    "KUBU" -> {
                        val kubu = kubus[f[1].toInt()]
                        kubu.emas = f[2].toLong()
                        kubu.gayaMain = f[3].toInt()
                        kubu.totalMati = f[4].toLong()
                        kubu.totalMembunuh = f[5].toLong()
                        kubu.tikLatihInstanTerakhir =
                            f[6].toLong()
                        kubu.tikTambangTerakhir =
                            f[7].toLong()
                        kubu.pasukanSakit =
                            f.getOrNull(8)?.toLong() ?: 0L
                        kubu.pasukanSakitKuda =
                            f.getOrNull(9)?.toLong() ?: 0L
                        kubu.klanId =
                            f.getOrNull(10)?.toInt() ?: 0
                        kubu.totalDamageKerajaan =
                            f.getOrNull(11)?.toLong() ?: 0L
                        kubu.totalHasilTambang =
                            f.getOrNull(12)?.toLong() ?: 0L
                        kubu.totalLatih =
                            f.getOrNull(13)?.toLong() ?: 0L
                        kubu.totalBarbarDikalahkan =
                            f.getOrNull(14)?.toLong() ?: 0L
                        kubu.buffMisiSampai =
                            f.getOrNull(15)?.toLong() ?: 0L
                        kubu.totalDisembuhkan =
                            f.getOrNull(16)?.toLong()
                                ?: 0L
                    }
                    "KERAJAAN" -> {
                        val k = kubus[f[1].toInt()].kerajaan
                        k.hp = f[2].toLong()
                        k.garnisun = f[3].toLong()
                        k.hancur = f[4] == "1"
                        k.antreanLatih = f[5].toLong()
                        k.akumLatih = f[6].toFloat()
                        k.levelBrankas = f[7].toInt()
                        k.levelRumahSakit =
                            f.getOrNull(8)?.toInt() ?: 1
                        k.garnisunKuda =
                            f.getOrNull(9)?.toLong() ?: 0L
                        k.antreanLatihKuda =
                            f.getOrNull(10)?.toLong() ?: 0L
                        k.akumLatihKuda =
                            f.getOrNull(11)?.toFloat() ?: 0f
                        k.x = f.getOrNull(12)?.toFloat() ?: k.x
                        k.y = f.getOrNull(13)?.toFloat() ?: k.y
                        k.perisaiSampai =
                            f.getOrNull(14)?.toLong() ?: 0L
                        k.levelKerajaan =
                            f.getOrNull(15)?.toInt() ?: 1
                        k.tamu.clear()
                    }
                    "TAMU" -> dataTamu.add(f)
                    "PASUKAN" ->
                        dataPasukan.add(f)
                    "RALLY" -> dataRally.add(f)
                    "KONVOI" -> dataKonvoi.add(f)
                    "TAMBANGUNIT" -> dataTambang.add(f)
                }
            }
        } catch (e: Exception) {
            return false
        }
        tick = tikBaru
        tikPerdamaianSampai = damaiSampaiBaru
        tikPerdamaianTerakhir = damaiTerakhirBaru
        tikPenjarahanSampai = jarahSampaiBaru
        tikPenjarahanTerakhir = jarahTerakhirBaru
        tikKompetisiBerikut = kompetisiBaru
        for ((idxSkill, siap) in skillPerisaiBaru) {
            kubus.getOrNull(idxSkill)
                ?.tikPerisaiSkillSiap = siap
        }
        for ((idxSkill, siap) in skillTeleportBaru) {
            kubus.getOrNull(idxSkill)
                ?.tikTeleportSiap = siap
        }
        masaPerangBerbahaya = perangBaru
        peringatanPerang = perangBaru
        eraKlanDimulai = eraKlanBaru
        peringatanKlan = eraKlanBaru
        holyHp = holyHpBaru
        holyPemilikIndeks = holyPemilikBaru
        namaKlan.clear()
        pemimpinKlanMap.clear()
        namaKlan.putAll(namaKlanBaru)
        pemimpinKlanMap.putAll(pemimpinBaru)
        // Simpanan lama tanpa catatan pemimpin:
        // simpulkan dari pendiri (indeks+1 == ID
        // klan), atau anggota terkuat.
        for (idKlan in namaKlan.keys) {
            if (idKlan !in pemimpinKlanMap) {
                val pendiri = kubus.getOrNull(idKlan - 1)
                pemimpinKlanMap[idKlan] =
                    if (pendiri != null &&
                        pendiri.klanId == idKlan
                    ) {
                        pendiri.indeks
                    } else {
                        anggotaKlan(idKlan)
                            .maxByOrNull { powerKubu(it) }
                            ?.indeks ?: continue
                    }
            }
        }
        for (f in dataMisi) {
            val kubu = kubus.getOrNull(f[1].toInt())
                ?: continue
            kubu.misi = MisiAktif(
                f[2].toInt(), f[3].toLong(),
                f[4].toLong(), f[5].toLong(),
                f[6] == "1"
            )
        }
        if (dataBarbar.isNotEmpty()) {
            barbarans.clear()
            for (f in dataBarbar) {
                barbarans.add(
                    GerombolanBarbar(
                        f[1].toFloat(), f[2].toFloat(),
                        f[3].toLong(), f[4].toLong()
                    )
                )
            }
        }
        undanganPemain.clear()
        undanganBot.clear()
        totalAwalSemua = totalAwalBaru
        for (kubu in kubus) {
            kubu.kontingen = null
        }
        for (f in dataTamu) {
            val tuan = kubus[f[1].toInt()]
            val pemilik = kubus[f[2].toInt()]
            val g = KontingenTamu(
                pemilik, tuan.kerajaan, f[3].toLong(),
                berkuda = f.getOrNull(4) == "1"
            )
            tuan.kerajaan.tamu.add(g)
            pemilik.kontingen = g
        }
        // Pasukan lapangan: buat/mutasi dulu, rujuk
        // sasaran setelah semua ada. Kini bisa DUA
        // baris per kubu (v5.5): infantri & berkuda —
        // jenisnya di kolom 13, jenis sasarannya di
        // kolom 14 (simpanan lama: infantri).
        for (kubu in kubus) {
            kubu.pasukan = null
            kubu.pasukanKuda = null
        }
        for (f in dataPasukan) {
            val kubu = kubus[f[1].toInt()]
            val kuda = f.getOrNull(13) == "1"
            var p = if (kuda) {
                kubu.pasukanKuda
            } else {
                kubu.pasukan
            }
            if (p == null ||
                p.kolamDeploy != f[12].toLong()
            ) {
                p = PasukanLapangan(
                    kubu, f[3].toFloat(), f[4].toFloat(),
                    f[2].toLong(), f[12].toLong(), kuda
                )
                if (kuda) {
                    kubu.pasukanKuda = p
                } else {
                    kubu.pasukan = p
                }
            }
            p.kolam = f[2].toLong()
            p.x = f[3].toFloat()
            p.y = f[4].toFloat()
            p.targetX = f[5].toFloat()
            p.targetY = f[6].toFloat()
            p.punyaTarget = f[7] == "1"
            p.kabur = f[11] == "1"
            p.musnah = false
            // PERBAIKAN v5.2: pasukan hasil muatan yang
            // dibuat baru di sini daftar prajurit
            // visualnya KOSONG (konstruktor tidak
            // mengisinya) — tanpa ini pasukan hidup &
            // bertarung tapi TIDAK TERGAMBAR di peta,
            // hanya papan namanya yang tampil.
            if (p.prajurit.isEmpty()) {
                isiPrajuritVisual(p)
            }
            sinkronkanVisual(p)
        }
        for (f in dataPasukan) {
            val kubu = kubus[f[1].toInt()]
            val p = if (f.getOrNull(13) == "1") {
                kubu.pasukanKuda
            } else {
                kubu.pasukan
            } ?: continue
            val sk = f[8].toInt()
            p.sasaranKerajaan = if (sk >= 0) {
                kubus[sk].kerajaan
            } else {
                null
            }
            val sp = f[9].toInt()
            p.sasaranPasukan = if (sp >= 0) {
                if (f.getOrNull(14) == "1") {
                    kubus[sp].pasukanKuda
                } else {
                    kubus[sp].pasukan
                }
            } else {
                null
            }
            val mm = f[10].toInt()
            p.mauMasuk = if (mm >= 0) {
                kubus[mm].kerajaan
            } else {
                null
            }
        }
        rallies.clear()
        for (f in dataRally) {
            val r = Rally(
                kubus[f[2].toInt()],
                if (f[3].toInt() >= 0) {
                    kubus[f[3].toInt()].kerajaan
                } else {
                    null
                },
                if (f[4].toInt() >= 0) {
                    kubus[f[4].toInt()]
                } else {
                    null
                },
                f[9].toInt(),
                f[6].toFloat(), f[7].toFloat()
            )
            r.kolam = f[5].toLong()
            r.meluncur = f[8] == "1"
            if (f.size > 10 && f[10].isNotBlank()) {
                for (bagian in f[10].split(",")) {
                    val kv2 = bagian.split(":")
                    r.kontribusi[kubus[kv2[0].toInt()]] =
                        kv2[1].toLong()
                }
            }
            r.id = ++nomorRallyTerakhir
            rallies.add(r)
        }
        konvois.clear()
        for (f in dataKonvoi) {
            val kv = UnitKonvoi(
                kubus[f[1].toInt()],
                kubus[f[2].toInt()].kerajaan,
                f[3].toLong(), f[4].toLong(),
                f[5].toFloat(), f[6].toFloat(),
                f[7] == "1"
            )
            val ri = f[8].toInt()
            if (ri >= 0) {
                kv.untukRally = rallies.getOrNull(ri)
            }
            konvois.add(kv)
        }
        pasukanTambangs.clear()
        for (f in dataTambang) {
            val pt = PasukanTambang(
                kubus[f[1].toInt()],
                tambangs[f[2].toInt()],
                f[3].toLong(),
                f[4].toFloat(), f[5].toFloat()
            )
            pt.status = f[6].toInt()
            pt.saku = f[7].toFloat()
            pasukanTambangs.add(pt)
        }
        proyektils.clear()
        pasukanGugur.clear()
        return true
    }

    // ===== Tambang (v4.8) =====

    /** Rombongan tambang aktif milik [kubu] (maks 1). */
    fun rombonganTambang(kubu: Kubu): PasukanTambang? =
        pasukanTambangs.firstOrNull { it.pemilik === kubu }

    /** Semua rombongan tambang satu kubu (v7.0:
     *  satu kerajaan boleh menambang di sampai
     *  LIMA tempat sekaligus). */
    fun rombonganTambangSemua(
        kubu: Kubu
    ): List<PasukanTambang> =
        pasukanTambangs.filter { it.pemilik === kubu }

    /** Penguasa sebuah tambang (v5.8, aturan
     *  pengguna): HANYA SATU rombongan boleh
     *  menambang di satu tambang — yang pertama
     *  tiba & sedang BEKERJA di sana. Rombongan
     *  lain yang datang harus MEREBUTnya lewat
     *  pertempuran di dalam tambang. */
    fun penguasaTambang(t: Tambang): PasukanTambang? =
        pasukanTambangs.firstOrNull {
            !it.musnah && it.tambang === t &&
                it.status == TAMBANG_KERJA
        }

    /** Tambang sedang diperebutkan? (ada rombongan
     *  musuh yang sama-sama BEKERJA di sana —
     *  selama bertarung tak ada yang menambang.) */
    fun tambangDiperebutkan(t: Tambang): Boolean {
        val diSini = pasukanTambangs.filter {
            !it.musnah && it.tambang === t &&
                it.status == TAMBANG_KERJA
        }
        for (a in diSini) {
            for (b in diSini) {
                if (a !== b &&
                    a.pemilik !== b.pemilik &&
                    !beraliansi(a.pemilik, b.pemilik)
                ) {
                    return true
                }
            }
        }
        return false
    }

    /**
     * Kirim [jumlah] prajurit dari garnisun [kubu]
     * untuk menambang di [tambang]. Maksimal satu
     * rombongan per kubu. False bila kerajaan hancur,
     * garnisun kurang, atau rombongan sudah ada.
     */
    fun kirimTambang(
        kubu: Kubu, tambang: Tambang, jumlah: Long
    ): Boolean {
        val k = kubu.kerajaan
        if (k.hancur || jumlah < 1_000L) return false
        // Maks 5 rombongan per kerajaan (v7.0), dan
        // tak boleh dua rombongan ke tambang yang
        // sama (satu tambang tetap eksklusif).
        if (rombonganTambangSemua(kubu).size >=
            MAKS_ROMBONGAN_TAMBANG
        ) {
            return false
        }
        if (pasukanTambangs.any {
                it.pemilik === kubu &&
                    it.tambang === tambang &&
                    it.status != TAMBANG_PULANG
            }
        ) {
            return false
        }
        // Batas keramaian per tambang (v8.2).
        if (rombonganDiTambang(tambang) >=
            MAKS_ROMBONGAN_PER_TAMBANG
        ) {
            return false
        }
        if (k.garnisun < jumlah) return false
        k.garnisun -= jumlah
        pasukanTambangs.add(
            PasukanTambang(kubu, tambang, jumlah, k.x, k.y)
        )
        kubu.tikTambangTerakhir = tick
        if (kubu.pemain) {
            catatPeristiwa(
                "⛏️ Rombongan tambangmu berangkat ke " +
                    tambang.nama
            )
        }
        return true
    }

    /** Jumlah rombongan yang terikat pada satu
     *  tambang (menuju + bekerja; yang pulang
     *  tidak dihitung). Dasar batas v8.2. */
    fun rombonganDiTambang(t: Tambang): Int =
        pasukanTambangs.count {
            !it.musnah && it.tambang === t &&
                it.status != TAMBANG_PULANG
        }

    /** Kirim tambang pemain; teks gagal atau null. */
    fun pemainKirimTambang(
        indeksTambang: Int, jumlah: Long
    ): String? {
        val t = tambangs.getOrNull(indeksTambang)
            ?: return "Tambang tidak ditemukan"
        val pemain = pemainKubu()
        if (rombonganTambangSemua(pemain).size >=
            MAKS_ROMBONGAN_TAMBANG
        ) {
            return "Rombongan tambangmu sudah " +
                "$MAKS_ROMBONGAN_TAMBANG (maks " +
                "$MAKS_ROMBONGAN_TAMBANG rombongan)"
        }
        if (pasukanTambangs.any {
                it.pemilik === pemain && it.tambang === t &&
                    it.status != TAMBANG_PULANG
            }
        ) {
            return "Rombonganmu sudah menuju / bekerja " +
                "di tambang ini"
        }
        if (rombonganDiTambang(t) >=
            MAKS_ROMBONGAN_PER_TAMBANG
        ) {
            return "Tambang ini sedang ramai " +
                "(sudah $MAKS_ROMBONGAN_PER_TAMBANG " +
                "rombongan) — pilih tambang lain"
        }
        if (pemain.kerajaan.garnisun < jumlah) {
            return "Garnisunmu kurang dari " +
                MesinPerang.formatAngka(jumlah)
        }
        return if (kirimTambang(pemain, t, jumlah)) {
            null
        } else {
            "Tidak bisa mengirim rombongan tambang"
        }
    }

    /** Panggil pulang rombongan: ia berjalan kembali
     *  dengan isi saku saat ini. */
    fun panggilPulangTambang(pt: PasukanTambang) {
        if (pt.status != TAMBANG_PULANG) {
            pt.status = TAMBANG_PULANG
        }
    }

    /** Gerak, hasil & penyerahan rombongan tambang. */
    // ===== GEROMBOLAN BARBAR (v7.2) =====

    /** Kekuatan gerombolan barbar baru: tumbuh
     *  seiring umur permainan (awal ±20 rb,
     *  akhir bisa ±90 rb). */
    private fun kekuatanBarbarBaru(): Long =
        min(
            90_000L,
            18_000L + tick / 300L +
                Random.nextLong(0L, 12_001L)
        )

    /** Posisi acak yang jauh dari semua kastil
     *  & dari Holy. */
    private fun posisiBarbarBaru(): Pair<Float, Float> {
        repeat(12) {
            val x = 500f + Random.nextFloat() *
                (DUNIA - 1000f)
            val y = 500f + Random.nextFloat() *
                (DUNIA - 1000f)
            val jauhKastil = kubus.all {
                hypot(it.kerajaan.x - x, it.kerajaan.y - y) >
                    900f
            }
            val jauhHoly = hypot(
                holyX - x, holyY - y
            ) > 900f
            if (jauhKastil && jauhHoly) return x to y
        }
        return (800f + Random.nextFloat() * 2000f) to
            (800f + Random.nextFloat() * 2000f)
    }

    /** Munculkan satu gerombolan barbar baru. */
    private fun spawnBarbar() {
        val (x, y) = posisiBarbarBaru()
        val kuat = kekuatanBarbarBaru()
        val b = GerombolanBarbar(x, y, kuat, kuat)
        b.targetX = 500f + Random.nextFloat() *
            (DUNIA - 1000f)
        b.targetY = 500f + Random.nextFloat() *
            (DUNIA - 1000f)
        barbarans.add(b)
        tikBarbarTerakhir = tick
    }

    /** Gerak & pemeliharaan gerombolan barbar:
     *  berkeliaran, mengejar pasukan terdekat
     *  dalam ±750, dan muncul pengganti (±20
     *  detik sesudah jumlahnya berkurang). */
    private fun prosesBarbar() {
        if (barbarans.size < JUMLAH_BARBAR &&
            tick - tikBarbarTerakhir > 600L
        ) {
            spawnBarbar()
        }
        for (b in barbarans.toList()) {
            if (b.musnah) {
                barbarans.remove(b)
                continue
            }
            // Pasukan lapangan terdekat (siapa pun).
            var terdekat: PasukanLapangan? = null
            var jarakTerdekat = Float.MAX_VALUE
            for (kubu in kubus) {
                for (p in kubu.semuaPasukan()) {
                    if (p.musnah || p.kolam <= 0L) continue
                    val d = hypot(p.x - b.x, p.y - b.y)
                    if (d < jarakTerdekat) {
                        jarakTerdekat = d
                        terdekat = p
                    }
                }
            }
            val buruan = terdekat
            if (buruan != null && jarakTerdekat < 750f) {
                b.targetX = buruan.x
                b.targetY = buruan.y
            } else if (hypot(
                    b.targetX - b.x, b.targetY - b.y
                ) < 80f
            ) {
                b.targetX = 500f + Random.nextFloat() *
                    (DUNIA - 1000f)
                b.targetY = 500f + Random.nextFloat() *
                    (DUNIA - 1000f)
            }
            val dx = b.targetX - b.x
            val dy = b.targetY - b.y
            val jarak = hypot(dx, dy)
            if (jarak > 4f) {
                val cepat = if (b.bertarung) {
                    KECEPATAN_BARBAR * 0.45f
                } else {
                    KECEPATAN_BARBAR
                }
                val langkahJarak = min(cepat, jarak)
                b.x += dx / jarak * langkahJarak
                b.y += dy / jarak * langkahJarak
                b.arah = atan2(dy, dx)
            }
            b.bertarung = buruan != null &&
                jarakTerdekat <
                JARAK_TEMPUR + 30f
        }
    }

    private fun prosesTambang() {
        // Iterasi SALINAN (fix CME v7.2): tombol
        // panel di utas UI bisa menambah rombongan
        // baru kapan saja; iterasi langsung akan
        // meledak ConcurrentModificationException.
        for (pt in pasukanTambangs.toList()) {
            val rumah = pt.pemilik.kerajaan
            if (pt.musnah || rumah.hancur) {
                pasukanTambangs.remove(pt)
                continue
            }
            when (pt.status) {
                TAMBANG_JALAN -> {
                    val dx = pt.tambang.x - pt.x
                    val dy = pt.tambang.y - pt.y
                    val jarak = hypot(dx, dy)
                    if (jarak < 60f) {
                        pt.status = TAMBANG_KERJA
                        pt.x = pt.tambang.x
                        pt.y = pt.tambang.y
                        // Tambang sudah dikuasai
                        // rombongan LAIN? (v5.8) Yang
                        // baru datang menyerangnya di
                        // dalam tambang — pemenang
                        // yang menguasai tambang.
                        val penguasa =
                            pasukanTambangs.firstOrNull {
                                it !== pt && !it.musnah &&
                                    it.tambang === pt.tambang &&
                                    it.status == TAMBANG_KERJA &&
                                    it.pemilik !== pt.pemilik &&
                                    !beraliansi(
                                        it.pemilik, pt.pemilik
                                    )
                            }
                        if (penguasa != null) {
                            if (pt.pemilik.pemain) {
                                catatPeristiwa(
                                    "⚔️ Rombonganmu tiba " +
                                        "di " + pt.tambang.nama +
                                        " — tambangnya " +
                                        "dikuasai " +
                                        penguasa.pemilik.nama +
                                        "! Pertempuran " +
                                        "memperebutkannya " +
                                        "dimulai!"
                                )
                            } else if (penguasa.pemilik.pemain) {
                                catatPeristiwa(
                                    "⚔️ Rombongan " +
                                        pt.pemilik.nama +
                                        " menyerang " +
                                        "penambangmu di " +
                                        pt.tambang.nama + "!"
                                )
                            }
                        } else if (pt.pemilik.pemain) {
                            catatPeristiwa(
                                "⛏️ Rombonganmu mulai " +
                                    "menambang di " +
                                    pt.tambang.nama
                            )
                        }
                    } else {
                        pt.x += dx / jarak * KECEPATAN_TAMBANG
                        pt.y += dy / jarak * KECEPATAN_TAMBANG
                    }
                }
                TAMBANG_KERJA -> {
                    // Eksklusivitas tambang (v5.8):
                    // hanya PENGUASA tambang yang
                    // menambang, dan selama tambang
                    // diperebutkan (bertarung) tak
                    // ada hasil sama sekali.
                    if (penguasaTambang(pt.tambang) === pt &&
                        !tambangDiperebutkan(pt.tambang)
                    ) {
                        pt.saku += pt.tambang.laju *
                            pt.kolam * (33f / 1000f)
                    }
                    // Saku penuh -> pulang, KECUALI
                    // tambang sedang diperebutkan
                    // (v5.8): pertempuran di dalam
                    // tambang berjalan sampai ada
                    // yang hancur atau dipanggil
                    // pulang pemiliknya — kapasitas
                    // saku menyusut karena korban
                    // tempur, dan tanpa pengecualian
                    // ini pihak yang kalah selalu
                    // kabur duluan sebelum kalah.
                    if (pt.saku >= pt.kapasitas() &&
                        !tambangDiperebutkan(pt.tambang)
                    ) {
                        pt.saku = pt.kapasitas().toFloat()
                        pt.status = TAMBANG_PULANG
                        if (pt.pemilik.pemain) {
                            catatPeristiwa(
                                "🪙 Saku rombongan " +
                                    "tambangmu PENUH — " +
                                    "mereka pulang!"
                            )
                        }
                    }
                }
                else -> {
                    val dx = rumah.x - pt.x
                    val dy = rumah.y - pt.y
                    val jarak = hypot(dx, dy)
                    if (jarak < JARAK_SAMPAI_KONVOI) {
                        val hasil = pt.sakuBulat()
                        // Upeti ketua klan (v7.0):
                        // 5% hasil tambang anggota
                        // mengalir ke kas ketuanya.
                        var upeti = 0L
                        val klanPt = pt.pemilik.klanId
                        if (klanPt != 0 &&
                            !pemimpinKah(pt.pemilik)
                        ) {
                            val ketua = pemimpinKlan(klanPt)
                            if (ketua != null &&
                                !ketua.kerajaan.hancur
                            ) {
                                upeti = hasil * 5L / 100L
                                ketua.emas += upeti
                            }
                        }
                        pt.pemilik.emas += hasil - upeti
                        pt.pemilik.totalHasilTambang += hasil
                        rumah.garnisun += pt.kolam
                        if (pt.pemilik.pemain) {
                            catatPeristiwa(
                                "🪙 Rombongan tambang tiba: " +
                                    "+🪙 " +
                                    MesinPerang.formatAngka(
                                        hasil
                                    ) + " masuk kasmu!"
                            )
                        }
                        pasukanTambangs.remove(pt)
                    } else {
                        pt.x += dx / jarak * KECEPATAN_TAMBANG
                        pt.y += dy / jarak * KECEPATAN_TAMBANG
                    }
                }
            }
        }
    }

    fun emasPemain(): Long = pemainKubu().emas

    fun antreanLatihPemain(
        berkuda: Boolean = false
    ): Long =
        if (berkuda) {
            pemainKubu().kerajaan.antreanLatihKuda
        } else {
            pemainKubu().kerajaan.antreanLatih
        }

    /** Kemajuan latihan semua kerajaan, per tik sim. */
    private fun prosesLatih() {
        for (kubu in kubus) {
            val k = kubu.kerajaan
            if (k.hancur) continue
            if (k.antreanLatih > 0L) {
                k.akumLatih += MesinPerang.LATIH_PER_TICK
                while (k.akumLatih >= 1f &&
                    k.antreanLatih > 0L
                ) {
                    k.akumLatih -= 1f
                    k.antreanLatih--
                    k.garnisun++
                    kubu.totalLatih++
                }
            }
            // Antrean berkuda berjalan sejajar (v5.5).
            if (k.antreanLatihKuda > 0L) {
                k.akumLatihKuda += MesinPerang.LATIH_PER_TICK
                while (k.akumLatihKuda >= 1f &&
                    k.antreanLatihKuda > 0L
                ) {
                    k.akumLatihKuda -= 1f
                    k.antreanLatihKuda--
                    k.garnisunKuda++
                    kubu.totalLatih++
                }
            }
        }
    }

    // ===== KLAN & POWER (v6.0, rombakan pengguna) =====
    //
    // Sistem aliansi lama (berpasangan, maks 3 sekutu)
    // DIGANTI sistem KLAN:
    // - POWER setiap kerajaan = total attack seluruh
    //   pasukannya: infantri x10 + kavaleri x5
    //   (1 infantri attack 10/HP 100; 1 kavaleri
    //   attack 5/HP 70 tapi lebih cepat).
    // - Di menit ke-10 (TIK_ERA_KLAN) ERA KLAN
    //   dimulai: 10 kerajaan ber-POWER tertinggi
    //   masing-masing MENDIRIKAN klan dan menjadi
    //   pemimpinnya; mereka mengundang kerajaan di
    //   bawahnya untuk bergabung (maks 10 kerajaan
    //   per klan). Kerajaan di luar 10 besar HANYA
    //   bisa bergabung bila DIUNDANG.
    // - Sesama anggota klan = sekutu: tidak bisa
    //   saling serang, bisa kirim emas/bantuan,
    //   menumpang bertahan, dan rally bersama.

    /** Nama klan per ID klan (id = indeks pendiri + 1). */
    val namaKlan = mutableMapOf<Int, String>()

    /** Pemimpin tiap klan (v8.0): ID klan ->
     *  indeks kubu pemimpinnya. Dulu kepemimpinan
     *  disimpulkan dari "klanId == indeks+1"
     *  (pendiri) — kini EKSPLISIT agar pemimpin
     *  bisa KELUAR dan menyerahkan tongkatnya
     *  (perintah pengguna: bebas keluar masuk
     *  klan). */
    val pemimpinKlanMap = mutableMapOf<Int, Int>()

    /** Era klan sudah dimulai? (klan sudah dibentuk) */
    var eraKlanDimulai = false
        private set

    /** Peringatan era klan sudah disiarkan? */
    private var peringatanKlan = false

    /** Pengumuman Holy sudah disampaikan (v7.0). */
    /** Pelacak transisi jendela LK (v8.8):
     *  null = belum pernah diperiksa sejak
     *  permainan dimuat (tanpa pengumuman). */
    private var lkTerbukaSebelumnya: Boolean? = null
    private var lkPeringatanSiklus: Long = -1L

    /** EVENT PERDAMAIAN (v8.12): tik
     *  berakhirnya masa damai yang sedang
     *  berjalan (0 = tidak ada event). */
    var tikPerdamaianSampai: Long = 0L

    /** Tik berakhirnya event perdamaian
     *  terakhir (patokan jeda antar event). */
    var tikPerdamaianTerakhir: Long = -1_000_000L

    /** Penanda peringatan ±1 menit sebelum
     *  damai berakhir (per event). */
    private var peringatanDamaiUntuk: Long = -1L

    /** Event PENJARAHAN (v8.18) sedang
     *  berlaku sampai tik ini; 0 = tidak. */
    var tikPenjarahanSampai: Long = 0L

    /** Tik berakhirnya event penjarahan
     *  terakhir (patokan jeda). */
    var tikPenjarahanTerakhir: Long = -1_000_000L

    /** Penanda peringatan ±1 menit
     *  sebelum penjarahan berakhir. */
    private var peringatanJarahUntuk: Long = -1L

    /** Tik putaran KOMPETISI KLAN
     *  berikutnya (v8.19); 0 = belum
     *  dijadwalkan. */
    var tikKompetisiBerikut: Long = 0L

    /** HP Holy saat ini (v7.0). */
    var holyHp: Long = HOLY_HP_MAKS

    /** Indeks kubu pemilik Holy; -1 = belum ada. */
    var holyPemilikIndeks: Int = -1

    /** Posisi Holy: tepat di tengah peta. */
    val holyX: Float = DUNIA / 2f
    val holyY: Float = DUNIA / 2f

    /** Pemilik Holy saat ini (null = netral). */
    fun holyPemilik(): Kubu? =
        kubus.getOrNull(holyPemilikIndeks)

    /** Lost Kingdom sedang bisa diserang?
     *  (v8.8: hanya selama jendela 5 menit
     *  di akhir setiap siklus shield 1 jam;
     *  di luar itu ber-shield & kebal total.) */
    fun holyTerbuka(): Boolean =
        faseLK() >= TIK_LK_SIKLUS - TIK_LK_JENDELA

    /** Fase saat ini dalam siklus shield LK. */
    fun faseLK(): Long = tick % TIK_LK_SIKLUS

    /** Tik sampai jendela serangan berikutnya
     *  dibuka (0 = jendela sedang terbuka). */
    fun tikSisaShieldLK(): Long =
        if (holyTerbuka()) {
            0L
        } else {
            TIK_LK_SIKLUS - TIK_LK_JENDELA -
                faseLK()
        }

    /** Tik sisa jendela serangan yang sedang
     *  berjalan (0 = sedang ber-shield). */
    fun tikSisaJendelaLK(): Long =
        if (!holyTerbuka()) {
            0L
        } else {
            TIK_LK_SIKLUS - faseLK()
        }

    /** Bot layak berangkat ke Lost Kingdom?
     *  (v8.8) Jendela sedang terbuka, ATAU
     *  shield akan turun cukup dekat
     *  sehingga pasukan tiba tak lama
     *  sesudahnya (perintah bertahan selama
     *  perjalanan & menunggu di takhta). */
    private fun layakBerangkatLK(
        p: PasukanLapangan
    ): Boolean {
        if (holyTerbuka()) return true
        val sisa = tikSisaShieldLK()
        if (sisa > 5_454L) return false
        val jarak = hypot(holyX - p.x, holyY - p.y)
        // Tiba paling lambat ±2 menit setelah
        // jendela dibuka masih berguna.
        return sisa + 3_636L >=
            (jarak / 2f).toLong()
    }

    /** Kerajaan ini dilindungi perisai? */
    fun perisaiAktif(kubu: Kubu): Boolean =
        tick < kubu.kerajaan.perisaiSampai

    /** SKILL PERISAI (v8.14, perintah
     *  pengguna): aktifkan perisai 10
     *  menit (TIK_PERISAI) — benteng tak
     *  bisa diserang/dirusak selama itu;
     *  cooldown 1 jam. Aturan lama tetap:
     *  perisai RUNTUH bila pasukan
     *  pemiliknya menyerang pihak lain. */
    fun aktifkanPerisaiSkill(kubu: Kubu): Boolean {
        if (kubu.kerajaan.hancur) return false
        if (perisaiAktif(kubu)) return false
        if (tick < kubu.tikPerisaiSkillSiap) {
            return false
        }
        kubu.kerajaan.perisaiSampai =
            tick + TIK_PERISAI
        kubu.tikPerisaiSkillSiap =
            tick + TIK_CD_SKILL
        // (v8.15, perintah pengguna) Begitu
        // perisai menyala, PENGEPUNG
        // DIBUBARKAN SEKETIKA: rally yang
        // membidik benteng ini bubar &
        // pasukan biasa yang mengepungnya
        // diperintah PULANG ke bentengnya
        // sendiri — tak ada lagi pasukan
        // musuh berdiri diam di gerbang
        // menunggu perisai turun.
        for (r in rallies.toList()) {
            if (r.targetKerajaan === kubu.kerajaan) {
                bubarRally(
                    r, "target berperisai — rally bubar"
                )
            }
        }
        for (kb in kubus) {
            if (kb === kubu) continue
            for (p in kb.semuaPasukan()) {
                if (p.sasaranKerajaan ===
                    kubu.kerajaan
                ) {
                    p.sasaranKerajaan = null
                    p.targetX = kb.kerajaan.x
                    p.targetY = kb.kerajaan.y
                    p.punyaTarget = true
                }
            }
        }
        catatPeristiwa(
            "🛡️ " + kubu.nama +
                " mengaktifkan SKILL PERISAI — " +
                "bentengnya tak bisa diserang " +
                "selama 10 menit!"
        )
        return true
    }

    /** Titik teleport aman: titik kisi
     *  terjauh dari semua benteng lain &
     *  cukup jauh dari Lost Kingdom
     *  (pola yang sama dengan teleport
     *  runtuh v7.0). */
    fun titikTeleportAman(kubu: Kubu):
        Pair<Float, Float> {
        val k = kubu.kerajaan
        var terbaikX = k.x
        var terbaikY = k.y
        var skorTerbaik = -1f
        var gx = 800f
        while (gx <= DUNIA - 800f) {
            var gy = 800f
            while (gy <= DUNIA - 800f) {
                if (hypot(gx - holyX, gy - holyY) >=
                    1_200f
                ) {
                    var skor = Float.MAX_VALUE
                    for (lain in kubus) {
                        if (lain.kerajaan === k) {
                            continue
                        }
                        val d = hypot(
                            gx - lain.kerajaan.x,
                            gy - lain.kerajaan.y
                        )
                        if (d < skor) skor = d
                    }
                    if (skor > skorTerbaik) {
                        skorTerbaik = skor
                        terbaikX = gx
                        terbaikY = gy
                    }
                }
                gy += 700f
            }
            gx += 700f
        }
        return terbaikX to terbaikY
    }

    /** SKILL TELEPORT (v8.14, perintah
     *  pengguna): pindahkan benteng ke
     *  titik lain di peta; cooldown 1
     *  jam. Seperti teleport runtuh
     *  (rally pembidik bubar, pengepung
     *  kehilangan sasaran) tapi TANPA
     *  jarahan & TANPA pemulihan HP. */
    fun teleportSkill(
        kubu: Kubu, x: Float, y: Float
    ): Boolean {
        val k = kubu.kerajaan
        if (k.hancur) return false
        if (tick < kubu.tikTeleportSiap) {
            return false
        }
        val nx = x.coerceIn(200f, DUNIA - 200f)
        val ny = y.coerceIn(200f, DUNIA - 200f)
        for (r in rallies.toList()) {
            if (r.targetKerajaan === k) {
                bubarRally(
                    r, "target teleport — pasukan pulang"
                )
            }
        }
        k.x = nx
        k.y = ny
        k.diserang = false
        for (kb in kubus) {
            for (p in kb.semuaPasukan()) {
                if (p.sasaranKerajaan === k) {
                    p.sasaranKerajaan = null
                }
            }
        }
        kubu.tikTeleportSiap = tick + TIK_CD_SKILL
        catatPeristiwa(
            "🌀 " + kubu.nama +
                " memakai SKILL TELEPORT — " +
                "bentengnya pindah ke tempat " +
                "lain di peta!"
        )
        repeat(14) { tambahPartikel(k.x, k.y) }
        return true
    }

    /** Fase pembangunan awal (v7.0): sebelum era
     *  klan, bot fokus membangun & menambang. */
    val fasePembangunan: Boolean
        get() = tick < TIK_ERA_KLAN

    /** Nomor urut rally terakhir yang dibentuk. */
    private var nomorRallyTerakhir: Int = 0

    /** Antrean undangan klan UNTUK PEMAIN (ID klan). */
    val undanganPemain = mutableListOf<Int>()

    /** Satu permintaan bergabung ke klan
     *  (v8.15): pemohon (indeks kubu) ->
     *  klan tujuan. Menunggu keputusan
     *  PEMIMPIN klan itu (bot memutuskan
     *  di giliran aliansinya; pemimpin
     *  pemain memutuskan lewat panel
     *  klan ✉️). Tidak disimpan di save. */
    data class PermintaanKlan(
        val pemohon: Int,
        val klanId: Int
    )

    val permintaanKlan =
        mutableListOf<PermintaanKlan>()

    /** Undangan tertunda untuk bot: indeks penerima
     *  -> ID klan pengundang. */
    private val undanganBot = mutableMapOf<Int, Int>()

    /** POWER satu kubu (v6.0): total attack seluruh
     *  pasukan yang dimilikinya — pasukan lapangan,
     *  garnisun, rombongan tambang & kontingen tamu;
     *  infantri x10, kavaleri x5. */
    fun powerKubu(kubu: Kubu): Long {
        var inf = 0L
        var kav = 0L
        kubu.pasukan?.let { inf += it.kolam }
        kubu.pasukanKuda?.let { kav += it.kolam }
        inf += kubu.kerajaan.garnisun
        kav += kubu.kerajaan.garnisunKuda
        for (pt in rombonganTambangSemua(kubu)) {
            inf += pt.kolam
        }
        kubu.kontingen?.let {
            if (it.berkuda) kav += it.kolam else inf += it.kolam
        }
        return inf * 10L + kav * 5L
    }

    /** Leaderboard (v6.0): kerajaan yang masih
     *  berdiri, urut POWER tertinggi dulu. */
    fun papanPeringkat(): List<Kubu> =
        kubus.filter { !it.kerajaan.hancur }
            .sortedByDescending { powerKubu(it) }

    /** Peringkat pemain di leaderboard (1 = teratas). */
    fun peringkatPemain(): Int =
        papanPeringkat().indexOf(pemainKubu()) + 1

    /** Dua kubu beraliansi? Sekutu (satu klan)
     *  TIDAK bisa saling serang. */
    fun beraliansi(a: Kubu, b: Kubu): Boolean =
        a !== b && a.klanId != 0 && a.klanId == b.klanId

    /** Sesama anggota klan = daftar sekutu. */
    fun daftarSekutu(kubu: Kubu): List<Kubu> =
        if (kubu.klanId == 0) {
            emptyList()
        } else {
            kubus.filter {
                it !== kubu && it.klanId == kubu.klanId &&
                    !it.kerajaan.hancur
            }
        }

    /** Kekuatan kasar satu kubu: pasukan + garnisun. */
    fun totalKekuatan(kubu: Kubu): Long =
        (kubu.pasukan?.kolam ?: 0L) +
            (kubu.pasukanKuda?.kolam ?: 0L) +
            kubu.kerajaan.garnisun +
            kubu.kerajaan.garnisunKuda

    /** Rata-rata kekuatan total seluruh
     *  kerajaan yang masih berdiri — patokan
     *  membaca situasi peta (v8.9). */
    fun rataRataKekuatan(): Long {
        val hidup = kubus.filter {
            !it.kerajaan.hancur
        }
        if (hidup.isEmpty()) return 0L
        return hidup.sumOf { totalKekuatan(it) } /
            hidup.size
    }

    /** MODE BERKEMBANG (v8.9, perintah
     *  pengguna): kekuatan kerajaan ini jauh
     *  di bawah rata-rata peta — ia harus
     *  fokus TUMBUH (menambang, melatih,
     *  menabung, bertahan), BUKAN berperang.
     *  Bot lemah yang terus menyerang hanya
     *  bunuh diri & tak pernah berkembang;
     *  perang hanya bila sudah percaya diri.
     *  Ambang 55% dari rata-rata adalah
     *  pilihan asisten (bisa ditinjau). */
    fun modeBerkembang(kubu: Kubu): Boolean {
        if (kubu.kerajaan.hancur) return false
        val rata = rataRataKekuatan()
        if (rata <= 0L) return false
        return totalKekuatan(kubu) <
            rata * 55L / 100L
    }

    /** POSTUR STRATEGI (v8.13, perintah
     *  pengguna: bot bermain seperti
     *  manusia berstrategi — bukan reaktif
     *  asal perang sampai miskin & lemah):
     *  tiap bot MEMEGANG satu postur
     *  selama ±4–6 menit sebelum menilai
     *  ulang, seperti pemain yang
     *  berkomitmen pada satu rencana:
     *  kas tipis -> EKONOMI (menambang &
     *  menabung); pasukan di bawah
     *  rata-rata -> TUMBUH (melatih,
     *  membeli, menyembuhkan di rumah);
     *  kuat DAN kaya -> PERANG (barulah
     *  deploy, berburu, rally, kepung —
     *  aturan berpikir dua kali v8.10
     *  tetap berlaku). Mode berkembang
     *  selalu memaksa TUMBUH. Siklusnya
     *  meniru pemain: isi kas -> perang
     *  -> terpukul -> bangun lagi.
     *  Angka2 pilihan asisten. */
    private fun nilaiPostur(kubu: Kubu) {
        val kekuatan = totalKekuatan(kubu)
        val rata = rataRataKekuatan()
        kubu.postur = when {
            modeBerkembang(kubu) -> POSTUR_TUMBUH
            kubu.emas < 40_000L -> POSTUR_EKONOMI
            kekuatan >= rata &&
                kubu.emas >= 80_000L ->
                POSTUR_PERANG
            kekuatan < rata -> POSTUR_TUMBUH
            else -> POSTUR_EKONOMI
        }
        kubu.tikPosturSampai = tick + 7_272L +
            Random.nextLong(0L, 3_636L)
    }

    /** Anggota klan yang masih berdiri. */
    fun anggotaKlan(klanId: Int): List<Kubu> =
        if (klanId == 0) {
            emptyList()
        } else {
            kubus.filter {
                it.klanId == klanId && !it.kerajaan.hancur
            }
        }

    /** Pemimpin klan (pendirinya). */
    fun pemimpinKlan(klanId: Int): Kubu? =
        if (klanId == 0) {
            null
        } else {
            pemimpinKlanMap[klanId]?.let {
                kubus.getOrNull(it)
            }
        }

    /** Total POWER satu klan (semua anggotanya). */
    fun powerKlan(klanId: Int): Long =
        anggotaKlan(klanId).sumOf { powerKubu(it) }

    /** Nama tampil klan; "" bila tak berklan. */
    fun namaKlanDari(klanId: Int): String =
        namaKlan[klanId] ?: ""

    /** Kubu ini pemimpin klan? */
    fun pemimpinKah(kubu: Kubu): Boolean =
        kubu.klanId != 0 &&
            pemimpinKlanMap[kubu.klanId] == kubu.indeks

    /** Hentikan saling incar antara dua kubu yang
     *  baru bersekutu (senjata diturunkan). */
    private fun bersihkanSasaranBersama(a: Kubu, b: Kubu) {
        for ((x, y) in listOf(a to b, b to a)) {
            val p = x.pasukan ?: continue
            if (p.sasaranPasukan?.kubu === y) {
                p.sasaranPasukan = null
            }
            if (p.sasaranKerajaan?.kubu === y) {
                p.sasaranKerajaan = null
            }
            val pk = x.pasukanKuda ?: continue
            if (pk.sasaranPasukan?.kubu === y) {
                pk.sasaranPasukan = null
            }
            if (pk.sasaranKerajaan?.kubu === y) {
                pk.sasaranKerajaan = null
            }
        }
    }

    /** Gabungkan kubu ke klan: senjata melawan semua
     *  anggota diturunkan, undangan tertundanya
     *  dibersihkan. */
    private fun gabungKlan(kubu: Kubu, klanId: Int) {
        val lama = kubu.klanId
        if (lama == klanId) return
        kubu.klanId = klanId
        undanganBot.remove(kubu.indeks)
        if (kubu.pemain) undanganPemain.clear()
        for (anggota in anggotaKlan(klanId)) {
            if (anggota !== kubu) {
                bersihkanSasaranBersama(kubu, anggota)
            }
        }
        catatPeristiwa(
            "🏰 ${kubu.nama} bergabung dengan " +
                namaKlanDari(klanId) + "!"
        )
    }

    /** Minta bergabung ke klan (v8.15,
     *  perintah pengguna): kerajaan tanpa
     *  klan kini harus IJIN ke pemimpin
     *  klan tujuan — tak bisa lagi masuk
     *  seketika seperti v8.0. Satu
     *  permintaan tertunda per kerajaan. */
    fun mintaGabungKlan(
        pemohon: Kubu, klanId: Int
    ): Boolean {
        if (!eraKlanDimulai) return false
        if (pemohon.klanId != 0) return false
        if (pemohon.kerajaan.hancur) return false
        if (klanId !in namaKlan) return false
        if (anggotaKlan(klanId).size >=
            MAKS_ANGGOTA_KLAN
        ) {
            return false
        }
        if (permintaanKlan.any {
                it.pemohon == pemohon.indeks
            }
        ) {
            return false
        }
        permintaanKlan.add(
            PermintaanKlan(pemohon.indeks, klanId)
        )
        return true
    }

    /** Keluarkan anggota dari klan
     *  (v8.15, perintah pengguna): hanya
     *  PEMIMPIN klan yang bisa. Yang
     *  dikeluarkan menjadi tanpa klan —
     *  tanpa sekutu, sangat rawan
     *  diserang. */
    fun tendangDariKlan(
        pemimpin: Kubu, target: Kubu
    ): Boolean {
        val klanId = pemimpin.klanId
        if (klanId == 0) return false
        if (!pemimpinKah(pemimpin)) return false
        if (target.klanId != klanId) return false
        if (target === pemimpin) return false
        target.klanId = 0
        permintaanKlan.removeAll {
            it.pemohon == target.indeks
        }
        catatPeristiwa(
            "👢 " + target.nama +
                " DIKELUARKAN dari " +
                namaKlanDari(klanId) +
                " oleh pemimpinnya — kini " +
                "tanpa klan!"
        )
        return true
    }

    /** Pemimpin BOT memutuskan permintaan
     *  yang masuk ke klannya (v8.15):
     *  terima bila masih ada tempat;
     *  bila penuh & pemohon lebih kuat
     *  dari anggota terlemah, yang
     *  terlemah DITENDANG demi pemohon.
     *  Pemimpin pemain tidak diproses di
     *  sini — pemain memutuskan sendiri
     *  lewat panel klan ✉️. */
    private fun prosesPermintaanKlan(
        pemimpin: Kubu
    ) {
        val klanId = pemimpin.klanId
        if (klanId == 0 || pemimpin.pemain) return
        if (!pemimpinKah(pemimpin)) return
        val masuk = permintaanKlan
            .filter { it.klanId == klanId }
        for (req in masuk) {
            val pemohon =
                kubus.getOrNull(req.pemohon)
                    ?: continue
            if (pemohon.klanId != 0 ||
                pemohon.kerajaan.hancur
            ) {
                permintaanKlan.remove(req)
                continue
            }
            if (anggotaKlan(klanId).size <
                MAKS_ANGGOTA_KLAN
            ) {
                permintaanKlan.remove(req)
                gabungKlan(pemohon, klanId)
            } else {
                val terlemah = anggotaKlan(klanId)
                    .filter { it !== pemimpin }
                    .minByOrNull { powerKubu(it) }
                if (terlemah != null &&
                    powerKubu(pemohon) >
                    powerKubu(terlemah)
                ) {
                    permintaanKlan.remove(req)
                    tendangDariKlan(
                        pemimpin, terlemah
                    )
                    gabungKlan(pemohon, klanId)
                } else {
                    permintaanKlan.remove(req)
                }
            }
        }
    }

    /**
     * Akal bot menerima undangan klan (deterministik,
     * menurut gaya): pada dasarnya terima bila POWER
     * gabungan klan pengundang sekuat/lebih kuat dari
     * powernya sendiri; Barbar lebih angkuh, Bertahan
     * lebih mudah bergabung; kerajaan yang sedang
     * diserang hampir selalu menerima perlindungan.
     */
    private fun botTerimaUndanganKlan(
        penerima: Kubu, klanId: Int
    ): Boolean {
        if (anggotaKlan(klanId).size >= MAKS_ANGGOTA_KLAN) {
            return false
        }
        val a = powerKlan(klanId)
        val b = powerKubu(penerima)
        return when (penerima.gayaMain) {
            GAYA_BARBAR ->
                a * 5L >= b * 6L ||
                    penerima.kerajaan.diserang
            GAYA_BERTAHAN ->
                a * 3L >= b || penerima.kerajaan.diserang
            else ->
                a >= b || penerima.kerajaan.diserang ||
                    a * 2L >= b
        }
    }

    /** Pemimpin klan mengirim undangan ke target. */
    private fun undangKeKlan(
        pemimpin: Kubu, target: Kubu
    ) {
        val klanId = pemimpin.klanId
        if (klanId == 0 || target.klanId != 0) return
        if (anggotaKlan(klanId).size >= MAKS_ANGGOTA_KLAN) {
            return
        }
        if (target.pemain) {
            if (klanId !in undanganPemain) {
                undanganPemain.add(klanId)
                catatPeristiwa(
                    "📩 " + namaKlanDari(klanId) +
                        " mengundangmu bergabung! " +
                        "Buka menu 🛡️ Klan untuk menjawab."
                )
            }
        } else if (target.indeks !in undanganBot) {
            undanganBot[target.indeks] = klanId
        }
    }

    /** Event ERA KLAN (v6.0): di menit ke-10, 10
     *  kerajaan ber-POWER tertinggi mendirikan
     *  klannya masing-masing. Dipanggil berkala
     *  dari langkah inti seperti event lainnya. */
    // ===== MISI / QUEST (v7.2) =====

    /** Nilai penghitung sebuah jenis misi. */
    fun nilaiMisi(kubu: Kubu, jenis: Int): Long =
        when (jenis) {
            MISI_BURU -> kubu.totalMembunuh
            MISI_KEPUNG -> kubu.totalDamageKerajaan
            MISI_TAMBANG -> kubu.totalHasilTambang
            MISI_BARBAR -> kubu.totalBarbarDikalahkan
            MISI_SEMBUH -> kubu.totalDisembuhkan
            MISI_KAYA -> kubu.emas
            else -> kubu.totalLatih
        }

    /** Nama & deskripsi singkat sebuah misi. */
    fun deskripsiMisi(m: MisiAktif): String =
        when (m.jenis) {
            MISI_BURU ->
                "⚔️ Buru " +
                    MesinPerang.formatAngka(m.target) +
                    " prajurit musuh di medan perang"
            MISI_KEPUNG ->
                "🏰 Hancurkan " +
                    MesinPerang.formatAngka(m.target) +
                    " HP benteng musuh (sampai teleport pun boleh)"
            MISI_TAMBANG ->
                "⛏️ Kumpulkan " +
                    MesinPerang.formatAngka(m.target) +
                    " emas dari hasil tambang"
            MISI_BARBAR ->
                "🪓 Kalahkan " + m.target +
                    " gerombolan BARBAR"
            MISI_SEMBUH ->
                "🏥 Sembuhkan " +
                    MesinPerang.formatAngka(m.target) +
                    " prajurit di rumah sakit"
            MISI_KAYA ->
                "💰 Tambah kekayaan kas sebesar " +
                    MesinPerang.formatAngka(m.target) +
                    " emas"
            else ->
                "🎖️ Latih " +
                    MesinPerang.formatAngka(m.target) +
                    " prajurit baru"
        }

    /** Teks hadiah sebuah misi. */
    fun teksHadiahMisi(m: MisiAktif): String =
        if (m.hadiahBuff) {
            "⚡ Buff serang +15% selama ±3 menit"
        } else {
            "🪙 " + MesinPerang.formatAngka(
                m.hadiahEmas
            ) + " emas"
        }

    /** Buat misi acak baru untuk kubu ini.
     *  (v8.15, perintah pengguna: misi &
     *  hadiah diperbanyak — 7 jenis kini,
     *  hadiah emas dinaikkan ±dua kali
     *  supaya bot & pemain rajin
     *  menyelesaikan quest dan tumbuh
     *  lebih cepat.) */
    private fun buatMisi(kubu: Kubu) {
        val jenis = Random.nextInt(7)
        val m = when (jenis) {
            MISI_BURU -> MisiAktif(
                jenis, 30_000L,
                kubu.totalMembunuh, 60_000L, false
            )
            MISI_KEPUNG -> MisiAktif(
                jenis, 120_000L,
                kubu.totalDamageKerajaan, 90_000L, false
            )
            MISI_TAMBANG ->
                if (Random.nextBoolean()) {
                    MisiAktif(
                        jenis, 60_000L,
                        kubu.totalHasilTambang,
                        55_000L, false
                    )
                } else {
                    MisiAktif(
                        jenis, 60_000L,
                        kubu.totalHasilTambang,
                        0L, true
                    )
                }
            MISI_BARBAR -> MisiAktif(
                jenis, 2L,
                kubu.totalBarbarDikalahkan, 70_000L, false
            )
            MISI_SEMBUH -> MisiAktif(
                jenis, 20_000L,
                kubu.totalDisembuhkan, 50_000L, false
            )
            MISI_KAYA -> MisiAktif(
                jenis, 75_000L,
                kubu.emas, 0L, true
            )
            else -> MisiAktif(
                jenis, 40_000L,
                kubu.totalLatih, 0L, true
            )
        }
        kubu.misi = m
        if (kubu.pemain) {
            catatPeristiwa(
                "📜 MISI BARU: " + deskripsiMisi(m) +
                    " — hadiah: " + teksHadiahMisi(m)
            )
        }
    }

    /** Periksa penyelesaian misi semua kubu
     *  (dipanggil per tik kerusakan). Misi yang
     *  selesai memberi hadiah & langsung diganti
     *  misi acak berikutnya. Bot juga menjalankannya. */
    private fun periksaMisi() {
        for (kubu in kubus) {
            val m = kubu.misi
            if (m == null) {
                buatMisi(kubu)
                continue
            }
            val progres = nilaiMisi(kubu, m.jenis) - m.dasar
            if (progres >= m.target) {
                if (m.hadiahBuff) {
                    kubu.buffMisiSampai =
                        tick + TIK_BUFF_MISI
                } else {
                    kubu.emas += m.hadiahEmas
                }
                if (kubu.pemain) {
                    catatPeristiwa(
                        "🎉 MISI SELESAI: " +
                            deskripsiMisi(m) +
                            " — hadiahmu: " +
                            teksHadiahMisi(m) + "!"
                    )
                }
                buatMisi(kubu)
            }
        }
    }

    /** Pembukaan HOLY (v7.0): peringatan ±100
     *  detik sebelum jam pertama berakhir, lalu
     *  pengumuman saat wilayah tengah terbuka. */
    /** Masa perdamaian sedang berlaku? */
    fun perdamaianAktif(): Boolean =
        tick < tikPerdamaianSampai

    /** Sisa masa damai dalam tik. */
    fun tikSisaPerdamaian(): Long =
        max(0L, tikPerdamaianSampai - tick)

    /** Mulai event perdamaian sekarang juga
     *  (dipakai pemicu acak; internal agar
     *  bisa diuji). */
    internal fun mulaiPerdamaian() {
        tikPerdamaianSampai = tick + TIK_DAMAI_LAMA
        catatPeristiwa(
            "🕊️ EVENT PERDAMAIAN! Selama 10 " +
                "menit seluruh kerajaan fokus " +
                "mengumpulkan sumber daya & " +
                "pasukan — tidak ada serangan " +
                "baru. Manfaatkan untuk tumbuh!"
        )
    }

    /** Pemicu & penjaga event perdamaian
     *  (v8.12): peringatan ±1 menit sebelum
     *  berakhir, kabar penutup saat
     *  berakhir, dan lemparan acak per
     *  menit permainan untuk memulai event
     *  berikutnya sesudah jedanya lewat. */
    private fun periksaPerdamaian() {
        if (perdamaianAktif()) {
            if (tikSisaPerdamaian() in 1L..1_818L &&
                peringatanDamaiUntuk !=
                tikPerdamaianSampai
            ) {
                peringatanDamaiUntuk =
                    tikPerdamaianSampai
                catatPeristiwa(
                    "🕊️ Masa perdamaian berakhir " +
                        "±1 menit lagi — " +
                        "bersiaplah, perang " +
                        "kembali sesudahnya."
                )
            }
            return
        }
        if (tikPerdamaianSampai > 0L) {
            // Event baru saja berakhir.
            tikPerdamaianTerakhir =
                tikPerdamaianSampai
            tikPerdamaianSampai = 0L
            catatPeristiwa(
                "🕊️ Event perdamaian BERAKHIR " +
                    "— perang kembali seperti " +
                    "biasa."
            )
            return
        }
        if (tick % 1_818L == 0L &&
            tick - tikPerdamaianTerakhir >
            TIK_DAMAI_JEDA &&
            !penjarahanAktif() &&
            Random.nextFloat() <
            PELUANG_DAMAI_PER_MENIT
        ) {
            mulaiPerdamaian()
        }
    }

    /** Event PENJARAHAN (v8.18, perintah
     *  pengguna) sedang berlaku? Lawan
     *  dari event damai: selama event
     *  ini, MENANG melawan apa pun
     *  diganjar emas — pasukan musuh
     *  yang dimusnahkan, barbar yang
     *  dikalahkan, benteng yang runtuh. */
    fun penjarahanAktif(): Boolean =
        tick < tikPenjarahanSampai

    /** Sisa masa penjarahan dalam tik. */
    fun tikSisaPenjarahan(): Long =
        max(0L, tikPenjarahanSampai - tick)

    /** Mulai event penjarahan sekarang
     *  juga (internal agar bisa diuji). */
    internal fun mulaiPenjarahan() {
        tikPenjarahanSampai = tick + TIK_JARAH_LAMA
        catatPeristiwa(
            "💰 EVENT PENJARAHAN! Selama 10 " +
                "menit, SETIAP kemenangan " +
                "diganjar emas: musnahkan " +
                "pasukan musuh (+10% kekuatan " +
                "awalnya), kalahkan BARBAR " +
                "(hadiah x2), runtuhkan " +
                "benteng (+🪙 15 rb per " +
                "penyerang)! SERBU!"
        )
    }

    /** Pemicu & penjaga event penjarahan:
     *  cermin periksaPerdamaian — acak
     *  per menit sesudah jeda ±20 menit,
     *  tak pernah bertabrakan dengan
     *  event damai. */
    private fun periksaPenjarahan() {
        if (penjarahanAktif()) {
            if (tikSisaPenjarahan() in 1L..1_818L &&
                peringatanJarahUntuk !=
                tikPenjarahanSampai
            ) {
                peringatanJarahUntuk =
                    tikPenjarahanSampai
                catatPeristiwa(
                    "💰 Event penjarahan " +
                        "berakhir ±1 menit " +
                        "lagi — habiskan " +
                        "serangan terakhirmu!"
                )
            }
            return
        }
        if (tikPenjarahanSampai > 0L) {
            tikPenjarahanTerakhir =
                tikPenjarahanSampai
            tikPenjarahanSampai = 0L
            catatPeristiwa(
                "💰 Event penjarahan BERAKHIR " +
                    "— kemenangan kembali " +
                    "tanpa bonus."
            )
            return
        }
        if (tick % 1_818L == 0L &&
            tick - tikPenjarahanTerakhir >
            TIK_JARAH_JEDA &&
            !perdamaianAktif() &&
            Random.nextFloat() <
            PELUANG_JARAH_PER_MENIT
        ) {
            mulaiPenjarahan()
        }
    }

    /** Peringkat klan (v8.19): pasangan
     *  (id klan, power total) untuk klan
     *  yang punya anggota, terkuat di
     *  atas. Seri diputus id terkecil
     *  agar deterministik. */
    fun peringkatKlan(): List<Pair<Int, Long>> =
        namaKlan.keys
            .map { it to powerKlan(it) }
            .filter { anggotaKlan(it.first).isNotEmpty() }
            .sortedWith(
                compareByDescending<Pair<Int, Long>> {
                    it.second
                }.thenBy { it.first }
            )

    /** Posisi 1-based klan di peringkat
     *  kompetisi; 0 = tak berperingkat. */
    fun posisiKlan(klanId: Int): Int {
        val idx = peringkatKlan()
            .indexOfFirst { it.first == klanId }
        return if (idx < 0) 0 else idx + 1
    }

    /** Sisa tik ke putaran kompetisi
     *  klan berikutnya. */
    fun tikSisaKompetisi(): Long =
        if (tikKompetisiBerikut == 0L) {
            TIK_KOMPETISI_INTERVAL
        } else {
            max(0L, tikKompetisiBerikut - tick)
        }

    /** Bayar hadiah KOMPETISI KLAN
     *  (v8.19, perintah pengguna): 3
     *  klan TERKUAT menurut power total
     *  menerima pot emas yang DIBAGI
     *  RATA ke seluruh anggotanya.
     *  Internal agar bisa diuji. */
    internal fun bayarKompetisiKlan() {
        val peringkat = peringkatKlan()
        if (peringkat.isEmpty()) return
        val pot = listOf(
            HADIAH_KLAN_1, HADIAH_KLAN_2,
            HADIAH_KLAN_3
        )
        val sb = StringBuilder(
            "🏆 KOMPETISI KLAN — putaran " +
                "selesai! Tiga klan terkuat " +
                "berbagi hadiah:"
        )
        for ((i, pasangan) in peringkat
            .take(3).withIndex()
        ) {
            val (id, power) = pasangan
            val anggota = anggotaKlan(id)
            if (anggota.isEmpty()) continue
            val bagian = pot[i] / anggota.size
            for (a in anggota) a.emas += bagian
            sb.append(
                "\n#" + (i + 1) + " " +
                    namaKlanDari(id) +
                    " (⚡ " +
                    MesinPerang.formatAngka(power) +
                    ") — " + anggota.size +
                    " anggota masing-masing " +
                    "+🪙 " +
                    MesinPerang.formatAngka(bagian)
            )
        }
        catatPeristiwa(sb.toString())
    }

    /** Penjaga putaran kompetisi klan:
     *  mulai terjadwal sesudah era klan
     *  mulai, lalu tiap 30 menit. */
    private fun periksaKompetisiKlan() {
        if (!eraKlanDimulai) return
        if (tikKompetisiBerikut == 0L) {
            tikKompetisiBerikut =
                tick + TIK_KOMPETISI_INTERVAL
            return
        }
        if (tick >= tikKompetisiBerikut) {
            bayarKompetisiKlan()
            tikKompetisiBerikut =
                tick + TIK_KOMPETISI_INTERVAL
        }
    }

    private fun periksaHoly() {
        val terbuka = holyTerbuka()
        val siklusIni = tick / TIK_LK_SIKLUS
        // Peringatan ±1 menit sebelum shield turun.
        if (!terbuka &&
            tikSisaShieldLK() in 1L..1_818L &&
            lkPeringatanSiklus != siklusIni
        ) {
            lkPeringatanSiklus = siklusIni
            catatPeristiwa(
                "🔔 Shield LOST KINGDOM melemah — " +
                    "takhta bisa diserang ±1 menit " +
                    "lagi, hanya selama 5 menit. " +
                    "Bersiaplah!"
            )
        }
        val sebelum = lkTerbukaSebelumnya
        if (sebelum != null && terbuka && !sebelum) {
            catatPeristiwa(
                "👑 SHIELD LOST KINGDOM TURUN! " +
                    "Takhta Raja bisa diserang " +
                    "selama 5 menit — rebut atau " +
                    "takhta kembali ber-shield!"
            )
        }
        if (sebelum != null && !terbuka && sebelum) {
            // Jendela berakhir: perintah serang
            // Holy milik BOT dibatalkan (mereka
            // kembali bertugas normal); pasukan
            // PEMAIN menaati perintah awalnya &
            // menunggu jendela berikutnya.
            for (kubu in kubus) {
                if (kubu.pemain) continue
                for (p in kubu.semuaPasukan()) {
                    if (p.sasaranHoly) {
                        p.sasaranHoly = false
                        p.punyaTarget = false
                    }
                }
            }
            val pemilik = holyPemilik()
            catatPeristiwa(
                if (pemilik != null) {
                    "🛡️ Shield LOST KINGDOM aktif " +
                        "lagi — " + pemilik.nama +
                        " tetap RAJA KD ini hingga " +
                        "ada yang merebut takhtanya " +
                        "di jendela berikutnya."
                } else {
                    "🛡️ Shield LOST KINGDOM aktif " +
                        "lagi — tak ada raja baru " +
                        "siklus ini. Jendela " +
                        "serangan berikutnya 1 jam " +
                        "lagi."
                }
            )
        }
        lkTerbukaSebelumnya = terbuka
    }

    /** Perintah menyerang Holy untuk satu pasukan
     *  (dipakai pemain lewat panel & AI bot). */
    /** Perintah memburu gerombolan barbar (v7.2). */
    fun perintahSerangBarbar(
        p: PasukanLapangan, b: GerombolanBarbar
    ) {
        p.sasaranBarbar = b
        p.sasaranPasukan = null
        p.sasaranKerajaan = null
        p.sasaranHoly = false
        p.mauMasuk = null
        p.punyaTarget = true
        p.targetX = b.x
        p.targetY = b.y
    }

    /** Perintah pemain menyerang barbar dari
     *  ketukan di peta; mengembalikan pesan error
     *  atau null bila perintah terkirim. */
    fun pemainSerangBarbar(indeks: Int): String? {
        val b = barbarans.getOrNull(indeks)
            ?: return "Gerombolan itu sudah lenyap."
        val pemain = pemainKubu()
        val p = when {
            pemain.pasukan != null &&
                !pemain.pasukan!!.musnah ->
                pemain.pasukan!!
            pemain.pasukanKuda != null &&
                !pemain.pasukanKuda!!.musnah ->
                pemain.pasukanKuda!!
            else -> return "Keluarkan pasukanmu dulu " +
                "untuk memburu barbar."
        }
        perintahSerangBarbar(p, b)
        return null
    }

    fun perintahSerangHoly(p: PasukanLapangan) {
        p.mauMasuk = null
        p.sasaranPasukan = null
        p.sasaranKerajaan = null
        p.sasaranHoly = true
        p.targetX = holyX
        p.targetY = holyY
        p.punyaTarget = true
    }

    /** Pemain memerintahkan pasukannya merebut
     *  Holy; teks gagal atau null. Infantri
     *  didahulukan, kavaleri bila infantri tak
     *  berada di lapangan. */
    /** SKILL PERISAI pemain (v8.14). */
    fun pemainAktifkanPerisai(): String? {
        val pemain = pemainKubu()
        if (perisaiAktif(pemain)) {
            return "Perisaimu masih aktif"
        }
        if (tick < pemain.tikPerisaiSkillSiap) {
            return "Skill perisai masih cooldown"
        }
        aktifkanPerisaiSkill(pemain)
        return null
    }

    /** SKILL TELEPORT pemain (v8.14):
     *  tujuan dipilih pemain dengan
     *  menahan titik di peta. */
    fun pemainTeleport(x: Float, y: Float): String? {
        val pemain = pemainKubu()
        if (tick < pemain.tikTeleportSiap) {
            return "Skill teleport masih cooldown"
        }
        if (hypot(x - holyX, y - holyY) < 400f) {
            return "Terlalu dekat dengan " +
                "Lost Kingdom"
        }
        val terlaluDekat = kubus.any {
            it !== pemain &&
                !it.kerajaan.hancur &&
                hypot(
                    x - it.kerajaan.x,
                    y - it.kerajaan.y
                ) < 300f
        }
        if (terlaluDekat) {
            return "Terlalu dekat dengan " +
                "benteng lain"
        }
        teleportSkill(pemain, x, y)
        return null
    }

    fun pemainSerangHoly(): String? {
        // (v8.8) Memerintah BISA kapan pun:
        // pasukan berjalan ke takhta & menunggu
        // di sana; kerusakan hanya terjadi
        // selama jendela serangan terbuka —
        // selama ber-shield Lost Kingdom
        // kebal total.
        val pemain = pemainKubu()
        if (holyPemilik() === pemain) {
            return "Holy sudah milikmu — pertahankan!"
        }
        val p = pemain.pasukan ?: pemain.pasukanKuda
            ?: return "Kerahkan dulu pasukanmu " +
                "keluar kerajaan"
        perintahSerangHoly(p)
        return null
    }

    private fun periksaEraKlan() {
        if (eraKlanDimulai) return
        if (!peringatanKlan &&
            tick >= TIK_ERA_KLAN - 3_000L
        ) {
            peringatanKlan = true
            catatPeristiwa(
                "📯 Menit ke-10 mendekat — kerajaan-" +
                    "kerajaan terkuat bersiap mendirikan " +
                    "KLAN mereka!"
            )
        }
        if (tick < TIK_ERA_KLAN) return
        eraKlanDimulai = true
        val pendiri = papanPeringkat()
            .take(JUMLAH_PENDIRI_KLAN)
        for (p in pendiri) {
            p.klanId = p.indeks + 1
            pemimpinKlanMap[p.klanId] = p.indeks
            namaKlan[p.klanId] =
                if (p.pemain) {
                    "Klan Pasukanmu"
                } else {
                    "Klan " + p.nama.substringAfterLast(' ')
                }
        }
        catatPeristiwa(
            "👑 ERA KLAN DIMULAI! 10 kerajaan terkuat " +
                "mendirikan klannya — mereka akan " +
                "mengundang kerajaan lain bergabung " +
                "(maks 10 per klan). Cek 🏆 Leaderboard!"
        )
    }

    // ----- API klan untuk pemain -----

    fun pemainBeraliansiDengan(indeks: Int): Boolean =
        beraliansi(pemainKubu(), kubus[indeks])

    /** Pemain menerima undangan klan. Null = berhasil. */
    fun pemainGabungKlan(klanId: Int): String? {
        val pemain = pemainKubu()
        if (pemain.klanId != 0) {
            return "Kamu sudah berklan"
        }
        if (klanId !in undanganPemain) {
            return "Undangan itu sudah tidak berlaku"
        }
        if (anggotaKlan(klanId).size >= MAKS_ANGGOTA_KLAN) {
            undanganPemain.remove(klanId)
            return "Klan itu sudah penuh (maks 10)"
        }
        undanganPemain.remove(klanId)
        gabungKlan(pemain, klanId)
        return null
    }

    /** Pemain menolak undangan klan. */
    fun pemainTolakUndangan(klanId: Int) {
        if (undanganPemain.remove(klanId)) {
            catatPeristiwa(
                "❌ Kau menolak undangan " +
                    namaKlanDari(klanId)
            )
        }
    }

    /** Pemain (pemimpin klan) mengundang bot.
     *  Null = bot bergabung; selain itu teks gagal. */
    fun pemainUndangBot(indeks: Int): String? {
        val pemain = pemainKubu()
        if (!pemimpinKah(pemain)) {
            return "Hanya pemimpin klan yang bisa mengundang"
        }
        val target = kubus.getOrNull(indeks)
            ?: return "Kerajaan tidak ditemukan"
        if (target.kerajaan.hancur) {
            return "Kerajaannya sudah runtuh"
        }
        if (target.klanId != 0) {
            return "Ia sudah berklan"
        }
        if (anggotaKlan(pemain.klanId).size >=
            MAKS_ANGGOTA_KLAN
        ) {
            return "Klanmu sudah penuh (maks 10)"
        }
        if (!botTerimaUndanganKlan(target, pemain.klanId)) {
            return target.nama + " menolak undangan " +
                "klanmu — klanmu belum cukup kuat baginya"
        }
        gabungKlan(target, pemain.klanId)
        return null
    }

    /** Pemain keluar dari klannya (bukan pemimpin).
     *  Null = berhasil. */
    /** Keluar klan (v8.0, BEBAS keluar masuk —
     *  perintah pengguna): siapa pun boleh
     *  keluar kapan pun. Pemimpin yang keluar
     *  menyerahkan kepemimpinan ke anggota
     *  terkuat yang tersisa; klan tanpa anggota
     *  bubar. Mengembalikan kubu pemimpin baru
     *  (atau null). */
    fun keluarKlanUmum(kubu: Kubu): Kubu? {
        val klanId = kubu.klanId
        if (klanId == 0) return null
        val adalahPemimpin = pemimpinKah(kubu)
        kubu.klanId = 0
        if (!adalahPemimpin) return null
        val sisa = anggotaKlan(klanId)
        if (sisa.isEmpty()) {
            namaKlan.remove(klanId)
            pemimpinKlanMap.remove(klanId)
            return null
        }
        val baru = sisa.maxByOrNull { powerKubu(it) }!!
        pemimpinKlanMap[klanId] = baru.indeks
        catatPeristiwa(
            "👑 " + baru.nama + " kini memimpin " +
                namaKlanDari(klanId) + "!"
        )
        return baru
    }

    fun pemainKeluarKlan(): String? {
        val pemain = pemainKubu()
        if (pemain.klanId == 0) return "Kamu tidak berklan"
        val nama = namaKlanDari(pemain.klanId)
        keluarKlanUmum(pemain)
        catatPeristiwa("🚪 Kau keluar dari $nama")
        return null
    }

    /** Pemain bergabung ke klan MANA PUN yang
     *  belum penuh TANPA undangan (v8.0, bebas
     *  keluar masuk). Null = berhasil. */
    /** (v8.15) Pemain MINTA IJIN gabung:
     *  pemimpin klan (bot) memutuskan di
     *  giliran aliansinya — biasanya
     *  diterima bila belum penuh. Null =
     *  permintaan terkirim. */
    fun pemainGabungKlanBebas(klanId: Int): String? {
        val pemain = pemainKubu()
        if (!eraKlanDimulai) return "Era Klan belum dimulai"
        if (pemain.klanId != 0) {
            return "Kamu sudah berklan — keluar dulu"
        }
        if (klanId !in namaKlan) return "Klan itu sudah bubar"
        if (anggotaKlan(klanId).size >= MAKS_ANGGOTA_KLAN) {
            return "Klan itu sudah penuh (maks 10)"
        }
        if (!mintaGabungKlan(pemain, klanId)) {
            return "Kamu sudah punya permintaan " +
                "yang menunggu keputusan"
        }
        return null
    }

    /** Pemimpin pemain MENERIMA pemohon
     *  dari panel klan ✉️ (v8.15). */
    fun pemainTerimaPermintaan(
        indeksPemohon: Int
    ): String? {
        val pemain = pemainKubu()
        if (!pemimpinKah(pemain)) {
            return "Kamu bukan pemimpin klan"
        }
        val req = permintaanKlan.firstOrNull {
            it.pemohon == indeksPemohon &&
                it.klanId == pemain.klanId
        } ?: return "Permintaan itu sudah tidak ada"
        val pemohon = kubus.getOrNull(indeksPemohon)
            ?: return "Kerajaan itu sudah tiada"
        if (anggotaKlan(pemain.klanId).size >=
            MAKS_ANGGOTA_KLAN
        ) {
            return "Klanmu sudah penuh (maks 10)"
        }
        permintaanKlan.remove(req)
        gabungKlan(pemohon, pemain.klanId)
        return null
    }

    /** Pemimpin pemain MENOLAK pemohon
     *  dari panel klan ✉️ (v8.15). */
    fun pemainTolakPermintaan(indeksPemohon: Int) {
        val pemain = pemainKubu()
        permintaanKlan.removeAll {
            it.pemohon == indeksPemohon &&
                it.klanId == pemain.klanId
        }
    }

    /** Pemimpin pemain MENENDANG anggota
     *  dari panel klan (v8.15). */
    fun pemainTendangAnggota(
        indeksTarget: Int
    ): String? {
        val pemain = pemainKubu()
        if (!pemimpinKah(pemain)) {
            return "Kamu bukan pemimpin klan"
        }
        val target = kubus.getOrNull(indeksTarget)
            ?: return "Kerajaan itu sudah tiada"
        if (!tendangDariKlan(pemain, target)) {
            return "Tidak bisa mengeluarkan " +
                "anggota itu"
        }
        return null
    }

    // ----- Konvoi: kirim emas & bantuan -----

    /**
     * Kirim emas antarsekutu lewat konvoi berjalan:
     * dikawal [PENGAWAL_KONVOI] prajurit dari garnisun
     * pengirim (kolam konvoi = HP rombongan). Musuh di
     * jalan bisa menghancurkannya dan merampas emasnya.
     */
    fun kirimEmas(dari: Kubu, ke: Kubu, jumlah: Long): Boolean {
        if (!beraliansi(dari, ke) || ke.kerajaan.hancur ||
            jumlah <= 0L
        ) {
            return false
        }
        // Anti-spam bot (v8.3): jeda + minimum.
        if (!dari.pemain &&
            (jumlah < MIN_KIRIM_EMAS_BOT ||
                tick - dari.tikKonvoiTerakhir <
                JEDA_KONVOI_BOT)
        ) {
            return false
        }
        if (dari.emas < jumlah) return false
        val kDari = dari.kerajaan
        if (kDari.hancur ||
            kDari.garnisun < MIN_GARNISUN_KONVOI
        ) {
            return false
        }
        val pengawal = min(PENGAWAL_KONVOI, kDari.garnisun)
        dari.emas -= jumlah
        kDari.garnisun -= pengawal
        if (!dari.pemain) dari.tikKonvoiTerakhir = tick
        konvois.add(
            UnitKonvoi(
                dari, ke.kerajaan, jumlah, pengawal,
                kDari.x, kDari.y, false
            )
        )
        if (dari.pemain || ke.pemain) {
            catatPeristiwa(
                "🐫 ${dari.nama} mengirim 🪙 " +
                    "${MesinPerang.formatAngka(jumlah)} " +
                    "ke ${ke.nama}"
            )
        }
        return true
    }

    /** Kirim pasukan bantuan dari garnisun ke sekutu. */
    fun kirimBantuan(
        dari: Kubu, ke: Kubu, jumlah: Long
    ): Boolean {
        if (!beraliansi(dari, ke) || ke.kerajaan.hancur ||
            jumlah <= 0L
        ) {
            return false
        }
        // Anti-spam bot (v8.3): jeda + minimum.
        if (!dari.pemain &&
            (jumlah < MIN_KIRIM_BANTUAN_BOT ||
                tick - dari.tikKonvoiTerakhir <
                JEDA_KONVOI_BOT)
        ) {
            return false
        }
        val kDari = dari.kerajaan
        if (kDari.hancur || kDari.garnisun < jumlah) {
            return false
        }
        kDari.garnisun -= jumlah
        if (!dari.pemain) dari.tikKonvoiTerakhir = tick
        konvois.add(
            UnitKonvoi(
                dari, ke.kerajaan, 0L, jumlah,
                kDari.x, kDari.y, true
            )
        )
        if (dari.pemain || ke.pemain) {
            catatPeristiwa(
                "🐫 ${dari.nama} mengirim ⚔️ " +
                    "${MesinPerang.formatAngka(jumlah)} " +
                    "pasukan ke ${ke.nama}"
            )
        }
        return true
    }

    /** Kirim emas pemain; null = terkirim, selain itu
     *  pesan alasan kegagalan untuk ditampilkan. */
    fun pemainKirimEmas(indeks: Int, jumlah: Long): String? {
        val pemain = pemainKubu()
        val tujuan = kubus.getOrNull(indeks)
            ?: return "Kubu tak dikenal"
        if (!beraliansi(pemain, tujuan)) {
            return "Kau belum beraliansi dengannya"
        }
        if (pemain.emas < jumlah) return "Emasmu tak cukup"
        if (pemain.kerajaan.garnisun < MIN_GARNISUN_KONVOI) {
            return "Garnisunmu terlalu sedikit untuk " +
                "mengawal konvoi (min " +
                "$MIN_GARNISUN_KONVOI)"
        }
        return if (kirimEmas(pemain, tujuan, jumlah)) {
            null
        } else {
            "Pengiriman gagal"
        }
    }

    /** Kirim bantuan pemain; null = terkirim. */
    fun pemainKirimBantuan(
        indeks: Int, jumlah: Long
    ): String? {
        val pemain = pemainKubu()
        val tujuan = kubus.getOrNull(indeks)
            ?: return "Kubu tak dikenal"
        if (!beraliansi(pemain, tujuan)) {
            return "Kau belum beraliansi dengannya"
        }
        if (pemain.kerajaan.garnisun < jumlah) {
            return "Garnisunmu tak cukup untuk bantuan itu"
        }
        return if (kirimBantuan(pemain, tujuan, jumlah)) {
            null
        } else {
            "Pengiriman gagal"
        }
    }

    // ===== Rally: serangan gabungan aliansi (v4.3) =====

    /** Rally yang sedang melibatkan kubu ini (sebagai
     *  pembentuk atau penyumbang), bila ada. */
    fun rallyMelibatkan(kubu: Kubu): Rally? =
        rallies.firstOrNull {
            it.pembentuk === kubu ||
                it.kontribusi.containsKey(kubu)
        }

    /** Rally yang sedang menuju kastil ini, bila ada. */
    fun rallyMenujuKerajaan(k: Kerajaan): Rally? =
        rallies.firstOrNull { it.targetKerajaan === k }

    /** Rally yang sedang menuju pasukan kubu ini. */
    fun rallyMenujuPasukan(kubu: Kubu): Rally? =
        rallies.firstOrNull {
            it.targetKubuPasukan === kubu
        }

    /**
     * Konvoi yang berhak tampil berlabel di peta
     * (maks 12): milik/untuk pemain dan rombongan
     * rally didahulukan — dulu hanya 6 slot tanpa
     * prioritas, jadi sebagian konvoi tak berlabel
     * (bug yang dilaporkan pengguna, v4.4).
     */
    fun konvoiUntukLabel(): List<UnitKonvoi> =
        konvois.toList().sortedByDescending {
            (if (it.dari.pemain ||
                it.tujuan.kubu.pemain
            ) {
                2
            } else {
                0
            }) + (if (it.untukRally != null) 1 else 0)
        }.take(12)

    /** Rally yang berhak tampil berlabel (maks 2):
     *  rally yang melibatkan pemain lebih dulu. */
    fun rallyUntukLabel(): List<Rally> {
        val milik = rallyMelibatkan(pemainKubu())
        val lain = rallies.filter { it !== milik }
        return listOfNotNull(milik) +
            lain.take(if (milik != null) 1 else 2)
    }

    /** Rombongan tambang berlabel (maks 4): milik
     *  pemain lebih dulu, lalu isi saku terbesar. */
    fun tambangUntukLabel(): List<PasukanTambang> =
        pasukanTambangs.toList().sortedByDescending {
            (if (it.pemilik.pemain) 1_000_000L else 0L) +
                it.sakuBulat()
        }.take(4)

    internal fun bentukRally(
        pembentuk: Kubu,
        targetKerajaan: Kerajaan?,
        targetKubuPasukan: Kubu?,
        jumlah: Long
    ): Rally? {
        if (pembentuk.kerajaan.hancur) return null
        if (daftarSekutu(pembentuk).isEmpty()) return null
        if (rallyMelibatkan(pembentuk) != null) return null
        val targetKubu = targetKerajaan?.kubu
            ?: targetKubuPasukan ?: return null
        if (targetKubu === pembentuk ||
            beraliansi(pembentuk, targetKubu)
        ) {
            return null
        }
        if (targetKerajaan != null && targetKerajaan.hancur) {
            return null
        }
        if (targetKerajaan != null &&
            perisaiAktif(targetKerajaan.kubu)
        ) {
            return null
        }
        val tp = targetKubuPasukan?.pasukan
        if (targetKubuPasukan != null &&
            (tp == null || tp.musnah)
        ) {
            return null
        }
        if (jumlah < RALLY_MIN ||
            pembentuk.kerajaan.garnisun < jumlah
        ) {
            return null
        }
        pembentuk.kerajaan.garnisun -= jumlah
        val r = Rally(
            pembentuk, targetKerajaan, targetKubuPasukan,
            RALLY_TIK_BENTUK,
            pembentuk.kerajaan.x, pembentuk.kerajaan.y
        )
        r.kontribusi[pembentuk] = jumlah
        r.kolam = jumlah
        r.id = ++nomorRallyTerakhir
        rallies.add(r)
        pembentuk.tikRallyTerakhir = tick
        catatPeristiwa(
            "🚩 ${pembentuk.nama} membentuk RALLY ke " +
                "${r.namaTarget()}! Sekutu boleh gabung " +
                "(3 menit)"
        )
        return r
    }

    /**
     * Bagi emas hasil rally (jarahan tik maupun bagian
     * rampasan runtuhan) ke semua penyumbang menurut
     * besar sumbangan pasukannya (v4.5, aturan
     * pengguna: penyumbang terbanyak menerima bagian
     * terbesar); sisa pembulatan jatuh ke penyumbang
     * terbesar.
     */
    fun bagiEmasRally(r: Rally, jumlah: Long) {
        if (jumlah <= 0L) return
        val total = r.kontribusi.values.sum()
        if (total <= 0L) {
            r.pembentuk.emas += jumlah
            return
        }
        var terbagi = 0L
        var terbesar: Kubu? = null
        var sumbangTerbesar = -1L
        for ((penyumbang, sumb) in r.kontribusi) {
            val bagian = jumlah * sumb / total
            if (bagian > 0L) penyumbang.emas += bagian
            terbagi += bagian
            if (sumb > sumbangTerbesar) {
                sumbangTerbesar = sumb
                terbesar = penyumbang
            }
        }
        val sisa = jumlah - terbagi
        if (sisa > 0L) {
            (terbesar ?: r.pembentuk).emas += sisa
        }
    }

    internal fun gabungRally(
        kubu: Kubu, r: Rally, jumlah: Long
    ): Boolean {
        // (v8.11) Gabung DIPERBOLEHKAN walau
        // rally sudah berangkat: rombongan
        // sumbangannya akan MENGEJAR rally
        // itu & melebur di jalan (lihat
        // gerakkanKonvoi). Dulu ditolak.
        if (!rallies.contains(r)) return false
        if (kubu === r.pembentuk) return false
        if (!beraliansi(kubu, r.pembentuk)) return false
        if (rallyMelibatkan(kubu) != null) return false
        if (jumlah < RALLY_MIN ||
            kubu.kerajaan.garnisun < jumlah
        ) {
            return false
        }
        kubu.kerajaan.garnisun -= jumlah
        r.kontribusi[kubu] = jumlah
        val kv = UnitKonvoi(
            kubu, r.pembentuk.kerajaan, 0L, jumlah,
            kubu.kerajaan.x, kubu.kerajaan.y, true
        )
        kv.untukRally = r
        konvois.add(kv)
        catatPeristiwa(
            "🚩 ${kubu.nama} gabung rally " +
                "${r.pembentuk.nama} (" +
                MesinPerang.formatAngka(jumlah) + ")"
        )
        return true
    }

    /** Bubarkan rally: sisa pasukan gabungan pulang ke
     *  para penyumbang secara proporsional (sebagai
     *  konvoi dari posisi rally), dan rombongan
     *  pengumpul yang masih di jalan berbalik pulang. */
    private fun bubarRally(r: Rally, sebab: String) {
        rallies.remove(r)
        for (kv in konvois.toList()) {
            if (kv.untukRally === r) {
                kv.untukRally = null
                kv.tujuan = kv.dari.kerajaan
                // (v8.11) Sumbangan ini tak
                // pernah masuk kolam (masih di
                // jalan & kini pulang utuh) —
                // cabut catatannya SEBELUM sisa
                // kolam dibagi, supaya ia tak
                // menerima bagian ganda
                // (prinsip fix v8.5).
                r.kontribusi.remove(kv.dari)
            }
        }
        if (r.kolam > 0L && r.kontribusi.isNotEmpty()) {
            val total = r.kontribusi.values.sum()
            var terkirim = 0L
            val urutan = r.kontribusi.entries.toList()
            for ((i, e) in urutan.withIndex()) {
                val bagian = if (i == urutan.lastIndex) {
                    r.kolam - terkirim
                } else {
                    r.kolam * e.value / total
                }
                terkirim += bagian
                if (bagian <= 0L) continue
                val pulangKe = e.key
                if (!r.meluncur && pulangKe === r.pembentuk) {
                    pulangKe.kerajaan.garnisun += bagian
                } else if (!pulangKe.kerajaan.hancur) {
                    konvois.add(
                        UnitKonvoi(
                            r.pembentuk, pulangKe.kerajaan,
                            0L, bagian, r.x, r.y, true
                        )
                    )
                }
            }
        }
        catatPeristiwa("🚩 Rally ${r.pembentuk.nama}: $sebab")
    }

    private fun luncurkanRally(r: Rally) {
        if (r.kolam <= 0L) {
            bubarRally(r, "batal — tak ada pasukan terkumpul")
            return
        }
        r.meluncur = true
        val k = r.pembentuk.kerajaan
        val tx = r.targetKerajaan?.x
            ?: ((r.targetKubuPasukan?.pasukan
                ?: r.targetKubuPasukan?.pasukanKuda)?.x
                ?: k.x)
        val ty = r.targetKerajaan?.y
            ?: ((r.targetKubuPasukan?.pasukan
                ?: r.targetKubuPasukan?.pasukanKuda)?.y
                ?: k.y)
        val sudut = atan2(ty - k.y, tx - k.x)
        r.x = (k.x + cos(sudut) * 230f)
            .coerceIn(100f, DUNIA - 100f)
        r.y = (k.y + sin(sudut) * 230f)
            .coerceIn(100f, DUNIA - 100f)
        catatPeristiwa(
            "🚩 RALLY ${r.pembentuk.nama} BERANGKAT! " +
                MesinPerang.formatAngka(r.kolam) +
                " prajurit menuju ${r.namaTarget()}"
        )
    }

    /** Gerak, hitung mundur & pembubaran rally, per tik. */
    private fun prosesRally() {
        for (r in rallies.toList()) {
            if (r.bertarungSisa > 0) r.bertarungSisa--
            if (r.pembentuk.kerajaan.hancur) {
                bubarRally(r, "gagal — kastil pembentuk runtuh")
                continue
            }
            val tk = r.targetKerajaan
            val tp = r.targetKubuPasukan
            if (tk != null && tk.hancur) {
                bubarRally(r, "target runtuh — pasukan pulang")
                continue
            }
            if (tp != null &&
                (tp.pasukan == null || tp.pasukan!!.musnah)
            ) {
                bubarRally(
                    r, "pasukan target musnah — pasukan pulang"
                )
                continue
            }
            if (!r.meluncur) {
                r.tikSisa--
                if (r.tikSisa <= 0) luncurkanRally(r)
                continue
            }
            // Bergerak menuju target; berhenti di jarak
            // serang, sisanya diselesaikan bagian damage.
            val tx = tk?.x ?: (tp!!.pasukan!!.x)
            val ty = tk?.y ?: (tp!!.pasukan!!.y)
            val dx = tx - r.x
            val dy = ty - r.y
            val jarak = hypot(dx, dy)
            val jarakBerhenti = if (tk != null) {
                JANGKAUAN_KERAJAAN - 24f
            } else {
                // Mengikuti ukuran formasi kedua pihak
                // (v4.4.1): rally yang menyusut berhenti
                // lebih dekat ke pasukan target.
                val depanTarget = tp?.pasukan
                    ?.let { jangkauanDepan(it) } ?: 0f
                min(
                    JARAK_TEMPUR * 0.9f,
                    r.jangkauanDepan() + depanTarget + 26f
                )
            }
            r.bergerak = false
            if (jarak > jarakBerhenti && jarak > 0.01f) {
                r.arah = atan2(dy, dx)
                r.bergerak = true
                r.x += dx / jarak *
                    min(KECEPATAN_RALLY, jarak - jarakBerhenti)
                r.y += dy / jarak *
                    min(KECEPATAN_RALLY, jarak - jarakBerhenti)
                if (tick % 10L == 0L) tambahPartikel(r.x, r.y)
            }
            if (tk != null && jarak < JANGKAUAN_KERAJAAN) {
                tk.diserang = true
            }
        }
    }

    /** Bentuk rally pemain ke KASTIL kubu indeks;
     *  null = berhasil, selain itu pesan alasan. */
    fun pemainBentukRallyKeKerajaan(
        indeks: Int, jumlah: Long
    ): String? {
        val pemain = pemainKubu()
        val target = kubus.getOrNull(indeks)
            ?: return "Kubu tak dikenal"
        if (target.kerajaan.hancur) return "Sudah runtuh"
        if (beraliansi(pemain, target)) {
            return "Dia sekutumu — rally hanya untuk musuh"
        }
        if (daftarSekutu(pemain).isEmpty()) {
            return "Kau butuh minimal 1 sekutu untuk rally"
        }
        if (rallyMelibatkan(pemain) != null) {
            return "Kau sedang terlibat rally lain"
        }
        if (pemain.kerajaan.garnisun < jumlah) {
            return "Garnisunmu tak cukup"
        }
        return if (
            bentukRally(pemain, target.kerajaan, null, jumlah)
            != null
        ) {
            null
        } else {
            "Rally gagal dibentuk"
        }
    }

    /** Bentuk rally pemain ke PASUKAN kubu indeks. */
    fun pemainBentukRallyKePasukan(
        indeks: Int, jumlah: Long
    ): String? {
        val pemain = pemainKubu()
        val target = kubus.getOrNull(indeks)
            ?: return "Kubu tak dikenal"
        if (target.pasukan == null) {
            return "Pasukan mereka tak ada di lapangan"
        }
        if (beraliansi(pemain, target)) {
            return "Dia sekutumu — rally hanya untuk musuh"
        }
        if (daftarSekutu(pemain).isEmpty()) {
            return "Kau butuh minimal 1 sekutu untuk rally"
        }
        if (rallyMelibatkan(pemain) != null) {
            return "Kau sedang terlibat rally lain"
        }
        if (pemain.kerajaan.garnisun < jumlah) {
            return "Garnisunmu tak cukup"
        }
        return if (
            bentukRally(pemain, null, target, jumlah) != null
        ) {
            null
        } else {
            "Rally gagal dibentuk"
        }
    }

    /** Bolehkan pasukan kubu ini melebur ke
     *  rally r yang SEDANG BERJALAN (v8.7,
     *  perintah pengguna)? Syarat: rally
     *  sekutu (atau rally sendiri), dan kubu
     *  tidak sedang terikat rally lain. */
    fun bisaGabungRallyBerjalan(
        kubu: Kubu, r: Rally
    ): Boolean {
        if (!r.meluncur || !rallies.contains(r)) {
            return false
        }
        if (kubu !== r.pembentuk &&
            !beraliansi(kubu, r.pembentuk)
        ) {
            return false
        }
        val terlibat = rallyMelibatkan(kubu)
        return terlibat == null || terlibat === r
    }

    /** Leburkan SATU pasukan lapangan ke
     *  rally sekutu terdekat yang sedang
     *  berjalan (v8.7): seluruh pasukan
     *  masuk kolam rally & tercatat sebagai
     *  sumbangan pemiliknya (sisa selamat
     *  kembali proporsional saat rally
     *  bubar, seperti sumbangan biasa). */
    fun gabungRallyBerjalan(
        p: PasukanLapangan
    ): Boolean {
        val r = rallies
            .filter {
                it.meluncur &&
                    bisaGabungRallyBerjalan(
                        p.kubu, it
                    )
            }
            .minByOrNull {
                hypot(it.x - p.x, it.y - p.y)
            }
            ?: return false
        if (hypot(r.x - p.x, r.y - p.y) >
            JARAK_GABUNG_RALLY
        ) {
            return false
        }
        return leburKeRally(p, r)
    }

    /** Inti peleburan pasukan ke rally. */
    private fun leburKeRally(
        p: PasukanLapangan, r: Rally
    ): Boolean {
        if (p.musnah || p.kolam <= 0L) return false
        val kubu = p.kubu
        val jumlah = p.kolam
        r.kolam += jumlah
        r.kontribusi[kubu] =
            (r.kontribusi[kubu] ?: 0L) + jumlah
        if (p.berkuda) {
            if (kubu.pasukanKuda === p) {
                kubu.pasukanKuda = null
            }
        } else {
            if (kubu.pasukan === p) {
                kubu.pasukan = null
            }
        }
        p.kolam = 0L
        p.musnah = true
        catatPeristiwa(
            "🚩 Pasukan " + kubu.nama +
                " melebur ke rally " +
                r.pembentuk.nama + " (" +
                MesinPerang.formatAngka(jumlah) +
                " prajurit)"
        )
        return true
    }

    /** Rally sekutu yang sedang berjalan &
     *  cukup dekat untuk digabungi salah
     *  satu pasukan pemain (v8.7) — dasar
     *  bar melayang "Gabung" di layar. */
    fun rallyBerjalanDekatPemain(): Rally? {
        val pemain = pemainKubu()
        return rallies
            .filter {
                it.meluncur &&
                    bisaGabungRallyBerjalan(
                        pemain, it
                    )
            }
            .filter { r ->
                pemain.semuaPasukan().any { p ->
                    !p.musnah && p.kolam > 0L &&
                        hypot(p.x - r.x, p.y - r.y) <=
                        JARAK_GABUNG_RALLY
                }
            }
            .minByOrNull { r ->
                pemain.semuaPasukan()
                    .minOf {
                        hypot(it.x - r.x, it.y - r.y)
                    }
            }
    }

    /** Pemain menekan "Gabung" (v8.7):
     *  leburkan SEMUA pasukan pemain yang
     *  cukup dekat ke rally sekutu berjalan
     *  terdekat; null = berhasil. */
    fun pemainGabungRallyBerjalan(): String? =
        synchronized(kunci) {
            val pemain = pemainKubu()
            val r = rallyBerjalanDekatPemain()
                ?: return@synchronized "Tidak ada " +
                    "rally sekutu berjalan di " +
                    "dekat pasukanmu"
            var melebur = 0
            for (p in pemain.semuaPasukan()) {
                if (!p.musnah && p.kolam > 0L &&
                    hypot(p.x - r.x, p.y - r.y) <=
                    JARAK_GABUNG_RALLY &&
                    leburKeRally(p, r)
                ) {
                    melebur++
                }
            }
            if (melebur == 0) {
                "Pasukanmu belum cukup dekat"
            } else {
                null
            }
        }

    /** Pemain gabung rally yang sedang dibentuk sekutu;
     *  null = berhasil. */
    fun pemainGabungRally(
        r: Rally, jumlah: Long
    ): String? = synchronized(kunci) {
        // Disinkronkan (v8.5): dipanggil dari
        // benang UI sementara langkah() berjalan
        // di benang GL — tanpa kunci, daftar
        // konvoi & peta kontribusi bisa rusak.
        val pemain = pemainKubu()
        if (pemain.kerajaan.garnisun < jumlah) {
            return "Garnisunmu tak cukup"
        }
        if (gabungRally(pemain, r, jumlah)) {
            null
        } else {
            "Tidak bisa gabung rally itu"
        }
    }

    /**
     * Pasukan lapangan MENETAP di kerajaan sekutu sebagai
     * kontingen tamu (v4.1, ala bantuan RoK): TIDAK
     * melebur ke garnisun tuan rumah — ia tetap milik
     * pengirimnya, ikut bertarung & berkurang saat
     * kerajaan itu diserang, dan bisa ditarik pulang
     * dengan sisa selamatnya.
     */
    private fun masukKerajaanSekutu(kubu: Kubu, tuan: Kubu) {
        kubu.pasukan?.let {
            masukKerajaanSekutuPasukan(it, tuan)
        }
    }

    /** Satu pasukan (jenis apa pun) menetap di
     *  kerajaan sekutu sebagai kontingen tamu —
     *  jenisnya diingat agar saat ditarik ia keluar
     *  lagi sebagai jenis yang sama (v5.5). */
    private fun masukKerajaanSekutuPasukan(
        p: PasukanLapangan, tuan: Kubu
    ) {
        val kubu = p.kubu
        if (kubu.kontingen != null) return
        val g = KontingenTamu(
            kubu, tuan.kerajaan, p.kolam, p.berkuda
        )
        tuan.kerajaan.tamu.add(g)
        kubu.kontingen = g
        if (p.berkuda) {
            if (kubu.pasukanKuda === p) {
                kubu.pasukanKuda = null
            }
        } else if (kubu.pasukan === p) {
            kubu.pasukan = null
        }
        catatPeristiwa(
            "🤝 ${kubu.nama} menetap membantu kerajaan " +
                tuan.nama
        )
    }

    /** Tarik pulang kontingen yang menetap di sekutu:
     *  sisa selamatnya keluar lagi sebagai pasukan
     *  lapangan di sisi kerajaan tempat ia menetap. */
    private fun keluarDariKerajaanSekutu(kubu: Kubu): Boolean {
        val g = kubu.kontingen ?: return false
        val slotKosong = if (g.berkuda) {
            kubu.pasukanKuda == null
        } else {
            kubu.pasukan == null
        }
        if (g.kolam > 0L && !slotKosong) return false
        g.tuanRumah.tamu.remove(g)
        kubu.kontingen = null
        if (g.kolam > 0L) {
            deployDi(kubu, g.kolam, g.tuanRumah, g.berkuda)
            catatPeristiwa(
                "↩️ ${kubu.nama} menarik pasukannya dari " +
                    g.tuanRumah.kubu.nama
            )
        }
        return true
    }

    fun kontingenPemain(): KontingenTamu? =
        pemainKubu().kontingen

    fun perintahTarikKontingenPemain(): Boolean =
        keluarDariKerajaanSekutu(pemainKubu())

    /** Kekuatan pertahanan total sebuah kerajaan:
     *  garnisun + semua kontingen tamu + senjata bawaan. */
    fun poolPertahananTotal(k: Kerajaan): Long =
        k.garnisun + k.garnisunKuda +
            k.tamuTotal() + senjataKerajaan(k.kubu)

    /** Sekutu terdekat yang kerajaannya dalam jangkauan
     *  masuk pasukan pemain, bila ada. */
    fun sekutuTerdekatPemain(): Kubu? {
        val pemain = pemainKubu()
        val p = pemain.pasukan ?: return null
        return sekutuTerdekatUntuk(pemain, p)
    }

    /** Sekutu terdekat dalam jangkauan masuk SATU
     *  pasukan tertentu (v5.5). */
    private fun sekutuTerdekatUntuk(
        kubu: Kubu, p: PasukanLapangan
    ): Kubu? {
        if (p.musnah) return null
        return daftarSekutu(kubu)
            .filter { !it.kerajaan.hancur }
            .minByOrNull {
                hypot(it.kerajaan.x - p.x, it.kerajaan.y - p.y)
            }
            ?.takeIf {
                hypot(it.kerajaan.x - p.x, it.kerajaan.y - p.y) <
                    JARAK_MASUK
            }
    }

    fun pemainBisaMasukSekutu(): Boolean {
        val pemain = pemainKubu()
        return pemain.semuaPasukan().any {
            sekutuTerdekatUntuk(pemain, it) != null
        }
    }

    fun perintahMasukSekutuPemain(): Boolean {
        val pemain = pemainKubu()
        // Pasukan mana pun yang sudah di jangkauan
        // sekutu langsung menetap di sana (v5.5).
        for (p in pemain.semuaPasukan()) {
            val tuan = sekutuTerdekatUntuk(pemain, p)
            if (tuan != null) {
                masukKerajaanSekutuPasukan(p, tuan)
                return true
            }
        }
        // Belum dekat: pasukan terdekat baris masuk
        // ke sekutu terdekatnya.
        var terbaik: PasukanLapangan? = null
        var sekutuTerbaik: Kubu? = null
        var jarakTerbaik = Float.MAX_VALUE
        for (p in pemain.semuaPasukan()) {
            val sekutu = daftarSekutu(pemain)
                .filter { !it.kerajaan.hancur }
                .minByOrNull {
                    hypot(
                        it.kerajaan.x - p.x,
                        it.kerajaan.y - p.y
                    )
                } ?: continue
            val d = hypot(
                sekutu.kerajaan.x - p.x,
                sekutu.kerajaan.y - p.y
            )
            if (d < jarakTerbaik) {
                jarakTerbaik = d
                terbaik = p
                sekutuTerbaik = sekutu
            }
        }
        val p = terbaik ?: return false
        val sekutu = sekutuTerbaik ?: return false
        p.mauMasuk = sekutu.kerajaan
        p.sasaranPasukan = null
        p.sasaranKerajaan = null
        p.targetX = sekutu.kerajaan.x
        p.targetY = sekutu.kerajaan.y
        p.punyaTarget = true
        return true
    }

    /** Pasukan yang tiba di kerajaan tujuannya dengan
     *  perintah BARIS MASUK langsung masuk (v4.2). */
    private fun prosesPerintahMasuk() {
        for (kubu in kubus) {
            for (p in kubu.semuaPasukan()) {
                val mm = p.mauMasuk ?: continue
                if (mm.hancur) {
                    p.mauMasuk = null
                    continue
                }
                if (hypot(p.x - mm.x, p.y - mm.y) <
                    JARAK_MASUK
                ) {
                    p.mauMasuk = null
                    if (mm.kubu === kubu) {
                        masukKerajaanPasukan(p)
                    } else if (beraliansi(kubu, mm.kubu)) {
                        masukKerajaanSekutuPasukan(p, mm.kubu)
                    }
                }
            }
        }
    }

    /** Gerak & penyerahan konvoi, per tik sim. */
    private fun gerakkanKonvoi() {
        // Iterasi SALINAN (fix CME v7.2, pola sama
        // seperti prosesTambang).
        for (kv in konvois.toList()) {
            if (kv.musnah || kv.tujuan.hancur) {
                konvois.remove(kv)
                continue
            }
            // KONVOI RALLY (v8.11, perintah
            // pengguna): rombongan sumbangan
            // rally tidak lagi pasrah terlambat.
            // (a) Rally-nya SUDAH BERANGKAT ->
            // rombongan MENGEJAR posisi rally
            // yang sedang jalan & melebur
            // masuk begitu menyusul, sampai
            // rally itu bubar. (b) Rally-nya
            // sudah bubar -> rombongan pulang
            // (semantik v8.5, kini langsung).
            val rKejar = kv.untukRally
            if (rKejar != null) {
                if (!rallies.contains(rKejar)) {
                    rKejar.kontribusi.remove(kv.dari)
                    kv.untukRally = null
                    kv.tujuan = kv.dari.kerajaan
                    if (kv.dari.pemain) {
                        catatPeristiwa(
                            "🚩 Rombonganmu terlambat " +
                                "— rally sudah bubar; " +
                                "pasukannya pulang"
                        )
                    }
                } else if (rKejar.meluncur) {
                    val dxR = rKejar.x - kv.x
                    val dyR = rKejar.y - kv.y
                    val jarakR = hypot(dxR, dyR)
                    if (jarakR < JARAK_GABUNG_RALLY) {
                        rKejar.kolam += kv.kolam
                        if (kv.dari.pemain ||
                            rKejar.pembentuk.pemain
                        ) {
                            catatPeristiwa(
                                "🚩 Pasukan " +
                                    kv.dari.nama +
                                    " menyusul & " +
                                    "melebur ke rally " +
                                    "yang sedang jalan " +
                                    "(kolam " +
                                    MesinPerang
                                        .formatAngka(
                                            rKejar.kolam
                                        ) + ")"
                            )
                        }
                        konvois.remove(kv)
                    } else if (jarakR > 0.01f) {
                        // Lantai kecepatan kejar
                        // (v8.11): pengali jarak
                        // saja menyisakan selisih
                        // tipis saat sudah dekat
                        // (2,8 vs rally 2,6) —
                        // susulan bisa ribuan tik.
                        // Pengejar selalu minimal
                        // 1,8x kecepatan rally,
                        // jadi ia PASTI menyusul.
                        val cepatR = max(
                            KECEPATAN_KONVOI *
                                (1f + jarakR / 1800f)
                                    .coerceAtMost(6f),
                            KECEPATAN_RALLY * 1.8f
                        )
                        kv.x += dxR / jarakR * cepatR
                        kv.y += dyR / jarakR * cepatR
                    }
                    continue
                }
            }
            val tujuan = kv.tujuan
            val dx = tujuan.x - kv.x
            val dy = tujuan.y - kv.y
            val jarak = hypot(dx, dy)
            if (jarak < JARAK_SAMPAI_KONVOI) {
                val r = kv.untukRally
                if (r != null &&
                    !(rallies.contains(r) &&
                        !r.meluncur)
                ) {
                    // FIX v8.5 (laporan pengguna:
                    // pasukan lenyap sesudah gabung
                    // rally): rally SUDAH berangkat
                    // atau sudah bubar sebelum
                    // rombongan sumbangan tiba —
                    // dulu pasukan itu DIBERIKAN ke
                    // garnisun pembentuk. Kini
                    // rombongan PULANG ke kastil
                    // pengirim & catatan
                    // sumbangannya dicabut (ia tak
                    // pernah masuk kolam rally).
                    if (rallies.contains(r)) {
                        r.kontribusi.remove(kv.dari)
                    }
                    kv.untukRally = null
                    kv.tujuan = kv.dari.kerajaan
                    if (kv.dari.pemain ||
                        r.pembentuk.pemain
                    ) {
                        catatPeristiwa(
                            "🚩 Rombongan " +
                                kv.dari.nama +
                                " terlambat — rally " +
                                "sudah berangkat; " +
                                "pasukannya pulang"
                        )
                    }
                    continue
                }
                if (r != null && rallies.contains(r) &&
                    !r.meluncur
                ) {
                    // Rombongan pengumpul rally: pasukannya
                    // masuk kolam rally, BUKAN garnisun.
                    r.kolam += kv.kolam
                    if (kv.dari.pemain || r.pembentuk.pemain) {
                        catatPeristiwa(
                            "🚩 Pasukan ${kv.dari.nama} tiba " +
                                "untuk rally (terkumpul " +
                                MesinPerang.formatAngka(
                                    r.kolam
                                ) + ")"
                        )
                    }
                    konvois.remove(kv)
                    continue
                }
                tujuan.kubu.emas += kv.muatanEmas
                tujuan.garnisun += kv.kolam
                if (kv.dari.pemain || tujuan.kubu.pemain) {
                    catatPeristiwa(
                        if (kv.muatanEmas > 0L) {
                            "🪙 Kiriman ${kv.dari.nama} tiba " +
                                "di ${tujuan.kubu.nama}"
                        } else {
                            "⚔️ Bantuan ${kv.dari.nama} tiba " +
                                "di ${tujuan.kubu.nama}"
                        }
                    )
                }
                konvois.remove(kv)
                continue
            }
            // Kecepatan (v8.11): rombongan
            // sumbangan RALLY melaju menurut
            // jarak — makin jauh makin cepat
            // (pengali 1x dekat..6x jauh,
            // pilihan asisten) supaya sampai
            // sebelum/selama rally berjalan;
            // konvoi bantuan & emas biasa
            // tetap 2,2/tik.
            val cepat = if (kv.untukRally != null) {
                KECEPATAN_KONVOI *
                    (1f + jarak / 1800f)
                        .coerceAtMost(6f)
            } else {
                KECEPATAN_KONVOI
            }
            kv.x += dx / jarak * cepat
            kv.y += dy / jarak * cepat
        }
    }

    /** Kabar sekali per episode: sekutu pemain diserang. */
    private fun kabariSekutuDiserang() {
        val pemain = pemainKubu()
        for (kubu in kubus) {
            val k = kubu.kerajaan
            if (kubu === pemain || !beraliansi(pemain, kubu)) {
                k.waspadaTerkirim = false
                continue
            }
            if (k.diserang && !k.waspadaTerkirim) {
                k.waspadaTerkirim = true
                catatPeristiwa(
                    "⚠️ Kerajaan sekutu ${kubu.nama} DISERANG!"
                )
            } else if (!k.diserang) {
                k.waspadaTerkirim = false
            }
        }
    }

    /**
     * Siapa melawan siapa: pasukan → daftar sasaran
     * (PasukanLapangan dan/atau Kerajaan musuh). Sekalian
     * menandai kerajaan yang sedang diserang.
     */
    /** Pengali SERANG buff Holy (v7.0): pemilik
     *  Holy menyerang 20% lebih keras. */
    private fun multBuffHoly(kubu: Kubu): Float =
        if (holyPemilik() === kubu) BUFF_HOLY_SERANG
        else 1f

    /** Pengali serang TOTAL (v7.2): buff Holy
     *  dikali buff hadiah MISI (+15% selama
     *  ±3 menit sesudah sebuah misi selesai). */
    private fun multSerang(kubu: Kubu): Float =
        multBuffHoly(kubu) *
            if (tick < kubu.buffMisiSampai) 1.15f
            else 1f

    /** Perisai (v7.0): kerajaan berperisai yang
     *  pasukannya MENYERANG pihak lain kehilangan
     *  perisainya seketika. */
    private fun periksaPerisaiPenyerang(kubu: Kubu) {
        if (perisaiAktif(kubu)) {
            kubu.kerajaan.perisaiSampai = 0L
            catatPeristiwa(
                "🛡️💥 Perisai " + kubu.nama +
                    " runtuh — pasukannya menyerang!"
            )
        }
    }

    private fun hitungKeterlibatan():
        Map<PasukanLapangan, List<Any>> {
        val hasil = mutableMapOf<PasukanLapangan, MutableList<Any>>()
        val semua = kubus.flatMap { it.semuaPasukan() }
            .filter { !it.musnah }
        for (kubu in kubus) kubu.kerajaan.diserang = false
        for (p in semua) hasil[p] = mutableListOf()
        for (i in semua.indices) {
            val a = semua[i]
            for (j in i + 1 until semua.size) {
                val b = semua[j]
                // Sekutu tidak pernah saling serang (v4).
                if (beraliansi(a.kubu, b.kubu)) continue
                if (hypot(a.x - b.x, a.y - b.y) < JARAK_TEMPUR) {
                    hasil[a]?.add(b)
                    hasil[b]?.add(a)
                }
            }
            // Pengepungan: pasukan dalam jangkauan kerajaan musuh.
            for (kubu in kubus) {
                if (kubu === a.kubu || kubu.kerajaan.hancur) {
                    continue
                }
                if (beraliansi(a.kubu, kubu)) continue
                // Perisai (v7.0): kerajaan berperisai
                // TIDAK bisa diserang — pengepungan
                // padanya tidak terjadi sama sekali.
                if (perisaiAktif(kubu)) continue
                val k = kubu.kerajaan
                if (hypot(a.x - k.x, a.y - k.y) < JANGKAUAN_KERAJAAN) {
                    hasil[a]?.add(k)
                    k.diserang = true
                }
            }
        }
        return hasil
    }

    private fun perbaruiStatusTempur(
        terlibat: Map<PasukanLapangan, List<Any>>
    ) {
        for (kubu in kubus) {
            val p = kubu.pasukan ?: continue
            if (p.musnah) continue
            val kini = terlibat[p]?.isNotEmpty() == true ||
                barbarans.any {
                    !it.musnah &&
                        hypot(it.x - p.x, it.y - p.y) <=
                        JARAK_TEMPUR + 30f
                }
            if (kini && !p.bertarung && p.momentum > 0.2f) {
                p.bonusAwal = p.momentum
                p.bonusSisa = 90
                if (p.kubu.pemain) {
                    catatPeristiwa("💥 TABRAKAN bermomentum!")
                }
                p.momentum = 0f
            }
            p.bertarung = kini
            if (p.bonusSisa > 0) p.bonusSisa--
        }
    }

    private fun gerakkanSemua(
        terlibat: Map<PasukanLapangan, List<Any>>
    ) {
        for (kubu in kubus) {
            for (p in kubu.semuaPasukan()) {
            if (p.musnah) continue
            p.bergerak = false
            // Perintah BARIS MASUK (v4.2) mengalahkan
            // semua sasaran lain: lurus ke kerajaan kawan.
            val mm = p.mauMasuk
            if (mm != null) {
                if (mm.hancur ||
                    (mm.kubu !== kubu && !beraliansi(kubu, mm.kubu))
                ) {
                    p.mauMasuk = null
                } else {
                    p.sasaranPasukan = null
                    p.sasaranKerajaan = null
                    p.targetX = mm.x
                    p.targetY = mm.y
                    p.punyaTarget = true
                }
            }
            // Kejar sasaran bergerak.
            val sb = p.sasaranBarbar
            if (sb != null) {
                if (sb.musnah) {
                    p.sasaranBarbar = null
                } else {
                    p.targetX = sb.x
                    p.targetY = sb.y
                    p.punyaTarget = true
                }
            }
            val sp = p.sasaranPasukan
            if (sp != null) {
                if (sp.musnah ||
                    (sp.kubu.pasukan !== sp &&
                        sp.kubu.pasukanKuda !== sp)
                ) {
                    p.sasaranPasukan = null
                } else {
                    p.targetX = sp.x
                    p.targetY = sp.y
                    p.punyaTarget = true
                }
            }
            if (p.sasaranHoly) {
                val pemilikH = holyPemilik()
                // (v8.8) Shield BUKAN alasan
                // membatalkan perintah: pasukan
                // menunggu di takhta sampai
                // jendela serangan dibuka.
                if (pemilikH === kubu ||
                    (pemilikH != null &&
                        beraliansi(kubu, pemilikH))
                ) {
                    p.sasaranHoly = false
                    p.punyaTarget = false
                } else {
                    p.targetX = holyX
                    p.targetY = holyY
                    p.punyaTarget = true
                    // Berhenti di tepi jangkauan
                    // serang Holy.
                    if (hypot(p.x - holyX, p.y - holyY) <
                        JANGKAUAN_KERAJAAN - 12f
                    ) {
                        p.punyaTarget = false
                    }
                }
            }
            val sk = p.sasaranKerajaan
            if (sk != null) {
                if (sk.hancur) {
                    p.sasaranKerajaan = null
                    p.punyaTarget = false
                } else {
                    p.targetX = sk.x
                    p.targetY = sk.y
                    p.punyaTarget = true
                    // Berhenti di tepi jangkauan serang.
                    if (hypot(p.x - sk.x, p.y - sk.y) <
                        JANGKAUAN_KERAJAAN - 12f
                    ) {
                        p.punyaTarget = false
                    }
                }
            }
            // Hadap: lawan terdekat, atau arah jalan.
            val lawan = terlibat[p].orEmpty()
                .filterIsInstance<PasukanLapangan>()
            if (lawan.isNotEmpty()) {
                val dekat = lawan.minByOrNull {
                    hypot(it.x - p.x, it.y - p.y)
                }!!
                p.arah = putarSudut(
                    p.arah, atan2(dekat.y - p.y, dekat.x - p.x), 0.12f
                )
            }
            if (!p.punyaTarget) {
                p.momentum = max(0f, p.momentum - 0.02f)
                continue
            }
            val dx = p.targetX - p.x
            val dy = p.targetY - p.y
            val jauh = hypot(dx, dy)
            if (jauh < 7f) {
                p.punyaTarget = false
                continue
            }
            val kecepatanDasar = when {
                p.kabur -> 3.2f
                p.kubu.pemain -> 3.0f
                else -> 2.7f
            } * if (p.berkuda) 1.6f else 1f *
                // Buff Holy (v7.0): +15% kecepatan
                // gerak pemilik Holy.
                if (holyPemilik() === p.kubu) {
                    BUFF_HOLY_CEPAT
                } else {
                    1f
                }
            // Sedang baris masuk: kecepatan PENUH walau
            // bertarung — mundur ke dalam kota didahulukan.
            val kecepatan =
                if (p.bertarung && !p.kabur && p.mauMasuk == null) {
                    kecepatanDasar * 0.45f
                } else {
                    kecepatanDasar
                }
            var nx = p.x + dx / jauh * min(kecepatan, jauh)
            var ny = p.y + dy / jauh * min(kecepatan, jauh)
            // Jangan menembus garis lawan saat bertarung
            // (kecuali sedang baris masuk: ia menerobos
            // pulang, tetap menerima damage di jalan).
            if (p.bertarung && !p.kabur && p.mauMasuk == null) {
                var tembus = false
                for (l in lawan) {
                    val sebelum = hypot(l.x - p.x, l.y - p.y)
                    val sesudah = hypot(l.x - nx, l.y - ny)
                    // Jarak berhenti mengikuti ukuran
                    // formasi kedua pihak (v4.4.1):
                    // pasukan yang menyusut boleh maju
                    // lebih dekat, supaya baris terdepan
                    // kedua pihak benar-benar bersentuhan
                    // — bukan bertarung melintasi ruang
                    // kosong.
                    val jarakMin = min(
                        JARAK_TEMPUR * 0.82f,
                        jangkauanDepan(p) +
                            jangkauanDepan(l) + 26f
                    )
                    if (sesudah < jarakMin &&
                        sesudah < sebelum
                    ) {
                        tembus = true
                        break
                    }
                }
                if (tembus) {
                    nx = p.x
                    ny = p.y
                }
            }
            // Jangan menabrak bangunan kerajaan mana pun.
            for (kubuLain in kubus) {
                val k = kubuLain.kerajaan
                if (k.hancur) continue
                val d = hypot(nx - k.x, ny - k.y)
                if (d < 108f && d > 0.01f) {
                    nx = k.x + (nx - k.x) / d * 108f
                    ny = k.y + (ny - k.y) / d * 108f
                }
            }
            if (nx != p.x || ny != p.y) {
                if (!p.bertarung) {
                    p.arah = putarSudut(p.arah, atan2(dy, dx), 0.15f)
                    p.momentum = min(1f, p.momentum + 0.02f)
                }
                p.x = nx.coerceIn(80f, DUNIA - 80f)
                p.y = ny.coerceIn(80f, DUNIA - 80f)
                p.bergerak = true
                // Debu langkah barisan yang bergerak.
                if (tick % 12L == 0L) tambahPartikel(p.x, p.y)
            }
            // Pasukan kabur yang mencapai tepi peta = lolos.
            if (p.kabur && (p.x <= 90f || p.y <= 90f ||
                    p.x >= DUNIA - 90f || p.y >= DUNIA - 90f)
            ) {
                musnahkanPasukan(p, lolos = true)
            }
            }
        }
    }

    private fun terapkanDamage(
        terlibat: Map<PasukanLapangan, List<Any>>
    ) {
        val totalKini = kubus.sumOf {
            (it.pasukan?.kolam ?: 0L) + it.kerajaan.garnisun
        }
        // Fraksi sisa WAJIB dijepit 0..1: rekrutmen bisa
        // menaikkan total kini MELEBIHI total awal, dan
        // tanpa jepitan pengali ini jadi NEGATIF — semua
        // kerusakan diam-diam menjadi nol (bug yang
        // ditangkap tes pengepungan di rig).
        val fraksiSisa = (totalKini.toFloat() /
            totalAwalSemua.toFloat()).coerceIn(0f, 1f)
        val multAkhir = 1f + (1f - fraksiSisa) * 1.6f
        val deltaPasukan = mutableMapOf<PasukanLapangan, Long>()
        val deltaGarnisun = mutableMapOf<Kerajaan, Long>()
        val deltaHp = mutableMapOf<Kerajaan, Long>()
        // Pasukan → sasaran-sasarannya.
        for ((p, sasaran) in terlibat) {
            if (sasaran.isEmpty() || p.musnah || p.kabur) continue
            val multMom =
                if (p.bonusSisa > 0) 1f + 1.2f * p.bonusAwal else 1f
            for (s in sasaran) {
                val dmg = MesinPerang.korban(
                    p.kolam, multMom,
                    multAkhir * multSerang(p.kubu),
                    sasaran.size,
                    Random.nextDouble(0.75, 1.25)
                )
                if (dmg > 0L) periksaPerisaiPenyerang(p.kubu)
                // Statistik membunuh (v5): untuk target
                // kerajaan, bunuhan dibatasi prajurit
                // yang benar-benar ada di dalamnya.
                p.kubu.totalMembunuh += if (
                    s is Kerajaan
                ) {
                    min(dmg, s.garnisun + s.tamuTotal())
                } else {
                    dmg
                }
                when (s) {
                    is PasukanLapangan -> {
                        deltaPasukan[s] =
                            (deltaPasukan[s] ?: 0L) + dmg
                    }
                    is Kerajaan -> {
                        deltaGarnisun[s] =
                            (deltaGarnisun[s] ?: 0L) + dmg
                        val chip = MesinPerang.damageHpKerajaan(
                            p.kolam,
                            multAkhir * multSerang(p.kubu),
                            s.garnisun + s.tamuTotal() <= 0L,
                            Random.nextDouble(0.85, 1.15)
                        )
                        deltaHp[s] = (deltaHp[s] ?: 0L) + chip
                        p.kubu.totalDamageKerajaan += chip
                        // JARAHAN (v3): sebagian harta korban
                        // mengalir ke penyerang saat itu juga.
                        // Brankas (v5): hanya emas DI ATAS
                        // perlindungan brankas yang terjarah.
                        val dapat = min(
                            MesinPerang.jarahan(dmg + chip),
                            emasTerjarah(s.kubu)
                        )
                        if (dapat > 0L) {
                            s.kubu.emas -= dapat
                            p.kubu.emas += dapat
                        }
                        proyektils.add(
                            Proyektil(p.x, p.y, s.x, s.y, 0, false)
                        )
                    }
                }
            }
        }
        // Kerajaan → semua penyerang dalam jangkauannya
        // (pasukan sekutu tidak ditembaki, v4).
        for (kubu in kubus) {
            val k = kubu.kerajaan
            if (k.hancur) continue
            val penyerang = kubus
                .filter { it !== kubu && !beraliansi(it, kubu) }
                .flatMap { it.semuaPasukan() }
                .filter {
                    !it.musnah &&
                        hypot(it.x - k.x, it.y - k.y) <
                        JANGKAUAN_KERAJAAN
                }
            if (penyerang.isEmpty()) continue
            val poolDef = poolPertahananTotal(k)
            for (a in penyerang) {
                val dmg = MesinPerang.korban(
                    poolDef, 1f,
                    multAkhir * multSerang(kubu),
                    penyerang.size,
                    Random.nextDouble(0.75, 1.25)
                )
                // Statistik membunuh (v5): tembakan
                // kastil dihitung sebagai bunuhan kubu
                // pemilik kastil.
                kubu.totalMembunuh += dmg
                deltaPasukan[a] = (deltaPasukan[a] ?: 0L) + dmg
                proyektils.add(
                    Proyektil(k.x, k.y - 40f, a.x, a.y, 0, true)
                )
            }
            // Debu di gerbang kerajaan yang dikepung.
            repeat(2) {
                tambahPartikel(k.x, k.y)
            }
        }
        // Konvoi (v4): musuh konvoi yang berada dalam
        // jangkauan tempur menyerangnya; pengawalnya
        // membalas. Emas rampasan jatuh ke penyerang
        // terkuat bila konvoi hancur.
        val deltaKonvoi = mutableMapOf<UnitKonvoi, Long>()
        val penyerangKonvoi =
            mutableMapOf<UnitKonvoi, List<PasukanLapangan>>()
        for (kv in konvois.toList()) {
            if (kv.musnah) continue
            val penyerang = kubus
                .filter {
                    it !== kv.dari && !beraliansi(it, kv.dari)
                }
                .flatMap { it.semuaPasukan() }
                .filter {
                    !it.musnah &&
                        hypot(it.x - kv.x, it.y - kv.y) <
                        JARAK_TEMPUR
                }
            if (penyerang.isEmpty()) continue
            penyerangKonvoi[kv] = penyerang
            for (a in penyerang) {
                val keKonvoi = MesinPerang.korban(
                    a.kolam, 1f,
                    multAkhir * multSerang(a.kubu),
                    penyerang.size,
                    Random.nextDouble(0.75, 1.25)
                )
                if (keKonvoi > 0L) {
                    periksaPerisaiPenyerang(a.kubu)
                }
                a.kubu.totalMembunuh += keKonvoi
                deltaKonvoi[kv] =
                    (deltaKonvoi[kv] ?: 0L) + keKonvoi
                val balasan = MesinPerang.korban(
                    kv.kolam, 1f, multAkhir, penyerang.size,
                    Random.nextDouble(0.75, 1.25)
                )
                kv.dari.totalMembunuh += balasan
                deltaPasukan[a] =
                    (deltaPasukan[a] ?: 0L) + balasan
            }
        }
        // Pasukan tambang (v4.8): musuh di dekatnya
        // menyerangnya (di jalan maupun saat bekerja);
        // penambang membalas. Bila hancur, isi sakunya
        // dirampas penyerang terkuat.
        val deltaTambang = mutableMapOf<PasukanTambang, Long>()
        // Damage ke gerombolan BARBAR (v7.2).
        val deltaBarbar =
            mutableMapOf<GerombolanBarbar, Long>()
        // ===== BARBAR (v7.2): pasukan lapangan di
        // sekitar gerombolan barbar menyerangnya;
        // barbar membalas ke SEMUA penyerangnya.
        for (b in barbarans) {
            if (b.musnah) continue
            val penyerangB = kubus
                .flatMap { it.semuaPasukan() }
                .filter {
                    !it.musnah && it.kolam > 0L &&
                        hypot(it.x - b.x, it.y - b.y) <=
                        JARAK_TEMPUR
                }
            if (penyerangB.isEmpty()) continue
            for (p in penyerangB) {
                val dmgB = MesinPerang.korban(
                    p.kolam, 1f,
                    multAkhir * multSerang(p.kubu),
                    penyerangB.size,
                    Random.nextDouble(0.85, 1.15)
                ).coerceAtMost(b.kolam)
                if (dmgB > 0L) {
                    deltaBarbar[b] =
                        (deltaBarbar[b] ?: 0L) + dmgB
                    b.damageDari[p.kubu.indeks] =
                        (b.damageDari[p.kubu.indeks]
                            ?: 0L) + dmgB
                    p.kubu.totalMembunuh += dmgB
                    periksaPerisaiPenyerang(p.kubu)
                }
                val balasB = MesinPerang.korban(
                    b.kolam, 1f, multAkhir,
                    penyerangB.size,
                    Random.nextDouble(0.85, 1.15)
                )
                if (balasB > 0L) {
                    deltaPasukan[p] =
                        (deltaPasukan[p] ?: 0L) + balasB
                }
            }
        }
        val penyerangTambang =
            mutableMapOf<PasukanTambang, List<PasukanLapangan>>()
        val penyerangPartai =
            mutableMapOf<PasukanTambang, List<PasukanTambang>>()
        for (pt in pasukanTambangs) {
            if (pt.musnah) continue
            val penyerang = kubus
                .filter {
                    it !== pt.pemilik &&
                        !beraliansi(it, pt.pemilik)
                }
                .flatMap { it.semuaPasukan() }
                .filter {
                    !it.musnah &&
                        hypot(it.x - pt.x, it.y - pt.y) <
                        JARAK_TEMPUR
                }
            if (penyerang.isEmpty()) continue
            penyerangTambang[pt] = penyerang
            for (a in penyerang) {
                val keTambang = MesinPerang.korban(
                    a.kolam, 1f,
                    multAkhir * multSerang(a.kubu),
                    penyerang.size,
                    Random.nextDouble(0.75, 1.25)
                )
                if (keTambang > 0L) {
                    periksaPerisaiPenyerang(a.kubu)
                }
                a.kubu.totalMembunuh += keTambang
                deltaTambang[pt] =
                    (deltaTambang[pt] ?: 0L) + keTambang
                val balasan = MesinPerang.korban(
                    pt.kolam, 1f, multAkhir,
                    penyerang.size,
                    Random.nextDouble(0.75, 1.25)
                )
                pt.pemilik.totalMembunuh += balasan
                deltaPasukan[a] =
                    (deltaPasukan[a] ?: 0L) + balasan
            }
        }
        // Perebutan tambang (v5.8, aturan pengguna):
        // rombongan-rombongan MUSUH yang sama-sama
        // BEKERJA di tambang yang sama SALING SERANG
        // di dalam tambang — tambang hanya boleh
        // dikuasai satu rombongan, yang menanglah
        // yang menambang.
        for (tmb in tambangs) {
            val diSini = pasukanTambangs.filter {
                !it.musnah && it.tambang === tmb &&
                    it.status == TAMBANG_KERJA
            }
            if (diSini.size < 2) continue
            for (pt in diSini) {
                val lawan = diSini.filter {
                    it !== pt &&
                        it.pemilik !== pt.pemilik &&
                        !beraliansi(it.pemilik, pt.pemilik)
                }
                if (lawan.isEmpty()) continue
                penyerangPartai[pt] = lawan
                val jumlahPenyerang = lawan.size +
                    (penyerangTambang[pt]?.size ?: 0)
                for (l in lawan) {
                    val dmg = MesinPerang.korban(
                        l.kolam, 1f, multAkhir,
                        jumlahPenyerang,
                        Random.nextDouble(0.75, 1.25)
                    )
                    l.pemilik.totalMembunuh += dmg
                    deltaTambang[pt] =
                        (deltaTambang[pt] ?: 0L) + dmg
                }
            }
        }
        // HOLY (v7.0): pasukan yang diperintah ke
        // Holy & sudah dalam jangkauan serang
        // menghajar bangunannya; Holy membalas
        // lewat kolam pertahanannya (dasar +
        // 10% kekuatan pemiliknya).
        var deltaHoly = 0L
        var penyerangHolyTerkuat: PasukanLapangan? = null
        if (holyTerbuka()) {
            val pemilikHoly = holyPemilik()
            val penyerangHoly = kubus
                .flatMap { it.semuaPasukan() }
                .filter {
                    !it.musnah && it.sasaranHoly &&
                        it.kubu !== pemilikHoly &&
                        (pemilikHoly == null ||
                            !beraliansi(
                                it.kubu, pemilikHoly
                            )) &&
                        hypot(it.x - holyX, it.y - holyY) <
                        JANGKAUAN_KERAJAAN
                }
            if (penyerangHoly.isNotEmpty()) {
                val poolHoly = HOLY_POOL_DASAR +
                    (pemilikHoly?.let {
                        totalKekuatan(it) / 10L
                    } ?: 0L)
                for (p in penyerangHoly) {
                    val dmgBalik = MesinPerang.korban(
                        poolHoly, 1f, multAkhir,
                        penyerangHoly.size,
                        Random.nextDouble(0.75, 1.25)
                    )
                    deltaPasukan[p] =
                        (deltaPasukan[p] ?: 0L) + dmgBalik
                    val dmg = MesinPerang.korban(
                        p.kolam, 1f,
                        multAkhir * multSerang(p.kubu),
                        1, Random.nextDouble(0.75, 1.25)
                    )
                    deltaHoly += dmg
                    if (penyerangHolyTerkuat == null ||
                        p.kolam >
                        penyerangHolyTerkuat!!.kolam
                    ) {
                        penyerangHolyTerkuat = p
                    }
                    if (dmg > 0L) {
                        periksaPerisaiPenyerang(p.kubu)
                    }
                }
            }
        }
        // Rally (v4.3): pasukan gabungan yang sudah
        // berangkat bertarung seperti satu pasukan besar —
        // mengepung kastil target (dan ditembaki balik),
        // serta berduel dengan pasukan musuh mana pun
        // yang menghadangnya di jalan.
        val deltaRally = mutableMapOf<Rally, Long>()
        for (r in rallies.toList()) {
            if (!r.meluncur || r.kolam <= 0L) continue
            val penghadang = kubus
                .filter {
                    it !== r.pembentuk &&
                        !beraliansi(it, r.pembentuk)
                }
                .flatMap { it.semuaPasukan() }
                .filter {
                    !it.musnah &&
                        hypot(it.x - r.x, it.y - r.y) <
                        JARAK_TEMPUR
                }
            val tk = r.targetKerajaan
            val kastilKena = tk != null && !tk.hancur &&
                hypot(tk.x - r.x, tk.y - r.y) <
                JANGKAUAN_KERAJAAN
            val lawanRally = penghadang.size +
                (if (kastilKena) 1 else 0)
            if (lawanRally == 0) continue
            r.bertarungSisa = 8
            for (a in penghadang) {
                repeat(1) {
                    tambahPartikel(
                        (r.x + a.x) / 2f, (r.y + a.y) / 2f
                    )
                }
                val kePasukan = MesinPerang.korban(
                    r.kolam, 1f, multAkhir, lawanRally,
                    Random.nextDouble(0.75, 1.25)
                )
                r.pembentuk.totalMembunuh += kePasukan
                deltaPasukan[a] =
                    (deltaPasukan[a] ?: 0L) + kePasukan
                val keRally = MesinPerang.korban(
                    a.kolam, 1f, multAkhir,
                    (terlibat[a]?.size ?: 0) + 1,
                    Random.nextDouble(0.75, 1.25)
                )
                a.kubu.totalMembunuh += keRally
                deltaRally[r] =
                    (deltaRally[r] ?: 0L) + keRally
                proyektils.add(
                    Proyektil(r.x, r.y, a.x, a.y, 0, false)
                )
            }
            if (kastilKena && tk != null) {
                val dmg = MesinPerang.korban(
                    r.kolam, 1f, multAkhir, lawanRally,
                    Random.nextDouble(0.75, 1.25)
                )
                r.pembentuk.totalMembunuh +=
                    min(dmg, tk.garnisun + tk.tamuTotal())
                deltaGarnisun[tk] =
                    (deltaGarnisun[tk] ?: 0L) + dmg
                val chip = MesinPerang.damageHpKerajaan(
                    r.kolam, multAkhir,
                    tk.garnisun + tk.tamuTotal() <= 0L,
                    Random.nextDouble(0.85, 1.15)
                )
                deltaHp[tk] = (deltaHp[tk] ?: 0L) + chip
                val dapat = min(
                    MesinPerang.jarahan(dmg + chip),
                    emasTerjarah(tk.kubu)
                )
                if (dapat > 0L) {
                    tk.kubu.emas -= dapat
                    // Jarahan rally DIBAGI ke semua
                    // penyumbang menurut besar
                    // sumbangannya (v4.5, aturan
                    // pengguna) — bukan ke pembentuk
                    // saja.
                    bagiEmasRally(r, dapat)
                }
                proyektils.add(
                    Proyektil(r.x, r.y, tk.x, tk.y, 0, false)
                )
                // Tembakan balik kastil ke rally.
                val tembakBalik = MesinPerang.korban(
                    poolPertahananTotal(tk), 1f,
                    multAkhir, 1,
                    Random.nextDouble(0.75, 1.25)
                )
                tk.kubu.totalMembunuh += tembakBalik
                deltaRally[r] =
                    (deltaRally[r] ?: 0L) + tembakBalik
                proyektils.add(
                    Proyektil(
                        tk.x, tk.y - 40f, r.x, r.y, 0, true
                    )
                )
            }
        }
        // Terapkan semua delta sekaligus (adil, tanpa urutan).
        for ((p, dMentah) in deltaPasukan) {
            if (p.musnah) continue
            // Buff Holy (v7.0): pasukan pemilik
            // Holy menerima kerusakan lebih kecil
            // (±HP +20%).
            val d = if (holyPemilik() === p.kubu) {
                (dMentah * BUFF_HOLY_TERIMA).toLong()
            } else {
                dMentah
            }
            // Statistik kematian (v5): kerugian nyata.
            val hilangP = min(d, p.kolam)
            p.kubu.totalMati += hilangP
            // Rumah sakit (v5.4): korban lapangan
            // masuk RS, korban pengepungan separuh.
            catatKerugian(
                p.kubu, hilangP, konteksPengepungan(p),
                berkuda = p.berkuda
            )
            p.kolam = max(0L, p.kolam - d)
            if (p.kolam == 0L) {
                musnahkanPasukan(p, lolos = false)
            } else {
                sinkronkanVisual(p)
            }
        }
        for ((k, d) in deltaGarnisun) {
            terapkanDamageGarnisun(k, d)
        }
        for ((k, d) in deltaHp) {
            if (k.hancur) continue
            if (perisaiAktif(k.kubu)) continue
            k.hp = max(0L, k.hp - d)
            if (k.hp == 0L) runtuhkanKerajaan(k)
        }
        // Terapkan kerusakan Holy: HP habis =
        // direbut penyerang terkuat yang hadir.
        if (deltaHoly > 0L) {
            holyHp = max(0L, holyHp - deltaHoly)
            if (holyHp == 0L) {
                val pemenang = penyerangHolyTerkuat
                holyHp = HOLY_HP_MAKS
                if (pemenang != null) {
                    holyPemilikIndeks = pemenang.kubu.indeks
                    pemenang.kubu.emas += HOLY_EMAS_REBUT
                    for (kb in kubus) {
                        for (p2 in kb.semuaPasukan()) {
                            p2.sasaranHoly = false
                        }
                    }
                    catatPeristiwa(
                        "👑 TAKHTA RAJA DIREBUT " +
                            pemenang.kubu.nama +
                            " — ia kini RAJA KD " +
                            NOMOR_KD + "! Pasukannya " +
                            "diberkati: " +
                            "serang +20%, HP +20%, " +
                            "kecepatan +15%, +🪙 " +
                            MesinPerang.formatAngka(
                                HOLY_EMAS_REBUT
                            ) + "!"
                    )
                    repeat(16) {
                        tambahPartikel(holyX, holyY)
                    }
                }
            }
        }
        // Terapkan kerusakan BARBAR (v7.2): yang
        // habis HP-nya runtuh; penyumbang damage
        // terbesar menerima hadiah emas separuh
        // kekuatan awal gerombolan.
        for ((b, dB) in deltaBarbar) {
            if (b.musnah) continue
            b.kolam = max(0L, b.kolam - dB)
            if (b.kolam == 0L) {
                b.musnah = true
                val pemenangIndeks = b.damageDari
                    .maxByOrNull { it.value }?.key
                val pemenang = pemenangIndeks?.let {
                    kubus.getOrNull(it)
                }
                if (pemenang != null) {
                    // (v8.15, perintah pengguna)
                    // Hadiah barbar BERTINGKAT
                    // ACAK: x1 biasa (55%), x2
                    // BESAR (35%), x4 JACKPOT
                    // (10%) dari separuh
                    // kekuatan awal — raid
                    // barbar kini jauh lebih
                    // menggiurkan.
                    val lemparan = Random.nextFloat()
                    val kali = when {
                        lemparan < 0.10f -> 4L
                        lemparan < 0.45f -> 2L
                        else -> 1L
                    }
                    var hadiah =
                        b.kolamAwal / 2L * kali
                    // (v8.18) EVENT PENJARAHAN:
                    // hadiah barbar DOBEL.
                    val jarahAktif =
                        penjarahanAktif()
                    if (jarahAktif) hadiah *= 2L
                    pemenang.emas += hadiah
                    pemenang.totalBarbarDikalahkan++
                    catatPeristiwa(
                        "🪓 Gerombolan BARBAR (" +
                            MesinPerang.formatAngka(
                                b.kolamAwal
                            ) + " prajurit) dihancurkan " +
                            pemenang.nama + "! Hadiah " +
                            "🪙 " + MesinPerang.formatAngka(
                                hadiah
                            ) + " emas." +
                            when (kali) {
                                4L -> " 🎰 JACKPOT x4!!"
                                2L -> " ✨ Hadiah BESAR x2!"
                                else -> ""
                            } +
                            if (jarahAktif) {
                                " 💰 PENJARAHAN x2!"
                            } else {
                                ""
                            }
                    )
                    repeat(10) {
                        tambahPartikel(b.x, b.y)
                    }
                }
            }
        }
        // Terapkan kerusakan konvoi + rampasan bila hancur.
        for ((kv, d) in deltaKonvoi) {
            val hilangKv = min(d, kv.kolam)
            kv.dari.totalMati += hilangKv
            catatKerugian(kv.dari, hilangKv, false)
            kv.kolam = max(0L, kv.kolam - d)
            if (kv.kolam == 0L && !kv.musnah) {
                kv.musnah = true
                val penyerang =
                    penyerangKonvoi[kv].orEmpty()
                if (kv.muatanEmas > 0L &&
                    penyerang.isNotEmpty()
                ) {
                    val perampas =
                        penyerang.maxByOrNull { it.kolam }!!
                    perampas.kubu.emas += kv.muatanEmas
                    catatPeristiwa(
                        "💥 Konvoi emas ${kv.dari.nama} " +
                            "dirampas ${perampas.kubu.nama}!"
                    )
                } else if (kv.untukPasukan) {
                    catatPeristiwa(
                        "💥 Rombongan bantuan " +
                            "${kv.dari.nama} dihancurkan " +
                            "di jalan!"
                    )
                } else if (kv.muatanEmas > 0L) {
                    catatPeristiwa(
                        "💥 Konvoi emas ${kv.dari.nama} " +
                            "hancur di jalan!"
                    )
                }
            }
        }
        // Terapkan kerusakan rombongan tambang.
        for ((pt, dMentahT) in deltaTambang) {
            if (pt.musnah) continue
            val d = if (holyPemilik() === pt.pemilik) {
                (dMentahT * BUFF_HOLY_TERIMA).toLong()
            } else {
                dMentahT
            }
            val hilangPt = min(d, pt.kolam)
            pt.pemilik.totalMati += hilangPt
            catatKerugian(pt.pemilik, hilangPt, false)
            pt.kolam = max(0L, pt.kolam - d)
            if (pt.kolam == 0L) {
                pt.musnah = true
                // Jeda trauma (v7.1): pemilik
                // rombongan yang musnah tidak
                // langsung mengirim gantinya —
                // pengiriman bot diatur dari
                // tikTambangTerakhir ini.
                pt.pemilik.tikTambangTerakhir = tick
                val rampasan = pt.sakuBulat()
                val penyerang =
                    penyerangTambang[pt].orEmpty()
                val lawanPartai =
                    penyerangPartai[pt].orEmpty()
                if (rampasan > 0L &&
                    penyerang.isNotEmpty()
                ) {
                    val perampas =
                        penyerang.maxByOrNull { it.kolam }!!
                    perampas.kubu.emas += rampasan
                    catatPeristiwa(
                        "💥 Rombongan tambang " +
                            "${pt.pemilik.nama} dirampas " +
                            "${perampas.kubu.nama} (🪙 " +
                            MesinPerang.formatAngka(rampasan) +
                            ")!"
                    )
                } else if (lawanPartai.isNotEmpty()) {
                    // Kalah oleh rombongan lain di
                    // dalam tambang (v5.8): pemenang
                    // menguasai tambang; rampasan
                    // sakunya (bila ada) jadi milik
                    // pemilik rombongan pemenang.
                    val pemenang =
                        lawanPartai.maxByOrNull {
                            it.kolam
                        }!!
                    if (rampasan > 0L) {
                        pemenang.pemilik.emas += rampasan
                    }
                    catatPeristiwa(
                        "⛏️⚔️ Rombongan " +
                            "${pt.pemilik.nama} kalah di " +
                            "${pt.tambang.nama} — tambang " +
                            "dikuasai ${pemenang.pemilik.nama}!"
                    )
                } else if (pt.pemilik.pemain) {
                    catatPeristiwa(
                        "💥 Rombongan tambangmu " +
                            "dihancurkan musuh!"
                    )
                }
            }
        }
        // Terapkan kerusakan rally.
        for ((r, d) in deltaRally) {
            val hilangR = min(d, r.kolam)
            r.pembentuk.totalMati += hilangR
            catatKerugian(
                r.pembentuk, hilangR,
                r.targetKerajaan != null
            )
            r.kolam = max(0L, r.kolam - d)
            if (r.kolam == 0L && rallies.contains(r)) {
                // FIX v8.5: rombongan sumbangan yang
                // masih di jalan PUTAR PULANG (dulu
                // rally dibuang begitu saja &
                // rombongan itu berakhir jadi
                // garnisun pembentuk — pasukan
                // penyumbang lenyap dari totalnya).
                for (kv in konvois.toList()) {
                    if (kv.untukRally === r) {
                        kv.untukRally = null
                        kv.tujuan = kv.dari.kerajaan
                    }
                }
                rallies.remove(r)
                catatPeristiwa(
                    "💥 Rally ${r.pembentuk.nama} ke " +
                        "${r.namaTarget()} HANCUR!"
                )
            }
        }
        // Kilat + debu pertempuran lapangan.
        for ((p, sasaran) in terlibat) {
            if (sasaran.isEmpty() || p.musnah) continue
            kilatkan(p)
            for (s in sasaran) {
                if (s is PasukanLapangan) {
                    repeat(1) {
                        tambahPartikel((p.x + s.x) / 2f, (p.y + s.y) / 2f)
                    }
                }
            }
        }
        cekKaburSemua(terlibat)
    }

    /**
     * Bagi kerusakan garnisun secara proporsional antara
     * garnisun tuan rumah dan kontingen-kontingen tamu
     * (v4.1): semua yang bertahan ikut berkurang sesuai
     * porsi kekuatannya; sisa pembulatan ditanggung tuan
     * rumah. Tamu yang habis gugur di tempat.
     */
    private fun terapkanDamageGarnisun(
        k: Kerajaan, dMentah: Long
    ) {
        // Buff Holy (v7.0): garnisun pemilik Holy
        // menerima kerusakan lebih kecil.
        val d = if (holyPemilik() === k.kubu) {
            (dMentah * BUFF_HOLY_TERIMA).toLong()
        } else {
            dMentah
        }
        if (d <= 0L) return
        // Kolam pertahanan kini TIGA (v5.5): garnisun
        // infantri, garnisun berkuda, dan para tamu —
        // kerugian dibagi sebanding ukuran kolam.
        val total = k.garnisun + k.garnisunKuda +
            k.tamuTotal()
        if (total <= 0L) return
        var terpakai = 0L
        for (g in k.tamu) {
            val bagian = d * g.kolam / total
            val hilang = min(bagian, g.kolam)
            // Statistik kematian (v5): kontingen yang
            // gugur dihitung sebagai kematian pemiliknya.
            g.pemilik.totalMati += hilang
            catatKerugian(g.pemilik, hilang, true)
            g.kolam = max(0L, g.kolam - bagian)
            terpakai += bagian
        }
        val sisa = d - terpakai
        val totalGarnisun = k.garnisun + k.garnisunKuda
        if (totalGarnisun > 0L && sisa > 0L) {
            val bagianKuda = sisa * k.garnisunKuda /
                totalGarnisun
            val hilangKuda = min(bagianKuda, k.garnisunKuda)
            val hilangInf = min(
                sisa - bagianKuda, k.garnisun
            )
            k.kubu.totalMati += hilangInf + hilangKuda
            catatKerugian(k.kubu, hilangInf, true)
            catatKerugian(
                k.kubu, hilangKuda, true, berkuda = true
            )
            k.garnisun = max(0L, k.garnisun - hilangInf)
            k.garnisunKuda = max(
                0L, k.garnisunKuda - hilangKuda
            )
        }
        val itT = k.tamu.iterator()
        while (itT.hasNext()) {
            val g = itT.next()
            if (g.kolam <= 0L) {
                itT.remove()
                if (g.pemilik.kontingen === g) {
                    g.pemilik.kontingen = null
                }
                catatPeristiwa(
                    "💥 Pasukan bantuan ${g.pemilik.nama} " +
                        "musnah di ${k.kubu.nama}!"
                )
            }
        }
    }

    private fun rekrutmen() {
        for (kubu in kubus) {
            val k = kubu.kerajaan
            if (k.hancur) continue
            // Pendapatan emas kerajaan (v3): selalu jalan
            // selama kerajaan berdiri, bahkan di Zaman
            // Kacau — emaslah yang membiayai latihan.
            // Kelebihan KETUA klan (v7.0):
            // pendapatan pasifnya DUA KALI lipat.
            kubu.emas += MesinPerang.EMAS_PER_TICK *
                if (pemimpinKah(kubu)) 2L else 1L
            // Pemilik Holy menerima persembahan
            // emas dari bangunan suci (v7.0).
            if (holyPemilik() === kubu) {
                kubu.emas += HOLY_EMAS_PER_TICK
            }
            // Pemulihan HP (v4): kerajaan yang sedang
            // tidak diserang memperbaiki bangunannya
            // perlahan — pengepungan harus ditekan terus,
            // tidak bisa dicicil lalu ditinggal lama.
            val hpMaksK = hpMaksKerajaan(kubu)
            if (!k.diserang && k.hp in 1L until hpMaksK) {
                k.hp = min(hpMaksK, k.hp + REGEN_HP_TICK)
            }
            if (k.garnisun < GARNISUN_MAKS_REKRUT) {
                k.garnisun = min(
                    GARNISUN_MAKS_REKRUT, k.garnisun + REKRUT_PER_TICK
                )
            }
        }
    }

    private fun musnahkanPasukan(p: PasukanLapangan, lolos: Boolean) {
        if (p.musnah) return
        p.musnah = true
        p.kolam = 0L
        if (p.kubu.pasukan === p) p.kubu.pasukan = null
        if (p.kubu.pasukanKuda === p) {
            p.kubu.pasukanKuda = null
        }
        if (lolos) {
            for (pr in p.prajurit) pr.keadaan = HILANG
            catatPeristiwa("🏳️ ${p.kubu.nama} kabur keluar peta!")
        } else {
            for (pr in p.prajurit) {
                if (pr.keadaan == HIDUP) {
                    pr.keadaan = JATUH
                    pr.jatuhProg = 0f
                    pr.matiSisa = 70 + Random.nextInt(50)
                }
            }
            pasukanGugur.add(p)
            catatPeristiwa("☠️ Pasukan ${p.kubu.nama} MUSNAH!")
            // (v8.18) EVENT PENJARAHAN:
            // penghancur pasukan ini —
            // pasukan musuh terkuat yang
            // sedang menghadapinya —
            // menerima 10% kekuatan awal
            // pasukan yang musnah (maks
            // 50 rb). Pembunuhan oleh api
            // benteng tak dibayar.
            if (penjarahanAktif()) {
                val penghancur = kubus
                    .filter {
                        it !== p.kubu &&
                            !beraliansi(it, p.kubu)
                    }
                    .flatMap { it.semuaPasukan() }
                    .filter {
                        !it.musnah &&
                            it.sasaranPasukan === p
                    }
                    .maxByOrNull { it.kolam }
                if (penghancur != null) {
                    val bonus = min(
                        50_000L,
                        p.kolamDeploy / 10L
                    )
                    if (bonus > 0L) {
                        penghancur.kubu.emas += bonus
                        if (penghancur.kubu.pemain ||
                            p.kubu.pemain
                        ) {
                            catatPeristiwa(
                                "💰 PENJARAHAN: " +
                                    penghancur.kubu.nama +
                                    " menghancurkan " +
                                    "pasukan " +
                                    p.kubu.nama +
                                    " — bonus 🪙 " +
                                    MesinPerang
                                        .formatAngka(
                                            bonus
                                        ) + "!"
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Benteng runtuh (v7.0, perintah pengguna):
     * TIDAK ADA kerajaan yang musnah. Benteng yang
     * HP-nya habis TELEPORT ke tempat kosong yang
     * jauh di peta, HP-nya pulih penuh, dan ia
     * menerima PERISAI 10 menit (tak bisa diserang;
     * runtuh bila pasukannya menyerang). Separuh
     * hartanya tetap dijarah para penyerang di
     * sekitarnya — itu harga kekalahannya. Pasukan,
     * garnisun, pasien RS, keanggotaan klan, konvoi
     * & kontingen semuanya IKUT (menempel pada
     * objek kerajaan yang sama).
     */
    private fun runtuhkanKerajaan(k: Kerajaan) {
        // RAMPASAN RUNTUHAN: separuh harta korban
        // dibagi rata para penyerang di sekitar
        // (rally yang mengepung dihitung satu
        // perampas, diteruskan ke penyumbangnya).
        val harta = k.kubu.emas
        if (harta > 0L) {
            val perampas = kubus
                .filter { it !== k.kubu }
                .flatMap { it.semuaPasukan() }
                .filter {
                    !it.musnah &&
                        hypot(it.x - k.x, it.y - k.y) <
                        JANGKAUAN_KERAJAAN
                }
            val rallyPerampas = rallies.filter {
                it.meluncur && it.kolam > 0L &&
                    it.targetKerajaan === k
            }
            val jumlahPerampas = perampas.size +
                rallyPerampas.size
            if (jumlahPerampas > 0) {
                val bagian = harta / 2L / jumlahPerampas
                if (bagian > 0L) {
                    for (p in perampas) p.kubu.emas += bagian
                    for (r in rallyPerampas) {
                        bagiEmasRally(r, bagian)
                    }
                    k.kubu.emas -= bagian * jumlahPerampas
                }
            }
        }
        // (v8.18) EVENT PENJARAHAN: tiap
        // penyerang yang hadir saat
        // benteng runtuh menerima bonus
        // tetap, di luar rampasan biasa.
        if (penjarahanAktif()) {
            val perampasJ = kubus
                .filter { it !== k.kubu }
                .flatMap { it.semuaPasukan() }
                .filter {
                    !it.musnah &&
                        hypot(it.x - k.x, it.y - k.y) <
                        JANGKAUAN_KERAJAAN
                }
            val rallyJ = rallies.filter {
                it.meluncur && it.kolam > 0L &&
                    it.targetKerajaan === k
            }
            if (perampasJ.isNotEmpty() ||
                rallyJ.isNotEmpty()
            ) {
                for (p in perampasJ) {
                    p.kubu.emas += BONUS_JARAH_RUNTUH
                }
                for (r in rallyJ) {
                    bagiEmasRally(
                        r, BONUS_JARAH_RUNTUH
                    )
                }
                if (perampasJ.any { it.kubu.pemain } ||
                    rallyJ.any {
                        it.pembentuk.pemain
                    } ||
                    k.kubu.pemain
                ) {
                    catatPeristiwa(
                        "💰 PENJARAHAN: benteng " +
                            k.kubu.nama +
                            " runtuh — tiap " +
                            "penyerang kebagian " +
                            "bonus 🪙 " +
                            MesinPerang.formatAngka(
                                BONUS_JARAH_RUNTUH
                            ) + "!"
                    )
                }
            }
        }
        // Rally yang membidik benteng ini bubar:
        // targetnya sudah pindah & berperisai.
        for (r in rallies.toList()) {
            if (r.targetKerajaan === k) {
                bubarRally(
                    r, "target teleport — pasukan pulang"
                )
            }
        }
        // TELEPORT: cari titik kisi terjauh dari
        // semua benteng lain (dan cukup jauh dari
        // Holy di tengah) — deterministik dari
        // posisi saat ini.
        var terbaikX = k.x
        var terbaikY = k.y
        var skorTerbaik = -1f
        var gx = 800f
        while (gx <= DUNIA - 800f) {
            var gy = 800f
            while (gy <= DUNIA - 800f) {
                val jauhHoly = hypot(gx - holyX, gy - holyY)
                if (jauhHoly >= 1_200f) {
                    var skor = Float.MAX_VALUE
                    for (lain in kubus) {
                        if (lain.kerajaan === k) continue
                        val d = hypot(
                            gx - lain.kerajaan.x,
                            gy - lain.kerajaan.y
                        )
                        if (d < skor) skor = d
                    }
                    if (skor > skorTerbaik) {
                        skorTerbaik = skor
                        terbaikX = gx
                        terbaikY = gy
                    }
                }
                gy += 700f
            }
            gx += 700f
        }
        k.x = terbaikX
        k.y = terbaikY
        k.hp = hpMaksKerajaan(k.kubu)
        k.diserang = false
        k.perisaiSampai = tick + TIK_PERISAI
        // Pasukan pengepung kehilangan sasarannya.
        for (kubu in kubus) {
            for (p in kubu.semuaPasukan()) {
                if (p.sasaranKerajaan === k) {
                    p.sasaranKerajaan = null
                }
            }
        }
        catatPeristiwa(
            "🌀 Benteng " + k.kubu.nama +
                " RUNTUH — kerajaannya TELEPORT ke " +
                "tempat lain, HP pulih & dilindungi " +
                "🛡️ PERISAI 10 menit!"
        )
        repeat(14) { tambahPartikel(k.x, k.y) }
    }

    private fun cekKaburSemua(
        terlibat: Map<PasukanLapangan, List<Any>>
    ) {
        for (kubu in kubus) {
            // v8.6: SEMUA pasukan (infantri DAN
            // kavaleri) — dulu hanya infantri
            // yang diperiksa, kavaleri bertarung
            // sampai musnah tanpa pernah mundur.
            for (p in kubu.semuaPasukan()) {
            if (p.musnah || p.kubu.pemain || p.kabur) continue
            // Pasukan yang kerajaannya sudah hancur tidak kabur
            // ke kerajaan — mereka liar, bertarung sampai akhir.
            if (kubu.kerajaan.hancur) continue
            val lawan = terlibat[p].orEmpty()
                .filterIsInstance<PasukanLapangan>()
            if (lawan.isEmpty()) continue
            val terkuat = lawan.maxOf { it.kolam }
            if (MesinPerang.harusKabur(
                    p.kolam, p.kolamDeploy, terkuat
                )
            ) {
                p.kabur = true
                p.kaburSisa = 160
                p.sasaranPasukan = null
                p.sasaranKerajaan = null
                // Lari pulang ke kerajaan sendiri (bukan tepi
                // peta): di sana ia bisa masuk & berlindung.
                p.targetX = kubu.kerajaan.x
                p.targetY = kubu.kerajaan.y
                p.punyaTarget = true
                catatPeristiwa(
                    "🏳️ ${kubu.nama} mundur ke kerajaannya!"
                )
            }
            }
        }
        for (kubu in kubus) {
            for (p in kubu.semuaPasukan()) {
            if (p.kabur && !p.musnah) {
                if (--p.kaburSisa <= 0) {
                    p.kabur = false
                    p.punyaTarget = false
                }
            }
            }
        }
    }

    // ===== Otak AI =====

    private fun keputusanAI() {
        if (aiMati) return
        for (kubu in kubus) {
            if (kubu.pemain && !aiUntukPemain) continue
            if ((tick + kubu.indeks * 7) % 30L != 0L) continue
            val k = kubu.kerajaan
            if (k.hancur) {
                for (p in kubu.semuaPasukan()) aiLiar(p)
                continue
            }
            // POSTUR STRATEGI (v8.13): nilai
            // atau perbarui postur bot ini
            // bila masa komitmennya habis.
            if (kubu.postur == 0 ||
                tick >= kubu.tikPosturSampai
            ) {
                nilaiPostur(kubu)
            }
            // SKILL BOT (v8.14): seperti
            // pemain manusia yang kepepet —
            // benteng diserang DAN (rally
            // musuh membidiknya ATAU HP di
            // bawah 70%) -> aktifkan PERISAI
            // (kecuali ia sendiri sedang
            // mengepung: perisainya akan
            // runtuh seketika oleh aturan
            // penyerang). Bila HP kritis
            // (< 30%) dan perisai tak
            // tersedia -> TELEPORT kabur ke
            // titik teraman di peta.
            if (k.diserang && !perisaiAktif(kubu)) {
                val dibidikRally = rallies.any {
                    it.targetKerajaan === k &&
                        it.kolam > 0L
                }
                val sedangMengepung =
                    kubu.semuaPasukan().any {
                        it.sasaranKerajaan != null
                    }
                if ((dibidikRally ||
                        k.hp < hpMaksKerajaan(kubu) *
                        70L / 100L) &&
                    !sedangMengepung
                ) {
                    aktifkanPerisaiSkill(kubu)
                }
                if (k.hp < hpMaksKerajaan(kubu) *
                    30L / 100L &&
                    !perisaiAktif(kubu) &&
                    tick >= kubu.tikTeleportSiap
                ) {
                    val titik =
                        titikTeleportAman(kubu)
                    teleportSkill(
                        kubu, titik.first, titik.second
                    )
                }
            }
            // Latih INSTAN darurat bot (v4.6): kerajaan
            // diserang dan emas cukup → beli 10 rb
            // prajurit jadi seketika untuk bertahan
            // (3× harga, jeda ±20 detik antar beli).
            if (k.diserang && kubu.emas >= 30_000L &&
                tick - kubu.tikLatihInstanTerakhir > 600L &&
                latihInstan(kubu, 10_000L)
            ) {
                kubu.tikLatihInstanTerakhir = tick
            }
            // Upgrade LEVEL KERAJAAN bot
            // (v8.17, PRIORITAS perintah
            // pengguna): sebelum belanja
            // surplus — bila kas menutupi
            // biaya + 30 rb cadangan, naik
            // satu level. Benteng bot ikut
            // mengeras seiring permainan.
            val biayaLvK = biayaUpgradeKerajaan(kubu)
            if (biayaLvK != null &&
                kubu.emas >= biayaLvK + 30_000L
            ) {
                upgradeKerajaan(kubu)
            }
            // Belanja SURPLUS instan (v8.6,
            // perintah pengguna: "uang mereka
            // nganggur"): menggantikan belanja
            // ekspansi v5 yang hanya 10 rb
            // prajurit per ±40–100 detik dan
            // tak pernah dilakukan Bertahan —
            // kas bot kaya menumpuk ratusan
            // ribu. Kini tiap gaya punya
            // CADANGAN kas; 60% emas DI ATAS
            // cadangan dibelikan pasukan
            // instan (sepertiga anggarannya ke
            // kavaleri bila kavaleri
            // tertinggal), jadi kekayaan
            // berubah jadi kekuatan.
            // (v8.10, perintah pengguna: bot
            // harus lebih memperhatikan POWER —
            // belanja instan diperbesar &
            // dipercepat dari v8.6; bot MODE
            // BERKEMBANG malah lebih berani:
            // cadangan kasnya dipangkas ke
            // maks 20 rb, jedanya separuh, dan
            // 85% surplusnya jadi prajurit —
            // emas nganggur tidak menolong
            // kerajaan yang lemah.)
            val berkembangIni = modeBerkembang(kubu)
            if (!k.diserang &&
                tick - kubu.tikLatihInstanTerakhir >
                when (kubu.gayaMain) {
                    GAYA_BARBAR -> 600L
                    GAYA_LICIK -> 1_200L
                    GAYA_SEIMBANG -> 900L
                    else -> 1_800L
                } / if (berkembangIni) 2L else 1L
            ) {
                val cadanganKasMentah =
                    when (kubu.gayaMain) {
                        GAYA_BARBAR -> 20_000L
                        GAYA_LICIK -> 50_000L
                        GAYA_SEIMBANG -> 35_000L
                        else -> 80_000L
                    }
                val cadanganKas =
                    if (berkembangIni) {
                        min(cadanganKasMentah, 20_000L)
                    } else {
                        cadanganKasMentah
                    }
                val surplus = kubu.emas - cadanganKas
                if (surplus > 0L) {
                    var anggaran = surplus *
                        (if (berkembangIni) 85L
                        else 75L) / 100L
                    val kekuatanInf = k.garnisun +
                        (kubu.pasukan?.kolam ?: 0L)
                    val totalKuda = k.garnisunKuda +
                        (kubu.pasukanKuda?.kolam ?: 0L)
                    if (totalKuda < kekuatanInf / 3L) {
                        val jmlKuda = min(
                            60_000L,
                            anggaran / 3L /
                                MesinPerang
                                    .BIAYA_LATIH_INSTAN_KUDA_PER_PRAJURIT
                        )
                        if (jmlKuda >= 1_000L &&
                            latihInstan(
                                kubu, jmlKuda,
                                berkuda = true
                            )
                        ) {
                            anggaran -= jmlKuda *
                                MesinPerang
                                    .BIAYA_LATIH_INSTAN_KUDA_PER_PRAJURIT
                            kubu.tikLatihInstanTerakhir =
                                tick
                        }
                    }
                    val jmlInf = min(
                        90_000L,
                        anggaran /
                            MesinPerang
                                .BIAYA_LATIH_INSTAN_PER_PRAJURIT
                    )
                    if (jmlInf >= 1_000L &&
                        latihInstan(kubu, jmlInf)
                    ) {
                        kubu.tikLatihInstanTerakhir =
                            tick
                    }
                }
            }
            // Rumah sakit bot (v5.4; dirombak
            // v8.10): UPGRADE DICEK DULU, baru
            // menyembuhkan — urutan lama
            // (sembuh dulu) membuat ambang
            // upgrade praktis tak pernah
            // terlihat: pasien selalu habis
            // disembuhkan di keputusan yang
            // sama sebelum cek upgrade jalan.
            // Upgrade kini JAUH lebih dini:
            // pasien 55% kapasitas (dulu 90%),
            // bot mode berkembang 35% —
            // memulihkan pasukan adalah jalan
            // tercepat menaikkan power lagi.
            val biayaRs = biayaUpgradeRumahSakit(kubu)
            val ambangRs =
                if (modeBerkembang(kubu)) 35L else 55L
            if (biayaRs != null &&
                totalPasien(kubu) >=
                kapasitasRumahSakit(kubu) *
                ambangRs / 100L &&
                kubu.emas - biayaRs >= 5_000L
            ) {
                upgradeRumahSakit(kubu)
            }
            if (totalPasien(kubu) > 0L &&
                kubu.emas > 5_000L
            ) {
                val anggaran =
                    (kubu.emas - 5_000L) * 2L
                sembuhkan(
                    kubu,
                    min(kubu.pasukanSakit, anggaran),
                    min(
                        kubu.pasukanSakitKuda,
                        (anggaran -
                            min(kubu.pasukanSakit, anggaran))
                            .coerceAtLeast(0L)
                    )
                )
            }

            // Upgrade BRANKAS bot (v5): bila emas yang
            // terekspos melebihi perlindungan dan masih
            // ada sisa cadangan menurut gaya mainnya.
            val biayaBrankas = biayaUpgradeBrankas(kubu)
            if (biayaBrankas != null &&
                emasTerjarah(kubu) > 0L &&
                kubu.emas - biayaBrankas >=
                kapasitasBrankas(kubu) +
                when (kubu.gayaMain) {
                    GAYA_BERTAHAN -> 10_000L
                    GAYA_BARBAR -> 60_000L
                    else -> 30_000L
                }
            ) {
                upgradeBrankas(kubu)
            }
            // Tambang bot (v4.8; dirombak v7.1
            // ANTI-SPAM atas keluhan pengguna):
            // panggil pulang rombongannya bila
            // kerajaannya diserang. Pengiriman baru
            // kini KETAT: jeda ±80 detik, bot paling
            // banyak 2 rombongan di luar, dan target
            // utamanya hanya tambang yang BENAR-
            // BENAR bebas — tak ada penguasa & tak
            // ada rombongan musuh yang sedang menuju
            // ke sana. Merebut tambang yang dikuasai
            // hanya bila penguasanya jauh lebih
            // lemah, itupun jarang (20%) dan
            // berjedanya panjang (±2,6 menit):
            // bot berpikir dua kali dulu.
            // Bot MISKIN (v8.6) lebih giat
            // mencari sumber daya: ambang
            // garnisun & jeda kirim tambang
            // diturunkan untuknya — tambang
            // adalah penghasilannya.
            val botMiskin = kubu.emas < 30_000L
            val jedaTambang =
                if (botMiskin) 1_200L else 2_400L
            val ambangTambang =
                if (botMiskin) 35_000L else 45_000L
            if (k.diserang) {
                for (rt in rombonganTambangSemua(kubu)) {
                    panggilPulangTambang(rt)
                }
            } else if (k.garnisun >= ambangTambang &&
                rombonganTambangSemua(kubu).size <
                if (kubu.postur == POSTUR_EKONOMI) {
                    3
                } else {
                    2
                } &&
                tick - kubu.tikTambangTerakhir >
                jedaTambang
            ) {
                val bebas = tambangs.filter { t ->
                    rombonganDiTambang(t) == 0
                }
                val terdekat = bebas.minByOrNull {
                    hypot(it.x - k.x, it.y - k.y)
                }
                if (terdekat != null) {
                    kirimTambang(kubu, terdekat, 20_000L)
                } else if (
                    tick - kubu.tikTambangTerakhir >
                        4_800L &&
                    Random.nextFloat() < 0.20f
                ) {
                    val sasaran = tambangs
                        .mapNotNull { t ->
                            val penguasa =
                                penguasaTambang(t)
                            // v8.2: JANGAN ikut campur
                            // tambang yang SUDAH
                            // diperebutkan atau sedang
                            // dituju penantang lain —
                            // dulu celah inilah yang
                            // membuat penantang terus
                            // berdatangan dan rombongan
                            // menumpuk ±30 di 1 tambang.
                            if (penguasa != null &&
                                penguasa.pemilik !== kubu &&
                                !beraliansi(
                                    kubu, penguasa.pemilik
                                ) &&
                                penguasa.kolam <= 12_000L &&
                                !tambangDiperebutkan(t) &&
                                rombonganDiTambang(t) < 2
                            ) {
                                t
                            } else {
                                null
                            }
                        }
                        .minByOrNull {
                            hypot(it.x - k.x, it.y - k.y)
                        }
                    if (sasaran != null) {
                        kirimTambang(
                            kubu, sasaran, 20_000L
                        )
                    }
                }
            }
            // Ekonomi bot (v3): latih pasukan bila antrean
            // kosong dan emas lebih dari cukup. Bot juga
            // melatih BERKUDA (v5.5) — sasarannya
            // dihitung dari kekuatan infantri TOTAL
            // (garnisun + pasukan yang sedang di
            // lapangan). Di v5.5 sasarannya hanya dari
            // garnisun, jadi begitu infantri bot keluar
            // bertarung sasarannya runtuh ke nol dan
            // latih kuda berhenti selamanya — bot tak
            // pernah mengeluarkan kavaleri (laporan
            // pemain, diperbaiki v5.6).
            val mampuLatih = kubu.emas - 5_000L
            if (mampuLatih >= 5_000L) {
                val kekuatanInf = k.garnisun +
                    (kubu.pasukan?.kolam ?: 0L)
                if (k.antreanLatihKuda <= 0L &&
                    k.garnisunKuda < kekuatanInf / 3L
                ) {
                    pesanLatih(
                        kubu,
                        min(10_000L, mampuLatih / 2L),
                        berkuda = true
                    )
                } else if (k.antreanLatih <= 0L) {
                    pesanLatih(
                        kubu, min(15_000L, mampuLatih)
                    )
                }
            }
            // Diplomasi & solidaritas sekutu (v4).
            perilakuAliansi(kubu, k)
            val penyerangKerajaan = kubus
                .filter { it !== kubu }
                .flatMap { it.semuaPasukan() }
                .filter {
                    !it.musnah &&
                        !beraliansi(it.kubu, kubu) &&
                        hypot(it.x - k.x, it.y - k.y) <
                        JANGKAUAN_KERAJAAN + 60f
                }
            // Tak ada pasukan INFANTRI di luar: urus
            // kontingen yang menetap di sekutu, atau
            // deploy infantri bila garnisun cukup kuat
            // dan kerajaan sedang aman. Ambang menurut
            // gaya (v5): Barbar cepat keluar, Bertahan
            // menimbun garnisun.
            if (kubu.pasukan == null) {
                val g = kubu.kontingen
                if (g != null) {
                    if (k.diserang ||
                        (!g.tuanRumah.diserang &&
                            Random.nextFloat() < 0.05f)
                    ) {
                        keluarDariKerajaanSekutu(kubu)
                    }
                } else {
                    val ambangKeluar = when (kubu.gayaMain) {
                        GAYA_BARBAR -> 35_000L
                        GAYA_BERTAHAN -> 85_000L
                        else -> 55_000L
                    }
                    val ambangKeluarEfektif = ambangKeluar
                    if (k.garnisun >= ambangKeluarEfektif &&
                        penyerangKerajaan.isEmpty() &&
                        !fasePembangunan &&
                        !modeBerkembang(kubu) &&
                        !perdamaianAktif() &&
                        kubu.postur == POSTUR_PERANG
                    ) {
                        keluarKerajaan(kubu)
                    }
                }
            }
            // Deploy BERKUDA bot (v5.5): garnisun kuda
            // cukup & kerajaan aman -> kavaleri keluar
            // mendampingi infantri. Ambang DITURUNKAN
            // di v5.6: angka lama (25–60 rb) tak pernah
            // tercapai karena sasaran latih kuda bot
            // maksimal ±1/3 garnisun infantri yang
            // hover di 12–28 rb — ambang kini di bawah
            // sasaran itu supaya benar-benar keluar.
            if (kubu.pasukanKuda == null) {
                val ambangKuda = when (kubu.gayaMain) {
                    GAYA_BARBAR -> 8_000L
                    GAYA_BERTAHAN -> 20_000L
                    else -> 12_000L
                }
                val ambangKudaEfektif = ambangKuda
                if (k.garnisunKuda >= ambangKudaEfektif &&
                    penyerangKerajaan.isEmpty() &&
                    !fasePembangunan &&
                    !modeBerkembang(kubu) &&
                    !perdamaianAktif() &&
                    kubu.postur == POSTUR_PERANG
                ) {
                    keluarKerajaanKuda(kubu)
                }
            }
            // Perintah tempur untuk SETIAP pasukan
            // kubu ini yang sedang di lapangan.
            for (p in kubu.semuaPasukan()) {
                aiPerintahPasukan(
                    kubu, k, p, penyerangKerajaan
                )
            }
        }
    }

    /**
     * Perintah AI untuk SATU pasukan lapangan
     * (v5.5): dipakai infantri maupun berkuda —
     * membela kerajaan, mundur bila lemah, berburu
     * pasukan lebih lemah, mengepung kastil yang
     * sanggup ditembus, atau berkelana.
     */
    private fun aiPerintahPasukan(
        kubu: Kubu, k: Kerajaan, p: PasukanLapangan,
        penyerangKerajaan: List<PasukanLapangan>
    ) {
        if (p.kabur) {
            // Sedang mundur: masuk bila sudah sampai.
            if (hypot(p.x - k.x, p.y - k.y) < JARAK_MASUK) {
                p.kabur = false
                masukKerajaanPasukan(p)
            }
            return
        }
        if (penyerangKerajaan.isNotEmpty()) {
            // PULANG MEMBELA kerajaan.
            val terdekat = penyerangKerajaan.minByOrNull {
                hypot(it.x - p.x, it.y - p.y)
            }!!
            if (hypot(p.x - k.x, p.y - k.y) >
                JANGKAUAN_KERAJAAN
            ) {
                p.sasaranPasukan = null
                p.sasaranKerajaan = null
                p.targetX = k.x
                p.targetY = k.y
                p.punyaTarget = true
            } else if (p.kolam > terdekat.kolam * 0.8) {
                p.sasaranPasukan = terdekat
                p.sasaranKerajaan = null
            } else if (hypot(p.x - k.x, p.y - k.y) <
                JARAK_MASUK
            ) {
                masukKerajaanPasukan(p)
            } else {
                // Cegat penyerang di tengah jalan.
                p.sasaranPasukan = null
                p.sasaranKerajaan = null
                p.targetX = terdekat.x
                p.targetY = terdekat.y
                p.punyaTarget = true
            }
            return
        }
        // FASE PEMBANGUNAN (v7.0): sebelum era
        // klan bot TIDAK berburu/mengepung —
        // pasukan di lapangan pulang & masuk
        // garnisun; semua sibuk membangun.
        if (fasePembangunan) {
            p.sasaranPasukan = null
            p.sasaranKerajaan = null
            p.sasaranHoly = false
            if (hypot(p.x - k.x, p.y - k.y) <
                JARAK_MASUK
            ) {
                masukKerajaanPasukan(p)
            } else {
                p.targetX = k.x
                p.targetY = k.y
                p.punyaTarget = true
            }
            return
        }
        if (p.bertarung) return
        // EVENT PERDAMAIAN (v8.12) & POSTUR
        // NON-PERANG (v8.13): perintah
        // kepung / rebut takhta yang sedang
        // berjalan pun DIBATALKAN — tak ada
        // serangan baru selama masa damai
        // atau selama postur bot ini bukan
        // PERANG.
        if (perdamaianAktif() ||
            kubu.postur == POSTUR_EKONOMI ||
            kubu.postur == POSTUR_TUMBUH
        ) {
            p.sasaranKerajaan = null
            p.sasaranHoly = false
        }
        // BACA SITUASI (v8.6): batalkan
        // kepungan yang sudah mustahil —
        // pertahanan target kini MELEBIHI
        // kekuatan kita (diperkuat selagi
        // kita di jalan), atau target kini
        // BERPERISAI (kastilnya habis
        // teleport): pulang & selamatkan
        // pasukan, jangan dibuang percuma.
        val kepungIni = p.sasaranKerajaan
        if (kepungIni != null &&
            (perisaiAktif(kepungIni.kubu) ||
                poolPertahananTotal(kepungIni) >
                p.kolam)
        ) {
            p.sasaranKerajaan = null
            p.targetX = k.x
            p.targetY = k.y
            p.punyaTarget = true
            if (hypot(p.x - k.x, p.y - k.y) <
                JARAK_MASUK
            ) {
                masukKerajaanPasukan(p)
            }
            return
        }
        // Buru BARBAR (v7.2): hadiah emasnya
        // menggiurkan — kebanyakan bot menyikat
        // gerombolan terdekat yang masih sanggup
        // dikalahkannya, sebelum memburu pasukan
        // kerajaan lain & Holy.
        val barbarSasaran = p.sasaranBarbar
        if (barbarSasaran != null) {
            if (!barbarSasaran.musnah) return
            p.sasaranBarbar = null
        }
        val jangkauanBarbar = when (kubu.gayaMain) {
            GAYA_BARBAR -> 2_600f
            GAYA_BERTAHAN -> 1_200f
            else -> 2_200f
        }
        val barbarDekat = barbarans
            .filter { !it.musnah }
            .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
        if (barbarDekat != null &&
            hypot(barbarDekat.x - p.x, barbarDekat.y - p.y) <
                jangkauanBarbar &&
            barbarDekat.kolam <
                (p.kolam * 13L / 10L).coerceAtLeast(1L)
        ) {
            perintahSerangBarbar(p, barbarDekat)
            return
        }
        // Lemah tanpa bertarung: pulang mengisi
        // garnisun. (v8.13: ambang mundur
        // dinaikkan 25% -> 40% — pemain
        // manusia menarik pasukannya SEBELUM
        // hancur lebur; sisa pasukan yang
        // pulang bisa disembuhkan & dipakai
        // lagi, yang memaksa sampai 25%
        // biasanya pulang tinggal nama.)
        val batasMundur = 0.40
        if (p.kolam < p.kolamDeploy * batasMundur) {
            p.sasaranPasukan = null
            p.sasaranKerajaan = null
            p.targetX = k.x
            p.targetY = k.y
            p.punyaTarget = true
            if (hypot(p.x - k.x, p.y - k.y) < JARAK_MASUK) {
                masukKerajaanPasukan(p)
            }
            return
        }
        // TOLONG SEKUTU (v8.6): kastil
        // sekutu sedang diserang & pasukan
        // kita cukup kuat & sedang bebas —
        // berangkat membela; tiba di sana ia
        // menetap sebagai kontingen lewat
        // perilakuAliansi.
        if (!p.sasaranHoly &&
            p.sasaranPasukan == null &&
            p.sasaranKerajaan == null &&
            p.kolam >= 20_000L
        ) {
            val sekutuKena = daftarSekutu(kubu)
                .filter { it.kerajaan.diserang }
                .minByOrNull {
                    hypot(
                        it.kerajaan.x - p.x,
                        it.kerajaan.y - p.y
                    )
                }
            if (sekutuKena != null &&
                hypot(
                    sekutuKena.kerajaan.x - p.x,
                    sekutuKena.kerajaan.y - p.y
                ) < 3_000f
            ) {
                p.targetX = sekutuKena.kerajaan.x
                p.targetY = sekutuKena.kerajaan.y
                p.punyaTarget = true
                return
            }
        }
        // MODE BERKEMBANG (v8.9): kerajaan
        // yang jauh lebih lemah dari
        // rata-rata peta TIDAK menyerang
        // siapa pun — pasukannya PULANG &
        // bertahan di rumah sambil kerajaan
        // menambang, melatih & menabung
        // sampai kuat. Membela diri (di
        // atas) & menolong sekutu (tepat di
        // atas) tetap berjalan; berburu
        // barbar yang jauh lebih lemah pun
        // sudah lewat di atas. Perang hanya
        // bila sudah percaya diri.
        if (modeBerkembang(kubu)) {
            p.sasaranPasukan = null
            p.sasaranKerajaan = null
            p.sasaranHoly = false
            if (hypot(p.x - k.x, p.y - k.y) <
                JARAK_MASUK
            ) {
                masukKerajaanPasukan(p)
            } else {
                p.targetX = k.x
                p.targetY = k.y
                p.punyaTarget = true
            }
            return
        }
        // EVENT PERDAMAIAN (v8.12) & POSTUR
        // EKONOMI/TUMBUH (v8.13): bot TIDAK
        // memulai serangan apa pun —
        // pasukannya PULANG, kerajaannya
        // fokus menambang, melatih,
        // menyembuhkan & menabung sampai
        // posturnya berubah jadi PERANG.
        // Yang tetap berjalan (di atas):
        // membela diri, menolong sekutu
        // yang diserang, berburu barbar —
        // yang mulai duluan tetap dilawan.
        if (perdamaianAktif() ||
            kubu.postur == POSTUR_EKONOMI ||
            kubu.postur == POSTUR_TUMBUH
        ) {
            p.sasaranPasukan = null
            p.sasaranKerajaan = null
            p.sasaranHoly = false
            if (hypot(p.x - k.x, p.y - k.y) <
                JARAK_MASUK
            ) {
                masukKerajaanPasukan(p)
            } else {
                p.targetX = k.x
                p.targetY = k.y
                p.punyaTarget = true
            }
            return
        }
        // LEBUR KE RALLY BERJALAN (v8.7):
        // rally sekutu sedang lewat di dekat
        // pasukan bebas kita — sesekali
        // pasukan melebur masuk
        // memperkuatnya di tengah jalan.
        if (!p.kabur &&
            p.sasaranKerajaan == null &&
            p.sasaranPasukan == null &&
            p.kolam >= 10_000L &&
            Random.nextFloat() < 0.5f &&
            gabungRallyBerjalan(p)
        ) {
            return
        }
        // HOLY (v7.0): sesekali bot berangkat
        // merebut Holy bila sudah terbuka & bukan
        // miliknya / milik sekutu klannya.
        if (p.sasaranHoly) return
        if (layakBerangkatLK(p) &&
            tick - kubu.tikHolyTerakhir > 1_800L &&
            Random.nextFloat() < 0.35f
        ) {
            val pemilikH = holyPemilik()
            if (pemilikH !== kubu &&
                (pemilikH == null ||
                    !beraliansi(kubu, pemilikH))
            ) {
                perintahSerangHoly(p)
                kubu.tikHolyTerakhir = tick
                return
            }
        }
        // Berburu: pasukan lebih lemah terdekat…
        val musuhLapangan = kubus
            .filter { it !== kubu }
            .flatMap { it.semuaPasukan() }
            .filter {
                !it.musnah && !beraliansi(it.kubu, kubu)
            }
        // Keberanian & jangkauan berburu menurut
        // gaya (v5): Barbar berani melawan yang
        // lebih besar dari jauh, Bertahan hanya
        // yang dekat & lemah, Licik hanya yang
        // jauh lebih lemah.
        val faktorBerani = when (kubu.gayaMain) {
            GAYA_BARBAR -> 1.3
            GAYA_BERTAHAN -> 0.7
            GAYA_LICIK -> 0.6
            else -> 1.0
        }
        val jangkauBerburu = when (kubu.gayaMain) {
            GAYA_BARBAR -> 2200f
            GAYA_BERTAHAN -> 900f
            GAYA_LICIK -> 1800f
            else -> 1500f
        }
        val faktorBeraniTotal = faktorBerani
        val jangkauBerburuTotal = jangkauBerburu
        val mangsa = musuhLapangan
            .filter {
                it.kolam < p.kolam * 2L &&
                    hypot(it.x - p.x, it.y - p.y) <
                    jangkauBerburuTotal
            }
            .filter { calon ->
                // BACA SITUASI (v8.6): jangan
                // nilai mangsa dari besarnya
                // saja — hitung DUKUNGAN di
                // sekitarnya: pasukan musuh
                // lain di dekatnya, plus
                // separuh pertahanan kastilnya
                // bila ia berlindung di rumah.
                // Dulu bot menyerbu pasukan
                // "lebih lemah" yang berdiri di
                // samping garnisun raksasanya —
                // bunuh diri.
                var dukungan = 0L
                for (lain in musuhLapangan) {
                    if (lain === calon) continue
                    if (hypot(
                            lain.x - calon.x,
                            lain.y - calon.y
                        ) < JARAK_TEMPUR * 1.5f
                    ) {
                        dukungan += lain.kolam
                    }
                }
                if (hypot(
                        calon.x -
                            calon.kubu.kerajaan.x,
                        calon.y -
                            calon.kubu.kerajaan.y
                    ) < JANGKAUAN_KERAJAAN
                ) {
                    dukungan +=
                        poolPertahananTotal(
                            calon.kubu.kerajaan
                        ) / 2L
                }
                calon.kolam + dukungan <
                    p.kolam * faktorBeraniTotal
            }
            .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
        if (mangsa != null) {
            p.sasaranPasukan = mangsa
            p.sasaranKerajaan = null
            return
        }
        // …atau kepung kerajaan terlemah yang sanggup
        // ditembus (pertahanannya < 85% kekuatan kita).
        val faktorKepung = when (kubu.gayaMain) {
            GAYA_BARBAR -> 1.25
            GAYA_BERTAHAN -> 0.8
            GAYA_LICIK -> 0.7
            else -> 1.0
        }
        // Pasca-era klan (v8.0, keluhan pengguna:
        // penyerangan terlalu barbar): ambang
        // kepung DIPERKETAT 25% — bot hanya
        // mengepung kastil yang jelas lebih lemah,
        // dan tiap bot berjedah ±2 menit antar
        // perintah kepung baru. Perang antar klan
        // tetap ada, tapi tak lagi tanpa henti.
        // BERPIKIR DUA KALI (v8.10, perintah
        // pengguna): kepung SOLO kini hanya
        // bila TELAK — pertahanan target <
        // ±41% kekuatan pasukan (Seimbang,
        // era klan): korban kepung separuh
        // MATI PERMANEN, jadi duel pool yang
        // "menang tipis" tetap bunuh diri
        // pelan-pelan. Kastil yang lebih
        // keras dari itu urusan RALLY klan
        // (lihat perilakuAliansi), bukan
        // solo. Ditambah jeda ragu di bawah.
        val faktorKepungTotal = faktorKepung *
            (if (eraKlanDimulai) 0.75 else 1.0) *
            0.55
        val kerajaanMangsa = kubus
            .filter {
                it !== kubu && !it.kerajaan.hancur &&
                    !beraliansi(kubu, it) &&
                    !perisaiAktif(it)
            }
            .map { it.kerajaan }
            .filter {
                poolPertahananTotal(it) <
                    p.kolam * faktorKepungTotal
            }
            .minByOrNull {
                poolPertahananTotal(it)
            }
        if (kerajaanMangsa != null &&
            (!eraKlanDimulai ||
                tick - kubu.tikKepungTerakhir > 3_600L) &&
            // Ragu sesaat (v8.10): lebih dari
            // separuh kesempatan, bot memilih
            // tidak jadi mengepung solo.
            Random.nextFloat() < 0.45f
        ) {
            p.sasaranKerajaan = kerajaanMangsa
            p.sasaranPasukan = null
            kubu.tikKepungTerakhir = tick
            return
        }
        // Berkelana.
        if (Random.nextFloat() < 0.30f) {
            p.sasaranPasukan = null
            p.sasaranKerajaan = null
            p.targetX = (p.x +
                (Random.nextFloat() - 0.5f) * 1300f)
                .coerceIn(120f, DUNIA - 120f)
            p.targetY = (p.y +
                (Random.nextFloat() - 0.5f) * 1300f)
                .coerceIn(120f, DUNIA - 120f)
            p.punyaTarget = true
        }
    }

/**
     * Perilaku aliansi bot (v4): sesekali membentuk
     * aliansi baru (ke pemain hanya saat terdesak atau
     * lebih lemah — permintaannya tertunda menunggu
     * jawaban pemain), mengirim bantuan ke sekutu yang
     * diserang, menghadiahkan emas ke sekutu termiskin,
     * dan masuk ke kerajaan sekutu yang diserang bila
     * pasukannya kebetulan dekat.
     */
    private fun perilakuAliansi(kubu: Kubu, k: Kerajaan) {
        // KLAN (v6.0): pemimpin klan yang belum penuh
        // mengundang kerajaan tak-berklan terkuat
        // yang belum diundang siapa pun (jeda ±15
        // detik per undangan); bot yang diundang
        // menimbang undangannya di giliran
        // keputusannya sendiri.
        if (eraKlanDimulai) {
            // (v8.15) Pemimpin bot memutuskan
            // permintaan gabung yang masuk.
            if (pemimpinKah(kubu)) {
                prosesPermintaanKlan(kubu)
            }
            if (pemimpinKah(kubu) &&
                anggotaKlan(kubu.klanId).size <
                MAKS_ANGGOTA_KLAN &&
                tick - kubu.tikUndangKlanTerakhir > 450L
            ) {
                val target = kubus
                    .filter {
                        it !== kubu && it.klanId == 0 &&
                            !it.kerajaan.hancur &&
                            (it.pemain ||
                                it.indeks !in undanganBot)
                    }
                    .maxByOrNull { powerKubu(it) }
                if (target != null) {
                    undangKeKlan(kubu, target)
                    kubu.tikUndangKlanTerakhir = tick
                }
            }
            val undangan = undanganBot[kubu.indeks]
            if (kubu.klanId == 0 && undangan != null) {
                if (botTerimaUndanganKlan(kubu, undangan)) {
                    gabungKlan(kubu, undangan)
                } else {
                    undanganBot.remove(kubu.indeks)
                }
            }
            // (v8.15) Bot tanpa klan kini
            // MINTA IJIN ke klan terkuat
            // yang belum penuh (keputusan
            // di tangan pemimpinnya) —
            // menggantikan gabung seketika
            // v8.0. Anggota klan yang jauh
            // lebih lemah kadang PINDAH ke
            // klan terkuat (tetap seketika:
            // ia berpindah, bukan melamar).
            if (kubu.klanId == 0 && undangan == null &&
                Random.nextFloat() < 0.25f
            ) {
                val tujuan = namaKlan.keys
                    .filter {
                        anggotaKlan(it).size <
                            MAKS_ANGGOTA_KLAN
                    }
                    .maxByOrNull { powerKlan(it) }
                if (tujuan != null) {
                    mintaGabungKlan(kubu, tujuan)
                }
            } else if (kubu.klanId != 0 &&
                !pemimpinKah(kubu) &&
                Random.nextFloat() < 0.08f
            ) {
                val terkuat = namaKlan.keys
                    .filter {
                        it != kubu.klanId &&
                            anggotaKlan(it).size <
                            MAKS_ANGGOTA_KLAN
                    }
                    .maxByOrNull { powerKlan(it) }
                if (terkuat != null &&
                    powerKlan(terkuat) >
                    powerKlan(kubu.klanId) * 2L
                ) {
                    keluarKlanUmum(kubu)
                    gabungKlan(kubu, terkuat)
                }
            }
        }
        // Bantuan & emas sekutu (v8.3, anti-spam
        // atas perintah pengguna): jumlahnya
        // DIBESARKAN (bantuan 30 rb, emas 25 rb)
        // dan dijaga jeda bersama ±3 menit +
        // minimum di kirimEmas/kirimBantuan —
        // dulu bantuan 10 rb & emas 5 rb tanpa
        // jeda emas sama sekali memenuhi peta.
        val sekutuDiserang = daftarSekutu(kubu)
            .firstOrNull { it.kerajaan.diserang }
        if (sekutuDiserang != null &&
            k.garnisun >= 80_000L
        ) {
            kirimBantuan(kubu, sekutuDiserang, 30_000L)
        }
        if (kubu.emas >= 120_000L &&
            !modeBerkembang(kubu) &&
            kubu.postur != POSTUR_EKONOMI &&
            Random.nextFloat() < 0.25f
        ) {
            val miskin = daftarSekutu(kubu)
                .minByOrNull { it.emas }
            if (miskin != null &&
                miskin.emas <= kubu.emas - 30_000L
            ) {
                kirimEmas(kubu, miskin, 25_000L)
            }
        }
        // Pasukan mana pun yang kebetulan dekat
        // sekutu yang diserang menetap membantunya.
        for (p in kubu.semuaPasukan()) {
            if (p.musnah) continue
            val tuan = daftarSekutu(kubu).firstOrNull {
                it.kerajaan.diserang &&
                    hypot(p.x - it.kerajaan.x, p.y - it.kerajaan.y) <
                    JARAK_MASUK
            }
            if (tuan != null) {
                masukKerajaanSekutuPasukan(p, tuan)
                break
            }
        }
        // Rally (v4.3): gabung rally sekutu yang sedang
        // dibentuk bila garnisun cukup (pilihan AI sendiri,
        // 40% garnisunnya); sesekali bentuk rally sendiri
        // ke kastil musuh dengan pertahanan terlemah.
        // (v8.11) Termasuk rally yang SUDAH
        // berangkat: sumbangan bot akan
        // mengejar & melebur di jalan.
        val rallySekutu = rallies.firstOrNull {
            it.pembentuk !== kubu &&
                beraliansi(kubu, it.pembentuk)
        }
        if (rallySekutu != null &&
            rallyMelibatkan(kubu) == null &&
            !modeBerkembang(kubu) &&
            !perdamaianAktif() &&
            kubu.postur == POSTUR_PERANG &&
            k.garnisun >= 45_000L &&
            Random.nextFloat() < 0.5f
        ) {
            gabungRally(
                kubu, rallySekutu,
                (k.garnisun * 0.4).toLong()
            )
        } else if (rallyMelibatkan(kubu) == null &&
            !modeBerkembang(kubu) &&
            !perdamaianAktif() &&
            kubu.postur == POSTUR_PERANG &&
            daftarSekutu(kubu).isNotEmpty() &&
            k.garnisun >= 70_000L &&
            tick - kubu.tikRallyTerakhir >
            if (totalKekuatan(kubu) >=
                rataRataKekuatan()
            ) {
                3_600L
            } else {
                6_000L
            } &&
            // (v8.10) Menyerang kastil lebih
            // baik LEWAT RALLY: bot kuat
            // (di atas rata-rata peta) jauh
            // lebih sering membentuk rally;
            // yang biasa pun dinaikkan.
            Random.nextFloat() <
            if (totalKekuatan(kubu) >=
                rataRataKekuatan()
            ) {
                0.15f
            } else {
                0.08f
            }
        ) {
            // Sasaran rally (v8.10): utamakan
            // kastil yang terlalu keras untuk
            // dikepung solo (pertahanannya
            // >= 45% kekuatan total kita) —
            // memang untuk itulah rally ada;
            // bila tak ada, kastil terlemah.
            val semuaMusuh = kubus.filter {
                it !== kubu && !it.kerajaan.hancur &&
                    !beraliansi(kubu, it) &&
                    !perisaiAktif(it)
            }
            val layakRally = semuaMusuh.filter {
                poolPertahananTotal(it.kerajaan) >=
                    totalKekuatan(kubu) * 45L / 100L
            }
            val sasaran = layakRally
                .ifEmpty { semuaMusuh }
                .minByOrNull {
                    poolPertahananTotal(it.kerajaan)
                }
            if (sasaran != null) {
                bentukRally(
                    kubu, sasaran.kerajaan, null,
                    (k.garnisun * 0.45).toLong()
                )
            }
        }
    }

    /** Pasukan tanpa kerajaan: bertarung bebas sampai akhir. */
    private fun aiLiar(p: PasukanLapangan) {
        if (p.bertarung || p.kabur) return
        val mangsa = kubus
            .filter { it !== p.kubu }
            .flatMap { it.semuaPasukan() }
            .filter {
                !it.musnah && it.kolam < p.kolam &&
                    !beraliansi(it.kubu, p.kubu)
            }
            .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
        if (mangsa != null) {
            p.sasaranPasukan = mangsa
        } else if (Random.nextFloat() < 0.3f) {
            p.targetX = (p.x + (Random.nextFloat() - 0.5f) * 1200f)
                .coerceIn(120f, DUNIA - 120f)
            p.targetY = (p.y + (Random.nextFloat() - 0.5f) * 1200f)
                .coerceIn(120f, DUNIA - 120f)
            p.punyaTarget = true
        }
    }

    // ===== Visual prajurit (data untuk penggambar) =====

    private fun sinkronkanVisual(p: PasukanLapangan) {
        // Jaring pengaman (v5.2): pasukan hidup tanpa
        // daftar prajurit visual = tak tergambar.
        if (p.prajurit.isEmpty() && p.kolam > 0L) {
            isiPrajuritVisual(p)
        }
        val target = MesinPerang.targetHidup(p.kolam, p.kolamDeploy)
        val hidupList = p.prajurit.filter { it.keadaan == HIDUP }
        var perlu = hidupList.size - target
        if (perlu <= 0) return
        perlu = min(perlu, 10)
        val depan = hidupList.filter { it.slot < 12 }.shuffled()
        val belakang = hidupList.filter { it.slot >= 12 }.shuffled()
        var iD = 0
        var iB = 0
        while (perlu > 0) {
            val dariDepan = iD < depan.size &&
                (iB >= belakang.size || Random.nextFloat() < 0.72f)
            val korban = if (dariDepan) {
                depan[iD++]
            } else if (iB < belakang.size) {
                belakang[iB++]
            } else {
                break
            }
            korban.keadaan = JATUH
            korban.jatuhProg = 0f
            korban.matiSisa = 80
            perlu--
        }
        val tersisa = p.prajurit.filter { it.keadaan == HIDUP }
            .sortedBy { it.slot }
        tersisa.forEachIndexed { i, pr ->
            pr.slot = i
            val (sx, sy) = slotUntuk(p.berkuda, i)
            pr.tx = sx
            pr.ty = sy
        }
        // Pusatkan blok yang tersisa di titik pasukan
        // (v4.4.1): slot diisi dari baris belakang, jadi
        // tanpa pemusatan ini pasukan yang menyusut
        // menggumpal di belakang — baris depannya
        // kosong dan ia tampak jauh dari musuh.
        if (tersisa.isNotEmpty()) {
            var mx = 0f
            var my = 0f
            for (pr in tersisa) {
                mx += pr.tx
                my += pr.ty
            }
            mx /= tersisa.size
            my /= tersisa.size
            for (pr in tersisa) {
                pr.tx -= mx
                pr.ty -= my
            }
        }
    }

    /**
     * Jangkauan baris terdepan formasi dari titik
     * tengah pasukan (untuk jarak berhenti tempur
     * yang mengikuti ukuran formasi, v4.4.1).
     */
    private fun jangkauanDepan(p: PasukanLapangan): Float {
        val hidup = p.prajurit.count { it.keadaan == HIDUP }
        if (hidup <= 0) return 0f
        val baris = (hidup + 5) / 6
        return (baris - 1) * 13f
    }

    private fun kilatkan(p: PasukanLapangan) {
        val depan = p.prajurit.filter {
            it.keadaan == HIDUP && it.slot < 6
        }
        repeat(min(3, depan.size)) {
            if (depan.isNotEmpty()) {
                depan[Random.nextInt(depan.size)].kilat = 3
            }
        }
    }

    private fun perbaruiPrajuritPasukan(p: PasukanLapangan) {
        for (pr in p.prajurit) {
            if (pr.kilat > 0) pr.kilat--
            when (pr.keadaan) {
                HIDUP -> {
                    pr.ox += (pr.tx - pr.ox) * 0.14f
                    pr.oy += (pr.ty - pr.oy) * 0.14f
                }
                JATUH -> {
                    if (pr.jatuhProg < 1f) {
                        pr.jatuhProg = min(1f, pr.jatuhProg + 0.13f)
                    } else if (pr.matiSisa > 0) {
                        pr.matiSisa--
                        if (pr.matiSisa == 0) pr.keadaan = HILANG
                    }
                }
            }
        }
    }

    private fun tambahPartikel(x: Float, y: Float) {
        partikels.add(
            Partikel(
                x + (Random.nextFloat() - 0.5f) * 70f,
                y + (Random.nextFloat() - 0.5f) * 70f,
                (Random.nextFloat() - 0.5f) * 1.6f,
                -Random.nextFloat() * 1.5f,
                15 + Random.nextInt(13), 3f + Random.nextFloat() * 5f
            )
        )
        if (partikels.size > 160) {
            partikels.subList(0, partikels.size - 160).clear()
        }
    }

    private fun perbaruiProyektilPartikel() {
        val itPr = proyektils.iterator()
        while (itPr.hasNext()) {
            val pr = itPr.next()
            pr.umur++
            if (pr.umur > 10) itPr.remove()
        }
        val itP = partikels.iterator()
        while (itP.hasNext()) {
            val p = itP.next()
            p.x += p.vx
            p.y += p.vy
            p.vy += 0.04f
            if (--p.sisa <= 0) itP.remove()
        }
    }

    private fun cekAkhir() {
        // v7.0 (perintah pengguna): TIDAK ADA lagi
        // kerajaan yang hancur — benteng yang HP-nya
        // habis TELEPORT ke tempat lain, pulih &
        // berperisai. Maka tak ada akhir permainan
        // lewat kehancuran: pertempuran berjalan
        // terus (perebutan Holy & puncak
        // leaderboard adalah tujuannya), dan
        // kemajuan tersimpan untuk dilanjutkan.
    }

    private fun putarSudut(
        saatIni: Float,
        sasaran: Float,
        maksLangkah: Float
    ): Float {
        val duaPi = (Math.PI * 2).toFloat()
        var selisih = (sasaran - saatIni) % duaPi
        if (selisih > Math.PI) selisih -= duaPi
        if (selisih < -Math.PI) selisih += duaPi
        return saatIni + selisih.coerceIn(-maksLangkah, maksLangkah)
    }
}
