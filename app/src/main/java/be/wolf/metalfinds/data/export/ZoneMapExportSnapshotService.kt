package be.wolf.metalfinds.data.export

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import be.wolf.metalfinds.data.ZonePoint
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

object ZoneMapExportSnapshotService {
    private const val TILE_SIZE = 256
    private const val MIN_ZOOM = 3
    private const val MAX_ZOOM = 18

    fun render(
        polygon: List<ZonePoint>,
        pins: List<Pair<Int, ZonePoint>>,
        width: Int = 1024,
        height: Int = 680
    ): Bitmap? {
        if (polygon.size < 3) return null

        val minLat = (polygon.map { it.latitude } + pins.map { it.second.latitude }).minOrNull() ?: return null
        val maxLat = (polygon.map { it.latitude } + pins.map { it.second.latitude }).maxOrNull() ?: return null
        val minLon = (polygon.map { it.longitude } + pins.map { it.second.longitude }).minOrNull() ?: return null
        val maxLon = (polygon.map { it.longitude } + pins.map { it.second.longitude }).maxOrNull() ?: return null
        val centerLat = (minLat + maxLat) / 2.0
        val centerLon = (minLon + maxLon) / 2.0
        val zoom = chooseZoom(minLat, maxLat, minLon, maxLon, width, height)

        val centerWorldX = lonToWorldX(centerLon, zoom)
        val centerWorldY = latToWorldY(centerLat, zoom)
        val topLeftWorldX = centerWorldX - width / 2.0
        val topLeftWorldY = centerWorldY - height / 2.0

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(241, 238, 228))
        drawTiles(canvas, zoom, topLeftWorldX, topLeftWorldY, width, height)
        drawPolygon(canvas, polygon, zoom, topLeftWorldX, topLeftWorldY)
        drawPins(canvas, pins, zoom, topLeftWorldX, topLeftWorldY)
        return bitmap
    }

    private fun drawTiles(canvas: Canvas, zoom: Int, topLeftWorldX: Double, topLeftWorldY: Double, width: Int, height: Int) {
        val startTileX = kotlin.math.floor(topLeftWorldX / TILE_SIZE).toInt()
        val startTileY = kotlin.math.floor(topLeftWorldY / TILE_SIZE).toInt()
        val endTileX = kotlin.math.floor((topLeftWorldX + width) / TILE_SIZE).toInt()
        val endTileY = kotlin.math.floor((topLeftWorldY + height) / TILE_SIZE).toInt()
        for (tileX in startTileX..endTileX) {
            for (tileY in startTileY..endTileY) {
                val tileBitmap = fetchTile(tileX, tileY, zoom) ?: continue
                val drawX = ((tileX * TILE_SIZE) - topLeftWorldX).toFloat()
                val drawY = ((tileY * TILE_SIZE) - topLeftWorldY).toFloat()
                canvas.drawBitmap(tileBitmap, drawX, drawY, null)
                tileBitmap.recycle()
            }
        }
    }

    private fun drawPolygon(canvas: Canvas, points: List<ZonePoint>, zoom: Int, topLeftWorldX: Double, topLeftWorldY: Double) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(0x50, 0x21, 0x96, 0xF3)
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.rgb(0x15, 0x65, 0xC0)
            strokeWidth = 5f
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

    private fun drawPins(canvas: Canvas, pins: List<Pair<Int, ZonePoint>>, zoom: Int, topLeftWorldX: Double, topLeftWorldY: Double) {
        val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(198, 40, 40) }
        val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        pins.forEach { (number, point) ->
            val x = (lonToWorldX(point.longitude, zoom) - topLeftWorldX).toFloat()
            val y = (latToWorldY(point.latitude, zoom) - topLeftWorldY).toFloat()
            canvas.drawCircle(x, y, 18f, outer)
            canvas.drawCircle(x, y, 13f, inner)
            canvas.drawText(number.toString(), x, y + 9f, text)
        }
    }

    private fun chooseZoom(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double, width: Int, height: Int): Int {
        for (zoom in MAX_ZOOM downTo MIN_ZOOM) {
            val widthPx = kotlin.math.abs(lonToWorldX(maxLon, zoom) - lonToWorldX(minLon, zoom))
            val heightPx = kotlin.math.abs(latToWorldY(minLat, zoom) - latToWorldY(maxLat, zoom))
            if (widthPx <= width * 0.78 && heightPx <= height * 0.78) return zoom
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
        val connection = (URL("https://tile.openstreetmap.org/$zoom/$wrappedX/$tileY.png").openConnection() as HttpURLConnection).apply {
            connectTimeout = 3000
            readTimeout = 3000
            setRequestProperty("User-Agent", "metal-finds/0.1")
        }
        return runCatching {
            connection.inputStream.use { BitmapFactory.decodeStream(it) }
        }.getOrNull().also { connection.disconnect() }
    }
}
