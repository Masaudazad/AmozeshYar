package com.amozeshyar.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** بعد از ریستارت، فقط کانال اعلان را آماده می‌کند؛ زمان‌بندی از داخل اپ تازه می‌شود */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        try { ExamReminderReceiver.ensureChannel(context); } catch (Exception ignored) {}
    }
}
