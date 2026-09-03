package be.wolf.metalfinds.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "tracking_logs",
    foreignKeys = [
        ForeignKey(
            entity = ZoneEntity::class,
            parentColumns = ["id"],
            childColumns = ["zoneId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("zoneId"),
        Index(value = ["zoneId", "timestamp"]),
        Index(value = ["zoneId", "trackingSessionId", "timestamp"])
    ]
)
data class TrackingLogEntity(
    @PrimaryKey val id: String,
    val zoneId: String,
    val timestamp: Long,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null,
    val trackingSessionId: String = "",
    val captureIntervalMillis: Long = 0L
)
