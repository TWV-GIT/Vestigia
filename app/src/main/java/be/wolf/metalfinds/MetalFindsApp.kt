package be.wolf.metalfinds

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.edit
import be.wolf.metalfinds.data.LanguagePreferences
import be.wolf.metalfinds.data.ZonePreviewRecoveryService
import java.io.File
import org.osmdroid.config.Configuration

class MetalFindsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        LanguagePreferences.applySaved(this, resolveAppVersionCode())
        initializeMapProvider(this)
        ZonePreviewRecoveryService.initialize(this)
    }
}

private fun Context.resolveAppVersionCode(): Long {
    val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageInfo.longVersionCode
    } else {
        @Suppress("DEPRECATION")
        packageInfo.versionCode.toLong()
    }
}

fun initializeMapProvider(context: Context) {
    val appContext = context.applicationContext
    val prefs = appContext.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
    val basePath = File(appContext.filesDir, "osmdroid").apply { mkdirs() }
    val tileCache = File(appContext.cacheDir, "osmdroid_tiles").apply { mkdirs() }

    prefs.edit {
        putString("osmdroid.basePath", basePath.absolutePath)
        putString("osmdroid.cachePath", tileCache.absolutePath)
    }

    val configuredUserAgent = buildOsmdroidUserAgent(appContext)

    Configuration.getInstance().apply {
        load(appContext, prefs)
        userAgentValue = configuredUserAgent
        osmdroidBasePath = basePath
        osmdroidTileCache = tileCache
        isDebugMode = false
        isDebugMapView = false
        isDebugMapTileDownloader = false
        isDebugTileProviders = false
    }

    logMapDiagnostics(
        "osmdroid init basePath=${basePath.absolutePath} cache=${tileCache.absolutePath} userAgent=$configuredUserAgent debug=${BuildConfig.DEBUG}"
    )
}

fun mapTileCacheDirectories(context: Context): List<File> {
    val appContext = context.applicationContext
    val runtimeCacheDir = Configuration.getInstance().osmdroidTileCache ?: File(appContext.cacheDir, "osmdroid_tiles")
    val legacyBaseTilesDir = File(appContext.filesDir, "osmdroid/tiles")
    return listOf(runtimeCacheDir, legacyBaseTilesDir).distinctBy { it.absolutePath }
}

fun mapTileCacheSizeBytes(context: Context): Long {
    return mapTileCacheDirectories(context)
        .filter(File::exists)
        .sumOf(::directorySizeBytes)
}

fun clearMapTileCache(context: Context): Boolean {
    val directories = mapTileCacheDirectories(context)
    var allSucceeded = true
    directories.forEach { directory ->
        if (directory.exists()) {
            directory.listFiles()?.forEach { child ->
                if (!child.deleteRecursively() && child.exists()) {
                    allSucceeded = false
                }
            }
        }
        if (!directory.exists() && !directory.mkdirs()) {
            allSucceeded = false
        }
    }
    return allSucceeded
}

private fun directorySizeBytes(file: File): Long {
    if (!file.exists()) return 0L
    if (file.isFile) return file.length()
    return file.listFiles()?.sumOf(::directorySizeBytes) ?: 0L
}
