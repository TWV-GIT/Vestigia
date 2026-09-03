package be.wolf.metalfinds.data.export

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

internal object TileImageExportService {
    data class RenderResult(
        val bitmap: Bitmap,
        val calibration: ManifestRasterCalibration
    )
    private const val TILE_SIZE = 256
    private const val MIN_ZOOM = 3
    private const val MAX_ZOOM = 18
    private const val PADDING_RATIO = 0.16
    private const val USER_AGENT = "metal-finds/0.1"

    fun render(bounds: ManifestBounds, width: Int, height: Int): RenderResult? {
        val zoom = chooseZoom(bounds, width, height)
        val centerLat = (bounds.minLat + bounds.maxLat) / 2.0
        val centerLng = (bounds.minLng + bounds.maxLng) / 2.0
        val centerWorldX = lonToWorldX(centerLng, zoom)
        val centerWorldY = latToWorldY(centerLat, zoom)
        val topLeftWorldX = centerWorldX - width / 2.0
        val topLeftWorldY = centerWorldY - height / 2.0

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(241, 238, 228))
        drawTiles(canvas, zoom, topLeftWorldX, topLeftWorldY, width, height)
        return RenderResult(
            bitmap = bitmap,
            calibration = ManifestRasterCalibration(
                zoom = zoom,
                topLeftWorldX = topLeftWorldX,
                topLeftWorldY = topLeftWorldY,
                width = width,
                height = height
            )
        )
    }

    private fun drawTiles(canvas: Canvas, zoom: Int, topLeftWorldX: Double, topLeftWorldY: Double, width: Int, height: Int) {
        val startTileX = floor(topLeftWorldX / TILE_SIZE).toInt()
        val startTileY = floor(topLeftWorldY / TILE_SIZE).toInt()
        val endTileX = floor((topLeftWorldX + width) / TILE_SIZE).toInt()
        val endTileY = floor((topLeftWorldY + height) / TILE_SIZE).toInt()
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

    private fun chooseZoom(bounds: ManifestBounds, width: Int, height: Int): Int {
        for (zoom in MAX_ZOOM downTo MIN_ZOOM) {
            val widthPx = kotlin.math.abs(lonToWorldX(bounds.maxLng, zoom) - lonToWorldX(bounds.minLng, zoom))
            val heightPx = kotlin.math.abs(latToWorldY(bounds.minLat, zoom) - latToWorldY(bounds.maxLat, zoom))
            if (widthPx <= width * (1.0 - PADDING_RATIO * 2) && heightPx <= height * (1.0 - PADDING_RATIO * 2)) {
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
        val connection = (URL("https://tile.openstreetmap.org/$zoom/$wrappedX/$tileY.png").openConnection() as HttpURLConnection).apply {
            connectTimeout = 3000
            readTimeout = 3000
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return runCatching {
            connection.inputStream.use { BitmapFactory.decodeStream(it) }
        }.getOrNull().also { connection.disconnect() }
    }
}
