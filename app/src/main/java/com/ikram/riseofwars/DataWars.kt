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

    /** Profil persisten pemain (v5.1): koin & pasukan
     *  yang IKUT terus dari permainan ke permainan —
     *  menang atau kalah, jumlah terakhirlah yang
     *  tampil di menu utama dan menjadi modal awal
     *  permainan berikutnya. */
    var koinProfil: Long = 0L
    var pasukanProfil: Long = 0L
    var profilAda: Boolean = false

    /** Keadaan pertempuran yang belum selesai (teks
     *  serialisasi SimDunia) untuk MUAT ULANG. */
    var keadaanTersimpan: String? = null

    fun adaKeadaan(): Boolean = keadaanTersimpan != null

    /** Nama + warna (hex) pasukan AI (49 sejak
     *  v5.8: peta besar berisi 50 kerajaan). */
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
        "Pasukan Wesi" to "#4E342E",
        "Legiun Singa" to "#FF8A65",
        "Batalyon Kobra" to "#7CB342",
        "Pasukan Komodo" to "#827717",
        "Kavaleri Hitam" to "#37474F",
        "Legiun Matahari" to "#FFB300",
        "Pasukan Bulan" to "#5C6BC0",
        "Batalyon Bintang" to "#3949AB",
        "Pasukan Ombak" to "#039BE5",
        "Legiun Api" to "#D84315",
        "Batalyon Es" to "#4DD0E1",
        "Pasukan Gurun" to "#A1887F",
        "Kavaleri Angin" to "#26C6DA",
        "Legiun Hutan" to "#2E7D32",
        "Pasukan Rawa" to "#558B2F",
        "Batalyon Danau" to "#00897B",
        "Pasukan Gunung" to "#6D4C41",
        "Legiun Langit" to "#29B6F6",
        "Batalyon Samudra" to "#0277BD",
        "Pasukan Pasir" to "#BCAAA4",
        "Kavaleri Kilat" to "#FFEE58",
        "Legiun Besi" to "#78909C",
        "Pasukan Emas" to "#FFD54F",
        "Batalyon Perak" to "#B0BEC5",
        "Pasukan Kristal" to "#80DEEA",
        "Legiun Zamrud" to "#43A047",
        "Batalyon Ruby" to "#C62828",
        "Pasukan Safir" to "#1565C0",
        "Kavaleri Topas" to "#FFA000",
        "Legiun Opal" to "#7E57C2",
        "Pasukan Meteor" to "#F4511E",
        "Batalyon Komet" to "#8E24AA",
        "Pasukan Aurora" to "#00ACC1",
        "Legiun Senja" to "#FB8C00",
        "Batalyon Fajar" to "#FFCA28"
    )

    /** Nama + warna TAMBAHAN (v8.0): peta kini
     *  berisi 100 kerajaan, jadi 50 nama lagi
     *  dibangkitkan dari kombinasi awalan-akhiran
     *  (deterministik, tanpa mengulang 49 nama
     *  utama di atas). */
    val pasukanAITambahan: List<Pair<String, String>>
        get() {
            val awalan = listOf(
                "Legiun", "Batalyon", "Kavaleri",
                "Pasukan", "Resimen"
            )
            val akhiran = listOf(
                "Cakra", "Waja", "Segara", "Arum",
                "Brama", "Tirta", "Gala", "Rimba",
                "Sutra", "Mega"
            )
            val warna = listOf(
                "#FF8A65", "#BA68C8", "#4DB6AC",
                "#AED581", "#FFD54F", "#90CAF9",
                "#F48FB1", "#BCAAA4", "#80CBC4",
                "#CE93D8"
            )
            val utama = pasukanAI.map { it.first }.toSet()
            val hasil = mutableListOf<Pair<String, String>>()
            var w = 0
            for (a in awalan) {
                for (b in akhiran) {
                    val nama = "$a $b"
                    if (nama in utama) continue
                    hasil.add(nama to warna[w % warna.size])
                    w++
                }
            }
            return hasil
        }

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
        koinProfil = p.getLong("koinProfil", 0L)
        pasukanProfil = p.getLong("pasukanProfil", 0L)
        profilAda = p.getBoolean("profilAda", false)
        keadaanTersimpan = p.getString("keadaan", null)
    }

    fun simpan(c: Context) {
        val e = c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
        e.putInt("totalMain", totalMain)
        e.putInt("totalMenang", totalMenang)
        e.putInt("peringkatTerbaik", peringkatTerbaik)
        e.putInt("menangTercepat", menangTercepat)
        e.putLong("koinProfil", koinProfil)
        e.putLong("pasukanProfil", pasukanProfil)
        e.putBoolean("profilAda", profilAda)
        if (keadaanTersimpan != null) {
            e.putString("keadaan", keadaanTersimpan)
        } else {
            e.remove("keadaan")
        }
        e.apply()
    }
}
