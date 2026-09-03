package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FilterSuggestionPolicyTest {

    @Test
    fun `tag suggestions are derived from csv values and ordered by usage frequency then alphabetically`() {
        val suggestions = FilterSuggestionPolicy.tagSuggestionsFromCsv(
            listOf(
                "coin, roman, bronze",
                "Coin,  silver",
                " ,roman",
                "bronze"
            )
        )

        assertEquals(listOf("bronze", "coin", "roman", "silver"), suggestions)
    }

    @Test
    fun `group suggestions ignore blanks and deduplicate case-insensitively`() {
        val suggestions = FilterSuggestionPolicy.groupSuggestions(
            listOf("North", "north", "", " River ", null)
        )

        assertEquals(listOf("North", "River"), suggestions)
    }
}
