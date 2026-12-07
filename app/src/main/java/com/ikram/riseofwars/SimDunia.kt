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
 */
class SimDunia {

    companion object {
        const val DUNIA = 3600f
        const val JARAK_TEMPUR = 128f
        const val JANGKAUAN_KERAJAAN = 300f
        const val JARAK_MASUK = 175f
        const val HP_KERAJAAN = 500_000L
        // Rekrutmen bebas diperlambat di v3: jalur utama
        // pertumbuhan pasukan sekarang LATIHAN beremas.
        const val REKRUT_PER_TICK = 3L
        const val GARNISUN_MAKS_REKRUT = 150_000L

        /**
         * ZAMAN KACAU: mulai tik ini rekrutmen berhenti dan
         * HP semua kerajaan meluruh sendiri — jaminan
         * perang selalu berakhir (maks ±50 menit), dan
         * tekanan penutup untuk kubu yang berlindung terus.
         */
        const val TIK_ZAMAN_KACAU = 45_000L
        const val LURUH_HP_KACAU = 120L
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
        val kolamDeploy: Long
    ) {
        var targetX: Float = x
        var targetY: Float = y
        var punyaTarget: Boolean = false
        var sasaranPasukan: PasukanLapangan? = null
        var sasaranKerajaan: Kerajaan? = null
        var arah: Float = 0f
        var momentum: Float = 0f
        var bonusSisa: Int = 0
        var bonusAwal: Float = 0f
        var kabur: Boolean = false
        var kaburSisa: Int = 0
        var musnah: Boolean = false
        var bertarung: Boolean = false
        val prajurit = mutableListOf<PrajuritKecil>()
    }

    class Kerajaan(
        val kubu: Kubu,
        val x: Float, val y: Float
    ) {
        var hp: Long = HP_KERAJAAN
        var garnisun: Long = 0L
        var hancur: Boolean = false
        var diserang: Boolean = false

        /** Sisa prajurit dalam antrean latihan berbayar. */
        var antreanLatih: Long = 0L

        /** Akumulator pecahan kemajuan latihan. */
        var akumLatih: Float = 0f
    }

    class Kubu(
        val indeks: Int,
        val nama: String,
        val warnaHex: String,
        val pemain: Boolean
    ) {
        lateinit var kerajaan: Kerajaan
        var pasukan: PasukanLapangan? = null

        /** Harta emas kubu (sumber daya v3). */
        var emas: Long = MesinPerang.EMAS_AWAL
    }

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
    val pasukanGugur = mutableListOf<PasukanLapangan>()
    val partikels = mutableListOf<Partikel>()
    val proyektils = mutableListOf<Proyektil>()

    var tick: Long = 0L
        private set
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
        val tengah = DUNIA / 2f
        val jari = 1250f
        val totalAI = listOf(
            90_000L, 120_000L, 150_000L, 190_000L, 230_000L,
            270_000L, 310_000L, 350_000L, 380_000L
        ).shuffled()
        // Kubu pemain: kerajaan di selatan.
        val kubuPemain = Kubu(0, "Pasukanmu", DataWars.WARNA_PEMAIN, true)
        kubuPemain.kerajaan =
            Kerajaan(kubuPemain, tengah, tengah + jari)
        kubuPemain.kerajaan.garnisun = 50_000L
        kubus.add(kubuPemain)
        deploy(kubuPemain, 160_000L)
        DataWars.pasukanAI.forEachIndexed { i, (nama, hex) ->
            val sudut = Math.toRadians((126.0 + i * 36.0))
            val kx = tengah + (jari * cos(sudut)).toFloat()
            val ky = tengah + (jari * sin(sudut)).toFloat()
            val kubu = Kubu(i + 1, nama, hex, false)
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
        return (p.pasukan?.kolam ?: 0L) + p.kerajaan.garnisun
    }

    fun kerajaanHidup(): Int = kubus.count { !it.kerajaan.hancur }

    /** Buat pasukan lapangan untuk kubu dari garnisunnya. */
    private fun deploy(kubu: Kubu, jumlah: Long) {
        val k = kubu.kerajaan
        // Lahir di sisi kerajaan yang menghadap pusat peta.
        val sudut = atan2(DUNIA / 2f - k.y, DUNIA / 2f - k.x)
        val x = (k.x + cos(sudut) * 230f).coerceIn(100f, DUNIA - 100f)
        val y = (k.y + sin(sudut) * 230f).coerceIn(100f, DUNIA - 100f)
        val p = PasukanLapangan(kubu, x, y, jumlah, jumlah)
        p.arah = sudut
        slotLokal.forEachIndexed { i, (lx, ly) ->
            p.prajurit.add(
                PrajuritKecil(
                    i,
                    lx + (Random.nextFloat() - 0.5f) * 5f,
                    ly + (Random.nextFloat() - 0.5f) * 5f,
                    lx, ly,
                    Random.nextFloat() * 6.28f
                )
            )
        }
        kubu.pasukan = p
    }

    // ===== Perintah pemain =====

    fun perintahGerakPemain(x: Float, y: Float) {
        val kubu = pemainKubu()
        val p = kubu.pasukan ?: return
        if (p.musnah || kubu.kerajaan.hancur) return
        // Seret ke kerajaan musuh = perintah mengepungnya.
        val kerajaanMusuh = kubus
            .filter { it !== kubu && !it.kerajaan.hancur }
            .map { it.kerajaan }
            .minByOrNull { hypot(it.x - x, it.y - y) }
        if (kerajaanMusuh != null &&
            hypot(kerajaanMusuh.x - x, kerajaanMusuh.y - y) < 150f
        ) {
            p.sasaranKerajaan = kerajaanMusuh
            p.sasaranPasukan = null
            p.targetX = kerajaanMusuh.x
            p.targetY = kerajaanMusuh.y
            p.punyaTarget = true
        } else {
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
        val p = kubu.pasukan ?: return false
        if (kubu.kerajaan.hancur) return false
        return hypot(
            p.x - kubu.kerajaan.x, p.y - kubu.kerajaan.y
        ) < JARAK_MASUK
    }

    fun perintahMasukPemain(): Boolean {
        if (!pemainBisaMasuk()) return false
        masukKerajaan(pemainKubu())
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

    /** Pasukan lapangan melebur jadi garnisun kerajaannya. */
    private fun masukKerajaan(kubu: Kubu) {
        val p = kubu.pasukan ?: return
        kubu.kerajaan.garnisun += p.kolam
        kubu.pasukan = null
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

    private fun catatPeristiwa(teks: String) {
        peristiwa = teks
        nomorPeristiwa++
    }

    // ===== Langkah simulasi =====

    fun langkah() {
        if (selesai) return
        tick++
        val terlibat = hitungKeterlibatan()
        perbaruiStatusTempur(terlibat)
        gerakkanSemua(terlibat)
        prosesLatih()
        if (tick % TICK_DAMAGE == 0L) {
            terapkanDamage(terlibat)
            rekrutmen()
            luruhZamanKacau()
        }
        keputusanAI()
        for (kubu in kubus) {
            kubu.pasukan?.let { perbaruiPrajuritPasukan(it) }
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
    fun pesanLatih(kubu: Kubu, jumlah: Long): Boolean {
        val k = kubu.kerajaan
        if (k.hancur || jumlah <= 0L) return false
        val biaya = jumlah * MesinPerang.BIAYA_LATIH_PER_PRAJURIT
        if (kubu.emas < biaya) return false
        kubu.emas -= biaya
        k.antreanLatih += jumlah
        return true
    }

    /** Latih pasukan pemain; false bila emas kurang. */
    fun latihPemain(jumlah: Long): Boolean =
        pesanLatih(pemainKubu(), jumlah)

    fun emasPemain(): Long = pemainKubu().emas

    fun antreanLatihPemain(): Long =
        pemainKubu().kerajaan.antreanLatih

    /** Kemajuan latihan semua kerajaan, per tik sim. */
    private fun prosesLatih() {
        for (kubu in kubus) {
            val k = kubu.kerajaan
            if (k.hancur || k.antreanLatih <= 0L) continue
            k.akumLatih += MesinPerang.LATIH_PER_TICK
            while (k.akumLatih >= 1f && k.antreanLatih > 0L) {
                k.akumLatih -= 1f
                k.antreanLatih--
                k.garnisun++
            }
        }
    }

    /**
     * Siapa melawan siapa: pasukan → daftar sasaran
     * (PasukanLapangan dan/atau Kerajaan musuh). Sekalian
     * menandai kerajaan yang sedang diserang.
     */
    private fun hitungKeterlibatan():
        Map<PasukanLapangan, List<Any>> {
        val hasil = mutableMapOf<PasukanLapangan, MutableList<Any>>()
        val semua = kubus.mapNotNull { it.pasukan }
            .filter { !it.musnah }
        for (kubu in kubus) kubu.kerajaan.diserang = false
        for (p in semua) hasil[p] = mutableListOf()
        for (i in semua.indices) {
            val a = semua[i]
            for (j in i + 1 until semua.size) {
                val b = semua[j]
                if (hypot(a.x - b.x, a.y - b.y) < JARAK_TEMPUR) {
                    hasil[a]?.add(b)
                    hasil[b]?.add(a)
                }
            }
            // Pengepungan: pasukan dalam jangkauan kerajaan musuh.
            for (kubu in kubus) {
                if (kubu === a.kubu || kubu.kerajaan.hancur) continue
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
            val kini = terlibat[p]?.isNotEmpty() == true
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
            val p = kubu.pasukan ?: continue
            if (p.musnah) continue
            // Kejar sasaran bergerak.
            val sp = p.sasaranPasukan
            if (sp != null) {
                if (sp.musnah || sp.kubu.pasukan !== sp) {
                    p.sasaranPasukan = null
                } else {
                    p.targetX = sp.x
                    p.targetY = sp.y
                    p.punyaTarget = true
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
            }
            val kecepatan =
                if (p.bertarung && !p.kabur) kecepatanDasar * 0.45f
                else kecepatanDasar
            var nx = p.x + dx / jauh * min(kecepatan, jauh)
            var ny = p.y + dy / jauh * min(kecepatan, jauh)
            // Jangan menembus garis lawan saat bertarung.
            if (p.bertarung && !p.kabur) {
                var tembus = false
                for (l in lawan) {
                    val sebelum = hypot(l.x - p.x, l.y - p.y)
                    val sesudah = hypot(l.x - nx, l.y - ny)
                    if (sesudah < JARAK_TEMPUR * 0.82f &&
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
            }
            // Pasukan kabur yang mencapai tepi peta = lolos.
            if (p.kabur && (p.x <= 90f || p.y <= 90f ||
                    p.x >= DUNIA - 90f || p.y >= DUNIA - 90f)
            ) {
                musnahkanPasukan(p, lolos = true)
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
                    p.kolam, multMom, multAkhir, sasaran.size,
                    Random.nextDouble(0.75, 1.25)
                )
                when (s) {
                    is PasukanLapangan -> {
                        deltaPasukan[s] =
                            (deltaPasukan[s] ?: 0L) + dmg
                    }
                    is Kerajaan -> {
                        deltaGarnisun[s] =
                            (deltaGarnisun[s] ?: 0L) + dmg
                        val chip = MesinPerang.damageHpKerajaan(
                            p.kolam, multAkhir, s.garnisun <= 0L,
                            Random.nextDouble(0.85, 1.15)
                        )
                        deltaHp[s] = (deltaHp[s] ?: 0L) + chip
                        // JARAHAN (v3): sebagian harta korban
                        // mengalir ke penyerang saat itu juga.
                        val dapat = min(
                            MesinPerang.jarahan(dmg + chip),
                            s.kubu.emas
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
        // Kerajaan → semua penyerang dalam jangkauannya.
        for (kubu in kubus) {
            val k = kubu.kerajaan
            if (k.hancur) continue
            val penyerang = kubus
                .filter { it !== kubu }
                .mapNotNull { it.pasukan }
                .filter {
                    !it.musnah &&
                        hypot(it.x - k.x, it.y - k.y) <
                        JANGKAUAN_KERAJAAN
                }
            if (penyerang.isEmpty()) continue
            val poolDef = MesinPerang.poolPertahanan(k.garnisun)
            for (a in penyerang) {
                val dmg = MesinPerang.korban(
                    poolDef, 1f, multAkhir, penyerang.size,
                    Random.nextDouble(0.75, 1.25)
                )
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
        // Terapkan semua delta sekaligus (adil, tanpa urutan).
        for ((p, d) in deltaPasukan) {
            if (p.musnah) continue
            p.kolam = max(0L, p.kolam - d)
            if (p.kolam == 0L) {
                musnahkanPasukan(p, lolos = false)
            } else {
                sinkronkanVisual(p)
            }
        }
        for ((k, d) in deltaGarnisun) {
            k.garnisun = max(0L, k.garnisun - d)
        }
        for ((k, d) in deltaHp) {
            if (k.hancur) continue
            k.hp = max(0L, k.hp - d)
            if (k.hp == 0L) hancurkanKerajaan(k)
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

    private fun rekrutmen() {
        for (kubu in kubus) {
            val k = kubu.kerajaan
            if (k.hancur) continue
            // Pendapatan emas kerajaan (v3): selalu jalan
            // selama kerajaan berdiri, bahkan di Zaman
            // Kacau — emaslah yang membiayai latihan.
            kubu.emas += MesinPerang.EMAS_PER_TICK
            if (tick >= TIK_ZAMAN_KACAU) continue
            if (k.garnisun < GARNISUN_MAKS_REKRUT) {
                k.garnisun = min(
                    GARNISUN_MAKS_REKRUT, k.garnisun + REKRUT_PER_TICK
                )
            }
        }
    }

    /** Peluruhan Zaman Kacau: HP kerajaan menyusut sendiri. */
    private fun luruhZamanKacau() {
        if (tick < TIK_ZAMAN_KACAU) return
        if (tick == TIK_ZAMAN_KACAU) {
            catatPeristiwa(
                "🌪️ ZAMAN KACAU! Rekrutmen berhenti, " +
                    "kerajaan mulai runtuh sendiri!"
            )
        }
        for (kubu in kubus) {
            val k = kubu.kerajaan
            if (k.hancur) continue
            k.hp = max(0L, k.hp - LURUH_HP_KACAU)
            if (k.hp == 0L) hancurkanKerajaan(k)
        }
    }

    private fun musnahkanPasukan(p: PasukanLapangan, lolos: Boolean) {
        if (p.musnah) return
        p.musnah = true
        p.kolam = 0L
        if (p.kubu.pasukan === p) p.kubu.pasukan = null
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
        }
    }

    private fun hancurkanKerajaan(k: Kerajaan) {
        k.hancur = true
        k.hp = 0L
        val tertinggal = k.garnisun
        k.garnisun = 0L
        k.antreanLatih = 0L
        // RAMPASAN RUNTUHAN (v3): separuh harta korban
        // dibagi rata para penyerang yang masih berada di
        // sekitar kerajaan; sisanya lenyap bersamanya.
        val harta = k.kubu.emas
        if (harta > 0L) {
            val perampas = kubus
                .filter { it !== k.kubu }
                .mapNotNull { it.pasukan }
                .filter {
                    !it.musnah &&
                        hypot(it.x - k.x, it.y - k.y) <
                        JANGKAUAN_KERAJAAN
                }
            if (perampas.isNotEmpty()) {
                val bagian = harta / 2L / perampas.size
                if (bagian > 0L) {
                    for (p in perampas) p.kubu.emas += bagian
                    k.kubu.emas -= bagian * perampas.size
                }
            }
        }
        catatPeristiwa(
            "💥 KERAJAAN ${k.kubu.nama} HANCUR!" +
                if (tertinggal > 0) {
                    " Garnisun ${MesinPerang.formatAngka(tertinggal)} " +
                        "ikut lenyap."
                } else {
                    ""
                }
        )
        repeat(14) { tambahPartikel(k.x, k.y) }
    }

    private fun cekKaburSemua(
        terlibat: Map<PasukanLapangan, List<Any>>
    ) {
        for (kubu in kubus) {
            val p = kubu.pasukan ?: continue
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
        for (kubu in kubus) {
            val p = kubu.pasukan ?: continue
            if (p.kabur && !p.musnah) {
                if (--p.kaburSisa <= 0) {
                    p.kabur = false
                    p.punyaTarget = false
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
            val p = kubu.pasukan
            if (k.hancur) {
                if (p != null) aiLiar(p)
                continue
            }
            // Ekonomi bot (v3): latih pasukan bila antrean
            // kosong dan emas lebih dari cukup.
            if (k.antreanLatih <= 0L) {
                val mampu = kubu.emas - 5_000L
                if (mampu >= 5_000L) {
                    pesanLatih(kubu, min(15_000L, mampu))
                }
            }
            val penyerangKerajaan = kubus
                .filter { it !== kubu }
                .mapNotNull { it.pasukan }
                .filter {
                    !it.musnah &&
                        hypot(it.x - k.x, it.y - k.y) <
                        JANGKAUAN_KERAJAAN + 60f
                }
            if (p == null) {
                // Tak ada pasukan di luar: keluar bila cukup
                // kuat dan kerajaan sedang aman.
                if (k.garnisun >= 55_000L &&
                    penyerangKerajaan.isEmpty()
                ) {
                    keluarKerajaan(kubu)
                }
                continue
            }
            if (p.kabur) {
                // Sedang mundur: masuk bila sudah sampai.
                if (hypot(p.x - k.x, p.y - k.y) < JARAK_MASUK) {
                    p.kabur = false
                    masukKerajaan(kubu)
                }
                continue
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
                    masukKerajaan(kubu)
                } else {
                    // Cegat penyerang di tengah jalan.
                    p.sasaranPasukan = null
                    p.sasaranKerajaan = null
                    p.targetX = terdekat.x
                    p.targetY = terdekat.y
                    p.punyaTarget = true
                }
                continue
            }
            if (p.bertarung) continue
            // Lemah tanpa bertarung: pulang mengisi garnisun.
            if (p.kolam < p.kolamDeploy * 0.25) {
                p.sasaranPasukan = null
                p.sasaranKerajaan = null
                p.targetX = k.x
                p.targetY = k.y
                p.punyaTarget = true
                if (hypot(p.x - k.x, p.y - k.y) < JARAK_MASUK) {
                    masukKerajaan(kubu)
                }
                continue
            }
            // Berburu: pasukan lebih lemah terdekat…
            val musuhLapangan = kubus
                .filter { it !== kubu }
                .mapNotNull { it.pasukan }
                .filter { !it.musnah }
            val mangsa = musuhLapangan
                .filter {
                    it.kolam < p.kolam * 1.0 &&
                        hypot(it.x - p.x, it.y - p.y) < 1500f
                }
                .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
            if (mangsa != null) {
                p.sasaranPasukan = mangsa
                p.sasaranKerajaan = null
                continue
            }
            // …atau kepung kerajaan terlemah yang sanggup
            // ditembus (pertahanannya < 85% kekuatan kita).
            val kerajaanMangsa = kubus
                .filter { it !== kubu && !it.kerajaan.hancur }
                .map { it.kerajaan }
                .filter {
                    MesinPerang.poolPertahanan(it.garnisun) <
                        p.kolam * 1.0
                }
                .minByOrNull {
                    MesinPerang.poolPertahanan(it.garnisun)
                }
            if (kerajaanMangsa != null) {
                p.sasaranKerajaan = kerajaanMangsa
                p.sasaranPasukan = null
                continue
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
    }

    /** Pasukan tanpa kerajaan: bertarung bebas sampai akhir. */
    private fun aiLiar(p: PasukanLapangan) {
        if (p.bertarung || p.kabur) return
        val mangsa = kubus
            .filter { it !== p.kubu }
            .mapNotNull { it.pasukan }
            .filter { !it.musnah && it.kolam < p.kolam }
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
            pr.tx = slotLokal[i].first
            pr.ty = slotLokal[i].second
        }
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
        if (timerAkhir >= 0) {
            timerAkhir--
            if (timerAkhir == 0) {
                selesai = true
                onSelesai?.invoke(hasilMenang, hasilPeringkat)
            }
            return
        }
        val pemain = pemainKubu()
        if (pemain.kerajaan.hancur) {
            hasilMenang = false
            hasilPeringkat = kerajaanHidup() + 1
            timerAkhir = 50
        } else if (kubus.all {
                it === pemain || it.kerajaan.hancur
            }
        ) {
            hasilMenang = true
            hasilPeringkat = 1
            timerAkhir = 50
        }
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
