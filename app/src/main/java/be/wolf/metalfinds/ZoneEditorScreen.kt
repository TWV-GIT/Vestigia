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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ZoneEditorScreen(
    dao: be.wolf.metalfinds.data.FindDao,
    zoneDao: ZoneDao,
    findId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var find by remember { mutableStateOf<FindEntity?>(null) }
    var allZones by remember { mutableStateOf(emptyList<ZoneEntity>()) }
    var zoneDraft by rememberSaveable(findId) { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var gpsCenter by remember { mutableStateOf<GeoPoint?>(null) }
    var isMapInteracting by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable(findId) { mutableStateOf("") }
    var searchFeedback by remember { mutableStateOf<String?>(null) }
    var manualCenter by remember { mutableStateOf<GeoPoint?>(null) }
    var coordinateSystem by rememberSaveable(findId) { mutableStateOf(ZoneCoordinateSystem.default) }
    var showCoordinateSystemMenu by remember { mutableStateOf(false) }
    var showZoneMapEditor by remember { mutableStateOf(false) }
    val searchScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val fix = LocationService.getBestEffortFix(context)
        if (fix.latitude != null && fix.longitude != null) {
            gpsCenter = GeoPoint(fix.latitude, fix.longitude)
        }
    }

    LaunchedEffect(Unit) {
        zoneDao.observeAll().collectLatest { allZones = it }
    }

    LaunchedEffect(findId) {
        dao.observeById(findId).collectLatest { latest ->
            find = latest
            if (latest != null && !isSaving) {
                zoneDraft = latest.zonePolygonDraft ?: ZonePolygon.toDraftText(safeZoneFromJson(latest.zonePolygonDraftJson))
            }
        }
    }

    val points = safeParseZoneDraft(zoneDraft)
    val area = ZonePolygon.computeArea(points)
    val status = ZonePolygon.validate(points)
    val statusLabel = when (status) {
        ZoneValidationStatus.VALID -> stringResource(R.string.validation_valid)
        ZoneValidationStatus.TOO_LARGE -> stringResource(R.string.validation_too_large)
        ZoneValidationStatus.INVALID -> stringResource(R.string.validation_invalid)
    }

    fun saveZone(current: FindEntity) {
        isSaving = true
        (context as? MainActivity)?.lifecycleScope?.launch {
            val parsed = safeParseZoneDraft(zoneDraft)
            dao.updateZoneDraft(
                id = current.id,
                zonePolygonDraft = zoneDraft.trim(),
                zonePolygonDraftJson = ZonePolygon.toJson(parsed),
                updatedAt = System.currentTimeMillis()
            )
            isSaving = false
            onBack()
        }
    }

    val currentForOverlay = find
    val fallbackCenterForOverlay = currentForOverlay?.let { current ->
        ZoneEditorMapPolicy.initialCenter(
            latitude = gpsCenter?.latitude ?: current.latitude,
            longitude = gpsCenter?.longitude ?: current.longitude
        )
    }
    val centerLat = manualCenter?.latitude ?: points.firstOrNull()?.latitude ?: fallbackCenterForOverlay?.latitude ?: 50.0
    val centerLng = manualCenter?.longitude ?: points.firstOrNull()?.longitude ?: fallbackCenterForOverlay?.longitude ?: 4.0

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.zone_edit_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        }
    ) { pad ->
        val current = find
        if (current == null) {
            Column(
                Modifier
                    .detailScreenContainer(pad, includeImePadding = false)
            ) {
                Text(stringResource(R.string.find_not_found))
                Spacer(Modifier.height(8.dp))
                Button(onClick = onBack) { Text(stringResource(R.string.action_back)) }
            }
            return@Scaffold
        }

        Column(
            Modifier
                .detailScreenContainer(pad, topPadding = 6.dp)
                .verticalScroll(rememberScrollState(), enabled = !isMapInteracting),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(onClick = { saveZone(current) }, enabled = !isSaving) { Text(stringResource(R.string.action_save)) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.label_search_location)) },
                    singleLine = true
                )
                Button(
                    onClick = {
                        val query = searchQuery.trim()
                        if (query.isBlank()) {
                            searchFeedback = context.getString(R.string.search_enter_location)
                            return@Button
                        }
                        searchScope.launch {
                            val result = geocodeLocationQuery(context, query)
                            if (result != null) {
                                manualCenter = result
                                searchFeedback = context.getString(R.string.search_centered)
                            } else {
                                searchFeedback = context.getString(R.string.search_not_found)
                            }
                        }
                    }
                ) { Text(stringResource(R.string.action_find)) }
            }
            searchFeedback?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
            Text(stringResource(R.string.zone_preview_edit_map_hint))
            ZoneCanvasEditor(
                centerLat = centerLat,
                centerLng = centerLng,
                points = points,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .zIndex(0f),
                editable = false,
                onMapTouchChanged = { isMapInteracting = it },
                contextZones = allZones,
                topStartControls = {
                    MapChromeButton(
                        onClick = { showZoneMapEditor = true },
                        size = 48.dp,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                onAddPoint = {}
            )
            Spacer(Modifier.height(4.dp))

            CoordinateSystemDropdownField(
                selected = coordinateSystem,
                expanded = showCoordinateSystemMenu,
                onExpandedChange = { showCoordinateSystemMenu = it },
                onSelected = { coordinateSystem = it },
                label = stringResource(R.string.zone_coordinate_system_label),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        stringResource(R.string.zone_point_header_index),
                        modifier = Modifier.width(28.dp),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(coordinateSystem.xLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                    Text(coordinateSystem.yLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                }
                points.forEachIndexed { index, point ->
                    val fields = remember(point, coordinateSystem) { ZoneCoordinateFormatter.format(point, coordinateSystem) }
                    var xValue by remember(point, coordinateSystem) { mutableStateOf(fields.x) }
                    var yValue by remember(point, coordinateSystem) { mutableStateOf(fields.y) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.zone_point_row_number, zonePointNumber(index)),
                            modifier = Modifier.width(28.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedTextField(
                            value = xValue,
                            onValueChange = {
                                xValue = it
                                ZoneCoordinateFormatter.parsePointOrNull(it, yValue, coordinateSystem)?.let { updated ->
                                    zoneDraft = ZonePolygon.toDraftText(points.mapIndexed { pointIndex, existingPoint -> if (pointIndex == index) updated else existingPoint })
                                }
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        OutlinedTextField(
                            value = yValue,
                            onValueChange = {
                                yValue = it
                                ZoneCoordinateFormatter.parsePointOrNull(xValue, it, coordinateSystem)?.let { updated ->
                                    zoneDraft = ZonePolygon.toDraftText(points.mapIndexed { pointIndex, existingPoint -> if (pointIndex == index) updated else existingPoint })
                                }
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                    }
                }
            }

            Text(stringResource(R.string.zone_parsed_points, points.size))
            Text(stringResource(R.string.zone_area_value, String.format(Locale.getDefault(), "%.0f", area.squareMeters), String.format(Locale.getDefault(), "%.3f", area.hectares)))
            Text(stringResource(R.string.zone_validation_value, statusLabel))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { saveZone(current) }, enabled = !isSaving) { Text(stringResource(R.string.action_save)) }
                Button(onClick = onBack) { Text(stringResource(R.string.action_cancel)) }
            }
        }
    }

        if (showZoneMapEditor && currentForOverlay != null) {
            ZoneMapEditorOverlay(
                visible = true,
                title = stringResource(R.string.zone_edit_title),
                centerLat = centerLat,
                centerLng = centerLng,
                points = points,
                contextZones = allZones,
                onDismiss = { showZoneMapEditor = false },
                onApplyPoints = {
                    zoneDraft = ZonePolygon.toDraftText(it)
                    showZoneMapEditor = false
                },
                onAddPoint = { draftPoints, point ->
                    val otherZonePolygons = allZones.map { safeZoneFromStored(it.polygonDraft, it.polygonJson) }
                    if (ZonePolygon.wouldSegmentOverlapExistingZone(draftPoints, point, otherZonePolygons)) {
                        Toast.makeText(context, context.getString(R.string.zone_point_overlap_blocked), Toast.LENGTH_SHORT).show()
                        draftPoints
                    } else {
                        draftPoints + point
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ZoneMapEditorOverlay(
    visible: Boolean,
    title: String,
    centerLat: Double,
    centerLng: Double,
    points: List<ZonePoint>,
    contextZones: List<ZoneEntity>,
    onDismiss: () -> Unit,
    onApplyPoints: (List<ZonePoint>) -> Unit,
    onAddPoint: (List<ZonePoint>, ZonePoint) -> List<ZonePoint>
) {
    if (!visible) return

    var draftPoints by remember(visible, points) { mutableStateOf(points) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(1f),
        color = MaterialTheme.colorScheme.surface
    ) {
        BackHandler(onBack = onDismiss)
        Scaffold(
            contentWindowInsets = FullScreenMapOverlayPolicy.edgeToEdgeMapContentInsets(),
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_cancel))
                        }
                    },
                    actions = {
                        TextButton(onClick = { onApplyPoints(draftPoints) }) {
                            Text(stringResource(R.string.action_done))
                        }
                    }
                )
            }
        ) { pad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(pad)
                    .padding(pad)
                    .padding(FullScreenMapOverlayPolicy.compactMapContentPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.zone_tap_map_add_points),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
                ZoneCanvasEditor(
                    centerLat = centerLat,
                    centerLng = centerLng,
                    points = draftPoints,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contextZones = contextZones,
                    minHeight = 0.dp,
                    topStartControls = {
                        MapChromeButton(
                            onClick = { draftPoints = draftPoints.dropLast(1) },
                            enabled = draftPoints.isNotEmpty(),
                            size = 48.dp,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_undo_point),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    },
                    onAddPoint = { point ->
                        draftPoints = onAddPoint(draftPoints, point)
                    }
                )
            }
        }
    }
}

@Composable
internal fun ZoneCanvasEditor(
    centerLat: Double,
    centerLng: Double,
    points: List<ZonePoint>,
    modifier: Modifier = Modifier,
    recenterOnUpdate: Boolean = true,
    markerColor: Int? = null,
    showPolygon: Boolean = true,
    editable: Boolean = true,
    onMapTouchChanged: (Boolean) -> Unit = {},
    contextZones: List<ZoneEntity> = emptyList(),
    bottomOverlayInset: Dp = 0.dp,
    minHeight: Dp = 220.dp,
    topStartControls: (@Composable ColumnScope.() -> Unit)? = null,
    onAddPoint: (ZonePoint) -> Unit
) {
    val context = LocalContext.current
    var mapFailed by remember { mutableStateOf(false) }
    var satelliteRequestNonce by rememberSaveable { mutableIntStateOf(0) }
    val baseLayer by MapBaseLayerPreferences.observe(context).collectAsState(initial = MapBaseLayerPreferences.get(context))
    var satelliteOverlay by remember { mutableStateOf<TilesOverlay?>(null) }
    var satelliteViewportSnapshot by remember { mutableStateOf<MainMapSatelliteViewportSnapshot?>(null) }
    var satelliteMapListener by remember { mutableStateOf<MapListener?>(null) }
    var satelliteCleanupScheduled by remember { mutableStateOf(false) }
    var satelliteCleanupGeneration by remember { mutableIntStateOf(0) }
    val currentUserFix = rememberCurrentUserFix()
    var zoneEditorMapView by remember { mutableStateOf<MapView?>(null) }
    val flandersLayersEnabled by FlandersMapLayerPreferences.observeEnabled(context).collectAsState(initial = FlandersMapLayerPreferences.isEnabled(context))
    val netherlandsLayersEnabled by NetherlandsMapLayerPreferences.observeEnabled(context).collectAsState(initial = NetherlandsMapLayerPreferences.isEnabled(context))
    val parcelsOverlayEnabled by MapParcelOverlayPreferences.observeEnabled(context).collectAsState(initial = MapParcelOverlayPreferences.isEnabled(context))
    val isSatelliteOverlayActive = !flandersLayersEnabled && !netherlandsLayersEnabled && satelliteOverlay != null
    val supportedBaseLayers = remember(flandersLayersEnabled, netherlandsLayersEnabled) { supportedMapBaseLayers(flandersLayersEnabled, netherlandsLayersEnabled) }
    val activeBaseLayer = baseLayer.takeIf { it in supportedBaseLayers } ?: MapBaseLayer.OSM
    val mapShape = RoundedCornerShape(12.dp)

    LaunchedEffect(flandersLayersEnabled, netherlandsLayersEnabled, activeBaseLayer, baseLayer) {
        if (activeBaseLayer != baseLayer) {
            MapBaseLayerPreferences.set(context, activeBaseLayer)
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .background(Color(0xFFE8EEF8.toInt()), mapShape)
            .clip(mapShape)
            .zIndex(0f)
    ) {
        if (mapFailed) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.map_unavailable_session))
                Text(stringResource(R.string.map_unavailable_zone_points_hint))
            }
        } else {
            val mapView = rememberMapViewWithLifecycle() {
                controller.setZoom(18.0)
                val initialCenter = GeoPoint(centerLat, centerLng)
                controller.setCenter(initialCenter)
                tag = initialCenter
                setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN,
                        MotionEvent.ACTION_MOVE,
                        MotionEvent.ACTION_POINTER_DOWN,
                        MotionEvent.ACTION_POINTER_UP -> {
                            onMapTouchChanged(true)
                            view.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        MotionEvent.ACTION_UP,
                        MotionEvent.ACTION_CANCEL -> {
                            onMapTouchChanged(false)
                            view.parent?.requestDisallowInterceptTouchEvent(false)
                            if (event.actionMasked == MotionEvent.ACTION_UP) {
                                view.performClick()
                            }
                        }
                    }
                    false
                }
                if (editable) {
                    overlays.add(ZoneTapOverlay(onAddPoint))
                }
            }
            zoneEditorMapView = mapView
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
                                diagnosticsLabel = "Zone editor"
                            )
                        } else if (satelliteOverlay != null || satelliteRequestNonce != 0) {
                            satelliteRequestNonce = 0
                            clearSatelliteOverlay(mapView, satelliteOverlay, satelliteMapListener)
                            satelliteOverlay = null
                            satelliteViewportSnapshot = null
                            satelliteMapListener = null
                            satelliteCleanupScheduled = false
                        }

                        mapView.overlays.removeAll { it !== satelliteOverlay && (it is Polygon || it is Marker || it is ZoneLabelsOverlay || it is ZoneTapOverlay) }
                        if (recenterOnUpdate) {
                            val requestedCenter = GeoPoint(centerLat, centerLng)
                            val lastRequestedCenter = mapView.tag as? GeoPoint
                            val centerChanged = lastRequestedCenter == null ||
                                kotlin.math.abs(lastRequestedCenter.latitude - requestedCenter.latitude) > 1e-7 ||
                                kotlin.math.abs(lastRequestedCenter.longitude - requestedCenter.longitude) > 1e-7
                            if (centerChanged) {
                                mapView.controller.setCenter(requestedCenter)
                                mapView.tag = requestedCenter
                            }
                        }

                        val contextZonePoints = contextZones
                            .map { it to safeZoneFromStored(it.polygonDraft, it.polygonJson) }
                            .filter { it.second.size >= 3 }

                        contextZonePoints.forEach { (_, zonePoints) ->
                            val polygon = Polygon().apply {
                                this.points = zonePoints.map { GeoPoint(it.latitude, it.longitude) }
                                fillPaint.color = android.graphics.Color.argb(0x1C, 0x1E, 0x88, 0xE5)
                                outlinePaint.color = android.graphics.Color.argb(0xB0, 0x0D, 0x47, 0xA1)
                                outlinePaint.strokeWidth = 2f
                                setOnClickListener { _, _, _ -> false }
                            }
                            mapView.overlays.add(polygon)
                        }
                        if (contextZonePoints.isNotEmpty()) {
                            mapView.overlays.add(ZoneLabelsOverlay(buildZoneLabels(contextZonePoints, maxLabels = 12)))
                        }
                        addCurrentLocationOverlay(mapView, currentUserFix)

                        if (points.isNotEmpty()) {
                            if (showPolygon && points.size >= 3) {
                                val polygon = Polygon().apply {
                                    this.points = points.map { GeoPoint(it.latitude, it.longitude) }
                                    fillPaint.color = android.graphics.Color.argb(0x33, 0x2E, 0x7D, 0x32)
                                    outlinePaint.color = android.graphics.Color.rgb(0x2E, 0x7D, 0x32)
                                    outlinePaint.strokeWidth = 3f
                                    setOnClickListener { _, _, _ -> false }
                                }
                                mapView.overlays.add(polygon)
                            }

                            points.forEachIndexed { index, point ->
                                val pointNumber = zonePointNumber(index)
                                val pointLabel = zonePointNumberLabel(index)
                                mapView.overlays.add(Marker(mapView).apply {
                                    position = GeoPoint(point.latitude, point.longitude)
                                    title = context.getString(R.string.zone_map_point_title, pointNumber)
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    val tint = markerColor ?: android.graphics.Color.rgb(0x2E, 0x7D, 0x32)
                                    icon = createNumberedDotMarkerDrawable(
                                        context = mapView.context,
                                        color = tint,
                                        label = pointLabel
                                    )
                                })
                            }
                        }
                        if (editable) {
                            mapView.overlays.add(ZoneTapOverlay(onAddPoint))
                        }
                        mapView.invalidate()
                    }.onFailure {
                        mapFailed = true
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
            bottomOverlayInset = bottomOverlayInset,
            onBaseLayerSelected = if (flandersLayersEnabled || netherlandsLayersEnabled) {
                { selectedLayer -> MapBaseLayerPreferences.set(context, selectedLayer) }
            } else null,
            onParcelsEnabledChange = if (flandersLayersEnabled || netherlandsLayersEnabled) {
                { enabled -> MapParcelOverlayPreferences.setEnabled(context, enabled) }
            } else null,
            topStartControls = topStartControls,
            onSatelliteToggle = {
                if (isSatelliteOverlayActive) {
                    satelliteRequestNonce = 0
                } else if (BuildConfig.MAPTILER_API_KEY.isNotBlank()) {
                    satelliteRequestNonce += 1
                }
            },
            onCenterOnMe = {
                val targetLat = currentUserFix?.latitude ?: return@MapSharedChrome
                val targetLon = currentUserFix.longitude ?: return@MapSharedChrome
                zoneEditorMapView?.let { applyMapHorizontalSpan(it, targetLat, targetLon, 500.0) }
            }
        )
    }
}


internal data class ZoneMapLabel(
    val text: String,
    val latitude: Double,
    val longitude: Double,
    val rank: Double
)

internal fun buildZoneLabels(
    zonePolygons: List<Pair<ZoneEntity, List<ZonePoint>>>,
    maxLabels: Int
): List<ZoneMapLabel> {
    return zonePolygons.mapNotNull { (zone, points) ->
        val name = zone.name.trim()
        if (name.isBlank() || points.size < 3) return@mapNotNull null
        val center = zoneCentroid(points) ?: return@mapNotNull null
        val rank = zoneBoundingArea(points)
        ZoneMapLabel(name, center.latitude, center.longitude, rank)
    }.sortedByDescending { it.rank }.take(maxLabels)
}

internal fun zoneCentroid(points: List<ZonePoint>): ZonePoint? {
    if (points.isEmpty()) return null
    val lat = points.sumOf { it.latitude } / points.size
    val lon = points.sumOf { it.longitude } / points.size
    return ZonePoint(lat, lon)
}

internal fun zoneBoundingArea(points: List<ZonePoint>): Double {
    val minLat = points.minOfOrNull { it.latitude } ?: return 0.0
    val maxLat = points.maxOfOrNull { it.latitude } ?: return 0.0
    val minLon = points.minOfOrNull { it.longitude } ?: return 0.0
    val maxLon = points.maxOfOrNull { it.longitude } ?: return 0.0
    return (maxLat - minLat) * (maxLon - minLon)
}

internal class ZoneTapOverlay(
    private val onAddPoint: (ZonePoint) -> Unit
) : Overlay() {
    override fun onSingleTapConfirmed(e: MotionEvent, mapView: MapView): Boolean {
        val geo = mapView.projection.fromPixels(e.x.toInt(), e.y.toInt()) as? GeoPoint ?: return false
        onAddPoint(ZonePoint(geo.latitude, geo.longitude))
        return true
    }
}

internal class ZoneLabelsOverlay(
    private val labels: List<ZoneMapLabel>
) : Overlay() {
    private val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = 30f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
    private val haloPaint = android.graphics.Paint(textPaint).apply {
        color = android.graphics.Color.argb(220, 20, 20, 20)
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 8f
        strokeJoin = android.graphics.Paint.Join.ROUND
    }

    override fun draw(canvas: android.graphics.Canvas?, mapView: MapView?, shadow: Boolean) {
        if (shadow || canvas == null || mapView == null) return
        val projection = mapView.projection ?: return
        val placedRects = mutableListOf<android.graphics.RectF>()

        labels.forEach { label ->
            val screenPoint = projection.toPixels(GeoPoint(label.latitude, label.longitude), android.graphics.Point())
            val halfWidth = textPaint.measureText(label.text) / 2f
            val top = screenPoint.y - textPaint.textSize - 6f
            val rect = android.graphics.RectF(screenPoint.x - halfWidth - 8f, top - 8f, screenPoint.x + halfWidth + 8f, screenPoint.y + 8f)
            if (placedRects.any { android.graphics.RectF.intersects(it, rect) }) return@forEach
            canvas.drawText(label.text, screenPoint.x.toFloat(), screenPoint.y.toFloat(), haloPaint)
            canvas.drawText(label.text, screenPoint.x.toFloat(), screenPoint.y.toFloat(), textPaint)
            placedRects.add(rect)
        }
    }
}

internal suspend fun geocodeLocationQuery(context: Context, query: String): GeoPoint? = withContext(Dispatchers.IO) {
    parseLatLonQuery(query)?.let { return@withContext it }

    val geocoder = Geocoder(context, Locale.getDefault())
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                geocoder.getFromLocationName(query, 1) { addresses ->
                    continuation.resume(
                        addresses.firstOrNull()?.let { GeoPoint(it.latitude, it.longitude) }
                    )
                }
            }
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocationName(query, 1)
                ?.firstOrNull()
                ?.let { GeoPoint(it.latitude, it.longitude) }
        }
    }.getOrNull()
}

internal fun parseLatLonQuery(query: String): GeoPoint? {
    val tokens = query.split(',', ' ').map { it.trim() }.filter { it.isNotBlank() }
    if (tokens.size < 2) return null
    val lat = tokens[0].toDoubleOrNull() ?: return null
    val lon = tokens[1].toDoubleOrNull() ?: return null
    if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
    return GeoPoint(lat, lon)
}
