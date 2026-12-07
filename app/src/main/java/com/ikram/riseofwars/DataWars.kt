package com.ikram.riseofwars

import android.content.Context

/**
 * DATA RISE OF WARS — riwayat pemain (tersimpan di
 * SharedPreferences "riseofwars") dan daftar pasukan AI:
 * sembilan pasukan bebas yang semuanya saling serang di
 * peta, tak ada yang berteman dengan siapa pun.
 */
object DataWars {

    private const val PREF = "riseofwars"

    var totalMain: Int = 0
    var totalMenang: Int = 0

    /** Peringkat terbaik yang pernah diraih (1 = juara). */
    var peringkatTerbaik: Int = 0

    /** Kemenangan tercepat (detik), 0 = belum pernah menang. */
    var menangTercepat: Int = 0

    /** Nama + warna (hex) sembilan pasukan AI. */
    val pasukanAI: List<Pair<String, String>> = listOf(
        "Legiun Garuda" to "#FF7043",
        "Batalyon Banteng" to "#EF5350",
        "Kavaleri Elang" to "#AB47BC",
        "Pasukan Macan" to "#FFA726",
        "Legiun Serigala" to "#8D6E63",
        "Pasukan Petir" to "#FDD835",
        "Batalyon Rajawali" to "#EC407A",
        "Pasukan Naga" to "#66BB6A",
        "Legiun Badai" to "#26A69A",
        "Kavaleri Baja" to "#90A4AE",
        "Legiun Bayangan" to "#5E35B1",
        "Pasukan Belantara" to "#33691E",
        "Pasukan Topan" to "#AD1457",
        "Legiun Keris" to "#00838F",
        "Pasukan Wesi" to "#4E342E"
    )

    const val WARNA_PEMAIN = "#42A5F5"

    /** Catat satu pertempuran selesai; peringkat 1 = menang. */
    fun catatHasil(menang: Boolean, peringkat: Int, detik: Int) {
        totalMain++
        if (menang) {
            totalMenang++
            if (menangTercepat == 0 || detik < menangTercepat) {
                menangTercepat = detik
            }
        }
        if (peringkatTerbaik == 0 || peringkat < peringkatTerbaik) {
            peringkatTerbaik = peringkat
        }
    }

    fun muat(c: Context) {
        val p = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        totalMain = p.getInt("totalMain", 0)
        totalMenang = p.getInt("totalMenang", 0)
        peringkatTerbaik = p.getInt("peringkatTerbaik", 0)
        menangTercepat = p.getInt("menangTercepat", 0)
    }

    fun simpan(c: Context) {
        val e = c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
        e.putInt("totalMain", totalMain)
        e.putInt("totalMenang", totalMenang)
        e.putInt("peringkatTerbaik", peringkatTerbaik)
        e.putInt("menangTercepat", menangTercepat)
        e.apply()
    }
}
