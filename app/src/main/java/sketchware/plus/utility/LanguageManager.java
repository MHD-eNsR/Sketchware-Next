package sketchware.plus.utility;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/**
 * The in-app language. "system" follows the device, "ar" forces Arabic and "en" forces English.
 * AppCompat stores the choice itself, so the override survives restarts; this class keeps a copy
 * in our own preferences so the settings screen can show which language is active.
 */
public final class LanguageManager {

    public static final String SYSTEM = "system";
    public static final String ARABIC = "ar";
    public static final String ENGLISH = "en";

    private static final String PREFS = "app_language";
    private static final String KEY = "language";

    private LanguageManager() {
    }

    public static String get(Context context) {
        if (context == null) return SYSTEM;
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return preferences.getString(KEY, SYSTEM);
    }

    public static void set(Context context, String language) {
        if (context == null) return;
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, language).apply();
        apply(language);
    }

    /** Applies the stored choice; called once when the process starts and whenever it changes. */
    public static void apply(Context context) {
        apply(get(context));
    }

    private static void apply(String language) {
        LocaleListCompat locales;
        if (ARABIC.equals(language)) {
            locales = LocaleListCompat.forLanguageTags("ar");
        } else if (ENGLISH.equals(language)) {
            locales = LocaleListCompat.forLanguageTags("en");
        } else {
            locales = LocaleListCompat.getEmptyLocaleList();
        }
        AppCompatDelegate.setApplicationLocales(locales);
    }

    /** The language the UI is actually in right now, "ar" or "en". */
    public static String currentUiLanguage(Context context) {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        String tag = null;
        if (!locales.isEmpty() && locales.get(0) != null) {
            tag = locales.get(0).getLanguage();
        }
        if (tag != null && !tag.isEmpty()) return tag.startsWith("ar") ? ARABIC : ENGLISH;
        String system = java.util.Locale.getDefault().getLanguage();
        return system.startsWith("ar") ? ARABIC : ENGLISH;
    }
}
