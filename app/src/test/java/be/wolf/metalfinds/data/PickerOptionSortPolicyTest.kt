package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PickerOptionSortPolicyTest {
    private val popular = listOf("coin" to 47, "roman" to 28, "musket ball" to 17, "bronze" to 2)
    private val recent = listOf("bronze", "musket ball", "coin", "roman")

    private fun values(options: List<PickerOption>) = options.map { it.value }

    @Test
    fun `popular orders by descending count`() {
        val ordered = PickerOptionSortPolicy.orderedOptions(popular, recent, PickerSortMode.Popular)

        assertEquals(listOf("coin", "roman", "musket ball", "bronze"), values(ordered))
        assertEquals(listOf(47, 28, 17, 2), ordered.map { it.count })
    }

    @Test
    fun `recent orders by position in the recency projection`() {
        val ordered = PickerOptionSortPolicy.orderedOptions(popular, recent, PickerSortMode.Recent)

        assertEquals(listOf("bronze", "musket ball", "coin", "roman"), values(ordered))
    }

    @Test
    fun `alphabetical orders case insensitively`() {
        val ordered = PickerOptionSortPolicy.orderedOptions(
            popularValues = listOf("Zebra" to 1, "apple" to 1, "Mango" to 1),
            recentValues = emptyList(),
            mode = PickerSortMode.Alphabetical
        )

        assertEquals(listOf("apple", "Mango", "Zebra"), values(ordered))
    }

    @Test
    fun `reversed flips the resulting order for every mode`() {
        PickerSortMode.values().forEach { mode ->
            val forward = PickerOptionSortPolicy.orderedOptions(popular, recent, mode, reversed = false)
            val backward = PickerOptionSortPolicy.orderedOptions(popular, recent, mode, reversed = true)

            assertEquals(forward.reversed(), backward)
        }
    }

    @Test
    fun `values present only in the recent projection are included with a zero count`() {
        val ordered = PickerOptionSortPolicy.orderedOptions(
            popularValues = listOf("coin" to 3),
            recentValues = listOf("buckle", "coin"),
            mode = PickerSortMode.Alphabetical
        )

        assertEquals(listOf("buckle", "coin"), values(ordered))
        assertEquals(0, ordered.first { it.value == "buckle" }.count)
        assertEquals(3, ordered.first { it.value == "coin" }.count)
    }

    @Test
    fun `values are unioned case insensitively and keep the popular label`() {
        val ordered = PickerOptionSortPolicy.orderedOptions(
            popularValues = listOf("Coin" to 5),
            recentValues = listOf("coin"),
            mode = PickerSortMode.Popular
        )

        assertEquals(listOf("Coin"), values(ordered))
        assertEquals(5, ordered.single().count)
    }

    @Test
    fun `recent mode places values missing from the recency projection last`() {
        val ordered = PickerOptionSortPolicy.orderedOptions(
            popularValues = listOf("orphan" to 9, "coin" to 1),
            recentValues = listOf("coin"),
            mode = PickerSortMode.Recent
        )

        assertEquals(listOf("coin", "orphan"), values(ordered))
    }

    @Test
    fun `popular mode breaks count ties alphabetically`() {
        val ordered = PickerOptionSortPolicy.orderedOptions(
            popularValues = listOf("zinc" to 2, "amber" to 2),
            recentValues = emptyList(),
            mode = PickerSortMode.Popular
        )

        assertEquals(listOf("amber", "zinc"), values(ordered))
    }

    @Test
    fun `empty inputs produce an empty list`() {
        assertEquals(
            emptyList<PickerOption>(),
            PickerOptionSortPolicy.orderedOptions(emptyList(), emptyList(), PickerSortMode.Popular)
        )
    }

    @Test
    fun `filterByQuery matches substrings case insensitively`() {
        val options = listOf(PickerOption("coin", 3), PickerOption("Bronze coin", 1), PickerOption("buckle", 2))

        assertEquals(listOf("coin", "Bronze coin"), PickerOptionSortPolicy.filterByQuery(options, "COIN").map { it.value })
        assertEquals(listOf("buckle"), PickerOptionSortPolicy.filterByQuery(options, " buck ").map { it.value })
    }

    @Test
    fun `filterByQuery returns everything for a blank query`() {
        val options = listOf(PickerOption("coin", 3), PickerOption("buckle", 2))

        assertEquals(options, PickerOptionSortPolicy.filterByQuery(options, "   "))
    }
}
