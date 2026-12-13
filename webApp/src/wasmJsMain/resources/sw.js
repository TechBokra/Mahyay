// مَحيّاي — عامل الخدمة: يعمل التطبيق بلا إنترنت بعد أول فتح.
// الشبكة أولاً (فيصل كل تحديث فوراً)، والنسخة المحفوظة عند انقطاع الإنترنت.
// الملفات الكبيرة (.wasm) أسماؤها مُجزّأة ومخزّنة في المتصفح سنة، فالشبكة أولاً لا تعيد تنزيلها.
const CACHE = 'mahyay-v1';

self.addEventListener('install', (e) => {
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(['./', './index.html', './mahyay.js', './favicon.svg'])));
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
  e.respondWith(
    fetch(req)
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
