package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference

class ImageStorageServiceTest {

    @Test
    fun `storage references retain explicit root identity`() {
        val ref = ImageStorageService.createStorageReference(rootId = "root-123", relativePath = "nested/photo.jpg")

        val parsed = ImageStorageService.parseStorageReference(ref)

        requireNotNull(parsed)
        assertEquals("root-123", parsed.rootId)
        assertEquals("nested/photo.jpg", parsed.relativePath)
        assertTrue(!parsed.usesLegacyImplicitRoot)
    }

    @Test
    fun `legacy storage references still expose relative path`() {
        val parsed = ImageStorageService.parseStorageReference("storage://photo.jpg")

        requireNotNull(parsed)
        assertEquals("photo.jpg", parsed.relativePath)
        assertTrue(parsed.usesLegacyImplicitRoot)
    }

    @Test
    fun `managed relative path prefixes assets by kind`() {
        val originalPath = ImageStorageService.buildManagedRelativePath(ImageStorageService.AssetKind.ORIGINAL, "jpg")
        val displayPath = ImageStorageService.buildManagedRelativePath(ImageStorageService.AssetKind.DISPLAY, "png")

        assertTrue(originalPath.startsWith("originals/"))
        assertTrue(displayPath.startsWith("display/"))
        assertTrue(originalPath.endsWith(".jpg"))
        assertTrue(displayPath.endsWith(".png"))
    }

    @Test
    fun `compat parser pins legacy implicit ref to original owning root after current root changes`() {
        val remembered = mutableMapOf<String, String>()
        val currentRootId = AtomicReference("root-old")
        val legacyRef = "storage://photo.jpg"

        val firstResolution = ImageStorageService.parseStorageReferenceCompat(
            raw = legacyRef,
            currentRootId = { currentRootId.get() },
            rememberedLegacyRootId = remembered::get,
            candidateRootIds = { listOf("root-old", "root-new") },
            rootHasRelativePath = { rootId, relativePath -> rootId == "root-old" && relativePath == "photo.jpg" },
            rememberLegacyRootId = { relativePath, rootId -> remembered[relativePath] = rootId }
        )

        currentRootId.set("root-new")

        val afterSwitch = ImageStorageService.parseStorageReferenceCompat(
            raw = legacyRef,
            currentRootId = { currentRootId.get() },
            rememberedLegacyRootId = remembered::get,
            candidateRootIds = { listOf("root-old", "root-new") },
            rootHasRelativePath = { rootId, relativePath -> rootId == "root-old" && relativePath == "photo.jpg" },
            rememberLegacyRootId = { relativePath, rootId -> remembered[relativePath] = rootId }
        )

        requireNotNull(firstResolution)
        requireNotNull(afterSwitch)
        assertEquals("root-old", firstResolution.rootId)
        assertEquals("root-old", afterSwitch.rootId)
        assertEquals("photo.jpg", afterSwitch.relativePath)
        assertEquals(mapOf("photo.jpg" to "root-old"), remembered)
    }
}
