package com.mahyay.core.domain

/**
 * ملف تصحيحات المواقيت المحفوظ نصاً (من /config/prayer-methods.json على استضافتنا).
 * يُحلَّل مرة لكل نص؛ نص تالف أو غائب = null، أي الجدول المدمج في التطبيق كما هو.
 */
object PrayerMethodsCache {
    /** مفتاح التفضيل المشترك بين الواجهة ومجدول الأذان في أندرويد. */
    const val PREF_KEY = "config.prayerMethods"
    const val PATH = "config/prayer-methods.json"

    private var lastRaw: String? = null
    private var lastConfig: PrayerMethodsConfig? = null

    fun parse(raw: String?): PrayerMethodsConfig? {
        if (raw.isNullOrBlank()) return null
        if (raw == lastRaw) return lastConfig
        val config = PrayerMethodsReader.read(raw).config
        lastRaw = raw
        lastConfig = config
        return config
    }

    /** يقبل نصاً جديداً فقط إن كان صالحاً ومختلف الإصدار عن المحفوظ. */
    fun shouldStore(stored: String?, fetched: String): Boolean {
        val next = PrayerMethodsReader.read(fetched).config ?: return false
        return parse(stored)?.version != next.version
    }
}
