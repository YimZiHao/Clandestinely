package com.example.clandestinely.ui.theme;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/**
 * M6 (FR6.3): app text size, "normal" or "large". Saved on the phone so it works for guests
 * and offline. Every activity calls {@link #wrap} in attachBaseContext to apply it.
 */
public class TextSizeHelper {

    public static final String NORMAL = "normal";
    public static final String LARGE = "large";

    /** How much bigger "large" is, on top of the phone's own font size setting. */
    private static final float LARGE_SCALE = 1.3f;

    private static final String PREFS = "settings";
    private static final String KEY_TEXT_SIZE = "text_size";

    private TextSizeHelper() {}

    public static String get(Context context) {
        return prefs(context).getString(KEY_TEXT_SIZE, NORMAL);
    }

    /** Saves the choice. The caller recreates the activity so it takes effect. */
    public static void set(Context context, String textSize) {
        prefs(context).edit().putString(KEY_TEXT_SIZE, textSize).apply();
    }

    /** Returns a context with the text size applied. Use in attachBaseContext. */
    public static Context wrap(Context base) {
        if (!LARGE.equals(get(base))) return base;
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.fontScale *= LARGE_SCALE;
        return base.createConfigurationContext(config);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
