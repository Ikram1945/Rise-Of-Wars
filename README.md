# Rise Of Wars

Game strategi pertempuran pasukan untuk Android — terinspirasi
Rise of Kingdoms, dibangun murni dengan Kotlin + Canvas 2D
(tanpa engine, tanpa libGDX) untuk builder Android di HP
(CodeAssist/ApkBuild, format `module.toml`).

## Cara bermain

- **Menu utama** dulu — riwayat perangmu dan tombol
  **MULAI PERTARUNGAN** (tidak langsung masuk pertempuran).
- Peta dunia 3600×3600 berisi **10 pasukan bebas**: pasukanmu
  (biru, 160.000) dan 9 pasukan AI (90–380 ribu) yang
  **semua saling serang** — tidak ada yang berteman.
- Seret dari pasukanmu untuk bergerak, seret tanah kosong
  untuk menggeser kamera, cubit untuk zoom. Ada minimap.
- Pasukan yang bertemu langsung bertempur: kolam angka
  mereka saling menggerus (yang digambar hanya ±28 prajurit
  perwakilan per pasukan, beranimasi penuh — menusuk,
  berjatuhan, barisan belakang maju mengisi).
- Berbaris menyerbu membangun **momentum** → bonus kerusakan
  saat tabrakan. **Dikeroyok** dua pihak melelehkan pasukan
  dua kali lebih cepat. Pasukan AI yang runtuh **kabur** ke
  tepi peta.
- Menang = jadilah pasukan terakhir yang berdiri.

## Struktur

- `MainActivity` — menu utama (layout ala RoK: biru malam + emas)
- `BattleActivity` + `PetaView` — layar dan mesin pertempuran
- `MesinPerang` — matematika kolam/korban/rout (murni, teruji)
- `DataWars` — riwayat pemain + daftar pasukan AI

Build: buka proyek di CodeAssist/ApkBuild (compileSdk 36,
minSdk 26), lalu build seperti biasa.
