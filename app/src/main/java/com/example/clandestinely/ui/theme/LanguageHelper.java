package com.example.clandestinely.ui.theme;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/**
 * M6 (FR6.3): app language, "en" or "ms". AppCompatDelegate stores the choice itself
 * (manifest entry for Android 12 and older), so there's nothing else to save.
 */
public class LanguageHelper {

    public static final String EN = "en";
    public static final String MS = "ms";

    private LanguageHelper() {}

    /** The language the app is set to: the chosen one, or the phone's if none was chosen. */
    public static String get() {
        LocaleListCompat chosen = AppCompatDelegate.getApplicationLocales();
        Locale locale = chosen.isEmpty() ? Locale.getDefault() : chosen.get(0);
        return locale != null && MS.equals(locale.getLanguage()) ? MS : EN;
    }

    /** Switches the whole app and remembers it; open screens reload in the new language. */
    public static void set(String language) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language));
    }
}
