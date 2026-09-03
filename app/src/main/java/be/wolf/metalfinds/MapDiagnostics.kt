package be.wolf.metalfinds

import android.content.Context
import android.os.Build
import android.util.Log

private const val MAP_DIAGNOSTICS_TAG = "MapDiagnostics"

fun buildOsmdroidUserAgent(context: Context): String {
    val appContext = context.applicationContext
    val versionName = runCatching {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
    }.getOrNull().orEmpty().ifBlank { "dev" }
    return "MetalFinds/$versionName (${appContext.packageName}; Android ${Build.VERSION.RELEASE}; SDK ${Build.VERSION.SDK_INT})"
}

fun logMapDiagnostics(message: String, error: Throwable? = null) {
    if (error == null) {
        Log.d(MAP_DIAGNOSTICS_TAG, message)
    } else {
        Log.e(MAP_DIAGNOSTICS_TAG, message, error)
    }
}
