package com.mahyay.core.domain

import com.mahyay.core.model.Prayer
import com.mahyay.core.model.Rawatib
import com.mahyay.core.model.SourcedText

/**
 * محتوى الصلاة الموثق: #5 نص قصير عند دخول الوقت (في الإشعار والشاشة)، و#6 السنن الرواتب.
 * يُملأ في M03 من المصادر الأصلية بتراخيصها. null = لا نص موثقاً بعد، فلا يُعرض شيء.
 */
interface PrayerContent {
    fun entryText(prayer: Prayer): SourcedText?
    fun rawatib(prayer: Prayer): Rawatib?
}

/** حتى M03: لا نصوص. لا نص يُكتب من عندنا مكانها. */
object NoPrayerContent : PrayerContent {
    override fun entryText(prayer: Prayer): SourcedText? = null
    override fun rawatib(prayer: Prayer): Rawatib? = null
}
