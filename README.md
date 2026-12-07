# Rise Of Wars

Game strategi pertempuran kerajaan untuk Android — terinspirasi
Rise of Kingdoms. Simulasi murni Kotlin, render GPU dengan
**libGDX 1.14.2**, untuk builder Android di HP
(CodeAssist/ApkBuild, format `module.toml`).

## Cara bermain

- **Menu utama** dulu — riwayat perangmu dan tombol
  **MULAI PERTARUNGAN** (tidak langsung masuk pertempuran).
- Peta dunia 3600×3600 berisi **10 kubu**, dan setiap kubu
  punya **🏰 KERAJAAN** sendiri: bangunan ber-HP 500.000
  dengan garnisun di dalamnya. Semua saling serang —
  tidak ada yang berteman.
- Seret dari pasukanmu untuk bergerak, seret tanah kosong
  untuk menggeser kamera, cubit untuk zoom.
- Pasukanmu bisa **MASUK** kerajaanmu menjadi garnisun dan
  **KELUAR** lagi kapan pun. Kerajaan menembaki musuh dalam
  jangkauan — kekuatannya = garnisun + senjata bawaan, jadi
  makin ramai isinya makin menakutkan.
- Pertempuran memakai **kolam angka**: yang bertarung
  sesungguhnya adalah angka ratusan ribu, yang digambar
  hanya prajurit perwakilan. Berbaris menyerbu membangun
  **momentum**; dikeroyok melelehkan pasukan lebih cepat;
  AI yang runtuh kabur pulang ke kerajaannya.
- **🪙 Ekonomi (v3):** setiap kerajaan menghasilkan emas.
  Menyerang kerajaan lain **menjarah** sebagian harta
  korban, dan kerajaan yang runtuh menyerahkan separuh
  hartanya kepada para penyerang di sekitarnya. Emas
  dipakai **🎖️ MELATIH** pasukan: 1 emas per prajurit,
  selesai 100 prajurit tiap 2 detik, masuk garnisun.
  Bot juga menjarah dan berlatih.
- Pasukan lapangan musnah **bukan** kekalahan — keluarkan
  garnisun lagi. **Kerajaan hancur = tersingkir.**
  Menang = hancurkan semua kerajaan musuh.
- **🤝 Aliansi (v4):** ketuk kerajaan lain untuk membuka
  menunya — minta/terima/tolak aliansi (maks 3 sekutu),
  kirim emas, kirim bantuan. Sekutu tidak bisa saling
  serang dan ditandai 🤝 + cincin hijau; ada peringatan
  saat kerajaan sekutu diserang. Kiriman berjalan sebagai
  **konvoi ber-HP** yang bisa diserang musuh di jalan.
  HP kerajaan pulih perlahan selama tidak diserang.
  Layar pertempuran tampil **landscape**.
- **✨ Animasi hidup & label lengkap (v4.4,
  RISE-WARS-V4.4):** animasi menusuk untuk semua
  prajurit + percikan benturan, goyangan langkah,
  debu barisan, kastil bergetar saat diserang,
  barisan rally menipis sesuai sisa kolam. Label
  konvoi/rally diperbaiki: 12 slot konvoi + 2 rally,
  berprioritas milik pemain.
- **🚩 Rally & HP konvoi (v4.3, RISE-WARS-V4.3):**
  konvoi menampilkan HP-nya (label jumlah + bilah HP;
  kolam konvoi adalah HP-nya dan ia bisa diserang di
  jalan). **Rally** = serangan gabungan aliansi:
  bentuk dari panel kastil musuh (tombol Rally di
  samping Aliansi) atau panel pasukan musuh yang
  diketuk di peta; sekutu bebas gabung dengan
  sumbangan bebas (berjalan ke kastil pembentuk
  sebagai konvoi), pembentukan 1 menit, lalu pasukan
  gabungan berbendera 🚩 berangkat menyerang; sisa
  selamatnya pulang proporsional ke penyumbang.
  AI juga bisa membentuk & gabung rally.
- **🛡️ Kontingen bantuan (v4.1):** pasukan yang masuk
  kerajaan sekutu menetap sebagai pasukan bantuan —
  tetap milik pengirimnya, ikut bertarung & berkurang
  proporsional saat kerajaan itu diserang, dan bisa
  **ditarik pulang** dengan sisa selamatnya. Tombol
  MASUK/KELUAR **kontekstual**: hanya muncul saat
  pasukan dekat kerajaan atau ada yang bisa ditarik.
  Kirim emas hanya ke sekutu, lewat menu kerajaannya.
- **🎛️ UI ramping & MASUK pasti bekerja (v4.2,
  RISE-WARS-V4.2):** semua tombol kini **ikon melayang
  kecil** (46dp) dan info jadi panel mini melayang —
  peta memenuhi layar dan tampil lebih kecil (zoom
  awal 1.45). Bug tombol MASUK mati (status
  `enabled=false` lengket dari layout lama) dibasmi.
  MASUK sekarang: radius langsung 260, dan dari jauh
  pasukan **baris masuk sendiri** dengan kecepatan
  penuh walau sedang diserang. Menu kerajaan bukan
  lagi dialog Android — **panel melayang ala
  dalam-game**, lengkap untuk semua kerajaan termasuk
  kerajaanmu sendiri (Masuk/Keluar/Latih, aliansi,
  kirim emas/bantuan dengan pilihan jumlah di panel).

## Struktur

- `MainActivity` — menu utama (layout ala RoK: biru malam + emas)
- `RowApp` — penangkap crash global (jejak tampil di menu)
- `BattleActivity` — layar pertempuran (tuan rumah libGDX,
  semua teks adalah overlay Android)
- `RowGame` — renderer libGDX (ShapeRenderer)
- `SimDunia` — seluruh simulasi: pasukan, kerajaan, AI,
  ekonomi (tanpa dependensi libGDX, teruji di rig)
- `MesinPerang` — matematika kolam/korban/jarahan (murni)
- `DataWars` — riwayat pemain + daftar pasukan AI

Build: buka proyek di CodeAssist/ApkBuild (compileSdk 36,
minSdk 26), lalu build seperti biasa. Dependensi libGDX
termasuk natives `gdx-platform` arm — tanpa itu `libgdx.so`
tidak ikut dan game tidak bisa jalan.
