package com.mahyay.core.domain

import com.mahyay.core.model.GeoPoint

/**
 * مدن الإدخال اليدوي حين لا يتوفر GPS: عواصم محافظات مصر، وعواصم الدول العربية ومدنها الكبرى.
 * الإحداثيات لمراكز المدن (دقة ~0.01°، أي نحو كيلومتر، وهي كافية للمواقيت).
 * تُستبدل لاحقاً بقائمة GeoNames الكاملة (CC BY 4.0) مع خط تجهيز المحتوى في M03.
 */
object Cities {
    data class City(val id: String, val nameAr: String, val countryCode: String, val point: GeoPoint)

    private fun c(id: String, name: String, cc: String, lat: Double, lng: Double) = City(id, name, cc, GeoPoint(lat, lng))

    val all: List<City> = listOf(
        // مصر — عواصم المحافظات
        c("eg-cairo", "القاهرة", "EG", 30.0444, 31.2357),
        c("eg-giza", "الجيزة", "EG", 30.0131, 31.2089),
        c("eg-alexandria", "الإسكندرية", "EG", 31.2001, 29.9187),
        c("eg-portsaid", "بورسعيد", "EG", 31.2653, 32.3019),
        c("eg-suez", "السويس", "EG", 29.9668, 32.5498),
        c("eg-ismailia", "الإسماعيلية", "EG", 30.5965, 32.2715),
        c("eg-damietta", "دمياط", "EG", 31.4165, 31.8133),
        c("eg-mansoura", "المنصورة", "EG", 31.0409, 31.3785),
        c("eg-tanta", "طنطا", "EG", 30.7865, 31.0004),
        c("eg-zagazig", "الزقازيق", "EG", 30.5877, 31.5020),
        c("eg-banha", "بنها", "EG", 30.4660, 31.1858),
        c("eg-shebin", "شبين الكوم", "EG", 30.5503, 31.0106),
        c("eg-damanhur", "دمنهور", "EG", 31.0341, 30.4682),
        c("eg-kafrelsheikh", "كفر الشيخ", "EG", 31.1107, 30.9388),
        c("eg-fayoum", "الفيوم", "EG", 29.3084, 30.8428),
        c("eg-benisuef", "بني سويف", "EG", 29.0661, 31.0994),
        c("eg-minya", "المنيا", "EG", 28.1099, 30.7503),
        c("eg-asyut", "أسيوط", "EG", 27.1783, 31.1859),
        c("eg-sohag", "سوهاج", "EG", 26.5591, 31.6957),
        c("eg-qena", "قنا", "EG", 26.1551, 32.7160),
        c("eg-luxor", "الأقصر", "EG", 25.6872, 32.6396),
        c("eg-aswan", "أسوان", "EG", 24.0889, 32.8998),
        c("eg-hurghada", "الغردقة", "EG", 27.2579, 33.8116),
        c("eg-marsamatruh", "مرسى مطروح", "EG", 31.3543, 27.2373),
        c("eg-arish", "العريش", "EG", 31.1316, 33.7984),
        c("eg-tor", "الطور", "EG", 28.2410, 33.6222),
        c("eg-kharga", "الخارجة", "EG", 25.4390, 30.5586),
        // السعودية
        c("sa-riyadh", "الرياض", "SA", 24.7136, 46.6753),
        c("sa-jeddah", "جدة", "SA", 21.4858, 39.1925),
        c("sa-makkah", "مكة المكرمة", "SA", 21.4225, 39.8262),
        c("sa-madinah", "المدينة المنورة", "SA", 24.4686, 39.6142),
        c("sa-dammam", "الدمام", "SA", 26.4207, 50.0888),
        // الخليج
        c("ae-dubai", "دبي", "AE", 25.2048, 55.2708),
        c("ae-abudhabi", "أبوظبي", "AE", 24.4539, 54.3773),
        c("kw-kuwait", "الكويت", "KW", 29.3759, 47.9774),
        c("qa-doha", "الدوحة", "QA", 25.2854, 51.5310),
        c("bh-manama", "المنامة", "BH", 26.2285, 50.5860),
        c("om-muscat", "مسقط", "OM", 23.5880, 58.3829),
        // الشام والعراق
        c("jo-amman", "عمّان", "JO", 31.9454, 35.9284),
        c("ps-jerusalem", "القدس", "PS", 31.7683, 35.2137),
        c("ps-gaza", "غزة", "PS", 31.5017, 34.4668),
        c("lb-beirut", "بيروت", "LB", 33.8938, 35.5018),
        c("sy-damascus", "دمشق", "SY", 33.5138, 36.2765),
        c("sy-aleppo", "حلب", "SY", 36.2021, 37.1343),
        c("iq-baghdad", "بغداد", "IQ", 33.3152, 44.3661),
        c("iq-basra", "البصرة", "IQ", 30.5085, 47.7804),
        // اليمن والسودان
        c("ye-sanaa", "صنعاء", "YE", 15.3694, 44.1910),
        c("ye-aden", "عدن", "YE", 12.7855, 45.0187),
        c("sd-khartoum", "الخرطوم", "SD", 15.5007, 32.5599),
        // المغرب العربي
        c("ly-tripoli", "طرابلس", "LY", 32.8872, 13.1913),
        c("ly-benghazi", "بنغازي", "LY", 32.1167, 20.0667),
        c("tn-tunis", "تونس", "TN", 36.8065, 10.1815),
        c("dz-algiers", "الجزائر", "DZ", 36.7538, 3.0588),
        c("dz-oran", "وهران", "DZ", 35.6971, -0.6308),
        c("ma-rabat", "الرباط", "MA", 34.0209, -6.8416),
        c("ma-casablanca", "الدار البيضاء", "MA", 33.5731, -7.5898),
        c("ma-fes", "فاس", "MA", 34.0181, -5.0078),
        c("ma-marrakesh", "مراكش", "MA", 31.6295, -7.9811),
        c("mr-nouakchott", "نواكشوط", "MR", 18.0735, -15.9582),
    )

    private val byId = all.associateBy { it.id }

    fun byId(id: String?): City? = id?.let { byId[it] }

    /** أقرب مدينة في القائمة إن كانت على بعد [maxKm] أو أقل، لعرض اسم بدل الإحداثيات. */
    fun nearest(point: GeoPoint, maxKm: Double = 50.0): City? =
        all.map { it to distanceKm(point, it.point) }
            .filter { it.second <= maxKm }
            .minByOrNull { it.second }?.first

    /** مسافة الدائرة العظمى (هافرساين) بالكيلومتر. */
    fun distanceKm(a: GeoPoint, b: GeoPoint): Double {
        fun rad(d: Double) = d * kotlin.math.PI / 180.0
        val dLat = rad(b.latitude - a.latitude)
        val dLng = rad(b.longitude - a.longitude)
        val h = kotlin.math.sin(dLat / 2).let { it * it } +
            kotlin.math.cos(rad(a.latitude)) * kotlin.math.cos(rad(b.latitude)) * kotlin.math.sin(dLng / 2).let { it * it }
        return 2 * 6371.0 * kotlin.math.asin(kotlin.math.sqrt(h))
    }

    /** بحث بالاسم العربي، مع تجاهل الهمزات والتاء المربوطة والتشكيل. */
    fun search(query: String): List<City> {
        val q = normalize(query)
        if (q.isEmpty()) return all
        return all.filter { normalize(it.nameAr).contains(q) }
    }

    internal fun normalize(s: String): String = s.trim()
        .replace(Regex("\\s+"), " ")
        .replace(Regex("[ً-ْـ]"), "")
        .replace(Regex("[أإآ]"), "ا")
        .replace('ة', 'ه')
        .replace('ى', 'ي')
}
