package com.redmcid.musicplayer.service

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
        AppLog.d("PlaybackService", "onCreate")
        val player = ExoPlayer.Builder(this)
            .setRenderersFactory(EnergyRenderersFactory(this, EnergyAudioProcessor()))
            .build()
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
        AppLog.d("PlaybackService", "onDestroy")
        scope.cancel()
        AudioEnergy.enabled = false
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
