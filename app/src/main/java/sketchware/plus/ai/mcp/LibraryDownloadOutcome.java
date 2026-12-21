package sketchware.plus.ai.mcp;

import org.cosmic.ide.dependency.resolver.api.Artifact;

/**
 * What each {@code DependencyResolver} callback means for a library download.
 *
 * The third-party resolver reports {@code onDependenciesNotFound} for every artifact whose own
 * dependency list is empty, which is the normal case for a leaf: gson:2.11.0 depends on
 * error_prone_annotations:2.27.0, and that artifact has no dependencies of its own, so the download
 * was rejected with "Dependencies of 'com.google.errorprone:error_prone_annotations:2.27.0' were
 * not found." Play-services-auth hits the same wall on androidx.annotation:annotation:1.1.0.
 *
 * Only the artifact the user asked for has to resolve cleanly. A transitive artifact that is
 * missing, has an unreadable POM or an unsupported packaging is recorded as a warning and skipped,
 * because failing the whole download for it leaves the project with nothing at all.
 */
final class LibraryDownloadOutcome {

    static final String DEPENDENCIES_NOT_FOUND = "dependencies_not_found";
    static final String ARTIFACT_NOT_FOUND = "artifact_not_found";
    static final String VERSION_NOT_FOUND = "version_not_found";
    static final String INVALID_POM = "invalid_pom";
    static final String INVALID_PACKAGING = "invalid_packaging";
    static final String INVALID_SCOPE = "invalid_scope";
    static final String DOWNLOAD_ERROR = "download_error";
    static final String DEXING_FAILED = "dexing_failed";

    private LibraryDownloadOutcome() {
    }

    /** True when this callback means the download as a whole cannot be trusted. */
    static boolean isFatal(String kind, boolean mainArtifact) {
        if (kind == null) return false;
        switch (kind) {
            case DEPENDENCIES_NOT_FOUND:
            case INVALID_SCOPE:
                return false;
            case ARTIFACT_NOT_FOUND:
            case VERSION_NOT_FOUND:
            case INVALID_POM:
            case INVALID_PACKAGING:
                return mainArtifact;
            case DOWNLOAD_ERROR:
            case DEXING_FAILED:
                return true;
            default:
                return false;
        }
    }

    static String message(String kind, Artifact dep) {
        String name = dep != null ? String.valueOf(dep) : "an artifact";
        switch (kind) {
            case ARTIFACT_NOT_FOUND:
                return "'" + name + "' was not found in the configured repositories.";
            case VERSION_NOT_FOUND:
                return "Version not found for '" + name + "'.";
            case INVALID_POM:
                return "The POM of '" + name + "' could not be read.";
            case INVALID_PACKAGING:
                return "'" + name + "' has a packaging this downloader cannot use.";
            case DOWNLOAD_ERROR:
                return "Download failed for '" + name + "'.";
            case DEXING_FAILED:
                return "Dexing failed for '" + name + "'.";
            case DEPENDENCIES_NOT_FOUND:
                return "'" + name + "' declares no dependencies of its own.";
            case INVALID_SCOPE:
                return "Skipped '" + name + "' because its scope is not needed at runtime.";
            default:
                return name;
        }
    }
}
