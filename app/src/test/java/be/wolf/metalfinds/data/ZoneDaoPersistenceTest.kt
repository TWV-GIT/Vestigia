package be.wolf.metalfinds.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneDaoPersistenceTest {

    @Test
    fun `zone create persists description tags and group`() = runBlocking {
        val dao = InMemoryZoneDao()
        val zone = sampleZone(
            id = "zone-1",
            description = "North ridge near old oak",
            groupName = "north-sector",
            tagsCsv = "roman,bronze"
        )

        dao.upsert(zone)

        val stored = dao.observeById("zone-1").first()
        assertNotNull(stored)
        assertEquals("North ridge near old oak", stored?.description)
        assertEquals("north-sector", stored?.groupName)
        assertEquals("roman,bronze", stored?.tagsCsv)
    }

    @Test
    fun `zone create is visible through list flow without restart`() = runBlocking {
        val dao = InMemoryZoneDao()

        dao.upsert(sampleZone(id = "zone-1", groupName = "north-sector", tagsCsv = "roman"))

        val listed = dao.observeAll().first()
        assertEquals(1, listed.size)
        assertEquals("zone-1", listed.first().id)
    }

    @Test
    fun `zone create save keeps polygon points and count above zero`() = runBlocking {
        val dao = InMemoryZoneDao()
        val points = listOf(
            ZonePoint(50.0, 4.0),
            ZonePoint(50.0, 4.001),
            ZonePoint(50.001, 4.001)
        )

        dao.upsert(
            sampleZone(
                id = "zone-points",
                groupName = "north-sector",
                tagsCsv = "roman",
                polygonDraft = ZonePolygon.toDraftText(points),
                polygonJson = ZonePolygon.toJson(points)
            )
        )

        val stored = dao.observeById("zone-points").first()
        val storedPoints = ZonePolygon.fromJson(stored?.polygonJson)

        assertTrue(storedPoints.isNotEmpty())
        assertEquals(points.size, storedPoints.size)
    }

    @Test
    fun `zone update keeps latest description tags group and polygon points`() = runBlocking {
        val dao = InMemoryZoneDao()
        dao.upsert(sampleZone(id = "zone-1", description = "Old", groupName = "north-sector", tagsCsv = "roman"))

        val updatedPoints = listOf(
            ZonePoint(50.0, 4.0),
            ZonePoint(50.002, 4.0),
            ZonePoint(50.002, 4.002),
            ZonePoint(50.0, 4.002)
        )

        dao.upsert(
            sampleZone(
                id = "zone-1",
                description = "River bend area",
                groupName = "river-bend",
                tagsCsv = "roman,lead",
                polygonDraft = ZonePolygon.toDraftText(updatedPoints),
                polygonJson = ZonePolygon.toJson(updatedPoints),
                updatedAt = 2L
            )
        )

        val stored = dao.observeById("zone-1").first()
        val storedPoints = ZonePolygon.fromJson(stored?.polygonJson)
        assertEquals("River bend area", stored?.description)
        assertEquals("river-bend", stored?.groupName)
        assertEquals("roman,lead", stored?.tagsCsv)
        assertEquals(2L, stored?.updatedAt)
        assertTrue(storedPoints.isNotEmpty())
        assertEquals(updatedPoints.size, storedPoints.size)
    }

    private fun sampleZone(
        id: String,
        description: String = "",
        groupName: String,
        tagsCsv: String,
        polygonDraft: String = "50.0,4.0\n50.0,4.001\n50.001,4.001",
        polygonJson: String = ZonePolygon.toJson(
            listOf(
                ZonePoint(50.0, 4.0),
                ZonePoint(50.0, 4.001),
                ZonePoint(50.001, 4.001)
            )
        ),
        updatedAt: Long = 1L
    ) = ZoneEntity(
        id = id,
        name = "Test zone",
        description = description,
        groupName = groupName,
        tagsCsv = tagsCsv,
        polygonDraft = polygonDraft,
        polygonJson = polygonJson,
        createdAt = 1L,
        updatedAt = updatedAt
    )

    private class InMemoryZoneDao : ZoneDao {
        private val byId = linkedMapOf<String, ZoneEntity>()
        private val allFlow = MutableStateFlow<List<ZoneEntity>>(emptyList())

        override fun observeAll(): Flow<List<ZoneEntity>> = allFlow

        override suspend fun getAll(): List<ZoneEntity> = allFlow.value

        override fun observeById(id: String): Flow<ZoneEntity?> =
            MutableStateFlow(byId[id])

        override suspend fun insertIgnore(entity: ZoneEntity): Long {
            if (byId.containsKey(entity.id)) return -1L
            byId[entity.id] = entity
            allFlow.value = byId.values.sortedByDescending { it.updatedAt }
            return 1L
        }

        override suspend fun update(entity: ZoneEntity): Int {
            if (!byId.containsKey(entity.id)) return 0
            byId[entity.id] = entity
            allFlow.value = byId.values.sortedByDescending { it.updatedAt }
            return 1
        }

        override suspend fun getByIdOrNull(id: String): ZoneEntity? = byId[id]

        override suspend fun deleteById(id: String) {
            byId.remove(id)
            allFlow.value = byId.values.sortedByDescending { it.updatedAt }
        }

        override suspend fun deleteAll() {
            byId.clear()
            allFlow.value = emptyList()
        }
    }
}
