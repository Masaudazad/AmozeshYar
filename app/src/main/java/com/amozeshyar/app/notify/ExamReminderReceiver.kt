package com.amozeshyar.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ExamReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(ExamReminderScheduler.EXTRA_ID) ?: return
        val title = intent.getStringExtra(ExamReminderScheduler.EXTRA_TITLE).orEmpty()
        val className = intent.getStringExtra(ExamReminderScheduler.EXTRA_CLASS).orEmpty()
        val date = intent.getStringExtra(ExamReminderScheduler.EXTRA_DATE).orEmpty()
        ExamReminderScheduler.showNotification(
            context,
            ExamReminderScheduler.Saved(id, title, className, date)
        )
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ExamReminderScheduler.rescheduleSaved(context)
        }
    }
}
