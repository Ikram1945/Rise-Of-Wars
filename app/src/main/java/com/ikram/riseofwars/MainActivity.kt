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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        DataWars.muat(this)

        tvStatistik = findViewById(R.id.tvStatistikWars)
        findViewById<MaterialButton>(R.id.btnMulai).setOnClickListener {
            startActivity(Intent(this, BattleActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnCara).setOnClickListener {
            tampilCara()
        }
        tampilkan()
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
        tvStatistik.text = if (DataWars.totalMain == 0) {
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
                "Kau memimpin 🔵 PASUKANMU (160.000) di peta luas " +
                    "berisi 10 pasukan. SEMUA saling serang — tak " +
                    "ada teman.\n\n" +
                    "🖐️ SERET dari pasukanmu untuk memerintahkannya " +
                    "bergerak. Seret tanah kosong untuk menggeser " +
                    "peta, cubit untuk zoom.\n\n" +
                    "⚔️ Pasukan yang bertemu langsung bertempur: " +
                    "angka mereka saling menggerus sampai satu " +
                    "musnah atau kabur. Berbaris menyerbu membangun " +
                    "🔥 momentum — tabrakan bermomentum memberi " +
                    "bonus kerusakan.\n\n" +
                    "☠️ Hati-hati DIKEROYOK: diserang dua pihak " +
                    "sekaligus melelehkan pasukanmu dua kali " +
                    "lebih cepat. Biarkan musuh saling menghabiskan, " +
                    "lalu sapu yang tersisa.\n\n" +
                    "🏆 Menang = jadilah pasukan terakhir yang " +
                    "berdiri di peta."
            )
            .setPositiveButton("Siap Perang!", null)
            .show()
    }
}
