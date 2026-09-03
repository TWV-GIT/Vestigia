package be.wolf.metalfinds.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "zones")
data class ZoneEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val groupName: String,
    val tagsCsv: String,
    val polygonDraft: String,
    val polygonJson: String,
    val previewImagePath: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
