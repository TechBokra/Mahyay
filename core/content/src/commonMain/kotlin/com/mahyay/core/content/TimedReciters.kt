package com.mahyay.core.content

/**
 * القرّاء المعتمدون للاستماع بالآية والتلقين: مصاحف كاملة برواية حفص اجتازت `tools/audio/timing_audit.py` (2026-12-29):
 * بنية التوقيت سليمة (سورة واحدة معيبة على الأكثر، ويرفضها التطبيق وحده)، و99٪ فأكثر من بدايات الآيات
 * في عيّنة ثماني سور تقع عند سكتة حقيقية في الصوت. من لم يجتز لا يُضاف ولو كان مشهوراً
 * (السديس 93٪، والغامدي 92.7٪). إضافة قارئ تلزمها إعادة الفحص.
 */
object TimedReciters {
    private const val BASE = "https://cdn.mp3quran.net/audio/"
    val ALL = listOf(
        TimedReciter(118, "محمود خليل الحصري", BASE + "mahmoud-husary/r1/"),
        TimedReciter(112, "محمد صديق المنشاوي", BASE + "muhammad-minshawi/r1/"),
        TimedReciter(53, "عبد الباسط عبد الصمد", BASE + "abdulbasit-abdulsamad/r3/"),
        TimedReciter(121, "محمود علي البنا", BASE + "mahmoud-banna/r1/"),
        TimedReciter(125, "مصطفى إسماعيل", BASE + "mustafa-ismail/r1/"),
        TimedReciter(123, "مشاري العفاسي", BASE + "mishary-alafasy/r1/"),
        TimedReciter(133, "ماهر المعيقلي", BASE + "maher-muaiqly/r3/"),
        TimedReciter(74, "علي بن عبد الرحمن الحذيفي", BASE + "ali-hudhaifi/r1/"),
        TimedReciter(109, "محمد أيوب", BASE + "muhammad-ayyub/r1/"),
        TimedReciter(4, "أبو بكر الشاطري", BASE + "abubakr-shatri/r1/"),
    )
}
