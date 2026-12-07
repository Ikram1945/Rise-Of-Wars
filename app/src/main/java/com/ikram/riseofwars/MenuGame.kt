package com.ikram.riseofwars

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import kotlin.math.cos
import kotlin.math.sin

/**
 * LATAR MENU UTAMA ala dalam-game (v5.2, perintah
 * pengguna: menu utama jangan layout Android polos —
 * tampilkan seperti di dalam game). Sebuah
 * pertempuran DEMO bot-vs-bot (semua kubu digerakkan
 * AI) berjalan hidup di belakang panel menu:
 * kastil, formasi pasukan, dan tambang digambar
 * dengan bahasa visual yang sama seperti RowGame.
 * MenuGame tidak menerima sentuhan — tombol &
 * teksnya overlay Android di MainActivity.
 */
class MenuGame : ApplicationAdapter() {

    private lateinit var renderer: ShapeRenderer
    private lateinit var kamera: OrthographicCamera
    private var sim = SimDunia()
    private var akum = 0f
    private var waktu = 0f
    private val warnaKubu = mutableMapOf<SimDunia.Kubu, Color>()

    override fun create() {
        renderer = ShapeRenderer()
        kamera = OrthographicCamera()
        sim.aiUntukPemain = true
        sim.onSelesai = { _, _ ->
            // Demo selesai: mulai dunia demo baru.
            sim = SimDunia()
            sim.aiUntukPemain = true
            warnaKubu.clear()
        }
    }

    override fun resize(width: Int, height: Int) {
        kamera.setToOrtho(true, width.toFloat(), height.toFloat())
        kamera.zoom = 1.15f
    }

    override fun render() {
        val delta = minOf(Gdx.graphics.deltaTime, 0.1f)
        waktu += delta
        akum += delta
        val langkahDetik = 1f / 30.3f
        var n = 0
        while (akum >= langkahDetik && n < 4) {
            sim.langkah()
            akum -= langkahDetik
            n++
        }
        // Kamera menyapu perlahan mengelilingi pusat
        // peta — menu terasa hidup tanpa input.
        val tengah = SimDunia.DUNIA / 2f
        kamera.position.set(
            tengah + cos(waktu * 0.05f) * 700f,
            tengah + sin(waktu * 0.037f) * 700f,
            0f
        )
        kamera.update()
        Gdx.gl.glClearColor(0.07f, 0.13f, 0.10f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        renderer.projectionMatrix = kamera.combined
        gambar()
    }

    private fun warna(kubu: SimDunia.Kubu): Color =
        warnaKubu.getOrPut(kubu) { Color.valueOf(kubu.warnaHex) }

    private fun terlihat(x: Float, y: Float): Boolean {
        val setengahLebar = kamera.viewportWidth * kamera.zoom / 2f + 220f
        val setengahTinggi = kamera.viewportHeight * kamera.zoom / 2f + 220f
        return x > kamera.position.x - setengahLebar &&
            x < kamera.position.x + setengahLebar &&
            y > kamera.position.y - setengahTinggi &&
            y < kamera.position.y + setengahTinggi
    }

    private fun gambar() {
        renderer.begin(ShapeRenderer.ShapeType.Filled)
        // Tanah + petak-petak tanah (sama seperti game).
        renderer.color = Color.valueOf("#1E3D2F")
        renderer.rect(0f, 0f, SimDunia.DUNIA, SimDunia.DUNIA)
        renderer.color = Color.valueOf("#24493A")
        val langkahPetak = 260f
        var gx = 0f
        while (gx < SimDunia.DUNIA) {
            var gy = 0f
            while (gy < SimDunia.DUNIA) {
                if (((gx + gy) / langkahPetak).toInt() % 2 == 0 &&
                    terlihat(gx + 130f, gy + 130f)
                ) {
                    renderer.rect(gx, gy, langkahPetak, langkahPetak)
                }
                gy += langkahPetak
            }
            gx += langkahPetak
        }
        // Tambang: berlian emas/perak/perunggu.
        for (t in sim.tambangs) {
            if (!terlihat(t.x, t.y)) continue
            renderer.color = when {
                t.laju >= 0.20f -> Color.valueOf("#FFD54F")
                t.laju >= 0.10f -> Color.valueOf("#CFD8DC")
                else -> Color.valueOf("#BCAAA4")
            }
            renderer.triangle(
                t.x, t.y - 26f, t.x + 20f, t.y,
                t.x, t.y + 26f
            )
            renderer.triangle(
                t.x, t.y - 26f, t.x - 20f, t.y,
                t.x, t.y + 26f
            )
        }
        // Kerajaan (bahasa visual sama seperti RowGame).
        for (kubu in sim.kubus) {
            val k = kubu.kerajaan
            if (!terlihat(k.x, k.y)) continue
            if (k.hancur) {
                renderer.color = Color.valueOf("#4A4A4A")
                renderer.circle(k.x, k.y, 96f, 20)
                continue
            }
            renderer.color = Color.valueOf("#37474F")
            renderer.circle(k.x, k.y, 104f, 24)
            renderer.color = Color.valueOf("#8D9DB6")
            renderer.rect(k.x - 80f, k.y - 60f, 160f, 120f)
            renderer.color = Color.valueOf("#2E4A38")
            renderer.rect(k.x - 60f, k.y - 42f, 120f, 84f)
            renderer.color = Color.valueOf("#B0BEC5")
            for ((mx, my) in listOf(
                -80f to -60f, 80f to -60f,
                -80f to 60f, 80f to 60f
            )) {
                renderer.circle(k.x + mx, k.y + my, 18f, 12)
            }
            renderer.color = Color.valueOf("#90A4AE")
            renderer.rect(k.x - 27f, k.y - 27f, 54f, 54f)
            renderer.color = warna(kubu)
            renderer.triangle(
                k.x - 36f, k.y - 24f,
                k.x + 36f, k.y - 24f,
                k.x, k.y - 58f
            )
            // Bilah HP di atas kastil.
            val fraksi = k.hp.toFloat() /
                SimDunia.HP_KERAJAAN.toFloat()
            renderer.color = Color.valueOf("#263238")
            renderer.rect(k.x - 70f, k.y - 108f, 140f, 10f)
            renderer.color = Color.valueOf("#69F0AE")
            renderer.rect(
                k.x - 70f, k.y - 108f, 140f * fraksi, 10f
            )
        }
        // Pasukan lapangan: formasi prajurit.
        for (kubu in sim.kubus) {
            val p = kubu.pasukan ?: continue
            if (p.musnah || !terlihat(p.x, p.y)) continue
            val warna = warna(kubu)
            val cosA = cos(p.arah)
            val sinA = sin(p.arah)
            for (pr in p.prajurit) {
                if (pr.keadaan != SimDunia.HIDUP) continue
                val wx = p.x + (-sinA) * pr.ox + cosA * pr.oy
                val wy = p.y + cosA * pr.ox + sinA * pr.oy
                renderer.color = warna
                renderer.circle(wx, wy, 8f, 10)
                renderer.color = Color.valueOf("#FFCC80")
                renderer.circle(
                    wx + cosA * 8.2f, wy + sinA * 8.2f,
                    4.4f, 8
                )
            }
        }
        // Rombongan tambang & konvoi: titik bergerak.
        for (pt in sim.pasukanTambangs) {
            if (!terlihat(pt.x, pt.y)) continue
            renderer.color = warna(pt.pemilik)
            renderer.circle(pt.x, pt.y, 10f, 10)
        }
        for (kv in sim.konvois) {
            if (!terlihat(kv.x, kv.y)) continue
            renderer.color = warna(kv.dari)
            renderer.circle(kv.x, kv.y, 9f, 10)
        }
        renderer.end()
    }

    override fun dispose() {
        renderer.dispose()
    }
}
