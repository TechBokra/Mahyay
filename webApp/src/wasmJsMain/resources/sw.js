// مَحيّاي — عامل الخدمة: يعمل التطبيق بلا إنترنت بعد أول فتح.
// الشبكة أولاً (فيصل كل تحديث فوراً)، والنسخة المحفوظة عند انقطاع الإنترنت.
// الملفات الكبيرة (.wasm) أسماؤها مُجزّأة ومخزّنة في المتصفح سنة، فالشبكة أولاً لا تعيد تنزيلها.
const CACHE = 'mahyay-dev';
// تملؤها CI من ملفات التوزيعة (webApp/precache.sh).
const PRECACHE = ['./', './index.html', './mahyay.js', './favicon.png'];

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
