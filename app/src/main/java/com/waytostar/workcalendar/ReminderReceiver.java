package com.waytostar.workcalendar;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "workcalendar_reminders";

    @Override
    public void onReceive(Context context, Intent intent) {
        String note = intent.getStringExtra("note");
        String date = intent.getStringExtra("date");
        if (note == null || note.trim().isEmpty()) return;
        if (date != null && ReminderStore.isFired(context, date)) return;

        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Напоминания календаря",
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Уведомления о договорённостях и напоминаниях");
            nm.createNotificationChannel(channel);
        }

        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = Build.VERSION.SDK_INT >= 23
                ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                : PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent content = PendingIntent.getActivity(context, 0, open, flags);

        int icon = context.getApplicationInfo().icon;
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL_ID)
                : new Notification.Builder(context);

        builder.setSmallIcon(icon)
                .setContentTitle("Напоминание на день")
                .setContentText(note.trim())
                .setStyle(new Notification.BigTextStyle().bigText(note.trim()))
                .setAutoCancel(true)
                .setContentIntent(content)
                .setDefaults(Notification.DEFAULT_ALL);

        int id = date == null ? (int) System.currentTimeMillis() : date.hashCode();
        nm.notify(id, builder.build());
        if (date != null) ReminderStore.markFired(context, date);
    }
}
