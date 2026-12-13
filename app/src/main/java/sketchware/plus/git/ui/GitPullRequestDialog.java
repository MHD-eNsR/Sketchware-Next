package sketchware.plus.git.ui;

import sketchware.next.R;
import mod.hey.studios.util.Helper;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

import sketchware.plus.git.GitHubApiClient;

public class GitPullRequestDialog {

    public static void show(Context context, String scId, String remoteUrl) {
        if (context == null) return;

        String[] ownerAndRepo = GitHubApiClient.extractOwnerAndRepo(remoteUrl);

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 24, 32, 24);

        // What is a Pull Request info card
        MaterialCardView cardInfo = new MaterialCardView(context);
        cardInfo.setCardElevation(0);
        cardInfo.setStrokeWidth(2);
        cardInfo.setUseCompatPadding(true);

        LinearLayout innerInfo = new LinearLayout(context);
        innerInfo.setOrientation(LinearLayout.VERTICAL);
        innerInfo.setPadding(24, 20, 24, 20);

        TextView tvTitleInfo = new TextView(context);
        tvTitleInfo.setText(Helper.getResString(R.string.ui_what_is_a_pull_request));
        tvTitleInfo.setTextSize(14);
        tvTitleInfo.setTypeface(null, android.graphics.Typeface.BOLD);
        innerInfo.addView(tvTitleInfo);

        TextView tvDescInfo = new TextView(context);
        tvDescInfo.setText(Helper.getResString(R.string.ui_a_pull_request_pr_proposed_code_changes_from_a_b_2));
        tvDescInfo.setTextSize(12);
        tvDescInfo.setPadding(0, 6, 0, 0);
        innerInfo.addView(tvDescInfo);

        cardInfo.addView(innerInfo);
        layout.addView(cardInfo);

        if (ownerAndRepo == null || ownerAndRepo.length < 2) {
            TextView tvError = new TextView(context);
            tvError.setText(Helper.getResString(R.string.ui_no_github_repository_linked_please_initialize_gi_2));
            tvError.setPadding(0, 16, 0, 16);
            layout.addView(tvError);

            new MaterialAlertDialogBuilder(context)
                    .setTitle(Helper.getResString(R.string.ui_pull_request_information))
                    .setView(layout)
                    .setPositiveButton(Helper.getResString(R.string.common_word_close),  null)
                    .show();
            return;
        }

        String owner = ownerAndRepo[0];
        String repo = ownerAndRepo[1];

        TextView tvSub = new TextView(context);
        tvSub.setText(Helper.getResString(R.string.ui_repository) + owner + "/" + repo);
        tvSub.setPadding(0, 8, 0, 12);
        tvSub.setTextSize(13);
        layout.addView(tvSub);

        ProgressBar progressBar = new ProgressBar(context);
        layout.addView(progressBar);

        ListView listView = new ListView(context);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 600);
        listView.setLayoutParams(listParams);
        listView.setVisibility(View.GONE);
        layout.addView(listView);

        MaterialAlertDialogBuilder mainDialog = new MaterialAlertDialogBuilder(context)
                .setTitle(Helper.getResString(R.string.ui_pull_requests_2) + owner + "/" + repo + ")")
                .setView(layout)
                .setPositiveButton(Helper.getResString(R.string.common_word_close),  null);

        mainDialog.show();

        String token = GitHubApiClient.getStoredToken(context);
        GitHubApiClient client = new GitHubApiClient();
        client.fetchPullRequests(token, owner, repo, new GitHubApiClient.ApiCallback<List<GitHubApiClient.PullRequestInfo>>() {
            @Override
            public void onSuccess(List<GitHubApiClient.PullRequestInfo> result) {
                progressBar.setVisibility(View.GONE);
                listView.setVisibility(View.VISIBLE);

                List<String> displayItems = new ArrayList<>();
                if (result != null && !result.isEmpty()) {
                    for (GitHubApiClient.PullRequestInfo pr : result) {
                        String stateBadge = "OPEN".equalsIgnoreCase(pr.state) ? "[OPEN]" : "[CLOSED]";
                        displayItems.add(stateBadge + " #" + pr.number + ": " + pr.title + "\nBy @" + pr.author + " (" + pr.headBranch + " -> " + pr.baseBranch + ")");
                    }
                } else {
                    displayItems.add("No open or recent Pull Requests found.");
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_list_item_1, displayItems);
                listView.setAdapter(adapter);

                listView.setOnItemClickListener((parent, view, position, id) -> {
                    if (result != null && position < result.size()) {
                        showPrDetails(context, result.get(position));
                    }
                });
            }

            @Override
            public void onError(String errorMessage) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(context, Helper.getResString(R.string.ui_failed_to_load_prs) + errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private static void showPrDetails(Context context, GitHubApiClient.PullRequestInfo pr) {
        ScrollView scrollView = new ScrollView(context);
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 24, 32, 24);

        TextView tvTitle = new TextView(context);
        tvTitle.setText("#" + pr.number + " " + pr.title);
        tvTitle.setTextSize(16);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        layout.addView(tvTitle);

        TextView tvMeta = new TextView(context);
        tvMeta.setText(Helper.getResString(R.string.ui_author) + pr.author + "\nStatus: " + pr.state.toUpperCase() + "\nBranches: " + pr.headBranch + " ➔ " + pr.baseBranch + "\nCreated: " + pr.createdAt);
        tvMeta.setPadding(0, 12, 0, 16);
        tvMeta.setTextSize(13);
        layout.addView(tvMeta);

        MaterialCardView cardBody = new MaterialCardView(context);
        cardBody.setCardElevation(0);
        cardBody.setStrokeWidth(2);

        TextView tvBody = new TextView(context);
        tvBody.setPadding(24, 24, 24, 24);
        tvBody.setText(TextUtils.isEmpty(pr.body) ? Helper.getResString(R.string.code_no_description_provided) : pr.body);
        cardBody.addView(tvBody);
        layout.addView(cardBody);

        LinearLayout rowButtons = new LinearLayout(context);
        rowButtons.setOrientation(LinearLayout.HORIZONTAL);
        rowButtons.setPadding(0, 24, 0, 0);

        MaterialButton btnOpenBrowser = new MaterialButton(context);
        btnOpenBrowser.setText(Helper.getResString(R.string.ui_open_in_github));
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p1.setMarginEnd(8);
        btnOpenBrowser.setLayoutParams(p1);
        rowButtons.addView(btnOpenBrowser);

        MaterialButton btnCopyLink = new MaterialButton(context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnCopyLink.setText(Helper.getResString(R.string.ui_copy_link));
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        btnCopyLink.setLayoutParams(p2);
        rowButtons.addView(btnCopyLink);

        layout.addView(rowButtons);
        scrollView.addView(layout);

        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(Helper.getResString(R.string.ui_pull_request_details))
                .setView(scrollView)
                .setPositiveButton(Helper.getResString(R.string.common_word_close),  null);

        dialog.show();

        btnOpenBrowser.setOnClickListener(v -> {
            if (!TextUtils.isEmpty(pr.htmlUrl)) {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(pr.htmlUrl));
                    context.startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(context, Helper.getResString(R.string.ui_could_not_open_browser) + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnCopyLink.setOnClickListener(v -> {
            if (!TextUtils.isEmpty(pr.htmlUrl)) {
                ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("PR Link", pr.htmlUrl);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(context, Helper.getResString(R.string.ui_pr_link_copied_to_clipboard), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
