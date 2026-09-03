package be.wolf.metalfinds

import android.Manifest
import android.app.Activity
import android.view.View
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect as AndroidRect
import android.graphics.drawable.BitmapDrawable
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Museum
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.zIndex
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import be.wolf.metalfinds.data.AppDataResetConfirmationPolicy
import be.wolf.metalfinds.data.AppDataResetService
import be.wolf.metalfinds.data.AppDb
import be.wolf.metalfinds.data.BackupConflictPolicy
import be.wolf.metalfinds.data.BackupRestoreMode
import be.wolf.metalfinds.data.BackupRestoreOptions
import be.wolf.metalfinds.data.BackupRestorePhase
import be.wolf.metalfinds.data.BatchApplyStatePolicy
import be.wolf.metalfinds.data.BackupExportFailurePolicy
import be.wolf.metalfinds.data.BatchSelectionPolicy
import be.wolf.metalfinds.data.CaptureNavigationPolicy
import be.wolf.metalfinds.data.CameraCaptureResultPolicy
import be.wolf.metalfinds.data.DeleteButtonUxPolicy
import be.wolf.metalfinds.data.DeleteConfirmationState
import be.wolf.metalfinds.data.FilterSuggestionPolicy
import be.wolf.metalfinds.data.FindCardTapPolicy
import be.wolf.metalfinds.data.FindDateFilterPolicy
import be.wolf.metalfinds.data.ExportImageProtectionPolicy
import be.wolf.metalfinds.data.FindEntity
import be.wolf.metalfinds.data.FindFilterPolicy
import be.wolf.metalfinds.data.FindZoneFilterLinkagePolicy
import be.wolf.metalfinds.data.FindImageDao
import be.wolf.metalfinds.data.FindImageEntity
import be.wolf.metalfinds.data.FindRepository
import be.wolf.metalfinds.data.FindStatusBackgroundPolicy
import be.wolf.metalfinds.data.FindStatusBackgroundToken
import be.wolf.metalfinds.data.FindStatusPolicy
import be.wolf.metalfinds.data.FlandersMapLayerPreferences
import be.wolf.metalfinds.data.GpsFormatPolicy
import be.wolf.metalfinds.data.GpsFix
import be.wolf.metalfinds.data.LocationCaptureState
import be.wolf.metalfinds.data.LocationService
import be.wolf.metalfinds.data.AppLanguage
import be.wolf.metalfinds.data.LanguagePreferences
import be.wolf.metalfinds.data.LegacyDatabaseUpgradeService
import be.wolf.metalfinds.data.MapBaseLayer
import be.wolf.metalfinds.data.MapBaseLayerPreferences
import be.wolf.metalfinds.data.MapLayerFilterState
import be.wolf.metalfinds.data.MapParcelOverlayPreferences
import be.wolf.metalfinds.data.NetherlandsMapLayerPreferences
import be.wolf.metalfinds.data.RegionalMapLayerPreferences
import be.wolf.metalfinds.data.TagPickerPolicy
import be.wolf.metalfinds.data.TabFilterPreferencesRepository
import be.wolf.metalfinds.data.TrackingDisplayMode
import be.wolf.metalfinds.data.TrackingForegroundServiceController
import be.wolf.metalfinds.data.TrackingPreviewSamplePolicy
import be.wolf.metalfinds.data.TrackingHeatmapColorMode
import be.wolf.metalfinds.data.TrackingLogEntity
import be.wolf.metalfinds.data.TrackingPermissionPolicy
import be.wolf.metalfinds.data.TrackingPolicy
import be.wolf.metalfinds.data.TrackingPreferences
import be.wolf.metalfinds.data.TrackingSettingsPolicy
import be.wolf.metalfinds.data.TrackingStatusPresentationPolicy
import be.wolf.metalfinds.data.ImageCropPolicy
import be.wolf.metalfinds.data.ImageExifService
import be.wolf.metalfinds.data.ImageStoragePreferences
import be.wolf.metalfinds.data.ImageStorageService
import be.wolf.metalfinds.data.NormalizedCropRect
import be.wolf.metalfinds.data.ReadinessPolicy
import be.wolf.metalfinds.data.ReadinessReason
import be.wolf.metalfinds.data.ZoneAssignmentPolicy
import be.wolf.metalfinds.data.ZoneCoordinateFormatter
import be.wolf.metalfinds.data.ZoneCoordinateSystem
import be.wolf.metalfinds.data.ZoneDao
import be.wolf.metalfinds.data.ZoneEntity
import be.wolf.metalfinds.data.ZonePoint
import be.wolf.metalfinds.data.ZonePolygon
import be.wolf.metalfinds.data.ZoneEditorMapPolicy
import be.wolf.metalfinds.data.ZoneFilterPolicy
import be.wolf.metalfinds.data.ZoneListPresentationPolicy
import be.wolf.metalfinds.data.ZoneCardTapPolicy
import be.wolf.metalfinds.data.ZonePreviewSnapshotService
import be.wolf.metalfinds.data.ZoneReassignmentPolicy
import be.wolf.metalfinds.data.ZoneValidationStatus
import be.wolf.metalfinds.data.ZipBackupService
import be.wolf.metalfinds.data.export.ExportBundleBuilder
import be.wolf.metalfinds.data.export.ExportDelivery
import be.wolf.metalfinds.data.export.ExportFormat
import be.wolf.metalfinds.data.export.KmlFindsExportService
import be.wolf.metalfinds.data.export.ExportOptions
import be.wolf.metalfinds.data.export.ExportStatusService
import be.wolf.metalfinds.data.export.PdfFindsExportService
import be.wolf.metalfinds.data.export.ZipFindsExportService
import be.wolf.metalfinds.data.export.fileSpec
import coil.compose.AsyncImage
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import android.view.MotionEvent
import android.widget.Toast
import androidx.core.view.doOnLayout
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import be.wolf.metalfinds.data.ImageCropService
import be.wolf.metalfinds.data.ImageResizeService
import be.wolf.metalfinds.data.ExistingImageResizeService
import be.wolf.metalfinds.data.ExistingImageResizeSummary
import be.wolf.metalfinds.data.PhotoSizeOption
import be.wolf.metalfinds.data.PhotoSizePreferences
import be.wolf.metalfinds.data.RasterMapSources
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.cos
import kotlin.math.roundToInt

internal data class PermissionUiState(
    val allGranted: Boolean,
    val showRationale: Boolean,
    val deniedPermanently: Boolean
)

internal fun startTrackingFromUi(
    context: Context,
    onStartedWithoutFullBackgroundAccess: (String?) -> Unit
) {
    TrackingForegroundServiceController.start(context)
    val hasFineLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val backgroundPermission = TrackingPermissionPolicy.backgroundLocationPermissionOrNull(Build.VERSION.SDK_INT)
    val hasBackgroundLocation = backgroundPermission?.let {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    } ?: hasFineLocation
    val backgroundAccessState = TrackingPermissionPolicy.backgroundAccessState(
        sdkInt = Build.VERSION.SDK_INT,
        hasFineLocation = hasFineLocation,
        hasBackgroundLocation = hasBackgroundLocation
    )
    onStartedWithoutFullBackgroundAccess(
        if (backgroundAccessState.canTrackReliablyWhileLocked) {
            null
        } else {
            context.getString(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    R.string.tracking_status_background_permission_required_android11
                } else {
                    R.string.tracking_status_background_permission_recommended
                }
            )
        }
    )
}

internal enum class FindSortOption(val storageValue: String) {
    DateAcquired("date_acquired"),
    Status("status"),
    Zone("zone");

    companion object {
        val Saver = androidx.compose.runtime.saveable.Saver<FindSortOption, String>(
            save = { it.storageValue },
            restore = { raw -> entries.firstOrNull { it.storageValue == raw } ?: DateAcquired }
        )
    }
}

internal enum class ZoneSortOption(val storageValue: String) {
    LastFindAcquired("last_find_acquired"),
    Group("group"),
    Finds("finds"),
    Tracked("tracked");

    companion object {
        val Saver = androidx.compose.runtime.saveable.Saver<ZoneSortOption, String>(
            save = { it.storageValue },
            restore = { raw -> entries.firstOrNull { it.storageValue == raw } ?: LastFindAcquired }
        )
    }
}

internal enum class SortDirection(val storageValue: String) {
    Ascending("ascending"),
    Descending("descending");

    fun toggled(): SortDirection = if (this == Ascending) Descending else Ascending

    companion object {
        val Saver = androidx.compose.runtime.saveable.Saver<SortDirection, String>(
            save = { it.storageValue },
            restore = { raw -> entries.firstOrNull { it.storageValue == raw } ?: Descending }
        )
    }
}

internal data class FindSortState(
    val option: FindSortOption = FindSortOption.DateAcquired,
    val direction: SortDirection = SortDirection.Descending
) {
    companion object {
        val Saver = androidx.compose.runtime.saveable.listSaver<FindSortState, String>(
            save = { listOf(it.option.storageValue, it.direction.storageValue) },
            restore = { restored ->
                FindSortState(
                    option = FindSortOption.entries.firstOrNull { it.storageValue == restored.getOrNull(0) } ?: FindSortOption.DateAcquired,
                    direction = SortDirection.entries.firstOrNull { it.storageValue == restored.getOrNull(1) } ?: SortDirection.Descending
                )
            }
        )
    }
}

internal data class ZoneSortState(
    val option: ZoneSortOption = ZoneSortOption.LastFindAcquired,
    val direction: SortDirection = SortDirection.Descending
) {
    companion object {
        val Saver = androidx.compose.runtime.saveable.listSaver<ZoneSortState, String>(
            save = { listOf(it.option.storageValue, it.direction.storageValue) },
            restore = { restored ->
                ZoneSortState(
                    option = ZoneSortOption.entries.firstOrNull { it.storageValue == restored.getOrNull(0) } ?: ZoneSortOption.LastFindAcquired,
                    direction = SortDirection.entries.firstOrNull { it.storageValue == restored.getOrNull(1) } ?: SortDirection.Descending
                )
            }
        )
    }
}

internal fun findStatusSortRank(status: String): Int = when (status.trim().lowercase()) {
    "draft" -> 0
    "ready" -> 1
    "exported" -> 2
    else -> Int.MAX_VALUE
}

internal data class SortMenuOption<T>(
    val value: T,
    val labelRes: Int,
    val icon: ImageVector
)

internal data class FilterFieldIconOption(
    val icon: ImageVector
)

internal data class FilterFieldVectorIconOption(
    val icon: ImageVector
)

internal fun displayZoneName(zoneName: String, undefinedLabel: String): String {
    val normalized = zoneName.trim()
    return normalized.takeIf { it.isNotBlank() && !it.equals("undefined", ignoreCase = true) } ?: undefinedLabel
}

internal fun displayOptionalLabel(value: String): String = value.trim().ifBlank { "-" }

@Composable
internal fun ListScrollIndicatorOverlay(
    listState: LazyListState,
    itemCount: Int,
    sectionLabelForIndex: (Int) -> String?,
    modifier: Modifier = Modifier
) {
    if (itemCount <= 0) return

    val trackTouchWidth = 24.dp
    val overlayWidth = 168.dp
    val bubbleGapFromTrack = 20.dp

    var indicatorVisible by remember(listState) { mutableStateOf(listState.isScrollInProgress) }
    var dragTargetIndex by remember(itemCount) { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            indicatorVisible = true
        } else {
            delay(2_000)
            indicatorVisible = false
        }
    }

    val indicatorAlpha by animateFloatAsState(
        targetValue = if (indicatorVisible || dragTargetIndex != null) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "listScrollIndicatorAlpha"
    )
    if (indicatorAlpha <= 0.01f) return

    val layoutInfo = listState.layoutInfo
    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) return

    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(overlayWidth)
            .graphicsLayer { this.alpha = indicatorAlpha }
    ) {
        val verticalPaddingPx = with(density) { 8.dp.toPx() }
        val trackHeightPx = (with(density) { maxHeight.toPx() } - (verticalPaddingPx * 2f)).coerceAtLeast(1f)
        val viewportHeightPx = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1)
        val averageItemHeightPx = visibleItems.map { it.size }.average().takeIf { it > 0.0 } ?: viewportHeightPx.toDouble()
        val estimatedContentHeightPx = maxOf(averageItemHeightPx * itemCount, viewportHeightPx.toDouble())
        val thumbHeightPx = maxOf(
            with(density) { 36.dp.toPx() },
            (trackHeightPx * (viewportHeightPx / estimatedContentHeightPx).toFloat()).coerceAtMost(trackHeightPx)
        )
        val maxThumbOffsetPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
        val scrollOffsetPx = (listState.firstVisibleItemIndex * averageItemHeightPx + listState.firstVisibleItemScrollOffset).toFloat()
        val maxScrollPx = (estimatedContentHeightPx - viewportHeightPx).toFloat().coerceAtLeast(1f)
        val draggedThumbOffsetPx = dragTargetIndex?.let { index ->
            if (itemCount <= 1 || maxThumbOffsetPx <= 0f) 0f else maxThumbOffsetPx * (index.toFloat() / (itemCount - 1).toFloat())
        }
        val thumbOffsetPx = draggedThumbOffsetPx ?: if (itemCount <= visibleItems.size) {
            0f
        } else {
            maxThumbOffsetPx * (scrollOffsetPx / maxScrollPx).coerceIn(0f, 1f)
        }
        val bubbleHeightPx = with(density) { 32.dp.toPx() }
        val bubbleOffsetPx = (thumbOffsetPx + (thumbHeightPx - bubbleHeightPx) / 2f)
            .coerceIn(0f, (trackHeightPx - bubbleHeightPx).coerceAtLeast(0f))
        val activeIndex = (dragTargetIndex ?: listState.firstVisibleItemIndex).coerceIn(0, itemCount - 1)
        val sectionLabel = sectionLabelForIndex(activeIndex)
        val canScroll = itemCount > visibleItems.size && maxThumbOffsetPx > 0f
        val currentCanScroll by rememberUpdatedState(canScroll)
        val currentTrackHeightPx by rememberUpdatedState(trackHeightPx)
        val currentThumbHeightPx by rememberUpdatedState(thumbHeightPx)
        val currentMaxThumbOffsetPx by rememberUpdatedState(maxThumbOffsetPx)

        fun targetIndexForTouch(trackTouchY: Float): Int {
            if (!currentCanScroll || itemCount <= 1) return 0
            val thumbTopPx = (trackTouchY - (currentThumbHeightPx / 2f)).coerceIn(0f, currentMaxThumbOffsetPx)
            val ratio = if (currentMaxThumbOffsetPx <= 0f) 0f else (thumbTopPx / currentMaxThumbOffsetPx).coerceIn(0f, 1f)
            return (ratio * (itemCount - 1)).roundToInt().coerceIn(0, itemCount - 1)
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(trackTouchWidth)
                    .pointerInput(itemCount) {
                        var scrollJob: Job? = null
                        awaitEachGesture {
                            if (!currentCanScroll) return@awaitEachGesture
                            val down = awaitFirstDown(requireUnconsumed = false)
                            indicatorVisible = true
                            down.consume()
                            try {
                                val targetIndex = targetIndexForTouch(down.position.y.coerceIn(0f, currentTrackHeightPx))
                                dragTargetIndex = targetIndex
                                scrollJob?.cancel()
                                scrollJob = scope.launch {
                                    listState.scrollToItem(targetIndex)
                                }
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed) break
                                    val moveTargetIndex = targetIndexForTouch(change.position.y.coerceIn(0f, currentTrackHeightPx))
                                    if (moveTargetIndex != dragTargetIndex) {
                                        dragTargetIndex = moveTargetIndex
                                        scrollJob?.cancel()
                                        scrollJob = scope.launch {
                                            listState.scrollToItem(moveTargetIndex)
                                        }
                                    }
                                    change.consume()
                                } while (true)
                            } finally {
                                scrollJob?.cancel()
                                dragTargetIndex = null
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxHeight()
                        .width(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(x = 0, y = thumbOffsetPx.roundToInt()) }
                        .width(10.dp)
                        .height(with(density) { thumbHeightPx.toDp() })
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.95f))
                )
            }
            if (!sectionLabel.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset {
                            IntOffset(
                                x = -with(density) { (trackTouchWidth + bubbleGapFromTrack).roundToPx() },
                                y = bubbleOffsetPx.roundToInt()
                            )
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f),
                    tonalElevation = 2.dp,
                    shadowElevation = 2.dp
                ) {
                    Text(
                        text = sectionLabel,
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
