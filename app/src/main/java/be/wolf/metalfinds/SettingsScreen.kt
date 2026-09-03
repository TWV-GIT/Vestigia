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
import androidx.compose.foundation.shape.CircleShape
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

@Composable
internal fun SettingsScreen(
    db: AppDb
) {
    val context = LocalContext.current
    // Temporary release gating: the language selector and image-storage picker were
    // requested to be hidden for this release, but their backing state/services stay
    // intact so they can be re-enabled without rebuilding that functionality.
    var photoSizeOption by remember { mutableStateOf(PhotoSizePreferences.get(context)) }
    var showPhotoSizeDialog by remember { mutableStateOf(false) }
    var showResizeExistingPhotosDialog by remember { mutableStateOf(false) }
    var resizeExistingPhotosBusy by remember { mutableStateOf(false) }
    var resizeExistingPhotosSummary by remember { mutableStateOf<ExistingImageResizeSummary?>(null) }
    var backupFeedback by remember { mutableStateOf<String?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    var backupProgressText by remember { mutableStateOf<String?>(null) }
    var pendingBackupFile by remember { mutableStateOf<File?>(null) }
    var pendingBackupSummary by remember { mutableStateOf<be.wolf.metalfinds.data.BackupExportSummary?>(null) }
    var cacheFeedback by remember { mutableStateOf<String?>(null) }
    var clearDataFeedback by remember { mutableStateOf<String?>(null) }
    var showClearCacheConfirmation by remember { mutableStateOf(false) }
    var showClearDataWarning by remember { mutableStateOf(false) }
    var showClearDataFinalConfirmation by remember { mutableStateOf(false) }
    var clearDataAcknowledged by rememberSaveable { mutableStateOf(false) }
    var clearDataTypedConfirmation by rememberSaveable { mutableStateOf("") }
    var isClearingUserContent by remember { mutableStateOf(false) }
    var showRestoreOptions by remember { mutableStateOf(false) }
    var showRestoreReplaceWarning by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var restoreMode by remember { mutableStateOf(BackupRestoreMode.MERGE) }
    var conflictPolicy by remember { mutableStateOf(BackupConflictPolicy.KEEP_EXISTING) }
    var cacheRefreshNonce by remember { mutableIntStateOf(0) }
    var storageRootLabel by remember { mutableStateOf(ImageStorageService.displayLabel(context)) }
    var isChangingStorageRoot by remember { mutableStateOf(false) }
    var maintenanceReport by remember { mutableStateOf<be.wolf.metalfinds.data.MediaMaintenanceService.MaintenanceReport?>(null) }
    var maintenanceFeedback by remember { mutableStateOf<String?>(null) }
    var maintenanceBusy by remember { mutableStateOf(false) }
    var showMaintenanceCleanupConfirmation by remember { mutableStateOf(false) }
    var showTrackingSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var settingsInfoDialog by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var regionalMapLayerSelection by remember { mutableStateOf(RegionalMapLayerPreferences.getSelection(context)) }
    val trackingIntervalMillis by TrackingPreferences.observeIntervalMillis(context).collectAsState(initial = TrackingPreferences.getIntervalMillis(context))
    val trackingDisplayMode by TrackingPreferences.observeDisplayMode(context).collectAsState(initial = TrackingPreferences.getDisplayMode(context))
    val trackingHeatmapTileMeters by TrackingPreferences.observeHeatmapTileMeters(context).collectAsState(initial = TrackingPreferences.getHeatmapTileMeters(context))
    val trackingHeatmapAlphaPercent by TrackingPreferences.observeTransparencyPercent(context).collectAsState(initial = TrackingPreferences.getTransparencyPercent(context))
    val trackingHeatmapColorMode by TrackingPreferences.observeHeatmapColorMode(context).collectAsState(initial = TrackingPreferences.getHeatmapColorMode(context))
    val trackingHeatmapGradientThresholds by TrackingPreferences.observeHeatmapGradientThresholds(context).collectAsState(initial = TrackingPreferences.getHeatmapGradientThresholds(context))
    val trackingTrackAlphaPercent by TrackingPreferences.observeTransparencyPercent(context).collectAsState(initial = TrackingPreferences.getTransparencyPercent(context))
    val (appVersionName, appVersionCode) = remember {
        context.resolveAppVersionInfo()
    }
    val cachedMapDataBytes by produceState(initialValue = 0L, context, cacheRefreshNonce) {
        value = withContext(Dispatchers.IO) {
            mapTileCacheSizeBytes(context)
        }
    }
    val localContentBytes by produceState(initialValue = 0L, context, cacheRefreshNonce) {
        value = withContext(Dispatchers.IO) {
            AppDataResetService.estimateUserContentBytes(context, db)
        }
    }

    settingsInfoDialog?.let { (titleRes, messageRes) ->
        AlertDialog(
            onDismissRequest = { settingsInfoDialog = null },
            title = { Text(stringResource(titleRes)) },
            text = { Text(stringResource(messageRes)) },
            confirmButton = {
                TextButton(onClick = { settingsInfoDialog = null }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showPhotoSizeDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoSizeDialog = false },
            title = { Text(stringResource(R.string.settings_photo_size_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        stringResource(R.string.settings_photo_size_dialog_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PhotoSizeOption.entries.forEach { option ->
                            val title = when (option) {
                                PhotoSizeOption.ORIGINAL -> context.getString(R.string.settings_photo_size_original)
                                PhotoSizeOption.LARGE -> context.getString(R.string.settings_photo_size_large)
                                PhotoSizeOption.MEDIUM -> context.getString(R.string.settings_photo_size_medium)
                                PhotoSizeOption.SMALL -> context.getString(R.string.settings_photo_size_small)
                            }
                            val supporting = when (option) {
                                PhotoSizeOption.ORIGINAL -> context.getString(R.string.settings_photo_size_original_supporting)
                                PhotoSizeOption.LARGE -> context.getString(R.string.settings_photo_size_large_supporting)
                                PhotoSizeOption.MEDIUM -> context.getString(R.string.settings_photo_size_medium_supporting)
                                PhotoSizeOption.SMALL -> context.getString(R.string.settings_photo_size_small_supporting)
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (photoSizeOption == option) {
                                            showPhotoSizeDialog = false
                                        } else {
                                            photoSizeOption = option
                                            PhotoSizePreferences.set(context, option)
                                            showPhotoSizeDialog = false
                                            if (option != PhotoSizeOption.ORIGINAL) {
                                                showResizeExistingPhotosDialog = true
                                            } else {
                                                resizeExistingPhotosSummary = null
                                            }
                                        }
                                    },
                                shape = MaterialTheme.shapes.medium,
                                tonalElevation = if (photoSizeOption == option) 3.dp else 0.dp,
                                color = if (photoSizeOption == option) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = photoSizeOption == option,
                                        onClick = null
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            supporting,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhotoSizeDialog = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        )
    }

    if (showResizeExistingPhotosDialog) {
        AlertDialog(
            onDismissRequest = { if (!resizeExistingPhotosBusy) showResizeExistingPhotosDialog = false },
            title = { Text(stringResource(R.string.settings_photo_size_resize_existing_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_photo_size_resize_existing_message))
                    Text(stringResource(R.string.settings_photo_size_resize_existing_warning), style = MaterialTheme.typography.bodySmall)
                    if (resizeExistingPhotosBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !resizeExistingPhotosBusy,
                    onClick = { showResizeExistingPhotosDialog = false }
                ) {
                    Text(stringResource(R.string.settings_photo_size_future_only_action))
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !resizeExistingPhotosBusy,
                    onClick = {
                        (context as? MainActivity)?.lifecycleScope?.launch {
                            resizeExistingPhotosBusy = true
                            resizeExistingPhotosSummary = ExistingImageResizeService.resizeAllDisplayImages(context, db, photoSizeOption)
                            resizeExistingPhotosBusy = false
                            showResizeExistingPhotosDialog = false
                        }
                    }
                ) {
                    Text(stringResource(R.string.settings_photo_size_resize_database_action))
                }
            }
        )
    }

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

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val preparedBackupFile = pendingBackupFile
        val preparedSummary = pendingBackupSummary
        if (uri == null || preparedBackupFile == null || preparedSummary == null) {
            preparedBackupFile?.delete()
            pendingBackupFile = null
            pendingBackupSummary = null
            backupFeedback = context.getString(R.string.feedback_export_canceled)
            backupBusy = false
            backupProgressText = null
            return@rememberLauncherForActivityResult
        }
        (context as? MainActivity)?.lifecycleScope?.launch {
            backupBusy = true
            backupProgressText = context.getString(R.string.export_phase_saving_file)
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        preparedBackupFile.inputStream().use { input -> input.copyTo(output) }
                    } ?: error("Unable to open backup destination")
                }
                backupFeedback = context.getString(
                    R.string.feedback_backup_export_success,
                    preparedSummary.findCount,
                    preparedSummary.zoneCount,
                    preparedSummary.imageCount,
                    preparedSummary.assetCount
                )
            }.onFailure { ex ->
                backupFeedback = backupExportFeedbackMessage(context, ex)
            }
            preparedBackupFile.delete()
            pendingBackupFile = null
            pendingBackupSummary = null
            backupBusy = false
            backupProgressText = null
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            backupFeedback = context.getString(R.string.feedback_import_canceled)
            return@rememberLauncherForActivityResult
        }
        pendingRestoreUri = uri
        showRestoreOptions = true
    }

    val storageRootLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            (context as? MainActivity)?.lifecycleScope?.launch {
                isChangingStorageRoot = true
                val result = runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                    withContext(Dispatchers.IO) {
                        val rootId = java.util.UUID.randomUUID().toString()
                        be.wolf.metalfinds.data.StorageRootChangeService.changeRoot(
                            context = context,
                            db = db,
                            target = be.wolf.metalfinds.data.StorageRootChangeService.RootTarget(rootId = rootId, treeUri = uri)
                        )
                    }
                }
                result.onSuccess { changeResult ->
                    when (changeResult) {
                        is be.wolf.metalfinds.data.StorageRootChangeService.ChangeResult.Success -> {
                            storageRootLabel = changeResult.newRootLabel
                            backupFeedback = context.getString(
                                R.string.settings_image_storage_change_success,
                                changeResult.counts.moved,
                                changeResult.counts.skipped,
                                changeResult.counts.failed,
                                changeResult.counts.retainedForSafety
                            )
                        }
                        is be.wolf.metalfinds.data.StorageRootChangeService.ChangeResult.Failure -> {
                            backupFeedback = context.getString(
                                R.string.settings_image_storage_change_failed,
                                changeResult.counts.moved,
                                changeResult.counts.skipped,
                                changeResult.counts.failed,
                                changeResult.message
                            )
                        }
                    }
                }.onFailure { ex ->
                    backupFeedback = context.getString(
                        R.string.settings_image_storage_change_failed,
                        0,
                        0,
                        0,
                        ex.message ?: context.getString(R.string.unknown_error)
                    )
                }
                isChangingStorageRoot = false
            }
        }
    }

    if (showRestoreOptions) {
        fun launchBackupRestore(selectedUri: Uri?) {
            if (selectedUri != null) {
                (context as? MainActivity)?.lifecycleScope?.launch {
                    backupBusy = true
                    backupFeedback = null
                    backupProgressText = context.getString(R.string.backup_phase_loading_restore)
                    runCatching {
                        val summary = ZipBackupService.importFromUri(
                            context = context,
                            db = db,
                            sourceUri = selectedUri,
                            options = BackupRestoreOptions(
                                mode = restoreMode,
                                conflictPolicy = conflictPolicy
                            ),
                            onProgress = { phase ->
                                withContext(Dispatchers.Main) {
                                    backupProgressText = context.getString(
                                        when (phase) {
                                            BackupRestorePhase.LOADING_BACKUP -> R.string.backup_phase_loading_restore
                                            BackupRestorePhase.CLEARING_EXISTING_DATA -> R.string.backup_phase_clearing_existing_data
                                            BackupRestorePhase.RESTORING_ZONES -> R.string.backup_phase_restoring_zones
                                            BackupRestorePhase.RESTORING_FINDS -> R.string.backup_phase_restoring_finds
                                            BackupRestorePhase.RESTORING_IMAGES -> R.string.backup_phase_restoring_images
                                            BackupRestorePhase.REGENERATING_PREVIEWS -> R.string.backup_phase_regenerating_previews
                                            BackupRestorePhase.FINALIZING -> R.string.backup_phase_finalizing_restore
                                        }
                                    )
                                }
                            }
                        )
                        backupFeedback = context.getString(
                            R.string.feedback_backup_import_success,
                            summary.findsInserted + summary.findsUpdated,
                            summary.zonesInserted + summary.zonesUpdated,
                            summary.imageRecordsInserted + summary.imageRecordsUpdated,
                            summary.previewRegeneratedCount
                        )
                    }.onFailure { ex ->
                        backupFeedback = context.getString(
                            R.string.feedback_import_failed,
                            ex.message ?: context.getString(R.string.unknown_error)
                        )
                    }
                    backupBusy = false
                    backupProgressText = null
                }
            }
        }

        AlertDialog(
            onDismissRequest = {
                showRestoreOptions = false
                showRestoreReplaceWarning = false
                pendingRestoreUri = null
            },
            title = { Text(stringResource(R.string.settings_restore_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.settings_restore_dialog_message))
                    Text(stringResource(R.string.settings_restore_mode_title), style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = restoreMode == BackupRestoreMode.MERGE,
                            onClick = { restoreMode = BackupRestoreMode.MERGE },
                            label = { Text(stringResource(R.string.settings_restore_mode_merge)) }
                        )
                        FilterChip(
                            selected = restoreMode == BackupRestoreMode.REPLACE,
                            onClick = { restoreMode = BackupRestoreMode.REPLACE },
                            label = { Text(stringResource(R.string.settings_restore_mode_replace)) }
                        )
                    }
                    if (restoreMode == BackupRestoreMode.MERGE) {
                        Text(stringResource(R.string.settings_restore_conflict_title), style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = conflictPolicy == BackupConflictPolicy.KEEP_EXISTING,
                                onClick = { conflictPolicy = BackupConflictPolicy.KEEP_EXISTING },
                                label = { Text(stringResource(R.string.settings_restore_conflict_keep_existing)) }
                            )
                            FilterChip(
                                selected = conflictPolicy == BackupConflictPolicy.USE_IMPORTED,
                                onClick = { conflictPolicy = BackupConflictPolicy.USE_IMPORTED },
                                label = { Text(stringResource(R.string.settings_restore_conflict_use_imported)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val selectedUri = pendingRestoreUri
                        if (restoreMode == BackupRestoreMode.REPLACE) {
                            showRestoreReplaceWarning = true
                        } else {
                            showRestoreOptions = false
                            pendingRestoreUri = null
                            launchBackupRestore(selectedUri)
                        }
                    }
                ) {
                    Text(stringResource(R.string.settings_restore_action))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showRestoreOptions = false
                        showRestoreReplaceWarning = false
                        pendingRestoreUri = null
                    }
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )

        if (showRestoreReplaceWarning) {
            AlertDialog(
                onDismissRequest = { showRestoreReplaceWarning = false },
                title = { Text(stringResource(R.string.settings_restore_replace_warning_title)) },
                text = { Text(stringResource(R.string.settings_restore_replace_warning_message)) },
                confirmButton = {
                    Button(onClick = {
                        val selectedUri = pendingRestoreUri
                        showRestoreReplaceWarning = false
                        showRestoreOptions = false
                        pendingRestoreUri = null
                        launchBackupRestore(selectedUri)
                    }) { Text(stringResource(R.string.settings_clear_data_continue_action)) }
                },
                dismissButton = {
                    OutlinedButton(onClick = { showRestoreReplaceWarning = false }) { Text(stringResource(android.R.string.cancel)) }
                }
            )
        }
    }

    if (showClearCacheConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearCacheConfirmation = false },
            title = { Text(stringResource(R.string.settings_map_cache_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.settings_map_cache_confirm_message,
                        formatBytes(cachedMapDataBytes)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearCacheConfirmation = false
                        (context as? MainActivity)?.lifecycleScope?.launch {
                            val cleared = withContext(Dispatchers.IO) { clearMapTileCache(context) }
                            cacheRefreshNonce += 1
                            cacheFeedback = if (cleared) {
                                context.getString(R.string.settings_map_cache_cleared)
                            } else {
                                context.getString(R.string.settings_map_cache_clear_failed)
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.settings_map_cache_clear_action))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearCacheConfirmation = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    if (showMaintenanceCleanupConfirmation) {
        val report = maintenanceReport
        AlertDialog(
            onDismissRequest = {
                if (!maintenanceBusy) {
                    showMaintenanceCleanupConfirmation = false
                }
            },
            title = { Text(stringResource(R.string.settings_maintenance_cleanup_title)) },
            text = {
                Text(
                    if (report == null) {
                        stringResource(R.string.settings_maintenance_scan_first)
                    } else {
                        stringResource(
                            R.string.settings_maintenance_cleanup_message,
                            report.orphanedImageRows.size,
                            report.orphanedManagedFiles.size,
                            report.staleSourceImageRefs.size,
                            report.legacyReferenceCount,
                            report.legacyZonePreviewRefs,
                            report.legacyFindPhotoRefs.size,
                            report.legacyImageFileRefs.size,
                            report.legacySourceImageRefs.size
                        )
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val currentReport = maintenanceReport ?: return@Button
                        maintenanceBusy = true
                        (context as? MainActivity)?.lifecycleScope?.launch {
                            try {
                                val summary = withContext(Dispatchers.IO) {
                                    be.wolf.metalfinds.data.MediaMaintenanceService.cleanup(context, db, currentReport)
                                }
                                maintenanceFeedback = context.getString(
                                    R.string.settings_maintenance_cleanup_done,
                                    summary.deletedImageRows,
                                    summary.deletedManagedFiles,
                                    summary.clearedSourceImageRefs,
                                    if (summary.normalizedLegacyRefs) context.getString(R.string.yes) else context.getString(R.string.no),
                                    summary.legacyUpgradeResult?.resolvedCount ?: 0,
                                    summary.legacyUpgradeResult?.unresolvedCount ?: 0
                                )
                                maintenanceReport = withContext(Dispatchers.IO) {
                                    be.wolf.metalfinds.data.MediaMaintenanceService.scan(context, db)
                                }
                                cacheRefreshNonce += 1
                            } catch (ex: Exception) {
                                maintenanceFeedback = ex.message ?: context.getString(R.string.unknown_error)
                            }
                            maintenanceBusy = false
                            showMaintenanceCleanupConfirmation = false
                        }
                    },
                    enabled = !maintenanceBusy && report != null
                ) {
                    Text(stringResource(R.string.settings_maintenance_cleanup_action))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showMaintenanceCleanupConfirmation = false },
                    enabled = !maintenanceBusy
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    if (showClearDataWarning) {
        AlertDialog(
            onDismissRequest = { showClearDataWarning = false },
            title = { Text(stringResource(R.string.settings_clear_data_warning_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_clear_data_warning_message))
                    Text(stringResource(R.string.settings_clear_data_warning_scope))
                    Text(stringResource(R.string.settings_clear_data_warning_preferences))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDataWarning = false
                        clearDataAcknowledged = false
                        clearDataTypedConfirmation = ""
                        showClearDataFinalConfirmation = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.settings_clear_data_continue_action))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearDataWarning = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    if (showClearDataFinalConfirmation) {
        val clearActionEnabled = AppDataResetConfirmationPolicy.isDestructiveActionEnabled(
            acknowledgeIrreversibleDelete = clearDataAcknowledged,
            typedConfirmation = clearDataTypedConfirmation,
            isRunning = isClearingUserContent
        )
        AlertDialog(
            onDismissRequest = {
                if (!isClearingUserContent) {
                    showClearDataFinalConfirmation = false
                }
            },
            title = { Text(stringResource(R.string.settings_clear_data_final_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.settings_clear_data_final_message))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = clearDataAcknowledged,
                                enabled = !isClearingUserContent,
                                onValueChange = { clearDataAcknowledged = it }
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = clearDataAcknowledged,
                            onCheckedChange = null,
                            enabled = !isClearingUserContent
                        )
                        Text(stringResource(R.string.settings_clear_data_checkbox_label))
                    }
                    OutlinedTextField(
                        value = clearDataTypedConfirmation,
                        onValueChange = { clearDataTypedConfirmation = it },
                        enabled = !isClearingUserContent,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.settings_clear_data_type_label)) },
                        placeholder = { Text(AppDataResetConfirmationPolicy.REQUIRED_CONFIRMATION_TEXT) },
                        supportingText = {
                            Text(
                                stringResource(
                                    R.string.settings_clear_data_type_supporting,
                                    AppDataResetConfirmationPolicy.REQUIRED_CONFIRMATION_TEXT
                                )
                            )
                        },
                        singleLine = true
                    )
                    if (isClearingUserContent) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        (context as? MainActivity)?.lifecycleScope?.launch {
                            isClearingUserContent = true
                            val cleared = runCatching {
                                withContext(Dispatchers.IO) {
                                    AppDataResetService.clearUserContent(context, db)
                                }
                            }
                            isClearingUserContent = false
                            cacheRefreshNonce += 1
                            showClearDataFinalConfirmation = false
                            clearDataAcknowledged = false
                            clearDataTypedConfirmation = ""
                            clearDataFeedback = if (cleared.isSuccess) {
                                context.getString(R.string.settings_clear_data_success)
                            } else {
                                context.getString(
                                    R.string.settings_clear_data_failed,
                                    cleared.exceptionOrNull()?.message ?: context.getString(R.string.unknown_error)
                                )
                            }
                        }
                    },
                    enabled = clearActionEnabled,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.settings_clear_data_confirm_action))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showClearDataFinalConfirmation = false },
                    enabled = !isClearingUserContent
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }


    Column(modifier = Modifier.mainTabScreenContainer()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Temporary release gating: the old language selector UI was intentionally removed
            // from this screen for the release. Re-enable it by restoring the previous
            // language dropdown block above this photo-size card.

            Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsSectionHeader(
                    icon = Icons.Filled.SettingsBackupRestore,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    title = stringResource(R.string.settings_backup_restore_title),
                    onInfoClick = {
                        settingsInfoDialog = R.string.settings_backup_restore_title to R.string.settings_backup_restore_info
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            (context as? MainActivity)?.lifecycleScope?.launch {
                                backupBusy = true
                                backupProgressText = context.getString(R.string.backup_phase_exporting_zip)
                                backupFeedback = null
                                pendingBackupFile?.delete()
                                pendingBackupFile = null
                                pendingBackupSummary = null
                                runCatching {
                                    val tempBackupFile = withContext(Dispatchers.IO) {
                                        File.createTempFile("vestigia-backup-", ".zip", context.cacheDir)
                                    }
                                    val summary = ZipBackupService.exportToFile(context, db, tempBackupFile)
                                    pendingBackupFile = tempBackupFile
                                    pendingBackupSummary = summary
                                    backupProgressText = context.getString(R.string.backup_phase_choose_save_location)
                                    exportLauncher.launch("vestigia-backup-${System.currentTimeMillis()}.zip")
                                }.onFailure { ex ->
                                    pendingBackupFile?.delete()
                                    pendingBackupFile = null
                                    pendingBackupSummary = null
                                    backupFeedback = backupExportFeedbackMessage(context, ex)
                                    backupBusy = false
                                    backupProgressText = null
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !backupBusy
                    ) {
                        Icon(Icons.Filled.Archive, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.export_backup))
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                        modifier = Modifier.weight(1f),
                        enabled = !backupBusy,
                        colors = dialogPrimaryActionButtonColors(),
                        border = dialogPrimaryActionButtonBorder()
                    ) {
                        Icon(Icons.Filled.Unarchive, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.import_backup))
                    }
                }
                if (backupBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                backupProgressText?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
                backupFeedback?.takeIf { it.isNotBlank() }?.let {
                    SettingsFeedbackBanner(message = it)
                }
            }
        }

        // Active release UI: photo size stays visible.
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsSectionHeader(
                    icon = Icons.Filled.Photo,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    title = stringResource(R.string.settings_photo_size_title),
                    onInfoClick = {
                        settingsInfoDialog = R.string.settings_photo_size_title to R.string.settings_photo_size_info
                    }
                )

                val selectedPhotoSizeLabel = when (photoSizeOption) {
                    PhotoSizeOption.ORIGINAL -> stringResource(R.string.settings_photo_size_original)
                    PhotoSizeOption.LARGE -> stringResource(R.string.settings_photo_size_large)
                    PhotoSizeOption.MEDIUM -> stringResource(R.string.settings_photo_size_medium)
                    PhotoSizeOption.SMALL -> stringResource(R.string.settings_photo_size_small)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedPhotoSizeLabel,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Button(
                        onClick = { showPhotoSizeDialog = true }
                    ) {
                        Text("Change size")
                    }
                }

                resizeExistingPhotosSummary?.let { summary ->
                    SettingsFeedbackBanner(
                        message = stringResource(
                            R.string.settings_photo_size_resize_summary,
                            summary.scannedCount,
                            summary.resizedCount,
                            summary.failedCount
                        ),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsSectionHeader(
                    icon = Icons.Filled.Map,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    title = stringResource(R.string.settings_regional_layers_title),
                    onInfoClick = {
                        settingsInfoDialog = R.string.settings_regional_layers_title to R.string.settings_regional_layers_info
                    }
                )
                Text(stringResource(R.string.settings_regional_layers_summary), style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val regionalOptions = listOf(
                        Triple(RegionalMapLayerPreferences.Selection.NONE, stringResource(R.string.settings_regional_layers_none), null),
                        Triple(RegionalMapLayerPreferences.Selection.FLANDERS, stringResource(R.string.settings_regional_layers_flanders), R.drawable.ic_region_flanders),
                        Triple(RegionalMapLayerPreferences.Selection.NETHERLANDS, stringResource(R.string.settings_regional_layers_netherlands), R.drawable.ic_region_netherlands)
                    )
                    regionalOptions.forEach { (selection, label, iconRes) ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = label }
                                .clickable {
                                    regionalMapLayerSelection = selection
                                    RegionalMapLayerPreferences.setSelection(context, selection)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = regionalMapLayerSelection == selection,
                                onClick = {
                                    regionalMapLayerSelection = selection
                                    RegionalMapLayerPreferences.setSelection(context, selection)
                                }
                            )
                            if (iconRes != null) {
                                Image(
                                    painter = painterResource(iconRes),
                                    contentDescription = label,
                                    modifier = Modifier.size(24.dp),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsSectionHeader(
                    icon = Icons.Filled.AccessTime,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    title = stringResource(R.string.settings_tracking_title),
                    onInfoClick = {
                        settingsInfoDialog = R.string.settings_tracking_title to R.string.settings_tracking_info
                    }
                )
                Text(stringResource(R.string.settings_tracking_summary), style = MaterialTheme.typography.bodyMedium)
                Text(
                    trackingSettingsSummaryText(
                        context = context,
                        intervalMillis = trackingIntervalMillis,
                        displayMode = trackingDisplayMode,
                        heatmapColorMode = trackingHeatmapColorMode,
                        heatmapTileMeters = trackingHeatmapTileMeters,
                        heatmapAlphaPercent = trackingHeatmapAlphaPercent,
                        trackAlphaPercent = trackingTrackAlphaPercent
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = { showTrackingSettingsDialog = true }) {
                    Icon(Icons.Filled.Settings, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.settings_tracking_open_dialog_action))
                }
            }
        }

        if (false) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.settings_image_storage_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.settings_image_storage_description), style = MaterialTheme.typography.bodySmall)
                    Text(storageRootLabel, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsSectionHeader(
                    icon = Icons.Filled.Construction,
                    iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                    title = stringResource(R.string.settings_maintenance_title),
                    onInfoClick = {
                        settingsInfoDialog = R.string.settings_maintenance_title to R.string.settings_maintenance_info
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            maintenanceBusy = true
                            maintenanceFeedback = null
                            (context as? MainActivity)?.lifecycleScope?.launch {
                                val result = runCatching {
                                    withContext(Dispatchers.IO) {
                                        be.wolf.metalfinds.data.MediaMaintenanceService.scan(context, db)
                                    }
                                }
                                maintenanceReport = result.getOrNull()
                                maintenanceFeedback = result.exceptionOrNull()?.message
                                maintenanceBusy = false
                            }
                        },
                        enabled = !maintenanceBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.settings_maintenance_scan_action))
                    }
                    OutlinedButton(
                        onClick = { showMaintenanceCleanupConfirmation = true },
                        enabled = !maintenanceBusy && (maintenanceReport?.hasCleanupActions == true),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Construction, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.settings_maintenance_cleanup_action))
                    }
                }
                if (maintenanceBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                maintenanceReport?.let { report ->
                    SettingsFeedbackBanner(
                        message = stringResource(
                            R.string.settings_maintenance_report_summary,
                            report.missingReferencedFileCount,
                            report.orphanedImageRows.size,
                            report.orphanedManagedFiles.size,
                            report.legacyReferenceCount,
                            report.staleSourceImageRefs.size
                        ),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (report.hasCleanupActions) {
                        Text(
                            stringResource(R.string.settings_maintenance_cleanup_available),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                maintenanceFeedback?.takeIf { it.isNotBlank() }?.let {
                    SettingsFeedbackBanner(message = it)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsSectionHeader(
                    icon = Icons.Filled.Delete,
                    iconContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                    iconTint = MaterialTheme.colorScheme.error,
                    title = stringResource(R.string.settings_clear_data_title),
                    titleColor = MaterialTheme.colorScheme.onErrorContainer,
                    onInfoClick = {
                        settingsInfoDialog = R.string.settings_clear_data_title to R.string.settings_clear_data_info
                    }
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(stringResource(R.string.settings_map_cache_size, formatBytes(cachedMapDataBytes)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                        Text(stringResource(R.string.settings_clear_data_size, formatBytes(localContentBytes)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(onClick = { showClearCacheConfirmation = true }, enabled = cachedMapDataBytes > 0L, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_map_cache_clear_short_action))
                    }
                    Button(
                        onClick = {
                            clearDataFeedback = null
                            showClearDataWarning = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.settings_clear_data_short_action))
                    }
                }
                cacheFeedback?.takeIf { it.isNotBlank() }?.let {
                    SettingsFeedbackBanner(message = it, containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                clearDataFeedback?.takeIf { it.isNotBlank() }?.let {
                    SettingsFeedbackBanner(message = it, containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f), contentColor = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.mipmap.ic_launcher),
                        contentDescription = stringResource(R.string.about_app_icon_cd),
                        modifier = Modifier.size(56.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SettingsSectionHeader(
                            icon = Icons.Filled.Info,
                            iconContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            title = stringResource(R.string.about_title)
                        )
                        Text(stringResource(R.string.about_developer, "Thomas-Wolf"), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.about_website, "verdonckt.com"), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.about_version, appVersionName, appVersionCode.toString()), style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.verdonckt.com/vestigia/"))
                                    context.startActivity(intent)
                                }
                            }
                        ) { Text(stringResource(R.string.about_open_website)) }
                    }
                }
            }

            Spacer(Modifier.height(MainTabBottomContentPadding))
        }
    }
}

@Composable
internal fun SettingsSectionHeader(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    title: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    onInfoClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = MaterialTheme.shapes.small, color = iconContainerColor) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(6.dp).size(16.dp), tint = iconTint)
        }
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = titleColor)
        onInfoClick?.let { action ->
            IconButton(onClick = action, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Filled.Info,
                    contentDescription = stringResource(R.string.settings_info_content_description),
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun SettingsFeedbackBanner(
    message: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = containerColor) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = contentColor)
        }
    }
}

@Composable
internal fun SettingsHintText(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(shape = MaterialTheme.shapes.medium, color = containerColor) {
        Text(text = text, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), style = MaterialTheme.typography.bodySmall, color = contentColor)
    }
}

internal fun backupExportFeedbackMessage(context: Context, error: Throwable): String =
    when (BackupExportFailurePolicy.classify(error)) {
        BackupExportFailurePolicy.Reason.MISSING_ASSET -> context.getString(R.string.feedback_backup_export_missing_assets_cleanup)
        BackupExportFailurePolicy.Reason.OTHER -> context.getString(
            R.string.feedback_export_failed,
            error.message ?: context.getString(R.string.unknown_error)
        )
    }

internal fun trackingDisplayModeLabel(context: Context, mode: TrackingDisplayMode): String = when (mode) {
    TrackingDisplayMode.HEATMAP -> context.getString(R.string.settings_tracking_display_mode_heatmap)
    TrackingDisplayMode.TRACK -> context.getString(R.string.settings_tracking_display_mode_track)
}

internal fun trackingHeatmapColorModeLabel(context: Context, mode: TrackingHeatmapColorMode): String = when (mode) {
    TrackingHeatmapColorMode.SINGLE_COLOR -> context.getString(R.string.settings_tracking_heatmap_color_mode_single)
    TrackingHeatmapColorMode.GRADIENT -> context.getString(R.string.settings_tracking_heatmap_color_mode_gradient)
}

internal fun trackingSettingsSummaryText(
    context: Context,
    intervalMillis: Long,
    displayMode: TrackingDisplayMode,
    heatmapColorMode: TrackingHeatmapColorMode,
    heatmapTileMeters: Int,
    heatmapAlphaPercent: Int,
    trackAlphaPercent: Int
): String = buildString {
    append(TrackingPolicy.formatIntervalLabel(intervalMillis))
    append(" • ")
    append(trackingDisplayModeLabel(context, displayMode))
    when (displayMode) {
        TrackingDisplayMode.HEATMAP -> {
            append(" • ")
            append(trackingHeatmapColorModeLabel(context, heatmapColorMode))
            append(" • ")
            append("${heatmapTileMeters} m")
            append(" • ")
            append("${heatmapAlphaPercent}%")
        }
        TrackingDisplayMode.TRACK -> {
            append(" • ")
            append("${trackAlphaPercent}%")
        }
    }
}

@Composable
internal fun TrackingSettingsDialog(
    onDismiss: () -> Unit,
    trackingIntervalMillis: Long,
    trackingDisplayMode: TrackingDisplayMode,
    trackingHeatmapColorMode: TrackingHeatmapColorMode,
    trackingHeatmapGradientThresholds: TrackingSettingsPolicy.HeatmapGradientThresholds,
    trackingHeatmapTileMeters: Int,
    trackingHeatmapAlphaPercent: Int,
    trackingTrackAlphaPercent: Int,
    onIntervalSecondsChange: (Int) -> Unit,
    onDisplayModeChange: (TrackingDisplayMode) -> Unit,
    onHeatmapColorModeChange: (TrackingHeatmapColorMode) -> Unit,
    onHeatmapGradientThresholdsChange: (TrackingSettingsPolicy.HeatmapGradientThresholds) -> Unit,
    onHeatmapTileMetersChange: (Int) -> Unit,
    onTransparencyPercentChange: (Int) -> Unit
) {
    // Full-screen page sharing the filter/batch chrome (header with title + live summary + close,
    // scrolling body, pinned action bar). Tracking settings are applied live as they change, so the
    // action bar is a single Done that just closes.
    AppBottomSheet(
        title = stringResource(R.string.settings_tracking_dialog_title),
        subtitle = trackingSettingsSummaryText(
            context = LocalContext.current,
            intervalMillis = trackingIntervalMillis,
            displayMode = trackingDisplayMode,
            heatmapColorMode = trackingHeatmapColorMode,
            heatmapTileMeters = trackingHeatmapTileMeters,
            heatmapAlphaPercent = trackingHeatmapAlphaPercent,
            trackAlphaPercent = trackingTrackAlphaPercent
        ),
        onCancel = onDismiss,
        bottomBar = { closeThen ->
            Button(
                onClick = { closeThen(onDismiss) },
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
            ) { Text(stringResource(R.string.action_done)) }
        }
    ) {
        TrackingPreviewMiniMap(
            trackingDisplayMode = trackingDisplayMode,
            trackingHeatmapColorMode = trackingHeatmapColorMode,
            trackingHeatmapGradientThresholds = trackingHeatmapGradientThresholds,
            trackingHeatmapTileMeters = trackingHeatmapTileMeters,
            trackingHeatmapAlphaPercent = trackingHeatmapAlphaPercent,
            trackingTrackAlphaPercent = trackingTrackAlphaPercent,
            trackingIntervalMillis = trackingIntervalMillis
        )
        TrackingSettingsEditorContent(
            trackingIntervalMillis = trackingIntervalMillis,
            trackingDisplayMode = trackingDisplayMode,
            trackingHeatmapColorMode = trackingHeatmapColorMode,
            trackingHeatmapGradientThresholds = trackingHeatmapGradientThresholds,
            trackingHeatmapTileMeters = trackingHeatmapTileMeters,
            trackingHeatmapAlphaPercent = trackingHeatmapAlphaPercent,
            onIntervalSecondsChange = onIntervalSecondsChange,
            onDisplayModeChange = onDisplayModeChange,
            onHeatmapColorModeChange = onHeatmapColorModeChange,
            onHeatmapGradientThresholdsChange = onHeatmapGradientThresholdsChange,
            onHeatmapTileMetersChange = onHeatmapTileMetersChange,
            onTransparencyPercentChange = onTransparencyPercentChange
        )
    }
}

@Composable
internal fun TrackingPreviewMiniMap(
    trackingDisplayMode: TrackingDisplayMode,
    trackingHeatmapColorMode: TrackingHeatmapColorMode,
    trackingHeatmapGradientThresholds: TrackingSettingsPolicy.HeatmapGradientThresholds,
    trackingHeatmapTileMeters: Int,
    trackingHeatmapAlphaPercent: Int,
    trackingTrackAlphaPercent: Int,
    trackingIntervalMillis: Long
) {
    val context = LocalContext.current
    val previewLogsResult by produceState<Result<List<TrackingLogEntity>>?>(initialValue = null, context) {
        value = runCatching {
            withContext(Dispatchers.Default) {
                TrackingPreviewSamplePolicy.loadLogs(context)
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(R.string.settings_tracking_preview_title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.settings_tracking_preview_summary), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE8EEF8.toInt()))
                ) {
                    when {
                        previewLogsResult == null -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp))
                        }

                        previewLogsResult?.isSuccess == true -> {
                            val previewLogs = previewLogsResult?.getOrThrow().orEmpty()
                            val filteredPreviewLogs = remember(previewLogs, trackingIntervalMillis) {
                                TrackingPreviewSamplePolicy.renderLogsForInterval(previewLogs, trackingIntervalMillis)
                            }
                            StaticTrackingPreviewCanvas(
                                modifier = Modifier.fillMaxSize(),
                                previewLogs = previewLogs,
                                filteredPreviewLogs = filteredPreviewLogs,
                                trackingDisplayMode = trackingDisplayMode,
                                trackingHeatmapColorMode = trackingHeatmapColorMode,
                                trackingHeatmapGradientThresholds = trackingHeatmapGradientThresholds,
                                trackingHeatmapTileMeters = trackingHeatmapTileMeters,
                                trackingHeatmapAlphaPercent = trackingHeatmapAlphaPercent,
                                trackingTrackAlphaPercent = trackingTrackAlphaPercent
                            )
                        }

                        else -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(stringResource(R.string.settings_tracking_preview_unavailable), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StaticTrackingPreviewCanvas(
    modifier: Modifier,
    previewLogs: List<TrackingLogEntity>,
    filteredPreviewLogs: List<TrackingLogEntity>,
    trackingDisplayMode: TrackingDisplayMode,
    trackingHeatmapColorMode: TrackingHeatmapColorMode,
    trackingHeatmapGradientThresholds: TrackingSettingsPolicy.HeatmapGradientThresholds,
    trackingHeatmapTileMeters: Int,
    trackingHeatmapAlphaPercent: Int,
    trackingTrackAlphaPercent: Int
) {
    val surfaceColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val emptyColor = MaterialTheme.colorScheme.onSurfaceVariant
    val scaleColor = MaterialTheme.colorScheme.onSurface
    val scaleBackgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
    val projectedTrack = remember(filteredPreviewLogs, previewLogs) {
        TrackingPreviewSamplePolicy.projectLogsToUnitPoints(
            logs = filteredPreviewLogs,
            boundsLogs = previewLogs
        )
    }
    val heatmapTiles = remember(filteredPreviewLogs, trackingHeatmapTileMeters) {
        TrackingPolicy.buildHeatmapTiles(
            zoneId = "preview-zone",
            logs = filteredPreviewLogs,
            tileSizeMeters = trackingHeatmapTileMeters
        )
    }
    val projectedHeatmapTiles = remember(heatmapTiles, previewLogs) {
        heatmapTiles.map { tile ->
            tile to TrackingPreviewSamplePolicy.projectLogsToUnitPoints(
                logs = tile.corners.mapIndexed { index, point ->
                    TrackingLogEntity(
                        id = "preview-tile-${tile.bucketX}-${tile.bucketY}-$index",
                        zoneId = tile.zoneId,
                        timestamp = index.toLong(),
                        latitude = point.latitude,
                        longitude = point.longitude,
                        trackingSessionId = "preview-tile",
                        captureIntervalMillis = 1_000L
                    )
                },
                boundsLogs = previewLogs
            )
        }
    }
    val previewScaleMeters = remember(previewLogs) {
        TrackingPreviewSamplePolicy.previewScaleMeters(previewLogs)
    }

    Box(modifier = modifier.background(surfaceColor)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            repeat(6) { index ->
                val fraction = index / 5f
                drawLine(
                    color = gridColor,
                    start = Offset(size.width * fraction, 0f),
                    end = Offset(size.width * fraction, size.height),
                    strokeWidth = 1f
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, size.height * fraction),
                    end = Offset(size.width, size.height * fraction),
                    strokeWidth = 1f
                )
            }

            if (trackingDisplayMode == TrackingDisplayMode.HEATMAP) {
                projectedHeatmapTiles.forEach { (tile, corners) ->
                    if (corners.size >= 3) {
                        val tileColor = TrackingPolicy.resolveHeatmapColor(tile, trackingHeatmapColorMode, trackingHeatmapGradientThresholds)
                        val alpha = TrackingPolicy.resolveHeatmapTileAlpha(
                            tile = tile,
                            alphaPercent = trackingHeatmapAlphaPercent,
                            colorMode = trackingHeatmapColorMode
                        )
                        val fillColor = Color(TrackingPolicy.withAlpha(tileColor, alpha))
                        val outlineColor = Color(TrackingPolicy.withAlpha(tileColor, alpha.coerceAtLeast(40)))
                        val path = Path().apply {
                            corners.forEachIndexed { index, point ->
                                val offset = point.toCanvasOffset(size)
                                if (index == 0) moveTo(offset.x, offset.y) else lineTo(offset.x, offset.y)
                            }
                            close()
                        }
                        drawPath(path = path, color = fillColor)
                        drawPath(path = path, color = outlineColor, style = Stroke(width = 1.5f))
                    }
                }
            } else if (projectedTrack.size >= 2) {
                val trackColor = Color(TrackingPolicy.resolveTrackColor(trackingTrackAlphaPercent))
                val trackPath = Path().apply {
                    projectedTrack.forEachIndexed { index, point ->
                        val offset = point.toCanvasOffset(size)
                        if (index == 0) moveTo(offset.x, offset.y) else lineTo(offset.x, offset.y)
                    }
                }
                drawPath(path = trackPath, color = trackColor, style = Stroke(width = 5f))
                drawCircle(color = trackColor, radius = 6f, center = projectedTrack.first().toCanvasOffset(size))
                drawCircle(color = trackColor, radius = 6f, center = projectedTrack.last().toCanvasOffset(size))
            }

            if (previewLogs.isNotEmpty() && previewScaleMeters > 0.0) {
                val scaleLabels = listOf(10, 50)
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = scaleColor.toArgb()
                    textSize = 12.sp.toPx()
                }
                val squareSize = minOf(size.width, size.height)
                val longestScaleWidth = ((scaleLabels.maxOrNull() ?: 50).toFloat() / previewScaleMeters.toFloat()) * squareSize
                val scaleBoxWidth = (longestScaleWidth + 48f).coerceAtLeast(104f).coerceAtMost(size.width - 16f)
                val scaleBoxHeight = 54f
                val left = 10f
                val top = size.height - scaleBoxHeight - 10f
                drawRoundRect(
                    color = scaleBackgroundColor,
                    topLeft = Offset(left, top),
                    size = Size(scaleBoxWidth, scaleBoxHeight),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                scaleLabels.forEachIndexed { index, meters ->
                    val y = top + 18f + (index * 20f)
                    val lineWidth = ((meters.toFloat() / previewScaleMeters.toFloat()) * squareSize)
                        .coerceIn(8f, scaleBoxWidth - 52f)
                    val lineStart = Offset(left + 12f, y)
                    val lineEnd = Offset(lineStart.x + lineWidth, y)
                    drawLine(color = scaleColor, start = lineStart, end = lineEnd, strokeWidth = 3f)
                    drawLine(color = scaleColor, start = Offset(lineStart.x, y - 4f), end = Offset(lineStart.x, y + 4f), strokeWidth = 2f)
                    drawLine(color = scaleColor, start = Offset(lineEnd.x, y - 4f), end = Offset(lineEnd.x, y + 4f), strokeWidth = 2f)
                    drawContext.canvas.nativeCanvas.drawText("${meters} m", lineEnd.x + 8f, y + 4f, labelPaint)
                }
            }
        }
        if (filteredPreviewLogs.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_tracking_preview_unavailable),
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.bodySmall,
                color = emptyColor
            )
        }
    }
}

internal fun TrackingPreviewSamplePolicy.PreviewPoint.toCanvasOffset(size: Size): Offset =
    Offset(x = x * size.width, y = y * size.height)

@Composable
internal fun TrackingSettingsEditorContent(
    trackingIntervalMillis: Long,
    trackingDisplayMode: TrackingDisplayMode,
    trackingHeatmapColorMode: TrackingHeatmapColorMode,
    trackingHeatmapGradientThresholds: TrackingSettingsPolicy.HeatmapGradientThresholds,
    trackingHeatmapTileMeters: Int,
    trackingHeatmapAlphaPercent: Int,
    onIntervalSecondsChange: (Int) -> Unit,
    onDisplayModeChange: (TrackingDisplayMode) -> Unit,
    onHeatmapColorModeChange: (TrackingHeatmapColorMode) -> Unit,
    onHeatmapGradientThresholdsChange: (TrackingSettingsPolicy.HeatmapGradientThresholds) -> Unit,
    onHeatmapTileMetersChange: (Int) -> Unit,
    onTransparencyPercentChange: (Int) -> Unit
) {
    val trackingTransparencyPercent = trackingHeatmapAlphaPercent
    TrackingNumericSliderSetting(
        label = stringResource(
            R.string.settings_tracking_interval_label,
            TrackingSettingsPolicy.intervalSecondsFromMillis(trackingIntervalMillis)
        ),
        value = TrackingSettingsPolicy.intervalSecondsFromMillis(trackingIntervalMillis),
        manualValueRange = TrackingSettingsPolicy.intervalSecondsRange,
        sliderStops = TrackingSettingsPolicy.intervalSliderStops,
        fieldLabel = stringResource(R.string.settings_tracking_interval_input_label),
        onValueChange = onIntervalSecondsChange
    )
    TrackingNumericSliderSetting(
        label = stringResource(R.string.settings_tracking_transparency_label, trackingTransparencyPercent),
        value = trackingTransparencyPercent,
        manualValueRange = TrackingSettingsPolicy.transparencyPercentRange,
        sliderStops = TrackingSettingsPolicy.transparencySliderStops,
        fieldLabel = stringResource(R.string.settings_tracking_transparency_input_label),
        onValueChange = onTransparencyPercentChange
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.settings_tracking_display_mode_label), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = trackingDisplayMode == TrackingDisplayMode.TRACK,
                onClick = { onDisplayModeChange(TrackingDisplayMode.TRACK) },
                label = { Text(stringResource(R.string.settings_tracking_display_mode_track)) }
            )
            FilterChip(
                selected = trackingDisplayMode == TrackingDisplayMode.HEATMAP,
                onClick = { onDisplayModeChange(TrackingDisplayMode.HEATMAP) },
                label = { Text(stringResource(R.string.settings_tracking_display_mode_heatmap)) }
            )
        }
    }
    if (trackingDisplayMode == TrackingDisplayMode.HEATMAP) {
        TrackingNumericSliderSetting(
            label = stringResource(R.string.settings_tracking_heatmap_tile_label, trackingHeatmapTileMeters),
            value = trackingHeatmapTileMeters,
            manualValueRange = TrackingSettingsPolicy.heatmapTileMetersRange,
            sliderStops = TrackingSettingsPolicy.heatmapTileSliderStops,
            fieldLabel = stringResource(R.string.settings_tracking_heatmap_tile_input_label),
            onValueChange = onHeatmapTileMetersChange
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_tracking_heatmap_color_mode_label), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = trackingHeatmapColorMode == TrackingHeatmapColorMode.SINGLE_COLOR,
                    onClick = { onHeatmapColorModeChange(TrackingHeatmapColorMode.SINGLE_COLOR) },
                    label = { Text(stringResource(R.string.settings_tracking_heatmap_color_mode_single)) }
                )
                FilterChip(
                    selected = trackingHeatmapColorMode == TrackingHeatmapColorMode.GRADIENT,
                    onClick = { onHeatmapColorModeChange(TrackingHeatmapColorMode.GRADIENT) },
                    label = { Text(stringResource(R.string.settings_tracking_heatmap_color_mode_gradient)) }
                )
            }
        }
        if (trackingHeatmapColorMode == TrackingHeatmapColorMode.GRADIENT) {
            TrackingGradientThresholdSetting(
                thresholds = trackingHeatmapGradientThresholds,
                onThresholdsChange = onHeatmapGradientThresholdsChange
            )
        }
    }
}

@Composable
internal fun TrackingNumericSliderSetting(
    label: String,
    value: Int,
    manualValueRange: IntRange,
    sliderStops: List<Int>,
    fieldLabel: String,
    sliderDescription: String? = null,
    onValueChange: (Int) -> Unit
) {
    var draft by rememberSaveable(value) { mutableStateOf(value.toString()) }
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    fun commitDraft() {
        val updated = TrackingSettingsPolicy.commitManualDraftInput(
            input = draft,
            manualValueRange = manualValueRange,
            sliderStops = sliderStops
        ) ?: value
        draft = updated.toString()
        if (updated != value) {
            onValueChange(updated)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val allowedStops = TrackingSettingsPolicy.allowedSliderStops(sliderStops)
            Slider(
                value = TrackingSettingsPolicy.sliderIndexForValue(value, allowedStops).toFloat(),
                onValueChange = { sliderValue ->
                    val updated = TrackingSettingsPolicy.valueForSliderIndex(sliderValue.roundToInt(), allowedStops)
                    draft = updated.toString()
                    onValueChange(updated)
                },
                valueRange = 0f..allowedStops.lastIndex.coerceAtLeast(0).toFloat(),
                steps = (allowedStops.size - 2).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = Color.White,
                    thumbColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = draft,
                onValueChange = { input ->
                    draft = TrackingSettingsPolicy.sanitizeDigitsInput(input)
                },
                modifier = Modifier
                    .widthIn(min = 80.dp, max = 96.dp)
                    .onFocusChanged { focusState ->
                        val hadFocus = isFocused
                        isFocused = focusState.isFocused
                        if (hadFocus && !focusState.isFocused) {
                            commitDraft()
                        }
                    },
                label = { Text(fieldLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        commitDraft()
                        isFocused = false
                        focusManager.clearFocus()
                    }
                )
            )
        }
        if (!sliderDescription.isNullOrBlank()) {
            Text(
                text = sliderDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun TrackingGradientThresholdSetting(
    thresholds: TrackingSettingsPolicy.HeatmapGradientThresholds,
    onThresholdsChange: (TrackingSettingsPolicy.HeatmapGradientThresholds) -> Unit
) {
    val labels = listOf(
        stringResource(R.string.settings_tracking_heatmap_gradient_threshold_1_label),
        stringResource(R.string.settings_tracking_heatmap_gradient_threshold_2_label),
        stringResource(R.string.settings_tracking_heatmap_gradient_threshold_3_label),
        stringResource(R.string.settings_tracking_heatmap_gradient_threshold_4_label)
    )
    val stopColors = listOf(
        Color(0xFF1E88E5),
        Color(0xFF43A047),
        Color(0xFFFDD835),
        Color(0xFFE53935)
    )
    val thresholdValues = thresholds.asList
    val drafts = remember(thresholdValues) { thresholdValues.map { mutableStateOf(it.toString()) } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.settings_tracking_heatmap_gradient_thresholds_label), style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            labels.forEachIndexed { index, label ->
                val draftState = drafts[index]
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = stopColors[index],
                        textAlign = TextAlign.Center
                    )
                    OutlinedTextField(
                        value = draftState.value,
                        onValueChange = { input ->
                            val sanitized = TrackingSettingsPolicy.sanitizeDigitsInput(
                                input = input,
                                maxDigits = TrackingSettingsPolicy.HEATMAP_GRADIENT_MAX_DIGITS
                            )
                            draftState.value = sanitized
                            val candidateValues = drafts.mapIndexed { candidateIndex, state ->
                                if (candidateIndex == index) sanitized else state.value
                            }
                            val parsed = candidateValues.mapNotNull {
                                TrackingSettingsPolicy.parseClampedIntOrNull(
                                    input = it,
                                    range = TrackingSettingsPolicy.heatmapGradientThresholdMinutesRange,
                                    maxDigits = TrackingSettingsPolicy.HEATMAP_GRADIENT_MAX_DIGITS
                                )
                            }
                            if (parsed.size == 4) {
                                val normalized = TrackingSettingsPolicy.normalizeHeatmapGradientThresholds(parsed)
                                normalized.asList.forEachIndexed { normalizedIndex, normalizedValue ->
                                    drafts[normalizedIndex].value = normalizedValue.toString()
                                }
                                onThresholdsChange(normalized)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to stopColors[0],
                            1f / 3f to stopColors[1],
                            2f / 3f to stopColors[2],
                            1f to stopColors[3]
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(999.dp)
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val markerRadius = size.height * 0.22f
                listOf(0f, size.width / 3f, (size.width * 2f) / 3f, size.width).forEachIndexed { markerIndex, x ->
                    drawCircle(
                        color = stopColors[markerIndex],
                        radius = markerRadius,
                        center = Offset(x.coerceIn(markerRadius, size.width - markerRadius), size.height / 2f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = markerRadius * 0.45f,
                        center = Offset(x.coerceIn(markerRadius, size.width - markerRadius), size.height / 2f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun dialogPrimaryActionButtonColors() = ButtonDefaults.outlinedButtonColors(
    containerColor = DialogInputSurfaceColor,
    contentColor = MaterialTheme.colorScheme.primary,
    disabledContainerColor = DialogInputSurfaceColor,
    disabledContentColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
)

@Composable
internal fun dialogPrimaryActionButtonBorder() = BorderStroke(
    width = 1.dp,
    color = MaterialTheme.colorScheme.primary
)

@Composable
internal fun dialogSelectableButtonColors(selected: Boolean) = ButtonDefaults.outlinedButtonColors(
    containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else DialogInputSurfaceColor,
    contentColor = if (selected) Color.Black else MaterialTheme.colorScheme.primary,
    disabledContainerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else DialogInputSurfaceColor,
    disabledContentColor = if (selected) Color.Black.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
)

@Composable
internal fun dialogSelectableButtonBorder(selected: Boolean) = BorderStroke(
    width = 1.dp,
    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primary
)

@Composable
internal fun dialogFilterChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = DialogInputSurfaceColor,
    labelColor = MaterialTheme.colorScheme.primary,
    iconColor = MaterialTheme.colorScheme.primary,
    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
    selectedLabelColor = Color.Black,
    selectedLeadingIconColor = Color.Black,
    selectedTrailingIconColor = Color.Black,
    disabledContainerColor = DialogInputSurfaceColor,
    disabledLabelColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
    disabledLeadingIconColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
    disabledTrailingIconColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
    disabledSelectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
)
