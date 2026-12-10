package com.amozeshyar.app.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.amozeshyar.app.data.Exam
import com.amozeshyar.app.util.Jalali
import com.google.gson.Gson
import java.util.Calendar

object ExamReminderScheduler {
    private const val TAG = "ExamReminder"
    const val CHANNEL_ID = "exam_reminders"
    private const val PREFS = "exam_reminders_prefs"
    private const val KEY_PREFIX = "exam_"
    const val EXTRA_ID = "exam_id"
    const val EXTRA_TITLE = "exam_title"
    const val EXTRA_CLASS = "exam_class"
    const val EXTRA_DATE = "exam_date"
    private val gson = Gson()

    data class Saved(val id: String, val title: String, val className: String, val date: String)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "یادآوری آزمون",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "یادآوری آزمون‌های ثبت‌شده در آموزشیار"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun schedule(context: Context, exam: Exam, className: String): Boolean {
        if (exam.date.isBlank()) return false
        val trigger = triggerTime(exam.date) ?: return false
        ensureChannel(context)
        val saved = Saved(
            id = exam.id,
            title = exam.title.ifBlank { "آزمون" },
            className = className.ifBlank { "کلاس" },
            date = exam.date
        )
        preferences(context).edit().putString(KEY_PREFIX + exam.id, gson.toJson(saved)).apply()
        return scheduleAlarm(context, saved, trigger)
    }

    fun cancel(context: Context, examId: String) {
        preferences(context).edit().remove(KEY_PREFIX + examId).apply()
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ExamReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            examId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { manager.cancel(pending) }
    }

    fun rescheduleSaved(context: Context) {
        ensureChannel(context)
        val now = System.currentTimeMillis()
        preferences(context).all.forEach { (key, value) ->
            if (!key.startsWith(KEY_PREFIX) || value !is String) return@forEach
            val saved = runCatching { gson.fromJson(value, Saved::class.java) }.getOrNull() ?: return@forEach
            val trigger = triggerTime(saved.date) ?: run {
                preferences(context).edit().remove(key).apply()
                return@forEach
            }
            if (trigger < now - 24 * 60 * 60 * 1000L) {
                preferences(context).edit().remove(key).apply()
            } else {
                scheduleAlarm(context, saved, maxOf(trigger, now + 5000L))
            }
        }
    }

    fun showNotification(context: Context, saved: Saved) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "POST_NOTIFICATIONS not granted; skipping reminder ${saved.id}")
            return
        }
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentIntent = launch?.let {
            PendingIntent.getActivity(
                context,
                saved.id.hashCode(),
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("یادآوری آزمون: ${saved.title}")
            .setContentText("${saved.className} • ${Jalali.faJalali(saved.date)}")
            .setStyle(NotificationCompat.BigTextStyle().bigText("${saved.className} • ${Jalali.faJalali(saved.date)}"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(saved.id.hashCode(), notification)
        }
    }

    private fun scheduleAlarm(context: Context, saved: Saved, triggerAt: Long): Boolean {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val intent = Intent(context, ExamReminderReceiver::class.java).apply {
            putExtra(EXTRA_ID, saved.id)
            putExtra(EXTRA_TITLE, saved.title)
            putExtra(EXTRA_CLASS, saved.className)
            putExtra(EXTRA_DATE, saved.date)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            saved.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return runCatching {
            val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
            if (exact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                Log.w(TAG, "Exact alarm not allowed; using inexact alarm for ${saved.id}")
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
            true
        }.onFailure {
            Log.e(TAG, "Failed to schedule exam reminder ${saved.id}", it)
        }.getOrDefault(false)
    }

    private fun triggerTime(iso: String): Long? {
        val parts = iso.split("-")
        if (parts.size < 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        val examCal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, 9, 0, 0)
        }
        val examTime = examCal.timeInMillis
        val examDayEnd = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, 23, 59, 59)
        }.timeInMillis
        examCal.add(Calendar.DAY_OF_YEAR, -1)
        val remindTime = examCal.timeInMillis
        val now = System.currentTimeMillis()
        return when {
            remindTime > now -> remindTime
            examDayEnd > now && examTime > 0 -> now + 5000L
            else -> null
        }
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
