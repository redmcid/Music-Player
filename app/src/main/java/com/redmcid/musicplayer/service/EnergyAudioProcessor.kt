package com.redmcid.musicplayer.service

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

// Penghubung antara pemutar dan visualizer. Ditulis dari thread audio, dibaca dari UI.
object AudioEnergy {
    @Volatile var enabled: Boolean = false

    // 0..1, relatif terhadap tingkat keras lagu yang sedang diputar
    @Volatile var level: Float = 0f
}

// Membaca buffer PCM yang lewat tanpa mengubahnya, lalu menghitung energi RMS
class EnergyAudioProcessor : BaseAudioProcessor() {
    private var encoding = C.ENCODING_INVALID
    private var peak = PEAK_FLOOR
    private var smoothed = 0f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        encoding = inputAudioFormat.encoding
        return when (encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining > 0 && AudioEnergy.enabled) analyze(inputBuffer)
        val output = replaceOutputBuffer(remaining)
        output.put(inputBuffer)
        output.flip()
    }

    override fun onFlush() {
        smoothed = 0f
        peak = PEAK_FLOOR
        AudioEnergy.level = 0f
    }

    override fun onReset() {
        onFlush()
    }

    private fun analyze(buffer: ByteBuffer) {
        // duplicate() supaya posisi buffer asli tidak berubah
        val view = buffer.duplicate().order(ByteOrder.nativeOrder())
        var sum = 0.0
        var count = 0
        if (encoding == C.ENCODING_PCM_16BIT) {
            while (view.remaining() >= 2) {
                val s = view.short.toFloat() / 32768f
                sum += s * s
                count++
            }
        } else {
            while (view.remaining() >= 4) {
                val s = view.float
                sum += s * s
                count++
            }
        }
        if (count == 0) return
        val rms = sqrt(sum / count).toFloat()

        // Batas tertinggi mengikuti lagu dan turun perlahan, jadi nilainya
        // dibandingkan dengan kekerasan lagu itu sendiri
        peak = maxOf(rms, peak * PEAK_DECAY, PEAK_FLOOR)
        val normalized = (rms / peak).coerceIn(0f, 1f)

        // Naik cepat saat ada hentakan, turun pelan agar tidak bergetar
        val alpha = if (normalized > smoothed) ATTACK else RELEASE
        smoothed += (normalized - smoothed) * alpha
        AudioEnergy.level = smoothed
    }

    private companion object {
        const val PEAK_FLOOR = 0.02f
        const val PEAK_DECAY = 0.9995f
        const val ATTACK = 0.6f
        const val RELEASE = 0.08f
    }
}

// Memasang processor di jalur audio ExoPlayer. Tidak memakai mikrofon.
class EnergyRenderersFactory(
    context: Context,
    private val processor: AudioProcessor
) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioTrackPlaybackParams: Boolean
    ): AudioSink = DefaultAudioSink.Builder(context)
        .setEnableFloatOutput(enableFloatOutput)
        .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
        .setAudioProcessors(arrayOf(processor))
        .build()
}
