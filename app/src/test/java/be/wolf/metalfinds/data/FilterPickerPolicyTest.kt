package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterPickerPolicyTest {

    @Test
    fun `tag picker toggle stores csv without duplicates`() {
        val once = TagPickerPolicy.toggleTag("", "coin")
        val twice = TagPickerPolicy.toggleTag(once, "roman")
        val removed = TagPickerPolicy.toggleTag(twice, "Coin")

        assertEquals("coin", once)
        assertEquals("coin,roman", twice)
        assertEquals("roman", removed)
    }

    @Test
    fun `subtract tags removes overlaps case insensitively`() {
        assertEquals("coin", TagPickerPolicy.subtractTags("coin,roman", " Roman , lead "))
    }

    @Test
    fun `detail single select group helper remains available`() {
        assertEquals("north", TagPickerPolicy.setSingleValue(" north "))
    }

    @Test
    fun `find filter matches any selected csv group`() {
        assertTrue(
            FindFilterPolicy.matches(
                tagsCsv = "coin,roman",
                groupName = "north field",
                tagFilter = "",
                groupFilter = "south,north",
                zoneName = "alpha"
            )
        )
        assertFalse(
            FindFilterPolicy.matches(
                tagsCsv = "coin,roman",
                groupName = "west field",
                tagFilter = "",
                groupFilter = "south,north",
                zoneName = "alpha"
            )
        )
    }

    @Test
    fun `find filter matches any selected csv tag`() {
        assertTrue(
            FindFilterPolicy.matches(
                tagsCsv = "coin,roman",
                groupName = "north",
                tagFilter = "arrow,roman",
                groupFilter = "",
                zoneName = "alpha"
            )
        )
        assertFalse(
            FindFilterPolicy.matches(
                tagsCsv = "coin,roman",
                groupName = "north",
                tagFilter = "arrow,gold",
                groupFilter = "",
                zoneName = "alpha"
            )
        )
    }

    @Test
    fun `find filter excludes any selected csv tag`() {
        assertFalse(
            FindFilterPolicy.matches(
                tagsCsv = "coin,roman",
                groupName = "north",
                tagFilter = "",
                excludeTagFilter = "arrow,roman",
                groupFilter = "",
                zoneName = "alpha"
            )
        )
        assertTrue(
            FindFilterPolicy.matches(
                tagsCsv = "coin,roman",
                groupName = "north",
                tagFilter = "",
                excludeTagFilter = "arrow,gold",
                groupFilter = "",
                zoneName = "alpha"
            )
        )
    }

    @Test
    fun `find filter matches any selected csv zone name`() {
        assertTrue(
            FindFilterPolicy.matches(
                tagsCsv = "coin",
                groupName = "north",
                tagFilter = "",
                groupFilter = "",
                zoneName = "alpha field",
                zoneNameFilter = "beta,alpha"
            )
        )
        assertFalse(
            FindFilterPolicy.matches(
                tagsCsv = "coin",
                groupName = "north",
                tagFilter = "",
                groupFilter = "",
                zoneName = "gamma field",
                zoneNameFilter = "beta,alpha"
            )
        )
    }

    @Test
    fun `zone filter matches any selected csv zone name`() {
        assertTrue(
            ZoneFilterPolicy.matches(
                tagsCsv = "coin",
                groupName = "north",
                tagFilter = "",
                groupFilter = "",
                name = "ridge west",
                nameFilter = "plain,ridge"
            )
        )
        assertFalse(
            ZoneFilterPolicy.matches(
                tagsCsv = "coin",
                groupName = "north",
                tagFilter = "",
                groupFilter = "",
                name = "harbor",
                nameFilter = "plain,ridge"
            )
        )
    }
}
