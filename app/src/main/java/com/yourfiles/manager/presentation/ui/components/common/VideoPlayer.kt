package com.yourfiles.manager.presentation.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.ui.StyledPlayerView
import androidx.compose.runtime.setValue

/**
 * In-app video player.
 *
 * Fixes the previous version that called hideController() (leaving no way to
 * pause/seek), forced infinite repeat and cropped scaling. Controls are now
 * visible, playback does not loop, and the video fits without cropping.
 */
@Composable
fun VideoPlayer(videoUrl: String) {
    var player by remember {
        mutableStateOf<ExoPlayer?>(null)
    }

    AndroidView(
        factory = { context ->
            StyledPlayerView(context).apply {
                val newPlayer = ExoPlayer.Builder(context).build()
                player = newPlayer
                this.player = newPlayer

                val mediaItem = MediaItem.fromUri(videoUrl.toUri())
                newPlayer.setMediaItem(mediaItem)
                newPlayer.prepare()
                // Interactive controls, single play-through, fit-inside scaling
                useController = true
                controllerShowTimeoutMs = 3500
                newPlayer.volume = 1f
                newPlayer.videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                newPlayer.repeatMode = Player.REPEAT_MODE_OFF
                newPlayer.playWhenReady = true
            }
        },
        modifier = Modifier.fillMaxSize(),
    )

    DisposableEffect(Unit) {
        onDispose {
            player?.run {
                stop()
                release()
            }
        }
    }
}
