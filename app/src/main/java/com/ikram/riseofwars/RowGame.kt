package com.ikram.riseofwars

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector3
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * ROW GAME (RISE-WARS-V2) — penggambar libGDX untuk
 * [SimDunia]. Semua logika permainan hidup di SimDunia
 * (Kotlin murni); kelas ini hanya menggambarnya dengan
 * ShapeRenderer (GPU) dan menerjemahkan sentuhan menjadi
 * perintah kamera / perintah gerak.
 *
 * Sengaja TANPA teks di dalam GL: font butuh berkas biner
 * yang tak bisa dikirim lewat jalur push teks. Semua teks
 * (label pasukan/kerajaan, HUD, peristiwa) digambar oleh
 * lapisan Android di BattleActivity dari data sim — hasil:
 * medan perang GPU + tipografi Android yang modern.
 *
 * Kamera OrthographicCamera (y ke bawah, menyamai
 * koordinat sim): seret tanah = geser, cubit = zoom,
 * seret dari pasukanmu = perintah bergerak.
 */
class RowGame : ApplicationAdapter() {

    val sim = SimDunia()

    /**
     * Penangkap error diagnostik: kegagalan apa pun di
     * benang GL (termasuk UnsatisfiedLinkError dari
     * libgdx.so yang tak terbungkus) ditangkap di sini
     * dan DILAPORKAN ke layar lewat [onKesalahan] —
     * bukan force close diam-diam.
     */
    @Volatile
    var kesalahan: Throwable? = null
    var onKesalahan: ((Throwable) -> Unit)? = null

    /** Dipanggil saat pemain MENGETUK sebuah kerajaan
     *  (sentuh singkat tanpa seret): indeks kubu pemilik. */
    var onKetukKerajaan: ((Int) -> Unit)? = null

    /** Dipanggil saat pemain MENAHAN satu
     *  titik di peta ±0,6 detik tanpa
     *  bergeser (v8.14): tawarkan skill
     *  teleport ke titik dunia itu. */
    var onTahanPeta: ((Float, Float) -> Unit)? =
        null

    // Keadaan tahan (ditulis prosesor
    // sentuh, dibaca pemeriksa di render).
    @Volatile
    private var tahanTurunX: Int = 0
    @Volatile
    private var tahanTurunY: Int = 0
    @Volatile
    private var tahanTurunWaktu: Long = 0L
    @Volatile
    private var tahanSudah: Boolean = true

    /** Ketukan pada HOLY (v7.0): bangunan suci di
     *  tengah peta. */
    var onKetukHoly: (() -> Unit)? = null

    /** Dipanggil saat gerombolan BARBAR diketuk
     *  (v7.2): indeks gerombolan. */
    var onKetukBarbar: ((Int) -> Unit)? = null

    /** Callback ketukan pada TAMBANG (v4.8): indeks
     *  tambang yang diketuk. */
    var onKetukTambang: ((Int) -> Unit)? = null

    /** Ketukan pada pasukan lapangan (v4.3): indeks kubu
     *  pemilik pasukan yang diketuk. */
    var onKetukPasukan: ((Int, Boolean) -> Unit)? = null

    private fun tangkap(t: Throwable) {
        if (kesalahan == null) {
            kesalahan = t
            try {
                onKesalahan?.invoke(t)
            } catch (_: Throwable) {
                // Pelapor tak boleh ikut menjatuhkan aplikasi.
            }
        }
    }

    private lateinit var renderer: ShapeRenderer
    private lateinit var kamera: OrthographicCamera
    private lateinit var kameraLayar: OrthographicCamera
    private var akumulator: Float = 0f
    var siapRender: Boolean = false
        private set

    private val dekor = mutableListOf<FloatArray>()
    private val hutan = mutableListOf<FloatArray>()
    private val warnaKubu = mutableMapOf<SimDunia.Kubu, Color>()
    private val warnaKubuGelap = mutableMapOf<SimDunia.Kubu, Color>()

    /** Pasukan pemain yang sedang diseret jarinya
     *  (v5.5: bisa infantri atau berkuda). */
    private var pasukanDiseret: SimDunia.PasukanLapangan? =
        null

    // Sentuhan: 0 diam, 1 seret pasukan, 2 geser, 3 cubit.
    private var modeSentuh: Int = 0
    private var seretDuniaX: Float = 0f
    private var seretDuniaY: Float = 0f
    private var panTerakhirX: Float = 0f
    private var panTerakhirY: Float = 0f
    private var cubitJarakAwal: Float = 1f
    private var cubitZoomAwal: Float = 1f

    data class InfoLabel(
        val xLayar: Float,
        val yLayar: Float,
        val tampil: Boolean
    )

    override fun create() {
        try {
            buatSemua()
        } catch (t: Throwable) {
            tangkap(t)
        }
    }

    private fun buatSemua() {
        renderer = ShapeRenderer()
        kamera = OrthographicCamera()
        kameraLayar = OrthographicCamera()
        resize(Gdx.graphics.width, Gdx.graphics.height)
        val pemain = sim.pemainKubu()
        kamera.position.set(
            pemain.pasukan?.x ?: (SimDunia.DUNIA / 2f),
            pemain.pasukan?.y ?: (SimDunia.DUNIA / 2f),
            0f
        )
        kamera.zoom = 1.45f
        kamera.update()
        val acak = Random(1917)
        repeat(110) {
            dekor.add(
                floatArrayOf(
                    acak.nextFloat() * SimDunia.DUNIA,
                    acak.nextFloat() * SimDunia.DUNIA,
                    26f + acak.nextFloat() * 90f,
                    acak.nextFloat()
                )
            )
        }
        repeat(13) {
            hutan.add(
                floatArrayOf(
                    acak.nextFloat() * SimDunia.DUNIA,
                    acak.nextFloat() * SimDunia.DUNIA
                )
            )
        }
        for (kubu in sim.kubus) {
            val c = Color.valueOf(kubu.warnaHex)
            warnaKubu[kubu] = c
            warnaKubuGelap[kubu] = Color(c.r * 0.55f, c.g * 0.55f, c.b * 0.55f, 1f)
        }
        Gdx.input.inputProcessor = ProsesorSentuh()
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        siapRender = true
    }

    override fun resize(width: Int, height: Int) {
        if (width == 0 || height == 0) return
        // setToOrtho mengembalikan posisi kamera ke tengah
        // viewport — simpan & kembalikan posisi + zoom kita,
        // karena backend memanggil resize tepat setelah
        // create() dan kamera tak boleh melompat.
        val px = kamera.position.x
        val py = kamera.position.y
        val pz = kamera.zoom
        kamera.setToOrtho(true, width.toFloat(), height.toFloat())
        kamera.position.set(px, py, 0f)
        kamera.zoom = pz
        kamera.update()
        kameraLayar.setToOrtho(true, width.toFloat(), height.toFloat())
    }

    override fun render() {
        if (kesalahan != null) {
            Gdx.gl.glClearColor(0.04f, 0.09f, 0.2f, 1f)
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
            return
        }
        try {
            periksaTahanPeta()
            gambarSatuFrame()
        } catch (t: Throwable) {
            tangkap(t)
        }
    }

    /** TAHAN PETA (v8.14): jari menahan
     *  satu titik di mode geser peta
     *  selama >= 600 ms tanpa bergeser
     *  lebih dari 30 px -> picu
     *  onTahanPeta SEKALI per tekanan. */
    private fun periksaTahanPeta() {
        if (tahanSudah || modeSentuh != 2) return
        if (!Gdx.input.isTouched(0)) return
        if (System.currentTimeMillis() -
            tahanTurunWaktu < 600L
        ) {
            return
        }
        val geser = hypot(
            (Gdx.input.getX(0) - tahanTurunX)
                .toFloat(),
            (Gdx.input.getY(0) - tahanTurunY)
                .toFloat()
        )
        if (geser > 30f) return
        tahanSudah = true
        val dunia = keDunia(
            tahanTurunX.toFloat(),
            tahanTurunY.toFloat()
        )
        onTahanPeta?.invoke(dunia.x, dunia.y)
    }

    /** Minta kamera kembali ke kerajaan pemain
     *  (tombol 🏠, v8.3): ditandai dari utas UI,
     *  diterapkan di utas GL di awal frame. */
    @Volatile
    var fokusPemainDiminta: Boolean = false

    fun mintaFokusPemain() {
        fokusPemainDiminta = true
    }

    private fun gambarSatuFrame() {
        if (fokusPemainDiminta) {
            fokusPemainDiminta = false
            val k = sim.pemainKubu().kerajaan
            kamera.position.set(k.x, k.y, 0f)
            kamera.update()
        }
        akumulator += min(Gdx.graphics.deltaTime, 0.25f)
        val perTick = 1f / 30f
        var n = 0
        while (akumulator >= perTick && n < 5) {
            sim.langkah()
            akumulator -= perTick
            n++
        }
        if (n == 5) akumulator = 0f

        Gdx.gl.glClearColor(0.03f, 0.07f, 0.16f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        kamera.update()
        // Gambar di bawah kunci yang sama dengan
        // langkah & simpan/muat (v5.5): daftar unit
        // tidak berubah di tengah iterasi gambar —
        // akar ConcurrentModificationException.
        synchronized(sim.kunci) {
            renderer.projectionMatrix = kamera.combined
            gambarDuniaIsi()
            renderer.projectionMatrix = kamera.combined
            gambarDuniaGaris()
            gambarMinimap()
        }
    }

    override fun dispose() {
        if (::renderer.isInitialized) {
            renderer.dispose()
        }
    }

    // ===== Label untuk lapisan Android =====

    /**
     * Posisi layar (piksel Android, asal kiri-atas):
     * per kubu [label infantri, label BERKUDA,
     * label kerajaan] (v5.5: tiga per kubu).
     */
    fun posisiLabel(): List<InfoLabel> {
        if (!siapRender) return emptyList()
        val hasil = mutableListOf<InfoLabel>()
        val v = Vector3()
        for (kubu in sim.kubus) {
            val p = kubu.pasukan
            if (p != null && !p.musnah) {
                hasil.add(proyeksi(p.x, p.y - 118f, v))
            } else {
                hasil.add(InfoLabel(0f, 0f, false))
            }
            val pk = kubu.pasukanKuda
            if (pk != null && !pk.musnah) {
                hasil.add(proyeksi(pk.x, pk.y - 118f, v))
            } else {
                hasil.add(InfoLabel(0f, 0f, false))
            }
            val k = kubu.kerajaan
            hasil.add(proyeksi(k.x, k.y - 168f, v))
        }
        // Label konvoi (maks 12, berprioritas) + label
        // rally (maks 2) — ditambahkan SETELAH 20 label
        // kubu. Daftarnya dari helper SimDunia yang sama
        // dengan yang dipakai BattleActivity, supaya
        // posisi & teks tidak pernah meleset (v4.4).
        val konvoiLabel = sim.konvoiUntukLabel()
        for (i in 0 until 12) {
            val kv = konvoiLabel.getOrNull(i)
            if (kv != null) {
                hasil.add(proyeksi(kv.x, kv.y - 56f, v))
            } else {
                hasil.add(InfoLabel(0f, 0f, false))
            }
        }
        val rallyLabels = sim.rallyUntukLabel()
        for (i in 0 until 2) {
            val rl = rallyLabels.getOrNull(i)
            if (rl == null) {
                hasil.add(InfoLabel(0f, 0f, false))
            } else if (rl.meluncur) {
                hasil.add(proyeksi(rl.x, rl.y - 178f, v))
            } else {
                val kk = rl.pembentuk.kerajaan
                hasil.add(proyeksi(kk.x, kk.y - 214f, v))
            }
        }
        // Label rombongan tambang (maks 4, v4.8):
        // tampilannya menunjukkan isi saku mereka.
        val tambangLabels = sim.tambangUntukLabel()
        for (i in 0 until 4) {
            val pt = tambangLabels.getOrNull(i)
            if (pt != null) {
                hasil.add(proyeksi(pt.x, pt.y - 64f, v))
            } else {
                hasil.add(InfoLabel(0f, 0f, false))
            }
        }
        // Label Holy (v7.0): di atas bangunan suci.
        hasil.add(proyeksi(sim.holyX, sim.holyY - 190f, v))
        // Label BARBAR (v7.2): 6 slot sesudah Holy.
        for (i in 0 until SimDunia.JUMLAH_BARBAR) {
            val b = sim.barbarans.getOrNull(i)
            if (b != null && !b.musnah) {
                hasil.add(proyeksi(b.x, b.y - 130f, v))
            } else {
                hasil.add(InfoLabel(0f, 0f, false))
            }
        }
        return hasil
    }

    private fun proyeksi(
        duniaX: Float,
        duniaY: Float,
        v: Vector3
    ): InfoLabel {
        v.set(duniaX, duniaY, 0f)
        kamera.project(v)
        val lebar = Gdx.graphics.width.toFloat()
        val tinggi = Gdx.graphics.height.toFloat()
        val tampil = v.x > -140f && v.x < lebar + 140f &&
            v.y > -60f && v.y < tinggi + 60f
        // GL asal kiri-bawah → Android asal kiri-atas.
        return InfoLabel(v.x, tinggi - v.y, tampil)
    }

    // ===== Gambar dunia: isi (Filled) =====

    private fun gambarDuniaIsi() {
        val terlihatKiri = kamera.position.x -
            kamera.viewportWidth * kamera.zoom / 2f - 200f
        val terlihatKanan = kamera.position.x +
            kamera.viewportWidth * kamera.zoom / 2f + 200f
        val terlihatAtas = kamera.position.y -
            kamera.viewportHeight * kamera.zoom / 2f - 200f
        val terlihatBawah = kamera.position.y +
            kamera.viewportHeight * kamera.zoom / 2f + 200f
        fun terlihat(x: Float, y: Float): Boolean =
            x > terlihatKiri && x < terlihatKanan &&
                y > terlihatAtas && y < terlihatBawah

        renderer.begin(ShapeRenderer.ShapeType.Filled)
        // Tanah.
        renderer.color = Color.valueOf("#1E3D2F")
        renderer.rect(0f, 0f, SimDunia.DUNIA, SimDunia.DUNIA)
        for (d in dekor) {
            if (!terlihat(d[0], d[1])) continue
            renderer.color = if (d[3] < 0.5f) {
                Color.valueOf("#26503A")
            } else {
                Color.valueOf("#2C4A2E")
            }
            renderer.circle(d[0], d[1], d[2], 14)
        }
        for (h in hutan) {
            if (!terlihat(h[0], h[1])) continue
            renderer.color = Color.valueOf("#123524")
            val acak = Random((h[0] * 31 + h[1]).toLong())
            repeat(5) {
                renderer.circle(
                    h[0] + (acak.nextFloat() - 0.5f) * 130f,
                    h[1] + (acak.nextFloat() - 0.5f) * 130f,
                    22f + acak.nextFloat() * 20f, 12
                )
            }
        }
        // Kerajaan-kerajaan.
        for (kubu in sim.kubus) {
            if (!terlihat(kubu.kerajaan.x, kubu.kerajaan.y)) continue
            gambarKerajaan(kubu)
        }
        // Holy (v7.0): bangunan suci di tengah peta.
        if (terlihat(sim.holyX, sim.holyY)) gambarHoly()
        // Tambang (v4.8): gundukan batu berurat emas;
        // cincin warnanya menunjukkan kelas hasilnya.
        for (t in sim.tambangs) {
            if (!terlihat(t.x, t.y)) continue
            gambarTambang(t)
        }
        // Pasukan gugur (mayat) lalu pasukan hidup, urut y.
        val semuaPasukan = mutableListOf<SimDunia.PasukanLapangan>()
        for (kubu in sim.kubus) {
            semuaPasukan.addAll(kubu.semuaPasukan())
        }
        semuaPasukan.addAll(sim.pasukanGugur)
        semuaPasukan.sortBy { it.y }
        for (p in semuaPasukan) {
            if (!terlihat(p.x, p.y)) continue
            gambarPasukan(p)
        }
        // Konvoi (v4): rombongan kecil berwarna kubu
        // pengirim; gerobak emas digambar persegi emas.
        for (kv in ArrayList(sim.konvois)) {
            if (!terlihat(kv.x, kv.y)) continue
            val warna = warnaKubu[kv.dari]!!
            // Goyangan gerobak saat berjalan (v4.4).
            val wy = kv.y +
                sin(sim.tick * 0.4f + kv.x * 0.05f) * 1.5f
            renderer.color = warna
            renderer.circle(kv.x - 16f, wy + 8f, 9f, 10)
            renderer.circle(kv.x + 16f, wy + 8f, 9f, 10)
            renderer.circle(kv.x, wy - 10f, 10f, 10)
            if (kv.muatanEmas > 0L) {
                renderer.color = Color.valueOf("#FFC93D")
                renderer.rect(kv.x - 10f, wy - 4f, 20f, 14f)
            }
            // Bilah HP konvoi (v4.3): kolam konvoi
            // adalah HP-nya — tampilkan sisa kekuatannya.
            if (kv.kolamAwal > 0L && kv.kolam < kv.kolamAwal) {
                val frac = kv.kolam.toFloat() /
                    kv.kolamAwal.toFloat()
                renderer.color = Color.valueOf("#263238")
                renderer.rect(kv.x - 20f, wy - 32f, 40f, 6f)
                renderer.color = when {
                    frac > 0.5f -> Color.valueOf("#69F0AE")
                    frac > 0.25f -> Color.valueOf("#FFD740")
                    else -> Color.valueOf("#FF5252")
                }
                renderer.rect(
                    kv.x - 20f, wy - 32f, 40f * frac, 6f
                )
            }
        }
        // Rombongan tambang (v4.8): kelompok kecil
        // berwarna kubu pemilik; saat bekerja mereka
        // berayun seperti mengayunkan beliung.
        for (pt in ArrayList(sim.pasukanTambangs)) {
            if (!terlihat(pt.x, pt.y)) continue
            gambarPasukanTambang(pt)
        }
        // Gerombolan BARBAR (v7.2): formasi liar
        // merah karat, menipis seiring HP-nya.
        for (b in ArrayList(sim.barbarans)) {
            if (b.musnah) continue
            if (!terlihat(b.x, b.y)) continue
            gambarBarbar(b)
        }
        // Rally (v4.3): digambar sebagai FORMASI
        // prajurit seperti pasukan biasa — hanya jauh
        // lebih banyak (koreksi pengguna v4.3.1: bukan
        // bola besar).
        for (r in ArrayList(sim.rallies)) {
            if (!r.meluncur || !terlihat(r.x, r.y)) continue
            gambarRally(r)
        }
        // Proyektil: titik cahaya di posisi interpolasi.
        for (pr in sim.proyektils) {
            val t = pr.umur / 10f
            val x = pr.x1 + (pr.x2 - pr.x1) * t
            val y = pr.y1 + (pr.y2 - pr.y1) * t -
                sin(t * Math.PI.toFloat()) * 46f
            renderer.color = if (pr.dariKerajaan) {
                Color.valueOf("#FFC93D")
            } else {
                Color.valueOf("#FF8A65")
            }
            renderer.circle(x, y, 4.5f, 8)
        }
        // Debu.
        for (pt in sim.partikels) {
            renderer.color = Color(0.74f, 0.67f, 0.64f, min(0.8f, pt.sisa / 18f))
            renderer.circle(pt.x, pt.y, pt.ukuran, 8)
        }
        renderer.end()
    }

    /** Gundukan tambang (v4.8): tiga puncak batu,
     *  bintik emas, dan cincin kelas hasil di tanah. */
    private fun gambarTambang(t: SimDunia.Tambang) {
        // Cincin kelas: berlian (v8.15) = terkaya,
        // lalu emas, perak, perunggu.
        renderer.color = when {
            t.laju >= 0.40f -> Color.valueOf("#4DD0E1")
            t.laju >= 0.20f -> Color.valueOf("#FFC93D")
            t.laju >= 0.10f -> Color.valueOf("#CFD8DC")
            else -> Color.valueOf("#A1887F")
        }
        renderer.circle(t.x, t.y, 52f, 24)
        renderer.color = Color.valueOf("#37474F")
        renderer.circle(t.x, t.y, 46f, 24)
        // Puncak-puncak batu (layar y-turun: puncak
        // ke arah y negatif, seperti atap kastil).
        renderer.color = Color.valueOf("#78909C")
        renderer.triangle(
            t.x - 44f, t.y + 26f, t.x - 8f, t.y + 26f,
            t.x - 26f, t.y - 34f
        )
        renderer.triangle(
            t.x - 6f, t.y + 26f, t.x + 34f, t.y + 26f,
            t.x + 14f, t.y - 44f
        )
        renderer.color = Color.valueOf("#546E7A")
        renderer.triangle(
            t.x + 8f, t.y + 26f, t.x + 46f, t.y + 26f,
            t.x + 28f, t.y - 22f
        )
        // Bintik-bintik emas.
        renderer.color = Color.valueOf("#FFC93D")
        renderer.circle(t.x - 24f, t.y - 8f, 4.5f, 8)
        renderer.circle(t.x + 16f, t.y - 20f, 5.5f, 8)
        renderer.circle(t.x + 4f, t.y + 8f, 4f, 8)
        renderer.circle(t.x + 30f, t.y + 2f, 3.5f, 8)
    }

    /** Rombongan penambang (v4.8): sosok-sosok kecil
     *  berwarna pemilik dalam gugus longgar; saat
     *  bekerja (status KERJA) mereka berayun. */
    private fun gambarPasukanTambang(
        pt: SimDunia.PasukanTambang
    ) {
        val warna = warnaKubu[pt.pemilik]!!
        val jumlah = (pt.kolam / 1500L).toInt()
            .coerceIn(4, 16)
        val bekerja = pt.status == SimDunia.TAMBANG_KERJA
        for (i in 0 until jumlah) {
            val kol = i % 4
            val baris = i / 4
            val lx = (kol - 1.5f) * 17f
            var ly = (baris - 1f) * 17f
            if (bekerja) {
                ly += sin(
                    sim.tick * 0.5f + i * 1.7f
                ) * 3.5f
            } else {
                ly += sin(
                    sim.tick * 0.45f + i * 1.3f
                ) * 1.6f
            }
            renderer.color = warna
            renderer.circle(pt.x + lx, pt.y + ly, 7f, 9)
            renderer.color = Color.valueOf("#FFCC80")
            renderer.circle(
                pt.x + lx, pt.y + ly - 6f, 3.8f, 7
            )
        }
        // Tumpukan hasil di tengah gugus.
        if (pt.saku >= 1f) {
            renderer.color = Color.valueOf("#FFC93D")
            renderer.circle(pt.x, pt.y - 24f, 6f, 9)
        }
        // Bilah HP bila rombongan terluka.
        if (pt.kolamAwal > 0L && pt.kolam < pt.kolamAwal) {
            val frac = pt.kolam.toFloat() /
                pt.kolamAwal.toFloat()
            renderer.color = Color.valueOf("#263238")
            renderer.rect(pt.x - 20f, pt.y - 36f, 40f, 6f)
            renderer.color = when {
                frac > 0.5f -> Color.valueOf("#69F0AE")
                frac > 0.25f -> Color.valueOf("#FFD740")
                else -> Color.valueOf("#FF5252")
            }
            renderer.rect(
                pt.x - 20f, pt.y - 36f, 40f * frac, 6f
            )
        }
    }

    /** Gerombolan BARBAR (v7.2): figur-figur
     *  merah karat bergerombol; jumlah figur yang
     *  tampil mengikuti sisa kekuatannya, plus
     *  bilah HP gelap di bawahnya. */
    private fun gambarBarbar(b: SimDunia.GerombolanBarbar) {
        val frac = if (b.kolamAwal > 0L) {
            b.kolam.toFloat() / b.kolamAwal.toFloat()
        } else {
            0f
        }
        val jumlah = (b.prajurit.size * frac).toInt()
            .coerceIn(4, b.prajurit.size)
        for (i in 0 until jumlah) {
            val pr = b.prajurit[i]
            val goyang = if (b.bertarung) {
                sin(sim.tick * 0.55f + pr.fase * 3f) * 3f
            } else {
                sin(sim.tick * 0.4f + pr.fase * 2f) * 1.5f
            }
            renderer.color = Color.valueOf("#8E1414")
            renderer.circle(
                b.x + pr.tx, b.y + pr.ty + goyang, 7.5f, 9
            )
            renderer.color = Color.valueOf("#D7A16A")
            renderer.circle(
                b.x + pr.tx, b.y + pr.ty + goyang - 6.5f,
                4f, 7
            )
        }
        // Bilah HP di atas mob (v8.1: mob kini
        // menyebar radius ±83, bilah naik).
        renderer.color = Color.valueOf("#263238")
        renderer.rect(b.x - 26f, b.y - 102f, 52f, 7f)
        renderer.color = Color.valueOf("#FF5252")
        renderer.rect(b.x - 26f, b.y - 102f, 52f * frac, 7f)
    }

    /** Bangunan suci HOLY (v7.0): menara emas di
     *  tengah peta; abu-abu & bercincin segel saat
     *  terkunci, cincin warna pemilik saat
     *  dikuasai, plus bilah HP saat terbuka. */
    private fun gambarHoly() {
        val x = sim.holyX
        val y = sim.holyY
        val terbuka = sim.holyTerbuka()
        val pemilik = sim.holyPemilik()
        // Pelataran bundar.
        renderer.color = Color.valueOf("#5D4037")
        renderer.circle(x, y, 118f, 28)
        renderer.color = Color.valueOf(
            if (terbuka) "#8D6E63" else "#616161"
        )
        renderer.circle(x, y, 96f, 26)
        // Cincin pemilik / segel.
        if (pemilik != null) {
            renderer.color = warnaKubu[pemilik]!!
            for (i in 0 until 24) {
                val a = i * (360f / 24f)
                renderer.circle(
                    x + cos(Math.toRadians(a.toDouble()))
                        .toFloat() * 108f,
                    y + sin(Math.toRadians(a.toDouble()))
                        .toFloat() * 108f,
                    7f, 8
                )
            }
        } else if (!terbuka) {
            renderer.color = Color.valueOf("#B0BEC5")
            for (i in 0 until 24 step 2) {
                val a = i * (360f / 24f)
                renderer.circle(
                    x + cos(Math.toRadians(a.toDouble()))
                        .toFloat() * 108f,
                    y + sin(Math.toRadians(a.toDouble()))
                        .toFloat() * 108f,
                    6f, 8
                )
            }
        }
        // Menara emas bertingkat + cahaya.
        renderer.color = Color.valueOf(
            if (terbuka) "#FFD54F" else "#9E9E9E"
        )
        renderer.rect(x - 26f, y - 52f, 52f, 104f)
        renderer.color = Color.valueOf(
            if (terbuka) "#FFECB3" else "#BDBDBD"
        )
        renderer.rect(x - 16f, y - 74f, 32f, 148f)
        renderer.color = Color.valueOf(
            if (terbuka) "#FFF59D" else "#E0E0E0"
        )
        renderer.circle(x, y - 92f, 14f, 14)
        renderer.circle(x, y, 20f, 16)
        // Bilah HP saat terbuka.
        if (terbuka) {
            val frac = sim.holyHp.toFloat() /
                SimDunia.HOLY_HP_MAKS.toFloat()
            renderer.color = Color.valueOf("#263238")
            renderer.rect(x - 70f, y + 128f, 140f, 12f)
            renderer.color = Color.valueOf("#FFD54F")
            renderer.rect(
                x - 68f, y + 130f, 136f * frac, 8f
            )
        }
    }

    private fun gambarKerajaan(kubu: SimDunia.Kubu) {
        val k = kubu.kerajaan
        // Kastil yang sedang diserang bergetar kena
        // hantaman (v4.4).
        val goyang = if (k.diserang && !k.hancur) 1f else 0f
        val x = k.x + sin(sim.tick * 1.7f) * 2.2f * goyang
        val y = k.y + cos(sim.tick * 1.3f) * 1.6f * goyang
        val warna = warnaKubu[kubu]!!
        if (k.hancur) {
            // Reruntuhan abu-abu.
            renderer.color = Color.valueOf("#4A4A4A")
            renderer.circle(x, y, 96f, 20)
            renderer.color = Color.valueOf("#5D5D5D")
            renderer.circle(x - 34f, y + 10f, 30f, 10)
            renderer.circle(x + 38f, y - 8f, 24f, 10)
            renderer.circle(x + 2f, y + 30f, 20f, 10)
            return
        }
        // Pelataran + tembok (cincin dari dua persegi).
        renderer.color = Color.valueOf("#37474F")
        renderer.circle(x, y, 104f, 24)
        renderer.color = Color.valueOf("#8D9DB6")
        renderer.rect(x - 80f, y - 60f, 160f, 120f)
        renderer.color = Color.valueOf("#2E4A38")
        renderer.rect(x - 60f, y - 42f, 120f, 84f)
        // Menara sudut.
        renderer.color = Color.valueOf("#B0BEC5")
        for ((mx, my) in listOf(
            -80f to -60f, 80f to -60f, -80f to 60f, 80f to 60f
        )) {
            renderer.circle(x + mx, y + my, 18f, 12)
        }
        renderer.color = Color.valueOf("#546E7A")
        for ((mx, my) in listOf(
            -80f to -60f, 80f to -60f, -80f to 60f, 80f to 60f
        )) {
            renderer.circle(x + mx, y + my, 8f, 10)
        }
        // Benteng tengah + atap warna kubu.
        renderer.color = Color.valueOf("#90A4AE")
        renderer.rect(x - 27f, y - 27f, 54f, 54f)
        renderer.color = warna
        renderer.triangle(
            x - 36f, y - 24f, x + 36f, y - 24f, x, y - 58f
        )
        // Bendera warna kubu.
        renderer.triangle(
            x, y - 84f, x, y - 64f, x + 26f, y - 74f
        )
        // Bilah HP bangunan.
        val fraksi = k.hp.toFloat() /
            sim.hpMaksKerajaan(k.kubu).toFloat()
        renderer.color = Color(0f, 0f, 0f, 0.55f)
        renderer.rect(x - 65f, y - 128f, 130f, 11f)
        renderer.color = if (fraksi > 0.35f) {
            Color.valueOf("#16C784")
        } else {
            Color.valueOf("#EA3943")
        }
        renderer.rect(
            x - 65f, y - 128f,
            130f * fraksi.coerceIn(0f, 1f), 11f
        )
        // Bilah garnisun (emas, relatif 400rb).
        val fraksiG = (k.garnisun.toFloat() / 400_000f)
            .coerceIn(0f, 1f)
        renderer.color = Color(0f, 0f, 0f, 0.55f)
        renderer.rect(x - 65f, y - 113f, 130f, 7f)
        renderer.color = Color.valueOf("#E8C33D")
        renderer.rect(x - 65f, y - 113f, 130f * fraksiG, 7f)
        // Perisai (v7.0): cincin titik cyan berputar
        // di sekeliling benteng yang dilindungi.
        if (sim.perisaiAktif(kubu)) {
            renderer.color = Color.valueOf("#4DD0E1")
            val putar = (sim.tick % 60L).toFloat() * 6f
            for (i in 0 until 20) {
                val a = putar + i * 18f
                renderer.circle(
                    x + cos(Math.toRadians(a.toDouble()))
                        .toFloat() * 122f,
                    y + sin(Math.toRadians(a.toDouble()))
                        .toFloat() * 122f,
                    6f, 8
                )
            }
        }
    }

    private fun gambarPasukan(p: SimDunia.PasukanLapangan) {
        val warna = warnaKubu[p.kubu]!!
        val gelap = warnaKubuGelap[p.kubu]!!
        val cosA = cos(p.arah)
        val sinA = sin(p.arah)
        val detail = when {
            kamera.zoom < 0.95f -> 2
            kamera.zoom < 1.5f -> 1
            else -> 0
        }
        val urut = p.prajurit.sortedBy { it.keadaan != SimDunia.JATUH }
        for (pr in urut) {
            if (pr.keadaan == SimDunia.HILANG) continue
            var wx = p.x + (-sinA) * pr.ox + cosA * pr.oy
            var wy = p.y + cosA * pr.ox + sinA * pr.oy
            var percik = false
            if (pr.keadaan == SimDunia.HIDUP && p.bertarung) {
                // Animasi serang (v4.4): SEMUA prajurit
                // menusuk bergantian (dulu hanya baris
                // depan), baris depan paling jauh
                // jangkauannya; puncak tusukan
                // memercikkan cahaya benturan.
                val gelombang =
                    sin(sim.tick * 0.55f + pr.fase * 2.3f)
                val amp = if (pr.slot < 6) 5.5f else 3.2f
                val tusuk = max(0f, gelombang) * amp
                wx += cosA * tusuk
                wy += sinA * tusuk
                percik = gelombang > 0.92f
            } else if (pr.keadaan == SimDunia.HIDUP &&
                p.bergerak
            ) {
                // Goyangan langkah saat berbaris (v4.4).
                wy += sin(sim.tick * 0.45f + pr.fase * 2.1f) *
                    1.8f
            }
            val u = 8f
            if (pr.keadaan == SimDunia.JATUH) {
                // Mayat: bergeser roboh + memudar.
                val geser = pr.jatuhProg * 9f
                renderer.color = Color(
                    gelap.r, gelap.g, gelap.b,
                    if (pr.jatuhProg >= 1f) {
                        max(0f, pr.matiSisa / 80f)
                    } else 1f
                )
                val rJatuh = u * (1f - 0.25f * pr.jatuhProg)
                if (p.berkuda) {
                    // Bangkai kuda: dua lingkaran
                    // memanjang searah hadap (v5.6).
                    renderer.circle(
                        wx + cosA * (geser - 3.6f),
                        wy + sinA * (geser - 3.6f),
                        rJatuh, 9
                    )
                    renderer.circle(
                        wx + cosA * (geser + 3.6f),
                        wy + sinA * (geser + 3.6f),
                        rJatuh, 9
                    )
                } else {
                    renderer.circle(
                        wx + cosA * geser,
                        wy + sinA * geser,
                        rJatuh, 9
                    )
                }
                continue
            }
            if (p.berkuda) {
                // Sosok BERKUDA (v5.5; DISKALAKAN
                // ~0,72x di v5.6.1: bentang totalnya
                // dulu ±35px vs infantri ±20px,
                // sehingga saat peta di-zoom
                // kavaleri terlihat jauh lebih besar
                // dan tak sejajar infantri): kuda digambar
                // dari lingkaran-lingkaran (badan
                // memanjang searah hadap, leher &
                // kepala di depan, ekor di belakang),
                // penunggang berwarna kubu di atasnya;
                // animasi derap & tusukan penunggang
                // meniru infantri.
                // Gerak hidup kavaleri (v5.6): di
                // v5.5 amplitudonya kekecilan (badan
                // ±0,8px, kaki diam saat bertarung)
                // sehingga sosoknya terlihat KAKU.
                // Kini: derap bergoyang besar saat
                // bergerak; saat bertarung diam pun
                // kaki menghentak gelisah.
                val gelombangT = if (p.bertarung) {
                    sin(sim.tick * 0.55f + pr.fase * 2.3f)
                } else {
                    0f
                }
                val derap = if (p.bergerak) {
                    sin(sim.tick * 0.85f + pr.fase * 2.1f)
                } else {
                    0f
                }
                val gelisah = if (p.bertarung &&
                    !p.bergerak
                ) {
                    sin(sim.tick * 0.4f + pr.fase * 3.3f)
                } else {
                    0f
                }
                val by = wy + derap * 1.5f +
                    gelisah * 0.5f
                // Kaki: empat lingkaran kecil gelap di
                // bawah badan, berayun bergantian —
                // pasangan depan & belakang berlawanan.
                renderer.color = gelap
                val geserKaki = derap * 3.7f +
                    gelisah * 1.3f
                renderer.circle(
                    wx + cosA * 4.3f - sinA * 2.5f +
                        cosA * geserKaki,
                    by + 5.4f, 1.7f, 6
                )
                renderer.circle(
                    wx + cosA * 4.3f + sinA * 2.5f -
                        cosA * geserKaki,
                    by + 5.4f, 1.7f, 6
                )
                renderer.circle(
                    wx - cosA * 4.3f - sinA * 2.5f -
                        cosA * geserKaki * 0.8f,
                    by + 5.4f, 1.7f, 6
                )
                renderer.circle(
                    wx - cosA * 4.3f + sinA * 2.5f +
                        cosA * geserKaki * 0.8f,
                    by + 5.4f, 1.7f, 6
                )
                // Badan kuda (gelap) memanjang,
                // bergoyang depan-belakang mengikuti
                // derap (pitch): ujung depan turun
                // saat ujung belakang naik.
                val goyang = derap * 0.95f
                renderer.circle(
                    wx - cosA * 4.7f,
                    by - sinA * 4.7f + goyang,
                    5.4f, 9
                )
                renderer.circle(wx, by, 6.1f, 10)
                renderer.circle(
                    wx + cosA * 4.7f,
                    by + sinA * 4.7f - goyang,
                    5.4f, 9
                )
                // Ekor berkibar menyamping; kepala
                // mengangguk mengikuti derap dan
                // menoleh gelisah saat bertarung.
                val kibar = sin(
                    sim.tick * 0.5f + pr.fase * 2.9f
                ) * 1.4f
                renderer.circle(
                    wx - cosA * 9.0f - sinA * kibar,
                    by - sinA * 9.0f + cosA * kibar +
                        1.8f,
                    2.2f, 6
                )
                val angguk = derap * 1.15f +
                    gelisah * 0.9f
                renderer.circle(
                    wx + cosA * 9.4f,
                    by + sinA * 9.4f - 2.5f + angguk,
                    3.0f, 7
                )
                renderer.circle(
                    wx + cosA * 11.9f,
                    by + sinA * 11.9f - 1.4f + angguk * 1.2f,
                    1.9f, 6
                )
                // Penunggang: badan warna kubu +
                // kepala; mencondong mengikuti
                // gelombang tusukan (bukan cuma
                // sekejap saat percik) dan ikut
                // bergoyang saat berderap.
                val condong = max(0f, gelombangT) * 3.2f +
                    derap * 0.9f
                renderer.color = warna
                renderer.circle(
                    wx + cosA * condong,
                    by + sinA * condong - 5.8f, 3.7f, 8
                )
                if (detail >= 1) {
                    renderer.color =
                        Color.valueOf("#FFCC80")
                    renderer.circle(
                        wx + cosA * (1.8f + condong),
                        by + sinA * (1.8f + condong) - 9.7f,
                        2.4f, 7
                    )
                }
                if (percik) {
                    renderer.color =
                        Color(1f, 1f, 1f, 0.85f)
                    renderer.circle(
                        wx + cosA * u * 1.35f,
                        wy + sinA * u * 1.35f, 1.9f, 6
                    )
                }
                if (pr.kilat > 0) {
                    renderer.color =
                        Color(1f, 1f, 1f, 0.55f)
                    renderer.circle(wx, by, u * 1.0f, 10)
                }
                continue
            }
            renderer.color = warna
            renderer.circle(wx, wy, u, 10)
            if (detail >= 1) {
                renderer.color = Color.valueOf("#FFCC80")
                renderer.circle(
                    wx + cosA * u * 1.02f, wy + sinA * u * 1.02f,
                    u * 0.55f, 8
                )
            }
            if (percik) {
                renderer.color = Color(1f, 1f, 1f, 0.85f)
                renderer.circle(
                    wx + cosA * u * 1.7f,
                    wy + sinA * u * 1.7f, 2.6f, 6
                )
            }
            if (pr.kilat > 0) {
                renderer.color = Color(1f, 1f, 1f, 0.55f)
                renderer.circle(wx, wy, u * 1.25f, 10)
            }
        }
    }

    /**
     * Formasi prajurit rally (v4.3.1): sosok prajurit
     * yang sama seperti pasukan biasa (lingkaran warna
     * kubu + kepala), berbaris 10 per baris — jumlah
     * tampilnya sebanding kolam gabungan, sampai 112
     * sosok (4x lipat pasukan biasa yang maks 28).
     * Satu bendera merah berkibar di barisan belakang
     * sebagai lambang rally.
     */
    private fun gambarRally(r: SimDunia.Rally) {
        val warna = warnaKubu[r.pembentuk]!!
        // Jumlah sosok sebanding sisa kolam: barisan
        // rally yang tergerus pertempuran terlihat
        // menipis (v4.4). Kisi 12 per baris, jarak 22 —
        // sama dengan hitungan SimDunia.Rally.
        val jumlah = r.jumlahSosok()
        val cosA = cos(r.arah)
        val sinA = sin(r.arah)
        val detail = kamera.zoom < 1.5f
        val kolom = 12
        val barisTotal = r.jumlahBaris()
        for (i in 0 until jumlah) {
            val baris = i / kolom
            val kol = i % kolom
            val lx = (kol - (kolom - 1) / 2f) * 22f
            val ly = (baris - (barisTotal - 1) / 2f) * 22f
            var wx = r.x + (-sinA) * lx + cosA * ly
            var wy = r.y + cosA * lx + sinA * ly
            if (r.bergerak) {
                wy += sin(sim.tick * 0.35f + i * 1.7f) * 1.6f
            }
            // Animasi serang rally (v4.4): tiga baris
            // terdepan menusuk bergantian + percikan.
            var percik = false
            if (r.bertarungSisa > 0 &&
                baris >= barisTotal - 3
            ) {
                val gelombang =
                    sin(sim.tick * 0.55f + i * 1.31f)
                val tusuk = max(0f, gelombang) * 4.5f
                wx += cosA * tusuk
                wy += sinA * tusuk
                percik = gelombang > 0.92f
            }
            renderer.color = warna
            renderer.circle(wx, wy, 8f, 10)
            if (detail) {
                renderer.color = Color.valueOf("#FFCC80")
                renderer.circle(
                    wx + cosA * 8.2f, wy + sinA * 8.2f,
                    4.4f, 8
                )
            }
            if (percik) {
                renderer.color = Color(1f, 1f, 1f, 0.85f)
                renderer.circle(
                    wx + cosA * 13.6f, wy + sinA * 13.6f,
                    2.6f, 6
                )
            }
        }
        // Bendera di tengah barisan paling belakang.
        val lyB = -((barisTotal - 1) / 2f) * 22f - 16f
        val bx = r.x + cosA * lyB
        val by = r.y + sinA * lyB
        renderer.color = Color.valueOf("#FFFFFF")
        renderer.rect(bx - 2f, by - 48f, 4f, 48f)
        renderer.color = Color.valueOf("#FF5252")
        renderer.triangle(
            bx + 2f, by - 48f,
            bx + 2f, by - 32f,
            bx + 26f, by - 40f
        )
    }

    // ===== Gambar dunia: garis (Line) =====

    private fun gambarDuniaGaris() {
        renderer.begin(ShapeRenderer.ShapeType.Line)
        // Batas peta emas.
        renderer.color = Color.valueOf("#E8C33D")
        renderer.rect(0f, 0f, SimDunia.DUNIA, SimDunia.DUNIA)
        // Lingkaran jangkauan kerajaan yang diserang / milikmu.
        val pemainUntukCincin = sim.pemainKubu()
        for (kubu in sim.kubus) {
            val k = kubu.kerajaan
            if (k.hancur) continue
            // Cincin hijau: kerajaan sekutu pemain (v4).
            if (sim.beraliansi(pemainUntukCincin, kubu)) {
                renderer.color = Color(0.30f, 0.85f, 0.40f, 0.75f)
                renderer.circle(k.x, k.y, 122f, 40)
            }
            if (k.diserang) {
                renderer.color = Color(0.92f, 0.22f, 0.26f, 0.8f)
                renderer.circle(
                    k.x, k.y, SimDunia.JANGKAUAN_KERAJAAN, 48
                )
            } else if (kubu.pemain) {
                renderer.color = Color(1f, 1f, 1f, 0.18f)
                renderer.circle(
                    k.x, k.y, SimDunia.JANGKAUAN_KERAJAAN, 48
                )
            }
        }
        // Cincin penanda formasi rally (v4.3.1);
        // rally SEKUTU bertanda khusus (v8.7,
        // perintah pengguna): cincin HIJAU
        // GANDA yang lebih besar — mudah
        // dikenali dari jauh; rally lain
        // tetap cincin emas tunggal.
        val pemainCincin = sim.pemainKubu()
        for (r in ArrayList(sim.rallies)) {
            if (!r.meluncur) continue
            if (r.pembentuk === pemainCincin ||
                sim.beraliansi(
                    pemainCincin, r.pembentuk
                )
            ) {
                renderer.color =
                    Color(0.35f, 0.95f, 0.45f, 0.95f)
                renderer.circle(r.x, r.y, 176f, 48)
                renderer.color =
                    Color(0.35f, 0.95f, 0.45f, 0.5f)
                renderer.circle(r.x, r.y, 198f, 48)
            } else {
                renderer.color =
                    Color(0.91f, 0.76f, 0.24f, 0.8f)
                renderer.circle(r.x, r.y, 158f, 44)
            }
        }
        // Cincin pasukan pemain + garis perintah seret.
        val pemain = sim.pemainKubu()
        for (pp in pemain.semuaPasukan()) {
            if (pp.musnah) continue
            renderer.color = Color(1f, 1f, 1f, 0.65f)
            renderer.circle(pp.x, pp.y, 94f, 36)
        }
        val diseret = pasukanDiseret
        if (modeSentuh == 1 && diseret != null &&
            !diseret.musnah
        ) {
            renderer.color = Color.valueOf("#FFC93D")
            renderer.line(
                diseret.x, diseret.y, seretDuniaX, seretDuniaY
            )
            renderer.circle(seretDuniaX, seretDuniaY, 12f, 16)
        }
        // Tombak baris depan (detail dekat saja).
        // Kavaleri IKUT digambar sejak v5.6: tombak
        // penunggang lebih panjang & lebih tinggi.
        if (kamera.zoom < 0.95f) {
            renderer.color = Color.valueOf("#D7CCC8")
            val semua = mutableListOf<SimDunia.PasukanLapangan>()
            for (kubu in sim.kubus) {
                semua.addAll(kubu.semuaPasukan())
            }
            for (p in semua) {
                val cosA = cos(p.arah)
                val sinA = sin(p.arah)
                for (pr in p.prajurit) {
                    if (pr.keadaan != SimDunia.HIDUP) continue
                    val wx = p.x + (-sinA) * pr.ox + cosA * pr.oy
                    val wy = p.y + cosA * pr.ox + sinA * pr.oy
                    if (p.berkuda) {
                        renderer.line(
                            wx + cosA * 5.8f - sinA * 3.6f,
                            wy + sinA * 5.8f + cosA * 3.6f - 6.5f,
                            wx + cosA * 22.5f - sinA * 3.6f,
                            wy + sinA * 22.5f + cosA * 3.6f - 6.5f
                        )
                    } else {
                        renderer.line(
                            wx + cosA * 6f - sinA * 5f,
                            wy + sinA * 6f + cosA * 5f,
                            wx + cosA * 21f - sinA * 5f,
                            wy + sinA * 21f + cosA * 5f
                        )
                    }
                }
            }
        }
        // Jejak proyektil.
        for (pr in sim.proyektils) {
            val t = pr.umur / 10f
            val x = pr.x1 + (pr.x2 - pr.x1) * t
            val y = pr.y1 + (pr.y2 - pr.y1) * t -
                sin(t * Math.PI.toFloat()) * 46f
            renderer.color = if (pr.dariKerajaan) {
                Color.valueOf("#FFC93D")
            } else {
                Color.valueOf("#FF8A65")
            }
            renderer.line(x, y, x - (pr.x2 - pr.x1) * 0.03f, y + 5f)
        }
        renderer.end()
    }

    // ===== Minimap (ruang layar) =====

    private fun gambarMinimap() {
        val lebar = Gdx.graphics.width.toFloat()
        val tinggi = Gdx.graphics.height.toFloat()
        val ukuran = min(lebar * 0.36f, 300f)
        val kiri = lebar - ukuran - 12f
        // Tepi kanan-tengah: bebas dari HUD atas & bilah bawah.
        val atas = (tinggi - ukuran) / 2f
        val skala = ukuran / SimDunia.DUNIA
        renderer.projectionMatrix = kameraLayar.combined
        renderer.begin(ShapeRenderer.ShapeType.Filled)
        renderer.color = Color(0.04f, 0.09f, 0.2f, 0.82f)
        renderer.rect(kiri, atas, ukuran, ukuran)
        for (kubu in sim.kubus) {
            val k = kubu.kerajaan
            renderer.color = if (k.hancur) {
                Color.valueOf("#616161")
            } else {
                warnaKubu[kubu]
            }
            renderer.rect(
                kiri + k.x * skala - 4f, atas + k.y * skala - 4f,
                8f, 8f
            )
            for (p in kubu.semuaPasukan()) {
                if (p.musnah) continue
                renderer.circle(
                    kiri + p.x * skala, atas + p.y * skala,
                    if (kubu.pemain) 6f else 4.5f, 10
                )
            }
        }
        renderer.end()
        renderer.begin(ShapeRenderer.ShapeType.Line)
        renderer.color = Color.valueOf("#8C6D1F")
        renderer.rect(kiri, atas, ukuran, ukuran)
        val setengahW = kamera.viewportWidth * kamera.zoom / 2f
        val setengahH = kamera.viewportHeight * kamera.zoom / 2f
        renderer.color = Color(1f, 1f, 1f, 0.6f)
        renderer.rect(
            kiri + max(0f, kamera.position.x - setengahW) * skala,
            atas + max(0f, kamera.position.y - setengahH) * skala,
            min(SimDunia.DUNIA, setengahW * 2f) * skala,
            min(SimDunia.DUNIA, setengahH * 2f) * skala
        )
        renderer.end()
    }

    // ===== Sentuhan =====

    private inner class ProsesorSentuh : InputAdapter() {

        // Penanda ketukan (untuk menu kerajaan, v4).
        private var turunX: Int = 0
        private var turunY: Int = 0
        private var turunWaktu: Long = 0L

        override fun touchDown(
            screenX: Int,
            screenY: Int,
            pointer: Int,
            button: Int
        ): Boolean {
            if (pointer == 0) {
                turunX = screenX
                turunY = screenY
                turunWaktu = System.currentTimeMillis()
                tahanTurunX = screenX
                tahanTurunY = screenY
                tahanTurunWaktu = turunWaktu
                tahanSudah = false
                val dunia = keDunia(screenX.toFloat(), screenY.toFloat())
                val pp = sim.pemainKubu().semuaPasukan()
                    .filter { !it.musnah }
                    .minByOrNull {
                        hypot(dunia.x - it.x, dunia.y - it.y)
                    }
                    ?.takeIf {
                        hypot(dunia.x - it.x, dunia.y - it.y) <
                            150f
                    }
                if (pp != null) {
                    modeSentuh = 1
                    pasukanDiseret = pp
                    seretDuniaX = dunia.x
                    seretDuniaY = dunia.y
                } else {
                    modeSentuh = 2
                    panTerakhirX = screenX.toFloat()
                    panTerakhirY = screenY.toFloat()
                }
            } else if (pointer == 1) {
                modeSentuh = 3
                cubitJarakAwal = jarakJari()
                cubitZoomAwal = kamera.zoom
            }
            return true
        }

        override fun touchDragged(
            screenX: Int,
            screenY: Int,
            pointer: Int
        ): Boolean {
            when (modeSentuh) {
                1 -> {
                    if (pointer == 0) {
                        val dunia = keDunia(
                            screenX.toFloat(), screenY.toFloat()
                        )
                        seretDuniaX =
                            dunia.x.coerceIn(90f, SimDunia.DUNIA - 90f)
                        seretDuniaY =
                            dunia.y.coerceIn(90f, SimDunia.DUNIA - 90f)
                    }
                }
                2 -> {
                    if (pointer == 0) {
                        kamera.position.x -=
                            (screenX - panTerakhirX) * kamera.zoom
                        kamera.position.y -=
                            (screenY - panTerakhirY) * kamera.zoom
                        panTerakhirX = screenX.toFloat()
                        panTerakhirY = screenY.toFloat()
                        batasiKamera()
                    }
                }
                3 -> {
                    val jarakBaru = jarakJari()
                    if (cubitJarakAwal > 1f && jarakBaru > 1f) {
                        kamera.zoom = (cubitZoomAwal *
                            cubitJarakAwal / jarakBaru)
                            .coerceIn(0.32f, 2.4f)
                        batasiKamera()
                    }
                }
            }
            return true
        }

        override fun touchUp(
            screenX: Int,
            screenY: Int,
            pointer: Int,
            button: Int
        ): Boolean {
            // Ketukan singkat tanpa seret di mode geser
            // peta = ketuk: buka menu kerajaan yang kena.
            if (pointer == 0 && modeSentuh == 2 &&
                System.currentTimeMillis() - turunWaktu < 350L &&
                hypot(
                    (screenX - turunX).toFloat(),
                    (screenY - turunY).toFloat()
                ) < 30f
            ) {
                val dunia = keDunia(
                    screenX.toFloat(), screenY.toFloat()
                )
                val kena = sim.kubus
                    .filter { !it.kerajaan.hancur }
                    .minByOrNull {
                        hypot(
                            it.kerajaan.x - dunia.x,
                            it.kerajaan.y - dunia.y
                        )
                    }
                    ?.takeIf {
                        hypot(
                            it.kerajaan.x - dunia.x,
                            it.kerajaan.y - dunia.y
                        ) < 160f
                    }
                if (kena != null) {
                    onKetukKerajaan?.invoke(kena.indeks)
                } else {
                    // Tak kena kerajaan: coba pasukan
                    // lapangan (menu pasukan, v4.3).
                    val kenaPasukan = sim.kubus
                        .flatMap { kb ->
                            kb.semuaPasukan().map { kb to it }
                        }
                        .filter { !it.second.musnah }
                        .minByOrNull { (_, ps) ->
                            hypot(
                                ps.x - dunia.x,
                                ps.y - dunia.y
                            )
                        }
                        ?.takeIf { (_, ps) ->
                            hypot(
                                ps.x - dunia.x,
                                ps.y - dunia.y
                            ) < 130f
                        }
                    if (kenaPasukan != null) {
                        onKetukPasukan?.invoke(
                            kenaPasukan.first.indeks,
                            kenaPasukan.second.berkuda
                        )
                    } else if (hypot(
                            sim.holyX - dunia.x,
                            sim.holyY - dunia.y
                        ) < 180f
                    ) {
                        // Ketukan pada Holy (v7.0).
                        onKetukHoly?.invoke()
                    } else if (kenaBarbar(dunia) != null) {
                        // Ketukan pada BARBAR (v7.2).
                        onKetukBarbar?.invoke(
                            kenaBarbar(dunia)!!
                        )
                    } else {
                        // Terakhir: tambang (v4.8).
                        val kenaTambang = sim.tambangs
                            .withIndex()
                            .minByOrNull { (_, t) ->
                                hypot(
                                    t.x - dunia.x,
                                    t.y - dunia.y
                                )
                            }
                            ?.takeIf { (_, t) ->
                                hypot(
                                    t.x - dunia.x,
                                    t.y - dunia.y
                                ) < 140f
                            }
                        if (kenaTambang != null) {
                            onKetukTambang?.invoke(
                                kenaTambang.index
                            )
                        }
                    }
                }
            }
            if (modeSentuh == 1 && pointer == 0) {
                val pd = pasukanDiseret
                if (pd != null) {
                    sim.perintahGerakPasukan(
                        pd, seretDuniaX, seretDuniaY
                    )
                } else {
                    sim.perintahGerakPemain(
                        seretDuniaX, seretDuniaY
                    )
                }
                pasukanDiseret = null
                modeSentuh = 0
            } else if (modeSentuh == 3 && pointer <= 1) {
                val sisa = if (pointer == 0) 1 else 0
                if (Gdx.input.isTouched(sisa)) {
                    modeSentuh = 2
                    panTerakhirX = Gdx.input.getX(sisa).toFloat()
                    panTerakhirY = Gdx.input.getY(sisa).toFloat()
                } else {
                    modeSentuh = 0
                }
            } else if (pointer == 0) {
                modeSentuh = 0
            }
            return true
        }
    }

    /** Indeks gerombolan barbar yang diketuk
     *  di titik dunia ini, atau null (v7.2). */
    private fun kenaBarbar(dunia: Vector3): Int? {
        var hasil: Int? = null
        var jarakTerbaik = 150f
        sim.barbarans.forEachIndexed { i, b ->
            if (b.musnah) return@forEachIndexed
            val d = hypot(b.x - dunia.x, b.y - dunia.y)
            if (d < jarakTerbaik) {
                jarakTerbaik = d
                hasil = i
            }
        }
        return hasil
    }

    private fun keDunia(layarX: Float, layarY: Float): Vector3 {
        val v = Vector3(layarX, layarY, 0f)
        kamera.unproject(v)
        return v
    }

    private fun jarakJari(): Float = hypot(
        (Gdx.input.getX(0) - Gdx.input.getX(1)).toFloat(),
        (Gdx.input.getY(0) - Gdx.input.getY(1)).toFloat()
    )

    private fun batasiKamera() {
        val setengahW = kamera.viewportWidth * kamera.zoom / 2f
        val setengahH = kamera.viewportHeight * kamera.zoom / 2f
        kamera.position.x =
            if (setengahW >= SimDunia.DUNIA / 2f) SimDunia.DUNIA / 2f
            else kamera.position.x.coerceIn(
                setengahW - 250f, SimDunia.DUNIA - setengahW + 250f
            )
        kamera.position.y =
            if (setengahH >= SimDunia.DUNIA / 2f) SimDunia.DUNIA / 2f
            else kamera.position.y.coerceIn(
                setengahH - 250f, SimDunia.DUNIA - setengahH + 250f
            )
    }
}
