// مَحيّاي — عامل الخدمة: يعمل التطبيق بلا إنترنت بعد أول فتح.
// الشبكة أولاً (فيصل كل تحديث فوراً)، والنسخة المحفوظة عند انقطاع الإنترنت.
// الملفات الكبيرة (.wasm) أسماؤها مُجزّأة ومخزّنة في المتصفح سنة، فالشبكة أولاً لا تعيد تنزيلها.
const CACHE = 'mahyay-7d029df5';
// تملؤها CI من ملفات التوزيعة (webApp/precache.sh).
const PRECACHE = ['./',"./54dd5bd13ef119943642.wasm","./bccfa839aa4b38489c76.wasm","./composeResources/com.mahyay.shared.ui.res/font/noto_sans_arabic_bold.ttf","./composeResources/com.mahyay.shared.ui.res/font/noto_sans_arabic_medium.ttf","./composeResources/com.mahyay.shared.ui.res/font/noto_sans_arabic_regular.ttf","./composeResources/com.mahyay.shared.ui.res/values/strings.commonMain.cvr","./delete-account.html","./favicon.svg","./icon-192.png","./icon-512.png","./icon-maskable-512.png","./index.html","./mahyay.js","./manifest.webmanifest","./privacy.html","./terms.html"];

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
  if (req.method !== 'GET' || new URL(req.url).origin !== self.location.origin) return;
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
