package a.a.a;

import android.content.Context;

import com.google.android.material.textfield.TextInputLayout;

import java.util.regex.Pattern;

import sketchware.next.R;

/**
 * Validates one field of the certificate screen against a pattern, with a message that says what is
 * allowed and shows an example.
 *
 * <p>The name fields used to be checked by {@link RB}, which only accepted lowercase letters,
 * digits, underscores and spaces. That refused a person's own name and city ("Mohamed Elsayed",
 * "Cairo") with a message that did not say what was wrong, so the screen looked broken.
 */
public class CertificateFieldValidator extends MB {

    private final Pattern pattern;
    private final int minLength;
    private final int maxLength;
    private final int errorMessage;

    public CertificateFieldValidator(Context context, TextInputLayout textInputLayout,
                                     String pattern, int minLength, int maxLength, int errorMessage) {
        super(context, textInputLayout);
        this.pattern = Pattern.compile(pattern);
        this.minLength = minLength;
        this.maxLength = maxLength;
        this.errorMessage = errorMessage;
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        Context context = getContext();
        String value = s.toString().trim();
        if (value.length() < minLength || value.length() > maxLength) {
            b.setErrorEnabled(true);
            if (context != null) {
                if (value.length() > maxLength) {
                    b.setError(context.getString(R.string.invalid_value_max_lenth, maxLength));
                } else {
                    b.setError(context.getString(R.string.invalid_value_min_lenth, minLength));
                }
            }
            d = false;
        } else if (!pattern.matcher(value).matches()) {
            b.setErrorEnabled(true);
            if (context != null) {
                b.setError(context.getString(errorMessage));
            }
            d = false;
        } else {
            b.setErrorEnabled(false);
            d = true;
        }
    }
}
