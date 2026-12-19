package com.redmcid.musicplayer.data

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Log di file privat aplikasi. Sesi sekarang dan sesi sebelumnya disimpan terpisah,
// jadi baris awal tidak hilang seperti di Logcat sistem yang berbatas.
object AppLog {
    private const val CURRENT = "debug.log"
    private const val PREVIOUS = "debug_prev.log"
    private const val MAX_BYTES = 300_000L

    @Volatile var enabled: Boolean = true
    private var folder: File? = null
    private val format = SimpleDateFormat("MM-dd HH:mm:ss", Locale.ROOT)

    fun init(context: Context) {
        if (folder == null) folder = context.filesDir
    }

    // Dipanggil saat service dibuat: sesi lama digeser ke debug_prev.log
    fun startSession() {
        val dir = folder ?: return
        synchronized(this) {
            val cur = File(dir, CURRENT)
            if (cur.exists()) {
                File(dir, PREVIOUS).delete()
                cur.renameTo(File(dir, PREVIOUS))
            }
        }
        d("AppLog", "=== sesi baru ===")
    }

    fun d(tag: String, message: String) {
        Log.d(tag, message)
        write("D", tag, message)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, message, throwable)
        val detail = throwable?.let {
            " :: ${it.javaClass.simpleName}: ${it.message}" +
                it.stackTrace.take(4).joinToString("") { f ->
                    "\n    at ${f.className}.${f.methodName}:${f.lineNumber}"
                }
        } ?: ""
        write("E", tag, message + detail)
    }

    private fun write(level: String, tag: String, message: String) {
        if (!enabled) return
        val dir = folder ?: return
        synchronized(this) {
            val cur = File(dir, CURRENT)
            // Kalau sesi sudah terlalu besar, geser ke sesi sebelumnya dan mulai file baru
            if (cur.exists() && cur.length() > MAX_BYTES) {
                File(dir, PREVIOUS).delete()
                cur.renameTo(File(dir, PREVIOUS))
            }
            cur.appendText("${format.format(Date())} $level/$tag: $message\n")
        }
    }

    fun read(): String {
        val dir = folder ?: return "(log kosong)"
        val prev = File(dir, PREVIOUS).takeIf { it.exists() }?.readText().orEmpty()
        val cur = File(dir, CURRENT).takeIf { it.exists() }?.readText().orEmpty()
        val separator = if (prev.isNotEmpty()) "--- sesi sekarang ---\n" else ""
        return (prev + separator + cur).ifBlank { "(log kosong)" }
    }

    fun clear() {
        val dir = folder ?: return
        File(dir, CURRENT).delete()
        File(dir, PREVIOUS).delete()
    }
}
