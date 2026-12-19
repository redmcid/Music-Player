package com.redmcid.musicplayer.service

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.redmcid.musicplayer.data.AppLog
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

// Penghubung antara pemutar dan visualizer. Ditulis dari thread audio, dibaca dari UI.
object AudioEnergy {
    @Volatile var enabled: Boolean = false

    // 0..1: 0 = tenang, 1 = boom
    @Volatile var level: Float = 0f
}

// Membaca buffer PCM yang lewat tanpa mengubahnya
class EnergyAudioProcessor : BaseAudioProcessor() {
    private var encoding = C.ENCODING_INVALID
    private var longAverage = 0f
    private var smoothed = 0f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        encoding = inputAudioFormat.encoding
        AppLog.d(TAG, "configure encoding=$encoding rate=${inputAudioFormat.sampleRate}")
        return when (encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining > 0 && AudioEnergy.enabled) {
            try {
                analyze(inputBuffer)
            } catch (e: Exception) {
                AppLog.e(TAG, "analyze gagal", e)
            }
        }
        val output = replaceOutputBuffer(remaining)
        output.put(inputBuffer)
        output.flip()
    }

    override fun onFlush() {
        longAverage = 0f
        smoothed = 0f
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

        // Rata-rata berjalan: tingkat "biasa" lagu itu sekitar satu detik terakhir
        if (longAverage == 0f) longAverage = rms
        longAverage += (rms - longAverage) * LONG_ALPHA
        val baseline = maxOf(longAverage, FLOOR)

        // Rasio di atas 1 = lebih keras dari biasanya (boom), di bawah 1 = tenang
        val ratio = rms / baseline
        val target = ((ratio - LOW) / (HIGH - LOW)).coerceIn(0f, 1f)

        // Naik cepat saat ada hentakan, turun perlahan
        val alpha = if (target > smoothed) ATTACK else RELEASE
        smoothed += (target - smoothed) * alpha
        AudioEnergy.level = smoothed
    }

    private companion object {
        const val TAG = "EnergyAudio"
        const val FLOOR = 0.01f
        const val LONG_ALPHA = 0.03f
        const val LOW = 0.9f
        const val HIGH = 1.6f
        const val ATTACK = 0.7f
        const val RELEASE = 0.12f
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
