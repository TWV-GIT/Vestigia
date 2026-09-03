package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FindStatusColorPolicyTest {

    @Test
    fun `maps canonical statuses to expected color token`() {
        assertEquals(FindStatusColorToken.WARNING, FindStatusColorPolicy.colorFor("draft"))
        assertEquals(FindStatusColorToken.SUCCESS, FindStatusColorPolicy.colorFor("ready"))
        assertEquals(FindStatusColorToken.NEUTRAL, FindStatusColorPolicy.colorFor("submitted"))
        assertEquals(FindStatusColorToken.ERROR, FindStatusColorPolicy.colorFor("error"))
    }

    @Test
    fun `normalizes whitespace and casing before mapping`() {
        assertEquals(FindStatusColorToken.WARNING, FindStatusColorPolicy.colorFor("  DRAFT "))
        assertEquals(FindStatusColorToken.SUCCESS, FindStatusColorPolicy.colorFor("Ready"))
    }

    @Test
    fun `falls back to neutral for unknown or null statuses`() {
        assertEquals(FindStatusColorToken.NEUTRAL, FindStatusColorPolicy.colorFor("review"))
        assertEquals(FindStatusColorToken.NEUTRAL, FindStatusColorPolicy.colorFor(""))
        assertEquals(FindStatusColorToken.NEUTRAL, FindStatusColorPolicy.colorFor(null))
    }
}
