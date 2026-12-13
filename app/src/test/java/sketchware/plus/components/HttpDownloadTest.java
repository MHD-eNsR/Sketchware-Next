package sketchware.plus.components;

import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Downloads are only trusted after their checksum matches, so the hashing itself has to be right.
 * The values here are the published digests of the bytes "instinct".
 */
public class HttpDownloadTest {

    private static final String SHA_256 = "26e59d6a3c92de8027609f4f2bff399c3cdb20c68cfb2be587f6452c0377cdb8";
    private static final String SHA_1 = "474d1a7edaf35d0b616189fb986f62a7b8d4b889";

    @Test
    public void hashesAFileWithSha256() throws Exception {
        File file = fileWith("instinct");
        try {
            assertEquals(SHA_256, HttpDownload.digest(file, "SHA-256"));
        } finally {
            delete(file);
        }
    }

    @Test
    public void hashesAFileWithSha1ForTheSdkDownloads() throws Exception {
        File file = fileWith("instinct");
        try {
            assertEquals(SHA_1, HttpDownload.digest(file, "SHA-1"));
        } finally {
            delete(file);
        }
    }

    @Test
    public void refusesAnAlgorithmThePlatformDoesNotHave() throws Exception {
        File file = fileWith("instinct");
        try {
            HttpDownload.digest(file, "NOT-A-DIGEST");
            fail("an unknown digest should fail instead of returning something");
        } catch (Exception expected) {
            assertTrue(expected instanceof java.io.IOException);
        } finally {
            delete(file);
        }
    }

    private static File fileWith(String content) throws Exception {
        File file = File.createTempFile("httpdownload", ".bin");
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(content.getBytes("UTF-8"));
        }
        return file;
    }

    private static void delete(File file) {
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}
