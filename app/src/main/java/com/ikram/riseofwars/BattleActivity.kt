package com.ikram.riseofwars

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import android.app.AlertDialog
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.google.android.material.button.MaterialButton

/**
 * LAYAR PERTARUNGAN v2 — aktivitas libGDX (AndroidApplication)
 * yang menampung [RowGame] di dalam layout Android.
 *
 * Pembagian kerja yang disengaja: medan perang digambar
 * GPU oleh libGDX, sedangkan SEMUA teks hidup di lapisan
 * Android — HUD atas, 20 label pasukan/kerajaan yang
 * mengikuti posisinya di peta, bilah peristiwa, dan tombol
 * 🏰 MASUK / ⚔️ KELUAR KERAJAAN. Hasilnya medan secepat
 * libGDX dengan tipografi setajam aplikasi Android modern.
 */
class BattleActivity : AndroidApplication() {

    private lateinit var game: RowGame
    private lateinit var tvPasukan: TextView
    private lateinit var tvSisa: TextView
    private lateinit var tvWaktu: TextView
    private lateinit var tvInfo: TextView
    private lateinit var tvPeringatan: TextView
    private lateinit var btnMasuk: MaterialButton
    private lateinit var btnKeluar: MaterialButton
    private val labelViews = mutableListOf<TextView>()
    private val handler = Handler(Looper.getMainLooper())
    private var sudahSelesai: Boolean = false
    private var nomorPeristiwaTerakhir: Int = -1

    private val penyegar = object : Runnable {
        override fun run() {
            segarkanUi()
            if (!sudahSelesai) handler.postDelayed(this, 50L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DataWars.muat(this)
        setContentView(R.layout.activity_battle)

        tvPasukan = findViewById(R.id.tvPasukanKamu)
        tvSisa = findViewById(R.id.tvSisaBattle)
        tvWaktu = findViewById(R.id.tvWaktuBattle)
        tvInfo = findViewById(R.id.tvInfoBattle)
        tvPeringatan = findViewById(R.id.tvPeringatan)
        btnMasuk = findViewById(R.id.btnMasuk)
        btnKeluar = findViewById(R.id.btnKeluar)

        game = RowGame()
        game.onKesalahan = { t ->
            runOnUiThread { tampilkanError(t) }
        }
        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useGyroscope = false
        }
        try {
            val viewGl = initializeForView(game, config)
            findViewById<FrameLayout>(R.id.wadahGl).addView(viewGl)
        } catch (t: Throwable) {
            // libGDX gagal mulai (mis. libgdx.so tak ada di
            // APK) — tampilkan errornya, JANGAN force close.
            tampilkanError(t)
        }

        buatLabel()
        game.sim.onSelesai = { menang, peringkat ->
            runOnUiThread { selesai(menang, peringkat) }
        }
        btnMasuk.setOnClickListener {
            if (!game.sim.perintahMasukPemain()) {
                Toast.makeText(
                    this,
                    "Dekati dulu kerajaanmu untuk masuk",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        btnKeluar.setOnClickListener {
            if (!game.sim.perintahKeluarPemain()) {
                Toast.makeText(
                    this,
                    "Tak ada garnisun yang bisa keluar",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        handler.post(penyegar)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(penyegar)
        DataWars.simpan(this)
    }

    override fun onResume() {
        super.onResume()
        if (!sudahSelesai) {
            handler.removeCallbacks(penyegar)
            handler.post(penyegar)
        }
    }

    /** 20 label: per kubu satu label pasukan + satu kerajaan. */
    private fun buatLabel() {
        val lapisan = findViewById<FrameLayout>(R.id.lapisanLabel)
        for (kubu in game.sim.kubus) {
            repeat(2) { j ->
                val tv = TextView(this)
                tv.setBackgroundResource(R.drawable.bg_label)
                tv.setTextColor(Color.parseColor("#FFFFFF"))
                tv.textSize = 11f
                tv.gravity = Gravity.CENTER
                tv.setPadding(10, 4, 10, 4)
                tv.visibility = View.GONE
                tv.tag = if (j == 0) {
                    "pasukan:${kubu.indeks}"
                } else {
                    "kerajaan:${kubu.indeks}"
                }
                lapisan.addView(
                    tv,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT
                    )
                )
                labelViews.add(tv)
            }
        }
    }

    private fun segarkanUi() {
        val sim = game.sim
        tvPasukan.text =
            "🔵 ${MesinPerang.formatAngka(sim.kolamPemainTotal())}"
        tvSisa.text = "🏰 ${sim.kerajaanHidup()} kerajaan"
        val d = sim.detikBerlalu()
        tvWaktu.text = "⏱️ ${d / 60}:${"%02d".format(d % 60)}"
        val kerajaanPemain = sim.pemainKubu().kerajaan
        tvPeringatan.visibility =
            if (kerajaanPemain.diserang && !kerajaanPemain.hancur) {
                View.VISIBLE
            } else {
                View.GONE
            }
        btnMasuk.isEnabled = sim.pemainBisaMasuk()
        btnKeluar.isEnabled = sim.pemainBisaKeluar()
        if (sim.nomorPeristiwa != nomorPeristiwaTerakhir) {
            nomorPeristiwaTerakhir = sim.nomorPeristiwa
            if (sim.peristiwa.isNotEmpty()) {
                tvInfo.text = sim.peristiwa
            }
        }
        // Label-label mengikuti posisi dunia pasukan/kerajaan.
        val posisi = game.posisiLabel()
        if (posisi.size == labelViews.size) {
            for ((i, info) in posisi.withIndex()) {
                val tv = labelViews[i]
                val kubu = sim.kubus[i / 2]
                if (!info.tampil) {
                    tv.visibility = View.GONE
                    continue
                }
                tv.visibility = View.VISIBLE
                tv.text = if (i % 2 == 0) {
                    val p = kubu.pasukan
                    if (p == null) {
                        ""
                    } else {
                        "${kubu.nama}\n" +
                            MesinPerang.formatAngka(p.kolam)
                    }
                } else {
                    val k = kubu.kerajaan
                    if (k.hancur) {
                        "🏰 ${kubu.nama}\n💥 HANCUR"
                    } else {
                        "🏰 ${kubu.nama}\nHP " +
                            MesinPerang.formatAngka(k.hp) +
                            " • 👥 " +
                            MesinPerang.formatAngka(k.garnisun)
                    }
                }
                if (tv.measuredWidth > 0) {
                    tv.x = info.xLayar - tv.measuredWidth / 2f
                    tv.y = info.yLayar - tv.measuredHeight
                }
            }
        }
    }

    /**
     * Diagnostik FC: error ditampilkan sebagai dialog
     * berisi nama kelas + pesan + beberapa baris jejak,
     * supaya bisa difoto/dikirim — bukan hilang sebagai
     * force close tanpa keterangan.
     */
    private var errorDitampilkan: Boolean = false

    private fun tampilkanError(t: Throwable) {
        if (errorDitampilkan || isFinishing) return
        errorDitampilkan = true
        handler.removeCallbacks(penyegar)
        val jejak = t.stackTraceToString()
            .lines().take(7).joinToString("\n")
        AlertDialog.Builder(this)
            .setTitle("❌ Mesin permainan gagal mulai")
            .setMessage(
                "${t.javaClass.name}\n${t.message ?: ""}\n\n$jejak"
            )
            .setCancelable(false)
            .setPositiveButton("🏠 Menu Utama") { _, _ -> finish() }
            .show()
    }

    private fun selesai(menang: Boolean, peringkat: Int) {
        if (sudahSelesai) return
        sudahSelesai = true
        handler.removeCallbacks(penyegar)
        val detik = game.sim.detikBerlalu()
        DataWars.catatHasil(menang, peringkat, detik)
        DataWars.simpan(this)
        val waktu = "${detik / 60}:${"%02d".format(detik % 60)}"
        val pesan = if (menang) {
            "Semua kerajaan musuh telah HANCUR!\n" +
                "Total pasukanmu tersisa: " +
                MesinPerang.formatAngka(game.sim.kolamPemainTotal()) +
                " • Waktu: $waktu"
        } else {
            "KERAJAANMU HANCUR — peringkat #$peringkat dari 10.\n" +
                "Waktu bertahan: $waktu"
        }
        if (isFinishing) return
        AlertDialog.Builder(this)
            .setTitle(
                if (menang) "🏆 KEMENANGAN!" else "💥 KERAJAANMU HANCUR"
            )
            .setMessage(pesan)
            .setCancelable(false)
            .setPositiveButton("🔁 Main Lagi") { _, _ -> recreate() }
            .setNegativeButton("🏠 Menu Utama") { _, _ -> finish() }
            .show()
    }
}
