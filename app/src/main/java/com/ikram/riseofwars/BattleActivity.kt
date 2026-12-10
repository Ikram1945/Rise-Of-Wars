package com.ikram.riseofwars

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.SeekBar
import kotlin.math.min
import android.widget.FrameLayout
import android.widget.LinearLayout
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
    private lateinit var btnKeluarKuda: Button
    private lateinit var panelPilihLatih: View
    private lateinit var panelKerajaan: View
    private lateinit var panelLatih: View
    private lateinit var panelMenuKerajaan: View
    private lateinit var btnLatihDiMenu: Button
    private lateinit var btnHospitalDiMenu: Button
    private lateinit var panelRumahSakit: View
    private lateinit var panelUpgradeKerajaan: View
    private lateinit var btnUpgradeKerajaanDiMenu: Button
    private lateinit var btnUpgradeTutup: Button
    private lateinit var btnUpgradeTingkatkan: Button
    private lateinit var tvUpgradeInfo: TextView
    private lateinit var tvRsInfo: TextView
    private lateinit var sbRsJumlah: SeekBar
    private lateinit var tvRsJumlah: TextView
    private lateinit var btnRsSembuhkan: Button
    private lateinit var btnRsUpgrade: Button

    /** Pilihan jumlah sembuh di panel rumah sakit. */
    private var rsPilihan: Long = 0L

    /** Pilihan sembuh BERKUDA + seekbar & labelnya. */
    private var rsPilihanKuda: Long = 0L
    private lateinit var sbRsJumlahKuda: SeekBar
    private lateinit var tvRsJumlahKuda: TextView

    /** Jenis yang sedang dilatih di panel latih. */
    private var latihKudaMode = false

    /** Panel pasukan yang terbuka milik pasukan
     *  berkuda? (v5.5) */
    private var menuPasukanKuda = false
    private lateinit var tvLatihJudul: TextView
    private lateinit var tvLatihInfo: TextView
    private lateinit var tvBrankasInfo: TextView
    private lateinit var btnBrankasUpgrade: Button
    private lateinit var btnLatihModeBiasa: Button
    private lateinit var btnLatihModeInstan: Button
    private lateinit var btnPaket1: Button
    private lateinit var btnPaket2: Button
    private lateinit var btnPaket3: Button
    private lateinit var btnPaketSemua: Button

    private lateinit var panelTambang: View
    private lateinit var tvTambangJudul: TextView
    private lateinit var tvTambangInfo: TextView
    private lateinit var btnTambang1: Button
    private lateinit var btnTambang2: Button
    private lateinit var btnTambang3: Button
    private lateinit var btnTambangPanggil: Button

    // --- UI v6.0: leaderboard, klan, undangan,
    // kabar rally & seekbar rally ---
    private lateinit var panelPeringkat: View
    private lateinit var tvPeringkatIsi: TextView
    private lateinit var panelKlan: View
    private lateinit var tvKlanJudul: TextView
    private lateinit var tvKlanInfo: TextView
    private lateinit var wadahKlanAksi: LinearLayout
    private lateinit var barisUndangan: View
    private lateinit var tvUndangan: TextView
    private lateinit var barisTeleport: View
    private lateinit var tvTeleport: TextView
    private lateinit var btnSkillPerisai: Button
    private var teleportTargetX: Float = 0f
    private var teleportTargetY: Float = 0f
    private lateinit var barisGabungRallyJalan: View
    private lateinit var tvGabungRallyJalan: TextView
    private var gabungRallyJalanId = 0
    private val gabungRallyDilewatkan =
        mutableSetOf<Int>()
    private lateinit var barisKabarRally: View
    private lateinit var tvKabarRally: TextView

    // --- UI v7.0: panel Holy ---
    private lateinit var panelHoly: View
    private lateinit var panelMisi: View
    private lateinit var tvMisiIsi: TextView
    private lateinit var tvHolyInfo: TextView
    private lateinit var btnHolySerang: Button
    private lateinit var barisSeekRally: View
    private lateinit var sbRallyJumlah: SeekBar
    private lateinit var tvRallyJumlah: TextView

    /** ID klan yang undangannya sedang tampil. */
    private var undanganTampilId = 0

    /** ID rally yang kabarnya sedang tampil. */
    private var kabarRallyId = 0

    /** Rally yang kabarnya sudah dilewatkan pemain. */
    private val kabarRallyDilewatkan = mutableSetOf<Int>()

    /** Jumlah sumbangan rally dari seekbar. */
    private var seekRallyJumlah = 0L

    /** Indeks tambang yang panelnya terbuka (-1 tutup). */
    private var menuTambangIndeks = -1

    /** Paket kirim rombongan tambang (prajurit). */
    private val paketTambang =
        longArrayOf(10_000L, 25_000L, 50_000L)

    /** Mode panel latih: false = biasa, true = instan. */
    private var latihInstanMode = false

    /** Paket-paket panel latih (prajurit). */
    private val paketLatih =
        longArrayOf(1_000L, 5_000L, 25_000L)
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
        findViewById<Button>(R.id.btnKerajaan)
            .setOnClickListener {
                // Tombol kerajaan pemain: membuka MENU
                // KERAJAAN melayang (v5.2) — khusus
                // BRANKAS, terpisah dari menu latih
                // (ikon 🎖️ sendiri) dan dari profil
                // kerajaan (ketuk kastil di peta).
                bukaMenuKerajaan()
            }
        btnKeluar = findViewById(R.id.btnKeluar)
        panelKerajaan = findViewById(R.id.panelKerajaan)
        panelLatih = findViewById(R.id.panelLatih)
        panelMenuKerajaan =
            findViewById(R.id.panelMenuKerajaan)
        btnLatihDiMenu = findViewById(R.id.btnLatihDiMenu)
        btnLatihDiMenu.setOnClickListener {
            // Ikon latih DI DALAM Menu Kerajaan (v5.3):
            // menutup menu ini, membuka PILIHAN jenis
            // dulu (v5.5): infantri atau berkuda.
            panelMenuKerajaan.visibility = View.GONE
            bukaPilihLatih()
        }
        btnHospitalDiMenu =
            findViewById(R.id.btnHospitalDiMenu)
        btnHospitalDiMenu.setOnClickListener {
            // Tombol hospital DI DALAM Menu Kerajaan
            // (v5.4): membuka menu rumah sakitnya
            // sendiri yang terpisah.
            panelMenuKerajaan.visibility = View.GONE
            bukaPanelRs()
        }
        panelRumahSakit = findViewById(R.id.panelRumahSakit)
        panelUpgradeKerajaan =
            findViewById(R.id.panelUpgradeKerajaan)
        tvUpgradeInfo = findViewById(R.id.tvUpgradeInfo)
        btnUpgradeTutup =
            findViewById(R.id.btnUpgradeTutup)
        btnUpgradeTutup.setOnClickListener {
            panelUpgradeKerajaan.visibility = View.GONE
        }
        btnUpgradeTingkatkan =
            findViewById(R.id.btnUpgradeTingkatkan)
        btnUpgradeTingkatkan.setOnClickListener {
            val gagal =
                game.sim.pemainUpgradeKerajaan()
            if (gagal != null) {
                kabarToast(gagal)
            } else {
                kabarToast(
                    "⬆️ Kerajaan naik ke Lv " +
                        "${game.sim.pemainKubu().kerajaan.levelKerajaan}!"
                )
            }
            segarkanPanelUpgradeKerajaan()
            segarkanMenuKerajaan()
        }
        btnUpgradeKerajaanDiMenu =
            findViewById(R.id.btnUpgradeKerajaanDiMenu)
        btnUpgradeKerajaanDiMenu.setOnClickListener {
            panelMenuKerajaan.visibility = View.GONE
            bukaPanelUpgradeKerajaan()
        }
        tvRsInfo = findViewById(R.id.tvRsInfo)
        sbRsJumlah = findViewById(R.id.sbRsJumlah)
        sbRsJumlahKuda = findViewById(R.id.sbRsJumlahKuda)
        tvRsJumlahKuda = findViewById(R.id.tvRsJumlahKuda)
        sbRsJumlahKuda.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    sb: SeekBar?, progres: Int,
                    dariPengguna: Boolean
                ) {
                    rsPilihanKuda = progres.toLong()
                    segarkanLabelRs()
                }

                override fun onStartTrackingTouch(
                    sb: SeekBar?
                ) {
                }

                override fun onStopTrackingTouch(
                    sb: SeekBar?
                ) {
                }
            }
        )
        tvRsJumlah = findViewById(R.id.tvRsJumlah)
        btnRsSembuhkan = findViewById(R.id.btnRsSembuhkan)
        btnRsUpgrade = findViewById(R.id.btnRsUpgrade)
        findViewById<Button>(R.id.btnRsTutup)
            .setOnClickListener {
                panelRumahSakit.visibility = View.GONE
        panelUpgradeKerajaan.visibility = View.GONE
        panelPilihLatih.visibility = View.GONE
            }
        sbRsJumlah.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    sb: SeekBar?, progres: Int,
                    dariPengguna: Boolean
                ) {
                    rsPilihan = progres.toLong()
                    segarkanLabelRs()
                }

                override fun onStartTrackingTouch(
                    sb: SeekBar?
                ) {
                }

                override fun onStopTrackingTouch(
                    sb: SeekBar?
                ) {
                }
            }
        )
        btnRsSembuhkan.setOnClickListener {
            val totalPilihan = rsPilihan + rsPilihanKuda
            val gagal = game.sim.pemainSembuhkan(
                rsPilihan, rsPilihanKuda
            )
            if (gagal != null) {
                kabarToast(gagal)
            } else {
                kabarToast(
                    "💉 ${MesinPerang.formatAngka(totalPilihan)} " +
                        "prajurit sembuh ke garnisun!"
                )
            }
            segarkanPanelRs(true)
        }
        btnRsUpgrade.setOnClickListener {
            val gagal = game.sim.pemainUpgradeRumahSakit()
            if (gagal != null) {
                kabarToast(gagal)
            } else {
                kabarToast(
                    "🏥 Rumah sakit naik ke Lv " +
                        "${game.sim.pemainKubu().kerajaan.levelRumahSakit}!"
                )
            }
            segarkanPanelRs(true)
        }
        findViewById<Button>(R.id.btnMenuKerajaanTutup)
            .setOnClickListener {
                panelMenuKerajaan.visibility = View.GONE
            }
        panelPilihLatih = findViewById(R.id.panelPilihLatih)
        findViewById<Button>(R.id.btnPilihLatihTutup)
            .setOnClickListener {
                panelPilihLatih.visibility = View.GONE
            }
        findViewById<Button>(R.id.btnPilihInfantri)
            .setOnClickListener {
                bukaPanelLatih(
                    instan = false, kuda = false
                )
            }
        findViewById<Button>(R.id.btnPilihBerkuda)
            .setOnClickListener {
                bukaPanelLatih(
                    instan = false, kuda = true
                )
            }
        findViewById<Button>(R.id.btnLatihGantiJenis)
            .setOnClickListener {
                panelLatih.visibility = View.GONE
                bukaPilihLatih()
            }
        tvLatihJudul = findViewById(R.id.tvLatihJudul)
        tvLatihInfo = findViewById(R.id.tvLatihInfo)
        tvBrankasInfo = findViewById(R.id.tvBrankasInfo)
        btnBrankasUpgrade =
            findViewById(R.id.btnBrankasUpgrade)
        btnBrankasUpgrade.setOnClickListener {
            val gagal = game.sim.pemainUpgradeBrankas()
            if (gagal != null) {
                kabarToast(gagal)
            } else {
                kabarToast(
                    "🛡️ Brankas naik ke Lv " +
                        "${game.sim.pemainKubu().kerajaan.levelBrankas}!"
                )
            }
            segarkanMenuKerajaan()
        }
        btnLatihModeBiasa =
            findViewById(R.id.btnLatihModeBiasa)
        btnLatihModeInstan =
            findViewById(R.id.btnLatihModeInstan)
        btnPaket1 = findViewById(R.id.btnPaket1)
        btnPaket2 = findViewById(R.id.btnPaket2)
        btnPaket3 = findViewById(R.id.btnPaket3)
        btnPaketSemua = findViewById(R.id.btnPaketSemua)
        findViewById<Button>(R.id.btnLatihTutup)
            .setOnClickListener {
                panelLatih.visibility = View.GONE
            }
        btnLatihModeBiasa.setOnClickListener {
            latihInstanMode = false
            segarkanPanelLatih()
        }
        btnLatihModeInstan.setOnClickListener {
            latihInstanMode = true
            segarkanPanelLatih()
        }
        btnPaket1.setOnClickListener { beliPaketLatih(0) }
        btnPaket2.setOnClickListener { beliPaketLatih(1) }
        btnPaket3.setOnClickListener { beliPaketLatih(2) }
        btnPaketSemua.setOnClickListener {
            beliPaketLatihSemua()
        }
        panelTambang = findViewById(R.id.panelTambang)
        tvTambangJudul = findViewById(R.id.tvTambangJudul)
        tvTambangInfo = findViewById(R.id.tvTambangInfo)
        btnTambang1 = findViewById(R.id.btnTambang1)
        btnTambang2 = findViewById(R.id.btnTambang2)
        btnTambang3 = findViewById(R.id.btnTambang3)
        btnTambangPanggil =
            findViewById(R.id.btnTambangPanggil)
        findViewById<Button>(R.id.btnTambangTutup)
            .setOnClickListener {
                menuTambangIndeks = -1
                panelTambang.visibility = View.GONE
            }
        panelPeringkat = findViewById(R.id.panelPeringkat)
        tvPeringkatIsi = findViewById(R.id.tvPeringkatIsi)
        panelKlan = findViewById(R.id.panelKlan)
        tvKlanJudul = findViewById(R.id.tvKlanJudul)
        tvKlanInfo = findViewById(R.id.tvKlanInfo)
        wadahKlanAksi =
            findViewById(R.id.wadahKlanAksi)
        barisUndangan = findViewById(R.id.barisUndangan)
        tvUndangan = findViewById(R.id.tvUndangan)
        barisGabungRallyJalan =
            findViewById(R.id.barisGabungRallyJalan)
        tvGabungRallyJalan =
            findViewById(R.id.tvGabungRallyJalan)
        findViewById<Button>(R.id.btnGabungRallyJalan)
            .setOnClickListener {
                val gagal = game.sim
                    .pemainGabungRallyBerjalan()
                if (gagal != null) {
                    kabarToast(gagal)
                } else {
                    kabarToast(
                        "🚩 Pasukanmu melebur " +
                            "ke rally!"
                    )
                    barisGabungRallyJalan
                        .visibility = View.GONE
                }
            }
        findViewById<Button>(
            R.id.btnGabungRallyJalanTutup
        ).setOnClickListener {
            if (gabungRallyJalanId != 0) {
                gabungRallyDilewatkan
                    .add(gabungRallyJalanId)
            }
            barisGabungRallyJalan.visibility =
                View.GONE
        }
        // SKILL (v8.14): bar teleport &
        // tombol perisai.
        barisTeleport = findViewById(R.id.barisTeleport)
        tvTeleport = findViewById(R.id.tvTeleport)
        btnSkillPerisai =
            findViewById(R.id.btnSkillPerisai)
        btnSkillPerisai.setOnClickListener {
            val gagal = game.sim.pemainAktifkanPerisai()
            if (gagal != null) {
                kabarToast(gagal)
            } else {
                kabarToast(
                    "🛡️ PERISAI AKTIF — bentengmu " +
                        "kebal 10 menit!"
                )
            }
        }
        findViewById<Button>(R.id.btnTeleport)
            .setOnClickListener {
                val gagal = game.sim.pemainTeleport(
                    teleportTargetX, teleportTargetY
                )
                if (gagal != null) {
                    kabarToast(gagal)
                } else {
                    kabarToast(
                        "🌀 TELEPORT! Bentengmu " +
                            "pindah ke titik itu"
                    )
                    barisTeleport.visibility =
                        View.GONE
                    game.mintaFokusPemain()
                }
            }
        findViewById<Button>(R.id.btnTeleportTutup)
            .setOnClickListener {
                barisTeleport.visibility = View.GONE
            }
        barisKabarRally = findViewById(R.id.barisKabarRally)
        tvKabarRally = findViewById(R.id.tvKabarRally)
        panelHoly = findViewById(R.id.panelHoly)
        panelMisi = findViewById(R.id.panelMisi)
        tvMisiIsi = findViewById(R.id.tvMisiIsi)
        tvHolyInfo = findViewById(R.id.tvHolyInfo)
        btnHolySerang = findViewById(R.id.btnHolySerang)
        findViewById<Button>(R.id.btnHolySerang)
            .setOnClickListener {
                val gagal = game.sim.pemainSerangHoly()
                kabarToast(
                    gagal ?: "⚔️ Pasukanmu berangkat " +
                        "merebut Takhta Raja!"
                )
                segarkanPanelHoly()
            }
        findViewById<Button>(R.id.btnHolyTutup)
            .setOnClickListener {
                panelHoly.visibility = View.GONE
                panelMisi.visibility = View.GONE
            }
        barisSeekRally = findViewById(R.id.barisSeekRally)
        sbRallyJumlah = findViewById(R.id.sbRallyJumlah)
        tvRallyJumlah = findViewById(R.id.tvRallyJumlah)
        findViewById<Button>(R.id.btnPeringkat)
            .setOnClickListener { bukaPanelPeringkat() }
        findViewById<Button>(R.id.btnPeringkatTutup)
            .setOnClickListener {
                panelPeringkat.visibility = View.GONE
            }
        findViewById<Button>(R.id.btnBeranda)
            .setOnClickListener {
                game.mintaFokusPemain()
            }
        findViewById<Button>(R.id.btnMisi)
            .setOnClickListener { bukaPanelMisi() }
        findViewById<Button>(R.id.btnMisiTutup)
            .setOnClickListener {
                panelMisi.visibility = View.GONE
            }
        findViewById<Button>(R.id.btnKlan)
            .setOnClickListener { bukaPanelKlan() }
        findViewById<Button>(R.id.btnKlanTutup)
            .setOnClickListener {
                panelKlan.visibility = View.GONE
            }
        findViewById<Button>(R.id.btnUndanganGabung)
            .setOnClickListener {
                val gagal = game.sim
                    .pemainGabungKlan(undanganTampilId)
                kabarToast(
                    gagal ?: "🏰 Selamat datang di klan!"
                )
                segarkanUi()
            }
        findViewById<Button>(R.id.btnUndanganTolak)
            .setOnClickListener {
                game.sim.pemainTolakUndangan(undanganTampilId)
                segarkanUi()
            }
        findViewById<Button>(R.id.btnKabarRallyIkut)
            .setOnClickListener {
                val r = game.sim.rallies.firstOrNull {
                    it.id == kabarRallyId
                }
                if (r != null && !r.meluncur) {
                    kabarRallyDilewatkan.add(r.id)
                    barisKabarRally.visibility = View.GONE
                    bukaPanelKerajaan(r.pembentuk.indeks)
                    menuModeJumlah = 6
                    segarkanPanel()
                }
            }
        findViewById<Button>(R.id.btnKabarRallyTutup)
            .setOnClickListener {
                kabarRallyDilewatkan.add(kabarRallyId)
                barisKabarRally.visibility = View.GONE
            }
        findViewById<Button>(R.id.btnRallyKirim)
            .setOnClickListener { kirimJumlahSeek() }
        sbRallyJumlah.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    sb: SeekBar?, progres: Int,
                    dariPengguna: Boolean
                ) {
                    seekRallyJumlah = progres * 1_000L
                    tvRallyJumlah.text = "🚩 " +
                        MesinPerang.formatAngka(
                            seekRallyJumlah
                        ) + " prajurit dari garnisunmu"
                }

                override fun onStartTrackingTouch(
                    sb: SeekBar?
                ) = Unit

                override fun onStopTrackingTouch(
                    sb: SeekBar?
                ) = Unit
            }
        )
        btnTambang1.setOnClickListener {
            kirimPaketTambang(0)
        }
        btnTambang2.setOnClickListener {
            kirimPaketTambang(1)
        }
        btnTambang3.setOnClickListener {
            kirimPaketTambang(2)
        }
        btnTambangPanggil.setOnClickListener {
            val pt = game.sim.rombonganTambangSemua(
                game.sim.pemainKubu()
            ).firstOrNull {
                it.tambang ===
                    game.sim.tambangs
                        .getOrNull(menuTambangIndeks)
            }
            if (pt != null) {
                game.sim.panggilPulangTambang(pt)
                kabarToast(
                    "🏠 Rombongan tambangmu dipanggil " +
                        "pulang"
                )
            }
            segarkanPanelTambang()
        }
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
        // MUAT ULANG (v5.1): bila ada pertempuran yang
        // belum selesai tersimpan, lanjutkan persis
        // dari keadaan terakhir pemain keluar.
        val simpanan = DataWars.keadaanTersimpan
        if (simpanan != null) {
            game.sim.muatDari(simpanan)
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
        game.onTahanPeta = { x, y ->
            runOnUiThread {
                teleportTargetX = x
                teleportTargetY = y
                val pemain = game.sim.pemainKubu()
                tvTeleport.text =
                    if (game.sim.tick <
                        pemain.tikTeleportSiap
                    ) {
                        "🌀 Teleport (cooldown " +
                            fmtTik(
                                pemain.tikTeleportSiap -
                                    game.sim.tick
                            ) + ")"
                    } else {
                        "🌀 Teleport ke titik ini?"
                    }
                barisTeleport.visibility = View.VISIBLE
            }
        }
        game.onKetukKerajaan = { indeks ->
            runOnUiThread { bukaPanelKerajaan(indeks) }
        }
        game.onKetukPasukan = { indeks, kuda ->
            runOnUiThread { bukaPanelPasukan(indeks, kuda) }
        }
        game.onKetukTambang = { indeks ->
            runOnUiThread { bukaPanelTambang(indeks) }
        }
        game.onKetukHoly = {
            runOnUiThread { bukaPanelHoly() }
        }
        game.onKetukBarbar = { indeks ->
            runOnUiThread {
                val b = game.sim.barbarans
                    .getOrNull(indeks)
                if (b != null && !b.musnah) {
                    val gagal = game.sim
                        .pemainSerangBarbar(indeks)
                    kabarToast(
                        gagal ?: ("🪓 Pasukanmu memburu " +
                            "gerombolan BARBAR (" +
                            MesinPerang.formatAngka(
                                b.kolam
                            ) + " prajurit)! Hadiah " +
                            "pembunuhnya: 🪙 " +
                            MesinPerang.formatAngka(
                                b.kolamAwal / 2L
                            ))
                    )
                }
                segarkanUi()
            }
        }
        btnMasuk.setOnClickListener {
            // (v8.9) Tombol ini SELALU berarti
            // PULANG ke kerajaan sendiri —
            // tidak lagi jatuh ke perintah
            // masuk sekutu.
            if (!game.sim.perintahMasukPemain()) {
                Toast.makeText(
                    this,
                    "Tidak ada pasukan lapanganmu " +
                        "yang bisa pulang",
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
        btnKeluarKuda = findViewById(R.id.btnKeluarKuda)
        btnKeluarKuda.setOnClickListener {
            if (!game.sim.perintahKeluarKudaPemain()) {
                Toast.makeText(
                    this,
                    "Tak ada garnisun kuda yang bisa keluar",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        handler.post(penyegar)
    }

    /** Format durasi ringkas: "45 dtk" / "8 mnt 20 dtk". */
    private fun formatDurasi(detik: Long): String =
        if (detik < 60L) {
            "$detik dtk"
        } else {
            "${detik / 60} mnt ${detik % 60} dtk"
        }

    // ===== Panel LATIH ala dalam-game (v4.7) =====
    // Menggantikan dialog Android (permintaan
    // pengguna: dialognya bermasalah — daftar paket
    // latihnya hilang). Panel melayang yang sama
    // gayanya dengan panel kerajaan: isinya hidup
    // (emas & antrean diperbarui tiap 50 ms), paket
    // yang tak terjangkau padam, dan panel TETAP
    // terbuka setelah membeli.

    /** MENU KERAJAAN (v5.2): panel khusus brankas
     *  pemain — latih TIDAK di sini (ikon 🎖️ sendiri),
     *  profil TIDAK di sini (ketuk kastil di peta). */
    private fun bukaMenuKerajaan() {
        if (sudahSelesai) return
        val sim = game.sim
        if (sim.pemainKubu().kerajaan.hancur) {
            kabarToast("Kerajaanmu sudah hancur")
            return
        }
        tutupPanel()
        panelLatih.visibility = View.GONE
        panelRumahSakit.visibility = View.GONE
        panelUpgradeKerajaan.visibility = View.GONE
        panelPilihLatih.visibility = View.GONE
        panelTambang.visibility = View.GONE
        menuTambangIndeks = -1
        panelMenuKerajaan.visibility = View.VISIBLE
        segarkanMenuKerajaan()
    }

    private fun segarkanMenuKerajaan() {
        val sim = game.sim
        val pemainK = sim.pemainKubu()
        val antreM = sim.antreanLatihPemain() +
            sim.antreanLatihPemain(berkuda = true)
        btnLatihDiMenu.text = if (antreM > 0L) {
            "🎖️ Latih Pasukan • ⏳ " +
                MesinPerang.formatAngka(antreM)
        } else {
            "🎖️ Latih Pasukan"
        }
        btnUpgradeKerajaanDiMenu.text =
            "⬆️ Upgrade Kerajaan (Lv " +
                pemainK.kerajaan.levelKerajaan + ")"
        val sakitM = sim.totalPasien(pemainK)
        btnHospitalDiMenu.text = if (sakitM > 0L) {
            "🏥 Rumah Sakit • 🩹 " +
                MesinPerang.formatAngka(sakitM)
        } else {
            "🏥 Rumah Sakit"
        }
        val emas = pemainK.emas
        tvBrankasInfo.text =
            "🪙 Emasmu: " +
                MesinPerang.formatAngka(emas) + "\n" +
                "🛡️ Brankas Lv " +
                "${pemainK.kerajaan.levelBrankas} — " +
                "melindungi 🪙 " +
                MesinPerang.formatAngka(
                    sim.kapasitasBrankas(pemainK)
                ) +
                " • terekspos 🪙 " +
                MesinPerang.formatAngka(
                    sim.emasTerjarah(pemainK)
                )
        val biayaB = sim.biayaUpgradeBrankas(pemainK)
        if (biayaB != null) {
            btnBrankasUpgrade.text =
                "⬆️ Upgrade Brankas (🪙 " +
                    MesinPerang.formatAngka(biayaB) + ")"
            btnBrankasUpgrade.isEnabled = emas >= biayaB
        } else {
            btnBrankasUpgrade.text =
                "🛡️ Brankas MAKS (Lv " +
                    "${SimDunia.BRANKAS_MAKS_LEVEL})"
            btnBrankasUpgrade.isEnabled = false
        }
    }

    /** Panel UPGRADE KERAJAAN (v8.17):
     *  dibuka dari tombol ⬆️ Upgrade
     *  Kerajaan di Menu Kerajaan; berisi
     *  rincian peningkatan & tombol
     *  Tingkatkan. */
    private fun bukaPanelUpgradeKerajaan() {
        if (sudahSelesai) return
        val sim = game.sim
        if (sim.pemainKubu().kerajaan.hancur) {
            kabarToast("Kerajaanmu sudah hancur")
            return
        }
        tutupPanel()
        panelLatih.visibility = View.GONE
        panelPilihLatih.visibility = View.GONE
        panelTambang.visibility = View.GONE
        panelRumahSakit.visibility = View.GONE
        menuTambangIndeks = -1
        panelUpgradeKerajaan.visibility =
            View.VISIBLE
        segarkanPanelUpgradeKerajaan()
    }

    private fun segarkanPanelUpgradeKerajaan() {
        val sim = game.sim
        val pemainK = sim.pemainKubu()
        if (pemainK.kerajaan.hancur) {
            panelUpgradeKerajaan.visibility =
                View.GONE
            return
        }
        val lv = pemainK.kerajaan.levelKerajaan
        val hpKini = pemainK.kerajaan.hp
        val hpMaks = sim.hpMaksKerajaan(pemainK)
        val senjata = sim.senjataKerajaan(pemainK)
        val biaya = sim.biayaUpgradeKerajaan(pemainK)
        val sb = StringBuilder()
        sb.append("🏰 Kerajaan LEVEL $lv")
        if (biaya == null) {
            sb.append(" (MAKSIMUM)")
        }
        sb.append("\n❤️ HP benteng: ")
        sb.append(MesinPerang.formatAngka(hpKini))
        sb.append(" / ")
        sb.append(MesinPerang.formatAngka(hpMaks))
        sb.append("\n⚔️ Senjata benteng: ")
        sb.append(MesinPerang.formatAngka(senjata))
        sb.append(" prajurit setara")
        sb.append("\n🪙 Emasmu: ")
        sb.append(
            MesinPerang.formatAngka(pemainK.emas)
        )
        if (biaya != null) {
            val lvN = lv + 1
            // Pratinjau level berikut dari
            // konstanta dasar (rumus yang
            // sama dengan di SimDunia).
            val faktorN = 100L + 25L * (lvN - 1)
            val hpN = SimDunia.HP_KERAJAAN *
                faktorN / 100L
            val sN =
                MesinPerang.SENJATA_KERAJAAN_SETARA *
                    faktorN / 100L
            sb.append("\n\n⬆️ Ke LEVEL $lvN:")
            sb.append("\n❤️ HP maks: ")
            sb.append(MesinPerang.formatAngka(hpMaks))
            sb.append(" → ")
            sb.append(MesinPerang.formatAngka(hpN))
            sb.append(" (+25%)")
            sb.append("\n⚔️ Senjata benteng: ")
            sb.append(MesinPerang.formatAngka(senjata))
            sb.append(" → ")
            sb.append(MesinPerang.formatAngka(sN))
            sb.append(" (+25%)")
            sb.append("\n💰 Biaya: 🪙 ")
            sb.append(MesinPerang.formatAngka(biaya))
            sb.append(
                "\n(HP baru tiba terisi penuh " +
                    "sebesar kenaikannya)"
            )
            btnUpgradeTingkatkan.text =
                "⬆️ Tingkatkan ke Lv $lvN (🪙 " +
                    MesinPerang.formatAngka(biaya) +
                    ")"
            btnUpgradeTingkatkan.isEnabled =
                pemainK.emas >= biaya
        } else {
            sb.append(
                "\n\nKerajaanmu sudah di level " +
                    "tertinggi. Benteng terkuat " +
                    "di KD ini!"
            )
            btnUpgradeTingkatkan.text =
                "🏰 LEVEL MAKSIMUM"
            btnUpgradeTingkatkan.isEnabled = false
        }
        tvUpgradeInfo.text = sb.toString()
    }

    /** Menu RUMAH SAKIT (v5.4): panel terpisah dari
     *  tombol 🏥 di dalam Menu Kerajaan. */
    private fun bukaPanelRs() {
        if (sudahSelesai) return
        val sim = game.sim
        if (sim.pemainKubu().kerajaan.hancur) {
            kabarToast("Kerajaanmu sudah hancur")
            return
        }
        tutupPanel()
        panelLatih.visibility = View.GONE
        panelTambang.visibility = View.GONE
        menuTambangIndeks = -1
        panelRumahSakit.visibility = View.VISIBLE
        segarkanPanelRs(true)
    }

    private fun segarkanPanelRs(aturUlangSeek: Boolean) {
        val sim = game.sim
        val pemainK = sim.pemainKubu()
        if (pemainK.kerajaan.hancur) {
            panelRumahSakit.visibility = View.GONE
        panelUpgradeKerajaan.visibility = View.GONE
        panelPilihLatih.visibility = View.GONE
            return
        }
        val sakit = pemainK.pasukanSakit
        val sakitKuda = pemainK.pasukanSakitKuda
        val kapasitas = sim.kapasitasRumahSakit(pemainK)
        tvRsInfo.text =
            "🏥 Lv " +
                "${pemainK.kerajaan.levelRumahSakit} • " +
                "🩹 Pasien: " +
                MesinPerang.formatAngka(sakit + sakitKuda) +
                " / " +
                MesinPerang.formatAngka(kapasitas) +
                " (🗡️ " +
                MesinPerang.formatAngka(sakit) +
                " • 🐎 " +
                MesinPerang.formatAngka(sakitKuda) +
                ")" +
                "\n🪙 Emasmu: " +
                MesinPerang.formatAngka(pemainK.emas) +
                " • Sembuh: 1 emas per 2 prajurit, instan"
        // SeekBar: maksimum = pasien yang ada; pilihan
        // awal = semua. Saat refresh berkala JANGAN
        // menggeser pilihan pengguna, cukup batasi
        // bila pasiennya berkurang.
        val maksSeek = min(sakit, Int.MAX_VALUE.toLong())
            .toInt()
        sbRsJumlah.max = maksSeek
        val maksSeekKuda = min(
            sakitKuda, Int.MAX_VALUE.toLong()
        ).toInt()
        sbRsJumlahKuda.max = maksSeekKuda
        if (aturUlangSeek) {
            rsPilihan = sakit
            sbRsJumlah.progress = maksSeek
            rsPilihanKuda = sakitKuda
            sbRsJumlahKuda.progress = maksSeekKuda
        } else {
            if (rsPilihan > sakit) {
                rsPilihan = sakit
                sbRsJumlah.progress = maksSeek
            }
            if (rsPilihanKuda > sakitKuda) {
                rsPilihanKuda = sakitKuda
                sbRsJumlahKuda.progress = maksSeekKuda
            }
        }
        val biayaU = sim.biayaUpgradeRumahSakit(pemainK)
        if (biayaU != null) {
            btnRsUpgrade.text =
                "⬆️ Upgrade RS (🪙 " +
                    MesinPerang.formatAngka(biayaU) + ")"
            btnRsUpgrade.isEnabled = pemainK.emas >= biayaU
        } else {
            btnRsUpgrade.text =
                "🏥 RS MAKS (Lv " +
                    "${SimDunia.RS_MAKS_LEVEL})"
            btnRsUpgrade.isEnabled = false
        }
        segarkanLabelRs()
    }

    private fun segarkanLabelRs() {
        val sim = game.sim
        val biaya = sim.biayaSembuh(rsPilihan) +
            sim.biayaSembuh(rsPilihanKuda)
        tvRsJumlah.text =
            "Sembuhkan: " +
                MesinPerang.formatAngka(rsPilihan) +
                " prajurit"
        tvRsJumlahKuda.text =
            "Sembuhkan: " +
                MesinPerang.formatAngka(rsPilihanKuda) +
                " prajurit"
        btnRsSembuhkan.text =
            "💉 Sembuhkan Keduanya (🪙 " +
                MesinPerang.formatAngka(biaya) + ")"
        btnRsSembuhkan.isEnabled =
            (rsPilihan > 0L || rsPilihanKuda > 0L) &&
                sim.pemainKubu().emas >= biaya
    }

    /** Menu PILIH JENIS LATIH (v5.5): sebelum masuk
     *  menu latihan, pemain memilih INFANTRI atau
     *  BERKUDA dulu. */
    private fun bukaPilihLatih() {
        val sim = game.sim
        if (sim.pemainKubu().kerajaan.hancur) {
            kabarToast(
                "Kerajaanmu sudah hancur — tak bisa melatih"
            )
            return
        }
        tutupPanel()
        panelLatih.visibility = View.GONE
        panelTambang.visibility = View.GONE
        panelMenuKerajaan.visibility = View.GONE
        panelRumahSakit.visibility = View.GONE
        panelUpgradeKerajaan.visibility = View.GONE
        menuTambangIndeks = -1
        panelPilihLatih.visibility = View.VISIBLE
    }

    private fun bukaPanelLatih(
        instan: Boolean, kuda: Boolean = false
    ) {
        val sim = game.sim
        if (sim.pemainKubu().kerajaan.hancur) {
            kabarToast(
                "Kerajaanmu sudah hancur — tak bisa melatih"
            )
            return
        }
        latihInstanMode = instan
        latihKudaMode = kuda
        tutupPanel()
        panelTambang.visibility = View.GONE
        panelMenuKerajaan.visibility = View.GONE
        panelRumahSakit.visibility = View.GONE
        panelUpgradeKerajaan.visibility = View.GONE
        panelPilihLatih.visibility = View.GONE
        menuTambangIndeks = -1
        panelLatih.visibility = View.VISIBLE
        segarkanPanelLatih()
    }

    private fun segarkanPanelLatih() {
        val sim = game.sim
        if (sim.pemainKubu().kerajaan.hancur) {
            panelLatih.visibility = View.GONE
            return
        }
        val emas = sim.emasPemain()
        val per = when {
            latihInstanMode && latihKudaMode ->
                MesinPerang
                    .BIAYA_LATIH_INSTAN_KUDA_PER_PRAJURIT
            latihInstanMode ->
                MesinPerang.BIAYA_LATIH_INSTAN_PER_PRAJURIT
            latihKudaMode ->
                MesinPerang.BIAYA_LATIH_KUDA_PER_PRAJURIT
            else -> MesinPerang.BIAYA_LATIH_PER_PRAJURIT
        }
        // Panel LATIH murni (v5.2): brankas sudah
        // pindah ke Menu Kerajaan sendiri. Judulnya
        // menyebut JENIS yang dipilih (v5.5).
        tvLatihJudul.text = when {
            latihInstanMode && latihKudaMode ->
                "⚡🐎 Latih Instan Berkuda"
            latihInstanMode -> "⚡ Latih Instan Infantri"
            latihKudaMode -> "🐎 Latih Berkuda"
            else -> "🎖️ Latih Infantri"
        }
        val antre = sim.antreanLatihPemain(latihKudaMode)
        val rincianAntre = if (antre > 0L) {
            "📋 Antrean: " +
                MesinPerang.formatAngka(antre) +
                " prajurit belum jadi (±" +
                formatDurasi((antre + 49L) / 50L) +
                " lagi)"
        } else {
            "📋 Antrean latihan kosong"
        }
        tvLatihInfo.text =
            "🪙 Emasmu: ${MesinPerang.formatAngka(emas)}" +
                "\n" + rincianAntre + "\n" +
                if (latihInstanMode) {
                    "⚡ 🪙 $per/prajurit — langsung jadi, " +
                        "tanpa antre"
                } else {
                    "🎖️ 🪙 $per/prajurit — 100 prajurit " +
                        "per 2 detik"
                }
        btnLatihModeBiasa.isEnabled = latihInstanMode
        btnLatihModeInstan.isEnabled = !latihInstanMode
        val tombolPaket =
            listOf(btnPaket1, btnPaket2, btnPaket3)
        for ((i, btn) in tombolPaket.withIndex()) {
            val jumlah = paketLatih[i]
            btn.text = MesinPerang.formatAngka(jumlah) +
                " • 🪙 " +
                MesinPerang.formatAngka(jumlah * per)
            btn.isEnabled = emas >= jumlah * per
        }
        btnPaketSemua.text = if (latihInstanMode) {
            "SEMUA EMAS (🪙 " +
                MesinPerang.formatAngka(emas) + " → " +
                MesinPerang.formatAngka(emas / per) +
                " prajurit)"
        } else {
            "SEMUA EMAS (🪙 " +
                MesinPerang.formatAngka(emas) + ")"
        }
        btnPaketSemua.isEnabled = emas >= per
    }

    private fun beliPaketLatih(indeksPaket: Int) {
        val sim = game.sim
        val jumlah = paketLatih[indeksPaket]
        val sukses = if (latihInstanMode) {
            sim.latihInstanPemain(jumlah, latihKudaMode)
        } else {
            sim.latihPemain(jumlah, latihKudaMode)
        }
        if (!sukses) {
            kabarToast("Emasmu tak cukup untuk paket itu")
        } else {
            kabarToast(
                if (latihInstanMode) {
                    "⚡ ${MesinPerang.formatAngka(jumlah)} " +
                        "prajurit langsung bergabung " +
                        "ke garnisunmu!"
                } else {
                    "🎖️ ${MesinPerang.formatAngka(jumlah)} " +
                        "prajurit masuk antrean latihan"
                }
            )
        }
        segarkanPanelLatih()
    }

    // ===== Panel TAMBANG ala dalam-game (v4.8) =====

    private fun bukaPanelTambang(indeks: Int) {
        if (sudahSelesai) return
        if (game.sim.tambangs.getOrNull(indeks) == null) {
            return
        }
        menuTambangIndeks = indeks
        tutupPanel()
        panelLatih.visibility = View.GONE
        panelMenuKerajaan.visibility = View.GONE
        panelRumahSakit.visibility = View.GONE
        panelUpgradeKerajaan.visibility = View.GONE
        panelPilihLatih.visibility = View.GONE
        panelPeringkat.visibility = View.GONE
        panelKlan.visibility = View.GONE
        panelHoly.visibility = View.GONE
        panelMisi.visibility = View.GONE
        panelTambang.visibility = View.VISIBLE
        segarkanPanelTambang()
    }

    private fun segarkanPanelTambang() {
        val sim = game.sim
        val t = sim.tambangs.getOrNull(menuTambangIndeks)
        if (t == null) {
            panelTambang.visibility = View.GONE
            menuTambangIndeks = -1
            return
        }
        tvTambangJudul.text = "⛏️ ${t.nama}"
        val pemain = sim.pemainKubu()
        val rumah = pemain.kerajaan
        val jarak = kotlin.math.hypot(
            t.x - rumah.x, t.y - rumah.y
        )
        val detikJalan =
            (jarak / (SimDunia.KECEPATAN_TAMBANG * 30.3f))
                .toInt()
        val tingkat = when {
            t.laju >= 0.40f -> "💎 Berlian"
            t.laju >= 0.20f -> "🥇 Emas"
            t.laju >= 0.10f -> "🥈 Perak"
            else -> "🥉 Perunggu"
        }
        var info = "Tingkat: $tingkat • " +
            "Hasil: ${t.laju} koin/dtk/prajurit • " +
            "saku ${SimDunia.KOIN_PER_PRAJURIT_TAMBANG} " +
            "koin/prajurit" +
            "\nJarak dari kerajaanmu: ±$detikJalan dtk " +
            "jalan • garnisunmu " +
            MesinPerang.formatAngka(rumah.garnisun)
        val diSini = sim.pasukanTambangs.filter {
            it.tambang === t
        }
        for (pt in diSini) {
            info += "\n• ${pt.pemilik.nama}: " +
                MesinPerang.formatAngka(pt.kolam) +
                " prajurit — 🪙 " +
                MesinPerang.formatAngka(pt.sakuBulat()) +
                " / " +
                MesinPerang.formatAngka(pt.kapasitas())
        }
        // Status penguasaan tambang (v5.8): satu
        // tambang hanya untuk SATU rombongan.
        val penguasa = sim.penguasaTambang(t)
        if (sim.tambangDiperebutkan(t)) {
            info += "\n⚔️ SEDANG DIPEREBUTKAN di " +
                "dalam tambang — tak ada yang bisa " +
                "menambang selama pertempuran!"
        } else if (penguasa != null) {
            info += if (penguasa.pemilik === pemain) {
                "\n👑 Tambang ini MILIKMU — " +
                    "rombonganmulah yang menambang."
            } else {
                "\n👑 Dikuasai " +
                    penguasa.pemilik.nama +
                    " — kirim rombonganmu untuk " +
                    "MEREBUTnya: rombonganmu akan " +
                    "menyerangnya di dalam tambang, " +
                    "yang menang yang menambang."
            }
        } else {
            info += "\n🆓 Tambang bebas — belum " +
                "ada yang menambang di sini."
        }
        // v7.0: satu kerajaan boleh punya sampai
        // LIMA rombongan tambang sekaligus.
        val semuaRombonganku =
            sim.rombonganTambangSemua(pemain)
        val rombonganku = semuaRombonganku
            .firstOrNull { it.tambang === t }
        info += "\n⛏️ Rombongan tambangmu: " +
            "${semuaRombonganku.size}/" +
            "${SimDunia.MAKS_ROMBONGAN_TAMBANG} di luar"
        tvTambangInfo.text = info
        val bisaKirim = rombonganku == null &&
            semuaRombonganku.size <
            SimDunia.MAKS_ROMBONGAN_TAMBANG &&
            !rumah.hancur
        val tombol =
            listOf(btnTambang1, btnTambang2, btnTambang3)
        for ((i, btn) in tombol.withIndex()) {
            btn.isEnabled = bisaKirim &&
                rumah.garnisun >= paketTambang[i]
        }
        if (rombonganku != null) {
            btnTambangPanggil.visibility = View.VISIBLE
            btnTambangPanggil.text =
                if (rombonganku.status ==
                    SimDunia.TAMBANG_PULANG
                ) {
                    "🏠 Sedang pulang (🪙 " +
                        MesinPerang.formatAngka(
                            rombonganku.sakuBulat()
                        ) + " di saku)"
                } else {
                    "🏠 Panggil Pulang (🪙 " +
                        MesinPerang.formatAngka(
                            rombonganku.sakuBulat()
                        ) + " di saku)"
                }
            btnTambangPanggil.isEnabled =
                rombonganku.status !=
                SimDunia.TAMBANG_PULANG
        } else {
            btnTambangPanggil.visibility = View.GONE
        }
    }

    private fun kirimPaketTambang(indeksPaket: Int) {
        val gagal = game.sim.pemainKirimTambang(
            menuTambangIndeks, paketTambang[indeksPaket]
        )
        if (gagal != null) {
            kabarToast(gagal)
        } else {
            kabarToast(
                "⛏️ Rombongan tambang berangkat!"
            )
        }
        segarkanPanelTambang()
    }

    private fun beliPaketLatihSemua() {
        val sim = game.sim
        val per = when {
            latihInstanMode && latihKudaMode ->
                MesinPerang
                    .BIAYA_LATIH_INSTAN_KUDA_PER_PRAJURIT
            latihInstanMode ->
                MesinPerang.BIAYA_LATIH_INSTAN_PER_PRAJURIT
            latihKudaMode ->
                MesinPerang.BIAYA_LATIH_KUDA_PER_PRAJURIT
            else -> MesinPerang.BIAYA_LATIH_PER_PRAJURIT
        }
        val jumlah = sim.emasPemain() / per
        if (jumlah <= 0L) {
            kabarToast("Emasmu tak cukup")
            return
        }
        val sukses = if (latihInstanMode) {
            sim.latihInstanPemain(jumlah, latihKudaMode)
        } else {
            sim.latihPemain(jumlah, latihKudaMode)
        }
        if (!sukses) {
            kabarToast("Emasmu tak cukup")
        } else {
            kabarToast(
                if (latihInstanMode) {
                    "⚡ ${MesinPerang.formatAngka(jumlah)} " +
                        "prajurit langsung bergabung " +
                        "ke garnisunmu!"
                } else {
                    "🎖️ ${MesinPerang.formatAngka(jumlah)} " +
                        "prajurit masuk antrean latihan"
                }
            )
        }
        segarkanPanelLatih()
    }


    /** Profil persisten (v5.1): koin & seluruh
     *  pasukan milik pemain saat ini. */
    private fun perbaruiProfilDariSim() {
        val sim = game.sim
        val pemain = sim.pemainKubu()
        var pasukanTotal = pemain.kerajaan.garnisun +
            pemain.kerajaan.garnisunKuda +
            (pemain.pasukan?.kolam ?: 0L) +
            (pemain.pasukanKuda?.kolam ?: 0L) +
            (pemain.kontingen?.kolam ?: 0L)
        for (pt in sim.pasukanTambangs) {
            if (pt.pemilik.pemain) {
                pasukanTotal += pt.kolam
            }
        }
        DataWars.koinProfil = pemain.emas
        DataWars.pasukanProfil = pasukanTotal
        DataWars.profilAda = true
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(penyegar)
        // Simpan keadaan (v5.1): permainan yang belum
        // selesai tersimpan utuh untuk MUAT ULANG;
        // profil koin & pasukan selalu diperbarui.
        if (!sudahSelesai) {
            DataWars.keadaanTersimpan =
                game.sim.serialisasi()
        }
        perbaruiProfilDariSim()
        DataWars.simpan(this)
    }

    override fun onResume() {
        super.onResume()
        if (!sudahSelesai) {
            handler.removeCallbacks(penyegar)
            handler.post(penyegar)
        }
    }

    /** Label per kubu: infantri + BERKUDA + kerajaan
     *  (v5.5: TIGA per kubu — jumlahnya HARUS sama
     *  dengan yang dikeluarkan RowGame.posisiLabel(),
     *  kalau tidak segarkanLabel menolak menggambar
     *  semuanya dan semua label jadi kosong). */
    private fun buatLabel() {
        val lapisan = findViewById<FrameLayout>(R.id.lapisanLabel)
        for (kubu in game.sim.kubus) {
            repeat(3) { j ->
                val tv = TextView(this)
                tv.setBackgroundResource(R.drawable.bg_label)
                tv.setTextColor(Color.parseColor("#FFFFFF"))
                tv.textSize = 11f
                tv.gravity = Gravity.CENTER
                tv.setPadding(10, 4, 10, 4)
                tv.visibility = View.GONE
                tv.tag = when (j) {
                    0 -> "pasukan:${kubu.indeks}"
                    1 -> "kuda:${kubu.indeks}"
                    else -> "kerajaan:${kubu.indeks}"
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
        // Label tambahan: 12 konvoi + 2 rally (v4.4)
        // + 4 rombongan tambang (v4.8) + 1 Takhta
        // (v7.0) + 10 BARBAR (v7.2/v8.0) = 29,
        // urutannya sama dengan tambahan di
        // RowGame.posisiLabel().
        repeat(29) { j ->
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
        // Label Holy (v7.0): satu label terakhir.
        val tvHoly = TextView(this)
        tvHoly.setBackgroundResource(R.drawable.bg_label)
        tvHoly.setTextColor(Color.parseColor("#FFE082"))
        tvHoly.textSize = 11f
        tvHoly.gravity = Gravity.CENTER
        tvHoly.setPadding(10, 4, 10, 4)
        tvHoly.visibility = View.GONE
        tvHoly.tag = "holy"
        findViewById<FrameLayout>(R.id.lapisanLabel)
            .addView(
                tvHoly,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        labelViews.add(tvHoly)
    }

    /** Penyegar UI berkala. SELURUH bacaan
     *  keadaan sim dari utas UI berjalan di
     *  bawah kunci sim yang sama dengan
     *  langkah & render (fix NPE v8.0: balapan
     *  utas membuat pengurutan daftar konvoi
     *  membaca elemen null dan crash). */
    private fun segarkanUi() {
        synchronized(game.sim.kunci) {
            segarkanUiInti()
        }
    }

    private fun segarkanUiInti() {
        val sim = game.sim
        tvPasukan.text =
            "🔵 ${MesinPerang.formatAngka(sim.kolamPemainTotal())}" +
                " • 🪙 ${MesinPerang.formatAngka(sim.emasPemain())}" +
                " • ⚡ ${MesinPerang.formatAngka(sim.powerKubu(sim.pemainKubu()))}"
        tvSisa.text = "🏰 ${sim.kerajaanHidup()} kerajaan" +
            // (v8.12) Hitung mundur event
            // perdamaian di HUD selama berlaku.
            (if (sim.perdamaianAktif()) {
                " • 🕊️ Damai " +
                    fmtTik(sim.tikSisaPerdamaian())
            } else {
                ""
            }) +
            // (v8.18) Hitung mundur event
            // penjarahan di HUD.
            (if (sim.penjarahanAktif()) {
                " • 💰 Jarah " +
                    fmtTik(sim.tikSisaPenjarahan())
            } else {
                ""
            }) +
            // (v8.14) Keadaan skill perisai
            // pemain di teks tombolnya.
            run {
                val pemain = sim.pemainKubu()
                btnSkillPerisai.text = when {
                    sim.perisaiAktif(pemain) ->
                        "🛡️ Aktif " + fmtTik(
                            pemain.kerajaan
                                .perisaiSampai - sim.tick
                        )
                    sim.tick <
                        pemain.tikPerisaiSkillSiap ->
                        "🛡️ ⏳ " + fmtTik(
                            pemain.tikPerisaiSkillSiap -
                                sim.tick
                        )
                    else -> "🛡️ Perisai"
                }
                ""
            } +
            run {
                val pemilikH = sim.holyPemilik()
                when {
                    sim.holyTerbuka() ->
                        if (pemilikH != null) {
                            " • 👑 Raja: " +
                                pemilikH.nama +
                                " ⚔️ " +
                                fmtTik(
                                    sim.tikSisaJendelaLK()
                                )
                        } else {
                            " • 👑 TAKHTA TERBUKA ⚔️ " +
                                fmtTik(
                                    sim.tikSisaJendelaLK()
                                )
                        }
                    pemilikH != null ->
                        " • 👑 Raja: " +
                            pemilikH.nama + " 🛡️ " +
                            fmtTik(
                                sim.tikSisaShieldLK()
                            )
                    else ->
                        " • 👑 🛡️ " +
                            fmtTik(
                                sim.tikSisaShieldLK()
                            )
                }
            }
        segarkanBarUndangan()
        segarkanBarRally()
        segarkanBarGabungRallyJalan()
        if (panelPeringkat.visibility == View.VISIBLE) {
            segarkanPanelPeringkat()
        }
        if (panelKlan.visibility == View.VISIBLE) {
            segarkanPanelKlan()
        }
        if (panelUpgradeKerajaan.visibility ==
            View.VISIBLE
        ) {
            segarkanPanelUpgradeKerajaan()
        }
        if (panelHoly.visibility == View.VISIBLE) {
            segarkanPanelHoly()
        }
        segarkanPanelMisi()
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
        // (v8.9) Ikon selalu 🏰: tombol ini
        // perintah PULANG ke kerajaan sendiri.
        btnMasuk.visibility =
            if (sim.pemainBisaPerintahMasuk()) {
                View.VISIBLE
            } else {
                View.GONE
            }
        btnMasuk.isEnabled = true
        btnMasuk.text = "🏰"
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
        // Ikon BERKUDA (v5.5) di samping ikon infantri:
        // tampil selama garnisun kuda bisa dikeluarkan.
        btnKeluarKuda.visibility =
            if (sim.pemainBisaKeluarKuda()) {
                View.VISIBLE
            } else {
                View.GONE
            }
        btnKeluarKuda.isEnabled = true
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
        if (panelMenuKerajaan.visibility == View.VISIBLE) {
            segarkanMenuKerajaan()
        }
        if (panelRumahSakit.visibility == View.VISIBLE) {
            segarkanPanelRs(false)
        }
        if (panelLatih.visibility == View.VISIBLE) {
            segarkanPanelLatih()
        }
        if (panelTambang.visibility == View.VISIBLE) {
            segarkanPanelTambang()
        }
        // Label-label mengikuti posisi dunia pasukan/kerajaan.
        // Gambar sebanyak yang tersedia di KEDUA sisi
        // (v5.5.1): dulu penjaga "ukuran harus sama
        // persis" membuat SEMUA label kosong total
        // saat jumlahnya meleset — kini selisih hanya
        // memotong label terakhir, tidak semuanya.
        val posisi = game.posisiLabel()
        val jumlahLabel = min(posisi.size, labelViews.size)
        if (jumlahLabel > 0) {
            for (i in 0 until jumlahLabel) {
                val info = posisi[i]
                val tv = labelViews[i]
                if (!info.tampil) {
                    tv.visibility = View.GONE
                    continue
                }
                tv.visibility = View.VISIBLE
                // Batas label kubu kini dinamis: jumlah
                // kubu bertambah di v5 (16 kerajaan).
                val batasKubu = sim.kubus.size * 3
                if (i >= batasKubu) {
                    // Label konvoi & rally: daftarnya dari
                    // helper yang sama dengan penggambar,
                    // jadi teks selalu menempel di unit
                    // yang benar (v4.4).
                    tv.text = if (i >= batasKubu + 19) {
                        // Label BARBAR (v7.2).
                        val bb = sim.barbarans
                            .getOrNull(i - batasKubu - 19)
                        if (bb == null || bb.musnah) {
                            ""
                        } else {
                            "🪓 BARBAR\n" +
                                MesinPerang.formatAngka(
                                    bb.kolam
                                ) + " prajurit"
                        }
                    } else if (i >= batasKubu + 18) {
                        // Label Holy (v7.0).
                        val pemilikH = sim.holyPemilik()
                        when {
                            !sim.holyTerbuka() ->
                                "👑 LOST KINGDOM\n🛡️ " +
                                    fmtTik(
                                        sim.tikSisaShieldLK()
                                    ) +
                                    if (pemilikH != null) {
                                        "\n👑 RAJA: " +
                                            pemilikH.nama
                                    } else {
                                        ""
                                    }
                            pemilikH != null ->
                                "👑 LOST KINGDOM\n👑 RAJA: " +
                                    pemilikH.nama + "\nHP " +
                                    MesinPerang.formatAngka(
                                        sim.holyHp
                                    ) + "\n⚔️ " +
                                    fmtTik(
                                        sim.tikSisaJendelaLK()
                                    )
                            else ->
                                "👑 LOST KINGDOM\nHP " +
                                    MesinPerang.formatAngka(
                                        sim.holyHp
                                    ) + "\n⚔️ " +
                                    fmtTik(
                                        sim.tikSisaJendelaLK()
                                    )
                        }
                    } else if (i >= batasKubu + 14) {
                        // Label rombongan tambang (v4.8):
                        // isi saku mereka saat ini.
                        val pt = sim.tambangUntukLabel()
                            .getOrNull(i - batasKubu - 14)
                        if (pt == null) {
                            ""
                        } else {
                            "⛏️ ${pt.pemilik.nama}\n🪙 " +
                                MesinPerang.formatAngka(
                                    pt.sakuBulat()
                                ) + " / " +
                                MesinPerang.formatAngka(
                                    pt.kapasitas()
                                )
                        }
                    } else if (i >= batasKubu + 12) {
                        val r = sim.rallyUntukLabel()
                            .getOrNull(i - batasKubu - 12)
                        if (r == null) {
                            ""
                        } else if (r.meluncur) {
                            // TANDA rally sekutu
                            // (v8.7): label khusus
                            // agar mudah dikenali
                            // di peta.
                            if (r.pembentuk.pemain ||
                                sim.beraliansi(
                                    sim.pemainKubu(),
                                    r.pembentuk
                                )
                            ) {
                                "🚩 RALLY SEKUTU\n" +
                                    MesinPerang
                                        .formatAngka(
                                            r.kolam
                                        )
                            } else {
                                "🚩 RALLY\n" +
                                    MesinPerang
                                        .formatAngka(
                                            r.kolam
                                        )
                            }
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
                            .getOrNull(i - batasKubu)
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
                val kubu = sim.kubus[i / 3]
                val sekutu = !kubu.pemain &&
                    sim.beraliansi(sim.pemainKubu(), kubu)
                tv.text = if (i % 3 == 0) {
                    val p = kubu.pasukan
                    if (p == null) {
                        ""
                    } else {
                        (if (sekutu) "🤝 " else "") +
                            "${kubu.nama}\n" +
                            MesinPerang.formatAngka(p.kolam)
                    }
                } else if (i % 3 == 1) {
                    val p = kubu.pasukanKuda
                    if (p == null) {
                        ""
                    } else {
                        (if (sekutu) "🤝 " else "") +
                            "🐎 ${kubu.nama}\n" +
                            MesinPerang.formatAngka(p.kolam)
                    }
                } else {
                    val k = kubu.kerajaan
                    if (k.hancur) {
                        "🏰 ${kubu.nama}\n💥 HANCUR"
                    } else {
                        "🏰 ${kubu.nama}" +
                            (if (sekutu) " 🤝" else "") +
                            (if (sim.perisaiAktif(kubu)) {
                                " 🛡️"
                            } else {
                                ""
                            }) +
                            "\nHP " +
                            MesinPerang.formatAngka(k.hp) +
                            " • 👥 " +
                            MesinPerang.formatAngka(
                                k.garnisun + k.garnisunKuda +
                                    k.tamuTotal()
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
        rapikanLabelBertumpuk()
    }

    /** Anti-tumpuk label (v8.1, koreksi
     *  pengguna: label kerajaan BERTUMPUK tak
     *  terbaca saat kerajaan berdekatan / zoom
     *  jauh). Sesudah semua label ditempatkan,
     *  label yang perseginya bertabrakan digeser
     *  ke bawah label berprioritas lebih tinggi
     *  (label pemain > kastil > lainnya).
     *  Dihitung segar dari posisi asli tiap
     *  penyegaran, jadi stabil (tidak merayap). */
    private fun rapikanLabelBertumpuk() {
        val sim = game.sim
        val batasKubu = sim.kubus.size * 3
        val indeksPemain = sim.pemainKubu().indeks
        class Kotak(
            val tv: TextView,
            val x: Float,
            var y: Float,
            val w: Float,
            val h: Float,
            val prioritas: Int
        )
        val kotak = mutableListOf<Kotak>()
        for (i in labelViews.indices) {
            val tv = labelViews[i]
            if (tv.visibility != View.VISIBLE) continue
            if (tv.measuredWidth <= 0) continue
            val prioritas = when {
                i < batasKubu && i / 3 == indeksPemain -> 0
                i < batasKubu && i % 3 == 2 -> 1
                else -> 2
            }
            kotak.add(
                Kotak(
                    tv, tv.x, tv.y,
                    tv.measuredWidth.toFloat(),
                    tv.measuredHeight.toFloat(),
                    prioritas
                )
            )
        }
        val urut = kotak.sortedWith(
            compareBy({ it.prioritas }, { it.y })
        )
        val terpasang = mutableListOf<Kotak>()
        val tinggiLayar =
            (kotak.firstOrNull()?.tv?.parent as? View)
                ?.height?.toFloat()
                ?.takeIf { it > 0f } ?: Float.MAX_VALUE
        for (k in urut) {
            var geser = 0
            while (geser < 5) {
                val tabrak = terpasang.firstOrNull { t ->
                    k.x < t.x + t.w + 3f &&
                        k.x + k.w + 3f > t.x &&
                        k.y < t.y + t.h + 3f &&
                        k.y + k.h + 3f > t.y
                } ?: break
                val yBaru = tabrak.y + tabrak.h + 3f
                if (yBaru + k.h > tinggiLayar) {
                    k.y = tabrak.y - k.h - 3f
                    break
                }
                k.y = yBaru
                geser++
            }
            terpasang.add(k)
        }
        for (k in kotak) {
            k.tv.y = k.y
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
        menuPasukanKuda = false
        menuModeJumlah = 0
        panelLatih.visibility = View.GONE
        panelMenuKerajaan.visibility = View.GONE
        panelRumahSakit.visibility = View.GONE
        panelUpgradeKerajaan.visibility = View.GONE
        panelPilihLatih.visibility = View.GONE
        panelTambang.visibility = View.GONE
        panelPeringkat.visibility = View.GONE
        panelKlan.visibility = View.GONE
        panelHoly.visibility = View.GONE
        panelMisi.visibility = View.GONE
        menuTambangIndeks = -1
        panelKerajaan.visibility = View.VISIBLE
        segarkanPanel()
    }

    /** Panel untuk pasukan lapangan yang diketuk
     *  (v4.3): info + tombol RALLY untuk musuh.
     *  Kini membedakan infantri & berkuda (v5.5). */
    private fun bukaPanelPasukan(
        indeks: Int, kuda: Boolean = false
    ) {
        if (sudahSelesai) return
        val target = game.sim.kubus.getOrNull(indeks) ?: return
        val p = if (kuda) {
            target.pasukanKuda
        } else {
            target.pasukan
        }
        if (p == null) return
        menuPasukanKuda = kuda
        menuIndeksPasukan = indeks
        menuIndeks = -1
        menuModeJumlah = 0
        panelLatih.visibility = View.GONE
        panelMenuKerajaan.visibility = View.GONE
        panelRumahSakit.visibility = View.GONE
        panelUpgradeKerajaan.visibility = View.GONE
        panelPilihLatih.visibility = View.GONE
        panelTambang.visibility = View.GONE
        panelPeringkat.visibility = View.GONE
        panelKlan.visibility = View.GONE
        panelHoly.visibility = View.GONE
        panelMisi.visibility = View.GONE
        menuTambangIndeks = -1
        panelKerajaan.visibility = View.VISIBLE
        segarkanPanel()
    }

    private fun tutupPanel() {
        menuIndeks = -1
        menuIndeksPasukan = -1
        menuPasukanKuda = false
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

    /** Status rally yang sedang melibatkan
     *  pemain (v8.4): target, fase & kekuatannya
     *  — ditampilkan agar tombol rally tidak
     *  lagi "hilang" tanpa penjelasan saat
     *  pemain sedang terlibat rally lain. */
    private fun teksStatusRallyPemain(): String {
        val sim = game.sim
        val r = sim.rallyMelibatkan(sim.pemainKubu())
            ?: return "Tidak ada rally berjalan"
        val fase = when {
            !r.meluncur ->
                "sedang dibentuk (⏳ " +
                    (r.tikSisa * 33 / 1000)
                        .coerceAtLeast(0) + " dtk)"
            r.bertarungSisa > 0 -> "sedang BERTARUNG"
            else -> "sedang meluncur ke target"
        }
        return "🚩 Rally ke " + r.namaTarget() +
            " (" + MesinPerang.formatAngka(r.kolam) +
            " prajurit) — " + fase +
            ". Satu rally dalam satu waktu."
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
            target.klanId != 0 ->
                "🛡️ " + sim.namaKlanDari(target.klanId)
            else -> "⚔️ MUSUH"
        }
        var info = "HP " +
            MesinPerang.formatAngka(k.hp) + " • 👥 " +
            MesinPerang.formatAngka(
                k.garnisun + k.garnisunKuda + k.tamuTotal()
            ) +
            "\n🗡️ " +
            MesinPerang.formatAngka(k.garnisun) +
            " • 🐎 " +
            MesinPerang.formatAngka(k.garnisunKuda) +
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
        // Statistik perang + gaya main + brankas (v5,
        // permintaan pengguna: tampil di menu klik
        // kerajaan player maupun bot).
        info += "\n💀 Gugur: " +
            MesinPerang.formatAngka(target.totalMati) +
            " • ⚔️ Membunuh: " +
            MesinPerang.formatAngka(target.totalMembunuh)
        if (!target.pemain) {
            info += "\n🎭 Gaya: ${target.namaGaya()}"
        }
        info += "\n🛡️ Brankas Lv " +
            "${k.levelBrankas} — melindungi 🪙 " +
            MesinPerang.formatAngka(
                sim.kapasitasBrankas(target)
            )
        info += "\n⚡ POWER: " +
            MesinPerang.formatAngka(sim.powerKubu(target))
        info += if (target.klanId != 0) {
            "\n🛡️ Klan: " + sim.namaKlanDari(target.klanId) +
                " (" + sim.anggotaKlan(target.klanId).size +
                " anggota)"
        } else {
            "\n🛡️ Klan: —"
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
                // Profil kerajaan pemain (v5.1): HANYA
                // Masuk/Keluar — latih & brankas TIDAK
                // di sini, keduanya pindah ke MENU
                // KERAJAAN (tombol 🏰), sesuai perintah
                // pengguna: profil ≠ menu kerajaan.
                aksiMenuC = aturTombolMenu(
                    btnMenuC, null, null
                )
                aksiMenuD = aturTombolMenu(
                    btnMenuD, null, null
                )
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
                    aturTombolMenu(btnMenuC, null, null)
                }
            }
            else -> {
                // Sistem klan (v6.0): tak ada lagi
                // tombol minta aliansi berpasangan —
                // aliansi hanya lewat KLAN (10 besar
                // mendirikan, sisanya diundang).
                aksiMenuA = if (target.klanId != 0) {
                    aturTombolMenu(
                        btnMenuA,
                        "🛡️ " + sim.namaKlanDari(target.klanId)
                    ) {
                        kabarToast(
                            target.nama + " anggota " +
                                sim.namaKlanDari(target.klanId)
                        )
                    }
                } else {
                    aturTombolMenu(btnMenuA, null, null)
                }
                // Tombol RALLY (permintaan pengguna, v4.3).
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
                    else ->
                        aturTombolMenu(
                            btnMenuB, "🚩 Rally Berjalan"
                        ) {
                            kabarToast(
                                teksStatusRallyPemain()
                            )
                        }
                }
                aksiMenuC = aturTombolMenu(btnMenuC, null, null)
            }
        }
        // Baris pilihan jumlah (kirim emas / bantuan /
        // gabung & bentuk rally).
        when (menuModeJumlah) {
            1 -> {
                sembunyikanBarisSeekRally()
                barisJumlah.visibility = View.VISIBLE
                jumlahPilihan =
                    longArrayOf(5_000L, 15_000L, 50_000L)
                btnJumlah1.text = "🪙 5 rb"
                btnJumlah2.text = "🪙 15 rb"
                btnJumlah3.text = "🪙 50 rb"
            }
            2 -> {
                sembunyikanBarisSeekRally()
                barisJumlah.visibility = View.VISIBLE
                jumlahPilihan =
                    longArrayOf(5_000L, 10_000L, 25_000L)
                btnJumlah1.text = "⚔️ 5 rb"
                btnJumlah2.text = "⚔️ 10 rb"
                btnJumlah3.text = "⚔️ 25 rb"
            }
            3, 6 -> segarkanBarisSeekRally()
            4, 5 -> {
                sembunyikanBarisSeekRally()
                barisJumlah.visibility = View.VISIBLE
                jumlahPilihan =
                    longArrayOf(10_000L, 25_000L, 50_000L)
                btnJumlah1.text = "🚩 10 rb"
                btnJumlah2.text = "🚩 25 rb"
                btnJumlah3.text = "🚩 50 rb"
            }
            else -> {
                sembunyikanBarisSeekRally()
                barisJumlah.visibility = View.GONE
            }
        }
    }

    /** Panel mode PASUKAN (v4.3): pasukan musuh yang
     *  sedang berjalan pun punya menu — dengan tombol
     *  RALLY di dalamnya, sesuai permintaan. */
    private fun segarkanPanelPasukan() {
        val sim = game.sim
        val target = sim.kubus.getOrNull(menuIndeksPasukan)
        val p = if (menuPasukanKuda) {
            target?.pasukanKuda
        } else {
            target?.pasukan
        }
        if (target == null || p == null || p.musnah) {
            tutupPanel()
            return
        }
        val indeks = menuIndeksPasukan
        val pemain = sim.pemainKubu()
        aksiMenuD = aturTombolMenu(btnMenuD, null, null)
        tvMenuJudul.text = if (menuPasukanKuda) {
            "🐎 Kavaleri ${target.nama}"
        } else {
            "🚶 Pasukan ${target.nama}"
        }
        tvMenuStatus.text = when {
            target.pemain -> "🔵 PASUKANMU"
            sim.beraliansi(pemain, target) ->
                "🤝 PASUKAN SEKUTU"
            else -> "⚔️ PASUKAN MUSUH"
        }
        var info = "⚡ POWER " +
            MesinPerang.formatAngka(sim.powerKubu(target)) +
            if (target.klanId != 0) {
                " • 🛡️ " + sim.namaKlanDari(target.klanId)
            } else {
                ""
            } +
            "\n⚔️ " +
            MesinPerang.formatAngka(p.kolam) +
            " prajurit di lapangan" +
            "\n🏰 Kastilnya: HP " +
            MesinPerang.formatAngka(target.kerajaan.hp) +
            " • 👥 " +
            MesinPerang.formatAngka(
                target.kerajaan.garnisun +
                    target.kerajaan.garnisunKuda +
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
                    if (!sim.perintahMasukSatuPasukan(p)) {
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
                    else ->
                        aturTombolMenu(
                            btnMenuA, "🚩 Rally Berjalan"
                        ) {
                            kabarToast(
                                teksStatusRallyPemain()
                            )
                        }
                }
                // Sistem klan (v6.0): aliansi hanya
                // lewat klan — tak ada tombol minta
                // aliansi berpasangan di sini.
                aksiMenuB = aturTombolMenu(btnMenuB, null, null)
                aksiMenuC = aturTombolMenu(btnMenuC, null, null)
            }
        }
        when (menuModeJumlah) {
            3 -> segarkanBarisSeekRally()
            4, 5 -> {
                sembunyikanBarisSeekRally()
                barisJumlah.visibility = View.VISIBLE
                jumlahPilihan =
                    longArrayOf(10_000L, 25_000L, 50_000L)
                btnJumlah1.text = "🚩 10 rb"
                btnJumlah2.text = "🚩 25 rb"
                btnJumlah3.text = "🚩 50 rb"
            }
            else -> {
                sembunyikanBarisSeekRally()
                barisJumlah.visibility = View.GONE
            }
        }
    }

    // ===== UI KLAN, LEADERBOARD & RALLY (v6.0) =====

    /** Bar undangan klan di atas layar. */
    private fun segarkanBarUndangan() {
        val sim = game.sim
        val id = sim.undanganPemain.firstOrNull()
        if (id == null || sim.pemainKubu().klanId != 0) {
            barisUndangan.visibility = View.GONE
            undanganTampilId = 0
            return
        }
        undanganTampilId = id
        val pemimpin = sim.pemimpinKlan(id)
        tvUndangan.text = "📩 " + sim.namaKlanDari(id) +
            " (pemimpin " + (pemimpin?.nama ?: "?") +
            ") mengundangmu bergabung!"
        barisUndangan.visibility = View.VISIBLE
    }

    /** Bar kabar rally sekutu klan. */
    /** Format sisa tik menjadi "M:SS". */
    private fun fmtTik(tik: Long): String {
        val dtk = (tik * 33L / 1000L).coerceAtLeast(0L)
        return (dtk / 60).toString() + ":" +
            "%02d".format(dtk % 60)
    }

    /** Bar melayang GABUNG RALLY BERJALAN
     *  (v8.7): muncul saat salah satu
     *  pasukan pemain cukup dekat dengan
     *  rally sekutu yang SUDAH berangkat —
     *  sekali ketuk, pasukan melebur masuk
     *  rally itu di tengah jalan. */
    private fun segarkanBarGabungRallyJalan() {
        val sim = game.sim
        val r = sim.rallyBerjalanDekatPemain()
        if (r == null ||
            r.id in gabungRallyDilewatkan
        ) {
            barisGabungRallyJalan.visibility =
                View.GONE
            gabungRallyJalanId = 0
            return
        }
        gabungRallyJalanId = r.id
        tvGabungRallyJalan.text =
            "🚩 Rally " + r.pembentuk.nama +
                " (" +
                MesinPerang.formatAngka(r.kolam) +
                ") lewat di dekat pasukanmu!"
        barisGabungRallyJalan.visibility =
            View.VISIBLE
    }

    private fun segarkanBarRally() {
        val sim = game.sim
        val pemain = sim.pemainKubu()
        if (pemain.klanId == 0) {
            barisKabarRally.visibility = View.GONE
            return
        }
        val r = sim.rallies.firstOrNull {
            !it.meluncur &&
                it.pembentuk !== pemain &&
                sim.beraliansi(pemain, it.pembentuk) &&
                !it.kontribusi.containsKey(pemain) &&
                it.id !in kabarRallyDilewatkan &&
                sim.rallyMelibatkan(pemain) == null
        }
        if (r == null) {
            barisKabarRally.visibility = View.GONE
            kabarRallyId = 0
            return
        }
        kabarRallyId = r.id
        tvKabarRally.text = "🚩 " + r.pembentuk.nama +
            " membentuk RALLY ke " + r.namaTarget() +
            " — " + MesinPerang.formatAngka(r.kolam) +
            " terkumpul, ±" + (r.tikSisa * 33 / 1000) +
            " dtk lagi!"
        barisKabarRally.visibility = View.VISIBLE
    }

    /** Panel MISI (v7.2): misi aktif pemain,
     *  progresnya & hadiahnya; buff misi yang
     *  sedang berjalan juga ditampilkan. */
    private fun bukaPanelMisi() {
        panelMisi.visibility = View.VISIBLE
        segarkanPanelMisi()
    }

    private fun segarkanPanelMisi() {
        if (panelMisi.visibility != View.VISIBLE) return
        val pemain = game.sim.pemainKubu()
        val m = pemain.misi
        val sb = StringBuilder()
        if (m == null) {
            sb.append("Misi baru sedang disiapkan…")
        } else {
            val progres = min(
                game.sim.nilaiMisi(pemain, m.jenis) -
                    m.dasar,
                m.target
            )
            sb.append(game.sim.deskripsiMisi(m))
            sb.append("\nProgres: ")
            sb.append(MesinPerang.formatAngka(progres))
            sb.append(" / ")
            sb.append(MesinPerang.formatAngka(m.target))
            sb.append("\nHadiah: ")
            sb.append(game.sim.teksHadiahMisi(m))
        }
        if (game.sim.tick < pemain.buffMisiSampai) {
            val sisaDetik =
                (pemain.buffMisiSampai - game.sim.tick) /
                    30L
            sb.append(
                "\n⚡ Buff misimu AKTIF: serang +15% " +
                    "(±" + sisaDetik + " detik lagi)"
            )
        }
        sb.append(
            "\n\nBot juga menjalankan misi yang sama " +
                "dan menerima hadiahnya. Kalahkan " +
                "gerombolan 🪓 BARBAR di peta untuk " +
                "hadiah emas & misi barbar!"
        )
        tvMisiIsi.text = sb.toString()
    }

    private fun bukaPanelHoly() {
        if (sudahSelesai) return
        tutupPanel()
        panelLatih.visibility = View.GONE
        panelMenuKerajaan.visibility = View.GONE
        panelRumahSakit.visibility = View.GONE
        panelUpgradeKerajaan.visibility = View.GONE
        panelPilihLatih.visibility = View.GONE
        panelTambang.visibility = View.GONE
        panelPeringkat.visibility = View.GONE
        panelKlan.visibility = View.GONE
        panelHoly.visibility = View.GONE
        panelMisi.visibility = View.GONE
        menuTambangIndeks = -1
        panelHoly.visibility = View.VISIBLE
        segarkanPanelHoly()
    }

    private fun segarkanPanelHoly() {
        val sim = game.sim
        val pemain = sim.pemainKubu()
        val pemilik = sim.holyPemilik()
        val sb = StringBuilder()
        if (!sim.holyTerbuka()) {
            sb.append(
                "🛡️ Lost Kingdom ber-SHIELD — TIDAK " +
                    "bisa diserang sama sekali. " +
                    "Jendela serangan 5 menit " +
                    "berikutnya dibuka dalam ±" +
                    fmtTik(sim.tikSisaShieldLK()) +
                    ".\n"
            )
            sb.append(
                when {
                    pemilik == null ->
                        "👑 Takhta kosong — belum ada " +
                            "raja. Rebutlah di jendela " +
                            "berikutnya!"
                    pemilik === pemain ->
                        "👑 MILIKMU! Shield melindungimu " +
                            "di luar jendela serangan."
                    else ->
                        "👑 Dikuasai ${pemilik.nama}" +
                            if (sim.beraliansi(
                                    pemain, pemilik
                                )
                            ) {
                                " (sekutu klanmu 🤝)"
                            } else {
                                ""
                            }
                } + "\n"
            )
            sb.append(
                "❤️ HP: " +
                    MesinPerang.formatAngka(sim.holyHp) +
                    " / " +
                    MesinPerang.formatAngka(
                        SimDunia.HOLY_HP_MAKS
                    ) + "\n\n"
            )
        } else {
            sb.append(
                "⚔️ JENDELA SERANGAN TERBUKA — " +
                    "tersisa ±" +
                    fmtTik(sim.tikSisaJendelaLK()) +
                    "!\n"
            )
            sb.append(
                "❤️ HP: " +
                    MesinPerang.formatAngka(sim.holyHp) +
                    " / " +
                    MesinPerang.formatAngka(
                        SimDunia.HOLY_HP_MAKS
                    ) + "\n"
            )
            sb.append(
                when {
                    pemilik == null ->
                        "👑 Belum ada pemilik — rebutlah!"
                    pemilik === pemain ->
                        "👑 MILIKMU! Pertahankan — " +
                            "seluruh peta mengincarnya."
                    else ->
                        "👑 Dikuasai ${pemilik.nama}" +
                            if (sim.beraliansi(
                                    pemain, pemilik
                                )
                            ) {
                                " (sekutu klanmu 🤝)"
                            } else {
                                ""
                            }
                } + "\n\n"
            )
        }
        sb.append(
            "✨ Berkat pemiliknya (selama menguasai):" +
                "\n• Serang pasukan +20%" +
                "\n• HP pasukan +20% (kerusakan " +
                "diterima lebih kecil)" +
                "\n• Kecepatan gerak +15%" +
                "\n• 🪙 +25 emas per tik dari " +
                "persembahan" +
                "\n• 🪙 " +
                MesinPerang.formatAngka(
                    SimDunia.HOLY_EMAS_REBUT
                ) + " seketika saat merebut"
        )
        tvHolyInfo.text = sb.toString()
        // (v8.8) Tombol serang selalu tersedia
        // selama takhta bukan milik pemain:
        // memerintah saat ber-shield berarti
        // pasukan berjalan & MENUNGGU di takhta
        // sampai shield turun.
        btnHolySerang.visibility =
            if (pemilik !== pemain) {
                View.VISIBLE
            } else {
                View.GONE
            }
    }

    private fun bukaPanelPeringkat() {
        if (sudahSelesai) return
        tutupPanel()
        panelLatih.visibility = View.GONE
        panelMenuKerajaan.visibility = View.GONE
        panelRumahSakit.visibility = View.GONE
        panelUpgradeKerajaan.visibility = View.GONE
        panelPilihLatih.visibility = View.GONE
        panelTambang.visibility = View.GONE
        panelKlan.visibility = View.GONE
        panelHoly.visibility = View.GONE
        panelMisi.visibility = View.GONE
        menuTambangIndeks = -1
        panelPeringkat.visibility = View.VISIBLE
        segarkanPanelPeringkat()
    }

    private fun segarkanPanelPeringkat() {
        val sim = game.sim
        val papan = sim.papanPeringkat()
        val sb = StringBuilder()
        if (!sim.eraKlanDimulai) {
            sb.append(
                "📯 Era Klan mulai di menit ke-10: " +
                    "10 teratas mendirikan klan.\n\n"
            )
        }
        papan.forEachIndexed { i, kubu ->
            val penanda = when {
                kubu.pemain -> " 👈 KAMU"
                sim.holyPemilik() === kubu ->
                    " 👑 RAJA KD " + SimDunia.NOMOR_KD
                sim.pemimpinKah(kubu) -> " 👑"
                else -> ""
            }
            sb.append("${i + 1}. ${kubu.nama}$penanda\n")
            sb.append(
                "   ⚡ " + MesinPerang.formatAngka(
                    sim.powerKubu(kubu)
                )
            )
            if (kubu.klanId != 0) {
                sb.append(
                    " • 🛡️ " +
                        sim.namaKlanDari(kubu.klanId)
                )
            }
            sb.append("\n")
        }
        tvPeringkatIsi.text = sb.toString()
    }

    private fun bukaPanelKlan() {
        if (sudahSelesai) return
        tutupPanel()
        panelLatih.visibility = View.GONE
        panelMenuKerajaan.visibility = View.GONE
        panelRumahSakit.visibility = View.GONE
        panelUpgradeKerajaan.visibility = View.GONE
        panelPilihLatih.visibility = View.GONE
        panelTambang.visibility = View.GONE
        panelPeringkat.visibility = View.GONE
        menuTambangIndeks = -1
        modePanelKlan = 0
        tandaPanelKlan = ""
        panelKlan.visibility = View.VISIBLE
        segarkanPanelKlan()
    }

    /** Tombol aksi dinamis di panel klan. */
    private fun buatTombolKlan(
        teks: String, aksi: () -> Unit
    ): Button {
        val b = Button(this)
        b.text = teks
        b.textSize = 11f
        b.setTextColor(Color.parseColor("#FFFFFF"))
        b.setBackgroundResource(R.drawable.bg_panel_wars)
        b.setPadding(8, 8, 8, 8)
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = 6
        b.layoutParams = lp
        b.setOnClickListener { aksi() }
        return b
    }

    /** Mode daftar panel klan (v8.16):
     *  0 = ringkasan, 1 = ✉️ SURAT
     *  (permintaan gabung), 2 = 👢 KICK
     *  (daftar yang bisa dikeluarkan). */
    private var modePanelKlan: Int = 0

    /** Tanda tangan struktural isi tombol
     *  panel klan (v8.16). PERBAIKAN
     *  LAPORAN PENGGUNA: dulu panel ini
     *  dibangun ulang pada SETIAP
     *  penyegaran UI (tiap 50 ms) —
     *  tombol dihancurkan & dibuat lagi
     *  20x/detik, jadi ketukan tak pernah
     *  sempat terdaftar (daftar kick
     *  dipencet tak bereaksi) dan teks
     *  info cabang berklan tak terpasang
     *  untuk non-pemimpin. Kini tombol
     *  hanya dibangun ulang bila tanda
     *  tangan ini berubah. */
    private var tandaPanelKlan: String = ""

    private fun segarkanPanelKlan() {
        val sim = game.sim
        val pemain = sim.pemainKubu()
        // --- Tanda tangan struktural ---
        val sbT = StringBuilder()
        sbT.append(if (sim.eraKlanDimulai) 1 else 0)
        sbT.append('|').append(pemain.klanId)
        sbT.append('|').append(modePanelKlan)
        sbT.append('|').append(
            if (sim.pemimpinKah(pemain)) 1 else 0)
        sbT.append('|').append(
            sim.undanganPemain.joinToString(","))
        sbT.append('|').append(
            sim.permintaanKlan
                .filter {
                    it.klanId == pemain.klanId &&
                        pemain.klanId != 0
                }
                .joinToString(",") {
                    it.pemohon.toString()
                })
        sbT.append('|').append(
            sim.permintaanKlan
                .firstOrNull {
                    it.pemohon == pemain.indeks
                }?.klanId ?: -1)
        if (pemain.klanId != 0) {
            sbT.append('|').append(
                sim.anggotaKlan(pemain.klanId)
                    .joinToString(",") {
                        it.indeks.toString()
                    })
        }
        sbT.append('|').append(
            sim.namaKlan.keys.sorted()
                .joinToString(",") { id ->
                    id.toString() + ":" +
                        sim.anggotaKlan(id).size
                })
        if (sim.pemimpinKah(pemain) &&
            pemain.klanId != 0 &&
            sim.anggotaKlan(pemain.klanId).size <
            SimDunia.MAKS_ANGGOTA_KLAN
        ) {
            sbT.append("|U").append(
                sim.kubus.filter {
                    it.klanId == 0 &&
                        !it.kerajaan.hancur &&
                        !it.pemain
                }.sortedByDescending {
                    sim.powerKubu(it)
                }.joinToString(",") {
                    it.indeks.toString()
                })
        }
        val bangunUlang =
            sbT.toString() != tandaPanelKlan
        if (bangunUlang) {
            tandaPanelKlan = sbT.toString()
            wadahKlanAksi.removeAllViews()
        }
        if (!sim.eraKlanDimulai) {
            tvKlanJudul.text = "🛡️ KLAN"
            val sisa = ((SimDunia.TIK_ERA_KLAN - sim.tick) *
                33L / 1000L).coerceAtLeast(0L)
            tvKlanInfo.text = "Era Klan belum dimulai.\n\n" +
                "Di menit ke-10 (±" + (sisa / 60) + ":" +
                "%02d".format(sisa % 60) + " lagi), 10 " +
                "kerajaan ber-POWER tertinggi di " +
                "🏆 Leaderboard mendirikan klannya dan " +
                "mengundang kerajaan lain bergabung " +
                "(maks 10 per klan). Sesudah itu " +
                "kerajaan tanpa klan MINTA IJIN " +
                "gabung ke pemimpin klan (v8.15), " +
                "pemimpin bisa MENENDANG anggota, " +
                "dan siapa pun bebas keluar kapan " +
                "pun.\n\n" +
                "⚡ POWERmu: " +
                MesinPerang.formatAngka(sim.powerKubu(pemain)) +
                " (peringkat " + sim.peringkatPemain() +
                " dari " + sim.papanPeringkat().size + ")"
            return
        }
        val klanKu = pemain.klanId
        if (klanKu == 0) {
            tvKlanJudul.text = "🛡️ KLAN — belum berklan"
            var info = "Kamu belum bergabung dengan " +
                "klan mana pun.\nUntuk bergabung " +
                "kini harus MINTA IJIN ke pemimpin " +
                "klan lewat tombol di bawah (v8.15) " +
                "— kecuali diundang langsung."
            val mintaanku = sim.permintaanKlan
                .firstOrNull { it.pemohon == pemain.indeks }
            if (mintaanku != null) {
                info += "\n\n⏳ Permintaanmu ke " +
                    sim.namaKlanDari(mintaanku.klanId) +
                    " sedang menunggu keputusan " +
                    "pemimpinnya."
            }
            if (sim.undanganPemain.isNotEmpty()) {
                info += "\n\n📩 Ada " +
                    sim.undanganPemain.size +
                    " undangan menunggumu di bawah ini."
            }
            val daftar = sim.namaKlan.keys.sorted()
            if (daftar.isNotEmpty()) {
                info += "\n\nKlan yang berdiri:"
                for (id in daftar) {
                    val p = sim.pemimpinKlan(id)
                    info += "\n• " + sim.namaKlanDari(id) +
                        " — pemimpin " +
                        (p?.nama ?: "?") + ", " +
                        sim.anggotaKlan(id).size +
                        " anggota, ⚡ " +
                        MesinPerang.formatAngka(
                            sim.powerKlan(id)
                        )
                }
            }
            info += "\n\n🏆 Kompetisi Klan: " +
                "tiap ±30 menit, 3 klan " +
                "terkuat berbagi 🪙 150 rb / " +
                "90 rb / 45 rb ke semua " +
                "anggotanya. Putaran berikut: " +
                fmtTik(sim.tikSisaKompetisi()) +
                " lagi."
            tvKlanInfo.text = info
            if (!bangunUlang) return
            for (id in sim.undanganPemain.toList()) {
                wadahKlanAksi.addView(
                    buatTombolKlan(
                        "✅ Gabung " + sim.namaKlanDari(id)
                    ) {
                        val gagal = sim.pemainGabungKlan(id)
                        kabarToast(
                            gagal ?: "🏰 Selamat datang di klan!"
                        )
                        segarkanPanelKlan()
                        segarkanUi()
                    }
                )
                wadahKlanAksi.addView(
                    buatTombolKlan(
                        "❌ Tolak " + sim.namaKlanDari(id)
                    ) {
                        sim.pemainTolakUndangan(id)
                        segarkanPanelKlan()
                        segarkanUi()
                    }
                )
            }
            for (id in sim.namaKlan.keys.sorted()) {
                val jumlah = sim.anggotaKlan(id).size
                if (jumlah >= SimDunia.MAKS_ANGGOTA_KLAN) {
                    continue
                }
                wadahKlanAksi.addView(
                    buatTombolKlan(
                        "📩 Minta Gabung " +
                            sim.namaKlanDari(id) +
                            " (" + jumlah + "/10)"
                    ) {
                        val gagal =
                            sim.pemainGabungKlanBebas(id)
                        kabarToast(
                            gagal ?: "📩 Permintaan " +
                                "terkirim! Tunggu " +
                                "keputusan pemimpinnya."
                        )
                        segarkanPanelKlan()
                        segarkanUi()
                    }
                )
            }
            return
        }
        val nama = sim.namaKlanDari(klanKu)
        val pemimpin = sim.pemimpinKlan(klanKu)
        tvKlanJudul.text = "🛡️ $nama"
        val anggota = sim.anggotaKlan(klanKu)
            .sortedByDescending { sim.powerKubu(it) }
        var info = "Pemimpin: " +
            (pemimpin?.nama ?: "?") +
            "\nAnggota: " + anggota.size + "/10" +
            " • ⚡ Power klan: " +
            MesinPerang.formatAngka(sim.powerKlan(klanKu))
        for (a in anggota) {
            info += "\n• " + a.nama +
                (if (a === pemimpin) " 👑" else "") +
                (if (a.pemain) " 👈 KAMU" else "") +
                " — ⚡ " +
                MesinPerang.formatAngka(sim.powerKubu(a))
        }
        val akuPemimpin = sim.pemimpinKah(pemain)
        val masuk = if (akuPemimpin) {
            sim.permintaanKlan
                .filter { it.klanId == klanKu }
        } else {
            emptyList()
        }
        if (akuPemimpin && masuk.isNotEmpty()) {
            info += "\n\n✉️ Ada " + masuk.size +
                " permintaan bergabung — buka " +
                "tombol ✉️ Surat di bawah untuk " +
                "memutuskan."
        }
        info += "\n\n🏆 Kompetisi Klan: " +
            "klanmu peringkat #" +
            sim.posisiKlan(klanKu) + " dari " +
            sim.peringkatKlan().size +
            " klan. Putaran berikut: " +
            fmtTik(sim.tikSisaKompetisi()) +
            " lagi — juara 1/2/3 berbagi " +
            "🪙 150 rb / 90 rb / 45 rb ke " +
            "semua anggota!"
        tvKlanInfo.text = info
        if (!bangunUlang) return
        if (akuPemimpin) {
            if (modePanelKlan == 1) {
                // --- Menu ✉️ SURAT ---
                if (masuk.isEmpty()) {
                    wadahKlanAksi.addView(
                        buatTombolKlan(
                            "📭 Belum ada permintaan masuk"
                        ) {
                            kabarToast(
                                "Belum ada kerajaan " +
                                    "yang minta bergabung"
                            )
                        }
                    )
                }
                for (req in masuk) {
                    val pemohon =
                        sim.kubus.getOrNull(req.pemohon)
                            ?: continue
                    wadahKlanAksi.addView(
                        buatTombolKlan(
                            "✅ Terima " + pemohon.nama +
                                " (⚡ " +
                                MesinPerang.formatAngka(
                                    sim.powerKubu(pemohon)
                                ) + ")"
                        ) {
                            val gagal =
                                sim.pemainTerimaPermintaan(
                                    req.pemohon
                                )
                            kabarToast(
                                gagal ?: "🏰 " +
                                    pemohon.nama +
                                    " bergabung!"
                            )
                            segarkanPanelKlan()
                            segarkanUi()
                        }
                    )
                    wadahKlanAksi.addView(
                        buatTombolKlan(
                            "❌ Tolak " + pemohon.nama
                        ) {
                            sim.pemainTolakPermintaan(
                                req.pemohon
                            )
                            segarkanPanelKlan()
                        }
                    )
                }
                wadahKlanAksi.addView(
                    buatTombolKlan("⬅️ Kembali") {
                        modePanelKlan = 0
                        segarkanPanelKlan()
                    }
                )
            } else if (modePanelKlan == 2) {
                // --- Menu 👢 KICK ---
                for (a in anggota) {
                    if (a === pemain) continue
                    wadahKlanAksi.addView(
                        buatTombolKlan(
                            "👢 Kick " + a.nama +
                                " (⚡ " +
                                MesinPerang.formatAngka(
                                    sim.powerKubu(a)
                                ) + ")"
                        ) {
                            val gagal =
                                sim.pemainTendangAnggota(
                                    a.indeks
                                )
                            kabarToast(
                                gagal ?: "👢 " + a.nama +
                                    " dikeluarkan!"
                            )
                            segarkanPanelKlan()
                            segarkanUi()
                        }
                    )
                }
                wadahKlanAksi.addView(
                    buatTombolKlan("⬅️ Kembali") {
                        modePanelKlan = 0
                        segarkanPanelKlan()
                    }
                )
            } else {
                // --- Ringkasan pemimpin ---
                wadahKlanAksi.addView(
                    buatTombolKlan(
                        "✉️ Surat — Permintaan " +
                            "Gabung (" + masuk.size + ")"
                    ) {
                        modePanelKlan = 1
                        segarkanPanelKlan()
                    }
                )
                wadahKlanAksi.addView(
                    buatTombolKlan(
                        "👢 Keluarkan Anggota"
                    ) {
                        modePanelKlan = 2
                        segarkanPanelKlan()
                    }
                )
                if (anggota.size <
                    SimDunia.MAKS_ANGGOTA_KLAN
                ) {
                    val kandidat = sim.kubus.filter {
                        it.klanId == 0 &&
                            !it.kerajaan.hancur &&
                            !it.pemain
                    }.sortedByDescending {
                        sim.powerKubu(it)
                    }
                    for (k in kandidat) {
                        wadahKlanAksi.addView(
                            buatTombolKlan(
                                "📩 Undang " + k.nama +
                                    " (⚡ " +
                                    MesinPerang.formatAngka(
                                        sim.powerKubu(k)
                                    ) + ")"
                            ) {
                                val gagal =
                                    sim.pemainUndangBot(
                                        k.indeks
                                    )
                                kabarToast(
                                    gagal ?: "🏰 " +
                                        k.nama +
                                        " bergabung " +
                                        "dengan klanmu!"
                                )
                                segarkanPanelKlan()
                            }
                        )
                    }
                }
            }
        }
        wadahKlanAksi.addView(
            buatTombolKlan(
                if (akuPemimpin) {
                    "🚪 Keluar dari klan (serahkan " +
                        "kepemimpinan)"
                } else {
                    "🚪 Keluar dari klan"
                }
            ) {
                val gagal = sim.pemainKeluarKlan()
                kabarToast(
                    gagal ?: "Kamu keluar dari klan"
                )
                modePanelKlan = 0
                segarkanPanelKlan()
                segarkanUi()
            }
        )
    }

    /** Tampilkan baris SEEKBAR gabung rally dengan
     *  batas sebesar garnisun pemain saat ini. */
    private fun segarkanBarisSeekRally() {
        val sim = game.sim
        val garnisun = sim.pemainKubu().kerajaan.garnisun
        barisJumlah.visibility = View.GONE
        val maksRb = (garnisun / 1_000L).toInt()
            .coerceAtLeast(0)
        if (barisSeekRally.visibility != View.VISIBLE) {
            // FIX v8.5: siapkan seekbar HANYA saat
            // barisnya baru tampil. Dulu fungsi ini
            // me-reset progress ke 25 rb pada
            // SETIAP penyegaran panel (±2x/detik)
            // — geseran pemain dilawan terus &
            // jumlah yang terkirim tak terduga.
            barisSeekRally.visibility = View.VISIBLE
            sbRallyJumlah.max = maksRb
            val awal = min(25, maksRb)
            sbRallyJumlah.progress = awal
            seekRallyJumlah = awal * 1_000L
            tvRallyJumlah.text = "🚩 " +
                MesinPerang.formatAngka(
                    seekRallyJumlah
                ) + " prajurit dari garnisunmu"
        } else if (sbRallyJumlah.max != maksRb) {
            // Garnisun berubah selagi baris tampil:
            // sesuaikan batas & jepit nilai, JANGAN
            // reset geseran pemain.
            sbRallyJumlah.max = maksRb
            if (seekRallyJumlah > garnisun) {
                sbRallyJumlah.progress = maksRb
                seekRallyJumlah = maksRb * 1_000L
                tvRallyJumlah.text = "🚩 " +
                    MesinPerang.formatAngka(
                        seekRallyJumlah
                    ) + " prajurit dari garnisunmu"
            }
        }
    }

    /** Sembunyikan baris seekbar rally. */
    private fun sembunyikanBarisSeekRally() {
        barisSeekRally.visibility = View.GONE
    }

    /** Kirim sumbangan rally dari SEEKBAR
     *  (mode gabung rally 3 & 6). */
    private fun kirimJumlahSeek() {
        val sim = game.sim
        val jumlah = seekRallyJumlah
        if (jumlah < 1_000L) {
            kabarToast(
                "Geser seekbar minimal 1 rb prajurit"
            )
            return
        }
        val gagal = when (menuModeJumlah) {
            3 -> {
                val r = if (menuIndeksPasukan >= 0) {
                    sim.rallyMenujuPasukan(
                        sim.kubus[menuIndeksPasukan]
                    )
                } else if (menuIndeks >= 0) {
                    sim.rallyMenujuKerajaan(
                        sim.kubus[menuIndeks].kerajaan
                    )
                } else {
                    null
                }
                if (r == null) {
                    "Rally-nya sudah tidak ada"
                } else {
                    sim.pemainGabungRally(r, jumlah)
                }
            }
            6 -> {
                val r = if (menuIndeks >= 0) {
                    sim.rallyMelibatkan(
                        sim.kubus[menuIndeks]
                    )
                } else {
                    null
                }
                if (r == null || r.meluncur) {
                    "Rally-nya sudah berangkat"
                } else {
                    sim.pemainGabungRally(r, jumlah)
                }
            }
            else -> return
        }
        kabarToast(
            gagal ?: "🚩 Siap! Pasukanmu meluncur ke " +
                "titik kumpul rally"
        )
        menuModeJumlah = 0
        segarkanPanel()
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
        // Permainan berakhir (v5.1): simpanan muat
        // ulang dihapus (menu utama kembali bisa
        // MULAI baru), profil mengikuti sisa terakhir
        // — menang atau kalah, koin & pasukan ikut.
        DataWars.keadaanTersimpan = null
        perbaruiProfilDariSim()
        DataWars.simpan(this)
        val waktu = "${detik / 60}:${"%02d".format(detik % 60)}"
        val pesan = if (menang) {
            "Semua kerajaan musuh telah HANCUR!\n" +
                "Total pasukanmu tersisa: " +
                MesinPerang.formatAngka(game.sim.kolamPemainTotal()) +
                " • Waktu: $waktu"
        } else {
            "KERAJAANMU HANCUR — peringkat #$peringkat dari 16.\n" +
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
