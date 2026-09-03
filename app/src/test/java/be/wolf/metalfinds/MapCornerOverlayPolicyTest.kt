package be.wolf.metalfinds

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class MapCornerOverlayPolicyTest {

    @Test
    fun `uses no extra inset when map container already avoids system bottom`() {
        assertEquals(
            0.dp,
            MapCornerOverlayPolicy.bottomInset(
                navigationBarInset = 48.dp,
                mapContainerAlreadyAvoidsSystemBottom = true
            )
        )
    }

    @Test
    fun `uses navigation bar inset when map extends behind system bottom`() {
        assertEquals(
            48.dp,
            MapCornerOverlayPolicy.bottomInset(
                navigationBarInset = 48.dp,
                mapContainerAlreadyAvoidsSystemBottom = false
            )
        )
    }
}
