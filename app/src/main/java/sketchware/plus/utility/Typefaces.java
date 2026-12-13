package sketchware.plus.utility;

import android.content.Context;
import android.graphics.Typeface;

import androidx.core.content.res.ResourcesCompat;

import sketchware.next.R;

/**
 * The app typeface for the language being shown.
 *
 * Arabic text renders in Noto Sans Arabic, which the theme already applies; these helpers are for the
 * few places that set a typeface on a view or a paint by hand and would otherwise fall back to the
 * system font. English keeps the system typeface exactly as before.
 */
public final class Typefaces {

    private Typefaces() {
    }

    public static boolean isArabic(Context context) {
        if (context == null) return false;
        return "ar".equals(context.getResources().getConfiguration().getLocales().get(0).getLanguage());
    }

    public static Typeface regular(Context context) {
        if (!isArabic(context)) return Typeface.DEFAULT;
        Typeface typeface = ResourcesCompat.getFont(context, R.font.noto_sans_arabic_regular);
        return typeface != null ? typeface : Typeface.DEFAULT;
    }

    public static Typeface bold(Context context) {
        if (!isArabic(context)) return Typeface.DEFAULT_BOLD;
        Typeface typeface = ResourcesCompat.getFont(context, R.font.noto_sans_arabic_bold);
        return typeface != null ? typeface : Typeface.DEFAULT_BOLD;
    }
}
