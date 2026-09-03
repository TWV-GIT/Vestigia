package be.wolf.metalfinds.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Memoises the heatmap tiles derived from raw tracking logs.
 *
 * The tile *count* is bounded by zone area divided by tile size, but deriving those tiles is
 * not: [TrackingPolicy.buildHeatmapTiles] projects every GPS sample, re-sorts them into
 * segments and rasterises every consecutive pair across the tile grid. After a hundred hours
 * of tracking that is tens of thousands of segment rasterisations to produce a few hundred
 * tiles, and it used to run inside the map overlay rebuild on the main thread, from scratch,
 * every time.
 *
 * The inputs only change when logs are added or removed, or when the tile size or zone shape
 * changes, so the result is cached against exactly those things.
 */
internal object TrackingHeatmapCache {
    /** Enough for the zones a user realistically has on screen, across a couple of tile sizes. */
    private const val MAX_ENTRIES = 24

    private val cache = object : LinkedHashMap<String, List<TrackingPolicy.HeatmapTile>>(
        /* initialCapacity = */ 16,
        /* loadFactor = */ 0.75f,
        /* accessOrder = */ true
    ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, List<TrackingPolicy.HeatmapTile>>?
        ): Boolean = size > MAX_ENTRIES
    }

    internal fun cacheKey(
        zoneId: String,
        tileSizeMeters: Int,
        logsFingerprint: String,
        polygonFingerprint: String
    ): String = "$zoneId|$tileSizeMeters|$logsFingerprint|$polygonFingerprint"

    /** Cheap identity for a zone outline, so a reshaped zone re-clips its tiles. */
    internal fun polygonFingerprint(polygon: List<ZonePoint>): String {
        if (polygon.isEmpty()) return "0"
        var hash = 1_125_899_906_842_597L
        polygon.forEach { point ->
            hash = hash * 31 + point.latitude.toRawBits()
            hash = hash * 31 + point.longitude.toRawBits()
        }
        return "${polygon.size}:${hash.toULong().toString(16)}"
    }

    /**
     * Returns the tiles for a zone, computing them on [Dispatchers.Default] only when this
     * exact combination of logs, tile size and zone outline has not been seen before.
     */
    suspend fun tilesFor(
        zoneId: String,
        logs: List<TrackingLogEntity>,
        tileSizeMeters: Int,
        zonePolygon: List<ZonePoint>
    ): List<TrackingPolicy.HeatmapTile> {
        if (logs.isEmpty()) return emptyList()
        val key = cacheKey(
            zoneId = zoneId,
            tileSizeMeters = tileSizeMeters,
            logsFingerprint = TrackingPolicy.fingerprint(logs),
            polygonFingerprint = polygonFingerprint(zonePolygon)
        )
        synchronized(cache) { cache[key] }?.let { return it }

        val tiles = withContext(Dispatchers.Default) {
            TrackingPolicy.buildHeatmapTiles(
                zoneId = zoneId,
                logs = logs,
                tileSizeMeters = tileSizeMeters,
                zonePolygon = zonePolygon
            )
        }
        synchronized(cache) { cache[key] = tiles }
        return tiles
    }

    fun clear() {
        synchronized(cache) { cache.clear() }
    }

    internal fun size(): Int = synchronized(cache) { cache.size }
}
