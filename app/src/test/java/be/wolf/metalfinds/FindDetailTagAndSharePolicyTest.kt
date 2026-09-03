package be.wolf.metalfinds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FindDetailTagAndSharePolicyTest {

    @Test
    fun `appendTagCsv keeps existing tags when picker query changes`() {
        val existing = "coin,roman"

        val unchanged = appendTagCsv(existing, "   ")

        assertEquals("coin,roman", unchanged)
    }

    @Test
    fun `appendTagCsv deduplicates case-insensitively and sanitizes commas`() {
        val updated = appendTagCsv("Coin,roman", " coin,  ")

        assertEquals("Coin,roman", updated)
    }

    @Test
    fun `appendTagCsv appends explicit new tag once`() {
        val updated = appendTagCsv("coin", "silver denier")

        assertEquals("coin,silver denier", updated)
    }

    @Test
    fun `parseLocalFileFromUriString handles file scheme and plain path`() {
        assertEquals(File("/tmp/x.jpg").path, parseLocalFileFromUriString("file:///tmp/x.jpg")?.path)
        assertEquals(File("/tmp/y.jpg").path, parseLocalFileFromUriString("/tmp/y.jpg")?.path)
    }

    @Test
    fun `parseLocalFileFromUriString ignores content uri`() {
        assertNull(parseLocalFileFromUriString("content://media/external/images/media/1"))
    }

    @Test
    fun `isTrustedShareImageFile accepts imported image path`() {
        val root = createTempDir(prefix = "share-test-")
        try {
            val importsDir = File(root, "files/find-imports").apply { mkdirs() }
            val cacheDir = File(root, "cache").apply { mkdirs() }
            val image = File(importsDir, "find_a.jpg").apply { writeText("x") }

            assertTrue(isTrustedShareImageFile(image, importsDir, cacheDir))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `isTrustedShareImageFile rejects non-image extension in trusted dir`() {
        val root = createTempDir(prefix = "share-test-")
        try {
            val importsDir = File(root, "files/find-imports").apply { mkdirs() }
            val cacheDir = File(root, "cache").apply { mkdirs() }
            val file = File(importsDir, "secrets.txt").apply { writeText("x") }

            assertFalse(isTrustedShareImageFile(file, importsDir, cacheDir))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `isTrustedShareImageFile rejects image outside trusted dirs`() {
        val root = createTempDir(prefix = "share-test-")
        try {
            val importsDir = File(root, "files/find-imports").apply { mkdirs() }
            val cacheDir = File(root, "cache").apply { mkdirs() }
            val outside = File(root, "files/private/other.jpg").apply {
                parentFile?.mkdirs()
                writeText("x")
            }

            assertFalse(isTrustedShareImageFile(outside, importsDir, cacheDir))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `isTrustedShareImageFile accepts generated cache image prefixes only`() {
        val root = createTempDir(prefix = "share-test-")
        try {
            val importsDir = File(root, "files/find-imports").apply { mkdirs() }
            val cacheDir = File(root, "cache").apply { mkdirs() }
            val allowed = File(cacheDir, "crop_123.jpg").apply { writeText("x") }
            val denied = File(cacheDir, "random.jpg").apply { writeText("x") }

            assertTrue(isTrustedShareImageFile(allowed, importsDir, cacheDir))
            assertFalse(isTrustedShareImageFile(denied, importsDir, cacheDir))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `importExistingFindImageAssets reuses imported original instead of creating second managed source copy`() = runBlocking {
        var importCalls = 0
        val displayInputs = mutableListOf<String>()

        val imported = importExistingFindImageAssets(
            importOriginal = {
                importCalls += 1
                "storage://internal/originals/imported.jpg"
            },
            persistDisplay = { originalUri ->
                displayInputs += originalUri
                "storage://internal/display/imported.jpg"
            }
        )

        assertEquals(1, importCalls)
        assertEquals(listOf("storage://internal/originals/imported.jpg"), displayInputs)
        assertEquals("storage://internal/display/imported.jpg", imported?.displayUri)
        assertEquals("storage://internal/originals/imported.jpg", imported?.sourceUri)
    }

    @Test
    fun `isImageMimeType allows image and rejects non-image`() {
        assertTrue(isImageMimeType("image/jpeg"))
        assertFalse(isImageMimeType("text/plain"))
        assertFalse(isImageMimeType(null))
    }

    @Test
    fun `isTrustedShareContentUri accepts only app file provider authorities`() {
        assertTrue(isTrustedShareContentUri("be.wolf.metalfinds", "content", "be.wolf.metalfinds.file_provider"))
        assertTrue(isTrustedShareContentUri("be.wolf.metalfinds", "content", "be.wolf.metalfinds.fileprovider"))
        assertFalse(isTrustedShareContentUri("be.wolf.metalfinds", "content", "media"))
        assertFalse(isTrustedShareContentUri("be.wolf.metalfinds", "file", null))
    }
}
