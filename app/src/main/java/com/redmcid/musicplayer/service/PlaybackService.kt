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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        AppLog.d(TAG, "onCreate listener-v2")

        val player = ExoPlayer.Builder(this)
            .setRenderersFactory(EnergyRenderersFactory(this, EnergyAudioProcessor()))
            .build()

        player.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                AppLog.d(TAG, "playWhenReady=$playWhenReady reason=${reasonName(reason)}")
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                AppLog.d(TAG, "state=$playbackState")
            }

            override fun onPlayerError(error: PlaybackException) {
                AppLog.e(TAG, "playerError code=${error.errorCode}", error)
            }
        })

        mediaSession = MediaSession.Builder(this, player).build()

        AppPreferences(this).settings
            .map { it.enableRosetteSpin || it.enableReactiveWave }
            .distinctUntilChanged()
            .onEach { AudioEnergy.enabled = it }
            .launchIn(scope)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        AppLog.d(TAG, "onDestroy")
        scope.cancel()
        AudioEnergy.enabled = false
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun reasonName(reason: Int): String = when (reason) {
        Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST -> "user"
        Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS -> "audioFocusLoss"
        Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY -> "becomingNoisy"
        Player.PLAY_WHEN_READY_CHANGE_REASON_REMOTE -> "remote"
        Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM -> "endOfItem"
        Player.PLAY_WHEN_READY_CHANGE_REASON_SUPPRESSED_TOO_LONG_BUFFERING -> "suppressed"
        else -> "other($reason)"
    }

    private companion object {
        const val TAG = "PlaybackService"
    }
}
