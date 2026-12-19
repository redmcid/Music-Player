package com.redmcid.musicplayer.service

import android.media.audiofx.Visualizer
import com.redmcid.musicplayer.data.AppLog
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// Membaca spektrum dari sesi audio pemutar. Hanya membaca, tidak mengubah suara.
class EnergyVisualizer {
    private var visualizer: Visualizer? = null
    private var attachedSession = -1
    private var longAverage = 0f
    private var smoothed = 0f

    private val listener = object : Visualizer.OnDataCaptureListener {
        override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, samplingRate: Int) {}

        override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, samplingRate: Int) {
            if (fft != null && AudioEnergy.enabled) analyze(fft, samplingRate)
        }
    }

    val isAttached: Boolean get() = visualizer != null

    fun attach(sessionId: Int) {
        if (visualizer != null && attachedSession == sessionId) return
        release()
        if (sessionId <= 0) {
            AppLog.d(TAG, "lewati, session=$sessionId")
            return
        }
        try {
            val v = Visualizer(sessionId)
            v.captureSize = Visualizer.getCaptureSizeRange()[1]
            v.setDataCaptureListener(listener, Visualizer.getMaxCaptureRate() / 2, false, true)
            v.enabled = true
            visualizer = v
            attachedSession = sessionId
            AppLog.d(TAG, "attach ok session=$sessionId")
        } catch (e: Exception) {
            AppLog.e(TAG, "attach gagal session=$sessionId", e)
        }
    }

    fun release() {
        val v = visualizer ?: return
        visualizer = null
        attachedSession = -1
        try {
            v.enabled = false
            v.release()
        } catch (e: Exception) {
            AppLog.e(TAG, "release gagal", e)
        }
        AudioEnergy.live = false
        AudioEnergy.level = AudioEnergy.NEUTRAL
        longAverage = 0f
        smoothed = 0f
    }

    private fun analyze(fft: ByteArray, samplingRateMilliHz: Int) {
        val n = fft.size
        if (n < 8) return
        AudioEnergy.live = true

        val rateHz = samplingRateMilliHz / 1000f
        // Hanya frekuensi rendah (20 sampai 150 Hz), tempat boom dan kick berada
        val kMin = max(1, (BASS_LOW_HZ * n / rateHz).toInt())
        val kMax = min(n / 2 - 1, (BASS_HIGH_HZ * n / rateHz).toInt())
        if (kMax < kMin) return

        var sum = 0f
        for (k in kMin..kMax) {
            val re = fft[2 * k].toFloat()
            val im = fft[2 * k + 1].toFloat()
            sum += sqrt(re * re + im * im)
        }
        val bass = sum / (kMax - kMin + 1) / 128f

        // Rata-rata berjalan: tingkat bass "biasa" lagu itu
        if (longAverage == 0f) longAverage = bass
        longAverage += (bass - longAverage) * LONG_ALPHA
        val baseline = max(longAverage, FLOOR)

        // Rasio di atas 1 = bass lebih keras dari biasanya (boom)
        val ratio = bass / baseline
        val target = ((ratio - LOW) / (HIGH - LOW)).coerceIn(0f, 1f)

        // Naik cepat saat boom, turun perlahan
        val alpha = if (target > smoothed) ATTACK else RELEASE
        smoothed += (target - smoothed) * alpha
        AudioEnergy.level = smoothed
    }

    private companion object {
        const val TAG = "EnergyVisualizer"
        const val BASS_LOW_HZ = 20f
        const val BASS_HIGH_HZ = 150f
        const val FLOOR = 0.002f
        const val LONG_ALPHA = 0.1f
        const val LOW = 0.9f
        const val HIGH = 1.6f
        const val ATTACK = 0.6f
        const val RELEASE = 0.25f
    }
}
