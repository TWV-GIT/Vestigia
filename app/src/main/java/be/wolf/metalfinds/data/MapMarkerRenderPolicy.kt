package be.wolf.metalfinds.data

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min

/** A find reduced to what marker planning needs. */
internal data class MarkerPoint(
    val id: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Geographic bounds of what the map is currently showing, plus the zoom level.
 *
 * Viewports that cross the antimeridian (maxLongitude < minLongitude) are treated as
 * "everything is visible" rather than being split; the app's data is European, so the
 * extra complexity would never pay for itself.
 */
internal data class MarkerViewport(
    val minLatitude: Double,
    val maxLatitude: Double,
    val minLongitude: Double,
    val maxLongitude: Double,
    val zoom: Double
) {
    val latitudeSpan: Double get() = maxLatitude - minLatitude
    val longitudeSpan: Double get() = maxLongitude - minLongitude
    val centerLatitude: Double get() = (minLatitude + maxLatitude) / 2.0
    val centerLongitude: Double get() = (minLongitude + maxLongitude) / 2.0

    /** True when the bounds are unusable and culling must be skipped. */
    val isDegenerate: Boolean
        get() = !minLatitude.isFinite() || !maxLatitude.isFinite() ||
            !minLongitude.isFinite() || !maxLongitude.isFinite() ||
            latitudeSpan <= 0.0 || longitudeSpan <= 0.0

    fun expandedBy(fraction: Double): MarkerViewport {
        if (isDegenerate || fraction <= 0.0) return this
        val latitudeMargin = latitudeSpan * fraction
        val longitudeMargin = longitudeSpan * fraction
        return copy(
            minLatitude = minLatitude - latitudeMargin,
            maxLatitude = maxLatitude + latitudeMargin,
            minLongitude = minLongitude - longitudeMargin,
            maxLongitude = maxLongitude + longitudeMargin
        )
    }

    fun contains(latitude: Double, longitude: Double): Boolean =
        latitude in minLatitude..maxLatitude && longitude in minLongitude..maxLongitude
}

/** Two or more finds collapsed into a single tappable marker. */
internal data class MarkerCluster(
    val latitude: Double,
    val longitude: Double,
    val memberIds: List<String>
) {
    val size: Int get() = memberIds.size
}

/**
 * What the map should actually draw for the current viewport.
 *
 * [pinIds] and [imageIds] are disjoint subsets of the finds that survived culling and did
 * not end up inside a cluster.
 */
internal data class MapMarkerPlan(
    val pinIds: List<String>,
    val imageIds: List<String>,
    val clusters: List<MarkerCluster>,
    val culledCount: Int
) {
    val renderedMarkerCount: Int get() = pinIds.size + imageIds.size + clusters.size

    /**
     * Stable identity of the plan, so the map can skip rebuilding overlays when a pan or
     * zoom did not actually change what is drawn. Sorted, so the signature depends on which
     * markers are drawn rather than on the order they happen to arrive in.
     */
    fun signature(): String = buildString {
        append("p[").append(pinIds.sorted().joinToString(",")).append("]")
        append("i[").append(imageIds.sorted().joinToString(",")).append("]")
        append("c[")
        clusters.joinTo(this, separator = ";") { it.memberIds.joinToString(",") }
        append("]")
    }
}

internal object MapMarkerRenderPolicy {
    /**
     * How far beyond the screen markers are still built. The plan stays usable until the
     * map leaves this region, so ordinary panning does not rebuild any overlays.
     */
    const val VIEWPORT_MARGIN_FRACTION = 0.5

    /** Zoom change that invalidates a plan, since clustering depends on scale. */
    const val ZOOM_REPLAN_DELTA = 0.5

    /**
     * Above this many visible finds, nearby ones are merged into clusters. Set high on
     * purpose: clustering exists to stop pathological cases, not to hide photos at the
     * zoom levels where the map is genuinely useful.
     */
    const val CLUSTER_THRESHOLD = 300

    /** Clustering grid resolution across the viewport, in cells per axis. */
    const val CLUSTER_GRID_CELLS = 20

    /** Hard cap on simultaneously decoded photo icons. */
    const val MAX_IMAGE_MARKERS = 250

    fun plan(
        points: List<MarkerPoint>,
        viewport: MarkerViewport?,
        imageMarkersEnabled: Boolean,
        marginFraction: Double = VIEWPORT_MARGIN_FRACTION,
        clusterThreshold: Int = CLUSTER_THRESHOLD,
        maxImageMarkers: Int = MAX_IMAGE_MARKERS
    ): MapMarkerPlan {
        val visible = cull(points, viewport, marginFraction)
        val culledCount = points.size - visible.size

        val clusters: List<MarkerCluster>
        val singles: List<MarkerPoint>
        if (visible.size > clusterThreshold) {
            val grouped = cluster(visible, viewport)
            clusters = grouped.filter { it.size >= 2 }
            val clusteredIds = clusters.flatMapTo(HashSet()) { it.memberIds }
            singles = visible.filter { it.id !in clusteredIds }
        } else {
            clusters = emptyList()
            singles = visible
        }

        if (!imageMarkersEnabled || maxImageMarkers <= 0) {
            return MapMarkerPlan(
                pinIds = singles.map { it.id },
                imageIds = emptyList(),
                clusters = clusters,
                culledCount = culledCount
            )
        }

        val imageIds = selectImageMarkers(singles, viewport, maxImageMarkers)
            .mapTo(LinkedHashSet()) { it.id }
        return MapMarkerPlan(
            pinIds = singles.filter { it.id !in imageIds }.map { it.id },
            imageIds = imageIds.toList(),
            clusters = clusters,
            culledCount = culledCount
        )
    }

    /**
     * Whether a new viewport invalidates the plan built for [planViewport].
     *
     * A plan covers everything within [marginFraction] of the viewport it was built for, so
     * it stays correct until the map either leaves that region or changes scale enough to
     * alter clustering. Without this check every pan rebuilt every overlay on the map.
     */
    fun shouldReplan(
        planViewport: MarkerViewport?,
        current: MarkerViewport?,
        marginFraction: Double = VIEWPORT_MARGIN_FRACTION,
        zoomDelta: Double = ZOOM_REPLAN_DELTA
    ): Boolean {
        if (current == null || current.isDegenerate) return false
        if (planViewport == null || planViewport.isDegenerate) return true
        if (abs(current.zoom - planViewport.zoom) >= zoomDelta) return true
        val covered = planViewport.expandedBy(marginFraction)
        return !covered.contains(current.minLatitude, current.minLongitude) ||
            !covered.contains(current.maxLatitude, current.maxLongitude)
    }

    internal fun cull(
        points: List<MarkerPoint>,
        viewport: MarkerViewport?,
        marginFraction: Double = VIEWPORT_MARGIN_FRACTION
    ): List<MarkerPoint> {
        if (viewport == null || viewport.isDegenerate) return points
        if (viewport.maxLongitude < viewport.minLongitude) return points
        val expanded = viewport.expandedBy(marginFraction)
        return points.filter { expanded.contains(it.latitude, it.longitude) }
    }

    /**
     * Grid clustering over the viewport (or over the bounds of [points] when there is no
     * viewport yet). Cheap, order-independent, and good enough at the zoom levels where
     * individual markers stop being distinguishable anyway.
     */
    internal fun cluster(
        points: List<MarkerPoint>,
        viewport: MarkerViewport?,
        gridCells: Int = CLUSTER_GRID_CELLS
    ): List<MarkerCluster> {
        if (points.isEmpty()) return emptyList()
        val cells = gridCells.coerceAtLeast(1)
        val bounds = viewport?.takeIf { !it.isDegenerate }

        val minLatitude = bounds?.minLatitude ?: points.minOf { it.latitude }
        val maxLatitude = bounds?.maxLatitude ?: points.maxOf { it.latitude }
        val minLongitude = bounds?.minLongitude ?: points.minOf { it.longitude }
        val maxLongitude = bounds?.maxLongitude ?: points.maxOf { it.longitude }

        val latitudeStep = ((maxLatitude - minLatitude) / cells).takeIf { it > 0.0 } ?: Double.MAX_VALUE
        val longitudeStep = ((maxLongitude - minLongitude) / cells).takeIf { it > 0.0 } ?: Double.MAX_VALUE

        val buckets = LinkedHashMap<String, MutableList<MarkerPoint>>()
        points.forEach { point ->
            val row = floor((point.latitude - minLatitude) / latitudeStep).toLong()
            val column = floor((point.longitude - minLongitude) / longitudeStep).toLong()
            buckets.getOrPut("$row/$column") { mutableListOf() }.add(point)
        }

        return buckets.values
            .map { members ->
                MarkerCluster(
                    latitude = members.sumOf { it.latitude } / members.size,
                    longitude = members.sumOf { it.longitude } / members.size,
                    memberIds = members.map { it.id }.sorted()
                )
            }
            .sortedBy { it.memberIds.firstOrNull().orEmpty() }
    }

    /**
     * Picks which finds get a photo icon when there are more candidates than the cap
     * allows: the ones nearest the middle of the screen, where the user is looking.
     */
    internal fun selectImageMarkers(
        points: List<MarkerPoint>,
        viewport: MarkerViewport?,
        maxImageMarkers: Int
    ): List<MarkerPoint> {
        if (points.size <= maxImageMarkers) return points
        if (viewport == null || viewport.isDegenerate) return points.take(maxImageMarkers)

        val centerLatitude = viewport.centerLatitude
        val centerLongitude = viewport.centerLongitude
        // Longitude degrees are shorter than latitude degrees away from the equator.
        val longitudeScale = abs(cos(Math.toRadians(centerLatitude))).coerceAtLeast(1e-6)

        return points
            .sortedWith(
                compareBy(
                    {
                        val deltaLatitude = it.latitude - centerLatitude
                        val deltaLongitude = (it.longitude - centerLongitude) * longitudeScale
                        deltaLatitude * deltaLatitude + deltaLongitude * deltaLongitude
                    },
                    { it.id }
                )
            )
            .take(min(maxImageMarkers, points.size))
    }
}
