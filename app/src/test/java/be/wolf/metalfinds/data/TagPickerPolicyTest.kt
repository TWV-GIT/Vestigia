package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TagPickerPolicyTest {

    @Test
    fun `popularTags sorts by count desc then name and uses global data`() {
        val popular = TagPickerPolicy.popularTags(
            listOf(
                "coin,roman",
                "coin,gold",
                "gold,coin",
                "arrow"
            )
        )

        assertEquals(
            listOf(
                PopularTag("coin", 3),
                PopularTag("gold", 2),
                PopularTag("arrow", 1),
                PopularTag("roman", 1)
            ),
            popular
        )
    }

    @Test
    fun `recentTags keeps most recent first and deduplicates globally`() {
        val recent = TagPickerPolicy.recentTags(
            listOf(
                "coin,roman",
                "gold,coin",
                "bronze"
            )
        )

        assertEquals(listOf("coin", "roman", "gold", "bronze"), recent)
    }

    @Test
    fun `toggleTag supports multi-select add remove and duplicate prevention`() {
        val added = TagPickerPolicy.toggleTag("coin", "roman")
        val removed = TagPickerPolicy.toggleTag(added, "Roman")
        val restored = TagPickerPolicy.toggleTag(removed, "roman")

        assertEquals("coin,roman", added)
        assertEquals("coin", removed)
        assertEquals("coin,roman", restored)
    }

    @Test
    fun `addTag sanitizes broken comma input`() {
        val result = TagPickerPolicy.addTag("coin", " silver, denier ")
        assertEquals("coin,silver denier", result)
    }

    @Test
    fun `popularValues and recentValues are global and ordered`() {
        val popular = TagPickerPolicy.popularValues(listOf("north", "", "south", "north", "South"))
        val recent = TagPickerPolicy.recentValues(listOf("south", "north", "south", ""))

        assertEquals(listOf(PopularTag("north", 2), PopularTag("south", 2)), popular)
        assertEquals(listOf("south", "north"), recent)
    }

    @Test
    fun `setSingleValue replaces previous selection semantics`() {
        assertEquals("Group A", TagPickerPolicy.setSingleValue(" Group A "))
        assertEquals("", TagPickerPolicy.setSingleValue("   "))
        assertEquals("", TagPickerPolicy.setSingleValue(null))
    }
}
