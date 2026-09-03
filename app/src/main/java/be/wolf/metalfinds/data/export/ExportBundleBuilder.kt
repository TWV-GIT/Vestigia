package be.wolf.metalfinds.data.export

import be.wolf.metalfinds.data.FindEntity
import be.wolf.metalfinds.data.FindImageEntity
import be.wolf.metalfinds.data.FindStatusPolicy
import be.wolf.metalfinds.data.ZoneEntity

object ExportBundleBuilder {
    fun build(
        finds: List<FindEntity>,
        images: List<FindImageEntity>,
        zones: List<ZoneEntity>,
        includeAlreadyExported: Boolean
    ): ExportFindBundle {
        val warnings = mutableListOf<String>()
        val imageByFind = images.groupBy { it.findId }

        val exportFinds = finds.filter {
            val status = it.status.trim().lowercase()
            status == FindStatusPolicy.READY || (includeAlreadyExported && status == "exported")
        }.sortedWith(compareBy<FindEntity> { it.zoneName.lowercase() }.thenBy { it.foundAt }.thenBy { it.id })

        val zoneByName = zones.associateBy { it.name.trim().lowercase() }
        val zoneGroups = exportFinds.groupBy { it.zoneName.trim().lowercase() }

        val orderedZones = zoneGroups.keys
            .mapNotNull { key -> zoneByName[key]?.let { key to it } }
            .sortedWith(compareBy<Pair<String, ZoneEntity>> { it.second.name.lowercase() }.thenBy { it.second.id })

        val zoneBundles = orderedZones.map { (key, zone) ->
            val sortedFinds = zoneGroups[key].orEmpty().sortedWith(compareBy<FindEntity> { it.foundAt }.thenBy { it.id })
            ZoneExportBundle(
                zone = zone,
                finds = sortedFinds.mapIndexed { index, find ->
                    FindExportBundle(
                        pinNumber = index + 1,
                        find = find,
                        images = imageByFind[find.id].orEmpty().sortedBy { it.id }
                    )
                }
            )
        }

        val zoneNamesSet = zones.map { it.name.trim().lowercase() }.toSet()
        val unzoned = exportFinds.filter { it.zoneName.trim().lowercase() !in zoneNamesSet || it.zoneName.isBlank() || it.zoneName == "undefined" }
            .sortedWith(compareBy<FindEntity> { it.foundAt }.thenBy { it.id })
            .mapIndexed { index, find ->
                FindExportBundle(index + 1, find, imageByFind[find.id].orEmpty().sortedBy { it.id })
            }

        val allFinds = (zoneBundles.flatMap { it.finds } + unzoned).sortedBy { it.find.id }

        if (exportFinds.isEmpty()) {
            warnings += "No finds match current export filters"
        }

        return ExportFindBundle(
            zones = zoneBundles,
            unzonedFinds = unzoned,
            allFinds = allFinds,
            warnings = warnings
        )
    }
}
