package sketchware.plus.ai.mcp;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import a.a.a.Np;
import a.a.a.Op;
import a.a.a.Qp;
import a.a.a.jC;
import a.a.a.lC;
import a.a.a.wq;
import com.besome.sketch.beans.ProjectResourceBean;
import mod.hey.studios.project.proguard.ProguardHandler;
import mod.hey.studios.util.Helper;
import sketchware.plus.security.SecurityGuardHandler;
import sketchware.plus.utility.FileUtil;
import sketchware.plus.utility.GsonUtils;

/**
 * Project-asset tools: image/sound/font managers, the collection manager, code shrinking
 * (R8/ProGuard) and the security guard. These drive the same resource manager (kC) and
 * handlers the matching screens use.
 */
final class McpMediaTools {

    private static final Gson GSON = GsonUtils.getGson();
    /** Base64 in a tool call is one JSON string, so keep a ceiling the phone can hold. */
    private static final int MAX_IMAGE_BYTES = 8 * 1024 * 1024;
    /** The rule the Image Manager's name validator enforces. */
    private static final Pattern IMAGE_NAME = Pattern.compile("^[a-z][a-z0-9_]*$");
    private static final String[] RESERVED_IMAGE_NAMES = {"app_icon", "default_image"};
    /** A launcher icon bigger than this is a memory problem on the phone, not a better icon. */
    private static final int MAX_ICON_SIDE = 4096;

    private McpMediaTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        out.add(media("image_manager", "image", "Image Manager: list the project's images, copy one in from the collection, or delete one."));
        out.add(media("sound_manager", "sound", "Sound Manager: list the project's sounds, copy one in from the collection, or delete one."));
        out.add(media("font_manager", "font", "Font Manager: list the project's fonts, copy one in from the collection, or delete one."));

        JsonObject upload = McpProjectTools.def("image_upload",
                "Image Manager upload: write an image into the project as a new image resource, so image_manager lists it, "
                        + "layouts can use it and app_icon can make it the launcher icon. Takes the bytes inline as base64 "
                        + "(plain or a data: URI) or reads them from an image file on the device, checks that the bytes really "
                        + "are a PNG, JPEG, GIF, WebP or SVG, stores them in the project's images folder and returns the name "
                        + "they are stored under.");
        McpProjectTools.prop(upload, "name", "string", "image name to store it as: lowercase letters, digits and '_', starting with a letter (default: the file name from 'path')");
        McpProjectTools.prop(upload, "data", "string", "base64 image bytes, with or without a data:image/png;base64, prefix");
        McpProjectTools.prop(upload, "path", "string", "path of an image file on the device to read instead of 'data'");
        McpProjectTools.prop(upload, "overwrite", "boolean", "replace an existing image of the same name (default false)");
        out.add(upload);

        JsonObject icon = McpProjectTools.def("app_icon",
                "App icon: read the project's launcher icon state, set the icon to one of the project's images, or reset it "
                        + "to the default icon. Setting it writes the project's icon.png and turns custom_icon on, so the next "
                        + "build writes that image to mipmap/ic_launcher, which android:icon in the manifest points at.");
        McpProjectTools.prop(icon, "action", "string", "get | set | clear");
        McpProjectTools.prop(icon, "name", "string", "project image name to use as the launcher icon (set)");
        McpProjectTools.prop(icon, "adaptive", "boolean", "use the project's existing adaptive icon folder instead of the single icon.png (set, default false)");
        McpProjectTools.require(icon, "action");
        out.add(icon);

        JsonObject collection = McpProjectTools.def("collection_manager",
                "Collection Manager: list the shared image, sound and font collections, or delete an item from one.");
        McpProjectTools.prop(collection, "action", "string", "list | delete");
        McpProjectTools.prop(collection, "kind", "string", "image | sound | font");
        McpProjectTools.prop(collection, "name", "string", "collection item name");
        McpProjectTools.require(collection, "action");
        out.add(collection);

        JsonObject shrink = McpProjectTools.def("code_shrinking",
                "Code Shrinking Manager (R8/ProGuard): read or change whether shrinking is on, whether R8 or ProGuard runs, "
                        + "the debug files flag, the full-mode library list and the custom rules file.");
        McpProjectTools.prop(shrink, "action", "string", "get | set | get_rules | set_rules | set_full_mode_libs");
        McpProjectTools.prop(shrink, "enabled", "boolean", "shrinking enabled");
        McpProjectTools.prop(shrink, "r8", "boolean", "use R8 instead of ProGuard");
        McpProjectTools.prop(shrink, "debug", "boolean", "keep debug files");
        McpProjectTools.prop(shrink, "rules", "string", "content of proguard-rules.pro");
        McpProjectTools.prop(shrink, "libraries", "array", "local library names that run in full mode");
        McpProjectTools.require(shrink, "action");
        out.add(shrink);

        JsonObject guard = McpProjectTools.def("security_guard",
                "Security Guard: read or change the project's protection flags (package lock, signature check, "
                        + "root and emulator detection, anti-debug) and the expected signature.");
        McpProjectTools.prop(guard, "action", "string", "get | set");
        McpProjectTools.prop(guard, "feature", "string", "package_lock | signature_check | auto_signature_sync | expected_signature | root_detection | emulator_detection | anti_debug");
        McpProjectTools.prop(guard, "value", "boolean or string", "new value for the feature");
        McpProjectTools.require(guard, "action");
        out.add(guard);

        return out;
    }

    private static JsonObject media(String toolName, String kind, String description) {
        JsonObject tool = McpProjectTools.def(toolName, description);
        McpProjectTools.prop(tool, "action", "string", "list | add_from_collection | delete");
        McpProjectTools.prop(tool, "name", "string", kind + " name, as shown in the manager");
        McpProjectTools.require(tool, "action");
        return tool;
    }

    static boolean handles(String name) {
        switch (name) {
            case "image_manager":
            case "sound_manager":
            case "font_manager":
            case "image_upload":
            case "app_icon":
            case "collection_manager":
            case "code_shrinking":
            case "security_guard":
                return true;
            default:
                return false;
        }
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            switch (name) {
                case "image_manager":
                    return resource(scId, args, 0);
                case "sound_manager":
                    return resource(scId, args, 1);
                case "font_manager":
                    return resource(scId, args, 2);
                case "image_upload":
                    return imageUpload(scId, args);
                case "app_icon":
                    return appIcon(scId, args);
                case "collection_manager":
                    return collection(args);
                case "code_shrinking":
                    return shrinking(scId, args);
                case "security_guard":
                    return guard(scId, args);
                default:
                    return McpProjectTools.fail("Unknown tool: " + name);
            }
        } catch (Throwable t) {
            return McpProjectTools.fail(name + " failed: " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName()));
        }
    }

    // ------------------------------------------------------------------ image / sound / font

    /** kind: 0 = image, 1 = sound, 2 = font. */
    private static McpProjectTools.Result resource(String scId, JsonObject args, int kind) {
        String action = McpProjectTools.str(args, "action", "list");
        McpProjectTools.ensureProject(scId);
        String name = McpProjectTools.str(args, "name", "");

        if ("list".equals(action)) {
            JsonArray arr = new JsonArray();
            for (ProjectResourceBean bean : projectBeans(scId, kind)) {
                JsonObject o = new JsonObject();
                o.addProperty("name", bean.resName);
                o.addProperty("file", bean.resFullName);
                o.addProperty("resource", bean.resType == ProjectResourceBean.PROJECT_RES_TYPE_RESOURCE);
                arr.add(o);
            }
            JsonObject out = new JsonObject();
            out.add("items", arr);
            return McpProjectTools.ok(out.toString(), "Listed " + kindName(kind) + "s");
        }

        if (name.isEmpty()) return McpProjectTools.fail("Missing 'name'");

        if ("add_from_collection".equals(action)) {
            ProjectResourceBean bean = collectionBean(kind, name);
            if (bean == null) return McpProjectTools.fail("No " + kindName(kind) + " named '" + name + "' in the collection");
            String source = collectionRoot() + "/" + kindName(kind) + "/data/" + bean.resFullName;
            String target = projectDir(scId, kind) + File.separator + bean.resFullName;
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(target)));
            if (!FileUtil.isExistFile(source)) return McpProjectTools.fail("Collection file missing: " + source);
            File parent = new File(target).getParentFile();
            if (parent != null && !parent.exists()) FileUtil.makeDir(parent.getAbsolutePath());
            FileUtil.copyFile(source, target);
            List<ProjectResourceBean> beans = projectBeans(scId, kind);
            for (ProjectResourceBean existing : beans) {
                if (existing.resName.equalsIgnoreCase(bean.resName)) {
                    return McpProjectTools.fail("Project already has a " + kindName(kind) + " named '" + bean.resName + "'");
                }
            }
            beans.add(bean);
            saveProjectResources(scId, kind, beans);
            return McpProjectTools.ok("{\"added\":\"" + bean.resName + "\"}", "Added " + kindName(kind) + " " + bean.resName, snaps);
        }

        if ("delete".equals(action)) {
            List<ProjectResourceBean> beans = projectBeans(scId, kind);
            ProjectResourceBean found = null;
            for (ProjectResourceBean bean : beans) {
                if (bean.resName.equalsIgnoreCase(name)) {
                    found = bean;
                    break;
                }
            }
            if (found == null) return McpProjectTools.fail("No " + kindName(kind) + " named '" + name + "' in this project");
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            String file = projectDir(scId, kind) + File.separator + found.resFullName;
            snaps.add(McpLog.captureSnapshot(new File(file)));
            beans.remove(found);
            saveProjectResources(scId, kind, beans);
            if (FileUtil.isExistFile(file)) FileUtil.deleteFile(file);
            return McpProjectTools.ok("{\"deleted\":\"" + found.resName + "\"}", "Deleted " + kindName(kind) + " " + found.resName, snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    @SuppressWarnings("unchecked")
    private static List<ProjectResourceBean> projectBeans(String scId, int kind) {
        List<ProjectResourceBean> out = new ArrayList<>();
        switch (kind) {
            case 0:
                if (jC.d(scId).b != null) out.addAll(jC.d(scId).b);
                break;
            case 1:
                if (jC.d(scId).c != null) out.addAll(jC.d(scId).c);
                break;
            default:
                if (jC.d(scId).d != null) out.addAll(jC.d(scId).d);
                break;
        }
        return out;
    }

    /** Writes the list back the way ImportFontFragment and MoreblockImporter do. */
    private static void saveProjectResources(String scId, int kind, List<ProjectResourceBean> beans) {
        ArrayList<ProjectResourceBean> list = new ArrayList<>(beans);
        switch (kind) {
            case 0:
                jC.d(scId).b = list;
                break;
            case 1:
                jC.d(scId).c = list;
                break;
            default:
                jC.d(scId).d = list;
                break;
        }
        jC.d(scId).y();
        jC.a(scId).a(jC.d(scId));
        jC.a(scId).k();
    }

    private static ProjectResourceBean collectionBean(int kind, String name) {
        switch (kind) {
            case 0:
                return Op.g().b(name) ? Op.g().a(name) : null;
            case 1:
                return Qp.g().b(name) ? Qp.g().a(name) : null;
            default:
                return Np.g().b(name) ? Np.g().a(name) : null;
        }
    }

    private static ArrayList<ProjectResourceBean> collectionBeans(int kind) {
        switch (kind) {
            case 0:
                return Op.g().f();
            case 1:
                return Qp.g().f();
            default:
                return Np.g().f();
        }
    }

    private static String collectionRoot() {
        return wq.a();
    }

    private static String projectDir(String scId, int kind) {
        switch (kind) {
            case 0:
                return wq.g() + File.separator + scId;
            case 1:
                return wq.t() + File.separator + scId;
            default:
                return wq.d() + File.separator + scId;
        }
    }

    private static String kindName(int kind) {
        switch (kind) {
            case 0:
                return "image";
            case 1:
                return "sound";
            default:
                return "font";
        }
    }

    // ------------------------------------------------------------------ collection manager

    private static McpProjectTools.Result collection(JsonObject args) {
        String action = McpProjectTools.str(args, "action", "list");
        String kindArg = McpProjectTools.str(args, "kind", "");

        if ("list".equals(action)) {
            JsonObject out = new JsonObject();
            for (int kind = 0; kind < 3; kind++) {
                JsonArray arr = new JsonArray();
                for (ProjectResourceBean bean : collectionBeans(kind)) {
                    JsonObject o = new JsonObject();
                    o.addProperty("name", bean.resName);
                    o.addProperty("file", bean.resFullName);
                    arr.add(o);
                }
                out.add(kindName(kind) + "s", arr);
            }
            return McpProjectTools.ok(out.toString(), "Listed collections");
        }

        if ("delete".equals(action)) {
            int kind = kindOf(kindArg);
            if (kind < 0) return McpProjectTools.fail("Missing or unknown 'kind' (image | sound | font)");
            String name = McpProjectTools.str(args, "name", "");
            if (name.isEmpty()) return McpProjectTools.fail("Missing 'name'");
            if (collectionBean(kind, name) == null) return McpProjectTools.fail("No " + kindName(kind) + " named '" + name + "' in the collection");
            switch (kind) {
                case 0:
                    Op.g().a(name, false);
                    Op.g().e();
                    break;
                case 1:
                    Qp.g().a(name, false);
                    Qp.g().e();
                    break;
                default:
                    Np.g().a(name, false);
                    Np.g().e();
                    break;
            }
            return McpProjectTools.ok("{\"deleted\":\"" + name + "\"}", "Deleted collection " + kindName(kind) + " " + name);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    private static int kindOf(String kind) {
        if ("image".equalsIgnoreCase(kind)) return 0;
        if ("sound".equalsIgnoreCase(kind)) return 1;
        if ("font".equalsIgnoreCase(kind)) return 2;
        return -1;
    }

    // ------------------------------------------------------------------ code shrinking

    private static McpProjectTools.Result shrinking(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "get");
        ProguardHandler handler = new ProguardHandler(scId);

        if ("get".equals(action)) {
            JsonObject out = new JsonObject();
            out.addProperty("enabled", handler.isShrinkingEnabled());
            out.addProperty("r8", handler.isR8Enabled());
            out.addProperty("debug", handler.isDebugFilesEnabled());
            out.addProperty("rules_path", handler.getCustomProguardRules());
            return McpProjectTools.ok(out.toString(), "Read code shrinking settings");
        }

        if ("get_rules".equals(action)) {
            String path = handler.getCustomProguardRules();
            JsonObject out = new JsonObject();
            out.addProperty("path", path);
            out.addProperty("content", FileUtil.isExistFile(path) ? FileUtil.readFile(path) : "");
            return McpProjectTools.ok(out.toString(), "Read proguard rules");
        }

        if ("set_rules".equals(action)) {
            String path = handler.getCustomProguardRules();
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(path)));
            FileUtil.writeFile(path, McpProjectTools.str(args, "rules", ""));
            return McpProjectTools.ok("{\"path\":\"" + path + "\"}", "Wrote proguard rules", snaps);
        }

        if ("set_full_mode_libs".equals(action)) {
            JsonArray libs = args != null && args.has("libraries") ? args.getAsJsonArray("libraries") : new JsonArray();
            ArrayList<String> names = new ArrayList<>();
            for (int i = 0; i < libs.size(); i++) names.add(libs.get(i).getAsString());
            String path = FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId + "/proguard_fm";
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(path)));
            handler.setProguardFMLibs(names);
            return McpProjectTools.ok("{\"count\":" + names.size() + "}", "Set full-mode libraries", snaps);
        }

        if ("set".equals(action)) {
            String configPath = FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId + "/proguard";
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(configPath)));
            if (args != null && args.has("enabled")) handler.setProguardEnabled(McpProjectTools.bool(args, "enabled", false));
            if (args != null && args.has("r8")) handler.setR8Enabled(McpProjectTools.bool(args, "r8", true));
            if (args != null && args.has("debug")) handler.setDebugEnabled(McpProjectTools.bool(args, "debug", false));
            JsonObject out = new JsonObject();
            out.addProperty("enabled", handler.isShrinkingEnabled());
            out.addProperty("r8", handler.isR8Enabled());
            out.addProperty("debug", handler.isDebugFilesEnabled());
            return McpProjectTools.ok(out.toString(), "Updated code shrinking settings", snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    // ------------------------------------------------------------------ security guard

    private static McpProjectTools.Result guard(String scId, JsonObject args) {
        String action = McpProjectTools.str(args, "action", "get");
        SecurityGuardHandler handler = new SecurityGuardHandler(scId);
        String[] features = {"package_lock", "signature_check", "auto_signature_sync", "expected_signature",
                "root_detection", "emulator_detection", "anti_debug"};

        if ("get".equals(action)) {
            JsonObject out = new JsonObject();
            for (String f : features) {
                if ("expected_signature".equals(f)) out.addProperty(f, handler.getFeatureString(f));
                else out.addProperty(f, handler.isFeatureEnabled(f));
            }
            return McpProjectTools.ok(out.toString(), "Read security guard settings");
        }

        if ("set".equals(action)) {
            String feature = McpProjectTools.str(args, "feature", "");
            boolean known = false;
            for (String f : features) if (f.equals(feature)) known = true;
            if (!known) return McpProjectTools.fail("Unknown feature '" + feature + "'");
            String configPath = FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId + "/security_guard";
            List<McpLog.FileSnapshot> snaps = new ArrayList<>();
            snaps.add(McpLog.captureSnapshot(new File(configPath)));
            if ("expected_signature".equals(feature)) {
                handler.setFeatureValue(feature, McpProjectTools.str(args, "value", ""));
            } else {
                handler.setFeatureValue(feature, McpProjectTools.bool(args, "value", false));
            }
            JsonObject out = new JsonObject();
            out.addProperty("feature", feature);
            out.addProperty("value", String.valueOf(args != null && args.has("value") ? args.get("value") : null));
            return McpProjectTools.ok(out.toString(), "Set security guard " + feature, snaps);
        }

        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    // ------------------------------------------------------------------ image upload

    /**
     * Writes image bytes into the project's images folder and registers them the way an imported
     * image is registered, so the Image Manager, the layouts and the build all see the same entry.
     */
    private static McpProjectTools.Result imageUpload(String scId, JsonObject args) {
        McpProjectTools.ensureProject(scId);
        String data = McpProjectTools.str(args, "data", "").trim();
        String sourcePath = McpProjectTools.str(args, "path", "").trim();
        String requestedName = McpProjectTools.str(args, "name", "").trim();
        boolean overwrite = McpProjectTools.bool(args, "overwrite", false);

        if (data.isEmpty() && sourcePath.isEmpty()) return McpProjectTools.fail("Missing 'data' or 'path'");
        if (!data.isEmpty() && !sourcePath.isEmpty()) return McpProjectTools.fail("Give either 'data' or 'path', not both");

        byte[] bytes;
        String fileHint = "";
        if (!data.isEmpty()) {
            String payload = data;
            if (payload.regionMatches(true, 0, "data:", 0, 5)) {
                int comma = payload.indexOf(',');
                if (comma < 0) return McpProjectTools.fail("'data' is a data: URI without a comma before the bytes");
                payload = payload.substring(comma + 1);
            }
            try {
                bytes = Base64.decode(payload.replaceAll("\\s+", ""), Base64.DEFAULT);
            } catch (IllegalArgumentException e) {
                return McpProjectTools.fail("'data' is not valid base64");
            }
        } else {
            File source = new File(sourcePath);
            if (!source.isFile()) return McpProjectTools.fail("No file at 'path': " + sourcePath);
            if (source.length() > MAX_IMAGE_BYTES) {
                return McpProjectTools.fail(sourcePath + " is " + source.length() + " bytes, over the " + MAX_IMAGE_BYTES + " byte limit");
            }
            try {
                bytes = FileUtil.readFromInputStream(new FileInputStream(source));
            } catch (Throwable t) {
                return McpProjectTools.fail("Could not read " + sourcePath + ": " + describe(t));
            }
            fileHint = source.getName();
        }
        if (bytes == null || bytes.length == 0) return McpProjectTools.fail("The image is empty");
        if (bytes.length > MAX_IMAGE_BYTES) {
            return McpProjectTools.fail("The image is " + bytes.length + " bytes, over the " + MAX_IMAGE_BYTES + " byte limit");
        }

        String format = imageFormat(bytes);
        if (format == null) return McpProjectTools.fail("Those bytes are not a PNG, JPEG, GIF, WebP or SVG image");

        int width = 0;
        int height = 0;
        if (!"svg".equals(format)) {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return McpProjectTools.fail("The " + format + " could not be decoded, so it is not a usable image");
            }
            width = bounds.outWidth;
            height = bounds.outHeight;
        }

        String name = requestedName;
        if (name.isEmpty()) {
            name = normalizeImageName(FileUtil.getFileNameNoExtension(fileHint));
            if (name.isEmpty()) return McpProjectTools.fail("Missing 'name' (and the file name cannot be used as one)");
        } else if (!IMAGE_NAME.matcher(name).matches()) {
            return McpProjectTools.fail("Image names use lowercase letters, digits and '_' and start with a letter, "
                    + "like logo_main (got '" + name + "')");
        }
        for (String reserved : RESERVED_IMAGE_NAMES) {
            if (reserved.equals(name)) return McpProjectTools.fail("The image name '" + name + "' is reserved");
        }

        List<ProjectResourceBean> beans = projectBeans(scId, 0);
        ProjectResourceBean existing = null;
        for (ProjectResourceBean bean : beans) {
            if (bean.resName.equalsIgnoreCase(name)) {
                existing = bean;
                break;
            }
        }
        if (existing != null && !overwrite) {
            return McpProjectTools.fail("This project already has an image named '" + existing.resName
                    + "'; pass overwrite: true to replace it");
        }

        String fullName = name + "." + format;
        String target = projectDir(scId, 0) + File.separator + fullName;
        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(projectDataPath(scId) + File.separator + "resource")));
        snaps.add(McpLog.captureSnapshot(new File(target)));
        if (existing != null && !existing.resFullName.equals(fullName)) {
            String stale = projectDir(scId, 0) + File.separator + existing.resFullName;
            snaps.add(McpLog.captureSnapshot(new File(stale)));
            FileUtil.deleteFile(stale);
        }
        File parent = new File(target).getParentFile();
        if (parent != null && !parent.exists()) FileUtil.makeDir(parent.getAbsolutePath());
        try {
            FileUtil.writeBytes(new File(target), bytes);
        } catch (Throwable t) {
            return McpProjectTools.fail("Could not write " + target + ": " + describe(t));
        }

        final String storedName = name;
        beans.removeIf(bean -> bean.resName.equalsIgnoreCase(storedName));
        beans.add(new ProjectResourceBean(ProjectResourceBean.PROJECT_RES_TYPE_FILE, storedName, fullName));
        saveProjectResources(scId, 0, beans);

        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("name", storedName);
        out.addProperty("file", fullName);
        out.addProperty("path", target);
        out.addProperty("format", format);
        out.addProperty("bytes", bytes.length);
        out.addProperty("width", width);
        out.addProperty("height", height);
        out.addProperty("replaced", existing != null);
        out.addProperty("images", projectBeans(scId, 0).size());
        return McpProjectTools.ok(out.toString(),
                "Uploaded image " + storedName + " (" + fullName + ", " + bytes.length + " bytes)", snaps);
    }

    // ------------------------------------------------------------------ app icon

    private static McpProjectTools.Result appIcon(String scId, JsonObject args) {
        McpProjectTools.ensureProject(scId);
        String action = McpProjectTools.str(args, "action", "get");
        if ("get".equals(action)) return iconState(scId);
        if ("set".equals(action)) return setIcon(scId, args);
        if ("clear".equals(action)) return clearIcon(scId);
        return McpProjectTools.fail("Unknown action '" + action + "'");
    }

    private static McpProjectTools.Result iconState(String scId) {
        HashMap<String, Object> metadata = lC.b(scId);
        if (metadata == null) return McpProjectTools.fail("No project metadata for " + scId);

        String iconPath = iconPath(scId);
        File iconFile = new File(iconPath);
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("custom_icon", flag(metadata, "custom_icon", false));
        out.addProperty("is_icon_adaptive", flag(metadata, "isIconAdaptive", false));
        out.addProperty("icon_path", iconPath);
        out.addProperty("icon_exists", iconFile.isFile());
        out.addProperty("adaptive_folder_exists", new File(adaptiveFolder(scId)).isDirectory());
        if (iconFile.isFile()) {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(iconPath, bounds);
            out.addProperty("icon_width", bounds.outWidth);
            out.addProperty("icon_height", bounds.outHeight);
            out.addProperty("icon_bytes", iconFile.length());
            out.addProperty("icon_modified", iconFile.lastModified());
        }
        JsonArray images = new JsonArray();
        for (ProjectResourceBean bean : projectBeans(scId, 0)) {
            JsonObject item = new JsonObject();
            item.addProperty("name", bean.resName);
            item.addProperty("file", bean.resFullName);
            images.add(item);
        }
        out.add("images", images);
        return McpProjectTools.ok(out.toString(), "Read the app icon state");
    }

    private static McpProjectTools.Result setIcon(String scId, JsonObject args) {
        String name = McpProjectTools.str(args, "name", "").trim();
        if (name.isEmpty()) return McpProjectTools.fail("Missing 'name' (a project image name; image_manager action list shows them)");
        boolean adaptive = McpProjectTools.bool(args, "adaptive", false);

        ProjectResourceBean bean = null;
        for (ProjectResourceBean candidate : projectBeans(scId, 0)) {
            if (candidate.resName.equalsIgnoreCase(name)) {
                bean = candidate;
                break;
            }
        }
        if (bean == null) {
            return McpProjectTools.fail("No image named '" + name + "' in this project (image_manager action list shows "
                    + "them, image_upload adds one)");
        }
        if (bean.resFullName.endsWith(".svg") || bean.resFullName.endsWith(".xml")) {
            return McpProjectTools.fail(bean.resFullName + " is a vector and a launcher icon has to be a PNG bitmap; upload a PNG instead");
        }
        File source = new File(projectDir(scId, 0) + File.separator + bean.resFullName);
        if (!source.isFile()) return McpProjectTools.fail("The image file is missing: " + source.getAbsolutePath());

        Bitmap bitmap = BitmapFactory.decodeFile(source.getAbsolutePath());
        if (bitmap == null) return McpProjectTools.fail("Could not read " + bean.resFullName + " as a bitmap");
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width > MAX_ICON_SIDE || height > MAX_ICON_SIDE) {
            bitmap.recycle();
            return McpProjectTools.fail(bean.resFullName + " is " + width + "x" + height + "; a launcher icon has to be "
                    + MAX_ICON_SIDE + "px or smaller on each side, so scale it down first");
        }

        HashMap<String, Object> metadata = lC.b(scId);
        if (metadata == null) {
            bitmap.recycle();
            return McpProjectTools.fail("No project metadata for " + scId);
        }
        if (adaptive && !new File(adaptiveFolder(scId)).isDirectory()) {
            bitmap.recycle();
            return McpProjectTools.fail("This project has no adaptive icon folder (mipmaps) to reuse; call app_icon with "
                    + "adaptive false, or make one in the icon creator first");
        }

        String iconPath = iconPath(scId);
        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(projectMetadataPath(scId))));
        snaps.add(McpLog.captureSnapshot(new File(iconPath)));
        File iconDir = new File(iconFolder(scId));
        if (!iconDir.exists()) FileUtil.makeDir(iconDir.getAbsolutePath());
        try (FileOutputStream stream = new FileOutputStream(iconPath)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
            stream.flush();
        } catch (Throwable t) {
            bitmap.recycle();
            return McpProjectTools.fail("Could not write " + iconPath + ": " + describe(t));
        }
        bitmap.recycle();

        metadata.put("custom_icon", true);
        metadata.put("isIconAdaptive", adaptive);
        lC.b(scId, metadata);

        JsonArray warnings = new JsonArray();
        if (width != height) {
            warnings.add("The image is " + width + "x" + height + " and launcher icons are square, so it is squashed into the icon");
        }
        if (Math.min(width, height) < 192) {
            warnings.add("Under 192px, so the icon is upscaled on high-density screens");
        }
        if (Math.max(width, height) > 1024) {
            warnings.add("Over 1024px, which makes the APK bigger for no visible gain");
        }
        if (adaptive && !hasAdaptiveForeground(scId)) {
            warnings.add("The adaptive icon folder has no ic_launcher_foreground.png, so the build may produce a blank icon");
        }

        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("custom_icon", true);
        out.addProperty("is_icon_adaptive", adaptive);
        out.addProperty("source_image", bean.resName);
        out.addProperty("source_file", source.getAbsolutePath());
        out.addProperty("icon_path", iconPath);
        out.addProperty("icon_bytes", new File(iconPath).length());
        out.addProperty("width", width);
        out.addProperty("height", height);
        out.add("warnings", warnings);
        return McpProjectTools.ok(out.toString(), "Set the app icon to image " + bean.resName, snaps);
    }

    private static McpProjectTools.Result clearIcon(String scId) {
        HashMap<String, Object> metadata = lC.b(scId);
        if (metadata == null) return McpProjectTools.fail("No project metadata for " + scId);
        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(projectMetadataPath(scId))));
        metadata.put("custom_icon", false);
        lC.b(scId, metadata);

        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("custom_icon", false);
        out.addProperty("icon_path", iconPath(scId));
        return McpProjectTools.ok(out.toString(), "Reset the app icon to the default icon", snaps);
    }

    private static String iconFolder(String scId) {
        return wq.e() + File.separator + scId;
    }

    /** The file the project screen writes and the build copies into mipmap-xhdpi/ic_launcher.png. */
    private static String iconPath(String scId) {
        return iconFolder(scId) + File.separator + "icon.png";
    }

    private static String adaptiveFolder(String scId) {
        return iconFolder(scId) + File.separator + "mipmaps";
    }

    private static boolean hasAdaptiveForeground(String scId) {
        File[] densities = new File(adaptiveFolder(scId)).listFiles();
        if (densities == null) return false;
        for (File density : densities) {
            if (new File(density, "ic_launcher_foreground.png").isFile()) return true;
        }
        return false;
    }

    /** The project data folder the resource manager saves its lists in. */
    private static String projectDataPath(String scId) {
        return wq.a(scId);
    }

    /** The metadata file the project screen and the build read custom_icon from. */
    private static String projectMetadataPath(String scId) {
        return wq.c(scId) + File.separator + "project";
    }

    private static boolean flag(HashMap<String, Object> metadata, String key, boolean fallback) {
        Object value = metadata.get(key);
        if (value instanceof Boolean) return (Boolean) value;
        if (value == null) return fallback;
        return Boolean.parseBoolean(String.valueOf(value).trim());
    }

    private static String imageFormat(byte[] bytes) {
        if (bytes.length >= 8 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
                && (bytes[4] & 0xFF) == 0x0D && (bytes[5] & 0xFF) == 0x0A
                && (bytes[6] & 0xFF) == 0x1A && (bytes[7] & 0xFF) == 0x0A) {
            return "png";
        }
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (bytes.length >= 6 && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8') {
            return "gif";
        }
        if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "webp";
        }
        String head = new String(bytes, 0, Math.min(bytes.length, 1024), StandardCharsets.UTF_8).trim();
        if (head.contains("<svg")) return "svg";
        return null;
    }

    /** Turns a file name into a name the Image Manager accepts. */
    private static String normalizeImageName(String raw) {
        if (raw == null) return "";
        String name = raw.trim().toLowerCase(Locale.US).replaceAll("[^a-z0-9_]+", "_").replaceAll("^_+|_+$", "");
        if (name.isEmpty()) return "";
        if (!Character.isLetter(name.charAt(0))) name = "img_" + name;
        return name;
    }

    private static String describe(Throwable t) {
        return t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
    }
}
