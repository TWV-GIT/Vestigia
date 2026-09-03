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
import be.wolf.metalfinds.data.MapMarkerIconLoader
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CameraCaptureScreen(
    dao: be.wolf.metalfinds.data.FindDao,
    zoneDao: ZoneDao,
    imageDao: FindImageDao,
    findId: String?,
    onBack: () -> Unit,
    onOpenCropEditor: (CropEditorSession) -> Unit,
    onSavedFind: (String) -> Unit
) {
    val context = LocalContext.current
    var requestedCamera by rememberSaveable { mutableStateOf(false) }
    val cameraPermissionState = rememberPermissionsState(arrayOf(Manifest.permission.CAMERA), requestedCamera)

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) requestedCamera = true
    }

    var pendingPhotoUri by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCapturedUri by rememberSaveable { mutableStateOf<String?>(null) }
    var launchAttempted by rememberSaveable { mutableStateOf(false) }
    var previewGps by remember { mutableStateOf<CapturePreviewGps?>(null) }
    var previewZonePolygons by remember { mutableStateOf<List<Pair<ZoneEntity, List<ZonePoint>>>>(emptyList()) }
    var statusText by remember { mutableStateOf(context.getString(R.string.camera_status_preparing)) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val resolvedPhotoUri = CameraCaptureResultPolicy.resolvedPhotoUri(success, pendingPhotoUri)
        if (resolvedPhotoUri != null) {
            pendingCapturedUri = resolvedPhotoUri
            statusText = context.getString(R.string.camera_status_captured)
        } else {
            previewGps = null
            statusText = if (success) context.getString(R.string.camera_status_failed_invalid_uri) else context.getString(R.string.camera_status_cancelled)
            if (success) {
                launchAttempted = false
            }
        }
        pendingPhotoUri = null
    }

    LaunchedEffect(cameraPermissionState.allGranted, launchAttempted) {
        if (cameraPermissionState.allGranted && !launchAttempted) {
            launchAttempted = true
            runCatching { createTempImageUri(context) }
                .onSuccess { outputUri ->
                    pendingPhotoUri = outputUri.toString()
                    statusText = context.getString(R.string.camera_status_launching)
                    takePictureLauncher.launch(outputUri)
                }
                .onFailure {
                    pendingPhotoUri = null
                    statusText = context.getString(R.string.camera_status_prepare_failed)
                    launchAttempted = false
                }
        }
    }

    LaunchedEffect(pendingCapturedUri) {
        if (pendingCapturedUri.isNullOrBlank()) {
            previewGps = null
            previewZonePolygons = emptyList()
            return@LaunchedEffect
        }

        previewZonePolygons = zoneDao.getAll()
            .map { it to safeZoneFromStored(it.polygonDraft, it.polygonJson) }
            .filter { it.second.size >= 3 }

        LocationService.observeHighAccuracyFixes(context, intervalMillis = 1_000L).collectLatest { fix ->
            previewGps = if (fix.latitude != null && fix.longitude != null) {
                CapturePreviewGps(
                    latitude = fix.latitude,
                    longitude = fix.longitude,
                    accuracyMeters = fix.accuracyMeters
                )
            } else {
                null
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.camera_capture_title)) }) }
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (findId.isNullOrBlank()) stringResource(R.string.camera_creating_new_find) else stringResource(R.string.camera_updating_find, findId.take(8)))
            Text(statusText)

            if (!cameraPermissionState.allGranted) {
                Text(
                    when {
                        cameraPermissionState.showRationale -> stringResource(R.string.camera_permission_rationale)
                        cameraPermissionState.deniedPermanently -> stringResource(R.string.camera_permission_denied)
                        else -> stringResource(R.string.camera_permission_prompt)
                    }
                )
                Button(onClick = {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }) { Text(stringResource(R.string.camera_grant)) }
            } else {
                Text(stringResource(R.string.camera_auto_open))
                Button(onClick = {
                    launchAttempted = false
                }) { Text(stringResource(R.string.camera_retry_capture)) }
            }

            Button(onClick = onBack) { Text(stringResource(R.string.action_back)) }
        }

        val existingFindForCapture by produceState<FindEntity?>(initialValue = null, key1 = findId) {
            value = findId?.let { dao.getById(it) }
        }

        LaunchedEffect(pendingCapturedUri, existingFindForCapture) {
            val capturedUri = pendingCapturedUri ?: return@LaunchedEffect
            val isAdditionalImageCapture = existingFindForCapture != null
            onOpenCropEditor(
                CropEditorSession(
                    sourceUri = capturedUri,
                    gpsLatitude = if (isAdditionalImageCapture) null else previewGps?.latitude,
                    gpsLongitude = if (isAdditionalImageCapture) null else previewGps?.longitude,
                    gpsAccuracyMeters = if (isAdditionalImageCapture) null else previewGps?.accuracyMeters,
                    zonePolygons = if (isAdditionalImageCapture) emptyList() else previewZonePolygons,
                    showMap = !isAdditionalImageCapture,
                    onCancel = {
                        pendingCapturedUri = null
                        launchAttempted = false
                        statusText = context.getString(R.string.camera_status_cancelled_before_save)
                    },
                    onApply = { cropResult, selectedGps, selectedTimestampMillis ->
                        (context as? MainActivity)?.lifecycleScope?.launch {
                            runCatching {
                                val persistedFindId = saveFindWithPhoto(
                                    context = context,
                                    dao = dao,
                                    zoneDao = zoneDao,
                                    imageDao = imageDao,
                                    findId = findId,
                                    cropResult = cropResult,
                                    sourcePhotoUri = capturedUri,
                                    selectedGps = selectedGps,
                                    updateExistingLocation = !isAdditionalImageCapture,
                                    timestampMillis = selectedTimestampMillis
                                )
                                statusText = context.getString(R.string.camera_status_saved)
                                pendingCapturedUri = null
                                onSavedFind(CaptureNavigationPolicy.nextFindId(findId, persistedFindId))
                            }.onFailure {
                                statusText = context.getString(R.string.camera_status_save_failed)
                                launchAttempted = false
                                pendingCapturedUri = null
                            }
                        }
                    }
                )
            )
        }
    }
}

internal fun normalizedCropFromResult(cropResult: CropResultSnapshot): NormalizedCropRect? = cropResult.normalizedCrop

internal fun normalizedCropFromBounds(
    cropLeft: Int,
    cropTop: Int,
    cropWidth: Int,
    cropHeight: Int,
    wholeWidth: Int,
    wholeHeight: Int
): NormalizedCropRect? {
    val safeWholeWidth = wholeWidth.takeIf { it > 0 } ?: return null
    val safeWholeHeight = wholeHeight.takeIf { it > 0 } ?: return null
    return ImageCropPolicy.normalized(
        left = cropLeft.toFloat() / safeWholeWidth.toFloat(),
        top = cropTop.toFloat() / safeWholeHeight.toFloat(),
        width = cropWidth.toFloat() / safeWholeWidth.toFloat(),
        height = cropHeight.toFloat() / safeWholeHeight.toFloat()
    )
}

internal fun safeParseZoneDraft(zoneDraft: String): List<ZonePoint> =
    runCatching { ZonePolygon.parseDraft(zoneDraft) }.getOrDefault(emptyList())

internal fun safeZoneFromStored(zoneDraft: String?, zoneJson: String?): List<ZonePoint> =
    runCatching { ZonePolygon.fromStored(zoneDraft, zoneJson) }.getOrDefault(emptyList())

internal fun safeZoneFromJson(zoneJson: String?): List<ZonePoint> =
    runCatching { ZonePolygon.fromJson(zoneJson) }.getOrDefault(emptyList())


internal fun defaultExportFileName(format: ExportFormat): String {
    val timestamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss"))
    return "${timestamp}_Vestigia-export.${format.fileSpec().defaultExtension}"
}
internal fun formatEpochMinute(value: Long?): String {
    if (value == null) return "-"
    return runCatching {
        java.time.Instant.ofEpochMilli(value)
            .atZone(java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    }.getOrDefault("-")
}

internal fun formatEpochDate(value: Long?): String {
    if (value == null) return "-"
    return runCatching {
        java.time.Instant.ofEpochMilli(value)
            .atZone(java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    }.getOrDefault("-")
}

internal fun Context.resolveAppVersionInfo(): Pair<String, Long> {
    val packageInfo: PackageInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
    }.getOrNull()

    val versionName = packageInfo?.versionName?.takeIf { it.isNotBlank() } ?: "-"
    val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageInfo?.longVersionCode ?: 0L
    } else {
        @Suppress("DEPRECATION")
        packageInfo?.versionCode?.toLong() ?: 0L
    }

    return versionName to versionCode
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIndex = 0
    while (value >= 1024 && unitIndex < units.lastIndex) {
        value /= 1024
        unitIndex += 1
    }
    val pattern = if (value >= 10 || unitIndex == 0) "%.0f %s" else "%.1f %s"
    return pattern.format(Locale.US, value, units[unitIndex])
}

internal fun parseEpochMinute(value: String): Long? {
    val trimmed = value.trim()
    if (trimmed.isBlank() || trimmed == "-") return null
    val local = runCatching {
        java.time.LocalDateTime.parse(trimmed, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    }.getOrNull() ?: return null
    return local.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
}

internal fun limitCoordinatePrecisionInput(value: String): String {
    val trimmed = value.trim()
    val dotIndex = trimmed.indexOf('.')
    if (dotIndex < 0) return trimmed
    val integerPart = trimmed.substring(0, dotIndex + 1)
    val fraction = trimmed.substring(dotIndex + 1).take(7)
    return integerPart + fraction
}

internal fun resolveZoneName(
    latitude: Double?,
    longitude: Double?,
    zones: List<ZoneEntity>
): String = ZoneReassignmentPolicy.resolveZoneName(latitude, longitude, zones)

internal suspend fun deleteZoneAndReassignFinds(
    zoneId: String,
    zoneDao: ZoneDao,
    findDao: be.wolf.metalfinds.data.FindDao,
    updatedAt: Long
) {
    zoneDao.deleteById(zoneId)
    reassignFindZoneNames(
        findDao = findDao,
        zoneDao = zoneDao,
        updatedAt = updatedAt,
        resetReadyStatusWhenZoneBecomesUndefined = true
    )
}

internal suspend fun reassignFindZoneNames(
    findDao: be.wolf.metalfinds.data.FindDao,
    zoneDao: ZoneDao,
    updatedAt: Long,
    resetReadyStatusWhenZoneBecomesUndefined: Boolean = false
) {
    val zones = zoneDao.getAll()
    val finds = findDao.getAll()
    ZoneReassignmentPolicy.reassignFindsToZones(
        finds = finds,
        zones = zones,
        updatedAt = updatedAt,
        options = ZoneReassignmentPolicy.ReassignmentOptions(
            resetReadyStatusWhenZoneBecomesUndefined = resetReadyStatusWhenZoneBecomesUndefined
        )
    ).filter { updatedFind ->
        finds.any { original -> original.id == updatedFind.id && original != updatedFind }
    }.forEach { updatedFind ->
        findDao.upsert(updatedFind)
    }
}

internal fun createImportedFindEntity(
    id: String,
    now: Long,
    photoUri: String,
    latitude: Double?,
    longitude: Double?,
    gpsAccuracyMeters: Float?,
    timestampMillis: Long,
    zoneName: String
): FindEntity = FindEntity(
    id = id,
    createdAt = now,
    updatedAt = now,
    photoUri = photoUri,
    photoStoragePath = ImageStorageService.relativePathFromReference(photoUri),
    latitude = latitude,
    longitude = longitude,
    gpsAccuracyMeters = gpsAccuracyMeters,
    foundAt = timestampMillis,
    tagsCsv = "",
    notes = "",
    status = "draft",
    zonePolygonDraft = null,
    zonePolygonDraftJson = null,
    groupName = "",
    acquiredAt = timestampMillis,
    zoneName = zoneName
)

internal suspend fun saveFindWithPhoto(
    context: Context,
    dao: be.wolf.metalfinds.data.FindDao,
    zoneDao: ZoneDao,
    imageDao: FindImageDao,
    findId: String?,
    cropResult: CropResultSnapshot,
    sourcePhotoUri: String,
    selectedGps: CapturePreviewGps?,
    updateExistingLocation: Boolean = true,
    allowLocationFallback: Boolean = true,
    timestampMillis: Long? = null
): String {
    val now = System.currentTimeMillis()
    val effectiveTimestampMillis = timestampMillis ?: now
    val photoUri = persistImageVariant(context, cropResult.imageUri, ImageStorageService.AssetKind.DISPLAY)
    val sourceManagedUri = persistImageVariant(context, sourcePhotoUri, ImageStorageService.AssetKind.ORIGINAL)
    cleanupUnusedCapturedOrImportedSource(context, cropResult.imageUri, photoUri)
    val normalizedCrop = normalizedCropFromResult(cropResult)
    val existing = findId?.let { dao.getById(it) }
    val liveFix = if (updateExistingLocation) {
        resolveSavePhotoGps(
            selectedGps = selectedGps,
            fallbackGps = if (allowLocationFallback) {
                LocationService.getBestEffortFix(context).let { fix ->
                    if (fix.latitude != null && fix.longitude != null) {
                        CapturePreviewGps(
                            latitude = fix.latitude,
                            longitude = fix.longitude,
                            accuracyMeters = fix.accuracyMeters
                        )
                    } else {
                        null
                    }
                }
            } else {
                null
            }
        )
    } else {
        null
    }
    val roundedLatitude = liveFix?.latitude?.let { GpsFormatPolicy.roundCoordinate(it) }
    val roundedLongitude = liveFix?.longitude?.let { GpsFormatPolicy.roundCoordinate(it) }

    ImageExifService.writeGpsMetadataIfAvailable(
        context = context,
        imageUri = photoUri,
        latitude = roundedLatitude ?: existing?.latitude,
        longitude = roundedLongitude ?: existing?.longitude,
        timestampMillis = timestampMillis ?: existing?.foundAt ?: now,
        altitudeMeters = null
    )

    if (existing != null) {
        if (updateExistingLocation) {
            dao.upsert(
                existing.copy(
                    photoUri = photoUri,
                    photoStoragePath = ImageStorageService.relativePathFromReference(photoUri),
                    latitude = roundedLatitude ?: existing.latitude,
                    longitude = roundedLongitude ?: existing.longitude,
                    gpsAccuracyMeters = liveFix?.accuracyMeters ?: existing.gpsAccuracyMeters,
                    updatedAt = now
                )
            )
        }
        imageDao.upsert(
            FindImageEntity(
                id = UUID.randomUUID().toString(),
                findId = existing.id,
                imageUri = photoUri,
                storagePath = ImageStorageService.relativePathFromReference(photoUri),
                sourceImageUri = sourceManagedUri.takeIf { it != photoUri },
                cropLeft = normalizedCrop?.left,
                cropTop = normalizedCrop?.top,
                cropWidth = normalizedCrop?.width,
                cropHeight = normalizedCrop?.height,
                rotationDegrees = cropResult.rotationDegrees,
                createdAt = now,
                updatedAt = now
            )
        )
        return existing.id
    }

    val createdId = UUID.randomUUID().toString()
    val zoneName = resolveZoneName(
        latitude = roundedLatitude,
        longitude = roundedLongitude,
        zones = zoneDao.getAll()
    )
    dao.upsert(
        createImportedFindEntity(
            id = createdId,
            now = now,
            photoUri = photoUri,
            latitude = roundedLatitude,
            longitude = roundedLongitude,
            gpsAccuracyMeters = liveFix?.accuracyMeters,
            timestampMillis = effectiveTimestampMillis,
            zoneName = zoneName
        )
    )
    imageDao.upsert(
        FindImageEntity(
            id = UUID.randomUUID().toString(),
            findId = createdId,
            imageUri = photoUri,
            storagePath = ImageStorageService.relativePathFromReference(photoUri),
            sourceImageUri = sourceManagedUri.takeIf { it != photoUri },
            cropLeft = normalizedCrop?.left,
            cropTop = normalizedCrop?.top,
            cropWidth = normalizedCrop?.width,
            cropHeight = normalizedCrop?.height,
            rotationDegrees = cropResult.rotationDegrees,
            createdAt = now,
            updatedAt = now
        )
    )
    return createdId
}

internal fun sanitizeSingleTag(raw: String): String = TagPickerPolicy.sanitize(raw)

internal fun parseTagCsv(csv: String): List<String> = TagPickerPolicy.parseCsv(csv)

internal fun appendTagCsv(existingCsv: String, candidateTag: String): String =
    TagPickerPolicy.addTag(existingCsv, candidateTag)

internal fun createCenteredDotMarkerDrawable(context: Context, color: Int, sizeDp: Float = 16f): android.graphics.drawable.Drawable {
    val sizePx = (sizeDp * context.resources.displayMetrics.density).toInt().coerceAtLeast(12)
    return android.graphics.drawable.ShapeDrawable(android.graphics.drawable.shapes.OvalShape()).apply {
        intrinsicWidth = sizePx
        intrinsicHeight = sizePx
        paint.color = color
        paint.style = android.graphics.Paint.Style.FILL
        paint.isAntiAlias = true
    }
}

internal fun zonePointNumber(index: Int): Int = index + 1

internal fun zonePointNumberLabel(index: Int): String = zonePointNumber(index).toString()

internal fun createNumberedDotMarkerDrawable(
    context: Context,
    color: Int,
    label: String,
    sizeDp: Float = 24f,
    labelColor: Int = android.graphics.Color.WHITE
): android.graphics.drawable.Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (sizeDp * density).toInt().coerceAtLeast(18)
    val bitmap = android.graphics.Bitmap.createBitmap(sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val fillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = android.graphics.Paint.Style.FILL
    }
    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = labelColor
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        textSize = sizePx * when {
            label.length >= 3 -> 0.38f
            label.length == 2 -> 0.5f
            else -> 0.62f
        }
    }
    val radius = sizePx / 2f
    canvas.drawCircle(radius, radius, radius, fillPaint)
    val textY = radius - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(label, radius, textY, textPaint)
    return BitmapDrawable(context.resources, bitmap)
}

internal fun createLocationOnMarkerDrawable(
    context: Context,
    status: String? = null,
    sizeDp: Float = 24f
): android.graphics.drawable.Drawable {
    val sizePx = (sizeDp * context.resources.displayMetrics.density).toInt().coerceAtLeast(24)
    val tint = findMarkerColor(status)
    val drawable = androidx.appcompat.content.res.AppCompatResources.getDrawable(context, R.drawable.ic_location_on_marker)
        ?.mutate()
        ?.apply { setTint(tint) }
        ?: return createCenteredDotMarkerDrawable(context, tint, sizeDp = sizeDp * 0.66f)
    val bitmap = android.graphics.Bitmap.createBitmap(sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(canvas)
    return BitmapDrawable(context.resources, bitmap)
}

internal fun findMarkerColor(status: String?): Int {
    return when (status?.trim()?.lowercase()) {
        "draft" -> android.graphics.Color.rgb(0xFB, 0x8C, 0x00)
        "ready" -> android.graphics.Color.rgb(0x43, 0xA0, 0x47)
        "exported" -> android.graphics.Color.rgb(0x8E, 0x24, 0xAA)
        else -> android.graphics.Color.rgb(0xD8, 0x43, 0x15)
    }
}

/**
 * Marker icon for a find, but only if one is already decoded in memory.
 *
 * Deliberately does no I/O: the map builds its overlays on the main thread, so misses are
 * left to [MapMarkerIconLoader.load], which fills the icon in afterwards from a background
 * thread. Returning null here simply means the find keeps its pin for another moment.
 */
internal fun loadFindMarkerDrawable(context: Context, photoUri: String?): BitmapDrawable? {
    val bitmap = MapMarkerIconLoader.cached(photoUri) ?: return null
    return BitmapDrawable(context.resources, bitmap)
}

/** Marker for a group of finds collapsed together at low zoom. */
internal fun createClusterMarkerDrawable(
    context: Context,
    count: Int,
    sizeDp: Float = 34f
): android.graphics.drawable.Drawable = createNumberedDotMarkerDrawable(
    context = context,
    color = android.graphics.Color.rgb(0x6A, 0x1B, 0x9A),
    label = clusterMarkerLabel(count),
    sizeDp = sizeDp
)

internal fun clusterMarkerLabel(count: Int): String = if (count > 99) "99+" else count.toString()

internal fun openCoordinatesInGoogleMaps(context: Context, latitude: Double?, longitude: Double?) {
    if (latitude == null || longitude == null) return
    val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    }
}

internal fun shareImageUri(context: Context, rawUri: String) {
    val shareable = resolveShareableImageUri(context, rawUri)
    if (shareable == null) {
        Toast.makeText(context, context.getString(R.string.find_share_failed), Toast.LENGTH_SHORT).show()
        return
    }

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/*"
        putExtra(Intent.EXTRA_STREAM, shareable)
        clipData = ClipData.newUri(context.contentResolver, "find-image", shareable)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.export_share_chooser_title)))
    }.onFailure {
        Toast.makeText(context, context.getString(R.string.find_share_failed), Toast.LENGTH_SHORT).show()
    }
}

internal fun resolveShareableImageUri(context: Context, rawUri: String): Uri? {
    val parsed = runCatching { Uri.parse(rawUri) }.getOrNull()
    if (parsed != null && parsed.scheme.equals("content", ignoreCase = true)) {
        val mime = runCatching { context.contentResolver.getType(parsed) }.getOrNull()
        return if (
            isTrustedShareContentUri(context.packageName, parsed.scheme, parsed.authority) &&
            isImageMimeType(mime)
        ) {
            parsed
        } else {
            null
        }
    }

    val storageRelativePath = ImageStorageService.relativePathFromReference(rawUri)
    if (storageRelativePath != null) {
        val sharedCopy = runCatching {
            ImageStorageService.copyToCacheFile(context, rawUri, "share_")
        }.getOrNull()
        if (sharedCopy != null && isTrustedShareImageFile(sharedCopy, File(context.filesDir, "find-imports"), context.cacheDir)) {
            return runCatching { FileProvider.getUriForFile(context, fileProviderAuthority(context), sharedCopy) }.getOrNull()
        }
    }

    val localFile = parseLocalFileFromUriString(rawUri)
    if (localFile != null && isTrustedShareImageFile(localFile, File(context.filesDir, "find-imports"), context.cacheDir)) {
        runCatching {
            return FileProvider.getUriForFile(context, fileProviderAuthority(context), localFile)
        }

        val copied = runCatching {
            val fallbackFile = File(context.cacheDir, "share_${System.currentTimeMillis()}_${localFile.name}")
            localFile.inputStream().use { input ->
                fallbackFile.outputStream().use { output -> input.copyTo(output) }
            }
            fallbackFile
        }.getOrNull()

        if (copied != null && isTrustedShareImageFile(copied, File(context.filesDir, "find-imports"), context.cacheDir)) {
            return runCatching { FileProvider.getUriForFile(context, fileProviderAuthority(context), copied) }.getOrNull()
        }
    }

    return null
}

internal suspend fun persistImageVariant(
    context: Context,
    rawUri: String,
    assetKind: ImageStorageService.AssetKind
): String {
    return when (assetKind) {
        ImageStorageService.AssetKind.DISPLAY ->
            ImageResizeService.persistDisplayVariant(context, rawUri, "jpg").also { displayUri ->
                // Build the map marker thumbnail now, while we are already off the main
                // thread, so opening the map never has to decode a full-size photo.
                MarkerThumbnailStore.warm(context, displayUri)
            }
        ImageStorageService.AssetKind.ORIGINAL -> ImageResizeService.persistOriginalVariant(context, rawUri, "jpg")
    }
}

internal fun shouldDeleteUnusedCapturedOrImportedSource(candidateUri: String?, retainedPhotoUri: String): Boolean {
    val safeCandidate = candidateUri?.takeIf { it.isNotBlank() } ?: return false
    return safeCandidate != retainedPhotoUri
}

internal fun cleanupUnusedCapturedOrImportedSource(context: Context, candidateUri: String?, retainedPhotoUri: String) {
    if (!shouldDeleteUnusedCapturedOrImportedSource(candidateUri, retainedPhotoUri)) return
    ImageStorageService.delete(context, candidateUri)
}

internal fun importExternalImageToLocalUri(context: Context, sourceUri: Uri): String? {
    return runCatching {
        ImageStorageService.copyFromUriIntoStorage(context, sourceUri, assetKind = ImageStorageService.AssetKind.ORIGINAL)
    }.getOrNull()
}

internal data class ImportedExistingFindImageAssets(
    val displayUri: String,
    val sourceUri: String?
)

internal suspend fun importExistingFindImageAssets(context: Context, sourceUri: Uri): ImportedExistingFindImageAssets? =
    importExistingFindImageAssets(
        importOriginal = { importExternalImageToLocalUri(context, sourceUri) },
        persistDisplay = { originalUri -> persistImageVariant(context, originalUri, ImageStorageService.AssetKind.DISPLAY) }
    )

internal suspend fun importExistingFindImageAssets(
    importOriginal: suspend () -> String?,
    persistDisplay: suspend (String) -> String
): ImportedExistingFindImageAssets? {
    val originalUri = importOriginal() ?: return null
    val displayUri = persistDisplay(originalUri)
    return ImportedExistingFindImageAssets(
        displayUri = displayUri,
        sourceUri = originalUri.takeIf { it != displayUri }
    )
}

internal suspend fun importExternalDisplayImage(context: Context, sourceUri: Uri): String? {
    val originalUri = importExternalImageToLocalUri(context, sourceUri) ?: return null
    return ImageResizeService.persistDisplayVariant(context, originalUri, "jpg")
        .also { MarkerThumbnailStore.warm(context, it) }
}

internal fun createTempImageUri(context: Context): Uri {
    val photoFile = File.createTempFile(
        "find_${System.currentTimeMillis()}_",
        ".jpg",
        context.cacheDir
    )
    return FileProvider.getUriForFile(
        context,
        fileProviderAuthority(context),
        photoFile
    )
}
