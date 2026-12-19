package com.redmcid.musicplayer.ui

import android.content.Context
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

// Hasil analisis yang berhasil disimpan selama aplikasi berjalan
internal object CoverFitCache {
    private val cache = ConcurrentHashMap<String, CoverFit>()

    fun get(data: Any?): CoverFit? = data?.let { cache[it.toString()] }

    fun put(data: Any?, fit: CoverFit) {
        if (data != null) cache[data.toString()] = fit
    }
}

// Satu kunci per gambar: kalau banyak baris meminta gambar yang sama,
// analisisnya hanya jalan sekali, lainnya menunggu lalu memakai hasilnya
private val coverLocks = ConcurrentHashMap<String, Mutex>()

internal suspend fun getOrAnalyzeCover(context: Context, data: Any?): CoverFit {
    CoverFitCache.get(data)?.let { return it }
    if (data == null) return CoverFit()

    val lock = coverLocks.computeIfAbsent(data.toString()) { Mutex() }
    return lock.withLock {
        CoverFitCache.get(data) ?: run {
            val fit = try {
                analyzeCover(context, data)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (fit != null) CoverFitCache.put(data, fit)
            fit ?: CoverFit()
        }
    }
}

// Menganalisis semua cover di awal, supaya saat ditampilkan hasilnya sudah siap
internal suspend fun preloadCovers(context: Context, items: List<Any?>) {
    for (item in items) {
        if (item != null) getOrAnalyzeCover(context, item)
    }
}

// Mengembalikan null kalau gambar tidak bisa dibaca, supaya tidak disimpan
internal suspend fun analyzeCover(context: Context, data: Any?): CoverFit? = withContext(Dispatchers.Default) {
    val request = ImageRequest.Builder(context)
        .data(data)
        .size(128)
        .allowHardware(false)
        .build()
    val result = context.imageLoader.execute(request) as? SuccessResult
        ?: return@withContext null
    val bmp = result.drawable.toBitmap()
    val w = bmp.width
    val h = bmp.height
    if (w <= 1 || h <= 1) return@withContext CoverFit()

    val aspect = w.toFloat() / h
    // Cover hampir persegi tidak perlu diperbesar, dan tidak dianalisis
    if (aspect in 0.9f..1.1f) return@withContext CoverFit(aspect = aspect)

    val stride = max(1, min(w, h) / 64)
    val margin = bmp.getPixel(0, 0)

    fun similar(a: Int, b: Int): Boolean =
        abs(android.graphics.Color.red(a) - android.graphics.Color.red(b)) <= 32 &&
            abs(android.graphics.Color.green(a) - android.graphics.Color.green(b)) <= 32 &&
            abs(android.graphics.Color.blue(a) - android.graphics.Color.blue(b)) <= 32

    // Baris/kolom dianggap margin kalau hampir seluruh pikselnya mirip warna margin
    fun rowIsMargin(y: Int): Boolean {
        val xs = (0 until w step stride)
        val total = xs.count()
        return xs.count { similar(bmp.getPixel(it, y), margin) } >= total * 0.95f
    }

    fun colIsMargin(x: Int): Boolean {
        val ys = (0 until h step stride)
        val total = ys.count()
        return ys.count { similar(bmp.getPixel(x, it), margin) } >= total * 0.95f
    }

    var top = 0
    var bottom = h - 1
    var left = 0
    var right = w - 1

    if (aspect > 1.1f) {
        // Landscape: margin ada di atas dan bawah, hanya dicari di sepertiga tepi
        while (top < h / 3 && rowIsMargin(top)) top++
        while (bottom > h * 2 / 3 && rowIsMargin(bottom)) bottom--
    } else {
        // Portrait: margin ada di kiri dan kanan
        while (left < w / 3 && colIsMargin(left)) left++
        while (right > w * 2 / 3 && colIsMargin(right)) right--
    }

    val fracH = (bottom - top + 1).toFloat() / h
    val fracW = (right - left + 1).toFloat() / w
    val zoom = if (aspect > 1.1f) 1f / fracH else 1f / fracW

    CoverFit(
        zoom = zoom.coerceIn(1f, MaxCoverZoom),
        centerX = ((left + right + 1) / 2f) / w,
        centerY = ((top + bottom + 1) / 2f) / h,
        aspect = aspect
    )
}
