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
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material.icons.outlined.RemoveCircle
import androidx.compose.material.icons.outlined.Sell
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ZonesScreen(
    zoneDao: ZoneDao,
    findsDao: be.wolf.metalfinds.data.FindDao,
    filterState: ZoneTabFilterState,
    onFilterStateChange: (ZoneTabFilterState) -> Unit,
    sortState: ZoneSortState,
    onSortStateChange: (ZoneSortState) -> Unit,
    onCreate: () -> Unit,
    onEdit: (String) -> Unit
) {
    val context = LocalContext.current
    val trackingLogDao = remember(context) { AppDb.get(context).trackingLogDao() }
    var zones by remember { mutableStateOf(emptyList<ZoneEntity>()) }
    var finds by remember { mutableStateOf(emptyList<FindEntity>()) }
    var trackingLogs by remember { mutableStateOf(emptyList<TrackingLogEntity>()) }
    val trackingIntervalMillis by TrackingPreferences.observeIntervalMillis(context).collectAsState(initial = TrackingPreferences.getIntervalMillis(context))
    var showFilterDialog by rememberSaveable { mutableStateOf(false) }
    var showSortMenu by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        zoneDao.observeAll().collectLatest { zones = it }
    }

    LaunchedEffect(Unit) {
        findsDao.observeAll().collectLatest { finds = it }
    }
    LaunchedEffect(Unit) {
        trackingLogDao.observeAll().collectLatest { trackingLogs = it }
    }

    LaunchedEffect(zones) {
        val host = context as? MainActivity ?: return@LaunchedEffect
        val missingPreviews = zones.filter { it.previewImagePath.isNullOrBlank() }
        if (missingPreviews.isEmpty()) return@LaunchedEffect
        host.lifecycleScope.launch(Dispatchers.IO) {
            missingPreviews.forEach { zone ->
                val points = safeZoneFromStored(zone.polygonDraft, zone.polygonJson)
                val previewPath = ZonePreviewSnapshotService.generatePreview(context, zone.id, points) ?: return@forEach
                zoneDao.upsert(zone.copy(previewImagePath = previewPath, updatedAt = System.currentTimeMillis()))
            }
        }
    }

    val tagSuggestions = remember(zones) { FilterSuggestionPolicy.tagSuggestionsFromCsv(zones.map { it.tagsCsv }) }
    val groupSuggestions = remember(zones) { FilterSuggestionPolicy.groupSuggestions(zones.map { it.groupName }) }
    val zoneNameSuggestions = remember(zones) {
        zones.map { it.name.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedBy { it.lowercase() }
    }

    val lastAcquiredByZoneName = remember(finds) {
        finds.groupBy { it.zoneName.trim().lowercase() }
            .mapValues { (_, items) -> items.maxOfOrNull { it.acquiredAt ?: it.foundAt } ?: Long.MIN_VALUE }
    }
    val findCountByZoneName = remember(finds) {
        ZoneListPresentationPolicy.findCountsByZoneName(finds)
    }
    val trackingLogsByZoneId = remember(trackingLogs) { trackingLogs.groupBy { it.zoneId } }
    val trackedDurationByZoneId = remember(trackingLogsByZoneId) {
        trackingLogsByZoneId.mapValues { (_, logs) ->
            TrackingPolicy.trackedDurationMillis(logs)
        }
    }

    val filteredZones = zones.filter { zone ->
        ZoneFilterPolicy.matches(
            tagsCsv = zone.tagsCsv,
            groupName = zone.groupName,
            tagFilter = filterState.tagFilter,
            excludeTagFilter = filterState.excludeTagFilter,
            groupFilter = filterState.groupFilter,
            name = zone.name,
            nameFilter = filterState.zoneNameFilter
        )
    }.let { visibleZones ->
        when (sortState.option) {
            ZoneSortOption.LastFindAcquired -> {
                val comparator = if (sortState.direction == SortDirection.Descending) {
                    compareByDescending<ZoneEntity> { lastAcquiredByZoneName[it.name.trim().lowercase()] ?: Long.MIN_VALUE }
                        .thenBy { it.name.lowercase() }
                } else {
                    compareBy<ZoneEntity> { lastAcquiredByZoneName[it.name.trim().lowercase()] ?: Long.MIN_VALUE }
                        .thenBy { it.name.lowercase() }
                }
                visibleZones.sortedWith(comparator)
            }
            ZoneSortOption.Group -> {
                val comparator = if (sortState.direction == SortDirection.Descending) {
                    compareByDescending<ZoneEntity> { it.groupName.lowercase() }
                        .thenByDescending { it.name.lowercase() }
                } else {
                    compareBy<ZoneEntity> { it.groupName.lowercase() }
                        .thenBy { it.name.lowercase() }
                }
                visibleZones.sortedWith(comparator)
            }
            ZoneSortOption.Finds -> ZoneListPresentationPolicy.sortByFindCount(
                zones = visibleZones,
                findCountsByZoneName = findCountByZoneName,
                descending = sortState.direction == SortDirection.Descending
            )
            ZoneSortOption.Tracked -> {
                val comparator = if (sortState.direction == SortDirection.Descending) {
                    compareByDescending<ZoneEntity> { trackedDurationByZoneId[it.id] ?: 0L }
                        .thenBy { it.name.lowercase() }
                } else {
                    compareBy<ZoneEntity> { trackedDurationByZoneId[it.id] ?: 0L }
                        .thenBy { it.name.lowercase() }
                }
                visibleZones.sortedWith(comparator)
            }
        }
    }
    val zoneListState = rememberLazyListState()
    val zoneScrollSectionLabelForIndex = remember(filteredZones, sortState, findCountByZoneName, lastAcquiredByZoneName, trackingLogsByZoneId) {
        { index: Int ->
            filteredZones.getOrNull(index)?.let { topZone ->
                when (sortState.option) {
                    ZoneSortOption.LastFindAcquired -> {
                        val labelValue = lastAcquiredByZoneName[topZone.name.trim().lowercase()]?.takeIf { it != Long.MIN_VALUE }
                        formatEpochDate(labelValue)
                    }
                    ZoneSortOption.Group -> displayOptionalLabel(topZone.groupName)
                    ZoneSortOption.Finds -> (findCountByZoneName[topZone.name.trim().lowercase()] ?: 0).toString()
                    ZoneSortOption.Tracked -> TrackingPolicy.trackedHoursText(
                        trackingLogsByZoneId[topZone.id].orEmpty()
                    )
                }
            }
        }
    }

    var multiSelectMode by rememberSaveable { mutableStateOf(false) }
    var selectedZoneIds by remember { mutableStateOf(setOf<String>()) }
    var addTagsDraft by rememberSaveable { mutableStateOf("") }
    var removeTagsDraft by rememberSaveable { mutableStateOf("") }
    var groupDraft by rememberSaveable { mutableStateOf("") }
    // Staged like the other drafts: clearing the group is armed here and only committed on Apply.
    var clearGroupStaged by rememberSaveable { mutableStateOf(false) }
    var showBulkDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteSelectionConfirm by rememberSaveable { mutableStateOf(false) }

    fun parseCsv(input: String): Set<String> =
        input.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            androidx.compose.material3.FloatingActionButton(
                onClick = onCreate,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text("+", fontSize = 28.sp)
            }
        }
    ) { pad ->
        Column(Modifier.mainTabScreenContainer(pad)) {
            val zoneSortOptions = listOf(
                SortMenuOption(ZoneSortOption.LastFindAcquired, R.string.sort_label_time, Icons.Filled.CalendarMonth),
                SortMenuOption(ZoneSortOption.Group, R.string.sort_label_group, Icons.Filled.Description),
                SortMenuOption(ZoneSortOption.Finds, R.string.sort_label_finds, findsIcon),
                SortMenuOption(ZoneSortOption.Tracked, R.string.sort_label_tracked, Icons.Filled.HourglassTop)
            )
            val selectedZoneSortOption = zoneSortOptions.first { it.value == sortState.option }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SortSelectionButton(
                        selectedIcon = selectedZoneSortOption.icon,
                        contentDescription = stringResource(selectedZoneSortOption.labelRes),
                        onClick = { showSortMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        zoneSortOptions.forEach { option ->
                            DropdownMenuItem(
                                leadingIcon = { Icon(option.icon, contentDescription = null) },
                                text = { Text(stringResource(option.labelRes)) },
                                onClick = {
                                    val defaultDirection = when (option.value) {
                                        ZoneSortOption.LastFindAcquired -> SortDirection.Descending
                                        ZoneSortOption.Group -> SortDirection.Ascending
                                        ZoneSortOption.Finds -> SortDirection.Descending
                                        ZoneSortOption.Tracked -> SortDirection.Descending
                                    }
                                    onSortStateChange(ZoneSortState(option = option.value, direction = defaultDirection))
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
                Button(
                    onClick = { onSortStateChange(sortState.copy(direction = sortState.direction.toggled())) }
                ) {
                    Icon(
                        imageVector = if (sortState.direction == SortDirection.Descending) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                        contentDescription = stringResource(
                            if (sortState.direction == SortDirection.Descending) R.string.sort_direction_descending else R.string.sort_direction_ascending
                        )
                    )
                }
                FilterActionButton(
                    activeFilterCount = filterState.activeFilterCount,
                    onClick = { showFilterDialog = true },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (multiSelectMode) {
                            showBulkDialog = true
                        } else {
                            multiSelectMode = true
                        }
                    },
                    colors = if (multiSelectMode) {
                        ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32), contentColor = Color.White)
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (multiSelectMode) Icons.Filled.ArrowForwardIos else Icons.Filled.TableRows,
                        contentDescription = if (multiSelectMode) stringResource(R.string.action_next_step) else stringResource(R.string.action_batch_update)
                    )
                }
            }

            if (multiSelectMode) {
                Spacer(Modifier.height(8.dp))
                BatchSelectionSummaryRow(
                    selectedCountLabel = stringResource(R.string.zones_selected_count, selectedZoneIds.size),
                    onSelectAll = {
                        selectedZoneIds = BatchSelectionPolicy.selectAll(selectedZoneIds, filteredZones.map { it.id })
                    },
                    onDeselectAll = {
                        selectedZoneIds = BatchSelectionPolicy.deselectAll(selectedZoneIds, filteredZones.map { it.id })
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (showBulkDialog) {
                var showAddTagsPicker by remember(showBulkDialog) { mutableStateOf(false) }
                var showRemoveTagsPicker by remember(showBulkDialog) { mutableStateOf(false) }
                var showGroupBatchPicker by remember(showBulkDialog) { mutableStateOf(false) }
                val hasSelection = selectedZoneIds.isNotEmpty()
                BatchUpdateSheet(
                    title = stringResource(R.string.action_batch_update),
                    subtitle = if (hasSelection) {
                        stringResource(R.string.batch_selection_count, selectedZoneIds.size)
                    } else {
                        stringResource(R.string.batch_selection_empty)
                    },
                    applyEnabled = hasSelection && (
                        BatchApplyStatePolicy.canApplyAny(selectedZoneIds.size, addTagsDraft, removeTagsDraft, groupDraft) || clearGroupStaged
                    ),
                    onClose = {
                        showBulkDialog = false
                        multiSelectMode = false
                        selectedZoneIds = emptySet()
                    },
                    onApply = {
                        val additions = parseCsv(addTagsDraft)
                        val removals = parseCsv(removeTagsDraft)
                        val group = groupDraft.trim()
                        val clearGroup = clearGroupStaged
                        if (additions.isNotEmpty() || removals.isNotEmpty() || group.isNotBlank() || clearGroup) {
                            val selectedZones = zones.filter { it.id in selectedZoneIds }
                            (context as? MainActivity)?.lifecycleScope?.launch {
                                val now = System.currentTimeMillis()
                                selectedZones.forEach { zone ->
                                    var mergedTags = parseCsv(zone.tagsCsv).toList()
                                    if (additions.isNotEmpty()) mergedTags = (mergedTags + additions).distinct()
                                    if (removals.isNotEmpty()) mergedTags = mergedTags.filterNot { it in removals }
                                    val groupToApply = when {
                                        group.isNotBlank() -> group
                                        clearGroup -> ""
                                        else -> zone.groupName
                                    }
                                    zoneDao.upsert(zone.copy(tagsCsv = mergedTags.joinToString(","), groupName = groupToApply, updatedAt = now))
                                }
                            }
                            addTagsDraft = BatchApplyStatePolicy.resetAfterApply()
                            removeTagsDraft = BatchApplyStatePolicy.resetAfterApply()
                            groupDraft = BatchApplyStatePolicy.resetAfterApply()
                            clearGroupStaged = false
                            showBulkDialog = false
                            multiSelectMode = false
                            selectedZoneIds = emptySet()
                        }
                    }
                ) {
                    FilterPickerRow(
                        icon = Icons.Outlined.AddCircle,
                        title = stringResource(R.string.label_tags_add_csv),
                        placeholder = stringResource(R.string.batch_select_tags_add),
                        values = TagPickerPolicy.parseCsv(addTagsDraft),
                        onRemoveValue = { addTagsDraft = TagPickerPolicy.removeTag(addTagsDraft, it) },
                        onClick = { showAddTagsPicker = true }
                    )
                    FilterPickerRow(
                        icon = Icons.Outlined.RemoveCircle,
                        title = stringResource(R.string.label_tags_remove_csv),
                        placeholder = stringResource(R.string.batch_select_tags_remove),
                        values = TagPickerPolicy.parseCsv(removeTagsDraft),
                        onRemoveValue = { removeTagsDraft = TagPickerPolicy.removeTag(removeTagsDraft, it) },
                        onClick = { showRemoveTagsPicker = true }
                    )
                    FilterPickerRow(
                        icon = Icons.Outlined.Group,
                        title = stringResource(R.string.label_group_to_set),
                        placeholder = stringResource(R.string.batch_select_group),
                        values = TagPickerPolicy.parseCsv(groupDraft),
                        onRemoveValue = { groupDraft = "" },
                        onClick = { showGroupBatchPicker = true }
                    )

                    BatchDangerActions(
                        deleteLabel = stringResource(R.string.action_delete_zones),
                        enabled = hasSelection,
                        clearGroupArmed = clearGroupStaged,
                        onToggleClearGroup = {
                            clearGroupStaged = !clearGroupStaged
                            if (clearGroupStaged) groupDraft = ""
                        },
                        onDelete = { showDeleteSelectionConfirm = true }
                    )
                }

                if (showAddTagsPicker) {
                    val snapshot = remember { addTagsDraft }
                    SelectionPickerDialog(
                        title = stringResource(R.string.tag_picker_title),
                        selectedTitle = stringResource(R.string.tag_picker_selected_title),
                        selectedValues = TagPickerPolicy.parseCsv(addTagsDraft),
                        popularValues = TagPickerPolicy.popularTags(zones.map { it.tagsCsv }).map { it.tag to it.count },
                        recentValues = TagPickerPolicy.recentTags(zones.sortedByDescending { it.updatedAt }.map { it.tagsCsv }),
                        singleSelect = false,
                        onToggleValue = { addTagsDraft = TagPickerPolicy.toggleTag(addTagsDraft, it) },
                        onConfirm = { showAddTagsPicker = false },
                        onCancel = {
                            addTagsDraft = snapshot
                            showAddTagsPicker = false
                        },
                        allowCreate = true
                    )
                }
                if (showRemoveTagsPicker) {
                    val snapshot = remember { removeTagsDraft }
                    SelectionPickerDialog(
                        title = stringResource(R.string.tag_picker_title),
                        selectedTitle = stringResource(R.string.tag_picker_selected_title),
                        selectedValues = TagPickerPolicy.parseCsv(removeTagsDraft),
                        popularValues = TagPickerPolicy.availableTagsForRemoval(zones.filter { it.id in selectedZoneIds }.map { it.tagsCsv }).map { it.tag to it.count },
                        recentValues = TagPickerPolicy.recentTags(zones.filter { it.id in selectedZoneIds }.sortedByDescending { it.updatedAt }.map { it.tagsCsv }),
                        singleSelect = false,
                        onToggleValue = { removeTagsDraft = TagPickerPolicy.toggleTag(removeTagsDraft, it) },
                        onConfirm = { showRemoveTagsPicker = false },
                        onCancel = {
                            removeTagsDraft = snapshot
                            showRemoveTagsPicker = false
                        }
                    )
                }
                if (showGroupBatchPicker) {
                    val snapshot = remember { groupDraft }
                    SelectionPickerDialog(
                        title = stringResource(R.string.group_picker_title),
                        selectedTitle = stringResource(R.string.group_picker_selected_title),
                        selectedValues = groupDraft.takeIf { it.isNotBlank() }?.let { listOf(TagPickerPolicy.sanitize(it)) } ?: emptyList(),
                        popularValues = TagPickerPolicy.popularValues(zones.map { it.groupName }).map { it.tag to it.count },
                        recentValues = TagPickerPolicy.recentValues(zones.sortedByDescending { it.updatedAt }.map { it.groupName }),
                        singleSelect = true,
                        onToggleValue = { value ->
                            val next = if (groupDraft.trim().equals(value, true)) "" else TagPickerPolicy.setSingleValue(value)
                            groupDraft = next
                            // Setting a group and clearing it are opposite intents; picking one disarms the other.
                            if (next.isNotBlank()) clearGroupStaged = false
                        },
                        onConfirm = { showGroupBatchPicker = false },
                        onCancel = {
                            groupDraft = snapshot
                            showGroupBatchPicker = false
                        },
                        allowCreate = true
                    )
                }
            }

            if (showDeleteSelectionConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteSelectionConfirm = false },
                    title = { Text(stringResource(R.string.zone_delete_title)) },
                    text = { Text(stringResource(R.string.zone_delete_message)) },
                    confirmButton = {
                        Button(onClick = {
                            showDeleteSelectionConfirm = false
                            (context as? MainActivity)?.lifecycleScope?.launch {
                                zones.filter { it.id in selectedZoneIds }.forEach { zone ->
                                    zoneDao.deleteById(zone.id)
                                }
                                reassignFindZoneNames(
                                    findDao = findsDao,
                                    zoneDao = zoneDao,
                                    updatedAt = System.currentTimeMillis(),
                                    resetReadyStatusWhenZoneBecomesUndefined = true
                                )
                            }
                            showBulkDialog = false
                            multiSelectMode = false
                            selectedZoneIds = emptySet()
                        }) { Text(stringResource(R.string.action_delete)) }
                    },
                    dismissButton = {
                        Button(onClick = { showDeleteSelectionConfirm = false }) { Text(stringResource(R.string.action_cancel)) }
                    }
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.zones_showing_count, filteredZones.size, zones.size))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                LazyColumn(
                    state = zoneListState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(bottom = MainTabBottomContentPadding)
                ) {
                    items(filteredZones, key = { it.id }) { zone ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (ZoneCardTapPolicy.shouldOpenDetail(multiSelectMode)) {
                                    onEdit(zone.id)
                                } else {
                                    val isSelected = zone.id in selectedZoneIds
                                    selectedZoneIds = if (ZoneCardTapPolicy.toggledSelection(isSelected)) {
                                        selectedZoneIds + zone.id
                                    } else {
                                        selectedZoneIds - zone.id
                                    }
                                }
                            }
                        ) {
                            Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (multiSelectMode) {
                                    Text(if (zone.id in selectedZoneIds) stringResource(R.string.item_selected_checked) else stringResource(R.string.item_tap_to_select), style = MaterialTheme.typography.labelSmall)
                                }
                                val zonePoints = safeZoneFromStored(zone.polygonDraft, zone.polygonJson)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ZoneListThumbnail(
                                        previewImagePath = zone.previewImagePath,
                                        points = zonePoints
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(zone.name.ifBlank { stringResource(R.string.zone_unnamed) }, style = MaterialTheme.typography.bodyMedium, lineHeight = 16.sp)
                                        Text(stringResource(R.string.label_description_value, zone.description.ifBlank { "-" }), style = MaterialTheme.typography.bodySmall, lineHeight = 14.sp)
                                        Text(stringResource(R.string.label_group_value, zone.groupName.ifBlank { "-" }), style = MaterialTheme.typography.bodySmall, lineHeight = 14.sp)
                                        Text(stringResource(R.string.label_tags_value, zone.tagsCsv.ifBlank { "-" }), style = MaterialTheme.typography.bodySmall, lineHeight = 14.sp)
                                        Text(
                                            stringResource(
                                                R.string.label_tracked_hours_value,
                                                TrackingPolicy.trackedHoursText(
                                                    trackingLogsByZoneId[zone.id].orEmpty()
                                                )
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            lineHeight = 14.sp
                                        )
                                        Text(
                                            stringResource(
                                                R.string.label_finds_value,
                                                findCountByZoneName[zone.name.trim().lowercase()] ?: 0
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                ListScrollIndicatorOverlay(
                    listState = zoneListState,
                    itemCount = filteredZones.size,
                    sectionLabelForIndex = zoneScrollSectionLabelForIndex,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }

        if (showFilterDialog) {
            var dialogFilterState by remember(filterState, showFilterDialog) { mutableStateOf(filterState) }
            var showTagFilterPicker by remember(showFilterDialog) { mutableStateOf(false) }
            var showExcludeTagFilterPicker by remember(showFilterDialog) { mutableStateOf(false) }
            var showGroupFilterPicker by remember(showFilterDialog) { mutableStateOf(false) }
            var showZoneNameFilterPicker by remember(showFilterDialog) { mutableStateOf(false) }

            val previewMatchCount = remember(zones, dialogFilterState) {
                zones.count { zone ->
                    ZoneFilterPolicy.matches(
                        tagsCsv = zone.tagsCsv,
                        groupName = zone.groupName,
                        tagFilter = dialogFilterState.tagFilter,
                        excludeTagFilter = dialogFilterState.excludeTagFilter,
                        groupFilter = dialogFilterState.groupFilter,
                        name = zone.name,
                        nameFilter = dialogFilterState.zoneNameFilter
                    )
                }
            }

            FilterSheet(
                title = stringResource(R.string.zones_filter_title),
                subtitle = if (dialogFilterState.activeFilterCount > 0) {
                    stringResource(R.string.filter_preview_matches, previewMatchCount, zones.size)
                } else {
                    stringResource(R.string.filter_sheet_subtitle)
                },
                hasActiveFilters = dialogFilterState.activeFilterCount > 0,
                onApply = {
                    onFilterStateChange(dialogFilterState)
                    showFilterDialog = false
                },
                onClear = { dialogFilterState = ZoneTabFilterState() },
                onCancel = { showFilterDialog = false }
            ) {
                FilterPickerRow(
                    icon = Icons.Outlined.Sell,
                    title = stringResource(R.string.filter_by_tag),
                    placeholder = stringResource(R.string.filter_select_tag),
                    values = TagPickerPolicy.parseCsv(dialogFilterState.tagFilter),
                    onRemoveValue = { value ->
                        dialogFilterState = dialogFilterState.copy(
                            tagFilter = TagPickerPolicy.removeTag(dialogFilterState.tagFilter, value)
                        )
                    },
                    onClick = { showTagFilterPicker = true }
                )
                FilterPickerRow(
                    icon = Icons.Outlined.DoNotDisturbOn,
                    title = stringResource(R.string.filter_exclude_by_tag),
                    placeholder = stringResource(R.string.filter_select_tag),
                    values = TagPickerPolicy.parseCsv(dialogFilterState.excludeTagFilter),
                    onRemoveValue = { value ->
                        dialogFilterState = dialogFilterState.copy(
                            excludeTagFilter = TagPickerPolicy.removeTag(dialogFilterState.excludeTagFilter, value)
                        )
                    },
                    onClick = { showExcludeTagFilterPicker = true }
                )
                FilterPickerRow(
                    icon = Icons.Outlined.Group,
                    title = stringResource(R.string.filter_by_group),
                    placeholder = stringResource(R.string.filter_select_group),
                    values = TagPickerPolicy.parseCsv(dialogFilterState.groupFilter),
                    onRemoveValue = { value ->
                        dialogFilterState = dialogFilterState.copy(
                            groupFilter = TagPickerPolicy.removeTag(dialogFilterState.groupFilter, value)
                        )
                    },
                    onClick = { showGroupFilterPicker = true }
                )
                FilterPickerRow(
                    icon = Icons.Outlined.PinDrop,
                    title = stringResource(R.string.filter_by_zone_name),
                    placeholder = stringResource(R.string.filter_select_zone),
                    values = TagPickerPolicy.parseCsv(dialogFilterState.zoneNameFilter),
                    onRemoveValue = { value ->
                        dialogFilterState = dialogFilterState.copy(
                            zoneNameFilter = TagPickerPolicy.removeTag(dialogFilterState.zoneNameFilter, value)
                        )
                    },
                    onClick = { showZoneNameFilterPicker = true }
                )
            }

            if (showTagFilterPicker) {
                val snapshot = remember { dialogFilterState }
                SelectionPickerDialog(
                    title = stringResource(R.string.tag_picker_title),
                    selectedTitle = stringResource(R.string.tag_picker_selected_title),
                    selectedValues = TagPickerPolicy.parseCsv(dialogFilterState.tagFilter),
                    popularValues = TagPickerPolicy.popularTags(zones.map { it.tagsCsv })
                        .filterNot { popular -> TagPickerPolicy.parseCsv(dialogFilterState.excludeTagFilter).any { it.equals(popular.tag, ignoreCase = true) } }
                        .map { it.tag to it.count },
                    recentValues = TagPickerPolicy.recentTags(zones.sortedByDescending { it.updatedAt }.map { it.tagsCsv })
                        .filterNot { recent -> TagPickerPolicy.parseCsv(dialogFilterState.excludeTagFilter).any { it.equals(recent, ignoreCase = true) } },
                    singleSelect = false,
                    onToggleValue = { value ->
                        val next = TagPickerPolicy.toggleTag(dialogFilterState.tagFilter, value)
                        dialogFilterState = dialogFilterState.copy(
                            tagFilter = next,
                            excludeTagFilter = TagPickerPolicy.subtractTags(dialogFilterState.excludeTagFilter, next)
                        )
                    },
                    onConfirm = { showTagFilterPicker = false },
                    onCancel = {
                        dialogFilterState = snapshot
                        showTagFilterPicker = false
                    }
                )
            }

            if (showExcludeTagFilterPicker) {
                val snapshot = remember { dialogFilterState }
                SelectionPickerDialog(
                    title = stringResource(R.string.tag_picker_title),
                    selectedTitle = stringResource(R.string.tag_picker_selected_title),
                    selectedValues = TagPickerPolicy.parseCsv(dialogFilterState.excludeTagFilter),
                    popularValues = TagPickerPolicy.popularTags(zones.map { it.tagsCsv })
                        .filterNot { popular -> TagPickerPolicy.parseCsv(dialogFilterState.tagFilter).any { it.equals(popular.tag, ignoreCase = true) } }
                        .map { it.tag to it.count },
                    recentValues = TagPickerPolicy.recentTags(zones.sortedByDescending { it.updatedAt }.map { it.tagsCsv })
                        .filterNot { recent -> TagPickerPolicy.parseCsv(dialogFilterState.tagFilter).any { it.equals(recent, ignoreCase = true) } },
                    singleSelect = false,
                    onToggleValue = { value ->
                        val next = TagPickerPolicy.toggleTag(dialogFilterState.excludeTagFilter, value)
                        dialogFilterState = dialogFilterState.copy(
                            excludeTagFilter = next,
                            tagFilter = TagPickerPolicy.subtractTags(dialogFilterState.tagFilter, next)
                        )
                    },
                    onConfirm = { showExcludeTagFilterPicker = false },
                    onCancel = {
                        dialogFilterState = snapshot
                        showExcludeTagFilterPicker = false
                    }
                )
            }

            if (showGroupFilterPicker) {
                val snapshot = remember { dialogFilterState }
                SelectionPickerDialog(
                    title = stringResource(R.string.group_picker_title),
                    selectedTitle = stringResource(R.string.group_picker_selected_title),
                    selectedValues = TagPickerPolicy.parseCsv(dialogFilterState.groupFilter),
                    popularValues = TagPickerPolicy.popularValues(zones.map { it.groupName }).map { it.tag to it.count },
                    recentValues = TagPickerPolicy.recentValues(zones.sortedByDescending { it.updatedAt }.map { it.groupName }),
                    singleSelect = false,
                    onToggleValue = { value ->
                        dialogFilterState = dialogFilterState.copy(
                            groupFilter = TagPickerPolicy.toggleTag(dialogFilterState.groupFilter, value)
                        )
                    },
                    onConfirm = { showGroupFilterPicker = false },
                    onCancel = {
                        dialogFilterState = snapshot
                        showGroupFilterPicker = false
                    }
                )
            }

            if (showZoneNameFilterPicker) {
                val snapshot = remember { dialogFilterState }
                SelectionPickerDialog(
                    title = stringResource(R.string.zone_name_picker_title),
                    selectedTitle = stringResource(R.string.zone_name_picker_selected_title),
                    selectedValues = TagPickerPolicy.parseCsv(dialogFilterState.zoneNameFilter),
                    popularValues = TagPickerPolicy.popularValues(zones.map { it.name }).map { it.tag to it.count },
                    recentValues = TagPickerPolicy.recentValues(zones.sortedByDescending { it.updatedAt }.map { it.name }),
                    singleSelect = false,
                    onToggleValue = { value ->
                        dialogFilterState = dialogFilterState.copy(
                            zoneNameFilter = TagPickerPolicy.toggleTag(dialogFilterState.zoneNameFilter, value)
                        )
                    },
                    onConfirm = { showZoneNameFilterPicker = false },
                    onCancel = {
                        dialogFilterState = snapshot
                        showZoneNameFilterPicker = false
                    }
                )
            }
        }
    }
}

@Composable
internal fun ZoneListThumbnail(
    previewImagePath: String?,
    points: List<ZonePoint>
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(8.dp)
    val previewFile = remember(previewImagePath) {
        ImageStorageService.resolveLegacyLocalFile(context, previewImagePath)?.takeIf { it.exists() }
    }

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(3.dp)
    ) {
        if (previewFile != null) {
            AsyncImage(
                model = previewFile,
                contentDescription = stringResource(R.string.cd_zone_preview),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (points.size < 3) {
            Text(stringResource(R.string.zone_no_map), style = MaterialTheme.typography.labelSmall)
        } else {
            Text(stringResource(R.string.zone_preview_pending), style = MaterialTheme.typography.labelSmall, lineHeight = 12.sp)
        }
    }
}

@Suppress("unused")
@Composable
internal fun ZoneOverviewCard(zones: List<ZoneEntity>) {
    val zonePolygons = zones.map { zone -> zone to safeZoneFromStored(zone.polygonDraft, zone.polygonJson) }
        .filter { it.second.size >= 3 }

    val allPoints = zonePolygons.flatMap { it.second }
    val minLat = allPoints.minOfOrNull { it.latitude }
    val maxLat = allPoints.maxOfOrNull { it.latitude }
    val minLon = allPoints.minOfOrNull { it.longitude }
    val maxLon = allPoints.maxOfOrNull { it.longitude }

    val latRange = ((maxLat ?: 0.0) - (minLat ?: 0.0)).takeIf { it > 0.0 } ?: 1.0
    val lonRange = ((maxLon ?: 0.0) - (minLon ?: 0.0)).takeIf { it > 0.0 } ?: 1.0

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.zone_overview_title))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF1EEE4))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                if (zonePolygons.isEmpty()) {
                    Text(stringResource(R.string.zone_no_polygons_yet), style = MaterialTheme.typography.bodySmall)
                } else {
                    val roadColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f)
                    val waterColor = Color(0xFF9ED5F2).copy(alpha = 0.55f)
                    val parkColor = Color(0xFFCFE9C9)
                    Canvas(modifier = Modifier.fillMaxSize()) {

                        drawRect(
                            color = waterColor,
                            topLeft = Offset(x = size.width * 0.68f, y = 0f),
                            size = Size(width = size.width * 0.32f, height = size.height * 0.42f)
                        )
                        drawCircle(color = parkColor, radius = size.minDimension * 0.18f, center = Offset(size.width * 0.16f, size.height * 0.22f))
                        drawCircle(color = parkColor.copy(alpha = 0.8f), radius = size.minDimension * 0.14f, center = Offset(size.width * 0.80f, size.height * 0.78f))
                        drawLine(roadColor, Offset(0f, size.height * 0.30f), Offset(size.width, size.height * 0.60f), strokeWidth = 2f)
                        drawLine(roadColor, Offset(size.width * 0.08f, 0f), Offset(size.width * 0.85f, size.height), strokeWidth = 1.8f)

                        val inset = size.minDimension * 0.06f
                        val drawableWidth = size.width - inset * 2
                        val drawableHeight = size.height - inset * 2

                        zonePolygons.forEachIndexed { index, (_, points) ->
                            val polygonPath = Path()
                            points.forEachIndexed { pointIndex, point ->
                                val px = inset + ((((point.longitude - (minLon ?: point.longitude)) / lonRange).toFloat()) * drawableWidth)
                                val py = inset + ((1f - (((point.latitude - (minLat ?: point.latitude)) / latRange).toFloat())) * drawableHeight)
                                if (pointIndex == 0) polygonPath.moveTo(px, py) else polygonPath.lineTo(px, py)
                            }
                            polygonPath.close()

                            val palette = listOf(
                                Color(0xFF1565C0),
                                Color(0xFF2E7D32),
                                Color(0xFF6A1B9A),
                                Color(0xFFEF6C00),
                                Color(0xFF00838F)
                            )
                            val strokeColor = palette[index % palette.size]
                            drawPath(path = polygonPath, color = strokeColor.copy(alpha = 0.22f))
                            drawPath(path = polygonPath, color = strokeColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f))
                        }
                    }
                }
            }
            Text(stringResource(R.string.zone_overview_count, zonePolygons.size))
            Text(stringResource(R.string.zone_overview_preview_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}
