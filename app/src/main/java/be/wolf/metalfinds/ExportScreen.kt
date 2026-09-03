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

@Composable
internal fun ExportScreen(
    findDao: be.wolf.metalfinds.data.FindDao,
    imageDao: FindImageDao,
    zoneDao: ZoneDao
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var finds by remember { mutableStateOf(emptyList<FindEntity>()) }
    var images by remember { mutableStateOf(emptyList<FindImageEntity>()) }
    var zones by remember { mutableStateOf(emptyList<ZoneEntity>()) }
    var markExported by rememberSaveable { mutableStateOf(true) }
    var includeAlreadyExported by rememberSaveable { mutableStateOf(false) }
    var exportCoordinateSystem by rememberSaveable { mutableStateOf(ZoneCoordinateSystem.default) }
    var showExportCoordinateSystemMenu by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableStateOf<be.wolf.metalfinds.data.export.ExportProgress?>(null) }
    var pendingFile by remember { mutableStateOf<File?>(null) }
    var pendingMarkIds by remember { mutableStateOf<List<String>>(emptyList()) }

    val pdfSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.PDF.fileSpec().mimeType)) { uri ->
        if (uri == null) {
            statusText = context.getString(R.string.feedback_export_canceled)
            pendingFile = null
            pendingMarkIds = emptyList()
            exportProgress = null
            isBusy = false
            return@rememberLauncherForActivityResult
        }
        val file = pendingFile
        if (file == null) {
            pendingMarkIds = emptyList()
            exportProgress = null
            isBusy = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isBusy = true
            runCatching {
                exportProgress = be.wolf.metalfinds.data.export.ExportProgress(phase = context.getString(R.string.export_phase_saving_file))
                context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                    ?: error(context.getString(R.string.settings_unable_open_output_stream))
                if (markExported) ExportStatusService.markExported(findDao, pendingMarkIds)
                statusText = context.getString(R.string.export_success_file_saved)
            }.onFailure {
                statusText = context.getString(R.string.feedback_export_failed, it.message ?: context.getString(R.string.unknown_error))
            }
            exportProgress = null
            isBusy = false
            pendingFile = null
            pendingMarkIds = emptyList()
        }
    }

    val zipSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.ZIP.fileSpec().mimeType)) { uri ->
        if (uri == null) {
            statusText = context.getString(R.string.feedback_export_canceled)
            pendingFile = null
            pendingMarkIds = emptyList()
            exportProgress = null
            isBusy = false
            return@rememberLauncherForActivityResult
        }
        val file = pendingFile
        if (file == null) {
            pendingMarkIds = emptyList()
            exportProgress = null
            isBusy = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isBusy = true
            runCatching {
                exportProgress = be.wolf.metalfinds.data.export.ExportProgress(phase = context.getString(R.string.export_phase_saving_file))
                context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                    ?: error(context.getString(R.string.settings_unable_open_output_stream))
                if (markExported) ExportStatusService.markExported(findDao, pendingMarkIds)
                statusText = context.getString(R.string.export_success_file_saved)
            }.onFailure {
                statusText = context.getString(R.string.feedback_export_failed, it.message ?: context.getString(R.string.unknown_error))
            }
            exportProgress = null
            isBusy = false
            pendingFile = null
            pendingMarkIds = emptyList()
        }
    }

    val kmlSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.KML.fileSpec().mimeType)) { uri ->
        if (uri == null) {
            statusText = context.getString(R.string.feedback_export_canceled)
            pendingFile = null
            pendingMarkIds = emptyList()
            exportProgress = null
            isBusy = false
            return@rememberLauncherForActivityResult
        }
        val file = pendingFile
        if (file == null) {
            pendingMarkIds = emptyList()
            exportProgress = null
            isBusy = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isBusy = true
            runCatching {
                exportProgress = be.wolf.metalfinds.data.export.ExportProgress(phase = context.getString(R.string.export_phase_saving_file))
                context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                    ?: error(context.getString(R.string.settings_unable_open_output_stream))
                if (markExported) ExportStatusService.markExported(findDao, pendingMarkIds)
                statusText = context.getString(R.string.export_success_file_saved)
            }.onFailure {
                statusText = context.getString(R.string.feedback_export_failed, it.message ?: context.getString(R.string.unknown_error))
            }
            exportProgress = null
            isBusy = false
            pendingFile = null
            pendingMarkIds = emptyList()
        }
    }

    val kmzSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.KMZ.fileSpec().mimeType)) { uri ->
        if (uri == null) {
            statusText = context.getString(R.string.feedback_export_canceled)
            pendingFile = null
            pendingMarkIds = emptyList()
            exportProgress = null
            isBusy = false
            return@rememberLauncherForActivityResult
        }
        val file = pendingFile
        if (file == null) {
            pendingMarkIds = emptyList()
            exportProgress = null
            isBusy = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isBusy = true
            runCatching {
                exportProgress = be.wolf.metalfinds.data.export.ExportProgress(phase = context.getString(R.string.export_phase_saving_file))
                context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                    ?: error(context.getString(R.string.settings_unable_open_output_stream))
                if (markExported) ExportStatusService.markExported(findDao, pendingMarkIds)
                statusText = context.getString(R.string.export_success_file_saved)
            }.onFailure {
                statusText = context.getString(R.string.feedback_export_failed, it.message ?: context.getString(R.string.unknown_error))
            }
            exportProgress = null
            isBusy = false
            pendingFile = null
            pendingMarkIds = emptyList()
        }
    }

    LaunchedEffect(Unit) { findDao.observeAll().collectLatest { finds = it } }
    LaunchedEffect(Unit) { imageDao.observeAll().collectLatest { images = it } }
    LaunchedEffect(Unit) { zoneDao.observeAll().collectLatest { zones = it } }

    val exportBundle = remember(finds, images, zones, includeAlreadyExported) {
        ExportBundleBuilder.build(finds, images, zones, includeAlreadyExported)
    }
    val exportFinds = exportBundle.allFinds.map { it.find }
    val groupedByZone = remember(exportFinds) {
        exportFinds.groupBy {
            val zone = it.zoneName.trim()
            if (zone.isBlank() || zone.lowercase() == "undefined") context.getString(R.string.export_unzoned_label) else zone
        }.toList().sortedByDescending { it.second.size }
    }
    val readyTimestamps = remember(exportFinds) { exportFinds.map { it.foundAt }.filter { it > 0L } }
    val groupCountsText = remember(exportFinds) {
        exportFinds.map { it.groupName.trim() }.filter { it.isNotBlank() }.groupingBy { it }.eachCount().toList()
            .sortedByDescending { it.second }.joinToString(", ") { (name, count) -> "$name ($count)" }
    }
    val tagCountsText = remember(exportFinds) {
        exportFinds.flatMap { it.tagsCsv.split(',') }.map { it.trim() }.filter { it.isNotBlank() }.groupingBy { it }.eachCount().toList()
            .sortedByDescending { it.second }.joinToString(", ") { (name, count) -> "$name ($count)" }
    }
    val exportImageCount = exportBundle.allFinds.sumOf { it.images.size }

    fun shareFile(file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, fileProviderAuthority(context), file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.export_share_chooser_title)))
    }

    fun executeExport(format: ExportFormat, delivery: ExportDelivery) {
        if (isBusy) return
        scope.launch {
            isBusy = true
            statusText = context.getString(R.string.export_in_progress)
            exportProgress = be.wolf.metalfinds.data.export.ExportProgress(
                phase = context.getString(when (format) { ExportFormat.PDF -> R.string.export_phase_generating_pdf; ExportFormat.ZIP, ExportFormat.KML, ExportFormat.KMZ -> R.string.export_phase_generating_zip }),
                completedSteps = 0
            )
            var awaitingSaveResult = false
            runCatching {
                val options = ExportOptions(
                    includeAlreadyExported = includeAlreadyExported,
                    markExportedAfterSuccess = markExported,
                    coordinateSystem = exportCoordinateSystem
                )
                val output = withContext(Dispatchers.IO) {
                    val progressCallback: (be.wolf.metalfinds.data.export.ExportProgress) -> Unit = { progress ->
                        exportProgress = progress
                        statusText = progress.phase
                    }
                    when (format) {
                        ExportFormat.PDF -> PdfFindsExportService.export(context, exportBundle, exportCoordinateSystem, progressCallback)
                        ExportFormat.ZIP -> ZipFindsExportService.export(context, exportBundle, options, progressCallback)
                        ExportFormat.KML -> KmlFindsExportService.export(context, exportBundle, options, asKmz = false, onProgress = progressCallback)
                        ExportFormat.KMZ -> KmlFindsExportService.export(context, exportBundle, options, asKmz = true, onProgress = progressCallback)
                    }
                }
                val idsToMark = exportBundle.allFinds.map { it.find.id }
                when {
                    delivery == ExportDelivery.SHARE -> {
                        exportProgress = be.wolf.metalfinds.data.export.ExportProgress(phase = context.getString(R.string.export_phase_opening_share_sheet))
                        shareFile(output, format.fileSpec().mimeType)
                        statusText = context.getString(R.string.export_success_file_shared)
                        exportProgress = null
                    }
                    format == ExportFormat.PDF -> {
                        pendingFile = output
                        pendingMarkIds = idsToMark
                        awaitingSaveResult = true
                        exportProgress = be.wolf.metalfinds.data.export.ExportProgress(phase = context.getString(R.string.export_phase_choose_save_location))
                        pdfSaveLauncher.launch(defaultExportFileName(format))
                    }
                    format == ExportFormat.ZIP -> {
                        pendingFile = output
                        pendingMarkIds = idsToMark
                        awaitingSaveResult = true
                        exportProgress = be.wolf.metalfinds.data.export.ExportProgress(phase = context.getString(R.string.export_phase_choose_save_location))
                        zipSaveLauncher.launch(defaultExportFileName(format))
                    }
                    format == ExportFormat.KML -> {
                        pendingFile = output
                        pendingMarkIds = idsToMark
                        awaitingSaveResult = true
                        exportProgress = be.wolf.metalfinds.data.export.ExportProgress(phase = context.getString(R.string.export_phase_choose_save_location))
                        kmlSaveLauncher.launch(defaultExportFileName(format))
                    }
                    else -> {
                        pendingFile = output
                        pendingMarkIds = idsToMark
                        awaitingSaveResult = true
                        exportProgress = be.wolf.metalfinds.data.export.ExportProgress(phase = context.getString(R.string.export_phase_choose_save_location))
                        kmzSaveLauncher.launch(defaultExportFileName(format))
                    }
                }
            }.onFailure {
                statusText = context.getString(R.string.feedback_export_failed, it.message ?: context.getString(R.string.unknown_error))
                pendingFile = null
                pendingMarkIds = emptyList()
                exportProgress = null
            }
            if (!awaitingSaveResult) {
                exportProgress = null
                isBusy = false
            }
        }
    }

    Column(modifier = Modifier.mainTabScreenContainer()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.export_ready_total, exportFinds.size), style = MaterialTheme.typography.bodyMedium)

            Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.export_grouped_by_zone), style = MaterialTheme.typography.titleSmall)
                if (groupedByZone.isEmpty()) Text(stringResource(R.string.export_no_ready_items), style = MaterialTheme.typography.bodySmall)
                else groupedByZone.forEach { (zoneName, zoneFinds) -> Text("• $zoneName: ${zoneFinds.size}", style = MaterialTheme.typography.bodySmall) }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.export_metadata_summary), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.export_meta_groups, groupCountsText.ifBlank { "-" }), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.export_meta_tags, tagCountsText.ifBlank { "-" }), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.export_meta_total_images, exportImageCount), style = MaterialTheme.typography.bodySmall)
                val oldest = readyTimestamps.minOrNull()
                val newest = readyTimestamps.maxOrNull()
                Text(if (oldest != null) stringResource(R.string.export_meta_oldest_ready, formatEpochMinute(oldest)) else stringResource(R.string.export_meta_oldest_ready_unknown), style = MaterialTheme.typography.bodySmall)
                Text(if (newest != null) stringResource(R.string.export_meta_newest_ready, formatEpochMinute(newest)) else stringResource(R.string.export_meta_newest_ready_unknown), style = MaterialTheme.typography.bodySmall)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.export_mark_after_export), modifier = Modifier.weight(1f))
            Switch(checked = markExported, onCheckedChange = { markExported = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.export_include_already_exported), modifier = Modifier.weight(1f))
            Switch(checked = includeAlreadyExported, onCheckedChange = { includeAlreadyExported = it })
        }

        CoordinateSystemDropdownField(
            selected = exportCoordinateSystem,
            expanded = showExportCoordinateSystemMenu,
            onExpandedChange = { showExportCoordinateSystemMenu = it },
            onSelected = { exportCoordinateSystem = it },
            label = stringResource(R.string.export_coordinate_system_label),
            supportingText = stringResource(R.string.export_coordinate_system_supporting),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { executeExport(format = ExportFormat.PDF, delivery = ExportDelivery.SAVE) },
                modifier = Modifier.weight(1f),
                enabled = !isBusy
            ) {
                Text(stringResource(R.string.export_pdf_save))
            }
            IconButton(onClick = { executeExport(format = ExportFormat.PDF, delivery = ExportDelivery.SHARE) }, enabled = !isBusy) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.export_pdf_share))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { executeExport(format = ExportFormat.ZIP, delivery = ExportDelivery.SAVE) },
                modifier = Modifier.weight(1f),
                enabled = !isBusy
            ) {
                Text(stringResource(R.string.export_zip_save))
            }
            IconButton(onClick = { executeExport(format = ExportFormat.ZIP, delivery = ExportDelivery.SHARE) }, enabled = !isBusy) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.export_zip_share))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { executeExport(format = ExportFormat.KML, delivery = ExportDelivery.SAVE) },
                modifier = Modifier.weight(1f),
                enabled = !isBusy
            ) {
                Text(stringResource(R.string.export_kml))
            }
            IconButton(onClick = { executeExport(format = ExportFormat.KML, delivery = ExportDelivery.SHARE) }, enabled = !isBusy) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.export_kml))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { executeExport(format = ExportFormat.KMZ, delivery = ExportDelivery.SAVE) },
                modifier = Modifier.weight(1f),
                enabled = !isBusy
            ) {
                Text(stringResource(R.string.export_kmz))
            }
            IconButton(onClick = { executeExport(format = ExportFormat.KMZ, delivery = ExportDelivery.SHARE) }, enabled = !isBusy) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.export_kmz))
            }
        }

        if (isBusy) {
            val progressFraction = exportProgress?.fraction
            if (progressFraction != null) {
                LinearProgressIndicator(progress = { progressFraction }, modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
            exportProgress?.phase?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            statusText?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(MainTabBottomContentPadding))
        }
    }
}
