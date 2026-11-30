package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.FuelEntry
import java.time.Instant

/** Mileage over one full-tank-to-full-tank stretch. */
data class MileagePoint(
    val at: Instant,
    val km: Double,
    val litres: Double,
    val kmPerLitre: Double,
)

/**
 * Works out real mileage from your fill-ups.
 *
 * The idea: when you fill to the top twice, the fuel you put in the SECOND
 * time (plus any partial top-ups in between) is exactly what you burned over
 * the km between the two fills. Partial fills alone can't tell us this,
 * so they only count when they sit between two full tanks.
 */
object Mileage {

    /** Drop in km/l (vs. your recent average) that triggers an alert: 15%. */
    const val ALERT_DROP = 0.15

    fun points(entries: List<FuelEntry>): List<MileagePoint> {
        val sorted = entries.sortedWith(compareBy({ it.odometerKm }, { it.at }))
        val result = mutableListOf<MileagePoint>()
        var lastFullIndex: Int? = null
        sorted.forEachIndexed { i, entry ->
            if (!entry.isFullTank) return@forEachIndexed
            val start = lastFullIndex
            if (start != null) {
                val litres = (start + 1..i).sumOf { sorted[it].litres }
                val km = entry.odometerKm - sorted[start].odometerKm
                if (km > 0 && litres > 0) result += MileagePoint(entry.at, km, litres, km / litres)
            }
            lastFullIndex = i
        }
        return result
    }

    /** Distance-weighted average km/l over all stretches (more km = more weight). */
    fun average(points: List<MileagePoint>): Double? {
        val litres = points.sumOf { it.litres }
        return if (litres > 0) points.sumOf { it.km } / litres else null
    }

    /**
     * True when the latest stretch is more than 15% below the average of the
     * up-to-3 stretches before it. Needs at least 2 stretches.
     */
    fun hasDropAlert(points: List<MileagePoint>): Boolean {
        if (points.size < 2) return false
        val latest = points.last()
        val previous = points.dropLast(1).takeLast(3)
        val baseline = previous.map { it.kmPerLitre }.average()
        return latest.kmPerLitre < baseline * (1 - ALERT_DROP)
    }
}
