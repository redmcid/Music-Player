package com.redmcid.musicplayer.service

import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.redmcid.musicplayer.data.AppLog
import com.redmcid.musicplayer.data.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private val energy = EnergyVisualizer()
    // Main, karena ExoPlayer hanya boleh diakses dari thread utama
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        AppLog.startSession()
        AppLog.d(TAG, "onCreate visualizer-v2")

        val exo = ExoPlayer.Builder(this).build()
        player = exo

        exo.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                AppLog.d(TAG, "playWhenReady=$playWhenReady reason=${reasonName(reason)}")
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                AppLog.d(TAG, "state=$playbackState")
                // Dicoba lagi saat pemutar siap, karena sesi audio di sebagian HP baru aktif di tahap ini
                if (playbackState == Player.STATE_READY && AudioEnergy.enabled && !energy.isAttached) {
                    energy.attach(exo.audioSessionId)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                AppLog.e(TAG, "playerError code=${error.errorCode}", error)
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AppLog.d(TAG, "session=$audioSessionId")
                if (AudioEnergy.enabled) energy.attach(audioSessionId)
            }
        })

        mediaSession = MediaSession.Builder(this, exo).build()

        AppPreferences(this).settings
            .map { it.enableRosetteSpin || it.enableReactiveWave }
            .distinctUntilChanged()
            .onEach { on ->
                AudioEnergy.enabled = on
                if (on) energy.attach(exo.audioSessionId) else energy.release()
            }
            .launchIn(scope)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        AppLog.d(TAG, "onDestroy")
        energy.release()
        scope.cancel()
        AudioEnergy.enabled = false
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    private fun reasonName(reason: Int): String = when (reason) {
        Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST -> "user"
        Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS -> "audioFocusLoss"
        Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY -> "becomingNoisy"
        Player.PLAY_WHEN_READY_CHANGE_REASON_REMOTE -> "remote"
        Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM -> "endOfItem"
        else -> "other($reason)"
    }

    private companion object {
        const val TAG = "PlaybackService"
    }
}
