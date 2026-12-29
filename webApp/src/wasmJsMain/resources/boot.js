// قبل التطبيق: المظهر المحفوظ وشاشة التحميل. في ملف لا في الصفحة، لأن سياسة المحتوى تمنع السكربت المضمّن.
// المظهر المحفوظ قبل أن يعمل التطبيق، فلا تومض الصفحة بيضاء.
(function () {
    var t = null;
    try { t = localStorage.getItem('mahyay.ui.ui.theme'); } catch (e) {}
    var dark = t === 'dark' || (t !== 'light' && matchMedia('(prefers-color-scheme: dark)').matches);
    if (dark) document.documentElement.style.background = document.body.style.background = document.getElementById('splash').style.background = '#26483E';
    // تُزال حين ترسم الواجهة أول إطار.
    var app = document.getElementById('composeApp'), splash = document.getElementById('splash');
    var timer = setInterval(function () {
        var root = app.shadowRoot || app;
        if (!root.querySelector('canvas')) return;
        clearInterval(timer);
        setTimeout(function () { splash.style.opacity = 0; setTimeout(function () { splash.remove(); }, 350); }, 250);
    }, 100);
})();
