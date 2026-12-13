package sketchware.plus.git.ui;

import sketchware.next.R;
import mod.hey.studios.util.Helper;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;

import sketchware.plus.git.GitHubApiClient;
import sketchware.plus.git.JGitEngine;
import sketchware.plus.git.SketchwareGitSync;

public class InitGitRepoDialog {

    public interface InitCallback {
        void onSuccess(String remoteUrl);
        void onError(String message);
    }

    public static void show(Context context, String scId, String defaultRepoName, InitCallback callback) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 24);

        RadioGroup radioGroup = new RadioGroup(context);
        RadioButton rbAuto = new RadioButton(context);
        rbAuto.setText(Helper.getResString(R.string.ui_automatic_create_new_github_repository));
        rbAuto.setChecked(true);
        RadioButton rbManual = new RadioButton(context);
        rbManual.setText(Helper.getResString(R.string.ui_manual_link_existing_github_repository_url));

        radioGroup.addView(rbAuto);
        radioGroup.addView(rbManual);
        layout.addView(radioGroup);

        TextInputLayout tilRepoName = new TextInputLayout(context, null, com.google.android.material.R.attr.textInputStyle);
        tilRepoName.setHint(Helper.getResString(R.string.ui_repository_name));
        tilRepoName.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        EditText etRepoName = new EditText(context);
        etRepoName.setText(defaultRepoName != null ? defaultRepoName.replaceAll("[^a-zA-Z0-9_-]", "_") : "MySketchwareApp");
        tilRepoName.addView(etRepoName);
        layout.addView(tilRepoName);

        CheckBox cbPrivate = new MaterialCheckBox(context);
        cbPrivate.setText(Helper.getResString(R.string.ui_private_repository));
        cbPrivate.setChecked(true);
        layout.addView(cbPrivate);

        TextInputLayout tilRemoteUrl = new TextInputLayout(context, null, com.google.android.material.R.attr.textInputStyle);
        tilRemoteUrl.setHint(Helper.getResString(R.string.ui_existing_remote_git_url_https_github_com_user_re));
        tilRemoteUrl.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        EditText etRemoteUrl = new EditText(context);
        tilRemoteUrl.addView(etRemoteUrl);
        tilRemoteUrl.setVisibility(LinearLayout.GONE);
        layout.addView(tilRemoteUrl);

        radioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == rbAuto.getId()) {
                tilRepoName.setVisibility(LinearLayout.VISIBLE);
                cbPrivate.setVisibility(LinearLayout.VISIBLE);
                tilRemoteUrl.setVisibility(LinearLayout.GONE);
            } else {
                tilRepoName.setVisibility(LinearLayout.GONE);
                cbPrivate.setVisibility(LinearLayout.GONE);
                tilRemoteUrl.setVisibility(LinearLayout.VISIBLE);
            }
        });

        new MaterialAlertDialogBuilder(context)
                .setTitle(Helper.getResString(R.string.ui_initialize_git_repository))
                .setView(layout)
                .setPositiveButton(Helper.getResString(R.string.ui_initialize),  (dialog, which) -> {
                    if (rbAuto.isChecked()) {
                        if (!GitHubApiClient.isLoggedIn(context)) {
                            new MaterialAlertDialogBuilder(context)
                                    .setTitle(Helper.getResString(R.string.ui_authentication_required))
                                    .setMessage(Helper.getResString(R.string.ui_you_must_be_logged_in_to_github_to_create_a_repo))
                                    .setPositiveButton(Helper.getResString(R.string.ui_sign_in_to_github),  (d, w) -> context.startActivity(new Intent(context, GitHubAuthActivity.class)))
                                    .setNegativeButton(Helper.getResString(R.string.common_word_cancel),  null)
                                    .show();
                            if (callback != null) callback.onError(Helper.getResString(R.string.code_authentication_required_please_sign_in));
                            return;
                        }

                        String repoName = etRepoName.getText().toString().trim();
                        if (TextUtils.isEmpty(repoName)) {
                            if (callback != null) callback.onError(Helper.getResString(R.string.code_repository_name_cannot_be_empty));
                            return;
                        }

                        String token = GitHubApiClient.getStoredToken(context);
                        GitHubApiClient client = new GitHubApiClient();
                        client.createRepository(token, repoName, Helper.getResString(R.string.code_created_from_sketchware_next), cbPrivate.isChecked(), new GitHubApiClient.ApiCallback<GitHubApiClient.RepositoryInfo>() {
                            @Override
                            public void onSuccess(GitHubApiClient.RepositoryInfo result) {
                                try {
                                    File gitRepoDir = SketchwareGitSync.getGitRepoDir(scId);
                                    JGitEngine.initRepository(gitRepoDir);
                                    if (callback != null) callback.onSuccess(result.cloneUrlHttp);
                                } catch (Exception e) {
                                    if (callback != null) callback.onError(Helper.getResString(R.string.code_failed_to_init_local_repo) + e.getMessage());
                                }
                            }

                            @Override
                            public void onError(String errorMessage) {
                                if (callback != null) callback.onError(Helper.getResString(R.string.code_github_api_error) + errorMessage);
                            }
                        });
                    } else {
                        String remoteUrl = etRemoteUrl.getText().toString().trim();
                        if (TextUtils.isEmpty(remoteUrl)) {
                            if (callback != null) callback.onError(Helper.getResString(R.string.code_remote_url_cannot_be_empty));
                            return;
                        }

                        try {
                            File gitRepoDir = SketchwareGitSync.getGitRepoDir(scId);
                            JGitEngine.initRepository(gitRepoDir);
                            if (callback != null) callback.onSuccess(remoteUrl);
                        } catch (Exception e) {
                            if (callback != null) callback.onError(Helper.getResString(R.string.code_failed_to_init_local_repo) + e.getMessage());
                        }
                    }
                })
                .setNegativeButton(Helper.getResString(R.string.common_word_cancel),  null)
                .show();
    }
}
