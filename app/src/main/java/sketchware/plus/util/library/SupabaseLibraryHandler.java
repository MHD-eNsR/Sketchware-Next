package sketchware.plus.util.library;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import sketchware.plus.utility.FileUtil;

/**
 * A project's Supabase library, stored the way the other built-in libraries are: one file in
 * the project's data folder, read when the Library Manager opens and when build.gradle is
 * generated, so the setting survives project open, save and export.
 *
 * Supabase ships no single "all in one" artifact, so the enabled modules decide which official
 * client artifacts are written into the generated build.gradle.
 */
public class SupabaseLibraryHandler {

    /** Official Supabase Kotlin client, io.github.jan-tennert.supabase. */
    public static final String CLIENT_GROUP = "io.github.jan-tennert.supabase";
    public static final String CLIENT_VERSION = "3.9.0";
    /** Kotlin Gradle plugin version the generated project needs for the Kotlin client. */
    public static final String KOTLIN_VERSION = "2.4.20";

    public static final String MODULE_POSTGREST = "postgrest";
    public static final String MODULE_AUTH = "auth";
    public static final String MODULE_STORAGE = "storage";
    public static final String MODULE_REALTIME = "realtime";
    public static final String MODULE_FUNCTIONS = "functions";

    private static final Gson GSON = new Gson();

    private final String configPath;

    public SupabaseLibraryHandler(String scId) {
        configPath = FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId + "/supabase";
        if (!FileUtil.isExistFile(configPath)) {
            FileUtil.writeFile(configPath, getDefaultConfig());
        }
    }

    private String getDefaultConfig() {
        HashMap<String, Object> config = new HashMap<>();
        config.put("enabled", "false");
        config.put("client", "kotlin");
        ArrayList<String> modules = new ArrayList<>();
        modules.add(MODULE_POSTGREST);
        modules.add(MODULE_AUTH);
        config.put("modules", modules);
        return GSON.toJson(config);
    }

    @SuppressWarnings("unchecked")
    private HashMap<String, Object> getConfig() {
        try {
            if (FileUtil.isExistFile(configPath)) {
                HashMap<String, Object> config = GSON.fromJson(FileUtil.readFile(configPath), HashMap.class);
                if (config != null) return config;
            }
        } catch (Exception ignored) {
        }
        return new HashMap<>();
    }

    private void put(String key, Object value) {
        HashMap<String, Object> config = getConfig();
        config.put(key, value);
        FileUtil.writeFile(configPath, GSON.toJson(config));
    }

    public static boolean isEnabled(String scId) {
        return new SupabaseLibraryHandler(scId).isEnabled();
    }

    public boolean isEnabled() {
        Object value = getConfig().get("enabled");
        return value instanceof String ? "true".equals(value) : Boolean.TRUE.equals(value);
    }

    public void setEnabled(boolean enabled) {
        put("enabled", String.valueOf(enabled));
    }

    public String getClient() {
        Object value = getConfig().get("client");
        return value instanceof String && !((String) value).isEmpty() ? (String) value : "kotlin";
    }

    public void setClient(String client) {
        put("client", client);
    }

    @SuppressWarnings("unchecked")
    public ArrayList<String> getModules() {
        ArrayList<String> out = new ArrayList<>();
        Object value = getConfig().get("modules");
        if (value instanceof List) {
            for (Object module : (List<Object>) value) {
                if (module != null) out.add(String.valueOf(module));
            }
        }
        if (out.isEmpty()) {
            out.add(MODULE_POSTGREST);
            out.add(MODULE_AUTH);
        }
        return out;
    }

    public void setModules(ArrayList<String> modules) {
        put("modules", modules);
    }

    public String getUrl() {
        Object value = getConfig().get("url");
        return value instanceof String ? (String) value : "";
    }

    public String getAnonKey() {
        Object value = getConfig().get("anon_key");
        return value instanceof String ? (String) value : "";
    }

    public void setCredentials(String url, String anonKey) {
        HashMap<String, Object> config = getConfig();
        config.put("url", url == null ? "" : url.trim());
        config.put("anon_key", anonKey == null ? "" : anonKey.trim());
        FileUtil.writeFile(configPath, GSON.toJson(config));
    }

    /** Same shape the Supabase dashboard gives you: https://<ref>.supabase.co */
    public static boolean isValidUrl(String url) {
        if (url == null) return false;
        String value = url.trim();
        return value.startsWith("https://") && value.indexOf('.') > 8 && !value.contains(" ");
    }

    /** The anon key is a JWT: three dot separated parts, the first two base64url. */
    public static boolean isValidAnonKey(String key) {
        if (key == null) return false;
        String value = key.trim();
        String[] parts = value.split("\\.");
        return parts.length == 3 && parts[0].length() > 10 && parts[1].length() > 10 && value.length() > 80;
    }

    public boolean hasCredentials() {
        return isValidUrl(getUrl()) && isValidAnonKey(getAnonKey());
    }

    /** Maven artifact id for one module name, or null when the module is unknown. */
    public static String artifactOf(String module) {
        if (MODULE_POSTGREST.equals(module)) return "postgrest-kt";
        if (MODULE_AUTH.equals(module)) return "auth-kt";
        if (MODULE_STORAGE.equals(module)) return "storage-kt";
        if (MODULE_REALTIME.equals(module)) return "realtime-kt";
        if (MODULE_FUNCTIONS.equals(module)) return "functions-kt";
        return null;
    }

    public ArrayList<String> getDependencies() {
        ArrayList<String> out = new ArrayList<>();
        for (String module : getModules()) {
            String artifact = artifactOf(module);
            if (artifact != null) out.add(CLIENT_GROUP + ":" + artifact + ":" + CLIENT_VERSION);
        }
        return out;
    }

    /**
     * @return the dependency lines for the generated build.gradle, or an empty string when
     * Supabase is off for this project.
     */
    public static String buildGradleBlock(String scId) {
        SupabaseLibraryHandler handler = new SupabaseLibraryHandler(scId);
        if (!handler.isEnabled()) return "";
        StringBuilder block = new StringBuilder();
        for (String dependency : handler.getDependencies()) {
            block.append("implementation '").append(dependency).append("'\r\n");
        }
        return block.toString();
    }
}
