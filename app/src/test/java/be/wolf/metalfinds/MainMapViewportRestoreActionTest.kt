package be.wolf.metalfinds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MainMapViewportRestoreActionTest {

    @Test
    fun `encoded viewport restores once then clears saved state`() {
        val encoded = MainMapViewportState(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 14.5
        ).encode()

        val firstRestore = nextMainMapViewportRestoreAction(encoded)
        assertNotNull(firstRestore.viewport)
        assertEquals(50.1, firstRestore.viewport?.centerLatitude ?: 0.0, 0.0)
        assertEquals(4.2, firstRestore.viewport?.centerLongitude ?: 0.0, 0.0)
        assertEquals(14.5, firstRestore.viewport?.zoom ?: 0.0, 0.0)
        assertEquals("", firstRestore.nextSavedViewportEncoded)
        assertEquals(0, firstRestore.nextLastAutoFitNonce)

        val secondRestore = nextMainMapViewportRestoreAction(firstRestore.nextSavedViewportEncoded)
        assertNull(secondRestore.viewport)
        assertEquals("", secondRestore.nextSavedViewportEncoded)
        assertEquals(0, secondRestore.nextLastAutoFitNonce)
    }

    @Test
    fun `blank encoded viewport stays idle`() {
        val restore = nextMainMapViewportRestoreAction("")

        assertNull(restore.viewport)
        assertEquals("", restore.nextSavedViewportEncoded)
        assertEquals(0, restore.nextLastAutoFitNonce)
    }

    @Test
    fun `navigation capture persists viewport without arming live restore state`() {
        val existingPendingRestore = ""
        val capturedViewport = MainMapViewportState(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 14.5
        ).encode()

        val capture = captureMainMapViewportForReturn(
            pendingRestoreViewportEncoded = existingPendingRestore,
            capturedViewportEncoded = capturedViewport
        )

        assertEquals(existingPendingRestore, capture.nextPendingRestoreViewportEncoded)
        assertEquals(capturedViewport, capture.persistedViewportEncoded)
    }

    @Test
    fun `persisting viewport while map stays active does not arm restore until resume`() {
        val currentlyArmedRestore = ""
        val persistedViewport = MainMapViewportState(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 14.5
        ).encode()

        val whileStillOnMap = updateArmedMainMapViewportEncoded(
            currentArmedViewportEncoded = currentlyArmedRestore,
            persistedViewportEncoded = persistedViewport,
            shouldArmRestore = false
        )
        val afterMapResume = updateArmedMainMapViewportEncoded(
            currentArmedViewportEncoded = whileStillOnMap,
            persistedViewportEncoded = persistedViewport,
            shouldArmRestore = true
        )

        assertEquals("", whileStillOnMap)
        assertEquals(persistedViewport, afterMapResume)
    }

    @Test
    fun `map entry prefers explicit return viewport over last viewed viewport`() {
        val returnViewport = MainMapViewportState(50.1, 4.2, 14.5).encode()
        val lastViewport = MainMapViewportState(51.0, 4.8, 12.0).encode()

        assertEquals(
            returnViewport,
            preferredMainMapViewportEncoded(
                persistedViewportEncoded = returnViewport,
                lastViewportEncoded = lastViewport
            )
        )
    }

    @Test
    fun `map entry falls back to last viewed viewport when no return viewport is pending`() {
        val lastViewport = MainMapViewportState(51.0, 4.8, 12.0).encode()

        assertEquals(
            lastViewport,
            preferredMainMapViewportEncoded(
                persistedViewportEncoded = "",
                lastViewportEncoded = lastViewport
            )
        )
    }

    @Test
    fun `navigation capture preserves an already pending restore until it is consumed on return`() {
        val pendingRestore = MainMapViewportState(
            centerLatitude = 51.0,
            centerLongitude = 4.4,
            zoom = 13.0
        ).encode()
        val capturedViewport = MainMapViewportState(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 14.5
        ).encode()

        val capture = captureMainMapViewportForReturn(
            pendingRestoreViewportEncoded = pendingRestore,
            capturedViewportEncoded = capturedViewport
        )

        assertEquals(pendingRestore, capture.nextPendingRestoreViewportEncoded)
        assertEquals(capturedViewport, capture.persistedViewportEncoded)
    }

    @Test
    fun `restored viewport consumes pending auto fit nonce on return`() {
        val encoded = MainMapViewportState(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 14.5
        ).encode()

        val restore = consumeMainMapViewportRestore(
            savedViewportEncoded = encoded,
            autoFitNonce = 7,
            lastAutoFitNonce = 3
        )

        assertNotNull(restore.viewport)
        assertEquals("", restore.nextSavedViewportEncoded)
        assertEquals(7, restore.nextLastAutoFitNonce)
    }

    @Test
    fun `stale auto fit does not overwrite a restored viewport`() {
        val restoredViewport = MainMapViewportState(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 14.5
        )

        assertEquals(
            false,
            shouldApplyMainMapAutoFit(
                hasPoints = true,
                autoFitNonce = 7,
                lastAutoFitNonce = 3,
                restoredViewport = restoredViewport
            )
        )
    }

    @Test
    fun `overlay refresh after restore does not reapply consumed auto fit`() {
        val encoded = MainMapViewportState(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 14.5
        ).encode()

        val restore = consumeMainMapViewportRestore(
            savedViewportEncoded = encoded,
            autoFitNonce = 7,
            lastAutoFitNonce = 3
        )
        val afterOverlayRefresh = consumeMainMapViewportRestore(
            savedViewportEncoded = restore.nextSavedViewportEncoded,
            autoFitNonce = 7,
            lastAutoFitNonce = restore.nextLastAutoFitNonce
        )

        assertNull(afterOverlayRefresh.viewport)
        assertEquals(7, afterOverlayRefresh.nextLastAutoFitNonce)
        assertEquals(
            false,
            shouldApplyMainMapAutoFit(
                hasPoints = true,
                autoFitNonce = 7,
                lastAutoFitNonce = afterOverlayRefresh.nextLastAutoFitNonce,
                restoredViewport = afterOverlayRefresh.viewport
            )
        )
    }

    @Test
    fun `recreated map instance still suppresses stale auto fit after restore consumed it`() {
        val encoded = MainMapViewportState(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 14.5
        ).encode()

        val restore = consumeMainMapViewportRestore(
            savedViewportEncoded = encoded,
            autoFitNonce = 7,
            lastAutoFitNonce = 3
        )

        val restoredLastAutoFitNonce = restore.nextLastAutoFitNonce
        val afterRecreatedInstanceOverlayRefresh = consumeMainMapViewportRestore(
            savedViewportEncoded = restore.nextSavedViewportEncoded,
            autoFitNonce = 7,
            lastAutoFitNonce = restoredLastAutoFitNonce
        )

        assertNull(afterRecreatedInstanceOverlayRefresh.viewport)
        assertEquals(7, afterRecreatedInstanceOverlayRefresh.nextLastAutoFitNonce)
        assertEquals(
            false,
            shouldApplyMainMapAutoFit(
                hasPoints = true,
                autoFitNonce = 7,
                lastAutoFitNonce = afterRecreatedInstanceOverlayRefresh.nextLastAutoFitNonce,
                restoredViewport = afterRecreatedInstanceOverlayRefresh.viewport
            )
        )
    }

    @Test
    fun `explicit fresh refit can clear stale restore state and allow auto fit`() {
        val afterExplicitRefit = consumeMainMapViewportRestore(
            savedViewportEncoded = "",
            autoFitNonce = 8,
            lastAutoFitNonce = 7
        )

        assertNull(afterExplicitRefit.viewport)
        assertEquals(7, afterExplicitRefit.nextLastAutoFitNonce)
        assertEquals(
            true,
            shouldApplyMainMapAutoFit(
                hasPoints = true,
                autoFitNonce = 8,
                lastAutoFitNonce = afterExplicitRefit.nextLastAutoFitNonce,
                restoredViewport = afterExplicitRefit.viewport
            )
        )
    }

    @Test
    fun `malformed encoded viewport clears without consuming auto fit`() {
        val restore = consumeMainMapViewportRestore(
            savedViewportEncoded = "nope",
            autoFitNonce = 5,
            lastAutoFitNonce = 2
        )

        assertNull(restore.viewport)
        assertEquals("", restore.nextSavedViewportEncoded)
        assertEquals(2, restore.nextLastAutoFitNonce)
    }

    @Test
    fun `main map restore waits for non zero size`() {
        assertEquals(false, hasUsableMainMapSize(width = 0, height = 480))
        assertEquals(false, hasUsableMainMapSize(width = 640, height = 0))
        assertEquals(false, hasUsableMainMapSize(width = 0, height = 0))
        assertEquals(true, hasUsableMainMapSize(width = 640, height = 480))
    }
}
