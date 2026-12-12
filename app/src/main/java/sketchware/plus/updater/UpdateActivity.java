package sketchware.plus.updater;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;

import java.util.List;
import java.util.Locale;

import sketchware.next.R;
import sketchware.plus.utility.LanguageManager;

/**
 * "Check for updates": shows the published build, its bilingual changelog, the sizes, and runs the
 * patch-first / full-APK-fallback flow. The system installer confirmation comes after this screen.
 */
public class UpdateActivity extends BaseAppCompatActivity {

    private UpdateManager.UpdateInfo info;
    private boolean showingArabic;
    private TextView status;
    private TextView changelog;
    private Button action;
    private Button language;
    private Button close;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showingArabic = "ar".equals(LanguageManager.currentUiLanguage(this));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        TextView heading = new TextView(this);
        heading.setTextSize(20f);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setText(showingArabic ? "تحديث التطبيق" : "App update");
        root.addView(heading);

        status = new TextView(this);
        status.setTextSize(14f);
        status.setPadding(0, pad / 2, 0, pad / 2);
        status.setText(showingArabic ? "بنتحقق من التحديثات…" : "Checking for updates…");
        root.addView(status);

        changelog = new TextView(this);
        changelog.setTextSize(15f);
        changelog.setPadding(0, pad / 2, 0, pad);
        root.addView(changelog, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        action = new Button(this);
        action.setVisibility(View.GONE);
        root.addView(action, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        language = new Button(this);
        language.setVisibility(View.GONE);
        language.setText(R.string.update_language_toggle);
        root.addView(language, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        close = new Button(this);
        close.setText(showingArabic ? "إغلاق" : "Close");
        close.setOnClickListener(v -> finish());
        root.addView(close, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);

        language.setOnClickListener(v -> {
            showingArabic = !showingArabic;
            render();
        });

        load();
    }

    private void load() {
        UpdateManager.check(this, (update, error) -> runOnUiThread(() -> {
            if (error != null) {
                status.setText(showingArabic
                        ? "مش قادرين نوصل للتحديثات دلوقتي\n" + error
                        : "Could not reach the update server\n" + error);
                return;
            }
            if (update == null) {
                status.setText(showingArabic
                        ? "إنت على آخر نسخة"
                        : "You are on the latest version");
                return;
            }
            info = update;
            render();
        }));
    }

    private void render() {
        if (info == null) return;
        String title = info.titleFor(showingArabic ? "ar" : "en");
        if (title == null || title.isEmpty()) {
            title = showingArabic ? "اللي جديد في النسخة " : "What is new in ";
            title += info.versionName;
        }
        StringBuilder body = new StringBuilder(title).append('\n');
        List<String> items = info.itemsFor(showingArabic ? "ar" : "en");
        for (String item : items) body.append("\n• ").append(item);
        changelog.setText(body.toString());

        String sizes;
        if (info.canPatch(UpdateManager.installedVersionCode(this))) {
            sizes = showingArabic
                    ? String.format(Locale.US, "التحديث الصغير: %s\nالملف الكامل: %s", mb(info.patchSize), mb(info.size))
                    : String.format(Locale.US, "Patch: %s\nFull download: %s", mb(info.patchSize), mb(info.size));
        } else {
            sizes = (showingArabic ? "حجم التنزيل: " : "Download size: ") + mb(info.size);
        }
        status.setText(sizes);

        action.setVisibility(View.VISIBLE);
        language.setVisibility(View.VISIBLE);
        action.setText(showingArabic ? "نزّل وثبّت" : "Download and install");
        action.setOnClickListener(v -> startUpdate());
    }

    private void startUpdate() {
        action.setEnabled(false);
        close.setEnabled(false);
        new Thread(() -> {
            try {
                UpdateManager.downloadAndInstall(this, info, (stage, percent) ->
                        runOnUiThread(() -> status.setText(stage + "… " + percent + "%")));
                runOnUiThread(() -> {
                    status.setText(showingArabic
                            ? "جهزنا الملف\nكمّل التثبيت من شاشة النظام"
                            : "The update is ready\nFinish installing from the system prompt");
                    action.setVisibility(View.GONE);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    status.setText(showingArabic
                            ? "التحديث مشي صح\nجرّب تاني أو نزّل الملف الكامل من صفحة الإصدارات"
                            : "The update did not work\nTry again, or download the full APK from the releases page");
                    action.setEnabled(true);
                    close.setEnabled(true);
                });
            }
        }, "update-install").start();
    }

    private String mb(long bytes) {
        if (bytes <= 0) return "—";
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
