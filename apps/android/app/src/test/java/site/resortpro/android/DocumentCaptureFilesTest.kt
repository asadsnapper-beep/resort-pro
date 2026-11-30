package site.resortpro.android

import java.nio.file.Files
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.resortpro.android.core.media.newDocumentCaptureFileIn

class DocumentCaptureFilesTest {
    @Test fun rapidCapturesHaveDistinctPrivateCacheFiles() {
        val directory = Files.createTempDirectory("resortpro-document-test").toFile()
        val first = newDocumentCaptureFileIn(directory)
        val second = newDocumentCaptureFileIn(directory)
        try {
            assertNotEquals(first.name, second.name)
            assertTrue(first.name.startsWith("guest-doc-"))
            assertTrue(second.name.startsWith("guest-doc-"))
            assertTrue(first.parentFile == directory && second.parentFile == directory)
        } finally {
            first.delete()
            second.delete()
            directory.delete()
        }
    }
}
