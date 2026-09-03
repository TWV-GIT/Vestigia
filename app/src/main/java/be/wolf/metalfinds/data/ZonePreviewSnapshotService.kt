package be.wolf.metalfinds.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

object ZonePreviewSnapshotService {
    private const val TILE_SIZE = 256
    private const val IMAGE_SIZE = 192
    private const val MIN_ZOOM = 3
    private const val MAX_ZOOM = 18

    fun generatePreview(context: Context, zoneId: String, points: List<ZonePoint>): String? {
        if (points.size < 3) return null

        return runCatching {
            val minLat = points.minOf { it.latitude }
            val maxLat = points.maxOf { it.latitude }
            val minLon = points.minOf { it.longitude }
            val maxLon = points.maxOf { it.longitude }
            val centerLat = (minLat + maxLat) / 2.0
            val centerLon = (minLon + maxLon) / 2.0
            val zoom = chooseZoom(minLat, maxLat, minLon, maxLon)

            val centerWorldX = lonToWorldX(centerLon, zoom)
            val centerWorldY = latToWorldY(centerLat, zoom)
            val topLeftWorldX = centerWorldX - IMAGE_SIZE / 2.0
            val topLeftWorldY = centerWorldY - IMAGE_SIZE / 2.0

            val bitmap = Bitmap.createBitmap(IMAGE_SIZE, IMAGE_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.rgb(241, 238, 228))

            val tilesDrawn = drawTiles(canvas, zoom, topLeftWorldX, topLeftWorldY)
            if (tilesDrawn == 0) {
                bitmap.recycle()
                return@runCatching null
            }
            drawPolygon(canvas, points, zoom, topLeftWorldX, topLeftWorldY)

            val directory = File(context.filesDir, "zone-previews").apply { mkdirs() }
            val output = File(directory, "$zoneId.png")
            FileOutputStream(output).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 92, stream)
            }
            bitmap.recycle()
            output.absolutePath
        }.getOrNull()
    }

    private fun drawTiles(canvas: Canvas, zoom: Int, topLeftWorldX: Double, topLeftWorldY: Double): Int {
        val startTileX = kotlin.math.floor(topLeftWorldX / TILE_SIZE).toInt()
        val startTileY = kotlin.math.floor(topLeftWorldY / TILE_SIZE).toInt()
        val endTileX = kotlin.math.floor((topLeftWorldX + IMAGE_SIZE) / TILE_SIZE).toInt()
        val endTileY = kotlin.math.floor((topLeftWorldY + IMAGE_SIZE) / TILE_SIZE).toInt()

        var tilesDrawn = 0
        for (tileX in startTileX..endTileX) {
            for (tileY in startTileY..endTileY) {
                val tileBitmap = fetchTile(tileX, tileY, zoom) ?: continue
                val drawX = ((tileX * TILE_SIZE) - topLeftWorldX).toFloat()
                val drawY = ((tileY * TILE_SIZE) - topLeftWorldY).toFloat()
                canvas.drawBitmap(tileBitmap, drawX, drawY, null)
                tileBitmap.recycle()
                tilesDrawn += 1
            }
        }
        return tilesDrawn
    }

    private fun drawPolygon(
        canvas: Canvas,
        points: List<ZonePoint>,
        zoom: Int,
        topLeftWorldX: Double,
        topLeftWorldY: Double
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(0x4D, 0x21, 0x96, 0xF3)
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.rgb(0x15, 0x65, 0xC0)
            strokeWidth = 3f
        }

        val path = android.graphics.Path()
        points.forEachIndexed { index, point ->
            val x = (lonToWorldX(point.longitude, zoom) - topLeftWorldX).toFloat()
            val y = (latToWorldY(point.latitude, zoom) - topLeftWorldY).toFloat()
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, fill)
        canvas.drawPath(path, stroke)
    }

    private fun chooseZoom(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): Int {
        for (zoom in MAX_ZOOM downTo MIN_ZOOM) {
            val widthPx = kotlin.math.abs(lonToWorldX(maxLon, zoom) - lonToWorldX(minLon, zoom))
            val heightPx = kotlin.math.abs(latToWorldY(minLat, zoom) - latToWorldY(maxLat, zoom))
            if (widthPx <= IMAGE_SIZE * 0.72 && heightPx <= IMAGE_SIZE * 0.72) {
                return zoom
            }
        }
        return MIN_ZOOM
    }

    private fun lonToWorldX(longitude: Double, zoom: Int): Double {
        val scale = TILE_SIZE * 2.0.pow(zoom.toDouble())
        return (longitude + 180.0) / 360.0 * scale
    }

    private fun latToWorldY(latitude: Double, zoom: Int): Double {
        val rad = latitude.coerceIn(-85.05112878, 85.05112878) * PI / 180.0
        val mercator = ln(tan(rad) + 1.0 / cos(rad))
        val scale = TILE_SIZE * 2.0.pow(zoom.toDouble())
        return (1.0 - mercator / PI) / 2.0 * scale
    }

    private fun fetchTile(tileX: Int, tileY: Int, zoom: Int): Bitmap? {
        if (tileY < 0) return null
        val maxIndex = (1 shl zoom) - 1
        if (tileY > maxIndex) return null
        val wrappedX = ((tileX % (maxIndex + 1)) + (maxIndex + 1)) % (maxIndex + 1)

        val url = URL("https://tile.openstreetmap.org/$zoom/$wrappedX/$tileY.png")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 4000
            readTimeout = 4000
            setRequestProperty("User-Agent", "metal-finds/0.1")
        }
        return runCatching {
            connection.inputStream.use { BitmapFactory.decodeStream(it) }
        }.getOrNull().also {
            connection.disconnect()
        }
    }
}
