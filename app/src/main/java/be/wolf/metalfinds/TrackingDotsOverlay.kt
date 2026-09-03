package be.wolf.metalfinds

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Point
import android.view.MotionEvent
import be.wolf.metalfinds.data.TrackingLogEntity
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay

/**
 * Draws every tracking sample of a zone as one overlay.
 *
 * Previously each sample became its own [org.osmdroid.views.overlay.Marker] with its own
 * freshly allocated drawable, so a long tracking history put tens of thousands of overlays
 * into the map's overlay list — all of them walked on every single frame. This draws the
 * same dots in a single [Canvas.drawPoints] call, skips anything off screen with a plain
 * bounding-box test before doing any projection work, and reuses its coordinate buffer
 * between frames.
 */
internal class TrackingDotsOverlay(
    private val positions: List<GeoPoint>,
    color: Int,
    private val radiusPx: Float,
    private val onTap: () -> Unit
) : Overlay() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = radiusPx * 2f
    }

    /** Reused across frames; drawPoints takes a flat [x0, y0, x1, y1, ...] buffer. */
    private var screenCoordinates = FloatArray(0)
    private val reusablePoint = Point()

    override fun draw(canvas: Canvas?, mapView: MapView?, shadow: Boolean) {
        if (shadow || canvas == null || mapView == null || positions.isEmpty()) return
        val projection = mapView.projection ?: return
        val bounds = runCatching { mapView.boundingBox }.getOrNull() ?: return

        if (screenCoordinates.size < positions.size * 2) {
            screenCoordinates = FloatArray(positions.size * 2)
        }

        // Degrees of slack so dots whose centre is just off screen still draw their edge.
        val latitudeSlack = bounds.latitudeSpan * DRAW_MARGIN_FRACTION
        val longitudeSlack = bounds.longitudeSpan * DRAW_MARGIN_FRACTION
        val minLatitude = bounds.latSouth - latitudeSlack
        val maxLatitude = bounds.latNorth + latitudeSlack
        val minLongitude = bounds.lonWest - longitudeSlack
        val maxLongitude = bounds.lonEast + longitudeSlack

        var floatCount = 0
        positions.forEach { position ->
            if (position.latitude < minLatitude || position.latitude > maxLatitude) return@forEach
            if (position.longitude < minLongitude || position.longitude > maxLongitude) return@forEach
            projection.toPixels(position, reusablePoint)
            screenCoordinates[floatCount] = reusablePoint.x.toFloat()
            screenCoordinates[floatCount + 1] = reusablePoint.y.toFloat()
            floatCount += 2
        }

        if (floatCount > 0) {
            canvas.drawPoints(screenCoordinates, 0, floatCount, paint)
        }
    }

    override fun onSingleTapConfirmed(event: MotionEvent?, mapView: MapView?): Boolean {
        if (event == null || mapView == null || positions.isEmpty()) return false
        val projection = mapView.projection ?: return false
        val touchRadius = radiusPx.coerceAtLeast(MIN_TOUCH_RADIUS_PX)
        val touchRadiusSquared = touchRadius * touchRadius

        positions.forEach { position ->
            projection.toPixels(position, reusablePoint)
            val deltaX = reusablePoint.x - event.x
            val deltaY = reusablePoint.y - event.y
            if (deltaX * deltaX + deltaY * deltaY <= touchRadiusSquared) {
                onTap()
                return true
            }
        }
        return false
    }

    private companion object {
        const val DRAW_MARGIN_FRACTION = 0.05
        const val MIN_TOUCH_RADIUS_PX = 24f
    }
}

/** Flattens ordered track segments into the positions the dot overlay draws. */
internal fun trackingDotPositions(segments: List<List<TrackingLogEntity>>): List<GeoPoint> =
    segments.flatten().map { GeoPoint(it.latitude, it.longitude) }
