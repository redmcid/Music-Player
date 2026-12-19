package com.redmcid.musicplayer.data

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Log sederhana yang disimpan di file privat aplikasi, supaya bisa dibuka tanpa Logcat
object AppLog {
    private const val FILE_NAME = "debug.log"
    private const val MAX_BYTES = 200_000L

    @Volatile var enabled: Boolean = true
    private var file: File? = null
    private val format = SimpleDateFormat("MM-dd HH:mm:ss", Locale.ROOT)

    fun init(context: Context) {
        file = File(context.filesDir, FILE_NAME)
    }

    fun d(tag: String, message: String) {
        Log.d(tag, message)
        write("D", tag, message)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, message, throwable)
        write("E", tag, message + (throwable?.let { " :: ${it.javaClass.simpleName}: ${it.message}" } ?: ""))
    }

    private fun write(level: String, tag: String, message: String) {
        if (!enabled) return
        val f = file ?: return
        synchronized(this) {
            // Kalau file sudah terlalu besar, buang separuh lama
            if (f.exists() && f.length() > MAX_BYTES) {
                val lines = f.readLines()
                f.writeText(lines.takeLast(lines.size / 2).joinToString("\n") + "\n")
            }
            f.appendText("${format.format(Date())} $level/$tag: $message\n")
        }
    }

    fun read(): String = file?.takeIf { it.exists() }?.readText() ?: "(log kosong)"

    fun clear() {
        file?.delete()
    }
}
