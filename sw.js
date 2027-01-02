// مَحيّاي — عامل الخدمة: يعمل التطبيق بلا إنترنت بعد أول فتح.
// الشبكة أولاً (فيصل كل تحديث فوراً)، والنسخة المحفوظة عند انقطاع الإنترنت.
// الملفات الكبيرة (.wasm) أسماؤها مُجزّأة ومخزّنة في المتصفح سنة، فالشبكة أولاً لا تعيد تنزيلها.
const CACHE = 'mahyay-04250ec5';
// تملؤها CI من ملفات التوزيعة (webApp/precache.sh).
const PRECACHE = ['./',"./7ddf826b2006c64d1757.wasm","./account.js","./bccfa839aa4b38489c76.wasm","./boot-account.js","./boot.js","./composeResources/com.mahyay.shared.ui.res/drawable/ic_beads.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_bell.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_book.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_calendar.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_check.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_chevron_back.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_clock.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_compass.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_cross.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_headphones.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_heart.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_home.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_info.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_moon.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_more.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_mosque.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_palm.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_pause.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_person.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_pin.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_play.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_search.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_settings.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_skip_next.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_skip_prev.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_star.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_sun.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_target.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_theme.xml","./composeResources/com.mahyay.shared.ui.res/drawable/ic_trash.xml","./composeResources/com.mahyay.shared.ui.res/drawable/mahyay_logo.png","./composeResources/com.mahyay.shared.ui.res/files/adhkar/adhkar.json","./composeResources/com.mahyay.shared.ui.res/files/legal/privacy.txt","./composeResources/com.mahyay.shared.ui.res/files/legal/terms.txt","./composeResources/com.mahyay.shared.ui.res/files/nawafil/nawafil.json","./composeResources/com.mahyay.shared.ui.res/files/occasions/occasions-approved.json","./composeResources/com.mahyay.shared.ui.res/files/prayers/sunan.json","./composeResources/com.mahyay.shared.ui.res/files/quran/madani-lines.tsv","./composeResources/com.mahyay.shared.ui.res/files/quran/mutashabihat.json","./composeResources/com.mahyay.shared.ui.res/files/quran/qul-metadata.json","./composeResources/com.mahyay.shared.ui.res/files/quran/quran-marks.tsv","./composeResources/com.mahyay.shared.ui.res/files/quran/quran-simple-clean.txt","./composeResources/com.mahyay.shared.ui.res/files/quran/quran-uthmani.txt","./composeResources/com.mahyay.shared.ui.res/files/quran/shamarly-lines.tsv","./composeResources/com.mahyay.shared.ui.res/files/quran/similar-ayah.json","./composeResources/com.mahyay.shared.ui.res/files/quran/surah-info.jsonl","./composeResources/com.mahyay.shared.ui.res/files/quran/topics-ar.json","./composeResources/com.mahyay.shared.ui.res/files/tafsir/mukhtasar-ar.jsonl","./composeResources/com.mahyay.shared.ui.res/files/tafsir/wajiz-ar.jsonl","./composeResources/com.mahyay.shared.ui.res/font/amiri_quran.ttf","./composeResources/com.mahyay.shared.ui.res/font/digital_khatt_v1.otf","./composeResources/com.mahyay.shared.ui.res/font/noto_sans_arabic_bold.ttf","./composeResources/com.mahyay.shared.ui.res/font/noto_sans_arabic_medium.ttf","./composeResources/com.mahyay.shared.ui.res/font/noto_sans_arabic_regular.ttf","./composeResources/com.mahyay.shared.ui.res/values/strings.commonMain.cvr","./config.js","./config/prayer-methods.json","./delete-account.html","./favicon.png","./icon-192.png","./icon-512.png","./icon-maskable-512.png","./index.html","./mahyay.js","./manifest.webmanifest","./privacy.html","./terms.html"];

self.addEventListener('install', (e) => {
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(PRECACHE)));
  self.skipWaiting();
});

self.addEventListener('activate', (e) => {
  e.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim()),
  );
});

self.addEventListener('fetch', (e) => {
  const req = e.request;
  if (req.method !== 'GET') return;
  // مكتبة الحساب من Google: رقم الإصدار في المسار، فالمحفوظ لا يتغيّر ويكفي بلا إنترنت.
  if (req.url.startsWith('https://www.gstatic.com/firebasejs/')) {
    e.respondWith(caches.match(req.url).then((hit) => hit || fetch(req.url, { mode: 'cors' }).then((res) => {
      if (res.ok) { const copy = res.clone(); caches.open(CACHE).then((c) => c.put(req.url, copy)); }
      return res;
    })));
    return;
  }
  if (new URL(req.url).origin !== self.location.origin) return;
  // لوحة التحكم خارج التطبيق: لا تُحفظ ولا تُعرض بلا إنترنت.
  if (new URL(req.url).pathname.startsWith('/admin')) return;
  // ما ليس .wasm أسماؤه ثابتة بين النسخ (index، mahyay.js، ملفات النصوص والخطوط)،
  // فيُراجَع مع الخادم دائماً حتى لو حفظ المتصفح نسخة قديمة.
  const fresh = new URL(req.url).pathname.endsWith('.wasm') ? req : new Request(req, { cache: 'no-cache' });
  e.respondWith(
    fetch(fresh)
      .then((res) => {
        if (res.ok) {
          const copy = res.clone();
          caches.open(CACHE).then((c) => c.put(req, copy));
        }
        return res;
      })
      .catch(() => caches.match(req).then((hit) => hit || caches.match('./index.html'))),
  );
});
