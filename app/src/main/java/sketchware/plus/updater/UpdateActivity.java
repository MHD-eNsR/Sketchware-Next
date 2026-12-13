package sketchware.plus.updater;

import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;
import java.util.Locale;

import sketchware.next.R;

/**
 * "Check for updates": shows the published build, its bilingual changelog, the patch and full
 * sizes, and runs the patch-first / full-APK-fallback flow. The system installer confirmation comes
 * after this screen.
 *
 * Every sentence comes from resources in the app's language, and a check that fails is described in
 * plain words: the HTTP code or exception behind it goes to the log, never on screen.
 */
public class UpdateActivity extends BaseAppCompatActivity {

    private enum State { CHECKING, LATEST, NO_MANIFEST, ERROR, AVAILABLE, WORKING, READY }

    private UpdateManager.UpdateInfo info;

    private LinearLayout header;
    private TextView headerLabel;
    private TextView versionBig;
    private TextView versionCurrent;

    private LinearLayout stateBlock;
    private ProgressBar stateSpinner;
    private TextView stateTitle;
    private TextView stateMessage;
    private MaterialButton stateAction;

    private LinearLayout updateBlock;
    private LinearLayout statPatchCard;
    private View statFullCard;
    private TextView statPatchValue;
    private TextView statFullValue;
    private TextView statReason;
    private LinearLayout changes;
    private LinearLayout progressBlock;
    private LinearProgressIndicator progress;
    private TextView progressText;

    private LinearLayout ctaBar;
    private MaterialButton action;
    private TextView actionHint;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_update);

        header = findViewById(R.id.header);
        headerLabel = findViewById(R.id.header_label);
        versionBig = findViewById(R.id.version_big);
        versionCurrent = findViewById(R.id.version_current);

        stateBlock = findViewById(R.id.state_block);
        stateSpinner = findViewById(R.id.state_spinner);
        stateTitle = findViewById(R.id.state_title);
        stateMessage = findViewById(R.id.state_message);
        stateAction = findViewById(R.id.state_action);

        updateBlock = findViewById(R.id.update_block);
        statPatchCard = findViewById(R.id.stat_patch_card);
        statFullCard = findViewById(R.id.stat_full_card);
        statReason = findViewById(R.id.stat_reason);
        statPatchValue = findViewById(R.id.stat_patch_value);
        statFullValue = findViewById(R.id.stat_full_value);
        changes = findViewById(R.id.changes);
        progressBlock = findViewById(R.id.progress_block);
        progress = findViewById(R.id.progress);
        progressText = findViewById(R.id.progress_text);

        ctaBar = findViewById(R.id.cta_bar);
        action = findViewById(R.id.action);
        actionHint = findViewById(R.id.action_hint);

        versionBig.setText(installedVersionName());
        versionCurrent.setText(installedVersionText());
        action.setOnClickListener(v -> startUpdate());
        stateAction.setOnClickListener(v -> load());

        show(State.CHECKING);
        load();
    }

    // ------------------------------------------------------------------ states

    private void show(State state) {
        stateBlock.setVisibility(View.GONE);
        updateBlock.setVisibility(View.GONE);
        ctaBar.setVisibility(View.GONE);
        stateSpinner.setVisibility(View.GONE);
        stateAction.setVisibility(View.GONE);

        switch (state) {
            case CHECKING:
                headerLabel.setText(R.string.update_header_checking);
                stateBlock.setVisibility(View.VISIBLE);
                stateSpinner.setVisibility(View.VISIBLE);
                stateTitle.setText(R.string.update_checking_title);
                stateMessage.setText(R.string.update_checking_message);
                break;
            case LATEST:
                headerLabel.setText(R.string.update_header_current);
                stateBlock.setVisibility(View.VISIBLE);
                stateTitle.setText(R.string.update_status_latest);
                stateMessage.setText(R.string.update_state_latest_message);
                break;
            case NO_MANIFEST:
                headerLabel.setText(R.string.update_header_current);
                stateBlock.setVisibility(View.VISIBLE);
                stateTitle.setText(R.string.update_status_latest);
                stateMessage.setText(R.string.update_state_no_manifest_message);
                break;
            case ERROR:
                headerLabel.setText(R.string.update_header_failed);
                stateBlock.setVisibility(View.VISIBLE);
                stateTitle.setText(R.string.update_state_failed_title);
                stateAction.setVisibility(View.VISIBLE);
                break;
            case READY:
                headerLabel.setText(R.string.update_header_ready);
                stateBlock.setVisibility(View.VISIBLE);
                stateTitle.setText(R.string.update_state_ready_title);
                stateMessage.setText(R.string.update_state_ready_message);
                break;
            case AVAILABLE:
                headerLabel.setText(R.string.update_header_new);
                updateBlock.setVisibility(View.VISIBLE);
                ctaBar.setVisibility(View.VISIBLE);
                progressBlock.setVisibility(View.GONE);
                action.setEnabled(true);
                action.setText(R.string.update_action_install);
                actionHint.setVisibility(View.VISIBLE);
                break;
            case WORKING:
                headerLabel.setText(R.string.update_header_new);
                updateBlock.setVisibility(View.VISIBLE);
                ctaBar.setVisibility(View.VISIBLE);
                progressBlock.setVisibility(View.VISIBLE);
                action.setEnabled(false);
                actionHint.setVisibility(View.GONE);
                break;
        }
    }

    private void showError(int messageId) {
        show(State.ERROR);
        versionBig.setText(installedVersionName());
        stateMessage.setText(messageId);
    }

    // ------------------------------------------------------------------ work

    private void load() {
        show(State.CHECKING);
        UpdateManager.check(this, (update, failure) -> runOnUiThread(() -> {
            if (failure == UpdateManager.Failure.NO_MANIFEST) {
                show(State.NO_MANIFEST);
                versionBig.setText(installedVersionName());
                return;
            }
            if (failure != UpdateManager.Failure.NONE) {
                showError(failureMessage(failure));
                return;
            }
            if (update == null) {
                show(State.LATEST);
                versionBig.setText(installedVersionName());
                return;
            }
            info = update;
            render(update);
        }));
    }

    /** Plain words for a failed check. The technical reason stays in the log. */
    private int failureMessage(UpdateManager.Failure failure) {
        switch (failure) {
            case NETWORK:
                return R.string.update_status_offline;
            case BAD_DATA:
                return R.string.update_status_bad_data;
            case SERVER:
            default:
                return R.string.update_status_server;
        }
    }

    private void render(UpdateManager.UpdateInfo update) {
        versionBig.setText(update.versionName);

        // the small update is the normal path; the full file is a fallback a person should only
        // see when there is no patch for the build installed on this phone
        boolean canPatch = update.canPatch(UpdateManager.installedVersionCode(this));
        statPatchCard.setVisibility(canPatch ? View.VISIBLE : View.GONE);
        statFullCard.setVisibility(canPatch ? View.GONE : View.VISIBLE);
        if (canPatch) statPatchValue.setText(mb(update.patchSize));
        statFullValue.setText(mb(update.size));
        statReason.setVisibility(canPatch ? View.GONE : View.VISIBLE);
        if (!canPatch) statReason.setText(R.string.update_no_patch_reason);

        boolean arabic = isArabicUi();
        List<String> primary = arabic ? update.arabicItems : update.englishItems;
        List<String> secondary = arabic ? update.englishItems : update.arabicItems;
        // the published changelog is hand written in Arabic; when the other language has nothing,
        // show the Arabic list rather than an empty screen
        if (primary.isEmpty() && !secondary.isEmpty()) {
            List<String> swap = primary;
            primary = secondary;
            secondary = swap;
        }
        if (secondary.equals(primary)) {
            secondary = java.util.Collections.emptyList();
        }

        changes.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        int count = Math.max(primary.size(), secondary.size());
        for (int i = 0; i < count; i++) {
            View row = inflater.inflate(R.layout.item_update_change, changes, false);
            TextView number = row.findViewById(R.id.number);
            TextView first = row.findViewById(R.id.text_primary);
            TextView second = row.findViewById(R.id.text_secondary);
            number.setText(String.format(Locale.US, "%d", i + 1));
            first.setText(i < primary.size() ? primary.get(i) : "");
            String other = i < secondary.size() ? secondary.get(i) : "";
            second.setText(other);
            second.setVisibility(other.isEmpty() ? View.GONE : View.VISIBLE);
            if (!arabic) {
                first.setTextDirection(View.TEXT_DIRECTION_LOCALE);
                second.setTextDirection(View.TEXT_DIRECTION_RTL);
                second.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            }
            changes.addView(row);
        }

        show(State.AVAILABLE);
    }

    private void startUpdate() {
        if (info == null) return;
        show(State.WORKING);
        progress.setProgress(0);
        progressText.setText(R.string.update_stage_working);

        new Thread(() -> {
            try {
                UpdateManager.downloadAndInstall(this, info, new UpdateManager.Progress() {
                    @Override
                    public void onProgress(String stage, int percent) {
                        runOnUiThread(() -> {
                            progress.setProgress(percent);
                            progressText.setText(String.format(getString(R.string.update_progress),
                                    stageText(stage), percent));
                        });
                    }

                    @Override
                    public void onFallback(String reason) {
                        runOnUiThread(() -> {
                            statReason.setVisibility(View.VISIBLE);
                            statReason.setText(String.format(getString(R.string.update_fell_back_to_full), reason));
                        });
                    }
                });
                runOnUiThread(() -> show(State.READY));
            } catch (Exception e) {
                Log.w("UpdateActivity", "Update did not finish", e);
                runOnUiThread(() -> {
                    show(State.ERROR);
                    stateMessage.setText(R.string.update_failed);
                    stateAction.setVisibility(View.VISIBLE);
                });
            }
        }, "update-install").start();
    }

    private String stageText(String stage) {
        switch (stage) {
            case "patch":
                return getString(R.string.update_stage_patch);
            case "full":
                return getString(R.string.update_stage_full);
            case "apply":
                return getString(R.string.update_stage_apply);
            case "verify":
                return getString(R.string.update_stage_verify);
            case "install":
                return getString(R.string.update_stage_install);
            default:
                return getString(R.string.update_stage_working);
        }
    }

    // ------------------------------------------------------------------ helpers

    private boolean isArabicUi() {
        return "ar".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
    }

    private String installedVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    private String installedVersionText() {
        try {
            PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            return getString(R.string.update_current,
                    packageInfo.versionName + " (" + packageInfo.getLongVersionCode() + ")");
        } catch (Exception e) {
            return "";
        }
    }

    private String mb(long bytes) {
        if (bytes <= 0) return getString(R.string.update_size_unknown);
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
