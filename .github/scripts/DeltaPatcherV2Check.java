import java.io.File;
import java.security.MessageDigest;
import java.io.FileInputStream;

/**
 * Runs the app's own patch applier outside Android, so the release can prove that DeltaPatcherV2
 * rebuilds the published APK byte for byte before that patch is uploaded. Nothing Android-specific
 * is used by the applier, which is why this works on a plain JDK.
 *
 * Usage: DeltaPatcherV2Check BASE_APK PATCH_FILE OUTPUT_APK
 * Prints the sha256 of the output; the workflow compares it with the published APK.
 */
public final class DeltaPatcherV2Check {

    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.err.println("usage: DeltaPatcherV2Check BASE_APK PATCH_FILE OUTPUT_APK");
            System.exit(2);
        }
        long written = sketchware.plus.updater.DeltaPatcherV2.patch(
                new File(args[0]), new File(args[1]), new File(args[2]), null);
        System.out.println("written=" + written);
        System.out.println("sha256=" + sha256(new File(args[2])));
    }

    private static String sha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[1 << 20];
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        StringBuilder out = new StringBuilder();
        for (byte b : digest.digest()) {
            out.append(String.format("%02x", b));
        }
        return out.toString();
    }

    private DeltaPatcherV2Check() {
    }
}
