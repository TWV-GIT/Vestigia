package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapMarkerRenderPolicyTest {

    private fun viewport(
        minLatitude: Double = 51.0,
        maxLatitude: Double = 51.1,
        minLongitude: Double = 4.0,
        maxLongitude: Double = 4.1,
        zoom: Double = 16.0
    ) = MarkerViewport(minLatitude, maxLatitude, minLongitude, maxLongitude, zoom)

    private fun points(count: Int, latitude: Double = 51.05, longitude: Double = 4.05) =
        (0 until count).map { MarkerPoint("f%04d".format(it), latitude, longitude) }

    @Test
    fun `culls points outside the expanded viewport`() {
        val inside = MarkerPoint("inside", 51.05, 4.05)
        val justOutside = MarkerPoint("margin", 51.12, 4.05) // within the 50% margin
        val farAway = MarkerPoint("far", 52.0, 5.0)

        val kept = MapMarkerRenderPolicy.cull(listOf(inside, justOutside, farAway), viewport())

        assertEquals(listOf("inside", "margin"), kept.map { it.id })
    }

    @Test
    fun `keeps every point when there is no viewport yet`() {
        val all = points(5)
        assertEquals(all, MapMarkerRenderPolicy.cull(all, viewport = null))
    }

    @Test
    fun `keeps every point when the viewport is degenerate`() {
        val all = points(5)
        val degenerate = viewport(minLatitude = 51.0, maxLatitude = 51.0)
        assertTrue(degenerate.isDegenerate)
        assertEquals(all, MapMarkerRenderPolicy.cull(all, degenerate))
    }

    @Test
    fun `reports how many finds were culled`() {
        val visible = MarkerPoint("visible", 51.05, 4.05)
        val hidden = (0 until 4).map { MarkerPoint("hidden$it", 40.0, 0.0) }

        val plan = MapMarkerRenderPolicy.plan(
            points = listOf(visible) + hidden,
            viewport = viewport(),
            imageMarkersEnabled = false
        )

        assertEquals(4, plan.culledCount)
        assertEquals(listOf("visible"), plan.pinIds)
    }

    @Test
    fun `draws pins individually below the cluster threshold`() {
        val plan = MapMarkerRenderPolicy.plan(
            points = points(10),
            viewport = viewport(),
            imageMarkersEnabled = false
        )

        assertEquals(10, plan.pinIds.size)
        assertTrue(plan.clusters.isEmpty())
    }

    @Test
    fun `merges co-located finds into clusters past the threshold`() {
        val plan = MapMarkerRenderPolicy.plan(
            points = points(400),
            viewport = viewport(),
            imageMarkersEnabled = false
        )

        assertEquals(1, plan.clusters.size)
        assertEquals(400, plan.clusters.single().size)
        assertTrue(plan.pinIds.isEmpty())
        assertTrue(plan.renderedMarkerCount < 400)
    }

    @Test
    fun `spread out finds stay individual even past the threshold`() {
        // A 19x19 lattice at twice the grid pitch, so no cell ever holds two.
        val spread = (0 until 361).map {
            MarkerPoint("f%03d".format(it), 50.96 + (it / 19) * 0.01, 3.96 + (it % 19) * 0.01)
        }

        val plan = MapMarkerRenderPolicy.plan(
            points = spread,
            viewport = viewport(),
            imageMarkersEnabled = false
        )

        assertTrue(plan.clusters.isEmpty())
        assertEquals(361, plan.pinIds.size)
    }

    @Test
    fun `every clustered find is excluded from the individual markers`() {
        val plan = MapMarkerRenderPolicy.plan(
            points = points(400),
            viewport = viewport(),
            imageMarkersEnabled = true
        )

        val clustered = plan.clusters.flatMap { it.memberIds }.toSet()
        assertTrue(plan.pinIds.none { it in clustered })
        assertTrue(plan.imageIds.none { it in clustered })
    }

    @Test
    fun `shows image markers when zoomed out over the whole collection`() {
        // The map opens at zoom 12 and auto-fit lands lower still for spread out finds,
        // which is exactly when the user wants to see photos.
        val plan = MapMarkerRenderPolicy.plan(
            points = points(10),
            viewport = viewport(zoom = 11.0),
            imageMarkersEnabled = true
        )

        assertEquals(10, plan.imageIds.size)
        assertTrue(plan.pinIds.isEmpty())
    }

    @Test
    fun `shows image markers when zoomed in`() {
        val plan = MapMarkerRenderPolicy.plan(
            points = points(10),
            viewport = viewport(zoom = 18.0),
            imageMarkersEnabled = true
        )

        assertEquals(10, plan.imageIds.size)
        assertTrue(plan.pinIds.isEmpty())
    }

    @Test
    fun `does not replan while panning inside the covered region`() {
        val planned = viewport()
        // A tenth of a screen of movement, well inside the margin.
        val nudged = viewport(minLatitude = 51.01, maxLatitude = 51.11)

        assertFalse(MapMarkerRenderPolicy.shouldReplan(planned, nudged))
    }

    @Test
    fun `replans once the map leaves the covered region`() {
        val planned = viewport()
        val movedAway = viewport(minLatitude = 51.2, maxLatitude = 51.3)

        assertTrue(MapMarkerRenderPolicy.shouldReplan(planned, movedAway))
    }

    @Test
    fun `replans when the zoom changes enough to alter clustering`() {
        val planned = viewport(zoom = 14.0)

        assertFalse(MapMarkerRenderPolicy.shouldReplan(planned, viewport(zoom = 14.2)))
        assertTrue(MapMarkerRenderPolicy.shouldReplan(planned, viewport(zoom = 14.6)))
        assertTrue(MapMarkerRenderPolicy.shouldReplan(planned, viewport(zoom = 13.4)))
    }

    @Test
    fun `replans for the first usable viewport`() {
        assertTrue(MapMarkerRenderPolicy.shouldReplan(planViewport = null, current = viewport()))
    }

    @Test
    fun `keeps the existing plan when the map has no usable viewport`() {
        assertFalse(MapMarkerRenderPolicy.shouldReplan(viewport(), current = null))
        assertFalse(
            MapMarkerRenderPolicy.shouldReplan(
                viewport(),
                current = viewport(minLatitude = 51.0, maxLatitude = 51.0)
            )
        )
    }

    @Test
    fun `never plans image markers when image mode is off`() {
        val plan = MapMarkerRenderPolicy.plan(
            points = points(10),
            viewport = viewport(),
            imageMarkersEnabled = false
        )

        assertTrue(plan.imageIds.isEmpty())
    }

    @Test
    fun `caps the number of image markers and pins the remainder`() {
        val spread = (0 until 60).map {
            MarkerPoint("f%03d".format(it), 51.0 + it * 0.001, 4.0 + it * 0.001)
        }

        val plan = MapMarkerRenderPolicy.plan(
            points = spread,
            viewport = viewport(minLatitude = 51.0, maxLatitude = 51.2, minLongitude = 4.0, maxLongitude = 4.2),
            imageMarkersEnabled = true,
            maxImageMarkers = 10
        )

        assertEquals(10, plan.imageIds.size)
        assertEquals(50, plan.pinIds.size)
        assertTrue(plan.imageIds.none { it in plan.pinIds })
    }

    @Test
    fun `image markers nearest the viewport centre win the cap`() {
        val near = MarkerPoint("near", 51.05, 4.05)
        val far = MarkerPoint("far", 51.099, 4.099)

        val selected = MapMarkerRenderPolicy.selectImageMarkers(
            points = listOf(far, near),
            viewport = viewport(),
            maxImageMarkers = 1
        )

        assertEquals(listOf("near"), selected.map { it.id })
    }

    @Test
    fun `image marker selection is deterministic for equidistant finds`() {
        val a = MarkerPoint("aaa", 51.05, 4.05)
        val b = MarkerPoint("bbb", 51.05, 4.05)

        val first = MapMarkerRenderPolicy.selectImageMarkers(listOf(a, b), viewport(), maxImageMarkers = 1)
        val second = MapMarkerRenderPolicy.selectImageMarkers(listOf(b, a), viewport(), maxImageMarkers = 1)

        assertEquals(first.map { it.id }, second.map { it.id })
        assertEquals(listOf("aaa"), first.map { it.id })
    }

    @Test
    fun `clustering is independent of input order`() {
        val spread = (0 until 400).map {
            MarkerPoint("f%03d".format(it), 51.0 + (it % 7) * 0.002, 4.0 + (it % 5) * 0.002)
        }

        val forward = MapMarkerRenderPolicy.plan(spread, viewport(), imageMarkersEnabled = false)
        val reversed = MapMarkerRenderPolicy.plan(spread.reversed(), viewport(), imageMarkersEnabled = false)

        assertEquals(forward.signature(), reversed.signature())
    }

    @Test
    fun `signature changes when the drawn markers change`() {
        val base = MapMarkerRenderPolicy.plan(points(5), viewport(), imageMarkersEnabled = false)
        val withImages = MapMarkerRenderPolicy.plan(points(5), viewport(), imageMarkersEnabled = true)

        assertFalse(base.signature() == withImages.signature())
    }

    @Test
    fun `signature is stable when a pan does not change what is drawn`() {
        val all = points(5)
        val first = MapMarkerRenderPolicy.plan(all, viewport(), imageMarkersEnabled = false)
        val nudged = MapMarkerRenderPolicy.plan(
            all,
            viewport(minLatitude = 51.001, maxLatitude = 51.101),
            imageMarkersEnabled = false
        )

        assertEquals(first.signature(), nudged.signature())
    }

    @Test
    fun `handles an empty find list`() {
        val plan = MapMarkerRenderPolicy.plan(emptyList(), viewport(), imageMarkersEnabled = true)

        assertEquals(0, plan.renderedMarkerCount)
        assertEquals(0, plan.culledCount)
    }
}
