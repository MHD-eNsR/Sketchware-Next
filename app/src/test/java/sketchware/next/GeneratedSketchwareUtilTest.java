package sketchware.next;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import a.a.a.Lx;

/**
 * The generated SketchwareUtil.java is written into the user's own project and compiled there, so
 * it may only use what that project has. 7.0.7 shipped a template that called our Helper and one
 * of our R.string keys, and every project built with it failed at javac. These tests run the
 * generator and the repair check for real, so a regression fails the build instead of the user.
 */
public class GeneratedSketchwareUtilTest {

    private static final String[] OUR_PREFIXES = {
            "ui_", "code_", "common_", "main_", "git_", "mcp_", "var_", "event_", "store_",
            "screen_", "block_", "drawer_"
    };

    private static final String BROKEN = "package com.my.smoketest;\n"
            + "\n"
            + "public class SketchwareUtil {\n"
            + "    public static void cropUnsupported(android.app.Activity _activity) {\n"
            + "        android.widget.Toast.makeText(_activity, Helper.getResString(R.string.ui_your_device_doesn_t_support_the_crop_action), android.widget.Toast.LENGTH_SHORT).show();\n"
            + "    }\n"
            + "}\n";

    private static void assertSelfContained(String generated) {
        assertFalse("the generated code calls our Helper", generated.contains("Helper.getResString"));
        assertFalse("the generated code calls our Helper", generated.contains("Helper.getText"));
        assertFalse("the generated code imports our R", generated.contains("sketchware.next.R"));
        for (String prefix : OUR_PREFIXES) {
            assertFalse("the generated code references R.string." + prefix,
                    generated.contains("R.string." + prefix));
        }
    }

    @Test
    public void generatorProducesSelfContainedCode() throws Exception {
        String generated = Lx.i("com.example.test", false);
        assertSelfContained(generated);
        assertTrue(generated.contains("public class SketchwareUtil"));
        File out = new File("build/generated-sketchwareutil/SketchwareUtil.java");
        File parent = out.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        Files.write(out.toPath(), generated.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void generatorProducesSelfContainedCodeForMaterial3() throws Exception {
        assertSelfContained(Lx.i("com.example.test", true));
    }

    @Test
    public void aProjectCarryingTheBrokenFileIsDetected() throws Exception {
        File file = File.createTempFile("SketchwareUtil", ".java");
        file.deleteOnExit();
        Files.write(file.toPath(), BROKEN.getBytes(StandardCharsets.UTF_8));
        assertTrue("the repair path must notice a 7.0.7 SketchwareUtil", Lx.needsRepair(file));
    }

    @Test
    public void aCleanProjectFileIsLeftAlone() throws Exception {
        File file = File.createTempFile("SketchwareUtil", ".java");
        file.deleteOnExit();
        Files.write(file.toPath(), Lx.i("com.example.test", false).getBytes(StandardCharsets.UTF_8));
        assertFalse("a self-contained SketchwareUtil must not be rewritten", Lx.needsRepair(file));
    }

    @Test
    public void repairReplacesTheBrokenFileWithASelfContainedOne() throws Exception {
        File file = File.createTempFile("SketchwareUtil", ".java");
        file.deleteOnExit();
        Files.write(file.toPath(), BROKEN.getBytes(StandardCharsets.UTF_8));
        assertTrue(Lx.needsRepair(file));
        Files.write(file.toPath(), Lx.i("com.example.test", false).getBytes(StandardCharsets.UTF_8));
        String repaired = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        assertSelfContained(repaired);
        assertFalse("the repaired file must not need repair again", Lx.needsRepair(file));
    }

    @Test
    public void aProjectBuiltByOlderVersionsIsRepairedOnDisk() throws Exception {
        File dir = new File("build/test-project/files/java");
        dir.mkdirs();
        File generated = new File(dir, "SketchwareUtil.java");
        Files.write(generated.toPath(), BROKEN.getBytes(StandardCharsets.UTF_8));

        int repaired = sketchware.plus.build.GeneratedClassRepair.repairIn(dir);
        assertEquals("the repair must report the file it rewrote", 1, repaired);

        String after = new String(Files.readAllBytes(generated.toPath()), StandardCharsets.UTF_8);
        assertSelfContained(after);
        assertTrue(after.contains("Your device doesn't support the crop action"));
        assertEquals("a repaired project must not be rewritten twice", 0,
                sketchware.plus.build.GeneratedClassRepair.repairIn(dir));
    }

    @Test
    public void aProjectThatNeverSawOlderVersionsIsLeftAlone() throws Exception {
        File dir = new File("build/test-project-clean/files/java");
        dir.mkdirs();
        File generated = new File(dir, "SketchwareUtil.java");
        Files.write(generated.toPath(), Lx.i("com.example.test", false).getBytes(StandardCharsets.UTF_8));
        assertEquals(0, sketchware.plus.build.GeneratedClassRepair.repairIn(dir));
    }
}
