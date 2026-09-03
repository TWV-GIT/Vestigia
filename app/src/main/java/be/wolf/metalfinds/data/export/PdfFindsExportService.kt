package be.wolf.metalfinds.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import be.wolf.metalfinds.data.ImageStorageService
import be.wolf.metalfinds.data.ZoneCoordinateFormatter
import be.wolf.metalfinds.data.ZoneCoordinateSystem
import be.wolf.metalfinds.data.ZonePoint
import be.wolf.metalfinds.data.ZonePolygon
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale

object PdfFindsExportService {
    private const val IMAGE_THUMBNAIL_MAX_DIMENSION_PX = 512

    fun export(
        context: Context,
        bundle: ExportFindBundle,
        coordinateSystem: ZoneCoordinateSystem = ZoneCoordinateSystem.default,
        onProgress: ((ExportProgress) -> Unit)? = null
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(dir, "vestigia-${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val pageWidth = 1240
        val pageHeight = 1754
        val margin = 56f
        val contentWidth = pageWidth - margin * 2

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 23f; color = Color.rgb(32, 36, 43) }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 22f; color = Color.rgb(73, 80, 88); isFakeBoldText = true }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 38f; color = Color.rgb(16, 22, 33); isFakeBoldText = true }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 30f; color = Color.rgb(21, 101, 192); isFakeBoldText = true }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 27f; color = Color.rgb(37, 50, 61); isFakeBoldText = true }
        val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(245, 247, 250) }
        val blockStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.rgb(221, 226, 232)
        }

        val dateTimeFormatter = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())

        val lineHeight = 30f
        var pageIndex = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex).create())
        var canvas = page.canvas
        var y = margin

        fun newPage() {
            doc.finishPage(page)
            pageIndex += 1
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex).create())
            canvas = page.canvas
            y = margin
        }

        fun ensureSpace(required: Float) {
            if (y + required > pageHeight - margin) newPage()
        }

        fun drawTextLine(text: String, p: Paint = textPaint) {
            ensureSpace(lineHeight)
            canvas.drawText(text, margin, y, p)
            y += lineHeight
        }

        fun drawMetaBlock(rows: List<Pair<String, String>>) {
            val top = y
            val blockPadding = 14f
            val rowHeight = 34f
            val height = blockPadding * 2 + rows.size * rowHeight
            ensureSpace(height + 12f)
            val rect = RectF(margin, top, margin + contentWidth, top + height)
            canvas.drawRoundRect(rect, 12f, 12f, blockPaint)
            canvas.drawRoundRect(rect, 12f, 12f, blockStrokePaint)
            var lineY = top + blockPadding + 24f
            rows.forEach { (label, value) ->
                canvas.drawText("$label:", margin + 14f, lineY, labelPaint)
                canvas.drawText(value, margin + 230f, lineY, textPaint)
                lineY += rowHeight
            }
            y += height + 14f
        }

        fun drawCoordinateTable(title: String, points: List<ZonePoint>) {
            if (points.isEmpty()) {
                drawTextLine("$title: -")
                return
            }

            val rowHeight = 32f
            val headerHeight = 34f
            val tablePadding = 12f
            val indexWidth = 76f
            val columnGap = 16f
            val columnWidth = ((contentWidth - tablePadding * 2 - indexWidth - columnGap * 2) / 2f).coerceAtLeast(180f)
            val tableHeight = tablePadding * 2 + headerHeight + rowHeight * points.size
            ensureSpace(tableHeight + 20f)
            drawTextLine(title, labelPaint)
            val top = y
            val rect = RectF(margin, top, margin + contentWidth, top + tableHeight)
            canvas.drawRoundRect(rect, 12f, 12f, blockPaint)
            canvas.drawRoundRect(rect, 12f, 12f, blockStrokePaint)

            val baseX = margin + tablePadding
            val xColumn = baseX + indexWidth + columnGap
            val yColumn = xColumn + columnWidth + columnGap
            var lineY = top + tablePadding + 24f
            canvas.drawText("#", baseX, lineY, labelPaint)
            canvas.drawText(coordinateSystem.xLabel, xColumn, lineY, labelPaint)
            canvas.drawText(coordinateSystem.yLabel, yColumn, lineY, labelPaint)
            lineY += headerHeight

            points.forEachIndexed { index, point ->
                val fields = ZoneCoordinateFormatter.format(point, coordinateSystem)
                canvas.drawText((index + 1).toString(), baseX, lineY, textPaint)
                canvas.drawText(fields.x, xColumn, lineY, textPaint)
                canvas.drawText(fields.y, yColumn, lineY, textPaint)
                lineY += rowHeight
            }
            y += tableHeight + 16f
        }

        fun formatFindDate(foundAt: Long, acquiredAt: Long?): String {
            val timestamp = acquiredAt?.takeIf { it > 0L } ?: foundAt.takeIf { it > 0L }
            return if (timestamp != null) dateTimeFormatter.format(Date(timestamp)) else "-"
        }

        fun formatCoordinate(lat: Double?, lng: Double?): String {
            if (lat == null || lng == null) return "-"
            val fields = ZoneCoordinateFormatter.format(ZonePoint(latitude = lat, longitude = lng), coordinateSystem)
            return "${fields.x}, ${fields.y}"
        }

        val totalSteps = (bundle.zones.size * 2) + bundle.allFinds.size + if (bundle.unzonedFinds.isNotEmpty()) 1 else 0
        var completedSteps = 0

        fun reportProgress(phase: String, increment: Boolean = false) {
            if (increment) completedSteps += 1
            onProgress?.invoke(ExportProgress(phase = phase, completedSteps = completedSteps, totalSteps = totalSteps))
        }

        fun drawFindDetails(findBundle: FindExportBundle) {
            val find = findBundle.find
            reportProgress("Rendering PDF entry ${findBundle.pinNumber}/${bundle.allFinds.size}", increment = true)
            ensureSpace(300f)
            drawTextLine("#${findBundle.pinNumber} - ${find.id}", sectionPaint)
            drawMetaBlock(
                listOf(
                    "Date/time" to formatFindDate(find.foundAt, find.acquiredAt),
                    coordinateSystem.displayName to formatCoordinate(find.latitude, find.longitude),
                    "Tags" to find.tagsCsv.ifBlank { "-" },
                    "Group" to find.groupName.ifBlank { "-" },
                    "Status" to find.status,
                    "Notes" to find.notes.ifBlank { "-" }
                )
            )

            if (findBundle.images.isEmpty()) {
                drawTextLine("Images: none")
                y += 8f
            } else {
                drawTextLine("Images", labelPaint)
                val thumbSize = 130f
                val spacing = 14f
                val columns = 6
                val rows = kotlin.math.ceil(findBundle.images.take(6).size / columns.toDouble()).toInt().coerceAtLeast(1)
                val imageBlockHeight = rows * thumbSize + (rows - 1) * spacing + 12f
                ensureSpace(imageBlockHeight)

                findBundle.images.take(6).forEachIndexed { index, image ->
                    val col = index % columns
                    val row = index / columns
                    val left = margin + col * (thumbSize + spacing)
                    val top = y + row * (thumbSize + spacing)
                    val rect = RectF(left, top, left + thumbSize, top + thumbSize)
                    val bmp = decodeBitmap(context, image.imageUri)
                    if (bmp != null) {
                        canvas.drawBitmap(bmp, null, rect, null)
                        bmp.recycle()
                    } else {
                        canvas.drawRoundRect(rect, 8f, 8f, blockStrokePaint)
                        canvas.drawText("Missing", left + 24f, top + 70f, textPaint)
                    }
                }
                y += imageBlockHeight + 10f
            }

            y += 18f
        }

        drawTextLine("Vestigia Export", titlePaint)
        drawTextLine("Coordinate system: ${coordinateSystem.displayName}")
        drawTextLine("Total finds: ${bundle.allFinds.size}")
        y += 14f

        bundle.zones.forEach { zoneBundle ->
            reportProgress("Rendering PDF zone ${zoneBundle.zone.name.ifBlank { zoneBundle.zone.id }}", increment = true)
            val zone = zoneBundle.zone
            val polygon = ZonePolygon.fromStored(zone.polygonDraft, zone.polygonJson)
            val area = ZonePolygon.computeArea(polygon)

            ensureSpace(560f)
            drawTextLine("Zone: ${zone.name}", subtitlePaint)
            drawMetaBlock(
                listOf(
                    "Description" to zone.description.ifBlank { "-" },
                    "Group" to zone.groupName.ifBlank { "-" },
                    "Tags" to zone.tagsCsv.ifBlank { "-" },
                    "Surface area" to String.format(Locale.getDefault(), "%.2f m²", area.squareMeters),
                    "Polygon points" to polygon.size.toString()
                )
            )
            drawCoordinateTable("Polygon coordinates", polygon)

            val pins = zoneBundle.finds.mapNotNull { fb ->
                val lat = fb.find.latitude
                val lng = fb.find.longitude
                if (lat == null || lng == null) null else fb.pinNumber to ZonePoint(lat, lng)
            }

            val mapBitmap = ZoneMapExportSnapshotService.render(polygon, pins)
            if (mapBitmap != null) {
                ensureSpace(420f)
                val targetHeight = 380f
                val scaledWidth = targetHeight * (mapBitmap.width.toFloat() / mapBitmap.height.toFloat())
                canvas.drawBitmap(mapBitmap, null, RectF(margin, y, margin + scaledWidth, y + targetHeight), null)
                y += targetHeight + 20f
                mapBitmap.recycle()
            } else {
                drawTextLine("Map preview unavailable")
            }

            reportProgress("Rendering PDF map for ${zone.name.ifBlank { zone.id }}", increment = true)
            ensureSpace(24f)
            y += 24f
            drawTextLine("Finds", subtitlePaint)
            zoneBundle.finds.forEachIndexed { index, findBundle ->
                if (index > 0) {
                    ensureSpace(22f)
                    y += 22f
                }
                drawFindDetails(findBundle)
            }
            ensureSpace(40f)
            y += 40f
        }

        if (bundle.unzonedFinds.isNotEmpty()) {
            reportProgress("Rendering PDF unzoned finds")
            ensureSpace(100f)
            drawTextLine("Unzoned finds", subtitlePaint)
            bundle.unzonedFinds.forEach { drawFindDetails(it) }
        }

        doc.finishPage(page)
        outFile.outputStream().use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    private fun decodeBitmap(context: Context, imageUri: String): Bitmap? {
        return runCatching {
            val file = ImageStorageService.resolveLegacyLocalFile(context, imageUri)
                ?.takeIf { it.exists() && it.isFile }

            val sampleSize = when {
                file != null -> {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, bounds)
                    calculateInSampleSize(bounds.outWidth, bounds.outHeight, IMAGE_THUMBNAIL_MAX_DIMENSION_PX)
                }
                else -> {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    ImageStorageService.openInputStream(context, imageUri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                    calculateInSampleSize(bounds.outWidth, bounds.outHeight, IMAGE_THUMBNAIL_MAX_DIMENSION_PX)
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }

            file?.let {
                BitmapFactory.decodeFile(it.absolutePath, decodeOptions)
            } ?: ImageStorageService.openInputStream(context, imageUri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOptions)
            }
        }.getOrNull()
    }

    internal fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        if (width <= 0 || height <= 0 || maxDimension <= 0) return 1
        val largestDimension = maxOf(width, height)
        if (largestDimension <= maxDimension) return 1

        var sampleSize = 1
        while ((largestDimension / sampleSize) > maxDimension) {
            sampleSize *= 2
        }
        return sampleSize
    }
}
