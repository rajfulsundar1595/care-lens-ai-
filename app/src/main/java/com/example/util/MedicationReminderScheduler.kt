package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.Medication
import java.util.Calendar
import kotlin.math.abs

class MedicationReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val medName = intent.getStringExtra(EXTRA_MED_NAME).orEmpty().ifBlank { "Medication" }
        val schedule = intent.getStringExtra(EXTRA_SCHEDULE).orEmpty()
        val time = intent.getStringExtra(EXTRA_TIME).orEmpty()
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)

        MedicationReminderScheduler.showReminderNotification(
            context = context,
            notificationId = notificationId,
            medName = medName,
            scheduleLabel = schedule,
            timeLabel = time
        )
    }

    companion object {
        const val EXTRA_MED_NAME = "extra_med_name"
        const val EXTRA_SCHEDULE = "extra_schedule"
        const val EXTRA_TIME = "extra_time"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}

object MedicationReminderScheduler {
    private const val CHANNEL_ID = "carelens_medication_reminders"
    private const val CHANNEL_NAME = "Medication Reminders"
    private const val CHANNEL_DESC = "Daily alerts for your user-entered medication schedules"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESC
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showReminderNotification(
        context: Context,
        notificationId: Int,
        medName: String,
        scheduleLabel: String,
        timeLabel: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureNotificationChannel(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = buildString {
            if (timeLabel.isNotBlank()) append("Scheduled for $timeLabel")
            if (scheduleLabel.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(scheduleLabel)
            }
            if (isEmpty()) append("Tap to log your dose in CareLens.")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Medication Reminder: $medName")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(tapPending)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun syncReminders(context: Context, medications: List<Medication>) {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        medications.forEach { med ->
            val times = med.reminderTimes.ifEmpty { listOf("08:00") }
            times.forEachIndexed { idx, timeStr ->
                val requestCode = abs((med.id + "_" + timeStr + "_" + idx).hashCode())
                val intent = Intent(context, MedicationReminderReceiver::class.java).apply {
                    putExtra(MedicationReminderReceiver.EXTRA_MED_NAME, med.name)
                    putExtra(MedicationReminderReceiver.EXTRA_SCHEDULE, med.scheduleLabel)
                    putExtra(MedicationReminderReceiver.EXTRA_TIME, timeStr)
                    putExtra(MedicationReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                if (!med.remindersEnabled) {
                    alarmManager.cancel(pending)
                    return@forEachIndexed
                }

                val triggerMillis = parseNextTriggerMillis(timeStr) ?: return@forEachIndexed
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    AlarmManager.INTERVAL_DAY,
                    pending
                )
            }
        }
    }

    fun cancelMedicationReminders(context: Context, medication: Medication) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val times = medication.reminderTimes.ifEmpty { listOf("08:00") }
        times.forEachIndexed { idx, timeStr ->
            val requestCode = abs((medication.id + "_" + timeStr + "_" + idx).hashCode())
            val intent = Intent(context, MedicationReminderReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }

    private fun parseNextTriggerMillis(timeStr: String): Long? {
        val parts = timeStr.trim().split(":")
        val hour = parts.getOrNull(0)?.filter(Char::isDigit)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.take(2)?.filter(Char::isDigit)?.toIntOrNull() ?: 0
        if (hour !in 0..23 || minute !in 0..59) return null

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }
}
