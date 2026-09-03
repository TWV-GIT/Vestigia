package be.wolf.metalfinds.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

enum class LocationCaptureState {
    EXACT,
    PERMISSION_DENIED,
    UNAVAILABLE
}

data class GpsFix(
    val latitude: Double?,
    val longitude: Double?,
    val accuracyMeters: Float?,
    val state: LocationCaptureState
)

object LocationService {
    internal fun deriveGpsFix(
        hasFinePermission: Boolean,
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Float?
    ): GpsFix {
        if (!hasFinePermission) {
            return GpsFix(
                latitude = null,
                longitude = null,
                accuracyMeters = null,
                state = LocationCaptureState.PERMISSION_DENIED
            )
        }

        if (latitude == null || longitude == null) {
            return GpsFix(
                latitude = null,
                longitude = null,
                accuracyMeters = null,
                state = LocationCaptureState.UNAVAILABLE
            )
        }

        return GpsFix(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracyMeters,
            state = LocationCaptureState.EXACT
        )
    }

    suspend fun getBestEffortFix(context: Context): GpsFix {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fine) return deriveGpsFix(hasFinePermission = false, null, null, null)

        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val last = client.lastLocation.await()
            deriveGpsFix(
                hasFinePermission = true,
                latitude = last?.latitude,
                longitude = last?.longitude,
                accuracyMeters = last?.accuracy
            )
        } catch (_: Exception) {
            deriveGpsFix(hasFinePermission = true, null, null, null)
        }
    }

    fun observeHighAccuracyFixes(
        context: Context,
        intervalMillis: Long = 1_000L
    ): Flow<GpsFix> = callbackFlow {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fine) {
            trySend(deriveGpsFix(hasFinePermission = false, null, null, null))
            close()
            return@callbackFlow
        }

        val client = LocationServices.getFusedLocationProviderClient(context)
        runCatching {
            val last = client.lastLocation.await()
            trySend(
                deriveGpsFix(
                    hasFinePermission = true,
                    latitude = last?.latitude,
                    longitude = last?.longitude,
                    accuracyMeters = last?.accuracy
                )
            )
        }.onFailure {
            trySend(deriveGpsFix(hasFinePermission = true, null, null, null))
        }

        val requestTiming = TrackingLocationRequestPolicy.timingForInterval(intervalMillis)
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, requestTiming.intervalMillis)
            .setMinUpdateIntervalMillis(requestTiming.minUpdateIntervalMillis)
            .setMaxUpdateDelayMillis(requestTiming.maxUpdateDelayMillis)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val latest = result.lastLocation
                trySend(
                    deriveGpsFix(
                        hasFinePermission = true,
                        latitude = latest?.latitude,
                        longitude = latest?.longitude,
                        accuracyMeters = latest?.accuracy
                    )
                )
            }
        }

        val registration = runCatching {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }

        if (registration.isFailure) {
            trySend(deriveGpsFix(hasFinePermission = true, null, null, null))
            close()
            return@callbackFlow
        }

        awaitClose {
            client.removeLocationUpdates(callback)
        }
    }
}
