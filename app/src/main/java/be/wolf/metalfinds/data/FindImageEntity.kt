package be.wolf.metalfinds.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "find_images")
data class FindImageEntity(
    @PrimaryKey val id: String,
    val findId: String,
    val imageUri: String,
    val storagePath: String? = null,
    val sourceImageUri: String? = null,
    val cropLeft: Float? = null,
    val cropTop: Float? = null,
    val cropWidth: Float? = null,
    val cropHeight: Float? = null,
    val rotationDegrees: Int = 0,
    val createdAt: Long,
    val updatedAt: Long
)
