package com.mahyay.app.adhan

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/**
 * خدمة أمامية من نوع mediaPlayback تشغّل صوت الأذان على مسار المنبّه
 * (USAGE_ALARM). أندرويد 17 يستثني من قيود الصوت في الخلفية التطبيق الذي
 * يملك إذن التنبيه الدقيق ويشغّل صوتًا بخاصية المنبّه.
 */
class AdhanService : Service() {

    private var player: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var volume: AdhanVolume? = null
    private var focus: AudioFocusRequest? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopEverything()
            return START_NOT_STICKY
        }
        val prayer = AdhanPrayer.fromName(intent?.getStringExtra(EXTRA_PRAYER)) ?: AdhanPrayer.DHUHR
        val mode = runCatching { AdhanMode.valueOf(intent?.getStringExtra(EXTRA_MODE) ?: "") }
            .getOrDefault(AdhanMode.TAKBIR)

        val notification = AdhanNotifications.playingNotification(this, prayer, mode)
        ServiceCompat.startForeground(
            this, AdhanNotifications.PLAYING_NOTIFICATION_ID, notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
        )
        play(prayer, mode)
        return START_NOT_STICKY
    }

    private fun play(prayer: AdhanPrayer, mode: AdhanMode) {
        releasePlayer()
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mahyay:adhan").apply {
            setReferenceCounted(false)
            acquire(MAX_PLAY_MS)
        }
        if (!requestFocus()) {
            // مكالمة جارية: لا يعلو الأذان فوقها، ويبقى إشعاره.
            Log.i(TAG, "audio focus refused, silent notification")
            stopEverything()
            AdhanNotifications.showPrayerNotification(this, prayer, AdhanMode.SILENT)
            return
        }
        val uri = soundUri(this, prayer, mode)
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(ALARM_AUDIO)
            mp.setDataSource(this, uri)
            mp.setOnCompletionListener {
                stopEverything()
                // انتهى الأذان وحده: يبقى نصه قليلاً لمن لم يره (التكبير ثوانٍ). من أوقفه بيده لا يُعاد له.
                AdhanNotifications.showPrayerNotification(this, prayer, AdhanMode.SILENT, AFTER_ADHAN_MS)
            }
            mp.setOnErrorListener { _, what, extra ->
                Log.e(TAG, "player error $what/$extra"); stopEverything(); true
            }
            mp.prepare()
            mp.start()
            player = mp
            volume = AdhanVolume(this, onGain = { player?.setVolume(it, it) }, onStop = ::stopEverything)
        } catch (e: Exception) {
            Log.e(TAG, "cannot play $uri", e)
            mp.release()
            stopEverything()
        }
    }

    /** يوقف التلاوة أثناء الأذان. ومن أخذ الصوت بعده (مكالمة، أو مقطع شغّله المستخدم) يوقف الأذان. */
    private fun requestFocus(): Boolean {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(ALARM_AUDIO)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) stopEverything()
            }
            .build()
        focus = request
        return getSystemService(AudioManager::class.java).requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_FAILED
    }

    private fun releasePlayer() {
        volume?.release()
        volume = null
        focus?.let { getSystemService(AudioManager::class.java).abandonAudioFocusRequest(it) }
        focus = null
        player?.runCatching { if (isPlaying) stop(); release() }
        player = null
    }

    private fun stopEverything() {
        releasePlayer()
        wakeLock?.runCatching { if (isHeld) release() }
        wakeLock = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayer()
        wakeLock?.runCatching { if (isHeld) release() }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AdhanService"
        internal val ALARM_AUDIO: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        const val ACTION_PLAY = "com.mahyay.app.adhan.PLAY"
        const val ACTION_STOP = "com.mahyay.app.adhan.STOP"
        const val EXTRA_PRAYER = "prayer"
        const val EXTRA_MODE = "mode"
        private const val AFTER_ADHAN_MS = 30 * 60 * 1000L
        private const val MAX_PLAY_MS = 6 * 60 * 1000L

        /** يعيد false إذا منعت المنظومة تشغيل الخدمة الأمامية (مثلاً بلا إذن دقيق على أندرويد 12+). */
        fun start(context: Context, prayer: AdhanPrayer, mode: AdhanMode, source: String): Boolean {
            val intent = Intent(context, AdhanService::class.java)
                .setAction(ACTION_PLAY)
                .putExtra(EXTRA_PRAYER, prayer.name)
                .putExtra(EXTRA_MODE, mode.name)
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (e: IllegalStateException) {
                // ForegroundServiceStartNotAllowedException (31+) يرث IllegalStateException.
                val blocked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    e is ForegroundServiceStartNotAllowedException
                Log.w(TAG, "FGS start refused source=$source blocked=$blocked", e)
                false
            }
        }

        fun stopIntent(context: Context): Intent =
            Intent(context, AdhanService::class.java).setAction(ACTION_STOP)

        /**
         * الصوت: res/raw/adhan_full_<صلاة> إن وُجد، ثم الصوت المختار للأذان الكامل (والفجر مؤقتاً)، ثم الافتراضي،
         * ثم res/raw/takbir، ثم نغمة المنبّه الافتراضية في النظام.
         * المصادر والتراخيص: content/LICENSES.md.
         */
        fun soundUri(context: Context, prayer: AdhanPrayer, mode: AdhanMode): Uri {
            val names = buildList {
                if (mode == AdhanMode.FULL) {
                    add("adhan_full_${prayer.name.lowercase()}")
                    // الفجر: الأذان العادي مؤقتاً حتى يتوفر أذان فجر مرخّص (قرار 2026-12-13).
                    add(AdhanStore(context).fullAdhanVoice)
                    add(AdhanStore.FULL_VOICES.first())
                }
                add("takbir")
            }
            for (name in names) {
                val id = context.resources.getIdentifier(name, "raw", context.packageName)
                if (id != 0) return Uri.parse("android.resource://${context.packageName}/$id")
            }
            return RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
    }
}
