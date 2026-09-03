package be.wolf.metalfinds.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FindDao {
    @Query("SELECT * FROM finds ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<FindEntity>>

    @Query("SELECT * FROM finds ORDER BY updatedAt DESC")
    suspend fun getAll(): List<FindEntity>

    @Query("SELECT * FROM finds WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<FindEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FindEntity)

    @Query("SELECT * FROM finds WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FindEntity?

    @Query(
        """
        UPDATE finds
        SET tagsCsv = :tagsCsv,
            notes = :notes,
            status = :status,
            exportedAt = CASE WHEN :status = 'exported' THEN COALESCE(exportedAt, :updatedAt) ELSE NULL END,
            groupName = :groupName,
            acquiredAt = :acquiredAt,
            updatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateEditableFields(
        id: String,
        tagsCsv: String,
        notes: String,
        status: String,
        groupName: String,
        acquiredAt: Long?,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE finds
        SET zonePolygonDraft = :zonePolygonDraft,
            zonePolygonDraftJson = :zonePolygonDraftJson,
            updatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateZoneDraft(
        id: String,
        zonePolygonDraft: String,
        zonePolygonDraftJson: String,
        updatedAt: Long
    )

    @Query("DELETE FROM finds WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE finds SET photoUri = :photoUri, photoStoragePath = :photoStoragePath, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPhotoUri(id: String, photoUri: String?, photoStoragePath: String?, updatedAt: Long)

    @Query("UPDATE finds SET photoUri = NULL, photoStoragePath = NULL, updatedAt = :updatedAt WHERE id = :id")
    suspend fun clearPhotoUri(id: String, updatedAt: Long)

    @Query("UPDATE finds SET acquiredAt = :acquiredAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateAcquisitionTime(id: String, acquiredAt: Long, updatedAt: Long)

    @Query("UPDATE finds SET status = :status, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun updateStatusBatch(ids: List<String>, status: String, updatedAt: Long): Int

    @Query("UPDATE finds SET status = :status, exportedAt = :exportedAt, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun updateStatusBatchWithExportedAt(ids: List<String>, status: String, exportedAt: Long?, updatedAt: Long): Int

    @Query("DELETE FROM finds")
    suspend fun deleteAll()
}
