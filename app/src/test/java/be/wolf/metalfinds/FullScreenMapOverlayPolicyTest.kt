package be.wolf.metalfinds

import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class FullScreenMapOverlayPolicyTest {

    @Test
    fun `full screen map overlays keep stable inner content padding`() {
        val padding = FullScreenMapOverlayPolicy.contentPadding

        assertEquals(12.dp, padding.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr))
        assertEquals(12.dp, padding.calculateTopPadding())
        assertEquals(12.dp, padding.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr))
        assertEquals(12.dp, padding.calculateBottomPadding())
    }
}
