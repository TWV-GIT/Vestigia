package be.wolf.metalfinds.data

object FindZoneFilterLinkagePolicy {
    fun filteredZoneNames(
        zones: List<ZoneEntity>,
        tagFilter: String,
        excludeTagFilter: String,
        groupFilter: String,
        zoneNameFilter: String
    ): Set<String> {
        return zones.asSequence()
            .filter { zone ->
                ZoneFilterPolicy.matches(
                    tagsCsv = zone.tagsCsv,
                    groupName = zone.groupName,
                    tagFilter = tagFilter,
                    excludeTagFilter = excludeTagFilter,
                    groupFilter = groupFilter,
                    name = zone.name,
                    nameFilter = zoneNameFilter
                )
            }
            .map { it.name.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()
    }

    fun filteredFinds(
        finds: List<FindEntity>,
        filteredZoneNames: Set<String>,
        tagFilter: String,
        excludeTagFilter: String,
        groupFilter: String,
        zoneNameFilter: String,
        startDateFilter: String,
        endDateFilter: String,
        includeDraft: Boolean,
        includeReady: Boolean,
        includeExported: Boolean,
        limitToFilteredZones: Boolean
    ): List<FindEntity> {
        return finds.filter { find ->
            matchesFind(
                find = find,
                filteredZoneNames = filteredZoneNames,
                tagFilter = tagFilter,
                excludeTagFilter = excludeTagFilter,
                groupFilter = groupFilter,
                zoneNameFilter = zoneNameFilter,
                startDateFilter = startDateFilter,
                endDateFilter = endDateFilter,
                includeDraft = includeDraft,
                includeReady = includeReady,
                includeExported = includeExported,
                limitToFilteredZones = limitToFilteredZones
            )
        }
    }

    fun matchesFind(
        find: FindEntity,
        filteredZoneNames: Set<String>,
        tagFilter: String,
        excludeTagFilter: String,
        groupFilter: String,
        zoneNameFilter: String,
        startDateFilter: String,
        endDateFilter: String,
        includeDraft: Boolean,
        includeReady: Boolean,
        includeExported: Boolean,
        limitToFilteredZones: Boolean
    ): Boolean {
        val filterDateMillis = find.acquiredAt ?: find.foundAt
        return FindFilterPolicy.matches(
            tagsCsv = find.tagsCsv,
            groupName = find.groupName,
            status = find.status,
            zoneName = find.zoneName,
            tagFilter = tagFilter,
            excludeTagFilter = excludeTagFilter,
            groupFilter = groupFilter,
            zoneNameFilter = zoneNameFilter,
            includeDraft = includeDraft,
            includeReady = includeReady,
            includeExported = includeExported
        ) && FindDateFilterPolicy.matches(filterDateMillis, startDateFilter, endDateFilter) &&
            (!limitToFilteredZones || find.zoneName.trim().lowercase() in filteredZoneNames)
    }
}
