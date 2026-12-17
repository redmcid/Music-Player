package com.redmcid.musicplayer.ui

import android.content.Context
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// Batas perbesaran otomatis, agar cover dengan margin sangat besar tidak pecah
private const val MaxCoverZoom = 2.5f

internal data class CoverFit(
    val zoom: Float = 1f,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val aspect: Float = 1f
)

// Hasil analisis disimpan selama aplikasi berjalan
internal object CoverFitCache {
    private val cache = ConcurrentHashMap<String, CoverFit>()

    fun get(data: Any?): CoverFit? = data?.let { cache[it.toString()] }

    fun put(data: Any?, fit: CoverFit) {
        if (data != null) cache[data.toString()] = fit
    }
}

// Mengambil dari cache, atau menganalisis lalu menyimpannya.
// Kalau dibatalkan (misalnya item keluar layar saat digulir) atau gagal,
// hasilnya TIDAK disimpan, supaya tidak tersimpan sebagai "tanpa margin" permanen.
internal suspend fun getOrAnalyzeCover(context: Context, data: Any?): CoverFit {
    CoverFitCache.get(data)?.let { return it }
    if (data == null) return CoverFit()

    val fit = try {
        analyzeCover(context, data)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        return CoverFit()
    }
    CoverFitCache.put(data, fit)
    return fit
}

// Menganalisis semua cover di awal, supaya saat ditampilkan hasilnya sudah siap
internal suspend fun preloadCovers(context: Context, items: List<Any?>) {
    for (item in items) {
        if (item != null) getOrAnalyzeCover(context, item)
    }
}

// Mencari margin kosong (warna sama dengan pojok kiri-atas), lalu menghitung
// seberapa besar cover perlu diperbesar agar margin tertutup
internal suspend fun analyzeCover(context: Context, data: Any?): CoverFit = withContext(Dispatchers.Default) {
    if (data == null) return@withContext CoverFit()

    val request = ImageRequest.Builder(context)
        .data(data)
        .size(128)
        .allowHardware(false)
        .build()
    val result = context.imageLoader.execute(request) as? SuccessResult
        ?: return@withContext CoverFit()
    val bmp = result.drawable.toBitmap()
    val w = bmp.width
    val h = bmp.height
    if (w <= 1 || h <= 1) return@withContext CoverFit()

    val stride = max(1, min(w, h) / 64)
    val margin = bmp.getPixel(0, 0)

    fun similar(a: Int, b: Int): Boolean =
        abs(android.graphics.Color.red(a) - android.graphics.Color.red(b)) <= 24 &&
            abs(android.graphics.Color.green(a) - android.graphics.Color.green(b)) <= 24 &&
            abs(android.graphics.Color.blue(a) - android.graphics.Color.blue(b)) <= 24

    fun rowIsMargin(y: Int): Boolean =
        (0 until w step stride).all { similar(bmp.getPixel(it, y), margin) }

    fun colIsMargin(x: Int): Boolean =
        (0 until h step stride).all { similar(bmp.getPixel(x, it), margin) }

    var top = 0
    while (top < h && rowIsMargin(top)) top++
    var bottom = h - 1
    while (bottom >= top && rowIsMargin(bottom)) bottom--
    var left = 0
    while (left < w && colIsMargin(left)) left++
    var right = w - 1
    while (right >= left && colIsMargin(right)) right--

    // Gambar berwarna sama semua, tidak perlu diperbesar
    if (top > bottom || left > right) return@withContext CoverFit()

    val fracH = (bottom - top + 1).toFloat() / h
    val fracW = (right - left + 1).toFloat() / w

    CoverFit(
        zoom = (1f / min(fracW, fracH)).coerceIn(1f, MaxCoverZoom),
        centerX = ((left + right + 1) / 2f) / w,
        centerY = ((top + bottom + 1) / 2f) / h,
        aspect = w.toFloat() / h
    )
}
