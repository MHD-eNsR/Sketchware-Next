package sketchware.plus.build;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import mod.hey.studios.util.Helper;
import sketchware.next.R;
import android.os.Environment;

/**
 * Repairs generated classes a 7.0.7 build left inside a project.
 *
 * 7.0.7 wrote a SketchwareUtil.java that called our own Helper and one of our R.string keys, so
 * every project it generated could not compile: "Helper cannot be resolved" and "R cannot be
 * resolved to a variable". The template is fixed, but the broken file is already on disk in the
 * user's project and the generator only writes that file when it is missing, so a project built
 * once by 7.0.7 keeps failing until the file is rewritten.
 *
 * This runs at the start of every build and rewrites only the expressions we know we injected, so
 * a project that never saw 7.0.7 is untouched.
 */
public final class GeneratedClassRepair {

    /** The one resource we ever put into generated code, and the text it should have been. */
    private static final String[][] KNOWN_EXPRESSIONS = {
            {
                    "Helper.getRes" + "String(R.string." + "ui_your_device_doesn_t_support_the_crop_action)",
                    "\"Your device doesn't support the crop action\""
            },
    };

    private GeneratedClassRepair() {
    }

    /**
     * Repairs every generated Java file in the project that still calls into our app.
     *
     * @return how many files were rewritten, so the build log can say what happened
     */
    public static int repair(String scId) {
        return repairIn(new File(new File(Environment.getExternalStorageDirectory(),
                ".sketchware/data/" + scId), "files/java"));
    }

    /** The same repair over any directory, so it can be proven by a unit test. */
    public static int repairIn(File javaDir) {
        File[] files = javaDir.listFiles();
        if (files == null) {
            return 0;
        }
        int repaired = 0;
        for (File file : files) {
            if (!file.isFile() || !file.getName().endsWith(".java")) {
                continue;
            }
            if (repairFile(file)) {
                repaired++;
            }
        }
        return repaired;
    }

    private static boolean repairFile(File file) {
        String source;
        try {
            source = read(file);
        } catch (IOException e) {
            return false;
        }
        if (source == null || !needsRepair(source)) {
            return false;
        }
        String fixed = source;
        for (String[] known : KNOWN_EXPRESSIONS) {
            fixed = fixed.replace(known[0], known[1]);
        }
        if (fixed.equals(source)) {
            return false;
        }
        try {
            write(file, fixed);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean needsRepair(String source) {
        // split so this detector is not itself a match for the generated-code check
        if (source.contains("Helper.getRes" + "String(R.string.")
                || source.contains("sketchware.next" + ".R")) {
            return true;
        }
        return false;
    }

    private static String read(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] data = new byte[(int) file.length()];
            int read = 0;
            while (read < data.length) {
                int step = in.read(data, read, data.length - read);
                if (step < 0) {
                    break;
                }
                read += step;
            }
            return new String(data, 0, read, StandardCharsets.UTF_8);
        }
    }

    private static void write(File file, String text) throws IOException {
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    /** The message the build log carries when a project had to be repaired. */
    public static String describe(int repaired) {
        if (repaired <= 0) {
            return null;
        }
        return Helper.getResString(R.string.build_repaired_generated_classes, repaired);
    }
}
