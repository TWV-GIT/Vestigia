package be.wolf.metalfinds

import android.content.Context
import android.graphics.BitmapFactory
import android.location.Geocoder
import androidx.exifinterface.media.ExifInterface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Crop169
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Rotate90DegreesCw
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import be.wolf.metalfinds.data.ImageCropPolicy
import be.wolf.metalfinds.data.ImageCropService
import be.wolf.metalfinds.data.ImageStorageService
import be.wolf.metalfinds.data.NormalizedCropRect
import be.wolf.metalfinds.data.ZoneEntity
import be.wolf.metalfinds.data.ZonePoint
import coil.compose.AsyncImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.util.GeoPoint
import java.util.Locale
import kotlin.math.max

internal data class CropAspectOption(
 val key: String,
 val width: Float,
 val height: Float,
 val icon: @Composable () -> Unit
) {
 val label: String get() = "${width.toInt()}:${height.toInt()}"
 val aspectRatio: Float get() = width / height

 companion object {
 val Square = CropAspectOption("square", 1f, 1f) {
 Icon(Icons.Filled.CropSquare, contentDescription = null)
 }
 val SixteenNine = CropAspectOption("sixteen_nine", 16f, 9f) {
 Icon(Icons.Filled.Crop169, contentDescription = null)
 }
 val NineSixteen = CropAspectOption("nine_sixteen", 9f, 16f) {
 Icon(Icons.Filled.CropPortrait, contentDescription = null)
 }
 val options = listOf(Square, SixteenNine, NineSixteen)
 }
}

internal data class CropResultSnapshot(
 val imageUri: String,
 val normalizedCrop: NormalizedCropRect? = null,
 val rotationDegrees: Int = 0
)

internal data class CropViewportState(
 val scale: Float,
 val offset: Offset
)

internal data class CropEditorDraftSnapshot(
 val crop: NormalizedCropRect,
 val quarterTurns: Int,
 val manualGps: CapturePreviewGps?,
 val locationSearchQuery: String,
 val timestampDraft: String
)

private val NormalizedCropRectSaver = androidx.compose.runtime.saveable.listSaver<NormalizedCropRect, Float>(
 save = { listOf(it.left, it.top, it.width, it.height) },
 restore = { saved ->
 if (saved.size == 4) ImageCropPolicy.normalized(saved[0], saved[1], saved[2], saved[3]) else null
 }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CropEditorScreen(
 session: CropEditorSession,
 onApply: (NormalizedCropRect, Int, CapturePreviewGps?, Long?) -> Unit,
 onCancel: () -> Unit,
 onDraftChanged: ((CropEditorDraftSnapshot) -> Unit)? = null
) {
 val context = LocalContext.current
 var crop by rememberSaveable(session.sourceUri, stateSaver = NormalizedCropRectSaver) {
 mutableStateOf(session.initialCrop ?: ImageCropPolicy.normalized(0f, 0f, 1f, 1f))
 }
 var quarterTurns by rememberSaveable(session.sourceUri) {
 mutableIntStateOf(normalizeQuarterTurns(session.initialRotationDegrees))
 }
 var manualGpsLatitude by rememberSaveable(session.sourceUri) { mutableStateOf<Double?>(null) }
 var manualGpsLongitude by rememberSaveable(session.sourceUri) { mutableStateOf<Double?>(null) }
 val manualGps = remember(manualGpsLatitude, manualGpsLongitude) {
 if (manualGpsLatitude != null && manualGpsLongitude != null) {
 CapturePreviewGps(manualGpsLatitude!!, manualGpsLongitude!!, null)
 } else {
 null
 }
 }
 var timestampDraft by rememberSaveable(session.sourceUri) { mutableStateOf(session.initialTimestampMillis?.let(::formatEpochMinute) ?: "") }
 var timestampError by remember { mutableStateOf<String?>(null) }
 var locationSearchQuery by rememberSaveable(session.sourceUri) { mutableStateOf("") }
 var locationSearchFeedback by remember { mutableStateOf<String?>(null) }
 var showLocationPicker by rememberSaveable(session.sourceUri) { mutableStateOf(false) }
 val searchScope = androidx.compose.runtime.rememberCoroutineScope()
 var selectedAspectKey by rememberSaveable(session.sourceUri) { mutableStateOf<String?>(null) }
 var aspectMenuExpanded by remember { mutableStateOf(false) }
 val automaticGps = remember(session.gpsLatitude, session.gpsLongitude, session.gpsAccuracyMeters) {
 if (session.gpsLatitude != null && session.gpsLongitude != null) CapturePreviewGps(session.gpsLatitude, session.gpsLongitude, session.gpsAccuracyMeters) else null
 }
 val showInlineLocationMap = shouldUseInlineImportLocationMap(
 showMap = session.showMap,
 automaticGps = automaticGps,
 requireLocationSelectionWhenMissingGps = session.requireLocationSelectionWhenMissingGps
 )
 val showLocationPickerButton = session.showMap && session.requireLocationSelectionWhenMissingGps && !showInlineLocationMap
 val showInlineLocationSearch = session.enableLocationSearch && (showInlineLocationMap || !showLocationPickerButton)
 val showLocationSidePanel = showInlineLocationMap || showLocationPickerButton
 val locationPickerFallbackCenter = remember(session.zonePolygons) {
 importedReviewMapFallbackCenter(session.zonePolygons)
 }
 val aspectOption = remember(selectedAspectKey) {
 CropAspectOption.options.firstOrNull { it.key == selectedAspectKey }
 }
 val requiresManualLocation = requiresManualLocationForApply(
 automaticGps = automaticGps,
 requireLocationSelectionWhenMissingGps = session.requireLocationSelectionWhenMissingGps
 )
 val isMissingRequiredManualLocation = requiresManualLocation && manualGps == null
 val runLocationSearch: () -> Unit = {
 val query = locationSearchQuery.trim()
 if (query.isBlank()) {
 locationSearchFeedback = context.getString(R.string.search_enter_location)
 } else {
 searchScope.launch {
 val result = geocodeCropEditorLocationQuery(context, query)
 if (result != null) {
 manualGpsLatitude = result.latitude
 manualGpsLongitude = result.longitude
 locationSearchFeedback = context.getString(R.string.search_centered)
 } else {
 locationSearchFeedback = context.getString(R.string.search_not_found)
 }
 }
 }
 }

 LaunchedEffect(crop, quarterTurns, manualGpsLatitude, manualGpsLongitude, locationSearchQuery, timestampDraft) {
 onDraftChanged?.invoke(
 CropEditorDraftSnapshot(
 crop = crop,
 quarterTurns = quarterTurns,
 manualGps = manualGps,
 locationSearchQuery = locationSearchQuery,
 timestampDraft = timestampDraft
 )
 )
 }

 BackHandler(enabled = !showLocationPicker, onBack = onCancel)

 Box(modifier = Modifier.fillMaxSize()) {
 Scaffold(
 contentWindowInsets = androidx.compose.foundation.layout.WindowInsets.safeDrawing,
 topBar = {
 TopAppBar(
 title = {},
 navigationIcon = {
 IconButton(onClick = onCancel) {
 Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
 }
 },
 actions = {
 Box {
 IconButton(onClick = { aspectMenuExpanded = true }) {
 Icon(Icons.Filled.Crop, contentDescription = stringResource(R.string.action_crop))
 }
 DropdownMenu(
 expanded = aspectMenuExpanded,
 onDismissRequest = { aspectMenuExpanded = false },
 properties = PopupProperties(focusable = true)
 ) {
 CropAspectOption.options.forEach { option ->
 DropdownMenuItem(
 text = {
 Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
 option.icon()
 Text(option.label)
 }
 },
 onClick = {
 selectedAspectKey = option.key
 aspectMenuExpanded = false
 }
 )
 }
 if (aspectOption != null) {
 DropdownMenuItem(
 text = {
 Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
 Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null)
 Text(stringResource(R.string.action_clear_crop_ratio))
 }
 },
 onClick = {
 selectedAspectKey = null
 aspectMenuExpanded = false
 }
 )
 }
 }
 }
 IconButton(onClick = { quarterTurns = (quarterTurns + 1) % 4 }) {
 Icon(Icons.Filled.Rotate90DegreesCw, contentDescription = stringResource(R.string.action_rotate_90))
 }
 Button(
 onClick = {
 // Always pass the current crop state. When no aspect preset is
 // selected, `crop` is still valid — it was seeded from initialCrop
 // (or full-image if there was none) and reflects any panning/zooming
 // the user did. Overriding it with (0,0,1,1) here would silently
 // discard an existing crop every time the user opens and applies
 // without first picking an aspect ratio preset.
 val parsedTimestamp = if (session.allowTimestampEditing) parseEpochMinute(timestampDraft) else session.initialTimestampMillis
 if (session.allowTimestampEditing && parsedTimestamp == null) {
 timestampError = context.getString(R.string.find_acquired_invalid)
 return@Button
 }
 onApply(
 crop,
 quarterTurns,
 CaptureLocationSelectionPolicy.effectiveSelection(automaticGps, manualGps),
 parsedTimestamp ?: session.initialTimestampMillis
 )
 },
 enabled = !isMissingRequiredManualLocation,
 modifier = Modifier.testTag("importedReviewApplyButton")
 ) {
 Text(stringResource(R.string.action_apply))
 }
 }
 )
 }
 ) { pad ->
 BoxWithConstraints(
 modifier = Modifier
 .fillMaxSize()
 .consumeWindowInsets(pad)
 .padding(pad)
 .padding(horizontal = 12.dp, vertical = 8.dp)
 ) {
 val useLandscapeLayout = shouldUseLandscapeCropEditorLayout(
 viewport = Size(maxWidth.value, maxHeight.value),
 showMap = showLocationSidePanel
 )
 val mapHeight = if (showInlineLocationMap && !useLandscapeLayout) {
 minOf(maxWidth * 0.92f, maxHeight * 0.4f, 320.dp).coerceAtLeast(220.dp)
 } else 0.dp
 val portraitControlsHeight = if (!useLandscapeLayout) {
 when {
 session.allowTimestampEditing && session.enableLocationSearch -> 132.dp
 session.allowTimestampEditing || session.enableLocationSearch -> 76.dp
 else -> 0.dp
 }
 } else 0.dp
 val editorHeight = if (useLandscapeLayout) {
 maxHeight
 } else {
 (maxHeight - mapHeight - portraitControlsHeight - if (showInlineLocationMap) 24.dp else 12.dp).coerceAtLeast(280.dp)
 }
 val sidePanelWidth = if (showLocationSidePanel && useLandscapeLayout) minOf(maxWidth * 0.38f, 320.dp).coerceAtLeast(220.dp) else 0.dp
 val editorWidth = if (useLandscapeLayout) {
 (maxWidth - sidePanelWidth - if (showLocationSidePanel) 12.dp else 0.dp).coerceAtLeast(280.dp)
 } else {
 maxWidth
 }

 if (useLandscapeLayout) {
 Row(
 modifier = Modifier.fillMaxSize(),
 horizontalArrangement = Arrangement.spacedBy(12.dp)
 ) {
 Column(
 modifier = Modifier
 .width(sidePanelWidth)
 .fillMaxHeight()
 .verticalScroll(rememberScrollState()),
 verticalArrangement = Arrangement.spacedBy(12.dp)
 ) {
 ImportedReviewControls(
 allowTimestampEditing = session.allowTimestampEditing,
 timestampDraft = timestampDraft,
 onTimestampDraftChange = {
 timestampDraft = it
 timestampError = null
 },
 timestampError = timestampError,
 showInlineLocationSearch = showInlineLocationSearch,
 showLocationPickerButton = showLocationPickerButton,
 locationSearchQuery = locationSearchQuery,
 onLocationSearchQueryChange = { locationSearchQuery = it },
 locationSearchFeedback = locationSearchFeedback,
 manualGps = manualGps,
 showMissingLocationWarning = isMissingRequiredManualLocation,
 onFindLocation = runLocationSearch,
 onSetLocationClick = {
 showLocationPicker = true
 }
 )
 if (showInlineLocationMap) {
 CaptureGpsMiniMap(
 latitude = session.gpsLatitude,
 longitude = session.gpsLongitude,
 accuracyMeters = session.gpsAccuracyMeters,
 manualLatitude = manualGps?.latitude,
 manualLongitude = manualGps?.longitude,
 zonePolygons = session.zonePolygons,
 onManualLocationSelected = { point ->
 manualGpsLatitude = point.latitude
 manualGpsLongitude = point.longitude
 },
 onUndoManualLocation = if (manualGps != null) ({
 manualGpsLatitude = null
 manualGpsLongitude = null
 }) else null,
 modifier = Modifier
 .fillMaxWidth()
 .height(editorHeight.coerceAtLeast(220.dp))
 .testTag("importedReviewMap")
 )
 }
 }

 CropEditorViewport(
 sourceUri = session.sourceUri,
 initialCrop = session.initialCrop,
 initialRotationQuarterTurns = normalizeQuarterTurns(session.initialRotationDegrees),
 quarterTurns = quarterTurns,
 aspectOption = aspectOption,
 onCropChanged = { crop = it },
 modifier = Modifier
 .width(editorWidth)
 .fillMaxHeight()
 .testTag("cropEditorViewport")
 )
 }
 } else {
 Column(
 modifier = Modifier
 .fillMaxSize()
 .verticalScroll(rememberScrollState()),
 verticalArrangement = Arrangement.spacedBy(12.dp)
 ) {
 CropEditorViewport(
 sourceUri = session.sourceUri,
 initialCrop = session.initialCrop,
 initialRotationQuarterTurns = normalizeQuarterTurns(session.initialRotationDegrees),
 quarterTurns = quarterTurns,
 aspectOption = aspectOption,
 onCropChanged = { crop = it },
 modifier = Modifier
 .fillMaxWidth()
 .height(editorHeight)
 .testTag("cropEditorViewport")
 )

 ImportedReviewControls(
 allowTimestampEditing = session.allowTimestampEditing,
 timestampDraft = timestampDraft,
 onTimestampDraftChange = {
 timestampDraft = it
 timestampError = null
 },
 timestampError = timestampError,
 showInlineLocationSearch = showInlineLocationSearch,
 showLocationPickerButton = showLocationPickerButton,
 locationSearchQuery = locationSearchQuery,
 onLocationSearchQueryChange = { locationSearchQuery = it },
 locationSearchFeedback = locationSearchFeedback,
 manualGps = manualGps,
 showMissingLocationWarning = isMissingRequiredManualLocation,
 onFindLocation = runLocationSearch,
 onSetLocationClick = {
 showLocationPicker = true
 }
 )

 if (showInlineLocationMap) {
 CaptureGpsMiniMap(
 latitude = session.gpsLatitude,
 longitude = session.gpsLongitude,
 accuracyMeters = session.gpsAccuracyMeters,
 manualLatitude = manualGps?.latitude,
 manualLongitude = manualGps?.longitude,
 zonePolygons = session.zonePolygons,
 onManualLocationSelected = { point ->
 manualGpsLatitude = point.latitude
 manualGpsLongitude = point.longitude
 },
 onUndoManualLocation = if (manualGps != null) ({
 manualGpsLatitude = null
 manualGpsLongitude = null
 }) else null,
 modifier = Modifier
 .fillMaxWidth()
 .height(mapHeight)
 .testTag("importedReviewMap")
 )
 }
 }
 }
 }
 }
 if (showLocationPicker) {
 ImportedReviewLocationPickerPage(
 latitude = session.gpsLatitude,
 longitude = session.gpsLongitude,
 accuracyMeters = session.gpsAccuracyMeters,
 manualGps = manualGps,
 fallbackCenter = locationPickerFallbackCenter,
 zonePolygons = session.zonePolygons,
 showLocationSearch = session.enableLocationSearch,
 locationSearchQuery = locationSearchQuery,
 onLocationSearchQueryChange = { locationSearchQuery = it },
 locationSearchFeedback = locationSearchFeedback,
 onFindLocation = runLocationSearch,
 onManualLocationSelected = { point ->
 manualGpsLatitude = point.latitude
 manualGpsLongitude = point.longitude
 },
 onUndoManualLocation = if (manualGps != null) ({
 manualGpsLatitude = null
 manualGpsLongitude = null
 }) else null,
 onDismiss = { showLocationPicker = false },
 onDone = { showLocationPicker = false }
 )
 }
 }
}

@Composable
private fun ImportedReviewControls(
 allowTimestampEditing: Boolean,
 timestampDraft: String,
 onTimestampDraftChange: (String) -> Unit,
 timestampError: String?,
 showInlineLocationSearch: Boolean,
 showLocationPickerButton: Boolean,
 locationSearchQuery: String,
 onLocationSearchQueryChange: (String) -> Unit,
 locationSearchFeedback: String?,
 manualGps: CapturePreviewGps?,
 showMissingLocationWarning: Boolean,
 onFindLocation: () -> Unit,
 onSetLocationClick: () -> Unit
) {
 Column(
 modifier = Modifier.testTag("importedReviewControls"),
 verticalArrangement = Arrangement.spacedBy(12.dp)
 ) {
 if (showMissingLocationWarning) {
 Text(
 text = stringResource(R.string.imported_review_missing_exif_location_warning),
 color = Color(0xFFB3261E),
 style = MaterialTheme.typography.bodyMedium,
 modifier = Modifier.testTag("importedReviewMissingLocationWarning")
 )
 }
 if (allowTimestampEditing) {
 OutlinedTextField(
 value = timestampDraft,
 onValueChange = onTimestampDraftChange,
 label = { Text(stringResource(R.string.find_acquired_input_label)) },
 modifier = Modifier
 .fillMaxWidth()
 .testTag("importedReviewTimestampField"),
 singleLine = true
 )
 timestampError?.let { Text(it, color = Color(0xFFB3261E)) }
 }
 if (showInlineLocationSearch) {
 ImportedReviewLocationSearchRow(
 locationSearchQuery = locationSearchQuery,
 onLocationSearchQueryChange = onLocationSearchQueryChange,
 onFindLocation = onFindLocation
 )
 locationSearchFeedback?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
 }
 if (showLocationPickerButton) {
 Button(
 onClick = onSetLocationClick,
 modifier = Modifier.testTag("importedReviewSetLocationButton")
 ) {
 Text(
 stringResource(
 if (manualGps == null) R.string.imported_review_set_location else R.string.imported_review_change_location
 )
 )
 }
 manualGps?.let { gps ->
 Text(
 text = stringResource(
 R.string.imported_review_selected_location,
 formatImportReviewCoordinate(gps.latitude),
 formatImportReviewCoordinate(gps.longitude)
 ),
 style = MaterialTheme.typography.bodySmall,
 modifier = Modifier.testTag("importedReviewSelectedLocation")
 )
 }
 }
 }
}

@Composable
private fun ImportedReviewLocationSearchRow(
 locationSearchQuery: String,
 onLocationSearchQueryChange: (String) -> Unit,
 onFindLocation: () -> Unit,
 modifier: Modifier = Modifier,
 searchFieldTag: String = "importedReviewSearchField",
 findButtonTag: String = "importedReviewFindButton"
) {
 Row(
 modifier = modifier,
 horizontalArrangement = Arrangement.spacedBy(8.dp),
 verticalAlignment = Alignment.CenterVertically
 ) {
 OutlinedTextField(
 value = locationSearchQuery,
 onValueChange = onLocationSearchQueryChange,
 modifier = Modifier
 .weight(1f)
 .testTag(searchFieldTag),
 label = { Text(stringResource(R.string.label_search_location)) },
 singleLine = true
 )
 Button(
 onClick = onFindLocation,
 modifier = Modifier.testTag(findButtonTag)
 ) {
 Text(stringResource(R.string.action_find))
 }
 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportedReviewLocationPickerPage(
 latitude: Double?,
 longitude: Double?,
 accuracyMeters: Float?,
 manualGps: CapturePreviewGps?,
 fallbackCenter: Pair<Double, Double>,
 zonePolygons: List<Pair<ZoneEntity, List<ZonePoint>>>,
 showLocationSearch: Boolean,
 locationSearchQuery: String,
 onLocationSearchQueryChange: (String) -> Unit,
 locationSearchFeedback: String?,
 onFindLocation: () -> Unit,
 onManualLocationSelected: (ZonePoint) -> Unit,
 onUndoManualLocation: (() -> Unit)?,
 onDismiss: () -> Unit,
 onDone: () -> Unit
) {
 Surface(
 modifier = Modifier
 .fillMaxSize()
 .zIndex(1f)
 .testTag("importedReviewLocationPicker"),
 color = MaterialTheme.colorScheme.surface
 ) {
 BackHandler(onBack = onDismiss)
 Scaffold(
 contentWindowInsets = FullScreenMapOverlayPolicy.contentInsets(),
 topBar = {
 TopAppBar(
 title = { Text(stringResource(R.string.imported_review_location_picker_title)) },
 windowInsets = FullScreenMapOverlayPolicy.topBarInsets(),
 navigationIcon = {
 IconButton(onClick = onDismiss) {
 Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
 }
 },
 actions = {
 TextButton(onClick = onDone) {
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
 .padding(FullScreenMapOverlayPolicy.locationPickerContentPadding),
 verticalArrangement = Arrangement.spacedBy(8.dp)
 ) {
 if (showLocationSearch) {
 ImportedReviewLocationSearchRow(
 locationSearchQuery = locationSearchQuery,
 onLocationSearchQueryChange = onLocationSearchQueryChange,
 onFindLocation = onFindLocation,
 modifier = Modifier.fillMaxWidth(),
 searchFieldTag = "importedReviewLocationPickerSearchField",
 findButtonTag = "importedReviewLocationPickerFindButton"
 )
 locationSearchFeedback?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
 }
 CaptureGpsMiniMap(
 latitude = latitude,
 longitude = longitude,
 accuracyMeters = accuracyMeters,
 manualLatitude = manualGps?.latitude,
 manualLongitude = manualGps?.longitude,
 fallbackCenterLatitude = fallbackCenter.first,
 fallbackCenterLongitude = fallbackCenter.second,
 zonePolygons = zonePolygons,
 onManualLocationSelected = onManualLocationSelected,
 onUndoManualLocation = onUndoManualLocation,
 compactControls = false,
 modifier = Modifier
 .fillMaxWidth()
 .weight(1f)
 .testTag("importedReviewLocationPickerMap")
 )
 }
 }
 }
}

private fun importedReviewMapFallbackCenter(zonePolygons: List<Pair<ZoneEntity, List<ZonePoint>>>): Pair<Double, Double> {
 val firstZonePoints = zonePolygons.asSequence()
 .map { it.second }
 .firstOrNull { it.isNotEmpty() }
 return if (firstZonePoints == null) {
 50.0 to 4.0
 } else {
 firstZonePoints.map { it.latitude }.average() to firstZonePoints.map { it.longitude }.average()
 }
}

private fun formatImportReviewCoordinate(coordinate: Double): String = String.format(Locale.US, "%.6f", coordinate)

@Composable
private fun CropEditorViewport(
 sourceUri: String,
 initialCrop: NormalizedCropRect?,
 initialRotationQuarterTurns: Int,
 quarterTurns: Int,
 aspectOption: CropAspectOption?,
 onCropChanged: (NormalizedCropRect) -> Unit,
 modifier: Modifier = Modifier
) {
 val context = LocalContext.current
 val density = LocalDensity.current
 val sourceModel = remember(sourceUri) {
 ImageStorageService.resolveSharableUri(context, sourceUri) ?: sourceUri
 }
 val previewModel by produceState<Any>(initialValue = sourceModel, sourceUri, quarterTurns) {
 value = if (quarterTurns == 0) {
 sourceModel
 } else {
 runCatching {
 ImageCropService.renderTransformedImage(
 context = context,
 sourceUri = sourceUri,
 crop = ImageCropPolicy.normalized(0f, 0f, 1f, 1f),
 quarterTurns = quarterTurns,
 applyCrop = false
 )
 }.getOrElse { sourceModel }
 }
 }
 val imageSize by produceState(initialValue = Size.Zero, sourceUri, quarterTurns) {
 value = loadImageSize(context, sourceUri, quarterTurns)
 }
 var viewSize by remember(sourceUri) { mutableStateOf(Size.Zero) }

 // FIX 2: Add viewSize to the remember key so viewportState resets whenever the
 // view is measured for the first time or changes size, keeping the crop overlay
 // and image transform in sync.
 var viewportState by remember(sourceUri, quarterTurns, aspectOption?.key, viewSize) { mutableStateOf<CropViewportState?>(null) }

 val cropArea = remember(viewSize, aspectOption) { centeredCropArea(viewSize, aspectOption) }
 val fittedImageRect = remember(viewSize, imageSize) { fitRectInViewport(viewSize, imageSize) }

 LaunchedEffect(imageSize, viewSize, cropArea, aspectOption?.key, initialCrop, initialRotationQuarterTurns, quarterTurns) {
 if (!isFinitePositiveSize(imageSize) || !isFinitePositiveSize(viewSize)) return@LaunchedEffect
 if (aspectOption == null || cropArea == null) {
 // No aspect preset selected. Show the full image for panning/zooming, but
 // seed onCropChanged from initialCrop so that opening + applying without
 // choosing a preset does not silently discard an existing crop.
 viewportState = cropViewportStateForFullView(fittedImageRect)
 val preservedCrop = initialCrop
 ?.takeIf { initialRotationQuarterTurns == quarterTurns }
 ?: ImageCropPolicy.normalized(0f, 0f, 1f, 1f)
 onCropChanged(preservedCrop)
 } else {
 val seedCrop = initialCrop
 ?.takeUnless { ImageCropPolicy.isIdentity(it) }
 ?.takeIf { initialRotationQuarterTurns == quarterTurns }
 val resetState = cropViewportStateForCropArea(
 cropArea = cropArea,
 fittedImageRect = fittedImageRect,
 initialCrop = seedCrop
 )
 viewportState = resetState
 onCropChanged(cropStateToNormalizedCrop(resetState, cropArea, fittedImageRect))
 }
 }

 Box(
 modifier = modifier
 .clip(RoundedCornerShape(16.dp))
 .background(Color.Black)
 .pointerInput(imageSize, cropArea, aspectOption?.key, fittedImageRect) {
 detectTransformGestures { centroid, pan, zoom, _ ->
 val activeCropArea = cropArea ?: return@detectTransformGestures
 if (aspectOption == null || !isFinitePositiveSize(fittedImageRect.size)) return@detectTransformGestures
 val current = viewportState ?: return@detectTransformGestures
 val updated = transformCropViewport(
 state = current,
 cropArea = activeCropArea,
 fittedImageRect = fittedImageRect,
 centroid = centroid,
 pan = pan,
 zoomChange = zoom
 )
 viewportState = updated
 onCropChanged(cropStateToNormalizedCrop(updated, activeCropArea, fittedImageRect))
 }
 }
 ) {
 Box(
 modifier = Modifier
 .fillMaxSize()
 .onSizeChanged { viewSize = Size(it.width.toFloat(), it.height.toFloat()) }
 ) {
 val state = viewportState
 if (isFinitePositiveSize(fittedImageRect.size)) {
 val effectiveState = state ?: cropViewportStateForFullView(fittedImageRect)

 // FIX 1: Instead of fillMaxSize + ContentScale.Fit (which makes Coil
 // internally fit the image to the full composable bounds, ignoring
 // fittedImageRect's centering offset), we size the AsyncImage explicitly
 // to fittedImageRect's pixel dimensions converted to dp. This means the
 // image's (0,0) origin matches fittedImageRect's top-left in the layout,
 // so the graphicsLayer translation from effectiveState.offset is applied
 // in the correct coordinate space and the image renders centred correctly.
 val fittedWidthDp = with(density) { fittedImageRect.width.toDp() }
 val fittedHeightDp = with(density) { fittedImageRect.height.toDp() }

 AsyncImage(
 model = previewModel,
 contentDescription = stringResource(R.string.cd_crop_preview),
 modifier = Modifier
 .size(width = fittedWidthDp, height = fittedHeightDp)
 .graphicsLayer {
 transformOrigin = TransformOrigin(0f, 0f)
 clip = true
 scaleX = effectiveState.scale
 scaleY = effectiveState.scale
 translationX = effectiveState.offset.x
 translationY = effectiveState.offset.y
 },
 alignment = Alignment.TopStart,
 // Image is already sized to fit; FillBounds fills the explicit size
 // without any additional internal scaling or centering offset.
 contentScale = ContentScale.FillBounds
 )
 }
 }

 if (cropArea != null) {
 Canvas(modifier = Modifier.fillMaxSize()) {
 val overlayColor = Color.Black.copy(alpha = 0.55f)
 drawRect(
 color = overlayColor,
 topLeft = Offset.Zero,
 size = Size(size.width, cropArea.top)
 )
 drawRect(
 color = overlayColor,
 topLeft = Offset(0f, cropArea.top),
 size = Size(cropArea.left, cropArea.height)
 )
 drawRect(
 color = overlayColor,
 topLeft = Offset(cropArea.right, cropArea.top),
 size = Size(size.width - cropArea.right, cropArea.height)
 )
 drawRect(
 color = overlayColor,
 topLeft = Offset(0f, cropArea.bottom),
 size = Size(size.width, size.height - cropArea.bottom)
 )
 drawRect(
 color = Color.White,
 topLeft = cropArea.topLeft,
 size = cropArea.size,
 style = Stroke(width = 2.dp.toPx())
 )
 }
 }
 }
}

@Composable
internal fun ManualLocationUndoButton(
 onClick: () -> Unit,
 compact: Boolean = true,
 modifier: Modifier = Modifier
) {
 val size = if (compact) 32.dp else 48.dp
 val shape = RoundedCornerShape(if (compact) 8.dp else 12.dp)
 androidx.compose.material3.Surface(
 onClick = onClick,
 modifier = modifier.size(size),
 shape = shape,
 color = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
 tonalElevation = 2.dp,
 shadowElevation = 2.dp
 ) {
 Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
 Icon(
 Icons.AutoMirrored.Filled.Undo,
 contentDescription = stringResource(R.string.action_undo_selection)
 )
 }
 }
}

private suspend fun loadImageSize(context: Context, sourceUri: String, quarterTurns: Int): Size = withContext(Dispatchers.IO) {
 runCatching {
 val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
 ImageStorageService.openInputStream(context, sourceUri)?.use { input ->
 BitmapFactory.decodeStream(input, null, options)
 }
 // Raw pixel dimensions from the file header — these do NOT reflect the EXIF
 // orientation tag. For a portrait-mode photo the sensor image is stored
 // landscape (wider than tall) with an EXIF tag of 90° or 270°. We must
 // read that tag and swap the dimensions so that all downstream geometry
 // (fitRectInViewport, cropMinimumScale, centeredCropArea, …) works in the
 // correctly-oriented coordinate space.
 val raw = Size(options.outWidth.toFloat(), options.outHeight.toFloat())
 val exifQuarterTurns = ImageStorageService.openInputStream(context, sourceUri)?.use { input ->
 exifOrientationToQuarterTurns(ExifInterface(input).getAttributeInt(
 ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
 ))
 } ?: 0
 // Apply EXIF rotation first, then the user's manual rotation.
 projectIntrinsicSizeForRotation(raw, exifQuarterTurns + quarterTurns)
 }.getOrElse { Size.Zero }
}

/**
 * Converts an [ExifInterface] ORIENTATION_* constant to the number of
 * clockwise 90° turns needed to display the image upright.
 * Mirror/flip variants are treated as their nearest pure-rotation equivalent
 * because the crop editor does not support mirroring.
 */
private fun exifOrientationToQuarterTurns(exifOrientation: Int): Int = when (exifOrientation) {
 ExifInterface.ORIENTATION_ROTATE_90,
 ExifInterface.ORIENTATION_TRANSPOSE -> 1
 ExifInterface.ORIENTATION_ROTATE_180,
 ExifInterface.ORIENTATION_FLIP_VERTICAL -> 2
 ExifInterface.ORIENTATION_ROTATE_270,
 ExifInterface.ORIENTATION_TRANSVERSE -> 3
 else -> 0 // NORMAL, FLIP_HORIZONTAL, UNDEFINED
}

internal fun centeredCropArea(viewSize: Size, aspectOption: CropAspectOption?): Rect? {
 if (aspectOption == null || !isFinitePositiveSize(viewSize)) return null
 val paddingFraction = 0.9f
 val viewAspect = viewSize.width / viewSize.height
 val cropAspect = aspectOption.aspectRatio
 val targetWidth: Float
 val targetHeight: Float
 if (cropAspect > viewAspect) {
 targetWidth = viewSize.width * paddingFraction
 targetHeight = targetWidth / cropAspect
 } else {
 targetHeight = viewSize.height * paddingFraction
 targetWidth = targetHeight * cropAspect
 }
 val left = (viewSize.width - targetWidth) / 2f
 val top = (viewSize.height - targetHeight) / 2f
 return Rect(left, top, left + targetWidth, top + targetHeight)
}

internal fun cropViewportStateForFullView(fittedImageRect: Rect): CropViewportState {
 return CropViewportState(scale = 1f, offset = fittedImageRect.topLeft)
}

internal fun cropViewportStateForCropArea(
 cropArea: Rect,
 fittedImageRect: Rect,
 initialCrop: NormalizedCropRect? = null
): CropViewportState {
 val minimumScale = cropMinimumScale(cropArea, fittedImageRect)
 val unclamped = if (initialCrop != null && !ImageCropPolicy.isIdentity(initialCrop)) {
 val scale = max(
 minimumScale,
 max(
 cropArea.width / (initialCrop.width * fittedImageRect.width),
 cropArea.height / (initialCrop.height * fittedImageRect.height)
 )
 )
 CropViewportState(
 scale = scale,
 offset = Offset(
 x = cropArea.left - (initialCrop.left * fittedImageRect.width * scale),
 y = cropArea.top - (initialCrop.top * fittedImageRect.height * scale)
 )
 )
 } else {
 CropViewportState(
 scale = minimumScale,
 offset = Offset(
 x = cropArea.center.x - (fittedImageRect.width * minimumScale / 2f),
 y = cropArea.center.y - (fittedImageRect.height * minimumScale / 2f)
 )
 )
 }
 return clampCropViewport(unclamped, cropArea, fittedImageRect)
}

internal fun cropMinimumScale(cropArea: Rect, fittedImageRect: Rect): Float {
 return max(cropArea.width / fittedImageRect.width, cropArea.height / fittedImageRect.height)
}

internal fun clampCropViewport(state: CropViewportState, cropArea: Rect, fittedImageRect: Rect): CropViewportState {
 val minScale = cropMinimumScale(cropArea, fittedImageRect)
 val clampedScale = max(state.scale, minScale)
 val scaledWidth = fittedImageRect.width * clampedScale
 val scaledHeight = fittedImageRect.height * clampedScale
 val minOffsetX = cropArea.right - scaledWidth
 val maxOffsetX = cropArea.left
 val minOffsetY = cropArea.bottom - scaledHeight
 val maxOffsetY = cropArea.top
 return CropViewportState(
 scale = clampedScale,
 offset = Offset(
 x = clampToNonEmptyRange(state.offset.x, minOffsetX, maxOffsetX),
 y = clampToNonEmptyRange(state.offset.y, minOffsetY, maxOffsetY)
 )
 )
}

private fun clampToNonEmptyRange(value: Float, minimum: Float, maximum: Float): Float {
 if (minimum <= maximum) return value.coerceIn(minimum, maximum)
 return (minimum + maximum) / 2f
}

internal fun transformCropViewport(
 state: CropViewportState,
 cropArea: Rect,
 fittedImageRect: Rect,
 centroid: Offset,
 pan: Offset,
 zoomChange: Float
): CropViewportState {
 val minScale = cropMinimumScale(cropArea, fittedImageRect)
 val rawScale = max(state.scale * zoomChange, minScale)
 val contentPoint = (centroid - state.offset) / state.scale
 val zoomAnchoredOffset = centroid - (contentPoint * rawScale)
 val pannedOffset = zoomAnchoredOffset + pan
 return clampCropViewport(CropViewportState(scale = rawScale, offset = pannedOffset), cropArea, fittedImageRect)
}

internal fun cropStateToNormalizedCrop(state: CropViewportState, cropArea: Rect, fittedImageRect: Rect): NormalizedCropRect {
 val left = ((cropArea.left - state.offset.x) / (fittedImageRect.width * state.scale)).coerceIn(0f, 1f)
 val top = ((cropArea.top - state.offset.y) / (fittedImageRect.height * state.scale)).coerceIn(0f, 1f)
 val right = ((cropArea.right - state.offset.x) / (fittedImageRect.width * state.scale)).coerceIn(0f, 1f)
 val bottom = ((cropArea.bottom - state.offset.y) / (fittedImageRect.height * state.scale)).coerceIn(0f, 1f)
 return ImageCropPolicy.normalized(left = left, top = top, width = right - left, height = bottom - top)
}

internal fun renderTranslationForViewport(state: CropViewportState?, fittedImageRect: Rect): Offset {
 return if (state == null) Offset.Zero else state.offset - fittedImageRect.topLeft
}

internal fun canFitRectInViewport(viewport: Size, intrinsic: Size): Boolean {
 return isFinitePositiveSize(viewport) && isFinitePositiveSize(intrinsic)
}

internal fun fitRectInViewport(viewport: Size, intrinsic: Size): Rect {
 if (!canFitRectInViewport(viewport, intrinsic)) {
 return Rect(Offset.Zero, safeRectSize(viewport))
 }

 val imageAspect = intrinsic.width / intrinsic.height
 val boxAspect = viewport.width / viewport.height
 return if (imageAspect > boxAspect) {
 val fittedHeight = viewport.width / imageAspect
 val top = (viewport.height - fittedHeight) / 2f
 Rect(left = 0f, top = top, right = viewport.width, bottom = top + fittedHeight)
 } else {
 val fittedWidth = viewport.height * imageAspect
 val left = (viewport.width - fittedWidth) / 2f
 Rect(left = left, top = 0f, right = left + fittedWidth, bottom = viewport.height)
 }
}

private fun safeRectSize(viewport: Size): Size {
 return if (isFinitePositiveSize(viewport)) viewport else Size.Zero
}

private fun isFinitePositiveSize(size: Size): Boolean {
 if (!size.isSpecified) return false
 return size.width.isFinite() && size.height.isFinite() && size.width > 0f && size.height > 0f
}

internal fun projectIntrinsicSizeForRotation(intrinsic: Size, quarterTurns: Int): Size {
 if (!isFinitePositiveSize(intrinsic)) return Size.Unspecified
 val normalizedTurns = quarterTurns.mod(4)
 return if (normalizedTurns % 2 == 0) intrinsic else Size(intrinsic.height, intrinsic.width)
}

internal fun safeViewportFromConstraints(constraints: Constraints): Size {
 val width = safeViewportDimension(constraints.maxWidth, constraints.minWidth)
 val height = safeViewportDimension(constraints.maxHeight, constraints.minHeight)
 return Size(width.toFloat(), height.toFloat())
}

private const val CropEditorLandscapeSpacingDp = 12f
private const val CropEditorLandscapeMinMapWidthDp = 220f
private const val CropEditorLandscapeMinEditorWidthDp = 280f
private const val CropEditorLandscapeMinWidthBudgetDp =
 CropEditorLandscapeMinMapWidthDp + CropEditorLandscapeSpacingDp + CropEditorLandscapeMinEditorWidthDp

internal fun shouldUseLandscapeCropEditorLayout(viewport: Size, showMap: Boolean): Boolean {
 if (!showMap || !isFinitePositiveSize(viewport)) return false
 return viewport.width > viewport.height && viewport.width >= CropEditorLandscapeMinWidthBudgetDp
}

private fun safeViewportDimension(max: Int, min: Int): Int {
 val candidate = when {
 max == Constraints.Infinity || max <= 0 -> min
 else -> max
 }
 return candidate.coerceAtLeast(0)
}

internal fun normalizedToRect(crop: NormalizedCropRect, bounds: Rect): Rect {
 if (bounds.width <= 0f || bounds.height <= 0f) return bounds

 val safeCrop = ImageCropPolicy.normalized(crop.left, crop.top, crop.width, crop.height)
 val left = bounds.left + (safeCrop.left * bounds.width)
 val top = bounds.top + (safeCrop.top * bounds.height)
 val right = left + (safeCrop.width * bounds.width)
 val bottom = top + (safeCrop.height * bounds.height)
 return Rect(left, top, right, bottom)
}

private suspend fun geocodeCropEditorLocationQuery(context: Context, query: String): GeoPoint? = withContext(Dispatchers.IO) {
    val tokens = query.split(',', ' ').map { it.trim() }.filter { it.isNotBlank() }
    if (tokens.size >= 2) {
        val lat = tokens[0].toDoubleOrNull()
        val lon = tokens[1].toDoubleOrNull()
        if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
            return@withContext GeoPoint(lat, lon)
        }
    }
    val geocoder = Geocoder(context, Locale.getDefault())
    runCatching {
        geocoder.getFromLocationName(query, 1)?.firstOrNull()?.let { GeoPoint(it.latitude, it.longitude) }
    }.getOrNull()
}
