package com.mahyay.web

import com.mahyay.shared.ui.AudioState
import com.mahyay.shared.ui.QuranAudio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** المشغّل في المتصفح: يقرأ حالة عنصر audio كل ثلث ثانية. */
object WebQuranAudio : QuranAudio {
    private val _state = MutableStateFlow(AudioState())
    override val state: StateFlow<AudioState> = _state

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            while (true) {
                val src = audioSrc()
                _state.value = AudioState(
                    url = src.ifEmpty { null },
                    playing = !audioPaused(),
                    buffering = src.isNotEmpty() && audioWaiting(),
                    positionMs = audioPositionMs().toLong(),
                    durationMs = audioDurationMs().toLong(),
                    endedCount = audioEndedCount(),
                    error = audioErrored(),
                )
                delay(150)
            }
        }
    }

    override fun play(url: String, title: String, artist: String) = audioPlay(url, title, artist)
    override fun playRange(url: String, title: String, artist: String, startMs: Long, endMs: Long?) =
        audioPlayRange(url, title, artist, startMs.toDouble(), (endMs ?: 0L).toDouble(), false)
    override fun pause() = audioPause()
    override fun resume() = audioResume()
    override fun stop() = audioStop()
    override fun seekTo(positionMs: Long) = audioSeek(positionMs.toDouble())
}
