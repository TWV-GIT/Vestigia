package be.wolf.metalfinds.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ZoneTrackingLogPersistenceAndroidTest {

    @Test
    fun renamingZone_keepsTrackingLogsLinkedToSameZoneId() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java).build()

        try {
            val zoneDao = db.zoneDao()
            val trackingLogDao = db.trackingLogDao()

            val originalZone = ZoneEntity(
                id = "zone-1",
                name = "Original name",
                description = "",
                groupName = "group-a",
                tagsCsv = "roman",
                polygonDraft = "50.0,4.0\n50.0,4.001\n50.001,4.001",
                polygonJson = ZonePolygon.toJson(
                    listOf(
                        ZonePoint(50.0, 4.0),
                        ZonePoint(50.0, 4.001),
                        ZonePoint(50.001, 4.001)
                    )
                ),
                createdAt = 1L,
                updatedAt = 1L
            )
            val trackingLog = TrackingLogEntity(
                id = "log-1",
                zoneId = originalZone.id,
                timestamp = 10L,
                latitude = 50.0,
                longitude = 4.0,
                accuracyMeters = 2f,
                trackingSessionId = "session-1"
            )

            zoneDao.upsert(originalZone)
            trackingLogDao.insert(trackingLog)

            zoneDao.upsert(originalZone.copy(name = "Renamed zone", updatedAt = 2L))

            val storedZone = zoneDao.getByIdOrNull(originalZone.id)
            val storedLogs = trackingLogDao.getByZone(originalZone.id)

            assertNotNull(storedZone)
            assertEquals("zone-1", storedZone?.id)
            assertEquals("Renamed zone", storedZone?.name)
            assertEquals(1, storedLogs.size)
            assertEquals("log-1", storedLogs.single().id)
            assertEquals("zone-1", storedLogs.single().zoneId)
        } finally {
            db.close()
        }
    }
}
