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
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import be.wolf.metalfinds.data.AcquiredTimeEditorPolicy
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
import java.time.LocalDateTime
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.cos
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FindDetailScreen(
    dao: be.wolf.metalfinds.data.FindDao,
    zoneDao: ZoneDao,
    imageDao: FindImageDao,
    repository: FindRepository,
    findId: String,
    savedStateHandle: SavedStateHandle,
    onBack: () -> Unit,
    onCapturePhoto: (String, FindDetailDraft) -> Unit,
    onOpenCropEditor: (CropEditorSession) -> Unit
) {
    val context = LocalContext.current
    var find by remember { mutableStateOf<FindEntity?>(null) }
    var images by remember { mutableStateOf(emptyList<FindImageEntity>()) }
    var allZones by remember { mutableStateOf(emptyList<ZoneEntity>()) }
    var allFinds by remember { mutableStateOf(emptyList<FindEntity>()) }
    var tagsDraft by rememberSaveable(findId) { mutableStateOf("") }
    var notesDraft by rememberSaveable(findId) { mutableStateOf("") }
    var groupDraft by rememberSaveable(findId) { mutableStateOf("") }
    var statusDraft by rememberSaveable(findId) { mutableStateOf("draft") }
    var showAcquiredEditor by remember { mutableStateOf(false) }
    var acquiredAtEditorDraft by rememberSaveable(findId) { mutableStateOf("") }
    var acquiredAtError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    var deleteConfirmationState by remember { mutableStateOf(DeleteConfirmationState()) }
    var showGpsEditor by remember { mutableStateOf(false) }
    var gpsLatDraft by rememberSaveable(findId) { mutableStateOf("") }
    var gpsLonDraft by rememberSaveable(findId) { mutableStateOf("") }
    var gpsError by remember { mutableStateOf<String?>(null) }
    var showImageSourceDialog by remember { mutableStateOf(false) }
    var showLeaveWithoutSavingConfirm by remember { mutableStateOf(false) }
    var showTagPickerDialog by remember { mutableStateOf(false) }
    var showGroupPickerDialog by remember { mutableStateOf(false) }
    var showFullscreenGallery by remember { mutableStateOf(false) }
    var fullscreenImageIndex by remember { mutableIntStateOf(0) }
    var pendingImageDelete by remember { mutableStateOf<FindImageEntity?>(null) }
    var showZoneMapDialog by remember { mutableStateOf(false) }
    var showUnlockConfirmation by remember { mutableStateOf(false) }
    var showExportedReadyBlockedDialog by remember { mutableStateOf(false) }
    var pendingNavigationDraft by remember(findId) { mutableStateOf<FindDetailDraft?>(savedStateHandle.consumeFindDetailDraft()) }

    val browseImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val selectedUri = uri ?: return@rememberLauncherForActivityResult
        val owner = find ?: return@rememberLauncherForActivityResult
        (context as? MainActivity)?.lifecycleScope?.launch {
            val importedAssets = importExistingFindImageAssets(context, selectedUri)
            if (importedAssets != null) {
                ImageExifService.writeGpsMetadataIfAvailable(
                    context = context,
                    imageUri = importedAssets.displayUri,
                    latitude = owner.latitude,
                    longitude = owner.longitude,
                    timestampMillis = owner.foundAt,
                    altitudeMeters = null
                )
                repository.attachImageRecord(
                    findId = owner.id,
                    imageUri = importedAssets.displayUri,
                    sourceImageUri = importedAssets.sourceUri
                )
            }
        }
    }

    fun saveDetailEdits(current: FindEntity) {
        isSaving = true
        saveError = null
        saveMessage = null
        (context as? MainActivity)?.lifecycleScope?.launch {
            try {
                repository.updateEditableFields(
                    id = current.id,
                    tagsCsv = tagsDraft.trim(),
                    notes = notesDraft.trim(),
                    groupName = groupDraft.trim(),
                    acquiredAt = current.acquiredAt,
                    currentStatus = current.status,
                    nextStatus = statusDraft,
                    updatedAt = System.currentTimeMillis()
                )
                saveMessage = context.getString(R.string.find_changes_saved)
                onBack()
            } catch (e: IllegalArgumentException) {
                saveError = e.message ?: context.getString(R.string.find_failed_to_save)
            } finally {
                isSaving = false
            }
        }
    }

    LaunchedEffect(findId) {
        dao.observeById(findId).collectLatest { latest ->
            val previous = find
            val hadUnsavedChanges = previous?.let {
                tagsDraft.trim() != it.tagsCsv.trim() ||
                    notesDraft.trim() != it.notes.trim() ||
                    groupDraft.trim() != it.groupName.trim() ||
                    statusDraft != it.status
            } ?: false
            find = latest
            if (latest != null) {
                val resolvedZoneName = resolveZoneName(latest.latitude, latest.longitude, zoneDao.getAll())
                if (resolvedZoneName != latest.zoneName) {
                    dao.upsert(latest.copy(zoneName = resolvedZoneName, updatedAt = System.currentTimeMillis()))
                    return@collectLatest
                }
            }
            if (latest != null && !isSaving && (!hadUnsavedChanges || previous?.id != latest.id)) {
                val restoredDraft = pendingNavigationDraft
                if (restoredDraft != null) {
                    tagsDraft = restoredDraft.tagsCsv
                    notesDraft = restoredDraft.notes
                    groupDraft = restoredDraft.groupName
                    statusDraft = restoredDraft.status
                    pendingNavigationDraft = null
                } else {
                    tagsDraft = latest.tagsCsv
                    notesDraft = latest.notes
                    groupDraft = latest.groupName
                    statusDraft = latest.status
                }
                gpsLatDraft = GpsFormatPolicy.formatCoordinateOrEmpty(latest.latitude)
                gpsLonDraft = GpsFormatPolicy.formatCoordinateOrEmpty(latest.longitude)
            }
        }
    }
    LaunchedEffect(findId) {
        imageDao.observeByFindId(findId).collectLatest { images = it }
    }
    LaunchedEffect(Unit) {
        zoneDao.observeAll().collectLatest { allZones = it }
    }
    LaunchedEffect(Unit) {
        dao.observeAll().collectLatest { allFinds = it }
    }

    val current = find
    val isExportedLocked = current?.status == FindStatusPolicy.EXPORTED
    val hasUnsavedChanges = current?.let {
        tagsDraft.trim() != it.tagsCsv.trim() ||
            notesDraft.trim() != it.notes.trim() ||
            groupDraft.trim() != it.groupName.trim() ||
            statusDraft != it.status
    } ?: false
    val popularTags = remember(allFinds) {
        TagPickerPolicy.popularTags(allFinds.map { it.tagsCsv })
    }
    val recentTags = remember(allFinds) {
        val orderedFinds = allFinds.sortedByDescending { it.updatedAt }
        TagPickerPolicy.recentTags(orderedFinds.map { it.tagsCsv })
    }
    val popularGroups = remember(allFinds) {
        TagPickerPolicy.popularValues(allFinds.map { it.groupName })
    }
    val recentGroups = remember(allFinds) {
        val orderedFinds = allFinds.sortedByDescending { it.updatedAt }
        TagPickerPolicy.recentValues(orderedFinds.map { it.groupName })
    }
    val selectedTags = remember(tagsDraft) { TagPickerPolicy.parseCsv(tagsDraft) }
    val selectedGroup = remember(groupDraft) { TagPickerPolicy.sanitize(groupDraft).ifBlank { null } }
    val galleryImageUris = remember(images) { images.map { it.imageUri } }
    val protectedImageIds = remember(current, images) {
        ExportImageProtectionPolicy.protectedImageIds(current, images)
    }

    fun requestBackNavigation() {
        if (hasUnsavedChanges) {
            showLeaveWithoutSavingConfirm = true
        } else {
            onBack()
        }
    }

    fun toggleTagSelection(tag: String) {
        tagsDraft = TagPickerPolicy.toggleTag(tagsDraft, tag)
        saveMessage = null
        saveError = null
    }

    fun setGroupSelection(groupTag: String?) {
        groupDraft = TagPickerPolicy.setSingleValue(groupTag)
        saveMessage = null
        saveError = null
    }

    BackHandler(enabled = true) { requestBackNavigation() }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.find_detail_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = { requestBackNavigation() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (isExportedLocked) {
                        OutlinedButton(onClick = { showUnlockConfirmation = true }) {
                            Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.find_unlock_title))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.find_click_to_unlock))
                        }
                    } else {
                        Text(if (statusDraft == "ready") stringResource(R.string.find_set_ready) else stringResource(R.string.find_set_draft))
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = statusDraft == "ready",
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF2E7D32)
                            ),
                            onCheckedChange = { checked ->
                                if (current?.status == FindStatusPolicy.EXPORTED && checked) {
                                    showExportedReadyBlockedDialog = true
                                } else if (checked) {
                                    statusDraft = "ready"
                                    saveMessage = null
                                    val readiness = current?.let { ReadinessPolicy.evaluate(it.copy(status = FindStatusPolicy.READY)) }
                                    saveError = if (readiness == null || readiness.isReady) {
                                        null
                                    } else {
                                        context.getString(
                                            R.string.find_cannot_set_ready,
                                            readiness.reasons.joinToString(", ") { reason ->
                                                when (reason) {
                                                    ReadinessReason.MISSING_FIND_TIMESTAMP -> context.getString(R.string.readiness_missing_find_timestamp)
                                                    ReadinessReason.PHOTO_REQUIRED -> context.getString(R.string.readiness_photo_required)
                                                    ReadinessReason.MISSING_ZONE_ASSIGNMENT -> context.getString(R.string.readiness_missing_zone_assignment)
                                                }
                                            }
                                        )
                                    }
                                } else {
                                    statusDraft = "draft"
                                    saveError = null
                                    saveMessage = null
                                }
                            }
                        )
                        IconButton(onClick = { current?.let { saveDetailEdits(it) } }, enabled = current != null && !isSaving && hasUnsavedChanges) {
                            Icon(Icons.Filled.Save, contentDescription = stringResource(R.string.action_save))
                        }
                    }
                }
            )
        }
    ) { pad ->
        if (current == null) {
            Column(
                Modifier
                    .detailScreenContainer(pad)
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
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FindPrimaryPhoto(
                photoUri = current.photoUri,
                onTap = {
                    val primaryIndex = galleryImageUris.indexOf(current.photoUri)
                    fullscreenImageIndex = if (primaryIndex >= 0) primaryIndex else 0
                    showFullscreenGallery = galleryImageUris.isNotEmpty()
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.AccessTime, contentDescription = stringResource(R.string.find_edit_acquired_time))
                Text(formatEpochMinute(current.acquiredAt), modifier = Modifier.weight(1f))
                if (!isExportedLocked) {
                    IconButton(onClick = {
                        acquiredAtEditorDraft = current.acquiredAt?.let { formatEpochMinute(it) } ?: ""
                        acquiredAtError = null
                        showAcquiredEditor = true
                    }) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.find_edit_acquired_time))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Map, contentDescription = stringResource(R.string.cd_open_in_maps))
                Text(
                    stringResource(
                        R.string.find_gps_coordinates_value,
                        GpsFormatPolicy.formatCoordinate(current.latitude),
                        GpsFormatPolicy.formatCoordinate(current.longitude),
                        GpsFormatPolicy.formatAccuracyMeters(current.gpsAccuracyMeters)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            openCoordinatesInGoogleMaps(context, current.latitude, current.longitude)
                        },
                    color = MaterialTheme.colorScheme.primary
                )
                if (!isExportedLocked) {
                    IconButton(onClick = {
                        gpsLatDraft = GpsFormatPolicy.formatCoordinateOrEmpty(current.latitude)
                        gpsLonDraft = GpsFormatPolicy.formatCoordinateOrEmpty(current.longitude)
                        gpsError = null
                        showGpsEditor = true
                    }) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.find_edit_gps))
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_zone), contentDescription = stringResource(R.string.tab_zones))
                Text(
                    text = current.zoneName.ifBlank { stringResource(R.string.zone_undefined) },
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable {
                        val zoneName = current.zoneName.trim()
                        if (zoneName.isNotBlank() && !zoneName.equals("undefined", ignoreCase = true)) {
                            showZoneMapDialog = true
                        }
                    }
                )
            }

            if (isExportedLocked) {
                ReadOnlyDetailField(label = stringResource(R.string.label_group), value = groupDraft)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = groupDraft,
                        onValueChange = { groupDraft = it; saveMessage = null; saveError = null },
                        label = { Text(stringResource(R.string.label_group)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedButton(onClick = { showGroupPickerDialog = true }) {
                        Text(stringResource(R.string.action_pick_tags))
                    }
                }
            }
            if (isExportedLocked) {
                ReadOnlyDetailField(label = stringResource(R.string.label_tags_csv), value = tagsDraft)
                ReadOnlyDetailField(label = stringResource(R.string.label_notes), value = notesDraft)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = tagsDraft,
                        onValueChange = {
                            tagsDraft = it
                            saveMessage = null
                            saveError = null
                        },
                        label = { Text(stringResource(R.string.label_tags_csv)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedButton(onClick = { showTagPickerDialog = true }) {
                        Text(stringResource(R.string.action_pick_tags))
                    }
                }
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it; saveMessage = null; saveError = null },
                    label = { Text(stringResource(R.string.label_notes)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }


            if (isSaving) {
                Text(stringResource(R.string.find_saving_changes))
            }
            saveMessage?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = Color(0xFF1B5E20.toInt()))
            }
            saveError?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = Color(0xFFB3261E.toInt()))
            }

            Text(stringResource(R.string.find_images_count, images.size))
            images.forEach { image ->
                ImageListItem(
                    imageUri = image.imageUri,
                    isPrimary = current.photoUri == image.imageUri,
                    isProtected = image.id in protectedImageIds,
                    onSetPrimary = {
                        (context as? MainActivity)?.lifecycleScope?.launch {
                            dao.upsert(current.copy(photoUri = image.imageUri, updatedAt = System.currentTimeMillis()))
                        }
                    },
                    onDelete = {
                        if (image.id !in protectedImageIds) pendingImageDelete = image
                    },
                    onCrop = {
                        if (image.id in protectedImageIds) return@ImageListItem
                        onOpenCropEditor(
                            CropEditorSession(
                                sourceUri = image.sourceImageUri ?: image.imageUri,
                                initialCrop = if (
                                    image.cropLeft != null && image.cropTop != null && image.cropWidth != null && image.cropHeight != null
                                ) {
                                    ImageCropPolicy.normalized(image.cropLeft, image.cropTop, image.cropWidth, image.cropHeight)
                                } else null,
                                initialRotationDegrees = image.rotationDegrees,
                                showMap = false,
                                onCancel = {},
                                onApply = { cropResult, _, _ ->
                                    (context as? MainActivity)?.lifecycleScope?.launch {
                                        val sourceUri = image.sourceImageUri ?: image.imageUri
                                        val persistedDisplayUri = persistImageVariant(context, cropResult.imageUri, ImageStorageService.AssetKind.DISPLAY)
                                        val persistedSourceUri = persistImageVariant(context, sourceUri, ImageStorageService.AssetKind.ORIGINAL)
                                        val normalizedCrop = normalizedCropFromResult(cropResult)
                                        val now = System.currentTimeMillis()
                                        ImageExifService.writeGpsMetadataIfAvailable(
                                            context = context,
                                            imageUri = persistedDisplayUri,
                                            latitude = current.latitude,
                                            longitude = current.longitude,
                                            timestampMillis = current.foundAt,
                                            altitudeMeters = null
                                        )
                                        imageDao.upsert(
                                            image.copy(
                                                imageUri = persistedDisplayUri,
                                                storagePath = ImageStorageService.relativePathFromReference(persistedDisplayUri),
                                                sourceImageUri = persistedSourceUri.takeIf { it != persistedDisplayUri },
                                                cropLeft = normalizedCrop?.left,
                                                cropTop = normalizedCrop?.top,
                                                cropWidth = normalizedCrop?.width,
                                                cropHeight = normalizedCrop?.height,
                                                rotationDegrees = cropResult.rotationDegrees,
                                                updatedAt = now
                                            )
                                        )
                                        if (current.photoUri == image.imageUri) {
                                            dao.upsert(
                                                current.copy(
                                                    photoUri = persistedDisplayUri,
                                                    photoStoragePath = ImageStorageService.relativePathFromReference(persistedDisplayUri),
                                                    updatedAt = now
                                                )
                                            )
                                        }
                                        if (persistedDisplayUri != image.imageUri) {
                                            ImageStorageService.delete(context, image.imageUri)
                                        }
                                        if (image.sourceImageUri != null && persistedSourceUri != image.sourceImageUri) {
                                            ImageStorageService.delete(context, image.sourceImageUri)
                                        }
                                    }
                                }
                            )
                        )
                    },
                    onTap = {
                        fullscreenImageIndex = galleryImageUris.indexOf(image.imageUri).coerceAtLeast(0)
                        showFullscreenGallery = galleryImageUris.isNotEmpty()
                    },
                    onShare = {
                        shareImageUri(context, image.imageUri)
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { showImageSourceDialog = true }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.add_image))
                }
            }

            if (showUnlockConfirmation) {
                AlertDialog(
                    onDismissRequest = { showUnlockConfirmation = false },
                    title = { Text(stringResource(R.string.find_unlock_title)) },
                    text = { Text(stringResource(R.string.find_unlock_message)) },
                    confirmButton = {
                        Button(onClick = {
                            showUnlockConfirmation = false
                            val owner = current ?: return@Button
                            (context as? MainActivity)?.lifecycleScope?.launch {
                                dao.upsert(owner.copy(status = FindStatusPolicy.DRAFT, exportedAt = null, updatedAt = System.currentTimeMillis()))
                            }
                        }) { Text(stringResource(R.string.find_unlock_confirm)) }
                    },
                    dismissButton = {
                        Button(onClick = { showUnlockConfirmation = false }) { Text(stringResource(R.string.action_cancel)) }
                    }
                )
            }

            if (showExportedReadyBlockedDialog) {
                AlertDialog(
                    onDismissRequest = { showExportedReadyBlockedDialog = false },
                    title = { Text(stringResource(R.string.find_exported_ready_blocked_title)) },
                    text = { Text(stringResource(R.string.find_exported_ready_blocked_message)) },
                    confirmButton = {
                        Button(onClick = { showExportedReadyBlockedDialog = false }) { Text(stringResource(R.string.action_done)) }
                    }
                )
            }

            if (showImageSourceDialog) {
                AlertDialog(
                    onDismissRequest = { showImageSourceDialog = false },
                    title = { Text(stringResource(R.string.add_image)) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.image_source_prompt))
                            Button(
                                onClick = {
                                    showImageSourceDialog = false
                                    onCapturePhoto(
                                        current.id,
                                        FindDetailDraft(
                                            tagsCsv = tagsDraft,
                                            notes = notesDraft,
                                            groupName = groupDraft,
                                            status = statusDraft
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.image_source_camera)) }
                            Button(
                                onClick = {
                                    showImageSourceDialog = false
                                    browseImageLauncher.launch(arrayOf("image/*"))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.image_source_browse)) }
                        }
                    },
                    confirmButton = {}
                )
            }

            if (showTagPickerDialog) {
                val snapshot = remember { tagsDraft }
                SelectionPickerDialog(
                    title = stringResource(R.string.tag_picker_title),
                    selectedTitle = stringResource(R.string.tag_picker_selected_title),
                    selectedValues = selectedTags,
                    popularValues = popularTags.map { it.tag to it.count },
                    recentValues = recentTags,
                    singleSelect = false,
                    onToggleValue = { toggleTagSelection(it) },
                    onConfirm = { showTagPickerDialog = false },
                    onCancel = {
                        tagsDraft = snapshot
                        showTagPickerDialog = false
                    },
                    allowCreate = true
                )
            }

            if (showGroupPickerDialog) {
                val snapshot = remember { groupDraft }
                SelectionPickerDialog(
                    title = stringResource(R.string.group_picker_title),
                    selectedTitle = stringResource(R.string.group_picker_selected_title),
                    selectedValues = selectedGroup?.let { listOf(it) } ?: emptyList(),
                    popularValues = popularGroups.map { it.tag to it.count },
                    recentValues = recentGroups,
                    singleSelect = true,
                    onToggleValue = { value ->
                        if (selectedGroup?.equals(value, ignoreCase = true) == true) {
                            setGroupSelection(null)
                        } else {
                            setGroupSelection(value)
                        }
                    },
                    onConfirm = { showGroupPickerDialog = false },
                    onCancel = {
                        groupDraft = snapshot
                        showGroupPickerDialog = false
                    },
                    allowCreate = true
                )
            }

            if (showLeaveWithoutSavingConfirm) {
                AlertDialog(
                    onDismissRequest = { showLeaveWithoutSavingConfirm = false },
                    title = { Text(stringResource(R.string.find_unsaved_changes_title)) },
                    text = { Text(stringResource(R.string.find_unsaved_changes_message)) },
                    confirmButton = {
                        Button(onClick = {
                            showLeaveWithoutSavingConfirm = false
                            onBack()
                        }) { Text(stringResource(R.string.action_back)) }
                    },
                    dismissButton = {
                        Button(onClick = { showLeaveWithoutSavingConfirm = false }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    }
                )
            }

            pendingImageDelete?.let { image ->
                AlertDialog(
                    onDismissRequest = { pendingImageDelete = null },
                    title = { Text(stringResource(R.string.find_delete_image_title)) },
                    text = { Text(stringResource(R.string.find_delete_image_message)) },
                    confirmButton = {
                        Button(onClick = {
                            pendingImageDelete = null
                            (context as? MainActivity)?.lifecycleScope?.launch {
                                repository.deleteImageRecord(current.id, image.id) { uri ->
                                    ImageStorageService.delete(context, uri)
                                }
                            }
                        }) { Text(stringResource(R.string.action_delete)) }
                    },
                    dismissButton = {
                        Button(onClick = { pendingImageDelete = null }) { Text(stringResource(R.string.action_cancel)) }
                    }
                )
            }

            if (deleteConfirmationState.isVisible) {
                AlertDialog(
                    onDismissRequest = {
                        deleteConfirmationState = deleteConfirmationState.cancel()
                    },
                    title = { Text(stringResource(R.string.find_delete_title)) },
                    text = { Text(stringResource(R.string.find_delete_message)) },
                    confirmButton = {
                        Button(onClick = {
                            val (findToDelete, clearedState) = deleteConfirmationState.consumeConfirmed()
                            deleteConfirmationState = clearedState
                            if (!findToDelete.isNullOrBlank()) {
                                (context as? MainActivity)?.lifecycleScope?.launch {
                                    repository.deleteFind(findToDelete) { uri ->
                                        ImageStorageService.delete(context, uri)
                                    }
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

            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Button(
                    onClick = { deleteConfirmationState = deleteConfirmationState.request(current.id) },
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

        if (showFullscreenGallery && galleryImageUris.isNotEmpty()) {
            val clampedFullscreenImageIndex = fullscreenImageIndex.coerceIn(0, galleryImageUris.lastIndex)
            val currentImage = galleryImageUris[clampedFullscreenImageIndex]
            AlertDialog(
                onDismissRequest = { showFullscreenGallery = false },
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.find_image_position, clampedFullscreenImageIndex + 1, galleryImageUris.size))
                        IconButton(onClick = { shareImageUri(context, currentImage) }) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.action_share))
                        }
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZoomableGalleryImage(
                            imageUri = currentImage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { fullscreenImageIndex = (clampedFullscreenImageIndex - 1).coerceAtLeast(0) },
                                enabled = clampedFullscreenImageIndex > 0,
                                modifier = Modifier.weight(1f)
                            ) { Icon(Icons.Filled.ArrowBackIosNew, contentDescription = stringResource(R.string.action_previous)) }
                            OutlinedButton(
                                onClick = { fullscreenImageIndex = (clampedFullscreenImageIndex + 1).coerceAtMost(galleryImageUris.lastIndex) },
                                enabled = clampedFullscreenImageIndex < galleryImageUris.lastIndex,
                                modifier = Modifier.weight(1f)
                            ) { Icon(Icons.Filled.ArrowForwardIos, contentDescription = stringResource(R.string.action_next)) }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { showFullscreenGallery = false }) {
                        Text(stringResource(R.string.action_done))
                    }
                }
            )
        }

        if (showAcquiredEditor) {
            AcquiredTimeEditorDialog(
                value = acquiredAtEditorDraft,
                errorText = acquiredAtError,
                onValueChange = {
                    acquiredAtEditorDraft = it
                    acquiredAtError = null
                },
                onApply = {
                    val parsed = parseEpochMinute(acquiredAtEditorDraft)
                    if (parsed == null) {
                        acquiredAtError = context.getString(R.string.find_acquired_invalid)
                    } else {
                        (context as? MainActivity)?.lifecycleScope?.launch {
                            repository.updateAcquisitionTime(current.id, parsed, System.currentTimeMillis())
                        }
                        showAcquiredEditor = false
                    }
                },
                onCancel = { showAcquiredEditor = false }
            )
        }

        if (showGpsEditor) {
            AppBottomSheet(
                title = stringResource(R.string.find_edit_gps),
                subtitle = stringResource(R.string.find_tap_map_set_coordinate),
                onCancel = { showGpsEditor = false },
                bottomBar = { closeThen ->
                    OutlinedButton(
                        onClick = { closeThen { showGpsEditor = false } },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                    ) { Text(stringResource(R.string.action_cancel)) }
                    Button(
                        onClick = {
                            val lat = gpsLatDraft.trim().toDoubleOrNull()
                            val lon = gpsLonDraft.trim().toDoubleOrNull()
                            if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                                gpsError = context.getString(R.string.find_invalid_coordinates)
                            } else {
                                val roundedLat = GpsFormatPolicy.roundCoordinate(lat)
                                val roundedLon = GpsFormatPolicy.roundCoordinate(lon)
                                gpsLatDraft = GpsFormatPolicy.formatCoordinateOrEmpty(roundedLat)
                                gpsLonDraft = GpsFormatPolicy.formatCoordinateOrEmpty(roundedLon)
                                gpsError = null
                                (context as? MainActivity)?.lifecycleScope?.launch {
                                    val zoneName = resolveZoneName(roundedLat, roundedLon, zoneDao.getAll())
                                    dao.upsert(
                                        current.copy(
                                            latitude = roundedLat,
                                            longitude = roundedLon,
                                            zoneName = zoneName,
                                            updatedAt = System.currentTimeMillis()
                                        )
                                    )
                                }
                                closeThen { showGpsEditor = false }
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 52.dp)
                    ) { Text(stringResource(R.string.action_apply)) }
                }
            ) {
                OutlinedTextField(
                    value = gpsLatDraft,
                    onValueChange = { gpsLatDraft = limitCoordinatePrecisionInput(it) },
                    label = { Text(stringResource(R.string.label_latitude)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = gpsLonDraft,
                    onValueChange = { gpsLonDraft = limitCoordinatePrecisionInput(it) },
                    label = { Text(stringResource(R.string.label_longitude)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                val selectedLat = gpsLatDraft.toDoubleOrNull() ?: current.latitude
                val selectedLon = gpsLonDraft.toDoubleOrNull() ?: current.longitude
                val selectedPoint = if (selectedLat != null && selectedLon != null) {
                    listOf(ZonePoint(selectedLat, selectedLon))
                } else {
                    emptyList()
                }
                ZoneCanvasEditor(
                    centerLat = selectedLat ?: 50.0,
                    centerLng = selectedLon ?: 4.0,
                    points = selectedPoint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    recenterOnUpdate = false,
                    markerColor = android.graphics.Color.RED,
                    showPolygon = false,
                    contextZones = allZones,
                    onAddPoint = { point ->
                        gpsLatDraft = GpsFormatPolicy.formatCoordinateOrEmpty(point.latitude)
                        gpsLonDraft = GpsFormatPolicy.formatCoordinateOrEmpty(point.longitude)
                    }
                )
                gpsError?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

        current?.let { currentFind ->
            if (showZoneMapDialog) {
                val zoneName = currentFind.zoneName.trim()
                val popupFindFilterState = remember(zoneName) { FindTabFilterState(zoneNameFilter = zoneName) }
                val popupZoneFilterState = remember(zoneName) { ZoneTabFilterState(zoneNameFilter = zoneName) }
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    BackHandler(onBack = { showZoneMapDialog = false })
                    Scaffold(
                        contentWindowInsets = FullScreenMapOverlayPolicy.edgeToEdgeMapContentInsets(),
                        topBar = {
                            TopAppBar(
                                title = { Text(zoneName.ifBlank { stringResource(R.string.zone_undefined) }) },
                                windowInsets = WindowInsets(0, 0, 0, 0),
                                navigationIcon = {
                                    IconButton(onClick = { showZoneMapDialog = false }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                                    }
                                }
                            )
                        }
                    ) { dialogPad ->
                        Box(
                            Modifier
                                .fillMaxSize()
                                .consumeWindowInsets(dialogPad)
                                .padding(dialogPad)
                        ) {
                            MapScreen(
                                findDao = dao,
                                zoneDao = zoneDao,
                                findFilterState = popupFindFilterState,
                                zoneFilterState = popupZoneFilterState,
                                initialSavedViewportEncoded = "",
                                onPersistViewportForReturn = {},
                                onPersistLastViewport = {},
                                onConsumedPersistedViewport = {},
                                onOpenZone = {},
                                onOpenFind = {},
                                showTrackingControl = FindDetailZoneMapDialogPolicy.showTrackingRecordingControl,
                                showTrackingDataVisibilityControl = FindDetailZoneMapDialogPolicy.showTrackingDataVisibilityControl,
                                showLayerControls = false,
                                mapContainerPadding = FullScreenMapOverlayPolicy.mapContainerPadding
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
internal fun ZoomableGalleryImage(
    imageUri: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var containerSize by remember(imageUri) { mutableStateOf(IntSize.Zero) }
    var scale by remember(imageUri) { mutableStateOf(1f) }
    var offset by remember(imageUri) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .onSizeChanged { containerSize = it }
            .pointerInput(imageUri, containerSize) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                    scale = newScale
                    offset = if (newScale == 1f) {
                        Offset.Zero
                    } else {
                        clampZoomOffset(containerSize, newScale, offset + pan)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = ImageStorageService.resolveSharableUri(context, imageUri) ?: imageUri,
            contentDescription = stringResource(R.string.cd_find_image),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            contentScale = ContentScale.Fit
        )
    }
}

internal fun clampZoomOffset(containerSize: IntSize, scale: Float, offset: Offset): Offset {
    if (containerSize == IntSize.Zero || scale <= 1f) return Offset.Zero
    val maxX = ((containerSize.width * scale) - containerSize.width) / 2f
    val maxY = ((containerSize.height * scale) - containerSize.height) / 2f
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY)
    )
}

@Composable
internal fun FindPrimaryPhoto(
    photoUri: String?,
    onTap: () -> Unit
) {
    val context = LocalContext.current
    if (photoUri.isNullOrBlank()) {
        Text(stringResource(R.string.photo_empty))
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AsyncImage(
            model = ImageStorageService.resolveSharableUri(context, photoUri) ?: photoUri,
            contentDescription = stringResource(R.string.cd_find_photo),
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clickable(onClick = onTap),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
internal fun ReadOnlyDetailField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(value.ifBlank { "-" }, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun ImageListItem(
    imageUri: String,
    isPrimary: Boolean,
    isProtected: Boolean,
    onSetPrimary: () -> Unit,
    onDelete: () -> Unit,
    onCrop: () -> Unit,
    onTap: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = ImageStorageService.resolveSharableUri(context, imageUri) ?: imageUri,
            contentDescription = stringResource(R.string.cd_find_image),
            modifier = Modifier
                .size(92.dp)
                .clickable(onClick = onTap),
            contentScale = ContentScale.Crop
        )
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!isProtected) OutlinedButton(
                onClick = onCrop,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Icon(Icons.Filled.Crop, contentDescription = stringResource(R.string.action_crop))
            }

            OutlinedButton(
                onClick = onSetPrimary,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = stringResource(R.string.action_set_main_image),
                    tint = if (isPrimary) Color(0xFFFBC02D) else Color.White
                )
            }

            OutlinedButton(
                onClick = onShare,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.action_share))
            }

            if (!isProtected) Button(
                onClick = onDelete,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 36.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete), tint = Color.White)
            }
        }
    }
}

@Composable
internal fun CaptureGpsMiniMap(

    latitude: Double?,
    longitude: Double?,
    accuracyMeters: Float?,
    manualLatitude: Double? = null,
    manualLongitude: Double? = null,
    fallbackCenterLatitude: Double? = null,
    fallbackCenterLongitude: Double? = null,
    zonePolygons: List<Pair<ZoneEntity, List<ZonePoint>>> = emptyList(),
    onManualLocationSelected: ((ZonePoint) -> Unit)? = null,
    onUndoManualLocation: (() -> Unit)? = null,
    compactControls: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val manualMarkerColor = GpsAccuracyPurple
    val providedGps = if (latitude != null && longitude != null) CapturePreviewGps(latitude, longitude, accuracyMeters) else null
    val selectedManualGps = if (manualLatitude != null && manualLongitude != null) CapturePreviewGps(manualLatitude, manualLongitude, null) else null
    val fallbackCenter = if (fallbackCenterLatitude != null && fallbackCenterLongitude != null) fallbackCenterLatitude to fallbackCenterLongitude else null
    var userAdjustedMap by remember { mutableStateOf(false) }
    var lastViewportKey by remember { mutableStateOf<String?>(null) }
    var satelliteRequestNonce by rememberSaveable { mutableIntStateOf(0) }
    val baseLayer by MapBaseLayerPreferences.observe(context).collectAsState(initial = MapBaseLayerPreferences.get(context))
    var satelliteOverlay by remember { mutableStateOf<TilesOverlay?>(null) }
    var satelliteViewportSnapshot by remember { mutableStateOf<MainMapSatelliteViewportSnapshot?>(null) }
    var satelliteMapListener by remember { mutableStateOf<MapListener?>(null) }
    var satelliteCleanupScheduled by remember { mutableStateOf(false) }
    var satelliteCleanupGeneration by remember { mutableIntStateOf(0) }
    val currentUserFix = rememberCurrentUserFix()
    val flandersLayersEnabled by FlandersMapLayerPreferences.observeEnabled(context).collectAsState(initial = FlandersMapLayerPreferences.isEnabled(context))
    val netherlandsLayersEnabled by NetherlandsMapLayerPreferences.observeEnabled(context).collectAsState(initial = NetherlandsMapLayerPreferences.isEnabled(context))
    val parcelsOverlayEnabled by MapParcelOverlayPreferences.observeEnabled(context).collectAsState(initial = MapParcelOverlayPreferences.isEnabled(context))
    val isSatelliteOverlayActive = !flandersLayersEnabled && !netherlandsLayersEnabled && satelliteOverlay != null
    val supportedBaseLayers = remember(flandersLayersEnabled, netherlandsLayersEnabled) { supportedMapBaseLayers(flandersLayersEnabled, netherlandsLayersEnabled) }
    val activeBaseLayer = baseLayer.takeIf { it in supportedBaseLayers } ?: MapBaseLayer.OSM
    val borderColor = accuracyAccentColor(providedGps?.accuracyMeters ?: currentUserFix?.accuracyMeters ?: accuracyMeters)
    val automaticGps = providedGps ?: currentUserFix?.takeIf { it.latitude != null && it.longitude != null }?.let {
        CapturePreviewGps(
            latitude = it.latitude!!,
            longitude = it.longitude!!,
            accuracyMeters = it.accuracyMeters
        )
    }
    val viewportCenter = selectedManualGps?.let { it.latitude to it.longitude } ?: CaptureMapViewportPolicy.center(automaticGps, selectedManualGps) ?: fallbackCenter
    val hasCoordinate = viewportCenter != null
    var captureMapView by remember { mutableStateOf<MapView?>(null) }

    LaunchedEffect(flandersLayersEnabled, netherlandsLayersEnabled, activeBaseLayer, baseLayer) {
        if (activeBaseLayer != baseLayer) {
            MapBaseLayerPreferences.set(context, activeBaseLayer)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x12000000))
    ) {
        if (hasCoordinate) {
            val (lat, lon) = viewportCenter ?: return@Box
            val mapView = rememberMapViewWithLifecycle() {
                minZoomLevel = 3.0
                maxZoomLevel = 20.0
                setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN,
                        MotionEvent.ACTION_MOVE,
                        MotionEvent.ACTION_POINTER_DOWN,
                        MotionEvent.ACTION_POINTER_UP -> {
                            userAdjustedMap = true
                            view.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        MotionEvent.ACTION_UP,
                        MotionEvent.ACTION_CANCEL -> {
                            view.parent?.requestDisallowInterceptTouchEvent(false)
                            if (event.actionMasked == MotionEvent.ACTION_UP) {
                                view.performClick()
                            }
                        }
                    }
                    false
                }
            }
            captureMapView = mapView
            AndroidView(
                modifier = Modifier.matchParentSize(),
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
                                diagnosticsLabel = "Capture map"
                            )
                        } else if (satelliteOverlay != null || satelliteRequestNonce != 0) {
                            satelliteRequestNonce = 0
                            clearSatelliteOverlay(mapView, satelliteOverlay, satelliteMapListener)
                            satelliteOverlay = null
                            satelliteViewportSnapshot = null
                            satelliteMapListener = null
                            satelliteCleanupScheduled = false
                        }

                        mapView.overlays.removeAll { it !== satelliteOverlay && !isConfiguredBaseLayerOverlay(it) }
                        zonePolygons.forEach { (_, points) ->
                            if (points.size < 3) return@forEach
                            val polygon = Polygon().apply {
                                this.points = points.map { GeoPoint(it.latitude, it.longitude) }
                                fillPaint.color = android.graphics.Color.argb(0x14, 0x60, 0x7D, 0x8B)
                                outlinePaint.color = android.graphics.Color.argb(0x80, 0x60, 0x7D, 0x8B)
                                outlinePaint.strokeWidth = 2f
                                setOnClickListener { _, _, _ -> false }
                            }
                            mapView.overlays.add(polygon)
                        }
                        if (zonePolygons.isNotEmpty()) {
                            mapView.overlays.add(ZoneLabelsOverlay(buildZoneLabels(zonePolygons, maxLabels = 8)))
                        }
                        addCurrentLocationOverlay(
                            mapView,
                            automaticGps?.let {
                                GpsFix(
                                    latitude = it.latitude,
                                    longitude = it.longitude,
                                    accuracyMeters = it.accuracyMeters,
                                    state = LocationCaptureState.EXACT
                                )
                            } ?: currentUserFix
                        )
                        if (manualLatitude != null && manualLongitude != null) {
                            mapView.overlays.add(Marker(mapView).apply {
                                position = GeoPoint(manualLatitude, manualLongitude)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = createCenteredDotMarkerDrawable(mapView.context, manualMarkerColor.toArgb())
                            })
                        }
                        onManualLocationSelected?.let { callback ->
                            mapView.overlays.add(ZoneTapOverlay(callback))
                        }
                        val viewportKey = if (selectedManualGps != null) {
                            "manual:${selectedManualGps.latitude}:${selectedManualGps.longitude}"
                        } else if (automaticGps != null) {
                            "auto:${automaticGps.latitude}:${automaticGps.longitude}:${automaticGps.accuracyMeters}"
                        } else {
                            "fallback:${fallbackCenter?.first}:${fallbackCenter?.second}"
                        }
                        val shouldApplyViewport = when {
                            lastViewportKey == null -> true
                            selectedManualGps != null && lastViewportKey != viewportKey -> true
                            !userAdjustedMap && selectedManualGps == null && lastViewportKey != viewportKey -> true
                            else -> false
                        }
                        if (shouldApplyViewport) {
                            applyMapHorizontalSpan(
                                mapView = mapView,
                                latitude = lat,
                                longitude = lon,
                                horizontalSpanMeters = CaptureMapViewportPolicy.spanMeters(automaticGps, selectedManualGps)
                            )
                        }
                        lastViewportKey = viewportKey
                        mapView.invalidate()
                    }
                }
            )
        } else {
            Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.map_unavailable), style = MaterialTheme.typography.bodySmall)
            }
        }

        AccuracyMapBorder(
            color = borderColor,
            modifier = Modifier.matchParentSize()
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 8.dp)
        ) {
            onUndoManualLocation?.let { undoManual ->
                ManualLocationUndoButton(onClick = undoManual, compact = compactControls)
            }
        }

        MapSharedChrome(
            isSatelliteOverlayActive = isSatelliteOverlayActive,
            currentUserFix = currentUserFix,
            baseLayer = activeBaseLayer,
            flandersEnabled = flandersLayersEnabled,
            netherlandsEnabled = netherlandsLayersEnabled,
            parcelsEnabled = parcelsOverlayEnabled,
            accuracyMeters = accuracyMeters,
            compactControls = compactControls,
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
                val targetLat = currentUserFix?.latitude ?: return@MapSharedChrome
                val targetLon = currentUserFix.longitude ?: return@MapSharedChrome
                userAdjustedMap = true
                captureMapView?.let { applyMapHorizontalSpan(it, targetLat, targetLon, CAPTURE_MAP_SINGLE_POINT_SPAN_METERS) }
            }
        )
    }
}

@Composable
internal fun AccuracyMapBorder(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 5.dp.toPx()
        drawRoundRect(
            color = color,
            size = size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
        )
    }
}

internal val GpsAccuracyPurple = Color(0xFF6A1B9A)

@Composable
internal fun accuracyAccentColor(accuracyMeters: Float?): Color = when {
    accuracyMeters == null -> MaterialTheme.colorScheme.outline
    accuracyMeters > 100f -> Color.Red
    accuracyMeters > 50f -> Color(0xFFEF6C00)
    accuracyMeters > 10f -> Color(0xFF2E7D32)
    else -> GpsAccuracyPurple
}

internal fun clampCropRectToBounds(rect: Rect, bounds: Rect, minSizePx: Float): Rect {
    if (bounds.width <= 0f || bounds.height <= 0f) return Rect(bounds.left, bounds.top, bounds.left, bounds.top)

    val enforcedMinSize = minSizePx.coerceAtLeast(1f)
    val targetWidth = rect.width.coerceIn(enforcedMinSize, bounds.width)
    val targetHeight = rect.height.coerceIn(enforcedMinSize, bounds.height)

    val left = rect.left.coerceIn(bounds.left, bounds.right - targetWidth)
    val top = rect.top.coerceIn(bounds.top, bounds.bottom - targetHeight)

    return Rect(
        left = left,
        top = top,
        right = left + targetWidth,
        bottom = top + targetHeight
    )
}

internal fun NormalizedCropRect.almostEquals(other: NormalizedCropRect, epsilon: Float = 0.001f): Boolean {
    return kotlin.math.abs(left - other.left) <= epsilon &&
        kotlin.math.abs(top - other.top) <= epsilon &&
        kotlin.math.abs(width - other.width) <= epsilon &&
        kotlin.math.abs(height - other.height) <= epsilon
}

internal fun rectToNormalized(rect: Rect, bounds: Rect): NormalizedCropRect {
    if (bounds.width <= 0f || bounds.height <= 0f) {
        return ImageCropPolicy.normalized(0f, 0f, 1f, 1f)
    }
    val left = (rect.left - bounds.left) / bounds.width
    val top = (rect.top - bounds.top) / bounds.height
    val width = rect.width / bounds.width
    val height = rect.height / bounds.height
    return ImageCropPolicy.normalized(left, top, width, height)
}

/**
 * Editor for a find's acquired timestamp. Manual `yyyy-MM-dd HH:mm` entry stays the source of truth;
 * the calendar and clock buttons just rewrite the field, so a user can nudge either part without
 * retyping the whole string. Apply is blocked until the field parses.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AcquiredTimeEditorDialog(
    value: String,
    errorText: String?,
    onValueChange: (String) -> Unit,
    onApply: () -> Unit,
    onCancel: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val fieldValid = AcquiredTimeEditorPolicy.isValidOrBlank(value)
    val canApply = AcquiredTimeEditorPolicy.isApplyable(value)
    // Seed the pickers from the current field, or from "now" when it is blank/unparseable.
    val default = remember(value) { AcquiredTimeEditorPolicy.effectiveOrDefault(value, LocalDateTime.now()) }

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.find_edit_acquired_time)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    label = { Text(stringResource(R.string.find_acquired_input_label)) },
                    placeholder = { Text(AcquiredTimeEditorPolicy.PATTERN) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = !fieldValid,
                    colors = dialogOutlinedTextFieldColors()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f),
                        colors = dialogPrimaryActionButtonColors()
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_pick_date))
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f),
                        colors = dialogPrimaryActionButtonColors()
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_pick_time))
                    }
                }
                errorText?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = onApply, enabled = canApply) { Text(stringResource(R.string.action_apply)) }
        },
        dismissButton = {
            Button(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = AcquiredTimeEditorPolicy.dateToUtcMillis(default.toLocalDate())
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val date = AcquiredTimeEditorPolicy.utcMillisToDate(millis)
                            onValueChange(AcquiredTimeEditorPolicy.withDate(value, date, default))
                        }
                        showDatePicker = false
                    },
                    enabled = pickerState.selectedDateMillis != null
                ) { Text(stringResource(R.string.action_done)) }
            },
            dismissButton = {
                Button(onClick = { showDatePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = default.hour,
            initialMinute = default.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.action_pick_time)) },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onValueChange(AcquiredTimeEditorPolicy.withTime(value, timeState.hour, timeState.minute, default))
                    showTimePicker = false
                }) { Text(stringResource(R.string.action_done)) }
            },
            dismissButton = {
                Button(onClick = { showTimePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

