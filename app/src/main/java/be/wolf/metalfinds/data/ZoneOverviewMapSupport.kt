package be.wolf.metalfinds.data

data class NormalizedPoint(
    val x: Float,
    val y: Float
)

object ZoneOverviewMapSupport {
    fun centroids(zones: List<ZoneEntity>): List<ZonePoint> {
        return zones.mapNotNull { zone ->
            val points = ZonePolygon.fromJson(zone.polygonJson)
            if (points.isEmpty()) return@mapNotNull null
            ZonePoint(
                latitude = points.map { it.latitude }.average(),
                longitude = points.map { it.longitude }.average()
            )
        }
    }

    fun project(points: List<ZonePoint>): List<NormalizedPoint> {
        if (points.isEmpty()) return emptyList()
        val minLat = points.minOf { it.latitude }
        val maxLat = points.maxOf { it.latitude }
        val minLng = points.minOf { it.longitude }
        val maxLng = points.maxOf { it.longitude }

        val latSpan = (maxLat - minLat).coerceAtLeast(0.0001)
        val lngSpan = (maxLng - minLng).coerceAtLeast(0.0001)

        return points.map { point ->
            val x = ((point.longitude - minLng) / lngSpan).toFloat().coerceIn(0f, 1f)
            val y = ((maxLat - point.latitude) / latSpan).toFloat().coerceIn(0f, 1f)
            NormalizedPoint(x = x, y = y)
        }
    }
}
