package be.wolf.metalfinds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import be.wolf.metalfinds.data.FindStatusPolicy

/**
 * Batch-update sheet, sharing the filter sheet's chrome and row language.
 *
 * Every control on the sheet is a staged draft; nothing touches the database until "Apply", which
 * commits all staged changes and closes the sheet in one step. Backing out without committing is
 * done with the header close button or the system back gesture (both routed to [onClose]).
 */
@Composable
internal fun BatchUpdateSheet(
    title: String,
    subtitle: String,
    applyEnabled: Boolean,
    onApply: () -> Unit,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    AppBottomSheet(
        title = title,
        subtitle = subtitle,
        onCancel = onClose,
        bottomBar = { _ ->
            Button(
                onClick = onApply,
                enabled = applyEnabled,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_apply))
            }
        },
        content = content
    )
}

/**
 * Single-select status segments. Tapping the selected segment clears it, which is how the caller
 * expresses "leave the status untouched" — previously there was no way back once a status was picked.
 */
@Composable
internal fun BatchStatusSegments(
    selectedStatus: String?,
    enabled: Boolean,
    draftIcon: ImageVector,
    readyIcon: ImageVector,
    exportedIcon: ImageVector,
    onStatusChange: (String?) -> Unit
) {
    val selected = selectedStatus?.trim()?.lowercase()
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
            BatchStatusSegment(
                label = stringResource(R.string.filter_status_draft),
                icon = draftIcon,
                selected = selected == FindStatusPolicy.DRAFT,
                enabled = enabled,
                onToggle = { onStatusChange(if (selected == FindStatusPolicy.DRAFT) null else FindStatusPolicy.DRAFT) },
                modifier = Modifier.weight(1f)
            )
            BatchSegmentDivider()
            BatchStatusSegment(
                label = stringResource(R.string.filter_status_ready),
                icon = readyIcon,
                selected = selected == FindStatusPolicy.READY,
                enabled = enabled,
                onToggle = { onStatusChange(if (selected == FindStatusPolicy.READY) null else FindStatusPolicy.READY) },
                modifier = Modifier.weight(1f)
            )
            BatchSegmentDivider()
            BatchStatusSegment(
                label = stringResource(R.string.filter_status_exported),
                icon = exportedIcon,
                selected = selected == FindStatusPolicy.EXPORTED,
                enabled = enabled,
                onToggle = { onStatusChange(if (selected == FindStatusPolicy.EXPORTED) null else FindStatusPolicy.EXPORTED) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BatchSegmentDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun BatchStatusSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = modifier
            .selectable(selected = selected, enabled = enabled, onClick = onToggle)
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}

/**
 * Batch actions that mutate group data or delete. Held apart from the editing rows so they cannot
 * be hit while scanning the sheet.
 *
 * "Clear group" is a staged toggle (armed here, committed on Apply like every other field), so it
 * shows a selected state and a reminder while armed. "Delete" stays an immediate confirmation flow.
 */
@Composable
internal fun BatchDangerActions(
    deleteLabel: String,
    enabled: Boolean,
    clearGroupArmed: Boolean,
    onToggleClearGroup: () -> Unit,
    onDelete: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterSectionLabel(stringResource(R.string.batch_danger_zone))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onToggleClearGroup,
                enabled = enabled,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (clearGroupArmed) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    } else {
                        Color.Transparent
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = if (clearGroupArmed) Icons.Filled.Check else Icons.Filled.LayersClear,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_clear_group),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onDelete,
                enabled = enabled,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = deleteLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (clearGroupArmed) {
            Text(
                text = stringResource(R.string.batch_clear_group_armed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
