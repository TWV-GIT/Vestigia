package be.wolf.metalfinds

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal object MapCornerOverlayPolicy {
    fun bottomInset(
        navigationBarInset: Dp,
        mapContainerAlreadyAvoidsSystemBottom: Boolean
    ): Dp {
        return if (mapContainerAlreadyAvoidsSystemBottom) 0.dp else navigationBarInset
    }
}
