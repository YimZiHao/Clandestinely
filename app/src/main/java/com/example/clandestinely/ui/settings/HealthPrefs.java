package com.example.clandestinely.ui.settings;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.clandestinely.data.model.Health;

/**
 * M6 (FR6.2): the health ticks kept on the phone, so they show for guests and offline.
 * Same shape as SavedLocationStore. Signed-in users also have them in users/{uid}.health.
 */
public class HealthPrefs {

    private static final String PREFS = "settings";
    private static final String KEY_HEAT = "health_heat";
    private static final String KEY_BREATHING = "health_breathing";
    private static final String KEY_UV = "health_uv";

    private HealthPrefs() {}

    public static Health load(Context context) {
        SharedPreferences prefs = prefs(context);
        Health health = new Health();
        health.setHeatSensitive(prefs.getBoolean(KEY_HEAT, false));
        health.setAsthma(prefs.getBoolean(KEY_BREATHING, false));
        health.setUvSensitive(prefs.getBoolean(KEY_UV, false));
        return health;
    }

    public static void save(Context context, Health health) {
        prefs(context).edit()
                .putBoolean(KEY_HEAT, health.getHeatSensitive())
                .putBoolean(KEY_BREATHING, health.getAsthma())
                .putBoolean(KEY_UV, health.getUvSensitive())
                .apply();
    }

    /** Removes the ticks (e.g. on sign-out, so the next user doesn't see them). */
    public static void clear(Context context) {
        prefs(context).edit().remove(KEY_HEAT).remove(KEY_BREATHING).remove(KEY_UV).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
