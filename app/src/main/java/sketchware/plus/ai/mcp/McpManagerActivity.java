package sketchware.plus.ai.mcp;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import mod.hey.studios.util.Helper;
import sketchware.next.R;
import sketchware.next.databinding.ActivityMcpManagerBinding;
import sketchware.plus.utility.SketchwareUtil;

public class McpManagerActivity extends BaseAppCompatActivity
        implements McpLog.Listener, McpServer.StatusListener, TunnelManager.Listener {

    private static final String PREFS_NAME = "sketchware_mcp_prefs";
    private static final String KEY_API_KEY = "mcp_api_key";
    private static final String KEY_PORT = "mcp_port";

    private ActivityMcpManagerBinding binding;
    private String scId;
    private ActionLogAdapter adapter;
    private SharedPreferences prefs;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);
        binding = ActivityMcpManagerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        scId = getIntent().getStringExtra("sc_id");
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.mcp_manager_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());

        adapter = new ActionLogAdapter(this::confirmAndUndo);
        binding.actionLogRecycler.setLayoutManager(new LinearLayoutManager(this));
        binding.actionLogRecycler.setAdapter(adapter);

        currentApiKeyText(); // Ensures key is initialized in prefs

        McpServer server = McpServer.getInstance();
        server.init(this);
        if (!isServerRunning()) {
            TunnelManager.getInstance().prewarm(this);
        }

        binding.btnToggleServer.setOnClickListener(v -> toggleServer());
        binding.btnTokenSettings.setOnClickListener(v -> showAccessTokenDialog());
        binding.btnNewUrl.setOnClickListener(v -> {
            if (isServerRunning()) {
                SketchwareUtil.toast(Helper.getResString(R.string.mcp_stop_first_url));
                return;
            }
            TunnelManager.clearSavedCredentials(this);
            TunnelManager.getInstance().prewarm(this);
            SketchwareUtil.toast(Helper.getResString(R.string.mcp_generating_endpoint));
        });
        binding.btnCopyUrl.setOnClickListener(v -> {
            String pub = TunnelManager.getInstance().getPublicMcpUrl();
            String url = !pub.isEmpty() ? pub : server.getEndpointUrl();
            copyText("Bridge Endpoint URL", url);
        });
        binding.btnCopyKey.setOnClickListener(v -> copyText("Access Token", currentApiKeyText()));
        binding.btnCopyConfig.setOnClickListener(v -> {
            String pub = TunnelManager.getInstance().getPublicMcpUrl();
            String url = !pub.isEmpty() ? pub : server.getEndpointUrl();
            String key = currentApiKeyText();
            String json = "{\n  \"mcpServers\": {\n    \"sketchware-plus\": {\n      \"url\": \""
                    + url + "\",\n      \"headers\": {\n        \"X-API-Key\": \""
                    + key + "\"\n      }\n    }\n  }\n}";
            copyText("MCP JSON Config", json);
        });
        binding.btnGeminiSetup.setOnClickListener(v -> showGeminiSetupDialog());
        binding.btnClearLog.setOnClickListener(v -> {
            if (scId != null && !scId.trim().isEmpty()) {
                ioExecutor.execute(() -> McpLog.clear(scId));
            }
        });

        McpLog.addListener(this);
        server.addStatusListener(this);
        TunnelManager.getInstance().addListener(this);

        updateServerUi();

        boolean isProjectContext = scId != null && !scId.trim().isEmpty() && !"system".equalsIgnoreCase(scId);
        binding.actionHistoryCard.setVisibility(isProjectContext ? View.VISIBLE : View.GONE);
        if (isProjectContext) {
            reloadLog();
        }
    }

    private void showGeminiSetupDialog() {
        String pub = TunnelManager.getInstance().getPublicMcpUrl();
        String url = !pub.isEmpty() ? pub : McpServer.getInstance().getEndpointUrl();
        String clientId = McpOAuthManager.STATIC_CLIENT_ID;
        String key = currentApiKeyText();
        boolean isPublic = !pub.isEmpty();
        String cliCommand = "gemini mcp add --transport http --header \"X-API-Key: " + key + "\" sketchware-plus " + url;

        com.google.android.material.bottomsheet.BottomSheetDialog sheet =
                new com.google.android.material.bottomsheet.BottomSheetDialog(this);
        View sheetView = getLayoutInflater().inflate(R.layout.dialog_mcp_gemini_setup, null);
        sheet.setContentView(sheetView);

        View offlineBanner = sheetView.findViewById(R.id.gemini_offline_banner);
        TextView urlText = sheetView.findViewById(R.id.gemini_url_text);
        TextView clientIdText = sheetView.findViewById(R.id.gemini_client_id_text);
        TextView tokenText = sheetView.findViewById(R.id.gemini_token_text);
        TextView cliText = sheetView.findViewById(R.id.gemini_cli_text);

        MaterialButton btnCopyUrl = sheetView.findViewById(R.id.btn_copy_gemini_url);
        MaterialButton btnCopyClientId = sheetView.findViewById(R.id.btn_copy_gemini_client_id);
        MaterialButton btnCopyToken = sheetView.findViewById(R.id.btn_copy_gemini_token);
        MaterialButton btnCopyCli = sheetView.findViewById(R.id.btn_copy_gemini_cli);
        MaterialButton btnClose = sheetView.findViewById(R.id.btn_gemini_close);
        MaterialButton btnDone = sheetView.findViewById(R.id.btn_gemini_done);

        offlineBanner.setVisibility(isPublic ? View.GONE : View.VISIBLE);
        urlText.setText(url);
        clientIdText.setText(clientId);
        tokenText.setText(key);
        cliText.setText(cliCommand);

        btnCopyUrl.setOnClickListener(v -> copyWithFeedback(btnCopyUrl, "Copy", "Gemini MCP URL", url));
        btnCopyClientId.setOnClickListener(v -> copyWithFeedback(btnCopyClientId, "Copy ID", "OAuth Client ID", clientId));
        btnCopyToken.setOnClickListener(v -> copyWithFeedback(btnCopyToken, "Copy", "Access Token", key));
        btnCopyCli.setOnClickListener(v -> copyWithFeedback(btnCopyCli, "Copy", "Gemini CLI Command", cliCommand));
        btnClose.setOnClickListener(v -> sheet.dismiss());
        btnDone.setOnClickListener(v -> sheet.dismiss());

        sheet.setOnShowListener(d -> {
            View bottomSheet = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                com.google.android.material.bottomsheet.BottomSheetBehavior<View> behavior =
                        com.google.android.material.bottomsheet.BottomSheetBehavior.from(bottomSheet);
                behavior.setSkipCollapsed(true);
                behavior.setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
            }
        });
        sheet.show();
    }

    private void copyWithFeedback(MaterialButton button, String defaultLabel, String clipLabel, String text) {
        copyText(clipLabel, text);
        button.setText(Helper.getResString(R.string.mcp_copied));
        button.postDelayed(() -> {
            if (!isFinishing() && !isDestroyed()) {
                button.setText(defaultLabel);
            }
        }, 1500);
    }

    private void showAccessTokenDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_mcp_token_settings, null);
        com.google.android.material.textfield.TextInputEditText tokenInput = dialogView.findViewById(R.id.token_input);
        MaterialButton btnRegen = dialogView.findViewById(R.id.btn_regen_token);

        String currentKey = currentApiKeyText();
        tokenInput.setText(currentKey);

        btnRegen.setOnClickListener(v -> {
            if (isServerRunning()) {
                SketchwareUtil.toast(Helper.getResString(R.string.mcp_stop_first_token));
                return;
            }
            String fresh = generateApiKey();
            tokenInput.setText(fresh);
            prefs.edit().putString(KEY_API_KEY, fresh).apply();
            McpServer.getInstance().onApiKeyChanged(fresh);
            SketchwareUtil.toast(Helper.getResString(R.string.mcp_new_token));
        });

        new MaterialAlertDialogBuilder(this)
                .setTitle(Helper.getResString(R.string.mcp_token_settings))
                .setView(dialogView)
                .setPositiveButton(Helper.getResString(R.string.mcp_save), (d, w) -> {
                    String val = tokenInput.getText() != null ? tokenInput.getText().toString().trim() : "";
                    if (!val.isEmpty()) {
                        prefs.edit().putString(KEY_API_KEY, val).apply();
                        McpServer.getInstance().onApiKeyChanged(val);
                        SketchwareUtil.toast(Helper.getResString(R.string.mcp_token_saved));
                    }
                })
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        McpLog.removeListener(this);
        McpServer.getInstance().removeStatusListener(this);
        TunnelManager.getInstance().removeListener(this);
        ioExecutor.shutdown();
    }

    private String currentApiKeyText() {
        String key = prefs.getString(KEY_API_KEY, "");
        if (key == null || key.trim().isEmpty()) {
            key = generateApiKey();
            prefs.edit().putString(KEY_API_KEY, key).apply();
        }
        return key;
    }

    private boolean isServerRunning() {
        return McpServer.getInstance().isRunning() || TunnelManager.getInstance().isRunning();
    }

    private static String generateApiKey() {
        byte[] bytes = new byte[12];
        new SecureRandom().nextBytes(bytes);
        StringBuilder sb = new StringBuilder("swp_");
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private void startServerService(int port) {
        String key = currentApiKeyText();
        prefs.edit().putInt(KEY_PORT, port).putString(KEY_API_KEY, key).apply();
        Intent startIntent = new Intent(this, McpService.class);
        startIntent.setAction(McpService.ACTION_START);
        startIntent.putExtra(McpService.EXTRA_SC_ID, scId);
        startIntent.putExtra(McpService.EXTRA_PORT, port);
        startIntent.putExtra(McpService.EXTRA_API_KEY, key);
        ContextCompat.startForegroundService(this, startIntent);
    }

    private void checkAndRequestBatteryOptimization() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.mcp_battery_title)
                        .setMessage(R.string.mcp_battery_message)
                        .setPositiveButton(R.string.mcp_battery_allow, (d, w) -> {
                            try {
                                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                                intent.setData(Uri.parse("package:" + getPackageName()));
                                startActivity(intent);
                            } catch (Exception e) {
                                try {
                                    Intent intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                                    startActivity(intent);
                                } catch (Exception ignored) {}
                            }
                        })
                        .setNegativeButton(Helper.getResString(R.string.mcp_later), null)
                        .show();
            }
        }
    }

    private void toggleServer() {
        if (isServerRunning()) {
            TunnelManager.getInstance().stop();
            Intent stopIntent = new Intent(this, McpService.class);
            stopIntent.setAction(McpService.ACTION_STOP);
            startService(stopIntent);
            return;
        }
        checkAndRequestBatteryOptimization();
        startServerService(McpServer.DEFAULT_PORT);
        SketchwareUtil.toast(Helper.getResString(R.string.mcp_starting));
    }

    private void confirmAndUndo(McpLog.Entry entry) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(Helper.getResString(R.string.mcp_undo_title))
                .setMessage(getString(R.string.mcp_undo_message, entry.tool, entry.summary))
                .setPositiveButton(Helper.getResString(R.string.mcp_undo), (d, w) -> ioExecutor.execute(() -> {
                    String err = McpLog.undo(scId, entry.id);
                    runOnUiThread(() -> {
                        if (err == null) {
                            SketchwareUtil.toast(Helper.getResString(R.string.mcp_undone));
                        } else {
                            SketchwareUtil.toastError(err);
                        }
                    });
                }))
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    private void updateServerUi() {
        boolean tunnelRunning = TunnelManager.getInstance().isRunning();
        String pub = TunnelManager.getInstance().getPublicMcpUrl();
        String status = TunnelManager.getInstance().getStatusText();

        boolean isOnline = !pub.isEmpty();
        boolean isConnecting = tunnelRunning && pub.isEmpty();
        boolean activeState = isOnline || isConnecting;
        boolean isFailed = !activeState && status != null && (status.contains("failed") || status.contains("error") || status.contains("missing") || status.contains("timeout"));

        if (isOnline) {
            binding.serverStatusText.setText(getString(R.string.mcp_online, pub));
            if (TunnelManager.getInstance().consumeDomainRenewedFlag()) {
                showDomainRenewedDialog(pub);
            }
        } else if (isConnecting) {
            binding.serverStatusText.setText(getString(R.string.mcp_connecting, status != null && !status.isEmpty() ? status : Helper.getResString(R.string.mcp_establishing)));
        } else if (isFailed) {
            binding.serverStatusText.setText(status);
        } else {
            binding.serverStatusText.setText(R.string.mcp_offline);
        }

        binding.btnToggleServer.setText(activeState ? R.string.mcp_manager_stop : R.string.mcp_manager_start);
    }

    private void showDomainRenewedDialog(String newUrl) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.mcp_new_endpoint_title)
                .setMessage(getString(R.string.mcp_new_endpoint_message, newUrl))
                .setPositiveButton(R.string.mcp_copy_url, (d, w) -> copyText("Bridge Endpoint URL", newUrl))
                .setNeutralButton(R.string.mcp_copy_json, (d, w) -> {
                    String key = currentApiKeyText();
                    String json = "{\n  \"mcpServers\": {\n    \"sketchware-plus\": {\n      \"url\": \""
                            + newUrl + "\",\n      \"headers\": {\n        \"X-API-Key\": \""
                            + key + "\"\n      }\n    }\n  }\n}";
                    copyText("MCP JSON Config", json);
                })
                .setNegativeButton(Helper.getResString(R.string.mcp_ok), null)
                .show();
    }

    private void reloadLog() {
        ioExecutor.execute(() -> {
            List<McpLog.Entry> entries = McpLog.getEntries(scId);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.submit(entries);
                binding.emptyLogText.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    private void copyText(String label, String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
            SketchwareUtil.toast(label + " copied");
        }
    }

    @Override
    public void onLogUpdated(String updatedScId) {
        if (scId != null && scId.equals(updatedScId)) {
            reloadLog();
        }
    }

    @Override
    public void onStatusChanged(boolean running, int port, String activeScId, String error) {
        runOnUiThread(this::updateServerUi);
    }

    @Override
    public void onTunnelStateChanged(boolean running, String statusText, String publicBaseUrl) {
        runOnUiThread(this::updateServerUi);
    }

    private interface UndoClickListener {
        void onUndoClick(McpLog.Entry entry);
    }

    private static final class ActionLogAdapter extends RecyclerView.Adapter<ActionLogAdapter.VH> {
        private final List<McpLog.Entry> items = new ArrayList<>();
        private final UndoClickListener undoListener;

        ActionLogAdapter(UndoClickListener undoListener) {
            this.undoListener = undoListener;
        }

        void submit(List<McpLog.Entry> newItems) {
            items.clear();
            items.addAll(newItems);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mcp_action_log, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            McpLog.Entry e = items.get(position);
            String badge = e.undone ? "UNDONE" : (e.success ? Helper.getResString(R.string.mcp_ok) : "ERROR");
            h.title.setText(e.tool + "  •  " + badge);
            h.subtitle.setText("[" + e.timestamp + "] " + e.summary + (e.error != null ? "\n" + e.error : ""));
            h.btnUndo.setVisibility(e.canUndo() ? View.VISIBLE : View.GONE);
            h.btnUndo.setOnClickListener(v -> undoListener.onUndoClick(e));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static final class VH extends RecyclerView.ViewHolder {
            final TextView title;
            final TextView subtitle;
            final MaterialButton btnUndo;

            VH(View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.log_title);
                subtitle = itemView.findViewById(R.id.log_subtitle);
                btnUndo = itemView.findViewById(R.id.btn_undo_action);
            }
        }
    }
}