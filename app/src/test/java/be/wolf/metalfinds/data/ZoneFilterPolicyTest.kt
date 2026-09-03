package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneFilterPolicyTest {

    @Test
    fun `zone filter policy matches find filter behavior across parity matrix`() {
        data class Scenario(val tagsCsv: String, val groupName: String, val tagFilter: String, val excludeTagFilter: String, val groupFilter: String)
        val scenarios = listOf(
            Scenario("roman,coin", "north-sector", "", "", ""),
            Scenario("roman,coin", "north-sector", "coin", "", ""),
            Scenario("roman,coin", "north-sector", "COI", "lead", "north"),
            Scenario("roman,coin", "river-bend", "coin", "", "north"),
            Scenario("roman,coin", "river-bend", "", "coin", ""),
            Scenario("", "", "", "", "north")
        )

        scenarios.forEach { scenario ->
            assertEquals(
                FindFilterPolicy.matches(
                    tagsCsv = scenario.tagsCsv,
                    groupName = scenario.groupName,
                    tagFilter = scenario.tagFilter,
                    excludeTagFilter = scenario.excludeTagFilter,
                    groupFilter = scenario.groupFilter
                ),
                ZoneFilterPolicy.matches(
                    tagsCsv = scenario.tagsCsv,
                    groupName = scenario.groupName,
                    tagFilter = scenario.tagFilter,
                    excludeTagFilter = scenario.excludeTagFilter,
                    groupFilter = scenario.groupFilter
                )
            )
        }
    }

    @Test
    fun `matches filters by zone name ignoring case and whitespace`() {
        assertTrue(
            ZoneFilterPolicy.matches(
                tagsCsv = "roman",
                groupName = "north",
                tagFilter = "",
                groupFilter = "",
                name = "Old River Field",
                nameFilter = "  river "
            )
        )

        assertFalse(
            ZoneFilterPolicy.matches(
                tagsCsv = "roman",
                groupName = "north",
                tagFilter = "",
                groupFilter = "",
                name = "Old River Field",
                nameFilter = "forest"
            )
        )
    }

    @Test
    fun `matches handles null name when name filter is blank and rejects when provided`() {
        assertTrue(
            ZoneFilterPolicy.matches(
                tagsCsv = "roman",
                groupName = "north",
                tagFilter = "",
                groupFilter = "",
                name = null,
                nameFilter = ""
            )
        )

        assertFalse(
            ZoneFilterPolicy.matches(
                tagsCsv = "roman",
                groupName = "north",
                tagFilter = "",
                groupFilter = "",
                name = null,
                nameFilter = "river"
            )
        )
    }
}
