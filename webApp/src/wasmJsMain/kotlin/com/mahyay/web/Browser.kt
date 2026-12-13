package com.mahyay.web

// واجهات المتصفح التي تحتاجها نسخة الويب، عبر js() في Kotlin/Wasm.

/** قاعدة المناطق الزمنية لـ kotlinx-datetime. يكفي أن يُشار إليها ليحمّلها webpack. */
@JsModule("@js-joda/timezone")
external object JsJodaTimeZoneModule

// التخزين قد يُرفض (إطار محمي أو وضع خاص)؛ عندها تعمل الصفحة بإعدادات الجلسة فقط ولا تتوقف.
internal fun storageGet(key: String): String? =
    js("(() => { try { return window.localStorage.getItem(key); } catch (e) { return (window.__mahyay || {})[key] ?? null; } })()")

internal fun storageSet(key: String, value: String) {
    js("try { window.localStorage.setItem(key, value); } catch (e) { (window.__mahyay = window.__mahyay || {})[key] = value; }")
}

internal fun storageRemove(key: String) {
    js("try { window.localStorage.removeItem(key); } catch (e) { if (window.__mahyay) delete window.__mahyay[key]; }")
}

/** اسم المنطقة الزمنية للمتصفح، مثل Africa/Cairo. */
internal fun browserTimeZone(): String = js("Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC'")

/**
 * تاريخ أم القرى من Intl (التقويم islamic-umalqura المدمج في المتصفحات)، مرمَّزاً في عدد واحد:
 * سنة×10000 + شهر×100 + يوم، أو 0 إن لم يدعمه المتصفح.
 */
internal fun umalqura(year: Int, month: Int, day: Int): Int = js(
    """(() => {
        try {
            const f = new Intl.DateTimeFormat('en-u-ca-islamic-umalqura-nu-latn',
                { year: 'numeric', month: 'numeric', day: 'numeric', timeZone: 'UTC' });
            const parts = f.formatToParts(new Date(Date.UTC(year, month - 1, day)));
            const get = (t) => parseInt(parts.find((p) => p.type === t).value, 10);
            return get('year') * 10000 + get('month') * 100 + get('day');
        } catch (e) { return 0; }
    })()""",
)

/** موقع تقريبي من المتصفح بعد موافقة المستخدم. */
internal fun geolocate(onOk: (Double, Double) -> Unit, onFail: () -> Unit) {
    js(
        """
        if (!navigator.geolocation) { onFail(); return; }
        navigator.geolocation.getCurrentPosition(
            (p) => onOk(p.coords.latitude, p.coords.longitude),
            () => onFail(),
            { enableHighAccuracy: false, timeout: 15000, maximumAge: 600000 });
        """,
    )
}
