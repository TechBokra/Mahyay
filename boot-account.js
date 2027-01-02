// الحساب ثم العمل بلا إنترنت.
// الحساب اختياري: يُحمَّل مع الصفحة إن كانت النسخة مضبوطة، ولا يوقف التطبيق إن تعذّر.
if (window.MAHYAY_FIREBASE && window.MAHYAY_FIREBASE.apiKey) {
    window.MahyayAccount = import('./account.js').then(function (m) {
        m.googleAllowed(window.MAHYAY_FIREBASE).then(function (ok) { window.MahyayGoogleAllowed = ok; }).catch(function () {});
        return m.start(window.MAHYAY_FIREBASE);
    });
    window.MahyayAccount.catch(function () {});
}
// العمل بلا إنترنت؛ بعض البيئات (إطار محمي) ترفضه، فلا يوقف شيئاً.
try {
    if ('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js').catch(() => {});
} catch (e) {}
