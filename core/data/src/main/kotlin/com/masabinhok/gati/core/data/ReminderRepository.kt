package com.masabinhok.gati.core.data

import com.masabinhok.gati.core.database.dao.ReminderDao
import com.masabinhok.gati.core.database.entity.asModel
import com.masabinhok.gati.core.database.entity.toEntity
import com.masabinhok.gati.core.model.DefaultIntervals
import com.masabinhok.gati.core.model.Reminder
import com.masabinhok.gati.core.model.ReminderType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Your own reminders (service, oil, tyre pressure, custom).
 *
 * Tax, insurance and licence reminders are NOT stored here: they come from
 * the expiry dates in Papers, so there is only one place to keep them up to date.
 */
@Singleton
class ReminderRepository @Inject constructor(
    private val dao: ReminderDao,
    private val odometer: OdometerRepository,
) {
    val reminders: Flow<List<Reminder>> = dao.observeAll().map { list -> list.map { it.asModel() } }

    /** Creates the default reminders the first time. */
    suspend fun ensureDefaults() {
        if (dao.count() > 0) return
        val today = LocalDate.now()
        val km = odometer.currentKm.first() ?: 0.0
        dao.insertAll(
            listOf(
                Reminder(
                    type = ReminderType.SERVICE,
                    dueDate = today.plusDays(DefaultIntervals.SERVICE_DAYS.toLong()),
                    dueKm = km + DefaultIntervals.SERVICE_KM,
                    repeatDays = DefaultIntervals.SERVICE_DAYS,
                    repeatKm = DefaultIntervals.SERVICE_KM,
                ),
                Reminder(
                    type = ReminderType.OIL,
                    dueKm = km + if (km < DefaultIntervals.FIRST_OIL_CHANGE_KM) DefaultIntervals.FIRST_OIL_CHANGE_KM - km else 4_000.0,
                    repeatKm = 4_000,
                ),
                Reminder(
                    type = ReminderType.TYRE_PRESSURE,
                    dueDate = today.plusDays(DefaultIntervals.TYRE_PRESSURE_DAYS.toLong()),
                    repeatDays = DefaultIntervals.TYRE_PRESSURE_DAYS,
                ),
            ).map { it.toEntity() },
        )
    }

    suspend fun save(reminder: Reminder): Long = dao.upsert(reminder.toEntity())
    suspend fun delete(id: Long) = dao.delete(id)

    /** "Done": roll a repeating reminder forward from today / the current km; disable a one-off. */
    suspend fun markDone(reminder: Reminder) {
        val km = odometer.currentKm.first() ?: 0.0
        val repeats = reminder.repeatDays != null || reminder.repeatKm != null
        save(
            reminder.copy(
                dueDate = reminder.repeatDays?.let { LocalDate.now().plusDays(it.toLong()) } ?: reminder.dueDate.takeIf { !repeats },
                dueKm = reminder.repeatKm?.let { km + it } ?: reminder.dueKm.takeIf { !repeats },
                enabled = repeats,
                lastNotifiedOn = null,
            ),
        )
    }

    suspend fun all(): List<Reminder> = dao.getAll().map { it.asModel() }
}

/** Is this reminder due today (by date) or within 100 km (by odometer)? */
fun Reminder.isDue(currentKm: Double?, today: LocalDate = LocalDate.now()): Boolean {
    if (!enabled) return false
    val byDate = dueDate?.let { !it.isAfter(today) } ?: false
    val km = dueKm
    val byKm = km != null && currentKm != null && currentKm >= km - 100
    return byDate || byKm
}
