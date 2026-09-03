package be.wolf.metalfinds.data.export

import be.wolf.metalfinds.data.FindEntity
import be.wolf.metalfinds.data.FindImageEntity
import be.wolf.metalfinds.data.ZoneCoordinateSystem
import be.wolf.metalfinds.data.ZoneEntity
import kotlinx.serialization.Serializable

enum class ExportFormat { PDF, ZIP, KML, KMZ }

enum class ExportDelivery { SAVE, SHARE }

data class ExportProgress(
    val phase: String,
    val completedSteps: Int? = null,
    val totalSteps: Int? = null
) {
    val fraction: Float?
        get() = if (completedSteps != null && totalSteps != null && totalSteps > 0) {
            (completedSteps.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
}

data class ExportOptions(
    val includeAlreadyExported: Boolean,
    val markExportedAfterSuccess: Boolean,
    val coordinateSystem: ZoneCoordinateSystem = ZoneCoordinateSystem.default
)

data class ExportFindBundle(
    val zones: List<ZoneExportBundle>,
    val unzonedFinds: List<FindExportBundle>,
    val allFinds: List<FindExportBundle>,
    val warnings: List<String>
)

data class ZoneExportBundle(
    val zone: ZoneEntity,
    val finds: List<FindExportBundle>
)

data class FindExportBundle(
    val pinNumber: Int,
    val find: FindEntity,
    val images: List<FindImageEntity>
)

@Serializable
data class ZipManifest(
    val schemaVersion: String,
    val generatedAtEpochMs: Long,
    val exportIdentity: ManifestExportIdentity,
    val options: ManifestOptions,
    val summary: ManifestSummary,
    val warnings: List<String>,
    val overview: ManifestOverview?,
    val zones: List<ManifestZone>,
    val unzonedFinds: List<ManifestFind>
)

@Serializable
data class ManifestExportIdentity(
    val appName: String,
    val artifactLabel: String,
    val coordinateSystem: ManifestCoordinateSystem
)

@Serializable
data class ManifestCoordinateSystem(
    val storageValue: String,
    val displayName: String,
    val xLabel: String,
    val yLabel: String
)

@Serializable
data class ManifestOptions(
    val includeAlreadyExported: Boolean,
    val markExportedAfterSuccess: Boolean
)

@Serializable
data class ManifestSummary(
    val totalZones: Int,
    val totalFinds: Int,
    val totalImages: Int
)

@Serializable
data class ManifestZone(
    val id: String,
    val name: String,
    val description: String,
    val group: String,
    val tags: List<String>,
    val mapImagePath: String?,
    val mapCalibration: ManifestRasterCalibration? = null,
    val polygon: List<ManifestCoordinate>,
    val displayPolygon: List<ManifestDisplayCoordinate>,
    val bounds: ManifestBounds?,
    val surfaceAreaSquareMeters: Double,
    val osm: ManifestOsmBundle?,
    val finds: List<ManifestFind>
)

@Serializable
data class ManifestFind(
    val pinNumber: Int,
    val id: String,
    val status: String,
    val foundAt: Long,
    val acquiredAt: Long?,
    val latitude: Double?,
    val longitude: Double?,
    val displayCoordinate: ManifestDisplayCoordinate?,
    val group: String,
    val tags: List<String>,
    val notes: String,
    val images: List<ManifestImageRef>
)

@Serializable
data class ManifestImageRef(
    val path: String,
    val sourceUri: String
)

@Serializable
data class ManifestCoordinate(val lat: Double, val lng: Double)

@Serializable
data class ManifestDisplayCoordinate(
    val xLabel: String,
    val yLabel: String,
    val x: String,
    val y: String
)

@Serializable
data class ManifestBounds(
    val minLat: Double,
    val maxLat: Double,
    val minLng: Double,
    val maxLng: Double
)

@Serializable
data class ManifestOverview(
    val bounds: ManifestBounds?,
    val mapImagePath: String?,
    val mapCalibration: ManifestRasterCalibration? = null,
    val areaCenters: List<ManifestAreaCenter>
)

@Serializable
data class ManifestRasterCalibration(
    val zoom: Int,
    val topLeftWorldX: Double,
    val topLeftWorldY: Double,
    val width: Int,
    val height: Int
)

@Serializable
data class ManifestAreaCenter(
    val zoneId: String,
    val name: String,
    val lat: Double,
    val lng: Double
)

@Serializable
data class ManifestOsmBundle(
    val bounds: ManifestBounds,
    val source: String,
    val fetchedAtEpochMs: Long,
    val roads: List<ManifestOsmPolyline>,
    val waterways: List<ManifestOsmPolyline>,
    val landuse: List<ManifestOsmPolygon>,
    val buildings: List<ManifestOsmPolygon>,
    val placeLabels: List<ManifestOsmLabel>
)

@Serializable
data class ManifestOsmPolyline(
    val name: String?,
    val category: String,
    val points: List<ManifestCoordinate>
)

@Serializable
data class ManifestOsmPolygon(
    val name: String?,
    val category: String,
    val points: List<ManifestCoordinate>
)

@Serializable
data class ManifestOsmLabel(
    val name: String,
    val category: String,
    val coordinate: ManifestCoordinate
)
