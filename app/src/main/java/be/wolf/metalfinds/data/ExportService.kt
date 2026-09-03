package be.wolf.metalfinds.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class FindExport(
    val id: String,
    val photoUri: String?,
    val latitude: Double?,
    val longitude: Double?,
    val gpsAccuracyMeters: Float?,
    val foundAt: Long,
    val tags: List<String>,
    val notes: String,
    val status: String,
    val groupName: String,
    val acquiredAt: Long?,
    val ready: Boolean,
    val readinessReasons: List<String>,
    val zonePolygonDraft: String?,
    val zonePolygonDraftJson: String?
)

object ExportService {
    fun toPayload(find: FindEntity): FindExport {
        val readiness = ReadinessPolicy.evaluate(find)
        return FindExport(
            id = find.id,
            photoUri = find.photoUri,
            latitude = find.latitude,
            longitude = find.longitude,
            gpsAccuracyMeters = find.gpsAccuracyMeters,
            foundAt = find.foundAt,
            tags = find.tagsCsv.split(',').map { it.trim() }.filter { it.isNotBlank() },
            notes = find.notes,
            status = find.status,
            groupName = find.groupName,
            acquiredAt = find.acquiredAt,
            ready = readiness.isReady,
            readinessReasons = readiness.reasons.map { it.wireValue },
            zonePolygonDraft = find.zonePolygonDraft,
            zonePolygonDraftJson = find.zonePolygonDraftJson
        )
    }

    fun export(context: Context, find: FindEntity): File {
        val payload = toPayload(find)
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val out = File(dir, "find-${find.id}.json")
        out.writeText(Json { prettyPrint = true }.encodeToString(payload))
        return out
    }
}
