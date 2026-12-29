package com.mahyay.shared.ui

/** ما يخص الشخص لا الجهاز: لكل من الكبير والطفل نسخته. الأذان والموقع والمظهر مشتركة. */
private val PERSONAL = listOf("tracking.", "khatma.", "hifz.", "adhkar.day", "adhkar.favorites", "mushaf.page", "mushaf.bookmark", "mushaf.marks", "kids.state")

/**
 * منصة وضع الطفل: سجله وموضع قراءته في مفاتيح منفصلة، وبلا حساب.
 * هكذا لا تدخل صلاة الطفل ولا قراءته في حساب والده، ولا يرى الطفل سجل والده.
 */
private class KidsPlatform(private val base: MahyayPlatform) : MahyayPlatform by base {
    private fun key(k: String) = if (PERSONAL.any { k.startsWith(it) }) "kid.$k" else k
    override fun readPref(key: String): String? = base.readPref(key(key))
    override fun writePref(key: String, value: String) = base.writePref(key(key), value)
    override val account: AccountService get() = NoAccount
}

internal fun kidsPlatform(base: MahyayPlatform): MahyayPlatform = KidsPlatform(base)
