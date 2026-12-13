package sketchware.plus.components;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * The manifest is the contract between the release and the app: if it parses wrong, packs are wrong.
 * These run on the JVM, so they are checked on every build without a device.
 */
public class ComponentManifestTest {

    private static final String JSON = "{\"schema\":1,\"version\":1,\"components\":["
            + "{\"id\":\"libs-firebase\",\"title\":\"Firebase\",\"kind\":\"libraries\","
            + "\"file\":\"libs-firebase.zip\",\"url\":\"https://example/libs-firebase.zip\","
            + "\"size\":14019230,\"sha256\":\"aa\","
            + "\"provides\":[\"firebase-common-23.0.0\",\"firebase-auth-25.0.0\"],"
            + "\"requires\":[\"libs-playservices\"]},"
            + "{\"id\":\"libs-playservices\",\"title\":\"Play Services\",\"size\":9842779,\"sha256\":\"bb\","
            + "\"provides\":[\"play-services-base-18.9.0\"],\"requires\":[\"libs-extras\"]},"
            + "{\"id\":\"libs-extras\",\"title\":\"Media and UI extras\",\"size\":4733940,\"sha256\":\"cc\","
            + "\"provides\":[\"glide-5.0.10\"],\"requires\":[]}"
            + "]}";

    @Test
    public void readsEveryComponentWithItsSizeAndLibraries() throws Exception {
        ComponentManifest manifest = ComponentManifest.parse(JSON);
        assertEquals(3, manifest.getComponents().size());

        ComponentManifest.Component firebase = manifest.byId("libs-firebase");
        assertNotNull(firebase);
        assertEquals("Firebase", firebase.title);
        assertEquals(14019230L, firebase.size);
        assertEquals("aa", firebase.sha256);
        assertEquals(Arrays.asList("firebase-common-23.0.0", "firebase-auth-25.0.0"), firebase.provides);
        assertEquals(Arrays.asList("libs-playservices"), firebase.requires);
    }

    @Test
    public void findsThePackThatProvidesALibrary() throws Exception {
        ComponentManifest manifest = ComponentManifest.parse(JSON);
        assertEquals("libs-playservices", manifest.forLibrary("play-services-base-18.9.0").id);
        assertNull(manifest.forLibrary("not-a-library-1.0.0"));
    }

    @Test
    public void resolvesThePacksAPackNeeds() throws Exception {
        ComponentManifest manifest = ComponentManifest.parse(JSON);
        List<ComponentManifest.Component> resolved = manifest.resolve(Arrays.asList("libs-firebase"));
        assertEquals(3, resolved.size());
        assertTrue(containsId(resolved, "libs-firebase"));
        assertTrue(containsId(resolved, "libs-playservices"));
        assertTrue(containsId(resolved, "libs-extras"));
    }

    @Test
    public void ignoresRequirementsThatPointAtNothing() throws Exception {
        String json = "{\"schema\":1,\"components\":[{\"id\":\"only\",\"provides\":[],\"requires\":[\"missing-pack\"]}]}";
        ComponentManifest manifest = ComponentManifest.parse(json);
        assertEquals(1, manifest.resolve(Arrays.asList("only")).size());
    }

    @Test
    public void refusesAManifestFromANewerSchema() {
        try {
            ComponentManifest.parse("{\"schema\":2,\"components\":[]}");
            fail("a newer schema should not be read as if it were understood");
        } catch (Exception expected) {
            assertTrue(expected.getMessage().contains("schema"));
        }
    }

    @Test
    public void skipsEntriesWithoutAnId() throws Exception {
        String json = "{\"schema\":1,\"components\":[{\"title\":\"nameless\"},{\"id\":\"real\"}]}";
        ComponentManifest manifest = ComponentManifest.parse(json);
        assertEquals(1, manifest.getComponents().size());
        assertEquals("real", manifest.getComponents().get(0).id);
    }

    @Test
    public void formatsSizesTheWayTheScreenShowsThem() {
        assertEquals("14.0 MB", ComponentManifest.formatSize(14019230));
        assertEquals("size unknown", ComponentManifest.formatSize(0));
        assertEquals("900 KB", ComponentManifest.formatSize(921600));
    }

    private static boolean containsId(List<ComponentManifest.Component> components, String id) {
        for (ComponentManifest.Component component : components) {
            if (component.id.equals(id)) {
                return true;
            }
        }
        return false;
    }
}
