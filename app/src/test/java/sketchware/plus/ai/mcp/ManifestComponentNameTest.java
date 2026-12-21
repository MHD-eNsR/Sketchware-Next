package sketchware.plus.ai.mcp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * A component name in AndroidManifest.xml is a class name, never a file name.
 *
 * The bridge could write {@code android:name="SolveService.java"}: the project compiled, then
 * the build failed the DEX check with a class that can never exist. The same happened with a bare
 * {@code Foo}, which Android reads as a class in the default package. Both are rewritten on the way
 * in now, and the reply says what was rewritten, so a service can be added and compiled.
 */
public class ManifestComponentNameTest {

    @Test
    public void aFileExtensionBecomesAClassName() {
        assertEquals(".SolveService", McpManifestTools.componentClassName("SolveService.java"));
        assertEquals(".SolveService", McpManifestTools.componentClassName("SolveService.kt"));
        assertEquals(".SolveService", McpManifestTools.componentClassName("SolveService"));
        assertEquals(".SolveService", McpManifestTools.componentClassName(".SolveService"));
        assertEquals(".SolveService", McpManifestTools.componentClassName("  SolveService.java"));
    }

    @Test
    public void aFullyQualifiedNameIsLeftAlone() {
        assertEquals("com.example.SolveService", McpManifestTools.componentClassName("com.example.SolveService"));
    }

    @Test
    public void componentTagsAreRewrittenAndReported() {
        String xml = "<manifest><application>\n"
                + "  <service android:name=\"SolveService.java\" android:exported=\"false\" />\n"
                + "  <activity android:name=\"MainActivity\" />\n"
                + "  <receiver android:name=\"com.lib.PushReceiver\"/>\n"
                + "  <provider android:name=\"com.lib.Provider\" android:authorities=\"x\" />\n"
                + "</application></manifest>";
        List<String> notes = new ArrayList<>();
        String fixed = McpManifestTools.normalizeComponentNames(xml, notes);

        assertTrue(fixed, fixed.contains("android:name=\".SolveService\""));
        assertTrue(fixed, fixed.contains("android:name=\".MainActivity\""));
        assertTrue(fixed, fixed.contains("android:name=\"com.lib.PushReceiver\""));
        assertTrue(fixed, fixed.contains("android:name=\"com.lib.Provider\""));
        assertEquals(2, notes.size());
    }

    @Test
    public void aManifestWithoutComponentsIsUntouched() {
        String xml = "<manifest><application android:label=\"x\"></application></manifest>";
        List<String> notes = new ArrayList<>();
        assertEquals(xml, McpManifestTools.normalizeComponentNames(xml, notes));
        assertTrue(notes.isEmpty());
    }
}
