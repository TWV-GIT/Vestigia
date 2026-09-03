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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material.icons.outlined.RemoveCircle
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Upload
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
internal fun FindsScreen(
    dao: be.wolf.metalfinds.data.FindDao,
    repository: FindRepository,
    zoneDao: ZoneDao,
    filterState: FindTabFilterState,
    zoneFilterState: ZoneTabFilterState,
    onFilterStateChange: (FindTabFilterState) -> Unit,
    sortState: FindSortState,
    onSortStateChange: (FindSortState) -> Unit,
    onCaptureForNew: () -> Unit,
    onImportForNew: (List<String>) -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val permissions = remember {
        arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    }
    var requestedOnce by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        requestedOnce = true
    }
    val permissionState = rememberPermissionsState(permissions, requestedOnce)

    val context = LocalContext.current
    var finds by remember { mutableStateOf(emptyList<FindEntity>()) }
    var zones by remember { mutableStateOf(emptyList<ZoneEntity>()) }
    var multiSelectMode by rememberSaveable { mutableStateOf(false) }
    var selectedFindIds by remember { mutableStateOf(setOf<String>()) }
    var addTagsDraft by rememberSaveable { mutableStateOf("") }
    var removeTagsDraft by rememberSaveable { mutableStateOf("") }
    var groupDraft by rememberSaveable { mutableStateOf("") }
    // Staged like the other drafts: clearing the group is armed here and only committed on Apply.
    var clearGroupStaged by rememberSaveable { mutableStateOf(false) }
    var bulkStatusSelection by rememberSaveable { mutableStateOf<String?>(null) }
    var showFilterDialog by rememberSaveable { mutableStateOf(false) }
    var showSortMenu by rememberSaveable { mutableStateOf(false) }
    var showBulkDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteSelectionConfirm by rememberSaveable { mutableStateOf(false) }
    var showExportedDraftBatchConfirm by rememberSaveable { mutableStateOf(false) }
    var showExportedReadyBatchBlocked by rememberSaveable { mutableStateOf(false) }
    var showAddFindDialog by rememberSaveable { mutableStateOf(false) }

    val importImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val selectedUris = uris.ifEmpty { return@rememberLauncherForActivityResult }
        (context as? MainActivity)?.lifecycleScope?.launch {
            val importedUris = selectedUris.mapNotNull { importExternalImageToLocalUri(context, it) }
            if (importedUris.isNotEmpty()) onImportForNew(importedUris)
        }
    }

    LaunchedEffect(Unit) {
        dao.observeAll().collectLatest { finds = it }
    }

    LaunchedEffect(Unit) {
        zoneDao.observeAll().collectLatest { zones = it }
    }

    fun parseTags(csv: String): Set<String> = csv.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()

    val tagSuggestions = remember(finds) { FilterSuggestionPolicy.tagSuggestionsFromCsv(finds.map { it.tagsCsv }) }
    val groupSuggestions = remember(finds) { FilterSuggestionPolicy.groupSuggestions(finds.map { it.groupName }) }
    val zoneNameSuggestions = remember(finds) {
        finds.map { it.zoneName.trim() }
            .filter { it.isNotBlank() && !it.equals("undefined", ignoreCase = true) }
            .distinct()
            .sortedBy { it.lowercase() }
    }

    val filteredZoneNames = remember(zones, zoneFilterState) {
        FindZoneFilterLinkagePolicy.filteredZoneNames(
            zones = zones,
            tagFilter = zoneFilterState.tagFilter,
            excludeTagFilter = zoneFilterState.excludeTagFilter,
            groupFilter = zoneFilterState.groupFilter,
            zoneNameFilter = zoneFilterState.zoneNameFilter
        )
    }

    val filteredFinds = FindZoneFilterLinkagePolicy.filteredFinds(
        finds = finds,
        filteredZoneNames = filteredZoneNames,
        tagFilter = filterState.tagFilter,
        excludeTagFilter = filterState.excludeTagFilter,
        groupFilter = filterState.groupFilter,
        zoneNameFilter = filterState.zoneNameFilter,
        startDateFilter = filterState.startDateFilter,
        endDateFilter = filterState.endDateFilter,
        includeDraft = filterState.includeDraftStatus,
        includeReady = filterState.includeReadyStatus,
        includeExported = filterState.includeExportedStatus,
        limitToFilteredZones = filterState.limitToFilteredZones
    ).let { visibleFinds ->
        val comparator = when (sortState.option) {
            FindSortOption.DateAcquired -> if (sortState.direction == SortDirection.Descending) {
                compareByDescending<FindEntity> { it.acquiredAt ?: it.foundAt }.thenByDescending { it.updatedAt }
            } else {
                compareBy<FindEntity> { it.acquiredAt ?: it.foundAt }.thenBy { it.updatedAt }
            }
            FindSortOption.Status -> if (sortState.direction == SortDirection.Descending) {
                compareByDescending<FindEntity> { findStatusSortRank(it.status) }.thenByDescending { it.acquiredAt ?: it.foundAt }
            } else {
                compareBy<FindEntity> { findStatusSortRank(it.status) }.thenByDescending { it.acquiredAt ?: it.foundAt }
            }
            FindSortOption.Zone -> if (sortState.direction == SortDirection.Descending) {
                compareByDescending<FindEntity> { it.zoneName.trim().lowercase() }.thenByDescending { it.acquiredAt ?: it.foundAt }
            } else {
                compareBy<FindEntity> { it.zoneName.trim().lowercase() }.thenByDescending { it.acquiredAt ?: it.foundAt }
            }
        }
        visibleFinds.sortedWith(comparator)
    }
    val undefinedZoneLabel = stringResource(R.string.zone_undefined)
    val findListState = rememberLazyListState()
    val findScrollSectionLabelForIndex = remember(filteredFinds, sortState, undefinedZoneLabel) {
        { index: Int ->
            filteredFinds.getOrNull(index)?.let { topFind ->
                when (sortState.option) {
                    FindSortOption.DateAcquired -> formatEpochDate(topFind.acquiredAt ?: topFind.foundAt)
                    FindSortOption.Status -> displayOptionalLabel(topFind.status)
                    FindSortOption.Zone -> displayZoneName(topFind.zoneName, undefinedZoneLabel)
                }
            }
        }
    }

    @Composable
    fun findCardBackgroundColor(status: String): Color = when (FindStatusBackgroundPolicy.backgroundFor(status)) {
        FindStatusBackgroundToken.WARNING_TINT -> Color(0xFFFFF8E1)
        FindStatusBackgroundToken.SUCCESS_TINT -> Color(0xFFE8F5E9)
        FindStatusBackgroundToken.ERROR_TINT -> Color(0xFFFFEBEE)
        FindStatusBackgroundToken.NEUTRAL_OUTLINE -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            androidx.compose.material3.FloatingActionButton(
                onClick = onCaptureForNew,
                modifier = Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val pressStartedAt = android.os.SystemClock.uptimeMillis()
                        val released = withTimeoutOrNull(FIND_ADD_LONG_PRESS_MILLIS) {
                            waitForUpOrCancellation(pass = PointerEventPass.Initial)
                        }
                        val pressDurationMillis = android.os.SystemClock.uptimeMillis() - pressStartedAt
                        if (released == null && FindAddEntryPolicy.shouldOpenImportChooser(pressDurationMillis)) {
                            showAddFindDialog = true
                            var keepConsuming = true
                            while (keepConsuming) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                                keepConsuming = event.changes.any { it.pressed }
                            }
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text("+", fontSize = 28.sp)
            }
        }
    ) { pad ->
        if (showAddFindDialog) {
            AlertDialog(
                onDismissRequest = { showAddFindDialog = false },
                title = { Text(stringResource(R.string.find_add_dialog_title)) },
                text = { Text(stringResource(R.string.find_add_dialog_message)) },
                confirmButton = {
                    Button(onClick = {
                        showAddFindDialog = false
                        onCaptureForNew()
                    }) { Text(stringResource(R.string.image_source_camera)) }
                },
                dismissButton = {
                    Button(onClick = {
                        showAddFindDialog = false
                        importImageLauncher.launch(arrayOf("image/*"))
                    }) { Text(stringResource(R.string.find_add_dialog_select_files)) }
                }
            )
        }
        Column(Modifier.mainTabScreenContainer(pad)) {
            if (!permissionState.allGranted) {
                Card {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.finds_permission_banner_title))
                        when {
                            permissionState.showRationale -> Text(stringResource(R.string.finds_permission_banner_rationale))
                            permissionState.deniedPermanently -> Text(stringResource(R.string.finds_permission_banner_denied))
                            else -> Text(stringResource(R.string.finds_permission_banner_prompt))
                        }
                        Button(onClick = {
                            permissionLauncher.launch(permissions)
                        }) { Text(stringResource(R.string.finds_permission_grant)) }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            val findSortOptions = listOf(
                SortMenuOption(FindSortOption.DateAcquired, R.string.sort_label_time, Icons.Filled.CalendarMonth),
                SortMenuOption(FindSortOption.Status, R.string.label_status, Icons.Filled.CheckCircle),
                SortMenuOption(FindSortOption.Zone, R.string.tab_zones, ImageVector.vectorResource(R.drawable.ic_zone))
            )
            val selectedFindSortOption = findSortOptions.first { it.value == sortState.option }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SortSelectionButton(
                        selectedIcon = selectedFindSortOption.icon,
                        contentDescription = stringResource(selectedFindSortOption.labelRes),
                        onClick = { showSortMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        findSortOptions.forEach { option ->
                            DropdownMenuItem(
                                leadingIcon = { Icon(option.icon, contentDescription = null) },
                                text = { Text(stringResource(option.labelRes)) },
                                onClick = {
                                    val defaultDirection = when (option.value) {
                                        FindSortOption.DateAcquired -> SortDirection.Descending
                                        FindSortOption.Status -> SortDirection.Ascending
                                        FindSortOption.Zone -> SortDirection.Ascending
                                    }
                                    onSortStateChange(FindSortState(option = option.value, direction = defaultDirection))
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
                    selectedCountLabel = stringResource(R.string.finds_selected_count, selectedFindIds.size),
                    onSelectAll = {
                        selectedFindIds = BatchSelectionPolicy.selectAll(selectedFindIds, filteredFinds.map { it.id })
                    },
                    onDeselectAll = {
                        selectedFindIds = BatchSelectionPolicy.deselectAll(selectedFindIds, filteredFinds.map { it.id })
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.finds_showing_count, filteredFinds.size, finds.size))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                LazyColumn(
                    state = findListState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(bottom = MainTabBottomContentPadding)
                ) {
                    items(filteredFinds) { f ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = findCardBackgroundColor(f.status)),
                            onClick = {
                                if (FindCardTapPolicy.shouldOpenDetail(multiSelectMode)) {
                                    onOpenDetail(f.id)
                                } else {
                                    val isSelected = f.id in selectedFindIds
                                    selectedFindIds = if (FindCardTapPolicy.toggledSelection(isSelected)) {
                                        selectedFindIds + f.id
                                    } else {
                                        selectedFindIds - f.id
                                    }
                                }
                            }
                        ) {
                            Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                if (multiSelectMode) {
                                    Text(if (f.id in selectedFindIds) stringResource(R.string.item_selected) else stringResource(R.string.item_tap_to_select), style = MaterialTheme.typography.labelSmall)
                                    Spacer(Modifier.height(2.dp))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FindListThumbnail(photoUri = f.photoUri)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(stringResource(R.string.label_status_value, f.status), style = MaterialTheme.typography.bodySmall, lineHeight = 14.sp)
                                        Text(stringResource(R.string.label_group_value, f.groupName.ifBlank { "-" }), style = MaterialTheme.typography.bodySmall, lineHeight = 14.sp)
                                        Text(stringResource(R.string.label_tags_value, f.tagsCsv), style = MaterialTheme.typography.bodySmall, lineHeight = 14.sp)
                                        Text(stringResource(R.string.label_zone_value, displayZoneName(f.zoneName, undefinedZoneLabel)), style = MaterialTheme.typography.bodySmall, lineHeight = 14.sp)
                                        Text(stringResource(R.string.label_acquired_value, formatEpochMinute(f.acquiredAt)), style = MaterialTheme.typography.bodySmall, lineHeight = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                ListScrollIndicatorOverlay(
                    listState = findListState,
                    itemCount = filteredFinds.size,
                    sectionLabelForIndex = findScrollSectionLabelForIndex,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            if (showBulkDialog) {
                var showAddTagsPicker by remember(showBulkDialog) { mutableStateOf(false) }
                var showRemoveTagsPicker by remember(showBulkDialog) { mutableStateOf(false) }
                var showGroupBatchPicker by remember(showBulkDialog) { mutableStateOf(false) }
                val hasSelection = selectedFindIds.isNotEmpty()
                BatchUpdateSheet(
                    title = stringResource(R.string.action_batch_update),
                    subtitle = if (hasSelection) {
                        stringResource(R.string.batch_selection_count, selectedFindIds.size)
                    } else {
                        stringResource(R.string.batch_selection_empty)
                    },
                    applyEnabled = hasSelection && (
                        BatchApplyStatePolicy.canApplyAny(
                            selectedFindIds.size,
                            addTagsDraft,
                            removeTagsDraft,
                            groupDraft,
                            bulkStatusSelection.orEmpty()
                        ) || clearGroupStaged
                    ),
                    onClose = {
                        showBulkDialog = false
                        multiSelectMode = false
                        selectedFindIds = emptySet()
                    },
                    onApply = {
                        val additions = parseTags(addTagsDraft)
                        val removals = parseTags(removeTagsDraft)
                        val group = groupDraft.trim()
                        val clearGroup = clearGroupStaged
                        val targetStatus = bulkStatusSelection?.trim().orEmpty()
                        if (additions.isNotEmpty() || removals.isNotEmpty() || group.isNotBlank() || clearGroup || targetStatus.isNotBlank()) {
                            val selectedItems = finds.filter { it.id in selectedFindIds }
                            val normalizedTarget = targetStatus.lowercase()
                            val touchesExported = selectedItems.any { it.status.trim().lowercase() == FindStatusPolicy.EXPORTED }
                            when {
                                touchesExported && normalizedTarget == FindStatusPolicy.READY -> showExportedReadyBatchBlocked = true
                                touchesExported && normalizedTarget == FindStatusPolicy.DRAFT -> showExportedDraftBatchConfirm = true
                                else -> {
                                    (context as? MainActivity)?.lifecycleScope?.launch {
                                        val now = System.currentTimeMillis()
                                        selectedItems.forEach { item ->
                                            var mergedTags = parseTags(item.tagsCsv)
                                            if (additions.isNotEmpty()) mergedTags = (mergedTags + additions).toSet()
                                            if (removals.isNotEmpty()) mergedTags = mergedTags.filterNot { it in removals }.toSet()
                                            val zoneAssigned = item.zoneName.trim().isNotBlank() && !item.zoneName.equals("undefined", ignoreCase = true)
                                            val statusToApply = when {
                                                normalizedTarget.isBlank() -> item.status
                                                normalizedTarget == FindStatusPolicy.DRAFT -> FindStatusPolicy.DRAFT
                                                zoneAssigned -> normalizedTarget
                                                else -> item.status
                                            }
                                            val groupToApply = when {
                                                group.isNotBlank() -> group
                                                clearGroup -> ""
                                                else -> item.groupName
                                            }
                                            dao.updateEditableFields(
                                                item.id,
                                                mergedTags.joinToString(","),
                                                item.notes,
                                                statusToApply,
                                                groupToApply,
                                                item.acquiredAt,
                                                now
                                            )
                                        }
                                    }
                                    addTagsDraft = BatchApplyStatePolicy.resetAfterApply()
                                    removeTagsDraft = BatchApplyStatePolicy.resetAfterApply()
                                    groupDraft = BatchApplyStatePolicy.resetAfterApply()
                                    clearGroupStaged = false
                                    bulkStatusSelection = null
                                    showBulkDialog = false
                                    multiSelectMode = false
                                    selectedFindIds = emptySet()
                                }
                            }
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

                    FilterSectionLabel(stringResource(R.string.label_status))
                    BatchStatusSegments(
                        selectedStatus = bulkStatusSelection,
                        enabled = hasSelection,
                        draftIcon = Icons.Outlined.Description,
                        readyIcon = Icons.Outlined.CheckCircle,
                        exportedIcon = Icons.Outlined.Upload,
                        onStatusChange = { bulkStatusSelection = it }
                    )
                    Text(
                        text = stringResource(R.string.batch_status_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    BatchDangerActions(
                        deleteLabel = stringResource(R.string.action_delete_finds),
                        enabled = hasSelection,
                        clearGroupArmed = clearGroupStaged,
                        onToggleClearGroup = {
                            clearGroupStaged = !clearGroupStaged
                            if (clearGroupStaged) groupDraft = ""
                        },
                        onDelete = { showDeleteSelectionConfirm = true }
                    )
                }

                if (showExportedDraftBatchConfirm) {
                    AlertDialog(
                        onDismissRequest = { showExportedDraftBatchConfirm = false },
                        title = { Text(stringResource(R.string.find_unlock_title)) },
                        text = { Text(stringResource(R.string.find_unlock_message)) },
                        confirmButton = {
                            Button(onClick = {
                                showExportedDraftBatchConfirm = false
                                val additions = parseTags(addTagsDraft)
                                val removals = parseTags(removeTagsDraft)
                                val group = groupDraft.trim()
                                val clearGroup = clearGroupStaged
                                val selectedItems = finds.filter { it.id in selectedFindIds }
                                (context as? MainActivity)?.lifecycleScope?.launch {
                                    val now = System.currentTimeMillis()
                                    selectedItems.forEach { item ->
                                        var mergedTags = parseTags(item.tagsCsv)
                                        if (additions.isNotEmpty()) mergedTags = (mergedTags + additions).toSet()
                                        if (removals.isNotEmpty()) mergedTags = mergedTags.filterNot { it in removals }.toSet()
                                        val groupToApply = when {
                                            group.isNotBlank() -> group
                                            clearGroup -> ""
                                            else -> item.groupName
                                        }
                                        dao.updateEditableFields(
                                            item.id,
                                            mergedTags.joinToString(","),
                                            item.notes,
                                            if (item.status.trim().lowercase() == FindStatusPolicy.EXPORTED) FindStatusPolicy.DRAFT else item.status,
                                            groupToApply,
                                            item.acquiredAt,
                                            now
                                        )
                                    }
                                }
                                addTagsDraft = BatchApplyStatePolicy.resetAfterApply()
                                removeTagsDraft = BatchApplyStatePolicy.resetAfterApply()
                                groupDraft = BatchApplyStatePolicy.resetAfterApply()
                                clearGroupStaged = false
                                bulkStatusSelection = null
                                showBulkDialog = false
                                multiSelectMode = false
                                selectedFindIds = emptySet()
                            }) { Text(stringResource(R.string.find_unlock_confirm)) }
                        },
                        dismissButton = { Button(onClick = { showExportedDraftBatchConfirm = false }) { Text(stringResource(R.string.action_cancel)) } }
                    )
                }

                if (showExportedReadyBatchBlocked) {
                    AlertDialog(
                        onDismissRequest = { showExportedReadyBatchBlocked = false },
                        title = { Text(stringResource(R.string.find_exported_ready_blocked_title)) },
                        text = { Text(stringResource(R.string.find_exported_ready_blocked_message)) },
                        confirmButton = { Button(onClick = { showExportedReadyBatchBlocked = false }) { Text(stringResource(R.string.action_done)) } }
                    )
                }

                if (showAddTagsPicker) {
                    val snapshot = remember { addTagsDraft }
                    SelectionPickerDialog(
                        title = stringResource(R.string.tag_picker_title),
                        selectedTitle = stringResource(R.string.tag_picker_selected_title),
                        selectedValues = TagPickerPolicy.parseCsv(addTagsDraft),
                        popularValues = TagPickerPolicy.popularTags(finds.map { it.tagsCsv }).map { it.tag to it.count },
                        recentValues = TagPickerPolicy.recentTags(finds.sortedByDescending { it.updatedAt }.map { it.tagsCsv }),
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
                        popularValues = TagPickerPolicy.availableTagsForRemoval(finds.filter { it.id in selectedFindIds }.map { it.tagsCsv }).map { it.tag to it.count },
                        recentValues = TagPickerPolicy.recentTags(finds.filter { it.id in selectedFindIds }.sortedByDescending { it.updatedAt }.map { it.tagsCsv }),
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
                        popularValues = TagPickerPolicy.popularValues(finds.map { it.groupName }).map { it.tag to it.count },
                        recentValues = TagPickerPolicy.recentValues(finds.sortedByDescending { it.updatedAt }.map { it.groupName }),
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
                    title = { Text(stringResource(R.string.find_delete_title)) },
                    text = { Text(stringResource(R.string.find_delete_message)) },
                    confirmButton = {
                        Button(onClick = {
                            showDeleteSelectionConfirm = false
                            (context as? MainActivity)?.lifecycleScope?.launch {
                                repository.deleteFinds(selectedFindIds) { uri ->
                                    ImageStorageService.delete(context, uri)
                                }
                            }
                            showBulkDialog = false
                            multiSelectMode = false
                            selectedFindIds = emptySet()
                        }) { Text(stringResource(R.string.action_delete)) }
                    },
                    dismissButton = {
                        Button(onClick = { showDeleteSelectionConfirm = false }) { Text(stringResource(R.string.action_cancel)) }
                    }
                )
            }

            if (showFilterDialog) {
                var dialogFilterState by remember(filterState, showFilterDialog) { mutableStateOf(filterState) }
                var showTagFilterPicker by remember(showFilterDialog) { mutableStateOf(false) }
                var showExcludeTagFilterPicker by remember(showFilterDialog) { mutableStateOf(false) }
                var showGroupFilterPicker by remember(showFilterDialog) { mutableStateOf(false) }
                var showZoneNameFilterPicker by remember(showFilterDialog) { mutableStateOf(false) }
                var showDateFilterDialog by remember(showFilterDialog) { mutableStateOf(false) }

                val previewMatchCount = remember(finds, filteredZoneNames, dialogFilterState) {
                    FindZoneFilterLinkagePolicy.filteredFinds(
                        finds = finds,
                        filteredZoneNames = filteredZoneNames,
                        tagFilter = dialogFilterState.tagFilter,
                        excludeTagFilter = dialogFilterState.excludeTagFilter,
                        groupFilter = dialogFilterState.groupFilter,
                        zoneNameFilter = dialogFilterState.zoneNameFilter,
                        startDateFilter = dialogFilterState.startDateFilter,
                        endDateFilter = dialogFilterState.endDateFilter,
                        includeDraft = dialogFilterState.includeDraftStatus,
                        includeReady = dialogFilterState.includeReadyStatus,
                        includeExported = dialogFilterState.includeExportedStatus,
                        limitToFilteredZones = dialogFilterState.limitToFilteredZones
                    ).size
                }
                val dateRangeUsable = FindDateFilterPolicy.isValidDateInput(dialogFilterState.startDateFilter) &&
                    FindDateFilterPolicy.isValidDateInput(dialogFilterState.endDateFilter) &&
                    FindDateFilterPolicy.isRangeOrdered(dialogFilterState.startDateFilter, dialogFilterState.endDateFilter)

                FilterSheet(
                    title = stringResource(R.string.finds_filter_title),
                    subtitle = if (dialogFilterState.activeFilterCount > 0) {
                        stringResource(R.string.filter_preview_matches, previewMatchCount, finds.size)
                    } else {
                        stringResource(R.string.filter_sheet_subtitle)
                    },
                    hasActiveFilters = dialogFilterState.activeFilterCount > 0,
                    applyEnabled = dateRangeUsable,
                    onApply = {
                        onFilterStateChange(dialogFilterState)
                        showFilterDialog = false
                    },
                    onClear = { dialogFilterState = FindTabFilterState() },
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
                    FilterDateRow(
                        title = stringResource(R.string.filter_by_date),
                        valueLabel = dateRangeButtonLabel(
                            startDate = dialogFilterState.startDateFilter,
                            endDate = dialogFilterState.endDateFilter
                        ),
                        onClick = { showDateFilterDialog = true }
                    )
                    FilterSwitchRow(
                        icon = Icons.Outlined.MyLocation,
                        title = stringResource(R.string.filter_match_zones),
                        subtitle = stringResource(R.string.filter_match_zones_hint),
                        checked = dialogFilterState.limitToFilteredZones,
                        onCheckedChange = { dialogFilterState = dialogFilterState.copy(limitToFilteredZones = it) }
                    )
                    FilterSectionLabel(stringResource(R.string.label_status))
                    FilterStatusSegments(
                        includeDraft = dialogFilterState.includeDraftStatus,
                        includeReady = dialogFilterState.includeReadyStatus,
                        includeExported = dialogFilterState.includeExportedStatus,
                        draftIcon = Icons.Outlined.Description,
                        readyIcon = Icons.Outlined.CheckCircle,
                        exportedIcon = Icons.Outlined.Upload,
                        onDraftChange = { dialogFilterState = dialogFilterState.copy(includeDraftStatus = it) },
                        onReadyChange = { dialogFilterState = dialogFilterState.copy(includeReadyStatus = it) },
                        onExportedChange = { dialogFilterState = dialogFilterState.copy(includeExportedStatus = it) }
                    )
                }

                if (showTagFilterPicker) {
                    val snapshot = remember { dialogFilterState }
                    SelectionPickerDialog(
                        title = stringResource(R.string.tag_picker_title),
                        selectedTitle = stringResource(R.string.tag_picker_selected_title),
                        selectedValues = TagPickerPolicy.parseCsv(dialogFilterState.tagFilter),
                        popularValues = TagPickerPolicy.popularTags(finds.map { it.tagsCsv })
                            .filterNot { popular -> TagPickerPolicy.parseCsv(dialogFilterState.excludeTagFilter).any { it.equals(popular.tag, ignoreCase = true) } }
                            .map { it.tag to it.count },
                        recentValues = TagPickerPolicy.recentTags(finds.sortedByDescending { it.updatedAt }.map { it.tagsCsv })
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
                        popularValues = TagPickerPolicy.popularTags(finds.map { it.tagsCsv })
                            .filterNot { popular -> TagPickerPolicy.parseCsv(dialogFilterState.tagFilter).any { it.equals(popular.tag, ignoreCase = true) } }
                            .map { it.tag to it.count },
                        recentValues = TagPickerPolicy.recentTags(finds.sortedByDescending { it.updatedAt }.map { it.tagsCsv })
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
                        popularValues = TagPickerPolicy.popularValues(finds.map { it.groupName }).map { it.tag to it.count },
                        recentValues = TagPickerPolicy.recentValues(finds.sortedByDescending { it.updatedAt }.map { it.groupName }),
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
                        popularValues = TagPickerPolicy.popularValues(finds.map { it.zoneName }).map { it.tag to it.count },
                        recentValues = TagPickerPolicy.recentValues(finds.sortedByDescending { it.updatedAt }.map { it.zoneName }),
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
                if (showDateFilterDialog) {
                    DateRangeFilterDialog(
                        startDate = dialogFilterState.startDateFilter,
                        endDate = dialogFilterState.endDateFilter,
                        onRangeChange = { start, end ->
                            dialogFilterState = dialogFilterState.copy(startDateFilter = start, endDateFilter = end)
                        },
                        onDismiss = { showDateFilterDialog = false }
                    )
                }
            }

        }
    }
}

@Composable
internal fun BatchSelectionSummaryRow(
    selectedCountLabel: String,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onSelectAll,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        ) {
            Text(stringResource(R.string.action_select_all))
        }
        OutlinedButton(
            onClick = onDeselectAll,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        ) {
            Text(stringResource(R.string.action_deselect_all))
        }
        Text(selectedCountLabel)
    }
}

@Composable
internal fun FindListThumbnail(photoUri: String?) {
    val context = LocalContext.current
    if (photoUri.isNullOrBlank()) {
        Box(modifier = Modifier.size(56.dp)) {
            Text(stringResource(R.string.no_photo), style = MaterialTheme.typography.bodySmall)
        }
        return
    }

    AsyncImage(
        model = ImageStorageService.resolveSharableUri(context, photoUri) ?: photoUri,
        contentDescription = stringResource(R.string.cd_find_thumbnail),
        modifier = Modifier.size(56.dp),
        contentScale = ContentScale.Crop
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilterDropdownField(
    label: String,
    value: String,
    suggestions: List<String>,
    onValueChange: (String) -> Unit,
    onOptionSelected: ((String) -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    var hasFocus by remember { mutableStateOf(false) }
    val filteredSuggestions = remember(value, suggestions) {
        if (value.isBlank()) suggestions else suggestions.filter { it.contains(value, ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it) },
            label = { Text(label) },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    hasFocus = focusState.isFocused
                    expanded = if (focusState.isFocused) {
                        filteredSuggestions.isNotEmpty()
                    } else {
                        false
                    }
                },
            singleLine = true
        )

        DropdownMenu(
            expanded = hasFocus && expanded && filteredSuggestions.isNotEmpty(),
            onDismissRequest = { expanded = false },
            properties = PopupProperties(focusable = false)
        ) {
            filteredSuggestions.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        (onOptionSelected ?: onValueChange)(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * Removable chip for one selected value. The whole chip is the remove target, so the hit area stays
 * usable even though the close glyph itself is small.
 */
@Composable
internal fun SelectedTagChip(
    label: String,
    onRemove: () -> Unit
) {
    val removeLabel = stringResource(R.string.action_remove_tag)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(DialogInputSurfaceColor, RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .clickable(onClickLabel = removeLabel, onClick = onRemove)
            .heightIn(min = 32.dp)
            .padding(start = 10.dp, end = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .padding(start = 4.dp)
                .size(16.dp)
        )
    }
}

internal val BatchDialogButtonPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
internal val DialogInputSurfaceColor = Color.White

@Composable
internal fun dialogOutlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = DialogInputSurfaceColor,
    unfocusedContainerColor = DialogInputSurfaceColor,
    disabledContainerColor = DialogInputSurfaceColor,
    errorContainerColor = DialogInputSurfaceColor
)
