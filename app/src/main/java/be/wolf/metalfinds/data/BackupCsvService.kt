package be.wolf.metalfinds.data

object BackupCsvService {
    private const val TYPE_FIND = "find"
    private const val TYPE_ZONE = "zone"

    val header: List<String> = listOf(
        "row_type",
        "id",
        "createdAt",
        "updatedAt",
        "photoUri",
        "latitude",
        "longitude",
        "gpsAccuracyMeters",
        "foundAt",
        "tagsCsv",
        "notes",
        "status",
        "zonePolygonDraft",
        "zonePolygonDraftJson",
        "groupName",
        "acquiredAt",
        "zoneName",
        "name",
        "description",
        "polygonDraft",
        "polygonJson",
        "previewImagePath"
    )

    data class ExportPayload(
        val csv: String,
        val findCount: Int,
        val zoneCount: Int
    )

    data class ImportStats(
        val findsImported: Int,
        val findsFailed: Int,
        val zonesImported: Int,
        val zonesFailed: Int
    )

    data class ImportPayload(
        val finds: List<FindEntity>,
        val zones: List<ZoneEntity>,
        val stats: ImportStats
    )

    fun exportAll(finds: List<FindEntity>, zones: List<ZoneEntity>): ExportPayload {
        val lines = mutableListOf(toCsvLine(header))

        finds.forEach { find ->
            lines += toCsvLine(
                listOf(
                    TYPE_FIND,
                    find.id,
                    find.createdAt.toString(),
                    find.updatedAt.toString(),
                    find.photoUri.orEmpty(),
                    find.latitude?.toString().orEmpty(),
                    find.longitude?.toString().orEmpty(),
                    find.gpsAccuracyMeters?.toString().orEmpty(),
                    find.foundAt.toString(),
                    find.tagsCsv,
                    find.notes,
                    find.status,
                    find.zonePolygonDraft.orEmpty(),
                    find.zonePolygonDraftJson.orEmpty(),
                    find.groupName,
                    find.acquiredAt?.toString().orEmpty(),
                    find.zoneName,
                    "",
                    "",
                    "",
                    "",
                    ""
                )
            )
        }

        zones.forEach { zone ->
            lines += toCsvLine(
                listOf(
                    TYPE_ZONE,
                    zone.id,
                    zone.createdAt.toString(),
                    zone.updatedAt.toString(),
                    "",
                    "",
                    "",
                    "",
                    "",
                    zone.tagsCsv,
                    "",
                    "",
                    "",
                    "",
                    zone.groupName,
                    "",
                    "",
                    zone.name,
                    zone.description,
                    zone.polygonDraft,
                    zone.polygonJson,
                    zone.previewImagePath.orEmpty()
                )
            )
        }

        return ExportPayload(
            csv = lines.joinToString(separator = "\n", postfix = "\n"),
            findCount = finds.size,
            zoneCount = zones.size
        )
    }

    fun parse(csvText: String): ImportPayload {
        val rows = parseCsvRows(csvText)
        if (rows.isEmpty()) {
            return ImportPayload(emptyList(), emptyList(), ImportStats(0, 0, 0, 0))
        }

        val headerRow = rows.first().map { it.trim() }
        val indexByName = headerRow.withIndex().associate { it.value to it.index }
        val dataRows = rows.drop(1)

        val finds = mutableListOf<FindEntity>()
        val zones = mutableListOf<ZoneEntity>()
        var findsFailed = 0
        var zonesFailed = 0

        dataRows.forEach { row ->
            val type = value(indexByName, row, "row_type").lowercase()
            when (type) {
                TYPE_FIND -> {
                    val parsed = parseFind(indexByName, row)
                    if (parsed != null) finds += parsed else findsFailed += 1
                }
                TYPE_ZONE -> {
                    val parsed = parseZone(indexByName, row)
                    if (parsed != null) zones += parsed else zonesFailed += 1
                }
                else -> {
                    // ignore unknown rows for backward compatibility
                }
            }
        }

        return ImportPayload(
            finds = finds,
            zones = zones,
            stats = ImportStats(
                findsImported = finds.size,
                findsFailed = findsFailed,
                zonesImported = zones.size,
                zonesFailed = zonesFailed
            )
        )
    }

    private fun parseFind(indexByName: Map<String, Int>, row: List<String>): FindEntity? {
        val id = value(indexByName, row, "id").ifBlank { return null }
        val createdAt = value(indexByName, row, "createdAt").toLongOrNull() ?: return null
        val updatedAt = value(indexByName, row, "updatedAt").toLongOrNull() ?: createdAt
        val foundAt = value(indexByName, row, "foundAt").toLongOrNull() ?: createdAt

        return FindEntity(
            id = id,
            createdAt = createdAt,
            updatedAt = updatedAt,
            photoUri = value(indexByName, row, "photoUri").ifBlank { null },
            latitude = value(indexByName, row, "latitude").toDoubleOrNull(),
            longitude = value(indexByName, row, "longitude").toDoubleOrNull(),
            gpsAccuracyMeters = value(indexByName, row, "gpsAccuracyMeters").toFloatOrNull(),
            foundAt = foundAt,
            tagsCsv = value(indexByName, row, "tagsCsv"),
            notes = value(indexByName, row, "notes"),
            status = value(indexByName, row, "status").ifBlank { "draft" },
            zonePolygonDraft = value(indexByName, row, "zonePolygonDraft").ifBlank { null },
            zonePolygonDraftJson = value(indexByName, row, "zonePolygonDraftJson").ifBlank { null },
            groupName = value(indexByName, row, "groupName"),
            acquiredAt = value(indexByName, row, "acquiredAt").toLongOrNull(),
            zoneName = value(indexByName, row, "zoneName").ifBlank { "undefined" }
        )
    }

    private fun parseZone(indexByName: Map<String, Int>, row: List<String>): ZoneEntity? {
        val id = value(indexByName, row, "id").ifBlank { return null }
        val createdAt = value(indexByName, row, "createdAt").toLongOrNull() ?: return null
        val updatedAt = value(indexByName, row, "updatedAt").toLongOrNull() ?: createdAt
        val name = value(indexByName, row, "name")

        return ZoneEntity(
            id = id,
            name = name,
            description = value(indexByName, row, "description"),
            groupName = value(indexByName, row, "groupName"),
            tagsCsv = value(indexByName, row, "tagsCsv"),
            polygonDraft = value(indexByName, row, "polygonDraft"),
            polygonJson = value(indexByName, row, "polygonJson").ifBlank { "[]" },
            previewImagePath = value(indexByName, row, "previewImagePath").ifBlank { null },
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun value(indexByName: Map<String, Int>, row: List<String>, column: String): String {
        val index = indexByName[column] ?: return ""
        return row.getOrNull(index)?.trim().orEmpty()
    }

    private fun toCsvLine(values: List<String>): String =
        values.joinToString(",") { value ->
            val escaped = value.replace("\"", "\"\"")
            "\"$escaped\""
        }

    private fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < input.length && input[i + 1] == '"') {
                        cell.append('"')
                        i += 1
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    currentRow += cell.toString()
                    cell.clear()
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < input.length && input[i + 1] == '\n') {
                        i += 1
                    }
                    currentRow += cell.toString()
                    cell.clear()
                    if (currentRow.any { it.isNotBlank() }) {
                        rows += currentRow.toList()
                    }
                    currentRow.clear()
                }
                else -> cell.append(ch)
            }
            i += 1
        }

        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += cell.toString()
            if (currentRow.any { it.isNotBlank() }) {
                rows += currentRow.toList()
            }
        }

        return rows
    }
}
