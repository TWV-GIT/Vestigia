package be.wolf.metalfinds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainMapSatelliteSessionPolicyTest {

    @Test
    fun `same viewport keeps satellite overlay`() {
        val initial = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 15.0
        )
        val current = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 15.0
        )

        assertFalse(MainMapSatelliteSessionPolicy.shouldClearOverlay(initial, current))
    }

    @Test
    fun `panning keeps satellite overlay`() {
        val initial = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 15.0
        )
        val current = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.10002,
            centerLongitude = 4.2,
            zoom = 15.0
        )

        assertFalse(MainMapSatelliteSessionPolicy.shouldClearOverlay(initial, current))
    }

    @Test
    fun `zooming clears satellite overlay`() {
        val initial = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 15.0
        )
        val current = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 15.5
        )

        assertTrue(MainMapSatelliteSessionPolicy.shouldClearOverlay(initial, current))
    }

    @Test
    fun `zoom change consumes one shot satellite request`() {
        val initial = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 15.0
        )
        val current = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.10002,
            centerLongitude = 4.2,
            zoom = 15.5
        )

        assertEquals(
            0,
            MainMapSatelliteSessionPolicy.consumeOneShotRequestAfterViewportChange(
                requestNonce = 1,
                initialViewport = initial,
                currentViewport = current
            )
        )
    }

    @Test
    fun `same viewport keeps one shot satellite request active`() {
        val initial = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 15.0
        )
        val current = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 15.0
        )

        assertEquals(
            1,
            MainMapSatelliteSessionPolicy.consumeOneShotRequestAfterViewportChange(
                requestNonce = 1,
                initialViewport = initial,
                currentViewport = current
            )
        )
    }

    @Test
    fun `zoom cleanup stays deferred then clears satellite state once`() {
        val postedCallbacks = mutableListOf<Runnable>()
        var requestNonce = 1
        var overlayActive = true
        var viewportSnapshotActive = true
        var mapListenerActive = true
        var cleanupScheduled = false
        var clearOverlayCalls = 0
        var requestNonceClears = 0
        var overlayClears = 0
        var viewportSnapshotClears = 0
        var mapListenerClears = 0

        deferSatelliteOverlayCleanup(
            isCleanupScheduled = { cleanupScheduled },
            cleanupGeneration = 1,
            currentCleanupGeneration = { 1 },
            postCleanup = { postedCallbacks += it },
            clearOverlay = {
                clearOverlayCalls += 1
                overlayActive = false
            },
            onSatelliteCleanupScheduledChange = { cleanupScheduled = it },
            onSatelliteRequestNonceChange = {
                requestNonce = it
                if (it == 0) requestNonceClears += 1
            },
            onSatelliteOverlayChange = {
                overlayActive = it != null
                if (it == null) overlayClears += 1
            },
            onSatelliteViewportSnapshotChange = {
                viewportSnapshotActive = it != null
                if (it == null) viewportSnapshotClears += 1
            },
            onSatelliteMapListenerChange = {
                mapListenerActive = it != null
                if (it == null) mapListenerClears += 1
            }
        )

        assertEquals(1, postedCallbacks.size)
        assertEquals(1, requestNonce)
        assertTrue(overlayActive)
        assertTrue(viewportSnapshotActive)
        assertTrue(mapListenerActive)
        assertTrue(cleanupScheduled)
        assertEquals(0, clearOverlayCalls)
        assertEquals(0, requestNonceClears)
        assertEquals(0, overlayClears)
        assertEquals(0, viewportSnapshotClears)
        assertEquals(0, mapListenerClears)

        postedCallbacks.single().run()

        assertEquals(0, requestNonce)
        assertFalse(overlayActive)
        assertFalse(viewportSnapshotActive)
        assertFalse(mapListenerActive)
        assertFalse(cleanupScheduled)
        assertEquals(1, clearOverlayCalls)
        assertEquals(1, requestNonceClears)
        assertEquals(1, overlayClears)
        assertEquals(1, viewportSnapshotClears)
        assertEquals(1, mapListenerClears)
    }

    @Test
    fun `zoom callbacks do not schedule cleanup while auto clear is disabled`() {
        val initial = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 15.0
        )
        val zoomed = MainMapSatelliteViewportSnapshot(
            centerLatitude = 50.1,
            centerLongitude = 4.2,
            zoom = 15.5
        )
        val postedCallbacks = mutableListOf<Runnable>()
        var cleanupScheduled = false
        var requestNonce = 1
        var clearOverlayCalls = 0
        var overlayClears = 0
        var viewportSnapshotClears = 0
        var mapListenerClears = 0

        val deferCleanup = {
            deferSatelliteOverlayCleanup(
                isCleanupScheduled = { cleanupScheduled },
                cleanupGeneration = 1,
                currentCleanupGeneration = { 1 },
                postCleanup = { postedCallbacks += it },
                clearOverlay = { clearOverlayCalls += 1 },
                onSatelliteCleanupScheduledChange = { cleanupScheduled = it },
                onSatelliteRequestNonceChange = { requestNonce = it },
                onSatelliteOverlayChange = { if (it == null) overlayClears += 1 },
                onSatelliteViewportSnapshotChange = { if (it == null) viewportSnapshotClears += 1 },
                onSatelliteMapListenerChange = { if (it == null) mapListenerClears += 1 }
            )
        }

        handleSatelliteOverlayZoomChange(
            currentViewport = zoomed,
            initialViewportSnapshot = initial,
            satelliteRequestNonce = 1,
            isCleanupScheduled = { cleanupScheduled },
            deferCleanup = deferCleanup
        )
        handleSatelliteOverlayZoomChange(
            currentViewport = zoomed,
            initialViewportSnapshot = initial,
            satelliteRequestNonce = 1,
            isCleanupScheduled = { cleanupScheduled },
            deferCleanup = deferCleanup
        )

        assertFalse(cleanupScheduled)
        assertEquals(0, postedCallbacks.size)
        assertEquals(1, requestNonce)
        assertEquals(0, clearOverlayCalls)
        assertEquals(0, overlayClears)
        assertEquals(0, viewportSnapshotClears)
        assertEquals(0, mapListenerClears)
    }

    @Test
    fun `stale deferred cleanup does not clear rebuilt overlay state`() {
        val postedCallbacks = mutableListOf<Runnable>()
        var cleanupScheduled = false
        var cleanupGeneration = 1
        var requestNonce = 1
        var overlayActive = true
        var viewportSnapshotActive = true
        var mapListenerActive = true
        var clearOverlayCalls = 0
        var overlayClears = 0
        var viewportSnapshotClears = 0
        var mapListenerClears = 0

        deferSatelliteOverlayCleanup(
            isCleanupScheduled = { cleanupScheduled },
            cleanupGeneration = cleanupGeneration,
            currentCleanupGeneration = { cleanupGeneration },
            postCleanup = { postedCallbacks += it },
            clearOverlay = {
                clearOverlayCalls += 1
                overlayActive = false
            },
            onSatelliteCleanupScheduledChange = { cleanupScheduled = it },
            onSatelliteRequestNonceChange = { requestNonce = it },
            onSatelliteOverlayChange = {
                overlayActive = it != null
                if (it == null) overlayClears += 1
            },
            onSatelliteViewportSnapshotChange = {
                viewportSnapshotActive = it != null
                if (it == null) viewportSnapshotClears += 1
            },
            onSatelliteMapListenerChange = {
                mapListenerActive = it != null
                if (it == null) mapListenerClears += 1
            }
        )

        cleanupScheduled = false
        cleanupGeneration = 2
        requestNonce = 2
        overlayActive = true
        viewportSnapshotActive = true
        mapListenerActive = true

        postedCallbacks.single().run()

        assertEquals(2, requestNonce)
        assertTrue(overlayActive)
        assertTrue(viewportSnapshotActive)
        assertTrue(mapListenerActive)
        assertEquals(0, clearOverlayCalls)
        assertEquals(0, overlayClears)
        assertEquals(0, viewportSnapshotClears)
        assertEquals(0, mapListenerClears)
    }
}
