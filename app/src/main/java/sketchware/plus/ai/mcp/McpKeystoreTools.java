package sketchware.plus.ai.mcp;

import android.util.Base64;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

import a.a.a.lC;
import a.a.a.wq;
import a.a.a.yB;
import kellinwood.security.zipsigner.optional.CertCreator;
import kellinwood.security.zipsigner.optional.DistinguishedNameValues;
import mod.hey.studios.build.BuildSettings;
import sketchware.plus.SketchApplication;
import sketchware.plus.utility.FileUtil;

/**
 * Signing keys: create a keystore, point a project at one, and list the ones already on the device.
 *
 * Creation calls the same {@link CertCreator} the app's own "new keystore" screen calls, with the
 * same algorithms, so the file is one the build can use. Pointing a project at it writes the four
 * build settings the build reads when its signing type is "custom", which is what
 * {@code ProjectBuilder} validates and then signs with.
 *
 * The password never goes back in a response. When the caller does not supply one, a random one is
 * generated and saved in the project's build settings, the same place the app keeps keystore
 * passwords today, so the build can use it without the secret entering the conversation.
 */
final class McpKeystoreTools {

    /** No 0/O/1/l/I: the password may be read off a screen and typed back. */
    private static final String PASSWORD_ALPHABET = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int PASSWORD_LENGTH = 24;
    private static final int DEFAULT_VALIDITY_YEARS = 25;

    private McpKeystoreTools() {
    }

    static List<JsonObject> definitions() {
        List<JsonObject> out = new ArrayList<>();

        JsonObject manager = McpProjectTools.def("keystore_manager",
                "Signing keys: create a keystore, make a project build sign with one, or list the keystores on "
                        + "the device. Actions: create | apply | list. "
                        + "A keystore is an app's identity: a build signed with a new key cannot update an app that "
                        + "is already installed from a build signed with the old one - the old copy has to be "
                        + "uninstalled first, which loses its data. The keystore file and its password are also the "
                        + "only way to ever update that app again, so back both up. The file is written into the "
                        + "keystore folder a file manager can open, and the response gives its exact path. The "
                        + "password is never returned, so pass the one you want: leaving it out means a generated one, "
                        + "saved in the project's build settings, and the response says where to read it. create also returns the "
                        + "file itself as base64, so it can be handed to the user in the chat as well as kept on the "
                        + "phone; pass include_file false to leave it out. The .jks goes into its own folder inside the "
                        + "keystore folder, named after the file, with the password .txt beside it. The password is also written, in plain text, "
                        + "into a .txt beside the keystore with the alias and fingerprint, so the key and its password "
                        + "stay together - which also means anyone who copies that folder can sign updates to the app. "
                        + "The response gives the path of that file and never the password itself.");
        McpProjectTools.prop(manager, "action", "string", "create | apply | list");
        McpProjectTools.prop(manager, "alias", "string", "create/apply: key alias, letters, digits, dot, dash and underscore (default release)");
        McpProjectTools.prop(manager, "password", "string", "create/apply: the store and key password. Supply the password you want - that is the normal way, and it means the password never has to travel anywhere. Leave it out on create and one is generated, saved in the project's build settings and never returned");
        McpProjectTools.prop(manager, "validity_years", "integer", "create: how long the certificate stays valid (default 25, 1 to 100)");
        McpProjectTools.prop(manager, "file_name", "string", "create: file to write in the keystore folder (default <package>-release.jks)");
        McpProjectTools.prop(manager, "common_name", "string", "create: certificate common name (default the app name)");
        McpProjectTools.prop(manager, "organization", "string", "create: certificate organisation (default the app name)");
        McpProjectTools.prop(manager, "organizational_unit", "string", "create: certificate organisational unit (default Android)");
        McpProjectTools.prop(manager, "locality", "string", "create: certificate city (default Cairo)");
        McpProjectTools.prop(manager, "state", "string", "create: certificate state (default Cairo)");
        McpProjectTools.prop(manager, "country", "string", "create: two-letter country code (default EG)");
        McpProjectTools.prop(manager, "keystore_path", "string", "apply: path of an existing keystore file");
        McpProjectTools.prop(manager, "overwrite", "boolean", "create: replace a keystore file that already exists (default false)");
        McpProjectTools.prop(manager, "use_for_project", "boolean", "create/apply: make this project's builds sign with it (default true)");
        McpProjectTools.prop(manager, "include_file", "boolean", "create: also return the keystore bytes as base64, so the file can be handed over (default true); apply: default false");
        McpProjectTools.prop(manager, "sc_id", "string", "apply: project to point at the key (default: the project this server is bound to)");
        McpProjectTools.require(manager, "action");
        out.add(manager);

        return out;
    }

    static boolean handles(String name) {
        return "keystore_manager".equals(name);
    }

    static McpProjectTools.Result execute(String scId, String name, JsonObject args) {
        try {
            if (!"keystore_manager".equals(name)) return McpProjectTools.fail("Unknown tool: " + name);
            String action = McpProjectTools.str(args, "action", "list");
            if ("create".equals(action)) return create(scId, args);
            if ("apply".equals(action)) return apply(scId, args);
            if ("list".equals(action)) return list();
            return McpProjectTools.fail("Unknown action '" + action + "'. Use create, apply or list.");
        } catch (Throwable t) {
            return McpProjectTools.fail("keystore_manager failed: " + describe(t));
        }
    }

    // ------------------------------------------------------------------ create

    private static McpProjectTools.Result create(String scId, JsonObject args) {
        String alias = McpProjectTools.str(args, "alias", "release").trim();
        if (alias.isEmpty()) alias = "release";
        if (!alias.matches("^[A-Za-z0-9._-]+$")) {
            return McpProjectTools.fail("'" + alias + "' is not a usable alias. Use letters, digits, dot, dash or underscore.");
        }
        int years = McpProjectTools.num(args, "validity_years", DEFAULT_VALIDITY_YEARS);
        if (years < 1 || years > 100) return McpProjectTools.fail("'validity_years' has to be between 1 and 100");

        HashMap<String, Object> metadata = scId != null && !scId.isEmpty() ? lC.b(scId) : null;
        String packageName = metadata != null ? yB.c(metadata, "my_sc_pkg_name") : "";
        String appName = metadata != null ? yB.c(metadata, "my_app_name") : "";

        String fileName = McpProjectTools.str(args, "file_name", "").trim();
        if (fileName.isEmpty()) fileName = (packageName.isEmpty() ? "app" : packageName) + "-release.jks";
        if (!fileName.endsWith(".jks") && !fileName.endsWith(".keystore")) fileName = fileName + ".jks";

        File appKeystore = new File(wq.j());
        File keystoreRoot = appKeystore.getParentFile();
        if (keystoreRoot == null) return McpProjectTools.fail("Could not work out the keystore folder from " + appKeystore.getAbsolutePath());
        String base = fileName;
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        // One folder per key inside the keystore folder, so the .jks and the password file that
        // belongs to it stay side by side and nothing is loose among other people's keys.
        File folder = new File(keystoreRoot, base);
        if (!folder.exists() && !folder.mkdirs()) return McpProjectTools.fail("Could not create " + folder.getAbsolutePath());
        File target = new File(folder, base + ".jks");
        if (target.exists() && !McpProjectTools.bool(args, "overwrite", false)) {
            return McpProjectTools.fail(target.getAbsolutePath() + " already exists. Pass overwrite: true to replace it, "
                    + "but a replaced key can no longer update the app it signed.");
        }

        String password = McpProjectTools.str(args, "password", "");
        boolean generated = password.isEmpty();
        if (generated) password = randomPassword();
        if (password.length() < 6) return McpProjectTools.fail("A keystore password has to be at least 6 characters");

        DistinguishedNameValues name = new DistinguishedNameValues();
        name.setCommonName(pick(McpProjectTools.str(args, "common_name", ""), appName, alias));
        name.setOrganization(pick(McpProjectTools.str(args, "organization", ""), appName, "Android"));
        name.setOrganizationalUnit(pick(McpProjectTools.str(args, "organizational_unit", ""), "Android"));
        name.setLocality(pick(McpProjectTools.str(args, "locality", ""), "Cairo"));
        name.setState(pick(McpProjectTools.str(args, "state", ""), "Cairo"));
        name.setCountry(pick(McpProjectTools.str(args, "country", ""), "EG"));

        // Spongy Castle formats the certificate dates with the default locale, and Arabic digits
        // make it fail while reading them back, so the dates are formatted in a Latin-digit locale
        // for this call only. The app's own keystore screen does the same.
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.US);
            CertCreator.createKeystoreAndKey(target.getAbsolutePath(), password.toCharArray(), "RSA", 2048,
                    alias, password.toCharArray(), "SHA1withRSA", years, name);
        } catch (Throwable t) {
            return McpProjectTools.fail("Could not create the keystore at " + target.getAbsolutePath() + ": " + describe(t));
        } finally {
            Locale.setDefault(previous);
        }
        if (!target.isFile() || target.length() == 0) {
            return McpProjectTools.fail("The keystore generator reported success but " + target.getAbsolutePath() + " is missing or empty");
        }

        X509Certificate certificate = readCertificate(target, alias, password);
        boolean applied = false;
        if (McpProjectTools.bool(args, "use_for_project", true) && scId != null && !scId.isEmpty()) {
            applied = pointProjectAtKey(scId, target.getAbsolutePath(), alias, password);
        }

        JsonObject out = describeKey(target, alias, certificate);
        out.addProperty("success", true);
        out.addProperty("password_generated", generated);
        String folderPath = target.getParentFile() != null ? target.getParentFile().getAbsolutePath() : "";
        out.addProperty("folder", folderPath);
        out.addProperty("how_to_open", "Open a file manager and go to " + folderPath
                + " - the same folder the app's own new-keystore screen writes to.");
        String settingsPath = scId != null && !scId.isEmpty()
                ? new mod.hey.studios.project.ProjectSettings(scId).getPath() : "";
        if (generated) {
            out.addProperty("password_saved_in", applied
                    ? "A password was generated and saved in Build Settings -> Custom keystore on this project, and in "
                            + settingsPath + ". Read it there; it is not in this response."
                    : "A password was generated but the project was not pointed at this key, so it was not saved anywhere. "
                            + "Create the key again with the password you want.");
        } else {
            out.addProperty("password_saved_in", applied
                    ? "The password you supplied is saved in Build Settings -> Custom keystore on this project, and in "
                            + settingsPath + "."
                    : "The password you supplied was not saved anywhere, because the project was not pointed at this key.");
        }
        out.addProperty("project_signs_with_it", applied);
        File passwordFile = writePasswordFile(target, alias, password, certificate, generated);
        if (passwordFile != null) {
            out.addProperty("password_file", passwordFile.getAbsolutePath());
            out.addProperty("password_file_note", "The password is in that file in plain text, next to the keystore.");
        } else {
            out.addProperty("password_file", "");
            out.addProperty("password_file_error", "The keystore was created but its password file could not be written.");
        }
        if (McpProjectTools.bool(args, "include_file", true)) addFileBytes(out, target);
        out.add("warnings", warnings());
        String summary = "Created keystore " + target.getName() + " (alias " + alias + ")"
                + (applied ? " and pointed this project at it" : "");
        return McpProjectTools.ok(out.toString(), summary, settingsSnapshot(scId, applied));
    }

    // ------------------------------------------------------------------ apply

    private static McpProjectTools.Result apply(String scId, JsonObject args) {
        String path = McpProjectTools.str(args, "keystore_path", "").trim();
        String alias = McpProjectTools.str(args, "alias", "").trim();
        String password = McpProjectTools.str(args, "password", "");
        String targetProject = McpProjectTools.str(args, "sc_id", "").trim();
        if (targetProject.isEmpty()) targetProject = scId;
        if (path.isEmpty()) return McpProjectTools.fail("Missing 'keystore_path'");
        if (alias.isEmpty()) return McpProjectTools.fail("Missing 'alias'");
        if (password.isEmpty()) return McpProjectTools.fail("Missing 'password' for this keystore");
        if (targetProject == null || targetProject.isEmpty()) return McpProjectTools.fail("Missing 'sc_id' and this server is not bound to a project");

        File file = new File(path);
        if (!file.isFile()) return McpProjectTools.fail("No keystore file at " + path);
        X509Certificate certificate = readCertificate(file, alias, password);
        if (certificate == null) {
            return McpProjectTools.fail("Could not read alias '" + alias + "' from " + path
                    + " with that password. Check the alias and the password.");
        }
        boolean applied = pointProjectAtKey(targetProject, file.getAbsolutePath(), alias, password);
        if (!applied) return McpProjectTools.fail("Could not write the signing settings for project " + targetProject);

        JsonObject out = describeKey(file, alias, certificate);
        out.addProperty("success", true);
        out.addProperty("project_signs_with_it", true);
        out.addProperty("sc_id", targetProject);
        if (McpProjectTools.bool(args, "include_file", false)) addFileBytes(out, file);
        out.add("warnings", warnings());
        return McpProjectTools.ok(out.toString(), "Project " + targetProject + " now signs with " + file.getName(), settingsSnapshot(targetProject, true));
    }

    // ------------------------------------------------------------------ list

    private static McpProjectTools.Result list() {
        File appKeystore = new File(wq.j());
        File folder = appKeystore.getParentFile();
        JsonArray items = new JsonArray();
        if (folder != null && folder.isDirectory()) {
            // A key now lives in its own folder inside the keystore folder, so look one level in.
            File[] entries = folder.listFiles();
            if (entries != null) {
                for (File entry : entries) {
                    if (entry.isFile()) {
                        addKeystoreItem(items, entry);
                    } else if (entry.isDirectory()) {
                        File[] inside = entry.listFiles();
                        if (inside == null) continue;
                        for (File file : inside) addKeystoreItem(items, file);
                    }
                }
            }
        }
        JsonObject out = new JsonObject();
        out.addProperty("success", true);
        out.addProperty("folder", folder != null ? folder.getAbsolutePath() : "");
        out.addProperty("count", items.size());
        out.add("keystores", items);
        out.addProperty("note", "Aliases and fingerprints need the keystore's password, so they are not read here.");
        return McpProjectTools.ok(out.toString(), "Listed " + items.size() + " keystore(s)");
    }

    // ------------------------------------------------------------------ helpers

    private static void addKeystoreItem(JsonArray items, File file) {
        if (!file.isFile()) return;
        String name = file.getName().toLowerCase(Locale.US);
        if (!name.endsWith(".jks") && !name.endsWith(".keystore")) return;
        JsonObject item = new JsonObject();
        item.addProperty("file", file.getName());
        item.addProperty("path", file.getAbsolutePath());
        item.addProperty("folder", file.getParentFile() != null ? file.getParentFile().getName() : "");
        item.addProperty("size_bytes", file.length());
        item.addProperty("modified_at", file.lastModified());
        items.add(item);
    }

    /** Writes the settings the build reads when its signing type is custom. */
    private static boolean pointProjectAtKey(String scId, String path, String alias, String password) {
        try {
            BuildSettings settings = new BuildSettings(scId);
            settings.setValue(BuildSettings.SETTING_TEST_RUN_SIGNING_TYPE, BuildSettings.SETTING_TEST_RUN_SIGNING_TYPE_CUSTOM);
            settings.setValue(BuildSettings.SETTING_TEST_RUN_KEYSTORE_PATH, path);
            settings.setValue(BuildSettings.SETTING_TEST_RUN_KEYSTORE_PASSWORD, password);
            settings.setValue(BuildSettings.SETTING_TEST_RUN_KEYSTORE_ALIAS, alias);
            settings.setValue(BuildSettings.SETTING_TEST_RUN_ALIAS_PASSWORD, password);
            settings.setValue(BuildSettings.SETTING_TEST_RUN_KEY_PASSWORD, password);
            if (settings.getValue(BuildSettings.SETTING_TEST_RUN_SIGNING_ALGORITHM, "").trim().isEmpty()) {
                settings.setValue(BuildSettings.SETTING_TEST_RUN_SIGNING_ALGORITHM, "SHA256withRSA");
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static X509Certificate readCertificate(File file, String alias, String password) {
        try (FileInputStream stream = new FileInputStream(file)) {
            KeyStore keyStore = KeyStore.getInstance("JKS");
            keyStore.load(stream, password.toCharArray());
            java.security.cert.Certificate certificate = keyStore.getCertificate(alias);
            return certificate instanceof X509Certificate ? (X509Certificate) certificate : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static JsonObject describeKey(File file, String alias, X509Certificate certificate) {
        JsonObject out = new JsonObject();
        out.addProperty("path", file.getAbsolutePath());
        out.addProperty("folder", file.getParentFile() != null ? file.getParentFile().getAbsolutePath() : "");
        out.addProperty("file", file.getName());
        out.addProperty("size_bytes", file.length());
        out.addProperty("alias", alias);
        if (certificate != null) {
            out.addProperty("fingerprint_sha256", fingerprint(certificate));
            out.addProperty("subject", certificate.getSubjectX500Principal().getName());
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            out.addProperty("valid_from", format.format(new Date(certificate.getNotBefore().getTime())));
            out.addProperty("valid_to", format.format(new Date(certificate.getNotAfter().getTime())));
            out.addProperty("algorithm", certificate.getSigAlgName());
            out.addProperty("key_size", certificate.getPublicKey() instanceof java.security.interfaces.RSAPublicKey
                    ? ((java.security.interfaces.RSAPublicKey) certificate.getPublicKey()).getModulus().bitLength() : 0);
        }
        return out;
    }

    /**
     * Writes the password, alias and fingerprint next to the keystore, so the key and the password
     * that opens it stay together in one folder. That is a real trade: whoever copies the folder can
     * sign updates to the apps this key signs, which is why the file says so in its own text.
     */
    private static File writePasswordFile(File keystore, String alias, String password,
                                          X509Certificate certificate, boolean generated) {
        try {
            String name = keystore.getName();
            int dot = name.lastIndexOf('.');
            String base = dot > 0 ? name.substring(0, dot) : name;
            File target = new File(keystore.getParentFile(), base + ".txt");
            SimpleDateFormat stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
            SimpleDateFormat day = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            StringBuilder text = new StringBuilder();
            text.append("Sketchware Next signing key\n");
            text.append("===========================\n\n");
            text.append("Keystore: ").append(name).append('\n');
            text.append("Folder:   ").append(keystore.getParentFile() != null ? keystore.getParentFile().getAbsolutePath() : "").append('\n');
            text.append("Alias:    ").append(alias).append('\n');
            text.append("Password: ").append(password).append(generated ? "   (generated)" : "").append('\n');
            if (certificate != null) {
                text.append("SHA-256:  ").append(fingerprint(certificate)).append('\n');
                text.append("Subject:  ").append(certificate.getSubjectX500Principal().getName()).append('\n');
                text.append("Valid:    ").append(day.format(new Date(certificate.getNotBefore().getTime())))
                        .append(" to ").append(day.format(new Date(certificate.getNotAfter().getTime()))).append('\n');
            }
            text.append("Created:  ").append(stamp.format(new Date())).append("\n\n");
            text.append("This is the signing key for the app it was made for. The password above is in plain text,\n");
            text.append("in the same folder as the keystore, so the two stay together.\n\n");
            text.append("Keep both safe and backed up: without this keystore and this password the app can never\n");
            text.append("be updated again under the same package name. And because the password sits next to the\n");
            text.append("key, anyone who copies this folder can sign an update to that app.\n");
            FileUtil.writeFile(target.getAbsolutePath(), text.toString());
            return target;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * The file itself, so the caller can save it somewhere else or hand it to the user in a chat.
     * A keystore is a couple of kilobytes, so base64 in the response costs nothing.
     */
    private static void addFileBytes(JsonObject out, File file) {
        try (FileInputStream stream = new FileInputStream(file)) {
            byte[] bytes = FileUtil.readFromInputStream(stream);
            out.addProperty("file_base64", Base64.encodeToString(bytes, Base64.NO_WRAP));
            out.addProperty("file_base64_size_bytes", bytes.length);
            out.addProperty("file_sha256", sha256(bytes));
        } catch (Throwable t) {
            out.addProperty("file_base64", "");
            out.addProperty("file_base64_error", describe(t));
        }
    }

    private static String sha256(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            StringBuilder text = new StringBuilder();
            for (byte b : digest) text.append(String.format("%02x", b));
            return text.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static JsonArray warnings() {
        JsonArray warnings = new JsonArray();
        warnings.add("This key is the app's identity from now on. A phone holding an app installed from a build signed "
                + "with a different key cannot update it in place: that copy has to be uninstalled first, and its data goes with it.");
        warnings.add("Keep the keystore file and its password safe and backed up. Without them the app can never be "
                + "updated again under this package name.");
        warnings.add("The keystore is stored unencrypted on the device. Anyone who copies the file and knows the "
                + "password can sign an update to this app.");
        return warnings;
    }

    private static List<McpLog.FileSnapshot> settingsSnapshot(String scId, boolean used) {
        List<McpLog.FileSnapshot> snapshots = new ArrayList<>();
        if (!used || scId == null || scId.isEmpty()) return snapshots;
        File settings = new File(new mod.hey.studios.project.ProjectSettings(scId).getPath());
        snapshots.add(McpLog.captureSnapshot(settings));
        return snapshots;
    }

    private static String pick(String first, String... fallbacks) {
        if (first != null && !first.trim().isEmpty()) return first.trim();
        for (String fallback : fallbacks) {
            if (fallback != null && !fallback.trim().isEmpty()) return fallback.trim();
        }
        return "";
    }

    private static String randomPassword() {
        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder(PASSWORD_LENGTH);
        for (int i = 0; i < PASSWORD_LENGTH; i++) {
            password.append(PASSWORD_ALPHABET.charAt(random.nextInt(PASSWORD_ALPHABET.length())));
        }
        return password.toString();
    }

    private static String fingerprint(X509Certificate certificate) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(certificate.getEncoded());
            StringBuilder text = new StringBuilder();
            for (byte b : digest) {
                if (text.length() > 0) text.append(':');
                text.append(String.format("%02X", b));
            }
            return text.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static String describe(Throwable t) {
        Throwable current = t;
        StringBuilder text = new StringBuilder();
        int depth = 0;
        while (current != null && depth < 3) {
            if (depth > 0) text.append(" / ");
            text.append(current.getMessage() != null ? current.getMessage() : current.getClass().getSimpleName());
            current = current.getCause();
            depth++;
        }
        return text.toString();
    }
}
