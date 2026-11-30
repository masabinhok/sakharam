package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.Document
import com.masabinhok.gati.core.model.FuelEntry
import com.masabinhok.gati.core.model.Place
import com.masabinhok.gati.core.model.Ride
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Everything badges and the yearly recap are worked out from. */
data class RideHistory(
    val rides: List<Ride>,
    val fuel: List<FuelEntry>,
    val places: List<Place>,
    val documents: List<Document>,
    val tripCount: Int,
)

enum class Badge(val emoji: String) {
    FIRST_RIDE("🛵"), HUNDRED_KM("💯"), THOUSAND_KM("🏔️"), FIRST_FILL("⛽"), TEN_FILLS("🔟"),
    EFFICIENT("🌿"), EXPLORER("🧭"), BUCKET_DONE("🏆"), PAPERS_READY("📄"), EARLY_BIRD("🌅"),
}

/** One badge and whether you've earned it (with progress 0..1 if not). */
data class BadgeStatus(val badge: Badge, val earned: Boolean, val progress: Float)

/** A year at a glance. */
data class YearRecap(
    val bsYear: Int,
    val rides: Int,
    val distanceM: Double,
    val movingTimeS: Long,
    val longestRideM: Double,
    val fuelPaisa: Long,
    val litres: Double,
    val averageKmpl: Double?,
    val placesVisited: Int,
    /** Month (1..12, BS) with the most km, if any. */
    val busiestBsMonth: Int?,
)

object Achievements {

    fun badges(h: RideHistory, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): List<BadgeStatus> {
        val km = h.rides.sumOf { it.distanceM } / 1000
        val visited = h.places.count { it.visited }
        val kmpl = Mileage.average(Mileage.points(h.fuel))
        val papersOk = h.documents.size >= 4 && h.documents.all { d -> d.expiresOn?.let { !it.isBefore(today) } == true }
        val early = h.rides.any { it.startedAt.atZone(zone).hour in 4..6 }
        fun s(b: Badge, p: Double) = BadgeStatus(b, p >= 1.0, p.coerceIn(0.0, 1.0).toFloat())
        return listOf(
            s(Badge.FIRST_RIDE, h.rides.size.toDouble()),
            s(Badge.HUNDRED_KM, km / 100),
            s(Badge.THOUSAND_KM, km / 1000),
            s(Badge.FIRST_FILL, h.fuel.size.toDouble()),
            s(Badge.TEN_FILLS, h.fuel.size / 10.0),
            s(Badge.EFFICIENT, (kmpl ?: 0.0) / 45.0),
            s(Badge.EXPLORER, visited / 5.0),
            s(Badge.BUCKET_DONE, if (h.places.isEmpty()) 0.0 else visited / h.places.size.toDouble()),
            s(Badge.PAPERS_READY, if (papersOk) 1.0 else h.documents.count { it.expiresOn?.isBefore(today) == false } / 4.0),
            s(Badge.EARLY_BIRD, if (early) 1.0 else 0.0),
        )
    }

    /** Recap for the Bikram Sambat year [bsYear] (e.g. 2083). */
    fun recap(h: RideHistory, bsYear: Int, zone: ZoneId = ZoneId.systemDefault()): YearRecap {
        val start = BsDate(bsYear, 1, 1).toLocalDate()
        val end = BsDate(bsYear + 1, 1, 1).toLocalDate()
        fun Instant.inYear() = atZone(zone).toLocalDate().let { !it.isBefore(start) && it.isBefore(end) }
        val rides = h.rides.filter { it.startedAt.inYear() }
        val fuel = h.fuel.filter { it.at.inYear() }
        val byMonth = rides.groupBy { BsDate.fromLocalDate(it.startedAt.atZone(zone).toLocalDate()).month }
            .mapValues { (_, r) -> r.sumOf { it.distanceM } }
        return YearRecap(
            bsYear = bsYear,
            rides = rides.size,
            distanceM = rides.sumOf { it.distanceM },
            movingTimeS = rides.sumOf { it.movingTimeS },
            longestRideM = rides.maxOfOrNull { it.distanceM } ?: 0.0,
            fuelPaisa = fuel.sumOf { it.totalPaisa },
            litres = fuel.sumOf { it.litres },
            averageKmpl = Mileage.average(Mileage.points(fuel)),
            placesVisited = h.places.count { it.visited },
            busiestBsMonth = byMonth.maxByOrNull { it.value }?.key,
        )
    }
}
