package be.wolf.metalfinds

import androidx.compose.runtime.saveable.listSaver
import kotlinx.serialization.Serializable

@Serializable
internal data class FindTabFilterState(
    val tagFilter: String = "",
    val excludeTagFilter: String = "",
    val groupFilter: String = "",
    val zoneNameFilter: String = "",
    val limitToFilteredZones: Boolean = false,
    val startDateFilter: String = "",
    val endDateFilter: String = "",
    val includeDraftStatus: Boolean = true,
    val includeReadyStatus: Boolean = true,
    val includeExportedStatus: Boolean = true
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (tagFilter.isNotBlank()) count += 1
            if (excludeTagFilter.isNotBlank()) count += 1
            if (groupFilter.isNotBlank()) count += 1
            if (zoneNameFilter.isNotBlank()) count += 1
            if (limitToFilteredZones) count += 1
            if (startDateFilter.isNotBlank() || endDateFilter.isNotBlank()) count += 1
            if (!includeDraftStatus || !includeReadyStatus || !includeExportedStatus) count += 1
            return count
        }

    companion object {
        val Saver = listSaver<FindTabFilterState, Any>(
            save = {
                listOf(
                    it.tagFilter,
                    it.excludeTagFilter,
                    it.groupFilter,
                    it.zoneNameFilter,
                    it.limitToFilteredZones,
                    it.startDateFilter,
                    it.endDateFilter,
                    it.includeDraftStatus,
                    it.includeReadyStatus,
                    it.includeExportedStatus
                )
            },
            restore = { restored ->
                val hasExcludeTagFilter = restored.getOrNull(4) is Boolean || restored.size >= 10
                val groupIndex = if (hasExcludeTagFilter) 2 else 1
                val zoneNameIndex = if (hasExcludeTagFilter) 3 else 2
                val limitToFilteredZonesIndex = if (hasExcludeTagFilter) 4 else 3
                val startDateIndex = if (hasExcludeTagFilter) 5 else 4
                val endDateIndex = if (hasExcludeTagFilter) 6 else 5
                val includeDraftStatusIndex = if (hasExcludeTagFilter) 7 else 6
                val includeReadyStatusIndex = if (hasExcludeTagFilter) 8 else 7
                val includeExportedStatusIndex = if (hasExcludeTagFilter) 9 else 8

                FindTabFilterState(
                    tagFilter = restored.getOrNull(0) as? String ?: "",
                    excludeTagFilter = if (hasExcludeTagFilter) restored.getOrNull(1) as? String ?: "" else "",
                    groupFilter = restored.getOrNull(groupIndex) as? String ?: "",
                    zoneNameFilter = restored.getOrNull(zoneNameIndex) as? String ?: "",
                    limitToFilteredZones = restored.getOrNull(limitToFilteredZonesIndex) as? Boolean ?: false,
                    startDateFilter = restored.getOrNull(startDateIndex) as? String ?: "",
                    endDateFilter = restored.getOrNull(endDateIndex) as? String ?: "",
                    includeDraftStatus = restored.getOrNull(includeDraftStatusIndex) as? Boolean ?: true,
                    includeReadyStatus = restored.getOrNull(includeReadyStatusIndex) as? Boolean ?: true,
                    includeExportedStatus = restored.getOrNull(includeExportedStatusIndex) as? Boolean ?: true
                )
            }
        )
    }
}

@Serializable
internal data class ZoneTabFilterState(
    val tagFilter: String = "",
    val excludeTagFilter: String = "",
    val groupFilter: String = "",
    val zoneNameFilter: String = ""
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (tagFilter.isNotBlank()) count += 1
            if (excludeTagFilter.isNotBlank()) count += 1
            if (groupFilter.isNotBlank()) count += 1
            if (zoneNameFilter.isNotBlank()) count += 1
            return count
        }

    companion object {
        val Saver = listSaver<ZoneTabFilterState, Any>(
            save = { listOf(it.tagFilter, it.excludeTagFilter, it.groupFilter, it.zoneNameFilter) },
            restore = { restored ->
                val hasExcludeTagFilter = restored.size >= 4

                ZoneTabFilterState(
                    tagFilter = restored.getOrNull(0) as? String ?: "",
                    excludeTagFilter = if (hasExcludeTagFilter) restored.getOrNull(1) as? String ?: "" else "",
                    groupFilter = restored.getOrNull(if (hasExcludeTagFilter) 2 else 1) as? String ?: "",
                    zoneNameFilter = restored.getOrNull(if (hasExcludeTagFilter) 3 else 2) as? String ?: ""
                )
            }
        )
    }
}
