package com.ikram.riseofwars

import java.text.NumberFormat
import java.util.Locale

/**
 * MESIN PERANG — matematika murni pertempuran Rise Of Wars
 * (tanpa Android, supaya bisa diuji di rig JVM).
 *
 * Prinsip yang sama dengan game strategi sungguhan dan
 * dengan Perang Pasukan di Miger: yang disimulasikan
 * adalah KOLAM angka tiap pasukan (ratusan ribu), yang
 * digambar hanya perwakilan prajuritnya. Kerusakan antar
 * pasukan dihitung per tik dari kolam penyerang; pasukan
 * yang bertarung melawan banyak pihak membagi serangannya
 * ke semua lawannya, tapi menerima dari semuanya —
 * dikeroyok itu mahal, dan itu disengaja.
 */
object MesinPerang {

    /** Prajurit gambar terbanyak yang mewakili satu pasukan. */
    const val MAKS_PRAJURIT_TAMPIL = 28

    /** Laju dasar korban: fraksi kolam penyerang per tik damage. */
    const val LAJU_KORBAN = 0.0042

    /**
     * Korban yang ditimbulkan SATU penyerang ke SATU lawan
     * dalam satu tik damage. [acak] diharapkan 0,75..1,25.
     * Serangan dibagi rata ke [jumlahLawan] pihak yang
     * sedang dihadapi penyerang.
     */
    fun korban(
        kolamPenyerang: Long,
        multMomentum: Float,
        multAkhir: Float,
        jumlahLawan: Int,
        acak: Double
    ): Long {
        if (kolamPenyerang <= 0L || jumlahLawan <= 0) return 0L
        val mentah = kolamPenyerang * LAJU_KORBAN * multAkhir *
            multMomentum * acak / jumlahLawan
        return mentah.toLong().coerceAtLeast(0L)
    }

    /**
     * Berapa prajurit gambar yang masih berdiri untuk
     * kolam saat ini — sebanding dengan sisa kolam,
     * minimal 1 selama kolam belum habis.
     */
    fun targetHidup(kolam: Long, kolamAwal: Long): Int {
        if (kolam <= 0L || kolamAwal <= 0L) return 0
        val n = MAKS_PRAJURIT_TAMPIL * kolam.toDouble() / kolamAwal
        return maxOf(1, kotlin.math.ceil(n).toInt())
            .coerceAtMost(MAKS_PRAJURIT_TAMPIL)
    }

    /**
     * Sebuah pasukan KABUR (rout) bila kolamnya runtuh di
     * bawah 10% kekuatan awal DAN jauh tertinggal dari
     * lawan terkuat yang sedang menghadapinya.
     */
    fun harusKabur(
        kolam: Long,
        kolamAwal: Long,
        lawanTerkuat: Long
    ): Boolean {
        if (kolam <= 0L || kolamAwal <= 0L) return false
        return kolam <= kolamAwal * 0.10 &&
            kolam < lawanTerkuat * 0.40
    }

    private val format =
        NumberFormat.getIntegerInstance(Locale("in", "ID"))

    /** 160000 → "160.000" (gaya angka RoK). */
    fun formatAngka(n: Long): String = format.format(n)
}
