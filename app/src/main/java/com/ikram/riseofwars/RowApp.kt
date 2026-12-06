package com.ikram.riseofwars

import android.app.Application
import android.content.Context

/**
 * ROW APP — penangkap crash global (diagnostik FC).
 *
 * Android hanya menampilkan "keeps stopping" tanpa
 * alasan. Kelas ini memasang penangkap pengecualian
 * global: setiap crash Java/Kotlin — di menu, di layar
 * pertempuran, di benang mana pun — jejaknya DISIMPAN
 * ke SharedPreferences sebelum proses mati, lalu menu
 * utama menampilkannya sebagai dialog yang bisa difoto
 * pada pembukaan berikutnya.
 *
 * Bila aplikasi tetap mati TANPA jejak tersimpan, itu
 * sendiri petunjuk: crash-nya natif (di dalam .so),
 * bukan pengecualian Java.
 */
class RowApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val sebelumnya = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { benang, error ->
            try {
                getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(
                        KUNCI_TRACE,
                        "Thread: ${benang.name}\n" +
                            error.stackTraceToString()
                    )
                    .putLong(
                        KUNCI_KAPAN, System.currentTimeMillis()
                    )
                    .commit()
            } catch (_: Throwable) {
                // Penyimpanan tak boleh menghalangi kematian
                // proses yang memang sudah tak tertolong.
            }
            sebelumnya?.uncaughtException(benang, error)
        }
    }

    companion object {
        private const val PREFS = "crashlog"
        private const val KUNCI_TRACE = "trace"
        private const val KUNCI_KAPAN = "kapan"

        fun ambilTrace(ctx: Context): String? =
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KUNCI_TRACE, null)

        fun hapusTrace(ctx: Context) {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(KUNCI_TRACE).remove(KUNCI_KAPAN)
                .apply()
        }
    }
}
