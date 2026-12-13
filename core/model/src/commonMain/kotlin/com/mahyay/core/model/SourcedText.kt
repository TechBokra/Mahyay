package com.mahyay.core.model

/**
 * نص شرعي منقول حرفياً من مصدره الأصلي، ولا يُؤلَّف ولا يُلخَّص.
 * [sourceId] يشير إلى سجل المصادر (content/LICENSES.md وصفحة «التوثيق والمصادر» في M03)،
 * و[reference] موضع النص في المصدر (رقم الحديث، أو رقم الفتوى، أو الصفحة).
 */
data class SourcedText(val text: String, val sourceId: String, val reference: String) {
    init {
        require(text.isNotBlank()) { "empty text" }
        require(sourceId.isNotBlank()) { "a religious text needs a sourceId" }
        require(reference.isNotBlank()) { "a religious text needs its reference in the source" }
    }
}

/** السنن الرواتب لصلاة: العدد قبلها وبعدها مع النص الذي يثبته. */
data class Rawatib(val before: Int, val after: Int, val evidence: SourcedText) {
    init {
        require(before >= 0 && after >= 0) { "negative rak'at" }
    }
}
