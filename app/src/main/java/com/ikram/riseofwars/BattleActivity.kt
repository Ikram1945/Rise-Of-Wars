package com.ikram.riseofwars

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import android.app.AlertDialog
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration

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
    private lateinit var btnMasuk: Button
    private lateinit var btnKeluar: Button
    private lateinit var btnLatih: Button
    private lateinit var panelKerajaan: View
    private lateinit var tvMenuJudul: TextView
    private lateinit var tvMenuStatus: TextView
    private lateinit var tvMenuInfo: TextView
    private lateinit var btnMenuA: Button
    private lateinit var btnMenuB: Button
    private lateinit var btnMenuC: Button
    private lateinit var btnMenuD: Button
    private lateinit var barisJumlah: View
    private lateinit var btnJumlah1: Button
    private lateinit var btnJumlah2: Button
    private lateinit var btnJumlah3: Button

    /** Indeks kubu yang panel menunya sedang terbuka
     *  (-1 = panel tertutup). */
    private var menuIndeks: Int = -1

    /** Indeks kubu yang PASUKANNYA sedang dibuka di
     *  panel (mode panel pasukan, v4.3; -1 = bukan). */
    private var menuIndeksPasukan: Int = -1

    /** 0 = tanpa pilihan jumlah, 1 = kirim emas,
     *  2 = kirim bantuan pasukan. */
    private var menuModeJumlah: Int = 0
    private var jumlahPilihan: LongArray = longArrayOf()
    private var aksiMenuA: (() -> Unit)? = null
    private var aksiMenuB: (() -> Unit)? = null
    private var aksiMenuC: (() -> Unit)? = null
    private var aksiMenuD: (() -> Unit)? = null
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
        btnLatih = findViewById(R.id.btnLatih)
        panelKerajaan = findViewById(R.id.panelKerajaan)
        tvMenuJudul = findViewById(R.id.tvMenuJudul)
        tvMenuStatus = findViewById(R.id.tvMenuStatus)
        tvMenuInfo = findViewById(R.id.tvMenuInfo)
        btnMenuA = findViewById(R.id.btnMenuA)
        btnMenuB = findViewById(R.id.btnMenuB)
        btnMenuC = findViewById(R.id.btnMenuC)
        btnMenuD = findViewById(R.id.btnMenuD)
        barisJumlah = findViewById(R.id.barisJumlah)
        btnJumlah1 = findViewById(R.id.btnJumlah1)
        btnJumlah2 = findViewById(R.id.btnJumlah2)
        btnJumlah3 = findViewById(R.id.btnJumlah3)
        findViewById<Button>(R.id.btnMenuTutup)
            .setOnClickListener { tutupPanel() }
        btnMenuA.setOnClickListener { aksiMenuA?.invoke() }
        btnMenuB.setOnClickListener { aksiMenuB?.invoke() }
        btnMenuC.setOnClickListener { aksiMenuC?.invoke() }
        btnMenuD.setOnClickListener { aksiMenuD?.invoke() }
        btnJumlah1.setOnClickListener { kirimJumlah(0) }
        btnJumlah2.setOnClickListener { kirimJumlah(1) }
        btnJumlah3.setOnClickListener { kirimJumlah(2) }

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
        game.onKetukKerajaan = { indeks ->
            runOnUiThread { bukaPanelKerajaan(indeks) }
        }
        game.onKetukPasukan = { indeks ->
            runOnUiThread { bukaPanelPasukan(indeks) }
        }
        btnMasuk.setOnClickListener {
            if (!game.sim.perintahMasukPemain() &&
                !game.sim.perintahMasukSekutuPemain()
            ) {
                Toast.makeText(
                    this,
                    "Tidak ada kerajaan kawan yang " +
                        "bisa dimasuki",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        btnKeluar.setOnClickListener {
            val sim = game.sim
            if (sim.kontingenPemain() != null) {
                sim.perintahTarikKontingenPemain()
            } else if (!sim.perintahKeluarPemain()) {
                Toast.makeText(
                    this,
                    "Tak ada garnisun yang bisa keluar",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        btnLatih.setOnClickListener { dialogLatih() }
        handler.post(penyegar)
    }

    /** Format durasi ringkas: "45 dtk" / "8 mnt 20 dtk". */
    private fun formatDurasi(detik: Long): String =
        if (detik < 60L) {
            "$detik dtk"
        } else {
            "${detik / 60} mnt ${detik % 60} dtk"
        }

    /**
     * Dialog pilihan paket latihan (v3): biaya 1 emas
     * per prajurit, selesai 1 unit (100 prajurit) per
     * 2 detik, mengalir masuk garnisun kerajaanmu.
     * Sejak v4.6 dialog ini juga menulis RINCIAN
     * antrean: berapa prajurit yang sudah dipesan
     * tapi belum jadi, dan perkiraan waktu selesainya
     * (permintaan pengguna).
     */
    private fun dialogLatih() {
        val sim = game.sim
        if (sim.pemainKubu().kerajaan.hancur) {
            Toast.makeText(
                this,
                "Kerajaanmu sudah hancur — tak bisa melatih",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val emas = sim.emasPemain()
        val antre = sim.antreanLatihPemain()
        val rincianAntre = if (antre > 0L) {
            "📋 Antrean latihan: " +
                MesinPerang.formatAngka(antre) +
                " prajurit belum jadi (±" +
                formatDurasi((antre + 49L) / 50L) +
                " lagi)"
        } else {
            "📋 Antrean latihan kosong"
        }
        val paket = longArrayOf(1_000L, 5_000L, 25_000L, emas)
        val label = arrayOf(
            "Latih 1.000 prajurit — 🪙 1.000 — ±20 detik",
            "Latih 5.000 prajurit — 🪙 5.000 — ±1 mnt 40 dtk",
            "Latih 25.000 prajurit — 🪙 25.000 — ±8 mnt 20 dtk",
            "Latih dengan SEMUA emas (" +
                "🪙 ${MesinPerang.formatAngka(emas)})"
        )
        AlertDialog.Builder(this)
            .setTitle(
                "🎖️ Latih Pasukan — emasmu " +
                    "🪙 ${MesinPerang.formatAngka(emas)}"
            )
            .setMessage(rincianAntre)
            .setItems(label) { _, i ->
                val jumlah = paket[i]
                if (jumlah <= 0L || !sim.latihPemain(jumlah)) {
                    Toast.makeText(
                        this,
                        "Emasmu tak cukup untuk paket itu",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this,
                        "🎖️ ${MesinPerang.formatAngka(jumlah)} " +
                            "prajurit masuk antrean latihan",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNeutralButton("⚡ Instan") { _, _ ->
                dialogLatihInstan()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    /**
     * Dialog LATIH INSTAN (v4.6): seperti menu latih
     * biasa, tapi prajurit LANGSUNG JADI masuk garnisun
     * tanpa antre — biayanya 3× lipat (3 emas per
     * prajurit).
     */
    private fun dialogLatihInstan() {
        val sim = game.sim
        if (sim.pemainKubu().kerajaan.hancur) {
            Toast.makeText(
                this,
                "Kerajaanmu sudah hancur — tak bisa melatih",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val emas = sim.emasPemain()
        val per =
            MesinPerang.BIAYA_LATIH_INSTAN_PER_PRAJURIT
        val paket = longArrayOf(
            1_000L, 5_000L, 25_000L, emas / per
        )
        val label = arrayOf(
            "⚡ 1.000 prajurit — 🪙 " +
                MesinPerang.formatAngka(1_000L * per) +
                " — LANGSUNG JADI",
            "⚡ 5.000 prajurit — 🪙 " +
                MesinPerang.formatAngka(5_000L * per) +
                " — LANGSUNG JADI",
            "⚡ 25.000 prajurit — 🪙 " +
                MesinPerang.formatAngka(25_000L * per) +
                " — LANGSUNG JADI",
            "⚡ SEMUA emas (🪙 " +
                MesinPerang.formatAngka(emas) + " → " +
                MesinPerang.formatAngka(emas / per) +
                " prajurit)"
        )
        AlertDialog.Builder(this)
            .setTitle(
                "⚡ Latih Instan — 🪙 $per/prajurit — " +
                    "emasmu 🪙 ${MesinPerang.formatAngka(emas)}"
            )
            .setMessage(
                "Prajurit langsung masuk garnisun detik " +
                    "ini juga, tanpa antre."
            )
            .setItems(label) { _, i ->
                val jumlah = paket[i]
                if (jumlah <= 0L ||
                    !sim.latihInstanPemain(jumlah)
                ) {
                    Toast.makeText(
                        this,
                        "Emasmu tak cukup untuk paket itu",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this,
                        "⚡ ${MesinPerang.formatAngka(jumlah)} " +
                            "prajurit langsung bergabung " +
                            "ke garnisunmu!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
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
        // Label tambahan: 12 konvoi + 2 rally (v4.4,
        // diperbanyak dari 6+1 di v4.3), urutannya sama
        // dengan tambahan di RowGame.posisiLabel().
        repeat(14) { j ->
            val tv = TextView(this)
            tv.setBackgroundResource(R.drawable.bg_label)
            tv.setTextColor(Color.parseColor("#FFFFFF"))
            tv.textSize = 10f
            tv.gravity = Gravity.CENTER
            tv.setPadding(10, 4, 10, 4)
            tv.visibility = View.GONE
            tv.tag = if (j < 12) {
                "konvoi:$j"
            } else {
                "rally:${j - 12}"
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

    private fun segarkanUi() {
        val sim = game.sim
        tvPasukan.text =
            "🔵 ${MesinPerang.formatAngka(sim.kolamPemainTotal())}" +
                " • 🪙 ${MesinPerang.formatAngka(sim.emasPemain())}"
        val antre = sim.antreanLatihPemain()
        btnLatih.text = if (antre > 0L) "⏳" else "🎖️"
        tvSisa.text = "🏰 ${sim.kerajaanHidup()} kerajaan"
        val d = sim.detikBerlalu()
        tvWaktu.text = "⏱️ ${d / 60}:${"%02d".format(d % 60)}"
        val kerajaanPemain = sim.pemainKubu().kerajaan
        // Tombol ikon melayang (v4.2): MASUK tampil
        // selama pasukan lapanganmu ada dan ada
        // kerajaan kawan yang bisa dituju (menekannya
        // dari jauh = perintah baris masuk); ikonnya
        // 🤝 bila tujuan terdekat adalah sekutu.
        // KELUAR/TARIK tampil bila ada garnisun yang
        // bisa dikeluarkan atau kontingen yang bisa
        // ditarik. isEnabled dipaksa true: status
        // disabled dari layout lama pernah membuat
        // tombol tampil tapi kliknya mati.
        val targetMasuk = sim.kerajaanMasukTerdekatPemain()
        btnMasuk.visibility =
            if (targetMasuk != null) View.VISIBLE else View.GONE
        btnMasuk.isEnabled = true
        btnMasuk.text =
            if (targetMasuk != null && !targetMasuk.kubu.pemain) {
                "🤝"
            } else {
                "🏰"
            }
        val kontingen = sim.kontingenPemain()
        btnKeluar.visibility =
            if (kontingen != null || sim.pemainBisaKeluar()) {
                View.VISIBLE
            } else {
                View.GONE
            }
        btnKeluar.isEnabled = true
        btnKeluar.text =
            if (kontingen != null) "↩️" else "⚔️"
        // Umpan notifikasi ala RoK (v4): tiga kabar
        // terakhir bertumpuk, bukan satu baris berganti.
        if (sim.nomorPeristiwa != nomorPeristiwaTerakhir) {
            nomorPeristiwaTerakhir = sim.nomorPeristiwa
            tvInfo.text = sim.riwayatPeristiwa
                .takeLast(3)
                .joinToString("\n")
        }
        // Spanduk peringatan: kerajaanmu dulu, lalu sekutu.
        val sekutuDiserang = sim
            .daftarSekutu(sim.pemainKubu())
            .firstOrNull {
                it.kerajaan.diserang && !it.kerajaan.hancur
            }
        when {
            kerajaanPemain.diserang &&
                !kerajaanPemain.hancur -> {
                tvPeringatan.visibility = View.VISIBLE
                tvPeringatan.text = "⚠️ KERAJAANMU DISERANG!"
            }
            sekutuDiserang != null -> {
                tvPeringatan.visibility = View.VISIBLE
                tvPeringatan.text =
                    "⚠️ Kerajaan sekutu " +
                        "${sekutuDiserang.nama} diserang!"
            }
            else -> tvPeringatan.visibility = View.GONE
        }
        // Panel menu yang terbuka ikut hidup.
        if (menuIndeks >= 0 || menuIndeksPasukan >= 0) {
            segarkanPanel()
        }
        // Label-label mengikuti posisi dunia pasukan/kerajaan.
        val posisi = game.posisiLabel()
        if (posisi.size == labelViews.size) {
            for ((i, info) in posisi.withIndex()) {
                val tv = labelViews[i]
                if (!info.tampil) {
                    tv.visibility = View.GONE
                    continue
                }
                tv.visibility = View.VISIBLE
                if (i >= 20) {
                    // Label konvoi & rally: daftarnya dari
                    // helper yang sama dengan penggambar,
                    // jadi teks selalu menempel di unit
                    // yang benar (v4.4).
                    tv.text = if (i >= 32) {
                        val r = sim.rallyUntukLabel()
                            .getOrNull(i - 32)
                        if (r == null) {
                            ""
                        } else if (r.meluncur) {
                            "🚩 RALLY\n" +
                                MesinPerang.formatAngka(r.kolam)
                        } else {
                            "🚩 RALLY " +
                                MesinPerang.formatAngka(r.kolam) +
                                "\n⏳ " +
                                (r.tikSisa * 33 / 1000)
                                    .coerceAtLeast(0) +
                                " dtk"
                        }
                    } else {
                        val kv = sim.konvoiUntukLabel()
                            .getOrNull(i - 20)
                        if (kv == null) {
                            ""
                        } else {
                            "🐫 " +
                                MesinPerang.formatAngka(kv.kolam) +
                                (if (kv.muatanEmas > 0L) {
                                    " • 🪙 " +
                                        MesinPerang.formatAngka(
                                            kv.muatanEmas
                                        )
                                } else {
                                    ""
                                })
                        }
                    }
                    if (tv.measuredWidth > 0) {
                        tv.x = info.xLayar - tv.measuredWidth / 2f
                        tv.y = info.yLayar - tv.measuredHeight
                    }
                    continue
                }
                val kubu = sim.kubus[i / 2]
                val sekutu = !kubu.pemain &&
                    sim.beraliansi(sim.pemainKubu(), kubu)
                tv.text = if (i % 2 == 0) {
                    val p = kubu.pasukan
                    if (p == null) {
                        ""
                    } else {
                        (if (sekutu) "🤝 " else "") +
                            "${kubu.nama}\n" +
                            MesinPerang.formatAngka(p.kolam)
                    }
                } else {
                    val k = kubu.kerajaan
                    if (k.hancur) {
                        "🏰 ${kubu.nama}\n💥 HANCUR"
                    } else {
                        "🏰 ${kubu.nama}" +
                            (if (sekutu) " 🤝" else "") +
                            "\nHP " +
                            MesinPerang.formatAngka(k.hp) +
                            " • 👥 " +
                            MesinPerang.formatAngka(
                                k.garnisun + k.tamuTotal()
                            ) +
                            "\n🪙 " +
                            MesinPerang.formatAngka(kubu.emas)
                    }
                }
                if (tv.measuredWidth > 0) {
                    tv.x = info.xLayar - tv.measuredWidth / 2f
                    tv.y = info.yLayar - tv.measuredHeight
                }
            }
        }
    }

    private fun kabarToast(teks: String) {
        Toast.makeText(this, teks, Toast.LENGTH_SHORT).show()
    }

    // ===== Panel menu kerajaan ala dalam-game (v4.2) =====
    // Menggantikan dialog Android: panel melayang di
    // layar pertempuran, isinya hidup (disegarkan
    // bersama UI) dan aksinya mengikuti konteks —
    // kerajaan sendiri, sekutu, peminta aliansi, musuh.

    private fun bukaPanelKerajaan(indeks: Int) {
        if (sudahSelesai) return
        val target = game.sim.kubus.getOrNull(indeks) ?: return
        if (target.kerajaan.hancur) {
            kabarToast("Kerajaan ${target.nama} sudah runtuh")
            return
        }
        menuIndeks = indeks
        menuIndeksPasukan = -1
        menuModeJumlah = 0
        panelKerajaan.visibility = View.VISIBLE
        segarkanPanel()
    }

    /** Panel untuk pasukan lapangan yang diketuk
     *  (v4.3): info + tombol RALLY untuk musuh. */
    private fun bukaPanelPasukan(indeks: Int) {
        if (sudahSelesai) return
        val target = game.sim.kubus.getOrNull(indeks) ?: return
        if (target.pasukan == null) return
        menuIndeksPasukan = indeks
        menuIndeks = -1
        menuModeJumlah = 0
        panelKerajaan.visibility = View.VISIBLE
        segarkanPanel()
    }

    private fun tutupPanel() {
        menuIndeks = -1
        menuIndeksPasukan = -1
        menuModeJumlah = 0
        panelKerajaan.visibility = View.GONE
    }

    private fun aturTombolMenu(
        btn: Button, teks: String?, aksi: (() -> Unit)?
    ): (() -> Unit)? {
        if (teks == null) {
            btn.visibility = View.GONE
            return null
        }
        btn.visibility = View.VISIBLE
        btn.isEnabled = true
        btn.text = teks
        return aksi
    }

    private fun segarkanPanel() {
        if (menuIndeksPasukan >= 0) {
            segarkanPanelPasukan()
            return
        }
        if (menuIndeks < 0) return
        val sim = game.sim
        val target = sim.kubus.getOrNull(menuIndeks)
        if (target == null || target.kerajaan.hancur) {
            tutupPanel()
            return
        }
        val k = target.kerajaan
        val indeks = menuIndeks
        val kontingenDiSini = sim.kontingenPemain()
            ?.takeIf { it.tuanRumah === k }
        // Rally yang sedang DIBENTUK sekutu ini (v4.5):
        // pemain harus bisa ikut bergabung dari panel
        // kerajaan sekutu itu sendiri.
        val rallySekutu = sim.rallyMelibatkan(target)
            ?.takeIf {
                !it.meluncur && it.pembentuk === target &&
                    !it.kontribusi.containsKey(
                        sim.pemainKubu()
                    )
            }
        aksiMenuD = aturTombolMenu(btnMenuD, null, null)
        tvMenuJudul.text = "🏰 ${target.nama}"
        tvMenuStatus.text = when {
            target.pemain -> "🏰 KERAJAANMU"
            sim.pemainBeraliansiDengan(indeks) -> "🤝 SEKUTU"
            sim.adaPermintaanDari(indeks) ->
                "📩 MEMINTA ALIANSI DENGANMU"
            else -> "⚔️ MUSUH"
        }
        var info = "HP " +
            MesinPerang.formatAngka(k.hp) + " • 👥 " +
            MesinPerang.formatAngka(k.garnisun + k.tamuTotal()) +
            "\n🪙 " + MesinPerang.formatAngka(target.emas) +
            " • ⚔️ " +
            MesinPerang.formatAngka(sim.totalKekuatan(target))
        if (kontingenDiSini != null) {
            info += "\n🛡️ Bantuanmu di sini: " +
                MesinPerang.formatAngka(kontingenDiSini.kolam)
        }
        val rKeSini = sim.rallyMenujuKerajaan(k)
        if (rKeSini != null) {
            info += if (rKeSini.meluncur) {
                "\n🚩 RALLY MENUJU KE SINI: " +
                    MesinPerang.formatAngka(rKeSini.kolam)
            } else {
                "\n🚩 Rally dibentuk ke sini (" +
                    MesinPerang.formatAngka(rKeSini.kolam) +
                    " terkumpul)"
            }
        }
        if (target.pemain) {
            val rKu = sim.rallyMelibatkan(target)
            if (rKu != null && rKu.pembentuk === target &&
                !rKu.meluncur
            ) {
                info += "\n🚩 Rallymu: " +
                    MesinPerang.formatAngka(rKu.kolam) +
                    " • berangkat ±" +
                    (rKu.tikSisa * 33 / 1000)
                        .coerceAtLeast(0) +
                    " dtk"
            }
        }
        if (rallySekutu != null) {
            info += "\n🚩 ${target.nama} membentuk rally " +
                "ke ${rallySekutu.namaTarget()} (" +
                MesinPerang.formatAngka(rallySekutu.kolam) +
                ") • berangkat ±" +
                (rallySekutu.tikSisa * 33 / 1000)
                    .coerceAtLeast(0) +
                " dtk"
        }
        tvMenuInfo.text = info
        when {
            target.pemain -> {
                aksiMenuA = aturTombolMenu(
                    btnMenuA, "🏰 Masuk"
                ) {
                    if (!sim.perintahMasukPemain()) {
                        kabarToast(
                            "Tak ada pasukan lapanganmu " +
                                "di luar"
                        )
                    }
                }
                aksiMenuB = if (sim.kontingenPemain() != null) {
                    aturTombolMenu(btnMenuB, "↩️ Tarik") {
                        sim.perintahTarikKontingenPemain()
                    }
                } else {
                    aturTombolMenu(btnMenuB, "⚔️ Keluar") {
                        if (!sim.perintahKeluarPemain()) {
                            kabarToast("Garnisunmu kosong")
                        }
                    }
                }
                aksiMenuC = aturTombolMenu(
                    btnMenuC, "🎖️ Latih"
                ) { dialogLatih() }
                aksiMenuD = aturTombolMenu(
                    btnMenuD, "⚡ Latih Instan"
                ) { dialogLatihInstan() }
            }
            sim.adaPermintaanDari(indeks) -> {
                aksiMenuA = aturTombolMenu(
                    btnMenuA, "✅ Terima"
                ) {
                    if (sim.pemainTerimaAliansi(indeks)) {
                        kabarToast("🤝 Aliansi terbentuk!")
                    } else {
                        kabarToast(
                            "Gagal — sekutu salah satu " +
                                "pihak penuh (maks 3)"
                        )
                    }
                }
                aksiMenuB = aturTombolMenu(
                    btnMenuB, "❌ Tolak"
                ) { sim.pemainTolakAliansi(indeks) }
                aksiMenuC = aturTombolMenu(btnMenuC, null, null)
            }
            sim.pemainBeraliansiDengan(indeks) -> {
                aksiMenuA = aturTombolMenu(
                    btnMenuA, "🪙 Emas"
                ) { menuModeJumlah = 1; segarkanPanel() }
                aksiMenuB = aturTombolMenu(
                    btnMenuB, "⚔️ Bantuan"
                ) { menuModeJumlah = 2; segarkanPanel() }
                if (rallySekutu != null) {
                    aksiMenuD = aturTombolMenu(
                        btnMenuD, "🚩 Gabung Rally"
                    ) {
                        menuModeJumlah = 6
                        segarkanPanel()
                    }
                }
                aksiMenuC = if (kontingenDiSini != null) {
                    aturTombolMenu(btnMenuC, "↩️ Tarik") {
                        sim.perintahTarikKontingenPemain()
                    }
                } else {
                    aturTombolMenu(btnMenuC, "💔 Putus") {
                        sim.pemainPutusAliansi(indeks)
                        kabarToast("💔 Aliansi putus")
                    }
                }
            }
            else -> {
                aksiMenuA = aturTombolMenu(
                    btnMenuA, "🤝 Aliansi"
                ) {
                    if (sim.pemainMintaAliansi(indeks)) {
                        kabarToast("🤝 Aliansi terbentuk!")
                    } else {
                        kabarToast(
                            "Ditolak — ia merasa tak " +
                                "membutuhkanmu (lihat kabar)"
                        )
                    }
                }
                // Tombol RALLY di samping Aliansi
                // (permintaan pengguna, v4.3).
                val pemainK = sim.pemainKubu()
                aksiMenuB = when {
                    rKeSini != null && !rKeSini.meluncur &&
                        rKeSini.pembentuk !== pemainK &&
                        sim.beraliansi(
                            pemainK, rKeSini.pembentuk
                        ) &&
                        !rKeSini.kontribusi
                            .containsKey(pemainK) ->
                        aturTombolMenu(
                            btnMenuB, "🚩 Gabung Rally"
                        ) {
                            menuModeJumlah = 3
                            segarkanPanel()
                        }
                    sim.rallyMelibatkan(pemainK) == null ->
                        aturTombolMenu(btnMenuB, "🚩 Rally") {
                            menuModeJumlah = 5
                            segarkanPanel()
                        }
                    else -> aturTombolMenu(btnMenuB, null, null)
                }
                aksiMenuC = aturTombolMenu(btnMenuC, null, null)
            }
        }
        // Baris pilihan jumlah (kirim emas / bantuan /
        // gabung & bentuk rally).
        when (menuModeJumlah) {
            1 -> {
                barisJumlah.visibility = View.VISIBLE
                jumlahPilihan =
                    longArrayOf(5_000L, 15_000L, 50_000L)
                btnJumlah1.text = "🪙 5 rb"
                btnJumlah2.text = "🪙 15 rb"
                btnJumlah3.text = "🪙 50 rb"
            }
            2 -> {
                barisJumlah.visibility = View.VISIBLE
                jumlahPilihan =
                    longArrayOf(5_000L, 10_000L, 25_000L)
                btnJumlah1.text = "⚔️ 5 rb"
                btnJumlah2.text = "⚔️ 10 rb"
                btnJumlah3.text = "⚔️ 25 rb"
            }
            3, 4, 5, 6 -> {
                barisJumlah.visibility = View.VISIBLE
                jumlahPilihan =
                    longArrayOf(10_000L, 25_000L, 50_000L)
                btnJumlah1.text = "🚩 10 rb"
                btnJumlah2.text = "🚩 25 rb"
                btnJumlah3.text = "🚩 50 rb"
            }
            else -> barisJumlah.visibility = View.GONE
        }
    }

    /** Panel mode PASUKAN (v4.3): pasukan musuh yang
     *  sedang berjalan pun punya menu — dengan tombol
     *  RALLY di dalamnya, sesuai permintaan. */
    private fun segarkanPanelPasukan() {
        val sim = game.sim
        val target = sim.kubus.getOrNull(menuIndeksPasukan)
        val p = target?.pasukan
        if (target == null || p == null || p.musnah) {
            tutupPanel()
            return
        }
        val indeks = menuIndeksPasukan
        val pemain = sim.pemainKubu()
        aksiMenuD = aturTombolMenu(btnMenuD, null, null)
        tvMenuJudul.text = "🚶 Pasukan ${target.nama}"
        tvMenuStatus.text = when {
            target.pemain -> "🔵 PASUKANMU"
            sim.beraliansi(pemain, target) ->
                "🤝 PASUKAN SEKUTU"
            else -> "⚔️ PASUKAN MUSUH"
        }
        var info = "⚔️ " +
            MesinPerang.formatAngka(p.kolam) +
            " prajurit di lapangan" +
            "\n🏰 Kastilnya: HP " +
            MesinPerang.formatAngka(target.kerajaan.hp) +
            " • 👥 " +
            MesinPerang.formatAngka(
                target.kerajaan.garnisun +
                    target.kerajaan.tamuTotal()
            )
        val rKeSini = sim.rallyMenujuPasukan(target)
        if (rKeSini != null) {
            info += if (rKeSini.meluncur) {
                "\n🚩 RALLY MENUJU PASUKAN INI: " +
                    MesinPerang.formatAngka(rKeSini.kolam)
            } else {
                "\n🚩 Rally dibentuk ke pasukan ini (" +
                    MesinPerang.formatAngka(rKeSini.kolam) +
                    " terkumpul)"
            }
        }
        tvMenuInfo.text = info
        when {
            target.pemain -> {
                aksiMenuA = aturTombolMenu(
                    btnMenuA, "🏰 Masuk"
                ) {
                    if (!sim.perintahMasukPemain()) {
                        kabarToast("Pasukanmu tak bisa masuk")
                    }
                }
                aksiMenuB = aturTombolMenu(btnMenuB, null, null)
                aksiMenuC = aturTombolMenu(btnMenuC, null, null)
            }
            sim.beraliansi(pemain, target) -> {
                aksiMenuA = aturTombolMenu(btnMenuA, null, null)
                aksiMenuB = aturTombolMenu(btnMenuB, null, null)
                aksiMenuC = aturTombolMenu(btnMenuC, null, null)
            }
            else -> {
                aksiMenuA = when {
                    rKeSini != null && !rKeSini.meluncur &&
                        rKeSini.pembentuk !== pemain &&
                        sim.beraliansi(
                            pemain, rKeSini.pembentuk
                        ) &&
                        !rKeSini.kontribusi
                            .containsKey(pemain) ->
                        aturTombolMenu(
                            btnMenuA, "🚩 Gabung Rally"
                        ) {
                            menuModeJumlah = 3
                            segarkanPanel()
                        }
                    sim.rallyMelibatkan(pemain) == null ->
                        aturTombolMenu(btnMenuA, "🚩 RALLY") {
                            menuModeJumlah = 4
                            segarkanPanel()
                        }
                    else -> aturTombolMenu(btnMenuA, null, null)
                }
                aksiMenuB = if (
                    sim.adaPermintaanDari(indeks)
                ) {
                    aturTombolMenu(btnMenuB, "✅ Terima") {
                        if (sim.pemainTerimaAliansi(indeks)) {
                            kabarToast("🤝 Aliansi terbentuk!")
                        } else {
                            kabarToast(
                                "Gagal — sekutu penuh (maks 3)"
                            )
                        }
                    }
                } else {
                    aturTombolMenu(btnMenuB, "🤝 Aliansi") {
                        if (sim.pemainMintaAliansi(indeks)) {
                            kabarToast("🤝 Aliansi terbentuk!")
                        } else {
                            kabarToast(
                                "Ditolak — ia merasa tak " +
                                    "membutuhkanmu (lihat kabar)"
                            )
                        }
                    }
                }
                aksiMenuC = aturTombolMenu(btnMenuC, null, null)
            }
        }
        when (menuModeJumlah) {
            3, 4, 5 -> {
                barisJumlah.visibility = View.VISIBLE
                jumlahPilihan =
                    longArrayOf(10_000L, 25_000L, 50_000L)
                btnJumlah1.text = "🚩 10 rb"
                btnJumlah2.text = "🚩 25 rb"
                btnJumlah3.text = "🚩 50 rb"
            }
            else -> barisJumlah.visibility = View.GONE
        }
    }

    private fun kirimJumlah(pilihan: Int) {
        val sim = game.sim
        val jumlah = jumlahPilihan.getOrNull(pilihan) ?: return
        if (menuIndeks < 0 && menuIndeksPasukan < 0) return
        val gagal = when (menuModeJumlah) {
            1 -> sim.pemainKirimEmas(menuIndeks, jumlah)
            2 -> sim.pemainKirimBantuan(menuIndeks, jumlah)
            3 -> {
                val r = if (menuIndeksPasukan >= 0) {
                    sim.rallyMenujuPasukan(
                        sim.kubus[menuIndeksPasukan]
                    )
                } else {
                    sim.rallyMenujuKerajaan(
                        sim.kubus[menuIndeks].kerajaan
                    )
                }
                if (r == null) {
                    "Rally-nya sudah tidak ada"
                } else {
                    sim.pemainGabungRally(r, jumlah)
                }
            }
            4 -> sim.pemainBentukRallyKePasukan(
                menuIndeksPasukan, jumlah
            )
            5 -> sim.pemainBentukRallyKeKerajaan(
                menuIndeks, jumlah
            )
            6 -> {
                // Gabung rally dari panel kerajaan
                // SEKUTU pembentuknya (v4.5).
                val r = sim.rallyMelibatkan(
                    sim.kubus[menuIndeks]
                )
                if (r == null || r.meluncur) {
                    "Rally-nya sudah berangkat"
                } else {
                    sim.pemainGabungRally(r, jumlah)
                }
            }
            else -> return
        }
        kabarToast(
            gagal ?: when (menuModeJumlah) {
                1 -> "🐫 Konvoi emas berangkat! (dikawal " +
                    "3.000 prajurit garnisunmu)"
                2 -> "🐫 Rombongan bantuan berangkat!"
                else -> "🚩 Siap! Pasukanmu meluncur ke " +
                    "titik kumpul rally"
            }
        )
        menuModeJumlah = 0
        segarkanPanel()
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
