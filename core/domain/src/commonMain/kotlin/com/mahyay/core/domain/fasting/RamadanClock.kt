package com.mahyay.core.domain.fasting

import com.mahyay.core.model.DayTimes
import com.mahyay.core.model.Prayer
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * حالة اليوم في رمضان: صائم حتى المغرب، أو ليل حتى الفجر.
 *
 * الإمساك = أذان الفجر افتراضياً. [imsakLeadMinutes] لعرض وقت احتياطي قبل الفجر إن قرّره صاحب المنتج
 * (قرار مفتوح، ليس حكماً شرعياً يُحسم في الكود). لا يغيّر هذا وقت الفجر نفسه.
 */
sealed interface RamadanPhase {
    /** بين الفجر والمغرب: العد التنازلي للإفطار. */
    data class Fasting(val iftar: Instant, val remaining: Duration) : RamadanPhase

    /** بين المغرب والفجر التالي: العد التنازلي للإمساك. */
    data class Night(val imsak: Instant, val fajr: Instant, val remaining: Duration) : RamadanPhase
}

object RamadanClock {
    /**
     * [yesterday] و[today] و[tomorrow] أوقات الأيام الثلاثة بتوقيت العرض. قبل فجر اليوم نحن في ليل الأمس.
     */
    fun phase(now: Instant, today: DayTimes, tomorrow: DayTimes, imsakLeadMinutes: Int = 0): RamadanPhase {
        require(imsakLeadMinutes in 0..60)
        val lead = imsakLeadMinutes.minutes
        val fajr = today[Prayer.FAJR]
        val maghrib = today[Prayer.MAGHRIB]
        return when {
            now < fajr -> RamadanPhase.Night(fajr - lead, fajr, (fajr - lead - now).coerceAtLeast(Duration.ZERO))
            now < maghrib -> RamadanPhase.Fasting(maghrib, maghrib - now)
            else -> {
                val nextFajr = tomorrow[Prayer.FAJR]
                RamadanPhase.Night(nextFajr - lead, nextFajr, (nextFajr - lead - now).coerceAtLeast(Duration.ZERO))
            }
        }
    }
}
