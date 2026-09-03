package be.wolf.metalfinds.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ZoneDao {
    @Query("SELECT * FROM zones ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ZoneEntity>>

    @Query("SELECT * FROM zones ORDER BY updatedAt DESC")
    suspend fun getAll(): List<ZoneEntity>

    @Query("SELECT * FROM zones WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ZoneEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: ZoneEntity): Long

    @Update
    suspend fun update(entity: ZoneEntity): Int

    @Transaction
    suspend fun upsert(entity: ZoneEntity) {
        if (update(entity) == 0) {
            insertIgnore(entity)
        }
    }

    @Query("SELECT * FROM zones WHERE id = :id LIMIT 1")
    suspend fun getByIdOrNull(id: String): ZoneEntity?

    @Query("DELETE FROM zones WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM zones")
    suspend fun deleteAll()
}
