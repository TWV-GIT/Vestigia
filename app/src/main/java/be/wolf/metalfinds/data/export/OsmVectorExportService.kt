package be.wolf.metalfinds.data.export

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import kotlin.math.max
import kotlin.math.min

internal object OsmVectorExportService {
    private const val OVERPASS_URL = "https://overpass-api.de/api/interpreter"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 25_000
    private const val MAX_POLYLINES_PER_CLASS = 80
    private const val MAX_POLYGONS_PER_CLASS = 80
    private const val MAX_LABELS = 24

    fun fetch(bounds: ManifestBounds): ManifestOsmBundle? {
        if (!bounds.isUsable()) return null
        val expanded = bounds.expanded()
        val query = buildQuery(expanded)
        val response = post(query) ?: return null
        val parsed = Json { ignoreUnknownKeys = true }.decodeFromString(OverpassResponse.serializer(), response)
        return parsed.toManifest(expanded)
    }

    internal fun buildQuery(bounds: ManifestBounds): String = """
        [out:json][timeout:25];
        (
          way["highway"](${bounds.minLat},${bounds.minLng},${bounds.maxLat},${bounds.maxLng});
          way["waterway"](${bounds.minLat},${bounds.minLng},${bounds.maxLat},${bounds.maxLng});
          way["natural"="water"](${bounds.minLat},${bounds.minLng},${bounds.maxLat},${bounds.maxLng});
          way["landuse"](${bounds.minLat},${bounds.minLng},${bounds.maxLat},${bounds.maxLng});
          way["building"](${bounds.minLat},${bounds.minLng},${bounds.maxLat},${bounds.maxLng});
          node["place"](${bounds.minLat},${bounds.minLng},${bounds.maxLat},${bounds.maxLng});
        );
        out geom;
    """.trimIndent()

    private fun post(query: String): String? {
        val connection = (URL(OVERPASS_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
        }
        return runCatching {
            connection.outputStream.use { output ->
                output.write("data=${urlEncode(query)}".toByteArray(StandardCharsets.UTF_8))
            }
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            stream?.use { input ->
                BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).readText()
            }
        }.getOrNull().also {
            connection.disconnect()
        }
    }

    private fun urlEncode(value: String): String = java.net.URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun ManifestBounds.isUsable(): Boolean =
        listOf(minLat, maxLat, minLng, maxLng).all { it.isFinite() }

    internal fun ManifestBounds.expanded(): ManifestBounds {
        val latPad = max((maxLat - minLat) * 0.35, 0.0025)
        val lngPad = max((maxLng - minLng) * 0.35, 0.0025)
        return ManifestBounds(
            minLat = max(-90.0, minLat - latPad),
            maxLat = min(90.0, maxLat + latPad),
            minLng = max(-180.0, minLng - lngPad),
            maxLng = min(180.0, maxLng + lngPad)
        )
    }

    private fun OverpassResponse.toManifest(bounds: ManifestBounds): ManifestOsmBundle {
        val roads = elements.asSequence()
            .filter { it.type == "way" && it.tags?.highway != null }
            .mapNotNull { it.toPolyline(it.tags?.highway ?: return@mapNotNull null) }
            .take(MAX_POLYLINES_PER_CLASS)
            .toList()
        val waterways = elements.asSequence()
            .filter { it.type == "way" && (it.tags?.waterway != null || it.tags?.natural == "water") }
            .mapNotNull {
                val category = it.tags?.waterway ?: it.tags?.natural ?: return@mapNotNull null
                it.toPolyline(category)
            }
            .take(MAX_POLYLINES_PER_CLASS)
            .toList()
        val landuse = elements.asSequence()
            .filter { it.type == "way" && it.tags?.landuse != null }
            .mapNotNull { it.toPolygon(it.tags?.landuse ?: return@mapNotNull null) }
            .take(MAX_POLYGONS_PER_CLASS)
            .toList()
        val buildings = elements.asSequence()
            .filter { it.type == "way" && it.tags?.building != null }
            .mapNotNull { it.toPolygon(it.tags?.building ?: return@mapNotNull null) }
            .take(MAX_POLYGONS_PER_CLASS)
            .toList()
        val labels = elements.asSequence()
            .filter { it.type == "node" && !it.tags?.name.isNullOrBlank() && it.lat != null && it.lon != null }
            .map {
                ManifestOsmLabel(
                    name = it.tags?.name.orEmpty(),
                    category = it.tags?.place ?: "place",
                    coordinate = ManifestCoordinate(it.lat ?: 0.0, it.lon ?: 0.0)
                )
            }
            .take(MAX_LABELS)
            .toList()
        return ManifestOsmBundle(
            bounds = bounds,
            source = "OpenStreetMap via Overpass API",
            fetchedAtEpochMs = System.currentTimeMillis(),
            roads = roads,
            waterways = waterways,
            landuse = landuse,
            buildings = buildings,
            placeLabels = labels
        )
    }

    private fun OverpassElement.toPolyline(category: String): ManifestOsmPolyline? {
        val points = geometry?.mapNotNull { it.toCoordinate() }.orEmpty()
        if (points.size < 2) return null
        return ManifestOsmPolyline(name = tags?.name, category = category, points = simplify(points))
    }

    private fun OverpassElement.toPolygon(category: String): ManifestOsmPolygon? {
        val points = geometry?.mapNotNull { it.toCoordinate() }.orEmpty()
        if (points.size < 3) return null
        return ManifestOsmPolygon(name = tags?.name, category = category, points = simplify(closeRing(points)))
    }

    internal fun simplify(points: List<ManifestCoordinate>, stride: Int = 2): List<ManifestCoordinate> {
        if (points.size <= 12) return points
        val simplified = points.filterIndexed { index, _ -> index == 0 || index == points.lastIndex || index % stride == 0 }
        return if (simplified.size >= 2) simplified else points
    }

    private fun closeRing(points: List<ManifestCoordinate>): List<ManifestCoordinate> {
        val first = points.firstOrNull() ?: return points
        val last = points.lastOrNull() ?: return points
        return if (first == last) points else points + first
    }
}

@Serializable
private data class OverpassResponse(
    val elements: List<OverpassElement> = emptyList()
)

@Serializable
private data class OverpassElement(
    val type: String,
    val id: Long,
    val lat: Double? = null,
    @SerialName("lon") val lon: Double? = null,
    val geometry: List<OverpassGeometry>? = null,
    val tags: OverpassTags? = null
)

@Serializable
private data class OverpassGeometry(
    val lat: Double,
    @SerialName("lon") val lon: Double
) {
    fun toCoordinate(): ManifestCoordinate = ManifestCoordinate(lat, lon)
}

@Serializable
private data class OverpassTags(
    val name: String? = null,
    val highway: String? = null,
    val waterway: String? = null,
    val natural: String? = null,
    val landuse: String? = null,
    val building: String? = null,
    val place: String? = null
)
