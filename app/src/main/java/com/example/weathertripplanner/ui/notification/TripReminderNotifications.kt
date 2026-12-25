package com.example.weathertripplanner.ui.notification

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.weathertripplanner.MainActivity
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.logic.TripReminder
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.format.formatDateRange
import com.example.weathertripplanner.ui.format.formatTemperature
import com.example.weathertripplanner.ui.format.labelRes
import com.example.weathertripplanner.worker.ReminderNotifier

/** Сапар туралы еске салуды телефонның хабарландыруы етіп көрсетеді. */
class TripReminderNotifications(private val context: Context) : ReminderNotifier {

    private val manager = NotificationManagerCompat.from(context)

    // Рұқсат areNotificationsEnabled ішінде тексеріледі, бірақ lint оны түсінбейді.
    @SuppressLint("MissingPermission")
    override fun show(reminder: TripReminder, temperatureUnit: TemperatureUnit) {
        if (!canShowTripReminders(context)) return
        createChannel()

        val trip = reminder.trip
        val text = reminderText(reminder, temperatureUnit)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tab_trips)
            .setContentTitle(
                context.getString(
                    if (reminder.startsToday) R.string.reminder_today else R.string.reminder_tomorrow,
                    trip.destination.city.name,
                ),
            )
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openTrip(trip.id))
            .setAutoCancel(true)
            .build()

        // Нөмірі бірдей болғандықтан, бір сапар туралы екі хабарландыру қатар тұрмайды.
        manager.notify(trip.id.toInt(), notification)
    }

    /** Күндері, бірінші күннің ауа райы және сөмкенің күйі – әрқайсысы бөлек жолда. */
    private fun reminderText(reminder: TripReminder, unit: TemperatureUnit): String {
        val checklist = reminder.checklist
        return listOfNotNull(
            formatDateRange(reminder.trip.startDate, reminder.trip.endDate),
            reminder.firstDay?.let { day ->
                context.getString(
                    R.string.max_min,
                    formatTemperature(day.maxTemperatureC, unit),
                    formatTemperature(day.minTemperatureC, unit),
                ) + " · " + context.getString(day.condition.labelRes)
            },
            when {
                checklist.entries.isEmpty() -> null
                checklist.isComplete -> context.getString(R.string.reminder_all_packed)
                else -> context.getString(R.string.reminder_not_packed, reminder.notPackedCount)
            },
        ).joinToString("\n")
    }

    private fun createChannel() {
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }

    /** Хабарландыруды басқанда қолданба бірден осы сапардың бетін ашады. */
    private fun openTrip(tripId: Long): PendingIntent = PendingIntent.getActivity(
        context,
        tripId.toInt(),
        Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_TRIP_ID, tripId)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val CHANNEL_ID = "trip_reminders"
        const val EXTRA_TRIP_ID = "com.example.weathertripplanner.TRIP_ID"
    }
}

/** Қолданбаның немесе еске салу арнасының хабарландырулары өшірілген болса, false. */
fun canShowTripReminders(context: Context): Boolean {
    val manager = NotificationManagerCompat.from(context)
    val channel = manager.getNotificationChannel(TripReminderNotifications.CHANNEL_ID)
    return manager.areNotificationsEnabled() &&
        channel?.importance != NotificationManager.IMPORTANCE_NONE
}

/** Хабарландыру басылып ашылған болса, сапардың нөмірін қайтарады. */
fun Intent.reminderTripId(): Long? {
    // Соңғы қолданбалар тізімінен ашқанда Android ескі Intent-ті қайта береді.
    if (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
    return getLongExtra(TripReminderNotifications.EXTRA_TRIP_ID, 0).takeIf { it > 0 }
}
