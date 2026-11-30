package com.masabinhok.gati.core.data.notify

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.masabinhok.gati.core.common.PartHealth
import com.masabinhok.gati.core.data.DocumentRepository
import com.masabinhok.gati.core.data.OdometerRepository
import com.masabinhok.gati.core.data.R
import com.masabinhok.gati.core.data.ReminderRepository
import com.masabinhok.gati.core.data.ServiceRepository
import com.masabinhok.gati.core.data.SettingsRepository
import com.masabinhok.gati.core.data.VehicleRepository
import com.masabinhok.gati.core.data.isDue
import com.masabinhok.gati.core.model.DocumentType
import com.masabinhok.gati.core.model.Part
import com.masabinhok.gati.core.model.ReminderType
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/**
 * Runs once a day (around 8:30 am) and posts notifications for:
 * - your reminders that are due (by date or by km),
 * - papers that expire in 30, 7 or 1 day(s), today, or have expired (weekly),
 * - parts whose health ring has run out (weekly, on Sundays).
 *
 * WorkManager keeps this schedule even after the phone restarts.
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val reminders: ReminderRepository,
    private val documents: DocumentRepository,
    private val odometer: OdometerRepository,
    private val service: ServiceRepository,
    private val vehicles: VehicleRepository,
    private val settings: SettingsRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        Notifications.createChannels(ctx)
        val today = LocalDate.now()
        val km = odometer.currentKm.first()

        // 1. Stored reminders: notify when due, then at most every 3 days until done.
        reminders.all().filter { it.isDue(km, today) }.forEach { r ->
            val last = r.lastNotifiedOn
            if (last != null && ChronoUnit.DAYS.between(last, today) < 3) return@forEach
            Notifications.showReminder(ctx, 100 + r.id.toInt(), reminderTitle(r.type, r.title), reminderText(r.type), Notifications.LINK_REMINDERS)
            reminders.save(r.copy(lastNotifiedOn = today))
        }

        // 2. Papers, from their expiry dates.
        documents.documents.first().forEach { d ->
            val expires = d.document.expiresOn ?: return@forEach
            val days = ChronoUnit.DAYS.between(today, expires)
            val name = ctx.getString(docName(d.document.type))
            val title = when {
                days < 0 && (-days) % 7 == 0L -> ctx.getString(R.string.paper_expired, name)
                days == 0L -> ctx.getString(R.string.paper_expires_today, name)
                days in listOf(1L, 7L, 30L) -> ctx.getString(R.string.paper_expires_days, name, days.toInt())
                else -> null
            } ?: return@forEach
            Notifications.showReminder(ctx, 200 + d.document.type.ordinal, title, ctx.getString(R.string.paper_text), Notifications.LINK_PAPERS)
        }

        // 3. Worn-out parts, once a week.
        if (today.dayOfWeek == java.time.DayOfWeek.SUNDAY && km != null) {
            val intervals = service.intervals.first()
            val changes = service.partChanges.first()
            val purchase = vehicles.vehicle.first()?.purchaseDate
            Part.entries.forEach { part ->
                val last = changes.filter { it.part == part }.maxByOrNull { it.odometerKm }
                val health = PartHealth.compute(
                    intervals.getValue(part), last?.date ?: purchase, last?.odometerKm ?: purchase?.let { 0.0 }, km, today,
                ) ?: return@forEach
                if (health.isDue) {
                    Notifications.showReminder(
                        ctx, 300 + part.ordinal, ctx.getString(R.string.part_due, ctx.getString(partName(part))),
                        ctx.getString(R.string.part_text), Notifications.LINK_HEALTH,
                    )
                }
            }
        }

        // Keep the optional quick-add notification alive (e.g. after a reboot).
        if (settings.settings.first().quickFuelNotification) Notifications.showQuickAdd(ctx)
        return Result.success()
    }

    private fun reminderTitle(type: ReminderType, custom: String): String = when (type) {
        ReminderType.CUSTOM -> custom.ifBlank { applicationContext.getString(R.string.reminder_custom) }
        else -> applicationContext.getString(reminderTitleRes(type))
    }

    private fun reminderText(type: ReminderType): String = applicationContext.getString(
        if (type == ReminderType.TYRE_PRESSURE) R.string.reminder_tyre_text else R.string.reminder_due_text,
    )

    companion object {
        private const val WORK_NAME = "daily-reminders"

        /** Schedules the daily check at about 8:30 am. Keeps an existing schedule. */
        fun schedule(context: Context) {
            val now = LocalDateTime.now()
            var next = now.toLocalDate().atTime(LocalTime.of(8, 30))
            if (!next.isAfter(now)) next = next.plusDays(1)
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun reminderTitleRes(type: ReminderType): Int = when (type) {
            ReminderType.SERVICE -> R.string.reminder_service
            ReminderType.OIL -> R.string.reminder_oil
            ReminderType.TAX -> R.string.reminder_tax
            ReminderType.INSURANCE -> R.string.reminder_insurance
            ReminderType.LICENCE -> R.string.reminder_licence
            ReminderType.TYRE_PRESSURE -> R.string.reminder_tyre_pressure
            ReminderType.CUSTOM -> R.string.reminder_custom
        }

        fun docName(type: DocumentType): Int = when (type) {
            DocumentType.BILL_BOOK -> R.string.doc_bill_book
            DocumentType.LICENCE -> R.string.doc_licence
            DocumentType.INSURANCE -> R.string.doc_insurance
            DocumentType.TAX -> R.string.doc_tax
        }

        fun partName(part: Part): Int = when (part) {
            Part.ENGINE_OIL -> R.string.part_engine_oil
            Part.AIR_FILTER -> R.string.part_air_filter
            Part.SPARK_PLUG -> R.string.part_spark_plug
            Part.CVT_BELT -> R.string.part_cvt_belt
            Part.BRAKE_SHOES -> R.string.part_brake_shoes
            Part.TYRE_FRONT -> R.string.part_tyre_front
            Part.TYRE_REAR -> R.string.part_tyre_rear
            Part.BATTERY -> R.string.part_battery
        }
    }
}
