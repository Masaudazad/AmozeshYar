package com.amozeshyar.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;

public class ExamReminderReceiver extends BroadcastReceiver {
    public static final String CHANNEL_ID = "exam_reminders_high";
    public static final String CHANNEL_STATUS = "exam_status_high";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            String title = intent.getStringExtra("title");
            String body = intent.getStringExtra("body");
            int id = intent.getIntExtra("nid", (int) (System.currentTimeMillis() & 0xffff));
            boolean sticky = intent.getBooleanExtra("sticky", false);
            if (title == null) title = "یادآوری آزمون";
            if (body == null) body = "آزمون نزدیک دارید — آموزشیار";

            ensureChannel(context);

            Intent open = new Intent(context, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            open.putExtra("open_exams", true);
            PendingIntent pi = PendingIntent.getActivity(
                context, id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                b = new Notification.Builder(context, CHANNEL_ID);
            } else {
                b = new Notification.Builder(context);
            }
            b.setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body).setBigContentTitle(title))
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setAutoCancel(!sticky)
                .setOngoing(sticky)
                .setOnlyAlertOnce(false)
                .setContentIntent(pi)
                .setTicker(title + " — " + body)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true);

            if (Build.VERSION.SDK_INT >= 21) {
                b.setVisibility(Notification.VISIBILITY_PUBLIC);
                b.setCategory(Notification.CATEGORY_REMINDER);
                b.setPriority(Notification.PRIORITY_HIGH);
                b.setColor(Color.parseColor("#4F46E5"));
            }
            if (Build.VERSION.SDK_INT < 26) {
                b.setDefaults(Notification.DEFAULT_ALL);
                b.setPriority(Notification.PRIORITY_MAX);
            }

            NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                Notification n = b.build();
                // بالا نگه داشتن در کشوی اعلان
                if (Build.VERSION.SDK_INT >= 16) {
                    n.flags |= Notification.FLAG_HIGH_PRIORITY;
                }
                nm.notify(id, n);
            }
        } catch (Exception ignored) {}
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            // کانال با اهمیت بالا — بالای سایر اعلان‌ها
            NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "یادآوری فوری آزمون‌ها", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("اعلان آزمون از روز قبل تا روز برگزاری");
            ch.enableVibration(true);
            ch.enableLights(true);
            ch.setLightColor(Color.parseColor("#4F46E5"));
            ch.setShowBadge(true);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            if (Build.VERSION.SDK_INT >= 29) {
                ch.setAllowBubbles(true);
            }
            nm.createNotificationChannel(ch);

            NotificationChannel st = new NotificationChannel(
                CHANNEL_STATUS, "وضعیت آزمون‌های نزدیک", NotificationManager.IMPORTANCE_HIGH);
            st.setDescription("خلاصه آزمون‌های فعال");
            st.enableVibration(true);
            st.setShowBadge(true);
            nm.createNotificationChannel(st);
        }
    }

    /** نمایش فوری خلاصه آزمون‌های نزدیک (sticky تا روز آزمون) */
    public static void showStatus(Context context, String title, String body) {
        try {
            ensureChannel(context);
            Intent open = new Intent(context, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            open.putExtra("open_exams", true);
            PendingIntent pi = PendingIntent.getActivity(
                context, 99901, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                b = new Notification.Builder(context, CHANNEL_STATUS);
            } else {
                b = new Notification.Builder(context);
            }
            b.setContentTitle(title != null ? title : "آزمون نزدیک")
                .setContentText(body != null ? body : "")
                .setStyle(new Notification.BigTextStyle().bigText(body).setBigContentTitle(title))
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setAutoCancel(false)
                .setOngoing(true)
                .setContentIntent(pi)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true);
            if (Build.VERSION.SDK_INT >= 21) {
                b.setPriority(Notification.PRIORITY_HIGH);
                b.setCategory(Notification.CATEGORY_REMINDER);
                b.setColor(Color.parseColor("#4F46E5"));
                b.setVisibility(Notification.VISIBILITY_PUBLIC);
            }
            NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(99901, b.build());
        } catch (Exception ignored) {}
    }
}
