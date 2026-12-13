package sketchware.plus.ide;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.besome.sketch.beans.ProjectFileBean;

import java.util.ArrayList;
import java.util.List;

import mod.jbk.util.LogUtil;
import sketchware.next.R;
import sketchware.plus.ai.LayoutPreviewer;
import sketchware.plus.ai.SketchwareXmlBridge;

/**
 * Takes an Android XML layout and turns it into real Sketchware views on a screen.
 *
 * <p>This is the app's own layout bridge (the one the AI layout tools use) given a user-facing
 * door: paste a layout, pick the screen, preview it, apply. The result is ordinary project views,
 * so the blocks palette, the property editor and the build all see a normal screen afterwards.
 *
 * <p>Nothing here is a text-to-code trick: the XML is parsed into the same view model the visual
 * editor writes.
 */
public class XmlImportActivity extends AppCompatActivity {
    private static final String TAG = "XmlImportActivity";
    public static final String EXTRA_SC_ID = "sc_id";

    private String scId;
    private final List<ProjectFileBean> screens = new ArrayList<>();
    private String selectedXmlName;

    private LinearLayout screenList;
    private EditText input;
    private FrameLayout previewHost;
    private TextView status;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scId = getIntent().getStringExtra(EXTRA_SC_ID);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.xml_import_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(24));
        scroll.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        TextView intro = new TextView(this);
        intro.setText(R.string.xml_import_intro);
        intro.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        content.addView(intro);

        status = new TextView(this);
        status.setPadding(0, dp(10), 0, dp(10));
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        content.addView(status);

        content.addView(label(R.string.xml_import_screen));
        screenList = new LinearLayout(this);
        screenList.setOrientation(LinearLayout.VERTICAL);
        content.addView(screenList);

        content.addView(label(R.string.xml_import_xml));
        input = new EditText(this);
        input.setHint(R.string.xml_import_xml_hint);
        input.setTypeface(Typeface.MONOSPACE);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setMinLines(10);
        content.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(10), 0, 0);
        content.addView(actions);
        actions.addView(button(R.string.xml_import_preview, view -> preview()));
        Button apply = button(R.string.xml_import_apply, view -> apply());
        LinearLayout.LayoutParams applyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        applyParams.leftMargin = dp(8);
        actions.addView(apply, applyParams);

        previewHost = new FrameLayout(this);
        LinearLayout.LayoutParams hostParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hostParams.topMargin = dp(12);
        content.addView(previewHost, hostParams);

        loadScreens();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void loadScreens() {
        a.a.a.hC fileManager = scId == null ? null : a.a.a.jC.b(scId);
        if (fileManager == null) {
            status.setText(R.string.xml_import_no_project);
            return;
        }
        screens.clear();
        try {
            screens.addAll(fileManager.b());
            screens.addAll(fileManager.c());
        } catch (Exception e) {
            LogUtil.e(TAG, "Could not read the project's screens", e);
        }
        if (screens.isEmpty()) {
            status.setText(R.string.xml_import_no_screens);
            return;
        }
        for (ProjectFileBean file : screens) {
            screenList.addView(screenRow(file));
        }
        select(screens.get(0));
    }

    private View screenRow(ProjectFileBean file) {
        TextView row = new TextView(this);
        row.setText(file.getXmlName());
        row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        row.setPadding(dp(10), dp(10), dp(10), dp(10));
        row.setOnClickListener(view -> select(file));
        return row;
    }

    private void select(ProjectFileBean file) {
        selectedXmlName = file.getXmlName();
        for (int i = 0; i < screenList.getChildCount(); i++) {
            View child = screenList.getChildAt(i);
            if (child instanceof TextView) {
                TextView row = (TextView) child;
                boolean chosen = row.getText().toString().equals(selectedXmlName);
                row.setTypeface(chosen ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                row.setBackgroundColor(chosen ? 0x225B3DF5 : 0x00000000);
            }
        }
        status.setText(getString(R.string.xml_import_target, selectedXmlName));
    }

    private void preview() {
        String xml = sanitized();
        if (xml.isEmpty() || selectedXmlName == null) {
            status.setText(R.string.xml_import_empty);
            return;
        }
        try {
            View preview = LayoutPreviewer.createPreview(this, scId, xml, selectedXmlName);
            previewHost.removeAllViews();
            if (preview != null) {
                previewHost.addView(preview);
            }
            status.setText(R.string.xml_import_preview_ready);
        } catch (Throwable t) {
            LogUtil.e(TAG, "Layout preview failed", t);
            status.setText(getString(R.string.xml_import_failed, String.valueOf(t.getMessage())));
        }
    }

    private void apply() {
        final String xml = sanitized();
        final String target = selectedXmlName;
        if (xml.isEmpty() || target == null) {
            status.setText(R.string.xml_import_empty);
            return;
        }
        status.setText(R.string.xml_import_working);
        new Thread(() -> {
            try {
                boolean applied = SketchwareXmlBridge.applyAiXmlToSketchware(this, scId, target, xml);
                runOnUiThread(() -> {
                    if (applied) {
                        Toast.makeText(this, getString(R.string.xml_import_applied, target), Toast.LENGTH_LONG).show();
                        finish();
                    } else {
                        status.setText(R.string.xml_import_nothing);
                    }
                });
            } catch (Exception e) {
                LogUtil.e(TAG, "Applying the layout failed", e);
                runOnUiThread(() -> status.setText(getString(R.string.xml_import_failed,
                        e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage())));
            }
        }, "xml-import").start();
    }

    private String sanitized() {
        return SketchwareXmlBridge.sanitizeAiXmlInput(input.getText().toString()).trim();
    }

    private TextView label(int text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        label.setPadding(0, dp(16), 0, dp(6));
        return label;
    }

    private Button button(int text, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setOnClickListener(listener);
        return button;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }
}
