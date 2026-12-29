package com.mahyay.web

/**
 * زر رجوع المتصفح. ما دام في التطبيق ما يُرجع منه تُضاف حالة واحدة إلى سجل المتصفح، فيُستهلك الرجوع داخل التطبيق
 * بدل الخروج منه. وإن رجع المستخدم من داخل التطبيق تُسحب الحالة، فلا يبقى رجوع بلا أثر.
 */
internal object WebBack {
    private val handlers = mutableListOf<() -> Unit>()
    private var armed = false
    private var pending = false

    init {
        historyListen {
            armed = false
            handlers.lastOrNull()?.invoke()
            settle()
        }
    }

    fun add(h: () -> Unit) { handlers += h; settle() }
    fun remove(h: () -> Unit) { handlers -= h; settle() }

    /** بعد أن تستقر الشاشة: التبديل بين شاشتين يزيل مستمعاً ويضيف آخر في اللحظة نفسها. */
    private fun settle() {
        if (pending) return
        pending = true
        later(120) {
            pending = false
            if (handlers.isNotEmpty() && !armed) { armed = true; historyArm() }
            else if (handlers.isEmpty() && armed) { armed = false; historyDisarm() }
        }
    }
}
