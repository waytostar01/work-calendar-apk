package com.waytostar.workcalendar;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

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

    public static String time(Context ctx) {
        return prefs(ctx).getString("time", "09:00");
    }
}
