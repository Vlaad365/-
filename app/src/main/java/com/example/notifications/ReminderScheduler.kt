package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar
import kotlin.math.absoluteValue

object ReminderScheduler {

    fun scheduleMedicationReminder(
        context: Context,
        medicationId: String,
        medicationName: String,
        dosage: String,
        hour: Int,
        minute: Int
    ) {
        HealthReminderReceiver.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val requestCode = medicationId.hashCode().absoluteValue

        val intent = Intent(context, HealthReminderReceiver::class.java).apply {
            putExtra(HealthReminderReceiver.EXTRA_TITLE, "Время приёма: $medicationName")
            putExtra(HealthReminderReceiver.EXTRA_BODY, "Дозировка: $dosage. Отметьте приём в приложении «Здоровье».")
            putExtra(HealthReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancelMedicationReminder(context: Context, medicationId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val requestCode = medicationId.hashCode().absoluteValue
        val intent = Intent(context, HealthReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun scheduleHydrationCheckIn(context: Context, enabled: Boolean) {
        HealthReminderReceiver.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val requestCode = 9001
        val intent = Intent(context, HealthReminderReceiver::class.java).apply {
            putExtra(HealthReminderReceiver.EXTRA_TITLE, "Водный баланс")
            putExtra(HealthReminderReceiver.EXTRA_BODY, "Выпейте стакан воды, чтобы поддерживать энергию и концентрацию.")
            putExtra(HealthReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }
        val triggerAt = System.currentTimeMillis() + 2 * 60 * 60 * 1000L
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            AlarmManager.INTERVAL_HALF_DAY,
            pendingIntent
        )
    }
}
