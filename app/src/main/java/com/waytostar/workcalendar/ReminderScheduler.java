package com.waytostar.workcalendar;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.HashSet;
import java.util.Set;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

public class ReminderScheduler {
    private static final String TAG = "ReminderScheduler";

    public static void reschedule(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        cancelAll(ctx, am);

        pruneFired(ctx);
        JSONObject map = ReminderStore.map(ctx);
        int[] hm = parseTime(ReminderStore.time(ctx));
        Set<String> scheduled = new HashSet<String>();
        Iterator<String> it = map.keys();
        while (it.hasNext()) {
            String date = it.next();
            String note = map.optString(date, "");
            if (note == null || note.trim().isEmpty()) continue;
            if (ReminderStore.isFired(ctx, date)) continue;
            long trigger = triggerAt(date, hm[0], hm[1]);
            if (trigger <= 0) continue;
            PendingIntent pi = pending(ctx, date, note);
            if (pi == null) continue;
            try {
                if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                    am.set(AlarmManager.RTC_WAKEUP, trigger, pi);
                } else if (Build.VERSION.SDK_INT >= 23) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi);
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, trigger, pi);
                }
            } catch (SecurityException e) {
                am.set(AlarmManager.RTC_WAKEUP, trigger, pi);
            } catch (Exception e) {
                Log.w(TAG, "schedule failed for " + date, e);
            }
            scheduled.add(date);
        }
        ReminderStore.setScheduled(ctx, scheduled);
    }

    private static void pruneFired(Context ctx) {
        Set<String> fired = ReminderStore.fired(ctx);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        boolean changed = false;
        Iterator<String> it = fired.iterator();
        while (it.hasNext()) {
            if (it.next().compareTo(today) < 0) {
                it.remove();
                changed = true;
            }
        }
        if (changed) ReminderStore.setFired(ctx, fired);
    }

    private static void cancelAll(Context ctx, AlarmManager am) {
        Set<String> dates = new HashSet<String>(ReminderStore.scheduled(ctx));
        JSONObject map = ReminderStore.map(ctx);
        Iterator<String> it = map.keys();
        while (it.hasNext()) dates.add(it.next());
        for (String date : dates) {
            PendingIntent pi = pending(ctx, date, "");
            if (pi == null) continue;
            am.cancel(pi);
            pi.cancel();
        }
        ReminderStore.setScheduled(ctx, new HashSet<String>());
    }

    private static PendingIntent pending(Context ctx, String date, String note) {
        Intent intent = new Intent(ctx, ReminderReceiver.class);
        intent.setData(android.net.Uri.parse("workcalendar://reminder/" + date));
        intent.putExtra("date", date);
        intent.putExtra("note", note == null ? "" : note);
        int flags = Build.VERSION.SDK_INT >= 23
                ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                : PendingIntent.FLAG_UPDATE_CURRENT;
        try {
            return PendingIntent.getBroadcast(ctx, date.hashCode(), intent, flags);
        } catch (Exception e) {
            return null;
        }
    }

    private static int[] parseTime(String value) {
        int h = 9;
        int m = 0;
        if (value != null) {
            String[] parts = value.split(":");
            if (parts.length == 2) {
                try {
                    h = Integer.parseInt(parts[0].trim());
                    m = Integer.parseInt(parts[1].trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (h < 0 || h > 23) h = 9;
        if (m < 0 || m > 59) m = 0;
        return new int[]{h, m};
    }

    private static long triggerAt(String date, int hour, int minute) {
        try {
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            fmt.setLenient(false);
            Date parsed = fmt.parse(date);
            if (parsed == null) return -1;

            Calendar target = Calendar.getInstance();
            target.setTime(parsed);
            target.set(Calendar.HOUR_OF_DAY, hour);
            target.set(Calendar.MINUTE, minute);
            target.set(Calendar.SECOND, 0);
            target.set(Calendar.MILLISECOND, 0);

            long now = System.currentTimeMillis();
            if (target.getTimeInMillis() <= now) return -1;
            return target.getTimeInMillis();
        } catch (Exception e) {
            return -1;
        }
    }

}
