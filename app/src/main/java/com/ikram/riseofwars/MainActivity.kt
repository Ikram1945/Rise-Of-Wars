package com.ikram.riseofwars

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

/**
 * MENU UTAMA Rise Of Wars — layar pertama yang dilihat
 * pemain (perintah pengguna: JANGAN langsung bertempur).
 * Dari sini pemain membaca riwayat perangnya dan menekan
 * MULAI PERTARUNGAN untuk masuk ke peta.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var tvStatistik: TextView
    private lateinit var btnMulai: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        DataWars.muat(this)

        tvStatistik = findViewById(R.id.tvStatistikWars)
        btnMulai = findViewById(R.id.btnMulai)
        btnMulai.setOnClickListener {
            startActivity(Intent(this, BattleActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnCara).setOnClickListener {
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
        // Daftar kekayaan pemain (v5.1): koin &
        // pasukan profil yang ikut dari permainan ke
        // permainan, menang maupun kalah.
        val profil = if (DataWars.profilAda) {
            "🪙 Koinmu: " +
                MesinPerang.formatAngka(DataWars.koinProfil) +
                " • 👥 Pasukanmu: " +
                MesinPerang.formatAngka(
                    DataWars.pasukanProfil
                ) +
                if (DataWars.adaKeadaan()) {
                    "\n⏸️ Ada pertempuran yang belum " +
                        "selesai — muat ulang untuk " +
                        "melanjutkannya."
                } else {
                    ""
                } + "\n\n"
        } else {
            ""
        }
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
                    "luas berisi 16 kerajaan. SEMUA saling serang — " +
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
                    "pasukan lewat 🏰 MENU KERAJAAN (tombol kastil kanan bawah) — 1 emas per " +
                    "prajurit, selesai 100 prajurit tiap 2 detik, " +
                    "langsung masuk garnisun. Bot juga menjarah " +
                    "dan berlatih, jadi jangan biarkan emasmu " +
                    "menganggur untuk dirampas.\n\n" +
                    "❤️‍🩹 Kerajaan yang sedang tidak diserang " +
                    "memperbaiki HP-nya perlahan — pengepungan " +
                    "harus ditekan terus.\n\n" +
                    "🤝 ALIANSI: KETUK kerajaan lain untuk " +
                    "membuka menunya — minta aliansi, jawab " +
                    "permintaan, kirim emas, kirim bantuan. " +
                    "Sekutu TIDAK bisa saling serang (maks 3 " +
                    "sekutu), ditandai 🤝 dan cincin hijau. " +
                    "Bot juga beraliansi satu sama lain dan " +
                    "bisa memintamu.\n\n" +
                    "🐫 KONVOI: kiriman emas & bantuan berjalan " +
                    "di peta sebagai rombongan ber-HP (HP-nya " +
                    "tampil di label & bilah di atasnya) — " +
                    "musuh di jalan bisa menghancurkannya dan " +
                    "merampas emasnya. Kirim emas HANYA bisa " +
                    "ke sekutu, lewat menu kerajaannya.\n\n" +
                    "🚩 RALLY: serangan gabungan aliansimu! " +
                    "Dari panel kastil musuh (tombol Rally di " +
                    "samping Aliansi) atau panel pasukan musuh " +
                    "yang kau ketuk di peta: bentuk rally " +
                    "dengan sumbangan garnisunmu, sekutu bebas " +
                    "gabung dengan jumlah sesukanya — pasukan " +
                    "mereka berjalan ke kastilmu, 1 menit " +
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
                    "keluarkan garnisunmu lagi. Tapi kerajaan " +
                    "HANCUR = tersingkir.\n\n" +
                    "🏆 Menang = hancurkan semua kerajaan musuh. " +
                    "Kalah = kerajaanmu yang hancur."
            )
            .setPositiveButton("Siap Perang!", null)
            .show()
    }
}
