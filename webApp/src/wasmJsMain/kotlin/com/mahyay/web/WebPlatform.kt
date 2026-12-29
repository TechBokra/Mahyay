package com.mahyay.web

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.mahyay.core.domain.Cities
import com.mahyay.core.domain.HijriCalendar
import com.mahyay.core.domain.TimeZoneCountry
import com.mahyay.core.model.AdhanMode
import com.mahyay.core.model.AsrSchool
import com.mahyay.core.model.CalcMethod
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.HijriDate
import com.mahyay.core.model.Prayer
import com.mahyay.shared.ui.CompassState
import com.mahyay.shared.ui.MahyayPlatform
import com.mahyay.shared.ui.QuranAudio
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import com.mahyay.shared.ui.StatusLevel
import com.mahyay.shared.ui.WebAdhanNotice
import kotlinx.datetime.FixedOffsetTimeZone
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.offsetAt
import kotlin.time.Clock
import kotlinx.datetime.number

/**
 * الويب خلف واجهة المنصة: الإعدادات في localStorage على هذا المتصفح فقط،
 * والموقع من المتصفح، ولا أذان في الخلفية.
 */
class WebPlatform : MahyayPlatform {
    override val isDevBuild = false
    override val isWeb = true
    override val fallbackToCairo = false
    override val legalBaseUrl = ""

    override val hijriCalendar = HijriCalendar { date ->
        val code = umalqura(date.year, date.month.number, date.day)
        check(code != 0) { "Intl islamic-umalqura unsupported" }
        HijriDate(code / 10000, code / 100 % 100, code % 100)
    }

    private val zone: TimeZone by lazy {
        zoneFor(browserTimeZone()) ?: TimeZone.currentSystemDefault()
    }

    override fun timeZone(): TimeZone = zone

    /**
     * قاعدة المناطق في @js-joda/timezone قد تتأخر عن قرارات الدول (المغرب عاد إلى GMT في 20/09/2026).
     * المتصفح يتحدّث مع نظامه، فإن اختلف إزاحته الآن عن js-joda نعتمد إزاحة المتصفح الثابتة.
     */
    override fun zoneFor(id: String): TimeZone? {
        val tz = runCatching { TimeZone.of(id) }.getOrNull() ?: return null
        val now = Clock.System.now()
        val intl = intlOffsetMinutes(id, now.toEpochMilliseconds().toDouble())
        if (intl.isNaN()) return tz
        val browserSeconds = intl.toInt() * 60
        return if (browserSeconds == tz.offsetAt(now).totalSeconds) tz
        else FixedOffsetTimeZone(UtcOffset(seconds = browserSeconds))
    }

    private fun get(key: String): String? = storageGet("mahyay.$key")
    private fun put(key: String, value: String?) {
        if (value == null) storageRemove("mahyay.$key") else storageSet("mahyay.$key", value)
    }

    override val location: GeoPoint?
        get() {
            val lat = get("lat")?.toDoubleOrNull() ?: return null
            val lng = get("lng")?.toDoubleOrNull() ?: return null
            return runCatching { GeoPoint(lat, lng) }.getOrNull()
        }

    private fun saveLocation(point: GeoPoint, cityId: String?, country: String?) {
        put("lat", point.latitude.toString())
        put("lng", point.longitude.toString())
        put("city", cityId)
        put("country", country)
    }

    override val cityId: String? get() = get("city")

    override fun calcSettings(): CalcSettings = CalcSettings(
        countryCode = get("country") ?: TimeZoneCountry.countryFor(browserTimeZone()),
        method = calcMethod,
        asr = asrSchool,
        hijriOffset = hijriOffset,
    )

    override fun mode(prayer: Prayer): AdhanMode =
        get("mode.${prayer.name}")?.let { runCatching { AdhanMode.valueOf(it) }.getOrNull() } ?: AdhanMode.TAKBIR

    override fun setMode(prayer: Prayer, mode: AdhanMode) = put("mode.${prayer.name}", mode.name)

    override val supportsVoices = false
    override var fullAdhanVoice: String
        get() = get("voice") ?: "adhan_full_mahyay"
        set(value) = put("voice", value)
    override var asrSchool: AsrSchool
        get() = get("asr")?.let { runCatching { AsrSchool.valueOf(it) }.getOrNull() } ?: AsrSchool.SHAFI
        set(value) = put("asr", value.name)
    override var calcMethod: CalcMethod?
        get() = get("method")?.let { runCatching { CalcMethod.valueOf(it) }.getOrNull() }
        set(value) = put("method", value?.name)
    override var hijriOffset: Int
        get() = get("hijri")?.toIntOrNull()?.coerceIn(-1, 1) ?: 0
        set(value) = put("hijri", value.coerceIn(-1, 1).toString())

    override fun saveCity(city: Cities.City) = saveLocation(city.point, city.id, city.countryCode)

    override fun settingsChanged(reason: String) = Unit

    override suspend fun fetchText(url: String): String = suspendCancellableCoroutine { cont ->
        fetchTextJs(url, onOk = { if (cont.isActive) cont.resume(it) }, onFail = { if (cont.isActive) cont.resumeWithException(IllegalStateException(it)) })
    }

    override val quranAudio: QuranAudio get() = WebQuranAudio

    override fun readPref(key: String): String? = get("ui.$key")
    override fun writePref(key: String, value: String) = put("ui.$key", value)

    override fun adhanStatus() = StatusLevel.OK

    /** عودة إلى التبويب: تُعاد قراءة اليوم والسجل. */
    @Composable
    override fun rememberResumeTick(): Int = visits.value

    @Composable
    override fun rememberImagePicker(onPicked: (String?) -> Unit): (() -> Unit) {
        val latest by rememberUpdatedState(onPicked)
        return { pickImage(1600, 400_000) { latest(it.ifEmpty { null }) } }
    }

    @Composable
    override fun rememberLocationRequester(onDone: (Boolean) -> Unit): () -> Unit = {
        geolocate(
            onOk = { lat, lng ->
                val point = GeoPoint(lat, lng)
                val near = Cities.nearest(point)
                // الدولة من أقرب مدينة معروفة، وإلا من المنطقة الزمنية للمتصفح.
                saveLocation(point, null, near?.countryCode)
                onDone(true)
            },
            onFail = { onDone(false) },
        )
    }

    /**
     * بوصلة متصفح الهاتف. تبدأ «غير متاحة» حتى يصل أول قياس، فكمبيوتر بلا حساس يبقى على رسالة الزاوية.
     * الاتجاه مغناطيسي بلا تصحيح الانحراف، فيُعلَّم تقريبياً.
     */
    @Composable
    override fun rememberCompass(): CompassState {
        val support = remember { compassSupport() }
        var granted by remember { mutableStateOf(support == 1) }
        var state by remember { mutableStateOf<CompassState>(CompassState.Unavailable) }
        if (support == 0) return CompassState.Unavailable
        if (!granted) {
            return CompassState.NeedsPermission { compassRequestPermission { ok -> granted = ok } }
        }
        DisposableEffect(Unit) {
            compassStart(
                onHeading = { deg -> state = CompassState.Heading(deg, approximate = true) },
                onCalibrate = { state = CompassState.NeedsCalibration },
            )
            onDispose { compassStop() }
        }
        return state
    }

    @Composable
    override fun AdhanControls(refresh: Int, onChanged: () -> Unit) = WebAdhanNotice()

    /** زر رجوع المتصفح: آخر من سجّل نفسه يُستدعى، كما في أندرويد. */
    @Composable
    override fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
        val latest by rememberUpdatedState(onBack)
        if (enabled) DisposableEffect(Unit) {
            val entry = { latest() }
            WebBack.add(entry)
            onDispose { WebBack.remove(entry) }
        }
    }

    override fun themeApplied(dark: Boolean) = pageTheme(dark)
    override val account: com.mahyay.shared.ui.AccountService = com.mahyay.shared.ui.CachedAccount(WebAccount(::displayZoneOrBrowser))
    private fun displayZoneOrBrowser(): TimeZone = zone

    private companion object {
        val visits = androidx.compose.runtime.mutableIntStateOf(0).also { s -> onVisible { s.intValue++ } }
    }
}
