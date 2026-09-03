package be.wolf.metalfinds.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FindFilterPolicyTest {

    @Test
    fun `matches returns true when all filters are blank`() {
        assertTrue(
            FindFilterPolicy.matches(
                tagsCsv = "roman,coin",
                groupName = "north-sector",
                zoneName = "Old Field",
                tagFilter = " ",
                groupFilter = ""
            )
        )
    }

    @Test
    fun `matches filters by tag ignoring case and whitespace`() {
        assertTrue(
            FindFilterPolicy.matches(
                tagsCsv = "roman, coin, bronze",
                groupName = "north-sector",
                zoneName = "Old Field",
                tagFilter = " COI ",
                groupFilter = ""
            )
        )
        assertFalse(
            FindFilterPolicy.matches(
                tagsCsv = "roman,coin",
                groupName = "north-sector",
                zoneName = "Old Field",
                tagFilter = "silver",
                groupFilter = ""
            )
        )
    }

    @Test
    fun `matches excludes tags ignoring case and whitespace`() {
        assertFalse(
            FindFilterPolicy.matches(
                tagsCsv = "roman, coin, bronze",
                groupName = "north-sector",
                zoneName = "Old Field",
                tagFilter = "",
                excludeTagFilter = " COI ",
                groupFilter = ""
            )
        )
        assertTrue(
            FindFilterPolicy.matches(
                tagsCsv = "roman,lead",
                groupName = "north-sector",
                zoneName = "Old Field",
                tagFilter = "",
                excludeTagFilter = "coin",
                groupFilter = ""
            )
        )
    }

    @Test
    fun `matches filters by group ignoring case`() {
        assertTrue(
            FindFilterPolicy.matches(
                tagsCsv = "roman",
                groupName = "North-Sector",
                zoneName = "Old Field",
                tagFilter = "",
                groupFilter = "north"
            )
        )
        assertFalse(
            FindFilterPolicy.matches(
                tagsCsv = "roman",
                groupName = "river-bend",
                zoneName = "Old Field",
                tagFilter = "",
                groupFilter = "north"
            )
        )
    }

    @Test
    fun `matches filters by zone name ignoring case`() {
        assertTrue(
            FindFilterPolicy.matches(
                tagsCsv = "roman",
                groupName = "river-bend",
                zoneName = "North Meadow",
                tagFilter = "",
                groupFilter = "",
                zoneNameFilter = "mead"
            )
        )
        assertFalse(
            FindFilterPolicy.matches(
                tagsCsv = "roman",
                groupName = "river-bend",
                zoneName = "South Ridge",
                tagFilter = "",
                groupFilter = "",
                zoneNameFilter = "mead"
            )
        )
    }

    @Test
    fun `matches requires all active filters`() {
        assertTrue(
            FindFilterPolicy.matches(
                tagsCsv = "roman,coin",
                groupName = "north-sector",
                zoneName = "North Meadow",
                tagFilter = "coin",
                excludeTagFilter = "lead",
                groupFilter = "north",
                zoneNameFilter = "meadow"
            )
        )
        assertFalse(
            FindFilterPolicy.matches(
                tagsCsv = "roman,coin",
                groupName = "north-sector",
                zoneName = "South Ridge",
                tagFilter = "coin",
                excludeTagFilter = "lead",
                groupFilter = "north",
                zoneNameFilter = "meadow"
            )
        )
    }
}
