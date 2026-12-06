package com.ikram.riseofwars

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

/**
 * LAYAR PERTARUNGAN Rise Of Wars: HUD atas (pasukanmu,
 * sisa pasukan di peta, waktu) + [PetaView] yang menjalankan
 * seluruh simulasi. Hasil akhir dicatat ke [DataWars] dan
 * ditutup dialog hasil: main lagi atau kembali ke menu.
 */
class BattleActivity : AppCompatActivity() {

    private lateinit var arena: PetaView
    private lateinit var tvPasukan: TextView
    private lateinit var tvSisa: TextView
    private lateinit var tvWaktu: TextView
    private var sudahSelesai: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_battle)
        DataWars.muat(this)

        arena = findViewById(R.id.arenaPeta)
        tvPasukan = findViewById(R.id.tvPasukanKamu)
        tvSisa = findViewById(R.id.tvSisaBattle)
        tvWaktu = findViewById(R.id.tvWaktuBattle)

        arena.onBerubah = { segarkanHud() }
        arena.onSelesai = { menang, peringkat -> selesai(menang, peringkat) }
        arena.mulai()
        segarkanHud()
    }

    override fun onPause() {
        arena.berhenti()
        DataWars.simpan(this)
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (!sudahSelesai) arena.mulai()
    }

    private fun segarkanHud() {
        if (sudahSelesai) return
        tvPasukan.text =
            "🔵 ${MesinPerang.formatAngka(arena.kolamPemain())}"
        tvSisa.text = "👥 ${arena.jumlahHidup()} pasukan"
        val d = arena.detikBerlalu()
        tvWaktu.text = "⏱️ ${d / 60}:${"%02d".format(d % 60)}"
    }

    private fun selesai(menang: Boolean, peringkat: Int) {
        if (sudahSelesai) return
        sudahSelesai = true
        val detik = arena.detikBerlalu()
        DataWars.catatHasil(menang, peringkat, detik)
        DataWars.simpan(this)
        val waktu = "${detik / 60}:${"%02d".format(detik % 60)}"
        val pesan = if (menang) {
            "Pasukanmu adalah yang TERAKHIR berdiri di peta!\n" +
                "Sisa pasukan: " +
                MesinPerang.formatAngka(arena.kolamPemain()) +
                " • Waktu: $waktu"
        } else {
            "Pasukanmu musnah — peringkat #$peringkat dari 10.\n" +
                "Pasukan terkuat tersisa: ${arena.namaJuara()} • " +
                "Waktu bertahan: $waktu"
        }
        if (isFinishing) return
        AlertDialog.Builder(this)
            .setTitle(
                if (menang) "🏆 KEMENANGAN!" else "💀 PASUKANMU MUSNAH"
            )
            .setMessage(pesan)
            .setCancelable(false)
            .setPositiveButton("🔁 Main Lagi") { _, _ -> recreate() }
            .setNegativeButton("🏠 Menu Utama") { _, _ -> finish() }
            .show()
    }
}
