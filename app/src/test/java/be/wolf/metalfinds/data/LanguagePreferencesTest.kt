package be.wolf.metalfinds.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguagePreferencesTest {
    @Test
    fun `forces English when version code increased from previously tracked release`() {
        assertTrue(
            LanguagePreferences.shouldForceEnglishOnUpdate(
                hasTrackedVersionCode = true,
                lastSeenVersionCode = 20L,
                currentVersionCode = 21L,
            )
        )
    }

    @Test
    fun `forces English on first launch when legacy version tracking key is missing`() {
        assertTrue(
            LanguagePreferences.shouldForceEnglishOnUpdate(
                hasTrackedVersionCode = false,
                lastSeenVersionCode = 0L,
                currentVersionCode = 21L,
            )
        )
    }

    @Test
    fun `forces English when tracked version code is zero and current version is available`() {
        assertTrue(
            LanguagePreferences.shouldForceEnglishOnUpdate(
                hasTrackedVersionCode = true,
                lastSeenVersionCode = 0L,
                currentVersionCode = 21L,
            )
        )
    }

    @Test
    fun `does not force English when reopening same version`() {
        assertFalse(
            LanguagePreferences.shouldForceEnglishOnUpdate(
                hasTrackedVersionCode = true,
                lastSeenVersionCode = 21L,
                currentVersionCode = 21L,
            )
        )
    }

    @Test
    fun `does not force when version code is unavailable`() {
        assertFalse(
            LanguagePreferences.shouldForceEnglishOnUpdate(
                hasTrackedVersionCode = false,
                lastSeenVersionCode = 0L,
                currentVersionCode = 0L,
            )
        )
    }
}
