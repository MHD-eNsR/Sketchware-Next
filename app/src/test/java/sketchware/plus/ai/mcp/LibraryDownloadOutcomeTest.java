package sketchware.plus.ai.mcp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * A leaf artifact is not a broken download.
 *
 * The resolver reports onDependenciesNotFound for every artifact whose own dependency list is
 * empty, and the bridge treated that as fatal: gson:2.11.0 was rejected with "Dependencies of
 * 'com.google.errorprone:error_prone_annotations:2.27.0' were not found", and
 * play-services-auth:21.2.0 would have stopped at androidx.annotation:annotation:1.1.0.
 */
public class LibraryDownloadOutcomeTest {

    @Test
    public void anArtifactWithoutDependenciesIsNotAFailure() {
        assertFalse(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.DEPENDENCIES_NOT_FOUND, true));
        assertFalse(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.DEPENDENCIES_NOT_FOUND, false));
    }

    @Test
    public void aSkippedScopeIsNotAFailure() {
        assertFalse(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.INVALID_SCOPE, true));
        assertFalse(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.INVALID_SCOPE, false));
    }

    @Test
    public void theRequestedArtifactHasToResolve() {
        assertTrue(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.ARTIFACT_NOT_FOUND, true));
        assertTrue(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.VERSION_NOT_FOUND, true));
        assertTrue(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.INVALID_POM, true));
        assertTrue(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.INVALID_PACKAGING, true));
    }

    @Test
    public void aTransitiveArtifactThatFailsIsOnlyAWarning() {
        assertFalse(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.ARTIFACT_NOT_FOUND, false));
        assertFalse(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.VERSION_NOT_FOUND, false));
        assertFalse(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.INVALID_POM, false));
        assertFalse(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.INVALID_PACKAGING, false));
    }

    @Test
    public void aFailedDownloadOrDexingPassIsAlwaysFatal() {
        assertTrue(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.DOWNLOAD_ERROR, false));
        assertTrue(LibraryDownloadOutcome.isFatal(LibraryDownloadOutcome.DEXING_FAILED, false));
    }

    @Test
    public void anUnknownCallbackIsNotTreatedAsAFailure() {
        assertFalse(LibraryDownloadOutcome.isFatal("something_new", true));
        assertFalse(LibraryDownloadOutcome.isFatal(null, true));
    }

    @Test
    public void messagesNameTheArtifact() {
        assertEquals("'an artifact' declares no dependencies of its own.",
                LibraryDownloadOutcome.message(LibraryDownloadOutcome.DEPENDENCIES_NOT_FOUND, null));
        assertTrue(LibraryDownloadOutcome.message(LibraryDownloadOutcome.ARTIFACT_NOT_FOUND, null)
                .contains("not found"));
    }
}
