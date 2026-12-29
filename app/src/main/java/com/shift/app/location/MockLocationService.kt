package com.shift.app.location

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.shift.app.MainActivity
import com.shift.app.R
import com.shift.app.data.Geo
import com.shift.app.data.GeoPoint
import com.shift.app.data.MoveMode
import com.shift.app.data.RoutePlan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Foreground service that submits real mock coordinates to Android's LocationManager.
 * It keeps running while the screen is locked or the app is in the background.
 */
class MockLocationService : Service() {

    companion object {
        const val ACTION_START = "com.shift.app.action.START"
        const val ACTION_STOP = "com.shift.app.action.STOP"
        const val ACTION_PAUSE = "com.shift.app.action.PAUSE"
        const val ACTION_RESUME = "com.shift.app.action.RESUME"
        const val CHANNEL_ID = "shift_mock"
        const val NOTIF_ID = 1001
        const val DONE_NOTIF_ID = 1002
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var lm: LocationManager
    private var job: Job? = null
    private val providers = mutableListOf<String>()
    private var target: GeoPoint? = null
    private var targetName: String? = null
    private var route: RoutePlan? = null
    private var cum: DoubleArray = DoubleArray(0)
    private var effSpeed: Float = 0f
    private var holdMs: Long = 1000L
    private var accuracy: Float = 5f
    private var mode: MoveMode? = null
    private var paused = false
    private var activeElapsedMs = 0L
    private var lastTickRealtime = 0L
    private var updates = 0L
    private var lastNotifTick = 0L
    private var finished = false

    override fun onCreate() {
        super.onCreate()
        lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        createChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                if (finished || MockController.serviceRunning) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                val notif = buildNotification("SHIFT", "Starting mock location…", showPause = false, paused = false)
                startForegroundCompat(notif)
                begin()
            }
            ACTION_STOP -> {
                if (MockController.serviceRunning || finished) stopMock(null) else stopSelf()
            }
            ACTION_PAUSE -> pause()
            ACTION_RESUME -> resume()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startForegroundCompat(notification: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIF_ID, notification, type)
    }

    private fun begin() {
        val ctrl = MockController
        target = ctrl.pendingTarget
        targetName = ctrl.pendingName
        route = ctrl.pendingRoute?.takeIf { it.points.size >= 2 }
        mode = ctrl.pendingMode
        holdMs = ctrl.updateIntervalMs.coerceIn(250L, 10000L)
        accuracy = ctrl.accuracyM
        paused = false
        finished = false
        activeElapsedMs = 0
        updates = 0
        lastNotifTick = 0

        val t = target
        if (t == null) {
            fail("No location is selected. Choose a place on the map or from Quick locations.")
            return
        }
        if (!ctrl.isConfigured(this)) {
            fail("SHIFT is not the selected mock location app. Select it in Developer options, then press Start again.")
            return
        }

        // Register test providers for GPS and network. Many apps read the network or
        // fused provider, so both must report the same mocked position.
        try {
            addProvider(LocationManager.GPS_PROVIDER, Criteria.ACCURACY_FINE)
            addProvider(LocationManager.NETWORK_PROVIDER, Criteria.ACCURACY_COARSE)
        } catch (e: SecurityException) {
            cleanupProvider()
            fail("Android denied the mock location. Select SHIFT again in Developer options.")
            return
        } catch (e: Exception) {
            cleanupProvider()
            fail("Could not register the mock location provider: ${e.message}")
            return
        }

        val r = route
        if (r != null) {
            cum = Geo.cumulative(r.points)
            val total = cum.last()
            val fixed = ctrl.pendingDurationS
            effSpeed = if (fixed != null && fixed > 0.0) (total / fixed).toFloat() else ctrl.pendingSpeedMs.coerceAtLeast(0.1f)
        }

        val startPoint = r?.points?.firstOrNull() ?: t
        try {
            for (name in providers) lm.setTestProviderEnabled(name, true)
            val baseBearing = if (r != null && r.points.size >= 2) Geo.bearing(r.points[0], r.points[1]) else 0f
            val loc0 = pushLocation(startPoint, if (r != null) effSpeed else 0f, baseBearing)
            updates = 1
            lastTickRealtime = SystemClock.elapsedRealtime()
            ctrl.serviceRunning = true
            ctrl.onServiceActive(snapshot(loc0, startPoint), mode, r)
            updateNotification(
                if (r != null) "${modeLabel(mode)} · to ${targetName ?: "destination"}" else "Mock location active",
                summaryText(startPoint, 0f),
                showPause = true
            )
        } catch (e: SecurityException) {
            cleanupProvider()
            fail("Android rejected the mock location: ${e.message ?: "permission denied"}.")
            return
        } catch (e: Exception) {
            cleanupProvider()
            fail("Android rejected the mock location: ${e.message ?: e.javaClass.simpleName}.")
            return
        }

        launchLoop()
    }

    private fun launchLoop() {
        job?.cancel()
        job = scope.launch {
            while (isActive) {
                val nowRt = SystemClock.elapsedRealtime()
                if (!paused) activeElapsedMs += (nowRt - lastTickRealtime).coerceAtLeast(0L)
                lastTickRealtime = nowRt
                val r = route
                val t = target ?: break
                try {
                    if (r == null) {
                        val loc = pushLocation(t, 0f, 0f)
                        updates++
                        MockController.onTick(snapshot(loc, t), 0f, 0f, 0L, 0L, updates)
                    } else {
                        val total = cum.last()
                        val dist = effSpeed.toDouble() * activeElapsedMs / 1000.0
                        if (total > 0.0 && dist >= total) {
                            val end = r.points.last()
                            val endBearing = Geo.bearing(r.points[r.points.size - 2], end)
                            val loc = pushLocation(end, 0f, endBearing)
                            updates++
                            MockController.onTick(snapshot(loc, end), 1f, 0f, activeElapsedMs, 0L, updates)
                            complete()
                            break
                        }
                        val (pt, brg) = Geo.interpolate(r.points, cum, dist)
                        val loc = pushLocation(pt, effSpeed, brg)
                        updates++
                        val remainingMs = if (effSpeed > 0f) (((total - dist) / effSpeed) * 1000.0).toLong() else 0L
                        val progress = if (total > 0.0) (dist / total).toFloat().coerceIn(0f, 1f) else 0f
                        MockController.onTick(snapshot(loc, pt), progress, effSpeed, activeElapsedMs, remainingMs, updates)
                        if (nowRt - lastNotifTick > 4000L) {
                            lastNotifTick = nowRt
                            updateNotification(
                                "${modeLabel(mode)} · to ${targetName ?: "destination"}",
                                summaryText(pt, progress),
                                showPause = true
                            )
                        }
                    }
                } catch (e: SecurityException) {
                    fail("Android rejected the mock location update. Select SHIFT again in Developer options.")
                    break
                } catch (e: Exception) {
                    fail("Mock location update failed: ${e.message ?: e.javaClass.simpleName}")
                    break
                }
                delay(holdMs)
            }
        }
    }

    private fun pause() {
        if (job == null || paused || finished) return
        paused = true
        MockController.onPaused()
        updateNotification(
            if (route != null) "Paused · ${modeLabel(mode)}" else "Paused",
            summaryText(target ?: return, currentProgress()),
            showPause = true,
            paused = true
        )
    }

    private fun resume() {
        if (job == null || !paused || finished) return
        paused = false
        lastTickRealtime = SystemClock.elapsedRealtime()
        MockController.onResumed()
        updateNotification(
            if (route != null) "${modeLabel(mode)} · to ${targetName ?: "destination"}" else "Mock location active",
            summaryText(target ?: return, currentProgress()),
            showPause = true
        )
    }

    private fun currentProgress(): Float = MockController.state.value.progress

    private fun modeLabel(m: MoveMode?): String =
        m?.name?.lowercase(Locale.US)?.replaceFirstChar { it.uppercase(Locale.US) } ?: "Movement"

    private fun summaryText(point: GeoPoint, progress: Float): String {
        val coords = Geo.formatPoint(point)
        val base = if (MockController.detailedNotification && !targetName.isNullOrBlank()) {
            "${targetName} · $coords"
        } else coords
        return if (route != null) "$base · ${(progress * 100).toInt()}%" else base
    }

    private fun addProvider(name: String, acc: Int) {
        try {
            lm.addTestProvider(
                name,
                false, false, false, false,
                true, true, true,
                Criteria.POWER_LOW, acc
            )
        } catch (_: IllegalArgumentException) {
            // A test provider may already exist from an earlier run; try to reuse it.
        } catch (e: SecurityException) {
            throw e
        } catch (e: Exception) {
            throw e
        }
        if (!providers.contains(name)) providers.add(name)
    }

    /** Sends the same point to every mocked provider and returns the GPS copy. */
    private fun pushLocation(point: GeoPoint, speed: Float, bearing: Float): Location {
        var primary: Location? = null
        for (name in providers) {
            val loc = buildLocation(name, point, speed, bearing)
            lm.setTestProviderLocation(name, loc)
            if (name == LocationManager.GPS_PROVIDER || primary == null) primary = loc
        }
        return primary ?: buildLocation(LocationManager.GPS_PROVIDER, point, speed, bearing)
    }

    private fun snapshot(loc: Location, point: GeoPoint): LocationSnapshot = LocationSnapshot(
        point = point,
        accuracy = loc.accuracy,
        speedMs = loc.speed,
        bearing = loc.bearing,
        timestampMs = loc.time
    )

    private fun buildLocation(provider: String, point: GeoPoint, speed: Float, bearing: Float): Location {
        val loc = Location(provider)
        loc.latitude = point.lat
        loc.longitude = point.lon
        loc.accuracy = if (provider == LocationManager.NETWORK_PROVIDER) maxOf(accuracy, 15f) else accuracy
        loc.altitude = 0.0
        loc.speed = speed.coerceAtLeast(0f)
        loc.bearing = ((bearing % 360f) + 360f) % 360f
        loc.time = System.currentTimeMillis()
        loc.elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        return loc
    }

    private fun complete() {
        val name = targetName ?: "destination"
        stopMock("Movement complete. Arrived at $name.")
        postCompletion(name)
    }

    private fun postCompletion(name: String) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pi = PendingIntent.getActivity(
                this, 10, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(0xFF3B7DF0.toInt())
                .setContentTitle("Movement complete")
                .setContentText("SHIFT arrived at $name and stopped the mock location.")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build()
            nm.notify(DONE_NOTIF_ID, notif)
        } catch (_: Exception) {
        }
    }

    private fun stopMock(message: String?) {
        job?.cancel()
        job = null
        paused = false
        cleanupProvider()
        MockController.serviceRunning = false
        finished = true
        MockController.onStopped(message)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun fail(message: String) {
        job?.cancel()
        job = null
        paused = false
        cleanupProvider()
        finished = true
        MockController.serviceRunning = false
        MockController.onError(message)
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIF_ID)
        } catch (_: Exception) {
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun cleanupProvider() {
        for (name in providers) {
            try {
                lm.setTestProviderEnabled(name, false)
            } catch (_: Exception) {
            }
            try {
                lm.removeTestProvider(name)
            } catch (_: Exception) {
            }
        }
        providers.clear()
    }

    private fun createChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(CHANNEL_ID, "Mock location", NotificationManager.IMPORTANCE_LOW)
            ch.description = "Shows the active SHIFT mock location and its controls."
            ch.setShowBadge(false)
            ch.enableLights(false)
            ch.enableVibration(false)
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(
        title: String,
        text: String,
        showPause: Boolean,
        paused: Boolean
    ): Notification {
        val contentIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, MockLocationService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val b = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF3B7DF0.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentIntent)
        if (showPause) {
            val pauseIntent = PendingIntent.getService(
                this, 2,
                Intent(this, MockLocationService::class.java).setAction(if (paused) ACTION_RESUME else ACTION_PAUSE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            b.addAction(0, if (paused) "Resume" else "Pause", pauseIntent)
        }
        b.addAction(0, "Stop", stopIntent)
        return b.build()
    }

    private fun updateNotification(title: String, text: String, showPause: Boolean, paused: Boolean = false) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, buildNotification(title, text, showPause, paused))
        } catch (_: Exception) {
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep the foreground service running when the task is swiped away.
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        job?.cancel()
        job = null
        scope.cancel()
        cleanupProvider()
        val wasActive = MockController.serviceRunning
        MockController.serviceRunning = false
        if (wasActive) MockController.onStopped("Service stopped")
        super.onDestroy()
    }
}
