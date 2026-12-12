package com.mahyay.app.adhan

/**
 * الصلوات الخمس. لكل صلاة "خانة" منبّه ثابتة (requestCode)، فإعادة الجدولة
 * تستبدل المنبّه السابق ولا تضيف منبّهًا جديدًا. الحد الأقصى 5 منبّهات.
 *
 * نطاق 1001–1005 لا يتقاطع مع معرّفات 1.3.1 (1–10، 100–529، 9999).
 */
enum class AdhanPrayer(val slotRequestCode: Int, val arabicName: String, val legacyBaseId: Int) {
    FAJR(1001, "الفجر", 100),
    DHUHR(1002, "الظهر", 200),
    ASR(1003, "العصر", 300),
    MAGHRIB(1004, "المغرب", 400),
    ISHA(1005, "العشاء", 500);

    companion object {
        fun fromSlot(requestCode: Int): AdhanPrayer? = entries.firstOrNull { it.slotRequestCode == requestCode }

        fun fromName(name: String?): AdhanPrayer? = entries.firstOrNull { it.name == name }

        /**
         * يربط معرّف منبّه 1.3.1 بالصلاة:
         * 100–129 فجر، 200–229 ظهر، 300–329 عصر، 400–429 مغرب، 500–529 عشاء،
         * و1–5 من الجدولة القديمة ليوم واحد. 9999 منبّه تجريبي فلا صلاة له.
         */
        fun fromLegacyId(id: Int): AdhanPrayer? = when (id) {
            in 1..5 -> entries[id - 1]
            in 100..129 -> FAJR
            in 200..229 -> DHUHR
            in 300..329 -> ASR
            in 400..429 -> MAGHRIB
            in 500..529 -> ISHA
            else -> null
        }

        /** يحاول الاسم العربي القديم إن لم يكن المعرّف معروفًا. */
        fun fromArabicName(name: String?): AdhanPrayer? = entries.firstOrNull { it.arabicName == name }
    }
}

/** ما يحدث عند دخول وقت الصلاة. */
enum class AdhanMode {
    /** أذان كامل (يتطلب ملف صوت مُرخَّصًا؛ مؤجل). يرجع إلى التكبير إن لم يوجد الملف. */
    FULL,

    /** تكبير قصير — نفس سلوك 1.3.1، وهو الافتراضي. */
    TAKBIR,

    /** إشعار بلا صوت. */
    SILENT,

    /** لا شيء. */
    OFF,
}
