package sketchware.plus.components;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import mod.jbk.util.LogUtil;
import sketchware.next.R;

/**
 * The components screen: what the app can download, what is installed, and one button per pack.
 *
 * <p>It opens from the drawer, and it is also opened by a build that stopped because a project
 * needs a pack nobody installed, with those packs preselected and a single install button.
 */
public class ComponentActivity extends AppCompatActivity {
    private static final String TAG = "ComponentActivity";
    public static final String EXTRA_COMPONENT_IDS = "component_ids";
    public static final String EXTRA_SC_ID = "sc_id";

    private LinearLayout content;
    private TextView status;
    private final List<String> preselected = new ArrayList<>();
    private String scId;
    private boolean refreshedOnce;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.components_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        ArrayList<String> ids = getIntent().getStringArrayListExtra(EXTRA_COMPONENT_IDS);
        if (ids != null) {
            preselected.addAll(ids);
        }
        scId = getIntent().getStringExtra(EXTRA_SC_ID);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(16), dp(20), dp(24));
        scroll.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        TextView intro = new TextView(this);
        intro.setText(R.string.components_intro);
        intro.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        content.addView(intro);

        status = new TextView(this);
        status.setPadding(0, dp(12), 0, dp(12));
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        content.addView(status);

        render();
        refreshIndexesQuietly();
    }

    /**
     * Keeps the lists current without the user hunting for a refresh button: the packs manifest is
     * re-read from the release, and the SDK and Gradle indexes are fetched the first time they are
     * needed. Failures are silent, because the bundled manifest and any cached index still work.
     */
    private void refreshIndexesQuietly() {
        if (refreshedOnce) {
            return;
        }
        refreshedOnce = true;
        new Thread(() -> {
            boolean changed = false;
            try {
                ComponentManifest.fetch(this);
                changed = true;
            } catch (Exception e) {
                LogUtil.w(TAG, "Could not refresh the component manifest", e);
            }
            if (SdkRepository.load(this).isEmpty()) {
                try {
                    SdkRepository.fetch(this);
                    changed = true;
                } catch (Exception e) {
                    LogUtil.w(TAG, "Could not refresh the SDK index", e);
                }
            }
            if (GradleRepository.load(this).isEmpty()) {
                try {
                    GradleRepository.fetch(this);
                    changed = true;
                } catch (Exception e) {
                    LogUtil.w(TAG, "Could not refresh the Gradle index", e);
                }
            }
            if (changed) {
                runOnUiThread(this::render);
            }
        }, "component-refresh").start();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void render() {
        if (content == null) {
            return;
        }
        while (content.getChildCount() > 2) {
            content.removeViewAt(2);
        }

        ComponentManifest manifest = ComponentManifest.load(this);
        if (manifest == null) {
            status.setText(R.string.components_manifest_missing);
            content.addView(button(R.string.components_refresh, view -> refreshManifest()));
            renderPlatforms();
            renderGradle();
            return;
        }

        List<ComponentManifest.Component> required = Collections.emptyList();
        if (!preselected.isEmpty()) {
            required = manifest.resolve(preselected);
        }
        List<ComponentManifest.Component> toInstall = new ArrayList<>();
        long bytes = 0L;
        for (ComponentManifest.Component component : required) {
            if (!ComponentStore.isInstalled(this, component.id)) {
                toInstall.add(component);
                bytes += component.size;
            }
        }
        if (!toInstall.isEmpty()) {
            status.setText("Required for this project: " + toInstall.size() + " component(s), "
                    + ComponentManifest.formatSize(bytes));
            final List<ComponentManifest.Component> install = toInstall;
            content.addView(button(R.string.components_install_all, view -> installAll(install)));
        } else {
            status.setText("");
        }

        for (ComponentManifest.Component component : manifest.getComponents()) {
            content.addView(row(component));
        }
        renderPlatforms();
        renderGradle();
    }

    private void renderPlatforms() {
        List<SdkRepository.SdkPackage> platforms = SdkRepository.load(this);

        TextView header = new TextView(this);
        header.setText(R.string.components_platforms_title);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        header.setPadding(0, dp(28), 0, dp(4));
        content.addView(header);

        TextView intro = new TextView(this);
        intro.setText(R.string.components_platforms_intro);
        intro.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        content.addView(intro);

        if (platforms.isEmpty()) {
            content.addView(button(R.string.components_refresh_sdk, view -> refreshSdkIndex()));
            return;
        }

        for (SdkRepository.SdkPackage platform : platforms) {
            content.addView(platformRow(platform));
        }
    }

    private void renderGradle() {
        List<GradleRepository.Distribution> distributions = GradleRepository.load(this);

        TextView header = new TextView(this);
        header.setText(R.string.components_gradle_title);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        header.setPadding(0, dp(28), 0, dp(4));
        content.addView(header);

        TextView intro = new TextView(this);
        intro.setText(R.string.components_gradle_intro);
        intro.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        content.addView(intro);

        if (distributions.isEmpty()) {
            content.addView(button(R.string.components_refresh_gradle, view -> refreshGradleIndex()));
            return;
        }

        int shown = 0;
        for (GradleRepository.Distribution distribution : distributions) {
            if (shown++ >= 8) {
                break;
            }
            content.addView(gradleRow(distribution));
        }
    }

    private View gradleRow(GradleRepository.Distribution distribution) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(12), 0, dp(12));

        boolean installed = GradleRepository.isInstalled(this, distribution);

        TextView title = new TextView(this);
        title.setText("Gradle " + distribution.version);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        row.addView(title);

        TextView details = new TextView(this);
        details.setText(ComponentManifest.formatSize(distribution.size)
                + " - " + getString(installed ? R.string.components_installed : R.string.components_not_installed));
        details.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        row.addView(details);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(8), 0, 0);
        row.addView(actions);

        Button action = button(installed ? R.string.components_remove : R.string.components_install, view -> {
            if (installed) {
                GradleInstaller.remove(this, distribution);
                render();
            } else {
                installGradle(distribution);
            }
        });
        actions.addView(action);

        if (scId != null) {
            Button use = button(R.string.components_use_for_project, view -> useGradleForProject(distribution));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.leftMargin = dp(8);
            actions.addView(use, params);
        }

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.addView(row);
        View divider = new View(this);
        divider.setBackgroundColor(0x22888888);
        wrapper.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        return wrapper;
    }

    private void installGradle(GradleRepository.Distribution distribution) {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                GradleInstaller.install(this, distribution, (message, percent) ->
                        runOnUiThread(() -> status.setText(message + " (" + percent + "%)")));
                runOnUiThread(() -> {
                    Toast.makeText(this, "Gradle " + distribution.version + " downloaded", Toast.LENGTH_SHORT).show();
                    render();
                });
            } catch (Exception e) {
                LogUtil.e(TAG, "Gradle download failed", e);
                runOnUiThread(() -> {
                    status.setText("Download failed: " + e.getMessage());
                    render();
                });
            }
        }, "gradle-install").start();
    }

    private void useGradleForProject(GradleRepository.Distribution distribution) {
        if (scId == null) {
            return;
        }
        try {
            GradleInstaller.useForProject(scId, distribution);
            Toast.makeText(this, R.string.components_used_for_project, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            LogUtil.e(TAG, "Could not pin Gradle to the project", e);
            Toast.makeText(this, "Could not pin it: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void refreshGradleIndex() {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                GradleRepository.fetch(this);
                runOnUiThread(this::render);
            } catch (Exception e) {
                LogUtil.e(TAG, "Could not fetch the Gradle index", e);
                runOnUiThread(() -> status.setText("Could not get the Gradle list: " + e.getMessage()));
            }
        }, "gradle-index").start();
    }

    private View platformRow(SdkRepository.SdkPackage platform) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(12), 0, dp(12));

        boolean installed = SdkRepository.isInstalled(this, platform);

        TextView title = new TextView(this);
        title.setText(platform.displayName);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        row.addView(title);

        TextView details = new TextView(this);
        details.setText("API " + platform.apiLevel + " - " + ComponentManifest.formatSize(platform.size)
                + " - " + getString(installed ? R.string.components_installed : R.string.components_not_installed));
        details.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        row.addView(details);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(8), 0, 0);
        row.addView(actions);

        Button action = button(installed ? R.string.components_remove : R.string.components_install, view -> {
            if (installed) {
                SdkInstaller.remove(this, platform);
                render();
            } else {
                installPlatform(platform);
            }
        });
        actions.addView(action);

        if (installed && scId != null) {
            Button use = button(R.string.components_use_for_project, view -> usePlatformForProject(platform));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.leftMargin = dp(8);
            actions.addView(use, params);
        }

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.addView(row);
        View divider = new View(this);
        divider.setBackgroundColor(0x22888888);
        wrapper.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        return wrapper;
    }

    private void installPlatform(SdkRepository.SdkPackage platform) {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                SdkInstaller.install(this, platform, (message, percent) ->
                        runOnUiThread(() -> status.setText(message + " (" + percent + "%)")));
                runOnUiThread(() -> {
                    Toast.makeText(this, platform.displayName + " installed", Toast.LENGTH_SHORT).show();
                    render();
                });
            } catch (Exception e) {
                LogUtil.e(TAG, "Platform install failed", e);
                runOnUiThread(() -> {
                    status.setText("Install failed: " + e.getMessage());
                    render();
                });
            }
        }, "sdk-install").start();
    }

    private void usePlatformForProject(SdkRepository.SdkPackage platform) {
        if (scId == null) {
            return;
        }
        try {
            new mod.hey.studios.build.BuildSettings(scId).setValue(
                    mod.hey.studios.build.BuildSettings.SETTING_ANDROID_JAR_PATH,
                    SdkRepository.jarFile(this, platform).getAbsolutePath());
            Toast.makeText(this, R.string.components_used_for_project, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            LogUtil.e(TAG, "Could not set the project's android.jar", e);
            Toast.makeText(this, "Could not set it: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void refreshSdkIndex() {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                SdkRepository.fetch(this);
                runOnUiThread(this::render);
            } catch (Exception e) {
                LogUtil.e(TAG, "Could not fetch the SDK index", e);
                runOnUiThread(() -> status.setText("Could not get the SDK list: " + e.getMessage()));
            }
        }, "sdk-index").start();
    }

    private View row(ComponentManifest.Component component) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(14), 0, dp(14));

        boolean installed = ComponentStore.isInstalled(this, component.id);

        TextView title = new TextView(this);
        title.setText(component.title);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        row.addView(title);

        TextView details = new TextView(this);
        details.setText(ComponentManifest.formatSize(component.size)
                + " - " + component.provides.size() + " libraries - "
                + getString(installed ? R.string.components_installed : R.string.components_not_installed));
        details.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        row.addView(details);

        Button action = button(installed ? R.string.components_remove : R.string.components_install,
                view -> {
                    if (installed) {
                        ComponentInstaller.remove(this, component);
                        render();
                    } else {
                        installAll(Collections.singletonList(component));
                    }
                });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.START;
        params.topMargin = dp(8);
        row.addView(action, params);

        View divider = new View(this);
        divider.setBackgroundColor(0x22888888);
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.addView(row);
        wrapper.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        return wrapper;
    }

    private Button button(int text, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setOnClickListener(listener);
        return button;
    }

    private void installAll(List<ComponentManifest.Component> components) {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                ComponentInstaller.installAll(this, components, (message, percent) ->
                        runOnUiThread(() -> status.setText(message + " (" + percent + "%)")));
                runOnUiThread(() -> {
                    Toast.makeText(this, "Components installed", Toast.LENGTH_SHORT).show();
                    render();
                });
            } catch (Exception e) {
                LogUtil.e(TAG, "Component install failed", e);
                runOnUiThread(() -> {
                    status.setText("Install failed: " + e.getMessage());
                    render();
                });
            }
        }, "component-install").start();
    }

    private void refreshManifest() {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                ComponentManifest.fetch(this);
                runOnUiThread(this::render);
            } catch (Exception e) {
                LogUtil.e(TAG, "Could not fetch the component manifest", e);
                runOnUiThread(() -> status.setText("Could not get the list: " + e.getMessage()));
            }
        }, "component-manifest").start();
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    /** Opens the screen with the given packs preselected. */
    public static void open(Activity activity, List<String> componentIds) {
        open(activity, null, componentIds);
    }

    /** Opens the screen for a project, so an installed platform can be picked for it. */
    public static void open(Activity activity, String scId, List<String> componentIds) {
        Intent intent = new Intent(activity, ComponentActivity.class);
        if (scId != null && !scId.isEmpty()) {
            intent.putExtra(EXTRA_SC_ID, scId);
        }
        if (componentIds != null && !componentIds.isEmpty()) {
            intent.putStringArrayListExtra(EXTRA_COMPONENT_IDS, new ArrayList<>(componentIds));
        }
        activity.startActivity(intent);
    }
}
