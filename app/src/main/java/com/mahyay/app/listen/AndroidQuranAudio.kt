package com.mahyay.app.listen

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.mahyay.shared.ui.AudioState
import com.mahyay.shared.ui.QuranAudio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** واجهة الشاشة المشتركة إلى خدمة التشغيل عبر MediaController. كل الاستدعاءات على الخيط الرئيسي. */
class AndroidQuranAudio(context: Context) : QuranAudio {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(AudioState())
    override val state: StateFlow<AudioState> = _state
    override val offline by lazy { OfflineSurahs.get(app) }
    private var controller: MediaController? = null
    private var pending: ((MediaController) -> Unit)? = null
    private var ticker: Job? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = publish(player)

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) _state.update { it.copy(endedCount = it.endedCount + 1) }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(error = true, playing = false, buffering = false) }
        }
    }

    private fun withController(action: (MediaController) -> Unit) {
        controller?.let { action(it); return }
        val first = pending == null
        pending = pending?.let { previous -> { c: MediaController -> previous(c); action(c) } } ?: action
        if (!first) return
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            val c = runCatching { future.get() }.getOrNull() ?: run {
                pending = null
                _state.update { it.copy(error = true) }
                return@addListener
            }
            controller = c
            c.addListener(listener)
            pending?.invoke(c)
            pending = null
            publish(c)
        }, ContextCompat.getMainExecutor(app))
    }

    private fun publish(player: Player) {
        _state.update {
            it.copy(
                url = player.currentMediaItem?.localConfiguration?.uri?.toString(),
                playing = player.isPlaying,
                buffering = player.playbackState == Player.STATE_BUFFERING,
                positionMs = player.currentPosition.coerceAtLeast(0),
                durationMs = player.duration.takeIf { d -> d > 0 } ?: 0,
            )
        }
        if (player.isPlaying) startTicker(player) else { ticker?.cancel(); ticker = null }
    }

    private fun startTicker(player: Player) {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                _state.update { it.copy(positionMs = player.currentPosition.coerceAtLeast(0)) }
                delay(500)
            }
        }
    }

    override fun play(url: String, title: String, artist: String) {
        _state.update { it.copy(error = false, url = url, buffering = true) }
        withController { c ->
            val item = MediaItem.Builder()
                .setUri(url.toUri())
                .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(artist).build())
                .build()
            c.setMediaItem(item)
            c.prepare()
            c.play()
        }
    }

    override fun pause() = withController { it.pause() }
    override fun resume() = withController { if (it.playbackState == Player.STATE_IDLE) it.prepare(); it.play() }
    override fun stop() = withController { it.stop(); it.clearMediaItems() }
    override fun seekTo(positionMs: Long) = withController { it.seekTo(positionMs) }
}
