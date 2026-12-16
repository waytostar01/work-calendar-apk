package com.waytostar.workcalendar;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

public class ReminderStore {
    private static final String PREFS = "workcalendar_reminders";

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void save(Context ctx, String json, String time) {
        SharedPreferences p = prefs(ctx);
        p.edit().putString("map", json == null ? "{}" : json).putString("time", time).apply();
    }

    public static JSONObject map(Context ctx) {
        try {
            return new JSONObject(prefs(ctx).getString("map", "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public static Set<String> scheduled(Context ctx) {
        Set<String> saved = prefs(ctx).getStringSet("scheduled", null);
        return saved == null ? new HashSet<String>() : new HashSet<String>(saved);
    }

    public static Set<String> fired(Context ctx) {
        Set<String> saved = prefs(ctx).getStringSet("fired", null);
        return saved == null ? new HashSet<String>() : new HashSet<String>(saved);
    }

    public static boolean isFired(Context ctx, String date) {
        return fired(ctx).contains(date);
    }

    public static void markFired(Context ctx, String date) {
        Set<String> values = fired(ctx);
        if (values.add(date)) {
            prefs(ctx).edit().putStringSet("fired", new HashSet<String>(values)).commit();
        }
    }

    public static void setFired(Context ctx, Set<String> dates) {
        prefs(ctx).edit().putStringSet("fired", new HashSet<String>(dates)).apply();
    }

    public static void setScheduled(Context ctx, Set<String> dates) {
        prefs(ctx).edit().putStringSet("scheduled", new HashSet<String>(dates)).apply();
    }

    public static String time(Context ctx) {
        return prefs(ctx).getString("time", "09:00");
    }
}
