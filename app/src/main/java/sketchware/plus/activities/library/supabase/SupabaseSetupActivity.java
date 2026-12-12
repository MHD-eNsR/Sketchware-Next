package sketchware.plus.activities.library.supabase;

import sketchware.next.R;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import sketchware.plus.util.library.SupabaseLibraryHandler;
import sketchware.plus.utility.SketchwareUtil;
import sketchware.plus.utility.UI;

/**
 * Project setup for the Supabase library, the way the Firebase screen collects its config:
 * the project URL and anon key are validated, stored with the project and injected into the
 * generated project as supabase_url / supabase_anon_key string resources.
 */
public class SupabaseSetupActivity extends BaseAppCompatActivity {

    private String scId;
    private SupabaseLibraryHandler handler;
    private TextInputEditText urlInput;
    private TextInputEditText keyInput;
    private MaterialSwitch enableSwitch;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        scId = savedInstanceState != null
                ? savedInstanceState.getString("sc_id")
                : getIntent().getStringExtra("sc_id");
        handler = new SupabaseLibraryHandler(scId);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (getResources().getDisplayMetrics().density * 20);
        root.setPadding(pad, pad, pad, pad);

        Toolbar toolbar = new Toolbar(this);
        toolbar.setTitle("Supabase");
        toolbar.setNavigationOnClickListener(v -> finish());
        root.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView hint = new TextView(this);
        hint.setText("Enter the project URL and anon key from your Supabase dashboard. "
                + "They are saved with this project and used by the generated app.");
        hint.setPadding(0, pad / 2, 0, pad);
        root.addView(hint);

        TextInputLayout urlLayout = new TextInputLayout(this);
        urlLayout.setHint("Project URL");
        urlInput = new TextInputEditText(this);
        urlInput.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setText(handler.getUrl());
        urlInput.setSingleLine(true);
        urlLayout.addView(urlInput);
        root.addView(urlLayout);

        TextInputLayout keyLayout = new TextInputLayout(this);
        keyLayout.setHint("Anon key");
        keyInput = new TextInputEditText(this);
        keyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        keyInput.setText(handler.getAnonKey());
        keyLayout.addView(keyInput);
        root.addView(keyLayout);

        enableSwitch = new MaterialSwitch(this);
        enableSwitch.setText("Enable Supabase for this project");
        enableSwitch.setChecked(handler.isEnabled());
        enableSwitch.setPadding(0, pad, 0, pad);
        root.addView(enableSwitch);

        MaterialButton save = new MaterialButton(this);
        save.setText(R.string.common_word_save);
        save.setOnClickListener(v -> save());
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        saveParams.gravity = Gravity.END;
        saveParams.topMargin = pad;
        root.addView(save, saveParams);

        setContentView(root);
        UI.addSystemWindowInsetToPadding(root, true, true, true, true);
    }

    private void save() {
        String url = urlInput.getText() != null ? urlInput.getText().toString().trim() : "";
        String key = keyInput.getText() != null ? keyInput.getText().toString().trim() : "";

        if (!url.isEmpty() && !SupabaseLibraryHandler.isValidUrl(url)) {
            SketchwareUtil.toastError("Project URL must look like https://your-project.supabase.co");
            return;
        }
        if (!key.isEmpty() && !SupabaseLibraryHandler.isValidAnonKey(key)) {
            SketchwareUtil.toastError("That does not look like a Supabase anon key");
            return;
        }
        if (enableSwitch.isChecked() && (url.isEmpty() || key.isEmpty())) {
            SketchwareUtil.toastError("Add the URL and anon key before enabling Supabase");
            return;
        }

        handler.setCredentials(url, key);
        handler.setEnabled(enableSwitch.isChecked());
        SketchwareUtil.toast(getString(R.string.ui_saved));
        setResult(RESULT_OK);
        finish();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("sc_id", scId);
    }
}
