package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupCsvServiceTest {

    @Test
    fun parse_importsZoneWithBlankName_insteadOfDroppingRow() {
        val zone = ZoneEntity(
            id = "zone-blank-name",
            name = "",
            description = "desc",
            groupName = "g",
            tagsCsv = "t1,t2",
            polygonDraft = "50.0,4.0",
            polygonJson = "[]",
            previewImagePath = null,
            createdAt = 1L,
            updatedAt = 2L
        )

        val csv = BackupCsvService.exportAll(finds = emptyList(), zones = listOf(zone)).csv
        val payload = BackupCsvService.parse(csv)

        assertEquals(1, payload.stats.zonesImported)
        assertEquals(0, payload.stats.zonesFailed)
        assertEquals("", payload.zones.single().name)
    }
}
