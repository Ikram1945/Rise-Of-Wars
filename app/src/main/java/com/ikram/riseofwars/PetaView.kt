package com.ikram.riseofwars

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * PETA PERANG (RISE-WARS-V1) — mesin + gambar Rise Of Wars.
 *
 * Peta dunia 3600×3600 (jauh lebih besar dari layar) berisi
 * 10 pasukan BEBAS: pasukanmu (biru) dan 9 pasukan AI yang
 * SEMUA saling serang — tidak ada yang berteman. Tiap
 * pasukan disimulasikan sebagai KOLAM angka (80–380 ribu)
 * dan digambar oleh maksimal 28 prajurit perwakilan yang
 * beranimasi penuh: berbaris, menusuk, berjatuhan, dan
 * barisan belakang maju mengisi barisan depan.
 *
 * Kamera: seret tanah kosong = geser peta, cubit = zoom,
 * seret mulai dari pasukanmu = perintah bergerak. Pasukan
 * di luar kamera tetap disimulasikan angkanya (pertempuran
 * AI vs AI berjalan sendiri), gambarnya dilewati — prinsip
 * "simulasikan semua, gambar yang terlihat saja".
 *
 * Pertempuran: pasangan yang berdekatan saling menggerus
 * per tik damage (lihat [MesinPerang]); serangan dibagi ke
 * semua lawan yang dihadapi, jadi DIKEROYOK itu mahal.
 * Berbaris menyerbu membangun momentum → bonus tabrakan.
 * Pasukan AI yang runtuh akan KABUR ke tepi peta; sampai
 * di tepi = lolos dan tersingkir. Menang = pasukan
 * terakhir yang berdiri.
 */
class PetaView(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    companion object {
        private const val JEDA_MS = 33L
        private const val DUNIA = 3600f
        private const val JARAK_TEMPUR = 128f
        private const val TICK_DAMAGE = 6
        private const val HIDUP = 0
        private const val JATUH = 1
        private const val HILANG = 2
    }

    private class PrajuritKecil(
        var slot: Int,
        var ox: Float, var oy: Float,
        var tx: Float, var ty: Float,
        val fase: Float,
        var keadaan: Int = HIDUP,
        var jatuhProg: Float = 0f,
        var matiSisa: Int = 0,
        var kilat: Int = 0
    )

    private class Pasukan(
        val nama: String,
        val warna: Int,
        val warnaGelap: Int,
        var x: Float, var y: Float,
        var kolam: Long,
        val kolamAwal: Long,
        val pemain: Boolean,
        val spawnX: Float,
        val spawnY: Float
    ) {
        var targetX: Float = x
        var targetY: Float = y
        var punyaTarget: Boolean = false
        var sasaran: Pasukan? = null
        var arah: Float = 0f
        var momentum: Float = 0f
        var bonusSisa: Int = 0
        var bonusAwal: Float = 0f
        var kabur: Boolean = false
        var kaburSisa: Int = 0
        var musnah: Boolean = false
        var lolos: Boolean = false
        var bertarung: Boolean = false
        var jedaKeputusan: Int = Random.nextInt(30)
        val prajurit = mutableListOf<PrajuritKecil>()
    }

    private data class Partikel(
        var x: Float, var y: Float,
        var vx: Float, var vy: Float,
        var sisa: Int, val ukuran: Float
    )

    private data class Popup(
        var x: Float, var y: Float,
        val teks: String, var sisa: Int, val warna: Int
    )

    /** Slot formasi lokal: (lx, ly) — ly negatif = depan. */
    private val slotLokal: List<Pair<Float, Float>> = buildList {
        val barisan = listOf(6, 6, 6, 6, 4)
        barisan.forEachIndexed { r, c ->
            val ly = (r - 2) * 26f
            for (k in 0 until c) {
                add((k - (c - 1) / 2f) * 26f to ly)
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val semuaPasukan = mutableListOf<Pasukan>()
    private lateinit var pemain: Pasukan
    private val partikels = mutableListOf<Partikel>()
    private val popups = mutableListOf<Popup>()
    private val dekor = mutableListOf<FloatArray>()
    private val hutan = mutableListOf<FloatArray>()

    private var siap: Boolean = false
    var berjalan: Boolean = false
        private set
    private var tick: Long = 0L
    private var totalAwalSemua: Long = 1L
    private var timerAkhir: Int = -1
    private var hasilMenang: Boolean = false
    private var hasilPeringkat: Int = 10
    private var selesaiDipanggil: Boolean = false

    // Kamera: titik tengah dunia yang ditampilkan + zoom.
    private var camX: Float = DUNIA / 2f
    private var camY: Float = DUNIA / 2f
    private var zoom: Float = 1.15f

    // Sentuhan.
    private var modeSentuh: Int = 0 // 0 diam, 1 seret pasukan, 2 geser, 3 cubit
    private var seretX: Float = 0f
    private var seretY: Float = 0f
    private var panTerakhirX: Float = 0f
    private var panTerakhirY: Float = 0f
    private var cubitJarakAwal: Float = 1f
    private var cubitZoomAwal: Float = 1f

    var onBerubah: (() -> Unit)? = null
    var onSelesai: ((Boolean, Int) -> Unit)? = null

    private val putaran = object : Runnable {
        override fun run() {
            if (!berjalan) return
            langkah()
            handler.postDelayed(this, JEDA_MS)
        }
    }

    fun mulai() {
        if (berjalan) return
        berjalan = true
        handler.post(putaran)
    }

    fun berhenti() {
        berjalan = false
        handler.removeCallbacks(putaran)
    }

    fun kolamPemain(): Long = if (::pemain.isInitialized) pemain.kolam else 0L

    fun jumlahHidup(): Int = semuaPasukan.count { !it.musnah }

    fun detikBerlalu(): Int = (tick * JEDA_MS / 1000L).toInt()

    /** Pasukan terkuat yang masih berdiri (untuk laporan). */
    fun namaJuara(): String =
        semuaPasukan.filter { !it.musnah }
            .maxByOrNull { it.kolam }?.nama ?: "—"

    // ===== Penyiapan dunia =====

    private fun cekSiap() {
        if (siap) return
        siap = true
        val acakDekor = Random(1917)
        repeat(110) {
            dekor.add(
                floatArrayOf(
                    acakDekor.nextFloat() * DUNIA,
                    acakDekor.nextFloat() * DUNIA,
                    26f + acakDekor.nextFloat() * 90f,
                    acakDekor.nextFloat()
                )
            )
        }
        repeat(13) {
            hutan.add(
                floatArrayOf(
                    acakDekor.nextFloat() * DUNIA,
                    acakDekor.nextFloat() * DUNIA
                )
            )
        }
        // Spawn melingkar di sekeliling pusat peta.
        val tengah = DUNIA / 2f
        val jari = 1250f
        val kolamAI = listOf(
            90_000L, 120_000L, 150_000L, 190_000L, 230_000L,
            270_000L, 310_000L, 350_000L, 380_000L
        ).shuffled()
        // Pemain di selatan (sudut 90°).
        pemain = buatPasukan(
            "Pasukanmu", DataWars.WARNA_PEMAIN,
            tengah, tengah + jari, 160_000L, true
        )
        semuaPasukan.add(pemain)
        DataWars.pasukanAI.forEachIndexed { i, (nama, hex) ->
            // Sudut mulai 126° supaya tak ada AI yang lahir
            // menempel pasukan pemain (90°) — jarak antar
            // titik lahir ±770 unit, jauh dari jarak tempur.
            val sudut = Math.toRadians((126.0 + i * 36.0))
            val jx = (Random.nextFloat() - 0.5f) * 240f
            val jy = (Random.nextFloat() - 0.5f) * 240f
            semuaPasukan.add(
                buatPasukan(
                    nama, hex,
                    tengah + (jari * cos(sudut)).toFloat() + jx,
                    tengah + (jari * sin(sudut)).toFloat() + jy,
                    kolamAI[i], false
                )
            )
        }
        totalAwalSemua = semuaPasukan.sumOf { it.kolamAwal }
        camX = pemain.x
        camY = pemain.y
    }

    private fun buatPasukan(
        nama: String,
        hex: String,
        x: Float, y: Float,
        kolam: Long,
        pemainkah: Boolean
    ): Pasukan {
        val warna = Color.parseColor(hex)
        val gelap = Color.rgb(
            (Color.red(warna) * 0.55f).toInt(),
            (Color.green(warna) * 0.55f).toInt(),
            (Color.blue(warna) * 0.55f).toInt()
        )
        val p = Pasukan(
            nama, warna, gelap,
            x.coerceIn(120f, DUNIA - 120f),
            y.coerceIn(120f, DUNIA - 120f),
            kolam, kolam, pemainkah, x, y
        )
        p.arah = atan2(DUNIA / 2f - p.y, DUNIA / 2f - p.x)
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
        return p
    }

    // ===== Simulasi =====

    private fun langkah() {
        cekSiap()
        tick++
        val lawanDari = hitungLawan()
        perbaruiStatusTempur(lawanDari)
        gerakkanSemua(lawanDari)
        if (tick % TICK_DAMAGE == 0L) {
            terapkanDamage(lawanDari)
        }
        keputusanAI()
        for (p in semuaPasukan) {
            perbaruiPrajuritPasukan(p)
            if (p.bonusSisa > 0) p.bonusSisa--
        }
        perbaruiPartikelPopup()
        cekAkhir()
        invalidate()
        onBerubah?.invoke()
    }

    /** Peta lawan: pasukan → daftar pasukan dalam jarak tempur. */
    private fun hitungLawan(): Map<Pasukan, List<Pasukan>> {
        val hasil = mutableMapOf<Pasukan, MutableList<Pasukan>>()
        val hidup = semuaPasukan.filter { !it.musnah }
        for (a in hidup) hasil[a] = mutableListOf()
        for (i in hidup.indices) {
            for (j in i + 1 until hidup.size) {
                val a = hidup[i]
                val b = hidup[j]
                if (hypot(a.x - b.x, a.y - b.y) < JARAK_TEMPUR) {
                    hasil[a]?.add(b)
                    hasil[b]?.add(a)
                }
            }
        }
        return hasil
    }

    private fun perbaruiStatusTempur(
        lawanDari: Map<Pasukan, List<Pasukan>>
    ) {
        for (p in semuaPasukan) {
            if (p.musnah) continue
            val bertarungSekarang = lawanDari[p]?.isNotEmpty() == true
            if (bertarungSekarang && !p.bertarung) {
                // Tabrakan! Momentum jadi bonus kerusakan.
                if (p.momentum > 0.2f) {
                    p.bonusAwal = p.momentum
                    p.bonusSisa = 90
                    if (p.pemain || lawanDari[p]?.any { it.pemain } == true) {
                        tambahPopup(
                            p.x, p.y - 135f, "💥 TABRAKAN!",
                            Color.parseColor("#FFC93D")
                        )
                    }
                }
                p.momentum = 0f
            }
            p.bertarung = bertarungSekarang
        }
    }

    private fun gerakkanSemua(lawanDari: Map<Pasukan, List<Pasukan>>) {
        for (p in semuaPasukan) {
            if (p.musnah) continue
            // Sasaran bergerak (AI mengejar pasukan lain).
            val s = p.sasaran
            if (s != null) {
                if (s.musnah) {
                    p.sasaran = null
                    p.punyaTarget = false
                } else {
                    p.targetX = s.x
                    p.targetY = s.y
                    p.punyaTarget = true
                }
            }
            // Arah hadap: ke lawan terdekat saat bertarung,
            // ke arah jalan saat berbaris.
            val lawan = lawanDari[p].orEmpty()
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
            val kecepatanDasar = when {
                p.kabur -> 3.2f
                p.pemain -> 3.0f
                else -> 2.7f
            }
            val kecepatan =
                if (p.bertarung && !p.kabur) kecepatanDasar * 0.45f
                else kecepatanDasar
            if (jauh < 7f) {
                p.punyaTarget = false
                continue
            }
            var nx = p.x + dx / jauh * min(kecepatan, jauh)
            var ny = p.y + dy / jauh * min(kecepatan, jauh)
            // Saat bertarung jangan menembus garis lawan.
            if (p.bertarung && !p.kabur) {
                var tembus = false
                for (l in lawan) {
                    val sebelum = hypot(l.x - p.x, l.y - p.y)
                    val sesudah = hypot(l.x - nx, l.y - ny)
                    if (sesudah < JARAK_TEMPUR * 0.82f && sesudah < sebelum) {
                        tembus = true
                        break
                    }
                }
                if (tembus) {
                    nx = p.x
                    ny = p.y
                }
            }
            if (nx != p.x || ny != p.y) {
                if (!p.bertarung) {
                    p.arah = putarSudut(
                        p.arah, atan2(dy, dx), 0.15f
                    )
                    p.momentum = min(1f, p.momentum + 0.02f)
                }
                p.x = nx.coerceIn(80f, DUNIA - 80f)
                p.y = ny.coerceIn(80f, DUNIA - 80f)
            }
            // Pasukan kabur yang mencapai tepi peta = lolos.
            if (p.kabur && (p.x <= 90f || p.y <= 90f ||
                    p.x >= DUNIA - 90f || p.y >= DUNIA - 90f)
            ) {
                p.musnah = true
                p.lolos = true
                p.kolam = 0L
                for (pr in p.prajurit) pr.keadaan = HILANG
            }
        }
    }

    /** Satu tik damage untuk semua pasangan yang bertarung. */
    private fun terapkanDamage(lawanDari: Map<Pasukan, List<Pasukan>>) {
        val totalKini = semuaPasukan.filter { !it.musnah }.sumOf { it.kolam }
        val multAkhir = 1f +
            (1f - totalKini.toFloat() / totalAwalSemua.toFloat()) * 0.9f
        val delta = mutableMapOf<Pasukan, Long>()
        for ((p, lawan) in lawanDari) {
            if (lawan.isEmpty() || p.musnah || p.kabur) continue
            val multMom =
                if (p.bonusSisa > 0) 1f + 1.2f * p.bonusAwal else 1f
            for (l in lawan) {
                if (l.musnah) continue
                val k = MesinPerang.korban(
                    p.kolam, multMom, multAkhir, lawan.size,
                    Random.nextDouble(0.75, 1.25)
                )
                if (k > 0L) delta[l] = (delta[l] ?: 0L) + k
            }
        }
        for ((p, d) in delta) {
            val sebelum = p.kolam
            p.kolam = max(0L, p.kolam - d)
            if (p.pemain || lawanDari[p]?.any { it.pemain } == true) {
                if (!p.pemain && d > 0L) {
                    tambahPopup(
                        p.x, p.y - 130f,
                        "-${MesinPerang.formatAngka(d)}",
                        Color.parseColor("#FF8A80")
                    )
                }
                if (p.pemain && d > 0L) {
                    tambahPopup(
                        p.x, p.y - 130f,
                        "-${MesinPerang.formatAngka(d)}",
                        Color.parseColor("#82B1FF")
                    )
                }
            }
            if (sebelum > 0L && p.kolam == 0L && !p.musnah) {
                musnahkan(p)
            } else {
                sinkronkanVisual(p)
            }
        }
        // Debu + kilat di tiap pertempuran yang terlihat.
        val terlihat = rectTerlihat()
        for ((p, lawan) in lawanDari) {
            if (lawan.isEmpty() || p.musnah) continue
            kilatkan(p)
            for (l in lawan) {
                val tengahX = (p.x + l.x) / 2f
                val tengahY = (p.y + l.y) / 2f
                if (terlihat.contains(tengahX, tengahY)) {
                    tambahPartikel(tengahX, tengahY, 2)
                }
            }
        }
        cekKaburSemua(lawanDari)
    }

    private fun musnahkan(p: Pasukan) {
        p.musnah = true
        p.punyaTarget = false
        p.sasaran = null
        for (pr in p.prajurit) {
            if (pr.keadaan == HIDUP) {
                pr.keadaan = JATUH
                pr.jatuhProg = 0f
                pr.matiSisa = 70 + Random.nextInt(50)
            }
        }
        tambahPopup(
            p.x, p.y - 135f, "☠️ ${p.nama} MUSNAH!",
            Color.parseColor("#FFC93D")
        )
    }

    private fun cekKaburSemua(lawanDari: Map<Pasukan, List<Pasukan>>) {
        for (p in semuaPasukan) {
            if (p.musnah || p.pemain || p.kabur) continue
            val lawan = lawanDari[p].orEmpty()
            if (lawan.isEmpty()) continue
            val terkuat = lawan.maxOf { it.kolam }
            if (MesinPerang.harusKabur(p.kolam, p.kolamAwal, terkuat)) {
                p.kabur = true
                p.kaburSisa = 160
                p.sasaran = null
                // Lari ke tepi peta terdekat.
                val jarakKiri = p.x
                val jarakKanan = DUNIA - p.x
                val jarakAtas = p.y
                val jarakBawah = DUNIA - p.y
                val minimum = min(
                    min(jarakKiri, jarakKanan),
                    min(jarakAtas, jarakBawah)
                )
                when (minimum) {
                    jarakKiri -> {
                        p.targetX = 40f
                        p.targetY = p.y
                    }
                    jarakKanan -> {
                        p.targetX = DUNIA - 40f
                        p.targetY = p.y
                    }
                    jarakAtas -> {
                        p.targetX = p.x
                        p.targetY = 40f
                    }
                    else -> {
                        p.targetX = p.x
                        p.targetY = DUNIA - 40f
                    }
                }
                p.punyaTarget = true
                tambahPopup(
                    p.x, p.y - 130f, "🏳️ ${p.nama} KABUR!",
                    Color.parseColor("#FFFFFF")
                )
            }
        }
        // Pasukan kabur yang gagal mencapai tepi berkumpul lagi.
        for (p in semuaPasukan) {
            if (p.kabur && !p.musnah) {
                if (--p.kaburSisa <= 0) {
                    p.kabur = false
                    p.punyaTarget = false
                }
            }
        }
    }

    /** Otak AI: serang yang lebih lemah, hindari yang lebih
     *  kuat, sesekali berkelana — semua melawan semua. */
    private fun keputusanAI() {
        for ((indeks, p) in semuaPasukan.withIndex()) {
            if (p.musnah || p.pemain) continue
            if ((tick + indeks * 7) % 30L != 0L) continue
            if (p.kabur || p.bertarung) continue
            val hidup = semuaPasukan.filter { !it.musnah && it !== p }
            if (hidup.isEmpty()) continue
            val dekat = hidup.minByOrNull {
                hypot(it.x - p.x, it.y - p.y)
            }!!
            val jarak = hypot(dekat.x - p.x, dekat.y - p.y)
            when {
                dekat.kolam < p.kolam * 0.85 && jarak < 1050f -> {
                    p.sasaran = dekat
                }
                dekat.kolam > p.kolam * 1.35 && jarak < 640f -> {
                    p.sasaran = null
                    val lariX = p.x + (p.x - dekat.x)
                    val lariY = p.y + (p.y - dekat.y)
                    p.targetX = lariX.coerceIn(100f, DUNIA - 100f)
                    p.targetY = lariY.coerceIn(100f, DUNIA - 100f)
                    p.punyaTarget = true
                }
                Random.nextFloat() < 0.30f -> {
                    p.sasaran = null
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
    }

    /** Jatuhkan prajurit gambar sebanding sisa kolam, lalu
     *  barisan belakang maju mengisi (rapikan slot). */
    private fun sinkronkanVisual(p: Pasukan) {
        val target = MesinPerang.targetHidup(p.kolam, p.kolamAwal)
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
        // Rapikan: yang hidup mengisi slot dari depan.
        val tersisa = p.prajurit.filter { it.keadaan == HIDUP }
            .sortedBy { it.slot }
        tersisa.forEachIndexed { i, pr ->
            pr.slot = i
            pr.tx = slotLokal[i].first
            pr.ty = slotLokal[i].second
        }
    }

    private fun kilatkan(p: Pasukan) {
        val depan = p.prajurit.filter {
            it.keadaan == HIDUP && it.slot < 6
        }
        repeat(min(3, depan.size)) {
            if (depan.isNotEmpty()) {
                depan[Random.nextInt(depan.size)].kilat = 3
            }
        }
    }

    private fun perbaruiPrajuritPasukan(p: Pasukan) {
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

    private fun tambahPartikel(x: Float, y: Float, jumlah: Int) {
        repeat(jumlah) {
            partikels.add(
                Partikel(
                    x + (Random.nextFloat() - 0.5f) * 60f,
                    y + (Random.nextFloat() - 0.5f) * 60f,
                    (Random.nextFloat() - 0.5f) * 1.6f,
                    -Random.nextFloat() * 1.5f,
                    15 + Random.nextInt(13), 3f + Random.nextFloat() * 5f
                )
            )
        }
        if (partikels.size > 150) {
            partikels.subList(0, partikels.size - 150).clear()
        }
    }

    private fun tambahPopup(x: Float, y: Float, teks: String, warna: Int) {
        popups.add(Popup(x, y, teks, 50, warna))
        if (popups.size > 10) popups.removeAt(0)
    }

    private fun perbaruiPartikelPopup() {
        val itP = partikels.iterator()
        while (itP.hasNext()) {
            val p = itP.next()
            p.x += p.vx
            p.y += p.vy
            p.vy += 0.04f
            if (--p.sisa <= 0) itP.remove()
        }
        val itT = popups.iterator()
        while (itT.hasNext()) {
            val t = itT.next()
            t.y -= 0.8f
            if (--t.sisa <= 0) itT.remove()
        }
    }

    private fun cekAkhir() {
        if (timerAkhir >= 0) {
            timerAkhir--
            if (timerAkhir == 0) {
                berhenti()
                if (!selesaiDipanggil) {
                    selesaiDipanggil = true
                    onSelesai?.invoke(hasilMenang, hasilPeringkat)
                }
            }
            return
        }
        if (!::pemain.isInitialized) return
        val hidup = jumlahHidup()
        if (pemain.musnah) {
            hasilMenang = false
            hasilPeringkat = hidup + 1
            timerAkhir = 50
        } else if (hidup == 1) {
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

    // ===== Sentuhan: seret pasukan / geser peta / cubit =====

    private fun keDunia(layarX: Float, layarY: Float): Pair<Float, Float> {
        val wx = (layarX - width / 2f) / zoom + camX
        val wy = (layarY - height / 2f) / zoom + camY
        return wx to wy
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        cekSiap()
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val (wx, wy) = keDunia(event.getX(0), event.getY(0))
                if (!pemain.musnah &&
                    hypot(wx - pemain.x, wy - pemain.y) < 150f
                ) {
                    modeSentuh = 1
                    seretX = wx
                    seretY = wy
                } else {
                    modeSentuh = 2
                    panTerakhirX = event.getX(0)
                    panTerakhirY = event.getY(0)
                }
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (event.pointerCount >= 2) {
                    modeSentuh = 3
                    cubitJarakAwal = jarakJari(event)
                    cubitZoomAwal = zoom
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                when (modeSentuh) {
                    1 -> {
                        val (wx, wy) = keDunia(event.getX(0), event.getY(0))
                        seretX = wx.coerceIn(90f, DUNIA - 90f)
                        seretY = wy.coerceIn(90f, DUNIA - 90f)
                    }
                    2 -> {
                        if (event.pointerCount == 1) {
                            camX -= (event.getX(0) - panTerakhirX) / zoom
                            camY -= (event.getY(0) - panTerakhirY) / zoom
                            panTerakhirX = event.getX(0)
                            panTerakhirY = event.getY(0)
                            batasiKamera()
                        }
                    }
                    3 -> {
                        if (event.pointerCount >= 2) {
                            val jarakBaru = jarakJari(event)
                            if (cubitJarakAwal > 1f) {
                                zoom = (cubitZoomAwal *
                                    jarakBaru / cubitJarakAwal)
                                    .coerceIn(0.38f, 1.8f)
                            }
                        }
                    }
                }
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (modeSentuh == 3) {
                    modeSentuh = 2
                    val sisa = if (event.actionIndex == 0) 1 else 0
                    if (event.pointerCount > sisa) {
                        panTerakhirX = event.getX(sisa)
                        panTerakhirY = event.getY(sisa)
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (modeSentuh == 1 && !pemain.musnah) {
                    pemain.targetX = seretX
                    pemain.targetY = seretY
                    pemain.punyaTarget = true
                    pemain.sasaran = null
                }
                modeSentuh = 0
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun jarakJari(event: MotionEvent): Float =
        hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1))

    private fun batasiKamera() {
        val setengahW = width / 2f / zoom
        val setengahH = height / 2f / zoom
        camX = if (setengahW >= DUNIA / 2f) DUNIA / 2f
            else camX.coerceIn(setengahW - 200f, DUNIA - setengahW + 200f)
        camY = if (setengahH >= DUNIA / 2f) DUNIA / 2f
            else camY.coerceIn(setengahH - 200f, DUNIA - setengahH + 200f)
    }

    private fun rectTerlihat(): RectF {
        val setengahW = width / 2f / zoom
        val setengahH = height / 2f / zoom
        return RectF(
            camX - setengahW - 160f, camY - setengahH - 160f,
            camX + setengahW + 160f, camY + setengahH + 160f
        )
    }

    // ===== Gambar =====

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        cekSiap()
        paint.color = Color.parseColor("#0A1633")
        paint.style = Paint.Style.FILL
        canvas.drawRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), paint)
        canvas.save()
        canvas.translate(width / 2f, height / 2f)
        canvas.scale(zoom, zoom)
        canvas.translate(-camX, -camY)
        gambarDunia(canvas)
        canvas.restore()
        gambarMinimap(canvas)
    }

    private fun gambarDunia(canvas: Canvas) {
        val terlihat = rectTerlihat()
        // Tanah dunia + bingkai emas batas peta.
        paint.color = Color.parseColor("#1E3D2F")
        paint.style = Paint.Style.FILL
        canvas.drawRect(RectF(0f, 0f, DUNIA, DUNIA), paint)
        for (d in dekor) {
            if (!terlihat.contains(d[0], d[1])) continue
            paint.color = if (d[3] < 0.5f) {
                Color.parseColor("#26503A")
            } else {
                Color.parseColor("#2C4A2E")
            }
            paint.alpha = 90
            canvas.drawCircle(d[0], d[1], d[2], paint)
        }
        paint.alpha = 255
        for (h in hutan) {
            if (!terlihat.contains(h[0], h[1])) continue
            paint.color = Color.parseColor("#123524")
            val acak = Random((h[0] * 31 + h[1]).toLong())
            repeat(5) {
                canvas.drawCircle(
                    h[0] + (acak.nextFloat() - 0.5f) * 130f,
                    h[1] + (acak.nextFloat() - 0.5f) * 130f,
                    22f + acak.nextFloat() * 20f, paint
                )
            }
        }
        paint.color = Color.parseColor("#E8C33D")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        canvas.drawRect(RectF(0f, 0f, DUNIA, DUNIA), paint)
        paint.style = Paint.Style.FILL
        // Kastel titik spawn tiap pasukan.
        for (p in semuaPasukan) {
            if (!terlihat.contains(p.spawnX, p.spawnY)) continue
            gambarKastel(canvas, p)
        }
        // Garis perintah seret untuk pemain.
        if (modeSentuh == 1 && !pemain.musnah) {
            paint.color = Color.parseColor("#FFC93D")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            canvas.drawLine(pemain.x, pemain.y, seretX, seretY, paint)
            canvas.drawCircle(seretX, seretY, 12f, paint)
            paint.style = Paint.Style.FILL
            canvas.drawCircle(seretX, seretY, 4f, paint)
        }
        // Pasukan diurutkan dari atas ke bawah layar.
        val urut = semuaPasukan.sortedBy { it.y }
        for (p in urut) {
            if (!terlihat.contains(p.x, p.y)) continue
            gambarPasukan(canvas, p)
        }
        // Debu pertempuran.
        for (pt in partikels) {
            paint.color = Color.parseColor("#BCAAA4")
            paint.alpha = min(200, pt.sisa * 13)
            canvas.drawCircle(pt.x, pt.y, pt.ukuran, paint)
        }
        paint.alpha = 255
        // Popup.
        paint.textSize = 30f
        for (t in popups) {
            paint.color = t.warna
            paint.alpha = min(255, t.sisa * 7)
            canvas.drawText(t.teks, t.x, t.y, paint)
        }
        paint.alpha = 255
    }

    private fun gambarKastel(canvas: Canvas, p: Pasukan) {
        val x = p.spawnX
        val y = p.spawnY
        paint.color = if (p.musnah) {
            Color.parseColor("#5A5A5A")
        } else {
            Color.parseColor("#8D9DB6")
        }
        paint.style = Paint.Style.FILL
        canvas.drawRect(RectF(x - 30f, y - 16f, x + 30f, y + 22f), paint)
        canvas.drawRect(RectF(x - 38f, y - 30f, x - 20f, y + 22f), paint)
        canvas.drawRect(RectF(x + 20f, y - 30f, x + 38f, y + 22f), paint)
        // Bendera warna pasukan di menara tengah.
        paint.color = p.warna
        paint.strokeWidth = 3f
        canvas.drawLine(x, y - 16f, x, y - 44f, paint)
        val bendera = Path()
        bendera.moveTo(x, y - 44f)
        bendera.lineTo(x + 22f, y - 37f)
        bendera.lineTo(x, y - 30f)
        bendera.close()
        canvas.drawPath(bendera, paint)
    }

    private fun gambarPasukan(canvas: Canvas, p: Pasukan) {
        val cosA = cos(p.arah)
        val sinA = sin(p.arah)
        // Depan vektor f=(cosA,sinA); kanan r=(-sinA,cosA).
        val detail = when {
            zoom >= 0.85f -> 2
            zoom >= 0.55f -> 1
            else -> 0
        }
        // Mayat dulu, lalu yang hidup.
        val urutPr = p.prajurit.sortedBy { it.keadaan != JATUH }
        for (pr in urutPr) {
            if (pr.keadaan == HILANG) continue
            val lx = pr.ox
            val ly = pr.oy
            var wx = p.x + (-sinA) * lx + cosA * ly
            var wy = p.y + cosA * lx + sinA * ly
            // Tusukan baris depan saat bertarung.
            if (pr.keadaan == HIDUP && p.bertarung && pr.slot < 6) {
                val tusuk = max(0f, sin(tick * 0.55f + pr.fase)) * 5f
                wx += cosA * tusuk
                wy += sinA * tusuk
            }
            val u = 8f
            canvas.save()
            canvas.translate(wx, wy)
            if (pr.keadaan == JATUH) {
                canvas.rotate(80f * pr.jatuhProg)
                paint.alpha = if (pr.jatuhProg >= 1f) {
                    max(0, pr.matiSisa * 255 / 80)
                } else 255
            } else {
                paint.alpha = 255
            }
            if (detail >= 1) {
                // Bayangan.
                paint.color = Color.parseColor("#000000")
                val a0 = paint.alpha
                paint.alpha = (a0 * 0.35f).toInt()
                canvas.save()
                canvas.translate(0f, u * 1.3f)
                canvas.scale(1f, 0.35f)
                canvas.drawCircle(0f, 0f, u * 0.95f, paint)
                canvas.restore()
                paint.alpha = a0
            }
            if (detail >= 2 && pr.keadaan == HIDUP) {
                // Tombak mengarah ke depan formasi.
                paint.color = Color.parseColor("#D7CCC8")
                paint.strokeWidth = 2f
                canvas.save()
                canvas.rotate(
                    Math.toDegrees(p.arah.toDouble()).toFloat() + 90f
                )
                canvas.drawLine(u * 0.7f, -u * 0.2f, u * 0.85f, -u * 2.3f, paint)
                canvas.restore()
            }
            paint.color = p.warna
            paint.style = Paint.Style.FILL
            canvas.drawCircle(0f, 0f, u, paint)
            if (detail >= 1) {
                paint.color = p.warnaGelap
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.6f
                canvas.drawCircle(0f, 0f, u, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#FFCC80")
                canvas.drawCircle(0f, -u * 1.05f, u * 0.55f, paint)
            }
            if (pr.kilat > 0 && pr.keadaan == HIDUP) {
                paint.color = Color.parseColor("#FFFFFF")
                paint.alpha = 150
                canvas.drawCircle(0f, 0f, u * 1.2f, paint)
                paint.alpha = 255
            }
            canvas.restore()
        }
        if (p.musnah) return
        // Cincin penanda pasukan pemain.
        if (p.pemain) {
            paint.color = Color.parseColor("#FFFFFF")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.5f
            paint.alpha = 170
            canvas.drawCircle(p.x, p.y, 94f, paint)
            paint.alpha = 255
            paint.style = Paint.Style.FILL
        }
        // Spanduk: nama + angka kolam + bilah sisa kekuatan.
        val ySpanduk = p.y - 110f
        paint.color = p.warna
        val bendera = Path()
        bendera.moveTo(p.x - 52f, ySpanduk - 15f)
        bendera.lineTo(p.x + 52f, ySpanduk - 15f)
        bendera.lineTo(p.x + 44f, ySpanduk)
        bendera.lineTo(p.x - 44f, ySpanduk)
        bendera.close()
        canvas.drawPath(bendera, paint)
        paint.color = Color.parseColor("#FFFFFF")
        paint.textSize = 21f
        canvas.drawText(p.nama, p.x, ySpanduk - 22f, paint)
        paint.textSize = 25f
        paint.color = Color.parseColor("#0A1633")
        canvas.drawText(
            MesinPerang.formatAngka(p.kolam), p.x, ySpanduk + 1f, paint
        )
        // Bilah kekuatan.
        val fraksi = if (p.kolamAwal > 0) {
            p.kolam.toFloat() / p.kolamAwal.toFloat()
        } else 0f
        paint.color = Color.parseColor("#000000")
        paint.alpha = 120
        canvas.drawRect(RectF(p.x - 46f, ySpanduk + 8f, p.x + 46f, ySpanduk + 15f), paint)
        paint.alpha = 255
        paint.color = if (fraksi > 0.35f) {
            Color.parseColor("#16C784")
        } else {
            Color.parseColor("#EA3943")
        }
        canvas.drawRect(
            RectF(
                p.x - 46f, ySpanduk + 8f,
                p.x - 46f + 92f * fraksi.coerceIn(0f, 1f),
                ySpanduk + 15f
            ),
            paint
        )
        if (p.bonusSisa > 0) {
            paint.color = Color.parseColor("#FFC93D")
            paint.textSize = 20f
            canvas.drawText("💥 BONUS!", p.x, ySpanduk + 38f, paint)
        } else if (p.kabur) {
            paint.color = Color.parseColor("#FFFFFF")
            paint.textSize = 20f
            canvas.drawText("🏳️ KABUR", p.x, ySpanduk + 38f, paint)
        }
    }

    /** Minimap pojok kanan bawah: titik pasukan + bingkai kamera. */
    private fun gambarMinimap(canvas: Canvas) {
        val ukuran = min(width * 0.36f, 300f)
        val kiri = width - ukuran - 14f
        val atas = height - ukuran - 14f
        paint.color = Color.parseColor("#0A1633")
        paint.alpha = 205
        paint.style = Paint.Style.FILL
        canvas.drawRect(RectF(kiri, atas, kiri + ukuran, atas + ukuran), paint)
        paint.alpha = 255
        paint.color = Color.parseColor("#8C6D1F")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        canvas.drawRect(RectF(kiri, atas, kiri + ukuran, atas + ukuran), paint)
        paint.style = Paint.Style.FILL
        val skala = ukuran / DUNIA
        for (p in semuaPasukan) {
            if (p.musnah) continue
            val dx = kiri + p.x * skala
            val dy = atas + p.y * skala
            paint.color = p.warna
            canvas.drawCircle(dx, dy, if (p.pemain) 6f else 4.5f, paint)
            if (p.pemain) {
                paint.color = Color.parseColor("#FFFFFF")
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.6f
                canvas.drawCircle(dx, dy, 8.5f, paint)
                paint.style = Paint.Style.FILL
            }
        }
        // Bingkai wilayah yang sedang dilihat.
        val terlihat = rectTerlihat()
        paint.color = Color.parseColor("#FFFFFF")
        paint.alpha = 150
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f
        canvas.drawRect(
            RectF(
                kiri + max(0f, terlihat.left) * skala,
                atas + max(0f, terlihat.top) * skala,
                kiri + min(DUNIA, terlihat.right) * skala,
                atas + min(DUNIA, terlihat.bottom) * skala
            ),
            paint
        )
        paint.alpha = 255
        paint.style = Paint.Style.FILL
    }
}
