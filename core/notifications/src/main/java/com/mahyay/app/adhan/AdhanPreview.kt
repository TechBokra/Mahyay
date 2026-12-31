package com.mahyay.app.adhan

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** تجربة صوت الأذان من شاشة الاختيار: على مسار المنبّه نفسه وبأزرار الصوت نفسها، فما يُسمع هنا هو ما يُسمع في الموعد. */
object AdhanPreview {
    private var player: MediaPlayer? = null
    private var volume: AdhanVolume? = null
    private var focus: AudioFocusRequest? = null
    private var audio: AudioManager? = null
    private val _playing = MutableStateFlow<String?>(null)

    /** اسم الملف الذي يعمل الآن، أو null. */
    val playing: StateFlow<String?> = _playing

    fun play(context: Context, name: String) {
        stop()
        val app = context.applicationContext
        @SuppressLint("DiscouragedApi")
        val id = app.resources.getIdentifier(name, "raw", app.packageName)
        if (id == 0) return
        val am = app.getSystemService(AudioManager::class.java)
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(AdhanService.ALARM_AUDIO)
            .setOnAudioFocusChangeListener { if (it == AudioManager.AUDIOFOCUS_LOSS || it == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) stop() }
            .build()
        if (am.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_FAILED) return
        audio = am
        focus = request
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioAttributes(AdhanService.ALARM_AUDIO)
            mp.setDataSource(app, Uri.parse("android.resource://${app.packageName}/$id"))
            mp.setOnCompletionListener { stop() }
            mp.setOnErrorListener { _, _, _ -> stop(); true }
            mp.prepare()
            mp.start()
            volume = AdhanVolume(app, onGain = { player?.setVolume(it, it) }, onStop = ::stop)
            _playing.value = name
        } catch (e: Exception) {
            Log.w("AdhanPreview", "cannot play $name", e)
            stop()
        }
    }

    fun stop() {
        volume?.release()
        volume = null
        player?.runCatching { release() }
        player = null
        focus?.let { audio?.abandonAudioFocusRequest(it) }
        focus = null
        _playing.value = null
    }
}
