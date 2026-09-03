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
import androidx.compose.runtime.snapshotFlow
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
import be.wolf.metalfinds.data.MapMarkerIconLoader
import be.wolf.metalfinds.data.MapMarkerPlan
import be.wolf.metalfinds.data.MapMarkerRenderPolicy
import be.wolf.metalfinds.data.MarkerPoint
import be.wolf.metalfinds.data.MarkerViewport
import be.wolf.metalfinds.data.TrackingHeatmapCache
import be.wolf.metalfinds.data.MarkerThumbnailStore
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.ensureActive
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
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.math.cos
import kotlin.math.roundToInt

@Composable
internal fun rememberNavigationBarBottomInsetDp(): Dp {
    val density = LocalDensity.current
    val navigationBarsBottomPx = WindowInsets.navigationBars.getBottom(density)
    return with(density) { navigationBarsBottomPx.toDp() }
}

@Composable
internal fun rememberMapWindowBottomInsetDp(): Dp {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return 0.dp
    return rememberNavigationBarBottomInsetDp()
}

@Composable
internal fun MapScreen(
    findDao: be.wolf.metalfinds.data.FindDao,
    zoneDao: ZoneDao,
    findFilterState: FindTabFilterState,
    zoneFilterState: ZoneTabFilterState,
    initialSavedViewportEncoded: String,
    onPersistViewportForReturn: (String) -> Unit,
    onPersistLastViewport: (String) -> Unit,
    onConsumedPersistedViewport: () -> Unit,
    onOpenZone: (String) -> Unit,
    onOpenFind: (String) -> Unit,
    showTrackingControl: Boolean = true,
    showTrackingDataVisibilityControl: Boolean = showTrackingControl,
    bottomInsetDp: Dp = 0.dp,
    mapWindowBottomInsetDp: Dp = 0.dp,
    showLayerControls: Boolean = true,
    mapContainerPadding: PaddingValues? = null
) {
    val context = LocalContext.current
    val trackingLogDao = remember(context) { AppDb.get(context).trackingLogDao() }
    var finds by remember { mutableStateOf(emptyList<FindEntity>()) }
    var zones by remember { mutableStateOf(emptyList<ZoneEntity>()) }
    var trackingLogs by remember { mutableStateOf(emptyList<TrackingLogEntity>()) }
    var mapFailed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        findDao.observeAll().collectLatest { finds = it }
    }
    LaunchedEffect(Unit) {
        zoneDao.observeAll().collectLatest { zones = it }
    }
    LaunchedEffect(Unit) {
        trackingLogDao.observeAll().collectLatest { trackingLogs = it }
    }

    var mapLayerState by rememberSaveable(stateSaver = MapLayerFilterState.Saver) { mutableStateOf(MapLayerFilterState()) }
    var showImageMarkers by rememberSaveable { mutableStateOf(false) }
    var isTrackingDataVisible by rememberSaveable { mutableStateOf(true) }
    var autoFitNonce by rememberSaveable { mutableStateOf(1) }
    var pendingRestoreViewportEncoded by remember(initialSavedViewportEncoded) { mutableStateOf(initialSavedViewportEncoded) }
    var lastAutoFitNonce by rememberSaveable { mutableStateOf(0) }
    val viewportRestoreAction = remember(pendingRestoreViewportEncoded, autoFitNonce, lastAutoFitNonce) {
        consumeMainMapViewportRestore(
            savedViewportEncoded = pendingRestoreViewportEncoded,
            autoFitNonce = autoFitNonce,
            lastAutoFitNonce = lastAutoFitNonce
        )
    }
    val baseLayer by MapBaseLayerPreferences.observe(context).collectAsState(initial = MapBaseLayerPreferences.get(context))
    val flandersLayersEnabled by FlandersMapLayerPreferences.observeEnabled(context).collectAsState(initial = FlandersMapLayerPreferences.isEnabled(context))
    val netherlandsLayersEnabled by NetherlandsMapLayerPreferences.observeEnabled(context).collectAsState(initial = NetherlandsMapLayerPreferences.isEnabled(context))
    val parcelsOverlayEnabled by MapParcelOverlayPreferences.observeEnabled(context).collectAsState(initial = MapParcelOverlayPreferences.isEnabled(context))
    val trackingIntervalMillis by TrackingPreferences.observeIntervalMillis(context).collectAsState(initial = TrackingPreferences.getIntervalMillis(context))
    val trackingDisplayMode by TrackingPreferences.observeDisplayMode(context).collectAsState(initial = TrackingPreferences.getDisplayMode(context))
    val trackingHeatmapTileMeters by TrackingPreferences.observeHeatmapTileMeters(context).collectAsState(initial = TrackingPreferences.getHeatmapTileMeters(context))
    val trackingHeatmapAlphaPercent by TrackingPreferences.observeTransparencyPercent(context).collectAsState(initial = TrackingPreferences.getTransparencyPercent(context))
    val trackingHeatmapColorMode by TrackingPreferences.observeHeatmapColorMode(context).collectAsState(initial = TrackingPreferences.getHeatmapColorMode(context))
    val trackingHeatmapGradientThresholds by TrackingPreferences.observeHeatmapGradientThresholds(context).collectAsState(initial = TrackingPreferences.getHeatmapGradientThresholds(context))
    val trackingTrackAlphaPercent by TrackingPreferences.observeTransparencyPercent(context).collectAsState(initial = TrackingPreferences.getTransparencyPercent(context))
    val trackingEnabled by TrackingPreferences.observeTrackingActive(context).collectAsState(initial = TrackingPreferences.isTrackingActive(context))
    val trackingServiceStatusMessage by TrackingPreferences.observeTrackingStatus(context).collectAsState(initial = TrackingPreferences.getTrackingStatus(context))
    val outsideZonesTrackingMessage = stringResource(R.string.tracking_status_outside_zones)
    val mapInlineTrackingStatusMessage = remember(trackingEnabled, trackingServiceStatusMessage, outsideZonesTrackingMessage) {
        TrackingStatusPresentationPolicy.mapInlineStatusMessage(
            trackingActive = trackingEnabled,
            serviceStatusMessage = trackingServiceStatusMessage,
            outsideZonesMessage = outsideZonesTrackingMessage
        )
    }
    val trackingForegroundPermissions = remember { TrackingPermissionPolicy.foregroundPermissions(Build.VERSION.SDK_INT).toTypedArray() }
    var trackingPermissionRequestedOnce by rememberSaveable { mutableStateOf(false) }
    var pendingTrackingStart by rememberSaveable { mutableStateOf(false) }
    var pendingTrackingStartAfterSettings by rememberSaveable { mutableStateOf(false) }
    var showTrackingBackgroundAccessDialog by rememberSaveable { mutableStateOf(false) }
    var showTrackingSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var trackingUiStatusMessage by remember { mutableStateOf<String?>(null) }
    var trackingPermissionRefreshNonce by rememberSaveable { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val trackingPermissionState = rememberPermissionsState(
        permissions = trackingForegroundPermissions,
        requestedOnce = trackingPermissionRequestedOnce,
        refreshNonce = trackingPermissionRefreshNonce
    )
    val backgroundLocationPermission = remember { TrackingPermissionPolicy.backgroundLocationPermissionOrNull(Build.VERSION.SDK_INT) }
    val hasFineLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val hasBackgroundLocation = backgroundLocationPermission?.let {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    } ?: hasFineLocation
    val backgroundAccessState = TrackingPermissionPolicy.backgroundAccessState(
        sdkInt = Build.VERSION.SDK_INT,
        hasFineLocation = hasFineLocation,
        hasBackgroundLocation = hasBackgroundLocation
    )
    val limitedTrackingMessage = if (trackingEnabled && !backgroundAccessState.canTrackReliablyWhileLocked && hasFineLocation) {
        stringResource(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                R.string.tracking_status_background_permission_required_android11
            } else {
                R.string.tracking_status_background_permission_recommended
            }
        )
    } else {
        null
    }
    val requestBackgroundLocationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            startTrackingFromUi(
                context = context,
                onStartedWithoutFullBackgroundAccess = { trackingUiStatusMessage = it }
            )
        } else {
            trackingUiStatusMessage = context.getString(R.string.tracking_status_background_permission_recommended)
        }
    }
    val requestTrackingPermissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        trackingPermissionRequestedOnce = true
        pendingTrackingStart = grants.values.all { it }
    }
    fun openTrackingAppSettings() {
        context.startActivity(
            Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
        )
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                trackingPermissionRefreshNonce += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(trackingPermissionRefreshNonce, pendingTrackingStartAfterSettings, hasBackgroundLocation, trackingEnabled) {
        if (!pendingTrackingStartAfterSettings) return@LaunchedEffect
        pendingTrackingStartAfterSettings = false
        if (hasBackgroundLocation && !trackingEnabled) {
            startTrackingFromUi(
                context = context,
                onStartedWithoutFullBackgroundAccess = { trackingUiStatusMessage = it }
            )
        } else if (!hasBackgroundLocation) {
            trackingUiStatusMessage = context.getString(R.string.tracking_status_background_permission_required_android11)
        }
    }
    LaunchedEffect(pendingTrackingStart, trackingPermissionState.allGranted, backgroundAccessState.shouldExplainUpgrade) {
        if (pendingTrackingStart && trackingPermissionState.allGranted) {
            pendingTrackingStart = false
            if (backgroundAccessState.shouldExplainUpgrade) {
                showTrackingBackgroundAccessDialog = true
            } else {
                startTrackingFromUi(
                    context = context,
                    onStartedWithoutFullBackgroundAccess = { trackingUiStatusMessage = it }
                )
            }
        }
    }
    var satelliteRequestNonce by rememberSaveable { mutableIntStateOf(0) }
    var lastOverlaySignature by remember { mutableStateOf<String?>(null) }
    var satelliteOverlay by remember { mutableStateOf<TilesOverlay?>(null) }
    var satelliteViewportSnapshot by remember { mutableStateOf<MainMapSatelliteViewportSnapshot?>(null) }
    var satelliteMapListener by remember { mutableStateOf<MapListener?>(null) }
    var satelliteCleanupScheduled by remember { mutableStateOf(false) }
    var satelliteCleanupGeneration by remember { mutableIntStateOf(0) }
    val currentUserFix = rememberCurrentUserFix()
    val supportedBaseLayers = remember(flandersLayersEnabled, netherlandsLayersEnabled) { supportedMapBaseLayers(flandersLayersEnabled, netherlandsLayersEnabled) }
    val activeBaseLayer = baseLayer.takeIf { it in supportedBaseLayers } ?: MapBaseLayer.OSM

    LaunchedEffect(flandersLayersEnabled, netherlandsLayersEnabled, activeBaseLayer, baseLayer) {
        if (activeBaseLayer != baseLayer) {
            MapBaseLayerPreferences.set(context, activeBaseLayer)
        }
    }

    val filteredZoneNames = remember(
        zones,
        zoneFilterState.tagFilter,
        zoneFilterState.excludeTagFilter,
        zoneFilterState.groupFilter,
        zoneFilterState.zoneNameFilter
    ) {
        FindZoneFilterLinkagePolicy.filteredZoneNames(
            zones = zones,
            tagFilter = zoneFilterState.tagFilter,
            excludeTagFilter = zoneFilterState.excludeTagFilter,
            groupFilter = zoneFilterState.groupFilter,
            zoneNameFilter = zoneFilterState.zoneNameFilter
        )
    }
    val filteredFinds = remember(
        finds,
        filteredZoneNames,
        findFilterState.tagFilter,
        findFilterState.excludeTagFilter,
        findFilterState.groupFilter,
        findFilterState.zoneNameFilter,
        findFilterState.startDateFilter,
        findFilterState.endDateFilter,
        findFilterState.includeDraftStatus,
        findFilterState.includeReadyStatus,
        findFilterState.includeExportedStatus,
        findFilterState.limitToFilteredZones
    ) {
        FindZoneFilterLinkagePolicy.filteredFinds(
            finds = finds,
            filteredZoneNames = filteredZoneNames,
            tagFilter = findFilterState.tagFilter,
            excludeTagFilter = findFilterState.excludeTagFilter,
            groupFilter = findFilterState.groupFilter,
            zoneNameFilter = findFilterState.zoneNameFilter,
            startDateFilter = findFilterState.startDateFilter,
            endDateFilter = findFilterState.endDateFilter,
            includeDraft = findFilterState.includeDraftStatus,
            includeReady = findFilterState.includeReadyStatus,
            includeExported = findFilterState.includeExportedStatus,
            limitToFilteredZones = findFilterState.limitToFilteredZones
        )
    }
    val filteredZones = remember(
        zones,
        zoneFilterState.tagFilter,
        zoneFilterState.excludeTagFilter,
        zoneFilterState.groupFilter,
        zoneFilterState.zoneNameFilter
    ) {
        zones.filter { zone ->
            ZoneFilterPolicy.matches(
                tagsCsv = zone.tagsCsv,
                groupName = zone.groupName,
                tagFilter = zoneFilterState.tagFilter,
                excludeTagFilter = zoneFilterState.excludeTagFilter,
                groupFilter = zoneFilterState.groupFilter,
                name = zone.name,
                nameFilter = zoneFilterState.zoneNameFilter
            )
        }
    }

    val visibleZones = if (mapLayerState.showZones) filteredZones else emptyList()
    val visibleFinds = if (mapLayerState.showFinds) filteredFinds else emptyList()

    // What the map is looking at drives which markers get built at all. The raw value is
    // written on every scroll and zoom event; the committed one lags behind it so a fling
    // does not rebuild the overlays once per frame.
    var rawMarkerViewport by remember { mutableStateOf<MarkerViewport?>(null) }
    var committedMarkerViewport by remember { mutableStateOf<MarkerViewport?>(null) }
    LaunchedEffect(Unit) {
        snapshotFlow { rawMarkerViewport }
            .collectLatest { viewport ->
                delay(MAP_VIEWPORT_SETTLE_MILLIS)
                // Panning inside the region the current plan already covers changes
                // nothing, so leave the committed viewport alone and let every overlay
                // stay exactly as it is.
                if (MapMarkerRenderPolicy.shouldReplan(committedMarkerViewport, viewport)) {
                    committedMarkerViewport = viewport
                }
            }
    }

    val markerPoints = remember(visibleFinds) {
        visibleFinds.mapNotNull { find ->
            val latitude = find.latitude ?: return@mapNotNull null
            val longitude = find.longitude ?: return@mapNotNull null
            MarkerPoint(id = find.id, latitude = latitude, longitude = longitude)
        }
    }
    val markerPlan = remember(markerPoints, committedMarkerViewport, showImageMarkers) {
        MapMarkerRenderPolicy.plan(
            points = markerPoints,
            viewport = committedMarkerViewport,
            imageMarkersEnabled = showImageMarkers
        )
    }
    val findsById = remember(visibleFinds) { visibleFinds.associateBy { it.id } }
    val renderedFinds = remember(markerPlan, findsById) {
        (markerPlan.pinIds + markerPlan.imageIds).mapNotNull { findsById[it] }
    }
    val markerIconScope = rememberCoroutineScope()
    val markerIconJob = remember { AtomicReference<Job?>(null) }
    LaunchedEffect(Unit) {
        // Keep the on-disk thumbnail cache within budget once per visit to the map.
        MarkerThumbnailStore.prune(context)
    }
    LaunchedEffect(showImageMarkers, visibleFinds) {
        // Photos taken before the thumbnail cache existed are generated on first sight,
        // which is the slow path. Sweep them in the background once image mode is on so
        // that cost is paid once instead of reappearing as the map is panned around.
        if (!showImageMarkers) return@LaunchedEffect
        delay(MARKER_THUMBNAIL_WARM_START_DELAY_MILLIS)
        warmFindMarkerThumbnails(context, visibleFinds.mapNotNull { it.photoUri })
    }

    // Parsing every zone polygon out of JSON used to happen inside the AndroidView update
    // lambda, so it ran again on every layout pass.
    val zonePoints = remember(visibleZones) {
        visibleZones
            .map { it to safeZoneFromStored(it.polygonDraft, it.polygonJson) }
            .filter { it.second.isNotEmpty() }
    }

    val renderedTrackingLogs = remember(isTrackingDataVisible, trackingLogs) {
        visibleTrackingLogs(isTrackingDataVisible, trackingLogs)
    }
    val trackingLogsByZoneId = remember(renderedTrackingLogs) { renderedTrackingLogs.groupBy { it.zoneId } }

    // Heatmap tiles are derived from every raw sample, which is far too much work to do
    // inside an overlay rebuild. They are computed off the main thread and memoised, and the
    // version counter lets the overlay rebuild pick them up once they land.
    var heatmapTilesByZone by remember { mutableStateOf(emptyMap<String, List<TrackingPolicy.HeatmapTile>>()) }
    var heatmapTilesVersion by remember { mutableIntStateOf(0) }
    val isHeatmapVisible = isTrackingDataVisible && trackingDisplayMode == TrackingDisplayMode.HEATMAP
    LaunchedEffect(zonePoints, trackingLogsByZoneId, trackingHeatmapTileMeters, isHeatmapVisible) {
        val next = if (!isHeatmapVisible) {
            emptyMap()
        } else {
            buildMap {
                zonePoints.forEach { (zone, polygon) ->
                    val zoneLogs = trackingLogsByZoneId[zone.id].orEmpty()
                    if (zoneLogs.isEmpty()) return@forEach
                    put(
                        zone.id,
                        TrackingHeatmapCache.tilesFor(
                            zoneId = zone.id,
                            logs = zoneLogs,
                            tileSizeMeters = trackingHeatmapTileMeters,
                            zonePolygon = polygon
                        )
                    )
                }
            }
        }
        if (next != heatmapTilesByZone) {
            heatmapTilesByZone = next
            heatmapTilesVersion += 1
        }
    }
    val isSatelliteOverlayActive = !flandersLayersEnabled && !netherlandsLayersEnabled && satelliteOverlay != null
    val overlaySignature = remember(visibleZones, renderedFinds, markerPlan, showImageMarkers, isTrackingDataVisible, heatmapTilesVersion, activeBaseLayer, flandersLayersEnabled, netherlandsLayersEnabled, parcelsOverlayEnabled, isSatelliteOverlayActive, renderedTrackingLogs, trackingDisplayMode, trackingHeatmapTileMeters, trackingHeatmapAlphaPercent, trackingTrackAlphaPercent, trackingHeatmapColorMode, trackingHeatmapGradientThresholds, trackingIntervalMillis) {
        buildMapOverlaySignature(visibleZones, renderedFinds) +
            "|markers=${markerPlan.signature()}" +
            "|heatmapTiles=$heatmapTilesVersion" +
            "|mode=$showImageMarkers|trackingVisible=$isTrackingDataVisible|base=${activeBaseLayer.storageValue}|flanders=$flandersLayersEnabled|netherlands=$netherlandsLayersEnabled|parcels=$parcelsOverlayEnabled|sat=$isSatelliteOverlayActive|tracking=${TrackingPolicy.buildOverlaySignature(renderedTrackingLogs, trackingDisplayMode.storageValue, trackingHeatmapTileMeters, trackingHeatmapAlphaPercent, trackingTrackAlphaPercent, trackingHeatmapColorMode.storageValue, trackingHeatmapGradientThresholds)}"
    }

    val resolvedMapContainerPadding = mapContainerPadding ?: PaddingValues(
        start = 12.dp,
        top = 0.dp,
        end = 12.dp,
        bottom = 12.dp + mapWindowBottomInsetDp
    )

    Column(modifier = Modifier.fillMaxSize()) {
        if (showLayerControls) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Place, contentDescription = stringResource(R.string.map_marker_pin_mode))
                        Switch(
                            checked = showImageMarkers,
                            onCheckedChange = { showImageMarkers = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF6A1B9A),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFF1565C0)
                            )
                        )
                        Icon(Icons.Filled.Photo, contentDescription = stringResource(R.string.map_marker_image_mode))
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = mapLayerState.showFinds,
                            onClick = {
                                mapLayerState = mapLayerState.toggleFinds()
                                pendingRestoreViewportEncoded = ""
                                onConsumedPersistedViewport()
                                autoFitNonce += 1
                            },
                            modifier = Modifier.semantics {
                                contentDescription = context.getString(R.string.map_chip_finds_a11y, filteredFinds.size, finds.size)
                            },
                            label = {
                                MapCountChipLabel(
                                    icon = { Icon(Icons.Filled.PinDrop, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    countText = stringResource(R.string.map_chip_count, filteredFinds.size, finds.size)
                                )
                            }
                        )
                        FilterChip(
                            selected = mapLayerState.showZones,
                            onClick = {
                                mapLayerState = mapLayerState.toggleZones()
                                pendingRestoreViewportEncoded = ""
                                onConsumedPersistedViewport()
                                autoFitNonce += 1
                            },
                            modifier = Modifier.semantics {
                                contentDescription = context.getString(R.string.map_chip_zones_a11y, filteredZones.size, zones.size)
                            },
                            label = {
                                MapCountChipLabel(
                                    icon = {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.ic_zone),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    countText = stringResource(R.string.map_chip_count, filteredZones.size, zones.size)
                                )
                            }
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(resolvedMapContainerPadding),
            shape = RoundedCornerShape(12.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))) {
                if (mapFailed) {
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.map_unavailable))
                        Text(stringResource(R.string.map_unavailable_counts, visibleZones.size, visibleFinds.size))
                    }
                } else {
                    val mapView = rememberMapViewWithLifecycle() {
                        controller.setZoom(12.0)
                        controller.setCenter(GeoPoint(50.0, 4.0))
                    }
                    DisposableEffect(mapView) {
                        val listener = object : MapListener {
                            override fun onScroll(event: ScrollEvent?): Boolean {
                                onPersistLastViewport(MainMapViewportState.from(mapView).encode())
                                rawMarkerViewport = mapView.markerViewportOrNull()
                                return false
                            }

                            override fun onZoom(event: ZoomEvent?): Boolean {
                                onPersistLastViewport(MainMapViewportState.from(mapView).encode())
                                rawMarkerViewport = mapView.markerViewportOrNull()
                                return false
                            }
                        }
                        mapView.addMapListener(listener)
                        onDispose { mapView.removeMapListener(listener) }
                    }
                    LaunchedEffect(mapView) {
                        // The map reports no usable bounds until it has been laid out, and
                        // the first fit happens after that, so seed the viewport once it can
                        // actually answer.
                        while (!hasUsableMainMapSize(mapView.width, mapView.height)) {
                            delay(MAP_VIEWPORT_LAYOUT_POLL_MILLIS)
                        }
                        rawMarkerViewport = mapView.markerViewportOrNull()
                    }
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { _ -> mapView },
                        onRelease = { it.onDetach() },
                        update = { mapView ->
                            runCatching {
                                applyConfiguredTileSource(mapView, activeBaseLayer, parcelsEnabled = (flandersLayersEnabled || netherlandsLayersEnabled) && parcelsOverlayEnabled, parcelSource = if (netherlandsLayersEnabled && (activeBaseLayer == MapBaseLayer.NL_ORTHOPHOTO || activeBaseLayer == MapBaseLayer.NL_BRT || activeBaseLayer == MapBaseLayer.NL_HILLSHADE || !flandersLayersEnabled)) RasterMapSources.netherlandsParcels else RasterMapSources.parcels)

                                if (!flandersLayersEnabled && !netherlandsLayersEnabled) {
                                    ensureSatelliteOverlay(
                                        context = context,
                                        mapView = mapView,
                                        satelliteRequestNonce = satelliteRequestNonce,
                                        satelliteOverlay = satelliteOverlay,
                                        satelliteMapListener = satelliteMapListener,
                                        isSatelliteCleanupScheduled = { satelliteCleanupScheduled },
                                        onSatelliteCleanupScheduledChange = { satelliteCleanupScheduled = it },
                                        onSatelliteRequestNonceChange = { satelliteRequestNonce = it },
                                        onSatelliteOverlayChange = { satelliteOverlay = it },
                                        onSatelliteViewportSnapshotChange = { satelliteViewportSnapshot = it },
                                        onSatelliteMapListenerChange = { satelliteMapListener = it },
                                        currentSatelliteCleanupGeneration = { satelliteCleanupGeneration },
                                        onSatelliteCleanupGenerationChange = { satelliteCleanupGeneration = it },
                                        diagnosticsLabel = "Main map"
                                    )
                                } else if (satelliteOverlay != null || satelliteRequestNonce != 0) {
                                    satelliteRequestNonce = 0
                                    clearSatelliteOverlay(mapView, satelliteOverlay, satelliteMapListener)
                                    satelliteOverlay = null
                                    satelliteViewportSnapshot = null
                                    satelliteMapListener = null
                                    satelliteCleanupScheduled = false
                                }

                                val restoredViewport = viewportRestoreAction.viewport
                                if (pendingRestoreViewportEncoded != viewportRestoreAction.nextSavedViewportEncoded) {
                                    pendingRestoreViewportEncoded = viewportRestoreAction.nextSavedViewportEncoded
                                    if (viewportRestoreAction.nextSavedViewportEncoded.isBlank()) onConsumedPersistedViewport()
                                }
                                if (lastAutoFitNonce != viewportRestoreAction.nextLastAutoFitNonce) {
                                    lastAutoFitNonce = viewportRestoreAction.nextLastAutoFitNonce
                                }
                                if (restoredViewport != null) {
                                    restoreMainMapViewportDeferred(mapView, restoredViewport) {
                                        onPersistLastViewport(it.encode())
                                        rawMarkerViewport = mapView.markerViewportOrNull()
                                    }
                                }

                                val allPoints = zonePoints.flatMap { it.second } + visibleFinds.mapNotNull { find ->
                                    val lat = find.latitude ?: return@mapNotNull null
                                    val lon = find.longitude ?: return@mapNotNull null
                                    ZonePoint(lat, lon)
                                }

                                if (lastOverlaySignature != overlaySignature) {
                                    mapView.overlays.removeAll { it !== satelliteOverlay && !isConfiguredBaseLayerOverlay(it) }

                                    zonePoints.forEach { (zone, points) ->
                                        val captureZoneTap: () -> Unit = {
                                            val capture = captureMainMapViewportForReturn(
                                                pendingRestoreViewportEncoded = pendingRestoreViewportEncoded,
                                                capturedViewportEncoded = MainMapViewportState.from(mapView).encode()
                                            )
                                            pendingRestoreViewportEncoded = capture.nextPendingRestoreViewportEncoded
                                            onPersistViewportForReturn(capture.persistedViewportEncoded)
                                            onOpenZone(zone.id)
                                        }
                                        val zoneLogs = trackingLogsByZoneId[zone.id].orEmpty()
                                        if (trackingDisplayMode == TrackingDisplayMode.HEATMAP && zoneLogs.isNotEmpty()) {
                                            heatmapTilesByZone[zone.id].orEmpty().forEach { tile ->
                                                val tileColor = TrackingPolicy.resolveHeatmapColor(tile, trackingHeatmapColorMode, trackingHeatmapGradientThresholds)
                                                val tilePolygon = Polygon().apply {
                                                    this.points = tile.corners.map { GeoPoint(it.latitude, it.longitude) }
                                                    val alpha = TrackingPolicy.resolveHeatmapTileAlpha(
                                                        tile = tile,
                                                        alphaPercent = trackingHeatmapAlphaPercent,
                                                        colorMode = trackingHeatmapColorMode
                                                    )
                                                    fillPaint.color = TrackingPolicy.withAlpha(tileColor, alpha)
                                                    outlinePaint.color = TrackingPolicy.withAlpha(tileColor, alpha.coerceAtLeast(40))
                                                    outlinePaint.strokeWidth = 2f
                                                    setOnClickListener { _, _, _ ->
                                                        captureZoneTap()
                                                        true
                                                    }
                                                }
                                                mapView.overlays.add(tilePolygon)
                                            }
                                            val outline = Polygon().apply {
                                                this.points = points.map { GeoPoint(it.latitude, it.longitude) }
                                                fillPaint.color = android.graphics.Color.TRANSPARENT
                                                outlinePaint.color = android.graphics.Color.rgb(0x15, 0x65, 0xC0)
                                                outlinePaint.strokeWidth = 4f
                                                setOnClickListener { _, _, _ ->
                                                    captureZoneTap()
                                                    true
                                                }
                                            }
                                            mapView.overlays.add(outline)
                                        } else {
                                            val polygon = Polygon().apply {
                                                this.points = points.map { GeoPoint(it.latitude, it.longitude) }
                                                fillPaint.color = android.graphics.Color.argb(0x26, 0x21, 0x96, 0xF3)
                                                outlinePaint.color = android.graphics.Color.rgb(0x15, 0x65, 0xC0)
                                                outlinePaint.strokeWidth = 4f
                                                setOnClickListener { _, _, _ ->
                                                    captureZoneTap()
                                                    true
                                                }
                                            }
                                            mapView.overlays.add(polygon)
                                        }

                                        if (trackingDisplayMode == TrackingDisplayMode.TRACK && zoneLogs.isNotEmpty()) {
                                            val trackColor = TrackingPolicy.resolveTrackColor(trackingTrackAlphaPercent)
                                            val trackSegments = TrackingPolicy.buildTrackSegments(zoneLogs)
                                            trackSegments.forEach { segment ->
                                                mapView.overlays.add(
                                                    Polyline(mapView).apply {
                                                        setPoints(segment.map { GeoPoint(it.latitude, it.longitude) })
                                                        outlinePaint.color = trackColor
                                                        outlinePaint.strokeWidth = 5f
                                                    }
                                                )
                                            }
                                            mapView.overlays.add(
                                                TrackingDotsOverlay(
                                                    positions = trackingDotPositions(trackSegments),
                                                    color = trackColor,
                                                    radiusPx = TRACK_DOT_RADIUS_DP * mapView.context.resources.displayMetrics.density,
                                                    onTap = { captureZoneTap() }
                                                )
                                            )
                                        }
                                    }
                                    mapView.overlays.add(ZoneLabelsOverlay(buildZoneLabels(zonePoints, maxLabels = 18)))

                                    markerPlan.clusters.forEach { cluster ->
                                        mapView.overlays.add(Marker(mapView).apply {
                                            position = GeoPoint(cluster.latitude, cluster.longitude)
                                            title = context.getString(R.string.map_marker_cluster_title, cluster.size)
                                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                            icon = createClusterMarkerDrawable(mapView.context, cluster.size)
                                            setOnMarkerClickListener { tappedMarker, tappedMapView ->
                                                tappedMapView.controller.animateTo(
                                                    tappedMarker.position,
                                                    tappedMapView.zoomLevelDouble + MAP_CLUSTER_ZOOM_STEP,
                                                    MAP_CLUSTER_ZOOM_ANIMATION_MILLIS
                                                )
                                                true
                                            }
                                        })
                                    }

                                    val imageMarkerIds = markerPlan.imageIds.toHashSet()
                                    val pendingPhotoIcons = mutableListOf<Pair<Marker, String>>()
                                    renderedFinds.forEach { find ->
                                        val lat = find.latitude ?: return@forEach
                                        val lon = find.longitude ?: return@forEach
                                        val photoUri = find.photoUri?.takeIf { it.isNotBlank() }
                                        val wantsPhotoIcon = find.id in imageMarkerIds && photoUri != null
                                        val marker = Marker(mapView).apply {
                                            position = GeoPoint(lat, lon)
                                            title = context.getString(R.string.map_marker_find_title, find.id.take(8), find.status)
                                            subDescription = context.getString(R.string.map_marker_find_subtitle, find.groupName.ifBlank { "-" }, formatEpochMinute(find.acquiredAt))
                                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                            // Parenthesised deliberately: without them the elvis binds to the
                                            // else branch and a photo-less find in image mode gets no icon.
                                            icon = (if (wantsPhotoIcon) loadFindMarkerDrawable(context, photoUri) else null)
                                                ?: createLocationOnMarkerDrawable(context, status = find.status, sizeDp = 48f)
                                            setOnMarkerClickListener { _, _ ->
                                                val capture = captureMainMapViewportForReturn(
                                                    pendingRestoreViewportEncoded = pendingRestoreViewportEncoded,
                                                    capturedViewportEncoded = MainMapViewportState.from(mapView).encode()
                                                )
                                                pendingRestoreViewportEncoded = capture.nextPendingRestoreViewportEncoded
                                                onPersistViewportForReturn(capture.persistedViewportEncoded)
                                                onOpenFind(find.id)
                                                true
                                            }
                                        }
                                        if (wantsPhotoIcon && MapMarkerIconLoader.cached(photoUri) == null) {
                                            pendingPhotoIcons.add(marker to photoUri!!)
                                        }
                                        mapView.overlays.add(marker)
                                    }

                                    // Photos that were not already in memory are loaded off the
                                    // main thread and swapped in as they arrive, so the map stays
                                    // interactive instead of blocking on a batch of decodes.
                                    val nextMarkerIconJob = if (pendingPhotoIcons.isEmpty()) {
                                        null
                                    } else {
                                        val targets = pendingPhotoIcons.toList()
                                        markerIconScope.launch {
                                            applyFindMarkerPhotoIcons(context, mapView, targets)
                                        }
                                    }
                                    markerIconJob.getAndSet(nextMarkerIconJob)?.cancel()

                                    lastOverlaySignature = overlaySignature
                                }

                                if (shouldApplyMainMapAutoFit(hasPoints = allPoints.isNotEmpty(), autoFitNonce = autoFitNonce, lastAutoFitNonce = lastAutoFitNonce, restoredViewport = restoredViewport)) {
                                    applyMainMapViewport(mapView, allPoints) { onPersistLastViewport(it.encode()) }
                                    rawMarkerViewport = mapView.markerViewportOrNull()
                                    lastAutoFitNonce = autoFitNonce
                                }

                                syncCurrentLocationOverlay(mapView, currentUserFix)
                                mapView.invalidate()
                            }.onFailure {
                                logMapDiagnostics("MapScreen update failed overlaySignature=$overlaySignature", it)
                                mapFailed = true
                            }
                        }
                    )

                    if (showTrackingSettingsDialog) {
                        TrackingSettingsDialog(
                            onDismiss = { showTrackingSettingsDialog = false },
                            trackingIntervalMillis = trackingIntervalMillis,
                            trackingDisplayMode = trackingDisplayMode,
                            trackingHeatmapColorMode = trackingHeatmapColorMode,
                            trackingHeatmapGradientThresholds = trackingHeatmapGradientThresholds,
                            trackingHeatmapTileMeters = trackingHeatmapTileMeters,
                            trackingHeatmapAlphaPercent = trackingHeatmapAlphaPercent,
                            trackingTrackAlphaPercent = trackingTrackAlphaPercent,
                            onIntervalSecondsChange = { TrackingPreferences.setIntervalMillis(context, TrackingSettingsPolicy.intervalMillisFromSeconds(it)) },
                            onDisplayModeChange = { TrackingPreferences.setDisplayMode(context, it) },
                            onHeatmapColorModeChange = { TrackingPreferences.setHeatmapColorMode(context, it) },
                            onHeatmapGradientThresholdsChange = { TrackingPreferences.setHeatmapGradientThresholds(context, it) },
                            onHeatmapTileMetersChange = { TrackingPreferences.setHeatmapTileMeters(context, it) },
                            onTransparencyPercentChange = { TrackingPreferences.setTransparencyPercent(context, it) }
                        )
                    }

                    if (showTrackingBackgroundAccessDialog) {
                        AlertDialog(
                            onDismissRequest = { showTrackingBackgroundAccessDialog = false },
                            title = { Text(stringResource(R.string.tracking_background_dialog_title)) },
                            text = {
                                Text(
                                    stringResource(
                                        if (backgroundAccessState.requestType == TrackingPermissionPolicy.BackgroundAccessRequestType.APP_SETTINGS) {
                                            R.string.tracking_background_dialog_message_android11
                                        } else {
                                            R.string.tracking_background_dialog_message_android10
                                        }
                                    )
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showTrackingBackgroundAccessDialog = false
                                        when (backgroundAccessState.requestType) {
                                            TrackingPermissionPolicy.BackgroundAccessRequestType.RUNTIME_PERMISSION -> {
                                                backgroundLocationPermission?.let(requestBackgroundLocationLauncher::launch)
                                            }
                                            TrackingPermissionPolicy.BackgroundAccessRequestType.APP_SETTINGS -> {
                                                pendingTrackingStartAfterSettings = true
                                                openTrackingAppSettings()
                                            }
                                            TrackingPermissionPolicy.BackgroundAccessRequestType.NONE -> {
                                                startTrackingFromUi(
                                                    context = context,
                                                    onStartedWithoutFullBackgroundAccess = { trackingUiStatusMessage = it }
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Text(
                                        stringResource(
                                            if (backgroundAccessState.requestType == TrackingPermissionPolicy.BackgroundAccessRequestType.APP_SETTINGS) {
                                                R.string.tracking_background_dialog_open_settings
                                            } else {
                                                R.string.tracking_background_dialog_allow_all_time
                                            }
                                        )
                                    )
                                }
                            },
                            dismissButton = {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { showTrackingBackgroundAccessDialog = false }) {
                                        Text(stringResource(android.R.string.cancel))
                                    }
                                    TextButton(
                                        onClick = {
                                            showTrackingBackgroundAccessDialog = false
                                            startTrackingFromUi(
                                                context = context,
                                                onStartedWithoutFullBackgroundAccess = { trackingUiStatusMessage = it }
                                            )
                                        }
                                    ) {
                                        Text(stringResource(R.string.tracking_background_dialog_start_limited))
                                    }
                                }
                            }
                        )
                    }

                    MapSharedChrome(
                        isSatelliteOverlayActive = isSatelliteOverlayActive,
                        currentUserFix = currentUserFix,
                        baseLayer = activeBaseLayer,
                        flandersEnabled = flandersLayersEnabled,
                        netherlandsEnabled = netherlandsLayersEnabled,
                        parcelsEnabled = parcelsOverlayEnabled,
                        bottomOverlayInset = bottomInsetDp,
                        topStartControls = if (showTrackingControl || showTrackingDataVisibilityControl) {
                            {
                                if (showTrackingControl) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        MapChromeButton(
                                            onClick = {
                                                if (trackingEnabled) {
                                                    trackingUiStatusMessage = null
                                                    pendingTrackingStartAfterSettings = false
                                                    TrackingForegroundServiceController.stop(context)
                                                } else if (!trackingPermissionState.allGranted) {
                                                    pendingTrackingStart = false
                                                    requestTrackingPermissionsLauncher.launch(trackingForegroundPermissions)
                                                } else if (backgroundAccessState.shouldExplainUpgrade) {
                                                    showTrackingBackgroundAccessDialog = true
                                                } else {
                                                    startTrackingFromUi(
                                                        context = context,
                                                        onStartedWithoutFullBackgroundAccess = { trackingUiStatusMessage = it }
                                                    )
                                                }
                                            },
                                            size = 48.dp,
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (trackingEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                            contentColor = if (trackingEnabled) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurface
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_tracking_conversion_path),
                                                contentDescription = stringResource(R.string.cd_toggle_tracking),
                                                tint = if (trackingEnabled) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                                if (showTrackingDataVisibilityControl) {
                                    MapChromeButton(
                                        onClick = { isTrackingDataVisible = !isTrackingDataVisible },
                                        size = 48.dp,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isTrackingDataVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            contentDescription = if (isTrackingDataVisible) {
                                                stringResource(R.string.cd_hide_tracking_data)
                                            } else {
                                                stringResource(R.string.cd_show_tracking_data)
                                            },
                                            tint = if (isTrackingDataVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                if (showTrackingControl) {
                                    listOfNotNull(limitedTrackingMessage, trackingUiStatusMessage, mapInlineTrackingStatusMessage)
                                        .distinct()
                                        .forEach { message ->
                                            Text(
                                                message,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier
                                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                            )
                                        }
                                }
                            }
                        } else null,
                        onBaseLayerSelected = if (flandersLayersEnabled || netherlandsLayersEnabled) {
                            { selectedLayer ->
                                MapBaseLayerPreferences.set(context, selectedLayer)
                            }
                        } else null,
                        onParcelsEnabledChange = if (flandersLayersEnabled || netherlandsLayersEnabled) {
                            { enabled -> MapParcelOverlayPreferences.setEnabled(context, enabled) }
                        } else null,
                        onSatelliteToggle = if (!flandersLayersEnabled && !netherlandsLayersEnabled) {
                            {
                                if (isSatelliteOverlayActive) {
                                    satelliteRequestNonce = 0
                                } else if (BuildConfig.MAPTILER_API_KEY.isNotBlank()) {
                                    satelliteRequestNonce += 1
                                }
                            }
                        } else null,
                        onCenterOnMe = {
                            val latitude = currentUserFix?.latitude ?: return@MapSharedChrome
                            val longitude = currentUserFix.longitude ?: return@MapSharedChrome
                            applyMapHorizontalSpan(mapView, latitude, longitude, 500.0)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MapCountChipLabel(
    icon: @Composable () -> Unit,
    countText: String
) {
    val dividerIndex = countText.indexOf('/')
    val compactCountText = if (dividerIndex > 0 && dividerIndex < countText.lastIndex) {
        countText.substring(0, dividerIndex) to countText.substring(dividerIndex)
    } else {
        null
    }

    SubcomposeLayout { constraints ->
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val singleLinePlaceables = subcompose("singleLine") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                icon()
                Text(countText, softWrap = false)
            }
        }.map { it.measure(looseConstraints) }

        val singleLineWidth = singleLinePlaceables.maxOfOrNull { it.width } ?: 0
        val useSingleLine = compactCountText == null || constraints.maxWidth == Constraints.Infinity || singleLineWidth <= constraints.maxWidth

        val placeables = if (useSingleLine) {
            singleLinePlaceables
        } else {
            val topLine = compactCountText!!.first
            val bottomLine = compactCountText.second
            subcompose("twoLine") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    icon()
                    Column {
                        Text(topLine, softWrap = false)
                        Text(bottomLine, softWrap = false)
                    }
                }
            }.map { it.measure(looseConstraints) }
        }

        val width = placeables.maxOfOrNull { it.width }?.coerceIn(constraints.minWidth, constraints.maxWidth) ?: constraints.minWidth
        val height = placeables.maxOfOrNull { it.height }?.coerceIn(constraints.minHeight, constraints.maxHeight) ?: constraints.minHeight

        layout(width, height) {
            placeables.forEach { it.placeRelative(0, 0) }
        }
    }
}

internal data class MainMapViewportPlan(
    val bounds: BoundingBox?,
    val center: GeoPoint?,
    val zoom: Double?
)

internal fun mainMapViewportPlan(points: List<ZonePoint>): MainMapViewportPlan? {
    if (points.isEmpty()) return null

    val maxLat = points.maxOf { it.latitude }
    val maxLon = points.maxOf { it.longitude }
    val minLat = points.minOf { it.latitude }
    val minLon = points.minOf { it.longitude }
    val latSpan = maxLat - minLat
    val lonSpan = maxLon - minLon

    return if (points.size == 1 || maxOf(latSpan, lonSpan) <= MAP_SINGLE_POINT_SPAN_THRESHOLD_DEGREES) {
        MainMapViewportPlan(
            bounds = null,
            center = GeoPoint((maxLat + minLat) / 2.0, (maxLon + minLon) / 2.0),
            zoom = MAP_SINGLE_POINT_ZOOM
        )
    } else {
        MainMapViewportPlan(
            bounds = BoundingBox(maxLat, maxLon, minLat, minLon),
            center = null,
            zoom = null
        )
    }
}

internal data class MainMapViewportRestoreAction(
    val viewport: MainMapViewportState?,
    val nextSavedViewportEncoded: String,
    val nextLastAutoFitNonce: Int
)

internal data class MainMapViewportNavigationCapture(
    val nextPendingRestoreViewportEncoded: String,
    val persistedViewportEncoded: String
)

internal data class MainMapViewportState(
    val centerLatitude: Double,
    val centerLongitude: Double,
    val zoom: Double
) {
    companion object {
        fun from(mapView: MapView): MainMapViewportState {
            val center = mapView.mapCenter as? GeoPoint ?: GeoPoint(50.0, 4.0)
            return MainMapViewportState(
                centerLatitude = center.latitude,
                centerLongitude = center.longitude,
                zoom = mapView.zoomLevelDouble
            )
        }

        fun decodeOrNull(value: String): MainMapViewportState? {
            val parts = value.split('|')
            if (parts.size != 3) return null
            val centerLatitude = parts[0].toDoubleOrNull() ?: return null
            val centerLongitude = parts[1].toDoubleOrNull() ?: return null
            val zoom = parts[2].toDoubleOrNull() ?: return null
            return MainMapViewportState(centerLatitude, centerLongitude, zoom)
        }
    }

    fun encode(): String = listOf(centerLatitude, centerLongitude, zoom).joinToString("|")
}

internal fun preferredMainMapViewportEncoded(
    persistedViewportEncoded: String,
    lastViewportEncoded: String
): String = if (persistedViewportEncoded.isNotBlank()) persistedViewportEncoded else lastViewportEncoded

internal fun updateArmedMainMapViewportEncoded(
    currentArmedViewportEncoded: String,
    persistedViewportEncoded: String,
    shouldArmRestore: Boolean
): String = if (shouldArmRestore) persistedViewportEncoded else currentArmedViewportEncoded

internal fun captureMainMapViewportForReturn(
    pendingRestoreViewportEncoded: String,
    capturedViewportEncoded: String
): MainMapViewportNavigationCapture = MainMapViewportNavigationCapture(
    nextPendingRestoreViewportEncoded = pendingRestoreViewportEncoded,
    persistedViewportEncoded = capturedViewportEncoded
)

internal fun nextMainMapViewportRestoreAction(savedViewportEncoded: String): MainMapViewportRestoreAction {
    if (savedViewportEncoded.isBlank()) {
        return MainMapViewportRestoreAction(
            viewport = null,
            nextSavedViewportEncoded = savedViewportEncoded,
            nextLastAutoFitNonce = 0
        )
    }
    return MainMapViewportRestoreAction(
        viewport = MainMapViewportState.decodeOrNull(savedViewportEncoded),
        nextSavedViewportEncoded = "",
        nextLastAutoFitNonce = 0
    )
}

internal fun consumeMainMapViewportRestore(
    savedViewportEncoded: String,
    autoFitNonce: Int,
    lastAutoFitNonce: Int
): MainMapViewportRestoreAction {
    val restoreAction = nextMainMapViewportRestoreAction(savedViewportEncoded)
    return restoreAction.copy(
        nextLastAutoFitNonce = if (restoreAction.viewport != null) autoFitNonce else lastAutoFitNonce
    )
}

internal fun shouldApplyMainMapAutoFit(
    hasPoints: Boolean,
    autoFitNonce: Int,
    lastAutoFitNonce: Int,
    restoredViewport: MainMapViewportState?
): Boolean = hasPoints && autoFitNonce != lastAutoFitNonce && restoredViewport == null

internal fun hasUsableMainMapSize(width: Int, height: Int): Boolean = width > 0 && height > 0

internal fun restoreMainMapViewportDeferred(
    mapView: MapView,
    viewport: MainMapViewportState,
    onViewportApplied: (MainMapViewportState) -> Unit = {}
) {
    mapView.post {
        mapView.doOnLayout {
            if (!hasUsableMainMapSize(mapView.width, mapView.height)) {
                restoreMainMapViewportDeferred(mapView, viewport, onViewportApplied)
                return@doOnLayout
            }
            mapView.controller.setCenter(GeoPoint(viewport.centerLatitude, viewport.centerLongitude))
            mapView.controller.setZoom(viewport.zoom)
            onViewportApplied(viewport)
            mapView.invalidate()
        }
    }
}

internal fun applyMainMapViewport(
    mapView: MapView,
    points: List<ZonePoint>,
    onViewportApplied: (MainMapViewportState) -> Unit = {}
) {
    val plan = mainMapViewportPlan(points) ?: return
    when {
        plan.bounds != null -> {
            mapView.zoomToBoundingBox(plan.bounds, true, 80)
            if (mapView.zoomLevelDouble > MAP_AUTO_FIT_MAX_ZOOM) {
                mapView.controller.setZoom(MAP_AUTO_FIT_MAX_ZOOM)
            }
        }
        plan.center != null && plan.zoom != null -> {
            mapView.controller.setCenter(plan.center)
            mapView.controller.setZoom(plan.zoom)
        }
    }
    onViewportApplied(MainMapViewportState.from(mapView))
}

internal fun buildMapOverlaySignature(
    visibleZones: List<ZoneEntity>,
    visibleFinds: List<FindEntity>
): String {
    val zonePart = visibleZones
        .asSequence()
        .sortedBy { it.id }
        .joinToString(separator = "|") { zone ->
            "${zone.id}:${zone.polygonDraft}:${zone.polygonJson}"
        }
    val findPart = visibleFinds
        .asSequence()
        .sortedBy { it.id }
        .joinToString(separator = "|") { find ->
            "${find.id}:${find.latitude}:${find.longitude}:${find.status}:${find.groupName}:${find.acquiredAt}"
        }
    return "z[$zonePart]-f[$findPart]"
}


/** How long the map must sit still before marker overlays are rebuilt for a new viewport. */
internal const val MAP_VIEWPORT_SETTLE_MILLIS = 220L

/** Poll interval while waiting for the map to report a usable size. */
private const val MAP_VIEWPORT_LAYOUT_POLL_MILLIS = 32L

/** Zoom levels gained by tapping a cluster. */
internal const val MAP_CLUSTER_ZOOM_STEP = 2.0

private const val MAP_CLUSTER_ZOOM_ANIMATION_MILLIS = 400L

/** Photo icons are swapped in this many at a time so the map redraws progressively. */
private const val MARKER_ICON_BATCH_SIZE = 6

/**
 * Current map bounds as a [MarkerViewport], or null while the map has no usable size.
 */
internal fun MapView.markerViewportOrNull(): MarkerViewport? {
    if (!hasUsableMainMapSize(width, height)) return null
    val box = runCatching { boundingBox }.getOrNull() ?: return null
    val viewport = MarkerViewport(
        minLatitude = box.latSouth,
        maxLatitude = box.latNorth,
        minLongitude = box.lonWest,
        maxLongitude = box.lonEast,
        zoom = zoomLevelDouble
    )
    return viewport.takeIf { !it.isDegenerate }
}

/**
 * Loads photo icons for [targets] in the background and applies them on the main thread.
 *
 * Work is batched so the map redraws as results arrive rather than after the last one, and
 * each batch is decoded with a little parallelism because the cost is I/O plus decode.
 * Cancelling the job stops further work; icons already applied simply stay.
 */
internal suspend fun applyFindMarkerPhotoIcons(
    context: Context,
    mapView: MapView,
    targets: List<Pair<Marker, String>>
) {
    targets.chunked(MARKER_ICON_BATCH_SIZE).forEach { batch ->
        coroutineContext.ensureActive()
        val loaded = coroutineScope {
            batch.map { (marker, photoUri) ->
                async(Dispatchers.IO) { marker to MapMarkerIconLoader.load(context, photoUri) }
            }.awaitAll()
        }
        withContext(Dispatchers.Main) {
            var changed = false
            loaded.forEach { (marker, bitmap) ->
                if (bitmap == null || bitmap.isRecycled) return@forEach
                marker.icon = BitmapDrawable(context.resources, bitmap)
                changed = true
            }
            if (changed) mapView.invalidate()
        }
    }
}

/** Lead time before background thumbnail warming starts, to let visible markers win the race. */
private const val MARKER_THUMBNAIL_WARM_START_DELAY_MILLIS = 1_500L

/** Background warming stays deliberately narrow so it does not starve the visible markers. */
private const val MARKER_THUMBNAIL_WARM_CONCURRENCY = 2

/**
 * Generates any missing marker thumbnails in the background.
 *
 * Photos that already have one cost a single file check, so repeat sweeps are almost free.
 */
internal suspend fun warmFindMarkerThumbnails(context: Context, photoUris: List<String?>) {
    photoUris
        .mapNotNull { it?.takeIf { uri -> uri.isNotBlank() } }
        .distinct()
        .chunked(MARKER_THUMBNAIL_WARM_CONCURRENCY)
        .forEach { chunk ->
            coroutineContext.ensureActive()
            coroutineScope {
                chunk.map { photoUri ->
                    async(Dispatchers.IO) { MarkerThumbnailStore.warm(context, photoUri) }
                }.awaitAll()
            }
        }
}

/** Drawn radius of a single tracking sample dot. */
private const val TRACK_DOT_RADIUS_DP = 3f
