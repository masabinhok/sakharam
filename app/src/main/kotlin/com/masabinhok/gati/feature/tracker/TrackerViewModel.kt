package com.masabinhok.gati.feature.tracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masabinhok.gati.core.common.CostSummary
import com.masabinhok.gati.core.common.Costs
import com.masabinhok.gati.core.common.Health
import com.masabinhok.gati.core.common.Mileage
import com.masabinhok.gati.core.common.MileagePoint
import com.masabinhok.gati.core.common.PartHealth
import com.masabinhok.gati.core.data.ExpenseRepository
import com.masabinhok.gati.core.data.FuelRepository
import com.masabinhok.gati.core.data.OdometerRepository
import com.masabinhok.gati.core.data.ReminderRepository
import com.masabinhok.gati.core.data.ServiceRepository
import com.masabinhok.gati.core.data.TipRepository
import com.masabinhok.gati.core.data.VehicleRepository
import com.masabinhok.gati.core.model.Expense
import com.masabinhok.gati.core.model.FuelEntry
import com.masabinhok.gati.core.model.Part
import com.masabinhok.gati.core.model.PartChange
import com.masabinhok.gati.core.model.PartInterval
import com.masabinhok.gati.core.model.Reminder
import com.masabinhok.gati.core.model.ServiceRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

/** One part's ring on the Health screen. */
data class PartStatus(
    val part: Part,
    val interval: PartInterval,
    val lastChange: PartChange?,
    val health: Health?,
)

/** Everything the tracker screens (fuel, mileage, costs, health, service, reminders) show. */
data class TrackerState(
    val loading: Boolean = true,
    val fuel: List<FuelEntry> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val services: List<ServiceRecord> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val parts: List<PartStatus> = emptyList(),
    val currentKm: Double? = null,
    val mileage: List<MileagePoint> = emptyList(),
    val costs: CostSummary? = null,
    val tipsRead: Set<String> = emptySet(),
) {
    val averageKmpl: Double? get() = Mileage.average(mileage)
    val latestKmpl: Double? get() = mileage.lastOrNull()?.kmPerLitre
    val mileageAlert: Boolean get() = Mileage.hasDropAlert(mileage)

    /** Fuel spent in the current calendar month. */
    val fuelThisMonthPaisa: Long
        get() {
            val month = YearMonth.now()
            return fuel.filter { YearMonth.from(it.at.atZone(ZoneId.systemDefault())) == month }.sumOf { it.totalPaisa }
        }

    /** Parts that are worn out or nearly so. */
    val partsNeedingCare: List<PartStatus> get() = parts.filter { it.health?.isSoon == true }
}

/**
 * Shared by all tracker screens. It combines every repository into one
 * [TrackerState], recalculated automatically whenever any data changes.
 */
@HiltViewModel
class TrackerViewModel @Inject constructor(
    private val fuelRepository: FuelRepository,
    private val expenseRepository: ExpenseRepository,
    private val serviceRepository: ServiceRepository,
    private val reminderRepository: ReminderRepository,
    private val odometerRepository: OdometerRepository,
    private val tipRepository: TipRepository,
    vehicleRepository: VehicleRepository,
) : ViewModel() {

    private val records = combine(
        fuelRepository.entries,
        expenseRepository.expenses,
        serviceRepository.records,
        reminderRepository.reminders,
        tipRepository.readIds,
    ) { fuel, expenses, services, reminders, tips -> Records(fuel, expenses, services, reminders, tips) }

    private val wear = combine(
        serviceRepository.intervals,
        serviceRepository.partChanges,
        odometerRepository.readings,
        vehicleRepository.vehicle,
    ) { intervals, changes, readings, vehicle -> Wear(intervals, changes, readings, vehicle?.purchaseDate) }

    val state: StateFlow<TrackerState> = combine(records, wear) { r, w ->
        val km = w.readings.maxOrNull()
        TrackerState(
            loading = false,
            fuel = r.fuel,
            expenses = r.expenses,
            services = r.services,
            reminders = r.reminders,
            parts = Part.entries.map { part ->
                val last = w.changes.filter { it.part == part }.maxWithOrNull(compareBy({ it.date }, { it.odometerKm }))
                // Original parts: count from the purchase date and 0 km.
                val baseDate = last?.date ?: w.purchaseDate
                val baseKm = last?.odometerKm ?: if (w.purchaseDate != null) 0.0 else null
                val interval = w.intervals.getValue(part)
                PartStatus(part, interval, last, km?.let { PartHealth.compute(interval, baseDate, baseKm, it) })
            },
            currentKm = km,
            mileage = Mileage.points(r.fuel),
            costs = Costs.summarize(r.fuel, r.expenses, w.readings),
            tipsRead = r.tips,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrackerState())

    fun deleteFuel(id: Long) = viewModelScope.launch { fuelRepository.delete(id) }
    fun saveExpense(expense: Expense) = viewModelScope.launch { expenseRepository.save(expense) }
    fun deleteExpense(id: Long) = viewModelScope.launch { expenseRepository.delete(id) }
    fun addService(record: ServiceRecord) = viewModelScope.launch { serviceRepository.addService(record) }
    fun deleteService(id: Long) = viewModelScope.launch { serviceRepository.deleteService(id) }
    fun markPartChanged(part: Part, date: LocalDate, km: Double) = viewModelScope.launch { serviceRepository.markPartChanged(part, date, km) }
    fun setInterval(interval: PartInterval) = viewModelScope.launch { serviceRepository.setInterval(interval) }
    fun recordOdometer(km: Double) = viewModelScope.launch { odometerRepository.record(km) }
    fun saveReminder(reminder: Reminder) = viewModelScope.launch { reminderRepository.save(reminder) }
    fun deleteReminder(id: Long) = viewModelScope.launch { reminderRepository.delete(id) }
    fun markReminderDone(reminder: Reminder) = viewModelScope.launch { reminderRepository.markDone(reminder) }
    fun markTipRead(id: String) = viewModelScope.launch { tipRepository.markRead(id) }

    private data class Records(
        val fuel: List<FuelEntry>,
        val expenses: List<Expense>,
        val services: List<ServiceRecord>,
        val reminders: List<Reminder>,
        val tips: Set<String>,
    )

    private data class Wear(
        val intervals: Map<Part, PartInterval>,
        val changes: List<PartChange>,
        val readings: List<Double>,
        val purchaseDate: LocalDate?,
    )
}
