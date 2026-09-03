package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FindZoneFilterLinkagePolicyTest {

    @Test
    fun `limit to filtered zones keeps only finds whose zones survive active zone filters`() {
        val zones = listOf(
            zone(id = "z1", name = "North Field", groupName = "allowed"),
            zone(id = "z2", name = "South Field", groupName = "blocked")
        )
        val filteredZoneNames = FindZoneFilterLinkagePolicy.filteredZoneNames(
            zones = zones,
            tagFilter = "",
            excludeTagFilter = "",
            groupFilter = "allowed",
            zoneNameFilter = ""
        )

        val matchingFindInRemainingZone = find(id = "f1", zoneName = " north field ", groupName = "team")
        val matchingFindInFilteredOutZone = find(id = "f2", zoneName = "South Field", groupName = "team")

        assertEquals(setOf("north field"), filteredZoneNames)
        assertTrue(
            FindZoneFilterLinkagePolicy.matchesFind(
                find = matchingFindInRemainingZone,
                filteredZoneNames = filteredZoneNames,
                tagFilter = "",
                excludeTagFilter = "",
                groupFilter = "",
                zoneNameFilter = "",
                startDateFilter = "",
                endDateFilter = "",
                includeDraft = true,
                includeReady = true,
                includeExported = true,
                limitToFilteredZones = true
            )
        )
        assertFalse(
            FindZoneFilterLinkagePolicy.matchesFind(
                find = matchingFindInFilteredOutZone,
                filteredZoneNames = filteredZoneNames,
                tagFilter = "",
                excludeTagFilter = "",
                groupFilter = "",
                zoneNameFilter = "",
                startDateFilter = "",
                endDateFilter = "",
                includeDraft = true,
                includeReady = true,
                includeExported = true,
                limitToFilteredZones = true
            )
        )
    }

    @Test
    fun `without limit to filtered zones matching finds stay visible regardless of zone filters`() {
        val filteredZoneNames = setOf("north field")
        val findInFilteredOutZone = find(id = "f2", zoneName = "South Field")

        assertTrue(
            FindZoneFilterLinkagePolicy.matchesFind(
                find = findInFilteredOutZone,
                filteredZoneNames = filteredZoneNames,
                tagFilter = "",
                excludeTagFilter = "",
                groupFilter = "",
                zoneNameFilter = "",
                startDateFilter = "",
                endDateFilter = "",
                includeDraft = true,
                includeReady = true,
                includeExported = true,
                limitToFilteredZones = false
            )
        )
    }

    @Test
    fun `filteredFinds applies the same zone linkage for shared finds and map views`() {
        val filtered = FindZoneFilterLinkagePolicy.filteredFinds(
            finds = listOf(
                find(id = "f1", zoneName = "North Field"),
                find(id = "f2", zoneName = "South Field")
            ),
            filteredZoneNames = setOf("north field"),
            tagFilter = "",
            excludeTagFilter = "",
            groupFilter = "",
            zoneNameFilter = "",
            startDateFilter = "",
            endDateFilter = "",
            includeDraft = true,
            includeReady = true,
            includeExported = true,
            limitToFilteredZones = true
        )

        assertEquals(listOf("f1"), filtered.map { it.id })
    }

    @Test
    fun `date filtering uses edited acquisition time when present`() {
        val filtered = FindZoneFilterLinkagePolicy.filteredFinds(
            finds = listOf(
                find(
                    id = "f1",
                    zoneName = "North Field",
                    foundAt = 1L,
                    acquiredAt = 86_400_000L
                )
            ),
            filteredZoneNames = emptySet(),
            tagFilter = "",
            excludeTagFilter = "",
            groupFilter = "",
            zoneNameFilter = "",
            startDateFilter = "1970-01-01",
            endDateFilter = "1970-01-01",
            includeDraft = true,
            includeReady = true,
            includeExported = true,
            limitToFilteredZones = false
        )

        assertTrue(filtered.isEmpty())
    }

    private fun find(
        id: String,
        zoneName: String,
        groupName: String = "group",
        foundAt: Long = 1L,
        acquiredAt: Long? = null
    ) = FindEntity(
        id = id,
        createdAt = 1L,
        updatedAt = 1L,
        photoUri = null,
        latitude = null,
        longitude = null,
        gpsAccuracyMeters = null,
        foundAt = foundAt,
        tagsCsv = "coin",
        notes = "",
        status = "draft",
        zonePolygonDraft = null,
        zonePolygonDraftJson = null,
        groupName = groupName,
        acquiredAt = acquiredAt,
        zoneName = zoneName
    )

    private fun zone(
        id: String,
        name: String,
        groupName: String
    ) = ZoneEntity(
        id = id,
        name = name,
        description = "",
        groupName = groupName,
        tagsCsv = "field",
        polygonDraft = "",
        polygonJson = "",
        previewImagePath = null,
        createdAt = 1L,
        updatedAt = 1L
    )
}
