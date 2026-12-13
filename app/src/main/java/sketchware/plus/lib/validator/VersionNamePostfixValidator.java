package sketchware.plus.lib.validator;

import sketchware.next.R;
import mod.hey.studios.util.Helper;
import android.content.Context;

import com.google.android.material.textfield.TextInputLayout;

import java.util.regex.Pattern;

import a.a.a.MB;

public class VersionNamePostfixValidator extends MB {

    private static final Pattern VERSION_NAME_POSTFIX_PATTERN = Pattern.compile("^[a-zA-Z0-9_]*");

    public VersionNamePostfixValidator(Context context, TextInputLayout textInputLayout) {
        super(context, textInputLayout);
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        String se = s.toString();
        if (VERSION_NAME_POSTFIX_PATTERN.matcher(se).matches()) {
            b.setError(null);
            d = true;
        } else if (se.contains(" ")) {
            b.setError(Helper.getResString(R.string.ui_spaces_aren_t_allowed_to_prevent_crashes));
            d = false;
        } else {
            b.setError(Helper.getResString(R.string.ui_only_use_letters_a_za_z_numbers_and_special_char));
            d = false;
        }
    }
}
