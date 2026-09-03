package be.wolf.metalfinds

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Portal that lets deeply nested composables render a full-screen layer at the activity root,
 * above the app Scaffold — the same layer the crop editor draws in.
 *
 * This exists because window-based overlays (`Dialog`, `ModalBottomSheet`) proved unreliable for
 * full-screen use under targetSdk 35 edge-to-edge enforcement: on OEM skins (Samsung One UI) the
 * dialog window's own geometry is displaced relative to the screen, so no amount of inset handling
 * inside it can position content correctly. In-activity overlays live in the activity window,
 * where the app's `WindowInsets.safeDrawing` handling is already proven on every device.
 */
internal class AppOverlayHostState {
    val entries = mutableStateListOf<AppOverlayEntry>()

    fun push(entry: AppOverlayEntry) {
        entries.add(entry)
    }

    fun remove(entry: AppOverlayEntry) {
        entries.remove(entry)
    }
}

/** One overlay layer; identity-compared so push/remove pairs stay balanced. */
internal class AppOverlayEntry(val content: @Composable () -> Unit)

/** Null when no host is installed (previews, isolated tests); callers must render inline then. */
internal val LocalAppOverlayHost = staticCompositionLocalOf<AppOverlayHostState?> { null }

/** Renders the pushed overlays in registration order, so the most recent one draws topmost. */
@Composable
internal fun AppOverlayLayer(host: AppOverlayHostState) {
    host.entries.forEach { entry -> entry.content() }
}
