package com.masabinhok.gati.core.common

import com.masabinhok.gati.core.model.Expense
import com.masabinhok.gati.core.model.ExpenseCategory
import com.masabinhok.gati.core.model.FuelEntry
import java.time.YearMonth
import java.time.ZoneId

/** Fuel plus every [ExpenseCategory]: the buckets of the cost chart. */
enum class CostCategory { FUEL, SERVICE, PARTS, TAX, INSURANCE, PARKING, OTHER;
    companion object {
        fun of(category: ExpenseCategory): CostCategory = valueOf(category.name)
    }
}

data class CostSummary(
    val totalPaisa: Long,
    val byCategory: Map<CostCategory, Long>,
    /** Oldest month first. Each month maps category -> paisa. */
    val monthly: List<Pair<YearMonth, Map<CostCategory, Long>>>,
    /** Km between the lowest and highest odometer reading we know of. */
    val trackedKm: Double,
) {
    /** Paisa per km, or null before we know any distance. */
    val paisaPerKm: Double? get() = if (trackedKm > 0) totalPaisa / trackedKm else null
}

object Costs {
    fun summarize(
        fuel: List<FuelEntry>,
        expenses: List<Expense>,
        odometerReadings: List<Double>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): CostSummary {
        val items = fuel.map { Triple(YearMonth.from(it.at.atZone(zone)), CostCategory.FUEL, it.totalPaisa) } +
            expenses.map { Triple(YearMonth.from(it.date), CostCategory.of(it.category), it.amountPaisa) }

        val byCategory = items.groupBy { it.second }.mapValues { (_, v) -> v.sumOf { it.third } }
        val monthly = items.groupBy { it.first }.toSortedMap().map { (month, list) ->
            month to list.groupBy { it.second }.mapValues { (_, v) -> v.sumOf { it.third } }
        }
        val km = if (odometerReadings.size >= 2) odometerReadings.max() - odometerReadings.min() else 0.0
        return CostSummary(items.sumOf { it.third }, byCategory, monthly, km)
    }
}
