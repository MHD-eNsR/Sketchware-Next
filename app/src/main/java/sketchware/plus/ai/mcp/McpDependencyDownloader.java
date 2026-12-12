package sketchware.plus.ai.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.cosmic.ide.dependency.resolver.api.Artifact;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import dev.aldi.sayuti.editor.manage.LocalLibrariesUtil;
import mod.hey.studios.build.BuildSettings;
import mod.jbk.build.BuiltInLibraries;
import mod.pranav.dependency.resolver.DependencyResolver;

/**
 * Drives the same dependency download the Library Manager's "Download a dependency" dialog runs:
 * a {@link DependencyResolver} for group:artifact:version, then the downloaded library names are
 * written into the project's local library list.
 */
final class McpDependencyDownloader {

    private McpDependencyDownloader() {
    }

    static McpProjectTools.Result download(String scId, String dependency,
                                           String group, String artifact, String version, boolean skipSubdependencies) {
        List<McpLog.FileSnapshot> snaps = new ArrayList<>();
        snaps.add(McpLog.captureSnapshot(new File(LocalLibrariesUtil.getLocalLibFile(scId).getAbsolutePath())));

        final CountDownLatch done = new CountDownLatch(1);
        final AtomicReference<List<String>> result = new AtomicReference<>(null);
        final AtomicReference<String> error = new AtomicReference<>(null);

        try {
            BuiltInLibraries.maybeExtractAndroidJar();

            BuildSettings buildSettings = new BuildSettings(scId);
            DependencyResolver resolver = new DependencyResolver(group, artifact, version, skipSubdependencies, buildSettings);

            resolver.resolveDependency(new DependencyResolver.DependencyResolverCallback() {
                @Override
                public void onTaskCompleted(List<String> artifacts) {
                    result.set(artifacts != null ? artifacts : Collections.<String>emptyList());
                    done.countDown();
                }

                @Override
                public void onArtifactNotFound(Artifact dep) {
                    error.set("Dependency '" + dep + "' was not found in the configured repositories.");
                    done.countDown();
                }

                @Override
                public void onVersionNotFound(Artifact dep) {
                    error.set("Version not found for '" + dep + "'.");
                    done.countDown();
                }

                @Override
                public void onInvalidPOM(Artifact dep) {
                    error.set("Invalid POM for '" + dep + "'.");
                    done.countDown();
                }

                @Override
                public void onDependenciesNotFound(Artifact dep) {
                    error.set("Dependencies of '" + dep + "' were not found.");
                    done.countDown();
                }

                @Override
                public void onDownloadError(Artifact dep, Throwable throwable) {
                    String m = throwable != null && throwable.getMessage() != null
                            ? throwable.getMessage() : String.valueOf(throwable);
                    error.set("Download failed for '" + dep + "': " + m);
                    done.countDown();
                }

                @Override
                public void dexingFailed(Artifact dep, Exception e) {
                    error.set("Dexing failed for '" + dep + "': " + (e != null ? e.getMessage() : "unknown error"));
                    done.countDown();
                }

                @Override
                public void invalidPackaging(Artifact dep) {
                    error.set("Unsupported packaging for '" + dep + "'.");
                    done.countDown();
                }
            });

            if (!done.await(10, TimeUnit.MINUTES)) {
                return McpProjectTools.fail("Download of '" + dependency + "' timed out after 10 minutes.");
            }
        } catch (Throwable t) {
            String m = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
            return McpProjectTools.fail("Download of '" + dependency + "' failed: " + m);
        }

        if (error.get() != null) {
            return McpProjectTools.fail(error.get());
        }

        List<String> downloaded = result.get() != null ? result.get() : new ArrayList<String>();
        McpLibraryTools.addDownloadedLibraries(scId, dependency, downloaded);

        JsonObject out = new JsonObject();
        out.addProperty("dependency", dependency);
        out.addProperty("skip_subdependencies", skipSubdependencies);
        JsonArray libs = new JsonArray();
        for (String name : downloaded) libs.add(name);
        out.add("downloaded", libs);
        out.addProperty("enabled_in_project", !downloaded.isEmpty());
        return McpProjectTools.ok(out.toString(),
                "Downloaded " + dependency + " (" + downloaded.size() + " libraries)", snaps);
    }
}
