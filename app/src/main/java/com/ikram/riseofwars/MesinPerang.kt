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
    const val LAJU_KORBAN = 0.0058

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

    // ===== Kerajaan (v2): pengepungan & pertahanan =====

    /** Laju kerusakan HP bangunan kerajaan per tik damage. */
    const val LAJU_HP_KERAJAAN = 0.0034

    /**
     * Kekuatan tembak bawaan kerajaan (menara + senjata)
     * dinyatakan sebagai kolam pasukan yang setara — jadi
     * kerajaan KOSONG pun masih bisa menembak, hanya lemah.
     */
    const val SENJATA_KERAJAAN_SETARA = 15_000L

    /**
     * Kolam pertahanan efektif kerajaan: pasukan garnisun
     * di dalamnya + senjata bawaan. Inilah mengapa kerajaan
     * yang ramai pasukan jauh lebih kuat — persis RoK.
     */
    fun poolPertahanan(garnisun: Long): Long =
        garnisun + SENJATA_KERAJAAN_SETARA

    /**
     * Kerusakan HP bangunan dari satu penyerang per tik
     * damage. Kerajaan TANPA garnisun menerima 3× lipat —
     * bangunan tak berpenjaga runtuh jauh lebih cepat.
     */
    fun damageHpKerajaan(
        kolamPenyerang: Long,
        multAkhir: Float,
        garnisunKosong: Boolean,
        acak: Double
    ): Long {
        if (kolamPenyerang <= 0L) return 0L
        val kali = if (garnisunKosong) 3.0 else 1.0
        val mentah = kolamPenyerang * LAJU_HP_KERAJAAN *
            multAkhir * acak * kali
        return mentah.toLong().coerceAtLeast(0L)
    }

    // ===== Ekonomi (v3): emas, jarahan, latihan =====

    /** Emas awal setiap kubu. */
    const val EMAS_AWAL = 25_000L

    /**
     * Pendapatan pasif kerajaan per tik damage (pajak &
     * tambang) — sumber daya harus punya sumber, kalau
     * tidak ekonomi mati setelah jarahan pertama.
     */
    const val EMAS_PER_TICK = 30L

    /** Persen kerusakan ke kerajaan yang jadi jarahan. */
    const val PERSEN_JARAHAN = 10L

    /** Biaya melatih satu prajurit: 1 emas. */
    const val BIAYA_LATIH_PER_PRAJURIT = 1L

    /** Biaya LATIH INSTAN per prajurit (v4.6): 3×
     *  latihan biasa — langsung jadi tanpa antre. */
    const val BIAYA_LATIH_INSTAN_PER_PRAJURIT = 3L

    /** Biaya melatih satu prajurit BERKUDA (v5.5):
     *  2 emas — kuda & perawatannya lebih mahal dari
     *  infantri, imbalannya kecepatan 1,6× di peta. */
    const val BIAYA_LATIH_KUDA_PER_PRAJURIT = 2L

    /** Biaya latih instan berkuda: 3× biaya biasanya. */
    const val BIAYA_LATIH_INSTAN_KUDA_PER_PRAJURIT = 6L

    /**
     * Satu UNIT latihan = 100 prajurit (seperti 1 lot =
     * 100 lembar di StockNext). Aturan pengguna: 1 unit
     * selesai dalam 2 detik, tinggal dikalikan — jadi
     * 100 prajurit / 2 detik = 50 prajurit per detik.
     */
    const val UNIT_LATIH = 100L
    const val DETIK_PER_UNIT = 2f

    /** Prajurit selesai per tik sim (33 ms). */
    const val LATIH_PER_TICK = 1.6667f

    /** Emas yang mengalir ke penyerang dari satu sumber
     *  kerusakan ke kerajaan (garnisun + HP bangunan). */
    fun jarahan(damageKeKerajaan: Long): Long =
        if (damageKeKerajaan <= 0L) 0L
        else damageKeKerajaan * PERSEN_JARAHAN / 100L

    private val format =
        NumberFormat.getIntegerInstance(Locale("in", "ID"))

    /** 160000 → "160.000" (gaya angka RoK). */
    fun formatAngka(n: Long): String = format.format(n)
}
