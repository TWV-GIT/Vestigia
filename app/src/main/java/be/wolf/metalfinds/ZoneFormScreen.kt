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
internal fun ZoneFormScreen(
    findDao: be.wolf.metalfinds.data.FindDao,
    zoneDao: ZoneDao,
    zoneId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val trackingLogDao = remember(context) { AppDb.get(context).trackingLogDao() }
    val trackingIntervalMillis by TrackingPreferences.observeIntervalMillis(context).collectAsState(initial = TrackingPreferences.getIntervalMillis(context))
    val isNew = zoneId == "new"
    var existing by remember { mutableStateOf<ZoneEntity?>(null) }
    var allZones by remember { mutableStateOf(emptyList<ZoneEntity>()) }
    var trackingLogs by remember { mutableStateOf(emptyList<TrackingLogEntity>()) }
    var name by rememberSaveable(zoneId) { mutableStateOf("") }
    var description by rememberSaveable(zoneId) { mutableStateOf("") }
    var tags by rememberSaveable(zoneId) { mutableStateOf("") }
    var group by rememberSaveable(zoneId) { mutableStateOf("") }
    var zoneDraft by rememberSaveable(zoneId) { mutableStateOf("") }
    var coordinateSystem by rememberSaveable(zoneId) { mutableStateOf(ZoneCoordinateSystem.default) }
    var saving by remember { mutableStateOf(false) }
    var gpsCenter by remember { mutableStateOf<GeoPoint?>(null) }
    var searchQuery by rememberSaveable(zoneId) { mutableStateOf("") }
    var searchFeedback by remember { mutableStateOf<String?>(null) }
    var manualCenter by remember { mutableStateOf<GeoPoint?>(null) }
    var showZoneTagPickerDialog by remember { mutableStateOf(false) }
    var showZoneGroupPickerDialog by remember { mutableStateOf(false) }
    var showCoordinateSystemMenu by remember { mutableStateOf(false) }
    var deleteTrackingSelectAll by rememberSaveable(zoneId) { mutableStateOf(true) }
    var deleteTrackingStartDraft by rememberSaveable(zoneId) { mutableStateOf("") }
    var deleteTrackingEndDraft by rememberSaveable(zoneId) { mutableStateOf("") }
    var showDeleteTrackingConfirmation by remember { mutableStateOf(false) }
    var deleteTrackingFeedback by remember { mutableStateOf<String?>(null) }
    var showZoneMapEditor by remember { mutableStateOf(false) }
    val searchScope = rememberCoroutineScope()
    var deleteConfirmationState by remember { mutableStateOf(DeleteConfirmationState()) }

    LaunchedEffect(Unit) {
        val fix = LocationService.getBestEffortFix(context)
        if (fix.latitude != null && fix.longitude != null) {
            gpsCenter = GeoPoint(fix.latitude, fix.longitude)
        }
    }

    LaunchedEffect(Unit) {
        zoneDao.observeAll().collectLatest { allZones = it }
    }

    LaunchedEffect(zoneId) {
        if (!isNew) {
            zoneDao.observeById(zoneId).collectLatest { zone ->
                existing = zone
                if (zone != null && !saving) {
                    name = zone.name
                    description = zone.description
                    tags = zone.tagsCsv
                    group = zone.groupName
                    zoneDraft = ZonePolygon.toDraftText(
                        safeZoneFromStored(zone.polygonDraft, zone.polygonJson)
                    )
                }
            }
        }
    }
    LaunchedEffect(zoneId) {
        if (!isNew) {
            trackingLogDao.observeByZone(zoneId).collectLatest { logs ->
                trackingLogs = logs
                if (deleteTrackingStartDraft.isBlank()) deleteTrackingStartDraft = TrackingPolicy.suggestDeletionStart(logs)
                if (deleteTrackingEndDraft.isBlank()) deleteTrackingEndDraft = TrackingPolicy.suggestDeletionEnd(logs)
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

    val centerLat = manualCenter?.latitude ?: points.firstOrNull()?.latitude ?: gpsCenter?.latitude ?: 50.0
    val centerLng = manualCenter?.longitude ?: points.firstOrNull()?.longitude ?: gpsCenter?.longitude ?: 4.0
    val popularZoneTags = remember(allZones) { TagPickerPolicy.popularTags(allZones.map { it.tagsCsv }) }
    val recentZoneTags = remember(allZones) {
        TagPickerPolicy.recentTags(allZones.sortedByDescending { it.updatedAt }.map { it.tagsCsv })
    }
    val popularZoneGroups = remember(allZones) { TagPickerPolicy.popularValues(allZones.map { it.groupName }) }
    val recentZoneGroups = remember(allZones) {
        TagPickerPolicy.recentValues(allZones.sortedByDescending { it.updatedAt }.map { it.groupName })
    }
    val selectedZoneTags = remember(tags) { TagPickerPolicy.parseCsv(tags) }
    val selectedZoneGroup = remember(group) { TagPickerPolicy.sanitize(group).ifBlank { null } }

    fun toggleZoneTagSelection(tag: String) {
        tags = TagPickerPolicy.toggleTag(tags, tag)
    }

    fun setZoneGroupSelection(groupTag: String?) {
        group = TagPickerPolicy.setSingleValue(groupTag)
    }

    fun saveZone() {
        val now = System.currentTimeMillis()
        val nextId = if (isNew) UUID.randomUUID().toString() else zoneId
        val prior = existing
        val parsed = safeParseZoneDraft(zoneDraft)

        saving = true
        (context as? MainActivity)?.lifecycleScope?.launch {
            val previewPath = withContext(Dispatchers.IO) {
                ZonePreviewSnapshotService.generatePreview(context, nextId, parsed)
            }
            zoneDao.upsert(
                ZoneEntity(
                    id = nextId,
                    name = name.trim(),
                    description = description.trim(),
                    tagsCsv = tags.trim(),
                    groupName = group.trim(),
                    polygonDraft = ZonePolygon.toDraftText(parsed),
                    polygonJson = ZonePolygon.toJson(parsed),
                    previewImagePath = previewPath ?: prior?.previewImagePath,
                    createdAt = prior?.createdAt ?: now,
                    updatedAt = now
                )
            )
            reassignFindZoneNames(findDao = findDao, zoneDao = zoneDao, updatedAt = now)
            saving = false
            onBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(if (isNew) stringResource(R.string.zone_create_title) else stringResource(R.string.zone_edit_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = { saveZone() }, enabled = !saving) {
                        Icon(Icons.Filled.Save, contentDescription = if (isNew) stringResource(R.string.zone_create_title) else stringResource(R.string.action_save))
                    }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier
                .detailScreenContainer(
                    pad,
                    topPadding = if (isNew) MainTabScreenPadding else 6.dp
                )
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.label_name_optional)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(stringResource(R.string.label_description)) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it },
                    label = { Text(stringResource(R.string.label_group)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedButton(onClick = { showZoneGroupPickerDialog = true }) {
                    Text(stringResource(R.string.action_pick_tags))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text(stringResource(R.string.label_tags_csv)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedButton(onClick = { showZoneTagPickerDialog = true }) {
                    Text(stringResource(R.string.action_pick_tags))
                }
            }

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
                    .height(260.dp),
                editable = false,
                contextZones = allZones.filter { it.id != zoneId },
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

            if (!isNew) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(stringResource(R.string.zone_tracking_manage_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(
                                R.string.zone_tracking_manage_summary,
                                trackingLogs.size,
                                TrackingPolicy.trackedHoursText(trackingLogs)
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = deleteTrackingSelectAll, onCheckedChange = { deleteTrackingSelectAll = it })
                            Text(stringResource(R.string.zone_tracking_delete_select_all), style = MaterialTheme.typography.bodyMedium)
                        }
                        OutlinedTextField(
                            value = deleteTrackingStartDraft,
                            onValueChange = { deleteTrackingStartDraft = it },
                            enabled = !deleteTrackingSelectAll,
                            label = { Text(stringResource(R.string.zone_tracking_delete_from)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("yyyy-MM-dd HH:mm") }
                        )
                        OutlinedTextField(
                            value = deleteTrackingEndDraft,
                            onValueChange = { deleteTrackingEndDraft = it },
                            enabled = !deleteTrackingSelectAll,
                            label = { Text(stringResource(R.string.zone_tracking_delete_to)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("yyyy-MM-dd HH:mm") }
                        )
                        deleteTrackingFeedback?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            enabled = trackingLogs.isNotEmpty(),
                            onClick = {
                                val window = TrackingPolicy.buildDeletionWindow(
                                    selectAll = deleteTrackingSelectAll,
                                    allLogs = trackingLogs,
                                    startInclusive = TrackingPolicy.parseDateTimeInputOrNull(deleteTrackingStartDraft),
                                    endInclusive = TrackingPolicy.parseDateTimeInputOrNull(deleteTrackingEndDraft)
                                )
                                if (window == null) {
                                    deleteTrackingFeedback = context.getString(R.string.zone_tracking_delete_invalid_range)
                                } else {
                                    deleteTrackingFeedback = context.getString(
                                        R.string.zone_tracking_delete_preview,
                                        formatEpochMinute(window.startInclusive),
                                        formatEpochMinute(window.endInclusive)
                                    )
                                    showDeleteTrackingConfirmation = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)
                        ) {
                            Text(stringResource(R.string.zone_tracking_delete_action))
                        }
                    }
                }
            }

            if (showZoneTagPickerDialog) {
                val snapshot = remember { tags }
                SelectionPickerDialog(
                    title = stringResource(R.string.tag_picker_title),
                    selectedTitle = stringResource(R.string.tag_picker_selected_title),
                    selectedValues = selectedZoneTags,
                    popularValues = popularZoneTags.map { it.tag to it.count },
                    recentValues = recentZoneTags,
                    singleSelect = false,
                    onToggleValue = { toggleZoneTagSelection(it) },
                    onConfirm = { showZoneTagPickerDialog = false },
                    onCancel = {
                        tags = snapshot
                        showZoneTagPickerDialog = false
                    },
                    allowCreate = true
                )
            }

            if (showZoneGroupPickerDialog) {
                val snapshot = remember { group }
                SelectionPickerDialog(
                    title = stringResource(R.string.group_picker_title),
                    selectedTitle = stringResource(R.string.group_picker_selected_title),
                    selectedValues = selectedZoneGroup?.let { listOf(it) } ?: emptyList(),
                    popularValues = popularZoneGroups.map { it.tag to it.count },
                    recentValues = recentZoneGroups,
                    singleSelect = true,
                    onToggleValue = { value ->
                        if (selectedZoneGroup?.equals(value, ignoreCase = true) == true) {
                            setZoneGroupSelection(null)
                        } else {
                            setZoneGroupSelection(value)
                        }
                    },
                    onConfirm = { showZoneGroupPickerDialog = false },
                    onCancel = {
                        group = snapshot
                        showZoneGroupPickerDialog = false
                    },
                    allowCreate = true
                )
            }

            if (showDeleteTrackingConfirmation) {
                AlertDialog(
                    onDismissRequest = { showDeleteTrackingConfirmation = false },
                    title = { Text(stringResource(R.string.zone_tracking_delete_confirm_title)) },
                    text = { Text(stringResource(R.string.zone_tracking_delete_confirm_message)) },
                    confirmButton = {
                        Button(onClick = {
                            val window = TrackingPolicy.buildDeletionWindow(
                                selectAll = deleteTrackingSelectAll,
                                allLogs = trackingLogs,
                                startInclusive = TrackingPolicy.parseDateTimeInputOrNull(deleteTrackingStartDraft),
                                endInclusive = TrackingPolicy.parseDateTimeInputOrNull(deleteTrackingEndDraft)
                            )
                            showDeleteTrackingConfirmation = false
                            if (window != null) {
                                (context as? MainActivity)?.lifecycleScope?.launch {
                                    val deleted = trackingLogDao.deleteByZoneAndTimestampRange(zoneId, window.startInclusive, window.endInclusive)
                                    deleteTrackingFeedback = context.getString(R.string.zone_tracking_delete_deleted_count, deleted)
                                }
                            }
                        }) { Text(stringResource(R.string.action_delete)) }
                    },
                    dismissButton = {
                        Button(onClick = { showDeleteTrackingConfirmation = false }) { Text(stringResource(R.string.action_cancel)) }
                    }
                )
            }

            if (!isNew) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Button(
                        onClick = { deleteConfirmationState = deleteConfirmationState.request(zoneId) },
                        modifier = Modifier
                            .fillMaxWidth(DeleteButtonUxPolicy.DETAIL_MAX_WIDTH_FRACTION)
                            .height(DeleteButtonUxPolicy.DETAIL_MIN_HEIGHT_DP.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) { Text(stringResource(R.string.action_delete)) }
                }
            }

            if (deleteConfirmationState.isVisible) {
                AlertDialog(
                    onDismissRequest = {
                        deleteConfirmationState = deleteConfirmationState.cancel()
                    },
                    title = { Text(stringResource(R.string.zone_delete_title)) },
                    text = { Text(stringResource(R.string.zone_delete_message)) },
                    confirmButton = {
                        Button(onClick = {
                            val (zoneToDelete, clearedState) = deleteConfirmationState.consumeConfirmed()
                            deleteConfirmationState = clearedState
                            if (!zoneToDelete.isNullOrBlank()) {
                                (context as? MainActivity)?.lifecycleScope?.launch {
                                    deleteZoneAndReassignFinds(
                                        zoneId = zoneToDelete,
                                        zoneDao = zoneDao,
                                        findDao = findDao,
                                        updatedAt = System.currentTimeMillis()
                                    )
                                    onBack()
                                }
                            }
                        }) { Text(stringResource(R.string.action_delete)) }
                    },
                    dismissButton = {
                        Button(onClick = {
                            deleteConfirmationState = deleteConfirmationState.cancel()
                        }) { Text(stringResource(R.string.action_cancel)) }
                    }
                )
            }

        }
    }

        if (showZoneMapEditor) {
            ZoneMapEditorOverlay(
                visible = true,
                title = stringResource(if (isNew) R.string.zone_create_title else R.string.zone_edit_title),
                centerLat = centerLat,
                centerLng = centerLng,
                points = points,
                contextZones = allZones.filter { it.id != zoneId },
                onDismiss = { showZoneMapEditor = false },
                onApplyPoints = {
                    zoneDraft = ZonePolygon.toDraftText(it)
                    showZoneMapEditor = false
                },
                onAddPoint = { draftPoints, point ->
                    val otherZonePolygons = allZones
                        .filter { it.id != zoneId }
                        .map { safeZoneFromStored(it.polygonDraft, it.polygonJson) }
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
