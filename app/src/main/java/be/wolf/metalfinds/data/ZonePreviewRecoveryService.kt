package be.wolf.metalfinds.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Network
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

object ZonePreviewRecoveryService {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initialized = AtomicBoolean(false)

    fun initialize(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        scope.launch { recoverMissingMapPreviews(appContext) }

        val connectivityManager = appContext.getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch { recoverMissingMapPreviews(appContext) }
            }
        }
        runCatching { connectivityManager.registerDefaultNetworkCallback(callback) }
    }

    suspend fun recoverMissingMapPreviews(context: Context): Int {
        val appContext = context.applicationContext
        val zoneDao = AppDb.get(appContext).zoneDao()
        var regenerated = 0

        zoneDao.getAll().forEach { zone ->
            if (!previewNeedsMapRecovery(zone.previewImagePath)) return@forEach
            val polygon = ZonePolygon.fromStored(zone.polygonDraft, zone.polygonJson)
            val previewPath = ZonePreviewSnapshotService.generatePreview(appContext, zone.id, polygon) ?: return@forEach
            zoneDao.upsert(zone.copy(previewImagePath = previewPath, updatedAt = System.currentTimeMillis()))
            regenerated += 1
        }

        return regenerated
    }

    internal fun previewNeedsMapRecovery(previewImagePath: String?): Boolean {
        val previewFile = previewImagePath?.takeIf { it.isNotBlank() }?.let(::File) ?: return true
        if (!previewFile.exists()) return true
        return !previewHasMapBackground(previewFile)
    }

    private fun previewHasMapBackground(previewFile: File): Boolean {
        val bitmap = BitmapFactory.decodeFile(previewFile.absolutePath) ?: return false
        return try {
            val sampleColors = mutableSetOf<Int>()
            val sampleStep = 12
            var y = 0
            while (y < bitmap.height) {
                var x = 0
                while (x < bitmap.width) {
                    sampleColors += bitmap.getPixel(x, y)
                    if (sampleColors.size >= MIN_DISTINCT_COLORS_FOR_MAP_BACKGROUND) return true
                    x += sampleStep
                }
                y += sampleStep
            }
            false
        } finally {
            bitmap.recycle()
        }
    }

    internal fun hasEnoughDistinctSampledColors(
        sampledColors: Iterable<Int>,
        threshold: Int = MIN_DISTINCT_COLORS_FOR_MAP_BACKGROUND
    ): Boolean = sampledColors.toSet().size >= threshold

    private const val MIN_DISTINCT_COLORS_FOR_MAP_BACKGROUND = 8
}
