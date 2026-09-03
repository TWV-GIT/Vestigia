package be.wolf.metalfinds

import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class MapHighResolutionToggleUiPolicyTest {

    @Test
    fun `legacy high resolution toggle copy is removed from resources and screens`() {
        listOf(
            "app/src/main/res/values/strings.xml",
            "app/src/main/res/values-fr/strings.xml",
            "app/src/main/res/values-nl/strings.xml",
            "src/main/res/values/strings.xml",
            "src/main/res/values-fr/strings.xml",
            "src/main/res/values-nl/strings.xml"
        ).mapNotNull(::existingFile).forEach { stringsFile ->
            val contents = stringsFile.readText()
            assertFalse(contents.contains("map_hd_toggle_label"))
            assertFalse(contents.contains("map_hd_toggle_content_description"))
            assertFalse(contents.contains("map_hd_toggle_state_on"))
            assertFalse(contents.contains("map_hd_toggle_state_off"))
            assertFalse(contents.contains("settings_high_resolution_maps_title"))
            assertFalse(contents.contains("settings_high_resolution_maps_summary"))
            assertFalse(contents.contains("settings_high_resolution_maps_info"))
        }

        val mainActivity = projectFile(
            "app/src/main/java/be/wolf/metalfinds/MainActivity.kt",
            "src/main/java/be/wolf/metalfinds/MainActivity.kt"
        ).readText()
        assertFalse(mainActivity.contains("HighResolutionMapPreferences"))
        assertFalse(mainActivity.contains("onHighResolutionToggle"))
        assertFalse(mainActivity.contains("highResolutionEnabled"))

        val mapSupport = projectFile(
            "app/src/main/java/be/wolf/metalfinds/MapBaseSupport.kt",
            "src/main/java/be/wolf/metalfinds/MapBaseSupport.kt"
        ).readText()
        assertFalse(mapSupport.contains("map_hd_toggle_label"))
        assertFalse(mapSupport.contains("onHighResolutionToggle"))
        assertFalse(mapSupport.contains("highResolutionEnabled"))
    }

    private fun existingFile(path: String): File? = File(path).takeIf(File::exists)

    private fun projectFile(vararg candidates: String): File {
        return candidates
            .map(::File)
            .firstOrNull(File::exists)
            ?: error("None of the candidate files exist: ${candidates.joinToString()}")
    }
}
