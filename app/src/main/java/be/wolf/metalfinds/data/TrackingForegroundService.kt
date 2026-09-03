package be.wolf.metalfinds.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import be.wolf.metalfinds.MainActivity
import be.wolf.metalfinds.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import java.util.UUID

object TrackingForegroundServiceController {
    private const val ACTION_START = "be.wolf.metalfinds.action.TRACKING_START"
    private const val ACTION_STOP = "be.wolf.metalfinds.action.TRACKING_STOP"

    fun start(context: Context) {
        val intent = Intent(context, TrackingForegroundService::class.java).setAction(ACTION_START)
        androidx.core.content.ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
        context.startService(Intent(context, TrackingForegroundService::class.java).setAction(ACTION_STOP))
    }

    internal fun isStartAction(action: String?): Boolean = action == null || action == ACTION_START
    internal fun isStopAction(action: String?): Boolean = action == ACTION_STOP
}

@OptIn(ExperimentalCoroutinesApi::class)
class TrackingForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var trackingJob: Job? = null
    private var zonesJob: Job? = null
    @Volatile
    private var latestZones: List<ZoneEntity> = emptyList()
    @Volatile
    private var trackingSessionId: String = ""

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when {
            TrackingForegroundServiceController.isStopAction(intent?.action) -> stopTracking()
            TrackingForegroundServiceController.isStartAction(intent?.action) -> ensureTrackingRunning()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun ensureTrackingRunning() {
        val persistence = TrackingForegroundServicePolicy.persistenceOnStart(alreadyRunning = trackingJob != null)
        if (persistence == null) {
            updateStatus(resolveStatusText(TrackingForegroundServicePolicy.PersistedStatus.STARTED))
            return
        }

        createNotificationChannel()
        val startedStatus = resolveStatusText(persistence.status)
        TrackingPreferences.setTrackingActive(this, persistence.trackingActive)
        TrackingPreferences.setTrackingStatus(this, startedStatus)
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(startedStatus),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            } else {
                0
            }
        )

        trackingSessionId = TrackingPreferences.ensureTrackingSessionId(this)

        val db = AppDb.get(this)
        zonesJob = serviceScope.launch {
            db.zoneDao().observeAll().collectLatest { zones ->
                latestZones = zones
            }
        }
        trackingJob = serviceScope.launch {
            TrackingPreferences.observeIntervalMillis(applicationContext)
                .flatMapLatest { intervalMillis ->
                    LocationService.observeHighAccuracyFixes(applicationContext, intervalMillis)
                }
                .collectLatest(::handleFix)
        }
    }

    private suspend fun handleFix(fix: GpsFix) {
        when (fix.state) {
            LocationCaptureState.PERMISSION_DENIED,
            LocationCaptureState.UNAVAILABLE -> {
                updateStatus(
                    resolveStatusText(
                        TrackingForegroundServicePolicy.statusForFix(
                            state = fix.state,
                            isInsideZone = false
                        )
                    )
                )
            }
            LocationCaptureState.EXACT -> {
                val zoneId = ZoneAssignmentPolicy.assignZoneIdOrNull(
                    latitude = fix.latitude,
                    longitude = fix.longitude,
                    zones = latestZones
                )
                if (zoneId == null) {
                    updateStatus(
                        resolveStatusText(
                            TrackingForegroundServicePolicy.statusForFix(
                                state = fix.state,
                                isInsideZone = false
                            )
                        )
                    )
                    return
                }

                val captureIntervalMillis = TrackingPreferences.getIntervalMillis(this)
                AppDb.get(this).trackingLogDao().insert(
                    TrackingLogEntity(
                        id = UUID.randomUUID().toString(),
                        zoneId = zoneId,
                        timestamp = System.currentTimeMillis(),
                        latitude = fix.latitude ?: return,
                        longitude = fix.longitude ?: return,
                        accuracyMeters = fix.accuracyMeters,
                        trackingSessionId = trackingSessionId.ifBlank { TrackingPreferences.ensureTrackingSessionId(this) },
                        captureIntervalMillis = captureIntervalMillis
                    )
                )
                updateStatus(
                    resolveStatusText(
                        TrackingForegroundServicePolicy.statusForFix(
                            state = fix.state,
                            isInsideZone = true
                        )
                    )
                )
            }
        }
    }

    private fun stopTracking() {
        trackingJob?.cancel()
        zonesJob?.cancel()
        trackingJob = null
        zonesJob = null
        latestZones = emptyList()
        trackingSessionId = ""
        TrackingPreferences.clearTrackingSessionId(this)
        val persistence = TrackingForegroundServicePolicy.persistenceOnStop()
        TrackingPreferences.setTrackingActive(this, persistence.trackingActive)
        TrackingPreferences.setTrackingStatus(this, resolveStatusText(persistence.status))
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @SuppressLint("MissingPermission")
    private fun updateStatus(status: String) {
        TrackingPreferences.setTrackingStatus(this, status)
        if (!canPostTrackingNotification()) return
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, buildNotification(status))
        }
    }

    private fun canPostTrackingNotification(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun buildNotification(status: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, TrackingForegroundService::class.java).setAction("be.wolf.metalfinds.action.TRACKING_STOP"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tracking_conversion_path)
            .setContentTitle(getString(R.string.tracking_notification_title))
            .setContentText(status)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, getString(R.string.tracking_notification_stop), stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            getString(R.string.tracking_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.tracking_notification_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    private fun resolveStatusText(status: TrackingForegroundServicePolicy.PersistedStatus): String = when (status) {
        TrackingForegroundServicePolicy.PersistedStatus.STARTED -> getString(R.string.tracking_status_started)
        TrackingForegroundServicePolicy.PersistedStatus.STOPPED -> getString(R.string.tracking_status_stopped)
        TrackingForegroundServicePolicy.PersistedStatus.OUTSIDE_ZONES -> getString(R.string.tracking_status_outside_zones)
        TrackingForegroundServicePolicy.PersistedStatus.PERMISSION_DENIED -> getString(R.string.tracking_status_permission_denied)
        TrackingForegroundServicePolicy.PersistedStatus.WAITING_FIX -> getString(R.string.tracking_status_waiting_fix)
    }

    private companion object {
        const val NOTIFICATION_CHANNEL_ID = "tracking_active"
        const val NOTIFICATION_ID = 1002
    }
}
