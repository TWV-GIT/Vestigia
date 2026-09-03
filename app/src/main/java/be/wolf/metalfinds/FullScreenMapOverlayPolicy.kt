package be.wolf.metalfinds

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

internal object FullScreenMapOverlayPolicy {
    @Composable
    fun topBarInsets(): WindowInsets = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    )

    @Composable
    fun contentInsets(): WindowInsets = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
    )

    @Composable
    fun edgeToEdgeMapContentInsets(): WindowInsets = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Horizontal
    )

    val contentPadding: PaddingValues
        get() = PaddingValues(12.dp)

    val locationPickerContentPadding: PaddingValues
        get() = PaddingValues(start = 12.dp, top = 0.dp, end = 12.dp, bottom = 12.dp)

    val compactMapContentPadding: PaddingValues
        get() = PaddingValues(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 12.dp)

    val mapContainerPadding: PaddingValues
        get() = PaddingValues(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 12.dp)
}
