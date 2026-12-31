package com.mahyay.shared.ui

import androidx.compose.runtime.Composable
import com.mahyay.core.domain.Cities
import com.mahyay.core.domain.HijriCalendar
import com.mahyay.core.model.AdhanMode
import com.mahyay.core.model.AsrSchool
import com.mahyay.core.model.CalcMethod
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.Prayer
import kotlinx.datetime.TimeZone

enum class StatusLevel { OK, WARN, BAD }

/** حالة البوصلة كما تراها الشاشة. في حالة المعايرة لا يُعرض سهم قد يكون خاطئاً. */
sealed interface CompassState {
    data object Unavailable : CompassState
    data object NeedsCalibration : CompassState

    /** iOS Safari: الإذن لا يُطلب إلا بلمسة من المستخدم. */
    data class NeedsPermission(val request: () -> Unit) : CompassState

    /** [approximate]: اتجاه مغناطيسي بلا تصحيح الانحراف (بوصلة المتصفح)، فقد يخطئ بضع درجات. */
    data class Heading(val trueDegrees: Double, val approximate: Boolean = false) : CompassState
}

/** تشغيل صوت أذان للتجربة. الاسم اسم ملفه: adhan_full… أو takbir. */
interface AdhanPreviewer {
    val playing: kotlinx.coroutines.flow.StateFlow<String?>
    fun play(name: String)
    fun stop()
}

/**
 * ما يختلف بين أندرويد والويب. الشاشات المشتركة لا تعرف غير هذه الواجهة.
 * كل تغيير في الإعدادات يمرّ بـ [settingsChanged] لتعيد المنصة الجدولة (أندرويد) أو لا شيء (الويب).
 */
interface MahyayPlatform {
    val isDevBuild: Boolean

    /** الويب: يُحمَّل الخط العربي من الموارد، ولا أذان في الخلفية. */
    val isWeb: Boolean

    /**
     * بلا موقع: أندرويد يحسب للقاهرة (حماية مستخدمي 1.3.1 من صمت الأذان)، والويب لا يعرض رقماً
     * حتى تُختار مدينة («لا رقم غير محسوب»).
     */
    val fallbackToCairo: Boolean

    /** أصل صفحات الخصوصية والشروط: نسبي في الويب، والنطاق المنشور في أندرويد. */
    val legalBaseUrl: String

    val hijriCalendar: HijriCalendar
    fun timeZone(): TimeZone

    /** منطقة زمنية بمعرّفها؛ الويب يصحّحها إن كانت قاعدة المناطق المدمجة أقدم من المتصفح. */
    fun zoneFor(id: String): TimeZone? = runCatching { TimeZone.of(id) }.getOrNull()

    // ── الإعدادات ──
    val location: GeoPoint?
    val cityId: String?
    fun calcSettings(): CalcSettings
    fun mode(prayer: Prayer): AdhanMode
    fun setMode(prayer: Prayer, mode: AdhanMode)

    /** هل للمنصة أصوات أذان كامل يختار منها المستخدم؟ */
    val supportsVoices: Boolean
    var fullAdhanVoice: String

    /** تجربة أصوات الأذان قبل اختيارها. null حيث لا أذان (الويب). */
    val adhanPreview: AdhanPreviewer? get() = null
    var asrSchool: AsrSchool
    var hijriOffset: Int

    /** طريقة الحساب التي اختارها المستخدم؛ null = حسب الدولة آلياً. */
    var calcMethod: CalcMethod?
    fun saveCity(city: Cities.City)
    fun settingsChanged(reason: String)

    // ── تفضيلات الواجهة (موضع القراءة، حجم الخط…) ──
    fun readPref(key: String): String?
    fun writePref(key: String, value: String)

    // ── الاستماع ──

    /** طلب نصي عبر الشبكة (واجهة MP3Quran). يرمي استثناءً عند الفشل. */
    suspend fun fetchText(url: String): String

    val quranAudio: QuranAudio

    /** حال الأذان على هذا الجهاز، لبطاقة الرئيسية. */
    fun adhanStatus(): StatusLevel

    // ── ما يحتاج Compose من المنصة ──

    /** يزيد كلما عاد المستخدم إلى التطبيق (بعد الإعدادات مثلاً) لتُعاد قراءة الحالة. */
    @Composable
    fun rememberResumeTick(): Int

    /** يعيد دالة تطلب الإذن عند الحاجة ثم تحدد الموقع وتحفظه، وتستدعي [onDone] بالنتيجة. */
    @Composable
    fun rememberLocationRequester(onDone: (Boolean) -> Unit): () -> Unit

    /**
     * اختيار صورة واحدة من معرض الجهاز بلا إذن وصول للملفات. تعود مصغّرة JPEG بصيغة data URL، أو null إن تعذّرت.
     * القيمة null للدالة نفسها: المنصة لا تدعم الإرفاق.
     */
    @Composable
    fun rememberImagePicker(onPicked: (String?) -> Unit): (() -> Unit)? = null

    @Composable
    fun rememberCompass(): CompassState

    /** قسم خاص بالمنصة في شاشة الصلاة: فحص صحة الأذان وتجربته في أندرويد، وتنبيه حدود الويب في الويب. */
    @Composable
    fun AdhanControls(refresh: Int, onChanged: () -> Unit)

    @Composable
    fun BackHandler(enabled: Boolean, onBack: () -> Unit)

    /** يُبقي الشاشة مضاءة ما دام ظاهراً (التلقين: المستخدم يردّد ولا يلمس الهاتف). */
    @Composable
    fun KeepScreenOn() {}

    /**
     * وضع الطفل. مقفول في كل النسخ (قرار صاحب المنتج 2026-12-29): التطبيق معلن في Play من 13 سنة.
     * إن عاد: الصلوات الخمس أساس ظاهر، والاتفاق مع الوالد على الصلاة في وقتها لا على عددها.
     */
    val kidsMode: Boolean get() = false

    /** المظهر الفعلي تغيّر (لون شريط المتصفح في الويب). */
    fun themeApplied(dark: Boolean) = Unit

    /** الحساب الاختياري. الافتراضي: غير متاح. */
    val account: AccountService get() = NoAccount

    /** رقم الإصدار للعرض في «عن التطبيق»؛ فارغ حيث لا يتوفر (الويب). */
    val appVersion: String get() = ""
}

/** القاهرة عند غياب الموقع، كما كان 1.3.1 يفعل، والشاشة تقول ذلك صراحة. */
val CAIRO = GeoPoint(30.0444, 31.2357)
