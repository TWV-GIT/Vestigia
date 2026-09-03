package be.wolf.metalfinds.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FindImageDao {
    @Query("SELECT * FROM find_images WHERE findId = :findId ORDER BY createdAt DESC")
    fun observeByFindId(findId: String): Flow<List<FindImageEntity>>

    @Query("SELECT * FROM find_images WHERE findId = :findId ORDER BY createdAt DESC")
    suspend fun getByFindId(findId: String): List<FindImageEntity>

    @Query("SELECT * FROM find_images ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FindImageEntity>>

    @Query("SELECT * FROM find_images WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FindImageEntity?

    @Query("SELECT * FROM find_images ORDER BY createdAt DESC")
    suspend fun getAll(): List<FindImageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FindImageEntity)

    @Query("SELECT * FROM find_images WHERE findId = :findId AND id != :excludedImageId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestByFindIdExcluding(findId: String, excludedImageId: String): FindImageEntity?

    @Query("DELETE FROM find_images WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM find_images WHERE findId = :findId")
    suspend fun deleteByFindId(findId: String)

    @Query("DELETE FROM find_images")
    suspend fun deleteAll()
}
