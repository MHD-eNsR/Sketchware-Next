package sketchware.plus.components;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * The Gradle list decides which versions a user can pin, so the filtering and the ordering are
 * worth pinning down: only stable releases, newest first, nothing the index marks as broken.
 */
public class GradleRepositoryTest {

    private static final String JSON = "["
            + "{\"version\":\"9.9.4\",\"downloadUrl\":\"https://services.gradle.org/gradle-9.9.4-bin.zip\",\"checksum\":\"c1\"},"
            + "{\"version\":\"8.14.9\",\"downloadUrl\":\"https://services.gradle.org/gradle-8.14.9-bin.zip\",\"checksum\":\"c2\"},"
            + "{\"version\":\"9.10.0-rc-1\",\"downloadUrl\":\"https://services.gradle.org/rc.zip\",\"checksum\":\"c3\",\"rcFor\":\"9.10.0\"},"
            + "{\"version\":\"6.9.4\",\"downloadUrl\":\"https://services.gradle.org/gradle-6.9.4-bin.zip\",\"checksum\":\"c4\"},"
            + "{\"version\":\"9.9.3\",\"downloadUrl\":\"\",\"checksum\":\"c5\"},"
            + "{\"version\":\"9.9.2\",\"downloadUrl\":\"https://services.gradle.org/broken.zip\",\"checksum\":\"c6\",\"broken\":true},"
            + "{\"version\":\"9.9.1\",\"downloadUrl\":\"https://services.gradle.org/nightly.zip\",\"checksum\":\"c7\",\"nightly\":true},"
            + "{\"version\":\"8.14.10\",\"downloadUrl\":\"https://services.gradle.org/gradle-8.14.10-bin.zip\"}"
            + "]";

    @Test
    public void keepsOnlyUsableStableReleases() throws Exception {
        List<GradleRepository.Distribution> distributions = GradleRepository.parse(JSON);
        // 9.10.0-rc is a release candidate, 6.9.4 is older than the floor, 9.9.3 has no URL,
        // 9.9.2 is broken, 9.9.1 is a nightly and 8.14.10 has no checksum.
        assertEquals(2, distributions.size());
        assertEquals("9.9.4", distributions.get(0).version);
        assertEquals("8.14.9", distributions.get(1).version);
    }

    @Test
    public void ordersVersionsNumericallyNotAlphabetically() {
        // As strings "9.9.4" would beat "9.10.0"; as versions it must not.
        assertEquals(1, GradleRepository.compareVersions("9.10.0", "9.9.4"));
        assertEquals(-1, GradleRepository.compareVersions("9.9.4", "9.10.0"));
        assertEquals(0, GradleRepository.compareVersions("9.9.4", "9.9.4"));
        assertEquals(1, GradleRepository.compareVersions("8.14.10", "8.14.9"));
    }

    @Test
    public void refusesAnIndexThatIsNotAJsonArray() {
        try {
            GradleRepository.parse("{\"error\":\"rate limited\"}");
            org.junit.Assert.fail("a non-array index should fail loudly instead of listing nothing");
        } catch (Exception expected) {
            org.junit.Assert.assertTrue(expected instanceof java.io.IOException);
        }
    }
}
