package be.wolf.metalfinds

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import be.wolf.metalfinds.data.FindDateFilterPolicy
import be.wolf.metalfinds.data.PickerOption
import be.wolf.metalfinds.data.PickerOptionSortPolicy
import be.wolf.metalfinds.data.PickerSortMode
import be.wolf.metalfinds.data.TagPickerPolicy

/**
 * Shared building blocks for the "Filter finds" and "Filter zones" sheets.
 *
 * Conventions that hold across this file:
 *  - Values are chosen from what already exists in the collection. There is no free-text entry:
 *    typing CSV into a single-line field was error prone and hid what was actually selected.
 *  - Nothing is committed until Apply. Cancel restores the state the sheet opened with, and
 *    "Clear all" only empties the in-sheet draft.
 *  - The body scrolls; the header and the action bar stay pinned.
 */

@Composable
internal fun filterRowContainerColor() = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)

@Composable
internal fun filterRowShape() = RoundedCornerShape(16.dp)

/** Section heading inside a filter sheet or picker. */
@Composable
internal fun FilterSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

/** Tinted rounded square holding a row's leading icon. */
@Composable
internal fun FilterRowIcon(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** Removable chip for one selected filter value. The whole chip is the remove target. */
@Composable
private fun FilterValueChip(label: String, onRemove: () -> Unit) {
    Surface(
        onClick = onRemove,
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.primary,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 32.dp)
                .padding(start = 12.dp, end = 8.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.action_remove_tag),
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(16.dp)
            )
        }
    }
}

/** Non-interactive "+N more" pill closing an overflowing chip row. */
@Composable
private fun MoreChip(count: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        contentColor = MaterialTheme.colorScheme.primary
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 32.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.filter_chip_more, count),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/**
 * Lays chips out on a single line, dropping the overflow behind a "+N more" pill so a large
 * selection can't grow the row to many lines. The pill count reflects exactly how many chips were
 * hidden for the measured width, so it stays correct across screen sizes and font scales.
 */
@Composable
private fun OverflowChipRow(
    values: List<String>,
    onRemoveValue: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacingPx = with(LocalDensity.current) { 6.dp.roundToPx() }
    SubcomposeLayout(modifier = modifier) { constraints ->
        val maxWidth = constraints.maxWidth
        val chipConstraints = Constraints(maxWidth = maxWidth)
        val chips = subcompose("chips") {
            values.forEach { value -> FilterValueChip(label = value, onRemove = { onRemoveValue(value) }) }
        }.map { it.measure(chipConstraints) }

        fun rowWidth(chipCount: Int, trailing: Int): Int {
            var width = 0
            for (i in 0 until chipCount) {
                if (i > 0) width += spacingPx
                width += chips[i].width
            }
            if (trailing > 0) {
                if (chipCount > 0) width += spacingPx
                width += trailing
            }
            return width
        }

        // Greedily fit chips with no pill first.
        var fit = 0
        while (fit < chips.size && rowWidth(fit + 1, 0) <= maxWidth) fit++

        var pill: Placeable? = null
        if (fit < chips.size) {
            // Reserve room for the pill, dropping trailing chips until both fit. The pill widens as
            // the hidden count grows, so it is re-measured for each candidate count.
            var count = fit
            while (true) {
                val remaining = chips.size - count
                val measured = subcompose("more-$count") { MoreChip(remaining) }
                    .first().measure(chipConstraints)
                if (count == 0 || rowWidth(count, measured.width) <= maxWidth) {
                    pill = measured
                    fit = count
                    break
                }
                count--
            }
        }

        val placedChips = chips.take(fit)
        val rowHeight = (placedChips + listOfNotNull(pill)).maxOfOrNull { it.height } ?: 0
        layout(maxWidth, rowHeight) {
            var x = 0
            placedChips.forEach { placeable ->
                placeable.placeRelative(x, (rowHeight - placeable.height) / 2)
                x += placeable.width + spacingPx
            }
            pill?.let { it.placeRelative(x, (rowHeight - it.height) / 2) }
        }
    }
}

/**
 * A filter row that opens a value picker. Shows the selected values inline as removable chips, or a
 * placeholder when nothing is selected.
 */
@Composable
internal fun FilterPickerRow(
    icon: ImageVector,
    title: String,
    placeholder: String,
    values: List<String>,
    onRemoveValue: (String) -> Unit,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = filterRowShape(),
        color = filterRowContainerColor()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterRowIcon(icon)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (values.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    // Collapsed preview: one row of chips plus a "+N more" pill. Tapping anywhere on
                    // the row (including the pill) opens the picker to see or edit the full set.
                    OverflowChipRow(
                        values = values,
                        onRemoveValue = onRemoveValue,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Row that opens the date-range sub-dialog, showing the active range on the trailing edge. */
@Composable
internal fun FilterDateRow(
    title: String,
    valueLabel: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = filterRowShape(),
        color = filterRowContainerColor()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

/** Row with an explanatory subtitle and a trailing switch. */
@Composable
internal fun FilterSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier.fillMaxWidth(),
        shape = filterRowShape(),
        color = filterRowContainerColor()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterRowIcon(icon)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

/** Three-way status segmented control. Each segment toggles independently. */
@Composable
internal fun FilterStatusSegments(
    includeDraft: Boolean,
    includeReady: Boolean,
    includeExported: Boolean,
    draftIcon: ImageVector,
    readyIcon: ImageVector,
    exportedIcon: ImageVector,
    onDraftChange: (Boolean) -> Unit,
    onReadyChange: (Boolean) -> Unit,
    onExportedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = filterRowShape(),
        color = filterRowContainerColor()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(4.dp)
        ) {
            StatusSegment(
                label = stringResource(R.string.filter_status_draft),
                icon = draftIcon,
                selected = includeDraft,
                onToggle = { onDraftChange(!includeDraft) },
                modifier = Modifier.weight(1f)
            )
            SegmentDivider()
            StatusSegment(
                label = stringResource(R.string.filter_status_ready),
                icon = readyIcon,
                selected = includeReady,
                onToggle = { onReadyChange(!includeReady) },
                modifier = Modifier.weight(1f)
            )
            SegmentDivider()
            StatusSegment(
                label = stringResource(R.string.filter_status_exported),
                icon = exportedIcon,
                selected = includeExported,
                onToggle = { onExportedChange(!includeExported) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun StatusSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .selectable(selected = selected, onClick = onToggle)
            .background(
                color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}

/**
 * A full-screen page hosting the filter/picker/batch panels.
 *
 * It renders as an in-activity overlay at the activity root (via [LocalAppOverlayHost]) rather
 * than in any dialog window: full-screen dialog windows are geometrically unreliable on OEM skins
 * under targetSdk 35 edge-to-edge (their bottom edge landed under the navigation bar on One UI no
 * matter how insets were applied), and `ModalBottomSheet`'s drag-to-dismiss cannot be disabled in
 * material3 1.2.1. Inside the activity window the panel simply uses the entire screen with the
 * app's proven `WindowInsets.safeDrawing` padding — no window sizing, no fixed margins.
 *
 * [sheetContent] receives `requestClose`, which runs the supplied action (apply/cancel); it exists
 * so the callers keep one uniform close path. The back button dismisses via [onDismissRequest].
 */
@Composable
private fun FixedBottomSheet(
    onDismissRequest: () -> Unit,
    sheetContent: @Composable (requestClose: (() -> Unit) -> Unit) -> Unit
) {
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val currentContent by rememberUpdatedState(sheetContent)
    val panel: @Composable () -> Unit = remember {
        {
            BackHandler(enabled = true) { currentOnDismiss() }
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                    currentContent { action -> action() }
                }
            }
        }
    }

    val host = LocalAppOverlayHost.current
    if (host != null) {
        DisposableEffect(host) {
            val entry = AppOverlayEntry(panel)
            host.push(entry)
            onDispose { host.remove(entry) }
        }
    } else {
        // No host installed (previews / isolated tests): render in place.
        panel()
    }
}

@Composable
internal fun AppBottomSheet(
    title: String,
    subtitle: String,
    onCancel: () -> Unit,
    bottomBar: @Composable RowScope.(closeThen: (() -> Unit) -> Unit) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    FixedBottomSheet(onDismissRequest = onCancel) { requestClose ->
        // Full-screen page: the body takes whatever height the header and action bar leave over.
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 8.dp, end = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        // Reserve two lines so swapping the blurb for a live count does not shunt
                        // the whole body up and down as the user edits.
                        minLines = 2
                    )
                }
                Surface(
                    onClick = { requestClose(onCancel) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                bottomBar(requestClose)
            }
        }
    }
}

/**
 * Filter-sheet chrome.
 *
 * "Clear all" sits in the action bar next to Apply rather than in a dismiss slot. It used to occupy
 * the position where users expect Cancel, so the button that looked like "back out" wiped every
 * saved filter instead.
 */
@Composable
internal fun FilterSheet(
    title: String,
    subtitle: String,
    hasActiveFilters: Boolean,
    onApply: () -> Unit,
    onClear: () -> Unit,
    onCancel: () -> Unit,
    applyEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    AppBottomSheet(
        title = title,
        subtitle = subtitle,
        onCancel = onCancel,
        bottomBar = { closeThen ->
            OutlinedButton(
                onClick = onClear,
                enabled = hasActiveFilters,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
            ) {
                Text(stringResource(R.string.filter_clear_all), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = { closeThen(onApply) },
                enabled = applyEnabled,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = 52.dp)
            ) {
                Text(stringResource(R.string.action_apply_filters), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        content = content
    )
}

/**
 * Value picker backed by the data already present in the collection.
 *
 * The option list is a single sortable list rather than separate "popular" and "recent" columns:
 * the same value used to appear twice, and neither column could be scanned quickly. Sort mode and
 * direction are view state only — they never touch the caller's draft.
 *
 * Toggles are written straight into the caller's draft, so reverting them is the caller's job:
 * [onCancel] must restore whatever state it snapshotted when the picker opened. The picker cannot
 * do it itself, because a single toggle may touch more than one field (selecting an excluded tag
 * also strips it from the included tags).
 *
 * Set [allowCreate] where the caller may legitimately introduce a value that is not in the data yet
 * (batch "add tags", batch "set group"). Filters must leave it off: filtering on a value nothing
 * carries can only ever match nothing.
 */
@Composable
internal fun SelectionPickerDialog(
    title: String,
    selectedTitle: String,
    selectedValues: List<String>,
    popularValues: List<Pair<String, Int>>,
    recentValues: List<String>,
    singleSelect: Boolean,
    onToggleValue: (String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    allowCreate: Boolean = false
) {
    var query by remember { mutableStateOf("") }
    var sortMode by rememberSaveable { mutableStateOf(PickerSortMode.Popular) }
    var reversed by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val options = remember(popularValues, recentValues, sortMode, reversed) {
        PickerOptionSortPolicy.orderedOptions(popularValues, recentValues, sortMode, reversed)
    }
    val visibleOptions = remember(options, query) {
        PickerOptionSortPolicy.filterByQuery(options, query)
    }
    // Offer to create only when the typed value does not already exist, otherwise the same value
    // would be reachable from two rows.
    val createCandidate = remember(allowCreate, options, query) {
        if (!allowCreate) {
            null
        } else {
            TagPickerPolicy.sanitize(query)
                .takeIf { it.isNotBlank() && options.none { option -> option.value.equals(it, ignoreCase = true) } }
        }
    }

    // Jump back to the top whenever the ordering or the query changes, otherwise the list keeps a
    // scroll offset that pointed into a completely different set of rows.
    LaunchedEffect(sortMode, reversed, query) {
        listState.scrollToItem(0)
    }

    FixedBottomSheet(onDismissRequest = onCancel) { requestClose ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.filter_search_hint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = CircleShape,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (query.isNotBlank()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = stringResource(R.string.action_clear_field),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    null
                },
                colors = dialogOutlinedTextFieldColors()
            )

            Spacer(Modifier.height(12.dp))
            FilterSectionLabel(selectedTitle)
            Spacer(Modifier.height(6.dp))
            SelectedValuesArea(
                selectedValues = selectedValues,
                onRemove = onToggleValue
            )
            if (singleSelect) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.filter_picker_single_select_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(12.dp))
            PickerSortBar(
                sortMode = sortMode,
                reversed = reversed,
                onSortModeChange = { sortMode = it },
                onToggleReversed = { reversed = !reversed }
            )
            Spacer(Modifier.height(10.dp))

            if (visibleOptions.isEmpty() && createCandidate == null) {
                Box(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.filter_picker_no_matches),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                // The create row occupies index 0, so the scroll indicator's labels shift with it.
                val createRowCount = if (createCandidate == null) 0 else 1
                Box(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        // Keep the rows clear of the scroll indicator's track on the right edge.
                        contentPadding = PaddingValues(end = 24.dp)
                    ) {
                        if (createCandidate != null) {
                            item(key = "__create__") {
                                PickerCreateRow(
                                    value = createCandidate,
                                    onClick = {
                                        onToggleValue(createCandidate)
                                        query = ""
                                    }
                                )
                            }
                        }
                        items(visibleOptions, key = { it.value.lowercase() }) { option ->
                            PickerOptionRow(
                                option = option,
                                selected = selectedValues.any { it.equals(option.value, ignoreCase = true) },
                                onClick = { onToggleValue(option.value) }
                            )
                        }
                    }
                    ListScrollIndicatorOverlay(
                        listState = listState,
                        itemCount = visibleOptions.size + createRowCount,
                        sectionLabelForIndex = { index ->
                            visibleOptions.getOrNull(index - createRowCount)?.value
                        },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { requestClose(onCancel) },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                ) { Text(stringResource(R.string.action_cancel)) }
                Button(
                    onClick = { requestClose(onConfirm) },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 52.dp)
                ) { Text(stringResource(R.string.action_done)) }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** Selected values as removable chips, or a dashed empty placeholder. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedValuesArea(
    selectedValues: List<String>,
    onRemove: (String) -> Unit
) {
    if (selectedValues.isEmpty()) {
        val outlineColor = MaterialTheme.colorScheme.outline
        val cornerRadiusPx = with(LocalDensity.current) { 16.dp.toPx() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .drawBehind {
                    // Inset by half the stroke: a centred stroke on the exact bounds would clip its
                    // outer half against the edge of the layout.
                    val strokeWidth = 2f
                    drawRoundRect(
                        color = outlineColor,
                        topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                        size = Size(size.width - strokeWidth, size.height - strokeWidth),
                        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                        style = Stroke(
                            width = strokeWidth,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.filter_selected_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        // Cap the selected-chip area at ~two rows and let it scroll. It sits above the (fixed)
        // option list, so without a cap a large selection grows until it pushes the list and the
        // action buttons off-screen, leaving no way to pick anything else.
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 76.dp)
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            selectedValues.forEach { value ->
                FilterValueChip(label = value, onRemove = { onRemove(value) })
            }
        }
    }
}

/** Sort-mode segments plus a direction toggle. */
@Composable
private fun PickerSortBar(
    sortMode: PickerSortMode,
    reversed: Boolean,
    onSortModeChange: (PickerSortMode) -> Unit,
    onToggleReversed: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            color = filterRowContainerColor()
        ) {
            Row(modifier = Modifier.padding(3.dp)) {
                SortSegment(
                    label = stringResource(R.string.picker_sort_popular),
                    selected = sortMode == PickerSortMode.Popular,
                    onClick = { onSortModeChange(PickerSortMode.Popular) },
                    modifier = Modifier.weight(1f)
                )
                SortSegment(
                    label = stringResource(R.string.picker_sort_recent),
                    selected = sortMode == PickerSortMode.Recent,
                    onClick = { onSortModeChange(PickerSortMode.Recent) },
                    modifier = Modifier.weight(1f)
                )
                SortSegment(
                    label = stringResource(R.string.picker_sort_alphabetical),
                    selected = sortMode == PickerSortMode.Alphabetical,
                    onClick = { onSortModeChange(PickerSortMode.Alphabetical) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        OutlinedButton(
            onClick = onToggleReversed,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            colors = dialogSelectableButtonColors(reversed),
            border = dialogSelectableButtonBorder(reversed)
        ) {
            Icon(
                imageVector = Icons.Filled.SwapVert,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.picker_sort_reverse),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SortSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Row that adds a value the collection does not contain yet. */
@Composable
private fun PickerCreateRow(value: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
        contentColor = MaterialTheme.colorScheme.primary,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.picker_create_value, value),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

/** One full-width selectable option row, showing the value and how often it occurs. */
@Composable
private fun PickerOptionRow(
    option: PickerOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        } else {
            filterRowContainerColor()
        },
        contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (option.count > 0) "${option.value} (${option.count})" else option.value,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Date-range sub-dialog. Text entry is kept for precision but is now backed by a calendar picker,
 * validated, and reverted on Cancel — previously Cancel and Done both simply closed the dialog
 * while the edits had already been written into the draft.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateRangeFilterDialog(
    startDate: String,
    endDate: String,
    onRangeChange: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialStart = remember { startDate }
    val initialEnd = remember { endDate }
    var pickerTarget by remember { mutableStateOf<DateBound?>(null) }

    val startValid = FindDateFilterPolicy.isValidDateInput(startDate)
    val endValid = FindDateFilterPolicy.isValidDateInput(endDate)
    val ordered = FindDateFilterPolicy.isRangeOrdered(startDate, endDate)
    val canConfirm = startValid && endValid && ordered

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.filter_by_date)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateBoundField(
                    label = stringResource(R.string.label_start_date),
                    value = startDate,
                    isError = !startValid,
                    onValueChange = { onRangeChange(it, endDate) },
                    onOpenPicker = { pickerTarget = DateBound.Start }
                )
                DateBoundField(
                    label = stringResource(R.string.label_end_date),
                    value = endDate,
                    isError = !endValid,
                    onValueChange = { onRangeChange(startDate, it) },
                    onOpenPicker = { pickerTarget = DateBound.End }
                )
                if (!ordered && startValid && endValid) {
                    Text(
                        text = stringResource(R.string.filter_date_range_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                FilterSectionLabel(stringResource(R.string.filter_date_quick_ranges))
                FlowRowQuickRanges(onRangeChange = onRangeChange)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, enabled = canConfirm) { Text(stringResource(R.string.action_done)) }
        },
        dismissButton = {
            TextButton(onClick = {
                onRangeChange(initialStart, initialEnd)
                onDismiss()
            }) { Text(stringResource(R.string.action_cancel)) }
        }
    )

    pickerTarget?.let { target ->
        val current = if (target == DateBound.Start) startDate else endDate
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = FindDateFilterPolicy.isoDateToUtcMillis(current)
        )
        DatePickerDialog(
            onDismissRequest = { pickerTarget = null },
            confirmButton = {
                Button(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = FindDateFilterPolicy.utcMillisToIsoDate(millis)
                            if (target == DateBound.Start) onRangeChange(picked, endDate) else onRangeChange(startDate, picked)
                        }
                        pickerTarget = null
                    },
                    enabled = pickerState.selectedDateMillis != null
                ) { Text(stringResource(R.string.action_done)) }
            },
            dismissButton = {
                TextButton(onClick = { pickerTarget = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private enum class DateBound { Start, End }

@Composable
private fun DateBoundField(
    label: String,
    value: String,
    isError: Boolean,
    onValueChange: (String) -> Unit,
    onOpenPicker: () -> Unit
) {
    Column {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = isError,
            placeholder = { Text("YYYY-MM-DD") },
            trailingIcon = {
                IconButton(onClick = onOpenPicker) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = stringResource(R.string.action_open_date_picker)
                    )
                }
            },
            colors = dialogOutlinedTextFieldColors()
        )
        if (isError) {
            Text(
                text = stringResource(R.string.filter_date_invalid),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 16.dp, top = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowQuickRanges(onRangeChange: (String, String) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OutlinedButton(
            onClick = {
                val (start, end) = FindDateFilterPolicy.todayRange()
                onRangeChange(start, end)
            },
            colors = dialogPrimaryActionButtonColors()
        ) { Text(stringResource(R.string.action_today)) }
        OutlinedButton(
            onClick = {
                val (start, end) = FindDateFilterPolicy.lastDaysRange(7)
                onRangeChange(start, end)
            },
            colors = dialogPrimaryActionButtonColors()
        ) { Text(stringResource(R.string.action_last_7_days)) }
        OutlinedButton(
            onClick = {
                val (start, end) = FindDateFilterPolicy.thisMonthRange()
                onRangeChange(start, end)
            },
            colors = dialogPrimaryActionButtonColors()
        ) { Text(stringResource(R.string.action_this_month)) }
        OutlinedButton(
            onClick = { onRangeChange("", "") },
            colors = dialogPrimaryActionButtonColors()
        ) { Text(stringResource(R.string.action_clear_dates)) }
    }
}

/** Trailing label for the date row: the active bounds, or "Any date" when unbounded. */
@Composable
internal fun dateRangeButtonLabel(startDate: String, endDate: String): String = when {
    startDate.isNotBlank() && endDate.isNotBlank() ->
        if (startDate == endDate) startDate else stringResource(R.string.filter_date_range_between, startDate, endDate)
    startDate.isNotBlank() -> stringResource(R.string.filter_date_range_from, startDate)
    endDate.isNotBlank() -> stringResource(R.string.filter_date_range_until, endDate)
    else -> stringResource(R.string.filter_date_any)
}
