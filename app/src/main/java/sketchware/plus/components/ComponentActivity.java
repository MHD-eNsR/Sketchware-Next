package sketchware.plus.components;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import mod.jbk.util.LogUtil;
import sketchware.next.R;

/**
 * The components screen: what this app can download, what is installed, and one button per pack.
 *
 * <p>Opened from the drawer, and also opened by a build that stopped because a project needs a pack
 * nobody installed, with those packs preselected and a single install button at the top.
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
        ArrayList<String> ids = getIntent().getStringArrayListExtra(EXTRA_COMPONENT_IDS);
        if (ids != null) {
            preselected.addAll(ids);
        }
        scId = getIntent().getStringExtra(EXTRA_SC_ID);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(color(com.google.android.material.R.attr.colorSurface));

        MaterialToolbar toolbar = new MaterialToolbar(this);
        toolbar.setTitle(R.string.components_title);
        toolbar.setSubtitle(R.string.components_subtitle);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(view -> finish());
        root.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(8), dp(16), dp(32));
        scroll.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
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

    private void render() {
        if (content == null) {
            return;
        }
        content.removeAllViews();

        status = new TextView(this);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        status.setTextColor(color(com.google.android.material.R.attr.colorOnSurfaceVariant));
        status.setPadding(0, dp(4), 0, dp(8));
        content.addView(status);

        ComponentManifest manifest = ComponentManifest.load(this);
        if (manifest == null) {
            status.setText(R.string.components_manifest_missing);
            content.addView(secondaryButton(R.string.components_refresh, view -> refreshManifest()));
        } else {
            renderRequired(manifest);
            renderPacks(manifest);
        }
        renderPlatforms();
        renderGradle();
    }

    private void renderRequired(ComponentManifest manifest) {
        if (preselected.isEmpty()) {
            return;
        }
        List<ComponentManifest.Component> toInstall = new ArrayList<>();
        long bytes = 0L;
        for (ComponentManifest.Component component : manifest.resolve(preselected)) {
            if (!ComponentStore.isInstalled(this, component.id)) {
                toInstall.add(component);
                bytes += component.size;
            }
        }
        if (toInstall.isEmpty()) {
            return;
        }
        MaterialCardView card = card(com.google.android.material.R.attr.colorPrimaryContainer);
        LinearLayout body = cardBody(card);
        TextView title = text(R.string.components_required_title, 16, true);
        title.setTextColor(color(com.google.android.material.R.attr.colorOnPrimaryContainer));
        body.addView(title);
        TextView requiredBody = new TextView(this);
        requiredBody.setText(getString(R.string.components_required_body, toInstall.size(),
                ComponentManifest.formatSize(bytes)));
        requiredBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        requiredBody.setTextColor(color(com.google.android.material.R.attr.colorOnPrimaryContainer));
        requiredBody.setPadding(0, dp(4), 0, dp(12));
        body.addView(requiredBody);
        MaterialButton install = primaryButton(R.string.components_install_all, view -> installAll(toInstall));
        body.addView(install, wrapParams(0));
        content.addView(card, cardParams());
    }

    private void renderPacks(ComponentManifest manifest) {
        sectionHeader(R.string.components_section_libraries);
        for (ComponentManifest.Component component : manifest.getComponents()) {
            content.addView(packCard(component), cardParams());
        }
    }

    /** The manifest names packs in English; a pack we know by id gets the name this language uses. */
    private CharSequence packTitle(ComponentManifest.Component component) {
        int resource = packTitleResource(component.id);
        return resource != 0 ? getString(resource) : component.title;
    }

    private static int packTitleResource(String id) {
        switch (id) {
            case "libs-firebase":
                return R.string.components_pack_title_firebase;
            case "libs-playservices":
                return R.string.components_pack_title_playservices;
            case "libs-supabase":
                return R.string.components_pack_title_supabase;
            case "libs-kotlin":
                return R.string.components_pack_title_kotlin;
            case "libs-extras":
                return R.string.components_pack_title_extras;
            default:
                return 0;
        }
    }

    private View packCard(ComponentManifest.Component component) {
        boolean installed = ComponentStore.isInstalled(this, component.id);
        MaterialCardView card = card(com.google.android.material.R.attr.colorSurfaceContainerLow);
        LinearLayout body = cardBody(card);

        TextView title = text(packTitle(component).toString(), 16, true);
        title.setTextColor(color(com.google.android.material.R.attr.colorOnSurface));
        // One line, cut with an ellipsis: a long pack name must never reach the action below it.
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        body.addView(title);

        TextView details = new TextView(this);
        details.setText(getString(R.string.components_pack_details,
                getString(installed ? R.string.components_installed : R.string.components_not_installed),
                ComponentManifest.formatSize(component.size), component.provides.size()));
        details.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        details.setTextColor(installed
                ? color(androidx.appcompat.R.attr.colorPrimary)
                : color(com.google.android.material.R.attr.colorOnSurfaceVariant));
        body.addView(details);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(12), 0, 0);
        body.addView(actions);

        if (installed) {
            actions.addView(secondaryButton(R.string.components_remove, view -> {
                ComponentInstaller.remove(this, component);
                render();
            }), wrapParams(0));
        } else {
            actions.addView(primaryButton(R.string.components_install,
                    view -> installAll(Collections.singletonList(component))), wrapParams(0));
        }
        return card;
    }

    private void renderPlatforms() {
        List<SdkRepository.SdkPackage> platforms = SdkRepository.load(this);
        sectionHeader(R.string.components_platforms_title);
        if (platforms.isEmpty()) {
            content.addView(secondaryButton(R.string.components_refresh_sdk, view -> refreshSdkIndex()));
            return;
        }
        int shown = 0;
        for (SdkRepository.SdkPackage platform : platforms) {
            if (shown++ >= 6 && !SdkRepository.isInstalled(this, platform)) {
                continue;
            }
            content.addView(platformCard(platform), cardParams());
        }
    }

    private View platformCard(SdkRepository.SdkPackage platform) {
        boolean installed = SdkRepository.isInstalled(this, platform);
        MaterialCardView card = card(com.google.android.material.R.attr.colorSurfaceContainerLow);
        LinearLayout body = cardBody(card);
        TextView platformTitle = text(platform.displayName, 16, true);
        platformTitle.setSingleLine(true);
        platformTitle.setEllipsize(TextUtils.TruncateAt.END);
        body.addView(platformTitle);
        TextView details = new TextView(this);
        details.setText(getString(R.string.components_platform_details,
                platform.apiLevel, ComponentManifest.formatSize(platform.size)));
        details.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        details.setTextColor(color(com.google.android.material.R.attr.colorOnSurfaceVariant));
        body.addView(details);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(12), 0, 0);
        body.addView(actions);
        if (installed) {
            actions.addView(secondaryButton(R.string.components_remove, view -> {
                SdkInstaller.remove(this, platform);
                render();
            }), wrapParams(0));
            if (scId != null) {
                actions.addView(secondaryButton(R.string.components_use_for_project,
                        view -> usePlatformForProject(platform)), wrapParams(dp(8)));
            }
        } else {
            actions.addView(primaryButton(R.string.components_install, view -> installPlatform(platform)),
                    wrapParams(0));
        }
        return card;
    }

    private void renderGradle() {
        List<GradleRepository.Distribution> distributions = GradleRepository.load(this);
        sectionHeader(R.string.components_gradle_title);
        if (distributions.isEmpty()) {
            content.addView(secondaryButton(R.string.components_refresh_gradle, view -> refreshGradleIndex()));
            return;
        }
        int shown = 0;
        for (GradleRepository.Distribution distribution : distributions) {
            if (shown++ >= 5) {
                break;
            }
            content.addView(gradleCard(distribution), cardParams());
        }
    }

    private View gradleCard(GradleRepository.Distribution distribution) {
        boolean installed = GradleRepository.isInstalled(this, distribution);
        MaterialCardView card = card(com.google.android.material.R.attr.colorSurfaceContainerLow);
        LinearLayout body = cardBody(card);
        TextView gradleTitle = text(getString(R.string.components_gradle_version, distribution.version), 16, true);
        gradleTitle.setSingleLine(true);
        gradleTitle.setEllipsize(TextUtils.TruncateAt.END);
        body.addView(gradleTitle);
        TextView details = new TextView(this);
        details.setText(ComponentManifest.formatSize(distribution.size) + " - "
                + getString(installed ? R.string.components_installed : R.string.components_not_installed));
        details.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        details.setTextColor(color(com.google.android.material.R.attr.colorOnSurfaceVariant));
        body.addView(details);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(12), 0, 0);
        body.addView(actions);
        if (installed) {
            actions.addView(secondaryButton(R.string.components_remove, view -> {
                GradleInstaller.remove(this, distribution);
                render();
            }), wrapParams(0));
        } else {
            actions.addView(primaryButton(R.string.components_install, view -> installGradle(distribution)),
                    wrapParams(0));
        }
        if (scId != null) {
            actions.addView(secondaryButton(R.string.components_use_for_project,
                    view -> useGradleForProject(distribution)), wrapParams(dp(8)));
        }
        return card;
    }

    private void installAll(List<ComponentManifest.Component> components) {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                ComponentInstaller.installAll(this, components, (message, percent) ->
                        runOnUiThread(() -> status.setText(message + " (" + percent + "%)")));
                runOnUiThread(() -> {
                    Toast.makeText(this, R.string.components_installed_toast, Toast.LENGTH_SHORT).show();
                    render();
                });
            } catch (Exception e) {
                LogUtil.e(TAG, "Component install failed", e);
                runOnUiThread(() -> {
                    status.setText(getString(R.string.components_install_failed, String.valueOf(e.getMessage())));
                    render();
                });
            }
        }, "component-install").start();
    }

    private void installPlatform(SdkRepository.SdkPackage platform) {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                SdkInstaller.install(this, platform, (message, percent) ->
                        runOnUiThread(() -> status.setText(message + " (" + percent + "%)")));
                runOnUiThread(() -> {
                    Toast.makeText(this, R.string.components_installed_toast, Toast.LENGTH_SHORT).show();
                    render();
                });
            } catch (Exception e) {
                LogUtil.e(TAG, "Platform install failed", e);
                runOnUiThread(() -> {
                    status.setText(getString(R.string.components_install_failed, String.valueOf(e.getMessage())));
                    render();
                });
            }
        }, "sdk-install").start();
    }

    private void installGradle(GradleRepository.Distribution distribution) {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                GradleInstaller.install(this, distribution, (message, percent) ->
                        runOnUiThread(() -> status.setText(message + " (" + percent + "%)")));
                runOnUiThread(() -> {
                    Toast.makeText(this, R.string.components_installed_toast, Toast.LENGTH_SHORT).show();
                    render();
                });
            } catch (Exception e) {
                LogUtil.e(TAG, "Gradle download failed", e);
                runOnUiThread(() -> {
                    status.setText(getString(R.string.components_install_failed, String.valueOf(e.getMessage())));
                    render();
                });
            }
        }, "gradle-install").start();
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
            Toast.makeText(this, getString(R.string.components_install_failed, String.valueOf(e.getMessage())),
                    Toast.LENGTH_LONG).show();
        }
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
            Toast.makeText(this, getString(R.string.components_install_failed, String.valueOf(e.getMessage())),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void refreshManifest() {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                ComponentManifest.fetch(this);
                runOnUiThread(this::render);
            } catch (Exception e) {
                LogUtil.e(TAG, "Could not fetch the component manifest", e);
                runOnUiThread(() -> status.setText(
                        getString(R.string.components_install_failed, String.valueOf(e.getMessage()))));
            }
        }, "component-manifest").start();
    }

    private void refreshSdkIndex() {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                SdkRepository.fetch(this);
                runOnUiThread(this::render);
            } catch (Exception e) {
                LogUtil.e(TAG, "Could not fetch the SDK index", e);
                runOnUiThread(() -> status.setText(
                        getString(R.string.components_install_failed, String.valueOf(e.getMessage()))));
            }
        }, "sdk-index").start();
    }

    private void refreshGradleIndex() {
        status.setText(R.string.components_downloading);
        new Thread(() -> {
            try {
                GradleRepository.fetch(this);
                runOnUiThread(this::render);
            } catch (Exception e) {
                LogUtil.e(TAG, "Could not fetch the Gradle index", e);
                runOnUiThread(() -> status.setText(
                        getString(R.string.components_install_failed, String.valueOf(e.getMessage()))));
            }
        }, "gradle-index").start();
    }

    // ---------------------------------------------------------------------------------------------
    // Small view helpers, so every card and button in this screen looks like the same screen.
    // ---------------------------------------------------------------------------------------------

    private void sectionHeader(int text) {
        TextView header = new TextView(this);
        header.setText(text);
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setTextColor(color(com.google.android.material.R.attr.colorOnSurface));
        header.setPadding(0, dp(24), 0, dp(8));
        content.addView(header);
    }

    /** A card is a FrameLayout, so its children would stack on top of each other. Every card body
     * goes in here instead. */
    private LinearLayout cardBody(MaterialCardView card) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        card.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return body;
    }

    private MaterialCardView card(int backgroundAttr) {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(20));
        card.setCardElevation(0f);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(color(com.google.android.material.R.attr.colorOutlineVariant));
        card.setCardBackgroundColor(color(backgroundAttr));
        card.setContentPadding(dp(16), dp(14), dp(16), dp(14));
        return card;
    }

    private TextView text(int text, int sizeSp, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT_BOLD);
        }
        view.setTextColor(color(com.google.android.material.R.attr.colorOnSurface));
        return view;
    }

    private TextView text(String text, int sizeSp, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT_BOLD);
        }
        view.setTextColor(color(com.google.android.material.R.attr.colorOnSurface));
        return view;
    }

    private MaterialButton primaryButton(int text, View.OnClickListener listener) {
        MaterialButton button = new MaterialButton(this);
        button.setText(text);
        button.setCornerRadius(dp(14));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setBackgroundTintList(ColorStateList.valueOf(
                color(androidx.appcompat.R.attr.colorPrimary)));
        button.setTextColor(color(com.google.android.material.R.attr.colorOnPrimary));
        button.setOnClickListener(listener);
        return button;
    }

    private MaterialButton secondaryButton(int text, View.OnClickListener listener) {
        MaterialButton button = new MaterialButton(this);
        button.setText(text);
        button.setCornerRadius(dp(14));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setBackgroundTintList(ColorStateList.valueOf(
                color(com.google.android.material.R.attr.colorSurfaceContainerHigh)));
        button.setTextColor(color(com.google.android.material.R.attr.colorOnSurface));
        button.setOnClickListener(listener);
        return button;
    }

    private int color(int attr) {
        return MaterialColors.getColor(this, attr, 0);
    }

    private LinearLayout.LayoutParams wrapParams(int leftMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.leftMargin = leftMargin;
        return params;
    }

    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(10);
        return params;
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
