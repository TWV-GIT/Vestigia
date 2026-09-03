package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FindStatusBackgroundPolicyTest {

    @Test
    fun `maps status-color tokens to deterministic background tokens`() {
        assertEquals(
            FindStatusBackgroundToken.WARNING_TINT,
            FindStatusBackgroundPolicy.backgroundFor(FindStatusColorToken.WARNING)
        )
        assertEquals(
            FindStatusBackgroundToken.SUCCESS_TINT,
            FindStatusBackgroundPolicy.backgroundFor(FindStatusColorToken.SUCCESS)
        )
        assertEquals(
            FindStatusBackgroundToken.ERROR_TINT,
            FindStatusBackgroundPolicy.backgroundFor(FindStatusColorToken.ERROR)
        )
        assertEquals(
            FindStatusBackgroundToken.NEUTRAL_OUTLINE,
            FindStatusBackgroundPolicy.backgroundFor(FindStatusColorToken.NEUTRAL)
        )
    }

    @Test
    fun `maps status strings through color policy to background tokens`() {
        assertEquals(FindStatusBackgroundToken.WARNING_TINT, FindStatusBackgroundPolicy.backgroundFor("draft"))
        assertEquals(FindStatusBackgroundToken.SUCCESS_TINT, FindStatusBackgroundPolicy.backgroundFor("ready"))
        assertEquals(FindStatusBackgroundToken.NEUTRAL_OUTLINE, FindStatusBackgroundPolicy.backgroundFor("submitted"))
        assertEquals(FindStatusBackgroundToken.ERROR_TINT, FindStatusBackgroundPolicy.backgroundFor("error"))
        assertEquals(FindStatusBackgroundToken.NEUTRAL_OUTLINE, FindStatusBackgroundPolicy.backgroundFor("  unknown  "))
    }
}
