package be.wolf.metalfinds.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "finds")
data class FindEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val updatedAt: Long,
    val photoUri: String?,
    val photoStoragePath: String? = null,
    val latitude: Double?,
    val longitude: Double?,
    val gpsAccuracyMeters: Float?,
    val foundAt: Long,
    val tagsCsv: String,
    val notes: String,
    val status: String = "draft",
    val exportedAt: Long? = null,
    val zonePolygonDraft: String?,
    val zonePolygonDraftJson: String?,
    val groupName: String = "",
    val acquiredAt: Long? = null,
    val zoneName: String = "undefined"
)
