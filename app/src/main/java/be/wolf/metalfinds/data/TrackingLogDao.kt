package be.wolf.metalfinds.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackingLogDao {
    @Query("SELECT * FROM tracking_logs ORDER BY timestamp ASC")
    fun observeAll(): Flow<List<TrackingLogEntity>>

    @Query("SELECT * FROM tracking_logs WHERE zoneId = :zoneId ORDER BY timestamp ASC")
    fun observeByZone(zoneId: String): Flow<List<TrackingLogEntity>>

    @Query("SELECT * FROM tracking_logs ORDER BY timestamp ASC")
    suspend fun getAll(): List<TrackingLogEntity>

    @Query("SELECT * FROM tracking_logs WHERE zoneId = :zoneId ORDER BY timestamp ASC")
    suspend fun getByZone(zoneId: String): List<TrackingLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TrackingLogEntity)

    @Query("DELETE FROM tracking_logs WHERE zoneId = :zoneId AND timestamp BETWEEN :startInclusive AND :endInclusive")
    suspend fun deleteByZoneAndTimestampRange(zoneId: String, startInclusive: Long, endInclusive: Long): Int

    @Query("DELETE FROM tracking_logs WHERE zoneId = :zoneId")
    suspend fun deleteByZone(zoneId: String): Int

    @Query("DELETE FROM tracking_logs")
    suspend fun deleteAll()
}
