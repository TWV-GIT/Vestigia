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
import androidx.compose.runtime.CompositionLocalProvider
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

internal const val ROUTE_FINDS = "finds"
internal const val ROUTE_ZONES = "zones"
internal const val ROUTE_MAP = "map"
internal const val ROUTE_EXPORT = "export"
internal const val ROUTE_SETTINGS = "settings"

internal val MainTabScreenPadding = 12.dp
internal val MainTabBottomScreenPadding = 4.dp
internal val MainTabBottomContentPadding = 4.dp

internal val findsIcon: ImageVector = Icons.Filled.PinDrop
internal const val ROUTE_ZONE_FORM = "zone-form"
internal const val ROUTE_FIND_DETAIL = "find-detail"
internal const val FIND_DETAIL_DRAFT_TAGS_KEY = "find_detail_draft_tags"
internal const val FIND_DETAIL_DRAFT_NOTES_KEY = "find_detail_draft_notes"
internal const val FIND_DETAIL_DRAFT_GROUP_KEY = "find_detail_draft_group"
internal const val FIND_DETAIL_DRAFT_STATUS_KEY = "find_detail_draft_status"

internal data class FindDetailDraft(
    val tagsCsv: String,
    val notes: String,
    val groupName: String,
    val status: String
)

internal fun SavedStateHandle.storeFindDetailDraft(draft: FindDetailDraft) {
    set(FIND_DETAIL_DRAFT_TAGS_KEY, draft.tagsCsv)
    set(FIND_DETAIL_DRAFT_NOTES_KEY, draft.notes)
    set(FIND_DETAIL_DRAFT_GROUP_KEY, draft.groupName)
    set(FIND_DETAIL_DRAFT_STATUS_KEY, draft.status)
}

internal fun SavedStateHandle.consumeFindDetailDraft(): FindDetailDraft? {
    val draft = FindDetailDraft(
        tagsCsv = get<String>(FIND_DETAIL_DRAFT_TAGS_KEY) ?: return null,
        notes = get<String>(FIND_DETAIL_DRAFT_NOTES_KEY).orEmpty(),
        groupName = get<String>(FIND_DETAIL_DRAFT_GROUP_KEY).orEmpty(),
        status = get<String>(FIND_DETAIL_DRAFT_STATUS_KEY).orEmpty().ifBlank { "draft" }
    )
    remove<String>(FIND_DETAIL_DRAFT_TAGS_KEY)
    remove<String>(FIND_DETAIL_DRAFT_NOTES_KEY)
    remove<String>(FIND_DETAIL_DRAFT_GROUP_KEY)
    remove<String>(FIND_DETAIL_DRAFT_STATUS_KEY)
    return draft
}

internal const val ROUTE_CAMERA_CAPTURE = "camera-capture"
internal const val ROUTE_ZONE_EDITOR = "zone-editor"
internal const val MAIN_MAP_VIEWPORT_SAVED_STATE_KEY = "main_map_viewport_encoded"
internal const val MAIN_MAP_LAST_VIEWPORT_SAVED_STATE_KEY = "main_map_last_viewport_encoded"
internal const val FILE_PROVIDER_AUTHORITY_SUFFIX = ".file_provider"
internal const val MAP_AUTO_FIT_MAX_ZOOM = 16.0
internal const val MAP_SINGLE_POINT_ZOOM = 15.0
internal const val MAP_SINGLE_POINT_SPAN_THRESHOLD_DEGREES = 0.002

internal fun fileProviderAuthority(context: Context): String = "${context.packageName}$FILE_PROVIDER_AUTHORITY_SUFFIX"



internal data class CropEditorSession(
    val sourceUri: String,
    val gpsLatitude: Double? = null,
    val gpsLongitude: Double? = null,
    val gpsAccuracyMeters: Float? = null,
    val initialTimestampMillis: Long? = null,
    val allowTimestampEditing: Boolean = false,
    val zonePolygons: List<Pair<ZoneEntity, List<ZonePoint>>> = emptyList(),
    val initialCrop: NormalizedCropRect? = null,
    val initialRotationDegrees: Int = 0,
    val showMap: Boolean = true,
    val enableLocationSearch: Boolean = false,
    val requireLocationSelectionWhenMissingGps: Boolean = false,
    val onCancel: () -> Unit,
    val onApply: (CropResultSnapshot, CapturePreviewGps?, Long?) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : AppCompatActivity() {
    private var pendingLegacyUpgrade by mutableStateOf<LegacyDatabaseUpgradeService.LegacyUpgradeSummary?>(null)
    private var legacyUpgradeInProgress by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)
        val (_, versionCode) = resolveAppVersionInfo()
        LanguagePreferences.applySaved(this, versionCode)
        val db = AppDb.get(this)
        lifecycleScope.launch {
            pendingLegacyUpgrade = runCatching {
                LegacyDatabaseUpgradeService.detect(db)
            }.getOrNull()
        }
        val dao = db.findDao()
        val zoneDao = db.zoneDao()
        val imageDao = db.findImageDao()
        val repository = FindRepository(dao, imageDao)

        setContent {
            MaterialTheme {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val mainRoutes = remember { setOf(ROUTE_FINDS, ROUTE_ZONES, ROUTE_MAP, ROUTE_EXPORT, ROUTE_SETTINGS) }
                val context = LocalContext.current
                val tabFilterPreferencesRepository = remember(context) {
                    TabFilterPreferencesRepository(context.applicationContext)
                }
                val persistedFindTabFilterState by tabFilterPreferencesRepository.findTabFilterState.collectAsState(initial = null as FindTabFilterState?)
                val persistedZoneTabFilterState by tabFilterPreferencesRepository.zoneTabFilterState.collectAsState(initial = null as ZoneTabFilterState?)
                var findTabFilterState by rememberSaveable(stateSaver = FindTabFilterState.Saver) { mutableStateOf(FindTabFilterState()) }
                var zoneTabFilterState by rememberSaveable(stateSaver = ZoneTabFilterState.Saver) { mutableStateOf(ZoneTabFilterState()) }
                var hasLoadedPersistedFindFilters by rememberSaveable { mutableStateOf(false) }
                var hasLoadedPersistedZoneFilters by rememberSaveable { mutableStateOf(false) }
                var findSortState by rememberSaveable(stateSaver = FindSortState.Saver) { mutableStateOf(FindSortState()) }
                var zoneSortState by rememberSaveable(stateSaver = ZoneSortState.Saver) { mutableStateOf(ZoneSortState()) }
                var cropEditorSession by remember { mutableStateOf<CropEditorSession?>(null) }
                var pendingImportedFindUris by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
                var importedReviewCurrentUri by rememberSaveable { mutableStateOf<String?>(null) }
                var importedReviewRemainingUris by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }

                fun launchImportedFindEditor(importedUri: String, remainingUris: List<String>) {
                    importedReviewCurrentUri = importedUri
                    importedReviewRemainingUris = remainingUris
                }

                val importedReviewState = importedReviewCurrentUri?.let { ImportedReviewState(it, importedReviewRemainingUris) }

                LaunchedEffect(importedReviewState) {
                    val reviewState = importedReviewState ?: return@LaunchedEffect
                    if (cropEditorSession != null && cropEditorSession?.sourceUri == reviewState.currentUri) return@LaunchedEffect

                    val importedMetadata = ImageExifService.readImportedMetadata(this@MainActivity, reviewState.currentUri)
                    val zones = zoneDao.getAll()
                        .map { it to safeZoneFromStored(it.polygonDraft, it.polygonJson) }
                        .filter { it.second.size >= 3 }
                    cropEditorSession = CropEditorSession(
                        sourceUri = reviewState.currentUri,
                        gpsLatitude = importedMetadata.latitude,
                        gpsLongitude = importedMetadata.longitude,
                        initialTimestampMillis = ImportedFindPrefillPolicy.resolveInitialTimestamp(importedMetadata.timestampMillis, System.currentTimeMillis()),
                        allowTimestampEditing = true,
                        zonePolygons = zones,
                        showMap = true,
                        enableLocationSearch = true,
                        requireLocationSelectionWhenMissingGps = true,
                        onCancel = {
                            pendingImportedFindUris = reviewState.remainingUris
                            importedReviewCurrentUri = reviewState.remainingUris.firstOrNull()
                            importedReviewRemainingUris = reviewState.remainingUris.drop(1)
                        },
                        onApply = { cropResult, selectedGps, selectedTimestampMillis ->
                            lifecycleScope.launch {
                                runCatching {
                                    saveFindWithPhoto(
                                        context = this@MainActivity,
                                        dao = dao,
                                        zoneDao = zoneDao,
                                        imageDao = imageDao,
                                        findId = null,
                                        cropResult = cropResult,
                                        sourcePhotoUri = reviewState.currentUri,
                                        selectedGps = selectedGps,
                                        updateExistingLocation = true,
                                        allowLocationFallback = false,
                                        timestampMillis = selectedTimestampMillis
                                    )
                                }.onSuccess { savedFindId ->
                                    pendingImportedFindUris = reviewState.remainingUris
                                    importedReviewCurrentUri = reviewState.remainingUris.firstOrNull()
                                    importedReviewRemainingUris = reviewState.remainingUris.drop(1)
                                    if (reviewState.remainingUris.isEmpty()) {
                                        navController.navigate("$ROUTE_FIND_DETAIL/$savedFindId") {
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            }
                        }
                    )
                }

                pendingLegacyUpgrade?.let { legacySummary ->
                    AlertDialog(
                        onDismissRequest = {},
                        title = { Text(stringResource(R.string.legacy_upgrade_title)) },
                        text = {
                            Text(
                                stringResource(
                                    R.string.legacy_upgrade_message,
                                    legacySummary.totalCount,
                                    legacySummary.relativeFindPhotoCount,
                                    legacySummary.relativeFindImageCount,
                                    legacySummary.relativeSourceImageCount,
                                    legacySummary.relativeZonePreviewCount
                                )
                            )
                        },
                        confirmButton = {
                            TextButton(enabled = !legacyUpgradeInProgress, onClick = {
                                legacyUpgradeInProgress = true
                                lifecycleScope.launch {
                                    runCatching {
                                        LegacyDatabaseUpgradeService.backupThenUpgrade(this@MainActivity, db)
                                    }.onSuccess { result ->
                                        pendingLegacyUpgrade = LegacyDatabaseUpgradeService.detect(db)
                                        val toastMessage = buildString {
                                            append(
                                                this@MainActivity.getString(
                                                    R.string.legacy_upgrade_success,
                                                    result.backupFile.absolutePath,
                                                    result.resolvedCount,
                                                    result.unresolvedCount
                                                )
                                            )
                                            if (result.issues.isNotEmpty()) {
                                                append("\n")
                                                append(
                                                    this@MainActivity.getString(
                                                        R.string.legacy_upgrade_issue_report,
                                                        result.issues.size,
                                                        result.reportFile?.absolutePath ?: result.backupFile.absolutePath
                                                    )
                                                )
                                            }
                                        }
                                        Toast.makeText(
                                            this@MainActivity,
                                            toastMessage,
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }.onFailure { error ->
                                        Toast.makeText(
                                            this@MainActivity,
                                            this@MainActivity.getString(R.string.legacy_upgrade_failure, error.message ?: this@MainActivity.getString(R.string.unknown_error)),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    legacyUpgradeInProgress = false
                                }
                            }) {
                                Text(stringResource(R.string.legacy_upgrade_action))
                            }
                        },
                        dismissButton = {
                            TextButton(enabled = !legacyUpgradeInProgress, onClick = {
                                pendingLegacyUpgrade = null
                            }) {
                                Text(stringResource(R.string.action_later))
                            }
                        }
                    )
                }

                LaunchedEffect(persistedFindTabFilterState) {
                    persistedFindTabFilterState?.let { persistedState ->
                        if (!hasLoadedPersistedFindFilters) {
                            val sync = PersistentFilterStateSync(
                                defaultState = FindTabFilterState(),
                                initialUiState = findTabFilterState
                            )
                            findTabFilterState = sync.applyPersistedState(persistedState)
                            hasLoadedPersistedFindFilters = sync.hasLoadedPersistedState
                        }
                    }
                }
                LaunchedEffect(persistedZoneTabFilterState) {
                    persistedZoneTabFilterState?.let { persistedState ->
                        if (!hasLoadedPersistedZoneFilters) {
                            val sync = PersistentFilterStateSync(
                                defaultState = ZoneTabFilterState(),
                                initialUiState = zoneTabFilterState
                            )
                            zoneTabFilterState = sync.applyPersistedState(persistedState)
                            hasLoadedPersistedZoneFilters = sync.hasLoadedPersistedState
                        }
                    }
                }
                LaunchedEffect(findTabFilterState, hasLoadedPersistedFindFilters) {
                    if (hasLoadedPersistedFindFilters) {
                        tabFilterPreferencesRepository.setFindTabFilterState(findTabFilterState)
                    }
                }
                LaunchedEffect(zoneTabFilterState, hasLoadedPersistedZoneFilters) {
                    if (hasLoadedPersistedZoneFilters) {
                        tabFilterPreferencesRepository.setZoneTabFilterState(zoneTabFilterState)
                    }
                }

                val rootContentInsets = ScaffoldDefaults.contentWindowInsets
                val appOverlayHost = remember { AppOverlayHostState() }

                CompositionLocalProvider(LocalAppOverlayHost provides appOverlayHost) {
                Scaffold(
                    contentWindowInsets = rootContentInsets,
                    bottomBar = {
                        if (currentRoute in mainRoutes) {
                            NavigationBar {
                                val items = listOf(
                                    Triple(ROUTE_FINDS, findsIcon, stringResource(R.string.tab_finds)),
                                    Triple(ROUTE_ZONES, ImageVector.vectorResource(R.drawable.ic_zone), stringResource(R.string.tab_zones)),
                                    Triple(ROUTE_MAP, Icons.Filled.Map, stringResource(R.string.tab_map)),
                                    Triple(ROUTE_EXPORT, Icons.Filled.Description, stringResource(R.string.tab_export)),
                                    Triple(ROUTE_SETTINGS, Icons.Filled.Settings, stringResource(R.string.tab_settings))
                                )
                                items.forEach { (route, icon, label) ->
                                    NavigationBarItem(
                                        selected = currentRoute == route,
                                        onClick = {
                                            navController.navigate(route) {
                                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                ) { scaffoldPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_FINDS,
                        modifier = Modifier.padding(scaffoldPadding)
                    ) {
                        composable(ROUTE_FINDS) {
                            FindsScreen(
                                dao = dao,
                                repository = repository,
                                zoneDao = zoneDao,
                                filterState = findTabFilterState,
                                zoneFilterState = zoneTabFilterState,
                                onFilterStateChange = { findTabFilterState = it },
                                sortState = findSortState,
                                onSortStateChange = { findSortState = it },
                                onCaptureForNew = {
                                    navController.navigate("$ROUTE_CAMERA_CAPTURE?findId=")
                                },
                                onImportForNew = { importedUris ->
                                    val normalizedUris = importedUris.filter { it.isNotBlank() }
                                    val progress = ImportedFindQueuePolicy.start(normalizedUris)
                                    pendingImportedFindUris = normalizedUris
                                    progress.currentUri?.let { firstUri ->
                                        importedReviewCurrentUri = firstUri
                                        importedReviewRemainingUris = progress.remainingUris
                                    }
                                },
                                onOpenDetail = { findId ->
                                    navController.navigate("$ROUTE_FIND_DETAIL/$findId")
                                }
                            )
                        }
                        composable(ROUTE_ZONES) {
                            ZonesScreen(
                                zoneDao = zoneDao,
                                filterState = zoneTabFilterState,
                                onFilterStateChange = { zoneTabFilterState = it },
                                findsDao = dao,
                                sortState = zoneSortState,
                                onSortStateChange = { zoneSortState = it },
                                onCreate = { navController.navigate("$ROUTE_ZONE_FORM/new") },
                                onEdit = { id -> navController.navigate("$ROUTE_ZONE_FORM/$id") }
                            )
                        }
                        composable(ROUTE_MAP) { backStackEntry ->
                            val savedStateHandle = backStackEntry.savedStateHandle
                            var initialSavedViewportEncoded by remember(backStackEntry) { mutableStateOf("") }
                            var latestViewportEncoded by rememberSaveable(backStackEntry) {
                                mutableStateOf(savedStateHandle.get<String>(MAIN_MAP_LAST_VIEWPORT_SAVED_STATE_KEY).orEmpty())
                            }
                            val latestViewportEncodedState = rememberUpdatedState(latestViewportEncoded)

                            DisposableEffect(backStackEntry) {
                                fun armPersistedViewportRestore() {
                                    val persistedViewportEncoded = savedStateHandle.get<String>(MAIN_MAP_VIEWPORT_SAVED_STATE_KEY).orEmpty()
                                    val lastViewportEncoded = savedStateHandle.get<String>(MAIN_MAP_LAST_VIEWPORT_SAVED_STATE_KEY).orEmpty()
                                    initialSavedViewportEncoded = updateArmedMainMapViewportEncoded(
                                        currentArmedViewportEncoded = initialSavedViewportEncoded,
                                        persistedViewportEncoded = preferredMainMapViewportEncoded(
                                            persistedViewportEncoded = persistedViewportEncoded,
                                            lastViewportEncoded = lastViewportEncoded
                                        ),
                                        shouldArmRestore = true
                                    )
                                }

                                fun persistLastViewportIfAvailable() {
                                    val encoded = latestViewportEncodedState.value
                                    if (encoded.isNotBlank()) {
                                        savedStateHandle[MAIN_MAP_LAST_VIEWPORT_SAVED_STATE_KEY] = encoded
                                    }
                                }

                                val observer = LifecycleEventObserver { _, event ->
                                    when (event) {
                                        Lifecycle.Event.ON_START,
                                        Lifecycle.Event.ON_RESUME -> armPersistedViewportRestore()
                                        Lifecycle.Event.ON_PAUSE,
                                        Lifecycle.Event.ON_STOP -> persistLastViewportIfAvailable()
                                        else -> Unit
                                    }
                                }
                                backStackEntry.lifecycle.addObserver(observer)
                                when {
                                    backStackEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) -> {
                                        armPersistedViewportRestore()
                                    }
                                    backStackEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) -> {
                                        armPersistedViewportRestore()
                                    }
                                }
                                onDispose {
                                    persistLastViewportIfAvailable()
                                    backStackEntry.lifecycle.removeObserver(observer)
                                }
                            }

                            MapScreen(
                                findDao = dao,
                                zoneDao = zoneDao,
                                findFilterState = findTabFilterState,
                                zoneFilterState = zoneTabFilterState,
                                initialSavedViewportEncoded = initialSavedViewportEncoded,
                                onPersistViewportForReturn = { encoded ->
                                    savedStateHandle[MAIN_MAP_VIEWPORT_SAVED_STATE_KEY] = encoded
                                    savedStateHandle[MAIN_MAP_LAST_VIEWPORT_SAVED_STATE_KEY] = encoded
                                    latestViewportEncoded = encoded
                                },
                                onPersistLastViewport = { encoded ->
                                    latestViewportEncoded = encoded
                                    savedStateHandle[MAIN_MAP_LAST_VIEWPORT_SAVED_STATE_KEY] = encoded
                                },
                                onConsumedPersistedViewport = {
                                    savedStateHandle[MAIN_MAP_VIEWPORT_SAVED_STATE_KEY] = ""
                                },
                                onOpenZone = { id -> navController.navigate("$ROUTE_ZONE_FORM/$id") },
                                onOpenFind = { id -> navController.navigate("$ROUTE_FIND_DETAIL/$id") }
                            )
                        }
                        composable(ROUTE_EXPORT) {
                            ExportScreen(
                                findDao = dao,
                                imageDao = imageDao,
                                zoneDao = zoneDao
                            )
                        }
                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                db = db
                            )
                        }
                        composable(
                            route = "$ROUTE_ZONE_FORM/{zoneId}",
                            arguments = listOf(navArgument("zoneId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val zoneId = backStackEntry.arguments?.getString("zoneId") ?: return@composable
                            ZoneFormScreen(
                                findDao = dao,
                                zoneDao = zoneDao,
                                zoneId = zoneId,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = "$ROUTE_FIND_DETAIL/{findId}",
                            arguments = listOf(navArgument("findId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val findId = backStackEntry.arguments?.getString("findId") ?: return@composable
                            FindDetailScreen(
                                dao = dao,
                                zoneDao = zoneDao,
                                imageDao = imageDao,
                                repository = repository,
                                findId = findId,
                                savedStateHandle = backStackEntry.savedStateHandle,
                                onBack = { navController.popBackStack() },
                                onCapturePhoto = { id, draft ->
                                    backStackEntry.savedStateHandle.storeFindDetailDraft(draft)
                                    navController.navigate("$ROUTE_CAMERA_CAPTURE?findId=$id")
                                },
                                onOpenCropEditor = { session ->
                                    cropEditorSession = session
                                }
                            )
                        }
                        composable(
                            route = "$ROUTE_ZONE_EDITOR/{findId}",
                            arguments = listOf(navArgument("findId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val findId = backStackEntry.arguments?.getString("findId") ?: return@composable
                            ZoneEditorScreen(
                                dao = dao,
                                zoneDao = zoneDao,
                                findId = findId,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = "$ROUTE_CAMERA_CAPTURE?findId={findId}",
                            arguments = listOf(
                                navArgument("findId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { backStackEntry ->
                            CameraCaptureScreen(
                                dao = dao,
                                zoneDao = zoneDao,
                                imageDao = imageDao,
                                findId = backStackEntry.arguments?.getString("findId"),
                                onBack = { navController.popBackStack() },
                                onOpenCropEditor = { session ->
                                    cropEditorSession = session
                                },
                                onSavedFind = { savedFindId ->
                                    val sourceFindId = backStackEntry.arguments?.getString("findId")
                                    if (!sourceFindId.isNullOrBlank() && sourceFindId == savedFindId) {
                                        navController.popBackStack()
                                    } else {
                                        navController.navigate("$ROUTE_FIND_DETAIL/$savedFindId") {
                                            popUpTo(backStackEntry.destination.route ?: "$ROUTE_CAMERA_CAPTURE?findId={findId}") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
                }

                cropEditorSession?.let { session ->
                    CropEditorScreen(
                        session = session,
                        onApply = { crop, quarterTurns, selectedGps, selectedTimestampMillis ->
                            lifecycleScope.launch {
                                runCatching {
                                    val shouldApplyCrop = !ImageCropPolicy.isIdentity(crop)
                                    val renderedUri = ImageCropService.renderTransformedImage(
                                        context = this@MainActivity,
                                        sourceUri = session.sourceUri,
                                        crop = crop,
                                        quarterTurns = quarterTurns,
                                        applyCrop = shouldApplyCrop
                                    )
                                    CropResultSnapshot(
                                        imageUri = renderedUri,
                                        normalizedCrop = crop.takeUnless { ImageCropPolicy.isIdentity(it) },
                                        rotationDegrees = quarterTurns * 90
                                    )
                                }.onSuccess { snapshot ->
                                    val automaticGps = if (session.gpsLatitude != null && session.gpsLongitude != null) {
                                        CapturePreviewGps(session.gpsLatitude, session.gpsLongitude, session.gpsAccuracyMeters)
                                    } else {
                                        null
                                    }
                                    session.onApply(snapshot, selectedGps ?: automaticGps, selectedTimestampMillis)
                                }.onFailure {
                                    session.onCancel()
                                }
                                cropEditorSession = null
                            }
                        },
                        onCancel = {
                            cropEditorSession = null
                            session.onCancel()
                        }
                    )
                }

                AppOverlayLayer(appOverlayHost)
            }
        }
    }
}
