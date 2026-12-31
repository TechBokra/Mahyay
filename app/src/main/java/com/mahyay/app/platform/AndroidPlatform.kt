package com.mahyay.app.platform

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mahyay.app.R
import com.mahyay.app.listen.AndroidQuranAudio
import com.mahyay.shared.ui.QuranAudio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import com.mahyay.app.adhan.AdhanHealth
import com.mahyay.app.adhan.AdhanPrayer
import com.mahyay.app.adhan.AdhanScheduler
import com.mahyay.app.adhan.AdhanStore
import com.mahyay.app.adhan.AndroidHijriCalendar
import com.mahyay.app.adhan.HealthCheck
import com.mahyay.app.adhan.HealthLevel
import com.mahyay.app.adhan.LocationFetcher
import com.mahyay.app.adhan.toDomain
import com.mahyay.core.domain.Cities
import com.mahyay.core.domain.HijriCalendar
import com.mahyay.core.model.AdhanMode
import com.mahyay.core.model.AsrSchool
import com.mahyay.core.model.CalcMethod
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.CompassState
import com.mahyay.shared.ui.MahyayPlatform
import com.mahyay.shared.ui.StatusDot
import com.mahyay.shared.ui.StatusLevel
import kotlinx.datetime.TimeZone
import com.mahyay.app.adhan.AdhanMode as EngineMode

/**
 * أندرويد خلف واجهة المنصة: الإعدادات في AdhanStore (التخزين نفسه الذي يقرأه محرك الأذان)،
 * وكل تغيير يعيد جدولة الأذان.
 */
class AndroidPlatform(
    /** سياق النشاط: لفتح الإعدادات ورسائل Toast. */
    private val activity: Context,
    override val isDevBuild: Boolean,
) : MahyayPlatform {
    private val context = activity.applicationContext

    override val account: com.mahyay.shared.ui.AccountService by lazy {
        (activity as? android.app.Activity)?.let { com.mahyay.shared.ui.CachedAccount(com.mahyay.app.account.FirebaseAccount(it)) } ?: com.mahyay.shared.ui.NoAccount
    }
    private val store = AdhanStore(context)

    override val isWeb = false
    override val fallbackToCairo = true
    override val legalBaseUrl = "https://mahyay.tech-bokra.com/"
    override val hijriCalendar: HijriCalendar = AndroidHijriCalendar
    override fun timeZone(): TimeZone = TimeZone.currentSystemDefault()

    override val location: GeoPoint?
        get() = store.location?.let { GeoPoint(it.latitude, it.longitude) }
    override val cityId: String? get() = store.locationCityId
    override fun calcSettings(): CalcSettings = store.calcSettings()

    private fun Prayer.engine(): AdhanPrayer = AdhanPrayer.entries.first { it.toDomain() == this }

    override fun mode(prayer: Prayer): AdhanMode = AdhanMode.valueOf(store.mode(prayer.engine()).name)
    override fun setMode(prayer: Prayer, mode: AdhanMode) = store.setMode(prayer.engine(), EngineMode.valueOf(mode.name))

    override val supportsVoices = true
    override var fullAdhanVoice: String
        get() = store.fullAdhanVoice
        set(value) { store.fullAdhanVoice = value }
    override var asrSchool: AsrSchool
        get() = store.asrSchool
        set(value) { store.asrSchool = value }
    override var hijriOffset: Int
        get() = store.hijriOffset
        set(value) { store.hijriOffset = value }
    override var calcMethod: CalcMethod?
        get() = store.calcMethod
        set(value) { store.calcMethod = value }

    override fun saveCity(city: Cities.City) = LocationFetcher.saveCity(context, city)
    override val adhanPreview = object : com.mahyay.shared.ui.AdhanPreviewer {
        override val playing get() = com.mahyay.app.adhan.AdhanPreview.playing
        override fun play(name: String) = com.mahyay.app.adhan.AdhanPreview.play(context, name)
        override fun stop() = com.mahyay.app.adhan.AdhanPreview.stop()
    }

    override fun settingsChanged(reason: String) = AdhanScheduler.scheduleAll(context, reason)
    override suspend fun fetchText(url: String): String = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    override val quranAudio: QuranAudio get() = audio(context)

    /** تفضيلات الواجهة في ملف منفصل عن AdhanStore، فلا تمسّ مفاتيح 1.3.1. */
    private val uiPrefs by lazy { context.getSharedPreferences(com.mahyay.app.widget.WidgetSkin.UI_PREFS, android.content.Context.MODE_PRIVATE) }
    override fun readPref(key: String): String? = uiPrefs.getString(key, null)

    override val appVersion: String by lazy {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    override fun writePref(key: String, value: String) {
        uiPrefs.edit().putString(key, value).apply()
        if (key == "ui.theme") com.mahyay.app.widget.WidgetSkin.refreshAll(context)
    }

    override fun adhanStatus(): StatusLevel = AdhanHealth.overall(AdhanHealth.checks(context)).toStatus()

    @Composable
    override fun rememberResumeTick(): Int {
        var tick by remember { mutableIntStateOf(0) }
        LifecycleResumeEffect(Unit) {
            tick++
            onPauseOrDispose { }
        }
        return tick
    }

    @Composable
    override fun rememberLocationRequester(onDone: (Boolean) -> Unit): () -> Unit {
        val main = remember { Handler(Looper.getMainLooper()) }
        val fetch = { LocationFetcher.fetchAndSave(context) { ok -> main.post { onDone(ok) } } }
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) fetch() else onDone(false)
        }
        return {
            if (LocationFetcher.hasPermission(context)) fetch()
            else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    @Composable
    override fun rememberImagePicker(onPicked: (String?) -> Unit): () -> Unit {
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) scope.launch { onPicked(withContext(Dispatchers.IO) { ReportImage.encode(context, uri) }) }
        }
        return { launcher.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    }

    @Composable
    override fun rememberCompass(): CompassState {
        val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
        val rotation = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
            ?: return CompassState.Unavailable
        val loc = location
        var state by remember { mutableStateOf<CompassState>(CompassState.NeedsCalibration) }
        val declination = remember(loc) {
            loc?.let {
                GeomagneticField(it.latitude.toFloat(), it.longitude.toFloat(), 0f, System.currentTimeMillis()).declination
            } ?: 0f
        }
        DisposableEffect(rotation, declination) {
            val matrix = FloatArray(9)
            val orientation = FloatArray(3)
            var accuracy = SensorManager.SENSOR_STATUS_UNRELIABLE
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(matrix, event.values)
                    SensorManager.getOrientation(matrix, orientation)
                    val magnetic = Math.toDegrees(orientation[0].toDouble())
                    // بعض الأجهزة لا تستدعي onAccuracyChanged لهذا الحساس؛ نقرأ الدقة من الحدث أيضاً.
                    accuracy = event.accuracy
                    state = if (accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) CompassState.NeedsCalibration
                    else CompassState.Heading(((magnetic + declination) + 360.0) % 360.0)
                }

                override fun onAccuracyChanged(sensor: Sensor, newAccuracy: Int) {
                    accuracy = newAccuracy
                    if (accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) state = CompassState.NeedsCalibration
                }
            }
            sensorManager.registerListener(listener, rotation, SensorManager.SENSOR_DELAY_UI)
            onDispose { sensorManager.unregisterListener(listener) }
        }
        return state
    }

    @Composable
    override fun BackHandler(enabled: Boolean, onBack: () -> Unit) =
        androidx.activity.compose.BackHandler(enabled, onBack)

    @Composable
    override fun KeepScreenOn() {
        val view = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.DisposableEffect(view) {
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = false }
        }
    }

    /** فحص صحة الأذان، وإرشاد الشركة المصنّعة، وإعادة الجدولة، وتجربة الأذان. */
    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    override fun AdhanControls(refresh: Int, onChanged: () -> Unit) {
        val ctx = context
        val checks = remember(refresh) { AdhanHealth.checks(ctx) }
        val overall = AdhanHealth.overall(checks)
        val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            AdhanScheduler.scheduleAll(ctx, "notification-permission")
            onChanged()
        }

        Text(
            when (overall) {
                HealthLevel.OK -> stringResource(R.string.adhan_health_ok)
                HealthLevel.WARN -> stringResource(R.string.adhan_health_warn)
                HealthLevel.BAD -> stringResource(R.string.adhan_health_bad)
            },
            style = MaterialTheme.typography.titleMedium,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checks.firstOrNull { it.id == "notifications" }?.level == HealthLevel.BAD
        ) {
            Button(onClick = { notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                Text(stringResource(R.string.allow_notifications))
            }
        }
        checks.forEach { HealthRow(it) }

        AdhanHealth.manufacturerTip(ctx)?.let { tip ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.device_tip_title), style = MaterialTheme.typography.titleSmall)
                    Text(tip, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    TextButton(onClick = {
                        if (!AdhanHealth.openManufacturerSettings(activity)) toast(R.string.open_settings_manually)
                    }) { Text(stringResource(R.string.open_device_settings)) }
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                AdhanScheduler.scheduleAll(ctx, "manual")
                onChanged()
                toast(R.string.rescheduled_toast)
            }) { Text(stringResource(R.string.reschedule_now)) }
            Button(onClick = {
                val exact = AdhanScheduler.scheduleTest(ctx, AdhanPrayer.DHUHR)
                toast(if (exact) R.string.test_toast_exact else R.string.test_toast_inexact, Toast.LENGTH_LONG)
            }) { Text(stringResource(R.string.test_adhan)) }
        }
    }

    @Composable
    private fun HealthRow(check: HealthCheck) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                StatusDot(check.level.toStatus())
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(check.title, style = MaterialTheme.typography.titleSmall)
                    Text(check.detail, style = MaterialTheme.typography.bodyMedium)
                    val fix = check.fix
                    if (fix != null && check.level != HealthLevel.OK) {
                        TextButton(onClick = {
                            try {
                                activity.startActivity(fix)
                            } catch (_: ActivityNotFoundException) {
                                toast(R.string.open_settings_manually)
                            }
                        }) { Text(check.fixLabel ?: stringResource(R.string.fix)) }
                    }
                }
            }
        }
    }

    private fun toast(res: Int, length: Int = Toast.LENGTH_SHORT) =
        Toast.makeText(activity, activity.getString(res), length).show()
}

private fun HealthLevel.toStatus(): StatusLevel = when (this) {
    HealthLevel.OK -> StatusLevel.OK
    HealthLevel.WARN -> StatusLevel.WARN
    HealthLevel.BAD -> StatusLevel.BAD
}

/** مشغّل واحد للتطبيق كله: يبقى مع الخدمة حين تُعاد الشاشة أو النشاط. */
private var sharedAudio: AndroidQuranAudio? = null

private fun audio(context: android.content.Context): AndroidQuranAudio =
    sharedAudio ?: AndroidQuranAudio(context).also { sharedAudio = it }
