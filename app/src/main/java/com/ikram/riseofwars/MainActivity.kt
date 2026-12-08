package com.ikram.riseofwars

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration

/**
 * MENU UTAMA Rise Of Wars — layar pertama yang dilihat
 * pemain (perintah pengguna: JANGAN langsung bertempur).
 * Sejak v5.2 tampilannya ALA DALAM-GAME: di belakang
 * panel menu berjalan pertempuran demo bot-vs-bot yang
 * digambar mesin libGDX yang sama (MenuGame), bukan
 * layout Android polos. Di sini pemain membaca daftar
 * koin & pasukannya, riwayat perangnya, dan menekan
 * MULAI PERTARUNGAN / MUAT ULANG untuk masuk ke peta.
 */
class MainActivity : AndroidApplication() {

    private lateinit var tvStatistik: TextView
    private lateinit var btnMulai: Button
    private var menuGame: MenuGame? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        DataWars.muat(this)

        // Latar pertempuran demo ala dalam-game (v5.2).
        try {
            val game = MenuGame()
            menuGame = game
            val config = AndroidApplicationConfiguration().apply {
                useAccelerometer = false
                useCompass = false
                useGyroscope = false
            }
            val viewGl = initializeForView(game, config)
            findViewById<FrameLayout>(R.id.wadahGlMenu)
                .addView(viewGl)
        } catch (t: Throwable) {
            // libGDX gagal mulai — menu tetap berfungsi
            // di atas latar polos layout.
            menuGame = null
        }

        tvStatistik = findViewById(R.id.tvStatistikWars)
        btnMulai = findViewById(R.id.btnMulai)
        btnMulai.setOnClickListener {
            startActivity(Intent(this, BattleActivity::class.java))
        }
        findViewById<Button>(R.id.btnCara).setOnClickListener {
            tampilCara()
        }
        tampilkan()
        tampilkanJejakCrash()
    }

    /**
     * Bila pembukaan sebelumnya berakhir crash, RowApp
     * menyimpan jejaknya — tampilkan di sini supaya bisa
     * difoto/dikirim, lalu hapus setelah dibaca.
     */
    private fun tampilkanJejakCrash() {
        val trace = RowApp.ambilTrace(this) ?: return
        AlertDialog.Builder(this)
            .setTitle("📋 Jejak crash terakhir")
            .setMessage(trace)
            .setCancelable(false)
            .setPositiveButton("Sudah kufoto, hapus") { _, _ ->
                RowApp.hapusTrace(this)
            }
            .setNegativeButton("Biarkan dulu") { _, _ -> }
            .show()
    }

    override fun onResume() {
        super.onResume()
        DataWars.muat(this)
        tampilkan()
    }

    override fun onPause() {
        DataWars.simpan(this)
        super.onPause()
    }

    private fun tampilkan() {
        // Tombol mulai (v5.1): selama ada pertempuran
        // yang belum selesai, tulisannya MUAT ULANG —
        // permainan baru belum bisa dimulai.
        btnMulai.text = if (DataWars.adaKeadaan()) {
            "▶️ MUAT ULANG"
        } else {
            "▶️ MULAI PERTARUNGAN"
        }
        // Daftar kekayaan pemain (v5.1, selalu tampil
        // sejak v5.2): koin & pasukan profil yang ikut
        // dari permainan ke permainan, menang maupun
        // kalah. Profil kosong = paket pemula yang
        // akan menjadi modal permainan pertama.
        val koinTampil = if (DataWars.profilAda) {
            DataWars.koinProfil
        } else {
            MesinPerang.EMAS_AWAL
        }
        val pasukanTampil = if (DataWars.profilAda) {
            DataWars.pasukanProfil
        } else {
            210_000L
        }
        val profil = "🪙 Koinmu: " +
            MesinPerang.formatAngka(koinTampil) +
            " • 👥 Pasukanmu: " +
            MesinPerang.formatAngka(pasukanTampil) +
            if (DataWars.adaKeadaan()) {
                "\n⏸️ Ada pertempuran yang belum " +
                    "selesai — muat ulang untuk " +
                    "melanjutkannya."
            } else {
                ""
            } + "\n\n"
        tvStatistik.text = profil + if (DataWars.totalMain == 0) {
            "Belum pernah bertempur. Peta menunggu jenderalnya."
        } else {
            val terbaik = if (DataWars.peringkatTerbaik > 0) {
                "#${DataWars.peringkatTerbaik}"
            } else {
                "-"
            }
            var teks = "Bertempur ${DataWars.totalMain}× • " +
                "Menang ${DataWars.totalMenang}× • " +
                "Peringkat terbaik $terbaik"
            if (DataWars.menangTercepat > 0) {
                teks += "\nKemenangan tercepat: " +
                    "${DataWars.menangTercepat / 60}:" +
                    "%02d".format(DataWars.menangTercepat % 60)
            }
            teks
        }
    }

    private fun tampilCara() {
        AlertDialog.Builder(this)
            .setTitle("📖 Cara Bermain")
            .setMessage(
                "Setiap pihak punya 🏰 KERAJAAN sendiri di peta " +
                    "luas KD 1945 berisi 100 kerajaan. SEMUA saling serang — " +
                    "tak ada teman.\n\n" +
                    "🖐️ SERET dari pasukanmu untuk bergerak. Seret " +
                    "tanah kosong untuk menggeser peta, cubit " +
                    "untuk zoom. Seret ke kerajaan musuh untuk " +
                    "MENGEPUNGnya.\n\n" +
                    "🏰 Pasukanmu bisa MASUK kerajaan (tombol di " +
                    "bawah, saat dekat kerajaanmu) menjadi " +
                    "garnisun, dan KELUAR lagi kapan pun. " +
                    "Kerajaan menembaki musuh dalam jangkauannya — " +
                    "kekuatannya = garnisun di dalamnya + senjata " +
                    "bawaannya. Makin ramai isinya, makin " +
                    "menakutkan kerajaannya.\n\n" +
                    "⚔️ Penyerang menggerus garnisun dan mencicil " +
                    "HP bangunan; kerajaan kosong runtuh 3× lebih " +
                    "cepat. Kerajaan juga merekrut pasukan " +
                    "perlahan.\n\n" +
                    "🪙 EMAS: setiap kerajaan menghasilkan emas " +
                    "terus-menerus, dan MENYERANG kerajaan lain " +
                    "mengalirkan sebagian harta korban ke " +
                    "penyerang — kerajaan yang runtuh menyerahkan " +
                    "separuh hartanya kepada para penyerang di " +
                    "sekitarnya.\n\n" +
                    "🎖️ LATIH: belanjakan emasmu untuk melatih " +
                    "pasukan lewat tombol 🎖️ di 🏰 MENU " +
                    "KERAJAAN — pilih dulu jenisnya: 🗡️ " +
                    "INFANTRI 1 emas per prajurit atau 🐎 " +
                    "BERKUDA 2 emas per prajurit (1,6× lebih " +
                    "cepat di peta!). Selesai 100 prajurit " +
                    "tiap 2 detik, masuk garnisun jenisnya. " +
                    "Ada juga ⚡ LATIH INSTAN (3× harga, " +
                    "langsung jadi). Kerajaanmu bisa " +
                    "mengeluarkan DUA pasukan sekaligus: " +
                    "infantri (ikon ⚔️) dan kavaleri (ikon " +
                    "🐎). Bot juga menjarah dan berlatih, " +
                    "jadi jangan biarkan emasmu menganggur " +
                    "untuk dirampas.\n\n" +
                    "🌱 AWAL PERMAINAN TENANG: di fase " +
                    "pembangunan (sebelum era klan), semua " +
                    "bot sibuk membangun kerajaan terkuat " +
                    "& mengumpulkan sumber daya — tidak " +
                    "ada yang menyerang lebih dulu. " +
                    "Manfaatkan untuk menambang & berlatih!\n\n" +
                    "🌀 TAK ADA KERAJAAN YANG MUSNAH: " +
                    "benteng yang HP-nya habis tidak " +
                    "hancur — kerajaannya TELEPORT ke " +
                    "tempat lain di peta, HP pulih penuh, " +
                    "dan menerima 🛡️ PERISAI 10 menit " +
                    "(tidak bisa diserang sama sekali; " +
                    "pasukannya di luar tetap bisa " +
                    "diserang, dan perisai RUNTUH bila " +
                    "pasukannya menyerang orang lain). " +
                    "Separuh hartanya dijarah penyerang " +
                    "sebagai harga kekalahan.\n\n" +
                    "👑 LOST KINGDOM: di tengah peta " +
                    "KD 1945 berdiri Takhta Raja yang " +
                    "ber-SHIELD dan tidak bisa " +
                    "diserang, KECUALI selama jendela " +
                    "5 menit di setiap akhir siklus " +
                    "1 jam — hanya saat itulah takhta " +
                    "bisa direbut; gagal, tunggu " +
                    "siklus berikutnya. Ketuk " +
                    "takhtanya untuk mengirim " +
                    "pasukanmu merebut (boleh " +
                    "diperintah lebih awal — " +
                    "pasukanmu menunggu di sana " +
                    "sampai shield turun). " +
                    "Penguasanya menjadi RAJA KD ini " +
                    "dan diberkati PERMANEN selama " +
                    "menguasainya: serang +20%, HP " +
                    "+20%, kecepatan +15%, +25 emas " +
                    "per tik, dan 50 rb emas seketika " +
                    "saat merebut.\n\n" +
                    "🏥 RUMAH SAKIT: korban bertarung di " +
                    "lapangan tidak mati — mereka masuk " +
                    "rumah sakit (menyerang kerajaan: separuh " +
                    "mati). Sembuhkan mereka dari 🏰 MENU " +
                    "KERAJAAN → 🏥, atur dua SeekBar (infantri " +
                    "& berkuda), 1 emas per 2 prajurit, " +
                    "instan. RS Lv 1 menampung 100 rb — " +
                    "penuh berarti korban berikutnya mati.\n\n" +
                    "🛡️ BRANKAS: buka 🏰 MENU KERAJAAN (ikon " +
                    "kastil kanan bawah) untuk melihat & " +
                    "meng-upgrade brankasmu. Emas sampai batas " +
                    "brankas TIDAK bisa dijarah musuh — Lv 1 " +
                    "melindungi 20 rb, tiap level ×5.\n\n" +
                    "⛏️ TAMBANG: ketuk tambang di peta untuk " +
                    "mengirim rombongan penambang dari " +
                    "garnisunmu — satu kerajaan boleh " +
                    "menambang di sampai 3 tempat " +
                    "sekaligus, dan ada 48 tambang " +
                    "tersebar di peta (satu tambang tetap hanya " +
                    "untuk SATU rombongan; rombongan lain " +
                    "yang datang akan BERTARUNG di " +
                    "dalamnya, yang menang yang " +
                    "menambang). Tiap prajurit membawa pulang " +
                    "maks 10 koin; koin masuk kas saat " +
                    "rombongan TIBA kembali di kerajaanmu — " +
                    "dan musuh bisa menyergapnya di jalan!\n\n" +
                    "💾 SIMPAN & MUAT ULANG: keluar di tengah " +
                    "pertempuran tidak menghapus apa pun — " +
                    "keadaan tersimpan utuh dan menu utama " +
                    "menampilkan MUAT ULANG untuk " +
                    "melanjutkannya persis dari terakhir. " +
                    "Koin & pasukan terakhirmu juga menjadi " +
                    "modal permainan berikutnya, menang " +
                    "maupun kalah.\n\n" +
                    "❤️‍🩹 Kerajaan yang sedang tidak diserang " +
                    "memperbaiki HP-nya perlahan — pengepungan " +
                    "harus ditekan terus.\n\n" +
                    "⚡ POWER & 🏆 LEADERBOARD: setiap " +
                    "kerajaan punya POWER = total serang " +
                    "seluruh pasukannya (1 infantri " +
                    "serang 10, 1 kavaleri serang 5 tapi " +
                    "lebih cepat). Ikon 🏆 membuka " +
                    "peringkat POWER semua kerajaan.\n\n" +
                    "🛡️ KLAN: di MENIT KE-10 permainan, " +
                    "ERA KLAN dimulai — 10 kerajaan " +
                    "ber-POWER tertinggi masing-masing " +
                    "MENDIRIKAN klan dan jadi pemimpinnya, " +
                    "lalu mengundang kerajaan di bawahnya " +
                    "bergabung (maks 10 kerajaan per " +
                    "klan). Kini BEBAS keluar masuk " +
                    "(v8.0): gabung langsung klan mana " +
                    "pun yang belum penuh dari menu " +
                    "🛡️ Klan — undangan tetap ada, tapi " +
                    "tak lagi wajib. Keluar pun bebas " +
                    "kapan pun; pemimpin yang keluar " +
                    "menyerahkan kepemimpinan ke " +
                    "anggota terkuat. Sesama " +
                    "anggota klan adalah SEKUTU: tidak " +
                    "bisa saling serang, bisa kirim " +
                    "emas/bantuan, menumpang bertahan & " +
                    "rally bersama. 👑 KELEBIHAN KETUA " +
                    "KLAN: pendapatan emas pasifnya " +
                    "2× lipat, dan ia menerima upeti " +
                    "5% dari hasil tambang semua " +
                    "anggotanya. Bot punya gaya main " +
                    "berbeda: Barbar, Bertahan, Licik, " +
                    "Seimbang.\n\n" +
                    "🐫 KONVOI: kiriman emas & bantuan berjalan " +
                    "di peta sebagai rombongan ber-HP (HP-nya " +
                    "tampil di label & bilah di atasnya) — " +
                    "musuh di jalan bisa menghancurkannya dan " +
                    "merampas emasnya. Kirim emas HANYA bisa " +
                    "ke sekutu, lewat profil kerajaannya.\n\n" +
                    "📜 MISI/QUEST (ikon 📜): selalu ada " +
                    "satu misi aktif — memburu pasukan " +
                    "musuh, menghancurkan HP benteng, " +
                    "menambang, melatih, atau mengalahkan " +
                    "BARBAR. Selesai = hadiah emas atau " +
                    "buff serang +15% selama ±3 menit, " +
                    "lalu misi baru muncul. Bot pun " +
                    "menjalankan misi yang sama!\n\n" +
                    "🪓 GEROMBOLAN BARBAR: pasukan liar " +
                    "merah karat yang berkeliaran di peta " +
                    "dan menyerang pasukan terdekat dari " +
                    "kerajaan mana pun. Ketuk mereka " +
                    "untuk memerintahkan pasukanmu " +
                    "memburunya — siapa yang paling " +
                    "banyak merusaknya saat ia tumbang " +
                    "menerima hadiah emas separuh " +
                    "kekuatannya. Bot juga sering " +
                    "memburu mereka.\n\n" +
                    "🚩 RALLY: serangan gabungan klanmu! " +
                    "Dari profil kastil musuh (tombol Rally) " +
                    "atau profil pasukan musuh " +
                    "yang kau ketuk di peta: bentuk rally " +
                    "dengan sumbangan garnisunmu, sekutu bebas " +
                    "gabung — jumlah sumbangannya diatur " +
                    "bebas memakai SEEKBAR — dan bila sekutu " +
                    "klanmu yang membentuk rally, muncul " +
                    "pemberitahuan di layarmu dengan tombol " +
                    "ikut. Pasukan " +
                    "mereka berjalan ke kastilmu, 3 menit " +
                    "berkumpul, lalu pasukan gabungan 🚩 " +
                    "berangkat menghajar target. Sisa " +
                    "selamatnya pulang ke para penyumbang.\n\n" +
                    "🛡️ PASUKAN BANTUAN: pasukanmu bisa MASUK " +
                    "kerajaan sekutu dan MENETAP di sana — " +
                    "tetap milikmu, ikut bertarung & berkurang " +
                    "saat kerajaan itu diserang, dan bisa kau " +
                    "TARIK pulang dengan sisa selamatnya. " +
                    "Tombol MASUK/KELUAR hanya muncul saat " +
                    "pasukanmu dekat kerajaan atau ada yang " +
                    "bisa ditarik.\n\n" +
                    "☠️ Pasukan lapangan musnah BUKAN kekalahan — " +
                    "keluarkan garnisunmu lagi.\n\n" +
                    "🏆 TUJUAN: jadilah kerajaan terkuat " +
                    "di 🏆 LEADERBOARD, pimpin klan " +
                    "terbesar, dan kuasai ✨ HOLY selama " +
                    "mungkin. Pertempuran tidak berakhir " +
                    "dengan eliminasi — ia berjalan terus " +
                    "dan tersimpan untuk dilanjutkan."
            )
            .setPositiveButton("Siap Perang!", null)
            .show()
    }
}
