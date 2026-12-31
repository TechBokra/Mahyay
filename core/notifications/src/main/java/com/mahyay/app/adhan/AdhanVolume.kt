package com.mahyay.app.adhan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.util.Log
import androidx.core.content.ContextCompat

/** درجة صوت الأذان الجاري: تبدأ كاملة، وكل خفض ينقصها درجة، والصفر إيقاف. لا تمس مستوى صوت المنبّه في الهاتف. */
internal class AdhanLevel(val steps: Int = 5) {
    var level = steps
        private set

    /** الصوت الفعلي 0..1، تربيعي ليُسمع الفرق في كل درجة. */
    val gain: Float get() = (level.toFloat() / steps).let { it * it }

    fun set(value: Int) { level = value.coerceIn(0, steps) }
    fun step(direction: Int) = set(level + direction)
}

/**
 * أزرار الصوت أثناء الأذان. النظام يوجّهها عادةً إلى صوت الوسائط أو الرنين لا إلى المنبّه، فلا يتغير الأذان.
 * طريقان معاً، لأن الأجهزة تختلف:
 * 1. جلسة وسائط بصوت خاص بها، يوجّه إليها كثير من الأجهزة الأزرار مباشرة.
 * 2. من أندرويد 12 تتجاهلها بعض الأجهزة (بيكسل): «remote media session but no associated routing session»،
 *    فتغيّر الأزرار صوت الوسائط، ونراقبه. وحين تكون الشاشة مقفولة لا يحدث ذلك إلا وصوت وسائط يعمل، فيعمل معنا مسار صامت.
 *    ويعود صوت الوسائط بعد الأذان كما كان.
 */
internal class AdhanVolume(private val context: Context, private val onGain: (Float) -> Unit, private val onStop: () -> Unit) {
    private val state = AdhanLevel()
    private val provider = object : VolumeProvider(VOLUME_CONTROL_ABSOLUTE, state.steps, state.steps) {
        override fun onAdjustVolume(direction: Int) = when (direction) {
            0 -> Unit // رفع الإصبع
            AudioManager.ADJUST_MUTE, AudioManager.ADJUST_TOGGLE_MUTE -> change { state.set(0) }
            else -> change { state.step(if (direction > 0) 1 else -1) }
        }

        override fun onSetVolumeTo(volume: Int) = change { state.set(volume) }
    }
    private val session = MediaSession(context, "mahyay-adhan").apply {
        setCallback(object : MediaSession.Callback() {
            override fun onPause() = onStop()
            override fun onStop() = this@AdhanVolume.onStop()
        })
        setPlaybackState(
            PlaybackState.Builder().setActions(PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP)
                .setState(PlaybackState.STATE_PLAYING, 0, 1f).build(),
        )
        setPlaybackToRemote(provider)
        isActive = true
    }
    private val watcher = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val stream = i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
            val now = i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1)
            val before = i.getIntExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", -1)
            if ((stream == AudioManager.STREAM_MUSIC || stream == AudioManager.STREAM_RING) && now in 0 until before) {
                change { if (now == 0) state.set(0) else state.step(-1) }
            }
        }
    }

    private val audio = context.getSystemService(AudioManager::class.java)
    private val musicBefore = audio.getStreamVolume(AudioManager.STREAM_MUSIC)

    /** ثانية صمت تتكرر على مسار الوسائط. فشلها لا يمس الأذان. */
    private val silence: AudioTrack? = runCatching {
        val rate = 8000
        AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(rate * 2).build()
            .apply { write(ShortArray(rate), 0, rate); setLoopPoints(0, rate, -1); play() }
    }.onFailure { Log.w("AdhanService", "silent track", it) }.getOrNull()

    init {
        // الوسائط على الصفر: خفضها لا يغيّر شيئاً فلا نعلم بالضغطة. درجة واحدة تجعل أول ضغطة توقف الأذان.
        if (musicBefore == 0) runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, 1, 0) }
        ContextCompat.registerReceiver(context, watcher, IntentFilter("android.media.VOLUME_CHANGED_ACTION"), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun change(block: () -> Unit) {
        block()
        Log.i("AdhanService", "volume ${state.level}/${state.steps}")
        provider.currentVolume = state.level
        if (state.level == 0) onStop() else onGain(state.gain)
    }

    fun release() {
        runCatching { context.unregisterReceiver(watcher) }
        silence?.runCatching { pause(); release() }
        runCatching { if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) != musicBefore) audio.setStreamVolume(AudioManager.STREAM_MUSIC, musicBefore, 0) }
        session.isActive = false
        session.release()
    }
}
