package be.wolf.metalfinds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportedFindFlowPolicyTest {

    @Test
    fun `long press entry opens chooser only at threshold and above`() {
        assertFalse(FindAddEntryPolicy.shouldOpenImportChooser(1_999L))
        assertTrue(FindAddEntryPolicy.shouldOpenImportChooser(2_000L))
        assertTrue(FindAddEntryPolicy.shouldOpenImportChooser(2_500L))
    }

    @Test
    fun `multi file queue starts with first item and advances cleanly`() {
        val start = ImportedFindQueuePolicy.start(listOf("one", "two", "three"))
        assertEquals("one", start.currentUri)
        assertEquals(listOf("two", "three"), start.remainingUris)

        val second = ImportedFindQueuePolicy.advance(start.remainingUris)
        assertEquals("two", second.currentUri)
        assertEquals(listOf("three"), second.remainingUris)

        val third = ImportedFindQueuePolicy.advance(second.remainingUris)
        assertEquals("three", third.currentUri)
        assertTrue(third.remainingUris.isEmpty())

        val finished = ImportedFindQueuePolicy.advance(third.remainingUris)
        assertNull(finished.currentUri)
        assertTrue(finished.remainingUris.isEmpty())
    }

    @Test
    fun `prefill timestamp falls back to now when exif timestamp missing`() {
        assertEquals(1234L, ImportedFindPrefillPolicy.resolveInitialTimestamp(1234L, 9999L))
        assertEquals(9999L, ImportedFindPrefillPolicy.resolveInitialTimestamp(null, 9999L))
    }

    @Test
    fun `imported find entity persists imported timestamp into find timestamps`() {
        val entity = createImportedFindEntity(
            id = "find-1",
            now = 5_000L,
            photoUri = "content://photo",
            latitude = 50.0,
            longitude = 4.0,
            gpsAccuracyMeters = 3f,
            timestampMillis = 1_234L,
            zoneName = "Zone A"
        )

        assertEquals(1_234L, entity.foundAt)
        assertEquals(1_234L, entity.acquiredAt)
        assertEquals("Zone A", entity.zoneName)
        assertEquals("content://photo", entity.photoUri)
    }
}
