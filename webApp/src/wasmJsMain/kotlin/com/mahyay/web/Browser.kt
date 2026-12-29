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

/** إزاحة المنطقة [id] بالدقائق عند [ms] حسب قاعدة المتصفح، أو NaN إن تعذّر. */
internal fun intlOffsetMinutes(id: String, ms: Double): Double = js("""(() => {
  try {
    const part = new Intl.DateTimeFormat('en-US', { timeZone: id, timeZoneName: 'longOffset' })
      .formatToParts(new Date(ms)).find(p => p.type === 'timeZoneName');
    if (!part) return NaN;
    const m = /^GMT(?:([+\-\u2212])(\d{1,2}):(\d{2}))?$/.exec(part.value);
    if (!m) return NaN;
    if (!m[1]) return 0;
    const v = parseInt(m[2], 10) * 60 + parseInt(m[3], 10);
    return m[1] === '+' ? v : -v;
  } catch (e) { return NaN; }
})()""")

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

/** 0 = لا بوصلة، 1 = deviceorientationabsolute (كروم أندرويد)، 2 = iOS يحتاج إذناً بلمسة. */
internal fun compassSupport(): Int = js(
    """(() => {
        if (typeof window.DeviceOrientationEvent === 'undefined') return 0;
        if (typeof DeviceOrientationEvent.requestPermission === 'function') return 2;
        if ('ondeviceorientationabsolute' in window) return 1;
        return 0;
    })()""",
)

/** iOS: يطلب إذن الحركة والاتجاه، ويستدعي [onResult] بالنتيجة. */
internal fun compassRequestPermission(onResult: (Boolean) -> Unit) {
    js(
        """
        DeviceOrientationEvent.requestPermission()
            .then((r) => onResult(r === 'granted'))
            .catch(() => onResult(false));
        """,
    )
}

/**
 * يبدأ الاستماع لاتجاه الجهاز (مغناطيسي، والهاتف عمودي). iOS: webkitCompassHeading مع دقته؛
 * أندرويد: alpha من deviceorientationabsolute عكس عقارب الساعة من الشمال.
 */
internal fun compassStart(onHeading: (Double) -> Unit, onCalibrate: () -> Unit) {
    js(
        """
        const h = (e) => {
            if (typeof e.webkitCompassHeading === 'number') {
                if (e.webkitCompassAccuracy < 0 || e.webkitCompassAccuracy > 20) { onCalibrate(); return; }
                onHeading(e.webkitCompassHeading);
                return;
            }
            if (e.absolute && e.alpha !== null) onHeading((360 - e.alpha) % 360);
        };
        const ev = ('ondeviceorientationabsolute' in window) ? 'deviceorientationabsolute' : 'deviceorientation';
        window.addEventListener(ev, h, true);
        window.__mahyayCompass = { ev: ev, h: h };
        """,
    )
}

internal fun compassStop() {
    js("if (window.__mahyayCompass) { window.removeEventListener(window.__mahyayCompass.ev, window.__mahyayCompass.h, true); window.__mahyayCompass = null; }")
}

// ── الاستماع (M05) ──

/** طلب نصي بـ fetch. */
internal fun fetchTextJs(url: String, onOk: (String) -> Unit, onFail: (String) -> Unit) {
    js(
        """
        fetch(url, { headers: { 'Accept': 'application/json' } })
          .then((r) => { if (!r.ok) throw new Error('HTTP ' + r.status); return r.text(); })
          .then((t) => onOk(t))
          .catch((e) => onFail(String(e)));
        """,
    )
}

/** مشغّل واحد للصفحة: عنصر audio مع عدّاد للانتهاء وعلَم للخطأ، و Media Session لأزرار النظام. */
internal fun audioPlay(url: String, title: String, artist: String) = audioPlayRange(url, title, artist, 0.0, 0.0, true)

/** [end] = 0 حتى آخر الملف. الملف المفتوح نفسه لا يُحمّل من جديد إلا مع [reload]. */
internal fun audioPlayRange(url: String, title: String, artist: String, start: Double, end: Double, reload: Boolean) {
    js(
        """
        let a = window.__mahyayAudio;
        if (!a) {
          a = new Audio();
          a.preload = 'auto';
          a.__ended = 0; a.__error = false; a.__waiting = false; a.__stopAt = 0; a.__seek = 0;
          a.addEventListener('ended', () => { a.__stopAt = 0; a.__ended++; });
          a.addEventListener('error', () => { a.__error = true; a.__waiting = false; });
          a.addEventListener('waiting', () => { a.__waiting = true; });
          a.addEventListener('playing', () => { a.__waiting = false; a.__error = false; });
          a.addEventListener('canplay', () => { a.__waiting = false; });
          a.addEventListener('loadedmetadata', () => { if (a.__seek) { a.currentTime = a.__seek; a.__seek = 0; } });
          setInterval(() => {
            if (a.__stopAt && !a.paused && !a.seeking && !a.__seek && a.currentTime * 1000 >= a.__stopAt) { a.__stopAt = 0; a.pause(); a.__ended++; }
          }, 30);
          window.__mahyayAudio = a;
        }
        const same = !reload && a.getAttribute('src') === url && a.readyState >= 1 && !a.error;
        a.__error = false; a.__waiting = !same;
        if (same) { a.__seek = 0; a.currentTime = start / 1000; }
        else { a.__seek = start / 1000; a.src = url; }
        a.__stopAt = end;
        a.play().catch(() => { a.__waiting = false; });
        try {
          if ('mediaSession' in navigator) {
            navigator.mediaSession.metadata = new MediaMetadata({ title: title, artist: artist, album: 'مَحيّاي' });
          }
        } catch (e) {}
        """,
    )
}

internal fun audioPause() { js("window.__mahyayAudio && window.__mahyayAudio.pause()") }

internal fun audioResume() { js("window.__mahyayAudio && window.__mahyayAudio.play().catch(() => {})") }

internal fun audioStop() {
    js("""(() => { const a = window.__mahyayAudio; if (!a) return; a.pause(); a.removeAttribute('src'); a.load(); })()""")
}

internal fun audioSeek(ms: Double) {
    js("""(() => { const a = window.__mahyayAudio; if (a) a.currentTime = ms / 1000; })()""")
}

internal fun audioSrc(): String = js("(window.__mahyayAudio && window.__mahyayAudio.getAttribute('src')) || ''")
internal fun audioPaused(): Boolean = js("!window.__mahyayAudio || window.__mahyayAudio.paused")
internal fun audioWaiting(): Boolean = js("!!(window.__mahyayAudio && window.__mahyayAudio.__waiting)")
internal fun audioErrored(): Boolean = js("!!(window.__mahyayAudio && window.__mahyayAudio.__error)")
internal fun audioEndedCount(): Int = js("(window.__mahyayAudio && window.__mahyayAudio.__ended) || 0")
internal fun audioPositionMs(): Double = js("window.__mahyayAudio ? window.__mahyayAudio.currentTime * 1000 : 0")
internal fun audioDurationMs(): Double =
    js("(window.__mahyayAudio && isFinite(window.__mahyayAudio.duration)) ? window.__mahyayAudio.duration * 1000 : 0")

// ── الحساب (account.js) ──

internal fun accountConfigured(): Boolean = js("!!window.MahyayAccount")
internal fun accountGoogleAllowed(): Boolean = js("!!window.MahyayGoogleAllowed")
internal fun accountWatch(onUser: (String) -> Unit) {
    js("window.MahyayAccount.then((a) => a.watch((u) => onUser(JSON.stringify(u ?? null)))).catch((e) => console.warn('account', e))")
}
internal fun accountCall(op: String, args: String, onOk: (String) -> Unit, onFail: (String) -> Unit) {
    js("window.MahyayAccount.then((a) => a.call(op, JSON.parse(args))).then((r) => onOk(JSON.stringify(r ?? null)), (e) => onFail(String((e && e.code) || e)))")
}

// ── سلوك المتصفح ──

/** يستدعي [onBack] عند زر رجوع المتصفح. حالة واحدة في السجل تكفي ما دام في التطبيق ما يُرجع منه. */
internal fun historyListen(onBack: () -> Unit) {
    js("window.addEventListener('popstate', () => { if (window.__mahyaySkipPop) { window.__mahyaySkipPop = false; return; } onBack(); })")
}
internal fun historyArm() { js("history.pushState({ mahyay: 1 }, '')") }
internal fun historyDisarm() { js("(() => { window.__mahyaySkipPop = true; history.back(); })()") }
internal fun later(ms: Int, run: () -> Unit) { js("setTimeout(() => run(), ms)") }

/** عودة المستخدم إلى الصفحة: تبويب صار ظاهراً. */
internal fun onVisible(run: () -> Unit) { js("document.addEventListener('visibilitychange', () => { if (!document.hidden) run(); })") }

/** لون شريط المتصفح وخلفية الصفحة مع مظهر التطبيق. */
internal fun pageTheme(dark: Boolean) {
    js("(() => { const c = dark ? '#26483E' : '#F5F8F5'; document.documentElement.style.background = c; document.body.style.background = c; const m = document.querySelector('meta[name=theme-color]'); if (m) m.content = dark ? '#26483E' : '#0B4F38'; })()")
}

/** صورة من جهاز المستخدم، مصغّرة JPEG بصيغة data URL، أو نص فارغ إن تعذّرت. الحد كما في أندرويد. */
internal fun pickImage(maxSide: Int, maxChars: Int, onPicked: (String) -> Unit) {
    js(
        """
        const i = document.createElement('input');
        i.type = 'file'; i.accept = 'image/*';
        i.onchange = async () => {
            const f = i.files && i.files[0]; if (!f) return;
            try {
                const b = await createImageBitmap(f);
                let side = maxSide, url = '';
                for (let n = 0; n < 5; n++) {
                    const k = Math.min(1, side / Math.max(b.width, b.height));
                    const c = document.createElement('canvas');
                    c.width = Math.max(1, Math.round(b.width * k)); c.height = Math.max(1, Math.round(b.height * k));
                    const g = c.getContext('2d'); g.fillStyle = '#fff'; g.fillRect(0, 0, c.width, c.height); g.drawImage(b, 0, 0, c.width, c.height);
                    url = c.toDataURL('image/jpeg', 0.8);
                    if (url.length <= maxChars) break;
                    side = Math.round(side * 0.75); url = '';
                }
                onPicked(url);
            } catch (e) { onPicked(''); }
        };
        i.click();
        """,
    )
}
