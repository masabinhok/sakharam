package com.masabinhok.gati.core.data

import com.masabinhok.gati.core.database.dao.ExpenseDao
import com.masabinhok.gati.core.database.dao.FuelDao
import com.masabinhok.gati.core.database.dao.OdometerDao
import com.masabinhok.gati.core.database.dao.PartIntervalDao
import com.masabinhok.gati.core.database.dao.ServiceDao
import com.masabinhok.gati.core.database.dao.TipDao
import com.masabinhok.gati.core.database.entity.OdometerReadingEntity
import com.masabinhok.gati.core.database.entity.PartChangeEntity
import com.masabinhok.gati.core.database.entity.ServiceRecordEntity
import com.masabinhok.gati.core.database.entity.TipReadEntity
import com.masabinhok.gati.core.database.entity.asModel
import com.masabinhok.gati.core.database.entity.toEntity
import com.masabinhok.gati.core.model.DefaultIntervals
import com.masabinhok.gati.core.model.Expense
import com.masabinhok.gati.core.model.ExpenseCategory
import com.masabinhok.gati.core.model.FuelEntry
import com.masabinhok.gati.core.model.Part
import com.masabinhok.gati.core.model.PartChange
import com.masabinhok.gati.core.model.PartInterval
import com.masabinhok.gati.core.model.ServiceRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Fill-ups. */
@Singleton
class FuelRepository @Inject constructor(private val dao: FuelDao) {
    /** Newest first. */
    val entries: Flow<List<FuelEntry>> = dao.observeAll().map { list -> list.map { it.asModel() } }

    /** The price you paid last time, used to prefill the next fill-up. */
    suspend fun lastPricePaisa(): Long? = dao.latest()?.pricePerLitrePaisa

    suspend fun save(entry: FuelEntry): Long = dao.upsert(entry.toEntity())
    suspend fun delete(id: Long) = dao.delete(id)
}

/** Non-fuel spending. */
@Singleton
class ExpenseRepository @Inject constructor(private val dao: ExpenseDao) {
    val expenses: Flow<List<Expense>> = dao.observeAll().map { list -> list.map { it.asModel() } }
    suspend fun save(expense: Expense): Long = dao.upsert(expense.toEntity())
    suspend fun delete(id: Long) = dao.delete(id)
}

/** Service visits, part changes and the intervals used for health rings. */
@Singleton
class ServiceRepository @Inject constructor(
    private val serviceDao: ServiceDao,
    private val intervalDao: PartIntervalDao,
    private val expenseDao: ExpenseDao,
) {
    val partChanges: Flow<List<PartChange>> = serviceDao.observePartChanges().map { list -> list.map { it.asModel() } }

    val records: Flow<List<ServiceRecord>> = combine(serviceDao.observeAll(), partChanges) { records, parts ->
        val partsByService = parts.filter { it.serviceId != null }.groupBy { it.serviceId }
        records.map { r ->
            ServiceRecord(
                id = r.id,
                date = LocalDate.ofEpochDay(r.epochDay),
                odometerKm = r.odometerKm,
                workshop = r.workshop,
                costPaisa = r.costPaisa,
                notes = r.notes,
                partsChanged = partsByService[r.id].orEmpty().map { it.part },
            )
        }
    }

    /** Intervals for every part (defaults filled in for any missing ones). */
    val intervals: Flow<Map<Part, PartInterval>> = intervalDao.observeAll().map { rows ->
        val saved = rows.map { it.asModel() }.associateBy { it.part }
        DefaultIntervals.parts.associate { it.part to (saved[it.part] ?: it) }
    }

    /** Saves a visit, its part changes and its cost (as a SERVICE expense). */
    suspend fun addService(record: ServiceRecord): Long {
        val id = serviceDao.insertWithParts(
            ServiceRecordEntity(0, record.date.toEpochDay(), record.odometerKm, record.workshop, record.costPaisa, record.notes),
        ) { serviceId ->
            record.partsChanged.map { PartChangeEntity(0, it.name, record.date.toEpochDay(), record.odometerKm, serviceId) }
        }
        if (record.costPaisa > 0) {
            expenseDao.upsert(
                Expense(date = record.date, category = ExpenseCategory.SERVICE, amountPaisa = record.costPaisa,
                    note = record.workshop, serviceId = id).toEntity(),
            )
        }
        return id
    }

    suspend fun deleteService(id: Long) {
        serviceDao.deletePartsFor(id)
        expenseDao.deleteForService(id)
        serviceDao.deleteRecord(id)
    }

    /** "I changed this part" without a full service visit. */
    suspend fun markPartChanged(part: Part, date: LocalDate, odometerKm: Double) {
        serviceDao.insertPart(PartChangeEntity(0, part.name, date.toEpochDay(), odometerKm, null))
    }

    suspend fun setInterval(interval: PartInterval) = intervalDao.upsert(interval.toEntity())
}

/**
 * The current odometer: the highest reading we know from any source
 * (fuel, service, part changes or a reading you typed in).
 */
@Singleton
class OdometerRepository @Inject constructor(
    private val odometerDao: OdometerDao,
    fuelRepository: FuelRepository,
    serviceRepository: ServiceRepository,
) {
    /** All known readings (for cost-per-km). */
    val readings: Flow<List<Double>> = combine(
        odometerDao.observeAll(),
        fuelRepository.entries,
        serviceRepository.records,
        serviceRepository.partChanges,
    ) { manual, fuel, service, parts ->
        manual.map { it.km } + fuel.map { it.odometerKm } + service.map { it.odometerKm } + parts.map { it.odometerKm }
    }

    val currentKm: Flow<Double?> = readings.map { it.maxOrNull() }

    suspend fun record(km: Double) = odometerDao.insert(OdometerReadingEntity(0, Instant.now().toEpochMilli(), km))
}

/** Which riding tips you've read. */
@Singleton
class TipRepository @Inject constructor(private val dao: TipDao) {
    val readIds: Flow<Set<String>> = dao.observeAll().map { list -> list.map { it.tipId }.toSet() }
    suspend fun markRead(id: String) = dao.markRead(TipReadEntity(id, Instant.now().toEpochMilli()))
}
