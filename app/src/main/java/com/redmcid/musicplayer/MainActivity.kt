package com.redmcid.musicplayer

import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.core.content.ContextCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.common.util.concurrent.ListenableFuture
import com.redmcid.musicplayer.service.PlaybackService
import com.redmcid.musicplayer.ui.HomeScreen
import com.redmcid.musicplayer.ui.theme.MusicPlayerTheme

class MainActivity : AppCompatActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController by mutableStateOf<MediaController?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MusicPlayerTheme {
                HomeScreen(controller = mediaController)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val token = SessionToken(this, android.content.ComponentName(this, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync().also { future ->
            future.addListener({
                if (future.isDone && !future.isCancelled) {
                    try {
                        mediaController = future.get()
                    } catch (exception: java.util.concurrent.ExecutionException) {
                        Log.e("MusicPlayer", "Unable to connect to playback service", exception)
                    } catch (exception: InterruptedException) {
                        Thread.currentThread().interrupt()
                        Log.e("MusicPlayer", "Playback service connection was interrupted", exception)
                    }
                }
            }, ContextCompat.getMainExecutor(this))
        }
    }

    override fun onStop() {
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        mediaController = null
        super.onStop()
    }
}
