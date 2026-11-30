package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.PartInterval
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** How much life a part has left. */
data class Health(
    /** 1.0 = just changed, 0.0 = due now (never below 0). */
    val remaining: Float,
    val kmLeft: Double?,
    val daysLeft: Long?,
) {
    val isDue: Boolean get() = remaining <= 0f
    val isSoon: Boolean get() = remaining < 0.15f
}

object PartHealth {

    /**
     * health = 1 − max(km used ÷ km interval, months used ÷ month interval)
     *
     * [lastDate]/[lastKm] are when the part was last changed (or the purchase
     * date and 0 km for original parts). Returns null if we have no baseline.
     */
    fun compute(
        interval: PartInterval,
        lastDate: LocalDate?,
        lastKm: Double?,
        currentKm: Double,
        today: LocalDate = LocalDate.now(),
    ): Health? {
        if (lastDate == null && lastKm == null) return null
        var used = 0.0
        var kmLeft: Double? = null
        var daysLeft: Long? = null
        val intervalKm = interval.intervalKm
        val intervalMonths = interval.intervalMonths
        if (intervalKm != null && lastKm != null) {
            val km = (currentKm - lastKm).coerceAtLeast(0.0)
            used = maxOf(used, km / intervalKm)
            kmLeft = intervalKm - km
        }
        if (intervalMonths != null && lastDate != null) {
            val due = lastDate.plusMonths(intervalMonths.toLong())
            val total = ChronoUnit.DAYS.between(lastDate, due).coerceAtLeast(1)
            val elapsed = ChronoUnit.DAYS.between(lastDate, today).coerceAtLeast(0)
            used = maxOf(used, elapsed.toDouble() / total)
            daysLeft = ChronoUnit.DAYS.between(today, due)
        }
        return Health((1.0 - used).coerceIn(0.0, 1.0).toFloat(), kmLeft, daysLeft)
    }
}
